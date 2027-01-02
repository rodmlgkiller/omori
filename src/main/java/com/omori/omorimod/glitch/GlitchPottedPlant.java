package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** POTTED PLANT and a bogged: it keeps its distance and shoots poisoned arrows. */
public class GlitchPottedPlant extends GlitchMob {

    public GlitchPottedPlant(EntityType<? extends GlitchPottedPlant> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.POTTED_PLANT;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new GlitchShootGoal(this, 1.0, 50, 14, this::shoot));
    }

    private void shoot(LivingEntity target) {
        GlitchArrow arrow = new GlitchArrow(level(), this);
        int poisoned = rules().lasts(GlitchSheets.POISON_ARROW, 80);
        if (poisoned > 0) {
            arrow.addEffect(new MobEffectInstance(MobEffects.POISON, poisoned));
        }
        arrow.aimAt(target, 1.6F, 6);
        level().addFreshEntity(arrow);
        playSound(SoundEvents.SKELETON_SHOOT, 1, getVoicePitch());
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.SKELETON_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.SKELETON_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.SKELETON_DEATH;
    }
}
