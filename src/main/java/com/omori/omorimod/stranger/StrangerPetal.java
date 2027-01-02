package com.omori.omorimod.stranger;

import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * A petal shot by one of STRANGER's sunflowers ({@link StrangerSunflower}): straight and quick, hurting the first of
 * OMORI's it meets, gone against a wall or after a while. Drawn by client/stranger/PetalRenderer.
 */
public final class StrangerPetal extends Entity {

    /** Blocks a tick; ticks it flies at most. */
    public static final double SPEED = 0.6;
    public static final int LIVES = 40;

    private static final EntityDataAccessor<Vector3f> VELOCITY = SynchedEntityData.defineId(StrangerPetal.class, EntityDataSerializers.VECTOR3);
    /** The world's time as it was shot: it flies its {@link #LIVES} ticks of that, on both sides alike. */
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(StrangerPetal.class, EntityDataSerializers.LONG);

    @Nullable
    private StrangerPlayer owner;

    public StrangerPetal(EntityType<? extends StrangerPetal> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** One of {@code owner}'s from there that way (flown by {@link SunflowerPatch#tick}). */
    static StrangerPetal shoot(StrangerPlayer owner, Vec3 from, Vec3 way) {
        ServerLevel level = owner.serverLevel();
        StrangerPetal petal = StrangerEntities.PETAL.get().create(level);
        petal.owner = owner;
        Vec3 v = way.lengthSqr() < 1e-4 ? Vec3.ZERO : way.normalize().scale(SPEED);
        petal.entityData.set(VELOCITY, v.toVector3f());
        petal.entityData.set(BORN, level.getGameTime());
        petal.moveTo(from.x, from.y - 0.125, from.z, 0, 0);
        level.addFreshEntity(petal);
        return petal;
    }

    /** Ticks since it was shot (the world's). */
    public int age() {
        return (int) (level().getGameTime() - entityData.get(BORN));
    }

    public Vec3 velocity() {
        return new Vec3(entityData.get(VELOCITY));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(VELOCITY, new Vector3f());
        builder.define(BORN, 0L);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Vec3 v = velocity();
            setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
            // (A trail of its pollen.)
            level().addParticle(new DustParticleOptions(new Vector3f(0.98F, 0.78F, 0.16F), 0.7F), getX() - v.x, getY() + 0.12 - v.y,
                    getZ() - v.z, 0, 0, 0);
        }
    }

    /** Its turn of the server, from the fight's own, as its sunflower's. */
    void fly(ServerLevel level) {
        Vec3 v = velocity();
        setPos(getX() + v.x, getY() + v.y, getZ() + v.z);
        if (age() >= LIVES || !level.noCollision(this, getBoundingBox().deflate(0.05))) {
            discard();
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.isFakePlayer() || !player.isAlive() || player.isSpectator() || player.isCreative()
                    || !player.getBoundingBox().inflate(0.1).intersects(getBoundingBox().expandTowards(v.scale(-1)))
                    || !StrangerFight.strikes(player)) {
                continue;
            }
            if (player.hurt(OmoriDamageTypes.petal(this, owner), StrangerFight.hitOf(StrangerSheets.SUNFLOWERS, player, StrangerFight.PETAL))) {
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 1, 0.2, 0.3, 0.2, 0.05);
            }
            level.playSound(null, player.getX(), player.getY() + 1, player.getZ(), SoundEvents.PINK_PETALS_HIT, SoundSource.HOSTILE, 1.0F, 1.4F);
            discard();
            return;
        }
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 64 * 64;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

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
}
