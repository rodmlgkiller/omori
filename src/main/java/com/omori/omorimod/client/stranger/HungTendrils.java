package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.something.BasilSomethingRound;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omorimod.client.stranger.HungBody.HEAD;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_ARM;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_SHIN;
import static com.omori.omorimod.client.stranger.HungBody.LEFT_THIGH;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_ARM;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_SHIN;
import static com.omori.omorimod.client.stranger.HungBody.RIGHT_THIGH;
import static com.omori.omorimod.client.stranger.HungBody.TORSO;

/**
 * The tendrils of STRANGER's SOMETHING as it holds it up in the CHURCH OF SOMETHING (the user, 2027-01-01: "su something
 * estara como estaba en la pelea, y enrolla sus tentaculos en los pilares como en el juego original"): the rest of it is
 * round its hips as in the fight ({@link BasilSomethingRound#body}); of its tendrils, those to its sides go out to the two
 * great columns and wind round them, as OMORI draws them ending on both; the others hold STRANGER: right through its belly,
 * round its arms and its legs. Square sticks of its own colours, tapering and forking as in the fight; each comes out of
 * one of its lumps or knots, well inside it (the user, 2027-01-01: "hay un tentaculo que no esta conectado del todo al
 * modelo de something": those under it, at its shoulders and its legs began short of it, open).
 * <p>
 * In STRANGER's pixels about its neck where it hangs at rest ({@link HungPose}), its own roots in its drawing's.
 */
final class HungTendrils {

    /**
     * Where what holds it is, in those pixels: how far behind it the wall is; the columns' shafts, their middles to either
     * side and from its own depth, half as wide as they are.
     */
    record Place(float unit, float wall, float left, float right, float columnZ, float half) {
    }

    /** What is lit of the top of one of them. */
    private static final int SHEEN = 0x24242D;
    /** How much of it is left at its tip, and how thick those to the columns are: as in the fight. */
    private static final float TIP = 0.22F, FAR = BasilSomethingRound.SCALE;

    /**
     * Those to the columns: which (-1 its right, the viewer's left; 1 its left), the root and the way it leaves by (its
     * drawing's pixels, as BasilSomethingRound.WAYS), how high over its hips it comes to the column (blocks), how many
     * times round, how much it climbs each time (blocks; under 0: down), before it first (1) or behind (-1), how thick
     * (its drawing's), how it hangs on its way (sixteenths of a block).
     */
    private static final float[][] COLUMNS = {
            {-1, -14, 19, -30, -20, 32, -6, 6.35F, 1.8F, 0.46F, 1, 12, 3.5F},
            {-1, -43, 11, -12, -26, 28, -12, 4.45F, 2.3F, 0.40F, -1, 13, -4},
            {-1, -50, 4, -4, -34, 18, -4, 2.45F, 1.8F, 0.42F, 1, 14, 4},
            {-1, -50, 1, 0, -38, 1, 14, 0.35F, 2.4F, -0.38F, 1, 15, -5},
            {-1, -50, -2, -6, -30, -20, -12, -1.85F, 1.7F, -0.44F, -1, 13, -3},
            {-1, -48, -2, 0, -24, -30, 12, -4.35F, 2.2F, -0.46F, 1, 12, -7},
            {1, 13, 19, -30, 18, 32, -8, 5.75F, 2.2F, 0.44F, -1, 12, 3},
            {1, 49, 11, -13, 20, 28, -14, 3.85F, 1.8F, 0.42F, 1, 13, -4},
            {1, 46, 4, -4, 34, 16, -6, 1.75F, 2.4F, 0.36F, 1, 14, 5},
            {1, 46, -1, 0, 38, -3, 14, -0.35F, 1.7F, -0.42F, -1, 15, -4},
            {1, 45, -4, -7, 28, -18, -12, -2.55F, 2.3F, -0.40F, 1, 13, -5},
            {1, 44, -4, 0, 20, -30, 14, -5.05F, 1.9F, -0.48F, 1, 12, -7}};
    /** Those that fork off one of those: which, how far along it is free, and where they come to the column, as those. */
    private static final float[][] FORKS = {
            {1, 0.52F, 5.45F, 1.2F, 0.42F, 1, 7, 2}, {3, 0.42F, -0.75F, 1.3F, -0.4F, -1, 8, -3}, {5, 0.55F, -5.35F, 1.1F, -0.44F, -1, 7, -3},
            {7, 0.45F, 4.85F, 1.3F, 0.42F, -1, 7, 2}, {8, 0.5F, 0.85F, 1.1F, -0.4F, 1, 7, -2}, {10, 0.48F, -3.6F, 1.3F, -0.42F, -1, 8, -3}};

