package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.followup.FrenzyChart;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.network.HappyActPayload;
import com.omori.omorimod.network.HappyStepPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.R_WRIST;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ease;

/**
 * A HAPPY OMORI's follow-ups (followup/HappyFollowUps: SPRINT, TRICKSHOT, FRENZY) as they are seen, and what of them is
 * this client's own player's doing. The server says what is happening (network/HappyActPayload: who, what, to whom, for
 * how long); here:
 * <ul>
 * <li>everyone in one of them is posed by its motion (client/HappyMotion, put on the model as client/FollowUpClient
 * does its own): its run, a stride's cycle gone round by the ground it really covers, more and more of it the faster it
 * goes; its dash, its throw, its drop kick, its start, its cuts as their marks come ({@link #upper}), its last cut, its
 * slip; and those it is done to, its knife in them or driven on before it, shown right before it wherever word of them
 * has got to ({@link #onRenderLivingPre});</li>
 * <li>this client's player's body is the motion's, not its keys' ({@link #onPlayerTick}): its dash past its target's
 * side; its run at whom its knife is in, faster and faster, and its leap, said to the server as it is near enough
 * (network/HappyStepPayload); FRENZY's run, straight on the way it looks, and its drive, turned with the mouse alone;</li>
 * <li>its TRICKSHOT and its FRENZY's drive are seen from behind it, out of its head (client/ChaseCamera), wider the
 * faster it goes; its knife out of its hand is client/ThrownKnife's, its marks client/FrenzyBar's, its last cut's frames
 * client/ImpactFrame's.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HappyClient {

    private static final Clip DASH = HappyMotion.dash(HappyFollowUps.DASH_CUTS, HappyFollowUps.DASH_TICKS),
            TOSS = HappyMotion.toss(HappyFollowUps.THROW_AT, HappyFollowUps.THROW_TICKS),
            DROPKICK = HappyMotion.dropkick(HappyFollowUps.KICK_AT, HappyFollowUps.DROPKICK_TICKS),
            WINDUP = HappyMotion.windup(HappyFollowUps.WINDUP_TICKS), BRAKE = HappyMotion.brake(HappyFollowUps.BRAKE_TICKS),
            FINISH = HappyMotion.finish(HappyFollowUps.FINISH_CUTS, HappyFollowUps.FINISH_TICKS), FAIL = HappyMotion.fail(HappyFollowUps.FAIL_TICKS);
    /** Its run: a stride's cycle for this much ground (blocks), never quicker than in this many ticks (faster than that, its strides are longer). */
    private static final float STRIDE = 3.0F, QUICKEST = 3.4F;
    /** From one moment of a skill to the next, and out of one cut short: over this many ticks. */
    private static final float CROSS = 2.5F, CUT_SHORT = 3;
    /** Its body turned to face what its motion has it face: at most this much a tick (degrees). */
    private static final float FACE_TURN = 45;
    /** SPRINT's dash: no faster than this (blocks a tick). */
    private static final double DASH_FASTEST = 2.4;
    /** How fast one running at a speed of 1 goes along the ground (blocks a tick: the game's own, its push each tick against what the ground takes). */
    private static final double GROUND_SPEED = 0.98 / (1 - 0.546);
    /** FRENZY's slides: stopping its run; after its last cut; slipped, its knife in the ground (ticks to a stop). */
    private static final float BRAKE_SLIDES = 10, FINISH_SLIDES = 14, FAIL_SLIDES = 34;
    /** Its slip goes off this far to its right of the way it was going (degrees): by whom it drove on, not through it. */
    private static final float SLIP_ASIDE = 34;
    /** Its leap: how much higher than a straight line it goes at its middle (blocks: the least, and as much more at its hardest). */
    private static final double LEAP_ARC = 0.3, LEAP_ARC_MORE = 0.8;
    /** Whose motion never takes it up; whose is left to the game (its falls, its steps, its leaps); whose is said. */
    private static final int ON_FLOOR = 0, FREE = 1, SET = 2;

    /** FRENZY's cuts as their marks have them: when (two marks at once: one cut), and which lane's. */
    private static final float[] CUT_TIMES;
    private static final int[] CUT_LANES;

    static {
        List<FrenzyChart.Mark> marks = FrenzyChart.marks();
        float[] times = new float[marks.size()];
        int[] lanes = new int[marks.size()];
        int n = 0;
        for (int i = 0; i < FrenzyChart.chord(); i++) {
            if (n > 0 && marks.get(i).at() - times[n - 1] < 0.01F) {
                continue;
            }
            times[n] = marks.get(i).at();
            lanes[n++] = marks.get(i).lane();
        }
        CUT_TIMES = java.util.Arrays.copyOf(times, n);
        CUT_LANES = java.util.Arrays.copyOf(lanes, n);
        HappyActPayload.clientHandler = HappyClient::handle;
    }

    /** Someone in one of them: what (HappyActPayload's), with whom (an entity's id; -1: nobody), since when, for how long, and its number. */
    private static final class Act {
        final int act, other, ticks, data;
        final long start;
        /** When it is over (Util.getMillis): its time, or sooner (cut short). */
        long ends;
        boolean cutShort;
        /** What it showed as this began (its motion's things, and how much of them), gone from over {@link #CROSS} ticks. */
        @Nullable
        float[] from;
        float fromW;
        /** Its run: where in a stride's cycle it is, this tick and the last; how fast it goes along the ground (blocks a tick, as seen). */
        float phase, phaseO, speed;
        /** SPRINT: how much of its fastest it is at, this tick and the last; its dash: since when (0: none), past whom. */
        float charge, chargeO;
        long dashAt;
        int dashOther = -1;
        /** TRICKSHOT's run: since when its throw (its arm still going through it); 0: none. */
        long tossAt;
        /** Which way its body faces meanwhile (degrees); NaN: as it goes. */
        float faces = Float.NaN;
        /** One driven on: when the last cuts landed on it (Util.getMillis). */
        final long[] cuts = new long[4];
        int cutsIn;
        /** This client's player's own: what of it has been done already (its hand swung; its blow felt). */
        boolean seen, felt;

        Act(int act, int other, long start, int ticks, int data) {
            this.act = act;
            this.other = other;
            this.start = start;
            this.ticks = ticks;
            this.data = data;
            this.ends = start + ticks * 50L;
        }

        float time() {
            return (Util.getMillis() - start) / 50F;
        }

        boolean over() {
            return Util.getMillis() >= ends;
        }

        /** How far into its dash it is (ticks), or -1 (in none). */
        float dash() {
            float t = dashAt == 0 ? -1 : (Util.getMillis() - dashAt) / 50F;
            return t >= 0 && t < HappyFollowUps.DASH_TICKS ? t : -1;
        }
    }

    /** By entity id. The client's main thread only. */
    private static final Map<Integer, Act> ACTS = new HashMap<>();
    /** Whom a FRENZY drives on, by its id: who drives it; and since when it no longer does (0: it does), where it was shown then. */
    private static final class Carry {
        final int by;
        long letGo;
        Vec3 off = Vec3.ZERO;

        Carry(int by) {
            this.by = by;
        }
    }

    private static final Map<Integer, Carry> CARRIED = new HashMap<>();
    private static final long CARRY_GOES = 180;
    private static final Set<Integer> MOVED = new HashSet<>(), SHIFTED = new HashSet<>();

    // ---------------------------------------------------------------- this client's player's own

    /** This tick's way along the ground for its body ({@link #onPlayerTick}; null: left to itself), how its going up is ({@link #ON_FLOOR}...), and that, if said. */
    @Nullable
    private static Vec3 steers;
    private static int rise;
    private static double steersUp;
    /** Its dash: the way it goes, and where it is beside its target as it cuts (once there). */
    private static Vec3 dashWay = Vec3.ZERO;
    @Nullable
    private static Vec3 dashBeside;
    /** TRICKSHOT's run: whether its leap has been asked for; for how many ticks it has got nowhere, and whether that was said; where it was a tick ago. */
    private static boolean leapAsked, stuckSaid;
    private static int stuckFor;
    private static Vec3 wasAt = Vec3.ZERO;
    private static double asked;
    /** Its leap: from where, which way, and whether its kick has landed (its going up stopped there, once). */
    private static Vec3 leapFrom = Vec3.ZERO, leapWay = Vec3.ZERO;
    private static boolean kicked;
    /** A slide (stopping, its last cut, slipped): which way, and how fast as it began. */
    private static Vec3 slideWay = Vec3.ZERO;
    private static double slideFrom;
    /** Its camera: which way it looks along the ground (degrees, going after where its player looks); its drop kick's place to the side; when it was last put. */
    private static float chaseYaw;
    @Nullable
    private static Vec3 kickEye;
    /** ...and its slip's. */
    @Nullable
    private static Vec3 slipEye;
    private static long frameAt;
    /** How much wider it sees for how fast it goes (0 to 1), as shown now. */
    private static float rush;

    private HappyClient() {
    }

    // ---------------------------------------------------------------- what the server says

    private static void handle(HappyActPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (mc.level == null || me == null) {
            return;
        }
        boolean mine = payload.who() == me.getId();
        long now = Util.getMillis();
        Act was = ACTS.get(payload.who());
        if (was != null && was.over()) {
            was = null;
        }
        switch (payload.act()) {
            case HappyActPayload.NONE -> {
                // Cut short (its target gone, over before its time): out of its motion over a few ticks, not all at once.
                if (was != null) {
                    was.ends = Math.min(was.ends, now + (long) (CUT_SHORT * 50));
                    was.cutShort = true;
                }
                ThrownKnife.gone(payload.who());
                if (mine) {
                    FrenzyBar.end();
                }
                return;
            }
            case HappyActPayload.DASH -> {
                // SPRINT's own, over its run (which goes on after it).
                Act sprint = was != null && was.act == HappyActPayload.SPRINT ? was : begin(payload.who(), HappyActPayload.SPRINT, -1, payload.ticks(), 0, was, now);
                sprint.dashAt = now;
                sprint.dashOther = payload.target();
                sprint.charge = sprint.chargeO = 1;
                sprint.faces = facing(payload.who(), payload.target());
                sprint.seen = sprint.felt = false;
                if (mine) {
                    Entity target = mc.level.getEntity(payload.target());
                    Vec3 to = target == null ? Vec3.ZERO : target.position().subtract(me.position()).multiply(1, 0, 1);
                    dashWay = to.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, me.getYRot()) : to.normalize();
                    dashBeside = null;
                }
                return;
            }
            case HappyActPayload.CUT -> {
                // One of FRENZY's cuts landing: felt by whom it lands on, seen on it.
                Act driven = ACTS.get(payload.target());
                if (driven != null && driven.act == HappyActPayload.PUSHED) {
                    driven.cuts[driven.cutsIn++ % driven.cuts.length] = now;
                }
                Entity target = mc.level.getEntity(payload.target());
                if (target != null) {
                    for (int i = 0; i < 3; i++) {
                        mc.level.addParticle(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                                (mc.level.random.nextFloat() - 0.5) * 0.9, 0.2 + mc.level.random.nextFloat() * 0.4, (mc.level.random.nextFloat() - 0.5) * 0.9);
                    }
                }
                if (mine) {
                    CameraShake.shake(90, 40, 0.4F, true);
                }
                return;
            }
            default -> {
            }
        }
        Act begun = begin(payload.who(), payload.act(), payload.target(), payload.ticks(), payload.data(), was, now);
        switch (payload.act()) {
            case HappyActPayload.THROW -> {
                begun.faces = facing(payload.who(), payload.target());
                ThrownKnife.thrown(payload.who(), payload.target(), now + HappyFollowUps.THROW_AT * 50L, payload.data());
            }
            case HappyActPayload.CHARGE -> begun.tossAt = was != null && was.act == HappyActPayload.THROW ? was.start : 0;
            case HappyActPayload.DROPKICK -> {
                begun.faces = facing(payload.who(), payload.target());
                ThrownKnife.back(payload.who(), now + HappyFollowUps.KICK_AT * 50L);
            }
            case HappyActPayload.GLITCH -> ThrownKnife.glitch(payload.who(), payload.ticks());
            case HappyActPayload.PINNED, HappyActPayload.PUSHED -> begun.faces = facing(payload.who(), payload.target());
            case HappyActPayload.PUSH -> CARRIED.put(payload.target(), new Carry(payload.who()));
            case HappyActPayload.FAIL -> {
                // (Its slip goes off to one side, all of it turned that way: by whom it drove on, not through it.)
                Entity who = mc.level.getEntity(payload.who());
                begun.faces = who == null ? Float.NaN : who.getYRot() + SLIP_ASIDE;
            }
            default -> {
            }
        }
        if (mine) {
            mine(me, begun, was);
        }
    }

    /** That one seen in that from now (what it showed until now gone from smoothly: its stride kept). */
    private static Act begin(int who, int act, int other, int ticks, int data, @Nullable Act was, long now) {
        Minecraft mc = Minecraft.getInstance();
        Act begun = new Act(act, other, now, ticks, data);
        if (was != null && mc.level != null && mc.level.getEntity(who) instanceof LivingEntity living) {
            float[] v = new float[CHANNELS];
            float w = sample(was, living, mc.getTimer().getGameTimeDeltaPartialTick(false), v);
            if (w > 0.001F) {
                begun.from = v;
                begun.fromW = w;
            }
            begun.phase = was.phase;
            begun.phaseO = was.phaseO;
            begun.speed = was.speed;
        }
        ACTS.put(who, begun);
        return begun;
    }

    /** This client's own player's, as each moment of it begins. */
    private static void mine(LocalPlayer me, Act begun, @Nullable Act was) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 goes = me.getDeltaMovement();
        switch (begun.act) {
            case HappyActPayload.THROW, HappyActPayload.WINDUP -> {
                // (Whatever was carrying it up as it began, a leap: no further up.)
                if (goes.y > 0) {
                    me.setDeltaMovement(goes.x, 0, goes.z);
                }
                chaseYaw = me.getYRot();
            }
            case HappyActPayload.CHARGE -> {
                leapAsked = stuckSaid = false;
                stuckFor = 0;
                wasAt = me.position();
                asked = 0;
            }
            case HappyActPayload.DROPKICK -> {
                Entity target = me.level().getEntity(begun.other);
                Vec3 to = target == null ? Vec3.ZERO : target.position().subtract(me.position()).multiply(1, 0, 1);
                leapFrom = me.position();
                leapWay = to.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, me.getYRot()) : to.normalize();
                kicked = false;
                kickEye = null;
                if (target != null) {
                    // Its kick seen from one side: far enough for how hard it is, as near as the place lets it.
                    Vec3 middle = target.getBoundingBox().getCenter();
                    double far = 4.2 + 2.6 * begun.data / 100.0;
                    kickEye = SideShot.of(me, middle.subtract(leapWay.scale(2.2)), middle.add(leapWay.scale(2.2)), target.getY() + 1.7, 0.35, far, far * 0.7, 3);
                }
            }
            case HappyActPayload.PUSH -> {
                FrenzyBar.begin(begun.start);
                chaseYaw = me.getYRot();
            }
            case HappyActPayload.RUN, HappyActPayload.FINISH, HappyActPayload.FAIL -> {
                if (begun.act != HappyActPayload.RUN || begun.data == 1) {
                    FrenzyBar.end();
                    // (Its slip goes off to one side: by whom it drove on, not through it.)
                    slideWay = Vec3.directionFromRotation(0, me.getYRot() + (begun.act == HappyActPayload.FAIL ? SLIP_ASIDE : 0));
                    slideFrom = Math.max(goes.horizontalDistance(), was != null && was.act == HappyActPayload.PUSH ? pushSpeed(me, was.time()) : 0);
                }
                slipEye = null;
                if (begun.act == HappyActPayload.FAIL) {
                    // Seen from one side of where it slides: its right first (whom it drove on is left on its other side:
                    // not between the two), as far out as the place lets it.
                    Vec3 from = me.position().add(0, 1, 0), middle = from.add(slideWay.scale(Math.max(1.5, slideFrom * 5.5)));
                    Vec3 aside = new Vec3(-slideWay.z, 0, slideWay.x);
                    for (double far : new double[]{6.5, 5, 3.5}) {
                        for (int side = 1; side >= -1 && slipEye == null; side -= 2) {
                            Vec3 at = middle.add(aside.scale(far * side)).add(0, 1.0, 0);
                            if (me.level().getBlockState(BlockPos.containing(at)).isAir() && SideShot.seen(me, at, from) && SideShot.seen(me, at, middle)) {
                                slipEye = at;
                            }
                        }
                    }
                }
            }
            default -> {
            }
        }
        if (begun.act != HappyActPayload.PUSH && begun.act != HappyActPayload.FINISH && begun.act != HappyActPayload.FAIL
                && (begun.act != HappyActPayload.RUN || begun.data != 1)) {
            FrenzyBar.end();
        }
        if (mc.screen instanceof SkillWheelScreen && locks(begun)) {
            mc.setScreen(null);
        }
    }

    /**
     * Which way {@code who} faces in what is done with {@code other} (degrees, as a body's turn): towards it; NaN: as it
     * goes (nobody, or nobody to be seen here).
     */
    private static float facing(int who, int other) {
        Minecraft mc = Minecraft.getInstance();
        Entity one = mc.level == null ? null : mc.level.getEntity(who), two = mc.level == null || other < 0 ? null : mc.level.getEntity(other);
        return one == null || two == null || one == two ? Float.NaN : yawTo(two.position().subtract(one.position()));
    }

    /** Which way that is along the ground (degrees, as a body's turn); NaN: no way at all. */
    private static float yawTo(Vec3 way) {
        return way.x * way.x + way.z * way.z < 1e-4 ? Float.NaN : (float) Math.toDegrees(Math.atan2(-way.x, way.z));
    }

    // ---------------------------------------------------------------- its pose

    /** client/DefeatClient.pose: whether that one is seen in one of them now. */
    static boolean acting(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act != null && !act.over();
    }

    /**
     * Its pose at this moment (HumanoidModelMixin, by way of client/DefeatClient.pose): the model posed by its motion; what
     * of it bends, for client/BentLimbs to draw. Null: nothing of it (its own arm in its own eyes, set up with no time; or
     * a moment of it that shows nothing: SPRINT not yet running).
     */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Act act = ACTS.get(entity.getId());
        if (act == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[CHANNELS];
        float w = sample(act, entity, ageInTicks - entity.tickCount, v);
        return w <= 0.001F ? null : FollowUpClient.posed(model, v, w, w);
    }

    /** {@code a} (that much of it showing) gone from to {@code b}, {@code k} of the way: into {@code out}; how much of it shows. */
    private static float mix(float[] a, float wa, float[] b, float wb, float k, float[] out) {
        if (wa <= 0.001F) {
            System.arraycopy(b, 0, out, 0, CHANNELS);
            return wb * k;
        }
        if (wb <= 0.001F) {
            System.arraycopy(a, 0, out, 0, CHANNELS);
            return wa * (1 - k);
        }
        for (int c = 0; c < CHANNELS; c++) {
            out[c] = a[c] + (b[c] - a[c]) * k;
        }
        return wa + (wb - wa) * k;
    }

    /** That one's pose now, into {@code v}; how much of it shows (0: none). */
    private static float sample(Act act, LivingEntity entity, float partial, float[] v) {
        long now = Util.getMillis();
        if (now >= act.ends) {
            return 0;
        }
        float t = act.time(), w = moment(act, t, partial, now, v);
        if (act.from != null) {
            float k = ease(t / CROSS);
            if (k < 1) {
                w = mix(act.from, act.fromW, v, w, k, v);
            }
        }
        return act.cutShort ? w * ease((act.ends - now) / 50F / CUT_SHORT) : w;
    }

    /** The pose of that moment of it itself, {@code t} ticks in. */
    private static float moment(Act act, float t, float partial, long now, float[] v) {
        float phase = Mth.lerp(partial, act.phaseO, act.phase);
        switch (act.act) {
            case HappyActPayload.SPRINT -> {
                // Its run: more of it, and flatter out, the more of its fastest it is at; gone as its time is up.
                float charge = Mth.lerp(partial, act.chargeO, act.charge);
                HappyMotion.run(phase, ease((charge - 0.35F) / 0.65F), v);
                float w = ease(charge / 0.45F) * ease((act.ticks - t) / 4F);
                float dash = act.dash();
                if (dash >= 0) {
                    float[] d = new float[CHANNELS];
                    DASH.sample(dash, d);
                    w = mix(v, w, d, 1, DASH.weight(dash), v);
                }
                return w;
            }
            case HappyActPayload.THROW -> {
                TOSS.sample(t, v);
                return ease(t / TOSS.in);
            }
            case HappyActPayload.CHARGE -> {
                HappyMotion.run(phase, ease((act.speed - 0.3F) / 0.7F), v);
                float toss = act.tossAt == 0 ? -1 : (now - act.tossAt) / 50F;
                if (toss >= 0 && toss < TOSS.length) {
                    // (Its arm still going through its throw as it sets off.)
                    float[] d = new float[CHANNELS];
                    TOSS.sample(toss, d);
                    mix(v, 1, d, 1, TOSS.weight(toss), v);
                }
                return 1;
            }
            case HappyActPayload.DROPKICK -> {
                DROPKICK.sample(t, v);
                return ease((DROPKICK.length - t) / DROPKICK.out);
            }
            case HappyActPayload.PINNED -> {
                HappyMotion.pinned(t, Math.max(1, act.data), v);
                return ease(t / 1.5F);
            }
            case HappyActPayload.WINDUP -> {
                WINDUP.sample(t, v);
                return ease(t / WINDUP.in);
            }
            case HappyActPayload.RUN -> {
                if (act.data == 1) {
                    BRAKE.sample(t, v);
                    return ease((BRAKE.length - t) / BRAKE.out);
                }
                HappyMotion.run(phase, 1, v);
                return 1;
            }
            case HappyActPayload.PUSH -> {
                HappyMotion.run(phase, 0.3F, v);
                upper(t, v);
                return 1;
            }
            case HappyActPayload.FINISH -> {
                FINISH.sample(t, v);
                return ease((FINISH.length - t) / FINISH.out);
            }
            case HappyActPayload.FAIL -> {
                FAIL.sample(t, v);
                return ease((FAIL.length - t) / FAIL.out);
            }
            case HappyActPayload.PUSHED -> {
                HappyMotion.driven(phase, v);
                // (Knocked by each cut, to one side then the other, each dying away in a few ticks: as FINAL STRIKE's.)
                for (int i = 0; i < act.cuts.length; i++) {
                    float since = act.cuts[i] == 0 ? -1 : (now - act.cuts[i]) / 50F;
                    if (since < 0 || since > 9) {
                        continue;
                    }
                    float k = (float) (Math.exp(-since / 2.2) * Math.min(1, since / 0.6)), side = (i & 1) == 0 ? 1 : -1;
                    v[TORSO_PITCH] -= 0.22F * k;
                    v[FollowUpMotion.TORSO_ROLL] += 0.12F * k * side;
                    v[FollowUpMotion.TORSO_YAW] += 0.18F * k * side;
                    v[FollowUpMotion.HEAD_PITCH] -= 0.2F * k;
                    v[FollowUpMotion.HEAD_ROLL] += 0.1F * k * side;
                    v[ROOT_Z] -= 0.05F * k;
                }
                return ease(t / 2F);
            }
            default -> {
                return 0;
            }
        }
    }

    /**
     * FRENZY's cuts, {@code t} ticks into its drive: its chest, its head and its arms into {@code v} (its legs are its
     * run's). A cut for each mark, through its target as that mark is due (a mark missed: a cut that meets nothing); from
     * one cut into the next over what there is between the two; none left: its knife up before it, ready.
     */
    private static void upper(float t, float[] v) {
        int n = CUT_TIMES.length, j = 0;
        while (j + 1 < n && CUT_TIMES[j + 1] <= t) {
            j++;
        }
        float[] a = new float[CHANNELS], b = new float[CHANNELS];
        float since = t - CUT_TIMES[j];
        if (j + 1 >= n) {
            HappyMotion.cut(CUT_LANES[j], since, 3, 3, a);
            HappyMotion.ready(b);
            blend(a, b, ease((since - 2) / 3F), v);
            return;
        }
        float gap = CUT_TIMES[j + 1] - CUT_TIMES[j], part = gap * 2 / 3;
        HappyMotion.cut(CUT_LANES[j], since, part, part, a);
        HappyMotion.cut(CUT_LANES[j + 1], t - CUT_TIMES[j + 1], part, part, b);
        blend(a, b, ease(since / gap * 3 - 1), v);
    }

    /** Its upper half from {@code a} to {@code b}, {@code k} of the way, into {@code v}. */
    private static void blend(float[] a, float[] b, float k, float[] v) {
        for (int c = TORSO_PITCH; c <= L_ELBOW; c++) {
            v[c] = a[c] + (b[c] - a[c]) * k;
        }
        v[R_ARM_SPIN] = a[R_ARM_SPIN] + (b[R_ARM_SPIN] - a[R_ARM_SPIN]) * k;
        v[R_WRIST] = a[R_WRIST] + (b[R_WRIST] - a[R_WRIST]) * k;
    }

    /** Its knife's trail in its cuts (client/KnifeTrail's layer): its dash's, FRENZY's, its last. */
    static void trail(PoseStack pose, MultiBufferSource buffers, LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.over()) {
            return;
        }
        switch (act.act) {
            case HappyActPayload.SPRINT -> {
                float dash = act.dash();
                if (dash >= 0 && DASH.weight(dash) >= 0.98F) {
                    FollowUpClient.trail(pose, buffers, entity, dash, DASH::sample);
                }
            }
            case HappyActPayload.PUSH -> FollowUpClient.trail(pose, buffers, entity, act.time(), HappyClient::upper);
            case HappyActPayload.FINISH -> FollowUpClient.trail(pose, buffers, entity, act.time(), FINISH::sample);
            default -> {
            }
        }
    }

    /**
     * One driven on before a FRENZY shown right before who drives it, wherever word of it has got to: all of it, and all
     * that is drawn about it after (its HEART's bar, its aura: until the last of them is drawn, {@link #onRenderLivingShown}).
     * Before anything turns or tips it (this is where it is, not how it lies).
     */
    @SubscribeEvent(priority = EventPriority.LOW, receiveCanceled = true)
    public static void onRenderLivingCarried(RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() || CARRIED.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Minecraft mc = Minecraft.getInstance();
        Carry carry = CARRIED.get(entity.getId());
        // (This client's own player goes there itself.)
        if (carry == null || mc.level == null || entity == mc.player) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        if (carry.letGo == 0 && mc.level.getEntity(carry.by) instanceof LivingEntity by) {
            Vec3 there = HappyFollowUps.carriedTo(by, by.getPosition(event.getPartialTick()), by.getViewYRot(event.getPartialTick()), entity);
            carry.off = there.subtract(entity.getPosition(event.getPartialTick()));
            pose.pushPose();
            pose.translate(carry.off.x, carry.off.y, carry.off.z);
            SHIFTED.add(entity.getId());
        } else if (carry.letGo != 0) {
            // (Let go of: from where it was shown to where it is, quickly.)
            double left = 1 - ease((Util.getMillis() - carry.letGo) / (float) CARRY_GOES);
            pose.pushPose();
            pose.translate(carry.off.x * left, carry.off.y * left, carry.off.z * left);
            SHIFTED.add(entity.getId());
        }
    }

    /** The whole of it where its motion has it (moved in its own way, let down for its legs, turned, tipped over its feet). */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() || ACTS.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Act act = ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null ? 0 : sample(act, entity, event.getPartialTick(), v);
        if (w <= 0.001F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        MOVED.add(entity.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * w, (v[ROOT_Y] - FollowUpMotion.drop(v)) * w, v[ROOT_Z] * w);
        pose.mulPose(Axis.YP.rotation(v[ROOT_YAW] * w));
        pose.mulPose(Axis.XP.rotation(v[ROOT_PITCH] * w));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** ...and where it is shown put back, once all that goes with it is drawn. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderLivingShown(RenderLivingEvent.Post<?, ?> event) {
        if (SHIFTED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------- tick by tick

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (mc.level == null || me == null) {
            clear();
            return;
        }
        long now = Util.getMillis();
        ACTS.values().removeIf(Act::over);
        // Whom a FRENZY drives on: for as long as it does (through its last cut's winding up: until that cut).
        for (Map.Entry<Integer, Carry> entry : CARRIED.entrySet()) {
            Carry carry = entry.getValue();
            Act by = ACTS.get(carry.by);
            boolean drives = by != null && by.other == entry.getKey() && (by.act == HappyActPayload.PUSH
                    || by.act == HappyActPayload.FINISH && by.time() < HappyFollowUps.FINISH_CUTS);
            if (!drives && carry.letGo == 0) {
                carry.letGo = now;
            }
        }
        CARRIED.values().removeIf(carry -> carry.letGo != 0 && now - carry.letGo > CARRY_GOES);
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            if (mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                goes(entry.getValue(), living);
            }
        }
        Act mine = ACTS.get(me.getId());
        if (mine == null) {
            FrenzyBar.end();
            return;
        }
        own(mc, me, mine);
    }

    /** One of them a tick on: its stride by the ground it covered, how much of its fastest it is at, which way its body faces, what it raises. */
    private static void goes(Act act, LivingEntity entity) {
        double dx = entity.getX() - entity.xo, dz = entity.getZ() - entity.zo;
        float went = (float) Math.sqrt(dx * dx + dz * dz);
        act.speed += (went - act.speed) * 0.5F;
        act.phaseO = act.phase;
        act.phase += Math.min(went * HappyMotion.CYCLE / STRIDE, HappyMotion.CYCLE / QUICKEST);
        if (act.phase > 64 * HappyMotion.CYCLE) {
            act.phase -= 64 * HappyMotion.CYCLE;
            act.phaseO -= 64 * HappyMotion.CYCLE;
        }
        float dash = act.dash();
        if (act.act == HappyActPayload.SPRINT) {
            act.chargeO = act.charge;
            if (dash < 0) {
                // (As the server counts it: followup/HappyFollowUps#sprints.)
                boolean runs = entity.isSprinting() && went > 0.1F;
                act.charge = runs ? Math.min(1, act.charge + 1F / HappyFollowUps.SPRINT_RAMP) : Math.max(0, act.charge - 1F / HappyFollowUps.SPRINT_BRAKES);
                act.faces = Float.NaN;
            }
        }
        if (act.act == HappyActPayload.PINNED || act.act == HappyActPayload.PUSHED) {
            act.faces = facing(entity.getId(), act.other);
        }
        if (!Float.isNaN(act.faces)) {
            entity.yBodyRot = entity.yBodyRotO + Mth.clamp(Mth.wrapDegrees(act.faces - entity.yBodyRotO), -FACE_TURN, FACE_TURN);
        }
        // What its feet raise, the faster the more; flat out, sparks off them.
        boolean runs = act.act == HappyActPayload.CHARGE || act.act == HappyActPayload.PUSH || act.act == HappyActPayload.RUN || dash >= 0;
        if (runs && went > 0.25F && entity.onGround()) {
            BlockPos under = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
            BlockState ground = entity.level().getBlockState(under);
            int count = ground.isAir() ? 0 : Math.min(5, 1 + (int) (went * 3));
            for (int i = 0; i < count; i++) {
                entity.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        entity.getX() + (entity.getRandom().nextFloat() - 0.5) * 0.5, entity.getY() + 0.05, entity.getZ() + (entity.getRandom().nextFloat() - 0.5) * 0.5,
                        -dx * 2, 0.6 + went, -dz * 2);
            }
            if (went > 0.9F) {
                entity.level().addParticle(ParticleTypes.CRIT, entity.getX(), entity.getY() + 0.15, entity.getZ(), -dx * 0.4, 0.15, -dz * 0.4);
            }
        }
        if (dash >= 0 || act.act == HappyActPayload.CHARGE && went > 1.1F) {
            entity.level().addParticle(ParticleTypes.CLOUD, entity.getX() - dx * 0.5, entity.getY() + entity.getBbHeight() * 0.5, entity.getZ() - dz * 0.5, 0, 0.01, 0);
        }
    }

    /** This client's own player's, each tick once it has moved: what it sees and feels of it, what it says of it, its place said while the camera is off it. */
    private static void own(Minecraft mc, LocalPlayer me, Act mine) {
        float t = mine.time();
        switch (mine.act) {
            case HappyActPayload.SPRINT -> {
                float dash = mine.dash();
                if (dash >= HappyFollowUps.DASH_CUTS - 2 && !mine.seen) {
                    mine.seen = true;
                    me.swing(InteractionHand.MAIN_HAND, false);
                }
                if (dash >= HappyFollowUps.DASH_CUTS && !mine.felt) {
                    mine.felt = true;
                    CameraShake.shake(160, 40, 0.9F, true);
                }
            }
            case HappyActPayload.CHARGE -> {
                // Got nowhere for too long (a wall, a hole too deep): no more of it, said once.
                double went = me.position().subtract(wasAt).horizontalDistance();
                wasAt = me.position();
                stuckFor = !leapAsked && asked > 0.15 && went < asked * 0.25 ? stuckFor + 1 : 0;
                if (stuckFor >= 10 && !stuckSaid) {
                    stuckSaid = true;
                    PacketDistributor.sendToServer(new HappyStepPayload(HappyStepPayload.STUCK, 0, 0));
                }
            }
            case HappyActPayload.DROPKICK -> {
                if (t >= HappyFollowUps.KICK_AT && !mine.felt) {
                    mine.felt = true;
                    float power = mine.data / 100F;
                    CameraShake.shake(220 + Math.round(260 * power), 45, 1 + 1.8F * power, true);
                }
            }
            case HappyActPayload.FINISH -> {
                if (t >= HappyFollowUps.FINISH_CUTS && !mine.felt) {
                    mine.felt = true;
                    ImpactFrame.strike();
                    CameraShake.shake(420, 55, 2.4F, true);
                }
            }
            case HappyActPayload.FAIL -> {
                if (t >= 6 && !mine.felt) {
                    mine.felt = true;
                    CameraShake.blow(255, 100, 5);
                }
            }
            default -> {
            }
        }
        if (mc.getCameraEntity() != me && mc.getConnection() != null) {
            // (Its client says nothing of where it is while the camera is off it, its own or any other: told here.)
            mc.getConnection().send(new ServerboundMovePlayerPacket.PosRot(me.getX(), me.getY(), me.getZ(), me.getYRot(), me.getXRot(), me.onGround()));
        }
    }

    // ---------------------------------------------------------------- where its body goes

    /** Whether that moment of it leaves its player nothing to do (to move, hit, use): all but SPRINT out of its dash, FRENZY's run, and its knife glitching back. */
    private static boolean locks(Act act) {
        return switch (act.act) {
            case HappyActPayload.SPRINT -> act.dash() >= 0;
            case HappyActPayload.RUN -> act.data == 1;
            case HappyActPayload.GLITCH -> false;
            default -> true;
        };
    }

    /** Whether that moment of it is a run of its own making (it keeps running, whatever its keys say). */
    private static boolean runs(Act act) {
        return switch (act.act) {
            case HappyActPayload.SPRINT -> act.dash() >= 0;
            case HappyActPayload.RUN -> act.data != 1;
            case HappyActPayload.CHARGE, HappyActPayload.PUSH -> true;
            default -> false;
        };
    }

    /** client/FollowUpClient#locked: whether this client's player's keys do nothing now for one of these. */
    static boolean locked() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null || ACTS.isEmpty() ? null : ACTS.get(me.getId());
        return mine != null && !mine.over() && locks(mine);
    }

    /** client/OmoriKeys: whether this client's player is in one that leaves it no menu to open (FRENZY's run too: nothing but its knife). */
    static boolean busy() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null || ACTS.isEmpty() ? null : ACTS.get(me.getId());
        return mine != null && !mine.over() && (locks(mine) || mine.act == HappyActPayload.RUN);
    }

    /** How fast that one runs along the ground as it is now (blocks a tick), sprinting. */
    private static double sprint(LocalPlayer me) {
        return me.getAttributeValue(Attributes.MOVEMENT_SPEED) * (me.isSprinting() ? 1 : 1.3) * GROUND_SPEED;
    }

    private static double pushSpeed(LocalPlayer me, float t) {
        return sprint(me) * (HappyFollowUps.PUSH_FASTER + HappyFollowUps.PUSH_GAINS * Math.max(0, t) / 20);
    }

    /** Its motion along the ground for this tick, to be at {@code there} in {@code ticks} more (at once, if none are left), no faster than {@code fastest}. */
    private static Vec3 towards(LivingEntity me, Vec3 there, float ticks, double fastest) {
        Vec3 to = there.subtract(me.position()).multiply(1, 0, 1).scale(1 / Math.max(1, ticks));
        double fast = to.length();
        return fast > fastest ? to.scale(fastest / fast) : to;
    }

    /**
     * This client's player in one of them, each tick before it moves: where its body goes is the motion's, set here and
     * gone by the game as it is (as client/FollowUpClient does for its own).
     * <ul>
     * <li>SPRINT's dash: to beside its target (it on its right, {@link HappyFollowUps#DASH_BESIDE} blocks between the
     * two) in time for its cut, and on past it.</li>
     * <li>TRICKSHOT: still as it throws; then at whom its knife is in, faster each tick, turned to it; near enough, it asks
     * for its leap (once); its leap: up and over to it in an arc, both feet in it on the tick its kick lands, stopped dead
     * there a moment, then back off it and down.</li>
     * <li>One with that knife in it: thrown back by it (the server's doing), then where it is.</li>
     * <li>FRENZY: still as it sets itself; its run and its drive: straight on the way it looks (never up or down: the
     * mouse turns it, no more), at its speed for each; stopping, its last cut, slipped: sliding on the way it went, slower
     * and slower.</li>
     * <li>One driven on before a FRENZY: to right before who drives it, each tick.</li>
     * </ul>
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer me) || me != Minecraft.getInstance().player) {
            return;
        }
        steers = null;
        Act mine = ACTS.isEmpty() ? null : ACTS.get(me.getId());
        if (mine == null || mine.over()) {
            return;
        }
        float t = mine.time();
        rise = ON_FLOOR;
        switch (mine.act) {
            case HappyActPayload.SPRINT -> {
                float dash = mine.dash();
                if (dash < 0) {
                    return;
                }
                Entity target = me.level().getEntity(mine.dashOther);
                if (dashBeside == null && (dash >= HappyFollowUps.DASH_CUTS || target == null)) {
                    dashBeside = me.position();
                }
                if (dashBeside == null) {
                    Vec3 left = new Vec3(dashWay.z, 0, -dashWay.x);
                    Vec3 beside = target.position().add(left.scale((me.getBbWidth() + target.getBbWidth()) / 2 + HappyFollowUps.DASH_BESIDE));
                    steers = towards(me, beside, HappyFollowUps.DASH_CUTS - dash, DASH_FASTEST);
                } else {
                    steers = towards(me, dashBeside.add(dashWay.scale(HappyFollowUps.DASH_PAST)), HappyFollowUps.DASH_TICKS - dash, DASH_FASTEST);
                }
            }
            case HappyActPayload.THROW -> {
                steers = Vec3.ZERO;
                turnTo(me, mine.other, 40);
            }
            case HappyActPayload.CHARGE -> {
                steers = charge(me, mine, t);
                rise = FREE;
            }
            case HappyActPayload.DROPKICK -> leap(me, mine, t);
            case HappyActPayload.PINNED -> {
                // (Knocked back by it first: the server's doing.)
                if (t < mine.data) {
                    return;
                }
                steers = Vec3.ZERO;
            }
            case HappyActPayload.WINDUP -> steers = Vec3.ZERO;
            case HappyActPayload.RUN -> {
                if (mine.data == 1) {
                    steers = slideWay.scale(slideFrom * Math.pow(Math.max(0, 1 - t / BRAKE_SLIDES), 2));
                } else {
                    steers = Vec3.directionFromRotation(0, me.getYRot()).scale(sprint(me) * HappyFollowUps.RUN_FASTER);
                    rise = FREE;
                }
            }
            case HappyActPayload.PUSH -> {
                steers = Vec3.directionFromRotation(0, me.getYRot()).scale(pushSpeed(me, t));
                rise = FREE;
            }
            case HappyActPayload.FINISH -> steers = slideWay.scale(slideFrom * Math.pow(Math.max(0, 1 - t / FINISH_SLIDES), 1.5));
            case HappyActPayload.FAIL -> steers = slideWay.scale(slideFrom * Math.pow(Math.max(0, 1 - t / FAIL_SLIDES), 1.6));
            case HappyActPayload.PUSHED -> {
                if (!(me.level().getEntity(mine.other) instanceof LivingEntity by)) {
                    return;
                }
                Vec3 to = HappyFollowUps.carriedTo(by, by.position(), by.getYRot(), me).subtract(me.position()).multiply(1, 0, 1);
                steers = to.length() > 2.5 ? to.normalize().scale(2.5) : to;
                rise = FREE;
            }
            default -> {
                return;
            }
        }
        put(me);
        me.setSprinting(runs(mine));
    }

    /** This tick's way put on its body: along the ground just that; up, as that moment of it has it. */
    private static void put(LocalPlayer me) {
        if (steers == null) {
            return;
        }
        double up = me.getDeltaMovement().y;
        if (rise == ON_FLOOR) {
            // (Standing on the floor: as the game's own pull leaves one that stands there: client/FollowUpClient#hold.)
            up = up >= 0 ? (me.onGround() ? -0.0784 : 0) : up;
        } else if (rise == SET) {
            up = steersUp;
        }
        me.setDeltaMovement(steers.x, up, steers.z);
    }

    /** Its body and its eyes turned towards that one, at most that much (degrees). */
    private static void turnTo(LocalPlayer me, int other, float most) {
        Entity target = me.level().getEntity(other);
        float yaw = target == null ? Float.NaN : yawTo(target.position().subtract(me.position()));
        if (!Float.isNaN(yaw)) {
            me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - me.getYRot()), -most, most));
            me.setXRot(me.getXRot() * 0.6F);
        }
    }

    /** TRICKSHOT's run, a tick of it: at whom its knife is in, faster each tick; near enough for it, its leap asked for (once). */
    private static Vec3 charge(LocalPlayer me, Act mine, float t) {
        Entity target = me.level().getEntity(mine.other);
        asked = 0;
        if (target == null) {
            return Vec3.ZERO;
        }
        turnTo(me, mine.other, 30);
        Vec3 to = target.position().subtract(me.position()).multiply(1, 0, 1);
        double fast = Math.min(HappyFollowUps.CHARGE_FASTEST, HappyFollowUps.CHARGE_FROM + HappyFollowUps.CHARGE_FASTER * t);
        // (Never right into it: its leap takes it the rest of the way.)
        double left = to.length() - (me.getBbWidth() + target.getBbWidth()) / 2 - 0.9;
        if (!leapAsked) {
            // (Its leap begins as the server's word of it comes back: asked for that much sooner.)
            PlayerInfo info = Minecraft.getInstance().getConnection() == null ? null : Minecraft.getInstance().getConnection().getPlayerInfo(me.getUUID());
            double wait = 2 + Math.min(8, (info == null ? 0 : info.getLatency()) / 50.0);
            if (left <= Math.max(HappyFollowUps.LEAPS_FROM, fast * (HappyFollowUps.KICK_AT + wait))) {
                leapAsked = true;
                PacketDistributor.sendToServer(new HappyStepPayload(HappyStepPayload.LEAP, 0, 0));
            }
        }
        if (left <= 0.05 || to.lengthSqr() < 1e-6) {
            return Vec3.ZERO;
        }
        asked = Math.min(fast, left);
        return to.normalize().scale(asked);
    }

    /**
     * Its leap and drop kick, a tick of it: from where it left the floor up and over to its target in an arc (higher the
     * harder it is), its feet at its chest on the tick its kick lands; stopped dead there as it does; then off it, back
     * and down, as the game pulls it.
     */
    private static void leap(LocalPlayer me, Act mine, float t) {
        Entity target = me.level().getEntity(mine.other);
        int kick = HappyFollowUps.KICK_AT;
        if (t < kick && target != null) {
            float next = Math.min(1, (t + 1) / kick);
            Vec3 at = target.position().subtract(leapWay.scale(target.getBbWidth() / 2 + 0.2));
            double high = Mth.clamp(target.getY() + target.getBbHeight() * 0.55 - 0.16 - leapFrom.y, 0.4, 2.6);
            double arc = LEAP_ARC + LEAP_ARC_MORE * mine.data / 100.0;
            Vec3 there = new Vec3(Mth.lerp(next, leapFrom.x, at.x), leapFrom.y + high * next + arc * 4 * next * (1 - next), Mth.lerp(next, leapFrom.z, at.z));
            Vec3 to = there.subtract(me.position());
            steers = new Vec3(to.x, 0, to.z);
            steersUp = to.y;
            rise = SET;
            return;
        }
        if (!kicked) {
            // (Its kick: no further up, nor on.)
            kicked = true;
            me.setDeltaMovement(0, 0, 0);
        }
        float since = t - kick;
        if (since < 1.4F) {
            steers = Vec3.ZERO;
            steersUp = 0;
            rise = SET;
        } else {
            steers = since < 6.5F ? leapWay.scale(-0.2) : Vec3.ZERO;
            rise = FREE;
        }
    }

    /**
     * Its keys are nothing to where it goes in any of these ({@link #onPlayerTick}): what they would add to its body's way
     * is gone before the game moves it (in FRENZY's run its leaps stay its own); in a run of its own making it keeps
     * running (the least push forward there is, for the game to take it for still running: none that moves it).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (steers == null || event.getEntity() != Minecraft.getInstance().player || !(event.getEntity() instanceof LocalPlayer me)) {
            return;
        }
        Act mine = ACTS.get(me.getId());
        if (mine == null || mine.over()) {
            return;
        }
        Input input = event.getInput();
        boolean leaps = mine.act == HappyActPayload.RUN && mine.data != 1 && input.jumping;
        input.leftImpulse = 0;
        input.forwardImpulse = runs(mine) ? 1e-4F : 0;
        input.up = input.down = input.left = input.right = false;
        input.shiftKeyDown = false;
        input.jumping = leaps;
        put(me);
    }

    /** ...and still running as its tick ends (what it ran into, or its keys, stopped it for the game: not for this). */
    @SubscribeEvent
    public static void onPlayerTickEnds(PlayerTickEvent.Post event) {
        if (steers == null || !(event.getEntity() instanceof LocalPlayer me) || me != Minecraft.getInstance().player) {
            return;
        }
        Act mine = ACTS.get(me.getId());
        if (mine != null && !mine.over() && runs(mine)) {
            me.setSprinting(true);
        }
    }

    // ---------------------------------------------------------------- its camera

    /** Whether that moment of it is seen from out of its head. */
    private static boolean chased(Act act) {
        return switch (act.act) {
            case HappyActPayload.THROW, HappyActPayload.CHARGE, HappyActPayload.DROPKICK, HappyActPayload.PUSH, HappyActPayload.FINISH, HappyActPayload.FAIL -> true;
            default -> false;
        };
    }

    /**
     * Each frame: this client's player's TRICKSHOT and its FRENZY's drive seen from behind it (client/ChaseCamera).
     * <ul>
     * <li>TRICKSHOT: over its right shoulder as it throws and runs, further back the faster it goes; its drop kick from
     * one side, whom it kicks in the middle, and after it as it is thrown.</li>
     * <li>FRENZY's drive: from behind and well above, looking down before it: the two of them in the upper part of the
     * screen, its marks' bars under them; turned after it as its player turns it; its last cut a little from its right,
     * its slip from nearer.</li>
     * </ul>
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        long now = Util.getMillis();
        float dt = Math.min(0.1F, (now - frameAt) / 1000F);
        frameAt = now;
        Act mine = me == null || ACTS.isEmpty() ? null : ACTS.get(me.getId());
        if (mine != null && mine.over()) {
            mine = null;
        }
        float wide = mine == null ? 0 : switch (mine.act) {
            case HappyActPayload.CHARGE -> 0.25F + 0.75F * ease((mine.speed - 0.3F) / 1.2F);
            case HappyActPayload.PUSH -> 0.55F;
            case HappyActPayload.RUN -> mine.data == 1 ? 0 : 0.4F;
            default -> 0;
        };
        rush += (wide - rush) * (1 - (float) Math.exp(-dt * 6));
        if (mine == null || !chased(mine) || me.isSpectator()) {
            ChaseCamera.end();
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), t = mine.time();
        Vec3 feet = me.getPosition(partial);
        Entity target = me.level().getEntity(mine.other);
        // (Which way it looks along the ground: after where its player looks; its last cut and its slip: as it was.)
        if (mine.act != HappyActPayload.FINISH && mine.act != HappyActPayload.FAIL && mine.act != HappyActPayload.DROPKICK) {
            float to = target != null && mine.act != HappyActPayload.PUSH ? yawTo(target.getPosition(partial).subtract(feet)) : me.getViewYRot(partial);
            if (!Float.isNaN(to)) {
                chaseYaw += Mth.wrapDegrees(to - chaseYaw) * (1 - (float) Math.exp(-dt * 9));
            }
        }
        Vec3 ahead = Vec3.directionFromRotation(0, chaseYaw), right = new Vec3(-ahead.z, 0, ahead.x);
        Vec3 eye, looks;
        switch (mine.act) {
            case HappyActPayload.THROW, HappyActPayload.CHARGE -> {
                float fast = mine.act == HappyActPayload.CHARGE ? ease((mine.speed - 0.3F) / 1.2F) : 0;
                eye = feet.add(0, 2.15 + 0.3 * fast, 0).subtract(ahead.scale(3.3 + 1.7 * fast)).add(right.scale(0.95));
                looks = feet.add(0, 1.25, 0).add(ahead.scale(5));
            }
            case HappyActPayload.DROPKICK -> {
                Vec3 whom = target == null ? feet.add(leapWay.scale(2)) : target.getPosition(partial).add(0, target.getBbHeight() * 0.55, 0);
                eye = kickEye != null ? kickEye : feet.add(0, 2.3, 0).subtract(leapWay.scale(4)).add(new Vec3(-leapWay.z, 0, leapWay.x).scale(2.4));
                looks = whom.lerp(feet.add(0, 1, 0), t < HappyFollowUps.KICK_AT ? 0.35 : 0.15);
            }
            case HappyActPayload.PUSH -> {
                // (From behind it and well round to its right, above: whom it drives on is seen beside it, clear of OMORI and
                // of its aura, not hidden before it.)
                eye = feet.add(0, 2.7, 0).subtract(ahead.scale(3.1)).add(right.scale(3.9));
                looks = feet.add(0, -0.3, 0).add(ahead.scale(1.9)).add(right.scale(0.4));
                // (Its eyes level meanwhile: its player turns it, no more.)
                me.setXRot(me.getXRot() * 0.7F);
            }
            case HappyActPayload.FINISH -> {
                eye = feet.add(0, 2.6, 0).subtract(ahead.scale(2.9)).add(right.scale(4.1));
                Vec3 whom = target == null || t < HappyFollowUps.FINISH_CUTS ? feet.add(ahead.scale(1.6)) : target.getPosition(partial);
                looks = feet.add(0, 0.2, 0).add(ahead.scale(1.6)).lerp(whom.add(0, 0.6, 0), 0.45);
            }
            default -> {
                // (Its slip: from one side of where it slides, if the place lets it; all of its roll and its knife in the ground.)
                eye = slipEye != null ? slipEye : feet.add(0, 2.5, 0).subtract(ahead.scale(3.7)).add(right.scale(0.8));
                looks = feet.add(0, 0.6, 0);
            }
        }
        // (What it goes round: OMORI itself, its chest; its drop kick: whom it kicks.)
        Vec3 pivot = mine.act == HappyActPayload.DROPKICK && target != null ? target.getPosition(partial).add(0, target.getBbHeight() * 0.6, 0) : feet.add(0, 1.3, 0);
        ChaseCamera.put(pivot, eye, looks);
    }

    /**
     * No name over this client's own player seen from out of its head (in its own eyes it has none); nor over anyone
     * going head over heels (a drop kick, a slip: its name would go round with it).
     */
    @SubscribeEvent
    public static void onNameTag(net.neoforged.neoforge.client.event.RenderNameTagEvent event) {
        if (ACTS.isEmpty()) {
            return;
        }
        Act act = ACTS.get(event.getEntity().getId());
        if (act == null || act.over()) {
            return;
        }
        boolean own = event.getEntity() == Minecraft.getInstance().player && ChaseCamera.on();
        if (own || act.act == HappyActPayload.DROPKICK || act.act == HappyActPayload.FAIL) {
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    /** Nor is there anything to aim at with the camera out of its head: no crosshair. */
    @SubscribeEvent
    public static void onRenderLayer(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre event) {
        if (ChaseCamera.on() && event.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    /** Going that fast it sees wider. */
    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov event) {
        if (rush > 0.002F) {
            event.setFOV(event.getFOV() * (1 + 0.18F * rush));
        }
    }

    // ---------------------------------------------------------------- over

    private static void clear() {
        ACTS.clear();
        CARRIED.clear();
        steers = null;
        rush = 0;
        ChaseCamera.end();
        FrenzyBar.end();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: what that one is seen doing now (HappyActPayload's), or -1. */
    public static int actForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.act;
    }

    /** For tests: how far into it that one is (ticks), or -1. */
    public static float timeForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.time();
    }

    /** For tests: whether that one is in SPRINT's dash now. */
    public static boolean dashingForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act != null && !act.over() && act.dash() >= 0;
    }

    /** For tests: how much of its fastest that one's SPRINT is at as this client counts it (0 to 1), or -1. */
    public static float chargeForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() || act.act != HappyActPayload.SPRINT ? -1 : act.charge;
    }

    /** For tests: that one's pose now as it is shown (its motion's things, each by how much of its motion shows), or null. */
    @Nullable
    public static float[] shownForTests(LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null ? 0 : sample(act, entity, 1, v);
        if (w <= 0.001F) {
            return null;
        }
        for (int i = 0; i < v.length; i++) {
            v[i] *= w;
        }
        return v;
    }

    /** For tests: whether this client's player is seen from out of its head for one of these. */
    public static boolean cameraForTests() {
        return ChaseCamera.on();
    }

    /** For tests: whether that one is shown driven on before a FRENZY now. */
    public static boolean carriedForTests(Entity entity) {
        Carry carry = CARRIED.get(entity.getId());
        return carry != null && carry.letGo == 0;
    }

    /** For tests: that one as if told to be seen doing that, from now, for that long. */
    public static void showForTests(Entity entity, int target, int act, int ticks, int data) {
        handle(new HappyActPayload(entity.getId(), target, act, ticks, data));
    }
}
