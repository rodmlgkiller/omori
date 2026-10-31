package com.omori.omorimod.headspace;

import com.omori.omorimod.sound.ModSounds;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * TV GIRL's house: the giant television of OTHERWORLD (client/TvHouseRenderer, tv_house/model.json from OMORI's drawing:
 * about as big as the RECYCLING MACHINE), come down on OMORI near the top of the ladder up to OTHERWORLD (LadderStory),
 * and somehow there after, by the playground's way out. It stands there: not moved, hurt nor pushed; walked into as into
 * a wall (its box as wide as the television across, as deep, as tall, its antenna over it).
 * <p>
 * Its screen shows its colour bars, or TV GIRL looking out (SCREEN: when it changes, static a moment). Touched
 * (LadderStory.touchTv), it shakes a little (SHAKES: how many times it has). Its power cord (CORD): lying unplugged
 * behind it (its plug a place to touch: TvPlugEntity), carried, or plugged into the grass block by it (LadderStory's
 * cord scene); only drawn (TvHouseRenderer).
 */
public class TvHouseEntity extends Entity {

    /** Its model's pixels: a sixteenth of a block each. */
    public static final float SCALE = 1 / 16F;
    /**
     * Its size (blocks): across its front, deep (its tube's bulge at the back, its knobs at the front), as tall as its
     * body and the box on top; its antenna up to ANTENNA.
     */
    public static final float WIDE = 64 * SCALE, DEEP = 40 * SCALE, TALL = 56 * SCALE, ANTENNA = 84 * SCALE;
    /** Its screen's middle (blocks over its feet, out in front of its middle). */
    public static final float SCREEN_UP = 30 * SCALE, SCREEN_OUT = 17 * SCALE;
    /** What its screen shows. */
    public static final int BARS = 0, TV_GIRL = 1;
    /** Its power cord: lying unplugged behind it; carried (its plug in someone's hand); plugged into the grass block by it. */
    public static final int CORD_LYING = 0, CORD_CARRIED = 1, CORD_PLUGGED = 2;
    /** How long (ticks) it shakes when touched; how long its screen's static lasts when it changes. */
    public static final int SHAKE_TICKS = 14, SWITCH_TICKS = 10;
    /**
     * TV GIRL off again this long (ticks) after she came on, at the latest (her lines never over: nobody watching); while
     * someone is still in her scene, checked again this often.
     */
    static final int GIRL_AT_MOST = 20 * 120, GIRL_AGAIN = 20 * 10;

    private static final EntityDataAccessor<Integer> SCREEN = SynchedEntityData.defineId(TvHouseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SHAKES = SynchedEntityData.defineId(TvHouseEntity.class, EntityDataSerializers.INT);
    /** Its cord (CORD_*), and who carries its plug (an entity's id; -1: nobody). */
    private static final EntityDataAccessor<Integer> CORD = SynchedEntityData.defineId(TvHouseEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CARRIER = SynchedEntityData.defineId(TvHouseEntity.class, EntityDataSerializers.INT);

    /** (Its client's) when its screen last changed, when it was last shaken: its tickCount then. */
    public int switchedAt = -1000, shakenAt = -1000;
    /** (Its server's) when TV GIRL goes off at the latest: its tickCount then. */
    private int girlUntil;

    public TvHouseEntity(EntityType<? extends TvHouseEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SCREEN, BARS);
        builder.define(SHAKES, 0);
        builder.define(CORD, CORD_LYING);
        builder.define(CARRIER, -1);
    }

    /** Its cord (CORD_LYING, CORD_CARRIED, CORD_PLUGGED). */
    public int cord() {
        return entityData.get(CORD);
    }

    /** Who carries its plug (an entity's id), or -1. */
    public int carrier() {
        return entityData.get(CARRIER);
    }

    /** Its cord lying, carried by {@code carrier} (an entity's id), or plugged in. */
    public void setCord(int cord, int carrier) {
        entityData.set(CORD, cord);
        entityData.set(CARRIER, cord == CORD_CARRIED ? carrier : -1);
    }

    /**
     * Where a point of its model (its pixels: x across its front, y up, z out of its front, from its feet's middle) is in
     * the world (as client/TvHouseRenderer turns it).
     */
    public net.minecraft.world.phys.Vec3 modelToWorld(net.minecraft.world.phys.Vec3 px) {
        double a = Math.toRadians(-getYRot()), x = px.x * SCALE, z = px.z * SCALE;
        return position().add(x * Math.cos(a) + z * Math.sin(a), px.y * SCALE, -x * Math.sin(a) + z * Math.cos(a));
    }

    /** Where a point of the world is in its model (its pixels: the other way round from modelToWorld). */
    public net.minecraft.world.phys.Vec3 worldToModel(net.minecraft.world.phys.Vec3 at) {
        double a = Math.toRadians(-getYRot()), x = (at.x - getX()) / SCALE, z = (at.z - getZ()) / SCALE;
        return new net.minecraft.world.phys.Vec3(x * Math.cos(a) - z * Math.sin(a), (at.y - getY()) / SCALE, x * Math.sin(a) + z * Math.cos(a));
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SCREEN.equals(key)) {
            switchedAt = tickCount;
        } else if (SHAKES.equals(key)) {
            shakenAt = tickCount;
        }
    }

