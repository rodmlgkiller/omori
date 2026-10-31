package com.omori.omorimod.headspace;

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

/**
 * Where TV GIRL's house's power cord's plug lies unplugged (LadderStory): touched there once TV GIRL and "Mari?" have
 * talked (HINT: a red hand over it then, pointing down: client/TvPlugRenderer), what to connect it to is asked
 * (LadderStory.touchPlug). Only a place to touch: the plug itself is the house's (client/TvHouseRenderer). Walked through;
 * not hurt; not kept (the house's story puts it back where the plug is: LadderStory.placeTv).
 */
public class TvPlugEntity extends Entity {

    /** How high over it the red hand's tip floats (blocks; client/TvPlugRenderer): just over the plug. */
    public static final float HAND_UP = 0.55F;

    private static final EntityDataAccessor<Boolean> HINT = SynchedEntityData.defineId(TvPlugEntity.class, EntityDataSerializers.BOOLEAN);

    public TvPlugEntity(EntityType<? extends TvPlugEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(HINT, false);
    }

    /** Whether the red hand is over it (it can be touched). */
    public boolean hinted() {
        return entityData.get(HINT);
    }

    public void setHinted(boolean hinted) {
        if (hinted != hinted()) {
            entityData.set(HINT, hinted);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            LadderStory.touchPlug(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean isPickable() {
        return true;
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
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean skipAttackInteraction(Entity attacker) {
        return true;
    }

    /** (Not kept: put back where the plug is.) */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    /** (The red hand over it too.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, HAND_UP + 1, 0).inflate(0.5);
    }

    /** (Seen from as far as the house is.) */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }
}
