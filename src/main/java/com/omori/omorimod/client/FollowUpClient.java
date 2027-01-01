package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.mixin.client.CameraAccessor;
import com.omori.omorimod.network.FollowUpActPayload;
import com.omori.omorimod.network.FollowUpStatePayload;
import com.omori.omorimod.skill.SkillEffects;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;

/**
 * OMORI's follow-ups (followup/FollowUps) as they are seen: what its avatar does in each (the server's
 * FollowUpActPayload: who, what, on whom, for how long), and what goes with it on this client's own player.
 * <p>
 * Its avatar goes through the follow-up's motion ({@link FollowUpMotion}: key poses of its whole body, gone through
 * smoothly): the player's model posed by it each frame, its chest turned and leaning about its hips (its shoulders and
 * head with it), its arms in its chest's own way, its elbows and knees bending (client/BentLimbs draws its limbs), its
 * hips let down as its legs fold, the whole of it moved, turned and tipped where the motion says; coming in from how it
 * stood and going back out to it.
 * <ul>
 * <li>ATTACK AGAIN: two more cuts, a backhand and a big one down with a stride.</li>
 * <li>TRIP: it runs at whom it trips and shoves it with both arms; its blow knocks its player's view down and back, as
 * it does OMORI's own screen ({@link #blow}).</li>
 * <li>FINAL STRIKE: cut after cut, faster and faster, the last with all of it. Neither it nor whom it cuts does anything
 * meanwhile: their keys do nothing ({@link #locked}); its player sees it all from one side (a camera of its own,
 * client/SideShot, shaken a little by each cut), back in its head when it is over, and times each of its cuts on a bar
 * under the two of them (client/StrikeBar, begun here as it begins); a player it is done to shrinks back
 * behind its arms, knocked by each cut.</li>
 * <li>A player shoved over by TRIP: thrown onto its back, lying there, sitting up, onto its feet again; its keys do
 * nothing until it has.</li>
 * </ul>
 * In its own eyes: its hand swings as each cut falls (ATTACK AGAIN) and as it shoves (TRIP), and its eyes go down and up
 * with its body. The follow-up it has ready is shown under its ENERGY bar (its bubble, small; TRIP's with how long it
 * still waits).
 * <p>
 * Whatever its player does meanwhile is nothing to its motion (the user's: "las animaciones estan conservando los
 * imputs de movimientos del jugador lo que bugea las animaciones"): in any of them its keys do nothing, to move, jump,
 * crouch, hit or use ({@link #locked}); and its body faces whom it is done with (its target, who shoved it, who cuts it),
 * turned there quickly as it begins and kept so, however its player turns its head ({@link #FACE_TURN}).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FollowUpClient {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("follow_up_ready");
    /** The follow-up ready, under the ENERGY bar: how big its bubble is there (the screen's units). */
    private static final int READY_W = 48, READY_H = 36;
    private static final int[] FINAL_STRIKE_CUTS = SkillEffects.finalStrikeCuts();
    /**
     * THE ABYSS's red sphere's pieces drawn into this client's player (its scene's own, client/AbyssScenes: no
     * act of the server's): what it is among the acts; when the last of its pieces reaches it, and how long all of it lasts
     * (ticks, client/OrbBurst's moments).
     */
    public static final int ABSORB = 6;
    private static final float ABSORB_LAST = OrbBurst.TOTAL_MS / 50F;
    public static final int ABSORB_TICKS = (int) Math.ceil(ABSORB_LAST) + 28;
    /**
     * Each act's motion (FollowUpActPayload's order: ATTACK AGAIN, TRIP, FINAL STRIKE, shoved over, held; none for its NONE;
     * then {@link #ABSORB}; then thrown down hard: longer in the air, a drop kick's or a FRENZY's last cut's; then thrown
     * straight up: longer still, a TERMINATE's last cut's).
     */
    private static final FollowUpMotion.Clip[] CLIPS = {
            FollowUpMotion.attackAgain(FollowUps.AGAIN_CUTS[0], FollowUps.AGAIN_CUTS[1], FollowUps.AGAIN_TICKS),
            FollowUpMotion.trip(FollowUps.TRIP_SHOVE, FollowUps.TRIP_TICKS),
            FollowUpMotion.finalStrike(FINAL_STRIKE_CUTS, SkillEffects.finalStrikeLastCut() + FollowUps.FINAL_STRIKE_AFTER),
            FollowUpMotion.down(FollowUps.DOWN_TICKS, FollowUps.DOWN_LANDS),
            FollowUpMotion.held(SkillEffects.finalStrikeLastCut(), FollowUps.HELD_FLIES, SkillEffects.finalStrikeLastCut() + FollowUps.HELD_LANDS),
            null,
            FollowUpMotion.absorb(ABSORB_LAST, ABSORB_TICKS),
            FollowUpMotion.down(FollowUps.DOWN_HARD_TICKS, FollowUps.DOWN_HARD_LANDS),
            FollowUpMotion.down(FollowUps.DOWN_HIGH_TICKS, FollowUps.DOWN_HIGH_LANDS),
            FollowUpMotion.pinned(),
            FollowUpMotion.up(FollowUps.UP_TICKS),
            null};

    /** Held by a faceless one, on its back or by its leg (faceless/Grip): it stays where it is, but it can hit. */
    private static boolean stuck(int act) {
        return act == FollowUpActPayload.PINNED || act == FollowUpActPayload.GRABBED;
    }

    /** Whether that is someone lying (its own eyes all the way down with it). */
    private static boolean lies(int act) {
        return down(act) || act == FollowUpActPayload.PINNED || act == FollowUpActPayload.UP;
    }

    /** Held so: over how many ticks its view is turned to who has it, and for how long it is kept there; how far it stands from the hole. */
    private static final float TURNS = 5, TURNED = 14;
    private static final double BY_HOLE = 1.05;
    /** Where its view was as it was caught. */
    private static float yaw0, pitch0;

    /** Whether that is someone thrown down (by a TRIP's shove, or harder). */
    private static boolean down(int act) {
        return act == FollowUpActPayload.DOWN || act == FollowUpActPayload.DOWN_HARD || act == FollowUpActPayload.DOWN_HIGH;
    }
    /** How much of what its body does its own eyes go down and up with (shoved over: all of it). */
    private static final float EYES_FOLLOW = 0.6F;
    /**
     * Its body turned to face whom it is done with: at most this much a tick (degrees); its head, however its player turns
     * it, no further round from its body than this (radians).
     */
    private static final float FACE_TURN = 45, HEAD_FREE = 1.1F;
    /**
     * ...its head no further up or down than this either (radians: a scene may have its player look at whom it cuts, and
     * right up against it that is at its feet); and over its motion's last ticks its body is let back round to where it
     * looks itself (nothing to snap as it is let go of).
     */
    private static final float HEAD_UP = 0.6F, HEAD_DOWN = 0.75F, FACE_BACK = 6;
    /** A motion cut short (its target gone): out of it over this many ticks. */
    private static final int CUT_SHORT = 3;
    /**
     * TRIP's run: there this long before its shove (ticks: gathered before whom it shoves); FINAL STRIKE's step right up
     * against its target: no faster than this (blocks a tick).
     */
    private static final float TRIP_THERE = 1.5F;
    private static final double STEP_FASTEST = 1.3;
    /** FINAL STRIKE: how far up its target OMORI's own eyes are turned to (of its height). */
    private static final double LOOKS_AT = 0.72;
    /**
     * A player held by a FINAL STRIKE is let go of this long before its last cut (ticks): that cut throws it, the server's
     * doing, told to this client a moment sooner or later than its own count of the cuts has it.
     */
    private static final float THROWN_SOON = 4;

    /**
     * Someone in a follow-up: what (FollowUpActPayload's), with whom (an entity's id; -1: nobody), since when, for how long
     * (ticks); whether its time is a scene's (Freeze's clock, at the scene's pace) and not the world's (Util.getMillis).
     */
    private record Act(int act, int other, long start, int ticks, boolean scene, float faces) {

        float time() {
            return scene ? (Freeze.now() - start) * SceneScreen.speed / 50F : (Util.getMillis() - start) / 50F;
        }

        boolean over() {
            return time() >= ticks;
        }

        @Nullable
        FollowUpMotion.Clip clip() {
            return act >= 0 && act < CLIPS.length ? CLIPS[act] : null;
        }

        /** Its pose now, into {@code v}; how much of it shows (0: none). */
        float sample(float[] v) {
            FollowUpMotion.Clip clip = clip();
            float t = time();
            if (clip == null || t >= ticks) {
                return 0;
            }
            clip.sample(t, v);
            if (act == FollowUpActPayload.HELD) {
                FollowUpMotion.jolt(v, t, FINAL_STRIKE_CUTS);
            } else if (act == ABSORB) {
                FollowUpMotion.breathe(v, t);
            } else if (act == FollowUpActPayload.PINNED) {
                FollowUpMotion.struggle(v, t, 0);
            }
            // (Told to last less than its motion does: out of it by then all the same.)
            return clip.weight(t) * (ticks < clip.length ? FollowUpMotion.ease((ticks - t) / 3F) : 1);
        }
    }

    /** By entity id. The client's main thread only. */
    private static final Map<Integer, Act> ACTS = new HashMap<>();
    private static final Set<Integer> MOVED = new HashSet<>();
    /**
     * This client's player's own: how many of its cuts it has seen coming (its hand swung) and felt land (its camera
     * shaken); whether the camera is off it.
     */
    private static int seen, felt;
    private static boolean camera;
    /**
     * This tick's way along the ground for this client's player's body in one of these motions ({@link #onPlayerTick});
     * null: in none of them, or in one that leaves it to itself (thrown).
     */
    @Nullable
    private static Vec3 steers;
    /**
     * Its FINAL STRIKE's camera: what it looks at (between the two of them), and whether it has begun to go slowly round
     * them (once it is there: ROUND_AT ticks in; ROUND degrees round by its last cut, a little nearer).
     */
    @Nullable
    private static Vec3 cameraLooks;
    private static boolean cameraRound;
    private static final float ROUND_AT = 8, ROUND = 32, ROUND_NEARER = 0.86F;
    /**
     * Its knife's trail in a cut (what a fast blade leaves in the eye): its blade in its arm's own space (pixels: from by
     * its fist to its tip), how far back the trail goes (ticks), in how many pieces; how fast its tip has to go for any of
     * it to show (pixels a tick: from none to all of it).
     */
    private static final Vector3f BLADE_FROM = new Vector3f(FollowUpMotion.BOLSTER[0], FollowUpMotion.BOLSTER[1], FollowUpMotion.BOLSTER[2]),
            BLADE_TO = new Vector3f(FollowUpMotion.TIP[0], FollowUpMotion.TIP[1], FollowUpMotion.TIP[2]);
    private static final float TRAIL_TICKS = 1.7F, TRAIL_SLOW = 5, TRAIL_FAST = 14;
    private static final int TRAIL_STEPS = 12;
    /** For tests: when a trail was last drawn (Util.getMillis; 0: never). */
    private static long trailAt;

    static {
        FollowUpActPayload.clientHandler = FollowUpClient::handle;
    }

    private FollowUpClient() {
    }

    private static void handle(FollowUpActPayload payload) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        boolean mine = me != null && payload.who() == me.getId();
        if (payload.act() == FollowUpActPayload.NONE) {
            // Cut short (its target gone, its OMORI gone): out of its motion over a few ticks, not all at once.
            Act was = ACTS.get(payload.who());
            if (was != null) {
                int soon = Mth.ceil(was.time()) + CUT_SHORT;
                if (soon < was.ticks) {
                    ACTS.put(payload.who(), new Act(was.act, was.other, was.start, soon, was.scene, was.faces));
                }
                if (mine) {
                    letGo();
                    StrikeBar.end();
                }
            }
            return;
        }
        Act begun = new Act(payload.act(), payload.target(), Util.getMillis(), payload.ticks(), false, facing(payload.who(), payload.target()));
        ACTS.put(payload.who(), begun);
        if (!mine) {
            return;
        }
        seen = 0;
        // (Its own FINAL STRIKE: its cuts are its player's to time, on a bar. Anything else: no bar.)
        if (payload.act() == FollowUpActPayload.FINAL_STRIKE) {
            StrikeBar.begin(begun.start);
        } else {
            StrikeBar.end();
        }
        felt = 0;
        if (!down(payload.act())) {
            // (Whatever was carrying it up as it began, a leap: no further up. It comes down from where it is; where it goes
            // along the ground meanwhile: onPlayerTick.)
            Vec3 motion = me.getDeltaMovement();
            if (motion.y > 0) {
                me.setDeltaMovement(motion.x, 0, motion.z);
            }
        }
        if (stuck(payload.act())) {
            yaw0 = me.getYRot();
            pitch0 = me.getXRot();
            CameraShake.shake(payload.act() == FollowUpActPayload.PINNED ? 380 : 260, 50, payload.act() == FollowUpActPayload.PINNED ? 2.2F : 1.3F, true);
        }
        if (down(payload.act())) {
            // (Shoved over by a TRIP: its blow, on its own screen too.)
            blow();
        } else if (payload.act() == FollowUpActPayload.FINAL_STRIKE) {
            Entity target = me.level().getEntity(payload.target());
            if (target != null && mc.screen == null) {
                // (Where it will be: brought right up against its target as it begins, onPlayerTick.)
                Vec3 stands = before(me, target, FollowUps.FINAL_STRIKE_NEAR, true);
                // (Begun off the floor, a knife hit as it comes down from a leap: where it will have come down, about.)
                if (!me.onGround() && !me.getAbilities().flying) {
                    stands = new Vec3(stands.x, Math.min(me.getY(), Math.max(target.getY(), me.getY() - 2)), stands.z);
                }
                // Seen from one side, the two of them: far enough for both, as near as the place lets it.
                Vec3 chest = stands.add(0, me.getBbHeight() * 0.65, 0), middle = target.getBoundingBox().getCenter();
                double both = chest.distanceTo(middle) + target.getBbWidth() + target.getBbHeight();
                Vec3 shot = SideShot.of(me, chest, middle, me.getEyeY() + 0.5, 0.25, Math.max(5, both * 1.4), Math.max(4, both * 1.1), 3.2, 2.5);
                cameraLooks = chest.lerp(middle, 0.5);
                cameraRound = false;
                // (Its own eyes on whom it cuts: about its chest, not its middle. From right by it that is hardly down at
                // all; its middle had its head bowed at it all through.)
                ForestStoryClient.focus(target.position().add(0, target.getBbHeight() * LOOKS_AT, 0), 6);
                ForestStoryClient.cinematic(me.getEyePosition(), null, shot, middle, cameraLooks, 350);
                camera = true;
            }
        }
    }

    /**
     * The red sphere's scene: that one (this client's player) seen from now as the sphere bursts before it and its pieces
     * are drawn into it ({@link #ABSORB}; at its scene's pace, as client/RedOrbRenderer.absorb begun at this same moment).
     */
    public static void absorbing(Entity entity) {
        ACTS.put(entity.getId(), new Act(ABSORB, -1, Freeze.now(), ABSORB_TICKS, true, Float.NaN));
    }

    /**
     * TRIP's blow as OMORI's screen has it (Animations.json 289, TRIP BIG: on its frame 6, with its solid hit, the timing
     * "ft_doShake", its flash 255 / 100 / 255 for 5 frames: a screen shake as hard as they come, a short one): this
     * client's view knocked down and back (client/CameraShake.blow), for the OMORI whose shove it is and for a player
     * shoved over by it.
     */
    private static void blow() {
        CameraShake.blow(255, 100, 5);
    }

    /** This client's player's own follow-up over: back in its head. */
    private static void letGo() {
        if (camera) {
            camera = false;
            ForestStoryClient.endCinematic();
            ForestStoryClient.unfocus();
        }
    }

    /**
     * Whether this client's player's keys do nothing now (to move, jump, crouch, hit or use): in any of its follow-ups'
     * motions (ATTACK AGAIN, TRIP, FINAL STRIKE: its own; shoved over by a TRIP, held by a FINAL STRIKE; the red sphere
     * drawn into it), its body the motion's alone.
     */
    public static boolean locked() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null ? null : ACTS.get(me.getId());
        // (And a HAPPY OMORI's: client/HappyClient; an ANGRY one's: client/AngryClient; a SAD one's MEMENTO MORI: client/MementoClient.)
        return mine != null && !mine.over() && !stuck(mine.act) || HappyClient.locked() || AngryClient.locked() || MementoClient.locked()
                || StrangerDuelClient.locked() || LastStandClient.locked();
    }

    /** Whether this client's player is held by a faceless one: its keys to move do nothing. */
    public static boolean held() {
        LocalPlayer me = Minecraft.getInstance().player;
        Act mine = me == null ? null : ACTS.get(me.getId());
        return mine != null && !mine.over() && stuck(mine.act);
    }

    /**
     * Which way {@code who} faces in what is done with {@code other} (degrees, as a body's turn): towards it; NaN: as it
     * stands (nobody, or nobody to be seen here).
     */
    private static float facing(int who, int other) {
        Minecraft mc = Minecraft.getInstance();
        Entity one = mc.level == null ? null : mc.level.getEntity(who), two = mc.level == null || other < 0 ? null : mc.level.getEntity(other);
        if (one == null || two == null || one == two) {
            return Float.NaN;
        }
        double dx = two.getX() - one.getX(), dz = two.getZ() - one.getZ();
        return dx * dx + dz * dz < 1e-4 ? Float.NaN : (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    /** For tests: which way that one's body faces in its follow-up (degrees), or NaN. */
    public static float facesForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? Float.NaN : act.faces;
    }

    /** For tests: what that one is seen doing now (FollowUpActPayload's), or -1. */
    public static int actForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.act;
    }

    /** For tests: how far into its follow-up's motion that one is (ticks), or -1. */
    public static float timeForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act == null || act.over() ? -1 : act.time();
    }

    /** For tests: whether the camera is off this client's player for its FINAL STRIKE. */
    public static boolean cameraForTests() {
        return camera;
    }

    /** For tests: that one's pose now as its motion has it (FollowUpMotion's things), or null (in no follow-up). */
    @Nullable
    public static float[] poseForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        return act == null || act.sample(v) <= 0 ? null : v;
    }

    /** For tests: that one's pose now as it is shown (its motion's things, each by how much of its motion shows), or null. */
    @Nullable
    public static float[] shownForTests(Entity entity) {
        Act act = ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null ? 0 : act.sample(v);
        if (w <= 0) {
            return null;
        }
        for (int i = 0; i < v.length; i++) {
            v[i] *= w;
        }
        return v;
    }

    /** For tests: that one as if told to be seen doing that, from now, for that long. */
    public static void showForTests(Entity entity, int act, int ticks) {
        handle(new FollowUpActPayload(entity.getId(), -1, act, 0, ticks));
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer me = mc.player;
        if (mc.level == null || me == null) {
            ACTS.clear();
            letGo();
            return;
        }
        ACTS.values().removeIf(Act::over);
        // Each in one of them turned to face whom it is done with, and kept so (its body: whatever its player turns, or
        // walked, before it began). Its turn of the last tick is where this tick began: on from there.
        for (Map.Entry<Integer, Act> entry : ACTS.entrySet()) {
            Act act = entry.getValue();
            if (!Float.isNaN(act.faces) && mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
                // (Over its last ticks, back round to where it looks itself: nothing left to snap as its motion lets go of it.)
                float back = FollowUpMotion.ease(1 - (act.ticks - act.time()) / FACE_BACK);
                float faces = act.faces + Mth.wrapDegrees(living.getYRot() - act.faces) * back;
                living.yBodyRot = living.yBodyRotO + Mth.clamp(Mth.wrapDegrees(faces - living.yBodyRotO), -FACE_TURN, FACE_TURN);
            }
        }
        Act mine = ACTS.get(me.getId());
        if (mine == null) {
            letGo();
            return;
        }
        float t = mine.time();
        switch (mine.act) {
            case FollowUpActPayload.ATTACK_AGAIN -> {
                // In its own eyes: its hand swinging as each of its two cuts falls.
                while (seen < FollowUps.AGAIN_CUTS.length && t >= FollowUps.AGAIN_CUTS[seen] - 2) {
                    seen++;
                    me.swing(InteractionHand.MAIN_HAND, false);
                }
                // ...and each felt as it lands: its camera shaken a little (the second, the big one, more).
                while (felt < FollowUps.AGAIN_CUTS.length && t >= FollowUps.AGAIN_CUTS[felt]) {
                    felt++;
                    CameraShake.shake(felt == 1 ? 100 : 180, 40, felt == 1 ? 0.5F : 1.0F, true);
                }
            }
            case FollowUpActPayload.TRIP -> {
                if (seen == 0 && t >= FollowUps.TRIP_SHOVE - 2) {
                    seen = 1;
                    me.swing(InteractionHand.MAIN_HAND, false);
                }
                if (felt == 0 && t >= FollowUps.TRIP_SHOVE) {
                    felt = 1;
                    blow();
                }
            }
            case FollowUpActPayload.FINAL_STRIKE -> {
                // Each cut felt: its camera shaken a little (the last one hard).
                while (felt < FINAL_STRIKE_CUTS.length && t >= FINAL_STRIKE_CUTS[felt]) {
                    felt++;
                    boolean last = felt == FINAL_STRIKE_CUTS.length;
                    CameraShake.shake(last ? 420 : 110, last ? 55 : 40, last ? 2.4F : 0.55F, true);
                }
                Vec3 from = ForestStoryClient.cameraNow();
                if (camera && !cameraRound && t >= ROUND_AT && from != null && cameraLooks != null) {
                    // Its camera there: slowly round the two of them from now to its last cut, a little nearer (if the
                    // place lets it: nothing between where it ends and them).
                    cameraRound = true;
                    Vec3 out = from.subtract(cameraLooks);
                    // (Round towards OMORI's side of them, over its shoulder: its target stays in sight past it.)
                    Vec3 behind = me.position().subtract(cameraLooks);
                    double turn = Math.toRadians(ROUND) * (out.x * behind.z - out.z * behind.x >= 0 ? 1 : -1);
                    Vec3 to = cameraLooks.add(new Vec3(out.x * Math.cos(turn) - out.z * Math.sin(turn), out.y, out.x * Math.sin(turn) + out.z * Math.cos(turn))
                            .scale(ROUND_NEARER));
                    if (SideShot.seen(me, to, cameraLooks) && SideShot.seen(me, to, me.position().add(0, me.getBbHeight() * 0.65, 0))
                            && me.level().getBlockState(net.minecraft.core.BlockPos.containing(to)).isAir()) {
                        long ms = (long) ((FINAL_STRIKE_CUTS[FINAL_STRIKE_CUTS.length - 1] - t) * 50);
                        ForestStoryClient.cinematic(from, cameraLooks.add(out.add(to.subtract(cameraLooks)).scale(0.5 * 1.04)), to, cameraLooks, cameraLooks, Math.max(200, ms));
                    }
                }
                if (camera && mc.getCameraEntity() != me && mc.getConnection() != null) {
                    // (Its client says nothing of where it is while the camera is off it: told here, as it comes down
                    // if it was off its feet, and which way it has turned.)
                    mc.getConnection().send(new ServerboundMovePlayerPacket.PosRot(me.getX(), me.getY(), me.getZ(), me.getYRot(), me.getXRot(), me.onGround()));
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        if (event.getEntity() == Minecraft.getInstance().player && (locked() || held())) {
            event.getInput().forwardImpulse = 0;
            event.getInput().leftImpulse = 0;
            event.getInput().up = event.getInput().down = event.getInput().left = event.getInput().right = false;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
            // (Its body's way for this tick once more, right before the game moves it: what the water it stands in has
            // made of it since its tick began is nothing to it either.)
            hold(event.getEntity());
        }
    }

    /**
     * This tick's way for this client's player's body, as its motion has it ({@link #onPlayerTick}: null: left to itself),
     * put on it: along the ground just that, and never up (nothing of its own takes it up in any of these; what would is
     * from outside: an explosion, what throws it, a column of bubbles).
     */
    private static void hold(net.minecraft.world.entity.player.Player me) {
        if (steers != null) {
            // (Standing on the floor: as the game's own pull leaves one that stands there, not nothing at all: with nothing
            // to take it down onto it, it is taken for off the floor for a tick.)
            double up = me.getDeltaMovement().y;
            me.setDeltaMovement(steers.x, up >= 0 ? (me.onGround() ? -0.0784 : 0) : up, steers.z);
        }
    }

    // ---------------------------------------------------------------- where its body goes meanwhile

    /**
     * This client's player in one of these motions, each tick before it moves: where its body goes along the ground is the
     * motion's alone, nothing left of how it was moving as it began (the user's: "cuando el jugador se esta moviendo antes
     * de hacer una animacion conserva cierta inercia ... que hace que se mueva durante esta y se buge"): running or
     * leaping as its knife hit landed, it would go on for as long as it was in the air, into its target or past it.
     * <ul>
     * <li>ATTACK AGAIN, held by a FINAL STRIKE (until its last cut throws it), the red sphere drawn into it: it stays where
     * it is (coming straight down if it was off the floor).</li>
     * <li>TRIP: brought to right before whom it trips ({@link FollowUps#TRIP_GAP} blocks between the two), tick by tick, in
     * time for its shove, however far it was and however it was moving: never past it. Then where it is.</li>
     * <li>FINAL STRIKE: brought right up against its target ({@link FollowUps#FINAL_STRIKE_NEAR} blocks between the two),
     * nearer or back, over its first ticks; never over an edge. Then where it is.</li>
     * <li>Shoved over by a TRIP: thrown by it (the server's doing): as it is thrown.</li>
     * </ul>
     * (Its motion is set here each tick, before the game moves it by it: on the floor or in the air it goes just that far.)
     * <p>
     * Nor does anything from outside move it meanwhile (the user's: "su objetivo puede ser movido por una fuerza externa"):
     * whatever has been put on it since its last tick (thrown by a Warden's sonic boom, an explosion, a blow) is gone as
     * this one begins, what the water it stands in adds after that is gone before it is moved ({@link #onMovementInput}),
     * and it never goes up. What moves it without asking (a piston) the server puts right (followup/FollowUps#hold: for
     * the one FINAL STRIKE is done to).
     */
    @SubscribeEvent
    public static void onPlayerTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Pre event) {
        if (!(event.getEntity() instanceof LocalPlayer me) || me != Minecraft.getInstance().player) {
            return;
        }
        steers = null;
        Act mine = ACTS.get(me.getId());
        if (mine == null || mine.over()) {
            return;
        }
        float t = mine.time();
        Vec3 goes = Vec3.ZERO;
        switch (mine.act) {
            case FollowUpActPayload.DOWN, FollowUpActPayload.DOWN_HARD, FollowUpActPayload.DOWN_HIGH -> {
                return;
            }
            case FollowUpActPayload.HELD -> {
                // (Thrown by its last cut: the server's doing from then on.)
                if (t >= FINAL_STRIKE_CUTS[FINAL_STRIKE_CUTS.length - 1] - THROWN_SOON) {
                    return;
                }
            }
            case FollowUpActPayload.GRABBED -> {
                // (Drawn to the edge of the hole whoever has its leg is in, and kept there.)
                Entity by = me.level().getEntity(mine.other);
                if (by != null) {
                    Vec3 out = me.position().subtract(by.position()).multiply(1, 0, 1);
                    out = out.lengthSqr() < 0.01 ? Vec3.directionFromRotation(0, me.getYRot()).scale(-1) : out.normalize();
                    goes = towards(me, by.position().add(out.scale(BY_HOLE)), 3, 0.4);
                }
            }
            case FollowUpActPayload.TRIP -> {
                float left = FollowUps.TRIP_SHOVE - TRIP_THERE - t;
                Entity target = left > -TRIP_THERE ? me.level().getEntity(mine.other) : null;
                if (target != null) {
                    goes = towards(me, before(me, target, FollowUps.TRIP_GAP, false), left, FollowUps.TRIP_FASTEST);
                }
            }
            case FollowUpActPayload.FINAL_STRIKE -> {
                float left = FollowUps.FINAL_STRIKE_STEPS_IN - t;
                Entity target = left > -1 ? me.level().getEntity(mine.other) : null;
                if (target != null) {
                    goes = towards(me, before(me, target, FollowUps.FINAL_STRIKE_NEAR, true), left, STEP_FASTEST);
                }
            }
            default -> {
            }
        }
        // (And nothing from outside moves it either, the user's: thrown by a Warden's sonic boom, an explosion, a stream it
        // stands in: whatever has been put on it since its last tick is gone, and it never goes up. See onMovementInput.)
        steers = goes;
        hold(me);
        me.setSprinting(false);
    }

    /**
     * Where {@code me} stands to have {@code gap} blocks between it and {@code target} (their sides, not their middles),
     * on the line between the two as they are now, on its own side of it (never past it); where it is, if it is right on
     * it (nowhere to tell its side by) or, {@code floor} asked for, there is no floor there to stand on (an edge).
     */
    private static Vec3 before(LivingEntity me, Entity target, double gap, boolean floor) {
        Vec3 to = target.position().subtract(me.position()).multiply(1, 0, 1);
        double apart = to.length();
        if (apart < 1e-3) {
            return me.position();
        }
        Vec3 stands = me.position().add(to.scale((apart - (me.getBbWidth() + target.getBbWidth()) / 2 - gap) / apart));
        if (floor) {
            net.minecraft.core.BlockPos under = net.minecraft.core.BlockPos.containing(stands.x, me.getY() - 0.5, stands.z);
            if (me.level().getBlockState(under).getCollisionShape(me.level(), under).isEmpty()
                    && me.level().getBlockState(under.below()).getCollisionShape(me.level(), under.below()).isEmpty()) {
                return me.position();
            }
        }
        return stands;
    }

    /** Its motion along the ground for this tick, to be at {@code there} in {@code ticks} more (at once, if none are left), no faster than {@code fastest}. */
    private static Vec3 towards(LivingEntity me, Vec3 there, float ticks, double fastest) {
        Vec3 to = there.subtract(me.position()).multiply(1, 0, 1).scale(1 / Math.max(1, ticks));
        double fast = to.length();
        return fast > fastest ? to.scale(fastest / fast) : to;
    }

    /** Held still: nothing hit, used or picked either. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (locked()) {
            event.setSwingHand(false);
            event.setCanceled(true);
            return;
        }
        // (Held by a faceless one: on its back, its blows go to that one, there on top of it, wherever it looks; by its leg,
        // to that one if it looks at none of them.)
        Minecraft mc = Minecraft.getInstance();
        Act mine = event.isAttack() && mc.player != null ? ACTS.get(mc.player.getId()) : null;
        Entity by = mine == null || !stuck(mine.act) ? null : mc.level.getEntity(mine.other);
        if (by != null && by.isAlive() && (mine.act == FollowUpActPayload.PINNED || !(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult))) {
            mc.hitResult = new net.minecraft.world.phys.EntityHitResult(by);
        }
    }

    // ---------------------------------------------------------------- its pose

    /** DefeatClient.pose: whether that one is seen in a follow-up now. */
    static boolean acting(Entity entity) {
        Act act = ACTS.get(entity.getId());
        return act != null && !act.over() && act.clip() != null;
    }

    /**
     * How far over on its back that one is laid now (radians: 0 on its feet, a quarter turn flat on the floor): a player
     * shoved over by TRIP, as its motion tips the whole of it about its feet. What is drawn over it (a skill's animation:
     * client/SkillAnimations) is drawn over its body where it lies, not over where it stood.
     */
    static float laid(Entity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || !lies(act.act)) {
            return 0;
        }
        float[] v = new float[CHANNELS];
        float w = act.sample(v);
        return w <= 0 ? 0 : Mth.clamp(-v[ROOT_PITCH] * w, 0, Mth.HALF_PI);
    }

    /** How much of its motion's legs and place it keeps: all of it, but for a motion that gives way to its walking, by how fast it walks. */
    private static float standing(Act act, LivingEntity entity, float partialTick) {
        FollowUpMotion.Clip clip = act.clip();
        return clip != null && clip.walks ? 1 - Mth.clamp(entity.walkAnimation.speed(partialTick) * 2.5F, 0, 1) : 1;
    }

    /**
     * Its pose at this moment (HumanoidModelMixin, by way of DefeatClient.pose): the model posed by its motion; what of
     * it bends, for client/BentLimbs to draw (its limbs hidden meanwhile). Null: nothing of it (its own arm in its own
     * eyes, set up with no time: left as it is).
     */
    @Nullable
    static float[] pose(HumanoidModel<?> model, LivingEntity entity, float ageInTicks) {
        Act act = ACTS.get(entity.getId());
        if (act == null || ageInTicks == 0) {
            return null;
        }
        float[] v = new float[CHANNELS];
        float w = act.sample(v);
        if (w <= 0) {
            return null;
        }
        if (act.act == FollowUpActPayload.PINNED) {
            FollowUpMotion.struggle(v, 0, entity.getAttackAnim(ageInTicks - entity.tickCount));
        }
        return posed(model, v, w, w * standing(act, entity, ageInTicks - entity.tickCount));
    }

    /**
     * The model posed as {@code v} says (FollowUpMotion's things), {@code w} of the way from how it was; its legs,
     * {@code legs} of the way. What of it bends, for client/BentLimbs to draw. (A HAPPY OMORI's motions too: client/HappyClient.)
     */
    static float[] posed(HumanoidModel<?> model, float[] v, float w, float legs) {
        // Its chest about its hips (12 pixels under its neck): its neck, its head and its shoulders go with it.
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL] * w, v[TORSO_YAW] * w, v[TORSO_PITCH] * w);
        Vector3f neck = torso.transform(new Vector3f(0, -12, 0)).add(0, 12, 0);
        model.body.setPos(neck.x, neck.y, neck.z);
        model.body.xRot = v[TORSO_PITCH] * w;
        model.body.yRot = v[TORSO_YAW] * w;
        model.body.zRot = v[TORSO_ROLL] * w;
        model.head.setPos(neck.x, neck.y, neck.z);
        // (Its body held facing whom it is done with: its head no further round from it than a head goes, nor further up or
        // down; as much so as its motion shows.)
        model.head.xRot = Mth.lerp(w, model.head.xRot, Mth.clamp(model.head.xRot, -HEAD_UP, HEAD_DOWN)) + v[HEAD_PITCH] * w;
        model.head.yRot = Mth.lerp(w, model.head.yRot, Mth.clamp(model.head.yRot, -HEAD_FREE, HEAD_FREE)) + v[HEAD_YAW] * w;
        model.head.zRot = v[HEAD_ROLL] * w;
        // A neck bends only so far from the chest it stands on (the user's: "limita como se mueve la cabeza de omori ya que
        // por el angulo mirar hacia en frente hace que incline la cabeza por encima de lo que es fisicamente possible"):
        // however far its chest leans or turns in its motion and wherever its player looks, its head is no further back,
        // forward, round or to its side from its chest than that. (Flat out in its run, its chest far forward: its eyes
        // on the ground before it, as a runner's, not its head folded back onto its shoulders.)
        float held = Math.min(1, w * 1.5F);
        model.head.xRot = Mth.lerp(held, model.head.xRot,
                Mth.clamp(model.head.xRot, model.body.xRot - FollowUpMotion.NECK_BACK, model.body.xRot + FollowUpMotion.NECK_FORWARD));
        model.head.yRot = Mth.lerp(held, model.head.yRot,
                Mth.clamp(model.head.yRot, model.body.yRot - FollowUpMotion.NECK_ROUND, model.body.yRot + FollowUpMotion.NECK_ROUND));
        model.head.zRot = Mth.clamp(model.head.zRot, model.body.zRot - FollowUpMotion.NECK_TILT, model.body.zRot + FollowUpMotion.NECK_TILT);
        model.hat.copyFrom(model.head);
        arm(model.rightArm, torso, -5, v, R_ARM_PITCH, v[FollowUpMotion.R_ARM_SPIN], w);
        arm(model.leftArm, torso, 5, v, L_ARM_PITCH, v[FollowUpMotion.L_ARM_SPIN], w);
        leg(model.rightLeg, -1.9F, v, R_LEG_PITCH, legs);
        leg(model.leftLeg, 1.9F, v, L_LEG_PITCH, legs);
        // Its limbs drawn bending instead (BentLimbs).
        model.rightLeg.visible = model.leftLeg.visible = model.rightArm.visible = model.leftArm.visible = false;
        if (model instanceof PlayerModel<?> player) {
            player.rightPants.visible = player.leftPants.visible = player.rightSleeve.visible = player.leftSleeve.visible = false;
        }
        // (Its knife cocked in its fist as its cuts have it, turned over about its own length, and turned about its forearm's:
        // BentLimbs.toForearm.)
        return new float[]{v[R_KNEE] * legs, v[L_KNEE] * legs, -v[R_ELBOW] * w, -v[L_ELBOW] * w, 1, v[FollowUpMotion.R_WRIST] * w,
                v[FollowUpMotion.R_FLIP] * w, v[FollowUpMotion.R_TWIST] * w};
    }

    /** An arm: from its shoulder, where its chest has it; turned as its chest is, and its own way in that (from how it was, {@code w} of the way). */
    private static void arm(ModelPart arm, Quaternionf torso, float side, float[] v, int at, float spin, float w) {
        Quaternionf was = new Quaternionf().rotationZYX(arm.zRot, arm.yRot, arm.xRot);
        Quaternionf now = new Quaternionf(torso).mul(new Quaternionf().rotationZYX(v[at + 2], v[at + 1], v[at])).rotateY(spin);
        Vector3f angles = angles(was.slerp(now, w));
        arm.xRot = angles.x;
        arm.yRot = angles.y;
        arm.zRot = angles.z;
        Vector3f shoulder = torso.transform(new Vector3f(side, -10, 0)).add(0, 12, 0);
        arm.setPos(Mth.lerp(w, arm.x, shoulder.x), Mth.lerp(w, arm.y, shoulder.y), Mth.lerp(w, arm.z, shoulder.z));
    }

    private static void leg(ModelPart leg, float side, float[] v, int at, float w) {
        leg.xRot = Mth.lerp(w, leg.xRot, v[at]);
        leg.yRot = Mth.lerp(w, leg.yRot, v[at + 1]);
        leg.zRot = Mth.lerp(w, leg.zRot, v[at + 2]);
        leg.setPos(Mth.lerp(w, leg.x, side), Mth.lerp(w, leg.y, 12), Mth.lerp(w, leg.z, 0));
    }

    /** The turns about x, y and z that a model's part takes (z, then y, then x) to be turned as {@code q}. */
    static Vector3f angles(Quaternionf q) {
        Matrix3f m = new Matrix3f().set(q);
        // (Row 2 of z·y·x: -sin y, cos y sin x, cos y cos x; its first column: cos z cos y, sin z cos y, -sin y.)
        float y = (float) Math.asin(Mth.clamp(-m.m02, -1, 1));
        return new Vector3f((float) Math.atan2(m.m12, m.m22), y, (float) Math.atan2(m.m01, m.m00));
    }

    // ---------------------------------------------------------------- its knife's trail

    /** For tests: whether a knife's trail was drawn in the last moments. */
    public static boolean trailForTests() {
        return trailAt > 0 && Util.getMillis() - trailAt < 300;
    }

    /**
     * Its knife's trail (client/KnifeTrail's layer: in its model's own space): where its blade has been over the last
     * ticks, as its motion had it (worked out anew each frame, from the motion itself: as smooth as can be, however few
     * frames a cut gets), white (the RED KNIFE's: red), brightest at its blade and along its tip, fading back; only what
     * of it went fast (a cut), nothing of a blade that is held or drawn back slowly.
     */
    static void trail(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, LivingEntity entity) {
        Act act = ACTS.get(entity.getId());
        if (act == null || act.act != FollowUpActPayload.ATTACK_AGAIN && act.act != FollowUpActPayload.FINAL_STRIKE) {
            return;
        }
        FollowUpMotion.Clip clip = act.clip();
        float t = act.time();
        if (clip == null || t >= act.ticks || clip.weight(t) < 0.98F) {
            return;
        }
        trail(pose, buffers, entity, t, clip::sample);
    }

    /** A motion: its pose at a time (ticks), into {@code v}. */
    interface PoseAt {
        void sample(float t, float[] v);
    }

    /** ...its knife's trail, {@code t} ticks into that motion (a HAPPY OMORI's cuts too: client/HappyClient). */
    static void trail(PoseStack pose, net.minecraft.client.renderer.MultiBufferSource buffers, LivingEntity entity, float t, PoseAt motion) {
        Vector3f[] from = new Vector3f[TRAIL_STEPS + 1], to = new Vector3f[TRAIL_STEPS + 1];
        float[] v = new float[CHANNELS];
        float turned = 0;
        for (int s = 0; s <= TRAIL_STEPS; s++) {
            motion.sample(Math.max(0, t - s * TRAIL_TICKS / TRAIL_STEPS), v);
            turned = s == 0 ? v[ROOT_YAW] : turned;
            Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
            Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
            Quaternionf arm = torso.mul(new Quaternionf().rotationZYX(v[R_ARM_PITCH + 2], v[R_ARM_PITCH + 1], v[R_ARM_PITCH])).rotateY(v[FollowUpMotion.R_ARM_SPIN]);
            from[s] = onForearm(BLADE_FROM, v[R_ELBOW], v[FollowUpMotion.R_WRIST], v[FollowUpMotion.R_TWIST], arm, shoulder);
            to[s] = onForearm(BLADE_TO, v[R_ELBOW], v[FollowUpMotion.R_WRIST], v[FollowUpMotion.R_TWIST], arm, shoulder);
            // (All of it turned about itself since then, a spin: where its blade was is that much round from where the
            // model is now. The model's own space is the other way up: the other way round.)
            if (v[ROOT_YAW] != turned) {
                from[s].rotateY(turned - v[ROOT_YAW]);
                to[s].rotateY(turned - v[ROOT_YAW]);
            }
        }
        net.minecraft.world.item.ItemStack held = KnifeDisplay.shown(entity, InteractionHand.MAIN_HAND, entity.getMainHandItem());
        com.omori.omorimod.item.KnifeKind knife = com.omori.omorimod.item.KnifeKind.of(held);
        int colour = knife == null ? 0xFFFFFF : knife.slashTint() & 0xFFFFFF;
        com.mojang.blaze3d.vertex.VertexConsumer out = null;
        org.joml.Matrix4f at = pose.last().pose();
        for (int s = 0; s < TRAIL_STEPS; s++) {
            // (How fast its tip went there: pixels a tick.)
            float went = to[s].distance(to[s + 1]) * 16 / (TRAIL_TICKS / TRAIL_STEPS);
            float fast = Mth.clamp((went - TRAIL_SLOW) / (TRAIL_FAST - TRAIL_SLOW), 0, 1);
            float near = fast * fade(s), far = fast * fade(s + 1);
            if (near <= 0.01F) {
                continue;
            }
            if (out == null) {
                out = buffers.getBuffer(net.minecraft.client.renderer.RenderType.debugQuads());
                trailAt = Util.getMillis();
            }
            trailPoint(out, at, from[s], colour, near * 0.3F);
            trailPoint(out, at, to[s], colour, near);
            trailPoint(out, at, to[s + 1], colour, far);
            trailPoint(out, at, from[s + 1], colour, far * 0.3F);
        }
    }

    private static float fade(int step) {
        float left = 1 - (float) step / TRAIL_STEPS;
        return 0.95F * left * Mth.sqrt(left);
    }

    /**
     * A point of its knife (pixels, its arm's own space: from by its fist to its tip) where it is, its knife cocked so at
     * its wrist (about where its fist holds it), turned so about its forearm's own length (FollowUpMotion.inFist) and its
     * forearm bent so at its elbow (4 pixels down its arm): in its model's own space (blocks).
     */
    private static Vector3f onForearm(Vector3f point, float elbow, float wrist, float twist, Quaternionf arm, Vector3f shoulder) {
        Vector3f held = FollowUpMotion.inFist(point.x, point.y, point.z, wrist, twist);
        float dy = held.y - 4, cos = Mth.cos(-elbow), sin = Mth.sin(-elbow);
        return arm.transform(new Vector3f(held.x, 4 + dy * cos - held.z * sin, dy * sin + held.z * cos)).add(shoulder).div(16);
    }

    private static void trailPoint(com.mojang.blaze3d.vertex.VertexConsumer out, org.joml.Matrix4f at, Vector3f p, int colour, float alpha) {
        out.addVertex(at, p.x, p.y, p.z).setColor(colour >> 16 & 255, colour >> 8 & 255, colour & 255, (int) (255 * Mth.clamp(alpha, 0, 1)));
    }

    /** The whole of it where its motion has it: moved (in its own way: to its left, up, forward), let down for its legs, turned, tipped over its feet. */
    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onRenderLivingPre(RenderLivingEvent.Pre<?, ?> event) {
        LivingEntity entity = event.getEntity();
        Act act = ACTS.get(entity.getId());
        if (act == null || event.isCanceled()) {
            return;
        }
        float[] v = new float[CHANNELS];
        float w = act.sample(v);
        if (w <= 0) {
            return;
        }
        float stands = standing(act, entity, event.getPartialTick()) * w;
        float yaw = Mth.rotLerp(event.getPartialTick(), entity.yBodyRotO, entity.yBodyRot);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        pose.translate(v[ROOT_X] * stands, v[ROOT_Y] * w - FollowUpMotion.drop(v) * stands, v[ROOT_Z] * stands);
        pose.mulPose(Axis.YP.rotation(v[ROOT_YAW] * w));
        pose.mulPose(Axis.XP.rotation(v[ROOT_PITCH] * w));
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        MOVED.add(entity.getId());
    }

    /** client/DrawnOver: where the head of that one is as its motion has it (FollowUpMotion#head), or null: in none of it. */
    @Nullable
    static Vector3f head(LivingEntity entity, float partial) {
        Act act = ACTS.isEmpty() ? null : ACTS.get(entity.getId());
        float[] v = new float[CHANNELS];
        float w = act == null ? 0 : act.sample(v);
        return w <= 0 ? null : FollowUpMotion.head(v, w, standing(act, entity, partial) * w);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderLivingPost(RenderLivingEvent.Post<?, ?> event) {
        if (MOVED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** Its own eyes go down and up with its body (shoved over: down on the floor with it). */
    @SubscribeEvent
    public static void onRenderFrame(RenderFrameEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        Act mine = mc.player == null ? null : ACTS.get(mc.player.getId());
        if (mine == null || mc.getCameraEntity() != mc.player) {
            return;
        }
        float[] v = new float[CHANNELS];
        float w = mine.sample(v);
        if (stuck(mine.act) && mine.time() < TURNED) {
            turn(mc.player, mc.level.getEntity(mine.other), mine, w <= 0 ? mc.player.getEyeHeight() : FollowUpMotion.eyes(v), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        }
        if (w <= 0) {
            return;
        }
        float stands = standing(mine, mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        float follows = lies(mine.act) ? 1 : EYES_FOLLOW * stands;
        float eye = mc.player.getEyeHeight() * Mth.lerp(w * follows, 1, Mth.clamp(FollowUpMotion.eyes(v) / 1.75F, 0.22F, 1.1F));
        CameraAccessor eyes = (CameraAccessor) mc.gameRenderer.getMainCamera();
        eyes.omori$setEyeHeight(eye);
        eyes.omori$setEyeHeightOld(eye);
    }

    /** Its view turned quickly to whoever has just caught it (the user's: "se enfocara la camara del jugador a el"), its eyes that high; then its own again. */
    private static void turn(LocalPlayer me, @Nullable Entity by, Act mine, float eyes, float partial) {
        if (by == null) {
            return;
        }
        Vec3 to = by.getPosition(partial).add(0, mine.act == FollowUpActPayload.PINNED ? 0.6 : 0.45, 0).subtract(me.getPosition(partial).add(0, eyes, 0));
        float ease = FollowUpMotion.ease(mine.time() / TURNS);
        float yaw = yaw0 + Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yaw0) * ease;
        float pitch = Mth.lerp(ease, pitch0, (float) -Math.toDegrees(Math.atan2(to.y, Math.hypot(to.x, to.z))));
        me.setYRot(yaw);
        me.yRotO = yaw;
        me.setXRot(pitch);
        me.xRotO = pitch;
        me.setYHeadRot(yaw);
        me.yHeadRotO = yaw;
    }

    // ---------------------------------------------------------------- the one it has ready

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, FollowUpClient::renderReady);
    }

    /** Under its ENERGY bar: the bubble of the follow-up it has ready, beating a little; TRIP's with how long it still waits. */
    private static void renderReady(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        FollowUp ready = FollowUpStatePayload.armed();
        if (ready == null || mc.player == null || mc.options.hideGui || mc.screen instanceof SkillWheelScreen) {
            return;
        }
        float beat = 1 + 0.06F * Mth.sin(Util.getMillis() / 140F);
        int w = Math.round(READY_W * beat), h = Math.round(READY_H * beat);
        int x = (graphics.guiWidth() - w) / 2, y = Math.round(EnergyBar.bottom(graphics.guiWidth())) + 2 + (READY_H - h) / 2;
        int tint = SkillWheelScreen.tint(ready, EmotionUtil.get(mc.player));
        RenderSystem.enableBlend();
        // (Half see-through with its bar, where that lies over the three's bars.)
        float alpha = EnergyBar.alpha();
        graphics.setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, alpha);
        graphics.blit(SkillWheelScreen.bubble(ready, EmotionUtil.get(mc.player)), x, y, w, h, 0, 0, SkillWheelScreen.BUBBLE_PX_W, SkillWheelScreen.BUBBLE_PX_H,
                SkillWheelScreen.BUBBLE_PX_W, SkillWheelScreen.BUBBLE_PX_H);
        graphics.setColor(1, 1, 1, alpha);
        long left = FollowUpStatePayload.armedLeftMs();
        if (left >= 0) {
            Component text = SkillWheelScreen.text(Component.literal(String.format(Locale.ROOT, "%.1f", left / 1000.0)));
            SkillWheelScreen.centered(graphics, text, graphics.guiWidth() / 2, y + h + 1, 0xFFFFFFFF);
        }
        graphics.setColor(1, 1, 1, 1);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTS.clear();
        MOVED.clear();
        letGo();
        StrikeBar.end();
        seen = 0;
    }
}
