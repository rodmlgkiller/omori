package com.omori.omorimod.headspace;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * TV GIRL's house: the giant television of OTHERWORLD (client/TvHouseRenderer, tv_house/model.json from OMORI's drawing),
 * come down on OMORI near the top of the ladder up to OTHERWORLD (LadderStory), and somehow there after, by the
 * playground's way out. It stands there: not moved, hurt nor pushed; walked into as into a wall (its box as wide as the
 * television across, as deep, as tall, its antenna over it).
 */
public class TvHouseEntity extends Entity {

    /** Its drawing's pixels: an eighth of a block each. */
    public static final float SCALE = 1 / 8F;
    /** Its size (blocks): across its front, deep, as tall as its body and the box on top; its antenna up to ANTENNA. */
    public static final float WIDE = 62 * SCALE, DEEP = 32 * SCALE, TALL = 80 * SCALE, ANTENNA = 110 * SCALE;

    public TvHouseEntity(EntityType<? extends TvHouseEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    /** Its box: across x facing north or south, across z facing east or west. */
    @Override
    protected AABB makeBoundingBox() {
        float yaw = Math.abs(Mth.wrapDegrees(getYRot()));
        boolean acrossX = yaw < 45 || yaw > 135;
        double hx = (acrossX ? WIDE : DEEP) / 2, hz = (acrossX ? DEEP : WIDE) / 2;
        return new AABB(getX() - hx, getY(), getZ() - hz, getX() + hx, getY() + TALL, getZ() + hz);
    }

    /** (Its antenna over its box too.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, ANTENNA - TALL, 0).inflate(WIDE / 2);
    }
}
