package com.omori.omorimod.client;

import java.util.function.Consumer;

/**
 * A heart with wings and a halo, breaking: what is seen of a player whom the one-shot guard has just kept alive
 * (followup/OneShotGuard; the user's: "en vez de salir el mensaje de did not succumb saldra un corazon con alas y una aureola
 * rompiendose haz el sprite de manera similar a los demas de efectos"). Over them it is drawn by client/WingedHearts, and on
 * their own screen; here is only how it goes, moment by moment:
 * <ol>
 * <li>it comes up, its wings opening, and beats (OMORI's heartbeat is heard as it does: its beats are that sound's);</li>
 * <li>it hovers there, its wings beating, its halo over it;</li>
 * <li>at its second beat it cracks, and its halo with it; it trembles, its wings fluttering; at the next it is cracked right
 * through;</li>
 * <li>at its third it breaks: its halves knocked apart as VULNERABLE's heart's are (client/VulnerableMarkers), its halo in two,
 * its wings torn off it and coming down slowly, their feathers about them, bits of it and of its halo thrown out.</li>
 * </ol>
 * Its pieces are pictures on the same grid as the other effects' hearts (textures/effect/winged_heart.png: tools/WingedHeartArt).
 * Nothing of Minecraft's is in here (tools/WingedHeartPreview draws these same numbers, to work on them).
 */
public final class WingedHeart {

    /** Its moments (ms): come up; cracked; cracked through; broken; the last of its pieces gone. */
    public static final int COMES = 260, CRACKS = 520, CRACKED = 780, BREAKS = 1020, LASTS = 2000;
    /** Its pictures, side by side, each in the middle of a cell of so many pixels. */
    public static final int CELL_W = 13, CELL_H = 12;
    public static final int HEART_LEFT = 0, HEART_RIGHT = 1, WHITE_LEFT = 2, WHITE_RIGHT = 3, CRACK = 4, CRACK_THROUGH = 5, WING_UP = 6, WING_OUT = 7, WING_DOWN = 8,
            HALO_LEFT = 9, HALO_RIGHT = 10, HALO_WHITE_LEFT = 11, HALO_WHITE_RIGHT = 12, FEATHER = 13, RED_BIT = 14, GOLD_BIT = 15,
            // (Both halves in one, for as long as it is whole: of two pieces side by side a line of what is behind could be seen between them.)
            HEART = 16, WHITE = 17, HALO = 18, HALO_WHITE = 19, PICTURES = 20;
    /** How far over its heart's middle its halo's is, and its wings' from it (to either side; up: as they are raised, out and lowered). */
    private static final float HALO_OVER = 8.6F, WING_ASIDE = 8.5F;
    private static final float[] WING_OVER = {4, 1, -1};
    /** Its wings' beat: which of their pictures, for how long each (ms). */
    private static final int[] FLAP = {WING_UP, WING_OUT, WING_DOWN, WING_OUT}, FLAP_MS = {90, 55, 90, 55};
    private static final int FLAP_ALL = 290;
    /** When it beats (ms), and how much bigger it goes each time: as the heartbeat is heard. */
    private static final int[] BEATS = {40, 290, CRACKS, CRACKED};
    private static final float[] BEAT = {0.2F, 0.08F, 0.24F, 0.16F};
    private static final int FEATHERS = 8, RED_BITS = 9, GOLD_BITS = 5;

    /**
     * One piece of it at a moment: which picture (the other way round or not), where its middle is from the heart's own (the
     * heart's pixels: to the right, down), how far round it is turned (radians, clockwise), how big, how much of it shows.
     */
    public record Piece(int picture, boolean mirrored, float x, float y, float turn, float size, float alpha) {
    }

    private WingedHeart() {
    }

    /** All there is of it {@code ms} after it began, what is behind first. Nothing once it is over. */
    public static void at(float ms, Consumer<Piece> out) {
        if (ms >= 0 && ms < BREAKS) {
            whole(ms, out);
        } else if (ms >= BREAKS && ms < LASTS) {
            broken(ms - BREAKS, out);
        }
    }

