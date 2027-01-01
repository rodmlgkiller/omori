package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.network.MementoActPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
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
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.ease;

/**
 * A SAD OMORI's MEMENTO MORI (followup/MementoMori) as it is seen, and what of it is this client's own player's doing.
 * The server says what is happening (network/MementoActPayload: who, what, to whom, for how long); here:
 * <ul>
 * <li>everyone in it is posed by its motion (client/MementoMotion, put on the model as client/FollowUpClient does its
 * own): sat down with its words, curled the tighter the more of them are typed; up again, and for as long as the hit that
 * sets off what it ends in is ahead of it, stood and going about bowed, its head hung, its arms let fall, dragging its
 * feet ({@link #trudges}; the user's: "su animacion de caminar sera depresiva con la cabeza caida y los brazos dejados
 * caer arrastrando los pies"); what it ends in, moved onto whom it is done to; and the player it is done to, cut down and
 * lying under it. Something that is not a player is put down
 * here ({@link #onRenderLivingPre}): over on its back, away from OMORI, or over on its side, and thrown by each stab;</li>
 * <li>its gloom ({@link #gloom}): how many of its words are typed, of all of them, come to slowly: the shadow over its
 * eyes and then its face (client/MementoShade), its aura the bigger (client/EmotionAuras); all of it once it is up, until
 * what it ends in is over;</li>
 * <li>what goes with each blow of what it ends in, the same on every client by its own clock: its cut seen over whom it
 * lands on, blood thrown up out of where its knife goes in; and this client's own: its view knocked by each, and by its
 * last an impact frame in MISERABLE's colours (both who does it and whom it is done to);</li>
 * <li>this client's player sat down: its words to type (client/MementoScreen), its keys nothing else's, seen from before
 * it (client/ChaseCamera), nearer the more of them are typed, all else darker with each ({@link #onRenderGui}); what it ends in, and that done to it: its body the motion's,
 * seen from one side of the two of them, low and near for its last stab.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MementoClient {

    /** Up again: with all its words typed, and with its time gone (ticks); a player it is done to is on its back this long after it is cut. */
    private static final float RISE_TICKS = 24, GIVEN_UP_TICKS = 18, LANDS = 6;
    private static final Clip RISE = MementoMotion.rise(RISE_TICKS, true), GIVEN_UP = MementoMotion.rise(GIVEN_UP_TICKS, false),
            EXECUTE = MementoMotion.execute(MementoMori.EXEC_CUT, MementoMori.EXEC_FIRST_STAB, MementoMori.EXEC_STAB_EVERY, MementoMori.QUICK_STABS,
                    MementoMori.EXEC_LAST, MementoMori.EXEC_TICKS),
            PINNED = MementoMotion.pinned(MementoMori.EXEC_CUT, LANDS, MementoMori.EXEC_LAST, MementoMori.PINNED_TICKS);
    /** When its stabs land (ticks into what it ends in): its quick ones, and its last; how much more its last throws whom it is done to. */
    private static final float[] STABS = new float[MementoMori.QUICK_STABS + 1];
    private static final float LAST_TIMES = 2.4F;
    /** This client's own word for one up again with its time gone (the server only says its sitting is over). */
    private static final int UP = 100;
    /**
     * Up with all its words typed, going about: a stride's cycle of it for every this much of the game's own count of how far
     * it has walked (a walk's own cycle is nine and a half of it: its steps come slower than it goes, its feet dragged along
     * under it); out of getting up and into it over the last of that, this many ticks.
     */
    private static final float STRIDE_EVERY = 15, INTO_GAIT = 5;
    /** Its minute gone with nobody hit (or cut short), it straightens up out of it over this many ticks. */
    private static final float STRAIGHTENS = 12;
    /** Meanwhile what its player looks at moves its hung head only this much of what it would, up and down and round. */
    private static final float LOOKS_UP = 0.3F, LOOKS_ROUND = 0.7F;
    /** From one moment of it to the next, and out of one cut short: over this many ticks. */
    private static final float CROSS = 2.5F, CUT_SHORT = 3;
    /** Its body turned to face what its motion has it face: at most this much a tick (degrees). */
    private static final float FACE_TURN = 45;
    /** Brought before its target: no faster than this (blocks a tick). */
    private static final double STEP_FASTEST = 1.3;
    /** Up again, it is seen from out of its head this long still (ticks). */
    private static final float RISE_SEEN = 13;
    /** MISERABLE's own two colours (textures/emotions.png: its background's dark and its light), for its last stab's impact frames; its cut's own. */
    private static final int MISERABLE_DARK = 0x00062A, MISERABLE_LIGHT = 0x3F8CFF, BLUE_CUT = 0xFF5AB4FF, SAD_DARK = 0x0031D1, SAD_LIGHT = 0x00E5D5;

    static {
        for (int i = 0; i < MementoMori.QUICK_STABS; i++) {
            STABS[i] = MementoMori.EXEC_FIRST_STAB + i * MementoMori.EXEC_STAB_EVERY;
        }
        STABS[MementoMori.QUICK_STABS] = MementoMori.EXEC_LAST;
        MementoActPayload.clientHandler = MementoClient::handle;
    }

    /** Someone in it: what (MementoActPayload's, or {@link #UP}), with whom (an entity's id; -1: nobody), since when, for how long. */
    private static final class Act {
        final int act, other, ticks;
        final long start;
        /** When it is over (Util.getMillis): its time, or sooner (cut short). */
        long ends;
        boolean cutShort;
        /** What it showed as this began (its motion's things, and how much of them), gone from over {@link #CROSS} ticks. */
        @Nullable
        float[] from;
        float fromW;
        /** How many of its words are typed out, as last told; its gloom (0 to 1), this tick and the last. */
        int done;
        float gloom, gloomO;
        /** Which way its body faces meanwhile (degrees); NaN: as it goes. */
        float faces = Float.NaN;
        /** What of its moments has been shown already (its blows: so many of them); this client's player's own: what of it has been felt. */
        int shown, felt;
        /** Up with all its words typed: how much of its body is its going about's (1; 0: as the game has it some other way of its own), this tick and the last. */
        float gait = 1, gaitO = 1;

        Act(int act, int other, long start, int ticks) {
            this.act = act;
            this.other = other;
            this.start = start;
            this.ticks = ticks;
            this.ends = start + ticks * 50L;
        }

        float time() {
            return (Util.getMillis() - start) / 50F;
        }

        boolean over() {
            return Util.getMillis() >= ends;
        }
    }

    /** By entity id. The client's main thread only. */
    private static final Map<Integer, Act> ACTS = new HashMap<>();
    private static final Set<Integer> MOVED = new HashSet<>();
    /** This tick's way along the ground for this client's player's body ({@link #onPlayerTick}); null: left to itself. */
    @Nullable
    private static Vec3 steers;
    /** Whether this client's player's body is not to come down this tick, in the air as it may be (done to it: {@link #put}). */
    private static boolean hovers;
    /** Whether the camera is out of its head for it; where it is put for what it ends in (to one side of the two of them). */
    private static boolean chasing;
    @Nullable
    private static Vec3 sideEye;
    /** For tests: how many drops of blood these have thrown so far; how many things that are not players have been drawn put down, and how far down the last was. */
    private static int sprayed, laidDrawn;
    private static float laidLast;

    private MementoClient() {
    }

    // ---------------------------------------------------------------- what the server says

    private static void handle(MementoActPayload payload) {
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
        if (payload.act() == MementoActPayload.NONE) {
            if (was != null && was.act == MementoActPayload.HUDDLE) {
                // Its time gone, sat down: up again as it is.
                begin(mc, payload.who(), was, new Act(UP, -1, now, (int) GIVEN_UP_TICKS));
            } else if (was != null && was.act == MementoActPayload.PRIMED) {
                // Its minute gone with nobody hit, or cut short: it straightens up out of how it went about (its own doing: #sample).
                was.ends = Math.min(was.ends, now + (long) (STRAIGHTENS * 50));
            } else if (was != null) {
                // Cut short: out of its motion over a few ticks, not all at once.
                was.ends = Math.min(was.ends, now + (long) (CUT_SHORT * 50));
                was.cutShort = true;
            }
            if (mine) {
                MementoScreen.over();
            }
            return;
        }
        if (payload.act() == MementoActPayload.PHRASE) {
            if (was != null) {
                was.done = payload.data();
            }
            if (mine) {
                MementoScreen.typed(payload.data());
            }
            return;
        }
        Act begun = new Act(payload.act(), payload.target(), now, payload.ticks());
        begin(mc, payload.who(), was, begun);
        Entity who = mc.level.getEntity(payload.who());
        switch (payload.act()) {
            case MementoActPayload.HUDDLE -> {
                begun.done = 0;
                begun.faces = who instanceof LivingEntity living ? living.yBodyRot : Float.NaN;
                if (mine) {
                    MementoScreen.begin(payload.data(), payload.ticks());
                }
            }
            case MementoActPayload.PRIMED -> {
                begun.done = MementoMori.PHRASES_EACH;
                if (mine) {
                    MementoScreen.over();
                }
            }
            case MementoActPayload.EXECUTE -> {
                begun.done = MementoMori.PHRASES_EACH;
                begun.faces = facing(payload.who(), payload.target());
            }
            case MementoActPayload.PINNED -> begun.faces = facing(payload.who(), payload.target());
            default -> {
            }
        }
        if (mine) {
            sideEye = null;
            Vec3 goes = me.getDeltaMovement();
            if (locks(begun) && goes.y > 0) {
                // (Whatever was carrying it up as it began, a leap: no further up.)
                me.setDeltaMovement(goes.x, 0, goes.z);
            }
            if (mc.screen instanceof SkillWheelScreen && locks(begun)) {
                mc.setScreen(null);
            }
        }
    }

    /** That one's next moment of it begins: from how it is shown now, its gloom and its words typed kept. */
    private static void begin(Minecraft mc, int who, @Nullable Act was, Act begun) {
        if (was != null && mc.level != null && mc.level.getEntity(who) instanceof LivingEntity living) {
            float[] v = new float[CHANNELS];
            float partial = mc.getTimer().getGameTimeDeltaPartialTick(false), w = sample(was, living, partial, v);
            if (w > 0.001F) {
                if (was.act == MementoActPayload.PRIMED) {
                    // (The hit that sets off what it ends in: from its hand as it is swung, not as it hung.)
                    swing(v, living, partial, living.getViewXRot(partial) * Mth.DEG_TO_RAD);
                }
                begun.from = v;
                begun.fromW = w;
            }
            begun.gloom = begun.gloomO = was.gloom;
            begun.done = was.done;
        }
        ACTS.put(who, begun);
    }

    /** Which way {@code who} faces in what is done with {@code other} (degrees, as a body's turn): towards it; NaN: as it goes. */
    private static float facing(int who, int other) {
        Minecraft mc = Minecraft.getInstance();
        Entity one = mc.level == null ? null : mc.level.getEntity(who), two = mc.level == null || other < 0 ? null : mc.level.getEntity(other);
        if (one == null || two == null || one == two) {
            return Float.NaN;
        }
        double dx = two.getX() - one.getX(), dz = two.getZ() - one.getZ();
        return dx * dx + dz * dz < 1e-4 ? Float.NaN : (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    // ---------------------------------------------------------------- its pose

    /**
     * Whether that moment of it is a pose of its whole body (up with all its words typed: as it gets up, and then as it
     * stands and goes about, but where the game has it some other way of its own).
     */
    private static boolean posed(Act act) {
        return act.act != MementoActPayload.PRIMED || act.time() < RISE_TICKS || act.gait > 0.001F || act.gaitO > 0.001F;
    }

    /**
     * Whether its body is its going about's now, up with all its words typed: not where the game has it some other way of
     * its own (crouched, swimming or crawling, gliding, sat on something, asleep, using what it holds, sat down as an OMORI
     * sits).
     */
    private static boolean trudges(LivingEntity entity) {
        return entity.isAlive() && !entity.isCrouching() && !entity.isVisuallySwimming() && !entity.isFallFlying() && !entity.isPassenger() && !entity.isSleeping()
                && !entity.isUsingItem() && !entity.isAutoSpinAttack() && !SitClient.sitting(entity);
    }

    /** How far into a stride's cycle of its going about that one is (client/MementoMotion#STRIDE to a cycle), by how far the game says it has walked. */
    private static float stride(LivingEntity entity, float partial) {
        return entity.walkAnimation.position(partial) * MementoMotion.STRIDE / STRIDE_EVERY;
    }

    /** How much of its going about shows through how it stands (0: stood still; 1: walking), and how long its steps are (1: as it walks). */
    private static float moving(LivingEntity entity, float partial) {
        return Mth.clamp(entity.walkAnimation.speed(partial) * 2.5F, 0, 1);
    }

    private static float steps(LivingEntity entity, float partial) {
        return 0.7F + 0.35F * Mth.clamp(entity.walkAnimation.speed(partial), 0, 1.2F);
    }

    /** client/DefeatClient.pose: whether that one is seen posed by it now. */
    static boolean acting(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act != null && !act.over() && posed(act);
    }

    /** What it ends in, {@code t} ticks in: into {@code v} (shaking as it holds its knife up before its last stab). */
    private static void execute(float t, float[] v) {
        EXECUTE.sample(t, v);
        MementoMotion.quiver(v, t, MementoMori.EXEC_LAST - 9, MementoMori.EXEC_LAST - 2.2F);
    }

    /** That one's pose now, into {@code v}; how much of it shows (0: none). */
    private static float sample(Act act, LivingEntity entity, float partial, float[] v) {
        long now = Util.getMillis();
        if (now >= act.ends) {
            return 0;
        }
        float t = act.time(), w;
        switch (act.act) {
            case MementoActPayload.HUDDLE -> {
                MementoMotion.huddle(t, Mth.lerp(partial, act.gloomO, act.gloom), v);
                w = ease(t / 2F);
            }
            case MementoActPayload.PRIMED -> {
                // Up with all its words typed: getting up; then stood and going about bowed, for as long as that lasts.
                float moving = moving(entity, partial), gait = Mth.lerp(partial, act.gaitO, act.gait);
                float[] goes = new float[CHANNELS];
                MementoMotion.trudge(stride(entity, partial), moving, steps(entity, partial), t, goes);
                if (t < RISE_TICKS) {
                    RISE.sample(t, v);
                    float into = ease((t - (RISE_TICKS - INTO_GAIT)) / INTO_GAIT);
                    for (int c = 0; c < CHANNELS; c++) {
                        // (Its legs and its place are its going about's as soon as it walks, up yet or not.)
                        boolean legs = c <= ROOT_PITCH || c >= FollowUpMotion.R_LEG_PITCH && c <= FollowUpMotion.GROUND;
                        v[c] += (goes[c] - v[c]) * (legs ? Math.max(into, moving) : into);
                    }
                    w = Mth.lerp(into, 1, gait);
                } else {
                    System.arraycopy(goes, 0, v, 0, CHANNELS);
                    w = gait;
                }
                // (As the last of its time goes, it straightens up: slowly, not all at once.)
                w *= ease((act.ends - now) / 50F / STRAIGHTENS);
            }
            case UP -> {
                GIVEN_UP.sample(t, v);
                w = GIVEN_UP.weight(t);
            }
            case MementoActPayload.EXECUTE -> {
                execute(t, v);
                w = EXECUTE.weight(t);
            }
            case MementoActPayload.PINNED -> {
                PINNED.sample(t, v);
                MementoMotion.stabbed(v, t, STABS, LAST_TIMES);
                w = PINNED.weight(t);
            }
            default -> {
                return 0;
            }
        }
        if (act.from != null) {
            float k = ease(t / CROSS);
            if (k < 1) {
                float a = act.fromW, b = w;
                for (int c = 0; c < CHANNELS; c++) {
                    float from = a <= 0.001F ? v[c] : act.from[c], to = b <= 0.001F ? act.from[c] : v[c];
                    v[c] = from + (to - from) * k;
                }
                w = a + (b - a) * k;
            }
        }
        return act.cutShort ? w * ease((act.ends - now) / 50F / CUT_SHORT) : w;
    }

    /**
     * How much of its motion's legs and place it keeps: all of it (up with all its words typed, its walk is its motion's
     * own), but getting up with its time gone, where it walks if it will: the less the faster.
     */
    private static float standing(Act act, LivingEntity entity, float partial) {
        return act.act == UP ? 1 - moving(entity, partial) : 1;
    }

    /**
     * Its pose at this moment (HumanoidModelMixin, by way of client/DefeatClient.pose): the model posed by its motion; what
     * of it bends, for client/BentLimbs to draw. Null: nothing of it.
     */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Act act = ACTS.get(entity.getId());
        if (act == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[CHANNELS];
        float partial = ageInTicks - entity.tickCount, w = sample(act, entity, partial, v);
        if (w <= 0.001F) {
            return null;
        }
        if (act.act == MementoActPayload.PRIMED) {
            // Up with all its words typed: its hand swung as it hits, as the game has it (what sets off what it ends in);
            // its head hung whatever its player looks at: that moves it only a little.
            swing(v, entity, partial, model.head.xRot);
            float hung = w * ease(act.time() / 6F);
            model.head.xRot *= 1 - (1 - LOOKS_UP) * hung;
            model.head.yRot *= 1 - (1 - LOOKS_ROUND) * hung;
        }
        return FollowUpClient.posed(model, v, w, w * standing(act, entity, partial));
    }

    /**
     * Its hand's swing as it hits, up with all its words typed, put on that pose of its going about (the game's own swing:
     * client/MementoMotion#swing), {@code look} how far down it looks (radians): of the hand that swings.
     */
    private static void swing(float[] v, LivingEntity entity, float partial, float look) {
        net.minecraft.world.entity.HumanoidArm arm = entity.getMainArm();
        if (entity.swingingArm != net.minecraft.world.InteractionHand.MAIN_HAND) {
            arm = arm.getOpposite();
        }
        MementoMotion.swing(v, entity.getAttackAnim(partial), look, arm == net.minecraft.world.entity.HumanoidArm.LEFT);
    }

    /** Its knife's trail in what it ends in (client/KnifeTrail's layer): its cut's, its stabs'. */
    static void trail(PoseStack pose, MultiBufferSource buffers, LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.over() || act.act != MementoActPayload.EXECUTE) {
            return;
        }
        float t = act.time();
        if (EXECUTE.weight(t) >= 0.98F && t < MementoMori.EXEC_LAST + 3) {
            FollowUpClient.trail(pose, buffers, entity, t, MementoClient::execute);
        }
    }

    /** How far forward of where it stands that OMORI is drawn now, on whom it is done to (blocks). */
    private static float onIt(Act act, LivingEntity entity) {
        Entity other = act.other < 0 ? null : entity.level().getEntity(act.other);
        if (!(other instanceof LivingEntity whom)) {
            return 0;
        }
        return (float) (MementoMotion.onIt(act.time(), MementoMori.EXEC_CUT, MementoMori.EXEC_FIRST_STAB, MementoMori.EXEC_LAST, MementoMori.EXEC_TICKS)
                * MementoMori.astride(entity, whom));
    }

    /**
     * How far up from where it stands that OMORI is drawn now, on whom it is done to (blocks; down, under none): none as a
     * rule, that one being put level with it as it begins (MementoMori#level); but one that could not be brought down to
     * it (the ground it lies on is higher than OMORI's: a step up, a ledge) OMORI gets up onto, as far as it gets onto it
     * at all ({@link #onIt}), not into the ground before it.
     */
    private static float upOnIt(Act act, LivingEntity entity, float partial) {
        Entity other = act.other < 0 ? null : entity.level().getEntity(act.other);
        if (!(other instanceof LivingEntity whom)) {
            return 0;
        }
        return (float) (MementoMotion.onIt(act.time(), MementoMori.EXEC_CUT, MementoMori.EXEC_FIRST_STAB, MementoMori.EXEC_LAST, MementoMori.EXEC_TICKS)
                * over(entity, whom, partial));
    }

    /** How much higher whom it is done to is than its OMORI (blocks; lower: under none): none to speak of, level as they are put. */
    private static double over(Entity omori, Entity whom, float partial) {
        double over = Mth.lerp(partial, whom.yo, whom.getY()) - Mth.lerp(partial, omori.yo, omori.getY());
        return Math.abs(over) < 0.02 || MementoMori.levelOffForTests ? 0 : over;
    }

    /**
     * How far down that one is put now by the MEMENTO MORI done to it (0: on its feet; 1: all the way), or -1 (none is):
     * down as its cut lands, a little up off the ground and back as it does; up again after its last stab, if it lives.
     */
    private static float down(LivingEntity whom) {
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            Act act = entry.getValue();
            if (act.act != MementoActPayload.EXECUTE || act.other != whom.getId() || act.over()) {
                continue;
            }
            float t = act.time(), since = t - MementoMori.EXEC_CUT;
            float falls = ease(since / 5F), lands = since > 5 && since < 11 ? 0.07F * Mth.sin((since - 5) / 6F * Mth.PI) : 0;
            float up = whom.isAlive() ? ease((t - (MementoMori.EXEC_LAST + 10)) / 12F) : 0;
            float down = Math.max(0, (falls - lands) * (1 - up));
            return act.cutShort ? down * ease((act.ends - Util.getMillis()) / 50F / CUT_SHORT) : down;
        }
        return -1;
    }

    /** How far off the ground that one is thrown now by the stabs that have landed on it (blocks): each dying away in a few ticks, its last the most. */
    private static float thrown(LivingEntity whom) {
        for (Act act : ACTS.values()) {
            if (act.act != MementoActPayload.EXECUTE || act.other != whom.getId() || act.over()) {
                continue;
            }
            float t = act.time(), up = 0;
            for (int i = 0; i < STABS.length; i++) {
                float since = t - STABS[i];
                if (since >= 0 && since < 8) {
                    float much = i == STABS.length - 1 ? LAST_TIMES : 1;
                    up += 0.05F * much * (float) (Math.exp(-since / (1.4 + much * 0.5)) * Math.min(1, since / 0.5));
                }
            }
            return up;
        }
        return 0;
    }

    /** The whole of it where its motion has it; and something that is not a player, done to: put down where it stood. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() || ACTS.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        Act act = ACTS.get(entity.getId());
        PoseStack pose = event.getPoseStack();
        if (act == null || !posed(act)) {
            if (entity instanceof Player) {
                return;
            }
            float down = down(entity);
            if (down <= 0.001F) {
                return;
            }
            Entity omori = null;
            for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
                if (entry.getValue().act == MementoActPayload.EXECUTE && entry.getValue().other == entity.getId()) {
                    omori = entity.level().getEntity(entry.getKey());
                }
            }
            if (omori == null) {
                return;
            }
            pose.pushPose();
            MOVED.add(entity.getId());
            float turn = down * Mth.HALF_PI, up = thrown(entity) * down;
            if (MementoMori.lies(entity) == 1) {
                // Over on its back, away from OMORI: about its feet, and up by what of it is under its middle, lying.
                Vec3 away = MementoMori.away(omori, entity);
                pose.translate(0, entity.getBbWidth() * 0.25F * down + up, 0);
                pose.mulPose(new Quaternionf().rotationAxis(turn, (float) away.z, 0, (float) -away.x));
            } else {
                // Over on its side: about the way it faces, and back to where it stood (its middle goes to its side by half its height).
                float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot) * Mth.DEG_TO_RAD;
                float fx = -Mth.sin(yaw), fz = Mth.cos(yaw), half = entity.getBbHeight() * 0.5F;
                pose.translate(fz * half * Mth.sin(turn), entity.getBbWidth() * 0.35F * down + up, -fx * half * Mth.sin(turn));
                pose.mulPose(new Quaternionf().rotationAxis(turn, fx, 0, fz));
            }
            laidDrawn++;
            laidLast = down;
            return;
        }
        float[] v = new float[CHANNELS];
        float w = sample(act, entity, event.getPartialTick(), v);
        if (w <= 0.001F) {
            return;
        }
        float stands = standing(act, entity, event.getPartialTick()) * w;
        float on = act.act == MementoActPayload.EXECUTE ? onIt(act, entity) * w : 0;
        float up = act.act == MementoActPayload.EXECUTE ? upOnIt(act, entity, event.getPartialTick()) * w : 0;
        pose.pushPose();
        MOVED.add(entity.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * stands, v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands + up, v[ROOT_Z] * stands + on);
        pose.mulPose(Axis.YP.rotation(v[ROOT_YAW] * w));
        pose.mulPose(Axis.XP.rotation(v[ROOT_PITCH] * w));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    /** client/DrawnOver: where the head of that one is as its motion has it (FollowUpMotion#head), or null: in none of it. */
    @Nullable
    static org.joml.Vector3f head(LivingEntity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null || !posed(act) ? 0 : sample(act, entity, partial, v);
        return w <= 0.001F ? null : FollowUpMotion.head(v, w, standing(act, entity, partial) * w);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    // ---------------------------------------------------------------- its gloom

    /**
     * How much of that one's gloom shows now (0 to 1; client/MementoShade, client/EmotionAuras): what of its words are
     * typed, as it sits; all of it once it is up, until what it ends in is over (gone with the last of its time, not all
     * at once); none, in no MEMENTO MORI.
     */
    static float gloom(Entity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        if (act == null || act.over() || act.act == MementoActPayload.PINNED) {
            return 0;
        }
        return Mth.lerp(partial, act.gloomO, act.gloom) * ease((act.ends - Util.getMillis()) / 600F);
    }

    /**
     * How much of that one's gloom its aura shows now (client/EmotionAuras): its gloom; but in what it ends in its aura is
     * its emotion's own again a moment in (the two of them clear to see), flaring up as its last stab lands.
     */
    static float aura(Entity entity, float partial) {
        float gloom = gloom(entity, partial);
        Act act = gloom <= 0 ? null : ACTS.get(entity.getId());
        if (act == null || act.act != MementoActPayload.EXECUTE) {
            return gloom;
        }
        float t = act.time(), since = t - MementoMori.EXEC_LAST;
        return gloom * Math.max(ease(1 - t / 6F), since < 0 ? 0 : ease(since / 2F) * ease((16 - since) / 10F));
    }

    /** Where that one's model is drawn from where it stands (the world's; client/EmotionAuras: its aura goes with it): on whom its MEMENTO MORI ends. */
    static Vec3 moved(Entity entity) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        if (act == null || act.over() || act.act != MementoActPayload.EXECUTE || !(entity instanceof LivingEntity living)) {
            return Vec3.ZERO;
        }
        float on = onIt(act, living) * EXECUTE.weight(act.time());
        Entity other = act.other < 0 ? null : entity.level().getEntity(act.other);
        return on <= 0 || other == null ? Vec3.ZERO : MementoMori.away(entity, other).scale(on).add(0, upOnIt(act, living, 1) * EXECUTE.weight(act.time()), 0);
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
        ACTS.values().removeIf(Act::over);
        MementoScreen.darken();
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            if (mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                goes(entry.getValue(), living, living == me);
            }
        }
        Act mine = ACTS.get(me.getId());
        if (mine == null || mine.act != MementoActPayload.HUDDLE) {
            if (MementoScreen.on()) {
                MementoScreen.over();
            }
        } else {
            MementoScreen.eachTick();
        }
        if (mine != null && mc.getCameraEntity() != me && mc.getConnection() != null && chasing) {
            // (Its client says nothing of where it is while the camera is off it: told here.)
            mc.getConnection().send(new ServerboundMovePlayerPacket.PosRot(me.getX(), me.getY(), me.getZ(), me.getYRot(), me.getXRot(), me.onGround()));
        }
    }

    /**
     * Blood thrown from {@code from} about {@code way}: so many drops, about that fast (blocks a tick), spread so wide (of
     * their speed), each a little faster or slower and a little off; one in four of them JUICE.
     */
    private static void spray(Entity whose, Vec3 from, Vec3 way, int drops, double fast, double wide) {
        Level level = whose.level();
        RandomSource random = level.random;
        var blood = ModParticles.blood(whose);
        for (int i = 0; i < drops; i++) {
            double speed = fast * (0.35 + 0.75 * random.nextDouble());
            level.addParticle(i % 4 == 3 ? ModParticles.JUICE.get() : blood, from.x + (random.nextDouble() - 0.5) * 0.2,
                    from.y + (random.nextDouble() - 0.5) * 0.2, from.z + (random.nextDouble() - 0.5) * 0.2, way.x * speed + random.nextGaussian() * fast * wide,
                    way.y * speed + random.nextGaussian() * fast * wide, way.z * speed + random.nextGaussian() * fast * wide);
        }
        sprayed += drops;
    }

    /** One of them a tick on: its gloom, which way its body faces, what its blows throw and show. */
    private static void goes(Act act, LivingEntity entity, boolean mine) {
        float t = act.time();
        act.gloomO = act.gloom;
        float wants = switch (act.act) {
            case MementoActPayload.HUDDLE -> act.done / (float) MementoMori.PHRASES_EACH;
            case MementoActPayload.PRIMED, MementoActPayload.EXECUTE -> 1;
            default -> 0;
        };
        act.gloom += (wants - act.gloom) * 0.14F;
        Entity other = act.other < 0 ? null : entity.level().getEntity(act.other);
        switch (act.act) {
            case MementoActPayload.EXECUTE -> {
                if (!(other instanceof LivingEntity whom)) {
                    break;
                }
                Vec3 away = MementoMori.away(entity, whom), wound = MementoMori.wound(entity, whom), aside = new Vec3(-away.z, 0, away.x);
                // The cut that puts it down: seen over it, down across it.
                if (act.shown == 0 && t >= MementoMori.EXEC_CUT) {
                    act.shown = 1;
                    SlashEffects.cut(whom, entity.position().add(0, entity.getBbHeight() * 0.9, 0), aside.scale(-0.55).add(0, -1, 0), BLUE_CUT, SAD_DARK, SAD_LIGHT, 1.3F,
                            62, 3);
                    spray(whom, whom.position().add(0, whom.getBbHeight() * 0.6, 0), away.add(0, 0.35, 0), 12, 0.3, 0.4);
                }
                // Each quick stab: up out of it, to one side and the other.
                while (act.shown >= 1 && act.shown <= MementoMori.QUICK_STABS && t >= STABS[act.shown - 1]) {
                    double side = act.shown % 2 == 0 ? 0.4 : -0.4;
                    spray(whom, wound, aside.scale(side).subtract(away.scale(0.25)).add(0, 1, 0), 9, 0.3, 0.35);
                    act.shown++;
                }
                // Its last: up, all of it, and out along the ground every way.
                if (act.shown == MementoMori.QUICK_STABS + 1 && t >= MementoMori.EXEC_LAST) {
                    act.shown++;
                    spray(whom, wound, new Vec3(0, 1, 0), 60, 0.62, 0.3);
                    for (int i = 0; i < 28; i++) {
                        double turn = i * Math.PI * 2 / 28;
                        spray(whom, wound, new Vec3(Math.cos(turn), 0.22, Math.sin(turn)), 1, 0.42, 0.08);
                    }
                }
                if (mine) {
                    felt(act, t);
                }
            }
            case MementoActPayload.PINNED -> {
                act.faces = facing(entity.getId(), act.other);
                if (mine) {
                    felt(act, t);
                }
            }
            case MementoActPayload.PRIMED -> {
                act.faces = Float.NaN;
                // (Its going about given up where the game has it some other way of its own, and taken up again: over a few ticks.)
                act.gaitO = act.gait;
                act.gait += ((trudges(entity) ? 1 : 0) - act.gait) * 0.35F;
                act.gait = act.gait < 0.01F ? 0 : act.gait > 0.99F ? 1 : act.gait;
            }
            case UP -> act.faces = Float.NaN;
            default -> {
            }
        }
        if (!Float.isNaN(act.faces)) {
            entity.yBodyRot = entity.yBodyRotO + Mth.clamp(Mth.wrapDegrees(act.faces - entity.yBodyRotO), -FACE_TURN, FACE_TURN);
        }
    }

    /** This client's player's own, who does it or whom it is done to: its view knocked by each blow; its last: an impact frame, and shaken. */
    private static void felt(Act act, float t) {
        if (act.felt == 0 && t >= MementoMori.EXEC_CUT) {
            act.felt = 1;
            CameraShake.shake(200, 40, 1.3F, true);
        }
        while (act.felt >= 1 && act.felt <= MementoMori.QUICK_STABS && t >= STABS[act.felt - 1]) {
            act.felt++;
            CameraShake.blow(170, 160, 4);
        }
        if (act.felt == MementoMori.QUICK_STABS + 1 && t >= MementoMori.EXEC_LAST) {
            act.felt++;
            ImpactFrame.strike(MISERABLE_DARK, MISERABLE_LIGHT);
            CameraShake.blow(255, 110, 9);
            CameraShake.shake(520, 55, 3F, true);
        }
    }

    // ---------------------------------------------------------------- this client's player's own

    /** Whether that moment of it leaves its player nothing to do (to move, hit, use): sat down, what it ends in, and that done to it. */
    private static boolean locks(Act act) {
        return act.act == MementoActPayload.HUDDLE || act.act == MementoActPayload.EXECUTE || act.act == MementoActPayload.PINNED;
    }

    @Nullable
    private static Act mine() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null || ACTS.isEmpty() ? null : ACTS.get(me.getId());
        return mine == null || mine.over() ? null : mine;
    }

    /** client/FollowUpClient#locked: whether this client's player's keys do nothing now for it. */
    static boolean locked() {
        Act mine = mine();
        return mine != null && locks(mine);
    }

    /** client/OmoriKeys: whether this client's player is in a moment of it that leaves it no menu to open. */
    static boolean busy() {
        return locked();
    }

    /** client/HappyClient: whether the camera is out of this client's player's head for it (not its to put back). */
    static boolean chasing() {
        return chasing;
    }

    /** Where {@code me} stands to have {@code gap} blocks between it and {@code target}, on its own side of it; where it is, right on it. */
    private static Vec3 before(LivingEntity me, Entity target, double gap) {
        Vec3 to = target.position().subtract(me.position()).multiply(1, 0, 1);
        double apart = to.length();
        return apart < 1e-3 ? me.position() : me.position().add(to.scale((apart - (me.getBbWidth() + target.getBbWidth()) / 2 - gap) / apart));
    }

    /** Its motion along the ground for this tick, to be at {@code there} in {@code ticks} more (at once, if none are left), no faster than {@link #STEP_FASTEST}. */
    private static Vec3 towards(LivingEntity me, Vec3 there, float ticks) {
        Vec3 to = there.subtract(me.position()).multiply(1, 0, 1).scale(1 / Math.max(1, ticks));
        double fast = to.length();
        return fast > STEP_FASTEST ? to.scale(STEP_FASTEST / fast) : to;
    }

    /**
     * This tick's way put on its body: along the ground just that, and never up; nor down, done to it and held (its server
     * has put it level with its OMORI, MementoMori#level: in the air it may be, and it is not to come down from there
     * until it is let go of).
     */
    private static void put(LocalPlayer me) {
        if (steers != null) {
            double up = me.getDeltaMovement().y;
            me.setDeltaMovement(steers.x, up >= 0 || hovers ? (me.onGround() ? -0.0784 : 0) : up, steers.z);
        }
    }

    /** Its eyes brought level, and round towards that way (degrees), at most that much a tick: its head is its motion's then, wherever its player was looking. */
    private static void look(LocalPlayer me, float yaw, float most) {
        if (!Float.isNaN(yaw)) {
            me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - me.getYRot()), -most, most));
        }
        me.setXRot(me.getXRot() + Mth.clamp(-me.getXRot(), -most, most));
    }

    /**
     * This client's player in it, each tick before it moves: sat down, where it is, its eyes level before it; what it ends
     * in: brought right before whom its knife hit ({@link MementoMori#EXEC_NEAR} blocks between the two) in time for its cut,
     * then where it is, turned to it; done to it: where it is.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer me) || me != Minecraft.getInstance().player) {
            return;
        }
        steers = null;
        hovers = false;
        Act mine = mine();
        if (mine == null || !locks(mine)) {
            return;
        }
        float t = mine.time();
        Entity target = mine.other < 0 ? null : me.level().getEntity(mine.other);
        Vec3 goes = Vec3.ZERO;
        switch (mine.act) {
            // (Done to it: held at the height it is put at until its last stab has fallen; cut short: let go of at once.)
            case MementoActPayload.PINNED -> hovers = !mine.cutShort && t < MementoMori.EXEC_LAST + 1;
            case MementoActPayload.HUDDLE -> look(me, mine.faces, 25);
            case MementoActPayload.EXECUTE -> {
                float left = MementoMori.EXEC_CUT - 0.5F - t;
                if (target != null && left > -1) {
                    goes = towards(me, before(me, target, MementoMori.EXEC_NEAR), left);
                }
                look(me, facing(me.getId(), mine.other), 35);
            }
            default -> {
            }
        }
        steers = goes;
        put(me);
        me.setSprinting(false);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (steers == null || event.getEntity() != Minecraft.getInstance().player || !(event.getEntity() instanceof LocalPlayer me)) {
            return;
        }
        Input input = event.getInput();
        input.leftImpulse = 0;
        input.forwardImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.shiftKeyDown = false;
        input.jumping = false;
        put(me);
    }

    /**
     * Each frame: this client's player's own, seen from out of its head (client/ChaseCamera). Sat down: from before it, a
     * little to one side and above, nearer and lower the more of its words are typed, and as it gets up. What it ends in,
     * and that done to it: from one side of the two of them; nearer and from low down as its knife is held up for its last
     * stab; back and up from there after it.
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        Act mine = mine();
        boolean sat = mine != null && (mine.act == MementoActPayload.HUDDLE || (mine.act == MementoActPayload.PRIMED || mine.act == UP) && mine.time() < RISE_SEEN);
        boolean ends = mine != null && (mine.act == MementoActPayload.EXECUTE || mine.act == MementoActPayload.PINNED);
        if (me == null || me.isSpectator() || !sat && !ends) {
            if (chasing) {
                chasing = false;
                ChaseCamera.end();
            }
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), t = mine.time();
        Vec3 feet = me.getPosition(partial);
        if (sat) {
            float yaw = Float.isNaN(mine.faces) ? Mth.rotLerp(partial, me.yBodyRotO, me.yBodyRot) : mine.faces, gloom = Mth.lerp(partial, mine.gloomO, mine.gloom);
            Vec3 ahead = Vec3.directionFromRotation(0, yaw), right = new Vec3(-ahead.z, 0, ahead.x);
            // (Nearer and lower the more of its words are typed: at its face's own height, as the shadow comes over it; all of
            // it in the upper part of what is seen, its keys under it.)
            double far = 2.8 - 1.15 * gloom, sway = Math.sin(Util.getMillis() / 2600.0) * 0.2 * (1 - 0.5 * gloom);
            Vec3 chest = feet.add(0, 0.6, 0);
            ChaseCamera.put(chest, feet.add(ahead.scale(far)).add(right.scale(0.85 - 0.4 * gloom + sway)).add(0, 1.0 - 0.5 * gloom, 0),
                    feet.add(0, 0.2 + 0.15 * gloom, 0));
            chasing = true;
            return;
        }
        Entity other = mine.other < 0 ? null : me.level().getEntity(mine.other);
        LivingEntity omori = mine.act == MementoActPayload.EXECUTE ? me : other instanceof LivingEntity living ? living : null;
        LivingEntity whom = mine.act == MementoActPayload.EXECUTE ? other instanceof LivingEntity living ? living : null : me;
        if (omori == null || whom == null) {
            if (chasing) {
                chasing = false;
                ChaseCamera.end();
            }
            return;
        }
        Vec3 from = omori.getPosition(partial), to = whom.getPosition(partial), away = MementoMori.away(omori, whom), wound = MementoMori.wound(omori, whom);
        double all = MementoMori.astride(omori, whom);
        // (Onto it: forward, and up where it could not be put level with its OMORI: #upOnIt.)
        double onto = MementoMotion.onIt(t, MementoMori.EXEC_CUT, MementoMori.EXEC_FIRST_STAB, MementoMori.EXEC_LAST, MementoMori.EXEC_TICKS);
        double rise = over(omori, whom, partial) * onto;
        Vec3 knelt = from.add(away.scale(all * onto)).add(0, rise, 0);
        Vec3 chest = knelt.add(0, 0.9, 0), between = knelt.add(0, 0.6, 0).lerp(wound, 0.45);
        if (sideEye == null) {
            // From one side of the two of them: as near as shows both, where the place lets it.
            double both = 2.1 + whom.getBbWidth() * 0.5;
            sideEye = SideShot.of(me, from.add(away.scale(all)).add(0, 1.0, 0), wound.add(0, 0.4, 0), from.y + 1.05, 0.1, both, both * 1.3, both * 0.75);
        }
        // (Up with it as it gets up onto one that lies higher than it stands: not left looking along the ground that one is on.)
        Vec3 side = sideEye.add(0, rise, 0), out = side.subtract(between).multiply(1, 0, 1);
        Vec3 low = new Vec3(between.x + out.x * 0.62, knelt.y + 0.35, between.z + out.z * 0.62);
        Vec3 eye, looks;
        float last = MementoMori.EXEC_LAST;
        if (t < MementoMori.EXEC_CUT + 1) {
            // (From behind its shoulder on that side, round to its side by the time its cut lands.)
            Vec3 behind = from.add(0, 1.5, 0).subtract(away.scale(1.9)).add(out.lengthSqr() < 1e-4 ? new Vec3(-away.z, 0, away.x) : out.normalize().scale(1.4));
            eye = behind.lerp(side, ease(t / (MementoMori.EXEC_CUT - 1F)));
            looks = from.add(0, 1.1, 0).lerp(to.add(0, whom.getBbHeight() * 0.5, 0), 0.6);
        } else if (t < MementoMori.EXEC_CUT + 6) {
            // (After whom it cuts down as it goes over, and onto it.)
            eye = side;
            looks = from.add(0, 1.1, 0).lerp(to.add(0, whom.getBbHeight() * 0.5, 0), 0.6).lerp(between, ease((t - MementoMori.EXEC_CUT - 1) / 5F));
        } else if (t < last - 13) {
            eye = side;
            looks = between;
        } else if (t < last + 4) {
            // (Its last: nearer and from low down, up at its knife.)
            float in = ease((t - (last - 13)) / 10F);
            eye = side.lerp(low, in);
            looks = between.lerp(knelt.add(0, 1.15, 0), 0.7 * in);
        } else {
            float back = ease((t - last - 4) / 12F);
            eye = low.lerp(side.add(out.scale(0.25)).add(0, 0.5, 0), back);
            looks = knelt.add(0, 1.15, 0).lerp(between, 0.3 + 0.7 * back);
        }
        ChaseCamera.put(chest, eye, looks);
        chasing = true;
    }

    /**
     * All else darker for this client's player's words typed out (client/MementoScreen#dim), where its keys' own screen is
     * not what shows it: the game's menu over it; going light again, once it is up.
     */
    @SubscribeEvent
    public static void onRenderGui(net.neoforged.neoforge.client.event.RenderGuiEvent.Post event) {
        if (!(Minecraft.getInstance().screen instanceof MementoScreen)) {
            MementoScreen.dim(event.getGuiGraphics(), event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(),
                    event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
    }

    /** No name over this client's own player seen from out of its head; nor over a player lying under a MEMENTO MORI. */
    @SubscribeEvent
    public static void onNameTag(net.neoforged.neoforge.client.event.RenderNameTagEvent event) {
        if (chasing && event.getEntity() == Minecraft.getInstance().player) {
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
            return;
        }
        // (Nor over a player it is done to, as it lies there: its name would be tipped over with it.)
        Act act = ACTS.isEmpty() ? null : ACTS.get(event.getEntity().getId());
        if (act != null && !act.over() && act.act == MementoActPayload.PINNED && PINNED.weight(act.time()) > 0.3F) {
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    // ---------------------------------------------------------------- over

    private static void clear() {
        ACTS.clear();
        MementoScreen.light();
        steers = null;
        hovers = false;
        sideEye = null;
        if (MementoScreen.on()) {
            MementoScreen.over();
        }
        if (chasing) {
            chasing = false;
            ChaseCamera.end();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: what that one is seen doing now (MementoActPayload's; 100: up again with its time gone), or -1. */
    public static int actForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.act;
    }

    /** For tests: how far into it that one is (ticks), or -1. */
    public static float timeForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.time();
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

    /** For tests: {how much of that one's gloom shows now, how many of its words it is known to have typed out}, or null. */
    @Nullable
    public static float[] gloomForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? null : new float[]{gloom(entity, 1), act.done};
    }

    /** For tests: whether the camera is out of this client's player's head for it. */
    public static boolean cameraForTests() {
        return chasing && ChaseCamera.on();
    }

    /** For tests: {how far down that one is put now by the MEMENTO MORI done to it (-1: none is), how it lies (MementoMori#lies), how many times such have been drawn put down so far, how far down the last drawn was}. */
    public static float[] laidForTests(LivingEntity entity) {
        return new float[]{down(entity), MementoMori.lies(entity), laidDrawn, laidLast};
    }

    /** For tests: how far forward of where it stands that OMORI is drawn now, on whom it is done to (blocks). */
    public static float onItForTests(LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() || act.act != MementoActPayload.EXECUTE ? 0 : onIt(act, entity);
    }

    /** For tests: how far up from where it stands that OMORI is drawn now, on whom it is done to (blocks: none, level with it). */
    public static float upOnItForTests(LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() || act.act != MementoActPayload.EXECUTE ? 0 : upOnIt(act, entity, 1);
    }

    /**
     * For tests: that one's going about, up with all its words typed: {how far into a stride's cycle it is (0 to
     * client/MementoMotion#STRIDE), how much of it shows through how it stands (0: stood still; 1: walking), how much of its
     * body is its going about's (1; 0: as the game has it)}, or null.
     */
    @Nullable
    public static float[] gaitForTests(LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.over() || act.act != MementoActPayload.PRIMED) {
            return null;
        }
        return new float[]{Mth.positiveModulo(stride(entity, 1), MementoMotion.STRIDE), moving(entity, 1), act.gait};
    }

    /** For tests: how many drops of blood these have thrown so far. */
    public static int sprayedForTests() {
        return sprayed;
    }

    /** For tests: that one as if told to be seen doing that, from now, for that long. */
    public static void showForTests(Entity entity, int target, int act, int ticks, int data) {
        handle(new MementoActPayload(entity.getId(), target, act, ticks, data));
    }
}
