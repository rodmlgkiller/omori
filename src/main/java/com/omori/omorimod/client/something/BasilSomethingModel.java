package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.Cubes;
import org.joml.Vector3f;

/**
 * The pieces BASIL's SOMETHING is drawn with ({@link BasilSomethingRound}), of cubes as the mod's other creatures of
 * cubes are: its tendrils (square sticks, tapering, forking, writhing) and its lumps. Laid out
 * in the pixels of OMORI's drawing of it (x the drawing's, y down as the drawing's, z towards whoever looks at its face;
 * the drawing's row {@link #FOOT} at its feet), the pose given in those units: 1 = a pixel.
 */
final class BasilSomethingModel {

    /** The drawing's column at its middle, and its row standing at its feet. */
    static final float MIDDLE = 240, FOOT = 176;

    /** The teeth and the eyes stand this far before what they are on. */
    static final float PIECE = 2;

    private final PoseStack pose;
    private final float time;
    /**
     * The ground's row (no tendril goes under it), the roof's (none over it: none, unless set), and how much of each
     * tendril is out (all of it: 1).
     */
    float ground = FOOT - 3, roof = Float.NEGATIVE_INFINITY, reach = 1;
    /** Its tendrils' colours. */
    int limb, limbDark, limbTip;
    /** What is being drawn: its cubes, then the pieces of the drawing (one buffer at a time: taking one ends the other). */
    VertexConsumer cubes, sprites;
    /**
     * What none of its tendrils is to be before, for whoever looks (null: nothing): their eyes and what they are to see,
     * both laid as its sticks are (pixels from the middle of the hips, y up); how far round the middle of that is kept
     * clear of them for those eyes, how near it any may come at all; and whether its branches keep to that too.
     */
    @javax.annotation.Nullable
    Vector3f eye, seen;
    float round, near;
    boolean keeps;

    /** To draw at {@code time} (ticks). */
    BasilSomethingModel(PoseStack pose, float time) {
        this.pose = pose;
        this.time = time;
    }


    // ---------------------------------------------------------------- the tendrils

    private static final int PARTS = 12;

    /** A tendril along {@code way} (the drawing's), {@code thick} at its root, tapering, writhing; forking towards its end. */
    void tendril(float[][] way, float thick, int seed, boolean forks) {
        tendril(way, thick, seed, forks, PARTS);
    }

    /** ...in {@code parts} pieces (a long one that curls takes more; it forks only in its usual {@link #PARTS}). */
    void tendril(float[][] way, float thick, int seed, boolean forks, int parts) {
        if (reach <= 0) {
            return;
        }
        Vector3f last = null;
        for (int i = 0; i <= parts; i++) {
            // (Coming out, only so far along it: its last piece cut short, its tip a point wherever it has got to.)
            float u = Math.min(reach, i / (float) parts);
            Vector3f at = along(way, u);
            at.add(writhe(u, seed, 0), writhe(u, seed, 1), writhe(u, seed, 2));
            // (Never under the ground it stands on: a tip that dived through it would show as a loose piece. Nor over its roof.)
            at.y = Math.max(roof, Math.min(at.y, ground));
            if (last != null) {
                float out = u / reach;
                float t0 = thick * (1 - 0.78F * Math.min(1, (i - 1F) / parts / reach)), t1 = thick * (1 - 0.78F * out);
                stick(last, at, t0, t1, out > 0.72F ? limbTip : i % 4 == 2 ? limbDark : limb);
                if (forks && parts == PARTS && (i == 7 || i == 10) && reach > i / (float) PARTS) {
                    // (A branch grows once the tendril has gone past its root.)
                    float all = reach;
                    reach = Math.min(1, (all - i / (float) PARTS) / 0.15F);
                    fork(at, new Vector3f(at).sub(last), way, t1, seed * 31 + i, i == 7 ? 0.3F : 0.2F);
                    reach = all;
                }
            }
            if (u >= reach) {
                break;
            }
            last = at;
        }
    }


    /**
     * How clear of what is to be seen a tendril along {@code way} is (pixels, as at it; under 0: some of it is before it
     * for those eyes, or closer beside it than {@code round}, or nearer it than {@code near} whoever looks): as wide as
     * it is and as far as it writhes.
     */
    float clearOf(float[][] way, float thick, float round, float near) {
        float least = Float.MAX_VALUE;
        if (eye == null || seen == null) {
            return least;
        }
        Vector3f sight = new Vector3f(seen).sub(eye);
        float far = sight.length();
        if (far < 1e-3F) {
            return least;
        }
        sight.div(far);
        for (int i = 1; i <= PARTS * 2; i++) {
            float u = i / (PARTS * 2F);
            if (u > reach) {
                break;
            }
            Vector3f at = along(way, u);
            at.y = Math.max(roof, Math.min(at.y, ground));
            at.set(at.x - MIDDLE, FOOT - at.y, at.z);
            float half = thick * (1 - 0.78F * u) / 2 + 2 + 9 * u * u;
            least = Math.min(least, at.distance(seen) - half - near);
            at.sub(eye);
            float along = at.dot(sight);
            if (along > 0.02F * far && along < far) {
                float off = at.sub(sight.x * along, sight.y * along, sight.z * along).length();
                least = Math.min(least, (off - half) * far / along - round);
            }
        }
        return least;
    }

