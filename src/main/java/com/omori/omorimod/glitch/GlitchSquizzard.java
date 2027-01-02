package com.omori.omorimod.glitch;

import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * SQUIZZARD and a witch: from a little way off it casts at whoever it is after, if it sees them: a hit (as its own hits)
 * and a hex (slowness, weakness or poison), a trail of glitched sparks between.
 */
public class GlitchSquizzard extends GlitchMob {

    private static final Vector3f SPELL = new Vector3f(0.75F, 0.35F, 0.95F);

    public GlitchSquizzard(EntityType<? extends GlitchSquizzard> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 26).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.SQUIZZARD;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new GlitchShootGoal(this, 1.0, 60, 12, this::cast));
    }

    private void cast(LivingEntity target) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = getEyePosition(), to = target.getEyePosition().add(0, -0.4, 0);
        for (int i = 0; i <= 16; i++) {
            Vec3 at = from.lerp(to, i / 16.0);
            level.sendParticles(new DustParticleOptions(SPELL, 1.2F), at.x, at.y, at.z, 1, 0.05, 0.05, 0.05, 0);
        }
        level.sendParticles(ParticleTypes.WITCH, to.x, to.y, to.z, 12, 0.3, 0.4, 0.3, 0.05);
        playSound(SoundEvents.EVOKER_CAST_SPELL, 1, getVoicePitch());
        if (target.hurt(damageSources().mobAttack(this), damageTo(target))) {
            Holder<MobEffect>[] hexes = new Holder[]{MobEffects.MOVEMENT_SLOWDOWN, MobEffects.WEAKNESS, MobEffects.POISON};
            int hexed = rules().lasts(GlitchSheets.HEX, 100);
            if (hexed > 0) {
                target.addEffect(new MobEffectInstance(hexes[random.nextInt(hexes.length)], hexed), this);
            }
        }
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.WITCH_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.WITCH_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.WITCH_DEATH;
    }
}
