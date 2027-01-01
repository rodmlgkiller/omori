package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * STRANGER's blood in the CHURCH OF SOMETHING, black (the user, 2026-12-31: "goteando sangre y debajo de cada una de sus
 * partes un charco negro (la sangre de stranger es negra)"): from its head, its arms, its feet and from what holds its hips
 * it runs together, hangs in a strand, lets go and falls to the platform's floor, far below, into the puddle under that
 * part, that ripples. Told by the time alone, as {@link HungPose}: a drop falls from where STRANGER was as it let go.
 */
final class HungBlood {

    /**
     * Where it drips from: the piece of STRANGER ({@link HungBody}; OWN: its SOMETHING's mouth, in its drawing's pixels),
     * where on it; how often (s), when first; how long its strand gets (pixels); the puddle it falls in.
     */
    private record Drip(int piece, float x, float y, float z, double every, double first, float strand, int puddle) {
    }

    private static final int OWN = -1;
    private static final Drip[] DRIPS = {
            new Drip(HungBody.HEAD, -1.6F, 0, 3.7F, 2.6, 0, 3.4F, 0), new Drip(HungBody.HEAD, 1.2F, 0, 3.8F, 4.9, 1.3, 2.2F, 0),
            new Drip(HungBody.RIGHT_FOREARM, 1.6F, -4.0F, 0.4F, 3.2, 0.7, 2.6F, 1), new Drip(HungBody.LEFT_FOREARM, -1.6F, -3.8F, 0.3F, 3.8, 1.7, 2.8F, 2),
            new Drip(HungBody.RIGHT_SHIN, 0.9F, -6, 1.6F, 2.4, 0.4, 3.0F, 3), new Drip(HungBody.LEFT_SHIN, -0.8F, -6, 1.5F, 2.9, 1.1, 3.2F, 4),
            new Drip(OWN, -4, -31, -3, 2.1, 0.2, 3.6F, 5), new Drip(OWN, 4, -31, -2, 4.1, 0.9, 2.4F, 5)};
    /** Each puddle, as those: how wide (blocks, from its middle), what shapes it. */
    private static final float[][] PUDDLES = {{0.26F, 1}, {0.29F, 2}, {0.30F, 3}, {0.19F, 4}, {0.20F, 5}, {0.21F, 6}};

    /** How fast it falls faster (blocks a second, each second), and how much of its time it hangs. */
    private static final double FALLS = 20, HANGS = 0.55;
    /** How long a drop's splash and its puddle's ripple last (s). */
    private static final double SPLASH = 0.38, RIPPLE = 0.9;
    private static final int BLACK = HungBody.BLACK, WET = HungBody.WET, DEEP = 0x050408, RIM = 0x15121C, SHINE = 0x474157, RING = 0x3C3649;

    /** A pixel of the puddles (sixteenths of a block about the neck at rest), its colour, the puddle it is of. */
    private record Pixel(int x, int z, int rgb, int puddle) {
    }

    /** How big one of STRANGER's pixels is (blocks), how far under its neck the floor is (those pixels). */
    private final float unit, floor;
    /** {@link #FALLS} in those pixels. */
    private final double falls;
    private final List<Pixel> pixels = new ArrayList<>();
    /** The middle of each puddle: under where that part hangs, taken over a while (blocks from the neck at rest). */
    private final float[][] middles = new float[PUDDLES.length][2];
    /** Each drip's last drops: which one, and where it let go. */
    private final long[][] which = new long[DRIPS.length][2];
    private final Vector3f[][] from = new Vector3f[DRIPS.length][2];

    HungBlood(float unit, float floor) {
        this.unit = unit;
        this.floor = floor;
        this.falls = FALLS / unit;
        int[] many = new int[PUDDLES.length];
        for (int i = 0; i < 40; i++) {
            HungPose pose = new HungPose(i * 0.73);
            for (Drip drip : DRIPS) {
                Vector3f at = at(drip, pose);
                middles[drip.puddle][0] += at.x * unit;
                middles[drip.puddle][1] += at.z * unit;
                many[drip.puddle]++;
            }
        }
        for (int p = 0; p < PUDDLES.length; p++) {
            middles[p][0] /= many[p];
            middles[p][1] /= many[p];
        }
        spread();
        for (long[] n : which) {
            java.util.Arrays.fill(n, Long.MIN_VALUE);
        }
    }