    /** A short branch off {@code at}, going on the way {@code dir} but turned aside, {@code share} as long as the way. */
    private void fork(Vector3f at, Vector3f dir, float[][] way, float thick, int seed, float share) {
        Vector3f root = along(way, 0), end = along(way, 1);
        float length = end.distance(root) * share;
        Vector3f d = new Vector3f(dir).normalize();
        Vector3f side = Math.abs(d.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(-d.z, 0, d.x).normalize();
        Vector3f up = new Vector3f(d).cross(side).normalize();
        float turn = (hash(seed, 1) - 0.5F) * 1.6F, lift = (hash(seed, 2) - 0.5F) * 1.2F;
        Vector3f to = new Vector3f(d).add(side.mul(turn)).add(up.mul(lift)).normalize().mul(length);
        float[][] branch = {{at.x, at.y, at.z}, {at.x + to.x * 0.5F + side.x * 0.1F * length, at.y + to.y * 0.5F, at.z + to.z * 0.5F}, {at.x + to.x, at.y + to.y, at.z + to.z}};
        float all = reach;
        if (keeps) {
            // (None of it before what is to be seen: all the shorter the nearer it would come to that.)
            reach = all * Math.max(0, Math.min(1, clearOf(branch, thick * 0.8F, round, near) / 6));
        }
        tendril(branch, thick * 0.8F, seed, false);
        reach = all;
    }

    /** How far a point {@code u} of the way along a tendril is moved now, on each axis: more the farther out. */
    private float writhe(float u, int seed, int axis) {
        float amount = 2 + 9 * u * u;
        float slow = sin(time * 0.05F + seed * 1.7F + axis * 2.1F + u * 4.5F), quick = sin(time * 0.11F + seed * 0.9F + axis * 1.3F - u * 7);
        return amount * (0.7F * slow + 0.3F * quick) + (hash(seed, axis * 7 + Math.round(u * PARTS)) - 0.5F) * 3 * u;
    }

    // ---------------------------------------------------------------- how it is drawn

    /** A cuboid of the drawing's: from its near low left corner to its far high right one, 0xRRGGBB. */
    void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        Cubes.box(cubes, pose, x0 - MIDDLE, FOOT - y1, z0, x1 - MIDDLE, FOOT - y0, z1, rgb);
    }

    /** A square stick from {@code a} to {@code b} (the drawing's), {@code ta} across at {@code a}, {@code tb} at {@code b}. */
    void stick(Vector3f a, Vector3f b, float ta, float tb, int rgb) {
        Vector3f from = new Vector3f(a.x - MIDDLE, FOOT - a.y, a.z), to = new Vector3f(b.x - MIDDLE, FOOT - b.y, b.z);
        Vector3f d = new Vector3f(to).sub(from);
        if (d.lengthSquared() < 1e-6F) {
            return;
        }
        d.normalize();
        Vector3f s = Math.abs(d.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        s.cross(d).normalize();
        Vector3f u = new Vector3f(d).cross(s).normalize();
        // (Its ends a little past each other: no gaps where it bends.)
        from.sub(d.x * ta * 0.3F, d.y * ta * 0.3F, d.z * ta * 0.3F);
        to.add(d.x * tb * 0.3F, d.y * tb * 0.3F, d.z * tb * 0.3F);
        Vector3f[] p = ring(from, s, u, ta / 2), q = ring(to, s, u, tb / 2);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vector3f normal = new Vector3f(p[i]).add(p[j]).mul(0.5F).sub(from).normalize();
            quad(rgb, normal, p[i], p[j], q[j], q[i]);
        }
        quad(rgb, new Vector3f(d).negate(), p[3], p[2], p[1], p[0]);
        quad(rgb, d, q[0], q[1], q[2], q[3]);
    }

    private static Vector3f[] ring(Vector3f at, Vector3f s, Vector3f u, float r) {
        return new Vector3f[]{new Vector3f(at).add(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).add(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r)};
    }

    /** A face of a stick, shaded by the way it looks as Minecraft's blocks are (its top whole, its underside darkest). */
    private void quad(int rgb, Vector3f normal, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        float up = Math.max(0, normal.y), down = Math.max(0, -normal.y);
        float k = up * up + 0.55F * down * down + 0.82F * normal.z * normal.z + 0.68F * normal.x * normal.x;
        int argb = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            argb |= Math.min(255, Math.round((rgb >> shift & 255) * k)) << shift;
        }
        Cubes.face(cubes, pose, argb, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z);
    }

    /** A point {@code u} (0 to 1) of the way along the points {@code way}, smoothly (Catmull-Rom). */
    static Vector3f along(float[][] way, float u) {
        int n = way.length - 1;
        float f = Math.min(n - 1e-4F, Math.max(0, u * n));
        int i = (int) f;
        float t = f - i;
        float[] a = way[Math.max(0, i - 1)], b = way[i], c = way[i + 1], d = way[Math.min(n, i + 2)];
        Vector3f out = new Vector3f();
        for (int k = 0; k < 3; k++) {
            float v = 0.5F * (2 * b[k] + (-a[k] + c[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (-a[k] + 3 * b[k] - 3 * c[k] + d[k]) * t * t * t);
            out.setComponent(k, v);
        }
        return out;
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    /** Steady, 0 to 1, of two numbers. */
    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }
}
