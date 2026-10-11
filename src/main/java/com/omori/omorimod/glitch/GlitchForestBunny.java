package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** FOREST BUNNY and a rabbit (the killer one): it hops after whoever it is after, leaps at them and bites. */
public class GlitchForestBunny extends GlitchMob {

    public GlitchForestBunny(EntityType<? extends GlitchForestBunny> type, Level level) {
        super(type, level);
        moveControl = new HopControl(this, 3, 7, 0.32F);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ARMOR, 2).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.FOREST_BUNNY;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.4F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.3, true));
    }

    @Override
    public void jumpFromGround() {
        super.jumpFromGround();
        float push = ((HopControl) moveControl).takePush();
        if (push > 0) {
            Vec3 forward = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(getDeltaMovement().add(forward.x * push, 0, forward.z * push));
            playSound(SoundEvents.RABBIT_JUMP, 0.6F, getVoicePitch());
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            playSound(SoundEvents.RABBIT_ATTACK, 1, getVoicePitch());
        }
        return hit;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance - 3, multiplier, source);
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.RABBIT_DEATH;
    }
}
