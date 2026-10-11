package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

/** SHADY MOLE and a pillager: quick on its feet, it keeps its distance and shoots crossbow bolts, hard and straight. */
public class GlitchShadyMole extends GlitchMob {

    public GlitchShadyMole(EntityType<? extends GlitchShadyMole> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.33)
                .add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.SHADY_MOLE;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new GlitchShootGoal(this, 1.0, 40, 16, this::shoot));
    }

    private void shoot(LivingEntity target) {
        GlitchArrow bolt = new GlitchArrow(level(), this);
        bolt.setCritArrow(true);
        bolt.aimAt(target, 3.15F, 2);
        level().addFreshEntity(bolt);
        playSound(SoundEvents.CROSSBOW_SHOOT, 1, getVoicePitch());
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.PILLAGER_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.PILLAGER_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.PILLAGER_DEATH;
    }
}
