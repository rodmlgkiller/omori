package com.omori.omorimod.client;

import com.omori.omorimod.client.AngryOwnEyes.Key;
import com.omori.omorimod.client.AngryOwnEyes.Maker;
import com.omori.omorimod.client.AngryOwnEyes.Take;
import com.omori.omorimod.stranger.StrangerDuel;

import static com.omori.omorimod.client.AngryOwnEyes.AHEAD;
import static com.omori.omorimod.client.AngryOwnEyes.CHANNELS;
import static com.omori.omorimod.client.AngryOwnEyes.ELBOW;
import static com.omori.omorimod.client.AngryOwnEyes.PITCH;
import static com.omori.omorimod.client.AngryOwnEyes.RIGHT;
import static com.omori.omorimod.client.AngryOwnEyes.UP;
import static com.omori.omorimod.client.AngryOwnEyes.key;

/**
 * STRANGER under half its HEART, its third clash and what ends it, as OMORI's own player sees them (the user,
 * 2026-12-28: "en esta parte la camara del jugador estara en primera persona"): its two arms before its own eyes, moment
 * by moment, made as client/AngryOwnEyes' takes are (its knife arm a right arm, its other one said the same way and
 * drawn the other way round), on the same ticks as the motions others see (client/StrangerMotion). Its knife held across
 * before STRANGER's shears, its other hand under its blade; flung apart as it is taken off its feet; up again to meet the
 * shears; giving as they are driven through; drawn back for the STAB in its fury.
 */
public final class StrangerOwnEyes {

    private StrangerOwnEyes() {
    }

    // ---------------------------------------------------------------- holding the shears off

    /** Its knife across under its eyes, from its right, its blade to its left, the shears coming down on it. */
    private static Key across() {
        return key().at(0.3F, -0.2F, 0.6F).points(-22, 58, -92).holds(0.32F, 0.55F);
    }

    /** ...its other hand braced under its blade, out by its point. */
    private static Key braced() {
        return key().at(0.22F, -0.19F, 0.57F).points(-20, 50, 20).holds(0.0F, 0.6F);
    }

    /**
     * Holding them off, {@code t} ticks in: {@code push} the more it is giving way, {@code struck} the more a blow has just
     * come down on it (1: now). Into {@code knife} (its knife arm's) and {@code hand} (its other one's).
     */
    public static void pinned(float t, float push, float struck, float[] knife, float[] hand) {
        System.arraycopy(across().v, 0, knife, 0, CHANNELS);
        System.arraycopy(braced().v, 0, hand, 0, CHANNELS);
        for (float[] v : new float[][]{knife, hand}) {
            float side = v == knife ? 0 : 1;
            v[AHEAD] -= 0.1F * Math.max(0, push) - 0.04F * Math.min(0, push) + 0.07F * struck;
            v[UP] -= 0.035F * Math.max(0, push) + 0.05F * struck;
            v[ELBOW] += 0.28F * Math.max(0, push) + 0.35F * struck;
            v[PITCH] -= 0.12F * struck;
            float much = 0.004F * (1 + 1.5F * Math.max(0, push) + 2 * struck);
            v[RIGHT] += much * (float) Math.sin(t * 2.7F + side * 2);
            v[UP] += much * (float) Math.sin(t * 3.3F + 1 + side);
        }
    }

    // ---------------------------------------------------------------- taken off its feet

    /** Its knife arm through the tackle (on StrangerDuel.TACKLE's ticks). */
    public static Take tackledKnife() {
        return new Maker().rest(0, key().at(0.24F, 0.0F, 0.58F).points(-40, 36, -95).holds(0.3F, 0.55F))
                .pass(4, key().at(0.16F, -0.04F, 0.82F).points(-32, 22, -95).holds(0.25F, 0.2F))
                .rest(10, key().at(0.42F, -0.38F, 0.62F).points(-18, 30, -30).holds(0.9F, 0.5F))
                .rest(StrangerDuel.TACKLE_HITS - 3, key().at(0.28F, -0.24F, 0.66F).points(-28, 32, -80).holds(0.5F, 0.4F))
                .pass(StrangerDuel.TACKLE_HITS + 2, key().at(0.74F, 0.08F, 0.46F).points(34, 44, 20).holds(1.2F, 0.2F))
                .pass(StrangerDuel.TACKLE_HITS + 6, key().at(0.84F, -0.22F, 0.4F).points(46, 24, 30).holds(1.2F, 0.2F))
                .rest(StrangerDuel.TACKLE_HITS + 10, key().at(0.7F, -0.52F, 0.46F).points(14, 30, 0).holds(1.0F, 0.5F))
                .pass(StrangerDuel.TACKLE_RAISE + 9, key().at(0.44F, -0.32F, 0.56F).points(-22, 46, -60).holds(0.6F, 0.6F))
                .rest(StrangerDuel.TACKLE_STABS, key().at(0.3F, -0.14F, 0.66F).points(-22, 62, -92).holds(0.3F, 0.5F))
                .pass(StrangerDuel.TACKLE_STABS + 2, key().at(0.27F, -0.23F, 0.48F).points(-22, 54, -92).holds(0.3F, 1.0F))
                .rest(StrangerDuel.TACKLE, across()).take(StrangerDuel.TACKLE);
    }

