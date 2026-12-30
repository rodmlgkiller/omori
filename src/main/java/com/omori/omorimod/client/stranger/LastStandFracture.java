package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;

import static com.omori.omorimod.client.stranger.LastStandDraw.argb;
import static com.omori.omorimod.client.stranger.LastStandDraw.ease;
import static com.omori.omorimod.client.stranger.LastStandDraw.hash;
import static com.omori.omorimod.client.stranger.LastStandDraw.mix;

/**
 * The ceiling broken as glass in the cutscene of STRANGER's last stand (the user, 2026-12-30: "los tentaculos que ya haya
 * en el techo comienzen a agitarse y el techo se empieze a agritar hasta fracturarse como si estubiera hecho de cristal
 * dejando una fractura similar a esta", with a picture of a red break in a sky: a long ragged hole of three lobes, its rim
 * a bright pink red in chunks, darker red in flat pieces within, a white light at its middle and two lesser ones with a
 * streak across each, small shards of glass about it and thin white cracks out from it). And then (the same day): "que a
 * traves de la grieta se ve a un vacio rojo como un parallax como el que hay en esta imagen en el que habra ojas de arbol
 * negras y secas en pequeñas cantidades callendo por dentro y saliendo de la grieta", with a picture of a window whose
 * panes are one flat red behind black bars.
 *
 * <p>Here: cracks of light spread over the ceiling from where each tendril went into it, a burst at a time
 * ({@link StrangerLastStand#CRACKING}), until they have drawn all of what is to fall, in pieces; then it breaks
 * ({@link StrangerLastStand#SHATTER}): its pieces come down, tumbling, from its middle out, and what is left is the hole:
 * long the way {@link LastStandClient#axis} says, its rim as the first picture has it.
 *
 * <p>Through it, a void of one flat red, far behind the ceiling: the ceiling has a thickness (its far side's inner
 * wall is seen, more of it the more from aside one looks), and dead leaves, black, fall in that void at every depth:
 * each is seen only where the eye's own line to it goes through the hole, so they slide behind its rim as one walks
 * (what is beyond the ceiling is laid on the ceiling as seen from the eye, and cut to the hole: nothing of it shows
 * past the rim, with no ceiling there to hide it). Those that come down to the hole fall through it into the room,
 * down to the boards, lie there a while and are gone.
 */
final class LastStandFracture {

    /** Corners of the hole's rim; its half length and its half width at its widest (blocks). */
    private static final int CORNERS = 28;
    private static final double LONG = 5.2, WIDE = 2.9;
    /** A crack is of what falls, of the hole's rim, or of what stays round it. */
    private static final int FALLS = 0, RIM = 1, STAYS = 2;

    /** A crack on the ceiling: from and to (blocks along and across from its middle), the tick of the cutscene it begins at. */
    private record Line(double u0, double v0, double u1, double v1, float born, int kind, float wide) {
    }

    /** A piece of it, falling. */
    private static final class Shard {
        Vec3 at, was, speed, about;
        /** Its corners from its middle, lying flat (blocks along and across). */
        double[][] shape;
        float turn, turnWas, spin;
        int waits, age, seed;
        boolean small, pale;
    }

    private static final List<Line> LINES = new ArrayList<>();
    private static final List<Shard> SHARDS = new ArrayList<>();
    /** The rim's corners, and the two rings of corners within it that its pieces are cut along. */
    private static final double[][] OUT = new double[CORNERS][], MID = new double[CORNERS][], IN = new double[CORNERS][];
    private static double[] middle = {0, 0};
    /** The burst each corner of the rim is reached at. */
    private static final int[] BURST = new int[CORNERS];
    private static long builtFor = -1;
    private static boolean broken;
    private static int tinkled = -99;

    /** A three-cornered piece of the hole (along and across from the ceiling's middle), and the box it is in. */
    private record Wedge(double[] a, double[] b, double[] c, double turn, double u0, double v0, double u1, double v1) {
    }

    /** The hole: every piece of it, from its middle to each side of its rim; and the box all of it is in. */
    private static final List<Wedge> HOLE = new ArrayList<>();
    private static final double[] HOLE_BOX = new double[4];
    /** The void's red: one flat colour (the user's picture: its window's panes). */
    private static final int VOID = 0xC61100;
    /** How thick the ceiling is where it broke (blocks): its inner wall, seen from aside. */
    private static final double THICK = 0.34;
    /** What is cut to the hole reaches this far past each piece's sides (blocks), so that no line shows between two. */
    private static final double LAP = 0.006;
    /** For tests: the leaves seen beyond it last, and those out of it in the room. */
    private static int leavesBeyond, leavesOut;

    private LastStandFracture() {
    }

    static void clear() {
        LINES.clear();
        SHARDS.clear();
        builtFor = -1;
        broken = false;
        tinkled = -99;
        HOLE.clear();
        leavesBeyond = leavesOut = 0;
    }

    static int leavesBeyond() {
        return leavesBeyond;
    }

    static int leavesOut() {
        return leavesOut;
    }

    static int shards() {
        return SHARDS.size();
    }

    // ---------------------------------------------------------------- where it is

    /** The world's point of the ceiling so far along and across from its middle, that far under it. */
    private static Vec3 at(double u, double v, double under) {
        Vec3 c = LastStandClient.crack(), a = LastStandClient.axis();
        return new Vec3(c.x + a.x * u - a.z * v, c.y - under, c.z + a.z * u + a.x * v);
    }

    private static Vec3 at(double[] p, double under) {
        return at(p[0], p[1], under);
    }

    /** Along and across from its middle, of a point of the world. */
    private static double[] flat(Vec3 world) {
        Vec3 d = world.subtract(LastStandClient.crack()), a = LastStandClient.axis();
        return new double[]{d.x * a.x + d.z * a.z, -d.x * a.z + d.z * a.x};
    }

    /** Whether that point of the ceiling is of what falls. */
    static boolean inside(Vec3 world) {
        return builtFor >= 0 && within(flat(world));
    }

