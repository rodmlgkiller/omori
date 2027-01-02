package com.omori.omorimod.glitch;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.omori.omorimod.foe.FoeMeleeGoal;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** GINGERDEAD MAN and a husk: it shambles after whoever it is after, arms out, and its hits leave them hungry. */
public class GlitchGingerdeadMan extends GlitchMob {

    public GlitchGingerdeadMan(EntityType<? extends GlitchGingerdeadMan> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.FOLLOW_RANGE, 30);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.GINGERDEAD_MAN;
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new FoeMeleeGoal(this, 1.0, false));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        int hungry = rules().lasts(GlitchSheets.HUNGRY_HIT, 140);
        if (hit && hungry > 0 && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.HUNGER, hungry), this);
        }
        return hit;
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.HUSK_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.HUSK_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.HUSK_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.HUSK_STEP, 0.15F, 1);
    }
}
