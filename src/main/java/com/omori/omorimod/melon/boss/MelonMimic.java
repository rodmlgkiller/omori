package com.omori.omorimod.melon.boss;

import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.foe.book.Turns;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.Comparator;
import java.util.List;

/**
 * WATERMELON's last melon, a mimic: very many melons in one (client/melon/MelonRenderer), a mouth, two arms of melons
 * (MelonArm, each with a HEART of its own). It does not walk: it reaches out, and drags itself after its hand. What it does:
 * <ul>
 *     <li>SLAM: the ground marked red where a hand comes down, some time before it does.</li>
 *     <li>BOTH: both hands at once before it, and a ring of the ground's going out from them, to be jumped over.</li>
 *     <li>SPIT: melons up into the sky, each to where it is marked (MelonShot).</li>
 *     <li>SEEDS: its seeds, straight, sweeping about OMORI.</li>
 *     <li>GUARD: an arm broken, it holds the other before it, and does nothing else till that arm has grown again (GROWS; the
 *     longer it has been kept at that, the sooner: growing()).</li>
 * </ul>
 * The less HEART it has, the more it trembles and leaks, and the sooner it is at it again. The server moves all of it. Each of
 * those as the settings say (omori-foes.toml: foe/book/BlackSpaceSheets), but how it comes together, which is watched.
 */
public class MelonMimic extends GlitchingFoe {