    /** ...and its other one. */
    public static Take tackledHand() {
        return new Maker().rest(0, key().at(0.28F, -0.1F, 0.52F).points(-36, 40, 0).holds(0.0F, 0.7F))
                .pass(4, key().at(0.18F, -0.06F, 0.76F).points(-28, 24, 0).holds(0.0F, 0.2F))
                .rest(10, key().at(0.5F, -0.55F, 0.5F).points(-10, 20, 0).holds(0.0F, 0.5F))
                .rest(StrangerDuel.TACKLE_HITS - 3, key().at(0.3F, -0.26F, 0.62F).points(-30, 38, 10).holds(0.0F, 0.6F))
                .pass(StrangerDuel.TACKLE_HITS + 2, key().at(0.76F, 0.02F, 0.46F).points(36, 42, -20).holds(0.0F, 0.2F))
                .pass(StrangerDuel.TACKLE_HITS + 6, key().at(0.86F, -0.28F, 0.4F).points(44, 20, -30).holds(0.0F, 0.2F))
                .rest(StrangerDuel.TACKLE_HITS + 10, key().at(0.72F, -0.58F, 0.46F).points(14, 26, 0).holds(0.0F, 0.5F))
                .pass(StrangerDuel.TACKLE_RAISE + 9, key().at(0.42F, -0.34F, 0.54F).points(-18, 44, 10).holds(0.0F, 0.7F))
                .rest(StrangerDuel.TACKLE_STABS, key().at(0.24F, -0.2F, 0.62F).points(-20, 56, 20).holds(0.0F, 0.55F))
                .pass(StrangerDuel.TACKLE_STABS + 2, key().at(0.22F, -0.3F, 0.46F).points(-22, 46, 20).holds(0.0F, 1.1F))
                .rest(StrangerDuel.TACKLE, braced()).take(StrangerDuel.TACKLE);
    }

    // ---------------------------------------------------------------- the shears through

    /** Its knife arm as the shears are driven through (PLUNGE_AT), then off it and up (on PIN_RELEASE's ticks). */
    public static Take plungeKnife() {
        return new Maker().rest(0, across()).rest(3.5F, key().at(0.3F, -0.19F, 0.52F).points(-22, 55, -92).holds(0.3F, 0.8F))
                .pass(StrangerDuel.PLUNGE_AT + 1, key().at(0.72F, -0.3F, 0.46F).points(40, 16, 30).holds(1.2F, 0.3F))
                .rest(12, key().at(0.2F, -0.42F, 0.44F).points(-64, 18, -30).holds(0.9F, 1.5F))
                .rest(26, key().at(0.22F, -0.45F, 0.44F).points(-64, 16, -30).holds(0.9F, 1.55F))
                .pass(35, key().at(0.52F, -0.66F, 0.54F).points(6, -20, -10).holds(1.0F, 0.6F))
                .rest(StrangerDuel.PIN_RELEASE, AngryOwnEyes.gone()).take(StrangerDuel.PIN_RELEASE);
    }

    public static Take plungeHand() {
        return new Maker().rest(0, braced()).rest(3.5F, key().at(0.24F, -0.26F, 0.5F).points(-20, 48, 20).holds(0.0F, 0.85F))
                .pass(StrangerDuel.PLUNGE_AT + 1, key().at(0.68F, -0.34F, 0.44F).points(36, 12, -20).holds(0.0F, 0.3F))
                .rest(12, key().at(0.1F, -0.46F, 0.42F).points(-58, 24, 0).holds(0.0F, 1.6F))
                .rest(26, key().at(0.12F, -0.5F, 0.42F).points(-58, 22, 0).holds(0.0F, 1.65F))
                .pass(35, key().at(0.55F, -0.7F, 0.52F).points(8, -24, 0).holds(0.0F, 0.6F))
                .rest(StrangerDuel.PIN_RELEASE, key().at(0.6F, -1.1F, 0.55F).points(0, 30, 0).holds(0.0F, 0.5F)).take(StrangerDuel.PIN_RELEASE);
    }

    // ---------------------------------------------------------------- held 7 seconds: its fury

    /** Its knife arm in its fury (before the black, BLACK_AT): the shears thrown up, its knife drawn back to STAB. */
    public static Take furyKnife() {
        return new Maker().rest(0, across()).pass(4, key().at(0.2F, -0.02F, 0.84F).points(-26, 40, -90).holds(0.3F, 0.15F))
                .rest(10, key().at(0.5F, -0.2F, 0.4F).points(-24, 10, -12).holds(1.5F, 0.65F))
                .rest(StrangerDuel.BLACK_AT, key().at(0.53F, -0.18F, 0.36F).points(-25, 10, -14).holds(1.52F, 0.7F))
                .take(StrangerDuel.BLACK_AT);
    }

    /** ...and its other one, thrown up into STRANGER and holding on to it. */
    public static Take furyHand() {
        return new Maker().rest(0, braced()).pass(4, key().at(0.14F, 0.0F, 0.84F).points(-18, 40, 0).holds(0.0F, 0.15F))
                .rest(10, key().at(0.2F, -0.14F, 0.78F).points(-20, 30, 0).holds(0.0F, 0.1F))
                .rest(StrangerDuel.BLACK_AT, key().at(0.2F, -0.13F, 0.8F).points(-20, 30, 0).holds(0.0F, 0.1F))
                .take(StrangerDuel.BLACK_AT);
    }
}
