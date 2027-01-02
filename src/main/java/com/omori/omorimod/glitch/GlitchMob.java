package com.omori.omorimod.glitch;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.book.GlitchSheets;
import com.omori.omorimod.foe.OmoriFoe;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * A glitch (GlitchKind): one of OMORI's enemies and a Minecraft mob run together, that shouldn't be there; an OmoriFoe of
 * its level. Each one drawn its own way, from its seed (client/glitch/GlitchDesign): what of it is which, how it is torn,
 * its colours. Now and then it skips, a few blocks at once (closer, when it is after someone).
 */
public abstract class GlitchMob extends OmoriFoe {

    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(GlitchMob.class, EntityDataSerializers.INT);
    /** Entity event: it skipped (GlitchMob#skip): drawn torn a moment. */
    public static final byte SKIPPED = 101;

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
    public FoeKind foeKind() {
        return kind();
    }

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

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, @Nullable SpawnGroupData data) {
        if (seed() == 0) {
            setSeed(level.getRandom().nextInt());
        }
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
            skipIn = rules().wait(GlitchSheets.SKIP, 60 + random.nextInt(140));
            if (canSkipNow() && rules().may(GlitchSheets.SKIP) && random.nextFloat() < (target != null ? 0.6F : 0.15F)) {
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
