package com.omori.omorimod.glitch;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * DUST BUNNY and a slime: big, middling or small; it hops, raising dust, and bites. Beaten, a big one comes apart in
 * two to four smaller ones.
 */
public class GlitchDustBunny extends GlitchMob {

    private static final EntityDataAccessor<Integer> SIZE = SynchedEntityData.defineId(GlitchDustBunny.class, EntityDataSerializers.INT);
    public static final int BIGGEST = 3;
    private static final Vector3f DUST = new Vector3f(0.62F, 0.6F, 0.55F);

    /** Its squash and stretch, as a slime's (to draw it). */
    public float squish, oSquish;
    private float targetSquish;
    private boolean wasOnGround;

    public GlitchDustBunny(EntityType<? extends GlitchDustBunny> type, Level level) {
        super(type, level);
        moveControl = new HopControl(this, 10, 24, 0.22F);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.DUST_BUNNY;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE, 2);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0, false));
    }

    public int size() {
        return entityData.get(SIZE);
    }

    public void setSize(int size, boolean heal) {
        size = Mth.clamp(size, 1, BIGGEST);
        entityData.set(SIZE, size);
        reapplyPosition();
        refreshDimensions();
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.22 + 0.03 * size);
        applyLevel();
        if (heal) {
            setHealth(getMaxHealth());
        }
        xpReward = 2 * size + 3;
    }

    // Smaller, weaker: the big one takes its kind's hits and hits its kind's share; a middling one half the hits, a small one
    // one hit. Each size of a whole family (a big one, its 2-4 middling, their 2-4 small each) gives about a third of its
    // enemy's EXP and CLAMS: a big one a third, a middling one a ninth, a small one a twenty-seventh.

    @Override
    protected float hits() {
        return switch (size()) {
            case 1 -> 1;
            case 2 -> kind().hits / 2F;
            default -> kind().hits;
        };
    }

    @Override
    protected float share() {
        return switch (size()) {
            case 1 -> kind().share * 0.35F;
            case 2 -> kind().share * 0.65F;
            default -> kind().share;
        };
    }

    @Override
    protected float minecraftDamage() {
        return size() + 1;
    }

    @Override
    protected float rewardShare() {
        return (float) Math.pow(3, -(BIGGEST + 1 - size()));
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(size());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (SIZE.equals(key)) {
            refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        int roll = level.getRandom().nextInt(10);
        setSize(roll < 3 ? 1 : roll < 7 ? 2 : 3, true);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void tick() {
        squish += (targetSquish - squish) * 0.5F;
        oSquish = squish;
        super.tick();
        if (onGround() && !wasOnGround) {
            targetSquish = -0.5F;
            // A puff of dust where it lands.
            if (level().isClientSide) {
                for (int i = 0; i < 6 * size(); i++) {
                    float angle = random.nextFloat() * Mth.TWO_PI, r = (0.4F + random.nextFloat() * 0.5F) * getBbWidth();
                    level().addParticle(new DustParticleOptions(DUST, 1.2F), getX() + Mth.sin(angle) * r, getY() + 0.1, getZ() + Mth.cos(angle) * r, 0, 0.02, 0);
                }
            }
        } else if (!onGround() && wasOnGround) {
            targetSquish = 1;
        }
        wasOnGround = onGround();
        targetSquish *= 0.6F;
    }

    @Override
    public void jumpFromGround() {
        super.jumpFromGround();
        float push = ((HopControl) moveControl).takePush() * (0.7F + 0.15F * size());
        if (push > 0) {
            Vec3 forward = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(getDeltaMovement().add(forward.x * push, 0, forward.z * push));
            playSound(size() > 1 ? SoundEvents.SLIME_JUMP : SoundEvents.SLIME_JUMP_SMALL, 0.4F * size(), getVoicePitch());
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Beaten (not when just let go): a big one comes apart in smaller ones, each its own glitch. */
    @Override
    public void remove(RemovalReason reason) {
        int size = size();
        if (!level().isClientSide && size > 1 && isDeadOrDying() && reason == RemovalReason.KILLED) {
            int count = 2 + random.nextInt(3);
            float half = getBbWidth() / 4;
            for (int i = 0; i < count; i++) {
                GlitchDustBunny piece = (GlitchDustBunny) getType().create(level());
                if (piece == null) {
                    continue;
                }
                piece.setSize(size - 1, true);
                piece.setSeed(seed() * 31 + i + 1);
                piece.setOmoriLevel(omoriLevel());
                piece.setData(com.omori.omorimod.ModAttachments.EMOTION, com.omori.omorimod.emotion.EmotionUtil.get(this));
                if (isPersistenceRequired()) {
                    piece.setPersistenceRequired();
                }
                piece.moveTo(getX() + ((i % 2) - 0.5F) * half, getY() + 0.5, getZ() + ((i / 2) - 0.5F) * half, random.nextFloat() * 360, 0);
                level().addFreshEntity(piece);
            }
        }
        super.remove(reason);
    }

    @Override
    protected SoundEvent hurtSound() {
        return size() > 1 ? SoundEvents.SLIME_HURT : SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent deathSound() {
        return size() > 1 ? SoundEvents.SLIME_DEATH : SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.SLIME_SQUISH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Size", size());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        setSize(tag.getInt("Size"), false);
        super.readAdditionalSaveData(tag);
        wasOnGround = onGround();
    }
}
