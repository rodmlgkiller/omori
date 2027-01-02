package com.omori.omorimod.melon.boss;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;

/**
 * One of the mimic's arms: its hand, with a HEART of its own, where the body puts it (MelonMimic). The arm between is only
 * seen (the body's renderer draws it, client/melon/MelonRenderer). Broken, it bursts; the body grows another.
 */
public class MelonArm extends GlitchingFoe {

    private static final EntityDataAccessor<Integer> BODY = SynchedEntityData.defineId(MelonArm.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIDE = SynchedEntityData.defineId(MelonArm.class, EntityDataSerializers.INT);

    @Nullable
    private MelonMimic body;

    public MelonArm(EntityType<? extends MelonArm> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = 0;
    }

    void of(MelonMimic body, int side) {
        this.body = body;
        entityData.set(BODY, body.getId());
        entityData.set(SIDE, side);
    }

    @Override
    public FoeKind foeKind() {
        return MelonKind.ARM;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BODY, -1);
        builder.define(SIDE, 0);
    }

    /** The entity id of whose it is; 0 its left, 1 its right. */
    public int bodyId() {
        return entityData.get(BODY);
    }

    public int side() {
        return entityData.get(SIDE);
    }

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    protected float goingVolume() {
        return 0.6F;
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!level().isClientSide && isAlive()) {
            if (body == null || body.isRemoved()) {
                discard();
            } else {
                MelonMimic.leaks(this, getHealth() / getMaxHealth(), getBbHeight() / 2);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (body == null || !body.fights() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            MelonMimic.juice(this, 8, 0.5);
            if (source.getEntity() instanceof LivingEntity by) {
                // (Its body's: as if it were the body that was hit.)
                body.provoked(by);
            }
        }
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && isDeadOrDying()) {
            level().playSound(null, getX(), getY(), getZ(), ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 2, 0.8F);
            MelonMimic.juice(this, 60, 1);
            if (body != null) {
                body.lost(this);
            }
        }
    }

    @Override
    protected void gone() {
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WATERMELON_SMASH.get();
    }
}
