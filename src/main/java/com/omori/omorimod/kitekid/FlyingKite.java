package com.omori.omorimod.kitekid;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.KiteSheets;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.network.ShakePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * One of KITE KID's kites (KiteKidFight): KID'S KITE (OMORI's, its battle drawing) or a glitched copy of it he calls out
 * of the air. They fly, through anything, round whoever they are after, and now and then:
 * <ul>
 *     <li>ATTACK, a dive: it stops still in the air, shaking, its eyes flashing (and a screech); then down at where its
 *     target was, straight, and back up;</li>
 *     <li>FLY (KID'S KITE's): up out of sight (OMORI's FLY); a shadow on the ground follows its target a while, then
 *     stays put, ringed red; then it comes down there (FLY 2: whoever is in it hit, the screen shaking) and lies on the
 *     ground a moment before flying up again.</li>
 * </ul>
 * KID'S KITE starts out on its string, out over the drop beyond KITE KID, untouchable, until he turns round. Theirs
 * are his: beaten, they give nothing. Of each of those, what the settings of OMORI's enemies say (foe/book/KiteSheets,
 * omori-foes.toml).
 */
public class FlyingKite extends OmoriFoe {

    public enum Move {
        /** On KITE KID's string, out over the drop. */
        TETHERED,
        /** Round its target, up in the air. */
        CIRCLE,
        SWOOP_AIM, SWOOP, CLIMB,
        /** FLY: up out of sight; its shadow following; staying put; coming down; lying there. */
        FLY_UP, SHADOW, LOCK, SLAM, GROUNDED
    }

    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.INT);
    /** Where its shadow is (FLY): x, y (the ground's top), z. */
    private static final EntityDataAccessor<Float> SHADOW_X = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SHADOW_Y = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> SHADOW_Z = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.FLOAT);
    /** KITE KID, whose string it is on (TETHERED), or -1. */
    private static final EntityDataAccessor<Integer> TETHER = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.INT);
    /** How long its shadow follows, as set (SHADOW). */
    private static final EntityDataAccessor<Integer> FOLLOWS = SynchedEntityData.defineId(FlyingKite.class, EntityDataSerializers.INT);

    /** Shares of an OMORI's HEART: its dive (its kind's), FLY 2 coming down on it. */
    public static final float SLAM_SHARE = 0.2F;
    /** How far round FLY 2's landing it hits (blocks, across); how high over its target it waits, out of sight. */
    public static final double SLAM_RADIUS = 2.8, FLY_HEIGHT = 16;
    /**
     * In ticks: still in the air before it dives; back up after that; FLY: going up, its shadow following, staying put, lying on
     * the ground; the while it only flies round between those (and up to so many more).
     */
    public static final int AIMS = 14, GLITCHED_AIMS = 10, CLIMBS = 14, GOES_UP = 18, SHADOW_TICKS = 40, LOCK_TICKS = 16, GROUNDED_TICKS = 34,
            REST = 50, GLITCHED_REST = 40, REST_MORE = 30;
    /** ...and as it comes out; as its string snaps. */
    private static final int FIRST = 40, LET_GO = 30;
    private static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);
    /** For tests: what KID'S KITE does next (null: as it picks); whether they only do what they are told to. */
    @Nullable
    public static Move forceForTests;
    public static boolean holdForTests;

    private final KiteKidKind kind;
    private int moveTicks, cooldown = FIRST;
    /** Whether the last it did was FLY. */
    private boolean flew;
    private float circleAngle;
    private Vec3 swoopTo = Vec3.ZERO, swoopWay = Vec3.ZERO;
    private boolean swoopHit;
    @Nullable
    private Vec3 tetherAt;
    /** When its move last changed (the client's tickCount). */
    private int moveSince;

    public FlyingKite(EntityType<? extends FlyingKite> type, Level level, KiteKidKind kind) {
        super(type, level);
        this.kind = kind;
        xpReward = 0;
        setNoGravity(true);
        setPersistenceRequired();
        circleAngle = random.nextFloat() * Mth.TWO_PI;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 40).add(Attributes.FLYING_SPEED, 0.6);
    }

    public KiteKidKind kind() {
        return kind;
    }

    @Override
    public FoeKind foeKind() {
        return kind;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, Move.CIRCLE.ordinal());
        builder.define(SHADOW_X, 0F);
        builder.define(SHADOW_Y, 0F);
        builder.define(SHADOW_Z, 0F);
        builder.define(TETHER, -1);
        builder.define(FOLLOWS, SHADOW_TICKS);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!level().isClientSide) {
            cooldown = rules().waitBasic(FIRST);
        }
    }

    public Move move() {
        return Move.values()[Mth.clamp(entityData.get(MOVE), 0, Move.values().length - 1)];
    }

    private void setMove(Move move) {
        entityData.set(MOVE, move.ordinal());
        moveTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOVE.equals(key)) {
            moveSince = tickCount;
        }
    }

    /** Client: ticks since its move last changed. */
    public int moveAge() {
        return tickCount - moveSince;
    }

    /** Client: how much of the time its shadow follows has gone by (0..1). */
    public float shadowSet(float partialTick) {
        return Math.min(1, Pace.age(moveAge() + partialTick, SHADOW_TICKS, entityData.get(FOLLOWS)) / SHADOW_TICKS);
    }

    public Vec3 shadow() {
        return new Vec3(entityData.get(SHADOW_X), entityData.get(SHADOW_Y), entityData.get(SHADOW_Z));
    }

    /** KITE KID's id while it is on his string, else -1. */
    public int tether() {
        return entityData.get(TETHER);
    }

    /** On {@code kid}'s string, out over the drop at {@code at}, untouchable. */
    void tie(KiteKidEntity kid, Vec3 at) {
        entityData.set(TETHER, kid.getId());
        tetherAt = at;
        setMove(Move.TETHERED);
        setInvulnerable(true);
    }

    /** Its string snapped (KITE KID turned round): after them with him. */
    void letGo() {
        entityData.set(TETHER, -1);
        tetherAt = null;
        setInvulnerable(false);
        setMove(Move.CIRCLE);
        cooldown = rules().waitBasic(LET_GO);
    }

    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FlyGoal());
    }

    @Override
    protected void addAttackGoals() {
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean givesNothing() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerable() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && level() instanceof ServerLevel level && source.getEntity() instanceof Player player) {
            // (Whoever hurts a kite of his, it is him they have to do with.)
            KiteKidEntity kid = KiteKidFight.kid(level);
            if (kid != null) {
                kid.provoked(player);
            }
        }
        return hurt;
    }

    @Override
    public void tick() {
        // Through anything, as a kite in the wind (and the ghosts): never stuck in the island's trees.
        noPhysics = true;
        super.tick();
        noPhysics = false;
        setNoGravity(true);
    }

    // ---------------------------------------------------------------- flying

    /** Whom it goes after: KITE KID's fighters, the nearest (of those it has to do with too, as set). */
    @Nullable
    private LivingEntity target() {
        if (!(level() instanceof ServerLevel level)) {
            return null;
        }
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : KiteKidFight.fighters(level)) {
            double d = distanceToSqr(player);
            if (d < best && after(player)) {
                best = d;
                nearest = player;
            }
        }
        return nearest;
    }

    private final class FlyGoal extends Goal {
        FlyGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            flyTick();
        }
    }

    private void flyTick() {
        int t = ++moveTicks;
        if (move() == Move.TETHERED) {
            // Out on the string, swaying.
            if (tetherAt != null) {
                glide(tetherAt.add(Math.sin(tickCount * 0.05) * 1.2, Math.sin(tickCount * 0.09) * 0.6, 0), 0.08);
            }
            return;
        }
        LivingEntity target = target();
        if (target == null) {
            setDeltaMovement(getDeltaMovement().scale(0.8));
            return;
        }
        boolean glitched = kind == KiteKidKind.GLITCHED_KITE;
        FoeRules rules = rules();
        float quick = rules.times(FoeStat.SPEED);
        switch (move()) {
            case CIRCLE -> {
                circleAngle += (glitched ? 0.05F : 0.035F) * quick;
                double radius = glitched ? 4 : 5.5, up = glitched ? 3 : 4.5;
                glide(target.position().add(Math.cos(circleAngle) * radius, up + Math.sin(tickCount * 0.1) * 0.5, Math.sin(circleAngle) * radius),
                        (glitched ? 0.5 : 0.42) * quick);
                boolean told = forceForTests != null && !glitched;
                if (holdForTests && !told) {
                    return;
                }
                if (--cooldown <= 0 || told) {
                    Move next = forceForTests != null && !glitched ? forceForTests : null;
                    forceForTests = next != null ? null : forceForTests;
                    if (next == null) {
                        // (FLY is not waited for: as often as set, of the times it would be one.)
                        next = !glitched && random.nextFloat() < 0.4F * rules.often(KiteSheets.KITE_FLY) ? Move.FLY_UP : Move.SWOOP_AIM;
                    }
                    setMove(next);
                    flew = next == Move.FLY_UP;
                    if (next == Move.FLY_UP) {
                        KiteKidFight.showAnimation(this, this, 166);
                        playSe("ba_fly", 1.2F, 1);
                    }
                }
            }
            case SWOOP_AIM -> {
                // Still, shaking, eyes flashing: then down at where they were.
                setDeltaMovement(getDeltaMovement().scale(0.5));
                face(target.position());
                if (t == 1) {
                    playSe("se_bs_creature", 0.9F, glitched ? 1.6F : 1.25F);
                }
                if (t >= rules.warning(glitched ? KiteSheets.GLITCHED_DIVE : KiteSheets.KITE_DIVE)) {
                    swoopTo = target.position().add(0, target.getBbHeight() * 0.45, 0);
                    swoopWay = swoopTo.subtract(position()).normalize();
                    swoopHit = false;
                    setMove(Move.SWOOP);
                    playSe("gen_swish", 1, glitched ? 1.4F : 1.1F);
                }
            }
            case SWOOP -> {
                double speed = (glitched ? 1.0 : 0.9) * Math.max(0.1F, quick);
                setDeltaMovement(swoopWay.scale(speed));
                face(position().add(swoopWay));
                // (Faster than it comes, looked at as often along its way.)
                int looks = Math.max(1, (int) Math.ceil(quick - 1e-6));
                for (int i = 0; i < looks && !swoopHit; i++) {
                    swoopHits(getBoundingBox().move(swoopWay.scale(speed * i / looks)).inflate(0.6));
                }
                // Past where they were (or long enough): back up.
                if (t > 22 / Math.max(0.1F, quick) || position().subtract(swoopTo).dot(swoopWay) > 2.5) {
                    setMove(Move.CLIMB);
                }
            }
            case CLIMB -> {
                glide(position().add(0, 0.6, 0).add(target.position().subtract(position()).multiply(1, 0, 1).normalize().scale(-0.4)), 0.3);
                if (t >= CLIMBS) {
                    rest();
                }
            }
            case FLY_UP -> {
                glide(target.position().add(0, FLY_HEIGHT, 0), 0.9);
                if (t >= GOES_UP) {
                    entityData.set(FOLLOWS, rules.warning(KiteSheets.KITE_FLY, SHADOW_TICKS));
                    setMove(Move.SHADOW);
                }
            }
            case SHADOW -> {
                // Up out of sight over them; its shadow on the ground under them, following.
                Vec3 under = ground(target.position());
                setShadow(under);
                glide(under.add(0, FLY_HEIGHT, 0), 0.9);
                if (t >= entityData.get(FOLLOWS)) {
                    setMove(Move.LOCK);
                    playSe("se_bs_airbeam", 1, 0.8F);
                }
            }
            case LOCK -> {
                glide(shadow().add(0, FLY_HEIGHT, 0), 0.9);
                if (t >= rules.warning(KiteSheets.KITE_FLY, LOCK_TICKS)) {
                    moveTo(shadow().x, shadow().y + FLY_HEIGHT * 0.6, shadow().z, getYRot(), 0);
                    setMove(Move.SLAM);
                }
            }
            case SLAM -> {
                Vec3 spot = shadow();
                if (getY() <= spot.y + 0.3 || t > 12) {
                    moveTo(spot.x, spot.y + 0.1, spot.z, getYRot(), 0);
                    setDeltaMovement(Vec3.ZERO);
                    slam(spot);
                    setMove(Move.GROUNDED);
                } else {
                    setDeltaMovement(0, -1.6, 0);
                }
            }
            case GROUNDED -> {
                // Lying on the ground a while (the moment to hit it), then up again.
                setDeltaMovement(Vec3.ZERO);
                if (t >= rules.lasts(KiteSheets.KITE_FLY, GROUNDED_TICKS)) {
                    setMove(Move.CLIMB);
                }
            }
            default -> rest();
        }
    }

    /** For tests: whatever it was doing left off (back to circling, if not on its string). */
    public void calmForTests() {
        if (move() != Move.TETHERED) {
            rest();
        }
    }

    private void rest() {
        setMove(Move.CIRCLE);
        int pause = (kind == KiteKidKind.GLITCHED_KITE ? GLITCHED_REST : REST) + random.nextInt(REST_MORE);
        cooldown = flew ? rules().wait(pause) : rules().waitBasic(pause);
    }

    /** Its dive going by there: whoever is there hit, once in all of it. */
    private void swoopHits(AABB there) {
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, there, e -> e != this && strikes(e))) {
            if (hit.hurt(damageSources().mobAttack(this), damageTo(hit))) {
                swoopHit = true;
                hit.knockback(0.35, -swoopWay.x, -swoopWay.z);
                hit.hurtMarked = true;
                playSe("ba_basic_attack_soft", 1, 1.2F);
            }
        }
    }

    /** FLY 2: down on the ground at {@code spot}: everyone within SLAM_RADIUS hit, knocked away, their screens shaking. */
    private void slam(Vec3 spot) {
        playSe("ba_basic_attack_solid", 1.4F, 0.8F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.POOF, spot.x, spot.y + 0.2, spot.z, 24, SLAM_RADIUS / 2, 0.1, SLAM_RADIUS / 2, 0.03);
            level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.5F), spot.x, spot.y + 0.3, spot.z, 20,
                    SLAM_RADIUS / 2, 0.2, SLAM_RADIUS / 2, 0);
        }
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, new AABB(spot, spot).inflate(SLAM_RADIUS, 2.5, SLAM_RADIUS),
                e -> e != this && strikes(e))) {
            double dx = hit.getX() - spot.x, dz = hit.getZ() - spot.z, across = Math.sqrt(dx * dx + dz * dz);
            if (across > SLAM_RADIUS + hit.getBbWidth() / 2) {
                continue;
            }
            if (hit.hurt(damageSources().mobAttack(this), damageTo(hit, rules().share(KiteSheets.KITE_FLY)))) {
                if (across > 0.1) {
                    hit.knockback(0.5, -dx / across, -dz / across);
                }
                hit.hurtMarked = true;
                KiteKidFight.showAnimation(this, hit, 123);
                if (hit instanceof ServerPlayer player) {
                    PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
                }
            }
        }
    }

    private void setShadow(Vec3 at) {
        entityData.set(SHADOW_X, (float) at.x);
        entityData.set(SHADOW_Y, (float) at.y);
        entityData.set(SHADOW_Z, (float) at.z);
    }

    /** The top of the ground under {@code at} (a few blocks down at most; else where it is). */
    private Vec3 ground(Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 1; dy >= -6; dy--) {
            p.set(Mth.floor(at.x), Mth.floor(at.y) + dy, Mth.floor(at.z));
            var shape = level().getBlockState(p).getCollisionShape(level(), p);
            if (!shape.isEmpty()) {
                return new Vec3(at.x, p.getY() + shape.max(net.minecraft.core.Direction.Axis.Y), at.z);
            }
        }
        return at;
    }

    /** Towards {@code to}, as fast as {@code speed} at most (blocks a tick), easing in. */
    private void glide(Vec3 to, double speed) {
        Vec3 way = to.subtract(position());
        double length = way.length();
        Vec3 velocity = length < 1e-4 ? Vec3.ZERO : way.scale(Math.min(speed, length * 0.25) / length);
        setDeltaMovement(getDeltaMovement().scale(0.4).add(velocity.scale(0.6)));
        if (length > 0.3) {
            face(to);
        }
    }

    private void face(Vec3 at) {
        float yaw = (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    private void playSe(String name, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), KiteKidEntity.sound(name, name.equals("gen_swish")), SoundSource.HOSTILE, volume, pitch);
    }

    /** (Its shadow on the ground, and its string to KITE KID, drawn even when it isn't on screen.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        Move move = move();
        if (move == Move.SHADOW || move == Move.LOCK || move == Move.SLAM) {
            Vec3 s = shadow();
            box = box.minmax(new AABB(s, s).inflate(SLAM_RADIUS, 0.5, SLAM_RADIUS));
        }
        if (tether() >= 0) {
            Entity kid = level().getEntity(tether());
            if (kid != null) {
                box = box.minmax(kid.getBoundingBox());
            }
        }
        return box;
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return com.omori.omorimod.sound.ModSounds.KITE.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return com.omori.omorimod.sound.ModSounds.MARI_GLITCH.get();
    }
}