    /**
     * The roots of those that hold STRANGER (its drawing's pixels): the one through its belly, those of its arms and its
     * legs (its left ones; the others across from them), the one by its head, the one that hangs under it.
     */
    private static final Vector3f THROUGH = new Vector3f(-4, 4, -28), ARMS = new Vector3f(33, 9, -24), LEGS = new Vector3f(25, -17, -21),
            CROWN = new Vector3f(6, 19, -30), UNDER = new Vector3f(0, -22, -17);

    /** How high in its body its hips are (client/StrangerWounds, the same): SOMETHING's middle. */
    static final float HIPS = -11.4F;
    private static final int A_TURN = 16;

    private HungTendrils() {
    }

    // ---------------------------------------------------------------- one of them

    /** One, ring by ring: where each is, how loose it is there (how far it writhes, pixels). */
    private static final class Tendril {
        final List<Vector3f> at = new ArrayList<>();
        final List<Float> loose = new ArrayList<>();

        void add(Vector3f point, float free) {
            at.add(point);
            loose.add(free);
        }

        /** Smoothly through these ({x, y, z, how loose}), in so many pieces a bend. */
        Tendril through(int parts, float[]... bends) {
            int n = bends.length - 1;
            for (int i = 0; i < n; i++) {
                float[] a = bends[Math.max(0, i - 1)], b = bends[i], c = bends[i + 1], d = bends[Math.min(n, i + 2)];
                for (int j = at.isEmpty() || i > 0 ? 0 : 1; j < parts; j++) {
                    float k = j / (float) parts;
                    float[] p = new float[4];
                    for (int axis = 0; axis < 4; axis++) {
                        p[axis] = axis == 3 ? b[3] + (c[3] - b[3]) * k : curve(a[axis], b[axis], c[axis], d[axis], k);
                    }
                    add(new Vector3f(p[0], p[1], p[2]), p[3]);
                }
            }
            add(new Vector3f(bends[n][0], bends[n][1], bends[n][2]), bends[n][3]);
            return this;
        }

        /** Where it has got to. */
        Vector3f end() {
            return at.get(at.size() - 1);
        }
    }

    private static float curve(float a, float b, float c, float d, float k) {
        return 0.5F * (2 * b + (c - a) * k + (2 * a - 5 * b + 4 * c - d) * k * k + (3 * b - a - 3 * c + d) * k * k * k);
    }

    private static float[] bend(Vector3f at, float loose) {
        return new float[]{at.x, at.y, at.z, loose};
    }

    // ---------------------------------------------------------------- all of them

