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
 * client/SideShot, shaken a little by each cut), back in its head when it is over; a player it is done to shrinks back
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
     * THE ABYSS's red sphere's pieces drawn into this client's player (its scene's own, client/WhiteSpaceSceneScreen: no
     * act of the server's): what it is among the acts; when the sphere bursts, when the first and the last of its pieces
     * reach it, and how long all of it lasts (ticks, client/OrbBurst's moments).
     */
    public static final int ABSORB = 6;
    private static final float ABSORB_BURST = OrbBurst.CHARGE_MS / 50F, ABSORB_FIRST = (OrbBurst.CHARGE_MS + OrbBurst.HANG_MS + OrbBurst.TAKES_MIN) / 50F,
            ABSORB_LAST = OrbBurst.TOTAL_MS / 50F;
    public static final int ABSORB_TICKS = (int) Math.ceil(ABSORB_LAST) + 20;
    /** Each act's motion (FollowUpActPayload's order: ATTACK AGAIN, TRIP, FINAL STRIKE, shoved over, held; none for its NONE; then {@link #ABSORB}). */
    private static final FollowUpMotion.Clip[] CLIPS = {
            FollowUpMotion.attackAgain(FollowUps.AGAIN_CUTS[0], FollowUps.AGAIN_CUTS[1], FollowUps.AGAIN_TICKS),
            FollowUpMotion.trip(FollowUps.TRIP_SHOVE, FollowUps.TRIP_TICKS),
            FollowUpMotion.finalStrike(FINAL_STRIKE_CUTS, SkillEffects.finalStrikeLastCut() + FollowUps.FINAL_STRIKE_AFTER),
            FollowUpMotion.down(FollowUps.DOWN_TICKS, FollowUps.DOWN_LANDS),
            FollowUpMotion.held(SkillEffects.finalStrikeLastCut() + FollowUps.HELD_AFTER),
            null,
            FollowUpMotion.absorb(ABSORB_BURST, ABSORB_FIRST, ABSORB_LAST, ABSORB_TICKS)};
    /** How much of what its body does its own eyes go down and up with (shoved over: all of it). */
    private static final float EYES_FOLLOW = 0.6F;
    /**
     * Its body turned to face whom it is done with: at most this much a tick (degrees); its head, however its player turns
     * it, no further round from its body than this (radians).
     */
    private static final float FACE_TURN = 45, HEAD_FREE = 1.1F;

    /**
     * Someone in a follow-up: what (FollowUpActPayload's), with whom (an entity's id; -1: nobody), since when, for how long
     * (ticks); whether its time is a scene's (Freeze's clock, at the scene's pace) and not the world's (Util.getMillis).
     */
    private record Act(int act, int other, long start, int ticks, boolean scene, float faces) {

        float time() {
            return scene ? (Freeze.now() - start) * WhiteSpaceSceneScreen.speed / 50F : (Util.getMillis() - start) / 50F;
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
                FollowUpMotion.tremble(v, t, ABSORB_FIRST, ABSORB_LAST);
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
            if (ACTS.remove(payload.who()) != null && mine) {
                letGo();
            }
            return;
        }
        ACTS.put(payload.who(), new Act(payload.act(), payload.target(), Util.getMillis(), payload.ticks(), false, facing(payload.who(), payload.target())));
        if (!mine) {
            return;
        }
        seen = 0;
        felt = 0;
        if (payload.act() == FollowUpActPayload.DOWN) {
            // (Shoved over by a TRIP: its blow, on its own screen too.)
            blow();
        } else if (payload.act() == FollowUpActPayload.HELD) {
            me.setDeltaMovement(0, Math.min(0, me.getDeltaMovement().y), 0);
        } else if (payload.act() == FollowUpActPayload.FINAL_STRIKE) {
            Entity target = me.level().getEntity(payload.target());
            if (target != null && mc.screen == null) {
                // (Where it will be: it steps in on its target as it begins, FollowUps.stepIn.)
                Vec3 to = target.position().subtract(me.position()).multiply(1, 0, 1);
                double far = to.length() - (me.getBbWidth() + target.getBbWidth()) / 2 - FollowUps.FINAL_STRIKE_NEAR;
                Vec3 stands = far > 0.15 && me.onGround() ? me.position().add(to.normalize().scale(far)) : me.position();
                // Seen from one side, the two of them: far enough for both, as near as the place lets it.
                Vec3 chest = stands.add(0, me.getBbHeight() * 0.65, 0), middle = target.getBoundingBox().getCenter();
                double both = chest.distanceTo(middle) + target.getBbWidth() + target.getBbHeight();
                Vec3 shot = SideShot.of(me, chest, middle, me.getEyeY() + 0.5, 0.25, Math.max(5, both * 1.4), Math.max(4, both * 1.1), 3.2, 2.5);
                cameraLooks = chest.lerp(middle, 0.5);
                cameraRound = false;
                ForestStoryClient.focus(middle, 6);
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
        return mine != null && !mine.over();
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
            float faces = entry.getValue().faces;
            if (!Float.isNaN(faces) && mc.level.getEntity(entry.getKey()) instanceof LivingEntity living) {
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
                // (Once it has stepped in on its target, the server's doing: nothing moves it.)
                if (t > FollowUps.FINAL_STRIKE_STEPS_IN) {
                    me.setDeltaMovement(0, Math.min(0, me.getDeltaMovement().y), 0);
                }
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
        if (event.getEntity() == Minecraft.getInstance().player && locked()) {
            event.getInput().forwardImpulse = 0;
            event.getInput().leftImpulse = 0;
            event.getInput().up = event.getInput().down = event.getInput().left = event.getInput().right = false;
            event.getInput().jumping = false;
            event.getInput().shiftKeyDown = false;
        }
    }

    /** Held still: nothing hit, used or picked either. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteraction(InputEvent.InteractionKeyMappingTriggered event) {
        if (locked()) {
            event.setSwingHand(false);
            event.setCanceled(true);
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
        if (act == null || act.act != FollowUpActPayload.DOWN) {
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
        float legs = w * standing(act, entity, ageInTicks - entity.tickCount);
        // Its chest about its hips (12 pixels under its neck): its neck, its head and its shoulders go with it.
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL] * w, v[TORSO_YAW] * w, v[TORSO_PITCH] * w);
        Vector3f neck = torso.transform(new Vector3f(0, -12, 0)).add(0, 12, 0);
        model.body.setPos(neck.x, neck.y, neck.z);
        model.body.xRot = v[TORSO_PITCH] * w;
        model.body.yRot = v[TORSO_YAW] * w;
        model.body.zRot = v[TORSO_ROLL] * w;
        model.head.setPos(neck.x, neck.y, neck.z);
        model.head.xRot += v[HEAD_PITCH] * w;
        // (Its body held facing whom it is done with: its head no further round from it than a head goes.)
        model.head.yRot = Mth.clamp(model.head.yRot, -HEAD_FREE, HEAD_FREE) + v[HEAD_YAW] * w;
        model.head.zRot = v[HEAD_ROLL] * w;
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
        // (Its knife cocked in its fist as its cuts have it: BentLimbs.toForearm.)
        return new float[]{v[R_KNEE] * legs, v[L_KNEE] * legs, -v[R_ELBOW] * w, -v[L_ELBOW] * w, 1, v[FollowUpMotion.R_WRIST] * w};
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
    private static Vector3f angles(Quaternionf q) {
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
        Vector3f[] from = new Vector3f[TRAIL_STEPS + 1], to = new Vector3f[TRAIL_STEPS + 1];
        float[] v = new float[CHANNELS];
        for (int s = 0; s <= TRAIL_STEPS; s++) {
            clip.sample(Math.max(0, t - s * TRAIL_TICKS / TRAIL_STEPS), v);
            Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
            Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
            Quaternionf arm = torso.mul(new Quaternionf().rotationZYX(v[R_ARM_PITCH + 2], v[R_ARM_PITCH + 1], v[R_ARM_PITCH])).rotateY(v[FollowUpMotion.R_ARM_SPIN]);
            from[s] = onForearm(BLADE_FROM, v[R_ELBOW], v[FollowUpMotion.R_WRIST], arm, shoulder);
            to[s] = onForearm(BLADE_TO, v[R_ELBOW], v[FollowUpMotion.R_WRIST], arm, shoulder);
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
     * its wrist (about where its fist holds it) and its forearm bent so at its elbow (4 pixels down its arm): in its
     * model's own space (blocks).
     */
    private static Vector3f onForearm(Vector3f point, float elbow, float wrist, Quaternionf arm, Vector3f shoulder) {
        float gy = point.y - FollowUpMotion.GRIP_Y, gz = point.z - FollowUpMotion.GRIP_Z, wc = Mth.cos(wrist), ws = Mth.sin(wrist);
        float y = FollowUpMotion.GRIP_Y + gy * wc - gz * ws, z = FollowUpMotion.GRIP_Z + gy * ws + gz * wc;
        float dy = y - 4, cos = Mth.cos(-elbow), sin = Mth.sin(-elbow);
        return arm.transform(new Vector3f(point.x, 4 + dy * cos - z * sin, dy * sin + z * cos)).add(shoulder).div(16);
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
        if (w <= 0) {
            return;
        }
        float stands = standing(mine, mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(false));
        float follows = mine.act == FollowUpActPayload.DOWN ? 1 : EYES_FOLLOW * stands;
        float eye = mc.player.getEyeHeight() * Mth.lerp(w * follows, 1, Mth.clamp(FollowUpMotion.eyes(v) / 1.75F, 0.22F, 1.1F));
        CameraAccessor eyes = (CameraAccessor) mc.gameRenderer.getMainCamera();
        eyes.omori$setEyeHeight(eye);
        eyes.omori$setEyeHeightOld(eye);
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
        int tint = SkillWheelScreen.tint(EmotionUtil.get(mc.player));
        RenderSystem.enableBlend();
        graphics.setColor((tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
        graphics.blit(SkillWheelScreen.bubble(ready), x, y, w, h, 0, 0, SkillWheelScreen.BUBBLE_PX_W, SkillWheelScreen.BUBBLE_PX_H,
                SkillWheelScreen.BUBBLE_PX_W, SkillWheelScreen.BUBBLE_PX_H);
        graphics.setColor(1, 1, 1, 1);
        long left = FollowUpStatePayload.armedLeftMs();
        if (left >= 0) {
            Component text = SkillWheelScreen.text(Component.literal(String.format(Locale.ROOT, "%.1f", left / 1000.0)));
            SkillWheelScreen.centered(graphics, text, graphics.guiWidth() / 2, y + h + 1, 0xFFFFFFFF);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ACTS.clear();
        MOVED.clear();
        letGo();
        seen = 0;
    }
}
