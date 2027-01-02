package com.omori.omorimod.faceless;

import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.foe.book.BlackSpaceSheets;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Pace;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.EnumSet;

/**
 * One of MEAT ROOM's faceless ones (the user, 2026-12-23): half out of one of the floor's holes, its arms on the edge,
 * trembling for some seconds as it heaves itself up; hit meanwhile, it cries out and falls into the nothing below; else it
 * jumps out, and walks after whoever of OMORI's is nearest, to hit it, or to where it shuts its way (Cordon). Hurt and beaten as KEL?, AUBREY? and HERO?
 * (foe/GlitchingFoe). Those that learn to (MeatRoom) run; one that runs, ten seconds after it came, dives at OMORI, and holds
 * it down if it gets it; and one may come out of a hole OMORI steps on, holding its leg (Grip). Climbing and falling it stays where its hole is: its picture alone goes up and down
 * (client/faceless/FacelessRenderer).
 */
public class FacelessMob extends GlitchingFoe {

    public enum State {
        CLIMB, FALL, JUMP, WALK, HIT,
        /** Half out of the hole OMORI has stepped on, its leg held. */
        GRAB,
        /** Down to dive; diving; on the floor, OMORI missed; on top of OMORI. */
        CROUCH, DIVE, MISS, PIN
    }

    /** Whom it was: where its walking frames are in the mannequins' sheet (their first's column and row). */
    public enum Who {
        AUBREY(0, 0), KEL(3, 0), HERO(6, 0), BASIL(9, 0), MARI(0, 4);

        public final int column, row;

        Who(int column, int row) {
            this.column = column;
            this.row = row;
        }
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WHO = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> RUNS = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.BOOLEAN);
    /** What it is doing seen coming for so long, as set (ticks; {@link #blowAt}: as it comes). */
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(FacelessMob.class, EntityDataSerializers.INT);

    /** Up to half out of its hole (ticks); how long it falls; the blow: when it lands, when it is over, the wait after it (and up to HIT_MORE). */
    public static final int RISES = 14, FALLS = 26, HITS = 5, HIT_TICKS = 12, HIT_WAIT = 26, HIT_MORE = 10;
    private static final double REACH = 1.7;
    /** Out of its hole: how fast forward and up (blocks a tick). */
    private static final double JUMP_ALONG = 0.2, JUMP_UP = 0.4;
    /** How fast it walks, against what it was at first (the user, 2026-12-23): a mob's pace goes by the square of its speed. */
    public static final float QUICKER = 1.5F;
    private static final double SPEED = Math.sqrt(QUICKER);
    /** That, in blocks a second (about: each has its own). */
    static final double PACE = 3.5;
    /** Running, how much faster than walking (the user's: "un 40% mas rapido"). */
    public static final float RUNNING = 1.4F;
    /** How long since it came before one that runs dives, and between two of its dives (ticks). */
    public static final int DIVES_FROM = 10 * 20;
    /** A dive: from how near and how far (blocks); down to it, on its way, on the floor after it (ticks); how fast (blocks a tick), how high. */
    private static final double DIVE_NEAREST = 3, DIVE_FURTHEST = 6.5, DIVE_ALONG = 0.75, DIVE_UP = 0.24, CATCHES = 1.05, CATCHES_UP = 0.85;
    public static final int CROUCHES = 9, DIVES = 11, MISSES = 22;
    /** On top of OMORI: how far from its middle and how high (blocks); how often it hits it (ticks). */
    private static final double ON_AWAY = 0.72, ON_UP = 0.32;
    public static final int PIN_HITS = 30;
    private static final EntityDimensions HALF = EntityDimensions.scalable(0.95F, 1.2F);

    /** One shaken off KING CRAWLER: before its first dive (ticks). */
    private static final int SHAKEN_DIVES = 70;
    private static final double SHAKEN_NEAREST = 1;
    /** And between a dive of its and the next. */
    private static final int SHAKEN_AGAIN = 110;

    private int stateTicks, hitIn, diveIn, trembles = 60;
    private final Pace goes = new Pace();
    private boolean shaken;
    /** Whom it holds, or dives at; which way it dives. */
    @Nullable
    private ServerPlayer caught;
    private Vec3 dive = Vec3.ZERO;
    @Nullable
    private ServerPlayer beatenBy;
    /** Where it goes to shut OMORI's way, or null: straight for OMORI. */
    @Nullable
    private Vec3 post;
    /** Client: when (its own tickCount) its state last changed. */
    private int stateSince;