    /**
     * Whether that point of the room, looked at from {@code eye}, is before what falls of the ceiling (or right beside
     * it): seen against the break, once it is there.
     */
    static boolean before(Vec3 eye, Vec3 point) {
        double roof = LastStandClient.crack().y;
        if (builtFor < 0 || point.y < eye.y + 0.5 || roof <= point.y - 0.01) {
            return false;
        }
        double[] p = flat(eye.add(point.subtract(eye).scale((roof - eye.y) / (point.y - eye.y))));
        return within(new double[]{middle[0] + (p[0] - middle[0]) / 1.12, middle[1] + (p[1] - middle[1]) / 1.12});
    }

    private static boolean within(double[] p) {
        boolean in = false;
        for (int i = 0, j = CORNERS - 1; i < CORNERS; j = i++) {
            double[] a = OUT[i], b = OUT[j];
            if (a[1] > p[1] != b[1] > p[1] && p[0] < (b[0] - a[0]) * (p[1] - a[1]) / (b[1] - a[1]) + a[0]) {
                in = !in;
            }
        }
        return in;
    }

    /** How wide the hole is there along its length (-1 to 1): three lobes, the middle one the widest. */
    private static double lobes(double c) {
        double a = bump(c, -0.63, 0.24) * 0.74, b = bump(c, 0.04, 0.27), d = bump(c, 0.66, 0.22) * 0.8;
        return 0.3 + 0.7 * Math.max(a, Math.max(b, d));
    }

    private static double bump(double c, double at, double wide) {
        double k = (c - at) / wide;
        return Math.exp(-k * k);
    }

    // ---------------------------------------------------------------- drawn up once