    /** What its screen shows (BARS, TV_GIRL). */
    public int screen() {
        return entityData.get(SCREEN);
    }

    /** Its screen changed (static a moment, its blip): TV GIRL on (for a while at most), or its bars again (TV off's sound). */
    public void setScreen(int screen) {
        if (screen == screen()) {
            return;
        }
        entityData.set(SCREEN, screen);
        if (screen == TV_GIRL) {
            girlUntil = tickCount + GIRL_AT_MOST;
            sound(ModSounds.HEADSPACE_TV_BLIP.get(), 1);
        } else {
            sound(ModSounds.MARI_TV_OFF.get(), 0.9F);
        }
    }

    /** It shakes a little, crackling (OMORI's SE_static). */
    public void shake() {
        entityData.set(SHAKES, entityData.get(SHAKES) + 1);
        sound(ModSounds.MARI_STATIC.get(), 0.7F);
    }

    private void sound(SoundEvent sound, float volume) {
        level().playSound(null, getX(), getY() + SCREEN_UP, getZ(), sound, SoundSource.NEUTRAL, volume, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && screen() == TV_GIRL && tickCount > girlUntil) {
            if (LadderStory.tvGirlWatched(this)) {
                girlUntil = tickCount + GIRL_AGAIN;
            } else {
                setScreen(BARS);
            }
        }
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer server) {
            LadderStory.touchTv(server, this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** (Its screen as it was not kept: its bars again when it is loaded. Its cord plugged in or not: kept.) */
    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setCord(tag.getBoolean("CordPlugged") ? CORD_PLUGGED : CORD_LYING, -1);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("CordPlugged", cord() == CORD_PLUGGED);
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    /** (Pointed at, it is touched: LadderStory.touchTv.) */
    @Override
    public boolean isPickable() {
        return true;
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

    /** Its box: across x facing north or south, across z facing east or west. */
    @Override
    protected AABB makeBoundingBox() {
        float yaw = Math.abs(Mth.wrapDegrees(getYRot()));
        boolean acrossX = yaw < 45 || yaw > 135;
        double hx = (acrossX ? WIDE : DEEP) / 2, hz = (acrossX ? DEEP : WIDE) / 2;
        return new AABB(getX() - hx, getY(), getZ() - hz, getX() + hx, getY() + TALL, getZ() + hz);
    }

    /** (Its antenna over its box too; its cord round it, as far as the grass block by it.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().expandTowards(0, ANTENNA - TALL, 0).inflate(WIDE * 0.8F);
    }
}
