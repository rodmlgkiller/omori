package com.omori.omorimod.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The motions of OMORI's follow-ups (followup/FollowUps; client/FollowUpClient poses the player's model by them), and
 * of OMORI as THE ABYSS's red sphere bursts before it and is drawn into it ({@link #absorb}): each a clip of key poses of
 * the whole body, gone through smoothly.
 * <p>
 * Made as game animation is (the user's: "muy detallado y fluido"; Thomas and Johnston's principles as games use them,
 * and how the players' attack animations of the combat mods are keyed): every cut has its anticipation (the body coiled
 * away, the arm drawn back, the weight on the back leg), its contact (passed through at full speed, never stopped at)
 * and its follow-through (held a moment, the pose read), then a recovery; the body drives the arm (its hips and chest
 * turn first, the arm after, the head and the other arm last: {@link #LEAD}); what moves goes in arcs, starting and
 * ending slowly (a spline through the keys, at rest only where a key says so); the poses pushed past what would be
 * natural, the whole of it in them: chest turned and leaning, elbows and knees bending (client/BentLimbs), a stride, a
 * lunge, the hips lower as the legs fold.
 * <p>
 * Nothing of Minecraft's is in here: only numbers (tools/FollowUpPreview draws these same clips, to work on them).
 * Angles in radians, as the player's model has them (a limb's pitch: forward is negative; its yaw and roll as its
 * parts'; a chest's yaw: positive, its right shoulder back); the body's own place in blocks (left, up, forward).
 * <p>
 * Its cuts are made with its knife's edge ({@link #edgeAlong}): its knife cocked in its fist, out along its forearm, and
 * its arm turned about itself so that the edge goes first, whichever way its arm swings.
 */
public final class FollowUpMotion {

    /** What a pose says, in this order. */
    public static final int ROOT_X = 0, ROOT_Y = 1, ROOT_Z = 2, ROOT_YAW = 3, ROOT_PITCH = 4, TORSO_PITCH = 5, TORSO_YAW = 6, TORSO_ROLL = 7,
            HEAD_PITCH = 8, HEAD_YAW = 9, HEAD_ROLL = 10, R_ARM_PITCH = 11, R_ARM_YAW = 12, R_ARM_ROLL = 13, R_ELBOW = 14,
            L_ARM_PITCH = 15, L_ARM_YAW = 16, L_ARM_ROLL = 17, L_ELBOW = 18, R_LEG_PITCH = 19, R_LEG_YAW = 20, R_LEG_ROLL = 21, R_KNEE = 22,
            L_LEG_PITCH = 23, L_LEG_YAW = 24, L_LEG_ROLL = 25, L_KNEE = 26, GROUND = 27, R_ARM_SPIN = 28, L_ARM_SPIN = 29, R_WRIST = 30,
            R_FLIP = 31, R_TWIST = 32, CHANNELS = 33;
    /**
     * How far a head goes from the chest it stands on (radians): back (its face up), forward (its chin down), round to
     * either side, tilted to either shoulder. About what a neck does: half of a right angle at most, a little more round.
     * client/FollowUpClient#posed keeps a posed model's head within them, wherever its player looks (the user's: "limita
     * como se mueve la cabeza de omori ya que por el angulo mirar hacia en frente hace que incline la cabeza por encima
     * de lo que es fisicamente possible").
     */
    public static final float NECK_BACK = 0.55F, NECK_FORWARD = 0.8F, NECK_ROUND = 1.3F, NECK_TILT = 0.4F;

    /** A pose's own head kept within that of its chest: as the game shows it, its player looking straight on (tools/FollowUpPreview). */
    public static void neck(float[] v) {
        v[HEAD_PITCH] = Math.max(v[TORSO_PITCH] - NECK_BACK, Math.min(v[TORSO_PITCH] + NECK_FORWARD, v[HEAD_PITCH]));
        v[HEAD_YAW] = Math.max(v[TORSO_YAW] - NECK_ROUND, Math.min(v[TORSO_YAW] + NECK_ROUND, v[HEAD_YAW]));
        v[HEAD_ROLL] = Math.max(v[TORSO_ROLL] - NECK_TILT, Math.min(v[TORSO_ROLL] + NECK_TILT, v[HEAD_ROLL]));
    }

    /**
     * How far ahead of the clip's own time each thing is (ticks), in a clip that overlaps: the chest and the legs first,
     * the knife arm as said, the head and the other arm dragging after.
     */
    private static final float[] LEAD = new float[CHANNELS];

    static {
        for (int c = TORSO_PITCH; c <= TORSO_ROLL; c++) {
            LEAD[c] = 0.5F;
        }
        for (int c = R_LEG_PITCH; c <= L_KNEE; c++) {
            LEAD[c] = 0.3F;
        }
        for (int c = HEAD_PITCH; c <= HEAD_ROLL; c++) {
            LEAD[c] = -0.4F;
        }
        for (int c = L_ARM_PITCH; c <= L_ELBOW; c++) {
            LEAD[c] = -0.45F;
        }
    }

    private FollowUpMotion() {
    }

    /** A pose of the whole body. */
    public static final class Pose {
        final float[] v = new float[CHANNELS];

        Pose() {
            v[GROUND] = 1;
        }

        /** Where the whole of it is from where it stands: to its left, up, forward (blocks). */
        Pose root(float left, float up, float forward) {
            v[ROOT_X] = left;
            v[ROOT_Y] = up;
            v[ROOT_Z] = forward;
            return this;
        }

        /** The whole of it turned about itself (to its left), and tipped over its feet (forward; back: negative). */
        Pose turned(float yaw, float pitch) {
            v[ROOT_YAW] = yaw;
            v[ROOT_PITCH] = pitch;
            return this;
        }

        /** How much its hips are let down for its legs' folding, its feet kept on the floor (1; 0: not at all, in the air or lying). */
        Pose ground(float much) {
            v[GROUND] = much;
            return this;
        }

        /** Its chest about its hips: leaning forward, turned (its right shoulder back), bent to its side. */
        Pose torso(float pitch, float yaw, float roll) {
            v[TORSO_PITCH] = pitch;
            v[TORSO_YAW] = yaw;
            v[TORSO_ROLL] = roll;
            return this;
        }

        /**
         * Its head, more than where it looks: turned from how the game has it, not from its chest (a chest leaning forward
         * and a head up by as much is a head folded back onto its shoulders); client/FollowUpClient#posed keeps it within
         * what a neck does from its chest all the same.
         */
        Pose head(float pitch, float yaw, float roll) {
            v[HEAD_PITCH] = pitch;
            v[HEAD_YAW] = yaw;
            v[HEAD_ROLL] = roll;
            return this;
        }

        /** Its right arm from its shoulder (in its chest's own way), and how much its elbow bends. */
        Pose rArm(float pitch, float yaw, float roll, float elbow) {
            v[R_ARM_PITCH] = pitch;
            v[R_ARM_YAW] = yaw;
            v[R_ARM_ROLL] = roll;
            v[R_ELBOW] = elbow;
            return this;
        }

        Pose lArm(float pitch, float yaw, float roll, float elbow) {
            v[L_ARM_PITCH] = pitch;
            v[L_ARM_YAW] = yaw;
            v[L_ARM_ROLL] = roll;
            v[L_ELBOW] = elbow;
            return this;
        }

        /** Its right leg from its hip, and how much its knee bends. */
        Pose rLeg(float pitch, float yaw, float roll, float knee) {
            v[R_LEG_PITCH] = pitch;
            v[R_LEG_YAW] = yaw;
            v[R_LEG_ROLL] = roll;
            v[R_KNEE] = knee;
            return this;
        }

        Pose lLeg(float pitch, float yaw, float roll, float knee) {
            v[L_LEG_PITCH] = pitch;
            v[L_LEG_YAW] = yaw;
            v[L_LEG_ROLL] = roll;
            v[L_KNEE] = knee;
            return this;
        }

        /**
         * Its knife arm turned about itself (its own length): what its knife, which stands out of its fist across its
         * arm, points along. None: up, its arm out before it; negative: over towards its left; positive: out to its right.
         * (A cut is made with the blade across the way it goes: that is what this is for.)
         */
        Pose spin(float right) {
            v[R_ARM_SPIN] = right;
            return this;
        }

        /**
         * Its knife turned in its fist ({@link #edgeAlong}), about where it holds it, from across its arm (none) towards
         * its arm's own length (a quarter turn: straight out along it, its edge to the back of its forearm).
         */
        Pose wrist(float cocked) {
            v[R_WRIST] = cocked;
            return this;
        }

        /**
         * Its knife turned over about its own length in its fist (none: as it holds it, its edge down its arm; half a turn:
         * its edge the other way). What a knife held the other way round needs (its wrist past half a turn: out of the
         * bottom of its fist and back along its forearm) to have its edge out, away from its arm, and its back along it:
         * as it is, turned in its fist alone, its edge comes to lie against its own forearm.
         */
        Pose flip(float turned) {
            v[R_FLIP] = turned;
            return this;
        }

        /**
         * Its knife turned about its forearm's own length, fist and all (none: as it holds it, its blade in the plane its
         * arm bends in): which side of its fist its blade comes out of. A fist has no say in that as the game draws an arm
         * (a square post, the same from each side), and an arm bent up beside its head has its knife, out of the bottom of
         * its fist, pointing along its own upper arm: out to its side. A quarter turn: out of its fist's inner side
         * instead, which is what looks ahead there ({@link #inFist}).
         */
        Pose twist(float turned) {
            v[R_TWIST] = turned;
            return this;
        }

        Pose copy() {
            Pose p = new Pose();
            System.arraycopy(v, 0, p.v, 0, CHANNELS);
            return p;
        }

        /** This pose, {@code k} of the way to that one. */
        Pose towards(Pose other, float k) {
            Pose p = new Pose();
            for (int c = 0; c < CHANNELS; c++) {
                p.v[c] = v[c] + (other.v[c] - v[c]) * k;
            }
            return p;
        }
    }

    public static Pose pose() {
        return new Pose();
    }

    /**
     * Key poses at their ticks, gone through by a spline (each thing its own curve through its keys' values; at a key that
     * is a rest, and wherever its values turn back, level: it slows into it and out of it; else passed at speed).
     */
    public static final class Clip {
        private final float[] times;
        private final float[][] values, slopes;
        /** How long it lasts (ticks); how long it takes to come in from how it stood and to go back out to it. */
        public final float length, in, out;
        /** Whether its things lead and drag ({@link #LEAD}); whether its legs give way to its walking. */
        public final boolean overlaps, walks;
        /**
         * Its blows (ticks): at each, all of it stops dead for a moment as it lands (the last one, longer), then makes the
         * time up over the next ticks. What makes a blow felt (a game's hit stop): it never slows into it.
         */
        private float[] blows = new float[0];
        private float stop, lastStop;
        private static final float CATCH_UP = 1.6F;

        /** Its blows, and how long it stops at each (the last one: {@code lastStop}). */
        Clip blows(float[] at, float stop, float lastStop) {
            this.blows = at;
            this.stop = stop;
            this.lastStop = lastStop;
            return this;
        }

        /** When its blows land (ticks). */
        public float[] blows() {
            return blows;
        }

        /** Where in its keys it is {@code t} ticks in: the same, but stopped at each blow, and catching up after. */
        private float warped(float t) {
            for (int i = blows.length - 1; i >= 0; i--) {
                float since = t - blows[i], held = i == blows.length - 1 ? lastStop : stop;
                if (since <= 0) {
                    continue;
                }
                if (since < held) {
                    return blows[i];
                }
                // (No longer than to the blow after it.)
                float over = Math.min(CATCH_UP, (i + 1 < blows.length ? blows[i + 1] - blows[i] : 99) - held - 0.05F);
                return over <= 0 || since >= held + over ? t : blows[i] + (since - held) * (over + held) / over;
            }
            return t;
        }

        private Clip(List<Float> at, List<Pose> poses, List<Boolean> rests, float length, float in, float out, boolean overlaps, boolean walks) {
            int n = at.size();
            times = new float[n];
            values = new float[n][];
            slopes = new float[n][CHANNELS];
            for (int i = 0; i < n; i++) {
                times[i] = at.get(i);
                values[i] = poses.get(i).v;
            }
            for (int i = 1; i < n - 1; i++) {
                if (rests.get(i)) {
                    continue;
                }
                for (int c = 0; c < CHANNELS; c++) {
                    float before = values[i][c] - values[i - 1][c], after = values[i + 1][c] - values[i][c];
                    slopes[i][c] = before * after <= 0 ? 0 : (values[i + 1][c] - values[i - 1][c]) / (times[i + 1] - times[i - 1]);
                }
            }
            this.length = length;
            this.in = in;
            this.out = out;
            this.overlaps = overlaps;
            this.walks = walks;
        }

        /** The pose {@code t} ticks in. */
        public void sample(float t, float[] into) {
            t = warped(t);
            for (int c = 0; c < CHANNELS; c++) {
                into[c] = at(c, t + (overlaps ? LEAD[c] : 0));
            }
            for (int c : new int[]{R_ELBOW, L_ELBOW, R_KNEE, L_KNEE}) {
                into[c] = Math.max(0, into[c]);
            }
        }

        private float at(int c, float t) {
            int n = times.length;
            if (t <= times[0]) {
                return values[0][c];
            }
            if (t >= times[n - 1]) {
                return values[n - 1][c];
            }
            int i = 0;
            while (t > times[i + 1]) {
                i++;
            }
            float h = times[i + 1] - times[i], s = (t - times[i]) / h, s2 = s * s, s3 = s2 * s;
            return (2 * s3 - 3 * s2 + 1) * values[i][c] + (s3 - 2 * s2 + s) * h * slopes[i][c]
                    + (-2 * s3 + 3 * s2) * values[i + 1][c] + (s3 - s2) * h * slopes[i + 1][c];
        }

        /** How much of it shows {@code t} ticks in (0 to 1): coming in from how it stood, going back out to it at its end. */
        public float weight(float t) {
            float a = in <= 0 ? 1 : ease(t / in), b = out <= 0 ? 1 : ease((length - t) / out);
            return t < 0 || t > length ? 0 : a * b;
        }
    }

    /** A clip being made: its keys in turn. */
    public static final class Maker {
        private final List<Float> at = new ArrayList<>();
        private final List<Pose> poses = new ArrayList<>();
        private final List<Boolean> rests = new ArrayList<>();

        /** A key passed through at speed. */
        Maker pass(float tick, Pose pose) {
            return key(tick, pose, false);
        }

        /** A key it comes to rest at: slowed into, and out of. */
        Maker rest(float tick, Pose pose) {
            return key(tick, pose, true);
        }

        private Maker key(float tick, Pose pose, boolean rest) {
            if (!at.isEmpty() && tick <= at.get(at.size() - 1)) {
                throw new IllegalArgumentException("keys out of order at " + tick);
            }
            at.add(tick);
            poses.add(pose);
            rests.add(rest);
            return this;
        }

        Clip clip(float length, float in, float out, boolean overlaps, boolean walks) {
            return new Clip(at, poses, rests, length, in, out, overlaps, walks);
        }
    }

    public static float ease(float x) {
        float t = Math.max(0, Math.min(1, x));
        return t * t * (3 - 2 * t);
    }

    /**
     * How far its hips come down for its legs as that pose has them (blocks): until the foot that reaches lower is on the
     * floor (a thigh and a shin of 6 pixels each, by how they are turned).
     */
    public static float drop(float[] v) {
        float right = reach(v[R_LEG_PITCH], v[R_LEG_ROLL], v[R_KNEE]), left = reach(v[L_LEG_PITCH], v[L_LEG_ROLL], v[L_KNEE]);
        return Math.max(0, 12 - Math.max(right, left)) / 16 * v[GROUND];
    }

    /** How high its eyes are over its feet's place in that pose (blocks, about; 1.75 as it stands). */
    public static float eyes(float[] v) {
        double tip = v[ROOT_PITCH], lean = v[TORSO_PITCH];
        return (float) (v[ROOT_Y] - drop(v) + 0.75 * Math.cos(tip) + 0.75 * Math.cos(tip + lean) + 0.25 * Math.cos(tip + v[HEAD_PITCH]));
    }

    /** How high the top of its head is as it stands (blocks): what {@link #head} gives of no pose at all. */
    public static final float HEAD_UP = 1.9F;

    /**
     * Where the top of its head is in that pose (blocks, about, from where it stands: to its left, up, forward): with the whole
     * of it moved, let down for its legs, turned and tipped over its feet, as client/FollowUpClient and the others draw it, and
     * its back bent. {@code w}: how much of the pose shows; {@code stands}: ...of its place and its legs.
     */
    public static Vector3f head(float[] v, float w, float stands) {
        double tip = v[ROOT_PITCH] * w, back = tip + v[TORSO_PITCH] * w, nods = tip + v[HEAD_PITCH] * w, turn = v[ROOT_YAW] * w;
        float ahead = (float) (0.75 * Math.sin(tip) + 0.75 * Math.sin(back) + 0.4 * Math.sin(nods));
        float up = (float) (0.75 * Math.cos(tip) + 0.75 * Math.cos(back) + 0.4 * Math.cos(nods));
        return new Vector3f(v[ROOT_X] * stands + ahead * (float) Math.sin(turn), v[ROOT_Y] * w - drop(v) * stands + up, v[ROOT_Z] * stands + ahead * (float) Math.cos(turn));
    }

    private static float reach(float thigh, float roll, float knee) {
        return (float) ((6 * Math.cos(thigh) + 6 * Math.cos(thigh + knee)) * Math.cos(roll));
    }

    // ---------------------------------------------------------------- the knife arm's places, the body's ways

    /** Where the knife arm is, by where its hand is: up on its side, up across, down across, down on its side... */
    static final float[] HIGH_SIDE = {-2.65F, 0.5F, 0.25F, 1.4F}, HIGH_ACROSS = {-2.3F, -0.95F, 0, 1.45F}, LOW_ACROSS = {-0.42F, -1.0F, 0, 0.4F},
            LOW_SIDE = {-0.4F, 0.8F, 0.3F, 0.3F}, OUT_SIDE = {-1.45F, 1.05F, 0.2F, 0.35F}, OUT_ACROSS = {-1.4F, -1.2F, 0, 1.2F},
            OVERHEAD = {-3.0F, 0.05F, 0.1F, 1.0F}, LOW_BEFORE = {-0.75F, -0.2F, 0, 0.3F};
    /** ...and as it goes through whom it cuts: out before it, high, level and low. */
    static final float[] THROUGH_HIGH = {-1.85F, 0.0F, 0.05F, 0.2F}, THROUGH = {-1.5F, -0.08F, 0.05F, 0.15F}, THROUGH_LOW = {-1.15F, -0.1F, 0, 0.15F};

    /**
     * A pose of a cut: its knife arm there; its chest turned {@code twist} (its right shoulder back) and leaning; its other
     * arm the other way, for its balance; its weight on its back leg (turned back) or over its front one, {@code lunge}
     * deep; its head a little with its chest.
     */
    static Pose cutting(float[] arm, float twist, float lean, float lunge) {
        float back = Math.max(0, twist), front = Math.max(0, -twist);
        return pose().torso(lean, twist, -0.12F * twist)
                .head(-0.35F * lean, -0.3F * twist, 0)
                .rArm(arm[0], arm[1], arm[2], arm[3])
                .lArm(-0.6F * twist + 0.15F, 0.1F, -0.25F - 0.1F * front, 0.55F + 0.3F * back)
                .rLeg(0.22F + 0.2F * back + 0.45F * lunge + 0.15F * front, 0.25F, 0, 0.32F + 0.3F * back - 0.15F * lunge)
                .lLeg(-0.28F - 0.1F * front - 0.6F * lunge + 0.1F * back, -0.15F, 0, 0.45F + 0.25F * front + 0.75F * lunge - 0.15F * back)
                .root(0, 0, 0.3F * lunge + 0.06F * front - 0.08F * back);
    }

    // ---------------------------------------------------------------- its knife: cutting with its edge

    /**
     * Its knife as it holds it (its knives' own pictures, as the game holds them; pixels, its knife arm's own space: y down
     * the arm, z back): its handle in its fist about {@link #GRIP_X}, {@link #GRIP_Y}, {@link #GRIP_Z} (where its wrist
     * turns it), its blade out across its arm to its point ({@link #TIP}), its cutting edge down its arm, away from its
     * shoulder (+y), and its back towards its shoulder. So no swing of its arm alone makes it cut with its edge: what goes
     * first is its fist, or the flat of its blade, or its point (the user's: "no es acorde con la direccion del filo y la
     * posicion del cuchillo y hace parecer que esta golpeando con la mano y el cuchillo esta por casualidad"). Cocked in
     * its fist ({@link Pose#wrist}: about x, where it holds it), it comes out along its forearm, an arm's length further,
     * its edge to the BACK of its forearm (the side of its little finger: the side a fist comes down on, the one that goes
     * first as an elbow is straightened); its arm turned about itself ({@link #edgeAlong}), that is the way it cuts.
     * <p>
     * Which side of its blade its edge is: the one its blade stands out past its handle on (its heel), with the line of
     * its bevel along it; the one the RUSTY KNIFE's picture has eaten away. In the held pictures (handle at the bottom left,
     * point at the top right) that is the upper left side; held, an arm hanging, it is the under side. (It was taken for
     * the other side once, and every cut led with its back: client/KnifeSparkles now says where the game really draws it,
     * and the test "followups.edge" goes by that.)
     */
    public static final float GRIP_X = -1, GRIP_Y = 9.6F, GRIP_Z = -1;
    public static final float[] TIP = {-1, 9.46F, -12.61F}, BOLSTER = {-1, 9.66F, -4.23F};
    /**
     * Its handle's own end, behind where it is held (its held pictures' lower left end, as the game puts them in a hand):
     * a little over six pixels from where its blade begins, which is more than a fist is across (four), so that some of
     * its handle is always to be seen out of a fist: its butt behind it as the game holds it; out of the other side of
     * its fist from its blade, held the other way round.
     */
    public static final float[] BUTT = {-1, 10.46F, 1.87F};
    /** Its edge's way as it holds it (its knife arm's own space). */
    public static final float[] EDGE = {0, 1, 0};
    /** How far its knife is cocked in its fist: drawn back for a cut, as it cuts, after (radians: a quarter turn, straight out). */
    static final float WRIST_DRAWN = 1.05F, WRIST_CUT = 1.35F, WRIST_AFTER = 1.2F, WRIST_HELD = 0.85F;

    /**
     * How far out of the back of its fist its knife is held, cocked that much (pixels, towards its forearm's back): none
     * until it is out of the bottom of its fist (half a turn: its handle through its fist, its blade beginning at the back
     * of it); folded back from there towards its elbow, as much as keeps its blade outside its forearm, lying along the
     * back of it (turned about where its fist holds it alone, its blade went back through its own arm: the user's "el
     * cuchillo esta en un angulo incorrecto medio metido dentro del brazo"). What draws its knife, and what says where it
     * is, all go by this (client/BentLimbs.toForearm, client/FollowUpClient.onForearm, client/AngryOwnEyes.knife,
     * tools/FollowUpPreview).
     */
    public static float gripOut(float wrist) {
        float folded = Math.max(0, Math.min((float) (Math.PI / 2), wrist - (float) Math.PI));
        if (folded <= 0) {
            return 0;
        }
        // (Its blade begins at its bolster, that far from where it is held; its forearm is two pixels thick from its
        // middle to its back; its blade's own back, a little over half a pixel from its middle line.)
        float bolster = GRIP_Z - BOLSTER[2];
        return Math.max(0, 2.3F - GRIP_Z - bolster * (float) Math.cos(folded) + 0.6F * (float) Math.sin(folded));
    }

    /**
     * How much further towards its blade a knife is held that is out of the bottom of its fist, square to its forearm or
     * about (pixels along its own length; cocked about half a turn: none much short of that, and none folded back along
     * its forearm, which is {@link #gripOut}'s). Its handle is longer than a fist is across ({@link #BUTT}): turned about
     * where it is held alone, its blade begins at its fist's very side and all that is over of its handle is out of the
     * other side of it. Three quarters of a pixel of it were let out on its blade's side at first, as much each way on an
     * arm four across; but OMORI's arms are three across (the slim ones: client/AvatarSkins), and on those that left two
     * pixels of its butt out behind its fist and one of its handle before it, which its fist hides from most sides (the
     * user's: "desde fuera no se ve que este agarrando el cuchillo del mango si no que parece que salga el filo del brazo
     * directamente"). Of four tried in the game (0.75, 1.8, 2.6 and 3.4) this is the user's ("el que marcaste como 1.8 me
     * parece el mas correcto"): two pixels of its handle before its fist, its light band clear of it, and a pixel of its
     * butt still out behind.
     */
    public static float heldOut(float wrist) {
        float in = Math.max(0, Math.min(1, (wrist - 2.45F) / 0.25F)), out = Math.max(0, Math.min(1, (wrist - (float) Math.PI - 0.3F) / 0.4F));
        return HELD_OUT * in * in * (3 - 2 * in) * (1 - out * out * (3 - 2 * out));
    }

    private static final float HELD_OUT = 1.8F;

    /**
     * A point of its knife as the game holds it (pixels, its knife arm's own space) where it is with its knife cocked
     * {@code wrist} in its fist (about where it holds it), held out of the back of its fist as far as that asks
     * ({@link #gripOut}, {@link #heldOut}), and turned {@code twist} about its forearm's own length ({@link Pose#twist}:
     * about the middle of its fist): in its forearm's own space still (its elbow not bent yet). What draws its knife and
     * what says where it is all go by this (client/BentLimbs.toForearm does the same to what the game draws).
     */
    public static Vector3f inFist(float x, float y, float z, float wrist, float twist) {
        // (Slid along its own length towards its blade first, as far as heldOut says: whichever way it is then turned.)
        float gy = y - GRIP_Y, gz = z - GRIP_Z - heldOut(wrist), wc = (float) Math.cos(wrist), ws = (float) Math.sin(wrist);
        float py = GRIP_Y + gy * wc - gz * ws, pz = GRIP_Z + gripOut(wrist) + gy * ws + gz * wc, px = x;
        if (twist != 0) {
            float dx = px - GRIP_X, tc = (float) Math.cos(twist), ts = (float) Math.sin(twist);
            px = GRIP_X + dx * tc + pz * ts;
            pz = -dx * ts + pz * tc;
        }
        return new Vector3f(px, py, pz);
    }

    /** Its knife arm's elbow in that pose (pixels, the model's own space): the middle of its arm, where it bends. */
    static Vector3f elbow(float[] v) {
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
        return armWay(v, v[R_ARM_SPIN]).transform(new Vector3f(-1, 4, 0)).add(shoulder);
    }

    /** Its knife arm's way in that pose (the model's own space), before it is turned about itself, and its elbow. */
    static Quaternionf armWay(float[] v, float spin) {
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        return torso.mul(new Quaternionf().rotationZYX(v[R_ARM_ROLL], v[R_ARM_YAW], v[R_ARM_PITCH])).rotateY(spin);
    }

    /** Where its knife hand holds its knife in that pose (pixels, the model's own space: y down, z back), its arm turned as it is. */
    static Vector3f hand(float[] v) {
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
        float e = -v[R_ELBOW], dy = GRIP_Y - 4, c = (float) Math.cos(e), s = (float) Math.sin(e);
        Vector3f grip = new Vector3f(GRIP_X, 4 + dy * c - GRIP_Z * s, dy * s + GRIP_Z * c);
        return armWay(v, v[R_ARM_SPIN]).transform(grip).add(shoulder);
    }

    /**
     * That pose's knife cocked so much in its fist, and its arm turned about itself so that its edge goes first along
     * {@code way} (the model's own space): its edge's own way, as its knife is cocked (from down its arm, as it holds it,
     * round to its forearm's back), turned that way as nearly as a turn of its arm can; of the turns that do it, the
     * nearest to {@code near} (its arm is never turned round more than it has to).
     */
    private static void edgeAlong(Pose at, Vector3f way, float near, float cocked) {
        // (Its knife turns in its fist about x: what was down its arm goes round towards its back. Turned over about its
        // own length first, if it is: its edge on the other side.)
        float cos = (float) Math.cos(cocked), sin = (float) Math.sin(cocked);
        float over = at.v[R_FLIP], oc = (float) Math.cos(over), os = (float) Math.sin(over);
        float ex = EDGE[0] * oc - EDGE[1] * os, ey = EDGE[0] * os + EDGE[1] * oc;
        Vector3f edge = new Vector3f(ex, ey * cos - EDGE[2] * sin, ey * sin + EDGE[2] * cos);
        float best = 0, most = -2;
        for (int i = 0; i < 360; i++) {
            float spin = (float) (-Math.PI + i * Math.PI / 180);
            Vector3f leads = armWay(at.v, spin).rotateX(-at.v[R_ELBOW]).transform(new Vector3f(edge));
            float along = leads.dot(way);
            if (along > most) {
                most = along;
                best = spin;
            }
        }
        // (The nearest to where it was; but never wound round further than an arm turns: between cuts that go opposite ways
        // it turns back the way it came, over and over, it does not keep on turning the same way.)
        float round = (float) (2 * Math.PI), spin = best + round * Math.round((near - best) / round);
        at.spin(Math.abs(spin) > MOST_TURNED ? best : spin).wrist(cocked);
    }

    /** How far round about itself its knife arm is ever turned, either way (radians: a little over half a turn). */
    private static final float MOST_TURNED = 3.6F;
    /** A cut that ends low ends with its knife's point this far over the floor at the least (pixels): over the ground, not in it. */
    private static final float POINT_OVER_FLOOR = 1.5F;

    /** How high over the floor its knife's point is in that pose (pixels): its arm, its elbow, its knife cocked, its hips let down for its legs. */
    private static float pointOverFloor(float[] v) {
        Quaternionf torso = new Quaternionf().rotationZYX(v[TORSO_ROLL], v[TORSO_YAW], v[TORSO_PITCH]);
        Vector3f shoulder = torso.transform(new Vector3f(-5, -10, 0)).add(0, 12, 0);
        // (As client/FollowUpClient.onForearm: turned at its wrist about where it holds it, then at its elbow.)
        Vector3f tip = inFist(TIP[0], TIP[1], TIP[2], v[R_WRIST], v[R_TWIST]);
        float dy = tip.y - 4, c = (float) Math.cos(-v[R_ELBOW]), s = (float) Math.sin(-v[R_ELBOW]);
        Vector3f point = armWay(v, v[R_ARM_SPIN]).transform(new Vector3f(tip.x, 4 + dy * c - tip.z * s, dy * s + tip.z * c)).add(shoulder);
        return 24 - point.y - (drop(v) - v[ROOT_Y]) * 16;
    }

    /** That pose with its knife arm swung forward a little more, if need be, until its knife's point is off the floor. */
    static Pose offFloor(Pose pose) {
        for (int i = 0; i < 60 && pointOverFloor(pose.v) < POINT_OVER_FLOOR; i++) {
            pose.v[R_ARM_PITCH] -= 0.02F;
        }
        return pose;
    }

    /**
     * The way its knife hand really goes {@code t} ticks into {@code clip} (pixels a tick, the model's own space): its arm,
     * its chest, and the whole of it moving (its lunge, its rising and coming down).
     */
    static Vector3f handWay(Clip clip, float t) {
        float[] a = new float[CHANNELS], b = new float[CHANNELS];
        float dt = 0.1F;
        clip.sample(t - dt, a);
        clip.sample(t + dt, b);
        return whereHand(b).sub(whereHand(a)).div(2 * dt);
    }

    /** Its knife hand with the whole of it moved as the pose says (its root: left, up, forward, into the model's own space). */
    private static Vector3f whereHand(float[] v) {
        return hand(v).add(v[ROOT_X] * 16, -(v[ROOT_Y] - drop(v)) * 16, -v[ROOT_Z] * 16);
    }

    /**
     * A cut's key poses: the one it lands in, and the others of it (drawn back, on its way, after). Its arm is turned about
     * itself the same through all of them: an arm is turned over for a cut as it is drawn back, and stays so until it is
     * through (turned over in the middle of one, its forearm would be seen spinning as it cuts, and its hand thrown off its
     * way with it). Drawn back so, its edge trails behind its blade along the way it will come, as a blade does.
     */
    record Stroke(Pose through, Pose... others) {

        /** Turned for the whole of it so that its edge goes first along {@code way} as it lands; of the turns that do it, the nearest to {@code near}. */
        float turn(Vector3f way, float near) {
            edgeAlong(through, way, near, through.v[R_WRIST]);
            float spin = through.v[R_ARM_SPIN];
            for (Pose other : others) {
                other.spin(spin);
            }
            return spin;
        }
    }

    /**
     * Its cuts' knife turned again for the way its hand really goes as each lands ({@code strokes} at {@code cuts}): not
     * the straight way from where it was drawn to where it ends, but its arc, its chest's turn and its body's lunge as
     * they are at that moment (what the clip so far does; again and again, each time with the last's turns in it: its
     * hand's way depends on them, its elbow bent). {@code between}: what else follows from those turns, done after each.
     */
    static void edgeAsItLands(Maker maker, List<Stroke> strokes, int[] cuts, float length, Runnable between) {
        for (int pass = 0; pass < 3; pass++) {
            Clip clip = maker.clip(length, 0, 0, true, false);
            for (int i = 0; i < strokes.size(); i++) {
                Stroke stroke = strokes.get(i);
                stroke.turn(handWay(clip, cuts[i]), stroke.through().v[R_ARM_SPIN]);
            }
            between.run();
        }
    }

    // ---------------------------------------------------------------- ATTACK AGAIN

    /**
     * ATTACK AGAIN: two more cuts after the knife hit that sets it off (its {@code first} and {@code second} tick, as they
     * land on the server). Its arm is across itself as that hit ends: drawn further across, and back the other way through
     * its target, out to its side (a backhand); from there up over its shoulder, its weight back, its other hand out at its
     * target; then down through it with a stride, low across itself; held there a moment; back up.
     */
    public static Clip attackAgain(float first, float second, float length) {
        Pose hit = cutting(LOW_ACROSS, -0.45F, 0.22F, 0.1F).rArm(-0.95F, -0.7F, 0, 0.45F).wrist(0.35F);
        Pose drawn = cutting(OUT_ACROSS, -0.85F, 0.16F, 0.12F).rArm(-1.2F, -1.3F, 0, 1.6F);
        Pose through = cutting(THROUGH, 0.05F, 0.12F, 0.1F);
        Pose out = cutting(OUT_SIDE, 0.8F, 0.04F, 0.02F);
        Pose drift = cutting(OUT_SIDE, 0.9F, 0.0F, 0.0F).rArm(-1.6F, 1.15F, 0.3F, 0.4F);
        Pose raised = cutting(HIGH_SIDE, 0.95F, -0.2F, 0).lArm(-1.1F, -0.25F, -0.1F, 0.3F).root(0.02F, 0.02F, -0.14F);
        Pose driven = cutting(HIGH_SIDE, 0.45F, 0.02F, 0.2F).rArm(-2.8F, 0.35F, 0.25F, 1.55F);
        Pose down = cutting(THROUGH, -0.35F, 0.32F, 0.55F);
        Pose low = cutting(LOW_ACROSS, -1.0F, 0.52F, 0.8F).head(0.1F, 0.32F, 0);
        Pose settled = cutting(LOW_ACROSS, -0.88F, 0.45F, 0.72F).rArm(-0.5F, -0.9F, 0, 0.5F).head(0.05F, 0.28F, 0);
        Pose up = cutting(LOW_BEFORE, -0.2F, 0.12F, 0.1F).rArm(-0.7F, -0.2F, 0.05F, 0.9F);
        // Its edge first in both cuts (its knife cocked out along its forearm, its arm turned about itself, once for each):
        // the backhand out to its side; turned over on its way up over its shoulder; down through it, low across itself.
        drawn.wrist(WRIST_DRAWN);
        through.wrist(WRIST_CUT);
        out.wrist(WRIST_AFTER);
        drift.wrist(WRIST_AFTER);
        raised.wrist(WRIST_DRAWN);
        driven.wrist(WRIST_CUT);
        down.wrist(WRIST_CUT + 0.05F);
        low.wrist(WRIST_AFTER);
        settled.wrist(WRIST_HELD);
        Stroke backhand = new Stroke(through, drawn, out), chop = new Stroke(down, raised, driven, low, settled);
        float round = (float) (2 * Math.PI);
        // (Between its cuts: turned half way as its first hit ends, and from one cut's turn to the other's as it drifts up;
        // back as it holds its knife by the end.)
        Runnable between = () -> {
            float one = through.v[R_ARM_SPIN], two = down.v[R_ARM_SPIN];
            hit.spin(one / 2);
            drift.spin((one + two) / 2);
            up.spin(round * Math.round(two / round));
            // (It ends low, its knife out: over the ground.)
            offFloor(low);
            offFloor(settled);
        };
        // (The way its hand goes, from drawn back to after: as its arm stands, then as it is turned.)
        for (int pass = 0; pass < 2; pass++) {
            float one = backhand.turn(hand(out.v).sub(hand(drawn.v)), 0);
            chop.turn(hand(low.v).sub(hand(raised.v)), one);
        }
        between.run();
        float wind = Math.max(second - 4.2F, first + 4.5F);
        // (Nothing of its walking in it: its keys do nothing meanwhile, client/FollowUpClient.)
        Maker maker = new Maker().rest(0, hit).rest(first - 1.4F, drawn).pass(first, through).rest(first + 1.7F, out)
                .pass((first + 1.7F + wind) / 2, drift).rest(wind, raised).pass(second - 1.5F, driven).pass(second, down)
                .rest(second + 1.7F, low).rest(second + 6, settled).rest(length, up);
        edgeAsItLands(maker, List.of(backhand, chop), new int[]{Math.round(first), Math.round(second)}, length, between);
        return maker.clip(length, 1.4F, 6, true, false).blows(new float[]{first, second}, 0.7F, 1.2F);
    }

    // ---------------------------------------------------------------- TRIP

    /**
     * TRIP: it runs at whom it trips (two strides, low, its hands drawn in by its chest, its elbows back), gathers itself,
     * and shoves it with both arms from its chest out and down (its {@code shove} tick), its weight right behind them;
     * held; back up.
     */
    public static Clip trip(float shove, float length) {
        float stride = Math.max(1.5F, (shove - 1.6F) / 2);
        Pose a = pose().torso(0.42F, 0.12F, 0).head(-0.3F, 0, 0).rArm(0.35F, 0.1F, 0.25F, 2.0F).lArm(-0.55F, -0.1F, -0.25F, 1.9F)
                .rLeg(-0.9F, 0.05F, 0, 1.0F).lLeg(0.55F, 0, 0, 0.5F).root(0, 0.03F, 0);
        Pose b = pose().torso(0.45F, -0.12F, 0).head(-0.3F, 0, 0).rArm(-0.55F, 0.1F, 0.25F, 1.9F).lArm(0.35F, -0.1F, -0.25F, 2.0F)
                .rLeg(0.55F, 0, 0, 0.5F).lLeg(-0.9F, -0.05F, 0, 1.0F).root(0, 0.03F, 0);
        Pose gathered = pose().torso(0.22F, 0, 0).head(-0.2F, 0, 0).rArm(0.15F, 0.25F, 0.3F, 2.3F).lArm(0.15F, -0.25F, -0.3F, 2.3F)
                .rLeg(0.3F, 0.15F, 0, 0.75F).lLeg(-0.55F, -0.1F, 0, 0.95F).root(0, 0, -0.05F);
        // (Its arms are said in its chest's own way, and it leans: level out before it, then pressing down.)
        Pose shoved = pose().torso(0.62F, 0, 0).head(-0.42F, 0, 0).rArm(-2.12F, -0.12F, 0.05F, 0.08F).lArm(-2.12F, 0.12F, -0.05F, 0.08F)
                .rLeg(0.72F, 0.15F, 0, 0.12F).lLeg(-0.92F, -0.1F, 0, 1.05F).root(0, 0, 0.32F);
        Pose pressed = pose().torso(0.8F, 0, 0).head(-0.45F, 0, 0).rArm(-1.95F, -0.15F, 0.05F, 0.05F).lArm(-1.95F, 0.15F, -0.05F, 0.05F)
                .rLeg(0.85F, 0.15F, 0, 0.18F).lLeg(-1.02F, -0.1F, 0, 1.3F).root(0, 0, 0.42F);
        Pose eased = pressed.towards(pose(), 0.25F);
        return new Maker().pass(0, a).pass(stride, b).pass(2 * stride, a.towards(gathered, 0.5F)).rest(shove - 1.3F, gathered)
                .pass(shove, shoved).rest(shove + 1.7F, pressed).rest(shove + 6, eased).rest(length, pose())
                .clip(length, 1.6F, 7, false, false).blows(new float[]{shove}, 1.0F, 1.0F);
    }

    // ---------------------------------------------------------------- FINAL STRIKE

    /**
     * A cut of FINAL STRIKE's: its knife arm drawn, through its target, and after; how its chest is turned drawn and after;
     * its lean. (Its knife's edge goes first: {@link #edgeAlong}.)
     */
    record Cut(float[] from, float[] through, float[] to, float twistFrom, float twistTo, float lean) {
    }

    static final Cut DOWN_ACROSS = new Cut(HIGH_SIDE, THROUGH, LOW_ACROSS, 0.8F, -0.85F, 0.3F),
            UP_BACK = new Cut(LOW_ACROSS, THROUGH, HIGH_SIDE, -0.8F, 0.75F, 0.05F),
            ACROSS = new Cut(OUT_SIDE, THROUGH, OUT_ACROSS, 0.85F, -0.8F, 0.18F),
            BACK = new Cut(OUT_ACROSS, THROUGH, OUT_SIDE, -0.85F, 0.8F, 0.12F),
            CHOP = new Cut(OVERHEAD, THROUGH_HIGH, LOW_BEFORE, 0.15F, -0.2F, 0.42F),
            RISE = new Cut(LOW_SIDE, THROUGH_LOW, HIGH_ACROSS, 0.55F, -0.6F, 0.02F);
    /** The cuts of FINAL STRIKE in turn (each begins about where the one before left its arm); the last is the big one. */
    private static final Cut[] FLURRY = {BACK, DOWN_ACROSS, BACK, CHOP, UP_BACK, DOWN_ACROSS, BACK, ACROSS, UP_BACK, DOWN_ACROSS, BACK, ACROSS, UP_BACK,
            DOWN_ACROSS};

    /**
     * FINAL STRIKE: cut after cut as each of {@code cuts} lands (ticks), one way and back, across, down from over its head,
     * up again, faster and faster (the quicker they come, the less its body goes with them: its arm's doing), pressing in
     * on its target a little each; the one before the last ends up over its shoulder, its body coiled, up on its toes; the
     * last comes down with all of it, a long stride in, to end low; held there (its target thrown); then up, slowly.
     */
    public static Clip finalStrike(int[] cuts, float length) {
        Maker maker = new Maker();
        int n = cuts.length;
        Pose ready = cutting(LOW_ACROSS, -0.4F, 0.2F, 0.1F).rArm(-0.95F, -0.7F, 0, 0.45F);
        maker.rest(0, ready);
        List<Stroke> strokes = new ArrayList<>();
        float last = 0, spin = 0;
        for (int i = 0; i < n; i++) {
            Cut cut = FLURRY[i % FLURRY.length];
            boolean big = i == n - 1, coil = i == n - 2;
            float before = cuts[i] - (i == 0 ? 0 : cuts[i - 1]), after = i + 1 < n ? cuts[i + 1] - cuts[i] : 12;
            // (How much of its body goes with it: all, for a cut with time enough; down to half, for the quickest.)
            float much = big ? 1.25F : Math.max(0.5F, Math.min(1, Math.min(before, after) / 8F));
            float in = 0.04F * i, lunge = big ? 1.0F : 0.1F + in;
            float wind = Math.max(last + 0.35F, cuts[i] - Math.min(2.6F, before * 0.42F)), follow = cuts[i] + Math.min(1.8F, after * 0.34F);
            Pose from = cutting(cut.from, cut.twistFrom * much, big ? -0.25F : cut.lean * 0.4F, big ? 0 : lunge * 0.5F);
            Pose through = cutting(cut.through, (cut.twistFrom + cut.twistTo) / 2 * much * 0.6F, cut.lean * (big ? 1.2F : 0.8F), lunge * (big ? 0.7F : 1));
            Pose to = cutting(cut.to, cut.twistTo * much, cut.lean * (big ? 1.9F : 1), lunge);
            if (big) {
                // Up on its toes, all of it wound up; then down with a long stride, low, its head down with it.
                from.root(0, 0.16F, -0.18F).lArm(-1.3F, -0.3F, -0.1F, 0.2F);
                to.head(0.2F, 0.35F, 0).rArm(-0.3F, -1.05F, 0, 0.25F);
            } else if (coil) {
                to.root(0, 0.1F, -0.1F).torso(-0.15F, 0.95F, -0.1F);
            }
            // Its edge first: its knife cocked out along its forearm, and its arm turned about itself for the whole of the cut
            // (drawn back, through its target, after) so that its edge leads as it lands; turned over for the next one
            // between the two, as its arm is drawn back again.
            from.wrist(WRIST_DRAWN);
            through.wrist(big ? WRIST_CUT + 0.1F : WRIST_CUT);
            to.wrist(WRIST_AFTER);
            Stroke stroke = new Stroke(through, from, to);
            // (The way its hand goes, from drawn back to after: as its arm stands, then as it is turned.)
            float near = spin;
            for (int pass = 0; pass < 2; pass++) {
                spin = stroke.turn(hand(to.v).sub(hand(from.v)), near);
            }
            if (wind > last + 0.01F) {
                maker.rest(wind, from);
            }
            maker.pass(cuts[i], through).rest(follow, to);
            strokes.add(stroke);
            last = follow;
        }
        // Held low after the last (its knife still out, as it cut), then up, its knife back in its fist as it holds it.
        Pose held = cutting(LOW_ACROSS, -1.0F, 0.52F, 0.92F).head(0.16F, 0.3F, 0).rArm(-0.38F, -0.98F, 0, 0.35F).wrist(WRIST_HELD);
        Pose up = cutting(LOW_BEFORE, -0.15F, 0.1F, 0.05F).rArm(-0.7F, -0.2F, 0.05F, 0.9F);
        float round = (float) (2 * Math.PI);
        // (As it begins: half way to its first cut's turn; after its last: as that one, then back as it holds its knife.)
        Runnable between = () -> {
            float lastTurn = strokes.get(n - 1).through().v[R_ARM_SPIN];
            ready.spin(strokes.get(0).through().v[R_ARM_SPIN] / 2);
            held.spin(lastTurn);
            up.spin(round * Math.round(lastTurn / round));
            // (Where a cut ends low, its knife out: over the ground.)
            for (Stroke stroke : strokes) {
                for (Pose other : stroke.others()) {
                    offFloor(other);
                }
            }
            offFloor(held);
        };
        between.run();
        maker.rest(last + 5.5F, held).rest(length, up);
        edgeAsItLands(maker, strokes, cuts, length, between);
        float[] blows = new float[n];
        for (int i = 0; i < n; i++) {
            blows[i] = cuts[i];
        }
        return maker.clip(length, 1.4F, 6, true, false).blows(blows, 0.55F, 1.8F);
    }

    // ---------------------------------------------------------------- shoved over, and held

    /** Lying: this much off the floor (its back on it, not in it). */
    static final float LYING = 0.16F;

    /**
     * A pose on its feet said the other way: all of it tipped back flat, as it lies, and what stands on that turned up
     * again by as much, its hips where they were. The same to the eye; and what its lying poses can go to smoothly (each
     * thing by its own curve: what tips the whole of it stays flat all the way).
     */
    static Pose asLying(Pose standing) {
        float quarter = (float) Math.PI / 2;
        Pose p = standing.copy();
        p.v[ROOT_PITCH] = standing.v[ROOT_PITCH] - quarter;
        for (int c : new int[]{TORSO_PITCH, HEAD_PITCH, R_LEG_PITCH, L_LEG_PITCH}) {
            p.v[c] += quarter;
        }
        // (Flat, its hips are a leg's length behind its feet's place, on the floor: back to where they stood.)
        p.v[ROOT_Y] = standing.v[ROOT_Y] + 0.75F - drop(standing.v);
        p.v[ROOT_Z] = standing.v[ROOT_Z] + 0.75F;
        p.v[GROUND] = 0;
        return p;
    }

    /**
     * Shoved over (a player; {@code length} ticks): knocked off its feet, its chest thrown back, its arms and legs flung up
     * before it; onto its back, its arms out, a small bounce (as it comes down: on tick {@code lands}, thrown as TRIP
     * throws); lying there; then up on its elbows, sat up; its legs drawn in under it, rocked forward onto its feet, low;
     * and up.
     */
    public static Clip down(float length, float lands) {
        float flat = -(float) Math.PI / 2;
        Pose struck = pose().ground(0.6F).turned(0, -0.35F).torso(-0.45F, 0, 0).head(0.4F, 0, 0).rArm(-1.5F, 0.2F, 0.2F, 0.5F).lArm(-1.5F, -0.2F, -0.2F, 0.5F)
                .rLeg(-0.5F, 0.1F, 0, 0.8F).lLeg(-0.3F, -0.1F, 0, 0.5F).root(0, 0.1F, 0);
        Pose flying = pose().ground(0).turned(0, -1.05F).torso(-0.2F, 0, 0).head(0.5F, 0, 0).rArm(-2.5F, 0.3F, 0.3F, 0.3F).lArm(-2.3F, -0.3F, -0.3F, 0.4F)
                .rLeg(-1.0F, 0.15F, 0, 0.6F).lLeg(-0.75F, -0.15F, 0, 0.9F).root(0, 0.22F, 0);
        Pose landed = pose().ground(0).turned(0, flat).torso(0.12F, 0, 0).head(-0.25F, 0, 0).rArm(-0.5F, 0, 1.2F, 0.5F).lArm(-0.5F, 0, -1.2F, 0.5F)
                .rLeg(-0.45F, 0.2F, 0.1F, 0.5F).lLeg(-0.3F, -0.2F, -0.1F, 0.4F).root(0, LYING - 0.04F, 0);
        Pose bounced = pose().ground(0).turned(0, flat).torso(-0.04F, 0, 0).head(0.05F, 0, 0).rArm(-0.15F, 0.6F, 1.35F, 0.2F).lArm(-0.15F, 0, -1.35F, 0.2F)
                .rLeg(-0.05F, 0.25F, 0.12F, 0.1F).lLeg(-0.08F, -0.25F, -0.12F, 0.15F).root(0, LYING + 0.07F, 0);
        // (Its knife arm turned about itself as it lies out: its knife flat on the floor, not standing up out of its fist.)
        Pose lying = pose().ground(0).turned(0, flat).torso(0, 0, 0).head(0.08F, 0.2F, 0).rArm(-0.1F, 1.5F, 1.3F, 0.25F).lArm(-0.1F, 0, -1.2F, 0.35F)
                .rLeg(-0.02F, 0.3F, 0.12F, 0.05F).lLeg(-0.45F, -0.2F, -0.1F, 0.95F).root(0, LYING, 0);
        Pose elbows = pose().ground(0).turned(0, flat).torso(0.6F, 0, 0).head(0.5F, 0, 0).rArm(0.75F, 0.1F, 0.35F, 1.3F).lArm(0.75F, -0.1F, -0.35F, 1.3F)
                .rLeg(-0.1F, 0.25F, 0.1F, 0.2F).lLeg(-0.6F, -0.2F, -0.1F, 1.2F).root(0, LYING, 0);
        Pose sat = pose().ground(0).turned(0, flat).torso(1.25F, 0, 0).head(1.0F, 0, 0).rArm(0.35F, 0.15F, 0.3F, 0.4F).lArm(-0.3F, -0.2F, -0.2F, 0.9F)
                .rLeg(-0.5F, 0.2F, 0.05F, 1.0F).lLeg(-0.75F, -0.2F, -0.05F, 1.45F).root(0, LYING, 0);
        Pose squat = pose().torso(0.75F, 0, 0).head(-0.3F, 0, 0).rArm(-0.75F, 0.15F, 0.15F, 0.7F).lArm(-0.8F, -0.15F, -0.15F, 0.8F)
                .rLeg(-1.15F, 0.2F, 0, 2.05F).lLeg(-1.3F, -0.2F, 0, 2.2F).root(0, 0, -0.1F);
        Pose rising = pose().torso(0.38F, 0, 0).head(-0.15F, 0, 0).rArm(-0.25F, 0.05F, 0.12F, 0.45F).lArm(-0.3F, -0.05F, -0.12F, 0.5F)
                .rLeg(-0.55F, 0.1F, 0, 1.0F).lLeg(-0.65F, -0.1F, 0, 1.15F);
        float sits = length - 16, squats = length - 10.5F;
        // (Flat on its back a little before it comes down, its bounce as it does, lying out a moment after.)
        return new Maker().pass(0, struck).pass(lands * 0.35F, flying).pass(lands - 2.5F, landed).pass(lands - 0.5F, bounced).rest(lands + 2.5F, lying)
                .rest(length - 25, lying.copy().head(0.02F, 0.1F, 0)).pass(length - 20.5F, elbows).rest(sits, sat)
                // (Onto its feet: the same squat said lying, then said standing: nothing seen of the change.)
                .rest(squats, asLying(squat)).rest(squats + 0.02F, squat).pass(length - 5, rising).rest(length, pose())
                .clip(length, 1.2F, 2.5F, false, false);
    }

    /** How far before its feet's place it lies, held down (blocks): its head where its own eyes are. */
    private static final float UNDER = 1.45F;

    /**
     * Someone dived at by a faceless one, held down under it (faceless/Grip): its feet knocked from under it, on its back,
     * its head where it stood; there, its hands against whom it has on top ({@link #struggle}), for as long as it lasts.
     */
    public static Clip pinned() {
        float flat = -(float) Math.PI / 2;
        Pose struck = pose().ground(0.4F).turned(0, -0.4F).torso(-0.3F, 0, 0).head(0.4F, 0, 0).rArm(-1.5F, 0.3F, 0.3F, 0.5F).lArm(-1.5F, -0.3F, -0.3F, 0.5F)
                .rLeg(-0.5F, 0.1F, 0, 0.8F).lLeg(-0.3F, -0.1F, 0, 0.5F).root(0, 0.05F, 0.35F);
        Pose flying = pose().ground(0).turned(0, -1.1F).torso(-0.1F, 0, 0).head(0.5F, 0, 0).rArm(-2.2F, 0.3F, 0.4F, 0.3F).lArm(-2.0F, -0.3F, -0.4F, 0.4F)
                .rLeg(-0.9F, 0.2F, 0, 0.7F).lLeg(-0.6F, -0.2F, 0, 0.9F).root(0, 0.25F, 0.95F);
        Pose landed = held().root(0, LYING - 0.03F, UNDER).head(-0.2F, 0, 0);
        Pose bounced = held().root(0, LYING + 0.05F, UNDER);
        return new Maker().pass(0, struck).pass(2.5F, flying).pass(5, landed).pass(6.5F, bounced).rest(9, held())
                .rest(com.omori.omorimod.network.FollowUpActPayload.UNTIL_TOLD, held())
                .clip(com.omori.omorimod.network.FollowUpActPayload.UNTIL_TOLD, 1, 2, false, false);
    }

    private static Pose held() {
        return pose().ground(0).turned(0, -(float) Math.PI / 2).torso(0.05F, 0, 0).head(0.35F, 0, 0).rArm(-1.35F, 0.1F, 0.25F, 0.8F).lArm(-1.45F, -0.1F, -0.25F, 0.7F)
                .rLeg(-0.75F, 0.3F, 0.1F, 1.3F).lLeg(-0.25F, -0.3F, -0.1F, 0.6F).root(0, LYING, UNDER);
    }

    /** ...struggling under it, {@code t} ticks in; its right arm striking up, {@code blow} of the way through its blow (0: not). */
    static void struggle(float[] v, float t, float blow) {
        float in = ease((t - 6) / 6);
        v[TORSO_YAW] += in * 0.16F * (float) Math.sin(t * 0.42F);
        v[HEAD_YAW] += in * 0.22F * (float) Math.sin(t * 0.42F + 0.8F);
        v[R_ARM_PITCH] += in * 0.16F * (float) Math.sin(t * 0.75F);
        v[L_ARM_PITCH] += in * 0.18F * (float) Math.sin(t * 0.7F + 1.9F);
        v[L_ELBOW] += in * 0.2F * (float) Math.sin(t * 0.7F + 0.6F);
        v[R_LEG_PITCH] += in * 0.3F * (float) Math.sin(t * 0.5F);
        v[R_KNEE] += in * 0.3F * (float) Math.sin(t * 0.5F + 0.7F);
        v[L_LEG_PITCH] += in * 0.3F * (float) Math.sin(t * 0.5F + 2.6F);
        v[L_KNEE] += in * 0.3F * (float) Math.sin(t * 0.5F + 3.3F);
        if (blow > 0) {
            // (Drawn back by its shoulder, then up into whom it has on top.)
            float back = (float) Math.sin(Math.PI * Math.min(1, blow / 0.35F)), up = blow < 0.25F ? 0 : (float) Math.sin(Math.PI * (blow - 0.25F) / 0.75F);
            v[R_ARM_PITCH] += 0.9F * back - 0.35F * up;
            v[R_ELBOW] += 0.9F * back - 0.7F * up;
        }
    }

    /** ...let go: up on its elbows, sat up, its legs drawn in under it, onto its feet where it stood. */
    public static Clip up(float length) {
        float flat = -(float) Math.PI / 2, k = length / 18;
        Pose elbows = pose().ground(0).turned(0, flat).torso(0.6F, 0, 0).head(0.5F, 0, 0).rArm(0.75F, 0.1F, 0.35F, 1.3F).lArm(0.75F, -0.1F, -0.35F, 1.3F)
                .rLeg(-0.3F, 0.25F, 0.1F, 0.6F).lLeg(-0.6F, -0.2F, -0.1F, 1.2F).root(0, LYING, UNDER - 0.1F);
        Pose sat = pose().ground(0).turned(0, flat).torso(1.25F, 0, 0).head(1.0F, 0, 0).rArm(0.35F, 0.15F, 0.3F, 0.4F).lArm(-0.3F, -0.2F, -0.2F, 0.9F)
                .rLeg(-0.5F, 0.2F, 0.05F, 1.0F).lLeg(-0.75F, -0.2F, -0.05F, 1.45F).root(0, LYING, UNDER - 0.35F);
        Pose squat = pose().torso(0.75F, 0, 0).head(-0.3F, 0, 0).rArm(-0.75F, 0.15F, 0.15F, 0.7F).lArm(-0.8F, -0.15F, -0.15F, 0.8F)
                .rLeg(-1.15F, 0.2F, 0, 2.05F).lLeg(-1.3F, -0.2F, 0, 2.2F).root(0, 0, 0.1F);
        Pose rising = pose().torso(0.38F, 0, 0).head(-0.15F, 0, 0).rArm(-0.25F, 0.05F, 0.12F, 0.45F).lArm(-0.3F, -0.05F, -0.12F, 0.5F)
                .rLeg(-0.55F, 0.1F, 0, 1.0F).lLeg(-0.65F, -0.1F, 0, 1.15F);
        return new Maker().pass(0, held()).pass(4 * k, elbows).pass(7.5F * k, sat).rest(11 * k, asLying(squat)).rest(11 * k + 0.02F, squat).pass(14.5F * k, rising)
                .rest(length, pose()).clip(length, 0.1F, 2.5F, false, false);
    }

    /**
     * FINAL STRIKE done to it (a player): shrunk back behind its arms, crossed up before its face, its knees giving; and
     * ({@link #jolt}) knocked by each cut. By the last of them (tick {@code last}) it is thrown: its guard broken open, its
     * chest and its head thrown back, its arms flung up and out, off its feet; carried so, its legs before it; down onto
     * its feet {@code flies} ticks on (as FINAL STRIKE's last cut throws, on flat ground), its knees taking it, its arms
     * out for its balance; and up.
     * <p>
     * (It used to be let go of as that cut landed, back to how it stood in four ticks: its arms from before its face to
     * its sides, its head up, all the while flying back with the game's own swing of its limbs showing through; the
     * user's: "al terminar final strike se bugea durante unos frames el jugador que fue atacado y se le descoloca el brazo
     * y la cabeza momentaneamente".)
     */
    public static Clip held(float last, float flies, float length) {
        // (Its knife arm lower, its forearm up before its chest: its knife standing up before its face, not out to its side.)
        Pose guard = pose().torso(-0.12F, 0.1F, 0).head(0.32F, 0, 0).rArm(-0.5F, -0.6F, 0, 1.7F).lArm(-1.1F, 0.6F, 0, 1.85F)
                .rLeg(0.3F, 0.15F, 0, 0.55F).lLeg(-0.2F, -0.15F, 0, 0.6F).root(0, 0, -0.06F);
        Pose broken = pose().ground(0.4F).torso(-0.48F, 0.12F, 0).head(-0.4F, 0, 0).rArm(-1.75F, 0.45F, 0.55F, 0.7F).lArm(-2.0F, -0.45F, -0.55F, 0.6F)
                .rLeg(-0.5F, 0.1F, 0, 0.75F).lLeg(-0.25F, -0.1F, 0, 0.45F).root(0, 0.05F, 0);
        Pose carried = pose().ground(0).torso(-0.3F, 0.08F, 0).head(-0.18F, 0, 0).rArm(-1.05F, 0.3F, 0.95F, 0.35F).lArm(-0.9F, -0.3F, -0.95F, 0.4F)
                .rLeg(-0.8F, 0.1F, 0, 0.95F).lLeg(-0.5F, -0.1F, 0, 0.65F).root(0, 0.05F, 0);
        Pose landing = pose().torso(0.42F, 0, 0).head(-0.28F, 0, 0).rArm(-0.45F, 0.2F, 0.75F, 0.65F).lArm(-0.6F, -0.2F, -0.75F, 0.6F)
                .rLeg(-0.85F, 0.15F, 0, 1.45F).lLeg(0.4F, -0.15F, 0, 0.95F).root(0, 0, -0.05F);
        // (Up out of it in one go, slowly: half way up a little over half way through, nothing of it stopped at.)
        Pose rising = landing.towards(pose(), 0.5F);
        float lands = last + flies;
        return new Maker().rest(0, guard).rest(last - 0.4F, guard).pass(last + 1.4F, broken).rest(last + flies * 0.55F, carried)
                .pass(lands + 0.6F, landing).pass(lands + 4.4F, rising).rest(length, pose())
                // (Back as it stands by its own motion's end: let go of over its last tick and a half only, nothing left by then.)
                .clip(length, 2.5F, 1.5F, false, false);
    }

    // ---------------------------------------------------------------- the red sphere's pieces drawn into it

    /**
     * THE ABYSS's red sphere bursting before it, and its pieces drawn into it (client/RedOrbRenderer, client/OrbBurst; the
     * last of them reaches it at {@code last}; ticks): nothing to it. It stands as it stood, its arms at its sides, its
     * head level, its eyes on where the sphere hung; only once it is all in, its head let down to its chest a moment, where
     * it went, and up again. (The user's, 2026-12-17: "que omori este mas bien inmutado por el estar absorbiendo la esfera
     * con effectos de glitch ocurriendo a su alrededor": client/glitch/AbsorbGlitch. It used to shrink from it, an arm
     * before its face, and be thrown open as they poured in.)
     */
    public static Clip absorb(float last, float length) {
        Pose still = pose().rArm(0.02F, 0, 0.05F, 0.1F).lArm(0.02F, 0, -0.05F, 0.1F);
        Pose down = still.copy().torso(0.02F, 0, 0).head(0.42F, 0, 0);
        return new Maker().rest(0, still).rest(last + 5, still).rest(last + 10, down).rest(last + 16, down).rest(length - 3, still).rest(length, still)
                .clip(length, 6, 4, false, false);
    }

    /** Breathing, slowly, as it does it: all that moves of it. */
    public static void breathe(float[] v, float t) {
        float in = (float) Math.sin(t * 0.11);
        v[TORSO_PITCH] -= 0.008F * in;
        v[R_ARM_ROLL] += 0.012F * in;
        v[L_ARM_ROLL] -= 0.012F * in;
    }

    /**
     * Knocked by the cuts that have landed by {@code t} (each dying away in a few ticks): its chest back and to one side
     * then the other, its head with it, its arms shaken, all of it a little back.
     */
    public static void jolt(float[] v, float t, int[] cuts) {
        for (int i = 0; i < cuts.length; i++) {
            float since = t - cuts[i];
            if (since < 0 || since > 9) {
                continue;
            }
            float k = (float) (Math.exp(-since / 2.2) * Math.min(1, since / 0.6)), side = i % 2 == 0 ? 1 : -1;
            v[TORSO_PITCH] -= 0.3F * k;
            v[TORSO_ROLL] += 0.14F * k * side;
            v[TORSO_YAW] += 0.2F * k * side;
            v[HEAD_PITCH] -= 0.25F * k;
            v[HEAD_ROLL] += 0.12F * k * side;
            v[R_ARM_PITCH] += 0.25F * k;
            v[L_ARM_PITCH] += 0.25F * k;
            v[ROOT_Z] -= 0.07F * k;
            v[R_KNEE] += 0.2F * k;
            v[L_KNEE] += 0.2F * k;
        }
    }
}
