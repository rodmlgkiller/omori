package com.omori.omorimod.client.stranger;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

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
 * faces it, y up, z towards them): limp, leaning out from the wall, its arms drawn out straight by the two RED HANDS that
 * pull at them (the user, 2026-12-31: "con 2 manos rojas tirandole de los brazos"). It does not struggle (the user,
 * 2027-01-01: "que stranger no forcejee al estar colgado en la church of something"): they pull evenly, it sways a very
 * little, slowly, its head and its legs coming after. Roused (it is being talked to, or about to be), its head turns to
 * whoever it is and its eye is lit; no more than that. Told by the time and that alone: the same whenever it is asked, so
 * that a drop falls from where it was let go.
 */
final class HungPose {

    /** How hard the hands pull (of 1: as far as its arms go), and how much that comes and goes. */
    private static final float PULL = 0.86F, GIVES = 0.05F;
    /** How long its head and its legs come after the rest of it (s). */
    private static final double AFTER = 1.1;

    /** Where each piece is, and its turn alone. */
    final Matrix4f[] at = new Matrix4f[PIECES], turned = new Matrix4f[PIECES];
    /** How hard its right arm and its left are being pulled (0 to 1). */
    final float right, left;
    /** How lit its eye is (0 to 1). */
    final float eye;

    /** Left alone. */
    HungPose(double t) {
        this(t, 0, null);
    }

    /** ...or as roused as {@code roused} (0 to 1), its face turned to {@code to} (in these pixels; null: nobody). */
    HungPose(double t, float roused, @Nullable Vector3f to) {
        right = PULL + GIVES * sin(t * 0.43 + 0.6);
        left = PULL + GIVES * sin(t * 0.37 + 3.1);
        float sway = sway(t), late = sway(t - AFTER), slow = sin(t * 0.55 + 2);
        eye = Math.max(0, roused - (roused > 0 && HungBody.hash((int) Math.floor(t * 17) & 0xFFFF, 5) < 0.12F ? 0.35F : 0));

        // Its chest, held by what is round it.
        Matrix4f chest = new Matrix4f().translate(0.4F * sway, 0.2F * slow, 0.15F * slow).translate(0, -5, 0);
        Matrix4f chestTurn = turn(30 + 0.8F * slow, 2.0F * sway, 1.5F * sway);
        chest.mul(chestTurn).translate(0, 5, 0);
        put(TORSO, chest, new Vector3f(0, 0, 0), chestTurn);

        // Its head, hanging, tipped over; or turned to who is there.
        Vector3f neck = new Vector3f(0, -0.5F, 0.2F);
        float nod = 52 + 1.2F * slow, round = 9 + 2 * late, tip = 15 + 2.5F * late;
        if (to != null && roused > 0) {
            Vector3f way = new Vector3f(to).sub(chest.transformPosition(neck, new Vector3f()).add(0, 4, 0)).normalize();
            float over = (float) Math.toDegrees(Math.asin(-way.y)), aside = (float) Math.toDegrees(Math.atan2(way.x, way.z));
            nod += (Math.max(-8, Math.min(70, over)) - nod) * roused;
            round += (Math.max(-55, Math.min(55, aside)) - round) * roused;
            tip += (5 + 1.5F * late - tip) * roused;
        }
        put(HEAD, chest, neck, turn(nod, round, tip));

        // Its arms: up and out, drawn straight.
        arm(chest, -1, right, RIGHT_ARM, RIGHT_FOREARM, sway);
        arm(chest, 1, left, LEFT_ARM, LEFT_FOREARM, sway);

        // Its legs, held apart by the ankles: heavy.
        put(RIGHT_THIGH, chest, new Vector3f(-2, -12, 0), turn(-13, 14, -21 + 1.2F * late));
        put(RIGHT_SHIN, at[RIGHT_THIGH], new Vector3f(0, -6, 0), turn(18 + 1.2F * slow, 10, -11 + 2.4F * late));
        put(LEFT_THIGH, chest, new Vector3f(2, -12, 0), turn(-8, -12, 24 + 1.2F * late));
        put(LEFT_SHIN, at[LEFT_THIGH], new Vector3f(0, -6, 0), turn(24 - 1.2F * slow, -8, 15 + 2.4F * late));
    }

    /** How it sways (-1 to 1, its left over 0): some ten seconds there and back, never quite the same. */
    private static float sway(double t) {
        return 0.65F * sin(t * 0.61) + 0.35F * sin(t * 0.37 + 1.3);
    }

    private void arm(Matrix4f chest, int side, float pulled, int upper, int lower, float sway) {
        float out = 90 + (side < 0 ? 9 : 13) * (1 - pulled) + 21 * pulled + side * 0.5F * sway;
        float fore = 90 + (side < 0 ? 37 : 29) * (1 - pulled) + 23 * pulled + side * 0.5F * sway;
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

    static float sin(double a) {
        return (float) Math.sin(a);
    }

    static float smooth(float k) {
        float c = Math.max(0, Math.min(1, k));
        return c * c * (3 - 2 * c);
    }
}
