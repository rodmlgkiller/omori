package com.omori.omorimod.client.stairs;

import java.util.ArrayList;
import java.util.List;

/**
 * A RED HAND with a body, for the staircase they make (client/stairs/StairHands): OMORI's own drawing over it and under it,
 * and round it, all along its edge, a slice of the same drawing (an arm from one side to the other: red, white, red), so
 * that from wherever it is seen it is what it is from over it, white with a red line round it, and not a red bar. Level on
 * top, as what is stood on; under it thinner at the fingers.
 *
 * <p>In the drawing's pixels: x across (0 its middle), y up its rows (0 its foot), z out of it (0 what it is drawn on, its
 * body under that).
 */
final class HandShape {

    /** A drawing is so many pixels each way. */
    static final int FRAME = 32;
    /**
     * How thick it is, in halves of a pixel, a column after another from its fingers' tips on: the rest of it as the last
     * (the user, 2027-01-01: "que las manos que ahora hacen de escalera sean la mitad de gruesas": whole pixels till then).
     */
    private static final int[] THICK = {3, 3, 4, 4, 5};
    private static final float HALF = 0.5F;
    /** Where in the sheet an arm (or a finger) of so many pixels is drawn across, from its one red side to the other: x, y of its first pixel. (As many as it has halves: its red lines half as thick too, and so white between them.) */
    private static final int[][] SLICES = {null, {9 * FRAME + 17, 3 * FRAME + 17}, null, {9 * FRAME + 13, 3 * FRAME + 5}, {9 * FRAME + 17, 3 * FRAME + 17}, {9 * FRAME + 14, 3 * FRAME + 13}};
    /** (So that a slice's end is never the pixel past it.) */
    private static final float IN = 0.02F;

    /** Whether a pixel of the sheet is there. */
    interface Sheet {
        boolean there(int x, int y);
    }

    private final List<float[]> faces = new ArrayList<>();

    private HandShape() {
    }

    /**
     * The drawing that begins there in the sheet, its fingers to its right or to its left: its faces, four points each,
     * of each point x, y, z and u, v (the sheet's pixels).
     */
    static float[][] of(Sheet sheet, int u, int v, boolean fingersRight) {
        HandShape shape = new HandShape();
        int[][] thick = new int[FRAME][FRAME];
        int first = FRAME, last = -1;
        for (int x = 0; x < FRAME; x++) {
            for (int y = 0; y < FRAME; y++) {
                if (sheet.there(u + x, v + y)) {
                    first = Math.min(first, x);
                    last = Math.max(last, x);
                }
            }
        }
        for (int x = first; x <= last; x++) {
            int from = fingersRight ? last - x : x - first;
            for (int y = 0; y < FRAME; y++) {
                thick[x][y] = sheet.there(u + x, v + y) ? THICK[Math.min(from, THICK.length - 1)] : 0;
            }
        }
        // Over it; and under it, a piece for each thickness.
        shape.drawn(first, last + 1, 0, u, v);
        for (int x = first; x <= last; ) {
            int from = x, deep = depth(thick, x);
            while (x <= last && depth(thick, x) == deep) {
                x++;
            }
            shape.drawn(from, x, -deep * HALF, u, v);
        }
        // Round it: every edge, as long as it goes on.
        for (int x = first; x <= last; x++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int y = 0; y < FRAME; ) {
                    int from = y, deep = thick[x][y], next = at(thick, x + side, y);
                    if (deep <= next) {
                        y++;
                        continue;
                    }
                    while (y < FRAME && thick[x][y] == deep && at(thick, x + side, y) == next) {
                        y++;
                    }
                    float at = x + (side < 0 ? 0 : 1) - FRAME / 2F;
                    shape.edge(at, FRAME - from, at, FRAME - y, next, deep);
                }
            }
        }
        for (int y = 0; y < FRAME; y++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int x = first; x <= last; ) {
                    int from = x, deep = thick[x][y], next = at(thick, x, y + side);
                    if (deep <= next) {
                        x++;
                        continue;
                    }
                    while (x <= last && thick[x][y] == deep && at(thick, x, y + side) == next) {
                        x++;
                    }
                    float at = FRAME - y - (side < 0 ? 0 : 1);
                    shape.edge(from - FRAME / 2F, at, x - FRAME / 2F, at, next, deep);
                }
            }
        }
        return shape.faces.toArray(float[][]::new);
    }

    private static int at(int[][] thick, int x, int y) {
        return x < 0 || y < 0 || x >= FRAME || y >= FRAME ? 0 : thick[x][y];
    }

    private static int depth(int[][] thick, int x) {
        int deep = 0;
        for (int y = 0; y < FRAME; y++) {
            deep = Math.max(deep, thick[x][y]);
        }
        return deep;
    }

    /** The drawing itself, from one of its columns to another, at a depth. */
    private void drawn(int from, int to, float z, int u, int v) {
        float x0 = from - FRAME / 2F, x1 = to - FRAME / 2F;
        faces.add(new float[]{x0, 0, z, u + from, v + FRAME, x1, 0, z, u + to, v + FRAME, x1, FRAME, z, u + to, v, x0, FRAME, z, u + from, v});
    }

    /** An edge of it, from a depth down to another (halves of a pixel): a slice of an arm. */
    private void edge(float x0, float y0, float x1, float y1, int over, int under) {
        int[] slice = SLICES[under - over];
        float u0 = slice[0] + IN, u1 = slice[0] + under - over - IN, v = slice[1] + 0.5F, z0 = -over * HALF, z1 = -under * HALF;
        faces.add(new float[]{x0, y0, z1, u1, v, x1, y1, z1, u1, v, x1, y1, z0, u0, v, x0, y0, z0, u0, v});
    }
}
