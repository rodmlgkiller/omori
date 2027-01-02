package com.omori.omorimod.melon.boss;

import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * What the mimic spits: a whole melon, high into the sky, that comes down where the ground is marked, breaks, and throws its
 * PIECES all round, blinding whom they hit with its red; its SEEDS, straight. Reckoned by the server.
 */
public class MelonShot extends Entity {

    public enum Kind {
        WHOLE, PIECE, SEED
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(MelonShot.class, EntityDataSerializers.INT);
    /** Where a whole one comes down; how long it is on its way (ticks). */
    private static final EntityDataAccessor<Vector3f> LANDS = SynchedEntityData.defineId(MelonShot.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> FLIES = SynchedEntityData.defineId(MelonShot.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BROKEN = SynchedEntityData.defineId(MelonShot.class, EntityDataSerializers.BOOLEAN);

    private static final double FALLS = 0.055, PIECE_FALLS = 0.05;
    /**
     * A whole one breaking hits this far round (blocks); what each takes of HEART (the same, all of them: as a hit from afar of any
     * of OMORI's enemies, glitch/GlitchProjectiles); its pieces, how many.
     */
    public static final double BREAKS = 1.9;
    public static final float WHOLE_SHARE = 0.10F, PIECE_SHARE = 0.10F, SEED_SHARE = 0.10F;
    public static final int PIECES = 7;
    /** Its red in the eyes of whoever it hits, so long (ticks). */
    public static final int BLINDS = 68;
    /** Broken, it lies there so long (ticks), fading at the end. */
    public static final int LIES = 80, FADES = 20;
    private static final int LONGEST = 200;
    /** However soon it is set to come down, it is on its way at least so long. */
    private static final int SHORTEST = 4;

    @Nullable
    private MelonMimic by;
    private int brokenAt;
    /** How much faster it falls each tick. */
    private double falls = FALLS;

    public MelonShot(EntityType<? extends MelonShot> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Up into the sky and down there, so long on its way as it comes (ticks): as set, as high, the faster the less it is. */
    static void whole(MelonMimic by, Vec3 from, Vec3 lands, int comes, FoeRules rules) {
        int ticks = Math.max(SHORTEST, rules.warning(BlackSpaceSheets.MELON_SPIT, comes));
        MelonShot shot = make(by, Kind.WHOLE, from);
        shot.entityData.set(LANDS, lands.toVector3f());
        shot.entityData.set(FLIES, ticks);
        shot.falls = ticks == comes ? FALLS : FALLS * comes * comes / (ticks * ticks);
        Vec3 way = lands.subtract(from);
        shot.setDeltaMovement(way.x / ticks, way.y / ticks + shot.falls * (ticks - 1) / 2, way.z / ticks);
        by.level().addFreshEntity(shot);
    }

    static void seed(MelonMimic by, Vec3 from, Vec3 way) {
        MelonShot shot = make(by, Kind.SEED, from);
        shot.setDeltaMovement(way);
        by.level().addFreshEntity(shot);
    }

    private static MelonShot make(MelonMimic by, Kind kind, Vec3 from) {
        MelonShot shot = new MelonShot(MelonEntities.SHOT.get(), by.level());
        shot.by = by;
        shot.entityData.set(KIND, kind.ordinal());
        shot.moveTo(from.x, from.y, from.z);
        return shot;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(LANDS, new Vector3f());
        builder.define(FLIES, 1);
        builder.define(BROKEN, false);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public Vec3 lands() {
        return new Vec3(entityData.get(LANDS));
    }

    /** How much of its way it has done (0 to 1). */
    public float along(float partialTick) {
        return Mth.clamp((tickCount + partialTick) / Math.max(1, entityData.get(FLIES)), 0, 1);
    }

    public boolean broken() {
        return entityData.get(BROKEN);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (BROKEN.equals(key)) {
            brokenAt = tickCount;
        }
    }

    /** Broken: how much of it is still seen. */
    public float left(float partialTick) {
        return !broken() ? 1 : Mth.clamp((LIES - (tickCount + partialTick - brokenAt)) / FADES, 0, 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // (Where the server has it: Entity#lerpTo.)
            return;
        }
        if (by == null || by.isRemoved() && !broken() || tickCount > LONGEST + entityData.get(FLIES)) {
            discard();
            return;
        }
        if (broken()) {
            if (tickCount - brokenAt >= LIES) {
                discard();
            }
            return;
        }
        Vec3 goes = getDeltaMovement();
        setPos(position().add(goes));
        double floor = by.floor();
        switch (kind()) {
            case WHOLE -> {
                setDeltaMovement(goes.add(0, -falls, 0));
                if (tickCount >= entityData.get(FLIES)) {
                    breaks();
                }
            }
            case PIECE -> {
                setDeltaMovement(goes.add(0, -PIECE_FALLS, 0));
                if (level() instanceof ServerLevel level) {
                    level.sendParticles(new DustParticleOptions(MelonMimic.FLESH, 0.9F), getX(), getY() + 0.1, getZ(), 1, 0.05, 0.05, 0.05, 0);
                }
                hits(0.45, PIECE_SHARE * by.rules().power(BlackSpaceSheets.MELON_SPIT), true);
                if (getY() < floor + 0.05) {
                    discard();
                }
            }
            case SEED -> {
                hits(0.4, by.rules().share(BlackSpaceSheets.MELON_SEEDS), false);
                if (getY() < floor + 0.02 || tickCount > 40) {
                    discard();
                }
            }
        }
    }

    private void hits(double wide, float share, boolean blinds) {
        for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
            if (!isRemoved() && by.strikes(player) && player.getBoundingBox().inflate(wide * 0.5).contains(position().add(0, 0.2, 0))) {
                if (player.hurt(damageSources().mobProjectile(this, by), by.damageTo(player, share)) && blinds) {
                    blind(player);
                }
                discard();
            }
        }
    }

    /** Its red all over what that player sees. */
    private void blind(ServerPlayer player) {
        int ticks = by.rules().lasts(BlackSpaceSheets.MELON_SPIT, BLINDS);
        if (ticks > 0) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.MELON_SPLAT, new Vec3(ticks, 0, 0)));
        }
    }

    /** On the ground: broken, its pieces thrown all round. */
    private void breaks() {
        Vec3 at = lands();
        setPos(at);
        setDeltaMovement(Vec3.ZERO);
        entityData.set(BROKEN, true);
        brokenAt = tickCount;
        level().playSound(null, at.x, at.y, at.z, ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 1.6F, 0.85F + random.nextFloat() * 0.3F);
        MelonMimic.juice(this, 34, 0.7);
        for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
            if (by.strikes(player) && player.position().subtract(at).horizontalDistance() < BREAKS && player.getY() - at.y < 2) {
                if (player.hurt(damageSources().mobProjectile(this, by), by.damageTo(player, by.rules().share(BlackSpaceSheets.MELON_SPIT)))) {
                    blind(player);
                }
            }
        }
        double turn = random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < PIECES; i++) {
            double a = turn + i * Math.PI * 2 / PIECES;
            MelonShot piece = make(by, Kind.PIECE, at.add(Math.cos(a) * 0.4, 0.35, Math.sin(a) * 0.4));
            piece.setDeltaMovement(Math.cos(a) * 0.42, 0.3 + random.nextDouble() * 0.08, Math.sin(a) * 0.42);
            level().addFreshEntity(piece);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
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
