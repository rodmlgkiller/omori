package com.omori.omorimod.glitch;

import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import com.omori.omorimod.foe.book.GlitchSheets;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.level.Level;

/**
 * WATERMELON MIMIC and a shulker: it doesn't walk; shut, its shell takes most of a hit; someone near, it opens and
 * sends its homing bullets; hurt, it often skips away.
 */
public class GlitchWatermelonMimic extends GlitchMob {

    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(GlitchWatermelonMimic.class, EntityDataSerializers.BOOLEAN);
    /** Shut, it takes this share of a hit. */
    private static final float SHELL = 0.25F;
    /** Client: how far open (0 to 1), and before. */
    private float peek, peekBefore;

    public GlitchWatermelonMimic(EntityType<? extends GlitchWatermelonMimic> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override
    public GlitchKind kind() {
        return GlitchKind.WATERMELON_MIMIC;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(OPEN, false);
    }

    @Override
    protected void addAttackGoals() {
        goalSelector.addGoal(4, new GlitchShootGoal(this, 0, 45, 16, this::shoot));
    }

    @Override
    protected void addIdleGoals() {
        // (It doesn't walk.)
    }

    public boolean open() {
        return entityData.get(OPEN);
    }

    /** How far open now (to draw it). */
    public float peek(float partialTick) {
        return Mth.lerp(partialTick, peekBefore, peek);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            LivingEntity target = getTarget();
            entityData.set(OPEN, target != null && target.isAlive() && distanceToSqr(target) < 18 * 18);
        }
        peekBefore = peek;
        peek = Mth.approach(peek, open() ? 1 : 0, 0.05F);
    }

    private void shoot(LivingEntity target) {
        level().addFreshEntity(new ShulkerBullet(level(), this, target, Direction.Axis.Y));
        playSound(SoundEvents.SHULKER_SHOOT, 2, getVoicePitch());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!open() && !source.is(DamageTypeTags.BYPASSES_ARMOR) && rules().may(GlitchSheets.SHELL)) {
            amount *= SHELL;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && isAlive() && random.nextFloat() < 0.3F && rules().may(GlitchSheets.SKIP)) {
            skip(getTarget());
        }
        return hurt;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected SoundEvent ambient() {
        return open() ? SoundEvents.SHULKER_AMBIENT : null;
    }

    @Override
    protected SoundEvent hurtSound() {
        return open() ? SoundEvents.SHULKER_HURT : SoundEvents.SHULKER_HURT_CLOSED;
    }

    @Override
    protected SoundEvent deathSound() {
        return SoundEvents.SHULKER_DEATH;
    }
}
