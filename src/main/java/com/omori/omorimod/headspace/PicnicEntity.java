package com.omori.omorimod.headspace;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.UUID;

/**
 * "Mari?"'s picnic (MariPicnic): first her basket alone, then (made while no OMORI looks) the whole picnic: its
 * blanket over a 5 x 7 place, the basket, the food with its sparkles (used: OMORI's picnic). It stands at the
 * place's middle, on the ground; {@link #along} says which way its 7 blocks go. Nobody breaks it, it isn't saved (a
 * picnic doesn't outlast its "Mari?": gone with the world's unloading too).
 */
public class PicnicEntity extends Entity {

    private static final EntityDataAccessor<Boolean> COMPLETE = SynchedEntityData.defineId(PicnicEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ALONG_X = SynchedEntityData.defineId(PicnicEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> MARI = SynchedEntityData.defineId(PicnicEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    /** Its place: 5 blocks one way, 7 the other, 5 high (from the ground's top). */
    public static final int WIDE = 5, LONG = 7, HIGH = 5;

    public PicnicEntity(EntityType<? extends PicnicEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(COMPLETE, false);
        builder.define(ALONG_X, false);
        builder.define(MARI, Optional.empty());
    }

    public boolean complete() {
        return entityData.get(COMPLETE);
    }

    public void setComplete(boolean complete) {
        entityData.set(COMPLETE, complete);
    }

    /** Whether its 7 blocks go along x (else along z). */
    public boolean alongX() {
        return entityData.get(ALONG_X);
    }

    public void setAlongX(boolean alongX) {
        entityData.set(ALONG_X, alongX);
    }

    @Nullable
    public UUID mari() {
        return entityData.get(MARI).orElse(null);
    }

    public void setMari(UUID mari) {
        entityData.set(MARI, Optional.of(mari));
    }

    /** Its place (the blocks it stands on to 5 above them). */
    public AABB area() {
        double hx = (alongX() ? LONG : WIDE) / 2.0, hz = (alongX() ? WIDE : LONG) / 2.0;
        return new AABB(getX() - hx, getY() - 1, getZ() - hz, getX() + hx, getY() + HIGH, getZ() + hz);
    }

    /** Whether a block is part of its place. */
    public boolean holds(BlockPos pos) {
        return area().contains(Vec3.atCenterOf(pos));
    }

    /** Whether an entity stands in it (its feet). */
    public boolean holds(Entity entity) {
        return area().contains(entity.position().add(0, 0.1, 0));
    }

    /** Where its food (and sparkles) lie: its middle (where it is used); the basket beside. */
    public Vec3 food() {
        return position();
    }

    public Vec3 basket() {
        return position().add(alongX() ? -1.2 : 0, 0, alongX() ? 0 : -1.2);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % 10 == 0) {
            MariPicnic.check(this);
        }
    }

    /** Used where its sparkles are (its food): OMORI's picnic. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            MariPicnic.eat(serverPlayer, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    /** (Used by hand only: what "Mari?" throws goes over it.) */
    @Override
    public boolean canBeHitByProjectile() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean isAttackable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean canBeCollidedWith() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
