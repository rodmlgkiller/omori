package com.omori.omorimod.glitch;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A glitch out of the Vast Forest (GlitchKind): one of OMORI's enemies and a Minecraft mob run together, that shouldn't be
 * there. Each one drawn its own way, from its seed (client/glitch/GlitchDesign): what of it is which, how it is torn, its
 * colours. Like OMORI's enemies it comes NEUTRAL, HAPPY, SAD or ANGRY. It goes after everyone and everything alive but
 * "Mari?" and the other glitches; now and then it skips, a few blocks at once (closer, when it is after someone).
 */
public abstract class GlitchMob extends Monster {

    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(GlitchMob.class, EntityDataSerializers.INT);
    /** Entity event: it skipped (GlitchMob#skip): drawn torn a moment. */
    public static final byte SKIPPED = 101;
    private static final Emotion[] EMOTIONS = {Emotion.NEUTRAL, Emotion.NEUTRAL, Emotion.HAPPY, Emotion.SAD, Emotion.ANGRY};

    /** Client: ticks off the ground (hops, leaps), and when it last skipped. */
    public int airTicks;
    public int skippedAt = -100;
    private int skipIn = 60;

    protected GlitchMob(EntityType<? extends GlitchMob> type, Level level) {
        super(type, level);
        xpReward = 3 + 2 * kind().stage;
    }

    public abstract GlitchKind kind();

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SEED, 0);
    }

    /** What it looks like (never 0 once it is in the world). */
    public int seed() {
        return entityData.get(SEED);
    }

    public void setSeed(int seed) {
        entityData.set(SEED, seed == 0 ? 1 : seed);
        // Some of a kind bigger than others.
        getAttribute(Attributes.SCALE).setBaseValue(0.9 + 0.3 * ((seed >>> 8 & 0xFF) / 255.0));
    }

    /** Anyone it goes after: all that lives, but "Mari?" and glitches. */
    public static boolean prey(LivingEntity entity) {
        return !(entity instanceof GlitchMob) && !(entity instanceof MariEntity) && !(entity instanceof ArmorStand) && entity.isAlive();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        addAttackGoals();
        addIdleGoals();
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        // Hit by "Mari?" or another glitch: never after them.
        targetSelector.addGoal(1, new HurtByTargetGoal(this, GlitchMob.class, MariEntity.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 10, true, false, GlitchMob::prey));
    }

    protected abstract void addAttackGoals();

    protected void addIdleGoals() {
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return prey(target) && super.canAttack(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return entity instanceof GlitchMob || super.isAlliedTo(entity);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        if (seed() == 0) {
            setSeed(level.getRandom().nextInt());
        }
        setData(ModAttachments.EMOTION, EMOTIONS[level.getRandom().nextInt(EMOTIONS.length)]);
        return super.finalizeSpawn(level, difficulty, reason, data);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            airTicks = onGround() || isPassenger() ? 0 : airTicks + 1;
            return;
        }
        if (seed() == 0) {
            setSeed(random.nextInt());
        }
        if (isAlive() && --skipIn <= 0) {
            LivingEntity target = getTarget();
            skipIn = 60 + random.nextInt(140);
            if (canSkipNow() && random.nextFloat() < (target != null ? 0.6F : 0.15F)) {
                skip(target);
            }
        }
    }

    protected boolean canSkipNow() {
        return true;
    }

    /** A skip: a few blocks at once (towards whoever it is after), to somewhere it can stand. */
    protected void skip(@Nullable LivingEntity target) {
        Vec3 from = position();
        for (int i = 0; i < 8; i++) {
            Vec3 to;
            if (target != null && distanceToSqr(target) > 9) {
                Vec3 towards = target.position().subtract(from).normalize();
                to = from.add(towards.scale(2 + random.nextDouble() * 2)).add(random.nextGaussian() * 0.7, 0, random.nextGaussian() * 0.7);
            } else {
                to = from.add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
            }
            Vec3 there = standingAt(to);
            if (there != null) {
                level().playSound(null, getX(), getY(), getZ(), ModSounds.HANGMAN_GLITCH.get(), getSoundSource(), 0.5F, 0.6F + random.nextFloat() * 0.9F);
                teleportTo(there.x, there.y, there.z);
                level().broadcastEntityEvent(this, SKIPPED);
                return;
            }
        }
    }

    /** Where it could stand about {@code at} (a block up or two down), or null. */
    @Nullable
    protected Vec3 standingAt(Vec3 at) {
        BlockPos base = BlockPos.containing(at);
        for (int dy = 1; dy >= -2; dy--) {
            BlockPos p = base.above(dy);
            Vec3 there = new Vec3(at.x, p.getY(), at.z);
            if (level().getBlockState(p.below()).isFaceSturdy(level(), p.below(), Direction.UP)
                    && level().noCollision(this, getBoundingBox().move(there.subtract(position())))
                    && !level().containsAnyLiquid(getBoundingBox().move(there.subtract(position())))) {
                return there;
            }
        }
        return null;
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SKIPPED) {
            skippedAt = tickCount;
            return;
        }
        super.handleEntityEvent(id);
    }

    // ---------------------------------------------------------------- sounds: its mob's, out of tune

    protected abstract SoundEvent hurtSound();

    protected abstract SoundEvent deathSound();

    @Nullable
    protected SoundEvent ambient() {
        return null;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return ambient();
    }

    @Override
    public void playAmbientSound() {
        super.playAmbientSound();
        if (random.nextFloat() < 0.35F) {
            playSound(ModSounds.HANGMAN_GLITCH.get(), 0.25F, 0.5F + random.nextFloat());
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return hurtSound();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return deathSound();
    }

    @Override
    public float getVoicePitch() {
        return 0.55F + random.nextFloat() * 1.1F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Seed", seed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Seed")) {
            setSeed(tag.getInt("Seed"));
        }
    }
}