    private static float clamp(float v) {
        return Math.max(0, Math.min(1, v));
    }

    private static float sin(double turns) {
        return (float) Math.sin(turns * Math.PI * 2);
    }

    /** Up past 1 and back to it. */
    private static float springs(float k) {
        float b = k - 1;
        return 1 + 2.9F * b * b * b + 1.9F * b * b;
    }

    private static void whole(float ms, Consumer<Piece> out) {
        float k = clamp(ms / COMES), size = Math.max(0.05F, springs(k)), alpha = clamp(ms / 80);
        // Cracked, it trembles; more and more until it breaks.
        float shakes = ms < CRACKS ? 0 : ms < CRACKED ? 0.3F : 0.45F + 0.75F * (ms - CRACKED) / (BREAKS - CRACKED);
        float x = shakes * sin(ms / 47.0), y = 5 * (1 - k) * (1 - k) + 0.5F * shakes * sin(ms / 61.0 + 0.2);
        float beats = 0, white = 1 - ms / 190;
        for (int i = 0; i < BEATS.length; i++) {
            float since = (ms - BEATS[i]) / 170;
            if (since >= 0 && since < 1) {
                beats += BEAT[i] * (float) Math.sin(Math.PI * Math.sqrt(since));
            }
        }
        for (int cracks : new int[]{CRACKS, CRACKED}) {
            white = Math.max(white, ms < cracks ? 0 : 0.9F * (1 - (ms - cracks) / 120));
        }
        // Its wings: opening as it comes; beating; fluttering, once it is cracked through.
        int wing;
        float flap = 0;
        if (ms < COMES) {
            wing = ms < 70 ? WING_DOWN : ms < 130 ? WING_OUT : WING_UP;
        } else if (ms < CRACKED) {
            int at = (int) (ms - COMES) % FLAP_ALL, i = 0;
            while (at >= FLAP_MS[i]) {
                at -= FLAP_MS[i++];
            }
            wing = FLAP[i];
            // (It rises as they come down, and sinks as they go up.)
            flap = 0.7F * sin((ms - COMES) / FLAP_ALL - 0.15);
        } else {
            wing = (int) (ms - CRACKED) / 40 % 2 == 0 ? WING_UP : WING_OUT;
        }
        y -= flap;
        for (int side = -1; side <= 1; side += 2) {
            out.accept(new Piece(wing, side > 0, x + side * WING_ASIDE * size, y - WING_OVER[wing - WING_UP] * size, 0, size, alpha));
        }
        // Its halo, a little after it in all it does; askew once it is cracked.
        float tilt = ms < CRACKS ? 0.05F * sin(ms / 800.0) : ms < CRACKED ? 0.13F : -0.1F - 0.1F * sin(ms / 90.0);
        float over = HALO_OVER * size + 0.5F * sin(ms / 640.0 + 0.1), haloX = x * 0.6F - tilt * 2;
        out.accept(new Piece(HALO, false, haloX, y + flap * 0.5F - over, tilt, size, alpha));
        if (white > 0) {
            out.accept(new Piece(HALO_WHITE, false, haloX, y + flap * 0.5F - over, tilt, size, alpha * clamp(white)));
        }
        float big = size * (1 + beats);
        out.accept(new Piece(HEART, false, x, y, 0, big, alpha));
        if (ms >= CRACKS) {
            out.accept(new Piece(ms < CRACKED ? CRACK : CRACK_THROUGH, false, x, y, 0, big, 1));
        }
        if (white > 0) {
            out.accept(new Piece(WHITE, false, x, y, 0, big, alpha * clamp(white)));
        }
    }

    /** One of many, always the same: from 0 to 1. */
    private static float chance(int which, int salt) {
        int h = which * 374761393 + salt * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }

