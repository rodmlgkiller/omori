package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SadActPayload;
import com.omori.omorimod.network.SadStepPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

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
 * A SAD OMORI's follow-ups (followup/SadFollowUps: DEFENSIVE RECOVERY, STABBING STANCE) as they are seen, and what of
 * them is this client's own player's doing. The server says what is happening (network/SadActPayload: who, what, to whom,
 * for how long); here:
 * <ul>
 * <li>everyone in one of them is posed by its motion (client/SadMotion, put on the model as client/FollowUpClient does
 * its own): its left hand on its chest; its knife arm up before its neck, its knife held the other way round, and its
 * knife's answer to a blow it turns aside; its knife held up to stab, drawn tighter as its next stab is charged, and each
 * stab of it. Its legs are its own to walk on in all of them (still: its motion's). From one of DEFENSIVE RECOVERY's two
 * ways of standing into the other it goes in one motion, the one it leaves still going out as the other comes in
 * ({@link #coming}, {@link #leaving}): its knife is seen turned over in its fist on the way;</li>
 * <li>what goes with their moments: the cut that answers a blow, seen in blue over who struck; a stab's own cut over
 * whom it lands on, down, greyer on one with no JUICE left;</li>
 * <li>this client's player's own: in its DEFENSIVE RECOVERY its attack and use keys hit and use nothing: held, they are
 * what it asks for ({@link #onClientTick}: told to the server as it changes), shown beside its crosshair
 * ({@link #renderHints}); its hand on its chest, it stands where it is ({@link #onMovementInput}); in its STABBING
 * STANCE its attack key does nothing until its knife is charged all the way, then stabs ({@link #onInteraction}), its
 * charge shown under its crosshair;</li>
 * <li>and through its own eyes ({@link #onRenderHand}, as client/SadOwnEyes has them): its knife arm before its neck, its
 * blade back along its forearm across the bottom of its view, thrown up and swept through as it turns a blow aside; its
 * left forearm coming up under its view to its chest (both, as it goes from one to the other: {@link #ownRecovery}); its
 * knife up at its right, pointing forward and down, driven down before it as it stabs.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SadClient {

    /** A stab of its STABBING STANCE lands this long into its motion (ticks); its knife comes up beside its head over this long as its stance begins. */
    static final float STAB_AT = 2.2F, RAISE_TICKS = 6;
    private static final Clip PARRY = SadMotion.parry(SadFollowUps.PARRY_CUT, SadFollowUps.PARRY_TICKS), STAB = SadMotion.stab(STAB_AT, SadFollowUps.STAB_TICKS);
    /**
     * DEFENSIVE RECOVERY's ways of standing as they are seen: into one over this long (as long as it takes to be in it:
     * its windup), out of one over this long (longer than it takes to be free of it: what is seen is only seen, and going
     * from one into the other, the one left is still on its way out as the next comes in: one motion, not down to how it
     * stood between the two and up again).
     */
    private static final float SHOW_IN = SadFollowUps.MODE_WINDUP, SHOW_OUT = 5;
    private static final AngryOwnEyes.Take OWN_GUARD = SadOwnEyes.guard(SHOW_IN),
            OWN_PARRY = SadOwnEyes.parry(SadFollowUps.PARRY_CUT, SadFollowUps.PARRY_TICKS), OWN_RAISE = SadOwnEyes.raise(RAISE_TICKS),
            OWN_STAB = SadOwnEyes.stab(STAB_AT, SadFollowUps.STAB_TICKS), OWN_HEAL = SadOwnEyes.heal(SHOW_IN);
    /**
     * Its hand going to its chest, before its own eyes: what it holds is let down out of its view over this many ticks, this
     * far (as far as the game itself lets down what is being put away).
     */
    private static final float LOWER_TICKS = SHOW_IN * 0.7F, LOWER_BY = 0.6F;
    /** Out of one of them as it ends, or is cut short: over this many ticks. */
    private static final float OUT_TICKS = 5, CUT_SHORT = 3;
    /** Its body turned to face what its motion has it face: at most this much a tick (degrees). */
    private static final float FACE_TURN = 45;
    /** How long its knife takes to charge again in its STABBING STANCE, about, as others see it (ticks: its own client knows its own). */
    private static final float OTHERS_CHARGE = 25;
    /** SAD's own two colours (textures/emotions.png: its background's dark and its light), and the blue its knife's answer is seen in. */
    private static final int SAD_DARK = 0x0031D1, SAD_LIGHT = 0x00E5D5, BLUE_CUT = 0xFF5AB4FF, DRY_CUT = 0xFFC8CCD6;
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("sad_follow_ups");
    /** textures/gui/mouse.png (client/SkillTargeting's): two 11 x 15 mice, left button lit then right button lit, 1 pixel apart. */
    private static final ResourceLocation MOUSE = OmoriSprites.rl("textures/gui/mouse.png");
    private static final int MOUSE_W = 11, MOUSE_H = 15, MOUSE_TEX_W = 23;

    static {
        SadActPayload.clientHandler = SadClient::handle;
    }

    /** Someone in one of them. */
    private static final class State {
        /** Whether it is its STABBING STANCE (else its DEFENSIVE RECOVERY); since when; when it is over (Util.getMillis), or sooner (cut short). */
        final boolean stance;
        final long start;
        long ends;
        boolean cutShort;
        /**
         * DEFENSIVE RECOVERY: the way it stands (SadFollowUps.NO_MODE, HEALS, PARRIES), since when, and how much of that
         * same way showed already then (gone back into while it was still going out of it); the way it stood before,
         * still going out: which, since when it began and since when it was left, and how much of it showed as it was left.
         */
        int mode, left;
        /** (Since when it stands so, for its breathing; and since when it has been coming into it this time.) */
        long modeAt, cameAt, leftBegan, leftAt;
        float shownThen, leftShown;
        /** ...a blow turned aside: when (-1: none), what of it (SadActPayload.PARRIED's), whose. */
        long flickAt = -1;
        int flickData, flickTarget = -1;
        /** STABBING STANCE: its last stab: when (-1: none), at whom; whether this client began it itself (its own player's click). */
        long stabAt = -1;
        int stabTarget = -1;
        boolean stabOwn;
        /** Which way its body faces meanwhile (degrees); NaN: as it goes. */
        float faces = Float.NaN;
        /** This client's player's own: whether its knife was charged all the way on its last tick (heard as it gets there); whether its knife has been set to come up again as the game holds it. */
        boolean charged, handBack;

        State(boolean stance, long start, int ticks) {
            this.stance = stance;
            this.start = start;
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
    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final Set<Integer> MOVED = new HashSet<>();
    /** What this client's player's keys ask of its DEFENSIVE RECOVERY, as last told to the server. */
    private static int asked;
    /** For tests: what its keys are taken to ask for (-1: its keys' own). */
    private static int forced = -1;
    /** For tests: how many times its own arm has been drawn before its own eyes, and the last time: {what (1 guard, 2 parry, 3 heal, 4 raised, 5 stab), how far into it, where its fist was (right, up, ahead), 1 with its knife in it}. */
    private static int ownDrawn;
    @Nullable
    private static float[] ownLast;
    /** For tests: how many times its knife arm has been drawn let down out of its view, its other hand going to its chest. */
    private static int ownLowered;
    /** For tests: its own arm drawn as it is this far into its moment (ticks), whatever the time; NaN: as it goes. */
    private static float ownAt = Float.NaN;
    /** For tests: how many times its hints have been drawn, and how many cuts of these have been shown over someone. */
    private static int hintsDrawn, cutsShown;
    /** The game's own crosshair's picture (drawn here in its STABBING STANCE: {@link #ownCrosshair}). */
    private static final ResourceLocation CROSSHAIR = ResourceLocation.withDefaultNamespace("hud/crosshair");
    /** For tests: how many times its STABBING STANCE's own crosshair has been drawn, and the game's own left out for it; whom its knife was aimed at the last time its charge was drawn (null: nobody). */
    private static int crosshairsDrawn, crosshairsLeftOut;
    @Nullable
    private static LivingEntity aimed;

    private SadClient() {
    }

    // ---------------------------------------------------------------- what the server says

    private static void handle(SadActPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (mc.level == null || me == null) {
            return;
        }
        boolean mine = payload.who() == me.getId();
        long now = Util.getMillis();
        State was = STATES.get(payload.who());
        if (was != null && was.over()) {
            was = null;
        }
        Entity target = payload.target() < 0 ? null : mc.level.getEntity(payload.target());
        switch (payload.act()) {
            case SadActPayload.NONE -> {
                // Over, or cut short: out of how it stood over a few ticks, not all at once.
                if (was != null) {
                    was.ends = Math.min(was.ends, now + (long) (CUT_SHORT * 50));
                    was.cutShort = true;
                }
            }
            case SadActPayload.RECOVERY, SadActPayload.STANCE -> {
                STATES.put(payload.who(), new State(payload.act() == SadActPayload.STANCE, now, payload.ticks()));
                if (mine) {
                    asked = SadFollowUps.NO_MODE;
                    if (mc.screen instanceof SkillWheelScreen) {
                        mc.setScreen(null);
                    }
                }
            }
            case SadActPayload.HEAL, SadActPayload.PARRY, SadActPayload.IDLE -> {
                // (One that came to see it in the middle of it: as if it had just begun, for what is left of its time.)
                State state = was != null && !was.stance ? was : new State(false, now, payload.ticks());
                STATES.put(payload.who(), state);
                int mode = payload.act() == SadActPayload.HEAL ? SadFollowUps.HEALS : payload.act() == SadActPayload.PARRY ? SadFollowUps.PARRIES : SadFollowUps.NO_MODE;
                if (mode != state.mode) {
                    if (state.mode != SadFollowUps.NO_MODE) {
                        // Out of the way it stood: that one goes out from how much of it showed.
                        state.leftShown = coming(state, now);
                        state.left = state.mode;
                        state.leftBegan = state.modeAt;
                        state.leftAt = now;
                    }
                    // (Back into the one it was still going out of: on from what of it still shows.)
                    boolean back = mode != SadFollowUps.NO_MODE && mode == state.left;
                    state.shownThen = back ? leaving(state, now) : 0;
                    state.modeAt = back ? state.leftBegan : now;
                    if (back) {
                        state.left = SadFollowUps.NO_MODE;
                    }
                    state.mode = mode;
                    state.cameAt = now;
                    state.flickAt = -1;
                    if (mine && mode == SadFollowUps.HEALS) {
                        // (Its hand to its chest: it stands where it is; what was carrying it along stops.)
                        Vec3 goes = me.getDeltaMovement();
                        me.setDeltaMovement(0, goes.y, 0);
                    }
                    if (mine && mode == SadFollowUps.NO_MODE) {
                        state.handBack = false;
                    }
                }
            }
            case SadActPayload.PARRIED -> {
                if (was != null && !was.stance) {
                    was.flickAt = now;
                    was.flickData = payload.data();
                    was.flickTarget = payload.target();
                    if (mine) {
                        CameraShake.shake(150, 38, (payload.data() & 1) != 0 ? 0.9F : 0.5F, true);
                    }
                }
            }
            case SadActPayload.CUT -> {
                // Its knife's answer, over who struck: a cut from its left to its right, in blue, SAD's own colours beside it.
                if (target instanceof LivingEntity living && mc.level.getEntity(payload.who()) instanceof LivingEntity who) {
                    Vec3 ahead = living.position().subtract(who.position()).multiply(1, 0, 1);
                    ahead = ahead.lengthSqr() < 1e-4 ? Vec3.directionFromRotation(0, who.getYRot()) : ahead.normalize();
                    Vec3 right = new Vec3(-ahead.z, 0, ahead.x);
                    SlashEffects.cut(living, who.position().add(0, who.getBbHeight() * 0.75, 0), right, BLUE_CUT, SAD_DARK, SAD_LIGHT, 1.05F, 62, cutsShown);
                    cutsShown++;
                }
            }
            case SadActPayload.HEALED -> {
                if (mine) {
                    HealPulse.beat();
                }
            }
            case SadActPayload.STAB -> {
                if (was != null && was.stance) {
                    // (Its own player's stab is begun as it clicks: not begun again as the server says so a moment later.)
                    if (!(mine && was.stabOwn && now - was.stabAt < 400)) {
                        was.stabAt = now;
                    }
                    was.stabOwn = false;
                    was.stabTarget = payload.target();
                }
            }
            case SadActPayload.STABBED -> {
                // A stab landed, over whom it landed on: a cut straight down, SAD's own colours beside it; greyer on one with no JUICE left.
                if (target instanceof LivingEntity living && mc.level.getEntity(payload.who()) instanceof LivingEntity who) {
                    boolean dry = payload.data() != 0;
                    SlashEffects.cut(living, who.position().add(0, who.getBbHeight() * 0.9, 0), new Vec3(0, -1, 0), dry ? DRY_CUT : 0xFFFFFFFF, dry ? 0x30343C : SAD_DARK,
                            dry ? 0x8A8F9C : SAD_LIGHT, dry ? 1.2F : 1.0F, 58, cutsShown);
                    cutsShown++;
                    if (mine) {
                        CameraShake.shake(dry ? 220 : 140, 40, dry ? 1.3F : 0.7F, true);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- how much of what shows

    /** How long since that moment (ticks). */
    private static float since(long at, long now) {
        return (now - at) / 50F;
    }

    /** DEFENSIVE RECOVERY: how much of the way it stands shows now (0 to 1), coming into it; none: 0. */
    private static float coming(State state, long now) {
        return state.mode == SadFollowUps.NO_MODE ? 0 : state.shownThen + (1 - state.shownThen) * ease(since(state.cameAt, now) / SHOW_IN);
    }

    /** DEFENSIVE RECOVERY: how much of the way it stood before still shows (0 to 1), going out of it; none: 0. */
    private static float leaving(State state, long now) {
        return state.left == SadFollowUps.NO_MODE ? 0 : state.leftShown * (1 - ease(since(state.leftAt, now) / SHOW_OUT));
    }

    /** DEFENSIVE RECOVERY: how much of its ways of standing shows now in all (0 to 1): the one it is coming into and the one it is going out of. */
    private static float shows(State state, long now) {
        return 1 - (1 - coming(state, now)) * (1 - leaving(state, now));
    }

    /** DEFENSIVE RECOVERY: how much of that way of standing shows now (0 to 1): the one it is in, or the one it is going out of. */
    private static float shows(State state, int mode, long now) {
        return mode == SadFollowUps.NO_MODE ? 0 : mode == state.mode ? coming(state, now) : mode == state.left ? leaving(state, now) : 0;
    }

    /** DEFENSIVE RECOVERY: that way of standing as it is now, into {@code v}: its hand on its chest; its knife arm before its neck, or its answer to a blow. */
    private static void stands(State state, int mode, long now, float[] v) {
        if (mode == SadFollowUps.HEALS) {
            SadMotion.heal(since(mode == state.mode ? state.modeAt : state.leftBegan, now), v);
        } else if (flicking(state, now)) {
            PARRY.sample(since(state.flickAt, now), v);
        } else {
            SadMotion.guard(state.time(), v);
        }
    }

    private static boolean flicking(State state, long now) {
        return state.flickAt >= 0 && state.mode == SadFollowUps.PARRIES && since(state.flickAt, now) < SadFollowUps.PARRY_TICKS;
    }

    private static boolean stabbing(State state, long now) {
        return state.stabAt >= 0 && since(state.stabAt, now) < SadFollowUps.STAB_TICKS;
    }

    /** STABBING STANCE: how far its next stab is charged (0 to 1): this client's own player's as its game counts it; another's, about. */
    private static float charged(State state, LivingEntity entity, float partial, long now) {
        if (entity == Minecraft.getInstance().player && entity instanceof LocalPlayer me) {
            return me.getAttackStrengthScale(partial);
        }
        return state.stabAt < 0 ? 1 : Mth.clamp((since(state.stabAt, now) - SadFollowUps.STAB_TICKS * 0.5F) / OTHERS_CHARGE, 0, 1);
    }

    // ---------------------------------------------------------------- its pose

    /** That one's pose now, into {@code v}; how much of it shows (0: none). */
    private static float sample(State state, LivingEntity entity, float partial, float[] v) {
        long now = Util.getMillis();
        if (now >= state.ends) {
            return 0;
        }
        float t = state.time(), w;
        if (state.stance) {
            if (stabbing(state, now)) {
                STAB.sample(since(state.stabAt, now), v);
            } else {
                SadMotion.raised(t, charged(state, entity, partial, now), v);
            }
            w = ease(t / RAISE_TICKS);
        } else {
            float in = coming(state, now), out = leaving(state, now);
            w = 1 - (1 - in) * (1 - out);
            if (w <= 0.001F) {
                return 0;
            }
            if (in > 0.001F && out > 0.001F) {
                // From one way of standing into the other: the one left still going out as the next comes in, all of it
                // going straight from the one to the other (its knife turned over in its fist on the way).
                float[] from = new float[CHANNELS];
                stands(state, state.left, now, from);
                stands(state, state.mode, now, v);
                float k = in / (in + out);
                for (int c = 0; c < CHANNELS; c++) {
                    v[c] = from[c] + (v[c] - from[c]) * k;
                }
            } else {
                stands(state, in > 0.001F ? state.mode : state.left, now, v);
            }
        }
        float out = state.cutShort ? CUT_SHORT : OUT_TICKS;
        return w * ease((state.ends - now) / 50F / out);
    }

    /** How much of its motion's legs and place it keeps: all of it standing still; the less the faster it walks (its legs are its own). */
    private static float standing(LivingEntity entity, float partial) {
        return 1 - Mth.clamp(entity.walkAnimation.speed(partial) * 2.5F, 0, 1);
    }

    /** client/DefeatClient.pose: whether that one is seen posed by one of them now. */
    static boolean acting(Entity entity) {
        State state = STATES.isEmpty() ? null : STATES.get(entity.getId());
        if (state == null || state.over()) {
            return false;
        }
        return state.stance || shows(state, Util.getMillis()) > 0.001F;
    }

    /**
     * Its pose at this moment (HumanoidModelMixin, by way of client/DefeatClient.pose): the model posed by its motion; what
     * of it bends, for client/BentLimbs to draw. Null: nothing of it.
     */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        State state = STATES.get(entity.getId());
        if (state == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[CHANNELS];
        float partial = ageInTicks - entity.tickCount, w = sample(state, entity, partial, v);
        return w <= 0.001F ? null : FollowUpClient.posed(model, v, w, w * standing(entity, partial));
    }

    /** Its knife's trail in its cuts (client/KnifeTrail's layer): its answer to a blow turned aside, its stabs. */
    static void trail(PoseStack pose, MultiBufferSource buffers, LivingEntity entity) {
        State state = STATES.isEmpty() ? null : STATES.get(entity.getId());
        if (state == null || state.over()) {
            return;
        }
        long now = Util.getMillis();
        if (state.stance && stabbing(state, now) && state.time() >= RAISE_TICKS) {
            FollowUpClient.trail(pose, buffers, entity, since(state.stabAt, now), STAB::sample);
        } else if (!state.stance && flicking(state, now) && shows(state, now) >= 0.98F) {
            FollowUpClient.trail(pose, buffers, entity, since(state.flickAt, now), PARRY::sample);
        }
    }

    /** The whole of it where its motion has it (moved in its own way, let down for its legs, turned, tipped over its feet). */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        if (event.isCanceled() || STATES.isEmpty()) {
            return;
        }
        LivingEntity entity = event.getEntity();
        State state = STATES.get(entity.getId());
        if (state == null) {
            return;
        }
        float[] v = new float[CHANNELS];
        float w = sample(state, entity, event.getPartialTick(), v);
        if (w <= 0.001F) {
            return;
        }
        float stands = standing(entity, event.getPartialTick()) * w;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        MOVED.add(entity.getId());
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * stands, v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands, v[ROOT_Z] * stands);
        pose.mulPose(Axis.YP.rotation(v[ROOT_YAW] * stands));
        pose.mulPose(Axis.XP.rotation(v[ROOT_PITCH] * stands));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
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
        STATES.values().removeIf(State::over);
        long now = Util.getMillis();
        for (Map.Entry<Integer, State> entry : STATES.entrySet()) {
            if (mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                goes(entry.getValue(), living, now);
            }
        }
        State mine = STATES.get(me.getId());
        if (mine == null) {
            asked = SadFollowUps.NO_MODE;
            return;
        }
        if (mine.stance) {
            // Its knife charged all the way again: heard, once.
            boolean charged = me.getAttackStrengthScale(0) >= 1 && mine.time() >= RAISE_TICKS;
            if (charged && !mine.charged && mine.stabAt >= 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, 1.7F, 0.4F));
            }
            mine.charged = charged;
            handBack(mc, mine, now);
            return;
        }
        // Its DEFENSIVE RECOVERY: what its keys ask for now (its attack key: its hand to its chest; its use key: its knife
        // arm up; both: what it asked for already), told as it changes.
        boolean free = mc.screen == null && !mc.isPaused();
        boolean heal = free && mc.options.keyAttack.isDown(), parry = free && mc.options.keyUse.isDown();
        int wants = forced >= 0 ? forced : heal && parry ? (asked != SadFollowUps.NO_MODE ? asked : SadFollowUps.HEALS) : heal ? SadFollowUps.HEALS
                : parry ? SadFollowUps.PARRIES : SadFollowUps.NO_MODE;
        if (wants != asked) {
            asked = wants;
            PacketDistributor.sendToServer(new SadStepPayload(SadStepPayload.MODE, wants));
        }
        handBack(mc, mine, now);
    }

    /** One of them a tick on: which way its body faces. */
    private static void goes(State state, LivingEntity entity, long now) {
        if (state.stance || state.mode != SadFollowUps.NO_MODE) {
            state.faces = entity.getYRot();
            Entity whom = !state.stance && flicking(state, now) && state.flickTarget >= 0 ? entity.level().getEntity(state.flickTarget) : null;
            if (whom != null && whom != entity) {
                double dx = whom.getX() - entity.getX(), dz = whom.getZ() - entity.getZ();
                if (dx * dx + dz * dz > 1e-4) {
                    state.faces = (float) Math.toDegrees(Math.atan2(-dx, dz));
                }
            }
            entity.yBodyRot = entity.yBodyRotO + Mth.clamp(Mth.wrapDegrees(state.faces - entity.yBodyRotO), -FACE_TURN, FACE_TURN);
        } else {
            state.faces = Float.NaN;
        }
    }

    /**
     * This client's player's own arm before its eyes about to go (its stance over, or its knife arm coming down from before
     * its neck): its knife as the game holds it out is set to come up from under its view again, where its own arm has just
     * gone down.
     */
    private static void handBack(Minecraft mc, State mine, long now) {
        boolean going = mine.stance ? mine.ends - now <= 60 : mine.mode == SadFollowUps.NO_MODE && mine.left != SadFollowUps.NO_MODE
                && since(mine.leftAt, now) >= SHOW_OUT - 1;
        if (going && !mine.handBack) {
            mine.handBack = true;
            if (mine.stance || mine.left == SadFollowUps.HEALS) {
                mc.gameRenderer.itemInHandRenderer.itemUsed(InteractionHand.MAIN_HAND);
            }
        }
    }

    // ---------------------------------------------------------------- this client's player's own

    @Nullable
    private static State mine() {
        LocalPlayer me = Minecraft.getInstance().player;
        State mine = me == null || STATES.isEmpty() ? null : STATES.get(me.getId());
        return mine == null || mine.over() ? null : mine;
    }

    /** client/OmoriKeys: whether this client's player is in one of DEFENSIVE RECOVERY's two ways of standing (no menu to open: its hands are its own). */
    static boolean busy() {
        State mine = mine();
        return mine != null && !mine.stance && mine.mode != SadFollowUps.NO_MODE;
    }

    /**
     * In its DEFENSIVE RECOVERY its attack and use keys hit, use and pick nothing: they are its two ways of standing. In
     * its STABBING STANCE its attack key does nothing until its knife is charged all the way (the user's: "los golpes solo
     * se podran hacer cuando esten completamente cargados"); then it stabs: its own motion begun here and now, the server
     * told if there is nobody there to hit (a hit tells it by itself). A block before it is dug at as ever.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        State mine = mine();
        if (mine == null) {
            return;
        }
        if (!mine.stance) {
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        if (!event.isAttack()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        HitResult hit = mc.hitResult;
        event.setSwingHand(false);
        if (me == null || hit != null && hit.getType() == HitResult.Type.BLOCK) {
            return;
        }
        if (me.getAttackStrengthScale(0) < 1 || mine.time() < RAISE_TICKS) {
            event.setCanceled(true);
            return;
        }
        mine.stabAt = Util.getMillis();
        mine.stabOwn = true;
        mine.stabTarget = hit instanceof EntityHitResult entity ? entity.getEntity().getId() : -1;
        if (!(hit instanceof EntityHitResult)) {
            PacketDistributor.sendToServer(new SadStepPayload(SadStepPayload.STAB, 0));
        }
    }

    /** Its hand on its chest, it stands where it is (the user's: "se queda inmovil"): its keys move it nowhere. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onMovementInput(MovementInputUpdateEvent event) {
        State mine = mine();
        if (mine == null || mine.stance || mine.mode != SadFollowUps.HEALS || event.getEntity() != Minecraft.getInstance().player) {
            return;
        }
        Input input = event.getInput();
        input.leftImpulse = 0;
        input.forwardImpulse = 0;
        input.up = input.down = input.left = input.right = false;
        input.jumping = false;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof LocalPlayer me && me == Minecraft.getInstance().player) {
            State mine = mine();
            if (mine != null && !mine.stance && mine.mode == SadFollowUps.HEALS) {
                me.setSprinting(false);
            }
        }
    }

    // ---------------------------------------------------------------- its own eyes

    /**
     * Through its own eyes (the user's: "importante que el jugador pueda ver la animacion de estar preparandose para
     * parrear con el cuchillo"): not its knife held out as the game holds it, but its own arms as client/SadOwnEyes has
     * them at this moment: its skin's own arm, bending at its elbow, its knife in its fist.
     */
    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        State mine = mine();
        if (me == null || mine == null) {
            return;
        }
        long now = Util.getMillis();
        if (!mine.stance) {
            ownRecovery(mc, event, me, mine, now);
            return;
        }
        float[] v = new float[AngryOwnEyes.CHANNELS];
        int what;
        float t;
        float leaves = (mine.ends - now) / 50F;
        if (leaves < OUT_TICKS) {
            // Its stance over: its knife arm down again, as it came up.
            what = 4;
            t = Float.isNaN(ownAt) ? Math.max(0, leaves) * RAISE_TICKS / OUT_TICKS : ownAt;
            OWN_RAISE.sample(t, v);
        } else if (mine.time() < RAISE_TICKS && Float.isNaN(ownAt)) {
            what = 4;
            t = mine.time();
            OWN_RAISE.sample(t, v);
        } else if (stabbing(mine, now) || !Float.isNaN(ownAt) && mine.stabAt >= 0) {
            what = 5;
            t = Float.isNaN(ownAt) ? since(mine.stabAt, now) : ownAt;
            OWN_STAB.sample(t, v);
        } else {
            what = 4;
            t = mine.time();
            SadOwnEyes.raised(t, me.getAttackStrengthScale(event.getPartialTick()), v);
        }
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        // (Only its knife hand is its motion's; one whose knife hand is its left has its knife arm drawn on its right all
        // the same, as all see it.)
        if (!main && me.getMainArm() != HumanoidArm.LEFT) {
            return;
        }
        event.setCanceled(true);
        if (!main) {
            return;
        }
        boolean knife = ownKnifeArm(mc, event, me, v);
        ownDrawn++;
        ownLast = new float[]{what, t, v[AngryOwnEyes.RIGHT], v[AngryOwnEyes.UP], v[AngryOwnEyes.AHEAD], knife ? 1 : 0};
    }

    /**
     * DEFENSIVE RECOVERY before its own eyes: its knife arm before its neck (or its answer to a blow) for as much as that
     * way of standing shows, its other hand to its chest for as much as that one does: both while it goes from one into the
     * other (they are not the same arm: the one comes up as the other goes down). What the game holds out is let down out
     * of its view as its hand goes to its chest (from where the game holds it and as the game itself puts away what is
     * held, and up again the same way as its hand goes back down), and its own knife arm with it, if that is what is seen
     * there then.
     */
    private static void ownRecovery(Minecraft mc, RenderHandEvent event, LocalPlayer me, State mine, long now) {
        boolean flick = flicking(mine, now) || !Float.isNaN(ownAt) && mine.flickAt >= 0;
        float guards, heals;
        if (!Float.isNaN(ownAt) && mine.flickAt < 0) {
            // (For tests: the way it stands, this far into coming into it.)
            float w = Mth.clamp(ownAt / SHOW_IN, 0, 1);
            guards = mine.mode == SadFollowUps.PARRIES ? w : 0;
            heals = mine.mode == SadFollowUps.HEALS ? w : 0;
        } else {
            guards = shows(mine, SadFollowUps.PARRIES, now);
            heals = shows(mine, SadFollowUps.HEALS, now);
        }
        boolean ownKnife = guards > 0.001F, ownHand = heals > 0.001F;
        if (!ownKnife && !ownHand) {
            return;
        }
        boolean main = event.getHand() == InteractionHand.MAIN_HAND;
        float healT = heals * SHOW_IN;
        boolean lowering = ownHand && healT < LOWER_TICKS;
        float lowered = !ownHand ? 0 : LOWER_BY * ease(healT / LOWER_TICKS);
        if (!ownHand) {
            // (Only its knife hand is its motion's; one whose knife hand is its left has its knife arm drawn on its right
            // all the same, as all see it.)
            if (!main && me.getMainArm() != HumanoidArm.LEFT) {
                return;
            }
            event.setCanceled(true);
        } else if (!lowering || main && ownKnife) {
            // Its hand on its chest: neither hand as the game holds them, once what it held is down; until then they are
            // still the game's to draw, after this (but for its knife hand while its own knife arm is what is seen there).
            event.setCanceled(true);
        }
        if (!main) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        float[] hand = new float[AngryOwnEyes.CHANNELS], arm = new float[AngryOwnEyes.CHANNELS];
        boolean knife = false;
        float guardT = guards * SHOW_IN;
        int guardWhat = 1;
        if (ownHand) {
            if (heals >= 0.999F && mine.mode == SadFollowUps.HEALS) {
                SadOwnEyes.healing(since(mine.modeAt, now), hand);
            } else {
                OWN_HEAL.sample(healT, hand);
            }
            pose.pushPose();
            pose.mulPose(new Matrix4f().scaling(-1, 1, 1).mul(AngryOwnEyes.arm(hand)).scale(-1, 1, 1));
            BentLimbs.ownLeftArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, hand[AngryOwnEyes.ELBOW]);
            pose.popPose();
        }
        if (ownKnife) {
            if (flick) {
                guardWhat = 2;
                guardT = Float.isNaN(ownAt) ? since(mine.flickAt, now) : ownAt;
                OWN_PARRY.sample(guardT, arm);
            } else {
                OWN_GUARD.sample(guardT, arm);
            }
            pose.pushPose();
            pose.translate(0, -lowered, 0);
            knife = ownKnifeArm(mc, event, me, arm);
            pose.popPose();
        }
        if (lowering) {
            // (Left on what the game draws with this after its main hand's event: that hand, and its other one. Nothing else.)
            pose.translate(0, -lowered, 0);
            ownLowered++;
        }
        ownDrawn++;
        // (Said of the one it is coming into, when both are seen.)
        boolean ofHand = ownHand && (!ownKnife || mine.mode == SadFollowUps.HEALS);
        float[] said = ofHand ? hand : arm;
        ownLast = new float[]{ofHand ? 3 : guardWhat, ofHand ? healT : guardT, said[AngryOwnEyes.RIGHT], said[AngryOwnEyes.UP], said[AngryOwnEyes.AHEAD], knife ? 1 : 0};
    }

    /** Its knife arm as that moment has it, its knife in its fist: drawn before its own eyes. Whether it holds a knife there. */
    private static boolean ownKnifeArm(Minecraft mc, RenderHandEvent event, LocalPlayer me, float[] v) {
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.arm(v));
        BentLimbs.ownArm(pose, event.getMultiBufferSource(), event.getPackedLight(), me, v[AngryOwnEyes.ELBOW]);
        pose.popPose();
        ItemStack held = KnifeDisplay.shown(me, InteractionHand.MAIN_HAND, me.getMainHandItem());
        if (held.isEmpty()) {
            return false;
        }
        pose.pushPose();
        pose.mulPose(AngryOwnEyes.knife(v));
        // (From its arm's own space to what is in its fist: as the game's own layer of held things puts it there.)
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        pose.mulPose(Axis.YP.rotationDegrees(180));
        pose.translate(1 / 16F, 0.125F, -0.625F);
        mc.getEntityRenderDispatcher().getItemInHandRenderer().renderItem(me, held, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, false, pose,
                event.getMultiBufferSource(), event.getPackedLight());
        pose.popPose();
        return true;
    }

    // ---------------------------------------------------------------- beside its crosshair

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, LAYER_ID, SadClient::renderHints);
    }

    /**
     * Whether its crosshair is this class's to draw now: in its STABBING STANCE, in its own eyes, where the game would draw
     * its own (not with the game's debug screen up: its three axes are there instead). The game's has under it its own mark
     * of how far a hit is charged, and of whom it would land on: with its STABBING STANCE's charge drawn in that very place
     * they were one over the other (the user's: "que la barra de carga de la crosshair de stabing stance oculte la normal y
     * que tenga su propio indicador de que esta apuntando a una entidad").
     */
    private static boolean ownCrosshair() {
        Minecraft mc = Minecraft.getInstance();
        State mine = mine();
        return mine != null && mine.stance && mc.player != null && !mc.options.hideGui && mc.screen == null
                && mc.options.getCameraType().isFirstPerson() && !mc.player.isSpectator() && !mc.getDebugOverlay().showDebugScreen();
    }

    /** The game's own crosshair is not drawn where this class draws it ({@link #ownCrosshair}): what it has under it goes with it. */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && ownCrosshair()) {
            event.setCanceled(true);
            crosshairsLeftOut++;
        }
    }

    /** Whom this client's player's knife would land on now (what the game has under its crosshair, within its reach): one that lives, or null. */
    @Nullable
    private static LivingEntity aimedAt(Minecraft mc) {
        return mc.crosshairPickEntity instanceof LivingEntity living && living.isAlive() && !living.isSpectator() ? living : null;
    }

    /**
     * Under its crosshair. Its DEFENSIVE RECOVERY: its two keys and what each is (the user's: "le sale la opcion de
     * presionar click izquierdo ... al click derecho ..."): the one it is in lit, its hand to its chest greyed without JUICE
     * enough for it. Its STABBING STANCE: how far its knife is charged, lit as it gets there, under a crosshair of its own
     * ({@link #ownCrosshair}), whom its knife would land on marked at its four corners.
     */
    private static void renderHints(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        State mine = mine();
        if (me == null || mine == null || mc.options.hideGui || mc.screen != null || !mc.options.getCameraType().isFirstPerson() && mine.stance) {
            return;
        }
        int cx = graphics.guiWidth() / 2, cy = graphics.guiHeight() / 2;
        if (mine.stance) {
            float charge = me.getAttackStrengthScale(delta.getGameTimeDeltaPartialTick(false));
            // (All of it about its crosshair's own middle pixel: the game draws that picture, fifteen pixels a side, from half
            // the screen less seven and a half, rounded down, which is not always the screen's own middle; its charge an odd
            // number of pixels wide, to have a middle one. The user's: "se muestra descentrada".)
            int mx = (graphics.guiWidth() - 15) / 2 + 7, my = (graphics.guiHeight() - 15) / 2 + 7;
            int w = 23, x = mx - w / 2, y = my + 10;
            boolean full = charge >= 1;
            // (Its crosshair drawn here, as the game draws it: the game's own is not, for what it has under it: ownCrosshair.)
            if (ownCrosshair()) {
                RenderSystem.enableBlend();
                RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
                graphics.blitSprite(CROSSHAIR, (graphics.guiWidth() - 15) / 2, (graphics.guiHeight() - 15) / 2, 15, 15);
                RenderSystem.defaultBlendFunc();
                crosshairsDrawn++;
            }
            graphics.fill(x - 1, y - 1, x + w + 1, y + 3, 0xC0000000);
            graphics.fill(x, y, x + Math.round(w * charge), y + 2, full ? 0xFF00E5D5 : 0xFF2A56E0);
            // Whom its knife would land on, if anyone: marked at its crosshair's four corners (the game's own mark for it is
            // part of what is not drawn); its knife charged all the way: lit, and closing in on it.
            aimed = aimedAt(mc);
            if (aimed != null) {
                float beat = full ? 0.5F + 0.5F * Mth.sin(Util.getMillis() / 90F) : 0;
                int far = full ? 6 - Math.round(beat) : 7, colour = full ? 0xFF00E5D5 : 0xE0FFFFFF;
                for (int pass = 0; pass < 2; pass++) {
                    for (int sx = -1; sx <= 1; sx += 2) {
                        for (int sy = -1; sy <= 1; sy += 2) {
                            // (Each corner: a pixel and two more along each of its sides, towards the others; dark round them first.)
                            int px = mx + sx * far, py = my + sy * far;
                            for (int i = 0; i < 5; i++) {
                                int qx = px - (i == 1 ? sx : i == 2 ? 2 * sx : 0), qy = py - (i == 3 ? sy : i == 4 ? 2 * sy : 0);
                                if (pass == 0) {
                                    graphics.fill(qx - 1, qy - 1, qx + 2, qy + 2, 0xE0000000);
                                } else {
                                    graphics.fill(qx, qy, qx + 1, qy + 1, colour);
                                }
                            }
                        }
                    }
                }
            }
            hintsDrawn++;
            return;
        }
        Component heal = SkillWheelScreen.text(Component.translatable("gui." + OmoriMod.MOD_ID + ".sad.heal"));
        Component parry = SkillWheelScreen.text(Component.translatable("gui." + OmoriMod.MOD_ID + ".sad.parry"));
        boolean canHeal = JuiceUtil.get(me).current() >= SadFollowUps.healCost(me);
        float scale = 0.75F;
        int gap = 10, healW = MOUSE_W + 4 + mc.font.width(heal), parryW = MOUSE_W + 4 + mc.font.width(parry), all = healW + gap + parryW;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(cx, cy + 16, 0);
        pose.scale(scale, scale, 1);
        int x = -all / 2;
        hint(graphics, x, 0, heal, mine.mode == SadFollowUps.HEALS, canHeal);
        hint(graphics, x + healW + gap, 1, parry, mine.mode == SadFollowUps.PARRIES, true);
        pose.popPose();
        hintsDrawn++;
    }

    private static void hint(GuiGraphics graphics, int x, int button, Component text, boolean lit, boolean can) {
        Minecraft mc = Minecraft.getInstance();
        int width = MOUSE_W + 4 + mc.font.width(text);
        graphics.fill(x - 3, -4, x + width + 3, MOUSE_H - 1, lit ? 0xD0002A8C : 0x90000000);
        RenderSystem.enableBlend();
        float shade = can ? 1 : 0.45F;
        graphics.setColor(shade, shade, shade, 1);
        graphics.blit(MOUSE, x, -3, button * (MOUSE_W + 1), 0, MOUSE_W, MOUSE_H, MOUSE_TEX_W, MOUSE_H);
        graphics.setColor(1, 1, 1, 1);
        graphics.drawString(mc.font, text, x + MOUSE_W + 4, 0, !can ? 0xFF7A7A7A : lit ? 0xFF7CF4EC : 0xFFFFFFFF, false);
    }

    // ---------------------------------------------------------------- over

    private static void clear() {
        STATES.clear();
        asked = SadFollowUps.NO_MODE;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        clear();
    }

    // ---------------------------------------------------------------- for tests

    /** For tests: {1 its STABBING STANCE, 0 its DEFENSIVE RECOVERY; the way it stands; how much of that shows, hundredths; 1 in its knife's answer; 1 in a stab}, or null: in neither. */
    @Nullable
    public static int[] stateForTests(Entity entity) {
        State state = STATES.get(entity.getId());
        if (state == null || state.over()) {
            return null;
        }
        long now = Util.getMillis();
        return new int[]{state.stance ? 1 : 0, state.mode, Math.round((state.stance ? ease(state.time() / RAISE_TICKS) : shows(state, now)) * 100),
                !state.stance && flicking(state, now) ? 1 : 0, state.stance && stabbing(state, now) ? 1 : 0};
    }

    /** For tests: how far into its knife's answer, or its stab, that one is (ticks), or -1. */
    public static float momentForTests(Entity entity) {
        State state = STATES.get(entity.getId());
        long now = Util.getMillis();
        return state == null || state.over() ? -1 : state.stance ? (stabbing(state, now) ? since(state.stabAt, now) : -1)
                : flicking(state, now) ? since(state.flickAt, now) : -1;
    }

    /** For tests: that one's pose now as it is shown (its motion's things, each by how much of its motion shows), or null. */
    @Nullable
    public static float[] shownForTests(LivingEntity entity) {
        State state = STATES.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = state == null ? 0 : sample(state, entity, 1, v);
        if (w <= 0.001F) {
            return null;
        }
        for (int i = 0; i < v.length; i++) {
            v[i] *= w;
        }
        return v;
    }

    /** For tests: what this client's player's keys are taken to ask of its DEFENSIVE RECOVERY (-1: its keys' own again). */
    public static void wantForTests(int mode) {
        forced = mode;
    }

    /** For tests: how many times its own arm has been drawn before its own eyes; and the last time ({@link #ownLast}), or null. */
    public static int ownDrawnForTests() {
        return ownDrawn;
    }

    /** For tests: how many times its knife arm has been drawn going down out of its view (or back up), its other hand going to its chest. */
    public static int ownLoweredForTests() {
        return ownLowered;
    }

    @Nullable
    public static float[] ownLastForTests() {
        return ownLast == null ? null : ownLast.clone();
    }

    /** For tests: its own arm drawn as it is {@code t} ticks into its moment, whatever the time (NaN: as it goes again). */
    public static void ownAtForTests(float t) {
        ownAt = t;
    }

    /** For tests: {how many times its STABBING STANCE's own crosshair has been drawn, how many times the game's own was left out for it, the id of whom its knife was aimed at the last time its charge was drawn (-1: nobody)}. */
    public static int[] crosshairForTests() {
        return new int[]{crosshairsDrawn, crosshairsLeftOut, aimed == null ? -1 : aimed.getId()};
    }

    /** For tests: where its STABBING STANCE's crosshair's middle pixel is on a screen that wide and that high (the GUI's own pixels): what its charge and its corners are drawn about. */
    public static int[] crosshairMiddleForTests(int guiWidth, int guiHeight) {
        return new int[]{(guiWidth - 15) / 2 + 7, (guiHeight - 15) / 2 + 7};
    }

    /** For tests: {how many times its hints have been drawn under its crosshair, how many cuts of these have been shown over someone}. */
    public static int[] drawnForTests() {
        return new int[]{hintsDrawn, cutsShown};
    }

    /** For tests: that one as if told to be seen doing that, from now. */
    public static void showForTests(Entity entity, int target, int act, int ticks, int data) {
        handle(new SadActPayload(entity.getId(), target, act, ticks, data));
    }
}
