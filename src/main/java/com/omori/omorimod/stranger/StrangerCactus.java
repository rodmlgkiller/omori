package com.omori.omorimod.stranger;

import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.skill.OmoriDamageTypes;
import net.minecraft.core.particles.BlockParticleOption;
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
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One of STRANGER's CACTUS (the user, 2026-12-27): "llenar el estadio de cactus prioritariamente rodeando a stranger para
 * cubrirlo [...] modelo de cubos con spinas [...] sprite de 1 cara, puede haberlos con flor o sin flor de diferentes
 * patrones y tamaños, los cactus saldran de espacios del suelo previamente marcados con rojo, desenterrandose con
 * particulas de tierra, estos haran daño de contacto y empujaran ligeramente [...] despues de 20-30 segundos [...] se
 * comienzan a enterrar solos y desaparecen, golpear con el click los cactus los daña proporcionalmente a lo cargado
 * [...] de 3 golpes completamente cargados se romperan [...] pincharse con un cactus dara 5 segundos [...] sangrado"; later
 * the same day: "que los cactuses aguanten 2 golpes cargados en vez de 3".
 * <p>
 * It is at the floor, ages by its own ticks: marked (red, on the boards), rising out of them, standing, sinking back.
 * Drawn by client/stranger/CactusRenderer out of its shape, size and flower.
 */
public final class StrangerCactus extends Entity {

    /** Ticks: coming up out of the floor; going back into it. */
    public static final int RISES = 12, SINKS = 24;
    /** Fully charged hits that break it. */
    public static final float BREAKS = 2;
    /** How long a push from it lasts before another (ticks). */
    private static final int PUSH_EVERY = 8;

    /** Its shapes (which of them: CactusRenderer). */
    public static final int COLUMN = 0, ARM = 1, ARMS = 2, BARREL = 3, CLUSTER = 4, SHAPES = 5;
    /** A flower's colour (CactusRenderer), or 0 with none. */
    public static final int FLOWERS = 4;

