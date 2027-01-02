package com.omori.omorimod.glitch;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import com.omori.omorimod.foe.FoeMeleeGoal;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * BUG BUNNY and a spider: it climbs walls, isn't held by webs, leaps at whoever it is after and bites; some (the ones
 * drawn with a cave spider's skin) poison.
 */
public class GlitchBugBunny extends GlitchMob {

    private static final EntityDataAccessor<Boolean> CLIMBING = SynchedEntityData.defineId(GlitchBugBunny.class, EntityDataSerializers.BOOLEAN);

    public GlitchBugBunny(EntityType<? extends GlitchBugBunny> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.FOLLOW_RANGE, 24);
    }

    /** Whether its bite poisons (one in four, seen by its skin). */
    public static boolean venomous(int seed) {
        return (seed >>> 20 & 3) == 0;
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.BUG_BUNNY;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLIMBING, false);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.45F));
        goalSelector.addGoal(4, new FoeMeleeGoal(this, 1.2, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            entityData.set(CLIMBING, horizontalCollision);
        }
    }

    @Override
    public boolean onClimbable() {
        return entityData.get(CLIMBING);
    }

    @Override
    public void makeStuckInBlock(BlockState state, Vec3 motion) {
        if (!state.is(Blocks.COBWEB)) {
            super.makeStuckInBlock(state, motion);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        int poisoned = rules().lasts(GlitchSheets.VENOM, 100);
        if (hit && venomous(seed()) && rules().may(GlitchSheets.VENOM) && poisoned > 0 && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, poisoned), this);
        }
        return hit;
    }

    @Override
    protected SoundEvent ambient() {
        return SoundEvents.SPIDER_AMBIENT;
    }

    @Override
    protected SoundEvent hurtSound() {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    protected void playStepSound(net.minecraft.core.BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.15F, 1);
    }
}