    public FacelessMob(EntityType<? extends FacelessMob> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.5);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.FOLLOW_RANGE, 64).add(Attributes.STEP_HEIGHT, 1.1);
    }

    /** Who it is, and how long it trembles (ticks) before it jumps out (as it comes: those that are watched always so). */
    void of(Who who, int trembles) {
        entityData.set(WHO, who.ordinal());
        FoeRules rules = rules();
        boolean comes = opening(), climbs = rules.may(BlackSpaceSheets.FACELESS_CLIMB);
        this.trembles = comes ? trembles : climbs ? rules.warning(BlackSpaceSheets.FACELESS_CLIMB, trembles) : 0;
        entityData.set(WARNS, comes ? RISES : climbs ? rules.warning(BlackSpaceSheets.FACELESS_CLIMB, RISES) : 0);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue((0.21 + random.nextDouble() * 0.05) * SPEED);
    }

    @Override
    public FoeKind foeKind() {
        return FacelessKind.ONE;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(WHO, 0);
        builder.define(RUNS, false);
        // (Climbing out: what it is at from the start.)
        builder.define(WARNS, RISES);
    }

    public State state() {
        return State.values()[Mth.clamp(entityData.get(STATE), 0, State.values().length - 1)];
    }

    public Who who() {
        return Who.values()[Mth.clamp(entityData.get(WHO), 0, Who.values().length - 1)];
    }

    @Nullable
    public Vec3 post() {
        return post;
    }

    void setPost(@Nullable Vec3 post) {
        this.post = post;
    }

    private void setState(State state) {
        FoeSkill skill = skillOf(state);
        entityData.set(WARNS, skill == null ? 0 : rules().warning(skill, blowAt(state)));
        entityData.set(STATE, state.ordinal());
        stateTicks = 0;
        goes.begins();
    }

    /** What of its (foe/book/BlackSpaceSheets) it is at, being so; null: nothing that is seen coming. */
    @Nullable
    private static FoeSkill skillOf(State state) {
        return switch (state) {
            case CLIMB -> BlackSpaceSheets.FACELESS_CLIMB;
            case HIT -> BlackSpaceSheets.FACELESS_BLOW;
            case CROUCH -> BlackSpaceSheets.FACELESS_DIVE;
            default -> null;
        };
    }

    /** So far into it as it comes (ticks) is what it is at seen coming (0: nothing of it). */
    private static int blowAt(State state) {
        return switch (state) {
            case CLIMB -> RISES;
            case HIT -> HITS;
            case CROUCH -> CROUCHES;
            default -> 0;
        };
    }

    /** Climbing out of its hole, or falling down it. */
    public boolean climbs() {
        return state() == State.CLIMB || state() == State.FALL;
    }

    /** In its hole: climbing, falling, or holding OMORI's leg from it. */
    public boolean inHole() {
        return climbs() || state() == State.GRAB;
    }

    /** Whether it has learnt to run. */
    public boolean runs() {
        return entityData.get(RUNS);
    }

    /** On its feet, after OMORI. */
    boolean walks() {
        return isAlive() && (state() == State.WALK || state() == State.HIT);
    }

    /** From now on it runs. */
    void learn() {
        entityData.set(RUNS, true);
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue() * Math.sqrt(RUNNING));
        playSe("blackspace.se.se_bs_strange_movement", 0.45F, 1.3F);
        glitchBurst(8);
    }

    /** Shaken off KING CRAWLER (crawler/KingCrawler): in the air, it runs, and dives sooner; not one of MEAT ROOM's. */
    public void shaken(Who who) {
        shaken = true;
        of(who, 0);
        if (rules().may(BlackSpaceSheets.FACELESS_RUN)) {
            learn();
        }
        setState(State.JUMP);
        diveIn = rules().wait(BlackSpaceSheets.FACELESS_DIVE, SHAKEN_DIVES);
    }

    boolean isShaken() {
        return shaken;
    }

    boolean there(ServerPlayer player) {
        return shaken ? CrawlerFight.there(player) : MeatRoom.there(player);
    }

    /** Where {@code target} will be in so many ticks, going on as it goes. */
    private Vec3 soon(LivingEntity target, int in) {
        return shaken ? target.position().add(target.getKnownMovement().multiply(1, 0, 1).scale(in)) : MeatRoom.soon(target, in);
    }

    /** Whether it may dive at that one now: nobody else is at it. */
    private boolean divedAt(ServerPlayer player) {
        return shaken ? there(player) && Grip.open(player) && level().getEntitiesOfClass(FacelessMob.class, player.getBoundingBox().inflate(16), o -> o.dives(player)).isEmpty()
                : MeatRoom.divedAt(player);
    }

    private boolean opening() {
        return !shaken && MeatRoom.opening();
    }

    /** For tests: one that runs, there for long. */
    public void learnForTests() {
        learn();
        tickCount = rules().wait(BlackSpaceSheets.FACELESS_DIVE, DIVES_FROM);
    }

    double pace() {
        double times = rules().times(FoeStat.SPEED);
        return PACE * (runs() ? RUNNING : 1) * times * times;
    }

    private int divesAgain() {
        return rules().wait(BlackSpaceSheets.FACELESS_DIVE, shaken ? SHAKEN_AGAIN : DIVES_FROM);
    }

    /** How fast it goes, diving (blocks a tick). */
    private double diveAlong() {
        return DIVE_ALONG * Math.max(0.05, rules().times(FoeStat.SPEED));
    }

    /** Holding OMORI (Grip). */
    boolean holds() {
        return isAlive() && (state() == State.GRAB || state() == State.PIN);
    }

    /** Going at OMORI in a dive, or down to it. */
    boolean dives(ServerPlayer player) {
        return isAlive() && caught == player && (state() == State.CROUCH || state() == State.DIVE);
    }

    /** Out of the hole OMORI is on, its leg held. */
    void grab(ServerPlayer player) {
        caught = player;
        face(player.position());
        setState(State.GRAB);
        playSe("blackspace.se.se_bs_scare2", 1.3F, 1);
        glitchBurst(12);
        Grip.take(player, this, false);
    }

    /** Whom it held gone, or free: after it again, or back down its hole. */
    void letGo() {
        caught = null;
        setNoGravity(false);
        if (isAlive() && state() == State.GRAB) {
            setState(State.FALL);
        } else if (isAlive() && state() == State.PIN) {
            diveIn = divesAgain();
            setState(State.WALK);
        }
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key)) {
            stateSince = tickCount;
            refreshDimensions();
        }
    }

    /** Client: how far into what it is at it is (ticks). */
    public int stateAge() {
        return (int) stateAge(0);
    }

    /** ...to draw it: its blow when it lands, for however long it is seen coming. */
    public float stateAge(float partialTick) {
        return Pace.age(tickCount - stateSince + partialTick, blowAt(state()), entityData.get(WARNS));
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return inHole() ? HALF : super.getDefaultDimensions(pose);
    }

    // ---------------------------------------------------------------- what it does

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new FacelessGoal());
    }

    private final class FacelessGoal extends Goal {
        FacelessGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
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
            LivingEntity target = shaken ? CrawlerFight.nearest((ServerLevel) level(), position(), FacelessMob.this::after) : MeatRoom.nearest(FacelessMob.this);
            setTarget(state() == State.WALK || state() == State.HIT ? target : null);
            hitIn--;
            diveIn--;
            State was = state();
            for (int n = goes.steps(stateTicks, blowAt(was), entityData.get(WARNS)); n > 0 && state() == was; n--) {
                stateTicks++;
                does(target);
            }
        }
    }

    private void does(@Nullable LivingEntity target) {
        switch (state()) {
            case CLIMB -> climb(target);
            case FALL -> {
                if (stateTicks >= FALLS) {
                    discard();
                }
            }
            case JUMP -> {
                if (stateTicks > 3 && onGround() || stateTicks > 40) {
                    setState(State.WALK);
                }
            }
            case WALK -> walk(target);
            case HIT -> hit(target);
            case GRAB -> setDeltaMovement(Vec3.ZERO);
            case CROUCH -> crouch();
            case DIVE -> dive();
            case MISS -> {
                if (stateTicks >= MISSES) {
                    setState(State.WALK);
                }
            }
            case PIN -> pin();
        }
    }

    private void climb(@Nullable LivingEntity target) {
        setDeltaMovement(Vec3.ZERO);
        if (stateTicks == 1) {
            playSe("something.se.se_bs_popping", 0.35F, 0.6F + random.nextFloat() * 0.2F);
        }
        if (target != null && stateTicks <= RISES) {
            face(target.position());
        }
        if (stateTicks == RISES || stateTicks > RISES && stateTicks % 17 == 0) {
            playSe("blackspace.se.se_bed_shuffle", 0.35F, 0.6F + random.nextFloat() * 0.3F);
        }
        if (stateTicks >= RISES + trembles) {
            Vec3 way = Vec3.directionFromRotation(0, getYRot());
            setState(State.JUMP);
            setDeltaMovement(way.x * JUMP_ALONG, JUMP_UP, way.z * JUMP_ALONG);
            hasImpulse = true;
            setOnGround(false);
            playSe("blackspace.se.gen_jump", 0.7F, 0.75F + random.nextFloat() * 0.15F);
        }
    }

    private void walk(@Nullable LivingEntity target) {
        if (target == null) {
            getNavigation().stop();
            return;
        }
        if (diving(target)) {
            caught = (ServerPlayer) target;
            setState(State.CROUCH);
            playSe("blackspace.se.se_bs_strange_movement", 0.6F, 1.6F);
            return;
        }
        // (OMORI running past it: the blow begun before it is there, to land as it is.)
        boolean near = near(target, REACH - 0.25)
                || hitIn <= 0 && near(target, 3.2) && soon(target, rules().warning(BlackSpaceSheets.FACELESS_BLOW)).subtract(position()).horizontalDistance() < REACH - 0.25;
        if (!near && post != null) {
            if (post.subtract(position()).horizontalDistance() < 0.7) {
                getNavigation().stop();
                getLookControl().setLookAt(target, 30, 30);
                face(target.position());
            } else if (getNavigation().isDone() || (tickCount + getId()) % 4 == 0) {
                getNavigation().moveTo(post.x, post.y, post.z, 1);
            }
            return;
        }
        getLookControl().setLookAt(target, 30, 30);
        if (!near) {
            // (Its way looked for again now and then, not every tick: there are twenty of them.)
            if (getNavigation().isDone() || (tickCount + getId()) % 4 == 0) {
                getNavigation().moveTo(target, opening() ? 0.6 : 1);
            }
            return;
        }
        getNavigation().stop();
        face(target.position());
        if (hitIn <= 0 && !opening()) {
            setState(State.HIT);
        }
    }

    // ---------------------------------------------------------------- the dive

    /** Whether it dives at that one now: running, there long enough, at the right distance, no other at it. */
    private boolean diving(LivingEntity target) {
        FoeSkill dive = BlackSpaceSheets.FACELESS_DIVE;
        if (!rules().may(dive) || !runs() && !shaken || diveIn > 0 || tickCount < rules().wait(dive, DIVES_FROM) && !shaken || !onGround()
                || !(target instanceof ServerPlayer player) || !divedAt(player)) {
            return false;
        }
        double far = player.position().subtract(position()).horizontalDistance(), gets = Math.min(1, diveAlong() / DIVE_ALONG);
        // (One of KING CRAWLER's dives from right beside OMORI too: standing still there is no way out of it.)
        return far > (shaken ? SHAKEN_NEAREST : DIVE_NEAREST) * gets && far < DIVE_FURTHEST * gets && Math.abs(player.getY() - getY()) < 1.5;
    }

    private void crouch() {
        getNavigation().stop();
        if (caught == null || !Grip.open(caught)) {
            setState(State.WALK);
            return;
        }
        // (Where OMORI will be as it gets there, going on as it goes.)
        double far = caught.position().subtract(position()).horizontalDistance(), along = diveAlong();
        Vec3 to = soon(caught, (CROUCHES - stateTicks) * entityData.get(WARNS) / CROUCHES + (int) Math.round(far / along)).subtract(position()).multiply(1, 0, 1);
        face(position().add(to));
        if (stateTicks >= CROUCHES) {
            dive = to.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, getYRot()) : to.normalize();
            setState(State.DIVE);
            setDeltaMovement(dive.x * along, DIVE_UP, dive.z * along);
            hasImpulse = true;
            setOnGround(false);
            playSe("blackspace.se.gen_swish", 0.9F, 0.8F + random.nextFloat() * 0.15F);
        }
    }

    private void dive() {
        ServerPlayer player = caught;
        if (player != null && stateTicks <= DIVES && player.position().subtract(position()).horizontalDistance() < CATCHES
                && player.getY() - getY() < CATCHES_UP && getY() - player.getY() < 1.4 && Grip.open(player)) {
            setDeltaMovement(Vec3.ZERO);
            hit(player, dive);
            return;
        }
        if (stateTicks > DIVES || stateTicks > 3 && onGround()) {
            caught = null;
            diveIn = divesAgain();
            setDeltaMovement(getDeltaMovement().multiply(0.4, 1, 0.4));
            setState(State.MISS);
            playSe("blackspace.se.se_impact2", 0.5F, 1.1F);
            return;
        }
        setDeltaMovement(dive.x * diveAlong(), getDeltaMovement().y, dive.z * diveAlong());
        hasImpulse = true;
    }

    /** OMORI got: down on its back, it on top. */
    private void hit(ServerPlayer player, Vec3 way) {
        playSe("blackspace.se.se_bs_shocking", 1.2F, 1.15F);
        playSe("blackspace.se.se_impact2", 0.9F, 0.9F);
        hurtTarget(player, damageTo(player, rules().share(BlackSpaceSheets.FACELESS_DIVE)));
        if (!there(player)) {
            // (Its last.)
            caught = null;
            setState(State.MISS);
            return;
        }
        if (!rules().may(BlackSpaceSheets.FACELESS_PIN)) {
            // (It holds nobody down.)
            caught = null;
            diveIn = divesAgain();
            setState(State.MISS);
            return;
        }
        dive = way;
        setNoGravity(true);
        setState(State.PIN);
        ontop();
        Grip.take(player, this, true);
    }

    private void ontop() {
        Vec3 at = caught.position().subtract(dive.scale(ON_AWAY));
        setDeltaMovement(Vec3.ZERO);
        setPos(at.x, caught.getY() + ON_UP, at.z);
        face(caught.position());
    }

    private void pin() {
        getNavigation().stop();
        if (caught == null || !Grip.held(caught)) {
            letGo();
            return;
        }
        ontop();
        if (stateTicks % rules().wait(BlackSpaceSheets.FACELESS_PIN, PIN_HITS) == 0) {
            playSe("something.se.ba_basic_attack_soft", 0.7F, 0.85F + random.nextFloat() * 0.2F);
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            hurtTarget(caught, damageTo(caught, rules().share(BlackSpaceSheets.FACELESS_PIN)));
        }
    }

    // ---------------------------------------------------------------- its blow

    private void hit(@Nullable LivingEntity target) {
        getNavigation().stop();
        if (stateTicks == HITS) {
            playSe("something.se.ba_basic_attack_soft", 0.7F, 0.85F + random.nextFloat() * 0.2F);
            if (target != null && near(target, REACH + 0.3)) {
                doHurtTarget(target);
            }
        }
        if (stateTicks >= HIT_TICKS) {
            hitIn = rules().waitBasic(HIT_WAIT + random.nextInt(HIT_MORE));
            setState(State.WALK);
        }
    }

    private boolean near(LivingEntity target, double reach) {
        return target.position().subtract(position()).horizontalDistance() < reach && Math.abs(target.getY() - getY()) < 2;
    }

    // ---------------------------------------------------------------- hit

    /** Hit while it climbs, however softly: a cry, and down it goes, not to come up. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (state() == State.FALL) {
            return false;
        }
        if (state() == State.CLIMB) {
            if (level() instanceof ServerLevel level && amount > 0) {
                setState(State.FALL);
                level.broadcastDamageEvent(this, source);
                playSe("blackspace.se.se_bs_little_scream", 0.8F, 0.85F + random.nextFloat() * 0.3F);
                glitchBurst(10);
            }
            return true;
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean isPushable() {
        return !inHole() && state() != State.PIN && super.isPushable();
    }

    @Override
    public void knockback(double strength, double x, double z) {
        if (!inHole() && state() != State.PIN && state() != State.DIVE) {
            super.knockback(strength, x, z);
        }
    }

    @Override
    public boolean isPickable() {
        return state() != State.FALL && super.isPickable();
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) {
            if (!shaken) {
                MeatRoom.died(this);
            }
            if (state() == State.GRAB) {
                // (Beaten holding OMORI's leg: down its hole, as one stopped on its way out; not beaten on its feet.)
                setHealth(1);
                setState(State.FALL);
                playSe("blackspace.se.se_bs_little_scream", 0.9F, 0.85F + random.nextFloat() * 0.3F);
                glitchBurst(14);
                return;
            }
        }
        beatenBy = source.getEntity() instanceof ServerPlayer player ? player : getKillCredit() instanceof ServerPlayer credit ? credit : null;
        super.die(source);
    }

    @Override
    protected float goingPitch() {
        return 1.05F + 0.05F * who().ordinal();
    }

    @Override
    protected void gone() {
        if (!shaken) {
            MeatRoom.beaten(this, beatenBy);
        }
    }

    /** (Falling, its picture goes a long way down from where it is.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling().inflate(1);
        return inHole() ? box.expandTowards(0, -30, 0) : box;
    }
}