    private static Vector3f at(Drip drip, HungPose pose) {
        return drip.piece == OWN ? pose.something().transformPosition(drip.x, drip.y, drip.z, new Vector3f()) : pose.point(drip.piece, drip.x, drip.y, drip.z);
    }

    /** Where that drop of a drip lets go from ({@code n}: its how manieth). */
    private Vector3f letGo(int d, long n) {
        int slot = (int) Math.floorMod(n, 2L);
        if (which[d][slot] != n || from[d][slot] == null) {
            which[d][slot] = n;
            from[d][slot] = at(DRIPS[d], new HungPose(when(d, n))).sub(0, DRIPS[d].strand, 0);
        }
        return from[d][slot];
    }

    private static double when(int d, long n) {
        return DRIPS[d].first + (n + HANGS) * DRIPS[d].every;
    }

    private double falls(Vector3f from) {
        return Math.sqrt(2 * Math.max(0.01, from.y - floor) / falls);
    }

    /** Where (blocks from the neck at rest) a drop lands between those moments, or null: for what is heard of it. */
    @javax.annotation.Nullable
    Vector3f landed(double after, double until) {
        for (int d = 0; d < DRIPS.length; d++) {
            long now = (long) Math.floor((until - DRIPS[d].first) / DRIPS[d].every - HANGS);
            for (long n = now; n > now - 2; n--) {
                Vector3f at = letGo(d, n);
                double lands = when(d, n) + falls(at);
                if (lands > after && lands <= until) {
                    return new Vector3f(at.x * unit, floor * unit, at.z * unit);
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- drawn

    /** What hangs from it and falls ({@code to}: STRANGER's pixels about its neck, seen). */
    void drops(VertexConsumer out, Matrix4f to, HungPose pose, double t) {
        for (int d = 0; d < DRIPS.length; d++) {
            Drip drip = DRIPS[d];
            double since = (t - drip.first) / drip.every;
            long n = (long) Math.floor(since);
            float k = (float) (since - n);
            Vector3f at = at(drip, pose);
            // The strand: longer and longer, heavy at its end; let go of, it draws back up.
            float full = k < HANGS ? (float) Math.pow(k / HANGS, 1.7) : Math.max(0.12F, 1 - (k - (float) HANGS) * (float) drip.every / 0.16F);
            float length = drip.strand * (0.12F + 0.88F * Math.min(1, full)), thin = 0.26F - 0.1F * full, bead = k < HANGS ? 0.24F + 0.24F * full : 0.2F;
            box(out, to, at.x, at.y + 0.4F, at.z, thin, length + 0.4F, BLACK);
            box(out, to, at.x, at.y - length + bead, at.z, bead, bead * 2.3F, BLACK);
            shine(out, to, at.x, at.y - length + bead * 0.4F, at.z, bead);
            for (long m = n; m > n - 2; m--) {
                double fell = t - when(d, m);
                if (fell < 0) {
                    continue;
                }
                Vector3f let = letGo(d, m);
                double all = falls(let);
                if (fell < all) {
                    float y = (float) (let.y - falls * fell * fell / 2), long1 = 1.1F + (float) Math.min(1.6, fell * 2.2);
                    box(out, to, let.x, y + long1 / 2, let.z, 0.42F, long1, BLACK);
                    shine(out, to, let.x, y - long1 * 0.1F, let.z, 0.42F);
                } else if (fell < all + SPLASH) {
                    splash(out, to, let, fell - all, d * 31 + (int) Math.floorMod(m, 97L));
                }
            }
        }
    }

    /** Bits of a drop that has landed, thrown up. */
    private void splash(VertexConsumer out, Matrix4f to, Vector3f let, double since, int seed) {
        for (int i = 0; i < 6; i++) {
            double way = Math.PI * 2 * (i + HungBody.hash(seed, i)) / 6, fast = 12 + 12 * HungBody.hash(seed, i + 9), up = 38 + 30 * HungBody.hash(seed, i + 19);
            double y = up * since - falls * since * since / 2;
            if (y >= 0) {
                float half = 0.17F + 0.12F * HungBody.hash(seed, i + 29);
                box(out, to, (float) (let.x + Math.cos(way) * fast * since), (float) (floor + y + half * 2), (float) (let.z + Math.sin(way) * fast * since), half, half * 2, i % 3 == 0 ? RING : BLACK);
            }
        }
    }

    /** The puddles ({@code to}: blocks from the neck at rest, seen). */
    void puddles(VertexConsumer out, Matrix4f to, double t) {
        float[][] ripples = new float[PUDDLES.length][];
        for (int d = 0; d < DRIPS.length; d++) {
            long now = (long) Math.floor((t - DRIPS[d].first) / DRIPS[d].every - HANGS);
            for (long n = now; n > now - 2; n--) {
                Vector3f at = letGo(d, n);
                double since = t - when(d, n) - falls(at);
                float[] had = ripples[DRIPS[d].puddle];
                if (since >= 0 && since < RIPPLE && (had == null || had[2] > since)) {
                    ripples[DRIPS[d].puddle] = new float[]{at.x * unit, at.z * unit, (float) since};
                }
            }
        }
        float y = floor * unit + 0.012F;
        for (Pixel pixel : pixels) {
            float[] ripple = ripples[pixel.puddle];
            float x0 = pixel.x / 16F, z0 = pixel.z / 16F;
            int rgb = pixel.rgb == SHINE && Math.sin(t * 0.9 + pixel.x * 0.7 + pixel.puddle) > 0.55 ? RIM : pixel.rgb;
            if (ripple != null) {
                // (A ring going out from where the drop fell, dying away.)
                float far = (float) Math.hypot(x0 + 1 / 32F - ripple[0], z0 + 1 / 32F - ripple[1]) * 16, k = ripple[2] / (float) RIPPLE;
                float ring = 1 - Math.abs(far - 0.6F - k * 7) / 0.7F;
                rgb = ring > 0 ? mix(rgb, RING, Math.min(1, ring * 1.6F) * 0.6F * (1 - k)) : rgb;
            }
            level(out, to, x0, z0, x0 + 1 / 16F, z0 + 1 / 16F, y, rgb);
        }
    }

    /**
     * The puddles on the floor, one under each of its parts: uneven rounds, some drops beside them, wet along the side the
     * light is on. Taken together: where two run into each other there is no edge between them.
     */
    private void spread() {
        int half = 48;
        int[][] of = new int[half * 2][half * 2];
        float[][] out = new float[half * 2][half * 2];
        for (int p = 0; p < PUDDLES.length; p++) {
            float wide = PUDDLES[p][0] * 16, mx = middles[p][0] * 16, mz = middles[p][1] * 16;
            int seed = (int) PUDDLES[p][1];
            for (int z = 0; z < half * 2; z++) {
                for (int x = 0; x < half * 2; x++) {
                    float far = shape(x + 0.5 - half - mx, z + 0.5 - half - mz, wide, seed);
                    if (far < 1 && (of[z][x] == 0 || far < out[z][x])) {
                        of[z][x] = p + 1;
                        out[z][x] = far;
                    }
                }
            }
            for (int i = 0; i < 5; i++) {
                double way = Math.PI * 2 * (i + 0.7 * HungBody.hash(seed, i)) / 5, far = wide * (1.25 + 0.3 * HungBody.hash(seed, i + 7));
                int x = (int) Math.round(half + mx + Math.cos(way) * far), z = (int) Math.round(half + mz + Math.sin(way) * far), big = HungBody.hash(seed, i + 17) < 0.45F ? 2 : 1;
                for (int dz = 0; dz < big; dz++) {
                    for (int dx = 0; dx < big; dx++) {
                        if (of[z + dz][x + dx] == 0) {
                            of[z + dz][x + dx] = p + 1;
                            out[z + dz][x + dx] = 2;
                        }
                    }
                }
            }
        }
        for (int z = 1; z < half * 2 - 1; z++) {
            for (int x = 1; x < half * 2 - 1; x++) {
                if (of[z][x] == 0) {
                    continue;
                }
                boolean lit = of[z - 1][x] == 0 || of[z][x - 1] == 0, edge = lit || of[z + 1][x] == 0 || of[z][x + 1] == 0;
                float far = out[z][x];
                int rgb = DEEP;
                if (far < 1 && edge) {
                    rgb = lit && HungBody.hash(x * 7 + z, 5) < 0.5F ? SHINE : RIM;
                } else if (far > 0.42F && far < 0.8F && HungBody.hash(Math.floorDiv(x + z, 3) * 5 + z * 11, 3) < 0.1F) {
                    rgb = RIM;
                }
                pixels.add(new Pixel(x - half, z - half, rgb, of[z][x] - 1));
            }
        }
    }

    /** How far out of a puddle that place is (from its middle): 1 at its edge. */
    private static float shape(double x, double z, float wide, int seed) {
        double way = Math.atan2(z, x), far = Math.hypot(x, z * 1.12) / wide;
        return (float) (far / (1 + 0.15 * Math.sin(3 * way + seed * 2.1) + 0.1 * Math.sin(5 * way + seed * 3.7) + 0.05 * Math.sin(9 * way + seed)));
    }

    private static int mix(int a, int b, float k) {
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            rgb |= Math.round((a >> shift & 255) * (1 - k) + (b >> shift & 255) * k) << shift;
        }
        return rgb;
    }

    /** An upright bit of it, its top's middle there, half as wide as {@code half} says twice of. */
    static void box(VertexConsumer out, Matrix4f to, float x, float top, float z, float half, float tall, int rgb) {
        float x0 = x - half, x1 = x + half, y0 = top - tall, z0 = z - half, z1 = z + half;
        float[][] sides = {{x0, y0, z1, x1, y0, z1, x1, top, z1, x0, top, z1, 0, 0, 1}, {x1, y0, z0, x0, y0, z0, x0, top, z0, x1, top, z0, 0, 0, -1},
                {x0, y0, z0, x0, y0, z1, x0, top, z1, x0, top, z0, -1, 0, 0}, {x1, y0, z1, x1, y0, z0, x1, top, z0, x1, top, z1, 1, 0, 0},
                {x0, top, z1, x1, top, z1, x1, top, z0, x0, top, z0, 0, 1, 0}, {x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0, -1, 0}};
        for (float[] s : sides) {
            int argb = HungBody.shade(rgb, s[12], s[13], s[14]);
            for (int i = 0; i < 12; i += 3) {
                out.addVertex(to, s[i], s[i + 1], s[i + 2]).setColor(argb);
            }
        }
    }

    /** The light on a drop: a speck on its front, up and to a side. */
    private static void shine(VertexConsumer out, Matrix4f to, float x, float y, float z, float half) {
        float x0 = x - half * 0.7F, x1 = x - half * 0.1F, y1 = y, y0 = y - half * 0.9F, zf = z + half + 0.03F;
        int argb = 0xFF000000 | WET;
        out.addVertex(to, x0, y0, zf).setColor(argb);
        out.addVertex(to, x1, y0, zf).setColor(argb);
        out.addVertex(to, x1, y1, zf).setColor(argb);
        out.addVertex(to, x0, y1, zf).setColor(argb);
    }

    private static void level(VertexConsumer out, Matrix4f to, float x0, float z0, float x1, float z1, float y, int rgb) {
        int argb = 0xFF000000 | rgb;
        out.addVertex(to, x0, y, z0).setColor(argb);
        out.addVertex(to, x0, y, z1).setColor(argb);
        out.addVertex(to, x1, y, z1).setColor(argb);
        out.addVertex(to, x1, y, z0).setColor(argb);
    }
}