    /** What is to break, and every crack on its way there: {@code roots}, where the tendrils went into the ceiling. */
    private static void build(List<Vec3> roots) {
        long key = LastStandClient.cutAt();
        if (builtFor == key) {
            return;
        }
        builtFor = key;
        LINES.clear();
        SHARDS.clear();
        broken = false;
        long seed = LastStandClient.attackAt() * 31 + 7;
        for (int i = 0; i < CORNERS; i++) {
            double turn = Math.PI * 2 * (i + 0.6 * (hash(seed, i, 101) - 0.5)) / CORNERS, c = Math.cos(turn), s = Math.sin(turn);
            // (Ragged: one corner out, the next in.)
            double jag = (i % 2 == 0 ? 1 : -1) * (0.07 + 0.17 * hash(seed, i, 102));
            OUT[i] = new double[]{LONG * c * (1 + 0.5 * jag), WIDE * s * lobes(c) * (1 + jag)};
            double mid = 0.8 + 0.09 * (hash(seed, i, 103) - 0.5), in = 0.44 + 0.12 * (hash(seed, i, 104) - 0.5);
            MID[i] = new double[]{OUT[i][0] * mid, OUT[i][1] * mid};
            IN[i] = new double[]{OUT[i][0] * in, OUT[i][1] * in};
        }
        middle = new double[]{0.3 * (hash(seed, 0, 105) - 0.5), 0.2 * (hash(seed, 0, 106) - 0.5)};
        HOLE.clear();
        HOLE_BOX[0] = HOLE_BOX[1] = Double.MAX_VALUE;
        HOLE_BOX[2] = HOLE_BOX[3] = -Double.MAX_VALUE;
        for (int i = 0; i < CORNERS; i++) {
            double[] p = OUT[i], q = OUT[(i + 1) % CORNERS];
            double turn = cross(middle, p, q);
            if (Math.abs(turn) < 1e-9) {
                continue;
            }
            HOLE.add(new Wedge(middle, p, q, Math.signum(turn), Math.min(middle[0], Math.min(p[0], q[0])) - LAP,
                    Math.min(middle[1], Math.min(p[1], q[1])) - LAP, Math.max(middle[0], Math.max(p[0], q[0])) + LAP,
                    Math.max(middle[1], Math.max(p[1], q[1])) + LAP));
            HOLE_BOX[0] = Math.min(HOLE_BOX[0], p[0]);
            HOLE_BOX[1] = Math.min(HOLE_BOX[1], p[1]);
            HOLE_BOX[2] = Math.max(HOLE_BOX[2], p[0]);
            HOLE_BOX[3] = Math.max(HOLE_BOX[3], p[1]);
        }

        // (The rim's corners nearest a tendril are reached first.)
        List<double[]> from = new ArrayList<>();
        for (Vec3 root : roots) {
            from.add(flat(root));
        }
        double[] near = new double[CORNERS];
        Integer[] order = new Integer[CORNERS];
        for (int i = 0; i < CORNERS; i++) {
            order[i] = i;
            near[i] = from.isEmpty() ? i : Double.MAX_VALUE;
            for (double[] r : from) {
                near[i] = Math.min(near[i], Math.hypot(OUT[i][0] - r[0], OUT[i][1] - r[1]));
            }
        }
        Arrays.sort(order, Comparator.comparingDouble(i -> near[i]));
        for (int rank = 0; rank < CORNERS; rank++) {
            BURST[order[rank]] = 1 + rank * 5 / CORNERS;
        }

        // Round where each tendril went in: out every way, further with each burst; and on to the rim's nearest corner.
        for (int k = 0; k < from.size(); k++) {
            double[] r = from.get(k);
            for (int j = 0; j < 6; j++) {
                int n = k * 16 + j;
                double turn = (j + hash(seed, n, 110)) / 6 * Math.PI * 2, far = 0.45 + 0.5 * hash(seed, n, 111);
                double u = r[0] + Math.cos(turn) * far, v = r[1] + Math.sin(turn) * far;
                line(r[0], r[1], u, v, 0, 2.5F * hash(seed, n, 114), 0.05F);
                for (int more = 0; more < 2; more++) {
                    turn += (hash(seed, n, 112 + more * 4) - 0.5) * 1.3;
                    far = 0.45 + 0.85 * hash(seed, n, 113 + more * 4);
                    double u1 = u + Math.cos(turn) * far, v1 = v + Math.sin(turn) * far;
                    line(u, v, u1, v1, more == 0 ? 1 + j % 2 : 3 + j % 3, 1.5F * hash(seed, n, 115 + more), 0.036F - 0.008F * more);
                    u = u1;
                    v = v1;
                }
            }
            int to = 0;
            for (int i = 1; i < CORNERS; i++) {
                if (Math.hypot(OUT[i][0] - r[0], OUT[i][1] - r[1]) < Math.hypot(OUT[to][0] - r[0], OUT[to][1] - r[1])) {
                    to = i;
                }
            }
            double u = r[0], v = r[1];
            for (int step = 1; step <= 3; step++) {
                double f = step / 3.0, wander = step == 3 ? 0 : 0.5;
                double u1 = Mth.lerp(f, r[0], OUT[to][0]) + (hash(seed, k * 16 + step, 120) - 0.5) * wander;
                double v1 = Mth.lerp(f, r[1], OUT[to][1]) + (hash(seed, k * 16 + step, 121) - 0.5) * wander;
                line(u, v, u1, v1, Math.max(0, BURST[to] - 2 + step / 2), step * 0.7F, 0.045F);
                u = u1;
                v = v1;
            }
        }
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS, both = Math.max(BURST[i], BURST[j]);
            // Its rim; in from it, piece by piece, to its middle.
            LINES.add(new Line(OUT[i][0], OUT[i][1], OUT[j][0], OUT[j][1], born((BURST[i] + BURST[j] + 1) / 2, hash(seed, i, 130) * 2), RIM, 0.06F));
            add(OUT[i], MID[i], BURST[i] + 1, hash(seed, i, 131) * 2, 0.04F);
            add(MID[i], IN[i], BURST[i] + 2, hash(seed, i, 132) * 2, 0.034F);
            add(MID[i], MID[j], both + 2, hash(seed, i, 133) * 2, 0.03F);
            add(IN[i], IN[j], both + 3, hash(seed, i, 134) * 2, 0.028F);
            if (i % 2 == 0) {
                add(IN[i], middle, BURST[i] + 3, hash(seed, i, 135) * 2, 0.028F);
            }
            // (As it gives: each piece across.)
            boolean way = hash(seed, i, 136) < 0.5F;
            add(way ? MID[i] : MID[j], way ? OUT[j] : OUT[i], 7, hash(seed, i, 137), 0.022F);
            add(way ? IN[j] : IN[i], way ? MID[i] : MID[j], 7, hash(seed, i, 138), 0.022F);
            // Out from its sharp corners, over what stays.
            if (i % 2 == 0) {
                double length = Math.hypot(OUT[i][0], OUT[i][1]), turn = Math.atan2(OUT[i][1], OUT[i][0]);
                double u = OUT[i][0], v = OUT[i][1];
                int pieces = 2 + (hash(seed, i, 140) < 0.4F ? 1 : 0);
                for (int step = 0; step < pieces && length > 0.01; step++) {
                    turn += (hash(seed, i * 4 + step, 141) - 0.5) * 0.9;
                    double far = 0.45 + 0.9 * hash(seed, i * 4 + step, 142);
                    double u1 = u + Math.cos(turn) * far, v1 = v + Math.sin(turn) * far;
                    LINES.add(new Line(u, v, u1, v1, born(BURST[i] + 1 + step, hash(seed, i * 4 + step, 143) * 2), STAYS, 0.042F - 0.01F * step));
                    u = u1;
                    v = v1;
                }
            }
        }
    }

    private static float born(int burst, float late) {
        // (All of them there a moment before it breaks.)
        return Math.min(StrangerLastStand.CRACKING[Mth.clamp(burst, 0, StrangerLastStand.CRACKING.length - 1)] + late, StrangerLastStand.SHATTER - 1.5F);
    }

    /** A crack within what falls. */
    private static void add(double[] a, double[] b, int burst, float late, float wide) {
        LINES.add(new Line(a[0], a[1], b[0], b[1], born(burst, late), FALLS, wide));
    }

    /** A crack round a tendril: of what falls or of what stays, as where it is. */
    private static void line(double u0, double v0, double u1, double v1, int burst, float late, float wide) {
        boolean falls = within(new double[]{(u0 + u1) / 2, (v0 + v1) / 2});
        LINES.add(new Line(u0, v0, u1, v1, born(burst, late), falls ? FALLS : STAYS, wide));
    }

    /** Of all its cracks, how many are there at that tick (0 to 1). */
    static float cracked(float t) {
        if (LINES.isEmpty()) {
            return 0;
        }
        int there = 0;
        for (Line l : LINES) {
            if (t >= l.born) {
                there++;
            }
        }
        return there / (float) LINES.size();
    }

    // ---------------------------------------------------------------- each tick

    static void tick(ClientLevel level, float t, List<Vec3> roots) {
        build(roots);
        if (!broken && t >= StrangerLastStand.SHATTER) {
            broken = true;
            // (Seen broken from the first: its pieces only if it breaks now.)
            if (t < StrangerLastStand.SHATTER + 12) {
                breakUp(level);
            }
        }
        double floor = LastStandClient.min().y + 0.04;
        List<Shard> born = new ArrayList<>();
        for (Iterator<Shard> it = SHARDS.iterator(); it.hasNext(); ) {
            Shard s = it.next();
            if (s.waits > 0) {
                s.waits--;
                continue;
            }
            s.age++;
            s.was = s.at;
            s.turnWas = s.turn;
            s.speed = s.speed.add(0, -0.045, 0).scale(0.985);
            s.at = s.at.add(s.speed);
            s.turn += s.spin;
            if (s.at.y <= floor || s.age > 140) {
                it.remove();
                if (s.at.y <= floor) {
                    lands(level, s, floor, born, (int) t);
                }
            }
        }
        SHARDS.addAll(born);
        // What still comes loose of its rim, for a while; and the red beyond drifting down out of it.
        if (broken && t < StrangerLastStand.SHATTER + 170) {
            long seed = LastStandClient.attackAt() + (long) t * 977;
            if ((int) t % 4 == 0) {
                int i = (int) (hash(seed, 1, 150) * CORNERS) % CORNERS;
                double f = 0.84 + 0.14 * hash(seed, 2, 151);
                SHARDS.add(small(at(OUT[i][0] * f, OUT[i][1] * f, 0.05), new Vec3((hash(seed, 3, 152) - 0.5) * 0.05, -0.02,
                        (hash(seed, 4, 153) - 0.5) * 0.05), (int) seed, 0.09 + 0.14 * hash(seed, 5, 154)));
            }
            for (int k = 0; k < 2; k++) {
                int i = level.random.nextInt(CORNERS);
                double f = level.random.nextDouble() * 0.95;
                Vec3 p = at(OUT[i][0] * f, OUT[i][1] * f, 0.1);
                level.addParticle(new DustParticleOptions(new Vector3f(1, 0.3F, 0.4F), 0.8F), p.x, p.y, p.z, 0, -0.02, 0);
            }
        }
    }

    /** It breaks: each of its pieces loose, from its middle out. */
    private static void breakUp(ClientLevel level) {
        long seed = LastStandClient.attackAt() * 131 + 3;
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS;
            boolean way = hash(LastStandClient.attackAt() * 31 + 7, i, 136) < 0.5F;
            // (Each cut across, as its last cracks were.)
            if (way) {
                piece(seed, i * 8, 2, MID[i], MID[j], OUT[j]);
                piece(seed, i * 8 + 1, 2, MID[i], OUT[j], OUT[i]);
            } else {
                piece(seed, i * 8, 2, MID[j], OUT[j], OUT[i]);
                piece(seed, i * 8 + 1, 2, MID[i], MID[j], OUT[i]);
            }
            boolean within = hash(LastStandClient.attackAt() * 31 + 7, i, 136) < 0.5F;
            if (within) {
                piece(seed, i * 8 + 2, 1, IN[i], IN[j], MID[i]);
                piece(seed, i * 8 + 3, 1, IN[j], MID[j], MID[i]);
            } else {
                piece(seed, i * 8 + 2, 1, IN[i], IN[j], MID[j]);
                piece(seed, i * 8 + 3, 1, IN[i], MID[j], MID[i]);
            }
            piece(seed, i * 8 + 4, 0, middle, IN[i], IN[j]);
        }
        Vec3 c = LastStandClient.crack();
        for (int k = 0; k < 40; k++) {
            int i = level.random.nextInt(CORNERS);
            double f = level.random.nextDouble();
            Vec3 p = at(OUT[i][0] * f, OUT[i][1] * f, 0.1);
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), p.x, p.y, p.z,
                    (p.x - c.x) * 0.06, -0.1 - level.random.nextDouble() * 0.2, (p.z - c.z) * 0.06);
        }
    }

    /** One piece of it between those three corners: loose a moment later the further out it is ({@code ring}). */
    private static void piece(long seed, int n, int ring, double[] a, double[] b, double[] c) {
        double u = (a[0] + b[0] + c[0]) / 3, v = (a[1] + b[1] + c[1]) / 3;
        Shard s = new Shard();
        s.shape = new double[][]{{a[0] - u, a[1] - v}, {b[0] - u, b[1] - v}, {c[0] - u, c[1] - v}};
        s.at = s.was = at(u, v, 0.05);
        Vec3 out = s.at.subtract(LastStandClient.crack()).multiply(1, 0, 1);
        out = out.lengthSqr() < 1e-4 ? Vec3.ZERO : out.normalize();
        double away = 0.02 + 0.1 * hash(seed, n, 160);
        s.speed = new Vec3(out.x * away + (hash(seed, n, 161) - 0.5) * 0.05, -0.03 - 0.22 * hash(seed, n, 162),
                out.z * away + (hash(seed, n, 163) - 0.5) * 0.05);
        double turn = hash(seed, n, 164) * Math.PI * 2;
        s.about = new Vec3(Math.cos(turn), (hash(seed, n, 165) - 0.5) * 0.5, Math.sin(turn)).normalize();
        s.spin = (0.1F + 0.28F * hash(seed, n, 166)) * (hash(seed, n, 167) < 0.5F ? -1 : 1);
        s.waits = ring == 0 ? (int) (hash(seed, n, 168) * 2) : ring == 1 ? 1 + (int) (hash(seed, n, 168) * 3) : 2 + (int) (hash(seed, n, 168) * 4);
        s.pale = hash(seed, n, 169) < 0.22F;
        s.seed = n;
        SHARDS.add(s);
    }

    private static Shard small(Vec3 at, Vec3 speed, int seed, double size) {
        Shard s = new Shard();
        double a = hash(seed, 1, 170) * Math.PI * 2;
        s.shape = new double[3][];
        for (int k = 0; k < 3; k++) {
            double turn = a + k * 2.1 + (hash(seed, k, 171) - 0.5) * 0.9, far = size * (0.6 + 0.8 * hash(seed, k, 172));
            s.shape[k] = new double[]{Math.cos(turn) * far, Math.sin(turn) * far};
        }
        s.at = s.was = at;
        s.speed = speed;
        s.about = new Vec3(Math.cos(a * 3), 0.3, Math.sin(a * 3)).normalize();
        s.spin = 0.25F + 0.35F * hash(seed, 2, 173);
        s.turn = s.turnWas = hash(seed, 3, 174) * 6;
        s.small = true;
        s.pale = hash(seed, 4, 175) < 0.5F;
        s.seed = seed;
        return s;
    }

    /** A piece comes down on the boards: in splinters, with a ring of glass. */
    private static void lands(ClientLevel level, Shard s, double floor, List<Shard> born, int tick) {
        if (s.small) {
            return;
        }
        for (int k = 0; k < 3; k++) {
            int seed = s.seed * 7 + k + tick * 13;
            born.add(small(new Vec3(s.at.x, floor + 0.06, s.at.z), new Vec3((hash(seed, 1, 180) - 0.5) * 0.3, 0.14 + 0.2 * hash(seed, 2, 181),
                    (hash(seed, 3, 182) - 0.5) * 0.3), seed, 0.1 + 0.12 * hash(seed, 4, 183)));
        }
        for (int k = 0; k < 3; k++) {
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState()), s.at.x, floor + 0.1, s.at.z,
                    (level.random.nextDouble() - 0.5) * 0.3, 0.2, (level.random.nextDouble() - 0.5) * 0.3);
        }
        if (tick - tinkled >= 2) {
            tinkled = tick;
            level.playLocalSound(s.at.x, floor, s.at.z, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 0.5F, 1.5F + level.random.nextFloat() * 0.5F, false);
        }
    }

    // ---------------------------------------------------------------- drawn

    /** All of it, at that tick of the cutscene; how far cracked it is, and how far open (0 to 1 each). */
    static float[] draw(MultiBufferSource.BufferSource buffers, PoseStack.Pose pose, float t, float partial) {
        leavesBeyond = leavesOut = 0;
        if (builtFor < 0 || t < StrangerLastStand.STIR) {
            return new float[]{0, 0};
        }
        float open = t < StrangerLastStand.SHATTER ? 0 : ease((t - StrangerLastStand.SHATTER) / 6F);
        List<Leaf> within = new ArrayList<>(), out = new ArrayList<>();
        if (open > 0) {
            gather(t, within, out);
            // The void; what falls in it; the ceiling's own thickness before that; its rim before all.
            beyond(buffers.getBuffer(LastStandDraw.sheer()), pose);
            buffers.endBatch(LastStandDraw.sheer());
            if (!within.isEmpty()) {
                leavesBeyond = leavesBeyond(buffers.getBuffer(leafType()), pose, within);
                buffers.endBatch(leafType());
            }
            walls(buffers.getBuffer(LastStandDraw.sheer()), pose);
            rim(buffers.getBuffer(LastStandDraw.sheer()), pose);
            buffers.endBatch(LastStandDraw.sheer());
        }
        VertexConsumer sheer = buffers.getBuffer(LastStandDraw.sheer());
        cracks(sheer, pose, t, false);
        buffers.endBatch(LastStandDraw.sheer());
        VertexConsumer glow = buffers.getBuffer(LastStandDraw.glow());
        cracks(glow, pose, t, true);
        if (open > 0) {
            lights(glow, pose, t);
        }
        buffers.endBatch(LastStandDraw.glow());
        if (!SHARDS.isEmpty()) {
            pieces(buffers.getBuffer(LastStandDraw.sheer()), pose, partial);
            buffers.endBatch(LastStandDraw.sheer());
        }
        if (!out.isEmpty()) {
            VertexConsumer leaves = buffers.getBuffer(leafType());
            for (Leaf l : out) {
                LastStandDraw.quad(leaves, pose, l.at.add(l.v).subtract(l.u), BLACK, l.at.add(l.v).add(l.u), BLACK, l.at.subtract(l.v).add(l.u),
                        BLACK, l.at.subtract(l.v).subtract(l.u), BLACK);
            }
            buffers.endBatch(leafType());
            leavesOut = out.size();
        }
        return new float[]{cracked(t), open};
    }

    /** Its cracks: a hot white line each, or (as {@code glow}) the red showing through it. */
    private static void cracks(VertexConsumer out, PoseStack.Pose pose, float t, boolean glow) {
        Vec3 down = new Vec3(0, -1, 0);
        boolean open = t >= StrangerLastStand.SHATTER;
        for (int i = 0; i < LINES.size(); i++) {
            Line l = LINES.get(i);
            if (t < l.born || open && l.kind == FALLS) {
                continue;
            }
            float grown = Mth.clamp((t - l.born) / 2.2F, 0, 1), fresh = 1 - Mth.clamp((t - l.born) / 5F, 0, 1);
            // (Under strain until it gives: each flickering. What stays, steadier and fainter afterwards.)
            float strain = open ? 1 : 0.84F + 0.16F * Mth.sin(t * 2.9F + i * 1.7F);
            float left = open && l.kind == STAYS ? 1 - 0.35F * ease((t - StrangerLastStand.SHATTER) / 60F) : 1;
            Vec3 a = at(l.u0, l.v0, 0.03), b = at(Mth.lerp(grown, l.u0, l.u1), Mth.lerp(grown, l.v0, l.v1), 0.03);
            if (glow) {
                LastStandDraw.line(out, pose, a, b, down, l.wide * (3.2 + 2.5 * fresh), argb((0.3F + 0.5F * fresh) * strain * left, 0xFF1C34));
            } else {
                LastStandDraw.line(out, pose, a, b, down, l.wide * (1 + 0.8 * fresh), argb(0.95F * strain * left, mix(0xFFC2CE, 0xFFFFFF, fresh)));
            }
        }
    }

    /** What is beyond it: a void, one flat red all over. */
    private static void beyond(VertexConsumer out, PoseStack.Pose pose) {
        int red = argb(1, VOID);
        for (Wedge w : HOLE) {
            LastStandDraw.triangle(out, pose, at(w.a, 0.02), red, at(w.b, 0.02), red, at(w.c, 0.02), red);
        }
    }

    /** The teeth of the ceiling left in its rim, here and there: dark against the red. */
    private static void rim(VertexConsumer out, PoseStack.Pose pose) {
        long seed = LastStandClient.attackAt() * 19 + 11;
        Vec3 down = new Vec3(0, -1, 0);
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS;
            if (hash(seed, i, 200) < 0.4F) {
                double f = 0.8 + 0.12 * hash(seed, i, 201), along = 0.25 + 0.5 * hash(seed, i, 202);
                Vec3 tip = at(Mth.lerp(along, OUT[i][0], OUT[j][0]) * f, Mth.lerp(along, OUT[i][1], OUT[j][1]) * f, 0.04);
                Vec3 a = at(OUT[i], 0.04), b = at(OUT[j], 0.04);
                LastStandDraw.triangle(out, pose, a, argb(1, 0x08060A), b, argb(1, 0x08060A), tip, argb(1, 0x14070B));
                LastStandDraw.line(out, pose, a, tip, down, 0.02, argb(0.7F, 0xFF9AB0));
            }
        }
    }

    /**
     * Its lights (added over it): the hot line of its rim, and the white of its breaking, gone in a moment. (No light of
     * its own within it: the void is one red.)
     */
    private static void lights(VertexConsumer out, PoseStack.Pose pose, float t) {
        float since = t - StrangerLastStand.SHATTER, open = ease(since / 6F);
        for (int i = 0; i < CORNERS; i++) {
            LastStandDraw.line(out, pose, at(OUT[i], 0.045), at(OUT[(i + 1) % CORNERS], 0.045), new Vec3(0, -1, 0), 0.05, argb(0.6F * open, 0xFF9CB4));
        }
        float burst = since < 8 ? (1 - since / 8F) * (1 - since / 8F) : 0;
        if (burst > 0) {
            disc(out, pose, 0, 0, LONG * 1.5, WIDE * 2.6, argb(burst, 0xFFE6EA), 0x00FF3050);
        }
    }

    // ---------------------------------------------------------------- what is beyond it, seen through it

    private static double cross(double[] o, double[] p, double[] q) {
        return (p[0] - o[0]) * (q[1] - o[1]) - (p[1] - o[1]) * (q[0] - o[0]);
    }

    /** Where the eye's line to that point (over the ceiling) goes through the ceiling: along and across from its middle. */
    private static double[] onto(Vec3 eye, Vec3 point) {
        double roof = LastStandClient.crack().y;
        return flat(eye.add(point.subtract(eye).scale((roof - eye.y) / (point.y - eye.y))));
    }

    /** What of that piece of the ceiling's plane (its corners in turn, none of them turning in) is in that piece of the hole. */
    private static List<double[]> cut(List<double[]> piece, Wedge w) {
        double[][] corners = {w.a, w.b, w.c};
        List<double[]> now = piece;
        for (int e = 0; e < 3 && now.size() >= 3; e++) {
            double[] p = corners[e], q = corners[(e + 1) % 3];
            double least = -LAP * Math.hypot(q[0] - p[0], q[1] - p[1]);
            List<double[]> next = new ArrayList<>(now.size() + 2);
            for (int i = 0; i < now.size(); i++) {
                double[] from = now.get(i), to = now.get((i + 1) % now.size());
                double f = cross(p, q, from) * w.turn - least, g = cross(p, q, to) * w.turn - least;
                if (f >= 0) {
                    next.add(from);
                }
                if (f >= 0 != g >= 0) {
                    double k = f / (f - g);
                    next.add(new double[]{from[0] + (to[0] - from[0]) * k, from[1] + (to[1] - from[1]) * k});
                }
            }
            now = next;
        }
        return now;
    }

    /** Whether a piece in that box can be in that piece of the hole at all. */
    private static boolean apart(double[] box, Wedge w) {
        return box[2] < w.u0 || box[0] > w.u1 || box[3] < w.v0 || box[1] > w.v1;
    }

    private static double[] box(List<double[]> piece) {
        double[] box = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
        for (double[] p : piece) {
            box[0] = Math.min(box[0], p[0]);
            box[1] = Math.min(box[1], p[1]);
            box[2] = Math.max(box[2], p[0]);
            box[3] = Math.max(box[3], p[1]);
        }
        return box;
    }

    /**
     * The ceiling's thickness: the inner wall of its far side (from wherever one looks: the near side's is behind the
     * ceiling itself), dark, each stretch of the rim its own shade.
     */
    private static void walls(VertexConsumer out, PoseStack.Pose pose) {
        Vec3 eye = LastStandDraw.eye;
        double tall = LastStandClient.crack().y - eye.y;
        if (tall < 0.3) {
            return;
        }
        long seed = LastStandClient.attackAt() * 23 + 13;
        double[] e = flat(eye);
        double near = tall / (tall + THICK);
        for (int i = 0; i < CORNERS; i++) {
            double[] a = OUT[i], b = OUT[(i + 1) % CORNERS];
            // (Its inner face is toward the hole's middle: seen from that side of it only.)
            if (cross(a, b, middle) * cross(a, b, e) <= 0) {
                continue;
            }
            List<double[]> wall = List.of(a, b, new double[]{e[0] + (b[0] - e[0]) * near, e[1] + (b[1] - e[1]) * near},
                    new double[]{e[0] + (a[0] - e[0]) * near, e[1] + (a[1] - e[1]) * near});
            double[] box = box(wall);
            int colour = argb(1, mix(0x12040A, 0x36090E, hash(seed, i, 320)));
            for (Wedge w : HOLE) {
                if (apart(box, w)) {
                    continue;
                }
                List<double[]> piece = cut(wall, w);
                for (int k = 1; k + 1 < piece.size(); k++) {
                    LastStandDraw.triangle(out, pose, at(piece.get(0), 0.026), colour, at(piece.get(k), 0.026), colour, at(piece.get(k + 1), 0.026), colour);
                }
            }
        }
    }

    // ---------------------------------------------------------------- its leaves

    private static final net.minecraft.resources.ResourceLocation LEAF = net.minecraft.resources.ResourceLocation
            .fromNamespaceAndPath(com.omori.omorimod.OmoriMod.MOD_ID, "textures/effect/dry_leaf.png");
    private static final int BLACK = 0xFF000000;
    /**
     * The dead leaves of the void (the user: "ojas de arbol negras y secas en pequeñas cantidades"): counted in columns of
     * it this wide (blocks), so many to each, beginning this far over the ceiling. Some ten of them are seen through the
     * hole at once, and one comes out of it every three seconds or so. Big up there, for dead leaves (0.8 to 1.3 blocks:
     * they are seen from the boards, a dozen blocks under them, against a void with nothing to tell its size by), and
     * smaller and smaller as they come down through the room, a leaf's own size on its boards ({@link #SMALL} of that).
     */
    private static final double COLUMN = 5, DEEP = 7, SMALL = 0.36;
    private static final int TO_EACH = 11;
    /** Ticks one lies on the boards, and then takes to be gone. */
    private static final float LIES = 70, GONE = 18;
    /** How far within the rim one has to come down to fall through the hole (blocks): whole, touching nothing of it. */
    private static final double WHOLE = 0.7;

    /** A leaf at one moment: its middle, and half of it along and across (blocks). */
    private record Leaf(Vec3 at, Vec3 u, Vec3 v) {
    }

    private static net.minecraft.client.renderer.RenderType leafType() {
        return net.minecraft.client.renderer.RenderType.entityCutoutNoCull(LEAF);
    }

    /**
     * Every leaf there is to see at that tick of the cutscene: those {@code within} the void (over the ceiling) that the
     * eye might see through the hole, and those {@code out} of it, in the room.
     */
    private static void gather(float t, List<Leaf> within, List<Leaf> out) {
        Vec3 eye = LastStandDraw.eye, c = LastStandClient.crack();
        double floor = LastStandClient.min().y, tall = c.y - eye.y;
        // The columns of the void seen through the hole from here: over the hole itself, and on from there away from the eye.
        double x0 = Double.MAX_VALUE, z0 = Double.MAX_VALUE, x1 = -Double.MAX_VALUE, z1 = -Double.MAX_VALUE;
        for (int i = 0; i < CORNERS; i++) {
            Vec3 corner = at(OUT[i], 0);
            for (int deep = 0; deep < 2; deep++) {
                double grow = deep == 0 || tall < 0.3 ? 1 : Math.min(7, (tall + DEEP) / tall);
                double x = eye.x + (corner.x - eye.x) * grow - c.x, z = eye.z + (corner.z - eye.z) * grow - c.z;
                x0 = Math.min(x0, x);
                z0 = Math.min(z0, z);
                x1 = Math.max(x1, x);
                z1 = Math.max(z1, z);
            }
        }
        int cx0 = (int) Math.floor((x0 - 1.7) / COLUMN), cx1 = (int) Math.floor((x1 + 1.7) / COLUMN);
        int cz0 = (int) Math.floor((z0 - 1.7) / COLUMN), cz1 = (int) Math.floor((z1 + 1.7) / COLUMN);
        if ((long) (cx1 - cx0 + 1) * (cz1 - cz0 + 1) > 900) {
            return;
        }
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                for (int n = 0; n < TO_EACH; n++) {
                    Leaf leaf = leaf(cx, cz, n, t, floor);
                    if (leaf == null) {
                        continue;
                    }
                    if (leaf.at.y <= c.y) {
                        out.add(leaf);
                    } else if (tall >= 0.3) {
                        within.add(leaf);
                    }
                }
            }
        }
    }

    /**
     * One leaf of one column of the void at that tick of the cutscene (null: not to be seen). Each falls again and again:
     * from high in the void, swaying, turning over and over, down to the ceiling; if it comes to the hole there, whole,
     * on through it and down to the boards, where it lies a while; if not, it is gone before it gets there.
     */
    private static Leaf leaf(int cx, int cz, int n, float t, double floor) {
        Vec3 c = LastStandClient.crack();
        long key = LastStandClient.attackAt() * 31 + cx * 73856093L + cz * 19349663L + n * 83492791L;
        double speed = 0.045 + 0.025 * hash(key, 1, 301);
        double crosses = DEEP / speed, lands = (DEEP + c.y - floor) / speed, all = lands + LIES + GONE + 6;
        double time = t + 6000 + hash(key, 2, 302) * all;
        long turn = (long) Math.floor(time / all);
        double age = time - turn * all;
        long now = key * 1000003L + turn;
        double x0 = (cx + hash(now, 3, 303)) * COLUMN, z0 = (cz + hash(now, 4, 304)) * COLUMN;
        double sway = 0.45 + 0.6 * hash(now, 5, 305), w1 = 0.03 + 0.03 * hash(now, 6, 306), w2 = 0.03 + 0.03 * hash(now, 7, 307);
        double p1 = hash(now, 8, 308) * Math.PI * 2, p2 = hash(now, 9, 309) * Math.PI * 2;
        boolean through = whole(flat(new Vec3(c.x + x0 + sway * Math.sin(w1 * crosses + p1), c.y, c.z + z0 + sway * Math.cos(w2 * crosses + p2))));
        // (Out of it only once it is broken: what came down on the ceiling before stayed on it.)
        if (age >= crosses && (!through || t - (age - crosses) < StrangerLastStand.SHATTER + 3)) {
            return null;
        }
        double big = ease((float) (age / 22));
        if (!through) {
            big *= 1 - ease((float) ((age - crosses + 30) / 30));
        }
        if (age > lands + LIES) {
            big *= 1 - ease((float) ((age - lands - LIES) / GONE));
        }
        if (big <= 0.02) {
            return null;
        }
        double fallen = Math.min(age, lands), size = (0.4 + 0.25 * hash(key, 10, 310)) * big;
        double x = x0 + sway * Math.sin(w1 * fallen + p1), z = z0 + sway * Math.cos(w2 * fallen + p2), y = c.y + DEEP - speed * fallen;
        size *= 1 - (1 - SMALL) * ease((float) ((c.y - y) / (c.y - floor)));
        // Turning over and over about an axis of its own (as the dead leaves about STRANGER: DryAirRenderer).
        double spin = fallen * (0.07 + 0.09 * hash(now, 11, 311)) + p1, tilt = Math.sin(spin * 0.7) * 1.2;
        Vec3 u = new Vec3(Math.cos(spin), Math.sin(spin * 1.3) * 0.5, Math.sin(spin)).normalize();
        Vec3 v = new Vec3(-Math.sin(spin) * Math.sin(tilt), Math.cos(tilt), Math.cos(spin) * Math.sin(tilt));
        if (age > lands) {
            // On the boards: flat, in a few ticks.
            float flat = ease((float) ((age - lands) / 5));
            u = u.lerp(new Vec3(Math.cos(p2), 0, Math.sin(p2)), flat);
            v = v.lerp(new Vec3(-Math.sin(p2), 0, Math.cos(p2)), flat);
            y = floor + 0.014 + 0.012 * hash(key, 12, 312);
        }
        if (u.lengthSqr() < 1e-4) {
            return null;
        }
        u = u.normalize();
        v = v.subtract(u.scale(v.dot(u)));
        if (v.lengthSqr() < 1e-4) {
            return null;
        }
        return new Leaf(new Vec3(c.x + x, y, c.z + z), u.scale(size), v.normalize().scale(size));
    }

    /** Whether a leaf coming down there (along and across from the ceiling's middle) falls through the hole whole. */
    private static boolean whole(double[] p) {
        if (HOLE.isEmpty() || !within(p)) {
            return false;
        }
        for (int i = 0; i < CORNERS; i++) {
            double[] a = OUT[i], b = OUT[(i + 1) % CORNERS];
            double du = b[0] - a[0], dv = b[1] - a[1], k = Mth.clamp(((p[0] - a[0]) * du + (p[1] - a[1]) * dv) / (du * du + dv * dv), 0, 1);
            if (Math.hypot(p[0] - a[0] - du * k, p[1] - a[1] - dv * k) < WHOLE) {
                return false;
            }
        }
        return true;
    }

    /**
     * Those in the void, as the eye sees them through the hole: each laid on the ceiling where the eye's lines to it go
     * through, cut to the hole, with what of its picture is there. How many were seen at all.
     */
    private static int leavesBeyond(VertexConsumer out, PoseStack.Pose pose, List<Leaf> leaves) {
        Vec3 eye = LastStandDraw.eye;
        int seen = 0;
        for (Leaf l : leaves) {
            Vec3[] corners = {l.at.add(l.v).subtract(l.u), l.at.add(l.v).add(l.u), l.at.subtract(l.v).add(l.u), l.at.subtract(l.v).subtract(l.u)};
            Vec3 normal = l.u.cross(l.v), to = l.at.subtract(eye);
            // (Edge on to the eye: nothing of it to see.)
            if (Math.abs(to.normalize().dot(normal.normalize())) < 0.04) {
                continue;
            }
            List<double[]> laid = new ArrayList<>(4);
            boolean over = true;
            for (Vec3 corner : corners) {
                over &= corner.y > eye.y + 0.2;
                laid.add(over ? onto(eye, corner) : new double[2]);
            }
            if (!over) {
                continue;
            }
            double[] box = box(laid);
            if (box[2] < HOLE_BOX[0] || box[0] > HOLE_BOX[2] || box[3] < HOLE_BOX[1] || box[1] > HOLE_BOX[3]) {
                continue;
            }
            double uu = l.u.lengthSqr(), vv = l.v.lengthSqr(), reach = to.dot(normal);
            boolean any = false;
            for (Wedge w : HOLE) {
                if (apart(box, w)) {
                    continue;
                }
                List<double[]> piece = cut(laid, w);
                if (piece.size() < 3) {
                    continue;
                }
                // Each corner of what is left: where on the ceiling, and where of the leaf's picture the eye's line meets it.
                Vec3[] where = new Vec3[piece.size()];
                float[][] picture = new float[piece.size()][];
                boolean lost = false;
                for (int k = 0; k < where.length && !lost; k++) {
                    where[k] = at(piece.get(k), 0.012);
                    Vec3 line = where[k].subtract(eye);
                    double along = line.dot(normal);
                    lost = Math.abs(along) < 1e-9;
                    if (!lost) {
                        Vec3 on = eye.add(line.scale(reach / along)).subtract(l.at);
                        picture[k] = new float[]{(float) Mth.clamp((on.dot(l.u) / uu + 1) / 2, 0.002, 0.998),
                                (float) Mth.clamp((1 - on.dot(l.v) / vv) / 2, 0.002, 0.998)};
                    }
                }
                if (lost) {
                    continue;
                }
                for (int k = 1; k + 1 < where.length; k++) {
                    LastStandDraw.textured(out, pose, where[0], picture[0][0], picture[0][1], where[k], picture[k][0], picture[k][1],
                            where[k + 1], picture[k + 1][0], picture[k + 1][1], BLACK);
                }
                any = true;
            }
            if (any) {
                seen++;
            }
        }
        return seen;
    }

    /** A soft oval of light on the ceiling: that colour at its middle, the other at its edge. */
    private static void disc(VertexConsumer out, PoseStack.Pose pose, double u, double v, double along, double across, int in, int edge) {
        Vec3 c = at(u, v, 0.05);
        int parts = 20;
        for (int i = 0; i < parts; i++) {
            double a0 = Math.PI * 2 * i / parts, a1 = Math.PI * 2 * (i + 1) / parts;
            LastStandDraw.triangle(out, pose, c, in, at(u + Math.cos(a0) * along, v + Math.sin(a0) * across, 0.05), edge,
                    at(u + Math.cos(a1) * along, v + Math.sin(a1) * across, 0.05), edge);
        }
    }

    /** Its pieces: dark glass, flashing as each turns to the light; in place until each comes loose. */
    private static void pieces(VertexConsumer out, PoseStack.Pose pose, float partial) {
        Vec3 along = LastStandClient.axis(), across = new Vec3(-along.z, 0, along.x), light = new Vec3(0.6, 0.45, 0.66).normalize();
        for (Shard s : SHARDS) {
            boolean loose = s.waits <= 0;
            Vec3 at = loose ? s.was.lerp(s.at, partial) : s.at;
            float turn = loose ? Mth.lerp(partial, s.turnWas, s.turn) : 0;
            Vec3[] corner = new Vec3[3];
            for (int k = 0; k < 3; k++) {
                Vec3 flat = along.scale(s.shape[k][0]).add(across.scale(s.shape[k][1]));
                corner[k] = at.add(turn == 0 ? flat : turned(flat, s.about, turn));
            }
            Vec3 normal = corner[1].subtract(corner[0]).cross(corner[2].subtract(corner[0]));
            double glint = normal.lengthSqr() < 1e-9 ? 0 : Math.pow(Math.abs(normal.normalize().dot(light)), 7);
            int colour = !loose ? argb(1, 0x070509)
                    : argb(s.pale ? 0.86F : 0.94F, mix(s.pale ? 0xC89AA8 : 0x1C0810, 0xFFECF0, (float) Math.min(1, glint * 1.6)));
            LastStandDraw.triangle(out, pose, corner[0], colour, corner[1], colour, corner[2], colour);
            if (loose) {
                LastStandDraw.ribbon(out, pose, corner[0], s.small ? 0.012 : 0.022, argb(0.85F, 0xFF9CB0), corner[1], s.small ? 0.012 : 0.022,
                        argb(0.85F, 0xFFD4DC));
            }
        }
    }

    /** {@code v} turned by {@code angle} about the unit {@code k}. */
    private static Vec3 turned(Vec3 v, Vec3 k, double angle) {
        double cos = Math.cos(angle), sin = Math.sin(angle);
        return v.scale(cos).add(k.cross(v).scale(sin)).add(k.scale(k.dot(v) * (1 - cos)));
    }
}
