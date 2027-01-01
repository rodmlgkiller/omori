package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.stranger.CocoonRenderer;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ease;

/**
 * A HAPPY OMORI's follow-ups (followup/HappyFollowUps: SPRINT, TRICKSHOT, FRENZY) as they are seen, and what of them is
 * this client's own player's doing. The server says what is happening (network/HappyActPayload: who, what, to whom, for
 * how long); here:
 * <ul>
 * <li>everyone in one of them is posed by its motion (client/HappyMotion, put on the model as client/FollowUpClient
 * does its own): its run, a stride's cycle gone round by the ground it really covers, more and more of it the faster it
 * goes; its dash, its throw, its drop kick, its start, its cuts as their marks come (client/HappyMotion.Flurry: each
 * another way, and each seen over whom it lands on, {@link #cut}), its last cut, its slip; and those it is done to, its
 * knife in them or driven on before it, shown right before it wherever word of them has got to
 * ({@link #onRenderLivingPre});</li>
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
    /** SPRINT's run's motion: all of it this many ticks after it begins to run (about what its body takes to get up to its speed, which it has at once). */
    private static final float GAIT_COMES = 4;
    /** Its body turned to face what its motion has it face: at most this much a tick (degrees). */
    private static final float FACE_TURN = 45;
    /** SPRINT's dash: no faster than this (blocks a tick). */
    private static final double DASH_FASTEST = 2.4;
    /** How fast one running at a speed of 1 goes along the ground (blocks a tick: the game's own, its push each tick against what the ground takes). */
    private static final double GROUND_SPEED = 0.98 / (1 - 0.546);
    /** FRENZY's slides: stopping its run; after its last cut; slipped, its knife in the ground (ticks to a stop). */
    private static final float BRAKE_SLIDES = 10, FINISH_SLIDES = 14, FAIL_SLIDES = 34;
    /** FRENZY at STRANGER's vines: how long (ticks) from its run to stood cutting them. */
    private static final int HELD_COMES = 3;
    /** Its slip goes off this far to its right of the way it was going (degrees): by whom it drove on, not through it. */
    private static final float SLIP_ASIDE = 34;
    /** Its leap: how much higher than a straight line it goes at its middle (blocks: the least, and as much more at its hardest). */
    private static final double LEAP_ARC = 0.3, LEAP_ARC_MORE = 0.8;
    /** Whose motion never takes it up; whose is left to the game (its falls, its steps, its leaps); whose is said. */
    private static final int ON_FLOOR = 0, FREE = 1, SET = 2;
    /**
     * A moment of a skill that another always follows (its start, then its run; its run, then its stopping: the server's
     * word of the next comes a tick or two after this one's own time is up, its ticks never shorter than a client's) is
     * kept up this long past its time (ms) for that word to come: no gap between the two, its body its motion's all through.
     */
    private static final long WAITS = 500, WAITS_WHOLE = 200;

    /** Whether that moment of one of them is always followed by another. */
    private static boolean waits(int act, int data) {
        return switch (act) {
            case HappyActPayload.WINDUP, HappyActPayload.THROW, HappyActPayload.CHARGE, HappyActPayload.PUSH -> true;
            case HappyActPayload.RUN -> data != 1;
            default -> false;
        };
    }

    /**
     * FRENZY's cuts as their marks have them: when (two marks at once: one cut of its arm), which of them each mark's is,
     * and whether a mark is the second of two at once (its cut seen over whom it lands on crosses the first's); and its
     * arm's cuts themselves, all of them in turn (client/HappyMotion.Flurry: every way a knife cuts, none twice running).
     */
    private static final float[] CUT_TIMES;
    private static final int[] MARK_CUT;
    private static final boolean[] MARK_SECOND;
    private static final HappyMotion.Flurry FLURRY;

    static {
        List<FrenzyChart.Mark> marks = FrenzyChart.marks();
        float[] times = new float[marks.size()];
        MARK_CUT = new int[marks.size()];
        MARK_SECOND = new boolean[marks.size()];
        int n = 0;
        for (int i = 0; i < FrenzyChart.chord(); i++) {
            if (n > 0 && marks.get(i).at() - times[n - 1] < 0.01F) {
                MARK_CUT[i] = n - 1;
                MARK_SECOND[i] = true;
                continue;
            }
            MARK_CUT[i] = n;
            times[n++] = marks.get(i).at();
        }
        MARK_CUT[FrenzyChart.chord()] = n - 1;
        CUT_TIMES = java.util.Arrays.copyOf(times, n);
        FLURRY = new HappyMotion.Flurry(CUT_TIMES);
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
        /**
         * SPRINT: how much of its fastest it is at (as the server counts it: all of it the tick it runs); how much of its
         * run's motion it is in, this tick and the last (its body takes a few ticks to get up to that speed: so does what
         * is seen of it); its dash: since when (0: none), past whom.
         */
        float charge, gait, gaitO;
        long dashAt;
        int dashOther = -1;
        /** FRENZY: how much it is stood before its target's vines, cutting them, this tick and the last (0 to 1). */
        float held, heldO;
        /** TRICKSHOT's run: since when its throw (its arm still going through it); 0: none. */
        long tossAt;
        /** Which way its body faces meanwhile (degrees); NaN: as it goes. */
        float faces = Float.NaN;
        /** One driven on: when the last cuts landed on it (Util.getMillis), and which way each went across it (to its own left: 1; right: -1) and up it. */
        final long[] cuts = new long[4];
        final float[] cutsAside = new float[4], cutsUp = new float[4];
        int cutsIn;
        /** This client's player's own: what of it has been done already (its hand swung; its blow felt). */
        boolean seen, felt;
        /** FRENZY's last cut: whether it has been seen over whom it lands on. */
        boolean slashed;
        /** Where it has been, a tick at a time, the last first (its trail: {@link #onRenderLevel}); how much of a trail it leaves (0 to 1), this tick and the last. */
        final java.util.ArrayDeque<Vec3> path = new java.util.ArrayDeque<>();
        float trail, trailO;

        Act(int act, int other, long start, int ticks, int data) {
            this.act = act;
            this.other = other;
            this.start = start;
            this.ticks = ticks;
            this.data = data;
            // (A moment of a skill that another always follows is kept up until that one comes: see WAITS.)
            this.ends = start + ticks * 50L + (waits(act, data) ? WAITS : 0);
        }

        float time() {
            return (Util.getMillis() - start) / 50F;
        }

        boolean over() {
            return Util.getMillis() >= ends;
        }

        /**
         * How much of it still shows, its own time over and what follows it not come yet: all of it for as long as that
         * ever takes ({@link #WAITS_WHOLE}); going after that, the longer it waits (what follows never came: out of its
         * motion little by little, not all at once).
         */
        float waited() {
            long late = Util.getMillis() - (start + ticks * 50L) - WAITS_WHOLE;
            return late <= 0 || cutShort || !waits(act, data) ? 1 : ease(1 - late / (float) (WAITS - WAITS_WHOLE));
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
    /** ...and how much of the streaks of its going fast are on its screen (0 to 1), as shown now. */
    private static float streaks;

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
                // (Begun in its SPRINT's last moments: all of its dash all the same, as the server has it. It used to end
                // with its SPRINT's own time, in the middle of its cut: its body left as that cut had it.)
                sprint.ends = Math.max(sprint.ends, now + HappyFollowUps.DASH_TICKS * 50L);
                sprint.charge = sprint.gait = sprint.gaitO = 1;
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
                // One of FRENZY's cuts landing (which of its marks' it is): seen over whom it lands on, felt by it. (This
                // client's own player's: seen already, the moment its key met that mark.)
                int index = payload.data();
                if (!mine || index < 0 || index >= cutSeen.length || !cutSeen[index]) {
                    cut(payload.who(), payload.target(), index, now);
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
                begun.faces = who == null ? Float.NaN : who.getYRot() + slipAside(begun);
            }
            default -> {
            }
        }
        if (mine) {
            mine(me, begun, was);
        }
    }

    // ---------------------------------------------------------------- FRENZY's cuts, as they are seen

    /** A cut of FRENZY's over whom it lands on: how long each of its picture's frames lasts (ms: over well before the next, even at its fastest). */
    private static final long CUT_FRAME = 45, LAST_CUT_FRAME = 70;
    /**
     * ...and how big (of a knife's slash as ever: its OMORI's camera is well behind the two of them, and a slash that size
     * is a thin thing from there): any of them, right across whom it lands on and out to both sides; one it spins into;
     * its last.
     */
    private static final float CUT_SIZE = 1.7F, SPUN_CUT_SIZE = 1.95F, LAST_CUT_SIZE = 3.0F;
    /** This client's own player's FRENZY: which of its marks' cuts have been seen already (as their keys met them, before the server's word of them). */
    private static boolean[] cutSeen = new boolean[0];
    /**
     * For tests: the last cut seen over anyone: {which mark's, which of the eight ways its arm cut, how far round its picture
     * was turned on the screen (degrees), whether it was the other way round, the way it went on the screen (degrees)}; how
     * many so far; and how many last cuts.
     */
    private static final float[] LAST_CUT = new float[5];
    private static int cutsSeen, lastCutsSeen;

    /** client/FrenzyBar: this client's own player's key has met that mark: its cut is seen at once, not when the server's word of it comes back. */
    static void cutNow(int index) {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null ? null : ACTS.get(me.getId());
        if (mine == null || mine.over() || mine.act != HappyActPayload.PUSH || index < 0 || index >= FrenzyChart.chord() || index >= cutSeen.length || cutSeen[index]) {
            return;
        }
        cutSeen[index] = true;
        cut(me.getId(), mine.other, index, Util.getMillis());
    }

    /**
     * One of FRENZY's cuts landing (the user's, having played it: "en frenzy faltan los slashes visuales cortando
     * rapidamente al objetivo desde diferentes direcciones"): OMORI's slash over whom it lands on, going across it the way
     * its arm's cut goes (each mark's another way: {@link #FLURRY}; the second of two marks at once: across the first), in
     * its knife's colour with its emotion's own beside it; sparks thrown that way; whom it lands on knocked that way; and
     * felt by this client's player, if it is its own.
     */
    private static void cut(int who, int whom, int index, long now) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || index < 0 || index >= MARK_CUT.length) {
            return;
        }
        int number = MARK_CUT[index];
        float[] way = FLURRY.way(number);
        float right = way[0], up = way[1], forward = way[2];
        if (MARK_SECOND[index]) {
            // (Across the first of the two: a level one, straight down; one straight up or down, level; any other, its mirror.)
            if (Math.abs(up) < 0.3F) {
                right = 0.15F;
                up = -1;
            } else if (Math.abs(right) < 0.3F) {
                right = 1;
                up = 0.1F;
            } else {
                right = -right;
            }
            forward = 0;
        }
        Act driven = ACTS.get(whom);
        if (driven != null && driven.act == HappyActPayload.PUSHED) {
            // (It faces who drives it on: that one's right is its own left.)
            int slot = driven.cutsIn++ % driven.cuts.length;
            driven.cuts[slot] = now;
            driven.cutsAside[slot] = Mth.clamp(right * 1.5F, -1, 1);
            driven.cutsUp[slot] = up;
        }
        Entity by = mc.level.getEntity(who);
        if (by != null && mc.level.getEntity(whom) instanceof LivingEntity target) {
            Vec3 ahead = Vec3.directionFromRotation(0, by instanceof LivingEntity living ? living.yBodyRot : by.getYRot()), aside = new Vec3(-ahead.z, 0, ahead.x);
            Vec3 goes = aside.scale(right).add(0, up, 0).add(ahead.scale(forward));
            int[] colours = trailColours(com.omori.omorimod.emotion.EmotionUtil.get(by));
            boolean spun = !MARK_SECOND[index] && FLURRY.spins(number);
            float[] seen = SlashEffects.cut(target, by.position().add(0, by.getBbHeight() * 0.75, 0), goes, knifeTint(by), colours[0], colours[1],
                    spun ? SPUN_CUT_SIZE : CUT_SIZE, CUT_FRAME, index);
            LAST_CUT[0] = index;
            LAST_CUT[1] = FLURRY.kind(number);
            LAST_CUT[2] = seen[0];
            LAST_CUT[3] = seen[1];
            LAST_CUT[4] = seen[2];
            cutsSeen++;
            // Sparks off it, the way its knife goes.
            net.minecraft.util.RandomSource random = mc.level.random;
            for (int i = 0; i < (spun ? 6 : 3); i++) {
                mc.level.addParticle(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.6, target.getZ(),
                        goes.x * 0.55 + (random.nextFloat() - 0.5) * 0.6, goes.y * 0.45 + 0.15 + random.nextFloat() * 0.3, goes.z * 0.55 + (random.nextFloat() - 0.5) * 0.6);
            }
        }
        if (mc.player != null && who == mc.player.getId()) {
            CameraShake.shake(90, 40, 0.4F, true);
        }
    }

    /** What that one's knife's cuts are drawn in (white; the RED KNIFE's: red), as its knife is shown. */
    private static int knifeTint(Entity by) {
        if (!(by instanceof LivingEntity living)) {
            return 0xFFFFFFFF;
        }
        com.omori.omorimod.item.KnifeKind knife = com.omori.omorimod.item.KnifeKind.of(KnifeDisplay.shown(living, InteractionHand.MAIN_HAND, living.getMainHandItem()));
        return knife == null ? 0xFFFFFFFF : knife.slashTint();
    }

    /**
     * For tests: {which mark's cut was last seen over anyone, which of the eight ways its arm went, how far round its picture
     * was turned (degrees), 1 if the other way round, the way it went on the screen (degrees), how many seen so far}.
     */
    public static float[] cutForTests() {
        return new float[]{LAST_CUT[0], LAST_CUT[1], LAST_CUT[2], LAST_CUT[3], LAST_CUT[4], cutsSeen};
    }

    /** For tests: how many of FRENZY's last cuts have been seen over whom they threw. */
    public static int lastCutsForTests() {
        return lastCutsSeen;
    }

    /** For tests: which of the eight ways FRENZY's arm cuts for that mark, and whether it spins into it. */
    public static int cutKindForTests(int mark) {
        return FLURRY.kind(MARK_CUT[mark]) + (FLURRY.spins(MARK_CUT[mark]) && !MARK_SECOND[mark] ? 100 : 0);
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
            begun.held = was.held;
            begun.heldO = was.heldO;
            // (Its trail goes on from one moment of it to the next.)
            begun.path.addAll(was.path);
            begun.trail = was.trail;
            begun.trailO = was.trailO;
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
                cutSeen = new boolean[FrenzyChart.count()];
                chaseYaw = me.getYRot();
            }
            case HappyActPayload.RUN, HappyActPayload.FINISH, HappyActPayload.FAIL -> {
                if (begun.act != HappyActPayload.RUN || begun.data == 1) {
                    FrenzyBar.end();
                    // (Its slip goes off to one side: by whom it drove on, not through it.)
                    slideWay = Vec3.directionFromRotation(0, me.getYRot() + (begun.act == HappyActPayload.FAIL ? slipAside(begun) : 0));
                    // (Stood at its target's vines, its last cut given there: no slide on into them.)
                    slideFrom = begun.act == HappyActPayload.FINISH && begun.held > 0.5F ? 0
                            : Math.max(goes.horizontalDistance(), was != null && was.act == HappyActPayload.PUSH ? pushSpeed(me, was.time()) : 0);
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
        return act.cutShort ? w * ease((act.ends - now) / 50F / CUT_SHORT) : w * act.waited();
    }

    /** The pose of that moment of it itself, {@code t} ticks in. */
    private static float moment(Act act, float t, float partial, long now, float[] v) {
        float phase = Mth.lerp(partial, act.phaseO, act.phase);
        switch (act.act) {
            case HappyActPayload.SPRINT -> {
                // Its run: more of it, and flatter out, as its body gets up to its speed; gone as its time is up.
                float gait = Mth.lerp(partial, act.gaitO, act.gait);
                HappyMotion.run(phase, ease((gait - 0.35F) / 0.65F), v);
                float w = ease(gait / 0.45F) * ease((act.ticks - t) / 4F);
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
                float held = Mth.lerp(partial, act.heldO, act.held);
                if (held > 0) {
                    float[] stood = new float[CHANNELS];
                    HappyMotion.planted(t, FLURRY, stood);
                    mix(v, 1, stood, 1, held, v);
                }
                FLURRY.upper(t, v);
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
                // (Knocked by each cut the way that cut goes across it: over to that side, its chest turned after it; thrown
                // back more by one that comes up it, less by one that comes down; each dying away in a few ticks.)
                for (int i = 0; i < act.cuts.length; i++) {
                    float since = act.cuts[i] == 0 ? -1 : (now - act.cuts[i]) / 50F;
                    if (since < 0 || since > 9) {
                        continue;
                    }
                    float k = (float) (Math.exp(-since / 2.2) * Math.min(1, since / 0.6)), side = act.cutsAside[i], up = act.cutsUp[i];
                    v[TORSO_PITCH] -= (0.2F + 0.12F * up) * k;
                    v[FollowUpMotion.TORSO_ROLL] += 0.14F * k * side;
                    v[FollowUpMotion.TORSO_YAW] -= 0.2F * k * side;
                    v[FollowUpMotion.HEAD_PITCH] -= (0.18F + 0.12F * up) * k;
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
            case HappyActPayload.PUSH -> FollowUpClient.trail(pose, buffers, entity, act.time(), (t, v) -> {
                // (Its cuts alone: what turns the whole of it, a spin, from none.)
                v[ROOT_YAW] = 0;
                FLURRY.upper(t, v);
            });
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
        // (This client's own player goes there itself; one in its vines stays where they are.)
        if (carry == null || mc.level == null || entity == mc.player || CocoonRenderer.closedRound(entity) > 0) {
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

    /** client/DrawnOver: where the head of that one is as its motion has it (FollowUpMotion#head), or null: in none of it. */
    @Nullable
    static org.joml.Vector3f head(LivingEntity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null ? 0 : sample(act, entity, partial, v);
        return w <= 0.001F ? null : FollowUpMotion.head(v, w, w);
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
        if (act.act == HappyActPayload.PUSH) {
            // (STRANGER in its vines is not driven on: at them, OMORI stands and cuts them.)
            Entity target = entity.level().getEntity(act.other);
            double round = target == null ? 0 : CocoonRenderer.closedRound(target);
            boolean at = round > 0 && entity.position().subtract(target.position()).horizontalDistance() < standsOff(round) + 0.5;
            act.heldO = act.held;
            act.held = at ? Math.min(1, act.held + 1F / HELD_COMES) : Math.max(0, act.held - 1F / HELD_COMES);
        }
        if (act.act == HappyActPayload.SPRINT) {
            act.gaitO = act.gait;
            if (dash < 0) {
                // (As the server counts it, followup/HappyFollowUps#sprints: at its fastest the tick it runs. What is seen
                // of it comes over the few ticks its body takes to get up to that speed.)
                boolean runs = entity.isSprinting() && went > 0.1F;
                act.charge = runs ? 1 : Math.max(0, act.charge - 1F / HappyFollowUps.SPRINT_BRAKES);
                act.gait = runs ? Math.min(1, act.gait + 1F / GAIT_COMES) : Math.max(0, act.gait - 1F / HappyFollowUps.SPRINT_BRAKES);
                act.faces = Float.NaN;
            }
        }
        // FRENZY's last cut, as it lands: seen over whom it throws, the biggest of them all, level, the way its arm goes.
        if (act.act == HappyActPayload.FINISH && !act.slashed && act.time() >= HappyFollowUps.FINISH_CUTS) {
            act.slashed = true;
            if (entity.level().getEntity(act.other) instanceof LivingEntity target) {
                Vec3 ahead = Vec3.directionFromRotation(0, entity.yBodyRot), aside = new Vec3(-ahead.z, 0, ahead.x);
                int[] colours = trailColours(com.omori.omorimod.emotion.EmotionUtil.get(entity));
                SlashEffects.cut(target, entity.position().add(0, entity.getBbHeight() * 0.75, 0), aside.add(0, -0.06, 0), knifeTint(entity), colours[0], colours[1],
                        LAST_CUT_SIZE, LAST_CUT_FRAME, 0);
                lastCutsSeen++;
            }
        }
        if (act.act == HappyActPayload.PINNED || act.act == HappyActPayload.PUSHED) {
            act.faces = facing(entity.getId(), act.other);
        }
        if (!Float.isNaN(act.faces)) {
            entity.yBodyRot = entity.yBodyRotO + Mth.clamp(Mth.wrapDegrees(act.faces - entity.yBodyRotO), -FACE_TURN, FACE_TURN);
        }
        // Its trail (the user's: "añade trails y effectos segun la velocidad a la que corra omori"): where it has been, and
        // how much of a trail it leaves: none at a run as any other, more the faster it goes (SPRINT: by how much of its
        // run's motion it is in, too: seen coming over the few ticks its body takes to get up to its speed).
        boolean runs = act.act == HappyActPayload.CHARGE || act.act == HappyActPayload.PUSH || act.act == HappyActPayload.RUN && act.data != 1 || dash >= 0;
        boolean sprints = act.act == HappyActPayload.SPRINT && act.gait > 0 && went > 0.1F;
        act.path.addFirst(entity.position());
        while (act.path.size() > TRAIL_TICKS + 3) {
            act.path.removeLast();
        }
        // (Seen soon: half of it already at a third of the way from the one speed to the other.)
        float fast = (float) Math.sqrt(Mth.clamp((went - TRAIL_FROM) / (TRAIL_FULL - TRAIL_FROM), 0, 1));
        if (sprints) {
            fast = Math.max(fast, 0.6F * act.gait * act.gait);
        }
        act.trailO = act.trail;
        act.trail += ((runs || sprints || act.act == HappyActPayload.DROPKICK ? fast : 0) - act.trail) * 0.45F;
        net.minecraft.util.RandomSource random = entity.getRandom();
        // SPRINT up to its speed, that very tick: a ring of dust thrown out from under it, heard (its knife reaches twice
        // as far, running: its player knows it by that).
        if (act.act == HappyActPayload.SPRINT && act.gaitO < 1 && act.gait >= 1 && dash < 0) {
            for (int i = 0; i < 14; i++) {
                double turn = Math.PI * 2 * i / 14;
                // (Puffs that rise: one that comes to lie on the ground is drawn black, lit as the block under it.)
                entity.level().addParticle(ParticleTypes.POOF, entity.getX(), entity.getY() + 0.3, entity.getZ(), Math.cos(turn) * 0.24, 0.07, Math.sin(turn) * 0.24);
            }
            entity.level().playLocalSound(entity.getX(), entity.getY(), entity.getZ(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP,
                    net.minecraft.sounds.SoundSource.PLAYERS, 0.45F, 1.8F, false);
        }
        // What its feet raise, the faster the more; faster still, sparks off them and puffs left hanging behind it; flat
        // out, white streaks after it.
        if ((runs || sprints) && went > 0.25F && entity.onGround()) {
            BlockPos under = BlockPos.containing(entity.getX(), entity.getY() - 0.2, entity.getZ());
            BlockState ground = entity.level().getBlockState(under);
            int count = ground.isAir() ? 0 : Math.min(6, (sprints && !runs ? 0 : 1) + Math.round(act.trail * 4) + (int) (went * 2));
            for (int i = 0; i < count; i++) {
                entity.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground),
                        entity.getX() + (random.nextFloat() - 0.5) * 0.5, entity.getY() + 0.05, entity.getZ() + (random.nextFloat() - 0.5) * 0.5,
                        -dx * 2, 0.6 + went, -dz * 2);
            }
            if (act.trail > 0.3F && random.nextFloat() < act.trail) {
                entity.level().addParticle(ParticleTypes.CRIT, entity.getX() + (random.nextFloat() - 0.5) * 0.4, entity.getY() + 0.15,
                        entity.getZ() + (random.nextFloat() - 0.5) * 0.4, -dx * 0.4, 0.15, -dz * 0.4);
            }
            if (act.trail > 0.5F && entity.tickCount % 2 == 0) {
                entity.level().addParticle(ParticleTypes.POOF, entity.getX() - dx * 0.4, entity.getY() + 0.35, entity.getZ() - dz * 0.4, -dx * 0.05, 0.07, -dz * 0.05);
            }
        }
        if (act.trail > 0.75F) {
            entity.level().addParticle(ParticleTypes.FIREWORK, entity.getX() + (random.nextFloat() - 0.5) * 0.6, entity.getY() + 0.3 + random.nextFloat() * 1.2,
                    entity.getZ() + (random.nextFloat() - 0.5) * 0.6, -dx * 0.25, 0, -dz * 0.25);
        }
        if (dash >= 0 || act.act == HappyActPayload.CHARGE && went > 1.1F) {
            entity.level().addParticle(ParticleTypes.CLOUD, entity.getX() - dx * 0.5, entity.getY() + entity.getBbHeight() * 0.5, entity.getZ() - dz * 0.5, 0, 0.01, 0);
        }
    }

    // ---------------------------------------------------------------- its trail

    /**
     * Its trail: how far back it goes at its longest (ticks); how fast it has to go for any of it and for all of it (blocks
     * a tick: a run as any other leaves none); its lines' places on its body (to its side, up: its shoulders and its
     * knees; blocks), how thick they are, how far behind it they begin and how long they are at most (blocks);
     * further than that last in one tick is no run: it was put elsewhere.
     */
    private static final int TRAIL_TICKS = 12;
    private static final float TRAIL_FROM = 0.34F, TRAIL_FULL = 0.8F, TRAIL_THICK = 0.06F, TRAIL_BEHIND = 0.3F, TRAIL_LONGEST = 9, TRAIL_JUMP = 5;
    private static final float[][] TRAIL_LINES = {{-0.3F, 1.2F}, {0.3F, 1.2F}, {-0.2F, 0.5F}, {0.2F, 0.5F}};
    /** For tests: how many trails were drawn in the last frame that had any, and when. */
    private static int trailsDrawn;
    private static long trailsAt;

    /** A trail's colours, by what who leaves it feels: at its body, and at its end (its emotion's own: HAPPY's yellow going to its pink). */
    private static int[] trailColours(com.omori.omorimod.emotion.Emotion feels) {
        return switch (feels) {
            case HAPPY -> new int[]{0xFFF27A, 0xFF8AE2};
            case ECSTATIC -> new int[]{0xFFE552, 0xFF4FD0};
            case MANIC -> new int[]{0xFFD42E, 0xFF2A6E};
            default -> new int[]{0xFFFFFF, 0xC8C8C8};
        };
    }

    /**
     * The trails of those that go fast in one of these (in the world itself: lines left along where its shoulders and its
     * knees have been over its last ticks, each two flat strips crossed so it is seen from any side, bright by its body
     * and gone at its end; the faster, the longer and the brighter). Not its own in its own eyes: it is behind it.
     */
    @SubscribeEvent
    public static void onRenderLevel(net.neoforged.neoforge.client.event.RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (ACTS.isEmpty() || event.getStage() != net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        com.mojang.blaze3d.vertex.VertexConsumer out = null;
        org.joml.Matrix4f m = event.getPoseStack().last().pose();
        int drawn = 0;
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            Act act = entry.getValue();
            float strength = Mth.lerp(partial, act.trailO, act.trail);
            if (strength < 0.04F || act.path.size() < 4 || !(mc.level.getEntity(entry.getKey()) instanceof LivingEntity entity)) {
                continue;
            }
            if (entity == mc.player && mc.getCameraEntity() == entity && mc.options.getCameraType().isFirstPerson()) {
                continue;
            }
            Vec3[] was = act.path.toArray(new Vec3[0]);
            // (As many ticks back as it is fast, and no further than so many blocks: at its very fastest it covers them in a few.)
            double step = Math.max(0.05, was[1].lerp(was[0], partial).distanceTo(was[2].lerp(was[1], partial)));
            // (Nor past where it was put somewhere else all at once: no line across the world to where it was before.)
            int unbroken = 0;
            while (unbroken + 1 < was.length && was[unbroken].distanceToSqr(was[unbroken + 1]) <= TRAIL_JUMP * TRAIL_JUMP) {
                unbroken++;
            }
            int n = Math.min(Math.min(unbroken - 2, Math.round(3 + (TRAIL_TICKS - 3) * strength)), Math.max(3, (int) Math.ceil(TRAIL_LONGEST / step)));
            if (n < 1) {
                continue;
            }
            // Where it was each tick back from now, as it is drawn (between its ticks), and which way it was going there.
            // From a little behind where it is: off its back, not through its body.
            Vec3[] at = new Vec3[n + 1], side = new Vec3[n + 1];
            double behind = Mth.clamp(TRAIL_BEHIND / step, 0, 1);
            for (int k = 0; k <= n; k++) {
                at[k] = was[k + 1].lerp(was[k], partial).lerp(was[k + 2].lerp(was[k + 1], partial), behind);
            }
            for (int k = 0; k <= n; k++) {
                Vec3 way = at[Math.max(0, k - 1)].subtract(at[Math.min(n, k + 1)]).multiply(1, 0, 1);
                side[k] = way.lengthSqr() < 1e-8 ? (k > 0 ? side[k - 1] : Vec3.ZERO) : new Vec3(-way.z, 0, way.x).normalize();
            }
            int[] colours = trailColours(com.omori.omorimod.emotion.EmotionUtil.get(entity));
            if (out == null) {
                out = buffers.getBuffer(net.minecraft.client.renderer.RenderType.debugQuads());
            }
            for (float[] line : TRAIL_LINES) {
                for (int k = 0; k < n; k++) {
                    float near = (float) k / n, far = (float) (k + 1) / n;
                    Vec3 a = at[k].add(side[k].scale(line[0])).add(0, line[1], 0).subtract(camera);
                    Vec3 b = at[k + 1].add(side[k + 1].scale(line[0])).add(0, line[1], 0).subtract(camera);
                    // (A piece for each tick back, each all of one colour and one thickness: thinner, fainter and nearer
                    // its end's colour, a step at a time. Blocks, not a beam.)
                    float wa = TRAIL_THICK * (0.7F + 0.6F * strength) * (1 - 0.75F * near), wb = wa;
                    float alphaA = 0.9F * Math.min(1, 0.35F + 0.75F * strength) * (float) Math.pow(1 - near, 1.2), alphaB = alphaA;
                    int colourA = between(colours[0], colours[1], near), colourB = colourA;
                    // (Upright, and flat: whichever way it is looked at from.)
                    trailPoint(out, m, a.x, a.y + wa, a.z, colourA, alphaA);
                    trailPoint(out, m, a.x, a.y - wa, a.z, colourA, alphaA);
                    trailPoint(out, m, b.x, b.y - wb, b.z, colourB, alphaB);
                    trailPoint(out, m, b.x, b.y + wb, b.z, colourB, alphaB);
                    trailPoint(out, m, a.x + side[k].x * wa, a.y, a.z + side[k].z * wa, colourA, alphaA);
                    trailPoint(out, m, a.x - side[k].x * wa, a.y, a.z - side[k].z * wa, colourA, alphaA);
                    trailPoint(out, m, b.x - side[k + 1].x * wb, b.y, b.z - side[k + 1].z * wb, colourB, alphaB);
                    trailPoint(out, m, b.x + side[k + 1].x * wb, b.y, b.z + side[k + 1].z * wb, colourB, alphaB);
                }
            }
            drawn++;
        }
        if (out != null) {
            buffers.endBatch(net.minecraft.client.renderer.RenderType.debugQuads());
            trailsDrawn = drawn;
            trailsAt = Util.getMillis();
        }
    }

    private static int between(int from, int to, float k) {
        return Math.round(Mth.lerp(k, from >> 16 & 255, to >> 16 & 255)) << 16 | Math.round(Mth.lerp(k, from >> 8 & 255, to >> 8 & 255)) << 8
                | Math.round(Mth.lerp(k, from & 255, to & 255));
    }

    private static void trailPoint(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f m, double x, double y, double z, int colour, float alpha) {
        out.addVertex(m, (float) x, (float) y, (float) z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (255 * Mth.clamp(alpha, 0, 1)));
    }

    /** For tests: how many trails were drawn in the last moments. */
    public static int trailsForTests() {
        return trailsAt > 0 && Util.getMillis() - trailsAt < 300 ? trailsDrawn : 0;
    }

    /** For tests: how much of a trail that one leaves now (0 to 1), or -1. */
    public static float trailForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.trail;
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

    /** How far from the middle of STRANGER's vines, going {@code round} blocks out (CocoonRenderer#closedRound), FRENZY stands to cut them. */
    private static double standsOff(double round) {
        return round + 0.65;
    }

    /** Which way FRENZY's slip goes, to the side of the way it ran (degrees): stood at STRANGER's vines, wider, clear of them. */
    private static float slipAside(Act act) {
        return act.held > 0.5F ? 100 : SLIP_ASIDE;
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
        if (speedGiven && (mine == null || mine.over() || mine.act != HappyActPayload.SPRINT)) {
            // (Its SPRINT over: what was given it here of its speed, if the server's own word has not taken its place.)
            speedGiven = false;
            AttributeInstance speed = me.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(SPEED_ID);
            }
        }
        if (mine == null || mine.over()) {
            return;
        }
        float t = mine.time();
        rise = ON_FLOOR;
        switch (mine.act) {
            case HappyActPayload.SPRINT -> {
                float dash = mine.dash();
                if (dash < 0) {
                    fastAtOnce(me);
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
                Entity target = me.level().getEntity(mine.other);
                double round = target == null ? 0 : CocoonRenderer.closedRound(target);
                if (round > 0) {
                    // (Its vines hold it where it is: OMORI goes up before them, stays there turned to it, and cuts them.)
                    Vec3 from = me.position().subtract(target.position()).multiply(1, 0, 1);
                    from = from.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, me.getYRot()).scale(-1) : from.normalize();
                    steers = towards(me, target.position().add(from.scale(standsOff(round))), 1, pushSpeed(me, t));
                    turnTo(me, mine.other, 30);
                } else {
                    steers = Vec3.directionFromRotation(0, me.getYRot()).scale(pushSpeed(me, t));
                    rise = FREE;
                }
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
        me.setSprinting(runs(mine) && mine.held < 0.5F);
    }

    /**
     * SPRINT's speed is this client's own player's the tick it runs (the user's, having played it: "que sprint llege a su
     * velocidad maxima instantaneamente al correr"), not when the server's word of it has come back (two or three ticks: its
     * client says it runs, the server gives it its speed, that is said back): the very thing the server gives it, by the
     * same name (followup/HappyFollowUps), so that whatever the server says of its speed takes its place as it comes.
     */
    private static final ResourceLocation SPEED_ID = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "sprint_followup");
    private static boolean speedGiven;

    private static void fastAtOnce(LocalPlayer me) {
        AttributeInstance speed = me.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null && me.isSprinting() && speed.getModifier(SPEED_ID) == null) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID, HappyFollowUps.SPRINT_FASTER, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            speedGiven = true;
        }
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
        // (In the friends' fight, not out of their playground.)
        Vec3 way = com.omori.omorimod.client.friends.FriendsClient.keptIn(me, steers);
        me.setDeltaMovement(way.x, up, way.z);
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
     * <li>FRENZY's drive: from behind it, well round to its right and above, looking past the two of them to their right:
     * they are in the left of the screen and its middle, its marks' lanes down its right side (client/FrenzyBar); turned
     * after it as its player turns it; its last cut a little from its right, its slip from nearer.</li>
     * </ul>
     * And how fast it goes, on its own screen: seen wider, and streaks in from its edges (client/SpeedLines).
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
        // How fast it goes, on its own screen (client/SpeedLines: streaks in from its edges): SPRINT as it gets up to its speed, its
        // dash, TRICKSHOT's run and its leap, FRENZY's run and its drive.
        float fast = mine == null ? 0 : switch (mine.act) {
            case HappyActPayload.SPRINT -> mine.dash() >= 0 ? 0.9F : mine.speed > 0.2F ? 0.6F * mine.gait * mine.gait : 0;
            case HappyActPayload.CHARGE -> 0.3F + 0.7F * ease((mine.speed - 0.3F) / 1.2F);
            case HappyActPayload.DROPKICK -> mine.time() < HappyFollowUps.KICK_AT ? 0.8F : 0;
            case HappyActPayload.RUN -> mine.data == 1 ? 0 : 0.75F;
            case HappyActPayload.PUSH -> 0.5F;
            default -> 0;
        };
        streaks += (fast - streaks) * (1 - (float) Math.exp(-dt * 7));
        SpeedLines.show(streaks, me == null ? 0xFFFFFF : between(0xFFFFFF, trailColours(com.omori.omorimod.emotion.EmotionUtil.get(me))[0], 0.45F));
        if (mine == null || !chased(mine) || me.isSpectator()) {
            // (Out of its head for an ANGRY OMORI's TERMINATE, or a SAD one's MEMENTO MORI: theirs to put back, client/AngryClient,
            // client/MementoClient.)
            if (!AngryClient.chasing() && !MementoClient.chasing() && !StrangerDuelClient.chasing()) {
                ChaseCamera.end();
            }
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
                float quick = mine.act == HappyActPayload.CHARGE ? ease((mine.speed - 0.3F) / 1.2F) : 0;
                eye = feet.add(0, 2.15 + 0.3 * quick, 0).subtract(ahead.scale(3.3 + 1.7 * quick)).add(right.scale(0.95));
                looks = feet.add(0, 1.25, 0).add(ahead.scale(5));
            }
            case HappyActPayload.DROPKICK -> {
                Vec3 whom = target == null ? feet.add(leapWay.scale(2)) : target.getPosition(partial).add(0, target.getBbHeight() * 0.55, 0);
                eye = kickEye != null ? kickEye : feet.add(0, 2.3, 0).subtract(leapWay.scale(4)).add(new Vec3(-leapWay.z, 0, leapWay.x).scale(2.4));
                looks = whom.lerp(feet.add(0, 1, 0), t < HappyFollowUps.KICK_AT ? 0.35 : 0.15);
            }
            case HappyActPayload.PUSH -> {
                // (From behind it and well round to its right, above: whom it drives on is seen beside it, clear of OMORI and
                // of its aura, not hidden before it. Looking past the two of them to their right: they are in the left of
                // the screen and its middle, its marks' lanes down its right side.)
                eye = feet.add(0, 2.7, 0).subtract(ahead.scale(3.1)).add(right.scale(3.9));
                looks = feet.add(0, 0.3, 0).add(ahead.scale(1.9)).add(right.scale(1.9));
                // (Its eyes level meanwhile: its player turns it, no more.)
                me.setXRot(me.getXRot() * 0.7F);
            }
            case HappyActPayload.FINISH -> {
                eye = feet.add(0, 2.6, 0).subtract(ahead.scale(2.9)).add(right.scale(4.1));
                Vec3 whom = target == null || t < HappyFollowUps.FINISH_CUTS ? feet.add(ahead.scale(1.6)) : target.getPosition(partial);
                looks = feet.add(0, 0.2, 0).add(ahead.scale(1.6)).add(right.scale(1.3)).lerp(whom.add(0, 0.6, 0), 0.45);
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

    /**
     * Nor is there anything to aim at with the camera out of its head: no crosshair. And while its FRENZY's lanes are up
     * (client/FrenzyBar: down the right side of its screen), none of the game's own pictures of what is on it (its
     * effects: they are in that corner, under its last lane's top, where its marks come in).
     */
    @SubscribeEvent
    public static void onRenderLayer(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre event) {
        if (ChaseCamera.on() && event.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR)
                || FrenzyBar.up() && event.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.EFFECTS)) {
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
        speedGiven = false;
        rush = 0;
        streaks = 0;
        SpeedLines.show(0, 0xFFFFFF);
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

    /** For tests: its chase camera off, so that a test's own (already set) can look at it from elsewhere. */
    public static void chaseOffForTests() {
        ChaseCamera.end();
    }

    /** For tests: how much of it that one is stood before its target's vines (FRENZY), 0 to 1. */
    public static float heldForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? 0 : act.held;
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

    /** For tests: that one's moment's own number (HappyActPayload's data), or -1. */
    public static int dataForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.data;
    }

    /** For tests: that one's motion gone all at once, in the middle of it (what a motion cut off leaves of its body: nothing). */
    public static void dropForTests(Entity entity) {
        ACTS.remove(entity.getId());
    }

    /** For tests: that one as if told to be seen doing that, from now, for that long. */
    public static void showForTests(Entity entity, int target, int act, int ticks, int data) {
        handle(new HappyActPayload(entity.getId(), target, act, ticks, data));
    }
}
