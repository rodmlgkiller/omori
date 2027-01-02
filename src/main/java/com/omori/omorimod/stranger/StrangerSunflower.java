package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.StrangerSheets;
import com.omori.omorimod.headspace.StrangerPlayer;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * One of STRANGER's SUNFLOWERS (the user, 2026-12-28): "generara 1-3 girasoles alejados entre si que apuntaran al
 * objetivo y le dispararan ocasionalmente petalos, duraran 40 segundos antes de enterrarse de nuevo, y un golpe cargado
 * los cortara rompiendolos, la version seca de estos estara mas oscurecida y lo que hara es que cada 3 segundos se
 * agitara dejando caer little ones".
 * <p>
 * It is at the floor and ages by the world's time: rising, standing (its head after whoever of OMORI's is nearest),
 * sinking back; or cut, its head falling. Fresh, it draws its head back and shoots three petals ({@link StrangerPetal});
 * dried, it shoots nothing: still for its first seconds ({@link #DRY_WAKES}), then it shakes and little ones
 * ({@link StrangerLittleOne}) drop out of its head. The fight's own tick moves it on the server
 * ({@link SunflowerPatch#tick}). Drawn by client/stranger/SunflowerRenderer.
 */
public final class StrangerSunflower extends Entity {

    /** Ticks: rising out of the floor; standing (the user's 40 seconds); sinking back; its pieces lying once cut. */
    public static final int RISES = 24, STANDS = 800, SINKS = 30, FALLS = 40;
    /** Ticks: its head drawn back before its petals; before its first shot; between one shot and the next; and more. */
    public static final int WINDUP = 14, FIRST_SHOT = 30, SHOOTS_EVERY = 70, SHOOTS_MORE = 30;
    /** A shot's petals, and the ticks between one and the next. */
    public static final int PETALS = 3, PETAL_GAP = 4;
    /**
     * Dried, ticks: from its coming up till it does anything, its first shake then (the user's "no hagan nada los primeros
     * 8 segundos de aparecer"); between shakes (the user's 3 seconds); a shake; its little ones dropping in it.
     */
    public static final int DRY_WAKES = 160, SHAKES_EVERY = 60, SHAKE = 16, DROPS_AT = 10;
    /** Little ones a shake drops (1 to this). */
    public static final int DROPS = 2;
    /** Blocks: its head's middle over the floor; its head's half width. */
    public static final float HEAD = 2.25F, HEAD_HALF = 0.8F;
    /** The charge of a hit that cuts it (the user's "un golpe cargado"). */
    public static final float CHARGED = 0.9F;
    /** Degrees its head turns a tick. */
    private static final float TURNS = 6;

    private static final EntityDataAccessor<Boolean> DRY = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.BOOLEAN);
    /**
     * The world's time as it came up: its {@link #age} counts from it on both sides alike (a client's own ticks run ahead
     * of the server's when the server lags, or start over as it comes back into view).
     */
    private static final EntityDataAccessor<Long> BORN = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.LONG);
    /** The age it starts going back in at; the age it was cut at (MAX_VALUE: not cut); the way its head falls then (degrees). */
    private static final EntityDataAccessor<Integer> SINKS_AT = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CUT_AT = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> FALL_YAW = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.FLOAT);
    /** The age its last shot's drawing back (or its last shake) began at. */
    private static final EntityDataAccessor<Integer> ACT_AT = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.INT);
    /** Where its head looks. */
    private static final EntityDataAccessor<Float> LOOK_YAW = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LOOK_PITCH = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.FLOAT);
    /** The ticks of its last shot's drawing back. */
    private static final EntityDataAccessor<Integer> DRAWS = SynchedEntityData.defineId(StrangerSunflower.class, EntityDataSerializers.INT);

    /** Client: the event of a hit that did not cut it (it sways). */
    private static final byte SWAYS = 61;

    @Nullable
    private StrangerPlayer owner;
    private float charge = 1;
    /** The ages it first does anything at, and its next act. */
    private int wakes = RISES, nextAct;
    private boolean risen;
    /** (For the tests: what it shoots at with no one of the fight about.) */
    @Nullable
    private Vec3 lure;
    /** For tests: what it has done. */
    private int shot, dropped, shakes;
    /** Client: its head as drawn (turning after where it looks), and when it was last struck. */
    public float headYaw, headPitch, headYawO, headPitchO;
    private boolean looked, strewn;
    public int swayedAt = -100;

    public StrangerSunflower(EntityType<? extends StrangerSunflower> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** One of {@code owner}'s there, its head first turned {@code yaw}, dried or not. */
    static StrangerSunflower at(StrangerPlayer owner, Vec3 at, float yaw, boolean dry) {
        ServerLevel level = owner.serverLevel();
        FoeRules rules = StrangerFight.rules();
        StrangerSunflower flower = StrangerEntities.SUNFLOWER.get().create(level);
        flower.owner = owner;
        flower.entityData.set(DRY, dry);
        flower.entityData.set(BORN, level.getGameTime());
        flower.entityData.set(LOOK_YAW, yaw);
        flower.entityData.set(LOOK_PITCH, dry ? 35F : 0F);
        flower.wakes = dry ? Math.max(RISES, rules.wait(DRY_WAKES)) : RISES;
        flower.nextAct = dry ? flower.wakes + level.random.nextInt(20) : RISES + rules.wait(FIRST_SHOT + level.random.nextInt(30));
        // (Dried, it stands at least till it has shaken once: its LITTLE ONES come of that.)
        int sinks = RISES + rules.lasts(StrangerSheets.SUNFLOWERS, STANDS);
        flower.entityData.set(SINKS_AT, dry ? Math.max(sinks, flower.nextAct + SHAKE) : sinks);
        flower.moveTo(at.x, at.y, at.z, yaw, 0);
        level.addFreshEntity(flower);
        return flower;
    }

    public boolean dry() {
        return entityData.get(DRY);
    }

    /** Ticks since it came up (the world's). */
    public int age() {
        return (int) (level().getGameTime() - entityData.get(BORN));
    }

    public int sinksAt() {
        return entityData.get(SINKS_AT);
    }

    public int cutAt() {
        return entityData.get(CUT_AT);
    }

    /** Cut through (from the blow on: it is seen falling from {@link #cutAt()}). */
    public boolean cut() {
        return cutAt() != Integer.MAX_VALUE;
    }

    public float fallYaw() {
        return entityData.get(FALL_YAW);
    }

    public int actAt() {
        return entityData.get(ACT_AT);
    }

    /** How long it draws its head back before its petals (ticks). */
    public int draws() {
        return entityData.get(DRAWS);
    }

    public float lookYaw() {
        return entityData.get(LOOK_YAW);
    }

    public float lookPitch() {
        return entityData.get(LOOK_PITCH);
    }

    public int shotForTests() {
        return shot;
    }

    /** For tests: its shakes, and the little ones it has dropped. */
    public int[] shakesForTests() {
        return new int[]{shakes, dropped};
    }

    /** How far out of the floor it is (0 to 1), {@code partial} into this tick. */
    public float out(float partial) {
        float age = age() + partial;
        return Mth.clamp(Math.min(age / RISES, 1 - (age - sinksAt()) / SINKS), 0, 1);
    }

    /** Whether it stands: out enough to be struck, not cut. */
    public boolean stands() {
        return out(0) > 0.45F && !cut();
    }

    /** Going back into the floor now (the clash, or the fight over). */
    public void sink() {
        if (sinksAt() > age() && !cut()) {
            entityData.set(SINKS_AT, Math.max(age(), 0));
        }
    }

    /** Which way its head looks, as a unit vector (its yaw and pitch as given). */
    public static Vec3 way(float yaw, float pitch) {
        return Vec3.directionFromRotation(pitch, yaw);
    }

    /** The middle of its head's face now (the server's own look). */
    public Vec3 face() {
        return position().add(0, HEAD, 0).add(way(lookYaw(), lookPitch()).scale(0.22));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DRY, false);
        builder.define(BORN, 0L);
        builder.define(SINKS_AT, RISES + STANDS);
        builder.define(CUT_AT, Integer.MAX_VALUE);
        builder.define(FALL_YAW, 0F);
        builder.define(ACT_AT, -1000);
        builder.define(LOOK_YAW, 0F);
        builder.define(LOOK_PITCH, 0F);
        builder.define(DRAWS, WINDUP);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            turnHead();
            particles();
        }
    }

    /**
     * Its turn of the server, from the fight's own ({@link SunflowerPatch#tick}), so it goes on even where the game is not
     * ticking that corner of the stage just then.
     */
    void serve(ServerLevel level) {
        if (!risen) {
            risen = true;
            sound(level, SoundEvents.ROOTED_DIRT_BREAK, 0.9F, 0.7F);
            sound(level, "blackspace.se.se_tree_rustle", 0.8F, dry() ? 0.6F : 1.3F);
        }
        int age = age();
        if (age == sinksAt() && !cut()) {
            sound(level, SoundEvents.GRAVEL_BREAK, 0.6F, 0.6F);
        }
        if (age >= sinksAt() + SINKS && !cut() || cut() && age >= cutAt() + FALLS) {
            discard();
            return;
        }
        if (owner == null || owner.isRemoved()) {
            discard();
            return;
        }
        // (Dried, it does nothing at first, not so much as turn its head.)
        if (cut() || age < wakes || age >= sinksAt()) {
            return;
        }
        List<ServerPlayer> targets = StrangerFight.fighters(level).stream().filter(p -> !p.isCreative()).toList();
        ServerPlayer target = targets.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(this))).orElse(null);
        // (At its body, a little over its middle: a moving one steps out of it.)
        Vec3 aim = target != null ? target.position().add(0, target.getBbHeight() * 0.6, 0) : lure;
        if (aim != null) {
            turn(target != null ? target.getEyePosition() : aim);
        }
        if (dry()) {
            shake(level);
        } else if (aim != null) {
            shoot(level, aim);
        }
    }

    public void lureForTests(@Nullable Vec3 at) {
        lure = at;
    }

    /** Its head after that place, a little at a time (dried, it droops: it looks down on it at most). */
    private void turn(Vec3 at) {
        Vec3 to = at.subtract(position().add(0, HEAD, 0));
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance()));
        if (dry()) {
            pitch = Mth.clamp(pitch + 25, 25, 50);
        }
        float y = lookYaw() + Mth.clamp(Mth.wrapDegrees(yaw - lookYaw()), -TURNS, TURNS);
        float p = lookPitch() + Mth.clamp(Mth.clamp(pitch, -60, 60) - lookPitch(), -TURNS, TURNS);
        if (Math.abs(Mth.wrapDegrees(y - lookYaw())) > 0.4F) {
            entityData.set(LOOK_YAW, y);
        }
        if (Math.abs(p - lookPitch()) > 0.4F) {
            entityData.set(LOOK_PITCH, p);
        }
    }

    /** Fresh: its head drawn back, then its petals at it one after another, then a while till the next. */
    private void shoot(ServerLevel level, Vec3 aim) {
        int age = age(), since = age - actAt();
        if (age >= nextAct && since > draws() + PETALS * PETAL_GAP) {
            FoeRules rules = StrangerFight.rules();
            entityData.set(ACT_AT, age);
            // (A tick of it at the least: its petals are counted from the next one on.)
            entityData.set(DRAWS, Math.max(1, rules.warning(StrangerSheets.SUNFLOWERS, WINDUP)));
            nextAct = age + rules.wait(SHOOTS_EVERY + random.nextInt(SHOOTS_MORE));
            sound(level, SoundEvents.BAMBOO_WOOD_HIT, 0.9F, 0.6F);
            sound(level, "blackspace.se.se_tree_rustle", 0.45F, 1.8F);
            return;
        }
        int fired = since - draws();
        if (fired >= 0 && fired < PETALS * PETAL_GAP && fired % PETAL_GAP == 0) {
            Vec3 from = face().add(way(lookYaw(), lookPitch()).scale(0.25))
                    .add((random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5, (random.nextDouble() - 0.5) * 0.5);
            StrangerFight.sunflowers().shoot(owner, from, aim.subtract(from));
            shot++;
            sound(level, SoundEvents.SNOWBALL_THROW, 0.9F, 1.5F + random.nextFloat() * 0.3F);
        }
    }

    /** Dried: it shakes, and little ones drop out of its head. */
    private void shake(ServerLevel level) {
        int age = age();
        if (age >= nextAct) {
            FoeRules rules = StrangerFight.rules();
            if (!StrangerFight.does(StrangerSheets.LITTLE_ONES)) {
                nextAct = age + SHAKES_EVERY;
                return;
            }
            entityData.set(ACT_AT, age);
            nextAct = age + Math.max(SHAKE, rules.wait(StrangerSheets.LITTLE_ONES, SHAKES_EVERY));
            shakes++;
            sound(level, SoundEvents.SKELETON_STEP, 1.0F, 0.6F);
            sound(level, "blackspace.se.se_tree_rustle", 1.0F, 0.6F);
        }
        int since = age - actAt();
        if (since == 5) {
            sound(level, SoundEvents.SKELETON_STEP, 1.0F, 0.8F);
        }
        if (since > 0 && since < SHAKE && since % 4 == 0) {
            Vec3 at = face();
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACK_WOOL.defaultBlockState()), at.x, at.y, at.z,
                    5, 0.3, 0.3, 0.3, 0.05);
        }
        if (since == DROPS_AT) {
            int count = StrangerFight.rules().many(StrangerSheets.LITTLE_ONES, 1 + random.nextInt(DROPS));
            for (int i = 0; i < count; i++) {
                if (StrangerFight.sunflowers().drop(owner, face())) {
                    dropped++;
                }
            }
        }
    }

    /** Client: its head turns to where it looks, smoothed. */
    private void turnHead() {
        if (!looked) {
            headYaw = lookYaw();
            headPitch = lookPitch();
            looked = true;
        }
        headYawO = headYaw;
        headPitchO = headPitch;
        headYaw += Mth.wrapDegrees(lookYaw() - headYaw) * 0.5F;
        headPitch += (lookPitch() - headPitch) * 0.5F;
    }

    /** Client: dirt as it comes out and goes back in; petals as it is cut. */
    private void particles() {
        int age = age();
        boolean moving = age < RISES || age >= sinksAt() && age < sinksAt() + SINKS;
        if (moving) {
            StrangerDust.burst(level(), getX(), getY() + 0.04, getZ(), 0.35, 3);
        }
        if (cut() && age >= cutAt() && !strewn) {
            strewn = true;
            // (Its petals knocked loose: bits of their colour falling about the floor.)
            var petals = new BlockParticleOption(ParticleTypes.BLOCK,
                    (dry() ? Blocks.BLACK_WOOL : Blocks.YELLOW_WOOL).defaultBlockState());
            for (int i = 0; i < 30; i++) {
                double x = random.nextDouble() - 0.5, y = random.nextDouble() - 0.5, z = random.nextDouble() - 0.5;
                level().addParticle(petals, getX() + x * 1.1, getY() + HEAD + y * 0.8, getZ() + z * 1.1, x * 3, 1.5 + y * 2, z * 3);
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

    /** (Its head and petals wider than its box: drawn while any of them may be seen.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5, 0.6, 1.5);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player player) || player instanceof StrangerPlayer || !stands()) {
            return false;
        }
        if (!(level() instanceof ServerLevel level)) {
            return true;
        }
        float hit = charge;
        charge = 1;
        if (hit < CHARGED) {
            // (Too weak a blow: it only sways.)
            level.broadcastEntityEvent(this, SWAYS);
            sound(level, SoundEvents.CROP_BREAK, 0.6F, 1.3F);
            return true;
        }
        Vec3 away = position().subtract(player.position());
        cut(level, (float) Math.toDegrees(Math.atan2(-away.x, away.z)));
        return true;
    }

    /** Cut through: its head falls {@code yaw}-ward, its petals fly. */
    public void cut(ServerLevel level, float yaw) {
        if (cut() || isRemoved()) {
            return;
        }
        entityData.set(FALL_YAW, yaw);
        entityData.set(CUT_AT, age() + 1);
        double y = getY() + HEAD * 0.45;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, (dry() ? Blocks.BLACK_WOOL : Blocks.SUNFLOWER).defaultBlockState()),
                getX(), y, getZ(), 40, 0.2, 0.3, 0.2, 0.15);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, getX(), y, getZ(), 1, 0, 0, 0, 0);
        sound(level, SoundEvents.SHEEP_SHEAR, 1.0F, 0.9F);
        sound(level, SoundEvents.CROP_BREAK, 1.2F, 0.6F);
        sound(level, SoundEvents.WOOL_BREAK, 1.0F, 0.6F);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == SWAYS) {
            swayedAt = tickCount;
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void sound(ServerLevel level, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, getX(), getY() + 1.5, getZ(), sound, SoundSource.HOSTILE, volume, pitch);
    }

    private void sound(ServerLevel level, String id, float volume, float pitch) {
        sound(level, SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id)), volume, pitch);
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
