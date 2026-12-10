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
 * DADDY LONGLEGS at the playground, once he has left the glitched bridge (DaddyLongLegs): standing there, talked to,
 * what has been lost asked of him. When he goes for it he glitches away, a countdown left where he stood until he is back
 * (glitching into being again). What he is doing is the world's (DaddyLongLegs' data), told to him: when he came, when he
 * left, when he is back (the world's time: all of it goes on whether or not anything here is loaded); the client draws
 * him from those (client/DaddyLongLegsRenderer).
 */
public class DaddyLongLegsEntity extends Entity {

    /** How long (ticks) he takes to glitch away, and to glitch into being (down in the DEEP WELL too, as at the playground). */
    public static final int GLITCH_TICKS = 60;
    /** His size: as tall as his drawing's body (blocks), not as wide. */
    public static final float WIDE = 0.9F, TALL = 4.6F;

    /** When he came (glitching into being), when he left, when he is back (game time; -1: not). */
    private static final EntityDataAccessor<Long> CAME = SynchedEntityData.defineId(DaddyLongLegsEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> LEFT = SynchedEntityData.defineId(DaddyLongLegsEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BACK = SynchedEntityData.defineId(DaddyLongLegsEntity.class, EntityDataSerializers.LONG);
    /** Down in the DEEP WELL for a word (deepwell/DeepWellDaddy): not the playground's (coming and going as he does there). */
    private static final EntityDataAccessor<Boolean> VISIT = SynchedEntityData.defineId(DaddyLongLegsEntity.class, EntityDataSerializers.BOOLEAN);
    /** What he is away finding is for one he is quicker for (TV GIRL's: DaddyLongLegs.fast): his countdown says so. */
    private static final EntityDataAccessor<Boolean> FAST = SynchedEntityData.defineId(DaddyLongLegsEntity.class, EntityDataSerializers.BOOLEAN);

    public DaddyLongLegsEntity(EntityType<? extends DaddyLongLegsEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(CAME, -1L);
        builder.define(LEFT, -1L);
        builder.define(BACK, -1L);
        builder.define(VISIT, false);
        builder.define(FAST, false);
    }

    /** He is down in the DEEP WELL for a word (DeepWellDaddy). */
    public void visit() {
        entityData.set(VISIT, true);
    }

    public boolean visiting() {
        return entityData.get(VISIT);
    }

    /** How long he takes to glitch into being, and away (the same down in the DEEP WELL as at the playground). */
    public int comingTicks() {
        return GLITCH_TICKS;
    }

    public int leavingTicks() {
        return GLITCH_TICKS;
    }

    public long came() {
        return entityData.get(CAME);
    }

    public long left() {
        return entityData.get(LEFT);
    }

    public long back() {
        return entityData.get(BACK);
    }

    public boolean fast() {
        return entityData.get(FAST);
    }

    public void fast(boolean fast) {
        if (fast() != fast) entityData.set(FAST, fast);
    }

    /** What he is doing, told (DaddyLongLegs; deepwell/DeepWellDaddy). */
    public void times(long came, long left, long back) {
        if (came() != came) entityData.set(CAME, came);
        if (left() != left) entityData.set(LEFT, left);
        if (back() != back) entityData.set(BACK, back);
    }

    /** What he is doing at that time (the world's: game time). */
    public enum Doing {
        /** Not there yet (glitching away from the bridge still). */
        NOT_YET,
        COMING,
        THERE,
        LEAVING,
        AWAY,
        RETURNING
    }

    public Doing doing(long now) {
        long came = came(), left = left(), back = back();
        if (came >= 0 && now < came) return Doing.NOT_YET;
        if (came >= 0 && now < came + comingTicks()) return Doing.COMING;
        if (left >= 0 && now >= left) {
            if (now < left + leavingTicks()) return Doing.LEAVING;
            if (back < 0 || now < back) return Doing.AWAY;
            if (now < back + GLITCH_TICKS) return Doing.RETURNING;
        }
        return Doing.THERE;
    }

    /** How far into his glitching away or into being (0 to 1), or -1 (neither). */
    public float glitching(long now, float partialTick) {
        float t;
        switch (doing(now)) {
            case COMING -> t = (now - came() + partialTick) / comingTicks();
            case LEAVING -> t = (now - left() + partialTick) / leavingTicks();
            case RETURNING -> t = (now - back() + partialTick) / GLITCH_TICKS;
            default -> {
                return -1;
            }
        }
        return Math.max(0, Math.min(1, t));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && com.omori.omorimod.deepwell.DeepWell.isIn(level())) {
            com.omori.omorimod.deepwell.DeepWellDaddy.check(this);
        } else if (!level().isClientSide && tickCount % 20 == 0) {
            DaddyLongLegs.check(this);
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            DaddyLongLegs.talk(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** (Nothing of him kept: the world's data says what he is doing.) */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean canBeCollidedWith() {
        return doing(level().getGameTime()) == Doing.THERE;
    }

    /** (Pointed at while he is there, he is talked to.) */
    @Override
    public boolean isPickable() {
        return doing(level().getGameTime()) == Doing.THERE;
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

    @Override
    protected AABB makeBoundingBox() {
        return new AABB(getX() - WIDE / 2, getY(), getZ() - WIDE / 2, getX() + WIDE / 2, getY() + TALL, getZ() + WIDE / 2);
    }

    /** (His countdown over him, his glitch round him.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3, 2, 3);
    }
}
