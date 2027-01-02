package com.omori.omorimod.kitekid;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.KiteSheets;
import com.omori.omorimod.foe.book.Pace;
import com.omori.omorimod.network.FearRevealPayload;
import com.omori.omorimod.network.ShakePayload;
import com.omori.omorimod.network.SkillAnimationPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * KITE KID, corrupted (KiteKidFight): at the edge of his island he stands looking out over the drop, his back to whoever
 * comes, KID'S KITE out over the void on its string. Come near, he glitches, turns round (saying something: nonsense,
 * glitched; and again as he brags) and runs at them (the camera
 * held on him, as a fear showing itself: FearRevealPayload); then his bar (a fear's: client/FearBossBars) and the fight.
 * <p>
 * His skills are OMORI's KITE KID's, each shown before it comes, so it can be seen and got out of the way of:
 * <ul>
 *     <li>ATTACK: up close, a blow, after a moment's wind-up (red);</li>
 *     <li>a RUSH: he stops and aims at someone (a red line on the ground, steady once he won't turn any more), then runs
 *     along it, hitting all he meets; he never runs off the island. Dizzy after it, he takes a quarter more;</li>
 *     <li>BRAG (OMORI's "HA!"): hopping, bragging about his kite; done, HAPPY, ECSTATIC, then MANIC (quicker each time). Hit
 *     twice meanwhile, he is left stunned and no happier;</li>
 *     <li>REPAIR: his kite hurt (or gone), he kneels to mend it (a quarter of its HEART; gone, made again at half). Hit twice
 *     meanwhile, stunned;</li>
 *     <li>glitched kites called out of tears in the air about whoever he is after (shown a second before they come out).</li>
 * </ul>
 * Under half his HEART the glitch takes more of him: a burst, kites at once, two RUSHes one after the other, less to wait.
 * Beaten, the glitch takes all of him: he glitches out, and is gone as a television's picture goes, with a noise and a
 * burst of the glitch (KiteKidFight gives what he gave). Of each of his skills, what the settings of OMORI's enemies say
 * (foe/book/KiteSheets, omori-foes.toml).
 */
public class KiteKidEntity extends OmoriFoe {

    public enum State {
        /** At the edge, his back to the island, his kite out on its string. */
        IDLE,
        /** Turning round and running at whoever came (REVEAL_TICKS). */
        REVEAL,
        FIGHT,
        /** Beaten: glitching out, then gone (GOING_TICKS). */
        GOING
    }

    public enum Action {
        NONE, SWIPE, RUSH_AIM, RUSH, DIZZY, BRAG, CALL, REPAIR, STUNNED
    }

    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.INT);
    /** His RUSH's way (degrees, as a yaw) and whether it is set now (he won't turn any more). */
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> AIM_SET = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.BOOLEAN);
    /** Under half his HEART: the glitch has more of him. */
    private static final EntityDataAccessor<Boolean> WORSE = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.BOOLEAN);
    /** What he does now: when it comes, in its own ticks (0: nothing of it is seen coming); how long it is seen coming, as set (foe/book/Pace). */
    private static final EntityDataAccessor<Integer> COMES = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> WARNS = SynchedEntityData.defineId(KiteKidEntity.class, EntityDataSerializers.INT);

    /** The showing, in ticks: the glitch growing on him; turning round; his line; running at them; the fight. */
    public static final int REVEAL_GLITCH = 14, REVEAL_TURN = 18, REVEAL_FACING = 24, REVEAL_LINE = 26, REVEAL_RUN = 34, REVEAL_TICKS = 70;
    /** Beaten: how long he glitches out (ticks); the last of them his picture going, as a television's. */
    public static final int GOING_TICKS = 34, GOING_OFF = 8;
    /** His hits' shares of an OMORI's HEART (of his level): the blow (his kind's), the RUSH. */
    public static final float RUSH_SHARE = 0.18F;
    /** How fast (blocks a tick) and how long he rushes; how far ahead he looks for ground to rush on. */
    private static final double RUSH_SPEED = 0.85;
    public static final int RUSH_TICKS = 13;
    private static final double BASE_SPEED = 0.3;
    /**
     * What he does, in ticks; WORSE_: under half his HEART. His blow's wind-up, and what follows it; aiming a RUSH (right after
     * another, AGAIN), his way set so long before he goes; dizzy after it; bragging; calling his kites; mending one; stunned.
     */
    public static final int WIND_UP = 10, WORSE_WIND_UP = 7, SWUNG = 8, AIMING = 20, WORSE_AIMING = 14, AIMING_AGAIN = 10, AIM_SETS = 6,
            DIZZY_TICKS = 34, WORSE_DIZZY_TICKS = 26, BRAGS = 30, CALLS = 20, REPAIRS = 40, STUNNED_TICKS = 26;
    /** The while between whatever he does and the next (and up to so many more); till he may do some of it again, from when he did. */
    public static final int REST = 26, REST_MORE = 18, WORSE_REST = 16, WORSE_REST_MORE = 14, BRAG_WAIT = 260, CALL_WAIT = 420, WORSE_CALL_WAIT = 300,
            REPAIR_WAIT = 400;
    /** ...and as the fight starts: till the first thing he does, and the first of each of those. */
    private static final int FIRST = 24, FIRST_BRAG = 100, FIRST_CALL = 60, FIRST_REPAIR = 160;
    /** How many glitched kites he calls, how many RUSHES one after the other. */
    public static final int CALLED = 2, WORSE_CALLED = 3, WORSE_RUSHES = 2;
    /** Hits that stop his BRAG or REPAIR. */
    private static final int INTERRUPTING_HITS = 2;
    /** What he says, nonsense now, glitched (lang: kitekid.omori.noise.0 ..). */
    private static final int NOISES = 4;
    private static final Vector3f PINK = new Vector3f(1, 0.43F, 0.78F), CYAN = new Vector3f(0.17F, 0.96F, 1);
    /** For tests: what he does next in the fight (null: as he picks); whether he only does what he is told to. */
    @Nullable
    public static Action forceForTests;
    public static boolean holdForTests;
    /** For tests: why and where his last RUSH stopped. */
    public static String lastRushStopForTests = "";

    // ---------------------------------------------------------------- server
    private int actionTicks, cooldown, interruptHits, dashesLeft;
    private int bragCooldown, callCooldown, repairCooldown;
    private final Pace pace = new Pace();
    private final Set<UUID> dashHit = new HashSet<>();
    /** Where he was last tick of his RUSH. */
    @Nullable
    private Vec3 rushWas;
    private int revealTicks;
    @Nullable
    private UUID revealFor;
    @Nullable
    private final ServerBossEvent bossBar;
    /** How near a player must be to see his bar (blocks). */
    private static final double BAR_RANGE = 56;

    // ---------------------------------------------------------------- client
    /** When (its own tickCount) the client saw his action, or his state, last change. */
    private int actionSince, stateSince;

    public KiteKidEntity(EntityType<? extends KiteKidEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        xpReward = KiteKidKind.KITE_KID.orbs();
        setPersistenceRequired();
        // (His bar a fear's: client/FearBossBars draws it by its colour and notches, SomethingMob#isFearBar.)
        bossBar = level.isClientSide ? null : new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_12);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 100).add(Attributes.MOVEMENT_SPEED, BASE_SPEED)
                .add(Attributes.FOLLOW_RANGE, 48).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    public FoeKind foeKind() {
        return KiteKidKind.KITE_KID;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, State.IDLE.ordinal());
        builder.define(ACTION, Action.NONE.ordinal());
        builder.define(AIM, 0F);
        builder.define(AIM_SET, false);
        builder.define(WORSE, false);
        builder.define(COMES, 0);
        builder.define(WARNS, 0);
    }

    public State state() {
        return State.values()[Mth.clamp(entityData.get(STATE), 0, State.values().length - 1)];
    }

    void setState(State state) {
        entityData.set(STATE, state.ordinal());
    }

    public Action action() {
        return Action.values()[Mth.clamp(entityData.get(ACTION), 0, Action.values().length - 1)];
    }

    private void setAction(Action action) {
        int comes = comesAt(action);
        FoeSkill skill = skillOf(action);
        entityData.set(ACTION, action.ordinal());
        entityData.set(COMES, comes);
        entityData.set(WARNS, skill == null ? comes : rules().warning(skill, comes));
        actionTicks = 0;
        interruptHits = 0;
        pace.begins();
    }

    /** What that is in the settings (omori-foes.toml), or null: nothing of them. */
    @Nullable
    private static FoeSkill skillOf(Action action) {
        return switch (action) {
            case SWIPE -> KiteSheets.KITE_KID_SWIPE;
            case RUSH_AIM -> KiteSheets.KITE_KID_RUSH;
            case BRAG -> KiteSheets.KITE_KID_BRAG;
            case CALL -> KiteSheets.KITE_KID_CALL;
            case REPAIR -> KiteSheets.KITE_KID_REPAIR;
            default -> null;
        };
    }

    /** When that comes as he does it now, in its own ticks, as it comes (0: nothing of it is seen coming). */
    private int comesAt(Action action) {
        return switch (action) {
            case SWIPE -> worse() ? WORSE_WIND_UP : WIND_UP;
            case RUSH_AIM -> action() == Action.RUSH ? AIMING_AGAIN : worse() ? WORSE_AIMING : AIMING;
            case BRAG -> BRAGS;
            case CALL -> CALLS;
            case REPAIR -> REPAIRS;
            default -> 0;
        };
    }

    /** What he does now comes at that tick of its own (0: nothing of it is seen coming). */
    public int comes() {
        return entityData.get(COMES);
    }

    public float aim() {
        return entityData.get(AIM);
    }

    public boolean aimSet() {
        return entityData.get(AIM_SET);
    }

    /** Under half his HEART (the glitch has more of him). */
    public boolean worse() {
        return entityData.get(WORSE);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key)) {
            actionSince = tickCount;
        } else if (STATE.equals(key)) {
            stateSince = tickCount;
        }
    }

    /** Client: how far into what he does he is (its own ticks since his action last changed). */
    public float actionAge(float partialTick) {
        return Pace.age(tickCount - actionSince + partialTick, comes(), entityData.get(WARNS));
    }

    /** Client: ticks since his state last changed. */
    public int stateAge() {
        return tickCount - stateSince;
    }

    /** He comes as he is: NEUTRAL, until he brags. */
    @Override
    protected Emotion spawnEmotion() {
        return Emotion.NEUTRAL;
    }

    // ---------------------------------------------------------------- his goals: only his own

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new BossGoal());
    }

    @Override
    protected void addAttackGoals() {
    }

    /** Never gone by himself (KiteKidFight sees to him), never kept on disk: he is put there when he is wanted. */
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
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Beaten, he gives what OMORI's did to everyone who fought him (KiteKidFight), not only to who struck last. */
    @Override
    public boolean givesNothing() {
        return true;
    }

    // ---------------------------------------------------------------- shown, turning round

    /** He turns round to {@code seer} and runs at them; those {@code watching} have their eyes held on him meanwhile. */
    void reveal(ServerPlayer seer, List<ServerPlayer> watching) {
        setState(State.REVEAL);
        setAction(Action.NONE);
        revealTicks = 0;
        revealFor = seer.getUUID();
        setInvulnerable(true);
        playSe("mari.static", 1, 0.8F, true);
        for (ServerPlayer player : watching) {
            PacketDistributor.sendToPlayer(player, new FearRevealPayload(getId(), REVEAL_TICKS, 0, 12, REVEAL_RUN));
        }
    }

    /** Back to the edge, as he was (nobody left to fight): whole, calm, his back to the island. */
    void standAt(Vec3 spot) {
        setState(State.IDLE);
        setAction(Action.NONE);
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        moveTo(spot.x, spot.y, spot.z, 180, 0);
        setYHeadRot(180);
        yBodyRot = 180;
        setHealth(getMaxHealth());
        entityData.set(WORSE, false);
        if (EmotionUtil.get(this) != Emotion.NEUTRAL) {
            EmotionUtil.setAndSync(this, Emotion.NEUTRAL);
        }
        setInvulnerable(true);
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
    }

    private void revealTick() {
        int t = revealTicks++;
        ServerPlayer seer = revealFor == null || !(level() instanceof ServerLevel level) ? null
                : level.getServer().getPlayerList().getPlayer(revealFor);
        if (t == REVEAL_GLITCH) {
            playSe("mari.glitch", 1.2F, 0.7F, true);
            glitchBurst(12);
        }
        if (seer != null && t >= REVEAL_TURN && t < REVEAL_RUN) {
            // Round to them in two steps, as OMORI's characters turn: his side, then facing them.
            float facing = yawTo(seer.position());
            float yaw = t < REVEAL_FACING ? 180 + Mth.wrapDegrees(facing - 180) / 2 : facing;
            setYRot(yaw);
            yBodyRot = yaw;
            setYHeadRot(yaw);
        }
        if (t == REVEAL_LINE) {
            babble();
        }
        if (t == REVEAL_RUN) {
            // KID'S KITE's string snaps: it comes too.
            KiteKidFight.letKiteGo(this);
            playSe("se_bs_scare3", 1.4F, 1, false);
            playSe("ba_fly", 1, 1.2F, false);
        }
        if (seer != null && t >= REVEAL_RUN) {
            if (distanceTo(seer) > 2.6) {
                getNavigation().moveTo(seer, 1.7);
            } else {
                getNavigation().stop();
            }
        }
        if (t >= REVEAL_TICKS) {
            setState(State.FIGHT);
            setInvulnerable(false);
            cooldown = rules().wait(FIRST);
            bragCooldown = rules().wait(KiteSheets.KITE_KID_BRAG, FIRST_BRAG);
            callCooldown = rules().wait(KiteSheets.KITE_KID_CALL, FIRST_CALL);
            repairCooldown = rules().wait(KiteSheets.KITE_KID_REPAIR, FIRST_REPAIR);
        }
    }

    // ---------------------------------------------------------------- the fight

    private final class BossGoal extends Goal {
        BossGoal() {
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
            switch (state()) {
                case IDLE -> {
                    // Looking out over the drop, his back to the island.
                    getNavigation().stop();
                    setYRot(180);
                    yBodyRot = 180;
                    setYHeadRot(180);
                }
                case REVEAL -> revealTick();
                case FIGHT -> fightTick();
                case GOING -> getNavigation().stop();
            }
        }
    }

    /** His blows are for whoever is in their way, those he does not go after too (as he comes, whoever is no OMORI). */
    @Override
    public boolean spares(LivingEntity one) {
        return false;
    }

    /** Whether he ever does that, as set. */
    private boolean can(FoeSkill skill) {
        return rules().may(skill) && (skill.brings() == 0 || rules().many(skill) > 0);
    }

    /** Whom he goes after: the nearest of those in the fight. */
    @Nullable
    private LivingEntity target() {
        LivingEntity nearest = null;
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : KiteKidFight.fighters((ServerLevel) level())) {
            double d = distanceToSqr(player);
            if (d < best) {
                best = d;
                nearest = player;
            }
        }
        return nearest;
    }

    private void fightTick() {
        LivingEntity target = target();
        setTarget(target);
        if (target == null) {
            getNavigation().stop();
            return;
        }
        // Under half his HEART: the glitch takes more of him (once).
        if (!worse() && getHealth() <= getMaxHealth() / 2) {
            entityData.set(WORSE, true);
            glitchBurst(30);
            playSe("se_bs_shocking", 1.3F, 0.8F, true);
            playSe("mari.glitch", 1.4F, 0.6F, true);
            for (ServerPlayer player : KiteKidFight.fighters((ServerLevel) level())) {
                PacketDistributor.sendToPlayer(player, ShakePayload.INSTANCE);
            }
            if (can(KiteSheets.KITE_KID_CALL)) {
                callCooldown = 0;
                if (action() == Action.NONE) {
                    startAction(Action.CALL, target);
                    return;
                }
            }
        }
        bragCooldown--;
        callCooldown--;
        repairCooldown--;
        // Quicker as he gets happier (BRAG) and as the glitch takes more of him.
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(BASE_SPEED * (1 + 0.1 * happyTier()) * (worse() ? 1.12 : 1));
        Action was = action();
        if (was != Action.NONE) {
            // (As many of its own ticks as go by in this one: seen coming for longer, or less, than it comes.)
            for (int n = pace.steps(actionTicks, comes(), entityData.get(WARNS)); n > 0 && action() == was; n--) {
                actionTick(target);
            }
            return;
        }
        double distance = distanceTo(target);
        if (holdForTests) {
            getNavigation().stop();
            if (forceForTests != null) {
                startAction(pick(target, distance), target);
            }
            return;
        }
        // Between his skills: to them, a blow's reach off.
        if (distance > 2.4) {
            getNavigation().moveTo(target, 1.0);
        } else {
            getNavigation().stop();
            face(target.position());
        }
        getLookControl().setLookAt(target, 30, 30);
        if (--cooldown <= 0) {
            Action next = pick(target, distance);
            if (next == Action.NONE) {
                // (Nothing from where he is: nearer.)
                cooldown = rules().wait(REST);
            } else {
                startAction(next, target);
            }
        }
    }

    /** What he does next (each with its chance, as OMORI's AI picks; some only now and then), or NONE: nothing, as set, from so far off. */
    private Action pick(LivingEntity target, double distance) {
        if (forceForTests != null) {
            Action forced = forceForTests;
            forceForTests = null;
            return forced;
        }
        FlyingKite kite = KiteKidFight.kidsKite((ServerLevel) level());
        if (repairCooldown <= 0 && can(KiteSheets.KITE_KID_REPAIR) && (kite == null || kite.getHealth() < kite.getMaxHealth() * 0.6F)
                && random.nextFloat() < 0.5F) {
            return Action.REPAIR;
        }
        if (callCooldown <= 0 && can(KiteSheets.KITE_KID_CALL)
                && KiteKidFight.glitchedKites((ServerLevel) level()).size() < KiteKidFight.mostGlitched(this) && random.nextFloat() < 0.35F) {
            return Action.CALL;
        }
        if (bragCooldown <= 0 && can(KiteSheets.KITE_KID_BRAG) && happyTier() < 3 && random.nextFloat() < 0.3F) {
            return Action.BRAG;
        }
        // (A RUSH is not waited for: as often as set, of the times it would be one.)
        float rush = can(KiteSheets.KITE_KID_RUSH) ? rules().often(KiteSheets.KITE_KID_RUSH) : 0;
        if (distance <= 3.2) {
            return random.nextFloat() < 1 - (1 - 0.65F) * rush ? Action.SWIPE : Action.RUSH_AIM;
        }
        return rush >= 1 || random.nextFloat() < rush ? Action.RUSH_AIM : Action.NONE;
    }

    private void startAction(Action action, LivingEntity target) {
        setAction(action);
        getNavigation().stop();
        switch (action) {
            case SWIPE -> playSe("mari.static", 0.6F, 1.6F, true);
            case RUSH_AIM -> {
                dashesLeft = rules().many(KiteSheets.KITE_KID_RUSH, worse() ? WORSE_RUSHES : 1);
                aimAt(target, false);
                playSe("mari.static", 0.9F, 0.6F, true);
            }
            case BRAG -> {
                bragCooldown = rules().wait(KiteSheets.KITE_KID_BRAG, BRAG_WAIT);
                showAnimation(this, 162);
                playSe("ba_brag", 1.2F, 1, false);
                babble();
            }
            case CALL -> {
                callCooldown = rules().wait(KiteSheets.KITE_KID_CALL, worse() ? WORSE_CALL_WAIT : CALL_WAIT);
                playSe("mari.glitch", 1.1F, 1.1F, true);
                KiteKidFight.openTears(this, target, rules().many(KiteSheets.KITE_KID_CALL, worse() ? WORSE_CALLED : CALLED));
            }
            case REPAIR -> {
                repairCooldown = rules().wait(KiteSheets.KITE_KID_REPAIR, REPAIR_WAIT);
                playSe("ba_repair", 1.2F, 1, false);
            }
            default -> {
            }
        }
    }

    /** His skill, a tick of its own (actionTicks since it began); done, a while before the next (shorter as he gets worse). */
    private void actionTick(LivingEntity target) {
        int t = ++actionTicks, comes = comes();
        switch (action()) {
            case SWIPE -> {
                if (t < comes) {
                    face(target.position());
                } else if (t == comes) {
                    swipe();
                } else if (t >= comes + SWUNG) {
                    rest();
                }
            }
            case RUSH_AIM -> {
                // Turning after them until a moment before he goes: then his way is set (the line steadies).
                if (t < comes - AIM_SETS) {
                    aimAt(target, false);
                } else if (t == comes - AIM_SETS) {
                    aimAt(target, true);
                    playSe("se_bs_airbeam", 0.8F, 1.4F, false);
                }
                if (t >= comes) {
                    setAction(Action.RUSH);
                    dashHit.clear();
                    playSe("gen_swish", 1.2F, 0.8F, true);
                    playSe("ba_fly", 0.8F, 1.4F, false);
                }
            }
            case RUSH -> {
                Vec3 way = Vec3.directionFromRotation(0, aim());
                // (As fast as set, and as far as ever; faster than he comes, looked at as often along it.)
                int ticks = Math.max(1, Math.round(RUSH_TICKS / Math.max(0.1F, rules().times(FoeStat.SPEED))));
                double speed = ticks == RUSH_TICKS ? RUSH_SPEED : RUSH_SPEED * RUSH_TICKS / ticks;
                int looks = Math.max(1, (int) Math.ceil(speed / RUSH_SPEED - 1e-6));
                Vec3 next = position().add(way.scale(Math.max(speed, RUSH_SPEED) * 1.6));
                boolean edge = !groundAt(next);
                for (int i = 1; i < looks && !edge; i++) {
                    edge = !groundAt(position().lerp(next, i / (double) looks));
                }
                // Run into something (a tree, a pinwheel's pole): hardly moved since last tick (a graze slides on).
                boolean bumped = t > 2 && rushWas != null && position().subtract(rushWas).horizontalDistance() < speed * 0.3;
                rushWas = position();
                if (edge || bumped || t > ticks) {
                    rushWas = null;
                    lastRushStopForTests = (edge ? "edge" : t > ticks ? "far enough" : "bumped") + " at " + position() + " tick " + t
                            + " ahead " + next;
                    setDeltaMovement(Vec3.ZERO);
                    if (edge) {
                        // At the drop: he stops right there, teetering.
                        playSe("se_bs_popping", 0.8F, 0.6F, false);
                    }
                    if (--dashesLeft > 0) {
                        setAction(Action.RUSH_AIM);
                        playSe("mari.static", 0.9F, 0.8F, true);
                    } else {
                        setAction(Action.DIZZY);
                    }
                    return;
                }
                setYRot(aim());
                yBodyRot = aim();
                setYHeadRot(aim());
                setDeltaMovement(way.x * speed, getDeltaMovement().y, way.z * speed);
                if (level() instanceof ServerLevel level && t % 2 == 0) {
                    level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.2F),
                            getX(), getY() + 0.4, getZ(), 3, 0.3, 0.3, 0.3, 0);
                }
                for (int i = 0; i < looks; i++) {
                    rushHits(getBoundingBox().move(way.scale(speed * i / looks)).inflate(0.5), way);
                }
            }
            case DIZZY -> {
                if (level() instanceof ServerLevel level && t % 4 == 0) {
                    double a = t * 0.6;
                    level.sendParticles(ParticleTypes.CRIT, getX() + Math.cos(a) * 0.5, getY() + getBbHeight() + 0.1, getZ() + Math.sin(a) * 0.5,
                            1, 0, 0, 0, 0);
                }
                if (t >= rules().lasts(KiteSheets.KITE_KID_RUSH, worse() ? WORSE_DIZZY_TICKS : DIZZY_TICKS)) {
                    rest();
                }
            }
            case BRAG -> {
                if (t == 4 || t == 16) {
                    // Hopping about, bragging.
                    setDeltaMovement(getDeltaMovement().x, 0.38, getDeltaMovement().z);
                }
                if (t >= comes) {
                    Emotion now = EmotionUtil.get(this);
                    Emotion next = now == Emotion.HAPPY ? Emotion.ECSTATIC : now == Emotion.ECSTATIC || now == Emotion.MANIC ? Emotion.MANIC : Emotion.HAPPY;
                    EmotionUtil.setAndSync(this, next);
                    rest();
                }
            }
            case CALL -> {
                face(target.position());
                if (t >= comes) {
                    KiteKidFight.callKites(this);
                    rest();
                }
            }
            case REPAIR -> {
                FlyingKite kite = KiteKidFight.kidsKite((ServerLevel) level());
                if (kite != null && level() instanceof ServerLevel level && t % 3 == 0) {
                    // Mending it from here: the glitch's specks from his hands to it.
                    Vec3 from = position().add(0, 1.0, 0), to = kite.position().add(0, kite.getBbHeight() / 2, 0);
                    double k = (t % 12) / 12.0;
                    Vec3 at = from.lerp(to, k);
                    level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.0F), at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0);
                }
                if (t >= comes) {
                    KiteKidFight.repairKite(this);
                    rest();
                }
            }
            case STUNNED -> {
                if (t >= STUNNED_TICKS) {
                    rest();
                }
            }
            default -> rest();
        }
    }

    /** His RUSH going by there: whoever it hasn't hit yet hit, and knocked along it. */
    private void rushHits(AABB there, Vec3 way) {
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, there, e -> e != this && strikes(e) && !dashHit.contains(e.getUUID()))) {
            dashHit.add(hit.getUUID());
            if (hit.hurt(damageSources().mobAttack(this), damageTo(hit, rules().share(KiteSheets.KITE_KID_RUSH)))) {
                hit.knockback(0.7, -way.x, -way.z);
                hit.hurtMarked = true;
                showAnimation(hit, 123);
                playSe("ba_basic_attack_solid", 1.2F, 1, false);
            }
        }
    }

    /** Done: a while before the next (shorter as he gets worse, and happier). */
    private void rest() {
        boolean swiped = action() == Action.SWIPE;
        setAction(Action.NONE);
        entityData.set(AIM_SET, false);
        int least = worse() ? WORSE_REST : REST, more = worse() ? WORSE_REST_MORE : REST_MORE;
        int pause = Math.round((least + random.nextInt(more)) * (1 - 0.1F * happyTier()));
        cooldown = swiped ? rules().waitBasic(pause) : rules().wait(pause);
    }

    /** His BRAG or REPAIR stopped, hit enough meanwhile: stunned, and nothing comes of it. */
    private void interrupt() {
        setAction(Action.STUNNED);
        playSe("se_bs_shocking", 1, 1.3F, true);
        glitchBurst(10);
    }

    /** The blow: everyone just before him (within 3 blocks, in front of him), knocked back a little. */
    private void swipe() {
        playSe("gen_swish", 1.1F, 1.2F, true);
        Vec3 facing = Vec3.directionFromRotation(0, getYRot());
        for (LivingEntity hit : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3),
                e -> e != this && strikes(e))) {
            Vec3 to = hit.position().subtract(position());
            double across = Math.sqrt(to.x * to.x + to.z * to.z);
            if (across > 3 + hit.getBbWidth() / 2 || Math.abs(to.y) > 2.5) {
                continue;
            }
            if (across > 0.3 && (to.x * facing.x + to.z * facing.z) / across < 0.5) {
                continue;
            }
            if (hit.hurt(damageSources().mobAttack(this), damageTo(hit))) {
                hit.knockback(0.45, -facing.x, -facing.z);
                hit.hurtMarked = true;
                showAnimation(hit, 123);
                playSe("ba_basic_attack_solid", 1.1F, 1, false);
            }
        }
    }

    private void aimAt(LivingEntity target, boolean set) {
        float yaw = yawTo(target.position());
        entityData.set(AIM, yaw);
        entityData.set(AIM_SET, set);
        face(target.position());
    }

    private void face(Vec3 at) {
        float yaw = yawTo(at);
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    float yawTo(Vec3 at) {
        return (float) Math.toDegrees(Math.atan2(-(at.x - getX()), at.z - getZ()));
    }

    /** For tests: the yaw he would face {@code at} with. */
    public float yawToForTests(Vec3 at) {
        return yawTo(at);
    }

    /** For tests: whatever he was doing left off. */
    public void calmForTests() {
        setAction(Action.NONE);
        entityData.set(AIM_SET, false);
        getNavigation().stop();
    }

    /** Whether there is ground under {@code at} (a little down: not the drop off the island's edge). */
    private boolean groundAt(Vec3 at) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 3; dy++) {
            p.set(Mth.floor(at.x), Mth.floor(at.y) - dy, Mth.floor(at.z));
            if (!level().getBlockState(p).getCollisionShape(level(), p).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** How HAPPY he is (BRAG): 0, then HAPPY, ECSTATIC, MANIC. */
    public int happyTier() {
        return switch (EmotionUtil.get(this)) {
            case HAPPY -> 1;
            case ECSTATIC -> 2;
            case MANIC -> 3;
            default -> 0;
        };
    }

    // ---------------------------------------------------------------- hits on him

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean mortal = source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        if (!level().isClientSide && state() == State.IDLE && source.getEntity() instanceof Player player) {
            // (At the edge nothing hurts him; but he knows who it was: foe/book/Others#DEFENDS.)
            provoked(player);
        }
        if ((isInvulnerable() || state() != State.FIGHT) && !mortal) {
            return false;
        }
        Action now = action();
        boolean hurt = super.hurt(source, now == Action.DIZZY ? amount * 1.25F : amount);
        if (hurt && !level().isClientSide && (now == Action.BRAG || now == Action.REPAIR) && ++interruptHits >= INTERRUPTING_HITS) {
            interrupt();
        }
        return hurt;
    }

    // ---------------------------------------------------------------- every tick

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || bossBar == null) {
            return;
        }
        bossBar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        boolean shown = state() == State.FIGHT && isAlive();
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (!shown || player.level() != level() || player.distanceToSqr(this) > BAR_RANGE * BAR_RANGE) {
                bossBar.removePlayer(player);
            }
        }
        if (shown && tickCount % 10 == 0) {
            for (ServerPlayer player : ((ServerLevel) level()).players()) {
                if (player.distanceToSqr(this) < BAR_RANGE * BAR_RANGE && !bossBar.getPlayers().contains(player)) {
                    bossBar.addPlayer(player);
                }
            }
        }
        if (state() == State.IDLE && tickCount % 40 == 0 && random.nextFloat() < 0.5F) {
            // Now and then, standing there: a glitch.
            glitchBurst(3);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        if (bossBar != null) {
            bossBar.removePlayer(player);
        }
    }

    // ---------------------------------------------------------------- beaten

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) {
            return;
        }
        setState(State.GOING);
        setAction(Action.NONE);
        getNavigation().stop();
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        playSe("se_bs_shocking", 1.4F, 0.7F, true);
        playSe("mari.glitch", 1.5F, 0.5F, true);
        glitchBurst(40);
        KiteKidFight.beaten(this);
    }

    /**
     * Beaten, not a mob's fall over: glitching out (GOING_TICKS), bursts of the glitch's specks and its noises; at the
     * end his picture goes as a television's does (client), and he is gone in a burst.
     */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level().isClientSide || !(level() instanceof ServerLevel level)) {
            return;
        }
        if (deathTime % 4 == 0 && deathTime < GOING_TICKS - GOING_OFF) {
            glitchBurst(8);
            playSe("mari.glitch", 0.9F, 0.6F + random.nextFloat() * 0.9F, true);
        }
        if (deathTime == GOING_TICKS - GOING_OFF) {
            playSe("mari.tv_off", 1.4F, 0.9F, true);
        }
        if (deathTime >= GOING_TICKS && !isRemoved()) {
            Vec3 middle = position().add(0, getBbHeight() / 2, 0);
            level.sendParticles(new DustParticleOptions(PINK, 1.8F), middle.x, middle.y, middle.z, 30, 0.5, 0.7, 0.5, 0);
            level.sendParticles(new DustParticleOptions(CYAN, 1.8F), middle.x, middle.y, middle.z, 30, 0.5, 0.7, 0.5, 0);
            level.sendParticles(ParticleTypes.POOF, middle.x, middle.y, middle.z, 16, 0.3, 0.5, 0.3, 0.05);
            level.sendParticles(ParticleTypes.FLASH, middle.x, middle.y, middle.z, 1, 0, 0, 0, 0);
            playSe("se_bs_shocking", 1.4F, 1.3F, true);
            remove(RemovalReason.KILLED);
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    // ---------------------------------------------------------------- shown, heard

    /** Specks of the glitch (TV GIRL's pink and cyan) bursting off him. */
    void glitchBurst(int count) {
        if (level() instanceof ServerLevel level) {
            level.sendParticles(new DustParticleOptions(random.nextBoolean() ? PINK : CYAN, 1.3F), getX(), getY() + getBbHeight() / 2, getZ(),
                    count, 0.4, 0.7, 0.4, 0);
        }
    }

    /** Something said, over him: nonsense, glitched (a line of NOISES, any). */
    void babble() {
        com.omori.omorimod.message.OverheadText.say(this, "kitekid." + OmoriMod.MOD_ID + ".noise." + random.nextInt(NOISES));
    }

    /** OMORI's animation {@code animation} on {@code on} ("something:" + its id: SkillAnimations), for whoever sees them. */
    void showAnimation(LivingEntity on, int animation) {
        if (level() instanceof ServerLevel) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(on, new SkillAnimationPayload(getId(), on.getId(), "something:" + animation, 0));
        }
    }

    /**
     * A sound at him: one of OMORI's battle sounds (something.se.*) or, {@code own}, one of the mod's by its id
     * ("mari.glitch", "gen_swish" as blackspace.se.gen_swish).
     */
    void playSe(String name, float volume, float pitch, boolean own) {
        level().playSound(null, getX(), getY(), getZ(), sound(name, own), SoundSource.HOSTILE, volume, pitch);
    }

    static SoundEvent sound(String name, boolean own) {
        String id = !own ? "something.se." + name : name.equals("gen_swish") || name.equals("se_bs_shocking") ? "blackspace.se." + name : name;
        return SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, id));
    }

    @Override
    @Nullable
    protected SoundEvent getAmbientSound() {
        return null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PLAYER_HURT;
    }

    @Override
    public float getVoicePitch() {
        // A kid's voice.
        return 1.35F + (random.nextFloat() - 0.5F) * 0.1F;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.MARI_GLITCH.get();
    }

    /** (His rush seen coming: the line on the ground ahead of him drawn even when he isn't on screen.) */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB box = super.getBoundingBoxForCulling();
        return action() == Action.RUSH_AIM ? box.inflate(RUSH_SPEED * RUSH_TICKS + 1, 1, RUSH_SPEED * RUSH_TICKS + 1) : box;
    }

    /** How long his RUSH's line on the ground is (blocks): as far as he would go. */
    public static double rushLength() {
        return RUSH_SPEED * RUSH_TICKS;
    }
}
