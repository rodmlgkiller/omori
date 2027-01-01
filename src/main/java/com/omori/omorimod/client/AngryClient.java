package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.effect.ModParticles;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.network.AngryActPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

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
 * An ANGRY OMORI's follow-ups (followup/AngryFollowUps: CRIPPLING STAB, LACERATION, TERMINATE) as they are seen, and what
 * of them is this client's own player's doing. The server says what is happening (network/AngryActPayload: who, what, to
 * whom, for how long); here:
 * <ul>
 * <li>everyone in one of them is posed by its motion (client/AngryMotion, put on the model as client/FollowUpClient does
 * its own): its stab; its LACERATION's arm drawn back and its cut; behind its arms, its legs its own to walk on, shaken
 * the more wrath it has; out from behind them, and shaken still for as long as its wrath is kept ({@link #shudder}); what
 * its TERMINATE ends in, by how high its target's chest is; and the player that is done to;</li>
 * <li>what goes with each moment of them, the same on every client by its own clock: blood thrown the way each blow goes
 * ({@link #spray}), LACERATION's cut seen before it (client/LacerationSlash), an impact frame and its screen knocked as
 * its last cut tears out;</li>
 * <li>this client's player's body is the motion's, not its keys', in its stab, its LACERATION and what its TERMINATE ends
 * in ({@link #onPlayerTick}); its stab and its LACERATION it sees itself make: its knife arm before its own eyes
 * ({@link #ownHand}, as client/AngryOwnEyes has it); behind its arms it walks as it will, its attack and use keys its charge's alone
 * (client/WrathGame), both its arms up before its own eyes ({@link #onRenderHand}), its view shaken with its wrath, those
 * near it outlined in red ({@link #glows});</li>
 * <li>what its TERMINATE ends in is seen from out of its head (client/ChaseCamera): over its shoulder as it comes in, from
 * one side as its knife goes in and is turned, from low down as it tears it out and its target goes up.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class AngryClient {

    /** Out from behind its arms as its charge ends: this long (ticks); behind them: all of it this long after it begins. */
    private static final int UNGUARD_TICKS = 12;
    private static final float GUARD_COMES = 5;
    private static final Clip STAB = AngryMotion.stab(AngryFollowUps.STAB_AT, AngryFollowUps.STAB_TICKS),
            LACERATE = AngryMotion.lacerate(AngryFollowUps.LACERATION_CUTS, AngryFollowUps.LACERATION_TICKS), UNGUARD = AngryMotion.unguard(UNGUARD_TICKS),
            EXECUTED = AngryMotion.executed(AngryFollowUps.EXEC_STAB, AngryFollowUps.EXEC_TWIST, AngryFollowUps.EXEC_RIP, AngryFollowUps.EXEC_RIP + 3);
    /** Its stab and its LACERATION as its own player sees them: its knife arm before its own eyes ({@link #ownHand}). */
    private static final AngryOwnEyes.Take OWN_STAB = AngryOwnEyes.stab(AngryFollowUps.STAB_AT, AngryFollowUps.STAB_TICKS),
            OWN_LACERATE = AngryOwnEyes.lacerate(AngryFollowUps.LACERATION_CUTS, AngryFollowUps.LACERATION_TICKS);
    /** What its TERMINATE ends in, for a target whose chest is low, as high as its own, and high. */
    private static final Clip[] EXECUTE = new Clip[3];
    /** How high over OMORI's feet a target's chest is for each of those (blocks). */
    private static final float CHEST_LOW = AngryMotion.CHEST - 0.7F, CHEST_HIGH = AngryMotion.CHEST + 0.63F;
    /** Where on one its chest is taken to be (of its height). */
    public static final float CHEST_AT = 0.58F;
    /** From one moment of them to the next, and out of one cut short: over this many ticks. */
    private static final float CROSS = 2.5F, CUT_SHORT = 3;
    /** Its body turned to face what its motion has it face: at most this much a tick (degrees). */
    private static final float FACE_TURN = 45;
    /** Brought before its target: no faster than this (blocks a tick). */
    private static final double STEP_FASTEST = 1.3;
    /** FURIOUS's own two colours (textures/emotions.png: its background's dark and its light), for its last cut's impact frames. */
    private static final int FURIOUS_DARK = 0x1A0004, FURIOUS_LIGHT = 0xFF3B1E;

    static {
        for (int i = 0; i < 3; i++) {
            EXECUTE[i] = AngryMotion.execute(AngryFollowUps.EXEC_STAB, AngryFollowUps.EXEC_TWIST, AngryFollowUps.TWISTS, AngryFollowUps.EXEC_RIP,
                    AngryFollowUps.EXEC_TICKS, i - 1);
        }
        AngryActPayload.clientHandler = AngryClient::handle;
    }

    /** Someone in one of them: what (AngryActPayload's), with whom (an entity's id; -1: nobody), since when, for how long. */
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
        /** TERMINATE: its wrath as last told; how much of it shows (0 to 1), this tick and the last. */
        float wrath = 1, fury, furyO;
        /** What its TERMINATE ends in: where its target's chest is (-1 low, 0 as its own, 1 high). */
        float aim;
        /** Which way its body faces meanwhile (degrees); NaN: as it goes. */
        float faces = Float.NaN;
        /** What of its moments has been shown already (its cut seen, its blows' blood thrown: so many of them). */
        int shown;
        /** This client's player's own: what of it has been felt (its blows: so many of them). */
        int felt;
        /** ...and whether its knife has been set to come up again as the game holds it (its own arm before its eyes about to go: {@link #ownHand}). */
        boolean handBack;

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
    /** Whether the camera is out of its head for what its TERMINATE ends in; where it is put for its stab (to one side of the two of them). */
    private static boolean chasing;
    @Nullable
    private static Vec3 sideEye;
    /** For tests: how many drops of blood these have thrown so far. */
    private static int sprayed;
    /** For tests: how many times its own knife arm has been drawn before its own eyes, and the last time: {what it was in, how far into it, where its fist was (right, up, ahead), 1 with its knife in it}. */
    private static int ownDrawn;
    @Nullable
    private static float[] ownLast;
    /** For tests: its own knife arm drawn as it is this far into it (ticks), whatever the time; NaN: as it goes. */
    private static float ownAt = Float.NaN;

    private AngryClient() {
    }

    // ---------------------------------------------------------------- what the server says

    private static void handle(AngryActPayload payload) {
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
        if (payload.act() == AngryActPayload.NONE) {
            // Cut short (its target gone, its wrath unused): out of its motion over a few ticks, not all at once.
            if (was != null) {
                was.ends = Math.min(was.ends, now + (long) (CUT_SHORT * 50));
                was.cutShort = true;
            }
            if (mine) {
                WrathGame.over();
            }
            return;
        }
        if (payload.act() == AngryActPayload.WRATH) {
            if (was != null) {
                was.wrath = payload.data() / 100F;
            }
            if (mine) {
                WrathGame.hurt(payload.ticks() / 1000F);
            }
            return;
        }
        Act begun = new Act(payload.act(), payload.target(), now, payload.ticks());
        if (was != null && mc.level.getEntity(payload.who()) instanceof LivingEntity living) {
            float[] v = new float[CHANNELS];
            float w = sample(was, living, mc.getTimer().getGameTimeDeltaPartialTick(false), v);
            if (w > 0.001F) {
                begun.from = v;
                begun.fromW = w;
            }
            begun.fury = begun.furyO = was.fury;
        }
        ACTS.put(payload.who(), begun);
        switch (payload.act()) {
            case AngryActPayload.STAB, AngryActPayload.EXECUTED -> begun.faces = facing(payload.who(), payload.target());
            case AngryActPayload.GUARD -> {
                if (mine) {
                    WrathGame.begin(now);
                }
            }
            case AngryActPayload.PRIMED -> {
                begun.wrath = payload.data() / 100F;
                if (mine) {
                    WrathGame.primed(begun.wrath, payload.ticks());
                }
            }
            case AngryActPayload.EXECUTE -> {
                begun.wrath = payload.data() / 100F;
                begun.faces = facing(payload.who(), payload.target());
                Entity who = mc.level.getEntity(payload.who()), whom = mc.level.getEntity(payload.target());
                if (who != null && whom != null) {
                    float chest = (float) (whom.getY() - who.getY()) + whom.getBbHeight() * CHEST_AT;
                    begun.aim = chest < AngryMotion.CHEST ? -Mth.clamp((AngryMotion.CHEST - chest) / (AngryMotion.CHEST - CHEST_LOW), 0, 1)
                            : Mth.clamp((chest - AngryMotion.CHEST) / (CHEST_HIGH - AngryMotion.CHEST), 0, 1);
                }
                if (mine) {
                    WrathGame.over();
                    sideEye = null;
                    if (whom != null) {
                        // Its stab seen from one side of the two of them: as near as shows both, where the place lets it.
                        Vec3 chest = me.position().add(0, 1.2, 0), middle = whom.position().add(0, whom.getBbHeight() * CHEST_AT, 0);
                        double both = 1.2 + whom.getBbWidth() + whom.getBbHeight() * 0.35;
                        sideEye = SideShot.of(me, chest, middle, me.getY() + 1.3 + whom.getBbHeight() * 0.08, 0.1, both, both * 1.3, both * 0.8);
                    }
                }
            }
            default -> {
            }
        }
        if (mine) {
            Vec3 goes = me.getDeltaMovement();
            if (locks(begun) && goes.y > 0) {
                // (Whatever was carrying it up as it began, a leap: no further up.)
                me.setDeltaMovement(goes.x, 0, goes.z);
            }
            if (mc.screen instanceof SkillWheelScreen && (locks(begun) || begun.act == AngryActPayload.GUARD)) {
                mc.setScreen(null);
            }
        }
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

    /** Whether that moment of it is a pose of its whole body (its wrath kept: only as it comes out from behind its arms). */
    private static boolean posed(Act act) {
        return act.act != AngryActPayload.PRIMED || act.time() < UNGUARD_TICKS;
    }

    /** client/DefeatClient.pose: whether that one is seen posed by one of them now. */
    static boolean acting(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act != null && !act.over() && posed(act);
    }

    /** What its TERMINATE ends in, {@code t} ticks in, for where its target's chest is: into {@code v}. */
    private static void execute(Act act, float t, float[] v) {
        EXECUTE[1].sample(t, v);
        if (Math.abs(act.aim) > 0.01F) {
            float[] other = new float[CHANNELS];
            EXECUTE[act.aim < 0 ? 0 : 2].sample(t, other);
            float k = Math.abs(act.aim);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] += (other[c] - v[c]) * k;
            }
        }
        AngryMotion.wrench(v, t, AngryFollowUps.EXEC_TWIST, AngryFollowUps.TWISTS);
        // (Shaking with it as it holds its knife in: from its stab until it tears it out.)
        if (t > AngryFollowUps.EXEC_STAB + 2 && t < AngryFollowUps.EXEC_RIP) {
            AngryMotion.shudder(v, t, 0.2F + 0.3F * act.fury);
        }
    }

    /** That one's pose now, into {@code v}; how much of it shows (0: none). */
    private static float sample(Act act, LivingEntity entity, float partial, float[] v) {
        long now = Util.getMillis();
        if (now >= act.ends) {
            return 0;
        }
        float t = act.time(), fury = Mth.lerp(partial, act.furyO, act.fury), w;
        switch (act.act) {
            case AngryActPayload.STAB -> {
                STAB.sample(t, v);
                w = STAB.weight(t);
            }
            case AngryActPayload.LACERATE -> {
                LACERATE.sample(t, v);
                w = LACERATE.weight(t);
            }
            case AngryActPayload.GUARD -> {
                AngryMotion.guard(t, fury, v);
                w = ease(t / GUARD_COMES);
            }
            case AngryActPayload.PRIMED -> {
                UNGUARD.sample(t, v);
                AngryMotion.shudder(v, t, 0.2F + 0.8F * fury);
                w = UNGUARD.weight(t);
            }
            case AngryActPayload.EXECUTE -> {
                execute(act, t, v);
                w = EXECUTE[1].weight(t);
            }
            case AngryActPayload.EXECUTED -> {
                EXECUTED.sample(t, v);
                AngryMotion.wrenched(v, t, AngryFollowUps.EXEC_TWIST, AngryFollowUps.TWISTS);
                w = EXECUTED.weight(t);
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

    /** How much of its motion's legs and place it keeps: all of it, but behind its arms and coming out from them, where it walks: the less the faster. */
    private static float standing(Act act, LivingEntity entity, float partial) {
        return act.act == AngryActPayload.GUARD || act.act == AngryActPayload.PRIMED ? 1 - Mth.clamp(entity.walkAnimation.speed(partial) * 2.5F, 0, 1) : 1;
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
        return w <= 0.001F ? null : FollowUpClient.posed(model, v, w, w * standing(act, entity, partial));
    }

    /**
     * Its wrath kept, it goes about as it will, shaken with it still (the user's: "conservando las sacudidas de la parte de
     * carga"): its head, its chest and its arms, over however the game has them (client/DefeatClient.pose, once nothing
     * else poses it).
     */
    static void shudder(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.over() || act.act != AngryActPayload.PRIMED || posed(act) && UNGUARD.weight(act.time()) > 0.5F) {
            return;
        }
        float[] v = new float[CHANNELS];
        float partial = ageInTicks - entity.tickCount, fury = Mth.lerp(partial, act.furyO, act.fury);
        // (Coming in as it comes out from behind its arms; going with the last of its time.)
        float much = (0.2F + 0.8F * fury) * ease((act.time() - UNGUARD_TICKS * 0.5F) / (UNGUARD_TICKS * 0.5F)) * ease((act.ends - Util.getMillis()) / 400F);
        AngryMotion.shudder(v, act.time(), much);
        model.head.xRot += v[FollowUpMotion.HEAD_PITCH];
        model.head.yRot += v[FollowUpMotion.HEAD_YAW];
        model.head.zRot += v[FollowUpMotion.HEAD_ROLL];
        model.hat.copyFrom(model.head);
        model.body.zRot += v[FollowUpMotion.TORSO_ROLL] * 0.6F;
        model.rightArm.xRot += v[FollowUpMotion.R_ARM_PITCH];
        model.rightArm.zRot += v[FollowUpMotion.R_ARM_ROLL];
        model.leftArm.xRot += v[FollowUpMotion.L_ARM_PITCH];
        model.leftArm.zRot += v[FollowUpMotion.L_ARM_ROLL];
    }

    /** Its knife's trail in its cuts (client/KnifeTrail's layer): its stab's, its LACERATION's, its last cut's. */
    static void trail(PoseStack pose, MultiBufferSource buffers, LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.over()) {
            return;
        }
        float t = act.time();
        switch (act.act) {
            case AngryActPayload.STAB -> {
                if (STAB.weight(t) >= 0.98F) {
                    FollowUpClient.trail(pose, buffers, entity, t, STAB::sample);
                }
            }
            case AngryActPayload.LACERATE -> {
                if (LACERATE.weight(t) >= 0.98F) {
                    FollowUpClient.trail(pose, buffers, entity, t, LACERATE::sample);
                }
            }
            case AngryActPayload.EXECUTE -> {
                if (EXECUTE[1].weight(t) >= 0.98F) {
                    FollowUpClient.trail(pose, buffers, entity, t, (at, v) -> execute(act, at, v));
                }
            }
            default -> {
            }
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
        if (act == null || !posed(act)) {
            return;
        }
        float[] v = new float[CHANNELS];
        float w = sample(act, entity, event.getPartialTick(), v);
        if (w <= 0.001F) {
            return;
        }
        float stands = standing(act, entity, event.getPartialTick()) * w;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        MOVED.add(entity.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * stands, v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands, v[ROOT_Z] * stands);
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

    // ---------------------------------------------------------------- its wrath, as others see it

    /** How much of that one's wrath shows now (0 to 1; client/EmotionAuras, client/AngryEye): none, in no TERMINATE. */
    static float fury(Entity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        if (act == null || act.over() || act.act != AngryActPayload.GUARD && act.act != AngryActPayload.PRIMED && act.act != AngryActPayload.EXECUTE) {
            return 0;
        }
        // (Gone with the last of its time: not all at once.)
        float shows = Mth.lerp(partial, act.furyO, act.fury) * ease((act.ends - Util.getMillis()) / 500F);
        if (act.act == AngryActPayload.EXECUTE) {
            // (What it ends in: its aura as ever, the two of them clear to see; flaring up again as it tears its knife out.)
            float t = act.time(), since = t - AngryFollowUps.EXEC_RIP;
            shows *= Math.max(ease(1 - t / 5F), since < 0 ? 0 : ease(since / 2F) * ease((12 - since) / 8F));
        }
        return shows;
    }

    /** How deep the shadow over that one's eyes is (0 to 1; client/AngryEye): by its wrath, all through its TERMINATE. */
    static float shade(Entity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        return act == null || act.over() ? 0 : Mth.lerp(partial, act.furyO, act.fury) * ease((act.ends - Util.getMillis()) / 500F);
    }

    /** Whether that one's wrath is kept (its charge over): its eye lit. */
    static boolean lit(Entity entity) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        return act != null && !act.over() && (act.act == AngryActPayload.PRIMED || act.act == AngryActPayload.EXECUTE);
    }

    /** Whether that one is in its TERMINATE's charge, or has its wrath kept: its eyes darkened. */
    static boolean wrathful(Entity entity) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        return act != null && !act.over() && (act.act == AngryActPayload.GUARD || act.act == AngryActPayload.PRIMED || act.act == AngryActPayload.EXECUTE);
    }

    /**
     * Whether that one is outlined in red on this client's screen (mixin/client: as one that glows; the user's: "empieza a
     * ver auras estilo effecto de glowing rojas a los objetivos cercanos"): alive, not itself, near enough for how much
     * wrath its own player has, charging it or keeping it.
     */
    public static boolean glows(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (me == null || entity == me || !(entity instanceof LivingEntity living) || !living.isAlive() || entity.isInvisible()) {
            return false;
        }
        Act mine = ACTS.isEmpty() ? null : ACTS.get(me.getId());
        if (mine == null || mine.over() || mine.act != AngryActPayload.GUARD && mine.act != AngryActPayload.PRIMED) {
            return false;
        }
        float fury = WrathGame.fury();
        double reach = 5 + 21 * fury;
        return fury >= 0.12F && entity.distanceToSqr(me) <= reach * reach;
    }

    /** ...and in what red: darker with little wrath, bright with much. */
    public static int glowColour() {
        float fury = WrathGame.fury();
        return Math.round(120 + 135 * fury) << 16 | Math.round(22 * (1 - fury)) << 8 | Math.round(26 * (1 - fury));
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
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            if (mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                goes(mc, entry.getValue(), living, living == me);
            }
        }
        Act mine = ACTS.get(me.getId());
        if (mine != null && mc.getCameraEntity() != me && mc.getConnection() != null && chasing) {
            // (Its client says nothing of where it is while the camera is off it: told here.)
            mc.getConnection().send(new ServerboundMovePlayerPacket.PosRot(me.getX(), me.getY(), me.getZ(), me.getYRot(), me.getXRot(), me.onGround()));
        }
    }

    /** Where on one its chest is, on the side towards {@code from}: where a knife goes in. */
    private static Vec3 wound(Entity whom, Entity from) {
        Vec3 to = from.position().subtract(whom.position()).multiply(1, 0, 1);
        to = to.lengthSqr() < 1e-4 ? Vec3.ZERO : to.normalize().scale(whom.getBbWidth() * 0.4);
        return whom.position().add(to.x, whom.getBbHeight() * CHEST_AT, to.z);
    }

    /**
     * Blood thrown from {@code from} about {@code way}: so many drops, about that fast (blocks a tick), spread so wide (of
     * their speed), each a little faster or slower and a little off: every way, never two alike.
     */
    private static void spray(Entity whose, Vec3 from, Vec3 way, int drops, double fast, double wide) {
        Level level = whose.level();
        RandomSource random = level.random;
        var blood = ModParticles.blood(whose);
        for (int i = 0; i < drops; i++) {
            double speed = fast * (0.35 + 0.75 * random.nextDouble());
            level.addParticle(blood, from.x + (random.nextDouble() - 0.5) * 0.2, from.y + (random.nextDouble() - 0.5) * 0.2,
                    from.z + (random.nextDouble() - 0.5) * 0.2, way.x * speed + random.nextGaussian() * fast * wide, way.y * speed + random.nextGaussian() * fast * wide,
                    way.z * speed + random.nextGaussian() * fast * wide);
        }
        sprayed += drops;
    }

    /** One of them a tick on: how much of its wrath shows, which way its body faces, what its moments throw and show. */
    private static void goes(Minecraft mc, Act act, LivingEntity entity, boolean mine) {
        float t = act.time();
        act.furyO = act.fury;
        float wrath = mine && (act.act == AngryActPayload.GUARD || act.act == AngryActPayload.PRIMED) ? Math.max(act.wrath, WrathGame.wrath()) : act.wrath;
        act.fury += (AngryMotion.fury(wrath) - act.fury) * 0.3F;
        Entity other = act.other < 0 ? null : entity.level().getEntity(act.other);
        switch (act.act) {
            case AngryActPayload.STAB -> {
                if (act.shown == 0 && t >= AngryFollowUps.STAB_AT && other != null) {
                    act.shown = 1;
                    Vec3 away = other.position().subtract(entity.position()).multiply(1, 0, 1);
                    away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, entity.getYRot()) : away.normalize();
                    spray(other, wound(other, entity), away.scale(-0.6).add(0, 0.45, 0), 8, 0.22, 0.45);
                    spray(other, wound(other, entity).add(away.scale(other.getBbWidth() * 0.8)), away.add(0, 0.25, 0), 10, 0.3, 0.3);
                }
                if (mine && act.felt == 0 && t >= AngryFollowUps.STAB_AT - 1) {
                    act.felt = 1;
                    CameraShake.shake(160, 40, 0.9F, true);
                }
                handBack(mc, act, mine, t);
            }
            case AngryActPayload.LACERATE -> {
                // (Its body turns as its player does, until its cut: it goes the way it faces then.)
                if (t < AngryFollowUps.LACERATION_CUTS) {
                    act.faces = entity.getYRot();
                } else if (act.shown == 0 && (!mine || Float.isNaN(ownAt))) {
                    act.shown = 1;
                    LacerationSlash.show(entity, act.faces);
                    if (mine) {
                        CameraShake.shake(260, 45, 1.6F, true);
                    }
                }
                handBack(mc, act, mine, t);
            }
            case AngryActPayload.GUARD -> act.faces = entity.getYRot();
            case AngryActPayload.EXECUTE -> {
                if (other == null) {
                    break;
                }
                Vec3 away = other.position().subtract(entity.position()).multiply(1, 0, 1);
                away = away.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, entity.getYRot()) : away.normalize();
                Vec3 in = wound(other, entity), out = in.add(away.scale(other.getBbWidth() * 0.8));
                Vec3 aside = new Vec3(-away.z, 0, away.x);
                // Its stab: out of its back, and a little back at who did it.
                if (act.shown == 0 && t >= AngryFollowUps.EXEC_STAB) {
                    act.shown = 1;
                    spray(other, out, away.add(0, 0.2, 0), 26, 0.42, 0.28);
                    spray(other, in, away.scale(-0.5).add(0, 0.5, 0), 10, 0.2, 0.5);
                }
                // Held in it: running down from it.
                if (act.shown >= 1 && t < AngryFollowUps.EXEC_TWIST && entity.tickCount % 3 == 0) {
                    spray(other, in, new Vec3(0, -0.2, 0), 1, 0.05, 0.6);
                }
                // Each turn of it: to one side and the other.
                while (act.shown >= 1 && act.shown <= AngryFollowUps.TWISTS && t >= AngryFollowUps.EXEC_TWIST + act.shown - 1) {
                    spray(other, in, aside.scale(act.shown % 2 == 0 ? 0.8 : -0.8).add(away.scale(-0.3)).add(0, 0.5, 0), 6, 0.24, 0.4);
                    act.shown++;
                }
                // Torn out of it: up, all of it, and out to every side.
                if (act.shown == AngryFollowUps.TWISTS + 1 && t >= AngryFollowUps.EXEC_RIP) {
                    act.shown++;
                    spray(other, in, new Vec3(away.x * 0.12, 1, away.z * 0.12), 90, 0.75, 0.2);
                    spray(other, in, new Vec3(0, 0.5, 0), 50, 0.4, 0.55);
                    for (int i = 0; i < 16; i++) {
                        entity.level().addParticle(ParticleTypes.CRIT, in.x, in.y, in.z, (entity.level().random.nextDouble() - 0.5) * 1.2, 0.5 + entity.level().random.nextDouble(),
                                (entity.level().random.nextDouble() - 0.5) * 1.2);
                    }
                }
                // ...and after it as it goes up: falling from it.
                if (act.shown == AngryFollowUps.TWISTS + 2 && t < AngryFollowUps.EXEC_RIP + 22 && other.isAlive()) {
                    spray(other, other.position().add(0, other.getBbHeight() * 0.5, 0), new Vec3(0, -0.1, 0), 3, 0.12, 0.8);
                }
                if (mine) {
                    if (act.felt == 0 && t >= AngryFollowUps.EXEC_STAB) {
                        act.felt = 1;
                        CameraShake.blow(255, 110, 5);
                    }
                    while (act.felt >= 1 && act.felt <= AngryFollowUps.TWISTS && t >= AngryFollowUps.EXEC_TWIST + act.felt - 1) {
                        act.felt++;
                        CameraShake.shake(90, 30, 0.5F, true);
                    }
                    if (act.felt == AngryFollowUps.TWISTS + 1 && t >= AngryFollowUps.EXEC_RIP) {
                        act.felt++;
                        ImpactFrame.strike(FURIOUS_DARK, FURIOUS_LIGHT);
                        CameraShake.shake(480, 55, 2.8F, true);
                    }
                }
            }
            case AngryActPayload.EXECUTED -> act.faces = facing(entity.getId(), act.other);
            default -> {
            }
        }
        if (act.act == AngryActPayload.PRIMED) {
            act.faces = Float.NaN;
        }
        if (!Float.isNaN(act.faces)) {
            entity.yBodyRot = entity.yBodyRotO + Mth.clamp(Mth.wrapDegrees(act.faces - entity.yBodyRotO), -FACE_TURN, FACE_TURN);
        }
    }

    /**
     * This client's player's stab or LACERATION about to end: its knife as the game holds it out is set to come up from
     * under its view again (as one just taken in hand), where its own arm has just gone down out of sight ({@link #ownHand}).
     */
    private static void handBack(Minecraft mc, Act act, boolean mine, float t) {
        if (mine && !act.handBack && t >= act.ticks - 1) {
            act.handBack = true;
            mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
        }
    }

    // ---------------------------------------------------------------- this client's player's own

    /** Whether that moment of it leaves its player nothing to do (to move, hit, use): its stab, its LACERATION, what its TERMINATE ends in, and that done to it. */
    private static boolean locks(Act act) {
        return act.act == AngryActPayload.STAB || act.act == AngryActPayload.LACERATE || act.act == AngryActPayload.EXECUTE || act.act == AngryActPayload.EXECUTED;
    }

    @Nullable
    private static Act mine() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null || ACTS.isEmpty() ? null : ACTS.get(me.getId());
        return mine == null || mine.over() ? null : mine;
    }

    /** client/FollowUpClient#locked: whether this client's player's keys do nothing now for one of these. */
    static boolean locked() {
        Act mine = mine();
        return mine != null && locks(mine);
    }

    /** client/OmoriKeys: whether this client's player is in one that leaves it no menu to open (behind its arms too). */
    static boolean busy() {
        Act mine = mine();
        return mine != null && (locks(mine) || mine.act == AngryActPayload.GUARD);
    }

    /** client/HappyClient: whether the camera is out of this client's player's head for one of these (not its to put back). */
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

    /** This tick's way put on its body: along the ground just that, and never up (as client/FollowUpClient#hold). */
    private static void put(LocalPlayer me) {
        if (steers != null) {
            double up = me.getDeltaMovement().y;
            me.setDeltaMovement(steers.x, up >= 0 ? (me.onGround() ? -0.0784 : 0) : up, steers.z);
        }
    }

    /** Its eyes turned towards that point, at most that much (degrees). */
    private static void lookAt(LocalPlayer me, Vec3 point, float most) {
        Vec3 to = point.subtract(me.getEyePosition());
        if (to.lengthSqr() < 1e-4) {
            return;
        }
        float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z)), pitch = (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z)));
        me.setYRot(me.getYRot() + Mth.clamp(Mth.wrapDegrees(yaw - me.getYRot()), -most, most));
        me.setXRot(me.getXRot() + Mth.clamp(pitch - me.getXRot(), -most, most));
    }

    /**
     * This client's player in one of them, each tick before it moves: where its body goes is the motion's (as
     * client/FollowUpClient does for its own): its stab and what its TERMINATE ends in: brought right before its target
     * ({@link AngryFollowUps#STAB_NEAR}, {@link AngryFollowUps#EXEC_NEAR} blocks between the two) in time for its knife to
     * go in, then where it is, its eyes on its target's own once it has; its LACERATION, and one a TERMINATE is done to
     * (until it is thrown): where it is.
     */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer me) || me != Minecraft.getInstance().player) {
            return;
        }
        steers = null;
        Act mine = mine();
        if (mine == null || !locks(mine)) {
            return;
        }
        float t = mine.time();
        Entity target = mine.other < 0 ? null : me.level().getEntity(mine.other);
        Vec3 goes = Vec3.ZERO;
        switch (mine.act) {
            case AngryActPayload.STAB -> {
                float left = AngryFollowUps.STAB_AT - 0.5F - t;
                if (target != null && left > -1) {
                    goes = towards(me, before(me, target, AngryFollowUps.STAB_NEAR), left);
                }
            }
            case AngryActPayload.EXECUTE -> {
                float left = AngryFollowUps.EXEC_STAB - 2.5F - t;
                if (target != null && left > -1) {
                    goes = towards(me, before(me, target, AngryFollowUps.EXEC_NEAR), left);
                }
                if (target != null && t < AngryFollowUps.EXEC_RIP) {
                    // (Its eyes: on where its knife goes in at first; then up at its target's own.)
                    Vec3 looks = t < AngryFollowUps.EXEC_STAB + 3 ? wound(target, me) : target.getEyePosition();
                    lookAt(me, looks, t < AngryFollowUps.EXEC_STAB + 3 ? 30 : 9);
                }
            }
            case AngryActPayload.EXECUTED -> {
                // (Thrown by its last cut: the server's doing from then on.)
                if (t >= AngryFollowUps.EXEC_RIP - 2) {
                    return;
                }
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

    /** Behind its arms its attack and use keys are its charge's (client/WrathGame): nothing hit, used or picked by them. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (WrathGame.charging()) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- its own eyes

    /**
     * Behind its arms, in its own eyes (the user's: "ve los brazos cubriendo gran parte de su vision"): no hand held out
     * as ever, but both its forearms up before its face, crossed, from the bottom corners of its view to past its middle;
     * up as its charge begins, shaken with its wrath, thrown apart and down as it ends.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        Act mine = mine();
        if (me != null && mine != null && (mine.act == AngryActPayload.STAB || mine.act == AngryActPayload.LACERATE)) {
            ownHand(event, mc, me, mine);
            return;
        }
        if (me == null || mine == null || mine.act != AngryActPayload.GUARD && (mine.act != AngryActPayload.PRIMED || mine.time() >= 5)) {
            return;
        }
        event.setCanceled(true);
        if (event.getHand() != InteractionHand.MAIN_HAND || !(mc.getEntityRenderDispatcher().getRenderer(me) instanceof PlayerRenderer renderer)) {
            return;
        }
        float t = mine.time(), fury = Mth.lerp(event.getPartialTick(), mine.furyO, mine.fury);
        // (Up from under its view as it begins; apart and down as it ends.)
        float up = mine.act == AngryActPayload.GUARD ? ease(t / GUARD_COMES) : 1, apart = mine.act == AngryActPayload.PRIMED ? ease(t / 4F) : 0;
        long now = Util.getMillis();
        float shake = 0.004F + 0.014F * fury;
        PoseStack pose = event.getPoseStack();
        for (int side = 1; side >= -1; side -= 2) {
            float jx = (float) Math.sin(now / 23.0 + side) * shake, jy = (float) Math.sin(now / 31.0 + side * 2.1) * shake;
            pose.pushPose();
            // (Each from under a bottom corner of its view up across its middle to the other side: crossed below where it looks;
            // its right one before its left. Far enough off to be bars, not a heap; that much bigger for it.)
            pose.translate(side * (0.78F + 0.7F * apart) + jx, -0.9F - 1.0F * (1 - up) - 0.8F * apart + jy, side > 0 ? -0.95F : -1.1F);
            pose.mulPose(Axis.ZP.rotationDegrees(side * ((side > 0 ? 50 : 56) - 34 * apart)));
            pose.mulPose(Axis.XP.rotationDegrees(8));
            pose.mulPose(Axis.YP.rotationDegrees(side * -28));
            pose.scale(1.85F, 1.85F, 1.85F);
            // (The model's own arm stands from its shoulder's place out to one side of the middle: brought onto it.)
            pose.translate(side * 0.375F, 0, 0);
            if (side > 0) {
                renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), me);
            } else {
                renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), me);
            }
            pose.popPose();
        }
    }

    /**
     * Its stab and its LACERATION, in its own eyes (the user's: "al hacer un golpe con la skill 1 se vera en primera persona
     * el movimiento de apuñalada con el brazo y el cuchillo y igual con laceration"): not its knife held out as the game
     * holds it, but its knife arm itself as client/AngryOwnEyes has it at this moment: its skin's own arm, bending at its
     * elbow, its knife in its fist as it is held for all to see; trembling as its stab is pressed in. Its other hand as ever.
     */
    private static void ownHand(RenderHandEvent event, Minecraft mc, LocalPlayer me, Act mine) {
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        // (One whose knife hand is its left: its knife arm is drawn on its right all the same, as all see it; nothing else there.)
        if (!main && me.getMainArm() != net.minecraft.world.entity.HumanoidArm.LEFT) {
            return;
        }
        event.setCanceled(true);
        if (!main) {
            return;
        }
        float t = Float.isNaN(ownAt) ? mine.time() : ownAt;
        float[] v = new float[AngryOwnEyes.CHANNELS];
        boolean stab = mine.act == AngryActPayload.STAB;
        (stab ? OWN_STAB : OWN_LACERATE).sample(t, v);
        if (stab && Float.isNaN(ownAt)) {
            // Pressed in: its fist shaking with it, less and less.
            float since = t - AngryFollowUps.STAB_AT;
            if (since > 0 && since < 6) {
                float much = 0.012F * (1 - since / 6);
                long now = Util.getMillis();
                v[AngryOwnEyes.RIGHT] += much * (float) Math.sin(now / 13.0);
                v[AngryOwnEyes.UP] += much * (float) Math.sin(now / 17.0 + 1.1);
                v[AngryOwnEyes.ROLL] += much * 6 * (float) Math.sin(now / 15.0 + 0.5);
            }
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.arm(v));
        BentLimbs.ownArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, v[AngryOwnEyes.ELBOW]);
        pose.popPose();
        net.minecraft.world.item.ItemStack held = KnifeDisplay.shown(me, InteractionHand.MAIN_HAND, me.getMainHandItem());
        if (!held.isEmpty()) {
            pose.pushPose();
            pose.mulPose(AngryOwnEyes.knife(v));
            // (From its arm's own space to what is in its fist: as the game's own layer of held things puts it there.)
            pose.mulPose(Axis.XP.rotationDegrees(-90));
            pose.mulPose(Axis.YP.rotationDegrees(180));
            pose.translate(1 / 16F, 0.125F, -0.625F);
            mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(me, held, net.minecraft.world.item.ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose,
                    event.getMultiBufferSource(), event.getPackedLight());
            pose.popPose();
        }
        ownDrawn++;
        ownLast = new float[]{mine.act, t, v[AngryOwnEyes.RIGHT], v[AngryOwnEyes.UP], v[AngryOwnEyes.AHEAD], held.isEmpty() ? 0 : 1};
    }

    /** Its view shaken with its wrath (the user's: "empezaran a vibrar y tambalearse mas los textos y pantalla"): a fine tremble, and a slow sway; a little of it left while its wrath is kept. */
    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        Act mine = mine();
        if (mine == null || mine.act != AngryActPayload.GUARD && mine.act != AngryActPayload.PRIMED) {
            return;
        }
        float fury = WrathGame.fury() * (mine.act == AngryActPayload.GUARD ? 1 : 0.3F);
        if (fury <= 0.01F) {
            return;
        }
        double now = Util.getMillis();
        float tremble = 0.1F + 0.75F * fury;
        event.setRoll(event.getRoll() + tremble * (float) Math.sin(now / 19.0) + 2.2F * fury * (float) Math.sin(now / 640.0));
        event.setPitch(event.getPitch() + tremble * 0.6F * (float) Math.sin(now / 27.0 + 1.3));
        event.setYaw(event.getYaw() + tremble * 0.6F * (float) Math.sin(now / 23.0 + 0.4));
    }

    /**
     * Each frame: what this client's player's TERMINATE ends in, seen from out of its head (client/ChaseCamera): over its
     * right shoulder as it comes in; from one side of the two of them as its knife goes in, nearer and nearer through its
     * turns; from low down behind it as it tears it out, after its target as that goes up.
     */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        Act mine = mine();
        if (me == null || mine == null || mine.act != AngryActPayload.EXECUTE || me.isSpectator()) {
            if (chasing) {
                chasing = false;
                ChaseCamera.end();
            }
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false), t = mine.time();
        Vec3 feet = me.getPosition(partial);
        Entity target = me.level().getEntity(mine.other);
        Vec3 whom = target == null ? feet.add(Vec3.directionFromRotation(0, me.getYRot())) : target.getPosition(partial);
        float tall = target == null ? 1.8F : target.getBbHeight();
        Vec3 ahead = whom.subtract(feet).multiply(1, 0, 1);
        ahead = ahead.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, me.getYRot()) : ahead.normalize();
        Vec3 right = new Vec3(-ahead.z, 0, ahead.x), chest = feet.add(0, 1.2, 0), wound = whom.add(0, tall * CHEST_AT, 0);
        Vec3 eye, looks;
        // (Always from one side of the two of them: from behind OMORI its own aura is between its camera and whom it is done to.)
        Vec3 between = chest.lerp(whom.add(0, tall * 0.7, 0), 0.5), side = sideEye != null ? sideEye : between.add(right.scale(2.6)).add(0, 0.3, 0);
        Vec3 out = side.subtract(between).multiply(1, 0, 1);
        if (t < AngryFollowUps.EXEC_STAB - 3) {
            // (From behind its shoulder on that side, coming round to its side as it comes in.)
            Vec3 behind = chest.subtract(ahead.scale(1.8)).add(out.lengthSqr() < 1e-4 ? right : out.normalize().scale(1.5)).add(0, 0.5, 0);
            eye = behind.lerp(side, 0.6 * ease(t / (AngryFollowUps.EXEC_STAB - 3F)));
            looks = wound.lerp(between, 0.5);
        } else if (t < AngryFollowUps.EXEC_RIP - 2) {
            // (Nearer through its turns: to its hands on its knife.)
            float in = ease((t - AngryFollowUps.EXEC_STAB - 2) / (AngryFollowUps.EXEC_RIP - 5F - AngryFollowUps.EXEC_STAB));
            eye = side.lerp(between, 0.3 * in);
            looks = between.lerp(wound, 0.4 * in);
        } else {
            // (From low down on that side, further off: all of how high its target goes.)
            double rise = target == null ? 0 : Math.max(0, target.getPosition(partial).y - feet.y);
            eye = new Vec3(between.x + out.x * 1.55, feet.y + 0.4, between.z + out.z * 1.55);
            looks = between.add(0, 0.25 + rise * 0.55, 0);
        }
        ChaseCamera.put(chest, eye, looks);
        chasing = true;
    }

    /** No name over this client's own player seen from out of its head. */
    @SubscribeEvent
    public static void onNameTag(net.neoforged.neoforge.client.event.RenderNameTagEvent event) {
        if (chasing && event.getEntity() == Minecraft.getInstance().player) {
            event.setCanRender(net.neoforged.neoforge.common.util.TriState.FALSE);
        }
    }

    /** Behind its arms there is nothing to aim at: no crosshair (its heart is there). */
    @SubscribeEvent
    public static void onRenderLayer(net.neoforged.neoforge.client.event.RenderGuiLayerEvent.Pre event) {
        if (WrathGame.charging() && event.getName().equals(net.neoforged.neoforge.client.gui.VanillaGuiLayers.CROSSHAIR)) {
            event.setCanceled(true);
        }
    }

    // ---------------------------------------------------------------- over

    private static void clear() {
        ACTS.clear();
        steers = null;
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

    /** For tests: what that one is seen doing now (AngryActPayload's), or -1. */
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

    /** For tests: {how much of that one's wrath shows, where its TERMINATE's end is aimed (-1 to 1), its wrath as told}, or null. */
    @Nullable
    public static float[] wrathForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? null : new float[]{act.fury, act.aim, act.wrath};
    }

    /** For tests: whether the camera is out of this client's player's head for what its TERMINATE ends in. */
    public static boolean cameraForTests() {
        return chasing && ChaseCamera.on();
    }

    /** For tests: how many drops of blood these have thrown so far. */
    public static int sprayedForTests() {
        return sprayed;
    }

    /** For tests: how many times this client's player's own knife arm has been drawn before its own eyes (its stab, its LACERATION). */
    public static int ownDrawnForTests() {
        return ownDrawn;
    }

    /** For tests: the last time it was: {what it was in (AngryActPayload's), how far into it (ticks), where its fist was (right, up, ahead: blocks from its eyes), 1 with its knife in it}, or null. */
    @Nullable
    public static float[] ownLastForTests() {
        return ownLast == null ? null : ownLast.clone();
    }

    /** For tests: its own knife arm drawn before its eyes as it is {@code t} ticks into its stab or its LACERATION, whatever the time (NaN: as it goes again). */
    public static void ownAtForTests(float t) {
        ownAt = t;
    }

    /** For tests: that one as if told to be seen doing that, from now, for that long. */
    public static void showForTests(Entity entity, int target, int act, int ticks, int data) {
        handle(new AngryActPayload(entity.getId(), target, act, ticks, data));
    }
}
