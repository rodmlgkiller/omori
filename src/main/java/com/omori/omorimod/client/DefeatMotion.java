package com.omori.omorimod.client;

import com.omori.omorimod.client.FollowUpMotion.Clip;
import com.omori.omorimod.client.FollowUpMotion.Maker;
import com.omori.omorimod.client.FollowUpMotion.Pose;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.omori.omorimod.client.FollowUpMotion.GROUND;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.HEAD_YAW;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.L_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.L_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.L_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.L_LEG_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_X;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Y;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_YAW;
import static com.omori.omorimod.client.FollowUpMotion.ROOT_Z;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.R_ARM_SPIN;
import static com.omori.omorimod.client.FollowUpMotion.R_ELBOW;
import static com.omori.omorimod.client.FollowUpMotion.R_KNEE;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.R_LEG_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_PITCH;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_ROLL;
import static com.omori.omorimod.client.FollowUpMotion.TORSO_YAW;
import static com.omori.omorimod.client.FollowUpMotion.drop;
import static com.omori.omorimod.client.FollowUpMotion.ease;
import static com.omori.omorimod.client.FollowUpMotion.pose;

/**
 * How a defeated OMORI moves as it is taken back to WHITE SPACE (battle/OmoriDefeat; client/DefeatClient poses the
 * players' models by these, as client/FollowUpMotion says how): taken where it fell ({@link Taken}), and falling into the
 * void ({@link #fall}). Nothing of Minecraft's is in here: only numbers (tools/FollowUpPreview draws these too).
 * <p>
 * Made as the follow-ups' motions are (client/FollowUpMotion: the user's "muy detallado y fluido"): key poses of the whole
 * body gone through by a spline, each thing in its own time (what is heavy first, what hangs from it after), nothing
 * stopped at but where it rests. And what touches something stays on it: its feet where they stood as its knees go
 * forward and down ({@link #stand}), its hands where they came down on the floor while its back heaves over them, its
 * hand on its thigh ({@link #reach}: an arm worked out from where its hand is to be).
 */
public final class DefeatMotion {

    private static final float PI = (float) Math.PI, HALF_PI = PI / 2;

