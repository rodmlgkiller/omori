package com.omori.omorimod.client;

import org.joml.Vector3f;

/**
 * BASIL's SOMETHING round STRANGER for the rest of the fight (the user, 2026-12-28: "saldra el something de basil
 * envuelto en su torso", with their two pictures of it, "es algo asi", and "debe estar con sus dientes alrededor de la
 * cintura de stranger"): a black-blue mass on its back; its long mouth of jagged teeth shut round STRANGER's waist, wide
 * past its arms; its eyes, one past the mouth's corner and one over it; two of its limbs gripping STRANGER over the
 * shoulders; long branching tendrils out of it. It comes out of STRANGER's back, its jaws close round from behind and
 * snap shut; then it chews slowly, blinks and writhes. All cubes.
 * <p>
 * Only geometry, in the pixels of STRANGER's body (x to its left, y down from its neck, z behind it): drawn in the game
 * by {@link StrangerWounds}, every face of its own light (black on the stage's black it was lost).
 */
final class StrangerSomething {

    /** A face of a cube: its corners, its way, its colour. */
    interface Out {
        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, int colour);
    }

    private static final int MASS = 0xFF161642, MASS_DARK = 0xFF0C0C26, GUM = 0xFF08081C, TOOTH = 0xFFF2F0FA, TOOTH_ROOT = 0xFFBCB8D6,
            EYE = 0xFFF6F5FC, PUPIL = 0xFF000000, LIMB = 0xFF14143E, LIMB_TIP = 0xFF2C2C72;

    private StrangerSomething() {
    }

    /** The whole of it, {@code grown} (0 to 1) out of it, at {@code time} (ticks). */
    static void draw(Out out, float time, float grown) {
        mass(out, time, grown);
        grips(out, time, grown);
        tendrils(out, time, grown);
        jaws(out, time, grown);
        eyes(out, time, grown);
    }

    // ---------------------------------------------------------------- the mass on its back

    /** Each lump: its middle (x, y, z) and size across, down, deep. */
    private static final float[][] LUMPS = {{0, 6.5F, 4.6F, 7.2F, 8, 2.8F}, {-4.5F, 8, 4.3F, 5, 6, 2.2F}, {4.5F, 8, 4.3F, 5, 6, 2.2F},
            {0, 2.6F, 4.3F, 5.2F, 4.4F, 2.4F}, {-7.6F, 9.8F, 3.9F, 4, 3.6F, 2}, {7.6F, 9.8F, 3.9F, 4, 3.6F, 2}, {-2, 11.8F, 4.5F, 4.2F, 3.4F, 2.4F},
            {2.4F, 11.4F, 4.7F, 4, 3.6F, 2.2F}, {0, 5, 6.3F, 3.8F, 4.2F, 1.8F}, {-3.2F, 3.6F, 4.6F, 3.4F, 3.4F, 2}, {3.4F, 4, 4.7F, 3.2F, 3.2F, 2}};

    private static void mass(Out out, float time, float grown) {
        for (int i = 0; i < LUMPS.length; i++) {
            float[] m = LUMPS[i];
            float g = ease(grown * 2 - i * 0.07F);
            if (g <= 0) {
                continue;
            }
            float s = g * (1 + 0.07F * sin(time * 0.17F + i * 1.9F));
            float w = m[3] * s, h = m[4] * s, d = m[5] * s;
            box(out, m[0] - w / 2, m[1] - h / 2, m[2] - d / 2 - 0.6F * (1 - g), w, h, d, i % 3 == 1 ? MASS_DARK : MASS);
        }
    }

    // ---------------------------------------------------------------- its jaws round STRANGER's waist

    /** The mouth: how far across (past its arms), how far before and behind it (past its armor), its middle's height. */
    private static final float ACROSS = 11.8F, DEEP = 4.6F, MIDDLE = 10;
    private static final int GUMS = 40, TEETH = 15;

    /** Where round the mouth, at turn {@code a} (0 before it, a quarter at its left, half behind), at height {@code y}. */
    private static Vector3f round(float a, float y) {
        float c = cos(a);
        return new Vector3f(ACROSS * sin(a), y, -DEEP * Math.signum(c) * (float) Math.pow(Math.abs(c), 0.6));
    }

    /** Between its gums: wide before and behind, nearly shut at its corners; {@code open} more while it closes. */
    private static float gap(float a, float open) {
        float wide = Math.abs(cos(a));
        return 1.6F + 4.4F * wide + open * (2 + 5 * wide);
    }

    private static void jaws(Out out, float time, float grown) {
        // (Its ring out of its back, round both sides to before it; open, then it snaps shut.)
        float swept = ease((grown - 0.3F) / 0.4F);
        if (swept <= 0) {
            return;
        }
        float shut = clamp01((grown - 0.74F) / 0.1F);
        float open = 1 - shut * shut;
        if (grown >= 0.84F && grown < 0.94F) {
            open = -0.16F * sin((grown - 0.84F) / 0.1F * (float) Math.PI);
        }
        // (Chewing slowly, now and then a bite.)
        float chew = grown < 1 ? 0 : 0.14F * sin(time * 0.11F);
        float bite = grown < 1 ? 0 : (time % 83) < 10 ? sin((time % 83) / 10 * (float) Math.PI) : 0;
        open += chew * 0.35F + bite * 0.22F;
        for (int row = -1; row <= 1; row += 2) {
            for (int i = 0; i < GUMS; i++) {
                float a = i * TAU / GUMS, b = (i + 1) * TAU / GUMS;
                if (!shown(a, swept) || !shown(b, swept)) {
                    continue;
                }
                float thick = 1.8F + 0.8F * hash(i, 3 * row);
                stick(out, round(a, MIDDLE + row * gap(a, open) / 2), round(b, MIDDLE + row * gap(b, open) / 2), thick, thick, GUM);
            }
            for (int i = 0; i < TEETH; i++) {
                // (Upper and lower interlocked: each between two of the other's.)
                float a = (i + (row < 0 ? 0.25F : 0.75F)) * TAU / TEETH;
                if (!shown(a, swept)) {
                    continue;
                }
                float g = gap(a, open);
                float long_ = (0.65F + 0.35F * Math.abs(cos(a))) * (0.8F + 0.4F * hash(i, row));
                tooth(out, a, MIDDLE + row * g / 2 - row * 0.8F, -row, long_);
            }
        }
        // Its corners, the joint of its jaws.
        for (int side = -1; side <= 1; side += 2) {
            float a = side * TAU / 4;
            if (shown(a < 0 ? a + TAU : a, swept)) {
                Vector3f at = round(a, MIDDLE);
                box(out, at.x - 1.5F, at.y - 1.8F, at.z - 0.9F, 3, 3.6F, 3, GUM);
            }
        }
    }

    private static boolean shown(float a, float swept) {
        return Math.abs(a - TAU / 2) <= swept * TAU / 2 + 1e-3F;
    }

    /** A tooth at turn {@code a}, its root at height {@code y}, pointing {@code way} (1 down, -1 up), leaning in. */
    private static void tooth(Out out, float a, float y, int way, float long_) {
        Vector3f at = round(a, y);
        // Its way in, toward STRANGER.
        Vector3f in = new Vector3f(-at.x / (ACROSS * ACROSS), 0, -at.z / (DEEP * DEEP)).normalize();
        boolean alongX = Math.abs(cos(a) * ACROSS) >= Math.abs(sin(a) * DEEP);
        // (Pointed: each step narrower than the last.)
        float[][] steps = {{2.1F, 0.9F}, {1.45F, 0.85F}, {0.85F, 0.8F}, {0.35F, 0.8F}};
        float down = 0;
        for (int k = 0; k < steps.length; k++) {
            float w = steps[k][0] * (0.7F + 0.3F * long_), h = steps[k][1] * long_;
            float cx = at.x + in.x * 0.24F * k, cz = at.z + in.z * 0.24F * k;
            float wx = alongX ? w : 0.8F, wz = alongX ? 0.8F : w;
            float top = way > 0 ? at.y + down : at.y - down - h;
            box(out, cx - wx / 2, top, cz - wz / 2, wx, h, wz, k == 0 ? TOOTH_ROOT : TOOTH);
            down += h;
        }
    }

    // ---------------------------------------------------------------- its eyes

    private static void eyes(Out out, float time, float grown) {
        float come = ease((grown - 0.82F) / 0.18F);
        if (come <= 0) {
            return;
        }
        // Past its right corner, standing: a big almond, a little slanted, in a knot of it.
        float lid = come * blink(time, 97, 0);
        box(out, -17.2F, 6.8F, -1.4F, 4.8F, 6, 2.8F, MASS);
        box(out, -16.6F, 5.6F, -1.1F, 3.4F, 1.3F, 2.2F, MASS_DARK);
        box(out, -16.9F, 12.7F, -1.1F, 3.6F, 1.3F, 2.2F, MASS_DARK);
        float[] rows = {1.1F, 2.2F, 3, 3.1F, 2.3F, 1.1F};
        for (int i = 0; i < rows.length; i++) {
            float y = 9.7F + (i - 3) * 0.96F * lid, w = rows[i];
            float x = -14.85F + (i - 2.5F) * 0.26F;
            box(out, x - w / 2, y, -2.3F, w, 0.98F * lid, 0.9F, EYE);
        }
        box(out, -15.4F, 9.7F - 0.95F * lid, -2.55F, 1.15F, 1.9F * lid, 0.3F, PUPIL);
        // Over the mouth, lying, smaller.
        float lid2 = come * blink(time, 131, 40);
        box(out, -10.3F, 4.2F, -4.0F, 6, 3, 1.3F, MASS);
        box(out, -9.4F, 3.2F, -3.8F, 4, 1.1F, 1, MASS_DARK);
        box(out, -9.6F, 7.0F, -3.8F, 4.4F, 0.9F, 1, MASS_DARK);
        float[] cols = {0.8F, 1.6F, 2.2F, 2.2F, 1.6F, 0.8F};
        for (int i = 0; i < cols.length; i++) {
            float x = -9.75F + i * 0.85F, h = cols[i] * lid2;
            box(out, x, 5.75F - h / 2, -4.45F, 0.87F, h, 0.5F, EYE);
        }
        box(out, -7.95F, 5.75F - 0.75F * lid2, -4.65F, 1.05F, 1.5F * lid2, 0.3F, PUPIL);
    }

    /** 1 open, 0 shut: a blink of 5 ticks every {@code every}. */
    private static float blink(float time, int every, int at) {
        float in = (time + at) % every;
        return in < 5 ? Math.abs(in - 2.5F) / 2.5F : 1;
    }

    // ---------------------------------------------------------------- its grip and its tendrils

    /** Over each shoulder onto STRANGER's chest: the way of each (body pixels). */
    private static final float[][][] GRIPS = {
            {{-2.5F, 1.5F, 3.6F}, {-3.9F, -1.8F, 1.2F}, {-3.5F, -0.9F, -3.3F}, {-2, 2.1F, -3.9F}, {-0.7F, 4.1F, -4}, {-1.3F, 6, -4}},
            {{2.6F, 1.2F, 3.6F}, {4, -1.7F, 1}, {3.3F, 0.4F, -3.4F}, {2.4F, 3.2F, -3.9F}, {3.3F, 5.2F, -3.9F}, {2.2F, 6.4F, -4}}};

    private static void grips(Out out, float time, float grown) {
        for (int r = 0; r < GRIPS.length; r++) {
            float[][] way = GRIPS[r];
            float reach = ease(grown * 1.6F - 0.35F - r * 0.08F);
            int parts = 16;
            Vector3f last = null, at = null;
            for (int i = 0; i <= parts && i <= reach * parts + 0.999F; i++) {
                float u = Math.min(i / (float) parts, reach);
                at = along(way, u);
                float wave = u * u * 0.5F;
                at.add(sin(time * 0.19F + u * 7 + r * 2) * wave, sin(time * 0.15F + u * 9 + r) * wave, 0);
                if (last != null) {
                    float thick = 1.9F - 1.1F * u;
                    stick(out, last, at, thick, thick, i % 5 == 4 ? MASS_DARK : LIMB);
                }
                last = at;
            }
            // (Its end forked, digging in.)
            if (reach >= 1 && at != null) {
                float dig = sin(time * 0.13F + r * 3) * 0.2F;
                stick(out, at, new Vector3f(at).add(-1.1F, 1.1F + dig, 0.1F), 0.6F, 0.5F, LIMB_TIP);
                stick(out, at, new Vector3f(at).add(0.9F, 1.3F - dig, 0.1F), 0.6F, 0.5F, LIMB_TIP);
            }
        }
    }

    /** Each tendril: where it starts (x, y, z), its way, its length, its thickness at its root. */
    private static final float[][] TENDRILS = {
            // Out of the mouth's corners, far to each side.
            {-12.6F, 9.4F, 0.6F, -1, -0.5F, 0.25F, 22, 2.2F}, {-12.6F, 10.2F, 0.4F, -1, -0.06F, -0.05F, 27, 2.1F},
            {-12.6F, 10.8F, 0.8F, -1, 0.3F, 0.35F, 18, 1.8F}, {-12, 9, 1.2F, -0.7F, -0.85F, 0.5F, 16, 1.6F},
            {12.6F, 9.4F, 0.6F, 1, -0.45F, 0.3F, 23, 2.2F}, {12.6F, 10.2F, 0.4F, 1, -0.02F, -0.08F, 26, 2.1F},
            {12.6F, 10.8F, 0.8F, 1, 0.34F, 0.3F, 17, 1.8F}, {12, 9, 1.2F, 0.7F, -0.8F, 0.55F, 15, 1.6F},
            // Out of its back, up and out.
            {-3, 3, 5, -0.55F, -0.95F, 0.45F, 19, 2.2F}, {3, 3, 5, 0.5F, -1, 0.4F, 18, 2.2F}, {0, 2, 5.5F, -0.1F, -1, 0.6F, 13, 1.7F},
            {-6, 8, 4.6F, -1, -0.6F, 0.55F, 17, 1.8F}, {6, 8, 4.6F, 1, -0.55F, 0.5F, 16, 1.8F},
            // Down, rooting toward the boards.
            {-4, 12, 4.2F, -0.55F, 0.85F, 0.35F, 12, 1.8F}, {4, 12, 4.2F, 0.6F, 0.8F, 0.4F, 11, 1.8F}};

    private static void tendrils(Out out, float time, float grown) {
        for (int l = 0; l < TENDRILS.length; l++) {
            float[] t = TENDRILS[l];
            float reach = ease(grown * 1.8F - 0.55F - (l % 3) * 0.1F);
            if (reach <= 0) {
                continue;
            }
            tendril(out, new Vector3f(t[0], t[1], t[2]), new Vector3f(t[3], t[4], t[5]), t[6], t[7], l, time, reach, true);
        }
    }

    private static void tendril(Out out, Vector3f from, Vector3f way, float length, float thick, int seed, float time, float reach,
                                boolean branches) {
        int parts = 12;
        float step = length / parts;
        Vector3f at = new Vector3f(from), dir = new Vector3f(way).normalize();
        Vector3f side = Math.abs(dir.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(-dir.z, 0, dir.x).normalize();
        Vector3f up = new Vector3f(dir).cross(side).normalize();
        int shown = (int) Math.ceil(parts * reach);
        for (int i = 0; i < shown; i++) {
            float u = i / (float) parts;
            float bend = sin(time * 0.09F + seed * 1.7F - i * 0.55F) * 0.2F + (u > 0.65F ? (u - 0.65F) * 1.1F * (seed % 2 == 0 ? 1 : -1) : 0)
                    + (hash(seed, i) - 0.5F) * 0.35F;
            float sway = cos(time * 0.07F + seed * 2.3F - i * 0.45F) * 0.14F + (hash(i, seed + 7) - 0.5F) * 0.3F;
            dir.add(side.x * bend + up.x * sway, side.y * bend + up.y * sway, side.z * bend + up.z * sway).normalize();
            float long_ = i == shown - 1 ? step * (parts * reach - i) : step;
            Vector3f next = new Vector3f(at).add(dir.x * long_, dir.y * long_, dir.z * long_);
            float t0 = thick * (1 - 0.8F * u), t1 = thick * (1 - 0.8F * (i + 1) / parts);
            stick(out, at, next, t0, t1, u > 0.7F ? LIMB_TIP : i % 4 == 2 ? MASS_DARK : LIMB);
            if (branches && (i == 3 || i == 6) && reach * parts > i + 1) {
                float to = (seed + i) % 2 == 0 ? 1 : -1;
                Vector3f off = new Vector3f(dir).add(side.x * 0.9F * to, side.y * 0.9F * to, side.z * 0.9F * to)
                        .add(up.x * 0.35F, up.y * 0.35F - 0.25F, up.z * 0.35F);
                tendril(out, next, off, length * (i == 3 ? 0.42F : 0.3F), t1 * 0.75F, seed * 5 + i, time, clamp01((reach - u) * 2), false);
            }
            at = next;
        }
    }

    // ---------------------------------------------------------------- cubes

    private static final float TAU = (float) (Math.PI * 2);

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private static float clamp01(float x) {
        return Math.max(0, Math.min(1, x));
    }

    private static float ease(float x) {
        x = clamp01(x);
        return x * x * (3 - 2 * x);
    }

    /** Steady, 0 to 1, of two numbers. */
    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }

    /** A point {@code u} (0 to 1) of the way along the points {@code way}, smoothly (Catmull-Rom). */
    private static Vector3f along(float[][] way, float u) {
        int n = way.length - 1;
        float f = Math.min(n - 1e-4F, u * n);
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

    /** A box: its low corner and size, one colour. */
    private static void box(Out out, float x, float y, float z, float w, float h, float d, int colour) {
        if (w <= 0 || h <= 0 || d <= 0) {
            return;
        }
        Vector3f[] p = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            p[i] = new Vector3f((i & 1) == 0 ? x : x + w, (i & 2) == 0 ? y : y + h, (i & 4) == 0 ? z : z + d);
        }
        out.quad(p[0], p[1], p[3], p[2], new Vector3f(0, 0, -1), colour);
        out.quad(p[5], p[4], p[6], p[7], new Vector3f(0, 0, 1), colour);
        out.quad(p[4], p[0], p[2], p[6], new Vector3f(-1, 0, 0), colour);
        out.quad(p[1], p[5], p[7], p[3], new Vector3f(1, 0, 0), colour);
        out.quad(p[4], p[5], p[1], p[0], new Vector3f(0, -1, 0), colour);
        out.quad(p[2], p[3], p[7], p[6], new Vector3f(0, 1, 0), colour);
    }

    /** A square stick from {@code a} to {@code b}, {@code ta} across at {@code a}, {@code tb} at {@code b}. */
    private static void stick(Out out, Vector3f a, Vector3f b, float ta, float tb, int colour) {
        Vector3f d = new Vector3f(b).sub(a);
        if (d.lengthSquared() < 1e-6F) {
            return;
        }
        d.normalize();
        Vector3f s = Math.abs(d.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        s.cross(d).normalize();
        Vector3f u = new Vector3f(d).cross(s).normalize();
        // (Its ends a little past each other: no gaps where it bends.)
        Vector3f from = new Vector3f(a).sub(d.x * ta * 0.25F, d.y * ta * 0.25F, d.z * ta * 0.25F);
        Vector3f to = new Vector3f(b).add(d.x * tb * 0.25F, d.y * tb * 0.25F, d.z * tb * 0.25F);
        Vector3f[] p = ring(from, s, u, ta / 2), q = ring(to, s, u, tb / 2);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vector3f normal = new Vector3f(p[i]).add(p[j]).mul(0.5F).sub(from).normalize();
            out.quad(p[i], p[j], q[j], q[i], normal, colour);
        }
        out.quad(p[3], p[2], p[1], p[0], new Vector3f(d).negate(), colour);
        out.quad(q[0], q[1], q[2], q[3], d, colour);
    }

    private static Vector3f[] ring(Vector3f at, Vector3f s, Vector3f u, float r) {
        return new Vector3f[]{new Vector3f(at).add(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).add(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r)};
    }
}
