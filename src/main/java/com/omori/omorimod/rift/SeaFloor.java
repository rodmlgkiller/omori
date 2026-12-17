package com.omori.omorimod.rift;

import com.omori.omorimod.deepwell.DeepWellTerrain;

/**
 * The floor of a piece of sea (SeaRift): how deep it is under each of its blocks, out of its shape and its seed only, so
 * the client knows it as the server digs it. Sheer at its edge, then down to its middle in dunes, a rock standing up out
 * of it here and there. Columns by block, i along x and j along z, from its origin.
 */
public final class SeaFloor {

    /** How deep it goes at most, at its edge, anywhere at least (blocks of water). */
    public static final int MOST = 12, EDGE = 3, LEAST = 2;
    /** This far in (blocks) it is as deep as it goes. */
    private static final double SLOPE = 8;

    /** Its size in blocks. */
    public final int w, h;
    private final int[] depth;
    private final boolean[] rock;
    private final double[] in;

    /** {@code mask}: its shape, tiles of 2 x 2 blocks, w by h; {@code room}: how many blocks there are to go down. */
    public SeaFloor(boolean[] mask, int tilesW, int tilesH, long seed, int room) {
        w = 2 * tilesW;
        h = 2 * tilesH;
        depth = new int[w * h];
        rock = new boolean[w * h];
        in = new double[w * h];
        int most = Math.max(1, Math.min(MOST, room));
        double ox = (seed & 0xFFFF) * 3.1, oz = (seed >>> 16 & 0xFFFF) * 3.1;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                if (!mask[j / 2 * tilesW + i / 2]) continue;
                double d = fromEdge(mask, tilesW, i, j);
                double t = Math.min(1, (d - 1) / SLOPE);
                t = t * t * (3 - 2 * t);
                double deep = EDGE + (MOST - EDGE) * t + 1.6 * DeepWellTerrain.noise((ox + i) / 5, (oz + j) / 5, 1) * Math.min(1, d / 3);
                double stone = DeepWellTerrain.noise((ox + i) / 3.5, (oz + j) / 3.5, 5);
                boolean isRock = d > 2 && stone > 0.42;
                if (isRock) {
                    deep -= 1 + (stone - 0.42) * 9;
                }
                int k = j * w + i;
                depth[k] = Math.max(Math.min(LEAST, most), Math.min(most, (int) Math.round(deep)));
                rock[k] = isRock;
                in[k] = d;
            }
        }
    }

    /** How far (blocks) that block is in from what is not the sea (1: right at its edge), no further than it matters. */
    private double fromEdge(boolean[] mask, int tilesW, int i, int j) {
        int reach = (int) SLOPE + 2;
        double best = reach * reach;
        for (int b = j - reach; b <= j + reach; b++) {
            for (int a = i - reach; a <= i + reach; a++) {
                if (a >= 0 && b >= 0 && a < w && b < h && mask[b / 2 * tilesW + a / 2]) continue;
                best = Math.min(best, (double) (a - i) * (a - i) + (double) (b - j) * (b - j));
            }
        }
        return Math.sqrt(best);
    }

    /** How deep the water is at (i, j): 0 out of it. */
    public int depth(int i, int j) {
        return i < 0 || j < 0 || i >= w || j >= h ? 0 : depth[j * w + i];
    }

    /** Whether its floor at (i, j) is rock (sand otherwise). */
    public boolean rock(int i, int j) {
        return depth(i, j) > 0 && rock[j * w + i];
    }

    /** How far in from its edge (i, j) is (blocks, 1 at the edge; 0 out of it). */
    public double in(int i, int j) {
        return depth(i, j) == 0 ? 0 : in[j * w + i];
    }

    /** The deepest of the columns right by (i, j), corners too (0: none of them is of the sea). */
    public int deepestBy(int i, int j) {
        int most = 0;
        for (int b = j - 1; b <= j + 1; b++) {
            for (int a = i - 1; a <= i + 1; a++) most = Math.max(most, depth(a, b));
        }
        return most;
    }
}