    static void draw(VertexConsumer out, Matrix4f to, HungPose pose, Place place, double t) {
        Matrix4f own = pose.something();
        Tendril[] all = new Tendril[COLUMNS.length];
        for (int i = 0; i < COLUMNS.length; i++) {
            float[] c = COLUMNS[i];
            int side = (int) c[0];
            float hangs = c[12] / 16 * 1.4F / place.unit;
            Vector3f root = own.transformPosition(c[1], c[2], c[3], new Vector3f());
            Vector3f leaves = own.transformPosition(c[1] + c[4], c[2] + c[5], c[3] + c[6], new Vector3f());
            all[i] = toColumn(place, side, root, leaves, c[7], c[8], c[9], (int) c[10], c[11] * FAR, hangs, t, i);
            stick(out, to, all[i], c[11] * FAR, t, i);
        }
        for (int i = 0; i < FORKS.length; i++) {
            float[] f = FORKS[i];
            Tendril of = all[(int) f[0]];
            // (Off the part of it that is free: its first three bends, and a little of the fourth.)
            int ring = Math.round(f[1] * FREE);
            Vector3f root = moved(of, ring, t, (int) f[0]), next = moved(of, ring + 1, t, (int) f[0]);
            Vector3f way = new Vector3f(next).sub(root).normalize(9);
            way.y += f[2] > COLUMNS[(int) f[0]][7] ? 5 : -5;
            Vector3f leaves = new Vector3f(root).add(way);
            Tendril fork = toColumn(place, (int) COLUMNS[(int) f[0]][0], root, leaves, f[2], f[3], f[4], (int) f[5], f[6] * FAR, f[7] / 16 * 1.4F / place.unit, t, 30 + i);
            stick(out, to, fork, f[6] * FAR, t, 30 + i);
        }
        onStranger(out, to, own, pose, t);
    }

    /** So many rings of one to a column are free of it. */
    private static final int BEND = 4, FREE = 4 * BEND;

    /** Out from its root to a column, round it, its end off it again. */
    private static Tendril toColumn(Place place, int side, Vector3f root, Vector3f leaves, float high, float turns, float climb, int first, float thick,
                                    float hangs, double t, int seed) {
        float axis = side < 0 ? place.left : place.right, y = HIPS + high / place.unit, rise = climb / place.unit;
        float off = place.half + thick * 0.24F;
        double from = Math.toRadians(first > 0 ? 38 : -38);
        Tendril tendril = new Tendril();
        Vector3f on = round(axis, side, y, place.columnZ, off, from);
        // Before it: coming in aslant from STRANGER's side, less so the nearer.
        Vector3f near = new Vector3f(on).lerp(leaves, 0.27F).add(0, (on.y - leaves.y) * 0.1F + hangs * 0.3F, first * 0.8F);
        Vector3f middle = new Vector3f(leaves).lerp(near, 0.5F).add(0, (on.y - leaves.y) * 0.03F + hangs, 1.5F * HungPose.sin(seed * 2.3));
        tendril.through(BEND, bend(root, 0), bend(leaves, 0.7F), bend(middle, 1.7F), bend(near, 0.8F), bend(on, 0));
        // Round it: creeping a little on, and back.
        int rings = Math.round(turns * A_TURN);
        double creeps = 0.30 * Math.sin(t * 0.42 + seed * 1.9);
        for (int i = 1; i <= rings; i++) {
            float k = i / (float) rings;
            double angle = from + first * (2 * Math.PI * turns * k + creeps * k);
            tendril.add(round(axis, side, y + rise * turns * k + 0.5F * k * HungPose.sin(t * 0.6 + seed), place.columnZ, off - thick * 0.13F * k, angle), 0);
        }
        // Its end off it, feeling about.
        double last = from + first * (2 * Math.PI * turns + creeps);
        for (int i = 1; i <= 6; i++) {
            float k = i / 6F;
            tendril.add(round(axis, side, y + rise * (turns + 0.42F * k) + Math.signum(rise) * 3.4F * k * k, place.columnZ, off - thick * 0.13F + 5.4F * k * k,
                    last + first * 1.5 * k), 2.6F * k * k);
        }
        return tendril;
    }

    /** A point round a column, at that angle: 0 on the side towards STRANGER, a quarter turn on before it. Square, as it is; its corners off. */
    private static Vector3f round(float axis, int side, float y, float z, float off, double angle) {
        double c = Math.cos(angle), s = Math.sin(angle);
        double far = off / Math.pow(Math.pow(Math.abs(c), 7) + Math.pow(Math.abs(s), 7), 1 / 7.0);
        return new Vector3f((float) (axis - side * c * far), y, (float) (z + s * far));
    }

