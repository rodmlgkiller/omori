package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;
import com.omori.omorimod.client.FollowUpMotion.Stroke;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.omori.omorimod.client.FollowUpMotion.CHANNELS;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.cutting;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * The motions of an ANGRY OMORI's follow-ups (followup/AngryFollowUps: CRIPPLING STAB, LACERATION, TERMINATE;
 * client/AngryClient poses the player's model by them), made as client/FollowUpMotion's are and out of the same things:
 * only numbers, drawn outside the game by tools/FollowUpPreview.
 * <ul>
 * <li>{@link #stab}: CRIPPLING STAB's: its knife drawn back to its hip, then driven straight in, point first, all of it
 * behind it.</li>
 * <li>{@link #lacerate}: LACERATION's: its arm drawn back across itself to its left, all of it wound up after it and
 * held so; then one cut level through all that is before it, out to its right, all of it turning with it.</li>
 * <li>{@link #guard}: TERMINATE's charge: hunched behind both its forearms, crossed before its face; shaken more and more
 * as its wrath grows ({@link #shudder}); and out from behind them as it ends ({@link #unguard}).</li>
 * <li>{@link #execute}: what it ends in: both hands on its knife, drawn back to its side; driven deep into its target's
 * chest, its edge down, all of it leaning in; held there, its eyes on its target's; its knife turned over in it, a jerk
 * at a time, to have its edge up; sunk lower; and torn up out of it with all of it, its arms right up over its head.
 * Lower or higher by where its target's chest is ({@code aim}).</li>
 * <li>{@link #executed}: the player it is done to: run through, bent over the knife, its hands at it; shaken by each turn
 * of it ({@link #wrenched}); thrown back open as it is torn out.</li>
 * </ul>
 */
public final class AngryMotion {

    private AngryMotion() {
    }

    // ---------------------------------------------------------------- both hands on its knife

    /** Where its left hand closes (pixels, its left arm's own space: as its right hand's on its knife, the other way round). */
    private static final float PALM_X = 1, PALM_Y = 9.6F, PALM_Z = -1;

    /** Where its left hand is in that pose (pixels, the model's own space: y down, z back). */
    static Vector3f leftHand(float[] v) {
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        Vector3f shoulder = torso.transform(new Vector3f(5, -10, 0)).add(0, 12, 0);
        float e = -v[L_ELBOW], dy = PALM_Y - 4, c = (float) Math.cos(e), s = (float) Math.sin(e);
        Vector3f palm = new Vector3f(PALM_X, 4 + dy * c - PALM_Z * s, dy * s + PALM_Z * c);
        Quaternionf arm = torso.mul(new Quaternionf().rotationZYX(v[L_ARM_ROLL], v[L_ARM_YAW], v[L_ARM_PITCH])).rotateY(v[L_ARM_SPIN]);
        return arm.transform(palm).add(shoulder);
    }

    /**
     * That pose's left arm put so that its left hand is on its right one, on its knife (a little behind it, towards its
     * own side): from how it is, a step at a time, each of its turns and its elbow in turn (no further than an arm goes).
     * How far off it still is (pixels).
     */
    static float bothHands(float[] v) {
        Vector3f to = FollowUpMotion.hand(v).add(1.3F, 0.4F, 0.8F);
        int[] moves = {L_ARM_PITCH, L_ARM_YAW, L_ELBOW, L_ARM_ROLL};
        float[] least = {-3.3F, -0.5F, 0.02F, -0.9F}, most = {0.9F, 1.7F, 2.5F, 0.5F};
        float off = leftHand(v).distance(to);
        for (float step = 0.4F; step > 0.004F; step *= 0.6F) {
            for (int round = 0; round < 8; round++) {
                boolean better = false;
                for (int m = 0; m < moves.length; m++) {
                    for (int way = -1; way <= 1; way += 2) {
                        float was = v[moves[m]];
                        v[moves[m]] = Math.max(least[m], Math.min(most[m], was + way * step));
                        float now = leftHand(v).distance(to);
                        if (now < off - 1e-4F) {
                            off = now;
                            better = true;
                        } else {
                            v[moves[m]] = was;
                        }
                    }
                }
                if (!better) {
                    break;
                }
            }
        }
        return off;
    }

    /** That pose, its left hand on its knife too. */
    private static Pose held(Pose pose) {
        bothHands(pose.v);
        return pose;
    }

    /** How high over its feet's place its knife hand is in that pose (blocks). */
    static float handHigh(float[] v) {
        return (24 - FollowUpMotion.hand(v).y) / 16 - FollowUpMotion.drop(v) + v[ROOT_Y];
    }

    /**
     * That pose's knife arm swung up or down from its shoulder, from about how it is, until its knife hand is {@code high}
     * over its feet's place (blocks): where its target's chest is.
     */
    static Pose aimed(Pose pose, float high) {
        float from = pose.v[R_ARM_PITCH], best = from, off = Float.MAX_VALUE;
        for (float pitch = Math.max(-3.3F, from - 0.9F); pitch <= Math.min(0.3F, from + 0.9F); pitch += 0.01F) {
            pose.v[R_ARM_PITCH] = pitch;
            float far = Math.abs(handHigh(pose.v) - high);
            if (far < off) {
                off = far;
                best = pitch;
            }
        }
        pose.v[R_ARM_PITCH] = best;
        return pose;
    }

    /** How high a target's chest is taken to be for one as tall as OMORI itself (blocks over its feet). */
    public static final float CHEST = 1.12F;

    // ---------------------------------------------------------------- CRIPPLING STAB

    /**
     * CRIPPLING STAB: a stab right after the knife hit that sets it off (it lands on tick {@code at}). Its arm is across
     * itself as that hit ends: snatched back to its hip, its elbow out behind it, its other hand out before it, its chest
     * wound back; then driven straight in, point first, its shoulder and a long stride behind it; pressed in a moment
     * more; and back up.
     */
    public static Clip stab(float at, float length) {
        Pose hit = cutting(FollowUpMotion.LOW_ACROSS, -0.45F, 0.22F, 0.1F).rArm(-0.95F, -0.7F, 0, 0.45F).wrist(0.35F);
        Pose drawn = pose().torso(0.12F, 0.85F, -0.06F).head(0.02F, -0.5F, 0).rArm(0.62F, 0.12F, 0.18F, 1.75F).lArm(-1.3F, 0.2F, -0.1F, 0.35F)
                .rLeg(0.35F, 0.25F, 0, 0.5F).lLeg(-0.25F, -0.1F, 0, 0.45F).root(0, 0, -0.1F).wrist(1.5F);
        // (Its arm is said in its chest's own way, and it leans: level out before it, at its target's chest.)
        Pose driven = aimed(pose().torso(0.3F, -0.62F, 0.04F).head(-0.12F, 0.36F, 0).rArm(-1.87F, -0.12F, 0.04F, 0.06F).lArm(0.55F, -0.15F, -0.35F, 0.9F)
                .rLeg(0.55F, 0.2F, 0, 0.12F).lLeg(-0.62F, -0.1F, 0, 0.75F).root(0, 0, 0.26F).wrist(1.56F), CHEST);
        Pose pressed = aimed(pose().torso(0.38F, -0.7F, 0.05F).head(-0.18F, 0.4F, 0).rArm(-1.95F, -0.14F, 0.04F, 0.03F).lArm(0.7F, -0.15F, -0.4F, 0.8F)
                .rLeg(0.62F, 0.2F, 0, 0.14F).lLeg(-0.7F, -0.1F, 0, 0.88F).root(0, 0, 0.32F).wrist(1.56F), CHEST);
        Pose eased = pressed.towards(pose(), 0.35F).wrist(1.2F);
        Pose up = cutting(FollowUpMotion.LOW_BEFORE, -0.15F, 0.1F, 0.05F).rArm(-0.7F, -0.2F, 0.05F, 0.9F);
        // (Its edge under its blade as it goes in, as a knife is held to stab: its arm turned about itself for that.)
        Stroke thrust = new Stroke(driven, drawn, pressed, eased);
        thrust.turn(new Vector3f(0, 1, 0), 0);
        hit.spin(driven.v[R_ARM_SPIN] / 2);
        return new Maker().rest(0, hit).rest(at - 1.25F, drawn).pass(at, driven).rest(at + 1.5F, pressed).rest(at + 6, eased).rest(length, up)
                .clip(length, 1.0F, 5, true, false).blows(new float[]{at}, 1.2F, 1.2F);
    }

    // ---------------------------------------------------------------- LACERATION

    /**
     * LACERATION: for {@code cut} ticks its knife arm drawn back across itself to its left, further and further, its chest
     * wound round after it, its weight down over its left leg, its head still on what is before it; then one cut level
     * from its left to its right through all of it, all of it turning with its arm, a stride in; its arm carried right out
     * to its side and round behind it; held; and back up.
     */
    public static Clip lacerate(float cut, float length) {
        Pose gathers = pose().turned(0.18F, 0).torso(0.16F, -0.6F, 0.06F).head(0.02F, 0.42F, 0).rArm(-1.22F, -1.05F, 0, 1.0F).lArm(0.1F, 0.15F, -0.3F, 0.7F)
                .rLeg(0.12F, 0.2F, 0, 0.4F).lLeg(-0.2F, -0.2F, 0, 0.55F).root(0.03F, 0, -0.03F);
        Pose coiled = pose().turned(0.42F, 0).torso(0.26F, -1.0F, 0.12F).head(0.02F, 0.9F, -0.05F).rArm(-1.12F, -1.4F, 0, 1.0F).lArm(0.55F, 0.25F, -0.45F, 0.95F)
                .rLeg(0.25F, 0.3F, 0, 0.55F).lLeg(-0.38F, -0.25F, 0, 0.9F).root(0.07F, 0, -0.08F);
        Pose wound = pose().turned(0.5F, 0).torso(0.3F, -1.12F, 0.14F).head(0.02F, 1.05F, -0.06F).rArm(-1.12F, -1.5F, 0, 1.1F).lArm(0.7F, 0.3F, -0.5F, 1.05F)
                .rLeg(0.3F, 0.32F, 0, 0.6F).lLeg(-0.44F, -0.26F, 0, 1.02F).root(0.09F, -0.01F, -0.1F);
        Pose through = pose().turned(-0.1F, 0).torso(0.2F, 0.1F, -0.03F).head(-0.04F, 0.05F, 0).rArm(-1.52F, -0.05F, 0.05F, 0.12F).lArm(-0.2F, -0.1F, -0.6F, 0.6F)
                .rLeg(0.45F, 0.25F, 0, 0.3F).lLeg(-0.62F, -0.15F, 0, 0.8F).root(0, 0, 0.2F);
        Pose out = pose().turned(-0.62F, 0).torso(0.12F, 1.02F, -0.1F).head(-0.02F, -0.85F, 0.04F).rArm(-1.55F, 1.3F, 0.22F, 0.08F).lArm(-0.95F, 0.6F, -0.1F, 1.5F)
                .rLeg(0.62F, 0.3F, 0, 0.22F).lLeg(-0.8F, -0.2F, 0, 1.0F).root(-0.03F, 0, 0.3F);
        Pose carried = pose().turned(-0.72F, 0).torso(0.1F, 1.15F, -0.12F).head(-0.02F, -0.95F, 0.04F).rArm(-1.4F, 1.5F, 0.3F, 0.2F).lArm(-0.9F, 0.65F, -0.1F, 1.6F)
                .rLeg(0.6F, 0.3F, 0, 0.25F).lLeg(-0.78F, -0.2F, 0, 1.02F).root(-0.03F, 0, 0.32F);
        Pose eased = carried.towards(pose(), 0.4F);
        gathers.wrist(FollowUpMotion.WRIST_DRAWN * 0.6F);
        coiled.wrist(FollowUpMotion.WRIST_DRAWN);
        wound.wrist(FollowUpMotion.WRIST_DRAWN);
        through.wrist(FollowUpMotion.WRIST_CUT + 0.1F);
        out.wrist(FollowUpMotion.WRIST_AFTER);
        carried.wrist(FollowUpMotion.WRIST_AFTER);
        eased.wrist(FollowUpMotion.WRIST_HELD);
        Pose up = cutting(FollowUpMotion.LOW_BEFORE, -0.15F, 0.1F, 0.05F).rArm(-0.7F, -0.2F, 0.05F, 0.9F);
        Stroke sweep = new Stroke(through, gathers, coiled, wound, out, carried, eased);
        float round = (float) (2 * Math.PI);
        Runnable between = () -> up.spin(round * Math.round(through.v[R_ARM_SPIN] / round));
        for (int pass = 0; pass < 2; pass++) {
            sweep.turn(FollowUpMotion.hand(out.v).sub(FollowUpMotion.hand(wound.v)), 0);
        }
        between.run();
        Maker maker = new Maker().rest(0, pose()).pass(cut * 0.22F, gathers).rest(cut * 0.5F, coiled).rest(cut - 1.3F, wound).pass(cut, through)
                .pass(cut + 1.5F, out).rest(cut + 3.2F, carried).rest(cut + 8, eased).rest(length, up);
        FollowUpMotion.edgeAsItLands(maker, List.of(sweep), new int[]{Math.round(cut)}, length, between);
        return maker.clip(length, 1.6F, 5, true, false).blows(new float[]{cut}, 1.5F, 1.5F);
    }

    // ---------------------------------------------------------------- TERMINATE: behind its arms

    /** Behind its arms: as it stands still (its legs: braced), all of it. */
    private static final Pose GUARD = pose().torso(0.3F, 0.06F, 0).head(0.3F, 0, 0).rArm(-1.32F, -0.62F, 0, 2.05F).lArm(-1.5F, 0.6F, 0, 2.12F)
            .rLeg(0.22F, 0.2F, 0.04F, 0.48F).lLeg(-0.26F, -0.2F, -0.04F, 0.55F).root(0, 0, -0.03F).wrist(0.3F);
    /** ...and out from behind them as its charge ends: its arms thrown down and out, its chest out, its head up. */
    private static final Pose BARED = pose().torso(-0.22F, 0, 0).head(-0.3F, 0, 0).rArm(0.35F, 0.2F, 0.75F, 0.5F).lArm(0.35F, -0.2F, -0.75F, 0.5F)
            .rLeg(0.2F, 0.22F, 0.06F, 0.3F).lLeg(-0.18F, -0.22F, -0.06F, 0.32F).root(0, 0.02F, 0);

    /** How much of its wrath shows (0 to 1): none at 1, most of it by 4 or 5, never quite all. */
    public static float fury(float wrath) {
        return (float) (1 - Math.exp(-Math.max(0, wrath - 1) / 2.2));
    }

    /**
     * TERMINATE's charge, {@code t} ticks in: hunched behind both its forearms, crossed up before its face, its knees
     * bent; tighter and lower the more its wrath shows ({@code fury}); shaken with it ({@link #shudder}). Into {@code v}.
     */
    public static void guard(float t, float fury, float[] v) {
        System.arraycopy(GUARD.v, 0, v, 0, CHANNELS);
        v[TORSO_PITCH] += 0.12F * fury;
        v[HEAD_PITCH] += 0.1F * fury;
        v[R_ELBOW] += 0.12F * fury;
        v[L_ELBOW] += 0.12F * fury;
        v[R_KNEE] += 0.18F * fury;
        v[L_KNEE] += 0.18F * fury;
        // (Breathing hard: its chest and its shoulders.)
        float breath = (float) Math.sin(t * (0.28F + 0.3F * fury));
        v[TORSO_PITCH] += 0.025F * breath;
        v[R_ARM_PITCH] += 0.03F * breath;
        v[L_ARM_PITCH] += 0.03F * breath;
        shudder(v, t, 0.15F + 0.85F * fury);
    }

    /**
     * Out from behind its arms ({@code length} ticks): they are thrown down and out, its chest out, its head up; held a
     * moment; and as it stands.
     */
    public static Clip unguard(float length) {
        return new Maker().rest(0, GUARD).pass(length * 0.28F, BARED).rest(length * 0.5F, BARED.towards(pose(), 0.12F)).rest(length, pose())
                .clip(length, 0, length * 0.45F, false, true);
    }

    /**
     * Shaken with its wrath ({@code much}: 0 to 1; the user's: "empezara a temblar y tener sacudidas en las partes del
     * cuerpo y la cabeza"): all of it trembling, finely, the more the faster; and jolts, now its head, now a shoulder, now
     * all of it, each a jerk and gone in a few ticks, oftener and harder the more. Added to what {@code v} has.
     */
    public static void shudder(float[] v, float t, float much) {
        if (much <= 0) {
            return;
        }
        float fast = 3.4F + 4.2F * much;
        float a = (float) Math.sin(t * fast), b = (float) Math.sin(t * fast * 1.37 + 1.7), c = (float) Math.sin(t * fast * 0.71 + 0.6);
        float tremble = 0.012F + 0.03F * much;
        v[TORSO_ROLL] += tremble * a;
        v[TORSO_PITCH] += tremble * 0.8F * b;
        v[HEAD_ROLL] += tremble * 1.5F * b;
        v[HEAD_PITCH] += tremble * 1.2F * c;
        v[HEAD_YAW] += tremble * a;
        v[R_ARM_ROLL] += tremble * 1.6F * b;
        v[L_ARM_ROLL] -= tremble * 1.6F * a;
        v[R_ARM_PITCH] += tremble * 1.4F * c;
        v[L_ARM_PITCH] += tremble * 1.4F * a;
        v[ROOT_Y] += tremble * 0.25F * c;
        // Its jolts: one every so many ticks (the more, the oftener), each its own part of it, its own way.
        float every = 15 - 9 * much;
        for (int back = 0; back < 2; back++) {
            int which = (int) Math.floor(t / every) - back;
            float since = t - (which + 0.25F * noise(which, 0)) * every;
            if (since < 0 || since > 5) {
                continue;
            }
            float k = (float) (Math.exp(-since / 1.3) * Math.min(1, since / 0.5)) * (0.1F + 0.3F * much), way = noise(which, 1) < 0.5F ? -1 : 1;
            switch ((int) (noise(which, 2) * 4)) {
                case 0 -> {
                    v[HEAD_ROLL] += 0.9F * k * way;
                    v[HEAD_YAW] += 0.5F * k * way;
                }
                case 1 -> {
                    v[TORSO_ROLL] += 0.4F * k * way;
                    v[way > 0 ? R_ARM_ROLL : L_ARM_ROLL] += 0.9F * k * way;
                    v[way > 0 ? R_ARM_PITCH : L_ARM_PITCH] -= 0.5F * k;
                }
                case 2 -> {
                    v[TORSO_PITCH] += 0.4F * k;
                    v[HEAD_PITCH] += 0.7F * k;
                    v[R_KNEE] += 0.5F * k;
                    v[L_KNEE] += 0.5F * k;
                }
                default -> {
                    v[TORSO_YAW] += 0.5F * k * way;
                    v[HEAD_YAW] -= 0.6F * k * way;
                    v[HEAD_ROLL] -= 0.5F * k * way;
                }
            }
        }
    }

    private static float noise(int n, int salt) {
        int h = n * 374761393 + salt * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65536F;
    }

    // ---------------------------------------------------------------- TERMINATE: what it ends in

    /**
     * What a TERMINATE ends in, for a target whose chest is at {@code aim} (-1: down by OMORI's knees; 0: by its own
     * chest; 1: over its head), {@code length} ticks: both hands on its knife; gathered at its right side, all of it
     * drawn back and wound; driven in on tick {@code stab}, its edge down, all of it leaning in behind it, a long stride;
     * pressed in deeper, held, its head come up at its target's own; from tick {@code twist} its knife turned over in it,
     * a jerk a tick, {@code turns} of them, until its edge is up, its elbows working it round; sunk lower, gathered under
     * it; and on tick {@code rip} torn up out of it with all of it, its arms right up over its head, up off its heels,
     * its back arched; held so; let down; and as it stands.
     */
    public static Clip execute(float stab, float twist, int turns, float rip, float length, float aim) {
        float low = Math.max(0, -aim), high = Math.max(0, aim);
        // How it bends for where its target's chest is: down on its knees and over for a low one, up at a high one.
        float lean = 0.5F * low - 0.26F * high, knees = 0.95F * low, chest = CHEST - 0.7F * low + 0.63F * high;
        Pose hit = cutting(FollowUpMotion.LOW_ACROSS, -0.45F, 0.22F, 0.1F).rArm(-0.95F, -0.7F, 0, 0.45F).wrist(0.35F);
        Pose gathered = pose().torso(0.14F + lean * 0.5F, 0.55F, -0.04F).head(0.12F, -0.35F, 0).rArm(0.12F, -0.2F, 0.15F, 1.9F)
                .rLeg(0.3F, 0.22F, 0, 0.5F + knees * 0.5F).lLeg(-0.2F, -0.12F, 0, 0.5F + knees * 0.5F).root(0, 0, -0.12F).wrist(1.3F);
        Pose cocked = pose().torso(0.2F + lean * 0.6F, 0.82F, -0.07F).head(0.16F, -0.5F, 0).rArm(0.5F, -0.1F, 0.2F, 2.0F)
                .rLeg(0.42F, 0.26F, 0, 0.62F + knees * 0.6F).lLeg(-0.26F, -0.12F, 0, 0.58F + knees * 0.6F).root(0, 0, -0.2F).wrist(1.5F);
        // (Its arms are said in its chest's own way, and it leans: level out before it, at its target's chest; its knife
        // arm straight from here until its knife is out again: what its knife is turned about.)
        Pose driven = aimed(pose().torso(0.42F + lean, -0.32F, 0.03F).head(0.1F, 0.2F, 0).rArm(-1.99F - lean, -0.46F, 0.02F, 0.07F)
                .rLeg(0.55F, 0.2F, 0, 0.15F + knees * 0.7F).lLeg(-0.62F + 0.1F * low, -0.1F, 0, 0.8F + knees * 0.8F).root(0, 0, 0.3F).wrist(1.56F), chest);
        Pose buried = aimed(pose().torso(0.47F + lean, -0.36F, 0.04F).head(0.05F, 0.22F, 0).rArm(-2.04F - lean, -0.48F, 0.02F, 0.05F)
                .rLeg(0.62F, 0.2F, 0, 0.16F + knees * 0.7F).lLeg(-0.7F + 0.1F * low, -0.1F, 0, 0.92F + knees * 0.8F).root(0, 0, 0.36F).wrist(1.56F), chest);
        // (Its head up at its target's own: as far back from its chest as a neck goes, its chest up a little for it; its
        // own eyes are put there too.)
        Pose stares = aimed(buried.copy().head(-0.32F - 0.25F * high, 0.2F, 0.06F).torso(0.32F + lean, -0.34F, 0.04F), chest);
        Pose turning = aimed(stares.copy().torso(0.34F + lean, -0.26F, -0.07F).rArm(-1.9F - lean, -0.5F, 0.12F, 0.05F), chest);
        Pose turned = aimed(stares.copy().torso(0.36F + lean, -0.2F, -0.1F).rArm(-1.9F - lean, -0.52F, 0.18F, 0.05F).head(-0.3F - 0.25F * high, 0.14F, 0.1F), chest);
        // (Sunk under it: its hips down, its knife where it is.)
        Pose sunk = aimed(pose().torso(0.56F + lean * 0.8F, -0.16F, -0.06F).head(-0.25F, 0.1F, 0.05F).rArm(-2.3F - lean, -0.5F, 0.16F, 0.06F)
                .rLeg(0.6F, 0.22F, 0, 0.62F + knees * 0.5F).lLeg(-0.88F, -0.12F, 0, 1.36F + knees * 0.4F).root(0, 0, 0.36F).wrist(1.5F), chest - 0.04F);
        Pose tearing = pose().ground(0.8F).torso(0.1F, -0.05F, 0).head(-0.3F, 0, 0).rArm(-2.32F, -0.36F, 0.06F, 0.06F)
                .rLeg(0.4F, 0.18F, 0, 0.22F).lLeg(-0.5F, -0.1F, 0, 0.55F).root(0, 0.03F, 0.38F).wrist(1.45F);
        Pose torn = pose().ground(0.5F).torso(-0.32F, 0.06F, 0).head(-0.42F, 0, 0).rArm(-2.78F, -0.2F, 0.05F, 0.05F)
                .rLeg(0.22F, 0.14F, 0, 0.05F).lLeg(-0.2F, -0.1F, 0, 0.1F).root(0, 0.14F + 0.16F * high, 0.32F).wrist(1.3F);
        Pose over = pose().torso(-0.26F, 0.1F, 0).head(-0.38F, 0, 0).rArm(-2.9F, -0.16F, 0.08F, 0.1F)
                .rLeg(0.2F, 0.14F, 0, 0.12F).lLeg(-0.16F, -0.1F, 0, 0.18F).root(0, 0.03F, 0.28F).wrist(1.25F);
        Pose down = pose().torso(0.2F, 0.12F, 0).head(0.22F, 0, 0).rArm(-0.5F, 0.1F, 0.2F, 0.4F).lArm(-0.3F, -0.1F, -0.2F, 0.4F)
                .rLeg(0.2F, 0.14F, 0, 0.3F).lLeg(-0.18F, -0.1F, 0, 0.36F).root(0, 0, 0.24F).wrist(0.6F);
        // Its edge down as it goes in; turned right over, edge up, by the last turn of it; and up first as it is torn out.
        Stroke in = new Stroke(driven, gathered, cocked, buried, stares);
        float under = in.turn(new Vector3f(0, 1, 0), 0), half = (float) Math.PI;
        // (Over the way a wrist turns a blade over: its thumb's side going down.)
        float turnedOver = under + half;
        turning.spin(under + half * 0.5F);
        for (Pose p : new Pose[]{turned, sunk, tearing, torn, over}) {
            p.spin(turnedOver);
        }
        hit.spin(under / 2);
        down.spin(turnedOver * 0.4F);
        // (Turned about itself, its hand is a little off where it was: back at its target's chest.)
        aimed(turning, chest);
        aimed(turned, chest);
        aimed(sunk, chest - 0.04F);
        // Its left hand on it all the way (from where it was, each pose from the one before it).
        gathered.lArm(-0.9F, 0.9F, -0.1F, 1.6F);
        Pose before = held(gathered);
        for (Pose p : new Pose[]{cocked, driven, buried, stares, turning, turned, sunk, tearing, torn, over}) {
            System.arraycopy(before.v, L_ARM_PITCH, p.v, L_ARM_PITCH, 4);
            before = held(p);
        }
        float turnsEnd = twist + turns - 0.5F;
        Maker maker = new Maker().rest(0, hit).pass(stab * 0.36F, gathered).rest(stab - 2.2F, cocked).pass(stab, driven).rest(stab + 2.2F, buried)
                .rest(stab + 6, stares).rest(twist - 0.5F, stares.copy()).pass((twist + turnsEnd) / 2, turning).rest(turnsEnd, turned)
                .rest(rip - 1.6F, sunk).pass(rip, tearing).rest(rip + 1.5F, torn).rest(rip + 9, over).rest(length - 7, down).rest(length, pose());
        return maker.clip(length, 1.2F, 6, false, false).blows(new float[]{stab, rip}, 1.6F, 2.0F);
    }

    /**
     * Its knife turned over in its target, a jerk a tick from tick {@code twist} ({@code turns} of them): each one a wrench
     * of its shoulders and its arms, gone in a tick or two; its head still. Added to what {@code v} has, {@code t} ticks in.
     */
    public static void wrench(float[] v, float t, float twist, int turns) {
        for (int i = 0; i < turns; i++) {
            float since = t - (twist + i);
            if (since < 0 || since > 4) {
                continue;
            }
            float k = (float) (Math.exp(-since / 0.8) * Math.min(1, since / 0.3)), way = i % 2 == 0 ? 1 : -1;
            v[TORSO_ROLL] += 0.07F * k * way;
            v[TORSO_YAW] += 0.05F * k * way;
            v[R_ARM_ROLL] += 0.1F * k * way;
            v[L_ARM_ROLL] += 0.1F * k * way;
            v[ROOT_Z] += 0.012F * k;
            v[R_ELBOW] += 0.06F * k;
        }
    }

    /**
     * The player a TERMINATE is done to ({@code length} ticks: until it is torn out of it, on {@code rip}; it is thrown up
     * then, client/FollowUpMotion.down's): its hands up before it as it comes; run through on tick {@code stab}: bent
     * right over it, its head thrown back, its arms flung out; then its hands down at the knife, its head fallen forward,
     * its knees giving; held up by it; lower with each turn of it ({@link #wrenched}); and thrown open as it is torn out,
     * its chest and its head back, its arms and its legs flung out, off its feet.
     */
    public static Clip executed(float stab, float twist, float rip, float length) {
        Pose flinch = pose().torso(-0.16F, 0.1F, 0).head(0.12F, 0, 0).rArm(-0.8F, -0.5F, 0, 1.5F).lArm(-1.2F, 0.5F, 0, 1.7F)
                .rLeg(0.24F, 0.14F, 0, 0.4F).lLeg(-0.14F, -0.14F, 0, 0.42F).root(0, 0, -0.06F);
        Pose run = pose().torso(0.42F, 0.05F, 0).head(-0.5F, 0, 0).rArm(-0.9F, 0.4F, 0.95F, 0.5F).lArm(-0.9F, -0.4F, -0.95F, 0.5F)
                .rLeg(0.3F, 0.16F, 0, 0.5F).lLeg(-0.1F, -0.16F, 0, 0.55F).root(0, 0.03F, -0.12F);
        Pose over = pose().torso(0.62F, 0.04F, 0).head(0.4F, 0, 0).rArm(-0.85F, -0.5F, 0, 1.25F).lArm(-0.85F, 0.5F, 0, 1.25F)
                .rLeg(0.32F, 0.16F, 0, 0.75F).lLeg(-0.16F, -0.16F, 0, 0.82F).root(0, 0, -0.14F);
        Pose hangs = pose().torso(0.56F, 0.06F, 0.03F).head(-0.12F, 0.05F, 0.08F).rArm(-0.8F, -0.52F, 0, 1.3F).lArm(-0.75F, 0.5F, 0, 1.2F)
                .rLeg(0.34F, 0.16F, 0, 0.9F).lLeg(-0.14F, -0.16F, 0, 0.98F).root(0, 0, -0.14F);
        Pose sags = pose().torso(0.7F, 0.04F, -0.03F).head(0.45F, 0, -0.08F).rArm(-0.45F, -0.3F, 0.1F, 0.9F).lArm(-0.4F, 0.3F, -0.1F, 0.85F)
                .rLeg(0.36F, 0.18F, 0, 1.2F).lLeg(-0.1F, -0.18F, 0, 1.3F).root(0, 0, -0.14F);
        Pose open = pose().ground(0.2F).torso(-0.6F, 0, 0).head(-0.5F, 0, 0).rArm(-2.2F, 0.45F, 0.7F, 0.4F).lArm(-2.3F, -0.45F, -0.7F, 0.35F)
                .rLeg(-0.3F, 0.12F, 0.05F, 0.5F).lLeg(-0.05F, -0.12F, -0.05F, 0.3F).root(0, 0.08F, -0.1F);
        return new Maker().rest(0, pose()).rest(stab - 2.5F, flinch).pass(stab + 0.6F, run).rest(stab + 4.5F, over).rest(twist - 2, hangs)
                .rest(rip - 2.5F, sags).pass(rip + 1.2F, open).rest(length, open.copy())
                .clip(length, 1.5F, 0, false, false).blows(new float[]{stab}, 1.6F, 1.6F);
    }

    /**
     * ...shaken by each turn of the knife in it (from tick {@code twist}, {@code turns} of them): its chest jerked to one
     * side then the other, its head snapped back, its arms and its knees giving a little more each time.
     */
    public static void wrenched(float[] v, float t, float twist, int turns) {
        for (int i = 0; i < turns; i++) {
            float since = t - (twist + i);
            if (since < 0 || since > 6) {
                continue;
            }
            float k = (float) (Math.exp(-since / 1.4) * Math.min(1, since / 0.4)), way = i % 2 == 0 ? 1 : -1;
            v[TORSO_ROLL] += 0.12F * k * way;
            v[TORSO_YAW] -= 0.1F * k * way;
            v[TORSO_PITCH] += 0.06F * k;
            v[HEAD_PITCH] -= 0.3F * k;
            v[HEAD_ROLL] += 0.14F * k * way;
            v[R_ARM_ROLL] += 0.2F * k;
            v[L_ARM_ROLL] -= 0.2F * k;
            v[R_KNEE] += 0.1F * k;
            v[L_KNEE] += 0.1F * k;
            v[ROOT_X] += 0.012F * k * way;
        }
    }
}
