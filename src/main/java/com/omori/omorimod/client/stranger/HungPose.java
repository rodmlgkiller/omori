package com.omori.omorimod.client.stranger;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import static com.omori.omorimod.client.stranger.HungBody.HEAD;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_ARM;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_FOREARM;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_SHIN;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_THIGH;
import static com.omori.omorimod.client.stranger.HungBody.PIECES;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_ARM;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_FOREARM;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_SHIN;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_THIGH;
import static com.omori.omorimod.client.stranger.HungBody.TORSO;

/**
 * How STRANGER hangs at a moment ({@link HungBody}'s pieces, in the body's pixels about its neck: x to the right of whoever
 * faces it, y up, z towards them): limp, leaning out from the wall, its arms held out by the two RED HANDS that pull at them
 * in turn (the user, 2026-12-31: "con 2 manos rojas tirandole de los brazos"), now and then both at once. What they pull at
 * gives; its head and its legs come after, and swing. All of it told by the time alone (seconds): the same for whenever it is
 * asked, so that a drop falls from where it was let go.
 */
final class HungPose {

    /** The time from one tug to the next (s), and what they do, over and over: 1 its right arm, 2 its left, 3 both, 0 a rest. */
    static final double TURN = 1.45;
    private static final int[] TUGS = {1, 2, 1, 2, 3, 0, 2, 1};
    /** A tug: how long it takes to be all of itself, until when it holds, when it is over (s). */
    private static final double PULLED = 0.17, HOLDS = 0.78, GIVES = 1.32;
    /** Which turn of them it lifts its head at, its eye lit a moment. */
    private static final int STIRS = 5;

    /** Where each piece is, and its turn alone. */
    final Matrix4f[] at = new Matrix4f[PIECES], turned = new Matrix4f[PIECES];
    /** How hard its right arm and its left are being pulled (0 to 1). */
    final float right, left;
    /** How lit its eye is (0 to 1). */
    final float eye;

    HungPose(double t) {
        right = tug(t, 1);
        left = tug(t, 2);
        float pull = left - right, both = Math.min(right, left), either = Math.max(right, left);
        float sway = sin(t * 0.83) * 0.6F + sin(t * 0.49 + 1.3) * 0.4F, slow = sin(t * 0.61 + 2), swing = swing(t, 0, 0.95, 1.5), late = swing(t, 0.13, 0.95, 1.3);
        double stir = t / TURN - 8 * Math.floor(t / TURN / 8) - STIRS;
        float up = smooth((float) (stir / 0.45)) * (1 - smooth((float) ((stir - 1.0) / 0.5)));
        eye = Math.max(0, up - (HungBody.hash((int) Math.floor(t * 17) & 0xFFFF, 5) < 0.3F ? 0.5F : 0));

        // Its chest, held by what is round it: gives to whoever pulls, its top more than its hips.
        Matrix4f chest = new Matrix4f().translate(3.1F * pull + 0.6F * sway - 0.7F * swing, 1.4F * both + 0.4F * either + 0.25F * slow, 0.5F * slow + 1.6F * both)
                .translate(0, -5, 0);
        Matrix4f chestTurn = turn(28 + 1.5F * slow - 11 * both, 12 * pull + 2.5F * sway, -9.5F * pull + 1.8F * sway - 3.6F * swing);
        chest.mul(chestTurn).translate(0, 5, 0);
        put(TORSO, chest, new Vector3f(0, 0, 0), chestTurn);

        // Its head, hanging: comes after the rest, and tips over.
        float nod = 27 + 6 * Math.abs(late) - 15 * both * (1 - 0.5F * up) - 21 * up, tip = 13 - 9 * up + 17 * late + 5 * pull + 3 * sway;
        put(HEAD, chest, new Vector3f(0, -0.5F, 0.2F), turn(nod, 7 - 6 * up + 7 * late + 3 * slow, tip));

        // Its arms: up and out; bent a little at the elbow until they are pulled straight.
        arm(chest, -1, right, RIGHT_ARM, RIGHT_FOREARM, sway, swing);
        arm(chest, 1, left, LEFT_ARM, LEFT_FOREARM, sway, swing);

        // Its legs, held apart by the ankles: heavy, swinging the last.
        float kick = both * (1 - both) * 4;
        put(RIGHT_THIGH, chest, new Vector3f(-2, -12, 0), turn(-13 - 9 * kick, 14, -21 + 2.5F * sway + 6 * swing + 4 * pull));
        put(RIGHT_SHIN, at[RIGHT_THIGH], new Vector3f(0, -6, 0), turn(17 + 14 * kick + 2 * slow, 10, -11 + 2 * sway + 12 * late + 5 * pull));
        put(LEFT_THIGH, chest, new Vector3f(2, -12, 0), turn(-8 - 5 * kick, -12, 24 + 2 * sway + 6 * swing + 4 * pull));
        put(LEFT_SHIN, at[LEFT_THIGH], new Vector3f(0, -6, 0), turn(24 + 8 * kick - 2 * slow, -8, 15 + 2 * sway + 12 * late + 5 * pull));
    }

