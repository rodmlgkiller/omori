package com.omori.omorimod.client.melon;

import java.util.ArrayList;
import java.util.List;

/**
 * The melon mimic's head: one watermelon like any other, that opens across its middle, the cut jagged all round it: teeth, up
 * and down (the user, 2026-12-24: "debe ser una sandia normal que se abre por la mitad dejando dientes puntiagudos"). In the
 * mod's own watermelons' colours (tools/Watermelon: the green, the CHARMS' blue), its stripes as theirs, so it is one of them
 * and not another thing (the user, 2026-12-26: "la cabeza tiene una paleta de colores muy diferente"); split here and there,
 * its red dark inside and its throat nearly black. In little cubes ({@link #CELL}), their faces made once: 16ths of a block,
 * its front towards +z; its halves are hinged about (0, 0, 0), at its back.
 */
final class MelonHeadShape {

    /** One face: its corners (x, y, z four times), its colour, which way it looks (0 down, 1 up, 2 back, 3 front, 4 -x, 5 +x). */
    record Face(float[] at, int rgb, int side) {
    }

    static final float CELL = 1.5F;
    /** Outline, rind, stripes, flesh: green, and the CHARMS' blue (tools/Watermelon's KINDS). */
    private static final int[][] KINDS = {{0x35541B, 0xABFF8E, 0x92D457, 0xFF5E55}, {0x00256F, 0x6CFDFF, 0x09B2FF, 0xFF55DD}};
    /** Its middle's depth, its radii (across and along; up). */
    static final float MIDDLE = 18, WIDE = 21.75F, HIGH = 20.25F;
    /** What is hollow in it, of that. */
    private static final float HOLLOW = 0.77F, HOLLOW_HIGH = 0.66F;
    /** Its teeth: how many round it, how high they are, half (none at its hinge). */
    private static final int TEETH = 11;
    private static final float TOOTH = 7;
    /** Where it is split: each a jagged line, round it (radians, 0 its front) and up (of HIGH). */
    private static final float[][][] SPLITS = {
            {{-0.55F, 0.92F}, {-0.38F, 0.66F}, {-0.6F, 0.5F}, {-0.45F, 0.34F}},
            {{1.7F, 0.6F}, {1.45F, 0.4F}, {1.75F, 0.18F}},
            {{-1.9F, -0.3F}, {-1.6F, -0.55F}, {-1.75F, -0.8F}}};

    private static final List<Face>[] HALVES = halves();

    private MelonHeadShape() {
    }

    static List<Face> half(boolean upper, boolean charm) {
        return HALVES[(charm ? 2 : 0) + (upper ? 0 : 1)];
    }

    @SuppressWarnings("unchecked")
    private static List<Face>[] halves() {
        List<Face>[] all = new List[4];
        for (int i = 0; i < 4; i++) {
            all[i] = make(i % 2 == 0, KINDS[i / 2]);
        }
        return all;
    }

    private static float chance(int n) {
        return ((n * 0x9E3779B1) >>> 20 & 1023) / 1023F;
    }

    /** Where one half ends and the other begins, {@code round} it: its teeth, uneven, one right in front. */
    static float jag(float round) {
        float most = Math.min(1, Math.max(0, (2.8F - Math.abs(round)) / 0.8F)), t = (float) (round / (2 * Math.PI) * TEETH);
        float k = t - (float) Math.floor(t);
        return -TOOTH * most * (4 * Math.abs(k - 0.5F) - 1) * (0.65F + 0.7F * chance((int) Math.floor(t) + 31));
    }

    /** A place on its rim, {@code round} it, so far out of its middle (1: its skin). */
    static float[] rim(float round, float out) {
        return new float[]{(float) Math.sin(round) * WIDE * out, jag(round), MIDDLE + (float) Math.cos(round) * WIDE * out};
    }

    private static float jag(float x, float z) {
        return jag((float) Math.atan2(x, z - MIDDLE));
    }

    private static boolean in(boolean upper, float x, float y, float z) {
        return out(x, y, z) <= 1 && (upper ? y >= jag(x, z) : y < jag(x, z)) && hollow(x, y, z) > 1;
    }

    /** How far out of its middle it is, 1: on its skin. */
    private static float out(float x, float y, float z) {
        return (float) Math.sqrt((x * x + (z - MIDDLE) * (z - MIDDLE)) / (WIDE * WIDE) + y * y / (HIGH * HIGH));
    }

    private static float hollow(float x, float y, float z) {
        return (float) Math.sqrt((x * x + (z - MIDDLE) * (z - MIDDLE)) / (WIDE * WIDE * HOLLOW * HOLLOW) + y * y / (HIGH * HIGH * HOLLOW_HIGH * HOLLOW_HIGH));
    }

    private static int hash(int i, int j, int k) {
        return (i * 73856093 ^ j * 19349663 ^ k * 83492791) * 0x9E3779B1 >>> 16;
    }