    private DefeatMotion() {
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private static float acos(float a) {
        return (float) Math.acos(Math.max(-1, Math.min(1, a)));
    }

    // ---------------------------------------------------------------- where its body is

    /** Its chest's turn about its hips. */
    private static Quaternionf chest(float[] v) {
        return new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
    }

    /**
     * From the model's own space (pixels: x to its left, y down, its neck at none as it stands, z back) to pixels from
     * where it stands (to its left, up, forward): the whole of it moved, turned and tipped as that pose says (as
     * client/FollowUpClient draws it).
     */
    static Matrix4f placed(float[] v) {
        return new Matrix4f().translate(v[ROOT_X] * 16, (v[ROOT_Y] - drop(v)) * 16, v[ROOT_Z] * 16).rotateY(v[ROOT_YAW]).rotateX(v[ROOT_PITCH])
                .translate(0, 24, 0).scale(1, -1, -1);
    }

    /**
     * That pose stood on the floor, as much as it says it is ({@link FollowUpMotion#GROUND}; none of that left in it
     * after): its hips let down (or up) until the leg that reaches lowest is on it, and all of it forward until its feet
     * are where it stood. So a body going down onto its knees keeps its feet where they were, its knees going forward and
     * down, its shins laid flat behind them; its hips as high as its legs, so bent, hold them at every moment between two
     * of its poses, not only at them.
     * <p>
     * (FollowUpMotion's own letting down, {@link FollowUpMotion#drop}, takes a leg for a line and a foot for its end:
     * on its knees a shin lies flat, and what is on the floor is its side, two pixels under that line.)
     */
    public static void stand(float[] v) {
        float much = v[GROUND];
        v[GROUND] = 0;
        if (much <= 0) {
            return;
        }
        // (Tipped forward, all of it: its legs that much further back, as the world has them; its hips 12 pixels up its body.)
        float tip = v[ROOT_PITCH];
        float rThigh = v[R_LEG_PITCH] + tip, rShin = rThigh + v[R_KNEE], lThigh = v[L_LEG_PITCH] + tip, lShin = lThigh + v[L_KNEE];
        float under = Math.max(under(rThigh, rShin) * cos(v[R_LEG_ROLL]), under(lThigh, lShin) * cos(v[L_LEG_ROLL]));
        float behind = (6 * sin(rThigh) + 6 * sin(rShin) + 6 * sin(lThigh) + 6 * sin(lShin)) / 2;
        v[ROOT_Y] += much * (under - 12 * cos(tip)) / 16;
        v[ROOT_Z] += much * (behind - 12 * sin(tip)) / 16;
    }

    /**
     * How far under its hip a leg reaches (pixels), its thigh and its shin so far back from straight down: its thigh, then
     * its shin and that's thickness (two pixels each side of its middle: the corner of its foot's end; of a shin lying
     * flat, or turned up behind it, its side by its knee).
     */
    private static float under(float thigh, float shin) {
        return 6 * cos(thigh) + Math.max(0, 6 * cos(shin)) + 2 * Math.abs(sin(shin));
    }

    /** Where a shoulder is in the model's own space (pixels). */
    private static Vector3f shoulder(float[] v, boolean left) {
        return chest(v).transform(new Vector3f(left ? 5 : -5, -10, 0)).add(0, 12, 0);
    }

    /** An arm's turn in the model's own space. */
    private static Quaternionf arm(float[] v, boolean left) {
        int at = left ? L_ARM_PITCH : R_ARM_PITCH;
        return chest(v).mul(new Quaternionf().rotationZYX(v[at + 2], v[at + 1], v[at])).rotateY(v[left ? L_ARM_SPIN : R_ARM_SPIN]);
    }

    /**
     * Where the end of a hand is in that pose (pixels from where it stands: to its left, up, forward): its arm ten pixels
     * from its shoulder's joint, bent at its elbow four pixels down it (client/BentLimbs); a slim arm's middle half a
     * pixel out from that joint.
     */
    public static Vector3f hand(float[] v, boolean left) {
        float bend = v[left ? L_ELBOW : R_ELBOW];
        Vector3f end = arm(v, left).transform(new Vector3f(left ? 0.5F : -0.5F, 4 + 6 * cos(bend), -6 * sin(bend)));
        return placed(v).transformPosition(end.add(shoulder(v, left)));
    }

    /** Where its hips are in that pose (pixels from where it stands: to its left, up, forward). */
    public static Vector3f hips(float[] v) {
        return placed(v).transformPosition(new Vector3f(0, 12, 0));
    }

    /** Where the top of its head is in that pose (pixels from where it stands: to its left, up, forward): eight pixels up its head from its neck. */
    public static Vector3f crown(float[] v) {
        Vector3f neck = chest(v).transform(new Vector3f(0, -12, 0)).add(0, 12, 0);
        return placed(v).transformPosition(new Quaternionf().rotationZYX(v[HEAD_ROLL], v[HEAD_YAW], v[HEAD_PITCH]).transform(new Vector3f(0, -8, 0)).add(neck));
    }

    /** The way a forearm goes in that pose, from its elbow to its hand (to its left, up, forward). */
    public static Vector3f forearm(float[] v, boolean left) {
        float bend = v[left ? L_ELBOW : R_ELBOW];
        return placed(v).transformDirection(arm(v, left).transform(new Vector3f(0, cos(bend), -sin(bend)))).normalize();
    }

    /**
     * That pose's arm turned, and its elbow bent, until the end of its hand is at {@code to} (pixels from where it
     * stands: to its left, up, forward), or as near it as an arm reaches; its elbow out behind it, a little to its side;
     * {@code much} of the way there from how the pose had it.
     * <p>
     * Worked out at once, not looked for (client/MementoMotion's own way steps towards it from how the arm is, which is
     * for a pose made once): an upper arm of four pixels and a forearm of six, and how far its hand is from its shoulder,
     * say how much its elbow bends and how far its upper arm is off the line to its hand; which way that line goes, the
     * rest. The same answer from one moment to the next, so a hand put on the floor stays there, still, while the body
     * over it moves.
     */
    static void reach(float[] v, boolean left, Vector3f to, float much) {
        if (much <= 0) {
            return;
        }
        int at = left ? L_ARM_PITCH : R_ARM_PITCH, spin = left ? L_ARM_SPIN : R_ARM_SPIN;
        float side = left ? 1 : -1;
        Quaternionf chest = chest(v);
        Vector3f shoulder = shoulder(v, left), target = placed(v).invert().transformPosition(new Vector3f(to));
        Quaternionf turn = new Quaternionf();
        Vector3f off = new Vector3f();
        float bend = 0;
        // (Its hand's middle is half a pixel to the side of its arm's own line: allowed for, a few times over.)
        for (int pass = 0; pass < 3; pass++) {
            Vector3f way = new Vector3f(target).sub(off).sub(shoulder);
            float far = Math.max(2.4F, Math.min(9.96F, way.length()));
            way.normalize();
            bend = PI - acos((16 + 36 - far * far) / 48);
            float lean = acos((16 + far * far - 36) / (8 * far));
            // Where its elbow sticks out to, as nearly as a line square to its arm's way can: back, a little out and up.
            Vector3f out = new Vector3f(0.4F * side, -0.15F, 1);
            out.sub(new Vector3f(way).mul(out.dot(way)));
            if (out.lengthSquared() < 1e-4F) {
                out.set(side, 0, 0).sub(new Vector3f(way).mul(side * way.x));
            }
            out.normalize();
            // (In its arm's own space its hand is down its arm and forward of it by that lean, its elbow out behind that
            // line: those two, and what is square to both, onto where they are to be.)
            Matrix3f world = new Matrix3f(new Vector3f(way).cross(out), way, out);
            Matrix3f own = new Matrix3f(new Vector3f(1, 0, 0), new Vector3f(0, cos(lean), -sin(lean)), new Vector3f(0, sin(lean), cos(lean)));
            turn.setFromNormalized(world.mul(own.transpose()));
            off = turn.transform(new Vector3f(0.5F * side, 0, 0));
        }
        Quaternionf was = new Quaternionf().rotationZYX(v[at + 2], v[at + 1], v[at]).rotateY(v[spin]);
        Vector3f angles = angles(was.slerp(chest.conjugate().mul(turn), Math.min(1, much)));
        v[at] = angles.x;
        v[at + 1] = angles.y;
        v[at + 2] = angles.z;
        v[at + 3] += (bend - v[at + 3]) * Math.min(1, much);
        v[spin] = 0;
    }

    /** The turns about x, y and z that a model's part takes (z, then y, then x) to be turned as {@code q} (as client/FollowUpClient has it). */
    private static Vector3f angles(Quaternionf q) {
        Matrix3f m = new Matrix3f().set(q);
        float y = (float) Math.asin(Math.max(-1, Math.min(1, -m.m02)));
        return new Vector3f((float) Math.atan2(m.m12, m.m22), y, (float) Math.atan2(m.m01, m.m00));
    }

    /**
     * Those turns (about x, y and z, from {@code at}) said the way nearest to {@code like}'s: whole turns more or less, or
     * the other way of saying the same (the same turn can be said in more ways than one, and a spline goes from one saying
     * to the next by its numbers).
     */
    private static void alike(float[] v, float[] like, int at) {
        float[] other = {v[at] + PI, PI - v[at + 1], v[at + 2] + PI};
        float[] best = null;
        float least = Float.MAX_VALUE;
        for (float[] said : new float[][]{{v[at], v[at + 1], v[at + 2]}, other}) {
            float off = 0;
            for (int i = 0; i < 3; i++) {
                said[i] += 2 * PI * Math.round((like[at + i] - said[i]) / (2 * PI));
                off += Math.abs(said[i] - like[at + i]);
            }
            if (off < least) {
                least = off;
                best = said;
            }
        }
        System.arraycopy(best, 0, v, at, 3);
    }

    /**
     * Where the red hand has the left hand of a pose stood on the floor: before its face, at the red arm's height, straight
     * on from its shoulder as far as an arm {@code far} pixels long gets there.
     */
    private static Vector3f heldAt(float[] stood, float far) {
        Vector3f from = placed(stood).transformPosition(shoulder(stood, true));
        float across = HELD_LEFT - from.x, up = HELD_UP - from.y;
        return new Vector3f(HELD_LEFT, HELD_UP, from.z + (float) Math.sqrt(Math.max(1, far * far - across * across - up * up)));
    }

    /** A key pose's left arm out to where the red hand has its hand ({@link #heldAt}); its turns said as near to {@code like}'s as can be. */
    private static Pose holding(Pose pose, float far, Pose like) {
        float[] stood = pose.v.clone();
        stand(stood);
        reach(stood, true, heldAt(stood, far), 1);
        System.arraycopy(stood, L_ARM_PITCH, pose.v, L_ARM_PITCH, 4);
        pose.v[L_ARM_SPIN] = 0;
        alike(pose.v, like.v, L_ARM_PITCH);
        return pose;
    }

    /** A point on the front of a thigh, {@code along} pixels down it from its hip (pixels from where it stands): where a hand rests on it. */
    private static Vector3f onThigh(float[] v, boolean left, float along) {
        int at = left ? L_LEG_PITCH : R_LEG_PITCH;
        Vector3f point = new Quaternionf().rotationZYX(v[at + 2], v[at + 1], v[at]).transform(new Vector3f(left ? 0.4F : -0.4F, along, -2.45F));
        return placed(v).transformPosition(point.add(left ? 1.9F : -1.9F, 12, 0));
    }

    /** A pose's legs down on their knees, its thighs so far back from straight down (forward: negative), its shins flat on the floor behind them, a little apart. */
    private static Pose knelt(Pose pose, float right, float left) {
        float tip = pose.v[ROOT_PITCH];
        return pose.rLeg(right, 0, 0.08F, HALF_PI - right - tip).lLeg(left, 0, -0.08F, HALF_PI - left - tip);
    }

    // ---------------------------------------------------------------- taken where it fell

    /** How long a breath takes, panting (ticks), and when the first one begins: its back coming up as it settles on its hands. */
    private static final float BREATH = 18, BREATH_FROM = 12;
    /** Where its hands come down on the floor, before its knees (pixels from where it stood: to its left, up, forward). */
    private static final Vector3f FLOOR_LEFT = new Vector3f(5.7F, 0.45F, 16.1F), FLOOR_RIGHT = new Vector3f(-5.7F, 0.45F, 16.1F);
    /** When its hands are on the floor from, and how long they take to get there (ticks from the blow). */
    private static final float HANDS_DOWN = 10.6F, HANDS_COMING = 2.1F;
    /** How far down its left thigh its hand rests, sat back (pixels from its hip). */
    private static final float ON_THIGH = 3.1F;
    /** How long before the red hand comes out of its door it is half way back up off its hands (ticks): on its heels as that comes, still coming upright. */
    private static final float UP_BEFORE = 6.6F;
    /**
     * Where the red hand has its left hand (pixels from where it is: to its left, up): before its face, at the height the
     * red arm comes out of its door at; and how far from its shoulder that hand is as it reaches it (its elbow a little
     * bent yet), and yanked by it (its arm taut).
     */
    private static final float HELD_LEFT = 2.3F, HELD_UP = 15.6F, REACHED = 9.75F, TAUT = 9.9F;

    /**
     * Taken where it fell (battle/OmoriDefeat's timeline: its door opens at {@code opens}, the red hand comes out of it at
     * {@code hands} and has OMORI's at {@code grab}; ticks from the blow), the user's picture of it gone through in more
     * moments:
     * <ul>
     * <li>The blow: knocked back, its chest and its head thrown back, its arms loose.</li>
     * <li>Its legs give way: its knees fold and go forward and down (its feet stay where they stood), its arms left up
     * behind it as it drops; its knees hit the floor, its chest going on over them with all its weight, its hands out
     * before it and down at the floor it is coming to (not held out level before its face: seen in the game, that was a
     * sleepwalker for a moment).</li>
     * <li>Caught on its hands: its arms giving under it (its elbows bent deep, its head right down), pushed back up, and
     * settled on its hands and knees: its head hanging, its back heaving as it pants (tired: no trembling; its hands where
     * they came down, its elbows giving with each breath), sagging.</li>
     * <li>Its door there: its head up at it as far as a neck goes, and kept on it as it opens, its weight going back off
     * its hands; then it pushes itself back up off them onto its heels in one go (its hips back, its chest up after them,
     * its hands brought back with it: nothing of it ever forward again on the way, the user's "un pequeño movimiento hacia
     * delante y atras que hace omori al levantar la manos del suelo y ponerse de rodillas, podrias cambiar eso?"), a hand
     * on its thigh, the other let hang. (It did that as soon as its door opened, and then knelt there with nothing to do
     * until the red hand came: seen in the game, sixteen ticks of standing still. Now it is hardly up when that comes.)</li>
     * <li>The red hand out of its door: its eyes on it, still coming upright as it breathes in (it started back from it
     * and leant to it again: the rest of that movement forward and back); then its left hand out to it, there just as
     * it is (not waited for: as before); and yanked: its arm taut and
     * level at its door, its shoulder dragged round after it, its head left behind, its hips over its knees and past them;
     * tipped over, off the floor; and flown in on its face, its legs after it, kicking. As fast as it was (the user's
     * "haz mas rapido el tiron", "un 25% mas rapido"): only what of it goes when is new.</li>
     * </ul>
     * With no door (it could not be made): it stays on its hands and knees, sinking, until all is dark.
     */
    public static final class Taken {
        private final Clip door, alone;
        private final float hands, grab;
        /** How long its left hand takes to get out to the red hand (ticks: up to {@code grab}), and how long the yank that follows lasts. */
        public final float reaching, yanked;
        /** How far before where it is dragged to its left hand's end is, flown in (blocks): how far before its door that is. */
        public final float flown;

        private Taken(float opens, float hands, float grab, float reaching, float yanked) {
            this.hands = hands;
            this.grab = grab;
            this.reaching = reaching;
            this.yanked = yanked;
            Pose stood = pose();
            Pose struck = pose().torso(-0.22F, 0.08F, 0.04F).head(-0.3F, 0, 0.06F).rArm(0.3F, 0, 0.32F, 0.4F).lArm(0.22F, 0, -0.36F, 0.5F)
                    .rLeg(-0.15F, 0, 0.05F, 0.36F).lLeg(0.08F, 0, -0.05F, 0.2F);
            Pose buckling = pose().torso(0.16F, 0.04F, 0).head(-0.16F, 0, 0.03F).rArm(0.4F, 0, 0.45F, 0.6F).lArm(0.32F, 0, -0.48F, 0.7F)
                    .rLeg(-0.66F, 0, 0.06F, 1.55F).lLeg(-0.8F, 0, -0.06F, 1.8F);
            Pose knees = knelt(pose().torso(0.6F, 0, 0).head(0.3F, 0, 0).rArm(-1.25F, 0, 0.15F, 0.45F).lArm(-1.35F, 0, -0.18F, 0.5F), -0.36F, -0.5F);
            Pose caught = knelt(pose().torso(1.52F, 0, 0).head(1.95F, 0, 0).rArm(-1.6F, 0, 0.1F, 1.2F).lArm(-1.6F, 0, -0.1F, 1.2F), -0.2F, -0.26F);
            Pose pushed = knelt(pose().torso(1.33F, 0, 0).head(1.6F, 0, 0).rArm(-1.3F, 0, 0.06F, 0.2F).lArm(-1.3F, 0, -0.06F, 0.2F), -0.14F, -0.16F);
            Pose fours = knelt(pose().torso(1.37F, 0, 0).head(1.72F, 0, 0).rArm(-1.37F, 0, 0.06F, 0.5F).lArm(-1.37F, 0, -0.06F, 0.5F), -0.12F, -0.12F);
            Pose sagging = knelt(fours.copy().torso(1.42F, 0, 0).head(1.86F, 0.05F, 0), -0.1F, -0.12F);
            // Its door there: its head up at it (no further than a neck goes from a chest so far over); kept on it as it
            // opens, its weight going back a little off its hands, its hips back. (Its chest stays as far over as it was:
            // its arms are no longer than its back is high off the floor, and with its chest any higher its hands came up
            // off the floor as it looked, a pixel or two over it: measured.)
            Pose lifting = knelt(fours.copy().torso(1.38F, 0, 0).head(0.95F, 0, 0), -0.13F, -0.13F);
            Pose staring = knelt(fours.copy().torso(1.37F, 0, 0).head(0.7F, 0, 0), -0.15F, -0.15F);
            // (Its arms said as its hands on the floor have them just then: what they are let go to as they leave it, so they
            // go on from where they were. Said as on all fours, hands a pixel and more before that, they went out to there
            // first.)
            Pose stared = knelt(fours.copy().torso(1.36F, 0.03F, 0).head(0.7F, 0, 0).rArm(-1.37F, -0.05F, 0.42F, 0.18F).lArm(-1.31F, 0, -0.38F, 0.18F),
                    -0.2F, -0.22F);
            // Back up off its hands (they leave the floor), onto its heels, in one go: its hips back, its chest up after
            // them and slowing as it comes upright, its head coming up with it, its hands let go of the floor and brought
            // back under its shoulders as those go back. Nothing of it ever the other way on the way there. (It went past
            // upright and settled forward again, then started back from the red hand and leant to it again: seen in the
            // game, the user's "un pequeño movimiento hacia delante y atras que hace omori al levantar la manos del suelo
            // y ponerse de rodillas": its chest 0.42, 0.56, 0.40, 0.46 in eight ticks, its hands two pixels out before
            // where they had been on the floor as they left it.)
            Pose pushing = knelt(pose().torso(0.99F, 0.035F, 0).head(0.43F, 0, 0).rArm(-1.08F, 0, 0.09F, 0.3F).lArm(-1.09F, 0, -0.09F, 0.31F), -0.39F, -0.41F);
            Pose rising = knelt(pose().torso(0.66F, 0.045F, 0).head(0.18F, 0, 0).rArm(-0.7F, 0, 0.1F, 0.36F).lArm(-0.76F, 0.06F, -0.07F, 0.58F), -0.52F, -0.55F);
            Pose settling = knelt(pose().torso(0.515F, 0.055F, 0).head(0.08F, 0, 0).rArm(-0.5F, 0, 0.1F, 0.38F).lArm(-0.77F, 0.1F, -0.05F, 0.83F),
                    -0.585F, -0.615F);
            // On its heels, the red hand out of its door before it: its eyes on that, its left hand on its thigh, its right
            // let hang; still coming upright, slowly, as it breathes in.
            Pose ready = knelt(pose().torso(0.46F, 0.06F, 0).head(0.05F, 0, 0).rArm(-0.46F, 0, 0.1F, 0.38F).lArm(-0.75F, 0.1F, -0.05F, 0.85F), -0.6F, -0.63F);
            // Its left hand out to the red hand: its arm all but straight, level, a little in before its face; its left
            // shoulder forward with it, up off its heels a little; its right let hang, relaxed, a little bent.
            Pose reached = holding(knelt(pose().torso(0.56F, 0.26F, 0).head(0.04F, 0, 0).rArm(-0.44F, 0, 0.12F, 0.4F), -0.36F, -0.3F), REACHED, ready);
            // Yanked: its arm taut at its door; its shoulder dragged round, its chest down after it, its head left behind,
            // its hips over its knees and past them, its shins dragging.
            Pose pulled = holding(knelt(pose().turned(0, 0.16F).torso(0.92F, 0.44F, -0.06F).head(0.42F, 0.08F, 0).rArm(-0.5F, 0, 0.2F, 0.45F), 0.3F, 0.42F),
                    TAUT, reached);
            // Tipped over, coming up off the floor, its legs left behind it, straightening.
            Pose tipping = holding(pose().turned(0, 0.72F).root(0, 0.14F, 0).ground(0.45F).torso(0.4F, 0.3F, -0.04F).head(-0.1F, 0, 0)
                    .rArm(0.1F, 0, 0.25F, 0.4F).rLeg(0.5F, 0, 0.08F, 0.9F).lLeg(0.75F, 0, -0.08F, 0.7F), TAUT, pulled);
            // Flown in on its face, its back arched, its eyes on its door, its right arm swept back along it, its legs after
            // it, kicking: one, then the other.
            Pose flying = holding(pose().turned(0, 1.3F).root(0, 0.5F, 0).ground(0).torso(-0.2F, 0.16F, 0).head(-0.75F, 0, 0)
                    .rArm(0.5F, 0, 0.24F, 0.35F).rLeg(0.3F, 0, 0.06F, 0.65F).lLeg(-0.02F, 0, -0.06F, 0.25F), TAUT, tipping);
            Pose flew = holding(pose().turned(0, 1.38F).root(0, 0.5F, 0).ground(0).torso(-0.24F, 0.08F, 0).head(-0.79F, 0, 0)
                    .rArm(0.62F, 0, 0.2F, 0.3F).rLeg(0, 0, 0.06F, 0.3F).lLeg(0.32F, 0, -0.06F, 0.7F), TAUT, flying);
            float length = grab + yanked + 2;
            door = new Maker().rest(0, stood).pass(2.2F, struck).pass(5.2F, buckling).pass(8, knees).pass(HANDS_DOWN, caught).pass(13, pushed)
                    .rest(15.5F, fours).rest(22.5F, sagging).pass(opens - 3.5F, lifting).rest(opens + 1.5F, staring).rest(hands - UP_BEFORE - 3.2F, stared)
                    .pass(hands - UP_BEFORE, pushing).pass(hands - UP_BEFORE + 2.8F, rising).pass(hands - UP_BEFORE + 6.2F, settling)
                    .rest(grab - reaching, ready).rest(grab, reached)
                    .pass(grab + yanked * 0.2F, pulled).pass(grab + yanked * 0.4F, tipping).pass(grab + yanked * 0.65F, flying).rest(grab + yanked, flew)
                    .clip(length, 0, 0, false, false);
            // No door: on its hands and knees to the end, sinking lower, its head hanging further.
            Pose sunk = knelt(fours.copy().torso(1.45F, 0, 0).head(1.95F, 0.08F, 0), -0.08F, -0.1F);
            Pose spent = knelt(fours.copy().torso(1.48F, 0, 0).head(2.05F, 0.1F, 0), -0.06F, -0.08F);
            alone = new Maker().rest(0, stood).pass(2.2F, struck).pass(5.2F, buckling).pass(8, knees).pass(HANDS_DOWN, caught).pass(13, pushed)
                    .rest(15.5F, fours).rest(26, sagging).rest(46, sunk).rest(length + 10, spent).clip(length + 10, 0, 0, false, false);
            float[] last = new float[FollowUpMotion.CHANNELS];
            sample(grab + yanked, true, last);
            flown = hand(last, true).z / 16;
        }

        /**
         * Its pose {@code t} ticks from the blow, with its door coming or without: stood on the floor ({@link #stand}:
         * nothing more to let it down by), its hands where they are held.
         */
        public void sample(float t, boolean hasDoor, float[] v) {
            (hasDoor ? door : alone).sample(t, v);
            // Panting (tired; no trembling): in quicker than out, its back up as it breathes in, its head nodding after it;
            // none as it goes down, nor once it reaches out.
            float much = ease((t - 11) / 4) * (hasDoor ? 1 - ease((t - (grab - reaching)) / reaching) : 1);
            if (much > 0) {
                float phase = (t - BREATH_FROM) * 2 * PI / BREATH;
                float breath = sin(phase) + 0.3F * sin(2 * phase), after = sin(phase - 0.9F) + 0.3F * sin(2 * (phase - 0.9F));
                // (On its hands and knees: its chest far over; sat back: all but upright.)
                float fours = Math.max(0, Math.min(1, (v[TORSO_PITCH] - 0.6F) / 0.6F));
                v[TORSO_PITCH] -= much * (0.055F * fours + 0.07F * (1 - fours)) * breath;
                v[HEAD_PITCH] += much * (0.05F * fours - 0.025F * (1 - fours)) * after;
                // (Its right arm hangs on straight down as its chest moves over it, swinging a little after it.)
                v[R_ARM_PITCH] += much * (1 - fours) * (0.06F * breath - 0.025F * after);
                v[R_ELBOW] += much * (1 - fours) * 0.04F * after;
            }
            stand(v);
            // Its hands on the floor: from as it catches itself on them until it pushes itself back up off them.
            float floor = ease((t - (HANDS_DOWN - HANDS_COMING)) / HANDS_COMING) * (hasDoor ? 1 - ease((t - (hands - UP_BEFORE - 3)) / 2.2F) : 1);
            reach(v, true, FLOOR_LEFT, floor);
            reach(v, false, FLOOR_RIGHT, floor);
            if (hasDoor) {
                // Its left hand on its thigh, sat back, until it goes out to the red hand.
                float rests = ease((t - (hands - UP_BEFORE + 1.5F)) / 3.5F) * (1 - ease((t - (grab - reaching)) / (reaching * 0.42F)));
                if (rests > 0) {
                    reach(v, true, onThigh(v, true, ON_THIGH), rests);
                }
                // (Its elbow bending on its hand's way up to the red hand, straight again as it gets there.)
                float out = ease((t - (grab - reaching)) / reaching);
                v[L_ELBOW] += t < grab ? 0.5F * sin(out * PI) : 0;
                // In the red hand: its hand goes where that takes it, level and straight at its door, its arm pulled taut at
                // once; the rest of it comes after its shoulder as it may.
                if (t >= grab) {
                    reach(v, true, heldAt(v, REACHED + (TAUT - REACHED) * Math.min(1, t - grab)), 1);
                }
            }
        }
    }

    /** OMORI taken where it fell, by that timeline ({@link Taken}). */
    public static Taken taken(float opens, float hands, float grab, float reaching, float yanked) {
        return new Taken(opens, hands, grab, reaching, yanked);
    }

    // ---------------------------------------------------------------- falling into the void

    /** How long its arms take to go up (ticks), its door {@code fallIn} ticks under it: at once, sooner for a door so near. */
    public static float raiseTicks(float fallIn) {
        return Math.min(6, Math.max(2, fallIn / 2));
    }

    /** How its arms go up, over six ticks (gone through faster for a door nearer than that), and what it comes to rest in. */
    private static final Clip RAISE = raise();
    private static final float RAISED = 6.5F;

    /**
     * Falling, as the user has it: both arms up in the air, close by its head but never in it (out from its sides only so
     * far: 0.28 about z; client/DefeatClient's test holds it to between 0.22 and 0.36), a little bent at the elbows; its
     * legs held ready to land, its knees a little bent, one a little before the other; looking down at the door it falls
     * into; its chest straight.
     */
    private static Pose falling() {
        return pose().ground(0).head(0.6F, 0, 0).rArm(-PI + 0.3F, 0, -0.28F, 0.24F).lArm(-PI + 0.3F, 0, 0.28F, 0.24F)
                .rLeg(-0.3F, 0, 0.14F, 0.6F).lLeg(0.12F, 0, -0.14F, 0.42F);
    }

    private static Clip raise() {
        // Its arms thrown up before it, its right a little before its left: its upper arms first, its forearms left behind
        // (its elbows bent), then straightening past where they stay and back; its chest arched back a little as they go
        // up, straight again; its head down at its door after them; its legs drawn up last, a little too far, and back.
        Pose thrown = pose().ground(0).torso(-0.07F, 0, 0).head(0.12F, 0, 0).rArm(-1.55F, 0, 0.02F, 1.0F).lArm(-1.1F, 0, -0.08F, 0.9F)
                .rLeg(-0.08F, 0, 0.05F, 0.25F).lLeg(0.03F, 0, -0.04F, 0.12F);
        Pose up = pose().ground(0).torso(-0.05F, 0, 0).head(0.45F, 0, 0).rArm(-PI + 0.18F, 0, -0.27F, 0.08F).lArm(-2.6F, 0, 0.2F, 0.5F)
                .rLeg(-0.38F, 0, 0.12F, 0.78F).lLeg(0.14F, 0, -0.1F, 0.5F);
        return new Maker().rest(0, pose().ground(0)).pass(2, thrown).pass(4.3F, up).rest(RAISED, falling()).clip(RAISED, 0, 0, false, false);
    }

    /**
     * Falling into the void, {@code t} ticks in, its door {@code fallIn} ticks under it: its arms thrown up
     * ({@link #raise}) and kept there ({@link #falling}); all of it moving a little in the air rushing past, each thing
     * its own way and slowly (the user's "ligeros movimientos simulando la caida": its arms never waved about, its legs
     * never kicking), with now and then a quicker, smaller buffet of its forearms; and braced as its door comes up at it:
     * its knees drawn up a little more to take the landing that never comes, its head down. Its chest straight once its
     * arms are up, all of it in one piece (client/DefeatClient turns the whole of it a little as it falls).
     */
    public static void fall(float t, float fallIn, float[] v) {
        fall(t, fallIn, fallIn, v);
    }

    /**
     * The same, braced by when it gets to its door as whoever looks has it falling ({@code lands}, ticks in:
     * client/DefeatClient.fallsIn), its arms up as fast as the server's own word of that asks ({@code fallIn}: that one
     * never changes on the way down).
     */
    public static void fall(float t, float fallIn, float lands, float[] v) {
        float raise = raiseTicks(fallIn);
        RAISE.sample(Math.min(RAISED, t * 6 / raise), v);
        float much = ease(t / raise);
        float right = sin(t * 0.35F), left = sin(t * 0.4F + 2), drift = sin(t * 0.25F + 1), legs = sin(t * 0.3F);
        float gust = sin(t * 1.15F + 0.4F) * (0.5F + 0.5F * sin(t * 0.19F)), other = sin(t * 1.37F + 2.1F) * (0.5F + 0.5F * sin(t * 0.23F + 1.2F));
        v[R_ARM_PITCH] += much * (0.06F * right + 0.02F * gust);
        v[L_ARM_PITCH] += much * (0.06F * left + 0.02F * other);
        v[R_ARM_ROLL] -= much * (0.04F * left + 0.012F * other);
        v[L_ARM_ROLL] += much * (0.04F * right + 0.012F * gust);
        v[R_ELBOW] += much * (-0.07F * right + 0.035F * other);
        v[L_ELBOW] += much * (-0.07F * left + 0.035F * gust);
        v[R_LEG_PITCH] += much * 0.08F * legs;
        v[R_KNEE] += much * 0.12F * legs;
        v[L_LEG_PITCH] -= much * 0.08F * legs;
        v[L_KNEE] -= much * 0.1F * legs;
        v[R_LEG_ROLL] += much * 0.03F * drift;
        v[L_LEG_ROLL] += much * 0.03F * drift;
        v[HEAD_PITCH] += much * 0.05F * drift;
        float braced = ease((t - (lands - 4.5F)) / 3.5F);
        v[R_LEG_PITCH] -= 0.14F * braced;
        v[L_LEG_PITCH] -= 0.2F * braced;
        v[R_KNEE] += 0.3F * braced;
        v[L_KNEE] += 0.3F * braced;
        v[R_ELBOW] += 0.14F * braced;
        v[L_ELBOW] += 0.14F * braced;
        v[HEAD_PITCH] += 0.12F * braced;
    }
}