    private void arm(Matrix4f chest, int side, float pulled, int upper, int lower, float sway, float swing) {
        float out = 90 + (side < 0 ? 9 : 13) * (1 - pulled) + 21 * pulled + side * (0.8F * sway + 1.2F * swing);
        float fore = 90 + (side < 0 ? 37 : 29) * (1 - pulled) + 23 * pulled + side * 0.8F * sway;
        // (Pulled, it comes a little out of its shoulder.)
        Vector3f shoulder = new Vector3f(side * (5.15F + 0.45F * pulled), -2, 0);
        put(upper, chest, shoulder, turn(0, side * (7 - 5 * pulled), side * out));
        put(lower, at[upper], new Vector3f(0, -4 - 0.25F * pulled, 0), turn(0, side * (-9 + 6 * pulled), side * fore));
    }

    /** That piece's joint at that point of {@code on}, and it turned so, whichever way that one is. */
    private void put(int piece, Matrix4f on, Vector3f joint, Matrix4f turn) {
        Vector3f where = on.transformPosition(joint, new Vector3f());
        turned[piece] = turn;
        at[piece] = new Matrix4f().translation(where).mul(turn);
    }

    /** Tipped over towards whoever faces it, turned to its left, tipped to the left as they see it (degrees): one after the other. */
    private static Matrix4f turn(float over, float round, float aside) {
        float rad = (float) Math.PI / 180;
        return new Matrix4f().rotateZ(aside * rad).rotateY(round * rad).rotateX(over * rad);
    }

    /** A point of that piece's, where it is now. */
    Vector3f point(int piece, float x, float y, float z) {
        return at[piece].transformPosition(x, y, z, new Vector3f());
    }

    /** Where its SOMETHING is, as in the fight (client/StrangerWounds): its drawing's pixels from the middle of STRANGER's hips. */
    Matrix4f something() {
        return new Matrix4f(at[TORSO]).translate(0, HungTendrils.HIPS, 0).scale(com.omori.omorimod.client.something.BasilSomethingRound.SCALE);
    }

    /** A way of that piece's, as it is turned now. */
    Vector3f way(int piece, float x, float y, float z) {
        return turned[piece].transformDirection(x, y, z, new Vector3f());
    }

    // ---------------------------------------------------------------- the tugs

    private static int what(long turn) {
        return TUGS[(int) Math.floorMod(turn, (long) TUGS.length)];
    }

    /** When that turn's tug begins (s): not quite to time. */
    private static double begins(long turn) {
        return (turn + 0.16 * HungBody.hash((int) turn, 1)) * TURN;
    }

    private static float hard(long turn) {
        return what(turn) == 3 ? 1 : 0.72F + 0.2F * HungBody.hash((int) turn, 2);
    }

    /** How hard that hand (1: at its right arm, 2: its left) pulls: at once, held trembling, given way slowly. */
    static float tug(double t, int hand) {
        float most = 0;
        for (long turn = (long) Math.floor(t / TURN) - 1; turn <= Math.floor(t / TURN); turn++) {
            double since = t - begins(turn);
            if ((what(turn) & hand) == 0 || since <= 0 || since >= GIVES) {
                continue;
            }
            float now = since < PULLED ? sin(since / PULLED * Math.PI / 2) : since < HOLDS ? 1 - 0.07F * Math.abs(sin(since * 43))
                    : 1 - smooth((float) ((since - HOLDS) / (GIVES - HOLDS)));
            most = Math.max(most, now * hard(turn));
        }
        return most;
    }

    /** What the tugs leave it swinging, so many times a second, dying away: towards its left (over 0) or its right. */
    private static float swing(double t, double after, double often, double dies) {
        float sum = 0;
        long now = (long) Math.floor(t / TURN);
        for (long turn = now - 4; turn <= now; turn++) {
            int what = what(turn);
            float way = what == 1 ? -1 : what == 2 ? 1 : 0;
            double since = t - after - begins(turn);
            if (way != 0 && since > 0) {
                sum += (float) (way * hard(turn) * Math.exp(-dies * since) * Math.sin(2 * Math.PI * often * since));
                // (Let go again: back the other way.)
                double let = since - HOLDS;
                if (let > 0) {
                    sum -= (float) (0.55 * way * hard(turn) * Math.exp(-dies * let) * Math.sin(2 * Math.PI * often * let));
                }
            }
        }
        return sum;
    }

    /** Whether a tug begins between those moments: how hard (0: none). For what is heard of them. */
    static float begun(double from, double to) {
        for (long turn = (long) Math.floor(from / TURN) - 1; turn <= Math.floor(to / TURN); turn++) {
            if (what(turn) != 0 && begins(turn) > from && begins(turn) <= to) {
                return hard(turn);
            }
        }
        return 0;
    }

    static float sin(double a) {
        return (float) Math.sin(a);
    }

    static float smooth(float k) {
        float c = Math.max(0, Math.min(1, k));
        return c * c * (3 - 2 * c);
    }
}