    /** What holds STRANGER itself. */
    private static void onStranger(VertexConsumer out, Matrix4f to, Matrix4f own, HungPose pose, double t) {
        // Right through its belly, from behind, and round its side.
        Tendril through = new Tendril().through(4, bend(own.transformPosition(THROUGH, new Vector3f()), 0), on(pose, TORSO, -1.3F, -7.0F, -4.4F, 0.2F), on(pose, TORSO, -0.9F, -6.9F, 0, 0),
                on(pose, TORSO, -0.7F, -6.7F, 3.4F, 0), on(pose, TORSO, 0.4F, -6.5F, 5.6F, 0.2F), on(pose, TORSO, 2.4F, -7.6F, 5.2F, 0.3F), on(pose, TORSO, 4.6F, -8.6F, 3.4F, 0),
                on(pose, TORSO, 5.4F, -8.9F, 0.2F, 0), on(pose, TORSO, 5.0F, -8.6F, -2.8F, 0));
        stick(out, to, through, 2.6F, t, 61);
        // Round its arms, by its shoulders.
        for (int side = -1; side <= 1; side += 2) {
            int arm = side < 0 ? RIGHT_ARM : LEFT_ARM;
            Tendril hold = new Tendril().through(4, bend(own.transformPosition(side * ARMS.x, ARMS.y, ARMS.z, new Vector3f()), 0), on(pose, TORSO, side * 8.2F, -6.5F, -4.6F, 0.5F),
                    onLimb(pose, arm, 0.6F, side * 200, 0.5F));
            limb(hold, pose, arm, 0.6F, -3.2F, side * 200, side * -1.35F, 1.5F, 2);
            Vector3f end = hold.end();
            hold.through(4, bend(end, 0), new float[]{end.x + side * 1.2F, end.y + 2.2F, end.z + 1.6F, 0.6F}, new float[]{end.x + side * 0.2F, end.y + 4.6F, end.z + 2.6F, 1.4F});
            stick(out, to, hold, 2.0F, t, 62 + side);
        }
        // Round its legs, from its mouth down.
        for (int side = -1; side <= 1; side += 2) {
            int thigh = side < 0 ? RIGHT_THIGH : LEFT_THIGH, shin = side < 0 ? RIGHT_SHIN : LEFT_SHIN;
            Tendril hold = new Tendril().through(4, bend(own.transformPosition(side * LEGS.x, LEGS.y, LEGS.z, new Vector3f()), 0), onLimb(pose, thigh, -4.4F, side * 100, 1.6F), onLimb(pose, shin, -0.6F, side * 60, 0.6F));
            limb(hold, pose, shin, -0.6F, -4.6F, side * 60, side * -1.8F, 2, 2);
            Vector3f end = hold.end();
            hold.through(4, bend(end, 0), new float[]{end.x + side * 2.6F, end.y - 2.4F, end.z + 1.0F, 0.8F}, new float[]{end.x + side * 2.2F, end.y - 6.4F, end.z + 1.6F, 1.8F},
                    new float[]{end.x + side * 4.6F, end.y - 9.2F, end.z + 0.8F, 2.8F});
            stick(out, to, hold, 2.3F, t, 65 + side);
        }
        // One by its head, one under it: loose.
        Vector3f crown = pose.point(HEAD, 3.6F, 7.4F, -5.4F);
        Tendril by = new Tendril().through(5, bend(own.transformPosition(CROWN, new Vector3f()), 0), on(pose, TORSO, 4.4F, 3.0F, -7.0F, 0.6F), new float[]{crown.x + 1.6F, crown.y + 0.4F, crown.z, 0.8F},
                new float[]{crown.x + 3.4F + 1.2F * HungPose.sin(t * 0.8), crown.y + 5.2F, crown.z + 2.4F, 1.2F},
                new float[]{crown.x - 1.0F + 2.0F * HungPose.sin(t * 0.8 + 0.7), crown.y + 7.6F + HungPose.sin(t * 0.55), crown.z + 5.6F, 1.8F});
        stick(out, to, by, 2.4F, t, 70);
        Vector3f under = own.transformPosition(UNDER, new Vector3f());
        Tendril loose = new Tendril().through(5, bend(under, 0), new float[]{under.x - 1.5F, under.y - 6, under.z + 1.5F, 1.2F}, new float[]{under.x + 1.6F, under.y - 12, under.z + 0.6F, 2.2F},
                new float[]{under.x - 0.6F + 1.5F * HungPose.sin(t * 0.7), under.y - 17, under.z + 2.2F, 3});
        stick(out, to, loose, 2.1F, t, 71);
    }

