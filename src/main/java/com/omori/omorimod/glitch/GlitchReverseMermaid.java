package com.omori.omorimod.glitch;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.omori.omorimod.foe.FoeMeleeGoal;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** REVERSE MERMAID and a drowned: it walks after whoever it is after on its legs, swims fast, never drowns. */
public class GlitchReverseMermaid extends GlitchMob {

    public GlitchReverseMermaid(EntityType<? extends GlitchReverseMermaid> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.FOLLOW_RANGE, 28);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.REVERSE_MERMAID;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new FoeMeleeGoal(this, 1.0, false));
    }

    @Override
    public void baseTick() {
        super.baseTick();
        // (Never out of breath.)
        setAirSupply(getMaxAirSupply());
    }

    @Override
    public void travel(Vec3 input) {
        // In water, as fast as a fish.
        if (isInWater() && isEffectiveAi()) {
            // (What it is pushed by has half of its SPEED as set in it already: OmoriFoe#rulesChanged.)
            moveRelative(0.04F * Mth.sqrt(rules().times(com.omori.omorimod.foe.book.FoeStat.SPEED)), input);
            // (Up or down to whoever it is after; with no one, down to the floor.)
            LivingEntity target = getTarget();
            double up = target == null ? -1 : Mth.clamp(target.getY() - getY(), -1, 1);
            setDeltaMovement(getDeltaMovement().add(0, 0.03 * up, 0));
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.85));
            return;
        }
        super.travel(input);
    }

    @Override
    protected SoundEvent ambient() {
        return isInWater() ? SoundEvents.DROWNED_AMBIENT_WATER : SoundEvents.DROWNED_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return isInWater() ? SoundEvents.DROWNED_HURT_WATER : SoundEvents.DROWNED_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return isInWater() ? SoundEvents.DROWNED_DEATH_WATER : SoundEvents.DROWNED_DEATH;
    }
}
