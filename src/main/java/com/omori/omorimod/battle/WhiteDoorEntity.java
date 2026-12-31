package com.omori.omorimod.battle;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.ReturnPoint;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * The WHITE DOOR come for a defeated OMORI (OmoriDefeat), or WHITE SPACE's way back to where it fell. It shows up out
 * of nothing ({@link #APPEAR_TICKS}), opens as OMORI's WHITE DOOR does, stays open (a countdown over it) until
 * {@link #closeAt()}, closes and fades away. While open anyone can go through it, walking in or using it: the WHITE
 * DOOR to WHITE SPACE, the way back to its {@link #destination} (not the OMORI it was made for). Never saved.
 */
public class WhiteDoorEntity extends Entity {

    public static final int APPEAR_TICKS = 20, OPEN_TICKS = 16, CLOSE_TICKS = 18, FADE_TICKS = 20;
    /** Lying (an OMORI falling onto it: no time), it comes out of nothing at once. */
    public static final int APPEAR_TICKS_LYING = 5;
    /** Lying: flat (its doorway up), about as wide as it is long. */
    private static final EntityDimensions LYING_SIZE = EntityDimensions.fixed(1.4F, 0.25F);

    private static final EntityDataAccessor<Long> APPEAR_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> OPEN_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CLOSE_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);
    /** Lying (for an OMORI falling into the void): its doorway facing up, its top towards its yaw, centred on its position. */
    private static final EntityDataAccessor<Boolean> LYING = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.BOOLEAN);

    /**
     * BLACK SPACE's black door (SOMETHING's chase, stalker/SomethingChase): for show and for what it spits out, never gone
     * through, no countdown over it.
     */
    private static final EntityDataAccessor<Boolean> BLACK = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.BOOLEAN);

    /** Lying over one, its doorway facing down (fear/FearExit: fallen out of). */
    private static final EntityDataAccessor<Boolean> OVERHEAD = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.BOOLEAN);

    /** How many times slower than usual it swings open and shut (1: as ever). */
    private static final EntityDataAccessor<Integer> SLOW = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.INT);
    /** Not a sound out of it, nor a sparkle (the server's). */
    private boolean silent;

    /** Where it leads: null for WHITE SPACE, else back out of it to there. */
    @Nullable
    private ResourceKey<Level> destinationLevel;
    private Vec3 destination = Vec3.ZERO;
    private float destinationYaw;
    /** Who can't go through it: the OMORI WHITE SPACE's way back was made for (it leaves WHITE SPACE its own way). */
    @Nullable
    private java.util.UUID barred;
    /** The defeated OMORI it came for: whoever follows it through is after it (WhiteSpaceChase). */
    @Nullable
    private java.util.UUID cameFor;
    /** SOMETHING in its doorway: this near, the OMORI it bars is shoved away this hard; seen again at most this often. */
    private static final double SOMETHING_RANGE = 3.0, SOMETHING_SHOVE = 1.1;
    private static final int SOMETHING_EVERY = 50;
    private long somethingAt = Long.MIN_VALUE / 2, shovedAt = Long.MIN_VALUE / 2;
    /** Who just came out of it (not sent straight back through it). */
    private final java.util.Map<java.util.UUID, Long> cameOut = new java.util.HashMap<>();

    public WhiteDoorEntity(EntityType<? extends WhiteDoorEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(APPEAR_AT, 0L);
        builder.define(OPEN_AT, 0L);
        builder.define(CLOSE_AT, 0L);
        builder.define(LYING, false);
        builder.define(BLACK, false);
        builder.define(OVERHEAD, false);
        builder.define(SLOW, 1);
    }

    /** How many times slower than usual it swings open and shut. */
    public int slow() {
        return Math.max(1, entityData.get(SLOW));
    }

    /**
     * That many times slower, and without a sound (STRANGER's last stand: the door OMORI's shell comes out of behind it,
     * "se abre mas lentamente una puerta del blackspace").
     */
    public void quiet(int slow) {
        entityData.set(SLOW, slow);
        silent = true;
    }

    public boolean black() {
        return entityData.get(BLACK);
    }

    public void setBlack(boolean black) {
        entityData.set(BLACK, black);
    }

    /** It shows up at {@code appearAt}, opens at {@code openAt} and closes at {@code closeAt} (game times). */
    public void schedule(long appearAt, long openAt, long closeAt) {
        entityData.set(APPEAR_AT, appearAt);
        entityData.set(OPEN_AT, openAt);
        entityData.set(CLOSE_AT, closeAt);
    }

    /** Leads back out of WHITE SPACE to there (and the way it faces). */
    public void leadTo(ResourceKey<Level> level, Vec3 at, float yaw) {
        destinationLevel = level;
        destination = at;
        destinationYaw = yaw;
    }

    /** {@code who} can't go through it. */
    public void bar(java.util.UUID who) {
        barred = who;
    }

    /** It came for this defeated OMORI. */
    public void cameFor(java.util.UUID omori) {
        cameFor = omori;
    }

    /** The defeated OMORI it came for, or null. */
    @Nullable
    public java.util.UUID cameFor() {
        return cameFor;
    }

    /** Open already (as it was when someone came out of it), closing at {@code closeAt}. */
    public void openNow(long now, long closeAt) {
        schedule(now - APPEAR_TICKS - OPEN_TICKS - 1, now - OPEN_TICKS - 1, closeAt);
    }

    /** Whether {@code player} can go through it now (open, and not the one it is barred to). */
    public boolean mayGoThrough(Player player) {
        return isOpen() && !black() && !player.isSpectator() && !player.getUUID().equals(barred);
    }

    public long appearAt() {
        return entityData.get(APPEAR_AT);
    }

    public long openAt() {
        return entityData.get(OPEN_AT);
    }

    public boolean lying() {
        return entityData.get(LYING);
    }

    public void setLying(boolean lying) {
        entityData.set(LYING, lying);
    }

    public boolean overhead() {
        return entityData.get(OVERHEAD);
    }

    public void setOverhead(boolean overhead) {
        entityData.set(OVERHEAD, overhead);
    }

    /** How long it takes to come out of nothing. */
    public int appearTicks() {
        return lying() ? APPEAR_TICKS_LYING : APPEAR_TICKS;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return lying() ? LYING_SIZE : super.getDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (LYING.equals(key)) {
            refreshDimensions();
        }
    }

    public long closeAt() {
        return entityData.get(CLOSE_AT);
    }

    /** Whether someone can go through it now. */
    public boolean isOpen() {
        long now = level().getGameTime();
        return now >= openAt() + OPEN_TICKS / 2 && now < closeAt();
    }

    /** Where someone going in is: in front of its doorway (its front faces its yaw). */
    public Vec3 front(double distance) {
        float yaw = getYRot() * net.minecraft.util.Mth.DEG_TO_RAD;
        return position().add(-Math.sin(yaw) * distance, 0, Math.cos(yaw) * distance);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        long now = level.getGameTime();
        if (now == appearAt() && !silent) {
            sparkle(level, 40);
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.WHITE_SPACE_RUMBLE.get(), SoundSource.NEUTRAL, 0.5F, 1.3F);
        }
        if (now == openAt() && !silent) {
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_OPEN.get(), SoundSource.NEUTRAL, 1, 1);
        }
        if (now == closeAt() && !silent) {
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_CLOSE.get(), SoundSource.NEUTRAL, 1, 1);
        }
        if (now == closeAt() + CLOSE_TICKS * slow() && !silent) {
            sparkle(level, 30);
        }
        if (now >= closeAt() + CLOSE_TICKS * slow() + FADE_TICKS || closeAt() == 0 && tickCount > 20) {
            discard();
            return;
        }
        if (isOpen() && barred != null) {
            somethingInTheWay(level, now);
        }
        if (isOpen()) {
            // Walked into (or, lying, fallen into: deep enough under it not to be missed at full falling speed).
            AABB doorway = lying() ? new AABB(position(), position()).inflate(0.9, 0, 0.9).expandTowards(0, 5.5, 0).move(0, -4.5, 0)
                    : new AABB(front(0.25), front(0.25)).inflate(0.4, 0, 0.4).expandTowards(0, 1.8, 0);
            for (Player player : level.getEntitiesOfClass(Player.class, doorway)) {
                if (player instanceof ServerPlayer serverPlayer && mayGoThrough(player)) {
                    goThrough(serverPlayer);
                }
            }
        }
    }

    /**
     * The OMORI it was not made for, coming near it: SOMETHING in its doorway (only that OMORI sees and hears it,
     * client/SomethingAtDoor), which shoves it away.
     */
    private void somethingInTheWay(ServerLevel level, long now) {
        if (!(level.getServer().getPlayerList().getPlayer(barred) instanceof ServerPlayer omori) || omori.level() != level
                || omori.isSpectator() || omori.position().distanceTo(front(0.4)) > SOMETHING_RANGE) {
            return;
        }
        Vec3 away = omori.position().subtract(position()).multiply(1, 0, 1);
        if (away.lengthSqr() < 1e-4) {
            away = front(1).subtract(position());
        }
        if (now - shovedAt >= 8) {
            shovedAt = now;
            // (knockback pushes away from the point it is given.)
            omori.knockback(SOMETHING_SHOVE, -away.x, -away.z);
            omori.hurtMarked = true;
        }
        if (now - somethingAt >= SOMETHING_EVERY) {
            somethingAt = now;
            PacketDistributor.sendToPlayer(omori, new com.omori.omorimod.network.SomethingAtDoorPayload(getId()));
        }
    }

    /** White specks over its outline: it comes out of nothing, or goes back to it. */
    private void sparkle(ServerLevel level, int count) {
        float shade = black() ? 0 : 1;
        level.sendParticles(new DustParticleOptions(new Vector3f(shade, shade, shade), 1.2F),getX(), getY() + 1, getZ(), count, 0.3, 0.9, 0.3, 0.02);
    }

    /**
     * The OMORI it came for gone in at it, taken back (battle/OmoriDefeat: dragged in by the red hand, or fallen into it
     * as it lies under it; nothing said that it had: it was there, and then it was not): heard as anyone going through it
     * is, and white specks thrown out of its doorway.
     */
    public void took(ServerLevel level) {
        DustParticleOptions white = new DustParticleOptions(new Vector3f(1, 1, 1), 1.4F);
        if (lying()) {
            // (Its doorway flat, facing up: over all of it, thrown up a little.)
            level.playSound(null, getX(), getY(), getZ(), ModSounds.DEFEAT_DOOR_ENTER.get(), SoundSource.NEUTRAL, 1, 1);
            level.sendParticles(white, getX(), getY() + 0.2, getZ(), 40, 0.55, 0.12, 0.55, 0.06);
        } else {
            Vec3 at = front(0.3);
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_ENTER.get(), SoundSource.NEUTRAL, 1, 1);
            level.sendParticles(white, at.x, getY() + 1, at.z, 32, 0.25, 0.6, 0.25, 0.06);
        }
    }

    /** Used (right click): through it, while open. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !mayGoThrough(player)) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            goThrough(serverPlayer);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Through it: to WHITE SPACE, or back to where its OMORI fell. */
    public void goThrough(ServerPlayer player) {
        long now = level().getGameTime();
        Long out = cameOut.get(player.getUUID());
        if (black() || out != null && now - out < 40 || OmoriDefeat.active(player) || player.getUUID().equals(barred)) {
            return;
        }
        level().playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_ENTER.get(), SoundSource.NEUTRAL, 1, 1);
        if (destinationLevel == null) {
            WhiteSpace.send(player);
            OmoriDefeat.cameOutOfExit(player);
            if (cameFor != null) {
                // After the OMORI it came for (WHITE SPACE's chase).
                com.omori.omorimod.whitespace.WhiteSpaceChase.chaserCame(player, cameFor);
            }
        } else {
            ServerLevel to = player.server.getLevel(destinationLevel);
            if (to == null) {
                return;
            }
            // Back where it was before WHITE SPACE: nothing to go back to after.
            player.setData(ModAttachments.WHITE_SPACE_RETURN, ReturnPoint.NONE);
            player.teleportTo(to, destination.x, destination.y, destination.z, destinationYaw, 0);
            OmoriDefeat.cameOut(player, to);
        }
    }

    /** Someone just came out of it here (OmoriDefeat): not straight back in. */
    void cameOut(ServerPlayer player) {
        cameOut.put(player.getUUID(), level().getGameTime());
    }

    @Override
    public boolean isPickable() {
        return level().getGameTime() >= appearAt() && level().getGameTime() < closeAt() + CLOSE_TICKS;
    }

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
    public boolean isPushable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // Its picture (lying: as long as it is tall) and its countdown.
        return getBoundingBox().inflate(1.5, 1.0, 1.5);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 96 * 96;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
