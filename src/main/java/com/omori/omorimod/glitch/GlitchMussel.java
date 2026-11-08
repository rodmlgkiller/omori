package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;

/**
 * MUSSEL and a turtle: it walks the DEEP WELL's floor (light there, as anyone), slow and hard to move, and hits hard
 * (its arm out of its shell): whoever it hits is thrown back.
 */
public class GlitchMussel extends GlitchMob {

    public GlitchMussel(EntityType<? extends GlitchMussel> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ATTACK_KNOCKBACK, 1.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.ARMOR, 6).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.MUSSEL;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.1, false));
    }

    @Override
    public void baseTick() {
        super.baseTick();
        // (Never out of breath.)
        setAirSupply(getMaxAirSupply());
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.TURTLE_AMBIENT_LAND;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.TURTLE_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.TURTLE_DEATH;
    }
}