    public enum Act {
        FORM, WAIT, DRAG, SLAM, BOTH, SPIT, SEEDS, GUARD
    }

    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    /** Coming together: how far on it began (ticks). */
    private static final EntityDataAccessor<Integer> FROM = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    /** Where the ground is marked. */
    private static final EntityDataAccessor<Vector3f> MARK = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> LEFT = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RIGHT = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    /** How far each arm that is gone has grown again (ticks). */
    private static final EntityDataAccessor<Integer> LEFT_GROWS = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RIGHT_GROWS = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);
    /** What it does now seen coming for so long, as set (ticks; {@link #blowAt}: as it comes). */
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(MelonMimic.class, EntityDataSerializers.INT);

    /** Coming together (ticks): the one melon glitching till then; more and more of them; cut, it is there; its roar; done. */
    public static final int DOUBLES = 34, FUSES = 104, ROARS = 134, FORMED = 186;
    /** An arm grown again (the user's: "durante 7 segundos"). */
    public static final int GROWS = 7 * 20;
    /**
     * Kept from doing anything but growing them longer than one arm takes: so many times as fast, one more for each so many ticks,
     * so many at most (the user, 2026-12-24: "cuanto mas tiempo lleve stuneado regenerandose las extremidades mas rapido las
     * regenerara [...] para evitar que se stunee permanentemente"). Left alone, that wears off, a tick in so many.
     */
    private static final int SOONER_EACH = 3 * 20, SOONER_MOST = 7, FORGETS = 4;
    /** A hand's blow (ticks): up; the mark set; down on it; till its next. */
    public static final int RAISED = 9, SET = 15, DOWN = 26, SLAM_OVER = 42;
    public static final double SLAM_HALF = 1.9;
    /** Both hands': up, down; the ring going out from there (ticks, blocks), over. */
    public static final int BOTH_DOWN = 28, RING = 26, BOTH_OVER = 66;
    public static final double RING_FROM = 1.5, RING_TO = 13, RING_WIDE = 0.75;
    /** Spitting: the first; every so many; over so long after the last; so long in the sky; how many (and up to three more, hurt). */
    public static final int SPITS = 16, SPITS_EVERY = 5, SPIT_OVER = 16, SPIT_FLIES = 44, SPIT_MANY = 5;
    public static final int SEEDS_FROM = 16, SEEDS_TO = 44, SEEDS_OVER = 58;
    /** Dragging itself: its hand out, its body after it, over (ticks); how far (blocks). */
    public static final int REACHES = 8, DRAGS = 20;
    private static final double DRAG = 3.4;
    /** From one thing it does to the next (ticks; and up to WAIT_MORE). */
    public static final int WAIT = 12, WAIT_MORE = 12;
    /** Beaten: it trembles so long (ticks), and bursts. */
    public static final int DIES = 60;
    public static final float SLAM_SHARE = 0.16F, BOTH_SHARE = 0.17F, RING_SHARE = 0.10F, TOUCH_SHARE = 0.06F;
    private static final double BAR_RANGE = 90, CLEAR = 7.5;

    public static final Vector3f FLESH = new Vector3f(1, 0.24F, 0.22F), RIND = new Vector3f(0.45F, 0.78F, 0.3F);

    /** For tests: what it does next; whether it does nothing by itself. */
    @Nullable
    public Act forced;
    public static boolean holdForTests;

    private final MelonArm[] arms = new MelonArm[2];
    private final Vec3[] hands = {Vec3.ZERO, Vec3.ZERO};
    private Vec3 handFrom = Vec3.ZERO, handTo = Vec3.ZERO, dragFrom = Vec3.ZERO, dragTo = Vec3.ZERO, ringAt = Vec3.ZERO;
    private int actTicks, side, waits = 20, spits, drags;
    private Act before = Act.WAIT;
    private final Pace pace = new Pace();
    private final Turns turns = new Turns();
    /** Where whoever it is after is, and how tall they are (nobody to go after any more: as they last were). */
    private Vec3 prey = Vec3.ZERO;
    private float tall;
    /** How long it has been kept guarding itself (ticks); how far each arm has grown (ticks of GROWS). */
    private float stunned;
    private final float[] grows = new float[2];
    private final java.util.Set<java.util.UUID> ringed = new java.util.HashSet<>();
    @Nullable
    private final ServerBossEvent bossBar;
    /** Client: when (its own tickCount) its act last changed. */
    private int actSince;

    public MelonMimic(EntityType<? extends MelonMimic> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        xpReward = MelonKind.BODY.orbs();
        bossBar = level.isClientSide ? null : new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 200).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FOLLOW_RANGE, 80).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    public FoeKind foeKind() {
        return MelonKind.BODY;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACT, 0);
        builder.define(FROM, 0);
        builder.define(MARK, new Vector3f());
        builder.define(LEFT, -1);
        builder.define(RIGHT, -1);
        builder.define(LEFT_GROWS, 0);
        builder.define(RIGHT_GROWS, 0);
        builder.define(WARNS, 0);
    }

    public Act act() {
        return Act.values()[Mth.clamp(entityData.get(ACT), 0, Act.values().length - 1)];
    }

    private void setAct(Act act) {
        FoeSkill skill = skillOf(act);
        entityData.set(WARNS, skill == null ? 0 : rules().warning(skill, blowAt(act)));
        entityData.set(ACT, act.ordinal());
        actTicks = 0;
        pace.begins();
    }

    /** What of its (foe/book/BlackSpaceSheets) that is; null: none. */
    @Nullable
    private static FoeSkill skillOf(Act act) {
        return switch (act) {
            case DRAG -> BlackSpaceSheets.MELON_DRAG;
            case SLAM -> BlackSpaceSheets.MELON_SLAM;
            case BOTH -> BlackSpaceSheets.MELON_BOTH;
            case SPIT -> BlackSpaceSheets.MELON_SPIT;
            case SEEDS -> BlackSpaceSheets.MELON_SEEDS;
            case GUARD -> BlackSpaceSheets.MELON_GUARD;
            default -> null;
        };
    }

    /** So far into it as it comes (ticks) its blow is (0: none that is seen coming). */
    private static int blowAt(Act act) {
        return switch (act) {
            case DRAG -> REACHES;
            case SLAM -> DOWN;
            case BOTH -> BOTH_DOWN;
            case SPIT -> SPITS;
            case SEEDS -> SEEDS_FROM;
            default -> 0;
        };
    }

    /**
     * Client: how far into what it does it is (ticks; coming together: from where it began): its blow when it lands, for however
     * long it is seen coming.
     */
    public float actAge(float partialTick) {
        return Pace.age(tickCount - actSince + partialTick, blowAt(act()), entityData.get(WARNS)) + (act() == Act.FORM ? entityData.get(FROM) : 0);
    }

    /** Client: whether it gets to that tick of what it does in this one of the game's. */
    public boolean reaches(int tick) {
        return actAge(0) >= tick && (tickCount == actSince || actAge(-1) < tick);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACT.equals(key)) {
            actSince = tickCount;
        }
    }

    public Vec3 mark() {
        return new Vec3(entityData.get(MARK));
    }

    private void mark(Vec3 at) {
        entityData.set(MARK, at.toVector3f());
    }

    /** The entity id of that arm (0 its left, 1 its right), or -1; how far it has grown again (0 to 1). */
    public int armId(int side) {
        return entityData.get(side == 0 ? LEFT : RIGHT);
    }

    public float grown(int side) {
        return entityData.get(side == 0 ? LEFT_GROWS : RIGHT_GROWS) / (float) GROWS;
    }

    /** Whether it fights now: together, not beaten. */
    public boolean fights() {
        return act() != Act.FORM && isAlive();
    }

    double floor() {
        return MelonFight.within(position(), 0).y;
    }

    // ---------------------------------------------------------------- not a mob of the world's

    @Override
    protected void registerGoals() {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(double x, double y, double z) {
    }

    @Override
    public void knockback(double strength, double x, double z) {
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(8, 5, 8);
    }

    /** Red, bursting off one of them. */
    static void juice(Entity of, int many, double wide) {
        if (of.level() instanceof ServerLevel level) {
            double y = of.getY() + of.getBbHeight() / 2;
            level.sendParticles(new DustParticleOptions(FLESH, 1.7F), of.getX(), y, of.getZ(), many, wide, wide * 0.7, wide, 0.02);
            level.sendParticles(new DustParticleOptions(RIND, 1.2F), of.getX(), y, of.getZ(), many / 3, wide, wide * 0.7, wide, 0.02);
        }
    }

    /** The less is left of its HEART, the more it leaks. */
    static void leaks(LivingEntity of, float left, double wide) {
        if (left < 0.95F && of.getRandom().nextFloat() < (1 - left) * 0.8F) {
            juice(of, 1 + Math.round(3 * (1 - left)), wide * 0.7);
        }
    }

    // ---------------------------------------------------------------- every tick

    void forms(int from, float yaw) {
        entityData.set(FROM, from);
        turn(yaw);
    }

    private void turn(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    private Vec3 way() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    /** A place by it: so far to its side (0 its left, 1 its right), so far before it, so high. */
    private Vec3 by(int side, double aside, double ahead, double up) {
        Vec3 way = way(), left = new Vec3(way.z, 0, -way.x);
        return position().add(left.scale(side == 0 ? aside : -aside)).add(way.scale(ahead)).add(0, up, 0);
    }

    private Vec3 rest(int side) {
        return by(side, 2.7, 1.5, 0);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (level().isClientSide || bossBar == null) {
            return;
        }
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (!isAlive()) {
            return;
        }
        LivingEntity target = MelonFight.fighters((ServerLevel) level()).stream().filter(this::after).min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        if (act() == Act.FORM) {
            actTicks++;
            form();
            return;
        }
        leaks(this, getHealth() / getMaxHealth(), 2);
        grow();
        if (target == null && (act() == Act.WAIT || MelonFight.fighters((ServerLevel) level()).isEmpty())) {
            actTicks++;
        } else {
            // (Those there none of them to go after, as set: what it is at done with all the same.)
            if (target != null) {
                prey = target.position();
                tall = target.getBbHeight();
            }
            Act was = act();
            for (int n = pace.steps(actTicks, blowAt(was), entityData.get(WARNS)); n > 0 && act() == was; n--) {
                actTicks++;
                does(prey);
            }
            touches();
        }
        for (int i = 0; i < 2; i++) {
            if (arms[i] != null) {
                arms[i].moveTo(hands[i].x, hands[i].y, hands[i].z, getYRot(), 0);
            }
        }
    }

    private void does(Vec3 target) {
        switch (act()) {
            case WAIT -> waits(target);
            case DRAG -> drags();
            case SLAM -> slams(target);
            case BOTH -> both(target);
            case SPIT -> spits(target);
            case SEEDS -> seeds(target);
            case GUARD -> guards(target);
            default -> {
            }
        }
    }

    /** Coming together: heard as it goes on, all of it there at once (its arms too), its roar. */
    private void form() {
        int age = actTicks + entityData.get(FROM);
        if (age < DOUBLES && age % 6 == 1) {
            playSe("mari.static", 0.8F, 0.7F + age * 0.02F);
            glitchBurst(10);
        }
        // (Glitching all the while, the more the further on.)
        if (age < FUSES && age % 3 == 0 && random.nextFloat() < 0.35F + 0.6F * age / FUSES) {
            playSe(random.nextBoolean() ? "mari.glitch" : "blackspace.se.se_bs_glitchyoop", 0.35F + random.nextFloat() * 0.4F, 0.5F + random.nextFloat() * 1.3F);
            glitchBurst(4);
        }
        if (age >= DOUBLES && age < FUSES && (age - DOUBLES) % 10 == 0) {
            int k = (age - DOUBLES) / 10;
            playSe("mari.glitch", 0.9F + k * 0.08F, 0.6F + k * 0.13F);
            glitchBurst(8 + 6 * k);
        }
        if (age == FUSES - 4) {
            clears();
            // The cut: its arms there with it.
            playSe("mari.static", 2, 1.4F);
            playSe("mari.distort", 1.6F, 0.6F);
            arm(0);
            arm(1);
        }
        if (age > FUSES - 4 && age < FUSES + 10 && age % 2 == 0) {
            playSe("mari.glitch", 1.2F, 0.5F + random.nextFloat() * 1.4F);
            glitchBurst(18);
        }
        if (age == FUSES) {
            playSe("blackspace.se.se_impact_double", 1.8F, 0.5F);
            level().playSound(null, getX(), getY(), getZ(), ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 2, 0.5F);
            juice(this, 60, 1.8);
        }
        if (age > FUSES + 10 && age < ROARS && age % 9 == 0) {
            // (What holds it together, creaking and leaking.)
            level().playSound(null, getX(), getY(), getZ(), ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 0.5F, 0.4F + random.nextFloat() * 0.3F);
            juice(this, 6, 1.4);
        }
        for (int i = 0; i < 2; i++) {
            if (arms[i] != null) {
                hands[i] = rest(i);
                arms[i].moveTo(hands[i].x, hands[i].y, hands[i].z, getYRot(), 0);
            }
        }
        if (age == ROARS + 4) {
            roar();
        }
        if (age >= FORMED) {
            waits = rules().wait(14);
            setAct(Act.WAIT);
        }
    }

    /** Whoever is where it is to be is put before it, looking at it (none of them seen meanwhile: client/melon/MelonClient). */
    private void clears() {
        for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
            Vec3 off = player.position().subtract(position()).multiply(1, 0, 1);
            if (off.length() < CLEAR) {
                Vec3 to = MelonFight.within(position().add((off.lengthSqr() < 0.01 ? way() : off.normalize()).scale(CLEAR)), 0.6);
                player.setDeltaMovement(Vec3.ZERO);
                player.connection.teleport(to.x, to.y, to.z, (float) Math.toDegrees(Math.atan2(to.x - getX(), getZ() - to.z)), 0);
            }
        }
    }

    private void roar() {
        playSe("abyss.ba_roar", 3, 0.75F);
        playSe("blackspace.se.se_bs_creature", 2, 0.7F);
        if (level() instanceof ServerLevel level) {
            Vec3 mouth = mouth();
            level.sendParticles(new DustParticleOptions(FLESH, 2), mouth.x, mouth.y, mouth.z, 70, 1, 0.6, 1, 0.1);
        }
    }

    public Vec3 mouth() {
        return by(0, 0, 1.7, 2.5);
    }

    private void arm(int side) {
        MelonArm arm = MelonEntities.ARM.get().create(level());
        if (arm == null || !(level() instanceof ServerLevel level)) {
            return;
        }
        arm.of(this, side);
        hands[side] = rest(side);
        arm.moveTo(hands[side].x, hands[side].y, hands[side].z, getYRot(), 0);
        arm.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.EVENT, null);
        arm.setOmoriLevel(arm.rules().level(FoePlace.WATERMELON, FoeRules.strongest(MelonFight.fighters(level))));
        arm.setHealth(arm.getMaxHealth());
        level.addFreshEntity(arm);
        arms[side] = arm;
        entityData.set(side == 0 ? LEFT : RIGHT, arm.getId());
        entityData.set(side == 0 ? LEFT_GROWS : RIGHT_GROWS, GROWS);
    }

    /** One of its arms is broken: it guards itself till it has another (set not to: it goes on with what it has left). */
    void lost(MelonArm arm) {
        int side = arm.side();
        if (arms[side] != arm) {
            return;
        }
        arms[side] = null;
        entityData.set(side == 0 ? LEFT : RIGHT, -1);
        entityData.set(side == 0 ? LEFT_GROWS : RIGHT_GROWS, 0);
        grows[side] = 0;
        if (isAlive()) {
            playSe("blackspace.se.se_bs_creature", 2, 1.1F);
            if (rules().may(BlackSpaceSheets.MELON_GUARD)) {
                setAct(Act.GUARD);
            } else if (act() == Act.BOTH || (act() == Act.SLAM || act() == Act.DRAG) && this.side == side) {
                over();
            }
        }
    }

    @Nullable
    public MelonArm arm(boolean left) {
        return arms[left ? 0 : 1];
    }

    /** How long an arm takes to grow again (ticks), as set. */
    private int grows() {
        return rules().lasts(BlackSpaceSheets.MELON_GUARD, GROWS);
    }

    /** How many times as fast as at first its arms grow now. */
    public float growing() {
        return Mth.clamp(1 + (stunned - grows()) / SOONER_EACH, 1, SOONER_MOST);
    }

    private void grow() {
        stunned = act() == Act.GUARD ? stunned + 1 : Math.max(0, stunned - 1F / FORGETS);
        for (int i = 0; i < 2; i++) {
            if (arms[i] == null) {
                int was = (int) grows[i], lasts = grows();
                grows[i] = lasts <= 0 ? GROWS : Math.min(GROWS, grows[i] + (lasts == GROWS ? growing() : growing() * GROWS / lasts));
                int now = (int) grows[i];
                entityData.set(i == 0 ? LEFT_GROWS : RIGHT_GROWS, now);
                if ((now + 10) / 20 != (was + 10) / 20) {
                    playSe("something.se.se_bs_popping", 0.8F, 0.7F + now * 0.004F);
                }
                if (now >= GROWS) {
                    arm(i);
                    juice(arms[i], 20, 0.6);
                    playSe("blackspace.se.se_bs_glitchyoop", 1.2F, 0.8F);
                }
            }
        }
    }

    /** Both its hands back by it, along the ground, a little each tick. */
    private void ease(int side, Vec3 to, double much) {
        hands[side] = hands[side].lerp(to, much);
    }

    private float angry() {
        return 1 - getHealth() / getMaxHealth();
    }

    private void faces(Vec3 target, float most) {
        float yaw = (float) Math.toDegrees(Math.atan2(getX() - target.x, target.z - getZ()));
        turn(getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - getYRot()), -most, most));
    }

    private void waits(Vec3 target) {
        faces(target, 6);
        ease(0, rest(0), 0.3);
        ease(1, rest(1), 0.3);
        if (actTicks < waits && forced == null || holdForTests && forced == null) {
            return;
        }
        double far = target.subtract(position()).horizontalDistance();
        Act next = forced != null ? forced : next(far);
        forced = null;
        if (next == null) {
            // (Nothing it does that it could from there: a while more.)
            waits = actTicks + WAIT;
            return;
        }
        drags = next == Act.DRAG ? drags + 1 : 0;
        before = next;
        if (skillOf(next) != null) {
            turns.done(skillOf(next), tickCount);
        }
        side = next == Act.DRAG ? 1 - side : aside(target);
        if (arms[side] == null && arms[1 - side] != null) {
            // (Not guarding itself, as set: with the one it has left.)
            side = 1 - side;
        }
        handFrom = hands[side];
        spits = rules().many(BlackSpaceSheets.MELON_SPIT, SPIT_MANY + Math.round(3 * angry()));
        ringed.clear();
        if (next == Act.DRAG) {
            Vec3 to = target.subtract(position()).multiply(1, 0, 1), way = to.normalize();
            dragFrom = position();
            dragTo = MelonFight.within(position().add(way.scale(Math.min(DRAG * (1 + 0.35 * angry()) * rules().times(FoeStat.SPEED), Math.max(0, to.length() - 3.4)))), 2.2);
            Vec3 left = new Vec3(way.z, 0, -way.x);
            handTo = dragTo.add(way.scale(2)).add(left.scale(side == 0 ? 1.9 : -1.9));
            faces(target, 25);
        }
        setAct(next);
    }

    private static final List<Act> NEAR = List.of(Act.SLAM, Act.BOTH, Act.SPIT, Act.SEEDS), AFAR = List.of(Act.SPIT, Act.SEEDS);

    /** What is next, so far from whom it is after; null: none of what it does. */
    @Nullable
    private Act next(double far) {
        boolean goes = far > 15 || far > 6.5 && drags < 3 && random.nextFloat() < 0.72F;
        if ((goes || far > 6.5 && turns.due(rules(), BlackSpaceSheets.MELON_DRAG, tickCount)) && can(Act.DRAG)) {
            return Act.DRAG;
        }
        float r = random.nextFloat();
        Act next = far < 8.5 ? r < 0.52F ? Act.SLAM : r < 0.76F ? Act.BOTH : r < 0.9F ? Act.SPIT : Act.SEEDS : r < 0.6F ? Act.SPIT : Act.SEEDS;
        if (next == before && next != Act.SLAM) {
            next = far < 8.5 ? Act.SLAM : next == Act.SPIT ? Act.SEEDS : Act.SPIT;
        }
        // (One whose own wait is set: Turns. One it does not do, or cannot: another of them.)
        List<Act> some = far < 8.5 ? NEAR : AFAR;
        for (Act one : some) {
            if ((one != before || one == Act.SLAM) && can(one) && turns.due(rules(), skillOf(one), tickCount)) {
                return one;
            }
        }
        if (can(next)) {
            return next;
        }
        List<Act> others = some.stream().filter(this::can).toList();
        return others.stream().filter(one -> one != before).findFirst().orElse(!others.isEmpty() ? others.getFirst() : far > 6.5 && can(Act.DRAG) ? Act.DRAG : null);
    }

    /** For tests: what it would do next, so far from whom it is after. */
    @Nullable
    public Act nextForTests(double far) {
        return next(far);
    }

    /**
     * Whether it can do that now: it does it at all, the wait of its own it may have is over; and, set not to guard itself till
     * its arms have grown again, it has those it takes. (As it comes it is never asked: back after a defeat, it goes at whoever
     * is there with its arms still to grow.)
     */
    private boolean can(Act act) {
        int has = rules().may(BlackSpaceSheets.MELON_GUARD) ? 2 : (arms[0] == null ? 0 : 1) + (arms[1] == null ? 0 : 1);
        boolean able = switch (act) {
            case BOTH -> has == 2;
            case SLAM, DRAG -> has > 0;
            case SPIT, SEEDS -> rules().many(skillOf(act)) > 0;
            default -> true;
        };
        return able && turns.may(rules(), skillOf(act), tickCount);
    }

    /** Which of its hands is on that side (its left 0, its right 1). */
    private int aside(Vec3 target) {
        Vec3 way = way(), to = target.subtract(position());
        return way.z * to.x - way.x * to.z > 0 ? 0 : 1;
    }

    private void over() {
        waits = rules().wait(Math.round((WAIT + random.nextInt(WAIT_MORE)) * (1 - 0.6F * angry())));
        setAct(Act.WAIT);
    }

    /** Its hand out, down, and all of it dragged after. */
    private void drags() {
        if (actTicks <= REACHES) {
            float k = actTicks / (float) REACHES;
            hands[side] = handFrom.lerp(handTo, k).add(0, 1.5 * Mth.sin(Mth.PI * k), 0);
            if (actTicks == REACHES) {
                playSe("blackspace.se.se_impact2", 0.9F, 0.7F);
                juice(arms[side] == null ? this : arms[side], 5, 0.5);
            }
            return;
        }
        float k = Math.min(1, (actTicks - REACHES) / (float) (DRAGS - REACHES));
        k = 1 - (1 - k) * (1 - k);
        Vec3 at = dragFrom.lerp(dragTo, k);
        setPos(at.x, at.y, at.z);
        hands[side] = handTo;
        ease(1 - side, rest(1 - side), 0.35);
        if (actTicks % 5 == 0) {
            playSe("blackspace.se.se_bed_shuffle", 0.8F, 0.5F);
        }
        if (actTicks >= DRAGS) {
            waits = rules().wait(Math.round(5 * (1 - angry())));
            setAct(Act.WAIT);
        }
    }

    /** Where a hand can come down on {@code target}: no further than its arm goes. */
    private Vec3 reach(Vec3 target, double most) {
        Vec3 to = target.subtract(position()).multiply(1, 0, 1);
        double far = Mth.clamp(to.length(), 2.6, most);
        return MelonFight.within(position().add(to.normalize().scale(far)), 0.8);
    }

    private void slams(Vec3 target) {
        if (actTicks <= SET) {
            faces(target, 7);
            mark(reach(target, 9));
        }
        if (actTicks < DOWN - 3) {
            float k = Math.min(1, actTicks / (float) RAISED);
            Vec3 up = position().lerp(mark(), 0.45).add(0, 5.2, 0);
            hands[side] = handFrom.lerp(up, 1 - (1 - k) * (1 - k)).add(0, actTicks > SET ? 0.12 * Mth.sin(actTicks * 2F) : 0, 0);
            handTo = hands[side];
        } else if (actTicks <= DOWN) {
            float k = (actTicks - (DOWN - 3)) / 3F;
            hands[side] = handTo.lerp(mark(), k * k);
        }
        ease(1 - side, rest(1 - side), 0.3);
        if (actTicks == 1) {
            playSe("blackspace.se.se_bs_strange_movement", 1.2F, 0.7F);
        }
        if (actTicks == DOWN) {
            lands(mark(), SLAM_HALF, rules().share(BlackSpaceSheets.MELON_SLAM));
        }
        if (actTicks >= SLAM_OVER - Math.round(10 * angry())) {
            over();
        }
    }

    /** A hand down on the ground there: whoever is on what was marked is hit, and thrown up and away. */
    private void lands(Vec3 at, double half, float share) {
        playSe("blackspace.se.se_impact_double", 1.6F, 0.7F);
        level().playSound(null, at.x, at.y, at.z, ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 1.2F, 0.6F);
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(FLESH, 2), at.x, at.y + 0.2, at.z, 46, half * 0.6, 0.2, half * 0.6, 0.1);
            level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.3, at.z, 1, 0, 0, 0, 0);
        }
        for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
            Vec3 to = player.position().subtract(at);
            if (strikes(player) && Math.abs(to.x) < half + 0.3 && Math.abs(to.z) < half + 0.3 && to.y < 2.2
                    && player.hurt(damageSources().mobAttack(this), damageTo(player, share))) {
                Vec3 off = to.multiply(1, 0, 1).lengthSqr() < 1e-3 ? way() : to.multiply(1, 0, 1).normalize();
                player.setDeltaMovement(off.x * 0.7, 0.5, off.z * 0.7);
                player.hurtMarked = true;
            }
        }
    }

    private void both(Vec3 target) {
        if (actTicks < 12) {
            faces(target, 7);
        }
        ringAt = by(0, 0, 3.1, 0);
        if (actTicks == 1) {
            playSe("blackspace.se.se_bs_creature", 1.6F, 0.8F);
        }
        if (actTicks <= SET) {
            mark(ringAt);
        }
        Vec3 at = mark(), left = new Vec3(way().z, 0, -way().x);
        for (int i = 0; i < 2; i++) {
            if (arms[i] == null) {
                continue;
            }
            Vec3 aside = left.scale(i == 0 ? 0.95 : -0.95);
            if (actTicks < BOTH_DOWN - 3) {
                hands[i] = hands[i].lerp(by(i, 1.3, 1.6, 5.9), 0.2);
            } else if (actTicks <= BOTH_DOWN) {
                hands[i] = hands[i].lerp(at.add(aside), actTicks == BOTH_DOWN ? 1 : 0.55);
            } else if (actTicks > BOTH_OVER - 14) {
                ease(i, rest(i), 0.25);
            }
        }
        if (actTicks == BOTH_DOWN) {
            lands(at, 2.4, rules().share(BlackSpaceSheets.MELON_BOTH));
            playSe("whitespace.rumble", 1.4F, 0.9F);
        }
        if (actTicks > BOTH_DOWN && actTicks <= BOTH_DOWN + RING) {
            double ring = ring(actTicks - BOTH_DOWN);
            for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
                if (strikes(player) && Math.abs(player.position().subtract(at).horizontalDistance() - ring) < RING_WIDE && player.getY() - at.y < 0.45 && ringed.add(player.getUUID())
                        && player.hurt(damageSources().mobAttack(this), damageTo(player, RING_SHARE * rules().power(BlackSpaceSheets.MELON_BOTH)))) {
                    player.setDeltaMovement(player.getDeltaMovement().add(0, 0.55, 0));
                    player.hurtMarked = true;
                }
            }
        }
        if (actTicks >= BOTH_OVER) {
            over();
        }
    }

    /** How far out the ring is, so many ticks after its hands came down. */
    public static double ring(float ticks) {
        return Mth.lerp(ticks / RING, RING_FROM, RING_TO);
    }

    private void spits(Vec3 target) {
        faces(target, 4);
        ease(0, rest(0), 0.3);
        ease(1, rest(1), 0.3);
        if (actTicks == 1) {
            playSe("blackspace.se.se_bs_strange_movement", 1.4F, 0.55F);
        }
        int since = actTicks - SPITS;
        if (since >= 0 && since % SPITS_EVERY == 0 && since / SPITS_EVERY < spits) {
            // (The first where OMORI is, the others about it, further and further.)
            int n = since / SPITS_EVERY;
            double off = n == 0 ? 0 : 1.6 + random.nextDouble() * 4.6, turn = random.nextDouble() * Math.PI * 2;
            Vec3 lands = MelonFight.within(target.add(Math.cos(turn) * off, 0, Math.sin(turn) * off), 0.7);
            MelonShot.whole(this, by(0, 0, 0.5, 3.6), lands, SPIT_FLIES + random.nextInt(8), rules());
            playSe("blackspace.se.gen_jump", 1.2F, 0.5F + random.nextFloat() * 0.15F);
            juice(this, 8, 0.8);
        }
        if (since > spits * SPITS_EVERY + SPIT_OVER) {
            over();
        }
    }

    private void seeds(Vec3 target) {
        faces(target, actTicks < SEEDS_FROM ? 8 : 2.2F);
        ease(0, rest(0), 0.3);
        ease(1, rest(1), 0.3);
        if (actTicks == 1) {
            playSe("blackspace.se.se_bs_scare2", 0.9F, 0.7F);
        }
        if (actTicks >= SEEDS_FROM && actTicks < SEEDS_TO) {
            Vec3 mouth = mouth(), to = target.add(0, tall * 0.5, 0).subtract(mouth);
            // (One each tick, as it comes; as many more or fewer, between them, as set.)
            int ticks = SEEDS_TO - SEEDS_FROM, many = rules().many(BlackSpaceSheets.MELON_SEEDS, ticks), now = actTicks - SEEDS_FROM;
            for (int i = now * many / ticks, next = (now + 1) * many / ticks, first = i; i < next; i++) {
                float sweep = 26 * Mth.sin((now + (i - first) / (float) (next - first)) * 0.42F);
                Vec3 way = way().yRot(sweep * Mth.DEG_TO_RAD);
                double far = Math.max(2, to.horizontalDistance());
                MelonShot.seed(this, mouth, new Vec3(way.x, to.y / far, way.z).normalize().scale(0.85));
            }
            if (actTicks % 2 == 0) {
                playSe("something.se.se_bs_popping", 0.7F, 1.5F + random.nextFloat() * 0.4F);
            }
        }
        if (actTicks >= SEEDS_OVER) {
            over();
        }
    }

    /** What is left of its arms before it, while the other grows. */
    private void guards(Vec3 target) {
        faces(target, 5);
        Vec3 to = target.subtract(position()).multiply(1, 0, 1).normalize();
        for (int i = 0; i < 2; i++) {
            if (arms[i] != null) {
                ease(i, position().add(to.scale(2.75)).add(0, 0.75 + 0.06 * Mth.sin(tickCount * 0.5F), 0), 0.22);
            }
        }
        if (arms[0] != null && arms[1] != null || !rules().may(BlackSpaceSheets.MELON_GUARD)) {
            over();
        }
    }

    /** Whoever is against it is pushed off, and hurt a little. */
    private void touches() {
        for (ServerPlayer player : MelonFight.fighters((ServerLevel) level())) {
            Vec3 to = player.position().subtract(position()).multiply(1, 0, 1);
            if (strikes(player) && to.length() < 1.75 && player.getY() - getY() < 3.5) {
                Vec3 off = to.lengthSqr() < 1e-3 ? way() : to.normalize();
                if (act() == Act.DRAG && player.hurt(damageSources().mobAttack(this), damageTo(player, rules().share(BlackSpaceSheets.MELON_DRAG))) || tickCount % 4 == 0) {
                    player.setDeltaMovement(off.x * 0.45, 0.12, off.z * 0.45);
                    player.hurtMarked = true;
                }
            }
        }
    }

    // ---------------------------------------------------------------- hits, its bar, beaten

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!fights() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide) {
            juice(this, 14, 1.2);
        }
        return hurt;
    }

    void bar(List<ServerPlayer> fighters) {
        if (bossBar == null) {
            return;
        }
        boolean shown = fights();
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (!shown || !fighters.contains(player)) {
                bossBar.removePlayer(player);
            }
        }
        if (shown) {
            fighters.stream().filter(p -> !bossBar.getPlayers().contains(p) && p.distanceToSqr(this) < BAR_RANGE * BAR_RANGE).forEach(bossBar::addPlayer);
        }
    }

    /** Nobody left there: it is gone. */
    void vanish() {
        for (MelonArm arm : arms) {
            if (arm != null) {
                arm.discard();
            }
        }
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide && isDeadOrDying()) {
            playSe("blackspace.se.se_bs_creature", 2.4F, 0.6F);
            for (int i = 0; i < 2; i++) {
                if (arms[i] != null) {
                    juice(arms[i], 40, 0.8);
                    arms[i].discard();
                    arms[i] = null;
                    entityData.set(i == 0 ? LEFT : RIGHT, -1);
                    entityData.set(i == 0 ? LEFT_GROWS : RIGHT_GROWS, 0);
                }
            }
        }
    }

    /** Beaten: it trembles, more and more, and bursts. */
    @Override
    protected void tickDeath() {
        deathTime++;
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        float k = deathTime / (float) DIES;
        if (deathTime % Math.max(2, Math.round(8 * (1 - k))) == 0) {
            juice(this, 10 + Math.round(40 * k), 1.5);
            level.playSound(null, getX(), getY(), getZ(), ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 0.7F + k, 0.6F + 0.8F * k);
        }
        if (deathTime == DIES - 14) {
            playSe("mari.distort", 1.6F, 1.1F);
        }
        if (deathTime >= DIES && !isRemoved()) {
            Vec3 middle = position().add(0, 2, 0);
            level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
            level.sendParticles(new DustParticleOptions(FLESH, 3.4F), middle.x, middle.y, middle.z, 420, 3, 2.2, 3, 0.4);
            level.sendParticles(new DustParticleOptions(RIND, 2.4F), middle.x, middle.y, middle.z, 200, 3, 2.2, 3, 0.4);
            for (float pitch : new float[]{0.5F, 0.75F, 1}) {
                level.playSound(null, getX(), getY(), getZ(), ModSounds.WATERMELON_SMASH.get(), SoundSource.HOSTILE, 3, pitch);
            }
            playSe("blackspace.se.se_impact_double", 2, 0.6F);
            gone();
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    protected void gone() {
        MelonFight.won(this);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.WATERMELON_SMASH.get();
    }
}
