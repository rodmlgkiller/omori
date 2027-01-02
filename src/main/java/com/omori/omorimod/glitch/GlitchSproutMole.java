package com.omori.omorimod.glitch;

import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import com.omori.omorimod.foe.FoeMeleeGoal;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

import java.util.EnumSet;

/**
 * LOST SPROUT MOLE and a creeper: it comes up to whoever it is after, swells, and bursts: everyone close is hurt and
 * thrown back (never "Mari?" nor other glitches), nothing of the world broken. Gone with it.
 */
public class GlitchSproutMole extends GlitchMob {

    private static final EntityDataAccessor<Integer> SWELL_DIR = SynchedEntityData.defineId(GlitchSproutMole.class, EntityDataSerializers.INT);
    /** How long it swells before it bursts, as set. */
    private static final EntityDataAccessor<Integer> FUSE = SynchedEntityData.defineId(GlitchSproutMole.class, EntityDataSerializers.INT);
    public static final int MAX_SWELL = 30;
    private int oldSwell, swell;

    public GlitchSproutMole(EntityType<? extends GlitchSproutMole> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.SPROUT_MOLE;
    }

    /** "Mari?" stays by an OMORI fighting one. */
    @Override
    public boolean mariStays() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SWELL_DIR, -1);
        builder.define(FUSE, MAX_SWELL);
    }

    @Override
    public void rulesChanged() {
        super.rulesChanged();
        entityData.set(FUSE, Math.max(1, rules().warning(GlitchSheets.BURST)));
    }

    public int fuse() {
        return entityData.get(FUSE);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(2, new SwellGoal());
        goalSelector.addGoal(4, new FoeMeleeGoal(this, 1.0, false));
    }

    public int swellDir() {
        return entityData.get(SWELL_DIR);
    }

    public void setSwellDir(int dir) {
        entityData.set(SWELL_DIR, dir);
    }

    /** How far swollen (0 to about 1), to draw it. */
    public float swelling(float partialTick) {
        return Mth.lerp(partialTick, oldSwell, swell) / Math.max(1, fuse() - 2);
    }

    @Override
    public void tick() {
        if (isAlive()) {
            oldSwell = swell;
            if (swellDir() > 0 && swell == 0) {
                playSound(SoundEvents.CREEPER_PRIMED, 1, 0.5F + random.nextFloat() * 0.8F);
            }
            swell = Mth.clamp(swell + swellDir(), 0, fuse());
            if (swell >= fuse() && !level().isClientSide) {
                burst();
            }
        }
        super.tick();
    }

    /** The burst: hurts and throws back all it goes after within reach (the closer, the more); then it is gone. */
    private void burst() {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        float reach = 3.2F * getScale();
        for (LivingEntity hit : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach), e -> e != this && strikes(e))) {
            double distance = distanceTo(hit);
            if (distance > reach) {
                continue;
            }
            float near = (float) (1 - distance / reach);
            // Right at it, an OMORI takes its level's share; less further off (anyone else: as from a small creeper).
            float damage = com.omori.omorimod.juice.JuiceUtil.isOmori(hit) ? damageTo(hit) * (0.15F + 0.85F * near) : asSet(hit, (2 + 10 * near) * rules().basicPower());
            hit.hurt(damageSources().explosion(this, this), damage);
            hit.knockback(1.4 * near, getX() - hit.getX(), getZ() - hit.getZ());
        }
        level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.6, getZ(), 3, 0.6, 0.4, 0.6, 0);
        // Its colours in bits: the creeper's green, the sprout's, the mole's brown, and the broken ones.
        Vector3f[] colours = {new Vector3f(0.36F, 0.75F, 0.29F), new Vector3f(0.78F, 0.6F, 0.42F), new Vector3f(1, 0, 1), new Vector3f(0, 1, 0.9F)};
        for (Vector3f colour : colours) {
            level.sendParticles(new DustParticleOptions(colour, 1.6F), getX(), getY() + 0.7, getZ(), 18, 0.9, 0.7, 0.9, 0.1);
        }
        level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), getSoundSource(), 1.6F, 0.5F + random.nextFloat() * 0.8F);
        level.playSound(null, getX(), getY(), getZ(), ModSounds.HANGMAN_GLITCH.get(), getSoundSource(), 1, 0.5F + random.nextFloat() * 0.5F);
        discard();
    }

    @Override
    protected boolean canSkipNow() {
        // (Not while it swells.)
        return swellDir() < 0;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.CREEPER_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.CREEPER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putShort("Fuse", (short) swell);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        swell = oldSwell = tag.getShort("Fuse");
    }

    /** Close to whoever it is after (and seeing them): it swells; they get away: it goes down again. */
    private final class SwellGoal extends Goal {
        private LivingEntity target;

        SwellGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            LivingEntity t = getTarget();
            return swellDir() > 0 || t != null && distanceToSqr(t) < 9;
        }

        @Override
        public void start() {
            getNavigation().stop();
            target = getTarget();
        }

        @Override
        public void stop() {
            target = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (target == null || distanceToSqr(target) > 49 || !getSensing().hasLineOfSight(target)) {
                setSwellDir(-1);
            } else {
                setSwellDir(1);
            }
        }
    }
}
