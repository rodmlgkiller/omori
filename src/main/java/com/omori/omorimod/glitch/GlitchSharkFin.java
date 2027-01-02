package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * SHARK FIN and a dolphin: faster than whoever it is after; it bites and swims off a little, then rushes back at them,
 * twice as fast for a moment (and now and then, a little way off them, a rush at them anyway).
 */
public class GlitchSharkFin extends GlitchSwimmer {

    private static final int RUSH_TICKS = 16, BACKING_TICKS = 30;
    /** How far off it swims after a bite (blocks). */
    private static final double BACK_OFF = 8;
    private int rushing, backing, rushIn = 60;

    public GlitchSharkFin(EntityType<? extends GlitchSharkFin> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.FOLLOW_RANGE, 28).add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.SHARK_FIN;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        LivingEntity target = getTarget();
        if (backing > 0 && --backing == 0) {
            // Off far enough: back at them.
            rushIn = 1;
        }
        if (rushing > 0) {
            rushing--;
        } else if (target != null && backing <= 0 && --rushIn <= 0 && rules().may(GlitchSheets.RUSH)) {
            double d = distanceToSqr(target);
            if (d > 16 && d < 196) {
                rushing = RUSH_TICKS;
                playSound(SoundEvents.DOLPHIN_ATTACK, 1.2F, getVoicePitch());
            }
            rushIn = rules().wait(GlitchSheets.RUSH, 50 + random.nextInt(50));
        }
    }

    /** Rushing at someone now (for tests). */
    public boolean rushing() {
        return rushing > 0;
    }

    @Override
    protected Vec3 chaseTo(LivingEntity target) {
        Vec3 at = super.chaseTo(target);
        if (backing <= 0) {
            return at;
        }
        // Swimming off: away from them, as high as them.
        Vec3 away = position().subtract(target.position()).multiply(1, 0, 1);
        return at.add((away.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : away.normalize()).scale(BACK_OFF));
    }

    @Override
    protected double chase() {
        return rushing > 0 ? 1.6 : backing > 0 ? 0.6 : 0.75;
    }

    @Override
    protected boolean canSkipNow() {
        return rushing <= 0;
    }

    @Override
    protected void hit(LivingEntity target) {
        playSound(SoundEvents.DOLPHIN_ATTACK, 1, getVoicePitch() * 0.7F);
        rushing = 0;
        // (Made to wait longer or less: off for so much longer or less.)
        backing = Math.max(1, BACKING_TICKS + rules().waitBasic(HIT_EVERY) - HIT_EVERY);
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.DOLPHIN_AMBIENT_WATER;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.DOLPHIN_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.DOLPHIN_DEATH;
    }
}