    private static void broken(float ms, Consumer<Piece> out) {
        float k = ms / (LASTS - BREAKS), s = ms / 1000;
        // The feathers they lose, behind them: thrown out of where they were, every way, then down from side to side.
        for (int i = 0; i < FEATHERS; i++) {
            int side = i % 2 == 0 ? -1 : 1;
            float a = chance(i, 1), b = chance(i, 2), c = chance(i, 3), way = 0.1F + (i / 2 + 0.6F * a) / (FEATHERS / 2F) * 0.8F;
            float far = (7 + 7 * b) * (1 - (float) Math.exp(-s * 6)), rocks = sin(s * (1 + 0.4 * c) + c);
            // ({@code way}: from out to the side, over, to in over the heart; half a turn.)
            out.accept(new Piece(FEATHER, side > 0, side * (WING_ASIDE + far * (float) Math.cos(way * Math.PI)) + 2 * rocks * clamp(s * 3),
                    -2 - far * (float) Math.sin(way * Math.PI) + (13 + 6 * a) * s * s + 6 * s, side * (c - 0.5F) + 0.6F * rocks, 1, clamp((1 - k) / (0.25F + 0.2F * b))));
        }
        // Its wings, torn off it: thrown up and out, then down slowly, each way in turn as something light comes down.
        float wings = clamp((1 - k) / 0.4F), slows = 1 - (float) Math.exp(-s * 5);
        int wing = ms < 110 ? WING_UP : ms < 300 ? WING_OUT : WING_DOWN;
        for (int side = -1; side <= 1; side += 2) {
            float late = side > 0 ? 0.13F : 0, sways = sin(s * 1.15 + late) * clamp(s * 3);
            out.accept(new Piece(wing, side > 0, side * (WING_ASIDE + 7.5F * slows) + 1.8F * sways, -3 - 4.5F * slows + 16 * s * s + side * 0.8F * s,
                    side * (0.1F + 0.2F * slows) + 0.26F * sways, 1, wings));
        }
        // Its halo in two, popped up off it, turning over as they fall.
        float halo = clamp((1 - k) / 0.35F);
        for (int half = 0; half < 2; half++) {
            int side = half == 0 ? -1 : 1;
            float hx = side * (0.6F + 10.5F * s), hy = -HALO_OVER - (30 + half * 6) * s + 44 * s * s, turn = side * (0.1F + (2.2F - half * 0.7F) * s);
            out.accept(new Piece(HALO_LEFT + half, false, hx, hy, turn, 1, halo));
            if (ms < 130) {
                out.accept(new Piece(HALO_WHITE_LEFT + half, false, hx, hy, turn, 1, 1 - ms / 130));
            }
        }
        // Bits of it and of its halo.
        for (int i = 0; i < RED_BITS + GOLD_BITS; i++) {
            boolean gold = i >= RED_BITS;
            float a = chance(i, 4), b = chance(i, 5), way = (gold ? -0.25F : -0.5F) + (gold ? i - RED_BITS + 0.5F : i + 0.5F) / (gold ? GOLD_BITS : RED_BITS) * (gold ? 0.5F : 1) + 0.04F * (a - 0.5F);
            float fast = (gold ? 20 : 27) + 20 * b, fades = clamp((0.62F + 0.2F * a - s) / 0.25F);
            if (fades > 0) {
                // (Round it, its upper side most: {@code way}, in turns from straight up.)
                out.accept(new Piece(gold ? GOLD_BIT : RED_BIT, false, fast * sin(way) * (1 - (float) Math.exp(-s * 3)) * 0.5F,
                        (gold ? -HALO_OVER : 0) - fast * sin(way + 0.25) * 0.55F * s - 9 * s + 55 * s * s, (a - 0.5F) * 8 * s, 1, fades));
            }
        }
        // Its halves, knocked apart, white for a moment.
        for (int half = 0; half < 2; half++) {
            int side = half == 0 ? -1 : 1;
            float hx = side * (0.7F + 8 * k), hy = -5.5F * k + 17 * k * k - side * 0.4F, size = 1 + 0.25F * clamp(1 - ms / 120), shows = 1 - k * k * k;
            out.accept(new Piece(HEART_LEFT + half, false, hx, hy, side * 1.15F * k, size, shows));
            if (ms < 210) {
                out.accept(new Piece(WHITE_LEFT + half, false, hx, hy, side * 1.15F * k, size, 1 - ms / 210));
            }
        }
    }
}