    private static final EntityDataAccessor<Integer> SHAPE = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLOWER = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.FLOAT);
    /** Ticks marked on the floor before it comes up; the age it starts going back in at. */
    private static final EntityDataAccessor<Integer> MARKED = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SINKS_AT = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.INT);
    /** Hits it has taken, out of {@link #BREAKS}. */
    private static final EntityDataAccessor<Float> CUT = SynchedEntityData.defineId(StrangerCactus.class, EntityDataSerializers.FLOAT);

    /** Whose it is (its hits are STRANGER's). */
    @Nullable
    private StrangerPlayer owner;
    /** The charge of the hit coming (AttackEntityEvent, before the hit: the attack's charge is gone by then). */
    private float charge = 1;
    private final Map<UUID, Integer> pushed = new HashMap<>();
    /** Client: when it was last seen to be cut (its age then), for its shake. */
    public int shookAt = -100;
    private float seenCut;

    public StrangerCactus(EntityType<? extends StrangerCactus> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** One there, marked {@code marked} ticks, then standing {@code stands} ticks. */
    public static StrangerCactus at(StrangerPlayer owner, Vec3 at, int marked, int stands) {
        ServerLevel level = owner.serverLevel();
        StrangerCactus cactus = StrangerEntities.CACTUS.get().create(level);
        RandomSource random = level.random;
        int shape = random.nextInt(SHAPES);
        cactus.owner = owner;
        cactus.entityData.set(SHAPE, shape);
        cactus.entityData.set(SIZE, 0.85F + random.nextFloat() * 0.4F);
        cactus.entityData.set(FLOWER, random.nextInt(FLOWERS + 1));
        cactus.entityData.set(MARKED, marked);
        cactus.entityData.set(SINKS_AT, marked + RISES + stands);
        cactus.moveTo(at.x, at.y, at.z, random.nextInt(4) * 90, 0);
        cactus.refreshDimensions();
        level.addFreshEntity(cactus);
        return cactus;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SHAPE, COLUMN);
        builder.define(FLOWER, 0);
        builder.define(SIZE, 1F);
        builder.define(MARKED, 20);
        builder.define(SINKS_AT, 400);
        builder.define(CUT, 0F);
    }

    public int shape() {
        return entityData.get(SHAPE);
    }

    public int flower() {
        return entityData.get(FLOWER);
    }

    public float size() {
        return entityData.get(SIZE);
    }

    public int marked() {
        return entityData.get(MARKED);
    }

    public int sinksAt() {
        return entityData.get(SINKS_AT);
    }

    public float cut() {
        return entityData.get(CUT);
    }

    /** How far out of the floor it is (0 to 1), {@code partial} into this tick. */
    public float out(float partial) {
        float age = tickCount + partial;
        float up = (age - marked()) / RISES, down = (age - sinksAt()) / SINKS;
        return Mth.clamp(Math.min(up, 1 - down), 0, 1);
    }

    /** Whether it is out enough to prick and be struck. */
    public boolean stands() {
        return out(0) > 0.4F;
    }

    /** Going back into the floor now (the fight over). */
    public void sink() {
        if (sinksAt() > tickCount) {
            entityData.set(SINKS_AT, Math.max(tickCount, marked()));
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        float size = size();
        return switch (shape()) {
            case ARM -> EntityDimensions.fixed(0.9F * size, 1.7F * size);
            case ARMS -> EntityDimensions.fixed(1.0F * size, 2.0F * size);
            case BARREL -> EntityDimensions.fixed(0.8F * size, 0.75F * size);
            case CLUSTER -> EntityDimensions.fixed(0.9F * size, 1.0F * size);
            default -> EntityDimensions.fixed(0.6F * size, 1.45F * size);
        };
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (SHAPE.equals(accessor) || SIZE.equals(accessor)) {
            refreshDimensions();
        }
        if (CUT.equals(accessor) && level().isClientSide) {
            if (cut() > seenCut) {
                shookAt = tickCount;
            }
            seenCut = cut();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel level) {
            if (tickCount == marked()) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 0.7F, 0.6F + random.nextFloat() * 0.2F);
            } else if (tickCount == sinksAt()) {
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.GRAVEL_BREAK, SoundSource.HOSTILE, 0.5F, 0.6F);
            }
            if (tickCount >= sinksAt() + SINKS) {
                discard();
                return;
            }
            if (stands()) {
                for (ServerPlayer player : level.players()) {
                    if (!player.isFakePlayer() && player.isAlive() && !player.isSpectator() && player.getBoundingBox().intersects(getBoundingBox().inflate(0.05))) {
                        prick(level, player);
                    }
                }
            }
        } else {
            particles();
        }
    }

    /** Touched: it pricks (and it bleeds, 5 s) and pushes away. */
    private void prick(ServerLevel level, ServerPlayer player) {
        Vec3 away = player.position().subtract(position()).multiply(1, 0, 1);
        away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, random.nextInt(360)) : away.normalize();
        Integer last = pushed.get(player.getUUID());
        if (last == null || tickCount - last >= PUSH_EVERY) {
            pushed.put(player.getUUID(), tickCount);
            player.setDeltaMovement(away.x * 0.32, 0.12, away.z * 0.32);
            player.hurtMarked = true;
        }
        if (player.hurt(OmoriDamageTypes.cactus(this, owner), StrangerFight.hitOn(player, StrangerFight.CACTUS))) {
            StrangerFight.bleed(player, owner);
            level.playSound(null, player.getX(), player.getY() + 0.5, player.getZ(), SoundEvents.THORNS_HIT, SoundSource.HOSTILE, 0.8F, 1.1F);
            level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, player.getX(), player.getY() + 1, player.getZ(), 3, 0.2, 0.3, 0.2, 0.05);
        }
    }

    /** Client: dirt thrown up as it comes out and goes back; red over where it will come. */
    private void particles() {
        int age = tickCount, marked = marked(), sinks = sinksAt();
        double w = getBbWidth();
        if (age < marked && age % 3 == 0) {
            level().addParticle(new DustParticleOptions(new Vector3f(0.85F, 0.05F, 0.08F), 1.1F),
                    getX() + (random.nextDouble() - 0.5) * w, getY() + 0.1, getZ() + (random.nextDouble() - 0.5) * w, 0, 0.02, 0);
        }
        boolean moving = age >= marked && age < marked + RISES || age >= sinks && age < sinks + SINKS;
        if (moving) {
            BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState());
            for (int i = 0; i < 4; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = w * 0.45 + random.nextDouble() * 0.2;
                level().addParticle(dirt, getX() + Math.cos(a) * r, getY() + 0.05, getZ() + Math.sin(a) * r,
                        Math.cos(a) * 0.6, 1.2 + random.nextDouble(), Math.sin(a) * 0.6);
            }
        }
    }

    // ---------------------------------------------------------------- struck

    /** The charge of the attack on it coming now (StrangerFight, on AttackEntityEvent). */
    void charged(float charge) {
        this.charge = charge;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && stands();
    }

    @Override
    public boolean isAttackable() {
        return stands();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player player) || player instanceof StrangerPlayer || !stands()) {
            return false;
        }
        if (!(level() instanceof ServerLevel level)) {
            return true;
        }
        float hit = charge >= 0.95F ? 1 : Mth.clamp(charge, 0, 1);
        charge = 1;
        cut(level, hit);
        return true;
    }

    /** {@code hit} hits' worth taken: broken once it has had {@link #BREAKS}. */
    public void cut(ServerLevel level, float hit) {
        if (isRemoved()) {
            return;
        }
        float cut = cut() + hit;
        entityData.set(CUT, cut);
        BlockParticleOption chips = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CACTUS.defaultBlockState());
        double y = getY() + getBbHeight() * 0.55;
        level.sendParticles(chips, getX(), y, getZ(), 6 + Math.round(10 * hit), getBbWidth() * 0.3, getBbHeight() * 0.2, getBbWidth() * 0.3, 0.1);
        level.playSound(null, getX(), getY() + 0.5, getZ(), SoundEvents.WOOL_HIT, SoundSource.HOSTILE, 1.0F, 0.7F);
        level.playSound(null, getX(), getY() + 0.5, getZ(), SoundEvents.CROP_BREAK, SoundSource.HOSTILE, 0.8F, 0.7F + 0.1F * cut);
        if (cut >= BREAKS - 0.001F) {
            level.sendParticles(chips, getX(), getY() + getBbHeight() * 0.4, getZ(), 60, getBbWidth() * 0.35, getBbHeight() * 0.3, getBbWidth() * 0.35, 0.18);
            if (flower() > 0) {
                Vector3f colour = petal(flower());
                level.sendParticles(new DustParticleOptions(colour, 1.2F), getX(), getY() + getBbHeight(), getZ(), 20, 0.25, 0.15, 0.25, 0.05);
            }
            level.playSound(null, getX(), getY() + 0.5, getZ(), SoundEvents.WOOL_BREAK, SoundSource.HOSTILE, 1.2F, 0.6F);
            discard();
        }
    }

    /** A flower's colour (1 to {@link #FLOWERS}), ours. */
    public static Vector3f petal(int flower) {
        return switch (flower) {
            case 1 -> new Vector3f(0.93F, 0.45F, 0.62F);
            case 2 -> new Vector3f(0.94F, 0.92F, 0.86F);
            case 3 -> new Vector3f(0.82F, 0.12F, 0.14F);
            default -> new Vector3f(0.72F, 0.52F, 0.88F);
        };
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
