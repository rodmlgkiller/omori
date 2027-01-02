package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.omori.omorimod.foe.FoeMeleeGoal;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.level.Level;

/**
 * RABBIT? and an enderman: tall, it strides after whoever it is after and hits hard; it skips about more than any, and
 * nothing shot at it lands: it is somewhere else.
 */
public class GlitchRabbit extends GlitchMob {

    public GlitchRabbit(EntityType<? extends GlitchRabbit> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.FOLLOW_RANGE, 32).add(Attributes.STEP_HEIGHT, 1);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.RABBIT;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new FoeMeleeGoal(this, 1.1, false));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.IS_PROJECTILE) && !level().isClientSide && rules().may(GlitchSheets.ELSEWHERE)) {
            // As an enderman: not there when it lands.
            skip(getTarget());
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.ENDERMAN_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.ENDERMAN_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.ENDERMAN_DEATH;
    }
}
