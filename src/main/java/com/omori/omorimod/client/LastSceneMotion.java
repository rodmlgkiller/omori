package com.omori.omorimod.client;

import com.omori.omorimod.stranger.LastScene;
import com.omori.omorimod.stranger.StrangerLastStand;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.GROUND;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * The bodies of what follows the light of STRANGER's last stand (the user, 2026-12-31; its ticks: stranger/LastScene), in
 * FollowUpMotion's ways, each by the scene's own clock so that all who see it see the same:
 * <ul>
 * <li>one it holds ({@link #held}): on their knees under the light, flinching at each thing done to them; onto all fours as
 * they begin to flicker ("haz que se caiga a 4 patas de rodillas el personaje lo que dure el resto de animacion"); the
 * RED HAND's touch on their back; flat on the floor, an arm out towards STRANGER, their head up to it still ("tirado en el
 * suelo con la cabeza inclinada aun mirando a stranger"); and up again at the end;</li>
 * <li>OMORI's shell ({@link #shell}): through its door and onto its hand on the door's edge ("saldra de esa puerta
 * apoyandose en ella"), pace by pace to STRANGER's side, a hand to its belly, shaking as each foot takes its weight
 * ("temblando en cada paso"); stood there; its knife up, slowly ("empezara a mover la mano con el cuchillo lentamente");
 * four stabs down in the black; and its strides back to whom it was.</li>
 * </ul>
 * Nothing of Minecraft's is in here (tools/FollowUpPreview's own drawing shows these too).
 */
public final class LastSceneMotion {

    private static final float QUARTER = (float) Math.PI / 2;
    /** Lying face down: its hips this much off the floor (its belly on it, not in it). */
    private static final float FLAT = 0.14F;

    private LastSceneMotion() {
    }

    private static float ease(float x) {
        return FollowUpMotion.ease(x);
    }

    private static float sin(float x) {
        return (float) Math.sin(x);
    }

    private static void mix(float[] v, float[] to, float k) {
        for (int c = 0; c < CHANNELS; c++) {
            v[c] += (to[c] - v[c]) * k;
        }
    }

    /** Shaking all over: its chest, its head, both its arms. */
    private static void shiver(float t, float much, float[] v) {
        StrangerMotion.tremble(t * 1.2F, much, v, L_ARM_PITCH);
        StrangerMotion.tremble(t * 1.2F + 2, much * 0.7F, v, R_ARM_PITCH);
        v[TORSO_ROLL] += 0.012F * much * sin(t * 3.6F + 0.5F);
        v[HEAD_ROLL] += 0.02F * much * sin(t * 2.9F + 1.3F);
    }

    // ---------------------------------------------------------------- one it holds

    /**
     * A pose on its hands and knees said the other way: all of it tipped forward flat, as it lies face down, and what
     * stands on that turned back up by as much, its hips where they were. The same to the eye; and what lying face down
     * can go to and from smoothly (FollowUpMotion.asLying's, the other way over).
     */
    private static FollowUpMotion.Pose asProne(FollowUpMotion.Pose standing) {
        FollowUpMotion.Pose p = standing.copy();
        p.v[ROOT_PITCH] = standing.v[ROOT_PITCH] + QUARTER;
        for (int c : new int[]{TORSO_PITCH, HEAD_PITCH, R_LEG_PITCH, L_LEG_PITCH}) {
            p.v[c] -= QUARTER;
        }
        p.v[ROOT_Y] = standing.v[ROOT_Y] + 0.75F - FollowUpMotion.drop(standing.v);
        p.v[ROOT_Z] = standing.v[ROOT_Z] - 0.75F;
        p.v[GROUND] = 0;
        return p;
    }

    /** On their hands and knees: their arms straight under them, their head hung (their own eyes' way added to it). */
    private static final FollowUpMotion.Pose FOURS = pose().torso(1.2F, 0, 0.02F).head(0.8F, 0, 0.06F)
            .lArm(-1.2F, 0.08F, -0.12F, 0.2F).rArm(-1.24F, -0.06F, 0.12F, 0.22F)
            .lLeg(-0.08F, 0.03F, -0.09F, 1.62F).rLeg(-0.02F, -0.03F, 0.09F, 1.6F);

    /** Off their knees forward onto their hands, caught on them. */
    private static final FollowUpMotion.Clip TO_FOURS = new FollowUpMotion.Maker().rest(0, StrangerMotion.FELLED_DOWN)
            .pass(4, pose().torso(0.5F, 0, 0.03F).head(0.45F, 0, 0.1F).lArm(-0.75F, 0.05F, -0.2F, 0.35F).rArm(-0.8F, -0.05F, 0.2F, 0.35F)
                    .lLeg(-0.1F, 0.03F, -0.09F, 1.72F).rLeg(-0.06F, -0.03F, 0.09F, 1.72F))
            .pass(8, pose().torso(1.36F, 0, 0.02F).head(1.05F, 0, 0.1F).lArm(-1.25F, 0.08F, -0.14F, 0.62F).rArm(-1.3F, -0.08F, 0.14F, 0.68F)
                    .lLeg(-0.08F, 0.03F, -0.09F, 1.62F).rLeg(-0.02F, -0.03F, 0.09F, 1.6F))
            .rest(13, FOURS).clip(13, 0, 0, false, false);

    /** Face down, their hips that far off the floor: what lies or kneels there is said from this (all of it tipped forward flat). */
    private static FollowUpMotion.Pose prone(float up) {
        return pose().ground(0).turned(0, QUARTER).root(0, up, -0.75F);
    }

    /** On their hands and knees, said that way: where they fall flat from, and get up to. */
    private static final FollowUpMotion.Pose FOURS_PRONE = asProne(FOURS);
    /** Their hips' height there. */
    private static final float KNELT_UP = FOURS_PRONE.v[ROOT_Y];

    /**
     * Flat, face down: an arm out along the floor before them, the other by their side, their knife flat beside them, their
     * head up off the floor and over to a side.
     */
    private static final FollowUpMotion.Pose PRONE = prone(FLAT).torso(-0.1F, 0, 0.05F).head(-0.62F, 0.1F, 0.3F)
            .lArm(-2.98F, 0.1F, -0.32F, 0.1F).rArm(0.05F, 0, 0.5F, 0.12F).wrist(1.57F)
            .lLeg(0.02F, -0.05F, -0.1F, 0.08F).rLeg(-0.03F, 0.12F, 0.16F, 0.16F);

    /**
     * Their arms gone from under them: their elbows out and their chest down onto the floor, their hips still up on
     * their knees; then their hips down and their legs out behind them, an arm left out before them.
     */
    private static final FollowUpMotion.Clip SINK = new FollowUpMotion.Maker().rest(0, FOURS_PRONE)
            .pass(5, prone(KNELT_UP - 0.02F).torso(0.3F, 0, 0.04F).head(-0.5F, 0, 0.08F)
                    .lArm(-1.9F, 0.3F, -0.7F, 1.7F).rArm(-1.7F, -0.3F, 0.7F, 1.8F).wrist(0.4F)
                    .lLeg(-1.62F, 0.03F, -0.09F, 1.64F).rLeg(-1.58F, -0.03F, 0.09F, 1.62F))
            .pass(10, prone(0.24F).torso(0.1F, 0, 0.05F).head(-0.3F, 0.04F, 0.16F)
                    .lArm(-2.5F, 0.2F, -0.5F, 0.9F).rArm(-0.9F, -0.1F, 0.6F, 1.2F).wrist(1.0F)
                    .lLeg(-0.8F, -0.02F, -0.1F, 1.0F).rLeg(-0.7F, 0.06F, 0.12F, 0.9F))
            .rest(LastScene.LAIN - LastScene.SINKS, PRONE).clip(LastScene.LAIN - LastScene.SINKS, 0, 0, false, false);

    /** Getting up, flat at first: their hands under their shoulders, pushed up off the floor onto their hands and knees. */
    private static final int UP_FLAT_TICKS = LastScene.UP_FOURS;
    private static final FollowUpMotion.Clip UP_FLAT = new FollowUpMotion.Maker().rest(0, PRONE)
            .pass(5, prone(FLAT + 0.02F).torso(-0.22F, 0, 0.03F).head(-0.66F, 0, 0.14F)
                    .lArm(-1.7F, 0.2F, -0.55F, 1.5F).rArm(-1.6F, -0.2F, 0.55F, 1.5F).wrist(0.9F)
                    .lLeg(-0.1F, -0.03F, -0.1F, 0.2F).rLeg(-0.12F, 0.05F, 0.12F, 0.22F))
            .pass(10, prone(0.26F).torso(-0.42F, 0, 0.02F).head(-0.7F, 0, 0.08F)
                    .lArm(-1.36F, 0.1F, -0.2F, 0.6F).rArm(-1.38F, -0.08F, 0.2F, 0.62F).wrist(0.3F)
                    .lLeg(-1.0F, 0.02F, -0.09F, 1.2F).rLeg(-0.95F, -0.02F, 0.09F, 1.15F))
            .rest(UP_FLAT_TICKS, FOURS_PRONE).clip(UP_FLAT_TICKS, 0, 0, false, false);
    /** ...and from there back onto their knees, their hands hung: where they stay, their eyes on the door STRANGER went out by. */
    private static final FollowUpMotion.Pose KNEES = pose().torso(0.2F, 0, 0).head(0.14F, 0, 0).lArm(0.02F, 0, -0.2F, 0.2F).rArm(0.02F, 0, 0.2F, 0.2F)
            .lLeg(0.0F, 0.02F, -0.07F, 1.58F).rLeg(0.03F, -0.02F, 0.07F, 1.55F);
    private static final FollowUpMotion.Clip UP_KNEES = new FollowUpMotion.Maker().rest(0, FOURS).pass(5, StrangerMotion.PUSHED_UP)
            .rest(LastScene.UP_KNEES - LastScene.UP_FOURS, KNEES).clip(LastScene.UP_KNEES - LastScene.UP_FOURS, 0, 0, false, false);
    /** ...a foot under them, up. */
    private static final FollowUpMotion.Clip UP_FEET = new FollowUpMotion.Maker().rest(0, KNEES)
            .pass(7, pose().torso(0.46F, 0, 0.02F).head(0.26F, 0, 0.12F).lArm(-0.5F, 0, -0.2F, 0.4F).rArm(-0.85F, -0.1F, 0.15F, 0.6F)
                    .lLeg(-1.45F, 0.03F, -0.06F, 1.5F).rLeg(0.35F, -0.03F, 0.06F, 1.75F))
            .pass(14, pose().torso(0.3F, 0, 0.04F).head(0.2F, 0, 0.1F).lArm(-0.25F, 0, -0.1F, 0.18F).rArm(-0.32F, 0, 0.1F, 0.25F)
                    .lLeg(-0.62F, 0.02F, -0.05F, 0.8F).rLeg(0.24F, 0, 0.04F, 0.55F))
            .rest(LastScene.UP_FEET, pose()).clip(LastScene.UP_FEET, 0, 0, false, false);

    /** How hard the last thing done to them still has them (0 to 1): at once, and gone in a few ticks. */
    private static float flinch(float t) {
        float most = 0;
        for (int at : LastScene.HURTS) {
            float since = t - at;
            if (since >= 0 && since < 10) {
                most = Math.max(most, (float) Math.exp(-since / 2.6F) * Math.min(1, 0.3F + since / 0.9F));
            }
        }
        return most;
    }

    /**
     * One the cutscene holds, at its tick {@code t} (one that ends with {@code steps} steps): into {@code v}; how much of it
     * shows (none before they fall on their knees; all of it from then, and none again as it is over).
     */
    public static float held(float t, int steps, float[] v) {
        float since = t - StrangerLastStand.KNEEL;
        if (since < 0) {
            System.arraycopy(pose().v, 0, v, 0, CHANNELS);
            return 0;
        }
        int rises = LastScene.rises(steps);
        if (t >= rises) {
            float up = t - rises, stands = up - LastScene.UP_KNEES - LastScene.WATCHES;
            if (up < UP_FLAT_TICKS) {
                UP_FLAT.sample(up, v);
            } else if (stands < 0) {
                // (On their knees, watching: breathing hard still, not up yet.)
                UP_KNEES.sample(Math.min(up - UP_FLAT_TICKS, UP_KNEES.length), v);
                float in = ease((up - LastScene.UP_KNEES) / 8F) * (1 - ease((stands + 8) / 8F)), breath = sin(t * 0.3F);
                v[TORSO_PITCH] += 0.05F * in * breath;
                v[HEAD_PITCH] += 0.03F * in * sin(t * 0.3F - 0.8F);
                v[L_ELBOW] += 0.05F * in * (0.5F + 0.5F * breath);
                v[R_ELBOW] += 0.05F * in * (0.5F + 0.5F * breath);
            } else {
                UP_FEET.sample(Math.min(stands, UP_FEET.length), v);
            }
            shiver(t, 0.7F * (1 - 0.6F * ease((up - 20) / 30F)) * (1 - ease(stands / 10F)), v);
            return 1 - ease((t - (rises + LastScene.RISING)) / (LastScene.ends(steps) - rises - LastScene.RISING));
        }
        float hit = flinch(t);
        if (t < LastScene.FOURS) {
            // On their knees under the light: shaking the more, doubled over by each thing done to them.
            StrangerMotion.FELLED.sample(Math.min(since, StrangerMotion.FELLED.length), v);
            shiver(t, 0.5F + 1.3F * ease((t - StrangerLastStand.AFRAID) / 12F), v);
            v[TORSO_PITCH] += 0.24F * hit;
            v[HEAD_PITCH] += 0.3F * hit;
            v[L_ELBOW] += 0.5F * hit;
            v[R_ELBOW] += 0.5F * hit;
            v[L_ARM_PITCH] -= 0.3F * hit;
            v[R_ARM_PITCH] -= 0.3F * hit;
            return ease(since / 2F);
        }
        if (t < LastScene.SINKS) {
            // On their hands and knees: heaving, their arms hardly holding, buckling at each thing done to them.
            float on = t - LastScene.FOURS;
            TO_FOURS.sample(Math.min(on, TO_FOURS.length), v);
            float in = ease((on - 8) / 6F), breath = sin(t * 0.42F), lag = sin(t * 0.42F - 0.7F);
            v[TORSO_PITCH] += 0.05F * in * breath;
            v[HEAD_PITCH] += 0.06F * in * lag;
            v[L_ELBOW] += in * (0.1F * (0.5F + 0.5F * breath) + 0.42F * hit);
            v[R_ELBOW] += in * (0.1F * (0.5F + 0.5F * lag) + 0.46F * hit);
            v[TORSO_PITCH] += 0.1F * hit * in;
            v[HEAD_PITCH] += 0.2F * hit * in;
            shiver(t, 1.9F * in, v);
            // (The RED HAND on their back: thrown stiff, their head back.)
            float touched = t - LastScene.TOUCH;
            if (touched >= 0) {
                float jolt = (float) Math.exp(-touched / 2.2F);
                v[TORSO_PITCH] -= 0.2F * jolt;
                v[HEAD_PITCH] -= 0.75F * jolt;
                v[L_ELBOW] -= 0.2F * jolt;
                v[R_ELBOW] -= 0.2F * jolt;
            }
            return 1;
        }
        // Flat: sunk onto the floor, and lying there, hardly breathing, an arm out towards it.
        SINK.sample(Math.min(t - LastScene.SINKS, SINK.length), v);
        float lain = ease((t - LastScene.LAIN) / 8F), breath = sin(t * 0.16F);
        v[TORSO_PITCH] -= 0.02F * lain * (0.5F + 0.5F * breath);
        v[HEAD_PITCH] += 0.025F * lain * sin(t * 0.16F - 0.9F);
        v[L_ARM_PITCH] += 0.012F * lain * sin(t * 2.6F) * (0.5F + 0.5F * sin(t * 0.11F));
        v[L_ELBOW] += 0.02F * lain * (0.5F + 0.5F * sin(t * 0.23F + 1));
        return 1;
    }

    // ---------------------------------------------------------------- STRANGER hauled to the middle of the stage

    /** {@link #asProne}, of channels: into {@code out}. */
    private static void asProne(float[] standing, float[] out) {
        System.arraycopy(standing, 0, out, 0, CHANNELS);
        out[ROOT_PITCH] = standing[ROOT_PITCH] + QUARTER;
        for (int c : new int[]{TORSO_PITCH, HEAD_PITCH, R_LEG_PITCH, L_LEG_PITCH}) {
            out[c] -= QUARTER;
        }
        out[ROOT_Y] = standing[ROOT_Y] + 0.75F - FollowUpMotion.drop(standing);
        out[ROOT_Z] = standing[ROOT_Z] - 0.75F;
        out[GROUND] = 0;
    }

    /**
     * Pulled along the boards on its belly by its hips, its head to where it came from: its chest a little off them, its
     * head up, both its arms out past it along them, its hands dragging, its legs before it.
     */
    private static final FollowUpMotion.Pose DRAGGED = prone(FLAT + 0.03F).torso(-0.14F, 0, 0.03F).head(-0.68F, 0.06F, 0.1F)
            .lArm(-2.86F, 0.14F, -0.3F, 0.18F).rArm(-2.72F, -0.12F, 0.34F, 0.3F)
            .lLeg(0.08F, -0.05F, -0.14F, 0.26F).rLeg(0.0F, 0.08F, 0.17F, 0.1F);
    /** Come there and let go of: flat, its face down on the boards, its arms where they were dragged. */
    private static final FollowUpMotion.Pose LET_GO = prone(FLAT).torso(-0.04F, 0, 0.04F).head(-0.2F, 0.1F, 0.22F)
            .lArm(-2.9F, 0.16F, -0.34F, 0.12F).rArm(-2.6F, -0.16F, 0.4F, 0.36F)
            .lLeg(0.03F, -0.05F, -0.12F, 0.1F).rLeg(-0.02F, 0.1F, 0.16F, 0.14F);
    /** ...and from there: its hands drawn in under its shoulders, pushed up off the boards, onto its hands and knees. */
    private static final FollowUpMotion.Clip HAULED_UP = new FollowUpMotion.Maker().rest(0, LET_GO).rest(2, LET_GO)
            .pass(6, prone(FLAT + 0.02F).torso(-0.2F, 0, 0.03F).head(-0.5F, 0, 0.14F)
                    .lArm(-1.7F, 0.2F, -0.55F, 1.5F).rArm(-1.6F, -0.2F, 0.55F, 1.5F)
                    .lLeg(-0.1F, -0.03F, -0.1F, 0.2F).rLeg(-0.12F, 0.05F, 0.12F, 0.22F))
            .pass(10, prone(0.26F).torso(-0.42F, 0, 0.02F).head(-0.46F, 0, 0.1F)
                    .lArm(-1.36F, 0.1F, -0.2F, 0.6F).rArm(-1.38F, -0.08F, 0.2F, 0.62F)
                    .lLeg(-1.0F, 0.02F, -0.09F, 1.2F).rLeg(-0.95F, -0.02F, 0.09F, 1.15F))
            .rest(StrangerLastStand.HAUL_RISES, asProne(StrangerMotion.ALL_FOURS)).clip(StrangerLastStand.HAUL_RISES, 0, 0, false, false);

    /**
     * {@link #DRAGGED}, fighting it ({@code much}: 0 to 1): clawing at the boards, a hand drawn in with its elbow bent
     * and torn straight again, then the other; its head shaking; its legs kicking; knocked about by the boards.
     */
    private static void dragged(float t, float much, float[] v) {
        System.arraycopy(DRAGGED.v, 0, v, 0, CHANNELS);
        float left = 0.5F + 0.5F * sin(t * 0.9F), right = 0.5F + 0.5F * sin(t * 0.9F + 2.6F);
        left *= left;
        right *= right;
        v[L_ARM_PITCH] += 0.5F * much * left;
        v[L_ELBOW] += 0.95F * much * left;
        v[R_ARM_PITCH] += 0.46F * much * right;
        v[R_ELBOW] += 0.9F * much * right;
        v[HEAD_PITCH] += 0.1F * much * sin(t * 1.7F);
        v[FollowUpMotion.HEAD_YAW] += 0.2F * much * sin(t * 1.3F + 0.4F);
        v[HEAD_ROLL] += 0.1F * much * sin(t * 2.1F);
        v[TORSO_ROLL] += 0.07F * much * sin(t * 0.9F + 1.2F);
        v[TORSO_PITCH] += 0.04F * much * sin(t * 1.9F);
        v[ROOT_Y] += 0.02F * much * (0.5F + 0.5F * sin(t * 2.4F));
        v[L_KNEE] += 0.5F * much * (0.5F + 0.5F * sin(t * 1.1F + 1.0F));
        v[R_KNEE] += 0.5F * much * (0.5F + 0.5F * sin(t * 1.1F + 4.0F));
        v[L_LEG_PITCH] += 0.12F * much * sin(t * 1.1F + 1.0F);
        v[R_LEG_PITCH] += 0.12F * much * sin(t * 1.1F + 4.0F);
    }

    /**
     * STRANGER hauled to the middle of the stage as it falls at its last stand (the user, 2026-12-31: "que something
     * arrastre a stranger siempre a la misma posicion cuando este caiga al suelo"), {@code t} ticks after its fall,
     * pulled for {@code haul} of them (stranger/StrangerLastStand#hauled): its knees going, as at its LITTLE ONES';
     * jerked off them by its hips before its hands are down, onto its belly, and pulled along the boards, clawing at
     * them, its head up; let go of there, flat; up onto its hands and knees, heaving (StrangerMotion#drained from then).
     * Into {@code v}.
     */
    public static void hauled(float t, int haul, float[] v) {
        float pulled = t - StrangerLastStand.HAUL_FALLS, there = pulled - haul;
        if (pulled < 0) {
            StrangerMotion.DRAIN.sample(t, v);
            return;
        }
        if (there >= StrangerLastStand.HAUL_RISES) {
            float on = there - StrangerLastStand.HAUL_RISES, k = ease(on / 8F);
            StrangerMotion.drained(StrangerMotion.DRAINS + 40 + on, v);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] = StrangerMotion.ALL_FOURS.v[c] + (v[c] - StrangerMotion.ALL_FOURS.v[c]) * k;
            }
            return;
        }
        if (there >= 0) {
            HAULED_UP.sample(there, v);
            return;
        }
        // (Caught as it fell: the same to the eye, said lying; from there onto its belly in a few ticks.)
        float[] fell = new float[CHANNELS], caught = new float[CHANNELS];
        StrangerMotion.DRAIN.sample(StrangerLastStand.HAUL_FALLS, fell);
        asProne(fell, caught);
        // (Stiller as it slows, coming there.)
        float slack = ease((pulled - (haul - 5)) / 5F);
        dragged(t, 1 - slack, v);
        mix(v, LET_GO.v, slack);
        float on = ease(pulled / 4F);
        for (int c = 0; c < CHANNELS; c++) {
            v[c] = caught[c] + (v[c] - caught[c]) * on;
        }
    }

    // ---------------------------------------------------------------- OMORI's shell

    /** How far over to its right it sags against its door (its chest's roll). */
    private static final float LEANS = 0.2F;
    /**
     * Its knife as it carries it, its arm hung (the user, 2026-12-31: "no vi el cuchillo en la mano de el omori npc
     * mientras se movia": there was none, item/KnifeRules#onPlayerTick; and it is to be seen from wherever one looks): its
     * blade down out of its fist, and turned about its arm so that it leans out to its right, clear of its leg, its flat to
     * whoever is before it. As the game holds a knife (straight ahead out of a fist, its flat to the sides) one looking at
     * it from before would see a line a pixel thick, its point at them; turned so, only one behind it and to its right
     * does, or one before it and to its left, past the rest of it. (Turned the other way it leans in, and is lost in its
     * leg at every pace.)
     */
    private static final float CARRIED = 0.95F, TURNED = 2.0F;
    /** As it goes: bent over, its head hung, its left hand to its belly, its knife low in its right, its knees soft. */
    private static final FollowUpMotion.Pose HURT = pose().torso(0.3F, 0.06F, -0.06F).head(0.3F, -0.05F, -0.1F)
            .lArm(-0.72F, 0.72F, 0, 1.72F).rArm(0.06F, 0, 0.14F, 0.2F).wrist(CARRIED).twist(TURNED)
            .lLeg(-0.05F, 0, -0.05F, 0.2F).rLeg(0.05F, 0, 0.05F, 0.18F);
    /** Coming through its door: a foot before the other, its arms in, its left hand to its belly. */
    private static final FollowUpMotion.Pose THROUGH = pose().torso(0.2F, 0.12F, 0).head(0.42F, -0.08F, 0)
            .lArm(-0.72F, 0.72F, 0, 1.72F).rArm(0.04F, 0, 0.04F, 0.2F).wrist(CARRIED).twist(TURNED)
            .lLeg(0.22F, 0, -0.03F, 0.3F).rLeg(-0.32F, 0, 0.03F, 0.34F);
    /**
     * Out of it, a step: sagging against its door, which stands open at its right, its right shoulder and arm on it, its
     * head hung that way, its weight on the leg beside it.
     */
    private static final FollowUpMotion.Pose LEAN = pose().root(-0.07F, 0, 0).torso(0.26F, -0.1F, -LEANS).head(0.5F, 0.12F, -LEANS * 0.8F)
            .lArm(-0.72F, 0.72F, 0, 1.72F).rArm(-0.1F, 0, 0.02F, 0.5F).wrist(CARRIED).twist(TURNED)
            .lLeg(0.16F, 0, -0.1F, 0.36F).rLeg(-0.2F, 0, -0.04F, 0.3F);
    /** Stood by STRANGER: its eyes down on it, its arms hung. */
    private static final FollowUpMotion.Pose STOOD = pose().torso(0.2F, 0, -0.03F).head(0.58F, 0, -0.06F)
            .lArm(0.04F, 0, -0.12F, 0.2F).rArm(0.05F, 0, 0.13F, 0.18F).wrist(CARRIED).twist(TURNED)
            .lLeg(-0.05F, 0, -0.05F, 0.14F).rLeg(0.05F, 0, 0.05F, 0.12F);

    /** Ticks its knife takes to come up; and those of one of its stabs (it lands on the fourth of them; the next may begin before it is over). */
    private static final int RAISING = 110, STAB_TICKS = 9, STAB_LANDS = 3;
    private static final FollowUpMotion.Clip STAB = SadMotion.stab(STAB_LANDS, STAB_TICKS);

    /** How far over the foot it has just put down it lurches (its chest's roll). */
    private static final float LURCH = 0.1F;

    /** How far apart its feet go (its thighs' turn) for a pace of that many blocks. */
    private static float half(float blocks) {
        return (float) Math.asin(Math.max(0, Math.min(0.85F, blocks / 2 / 0.75F)));
    }

    /**
     * A pace: {@code e} of the way through it (the foot behind brought before, the body over the other), {@code landed}
     * ticks since it was put down (under 0: not yet), with its right foot or its left. Its weight onto that foot, its knee
     * nearly gone from under it, all of it shaking, the less as it stands.
     */
    private static void pace(float[] v, float e, float landed, boolean right, float half, float t) {
        System.arraycopy(HURT.v, 0, v, 0, CHANNELS);
        float lift = sin((float) Math.PI * e);
        int swing = right ? R_LEG_PITCH : L_LEG_PITCH, stance = right ? L_LEG_PITCH : R_LEG_PITCH;
        v[swing] = half - 2 * half * e - 0.2F * lift;
        v[swing + 3] = 0.18F + 0.8F * lift;
        v[stance] = -half + 2 * half * e;
        v[stance + 3] = 0.14F + 0.08F * lift;
        float give = landed < 0 ? 0 : (float) Math.exp(-landed / 3.2F) * Math.min(1, 0.2F + landed / 1.2F);
        v[swing + 3] += 0.56F * give;
        v[swing] -= 0.24F * give;
        v[stance + 3] += 0.3F * give;
        v[stance] -= 0.12F * give;
        v[TORSO_PITCH] += 0.17F * give + 0.03F * lift;
        v[HEAD_PITCH] += 0.12F * give;
        v[TORSO_ROLL] += (right ? 0.08F : -0.08F) * lift + (right ? -LURCH : LURCH) * give;
        v[L_ELBOW] += 0.12F * give;
        shiver(t, 0.5F + 3.0F * (landed < 0 ? 0.3F * e * e : (float) Math.exp(-landed / 5F)), v);
    }

    /** Its paces from its door to STRANGER's side, {@code s} ticks into them. */
    private static void paces(float s, float blocks, float t, float[] v) {
        s = Math.max(0, Math.min(s, LastScene.PACES * LastScene.PACE - 0.001F));
        int n = (int) (s / LastScene.PACE);
        float within = s - n * LastScene.PACE;
        pace(v, ease(within / LastScene.PACE_MOVES), within - LastScene.PACE_MOVES, n % 2 == 0, half(blocks), t);
    }

    /** Its strides back to whom it was, a stride to each step heard. */
    private static void strides(float t, float blocks, int steps, float[] v) {
        int n = 0;
        float e = 0, landed = -1;
        for (int k = 0; k < steps; k++) {
            float into = t - (LastScene.STEPS + k * LastScene.STEP - LastScene.STRIDE_BEFORE);
            if (into >= 0) {
                n = k;
                e = ease(into / LastScene.STRIDE);
                landed = into - LastScene.STRIDE;
            }
        }
        pace(v, e, landed, n % 2 == 0, half(blocks), t);
    }

    /**
     * OMORI's shell at the cutscene's tick {@code t}: its paces to STRANGER's side {@code pace} blocks each, its
     * {@code steps} strides back to whom it was {@code stride} blocks each. Into {@code v} (all of it shows).
     */
    public static void shell(float t, float pace, float stride, int steps, float[] v) {
        float[] to = new float[CHANNELS];
        if (t < LastScene.WALKS) {
            // Through its door; a step out of it, its hand back on the door's edge, sagging there.
            float out = ease((t - LastScene.SHELL - 4) / 26F);
            for (int c = 0; c < CHANNELS; c++) {
                v[c] = THROUGH.v[c] + (LEAN.v[c] - THROUGH.v[c]) * out;
            }
            v[TORSO_PITCH] += 0.04F * sin(t * 0.24F);
            v[HEAD_PITCH] += 0.035F * sin(t * 0.24F - 0.8F);
            shiver(t, 1.0F, v);
            // (Let go of it: into its first pace.)
            float go = ease((t - (LastScene.WALKS - 10)) / 10F);
            if (go > 0) {
                paces(0, pace, t, to);
                mix(v, to, go);
            }
            return;
        }
        if (t < LastScene.ARRIVES) {
            paces(t - LastScene.WALKS, pace, t, v);
            return;
        }
        if (t < LastScene.BLACK) {
            // Stood by it; and its knife up, slowly, drawn back the tighter the longer it is held.
            paces(LastScene.PACES * LastScene.PACE, pace, t, v);
            stood(t, to);
            mix(v, to, ease((t - LastScene.ARRIVES) / 14F));
            float up = ease((t - LastScene.RAISES) / (float) RAISING);
            if (up > 0) {
                raised(t, Math.max(0, Math.min(1, (t - LastScene.RAISES - RAISING) / 40F)), to);
                mix(v, to, up);
            }
            return;
        }
        if (t < LastScene.TAKEN) {
            // In the black: four stabs down into it; then its knife down, its shoulders going.
            raised(t, 1, v);
            float low = ease((t - LastScene.BLACK) / 8F);
            for (int at : LastScene.STABS) {
                float into = t - (at - STAB_LANDS);
                if (into >= 0 && into < STAB_TICKS) {
                    STAB.sample(into, v);
                    v[HEAD_PITCH] = Math.max(v[HEAD_PITCH], 0.5F);
                }
            }
            // (STRANGER is at its feet: down over it.)
            v[TORSO_PITCH] += 0.4F * low;
            v[R_KNEE] += 0.5F * low;
            v[L_KNEE] += 0.5F * low;
            v[R_LEG_PITCH] -= 0.28F * low;
            v[L_LEG_PITCH] -= 0.24F * low;
            float done = ease((t - (LastScene.STABS[LastScene.STABS.length - 1] + STAB_TICKS - STAB_LANDS)) / 10F);
            if (done > 0) {
                StrangerMotion.after(t, to);
                to[FollowUpMotion.R_WRIST] = CARRIED;
                to[FollowUpMotion.R_TWIST] = TURNED;
                mix(v, to, done);
            }
            return;
        }
        // Back to whom it was.
        StrangerMotion.after(t, v);
        v[FollowUpMotion.R_WRIST] = CARRIED;
        v[FollowUpMotion.R_TWIST] = TURNED;
        strides(t, stride, steps, to);
        mix(v, to, ease((t - LastScene.TAKEN) / 8F));
    }

    private static void stood(float t, float[] v) {
        System.arraycopy(STOOD.v, 0, v, 0, CHANNELS);
        float breath = sin(t * 0.3F);
        v[TORSO_PITCH] += 0.04F * breath;
        v[HEAD_PITCH] += 0.02F * sin(t * 0.3F - 0.7F);
        shiver(t, 0.55F, v);
    }

    /** Its knife up beside its head to stab (a SAD OMORI's STABBING STANCE), its eyes down on STRANGER. */
    private static void raised(float t, float taut, float[] v) {
        SadMotion.raised(t, taut, v);
        v[HEAD_PITCH] = Math.max(v[HEAD_PITCH], 0.5F);
        shiver(t, 0.5F + 0.5F * taut, v);
    }
}