    /** For tests: how deep in SOMETHING's body the root of each of its tendrils is (its drawing's pixels; under 0: out of it). */
    static float[] rootsForTests() {
        List<Vector3f> roots = new ArrayList<>();
        for (float[] c : COLUMNS) {
            roots.add(new Vector3f(c[1], c[2], c[3]));
        }
        for (int side = -1; side <= 1; side += 2) {
            roots.add(new Vector3f(side * ARMS.x, ARMS.y, ARMS.z));
            roots.add(new Vector3f(side * LEGS.x, LEGS.y, LEGS.z));
        }
        roots.addAll(List.of(THROUGH, CROWN, UNDER));
        float[] deep = new float[roots.size()];
        for (int i = 0; i < deep.length; i++) {
            deep[i] = BasilSomethingRound.within(roots.get(i).x, roots.get(i).y, roots.get(i).z);
        }
        return deep;
    }

    private static float[] on(HungPose pose, int piece, float x, float y, float z, float loose) {
        return bend(pose.point(piece, x, y, z), loose);
    }

    /** A point just off a limb, {@code y} of its own down it, at that angle round it (degrees; 0: before it). */
    private static float[] onLimb(HungPose pose, int piece, float y, float degrees, float off) {
        double a = Math.toRadians(degrees);
        boolean arm = piece == RIGHT_ARM || piece == LEFT_ARM;
        double s = Math.sin(a), c = Math.cos(a), far = 1 / Math.pow(Math.pow(Math.abs(s), 5) + Math.pow(Math.abs(c), 5), 0.2);
        return on(pose, piece, (float) (s * far * ((arm ? 1.5 : 2) + off + 0.55)), y, (float) (c * far * (2 + off + 0.55)), 0);
    }

    /** On round a limb, from {@code y0} of it to {@code y1}, so many times. */
    private static void limb(Tendril tendril, HungPose pose, int piece, float y0, float y1, float degrees, float turns, float halfWide, float halfDeep) {
        int n = Math.round(Math.abs(turns) * 10);
        for (int i = 1; i <= n; i++) {
            float k = i / (float) n;
            float[] at = onLimb(pose, piece, y0 + (y1 - y0) * k, degrees + 360 * turns * k, 0.25F - 0.3F * k);
            tendril.add(new Vector3f(at[0], at[1], at[2]), 0);
        }
    }

    // ---------------------------------------------------------------- drawn

    /** A ring's place as it writhes now. */
    private static Vector3f moved(Tendril tendril, int ring, double t, int seed) {
        Vector3f at = new Vector3f(tendril.at.get(ring));
        float free = tendril.loose.get(ring);
        if (free > 0) {
            for (int axis = 0; axis < 3; axis++) {
                at.setComponent(axis, at.get(axis) + free * (0.7F * HungPose.sin(t * 1.0 + seed * 1.7 + axis * 2.1 + ring * 0.33) + 0.3F * HungPose.sin(t * 2.2 + seed * 0.9 + axis * 1.3 - ring * 0.6)));
            }
        }
        return at;
    }

