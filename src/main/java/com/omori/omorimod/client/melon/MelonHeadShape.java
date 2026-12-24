package com.omori.omorimod.client.melon;

import java.util.ArrayList;
import java.util.List;

/**
 * The melon mimic's head: one watermelon like any other, that opens across its middle, the cut to and fro all round it: pointed
 * teeth, up and down, that close into one another (the user, 2026-12-24: "debe ser una sandia normal que se abre por la mitad
 * dejando dientes puntiagudos"; the picture of OMORI's WATERMELON MIMIC they had sent is drawn from where it does not look like
 * one). In that mimic's colours: bright green and mint, violet lines between, its red inside. In little cubes ({@link #CELL}), their
 * faces made once: 16ths of a block, its front towards +z; its halves are hinged about (0, 0, 0), at its back.
 */
final class MelonHeadShape {

    /** One face: its corners (x, y, z four times), its colour, which way it looks (0 down, 1 up, 2 back, 3 front, 4 -x, 5 +x). */
    record Face(float[] at, int rgb, int side) {
    }

    static final float CELL = 1.5F;
    private static final int GREEN = 0x6CEB50, GREEN_DARK = 0x55C840, MINT = 0x84F0B8, MINT_DARK = 0x74CBA6, LINE = 0x33208A, FLESH = 0xF7324A, FLESH_DARK = 0xDC2850,
            FLESH_LIGHT = 0xFF5A50, SEED = 0x7A1250, PITH = 0xDCFFD0, DEEP = 0x9A1238, DEEPEST = 0x64082C;
    /** Its middle's depth, its radii (across and along; up). */
    private static final float MIDDLE = 18, WIDE = 21.75F, HIGH = 20.25F;
    /** What is hollow in it, of that. */
    private static final float HOLLOW = 0.77F, HOLLOW_HIGH = 0.66F;
    /** Its teeth: how many round it, how high each is, half (none at its hinge). */
    private static final int TEETH = 9;
    private static final float TOOTH = 7;

    static final List<Face> UP = half(true), DOWN = half(false);

    private MelonHeadShape() {
    }

    /** To and fro, -1 to 1. */
    private static float tri(float t) {
        float k = t - (float) Math.floor(t);
        return 4 * Math.abs(k - 0.5F) - 1;
    }

    /** Where one ends and the other begins there: its teeth, one right in front. */
    private static float jag(float x, float z) {
        float round = (float) Math.atan2(x, z - MIDDLE), most = Math.min(1, Math.max(0, (2.8F - Math.abs(round)) / 0.8F));
        return -TOOTH * most * tri((float) (round / (2 * Math.PI) * TEETH));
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

    /** Which of its stripes: from its stalk down, waving a little but by its teeth, each in the middle of one. */
    private static int stripe(float round, float y) {
        return Math.floorMod((int) Math.floor((round + 0.08F * (float) Math.sin(y * 0.6F) * Math.min(1, Math.abs(y) / HIGH * 1.6F) + Math.PI / (2 * TEETH)) / (Math.PI / TEETH)), 2 * TEETH);
    }

    private static int hash(int i, int j, int k) {
        return (i * 73856093 ^ j * 19349663 ^ k * 83492791) * 0x9E3779B1 >>> 16;
    }

    private static int colour(boolean upper, int i, int j, int k, int[] d) {
        float x = (i + 0.5F) * CELL, y = (j + 0.5F) * CELL, z = (k + 0.5F) * CELL;
        int hash = hash(i, j, k);
        // (Drawn over with a pencil, slanting.)
        boolean hatched = Math.floorMod(i - j + (hash & 1), 5) == 0;
        float skin = out(x, y, z);
        if (out(x + d[0] * CELL, y + d[1] * CELL, z + d[2] * CELL) <= 1) {
            // Inside: its rind, the pale of it, its red, darker down its throat.
            if (skin > 0.95F) {
                return hatched ? GREEN_DARK : GREEN;
            }
            if (skin > 0.86F) {
                return PITH;
            }
            float deep = (float) Math.hypot(x, z - MIDDLE) / WIDE;
            return hash % 13 == 0 && deep > 0.3F ? SEED : deep < 0.34F ? hatched ? DEEPEST : DEEP : hatched ? FLESH_DARK : hash % 7 == 0 ? FLESH_LIGHT : FLESH;
        }
        float round = (float) Math.atan2(x, z - MIDDLE), wide = Math.max(4, (float) Math.hypot(x, z - MIDDLE)), step = CELL * 0.5F / wide;
        // (The line of its mouth, along each half's teeth.)
        if (Math.abs(y - jag(x, z)) < CELL * 1.6F) {
            return LINE;
        }
        int is = stripe(round, y);
        if (wide > 9 && is != stripe(round + 2 * step, y)) {
            return LINE;
        }
        return is % 2 == 0 ? hatched ? GREEN_DARK : GREEN : hatched ? MINT_DARK : MINT;
    }

    private static List<Face> half(boolean upper) {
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
                            is = colour(upper, i - n / 2, j - n, k - 10, d);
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
