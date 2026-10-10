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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * The WHITE DOOR come for a defeated OMORI (OmoriDefeat), or WHITE SPACE's way back to where it fell. It shows up out
 * of nothing ({@link #APPEAR_TICKS}), opens as OMORI's WHITE DOOR does, stays open (a countdown over it) until
 * {@link #closeAt()}, closes and fades away. While open anyone can go through it, walking in or using it: the WHITE
 * DOOR to WHITE SPACE, the way back to its {@link #destination}. Never saved.
 */
public class WhiteDoorEntity extends Entity {

    public static final int APPEAR_TICKS = 20, OPEN_TICKS = 16, CLOSE_TICKS = 18, FADE_TICKS = 20;

    private static final EntityDataAccessor<Long> APPEAR_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> OPEN_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> CLOSE_AT = SynchedEntityData.defineId(WhiteDoorEntity.class, EntityDataSerializers.LONG);

    /** Where it leads: null for WHITE SPACE, else back out of it to there. */
    @Nullable
    private ResourceKey<Level> destinationLevel;
    private Vec3 destination = Vec3.ZERO;
    private float destinationYaw;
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

    public long appearAt() {
        return entityData.get(APPEAR_AT);
    }

    public long openAt() {
        return entityData.get(OPEN_AT);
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
        if (now == appearAt()) {
            sparkle(level, 40);
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.WHITE_SPACE_RUMBLE.get(), SoundSource.NEUTRAL, 0.5F, 1.3F);
        }
        if (now == openAt()) {
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_OPEN.get(), SoundSource.NEUTRAL, 1, 1);
        }
        if (now == closeAt()) {
            level.playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_CLOSE.get(), SoundSource.NEUTRAL, 1, 1);
        }
        if (now == closeAt() + CLOSE_TICKS) {
            sparkle(level, 30);
        }
        if (now >= closeAt() + CLOSE_TICKS + FADE_TICKS || closeAt() == 0 && tickCount > 20) {
            discard();
            return;
        }
        if (isOpen()) {
            // Walked into: through it.
            AABB doorway = new AABB(front(0.25), front(0.25)).inflate(0.4, 0, 0.4).expandTowards(0, 1.8, 0);
            for (Player player : level.getEntitiesOfClass(Player.class, doorway)) {
                if (player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
                    goThrough(serverPlayer);
                }
            }
        }
    }

    /** White specks over its outline: it comes out of nothing, or goes back to it. */
    private void sparkle(ServerLevel level, int count) {
        level.sendParticles(new DustParticleOptions(new Vector3f(1, 1, 1), 1.2F), getX(), getY() + 1, getZ(), count, 0.3, 0.9, 0.3, 0.02);
    }

    /** Used (right click): through it, while open. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || !isOpen()) {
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
        if (out != null && now - out < 40 || OmoriDefeat.active(player)) {
            return;
        }
        level().playSound(null, getX(), getY() + 1, getZ(), ModSounds.DEFEAT_DOOR_ENTER.get(), SoundSource.NEUTRAL, 1, 1);
        if (destinationLevel == null) {
            WhiteSpace.send(player);
            OmoriDefeat.cameOutOfExit(player);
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
