package com.omori.omorimod.something;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import javax.annotation.Nullable;

/**
 * BASIL's SOMETHING as a model (the user, 2026-12-28: "podrias hacer un modelo de esta criatura en minecraft", with
 * OMORI's drawing of it grown whole and its picture with BASIL; "el something que quiero que hagas es el de basil no el
 * de sunny"): the creature of the drawing, in cubes, its face OMORI's own (client/something/BasilSomethingModel). It
 * hangs in the air where it is put (its spawn egg, or {@code /summon omori:basil_something}), turns slowly to whoever is
 * nearest, and no blow harms it: SOMETHING is not to be beaten. {@code Size} (NBT, 1 = the drawing's pixel a sixteenth
 * of a block, as the mod's places) makes it bigger or smaller.
 */
public class BasilSomething extends Mob {

    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(BasilSomething.class, EntityDataSerializers.FLOAT);

    /** How wide and how tall its body is at size 1 (blocks), its tendrils reaching far past that. */
    public static final float WIDTH = 6, HEIGHT = 4.6F;
    /** How far its tendrils reach from its middle at size 1 (blocks): what must be drawn when its body is out of sight. */
    public static final float REACH = 16;
    /** How far it looks for someone to turn to (blocks), and how fast it turns (degrees a tick). */
    private static final double LOOKS = 32;
    private static final float TURNS = 1.5F;

    public BasilSomething(EntityType<? extends BasilSomething> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMobAttributes().add(Attributes.MAX_HEALTH, 143).add(Attributes.MOVEMENT_SPEED, 0).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SIZE, 1F);
    }

    /** Its size: 1 = the drawing's pixel a sixteenth of a block. */
    public float size() {
        return entityData.get(SIZE);
    }

    public void setSize(float size) {
        entityData.set(SIZE, Mth.clamp(size, 0.1F, 4));
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (key.equals(SIZE)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(size());
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(REACH * size());
    }

    @Override
    protected void registerGoals() {
        // (It goes nowhere: it only turns, in tick.)
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(0, 0, 0);
        // (A /summon with a tag reads "NoGravity" out of it, off: back on, whatever it was told.)
        if (!isNoGravity()) {
            setNoGravity(true);
        }
        if (level().isClientSide) {
            return;
        }
        Player near = level().getNearestPlayer(this, LOOKS * size());
        if (near != null && !near.isSpectator()) {
            float to = (float) Math.toDegrees(Math.atan2(-(near.getX() - getX()), near.getZ() - getZ()));
            setYRot(Mth.approachDegrees(getYRot(), to, TURNS));
        }
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            // (No knife, no arrow, no fall: nothing OMORI has touches it; /kill does.)
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity entity) {
    }

    @Override
    public boolean isAffectedByFluids() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    @Nullable
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;
    }

    @Override
    @Nullable
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Size", size());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Size")) {
            setSize(tag.getFloat("Size"));
        }
    }
}
