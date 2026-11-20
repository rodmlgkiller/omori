package com.omori.omorimod.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * CRIPPLING STAB and LACERATION as their own player sees them (the user's: "al hacer un golpe con la skill 1 se vera en
 * primera persona el movimiento de apuñalada con el brazo y el cuchillo y igual con laceration"): its knife arm before
 * its own eyes, moment by moment (client/AngryClient draws it there instead of the hand the game holds out: its skin's
 * own arm, bending at its elbow as client/BentLimbs has it, its knife in its fist as it is held for all to see).
 * <p>
 * Made as the motions others see are (client/AngryMotion, client/FollowUpMotion: keys gone through by a spline, slowed
 * into only where a key is a rest), and the same moments at the same ticks: its stab drawn back to its side and driven in,
 * point first, its edge under its blade, held in a moment and drawn out; its LACERATION's arm brought across before it to
 * its left and wound there, then one cut level from its left to its right, its edge going first, carried out past its
 * right side. Only numbers in here (tools/OwnEyesPreview draws these same takes, to work on them).
 * <p>
 * What a moment says: where its fist holds its knife, from its eyes (to its right, up, ahead: blocks); which way its
 * forearm points from its elbow to its fist (round to its right, up: degrees; none: straight ahead); its forearm turned
 * about itself (none: its inner side up, where its upper arm folds to, its knife's edge down once it is cocked out along
 * it; a quarter turn to its left: its edge to its right, its blade level); its knife cocked in its fist (none: across its
 * forearm, towards its inner side; a quarter turn: straight out along it); its elbow bent.
 */
public final class AngryOwnEyes {

    /** What a moment of it says, in this order. */
    public static final int RIGHT = 0, UP = 1, AHEAD = 2, YAW = 3, PITCH = 4, ROLL = 5, WRIST = 6, ELBOW = 7, FLIP = 8, CHANNELS = 9;
    /** Its elbow: this far down its arm (pixels, as client/BentLimbs has it). */
    public static final float ELBOW_AT = 4;
    /** How big its arm and its knife are drawn (of their own size). */
    public static final float SIZE = 1;

    private AngryOwnEyes() {
    }

    /** A moment of it. */
    static final class Key {
        final float[] v = new float[CHANNELS];

        /** Where its fist is: to its right, up, ahead (blocks from its eyes). */
        Key at(float right, float up, float ahead) {
            v[RIGHT] = right;
            v[UP] = up;
            v[AHEAD] = ahead;
            return this;
        }

        /** Which way its forearm points (round to its right, up), and how it is turned about itself (degrees). */
        Key points(float yaw, float pitch, float roll) {
            v[YAW] = (float) Math.toRadians(yaw);
            v[PITCH] = (float) Math.toRadians(pitch);
            v[ROLL] = (float) Math.toRadians(roll);
            return this;
        }

        /** Its knife cocked so in its fist, its elbow bent so (radians). */
        Key holds(float wrist, float elbow) {
            v[WRIST] = wrist;
            v[ELBOW] = elbow;
            return this;
        }

        /** Its knife turned over about its own length in its fist (client/FollowUpMotion's flip: half a turn, its edge to the other side). */
        Key flipped(float turned) {
            v[FLIP] = turned;
            return this;
        }
    }

    static Key key() {
        return new Key();
    }

    /** Its moments at their ticks, gone through by a spline (as client/FollowUpMotion.Clip: level at a rest and where a value turns back). */
    public static final class Take {
        private final float[] times;
        private final float[][] values, slopes;
        /** How long it lasts (ticks). */
        public final float length;

        private Take(List<Float> at, List<Key> keys, List<Boolean> rests, float length) {
            int n = at.size();
            times = new float[n];
            values = new float[n][];
            slopes = new float[n][CHANNELS];
            for (int i = 0; i < n; i++) {
                times[i] = at.get(i);
                values[i] = keys.get(i).v;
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
        }

        /** The moment {@code t} ticks in. */
        public void sample(float t, float[] into) {
            int n = times.length;
            for (int c = 0; c < CHANNELS; c++) {
                if (t <= times[0]) {
                    into[c] = values[0][c];
                } else if (t >= times[n - 1]) {
                    into[c] = values[n - 1][c];
                } else {
                    int i = 0;
                    while (t > times[i + 1]) {
                        i++;
                    }
                    float h = times[i + 1] - times[i], s = (t - times[i]) / h, s2 = s * s, s3 = s2 * s;
                    into[c] = (2 * s3 - 3 * s2 + 1) * values[i][c] + (s3 - 2 * s2 + s) * h * slopes[i][c]
                            + (-2 * s3 + 3 * s2) * values[i + 1][c] + (s3 - s2) * h * slopes[i + 1][c];
                }
            }
            into[ELBOW] = Math.max(0, into[ELBOW]);
        }
    }

    static final class Maker {
        private final List<Float> at = new ArrayList<>();
        private final List<Key> keys = new ArrayList<>();
        private final List<Boolean> rests = new ArrayList<>();

        Maker pass(float tick, Key key) {
            return add(tick, key, false);
        }

        Maker rest(float tick, Key key) {
            return add(tick, key, true);
        }

        private Maker add(float tick, Key key, boolean rest) {
            if (!at.isEmpty() && tick <= at.get(at.size() - 1)) {
                throw new IllegalArgumentException("keys out of order at " + tick);
            }
            at.add(tick);
            keys.add(key);
            rests.add(rest);
            return this;
        }

        Take take(float length) {
            return new Take(at, keys, rests, length);
        }
    }

    // ---------------------------------------------------------------- its moments

    /** As the game holds its knife out, about: low at its right, its blade up; and gone down out of sight under that. */
    static Key held() {
        return key().at(0.5F, -0.6F, 0.64F).points(-14, 36, 6).holds(0.95F, 0.5F);
    }

    static Key gone() {
        return key().at(0.56F, -1.0F, 0.58F).points(-12, 40, 6).holds(0.9F, 0.5F);
    }

    /**
     * CRIPPLING STAB's (its stab lands on tick {@code at}; {@code length} ticks in all): its knife hit just over, its fist
     * is snatched back to its side, close under its right eye, its blade level and pointing at whom it hit; driven
     * straight in, point first, its edge under its blade, its arm all the way out; pressed in a little more and held,
     * shaking; drawn out, and down out of sight (its knife comes up again as the game holds it).
     */
    public static Take stab(float at, float length) {
        Key drawn = key().at(0.5F, -0.4F, 0.34F).points(-22, 8, -10).holds(1.5F, 0.6F);
        Key driven = key().at(0.31F, -0.34F, 0.86F).points(-23, 17, -16).holds(1.56F, 0.08F);
        Key pressed = key().at(0.29F, -0.325F, 0.95F).points(-23, 17, -19).holds(1.56F, 0.03F);
        Key out = key().at(0.36F, -0.4F, 0.72F).points(-20, 22, -8).holds(1.4F, 0.3F);
        return new Maker().rest(0, held()).rest(at - 1.3F, drawn).pass(at, driven).rest(at + 1.5F, pressed).rest(at + 5.5F, out)
                .pass(length - 2.5F, held()).rest(length, gone()).take(length);
    }

    /**
     * LACERATION's (its cut falls on tick {@code cut}; {@code length} ticks in all): its arm brought up across before it
     * to its left, its forearm level under its eyes, its blade out past its left side, its edge away from it; wound there,
     * further and further; then one cut level from its left to its right, all the way across before it, its edge going
     * first, its blade a little tipped for its flat to be seen; carried out past its right side; held; and down out of
     * sight.
     */
    public static Take lacerate(float cut, float length) {
        Key gathers = key().at(0.0F, -0.4F, 0.74F).points(-30, 30, -60).holds(1.2F, 0.4F);
        Key coiled = key().at(-0.34F, -0.36F, 0.7F).points(-52, 24, -100).holds(1.2F, 0.5F);
        Key wound = key().at(-0.42F, -0.35F, 0.68F).points(-58, 22, -105).holds(1.15F, 0.55F);
        Key through = key().at(0.05F, -0.38F, 0.92F).points(-2, 36, -90).holds(1.45F, 0.12F);
        Key out = key().at(0.78F, -0.36F, 0.5F).points(66, 22, -78).holds(1.4F, 0.15F);
        Key carried = key().at(1.0F, -0.55F, 0.36F).points(86, 8, -74).holds(1.3F, 0.2F);
        Key eased = key().at(0.6F, -0.56F, 0.6F).points(30, 30, -25).holds(1.05F, 0.4F);
        return new Maker().rest(0, held()).pass(cut * 0.22F, gathers).rest(cut * 0.5F, coiled).rest(cut - 1.3F, wound).pass(cut, through)
                .pass(cut + 1.4F, out).rest(cut + 3.2F, carried).rest(cut + 8, eased).pass(length - 3, held()).rest(length, gone()).take(length);
    }

    // ---------------------------------------------------------------- where that puts its arm

    /** Which way its forearm points at that moment, from its elbow to its fist (as its eyes see: x to its right, y up, z towards it). */
    public static Vector3f points(float[] v) {
        float cos = (float) Math.cos(v[PITCH]);
        return new Vector3f((float) Math.sin(v[YAW]) * cos, (float) Math.sin(v[PITCH]), -(float) Math.cos(v[YAW]) * cos);
    }

    /** Its forearm's inner side at that moment (square to the way it points): where its upper arm folds to, what its knife stands out towards before it is cocked. */
    public static Vector3f inner(float[] v) {
        Vector3f along = points(v), up = new Vector3f(0, 1, 0);
        up.sub(new Vector3f(along).mul(up.dot(along)));
        if (up.lengthSquared() < 1e-6F) {
            up.set(0, 0, 1);
        }
        up.normalize();
        Vector3f aside = new Vector3f(along).cross(up);
        return up.mul((float) Math.cos(v[ROLL])).add(aside.mul((float) Math.sin(v[ROLL])));
    }

    /**
     * From its arm's own space as if it were straight (blocks: a model's pixel a sixteenth; its shoulder's joint at none,
     * y down it to its hand, its inner side -z: what is in its fist, and its forearm from {@link #ELBOW_AT} on) to what
     * its eyes see (x to its right, y up, z towards it), at that moment: its fist's hold where it says, its forearm the
     * way it points, turned as it says.
     */
    public static Matrix4f forearm(float[] v) {
        Vector3f along = points(v), inner = inner(v), across = new Vector3f(inner).cross(along);
        Matrix4f turned = new Matrix4f().set(across.x, across.y, across.z, 0, along.x, along.y, along.z, 0, -inner.x, -inner.y, -inner.z, 0, 0, 0, 0, 1);
        return new Matrix4f().translation(v[RIGHT], v[UP], -v[AHEAD]).mul(turned).scale(SIZE)
                .translate(-FollowUpMotion.GRIP_X / 16, -FollowUpMotion.GRIP_Y / 16, -FollowUpMotion.GRIP_Z / 16);
    }

    /** ...and from its arm's own space as it is, bent at its elbow (what client/BentLimbs draws, its upper arm's): the same, its forearm turned back straight about its elbow. */
    public static Matrix4f arm(float[] v) {
        return forearm(v).translate(0, ELBOW_AT / 16, 0).rotateX(v[ELBOW]).translate(0, -ELBOW_AT / 16, 0);
    }

    /**
     * ...and from its knife's own place in its fist as it is held (its arm's own space, before it is cocked) to what its
     * eyes see: cocked as that moment says, out of the back of its fist as it is folded back along its forearm
     * (FollowUpMotion.gripOut), turned over about its own length (as client/BentLimbs.toForearm has it for all to see).
     */
    public static Matrix4f knife(float[] v) {
        return forearm(v).translate(FollowUpMotion.GRIP_X / 16, FollowUpMotion.GRIP_Y / 16, (FollowUpMotion.GRIP_Z + FollowUpMotion.gripOut(v[WRIST])) / 16)
                .rotateX(v[WRIST]).rotateZ(v[FLIP])
                .translate(-FollowUpMotion.GRIP_X / 16, -FollowUpMotion.GRIP_Y / 16, -FollowUpMotion.GRIP_Z / 16);
    }
}