    /** It, so thick at its root: a square tube, tapering to its tip as in the fight, something of a swallow going along it now and then. */
    private static void stick(VertexConsumer out, Matrix4f to, Tendril tendril, float thick, double t, int seed) {
        int n = tendril.at.size();
        Vector3f[] at = new Vector3f[n];
        float[] far = new float[n];
        for (int i = 0; i < n; i++) {
            at[i] = moved(tendril, i, t, seed);
            far[i] = i == 0 ? 0 : far[i - 1] + at[i].distance(at[i - 1]);
        }
        Vector3f side = null;
        Vector3f[] ring = null;
        int band = 0;
        for (int i = 0; i < n; i++) {
            Vector3f way = new Vector3f(at[Math.min(n - 1, i + 1)]).sub(at[Math.max(0, i - 1)]);
            if (way.lengthSquared() < 1e-6F) {
                continue;
            }
            way.normalize();
            // (Its sides carried on along it: it does not twist where it turns up or down.)
            side = side == null ? new Vector3f(way).cross(Math.abs(way.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0))
                    : new Vector3f(side).sub(new Vector3f(way).mul(side.dot(way)));
            if (side.lengthSquared() < 1e-5F) {
                side = new Vector3f(way).cross(0.3F, 0.5F, 0.8F);
            }
            side.normalize();
            Vector3f up = new Vector3f(way).cross(side).normalize();
            float u = far[i] / far[n - 1];
            double swallow = Math.sin(t * 1.7 - far[i] * 0.085 + seed * 2.4);
            float half = thick / 2 * (TIP + (1 - TIP) * (float) Math.pow(1 - u, 1.35)) * (1 + 0.24F * (float) Math.pow(Math.max(0, swallow), 6));
            Vector3f[] now = {corner(at[i], side, up, half, half), corner(at[i], side, up, -half, half), corner(at[i], side, up, -half, -half), corner(at[i], side, up, half, -half)};
            if (ring != null) {
                int rgb = u > 0.8F ? BasilSomethingRound.LIMB_TIP : band++ % 4 == 2 ? BasilSomethingRound.LIMB_DARK : BasilSomethingRound.LIMB;
                for (int c = 0; c < 4; c++) {
                    int d = (c + 1) % 4;
                    quad(out, to, sheen(rgb, new Vector3f(now[c]).add(now[d]).mul(0.5F).sub(at[i]).normalize()), ring[c], ring[d], now[d], now[c]);
                }
            }
            if (i == n - 1) {
                quad(out, to, sheen(BasilSomethingRound.LIMB_TIP, way), now[0], now[1], now[2], now[3]);
            }
            if (ring == null) {
                // (Shut at its root too: never seen into.)
                quad(out, to, sheen(BasilSomethingRound.LIMB_DARK, new Vector3f(way).negate()), now[3], now[2], now[1], now[0]);
            }
            ring = now;
        }
    }

    /** Its black as it is seen of a side that looks that way: wet over it, blackest under it. */
    private static int sheen(int rgb, Vector3f n) {
        float up = Math.max(0, n.y), k = 0.45F * up * up + 0.12F * Math.max(0, n.z);
        int argb = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            float c = (rgb >> shift & 255) * (n.y < 0 ? 1 - 0.4F * n.y * n.y : 1);
            argb |= Math.round(c + ((SHEEN >> shift & 255) - c) * k) << shift;
        }
        return argb;
    }

    private static Vector3f corner(Vector3f at, Vector3f a, Vector3f b, float x, float y) {
        return new Vector3f(at.x + a.x * x + b.x * y, at.y + a.y * x + b.y * y, at.z + a.z * x + b.z * y);
    }

    static void quad(VertexConsumer out, Matrix4f to, int argb, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        Vector3f q = new Vector3f();
        for (int i = 0; i < 4; i++) {
            to.transformPosition(i == 0 ? a : i == 1 ? b : i == 2 ? c : d, q);
            out.addVertex(q.x, q.y, q.z).setColor(argb);
        }
    }
}