    /** How far (16ths) that place on its skin is from the nearest split. */
    private static float split(float round, float y) {
        float best = Float.MAX_VALUE, px = round * WIDE, py = y;
        for (float[][] line : SPLITS) {
            for (int i = 0; i + 1 < line.length; i++) {
                float ax = line[i][0] * WIDE, ay = line[i][1] * HIGH, bx = line[i + 1][0] * WIDE, by = line[i + 1][1] * HIGH;
                float dx = bx - ax, dy = by - ay, t = Math.max(0, Math.min(1, ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy)));
                best = Math.min(best, (float) Math.hypot(px - ax - dx * t, py - ay - dy * t));
            }
        }
        return best;
    }

    private static int shade(int rgb, float k) {
        return (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    private static int colour(int[] kind, int i, int j, int k, int[] d) {
        float x = (i + 0.5F) * CELL, y = (j + 0.5F) * CELL, z = (k + 0.5F) * CELL;
        int hash = hash(i, j, k), outline = kind[0], rind = kind[1], stripe = kind[2], flesh = kind[3];
        float skin = out(x, y, z);
        if (out(x + d[0] * CELL, y + d[1] * CELL, z + d[2] * CELL) <= 1) {
            // Inside: its rind, the pale of it, its gums by the teeth, its red, black down its throat.
            if (skin > 0.95F) {
                return rind;
            }
            if (skin > 0.88F) {
                return 0xD6E8C4;
            }
            float deep = (float) Math.hypot(x, z - MIDDLE) / WIDE;
            if (Math.abs(y - jag(x, z)) < CELL * 1.8F) {
                return shade(flesh, 0.42F + 0.08F * (hash % 3));
            }
            if (hash % 11 == 0 && deep > 0.3F) {
                return 0x140A0C;
            }
            return shade(flesh, deep < 0.34F ? 0.12F + 0.04F * (hash % 2) : deep < 0.56F ? 0.38F + 0.05F * (hash % 3) : 0.72F + 0.07F * (hash % 3));
        }
        float round = (float) Math.atan2(x, z - MIDDLE);
        float split = split(round, y);
        if (split < CELL * 0.55F) {
            return shade(flesh, 0.34F + 0.12F * (hash % 3));
        }
        if (split < CELL * 1.1F || Math.abs(y - jag(x, z)) < CELL * 1.3F || (float) Math.hypot(x, z - MIDDLE) < 4 && y > 0) {
            return outline;
        }
        // (As the block's: 8 stripes from top to bottom, their edges wavy.)
        double turn = Math.atan2(z - MIDDLE, x) / (2 * Math.PI) * 8;
        double wave = 0.09 * Math.sin((y + HIGH) / (2 * HIGH) * Math.PI * 2.4 + Math.floor(turn) * 1.7);
        double f = turn + wave - Math.floor(turn + wave);
        return f < 0.42 ? stripe : rind;
    }

    private static List<Face> make(boolean upper, int[] kind) {
        int n = 32;
        boolean[][][] solid = new boolean[n][2 * n][n + 10];
        // (x: -n/2 .. n/2; y: -n .. n; z: -10 .. n.)
        for (int i = 0; i < n; i++) for (int j = 0; j < 2 * n; j++) for (int k = 0; k < n + 10; k++) {
            solid[i][j][k] = in(upper, (i - n / 2 + 0.5F) * CELL, (j - n + 0.5F) * CELL, (k - 10 + 0.5F) * CELL);
        }
        int[][] sides = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};
        List<Face> faces = new ArrayList<>();
        for (int s = 0; s < 6; s++) {
            int[] d = sides[s];
            // (Along x, or z on its two sides: as many of one colour as there are in a row, one face.)
            boolean alongZ = s >= 4;
            int rows = alongZ ? n : n + 10, along = alongZ ? n + 10 : n;
            for (int j = 0; j < 2 * n; j++) for (int r = 0; r < rows; r++) {
                int from = -1, rgb = 0;
                for (int a = 0; a <= along; a++) {
                    int is = -1;
                    if (a < along) {
                        int i = alongZ ? r : a, k = alongZ ? a : r, ni = i + d[0], nj = j + d[1], nk = k + d[2];
                        if (solid[i][j][k] && (ni < 0 || nj < 0 || nk < 0 || ni >= n || nj >= 2 * n || nk >= n + 10 || !solid[ni][nj][nk])) {
                            is = colour(kind, i - n / 2, j - n, k - 10, d);
                        }
                    }
                    if (from >= 0 && is != rgb) {
                        faces.add(face(s, alongZ ? r - n / 2 : from - n / 2, alongZ ? r - n / 2 + 1 : a - n / 2, j - n, alongZ ? from - 10 : r - 10, alongZ ? a - 10 : r - 9, rgb));
                        from = -1;
                    }
                    if (is >= 0 && from < 0) {
                        from = a;
                        rgb = is;
                    }
                }
            }
        }
        return List.copyOf(faces);
    }

    private static Face face(int side, int i0, int i1, int j, int k0, int k1, int rgb) {
        float x0 = i0 * CELL, x1 = i1 * CELL, y0 = j * CELL, y1 = y0 + CELL, z0 = k0 * CELL, z1 = k1 * CELL;
        return new Face(switch (side) {
            case 0 -> new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1};
            case 1 -> new float[]{x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1};
            case 2 -> new float[]{x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0};
            case 3 -> new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1};
            case 4 -> new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0};
            default -> new float[]{x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0};
        }, rgb, side);
    }
}
