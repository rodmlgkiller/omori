package com.omori.omorimod.foe;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * One of BLACK SPACE's figures that are fought there, put there and taken away by its place's own fight (KEL?, AUBREY? and
 * HERO? at PLAYGROUND's end: friends/; the faceless ones of MEAT ROOM: faceless/): not a mob of the world's (never saved,
 * nothing given by itself), a television's static when it is hurt, and beaten, gone in a glitch at once (GOING_TICKS), its
 * picture torn apart meanwhile (client/friends/GlitchSprites).
 */
public abstract class GlitchingFoe extends OmoriFoe {

    /** Beaten: gone in this many ticks. */
    public static final int GOING_TICKS = 16;
    /** The glitch's colours. */
    public static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);

    protected GlitchingFoe(EntityType<? extends GlitchingFoe> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    /** It has just gone (the server's). */
    protected abstract void gone();

    /** How loud its glitching sounds as it goes. */
    protected float goingVolume() {
        return 1;
    }

    /** How high its glitching sounds as it goes. */
    protected float goingPitch() {
        return 1;
    }

    // ---------------------------------------------------------------- not a mob of the world's

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** What they give is given by their fight, when it is won. */
    @Override
    public boolean givesNothing() {
        return true;
    }

    protected void face(Vec3 at) {
        if (at.subtract(position()).horizontalDistanceSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    // ---------------------------------------------------------------- beaten

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) {
            return;
        }
        getNavigation().stop();
        playSe("blackspace.se.se_bs_glitchyoop", 1.6F * goingVolume(), goingPitch());
        playSe("mari.glitch", 1.4F * goingVolume(), 0.7F);
        glitchBurst(30);
    }

    /** Beaten: not a mob's fall over; gone in a glitch, quickly (its picture torn apart meanwhile: the client). */
    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (deathTime % 3 == 0) {
            glitchBurst(8);
        }
        if (deathTime == GOING_TICKS - 5) {
            playSe("mari.tv_off", 1.4F * goingVolume(), 1.2F);
        }
        if (deathTime >= GOING_TICKS && !isRemoved()) {
            Vec3 middle = position().add(0, getBbHeight() / 2, 0);
            level.sendParticles(new DustParticleOptions(PINK, 1.6F), middle.x, middle.y, middle.z, 24, 0.4, 0.6, 0.4, 0);
            level.sendParticles(new DustParticleOptions(CYAN, 1.6F), middle.x, middle.y, middle.z, 24, 0.4, 0.6, 0.4, 0);
            level.sendParticles(ParticleTypes.FLASH, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
            gone();
            remove(RemovalReason.KILLED);
        }
    }

    // ---------------------------------------------------------------- shown, heard

    /** Specks of the glitch (its pink and cyan) bursting off it. */
    public void glitchBurst(int count) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.2F), getX(), getY() + getBbHeight() / 2, getZ(),
                    count, 0.35, 0.6, 0.35, 0);
        }
    }

    /** One of the mod's sounds, by its id, at it. */
    public void playSe(String id, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound(id), SoundSource.HOSTILE, volume, pitch);
    }

    public static SoundEvent sound(String id) {
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id));
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("mari.static");
    }

    @Override
    protected float getSoundVolume() {
        return 0.45F;
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }
}
