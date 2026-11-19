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
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_YAW;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_WRIST;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.cutting;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * The motions of a SAD OMORI's follow-ups (followup/SadFollowUps: DEFENSIVE RECOVERY, STABBING STANCE; client/SadClient
 * poses the player's model by them), made as client/FollowUpMotion's are and out of the same things: only numbers, drawn
 * outside the game by tools/FollowUpPreview.
 * <ul>
 * <li>{@link #heal}: DEFENSIVE RECOVERY's hand on its chest (the user's: "se pone la mano izquierda en el pecho y parece
 * mas relajado y se queda inmovil"): its left hand flat on its chest, its head bowed, its shoulders let down, its knife
 * hanging at its side, its point to the floor; breathing slowly.</li>
 * <li>{@link #guard}: its knife arm up before its neck (the user's: "se cubrira con el brazo derecho sobre la altura del
 * cuello preparado para cortar con el cuchillo"): its forearm across before its throat, its knife standing up out of its
 * fist, its edge out; its other arm back, its knees a little bent: ready.</li>
 * <li>{@link #parry}: a blow turned aside: its knife snapped out to meet it, and on through who struck, from its left to
 * its right, its edge first, all of it turning with its arm; and back up before its neck.</li>
 * <li>{@link #raised}: STABBING STANCE's hold (the user's: "se colocara con el brazo flexionado y elevado listo para
 * apuñalar con el cuchillo en la mano"): its knife arm bent and up, its fist beside its head, its knife turned over in
 * it: out of the bottom of its fist, pointing forward and down; its other hand out before it; its chest turned back a
 * little, wound for it.</li>
 * <li>{@link #stab}: a stab of it: drawn a little further back, then driven forward and down into what is before it,
 * point first, all of it thrown in after its arm; pressed in; and back up, ready for the next.</li>
 * </ul>
 * A model's own space, as client/FollowUpMotion has it: pixels, x to its left, y down (its neck at none, its hips twelve
 * down), z back.
 * <p>
 * Its knife turned over in its fist: {@link Pose#wrist} past a quarter turn. None is its blade out towards the inner side
 * of its forearm (where its upper arm folds to); a quarter turn, straight out along it; half a turn, out towards the back
 * of its forearm: out of the bottom of its fist, as a knife is held to stab down with. (Its arm's turn about itself,
 * {@link Pose#spin}, turns the whole of it from its shoulder, its bent elbow with it: left alone in these, where its elbow
 * is bent.)
 */
public final class SadMotion {

    private SadMotion() {
    }

    /** Its knife turned over in its fist: held up beside its head (its point forward and down from there), and as it is driven in (its point down). */
    static final float WRIST_OVER = 3.85F, WRIST_IN = 2.95F;

    // ---------------------------------------------------------------- where its hands are, where its knife points

    private static Quaternionf torso(float[] v) {
        return new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
    }

    /** A point of its chest's own (the model's space as it stands straight: x to its left, y down from its neck, z back), as that pose leans and turns its chest. */
    static Vector3f onChest(float[] v, float x, float y, float z) {
        return torso(v).transform(new Vector3f(x, y - 12, z)).add(0, 12, 0);
    }

    /** Which way its knife points in that pose (the model's own space): out of its fist, cocked as its wrist says, its arm turned about itself as it is. */
    static Vector3f blade(float[] v) {
        Vector3f out = new Vector3f(0, (float) Math.sin(v[R_WRIST]), -(float) Math.cos(v[R_WRIST]));
        return torso(v).mul(new Quaternionf().rotationZYX(v[R_ARM_ROLL], v[R_ARM_YAW], v[R_ARM_PITCH])).rotateY(v[R_ARM_SPIN]).rotateX(-v[R_ELBOW]).transform(out);
    }

    /**
     * That pose's arm (its knife arm, or its left) moved, from about how it is, until its hand is at {@code to} (the model's
     * space): a step at a time, each of its turns and its elbow in turn, no further than an arm goes. The pose.
     */
    private static Pose reach(Pose at, boolean left, Vector3f to) {
        float[] v = at.v;
        int[] moves = left ? new int[]{L_ARM_PITCH, L_ARM_YAW, L_ELBOW, L_ARM_ROLL} : new int[]{R_ARM_PITCH, R_ARM_YAW, R_ELBOW, R_ARM_ROLL};
        float[] least = left ? new float[]{-3.3F, -0.6F, 0.02F, -0.9F} : new float[]{-3.3F, -1.75F, 0.02F, -0.5F};
        float[] most = left ? new float[]{0.9F, 1.75F, 2.5F, 0.5F} : new float[]{0.9F, 0.6F, 2.5F, 0.9F};
        float off = hand(v, left).distance(to);
        for (float step = 0.4F; step > 0.004F; step *= 0.6F) {
            for (int round = 0; round < 8; round++) {
                boolean better = false;
                for (int m = 0; m < moves.length; m++) {
                    for (int way = -1; way <= 1; way += 2) {
                        float was = v[moves[m]];
                        v[moves[m]] = Math.max(least[m], Math.min(most[m], was + way * step));
                        float now = hand(v, left).distance(to);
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
        return at;
    }

    private static Vector3f hand(float[] v, boolean left) {
        return left ? AngryMotion.leftHand(v) : FollowUpMotion.hand(v);
    }

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY: its hand on its chest

    /** Its hand on its chest: its left palm over its heart, its head bowed, its knife hanging, its point to the floor; as it stands still. */
    private static final Pose HEAL = healing();

    private static Pose healing() {
        Pose p = pose().torso(-0.05F, 0.05F, 0.02F).head(0.3F, 0.06F, 0.03F).lArm(-0.75F, 1.0F, -0.1F, 2.15F).rArm(0.1F, 0.05F, 0.1F, 0.14F)
                .rLeg(0.03F, 0.1F, 0.03F, 0.06F).lLeg(-0.03F, -0.08F, -0.03F, 0.06F).wrist(1.2F);
        // (Its palm on its chest, a little to its heart's side: its arm's own thickness before it.)
        return reach(p, true, onChest(p.v, 0.6F, 4.6F, -3.6F));
    }

    /**
     * DEFENSIVE RECOVERY's hand on its chest, {@code t} ticks in: {@link #HEAL}, breathing slowly (its chest out and in,
     * its shoulders with it, its hand going with its chest, its head a little lower as it breathes out). Into {@code v}.
     */
    public static void heal(float t, float[] v) {
        System.arraycopy(HEAL.v, 0, v, 0, CHANNELS);
        float breath = (float) Math.sin(t * 0.16F);
        v[TORSO_PITCH] -= 0.03F * breath;
        v[HEAD_PITCH] -= 0.035F * breath;
        v[L_ARM_PITCH] -= 0.03F * breath;
        v[L_ELBOW] += 0.02F * breath;
        v[R_ARM_ROLL] += 0.012F * breath;
        v[ROOT_Y] += 0.006F * breath;
    }

    // ---------------------------------------------------------------- DEFENSIVE RECOVERY: its knife arm before its neck

    /** Its knife arm up before its neck: its forearm across before its throat, its knife standing up out of its fist; ready. */
    private static final Pose GUARD = guarding();

    private static Pose guarding() {
        Pose p = pose().torso(0.1F, -0.32F, 0.02F).head(0.06F, 0.22F, 0).rArm(-0.9F, -0.75F, 0.1F, 1.6F).lArm(0.3F, 0.12F, -0.22F, 0.75F)
                .rLeg(0.24F, 0.22F, 0.04F, 0.4F).lLeg(-0.3F, -0.18F, -0.04F, 0.5F).root(0, 0, -0.02F).wrist(0.22F);
        // (Its fist before its throat, its elbow bent: its forearm across under its chin.)
        return reach(p, false, onChest(p.v, 0.8F, 1.7F, -4.8F));
    }

    /**
     * Its knife arm up before its neck, {@code t} ticks in: {@link #GUARD}, alive in it (its weight shifting a little from
     * one foot to the other, its knife held steady). Into {@code v}.
     */
    public static void guard(float t, float[] v) {
        System.arraycopy(GUARD.v, 0, v, 0, CHANNELS);
        float sway = (float) Math.sin(t * 0.21F), breath = (float) Math.sin(t * 0.33F);
        v[TORSO_ROLL] += 0.015F * sway;
        v[TORSO_PITCH] += 0.012F * breath;
        v[R_ARM_PITCH] += 0.015F * breath;
        v[L_ARM_PITCH] += 0.03F * sway;
        v[ROOT_Y] += 0.004F * breath;
    }

    /**
     * A blow turned aside (its knife's answer falls on tick {@code cut}; {@code length} ticks in all): from before its
     * neck its knife is snapped out to meet the blow, its fist driven forward and across; then back the other way through
     * who struck, level, from its left to its right, its edge first, all of it turning with its arm, a short step in;
     * carried out to its side; and back up before its neck, as it stood.
     */
    public static Clip parry(float cut, float length) {
        Pose met = pose().torso(0.15F, -0.46F, 0.03F).head(0.03F, 0.34F, 0).rArm(-1.25F, -0.6F, 0.05F, 0.7F).lArm(0.42F, 0.14F, -0.28F, 0.82F)
                .rLeg(0.3F, 0.22F, 0.04F, 0.36F).lLeg(-0.4F, -0.18F, -0.04F, 0.6F).root(0, 0, 0.05F).wrist(0.5F);
        // (Its fist out before its throat, where the blow comes in: its knife up and forward into it.)
        reach(met, false, new Vector3f(0.6F, 0.9F, -9.4F));
        Pose through = cutting(FollowUpMotion.THROUGH, 0.0F, 0.14F, 0.14F);
        Pose out = cutting(FollowUpMotion.OUT_SIDE, 0.72F, 0.06F, 0.06F);
        Pose carried = cutting(FollowUpMotion.OUT_SIDE, 0.8F, 0.02F, 0.03F).rArm(-1.55F, 1.15F, 0.28F, 0.4F);
        // (Its knife turned over to cut, edge first, only once the blow is met.)
        through.wrist(FollowUpMotion.WRIST_CUT);
        out.wrist(FollowUpMotion.WRIST_AFTER);
        carried.wrist(FollowUpMotion.WRIST_AFTER);
        Pose from = GUARD.copy(), back = GUARD.copy();
        Stroke sweep = new Stroke(through, out, carried);
        sweep.turn(FollowUpMotion.hand(out.v).sub(FollowUpMotion.hand(met.v)), 0);
        Maker maker = new Maker().rest(0, from).pass(cut * 0.45F, met).pass(cut, through).pass(cut + 1.3F, out).rest(cut + 2.6F, carried).rest(length, back);
        FollowUpMotion.edgeAsItLands(maker, List.of(sweep), new int[]{Math.round(cut)}, length, () -> {
        });
        return maker.clip(length, 0, 0, true, false).blows(new float[]{cut}, 0.8F, 0.8F);
    }

    // ---------------------------------------------------------------- STABBING STANCE

    /** Its knife arm bent and up, its fist beside its head, its knife out of the bottom of its fist; its other hand out before it; wound back a little. */
    private static final Pose RAISED = raising(0, Float.NaN);
    /** ...and all the way charged: drawn back that much further, tighter (its arm turned about itself as it is there: nothing of it turns as it is drawn). */
    private static final Pose TAUT = raising(1, RAISED.v[R_ARM_SPIN]);

    private static Pose raising(float taut, float spin) {
        Pose p = pose().torso(0.06F + 0.03F * taut, 0.34F + 0.16F * taut, -0.03F).head(0.04F, -0.26F - 0.1F * taut, 0)
                .rArm(-2.6F, 0.45F, 0.2F, 1.7F).lArm(-0.95F - 0.1F * taut, -0.2F, -0.12F, 0.7F)
                .rLeg(0.2F, 0.22F, 0.03F, 0.3F).lLeg(-0.24F, -0.14F, -0.03F, 0.38F).root(0, 0, -0.02F).wrist(WRIST_OVER);
        // (Its fist beside its head, over its shoulder; higher and further back as it is drawn tight; its knife straight
        // before it from there, a little down.)
        Vector3f to = onChest(p.v, -7.0F, -4.6F - 0.8F * taut, 0.6F + 1.4F * taut);
        return Float.isNaN(spin) ? aimed(p, to, new Vector3f(0, 0.2F, -0.98F), 0) : reach(p.spin(spin), false, to);
    }

    /**
     * That pose's knife arm put so that its fist is at {@code to} and its knife points along {@code way} as nearly as it
     * can (the model's space): its arm turned about itself for that, as little from {@code near} as does it, and the rest of
     * it moved to have its fist there all the same.
     */
    private static Pose aimed(Pose p, Vector3f to, Vector3f way, float near) {
        way.normalize();
        float best = near, least = Float.MAX_VALUE;
        for (float spin = near - 1.4F; spin <= near + 1.4F; spin += 0.05F) {
            Pose tried = p.copy().spin(spin);
            reach(tried, false, to);
            float off = (1 - blade(tried.v).dot(way)) + 0.08F * Math.abs(spin - near) + 0.2F * FollowUpMotion.hand(tried.v).distance(to);
            if (off < least) {
                least = off;
                best = spin;
            }
        }
        return reach(p.spin(best), false, to);
    }

    /**
     * STABBING STANCE's hold, {@code t} ticks in, {@code charged} of the way to its next stab (0 to 1): its knife up
     * beside its head, drawn back tighter the more it is charged, its arm trembling with it by the end; breathing. Into
     * {@code v}.
     */
    public static void raised(float t, float charged, float[] v) {
        float k = FollowUpMotion.ease(charged);
        for (int c = 0; c < CHANNELS; c++) {
            v[c] = RAISED.v[c] + (TAUT.v[c] - RAISED.v[c]) * k;
        }
        float breath = (float) Math.sin(t * 0.2F), tense = k * k * (float) Math.sin(t * 2.9F);
        v[TORSO_PITCH] += 0.015F * breath;
        v[L_ARM_PITCH] += 0.025F * breath;
        v[R_ARM_PITCH] += 0.012F * breath + 0.012F * tense;
        v[R_ARM_ROLL] += 0.01F * tense;
        v[ROOT_Y] += 0.004F * breath;
    }

    /**
     * A stab of its STABBING STANCE (it lands on tick {@code at}; {@code length} ticks in all): from up beside its head
     * its knife is drawn a little further back, then driven forward and down into what is before it, point first, its
     * shoulder and a stride behind it; pressed in a moment more; drawn out; and back up beside its head.
     */
    public static Clip stab(float at, float length) {
        Pose wound = TAUT.copy();
        wound.v[TORSO_YAW] += 0.14F;
        wound.v[R_ARM_PITCH] -= 0.1F;
        Pose driven = pose().torso(0.4F, -0.5F, 0.05F).head(-0.2F, 0.3F, 0).rArm(-1.5F, -0.15F, 0.06F, 0.5F).lArm(0.5F, -0.12F, -0.4F, 0.85F)
                .rLeg(0.5F, 0.22F, 0.02F, 0.16F).lLeg(-0.6F, -0.12F, -0.02F, 0.74F).root(0, 0, 0.22F).wrist(WRIST_IN);
        // (Its fist out before it at its own shoulders' height: its knife down and forward into the chest of what stands there.)
        aimed(driven, new Vector3f(-0.8F, 0.4F, -11.6F), new Vector3f(0, 0.8F, -0.6F), RAISED.v[R_ARM_SPIN]);
        Pose pressed = driven.copy();
        pressed.v[TORSO_PITCH] += 0.07F;
        pressed.v[R_ARM_PITCH] += 0.14F;
        pressed.v[R_ELBOW] = Math.max(0.1F, pressed.v[R_ELBOW] - 0.1F);
        pressed.root(0, -0.01F, 0.26F);
        Pose out = pressed.towards(RAISED, 0.5F);
        return new Maker().rest(0, RAISED).pass(at * 0.45F, wound).pass(at, driven).rest(at + 1.4F, pressed).pass(at + 4.2F, out).rest(length, RAISED)
                .clip(length, 0, 0, true, false).blows(new float[]{at}, 1.0F, 1.0F);
    }

    /** Its knife arm's and its chest's things: what of a pose is its hold of its knife, whatever its legs do. */
    static final int[] UPPER = {TORSO_PITCH, TORSO_YAW, TORSO_ROLL, R_ARM_PITCH, R_ARM_YAW, R_ARM_ROLL, R_ELBOW, R_ARM_SPIN, R_WRIST, L_ARM_PITCH, L_ARM_YAW,
            L_ARM_ROLL, L_ELBOW};
}
