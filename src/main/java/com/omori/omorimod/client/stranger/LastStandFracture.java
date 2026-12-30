package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.client.LastStandClient;
import com.omori.omorimod.stranger.StrangerLastStand;
import net.minecraft.client.Minecraft;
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
 * streak across each, small shards of glass about it and thin white cracks out from it).
 *
 * <p>Here: cracks of light spread over the ceiling from where each tendril went into it, a burst at a time
 * ({@link StrangerLastStand#CRACKING}), until they have drawn all of what is to fall, in pieces; then it breaks
 * ({@link StrangerLastStand#SHATTER}): its pieces come down, tumbling, from its middle out, and what is left is the hole,
 * as the picture has it. Flat, on the ceiling: long the way {@link LastStandClient#axis} says.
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

    private LastStandFracture() {
    }

    static void clear() {
        LINES.clear();
        SHARDS.clear();
        builtFor = -1;
        broken = false;
        tinkled = -99;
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
        if (builtFor < 0 || t < StrangerLastStand.STIR) {
            return new float[]{0, 0};
        }
        float open = t < StrangerLastStand.SHATTER ? 0 : ease((t - StrangerLastStand.SHATTER) / 6F);
        if (open > 0) {
            beyond(buffers.getBuffer(LastStandDraw.sheer()), pose, t);
            buffers.endBatch(LastStandDraw.sheer());
            rim(buffers.getBuffer(LastStandDraw.sheer()), pose, t);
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

    /** What is beyond it: red, in flat pieces, darker and lighter; its rim's the brightest. */
    private static void beyond(VertexConsumer out, PoseStack.Pose pose, float t) {
        long seed = LastStandClient.attackAt() * 17 + 5;
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS;
            Vec3 o0 = at(OUT[i], 0.02), o1 = at(OUT[j], 0.02), m0 = at(MID[i], 0.02), m1 = at(MID[j], 0.02), i0 = at(IN[i], 0.02), i1 = at(IN[j], 0.02);
            Vec3 c = at(middle, 0.02);
            // (Each piece its own red, slowly breathing.)
            int rim = shade(seed, i, 0, t, 0xF23A5E, 0xFF86A0), rim2 = shade(seed, i, 1, t, 0xE8284E, 0xFF6C8A);
            int deep = shade(seed, i, 2, t, 0x8A0A1C, 0xC0162E), deep2 = shade(seed, i, 3, t, 0x9C0E22, 0xCE1E36);
            int core = shade(seed, i, 4, t, 0xB81428, 0xE22C44);
            boolean way = hash(LastStandClient.attackAt() * 31 + 7, i, 136) < 0.5F;
            if (way) {
                LastStandDraw.triangle(out, pose, m0, rim, m1, rim, o1, rim);
                LastStandDraw.triangle(out, pose, m0, rim2, o1, rim2, o0, rim2);
                LastStandDraw.triangle(out, pose, i0, deep, i1, deep, m0, deep);
                LastStandDraw.triangle(out, pose, i1, deep2, m1, deep2, m0, deep2);
            } else {
                LastStandDraw.triangle(out, pose, m1, rim, o1, rim, o0, rim);
                LastStandDraw.triangle(out, pose, m0, rim2, m1, rim2, o0, rim2);
                LastStandDraw.triangle(out, pose, i0, deep, i1, deep, m1, deep);
                LastStandDraw.triangle(out, pose, i0, deep2, m1, deep2, m0, deep2);
            }
            LastStandDraw.triangle(out, pose, c, core, i0, core, i1, core);
        }
    }

    private static int shade(long seed, int i, int which, float t, int dark, int light) {
        float k = hash(seed, i, 190 + which);
        k = Mth.clamp(k + 0.12F * Mth.sin(t * 0.045F + (i * 5 + which) * 1.3F), 0, 1);
        return argb(1, mix(dark, light, k));
    }

    /** Its rim: a hot line along it, the edges of its pieces within, and the teeth of the ceiling left in it. */
    private static void rim(VertexConsumer out, PoseStack.Pose pose, float t) {
        long seed = LastStandClient.attackAt() * 19 + 11;
        Vec3 down = new Vec3(0, -1, 0);
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS;
            Vec3 o0 = at(OUT[i], 0.035), o1 = at(OUT[j], 0.035), m0 = at(MID[i], 0.03), m1 = at(MID[j], 0.03), i0 = at(IN[i], 0.03), i1 = at(IN[j], 0.03);
            LastStandDraw.line(out, pose, m0, m1, down, 0.03, argb(0.55F, 0xFFA2B6));
            LastStandDraw.line(out, pose, i0, i1, down, 0.022, argb(0.4F, 0xFF5E78));
            LastStandDraw.line(out, pose, m0, i0, down, 0.02, argb(0.32F, 0xFF5E78));
            // (A tooth of it still in place, here and there: dark against the red.)
            if (hash(seed, i, 200) < 0.4F) {
                double f = 0.8 + 0.12 * hash(seed, i, 201), along = 0.25 + 0.5 * hash(seed, i, 202);
                Vec3 tip = at(Mth.lerp(along, OUT[i][0], OUT[j][0]) * f, Mth.lerp(along, OUT[i][1], OUT[j][1]) * f, 0.04);
                Vec3 a = at(OUT[i], 0.04), b = at(OUT[j], 0.04);
                LastStandDraw.triangle(out, pose, a, argb(1, 0x08060A), b, argb(1, 0x08060A), tip, argb(1, 0x1C0A12));
                LastStandDraw.line(out, pose, a, tip, down, 0.02, argb(0.7F, 0xFF9AB0));
            }
        }
    }

    /**
     * Its lights (added over it): what glows round its rim, its white middle and its two lesser lights, a streak across
     * each (across the screen, whoever looks), and the white of its breaking.
     */
    private static void lights(VertexConsumer out, PoseStack.Pose pose, float t) {
        float since = t - StrangerLastStand.SHATTER, open = ease(since / 6F);
        float beat = 0.9F + 0.1F * Mth.sin(t * 0.21F);
        for (int i = 0; i < CORNERS; i++) {
            int j = (i + 1) % CORNERS;
            Vec3 o0 = at(OUT[i], 0.045), o1 = at(OUT[j], 0.045);
            Vec3 f0 = at(OUT[i][0] * 1.22, OUT[i][1] * 1.3, 0.045), f1 = at(OUT[j][0] * 1.22, OUT[j][1] * 1.3, 0.045);
            int near = argb(0.42F * open * beat, 0xFF2440), none = 0x00FF2440;
            LastStandDraw.quad(out, pose, o0, near, o1, near, f1, none, f0, none);
            LastStandDraw.line(out, pose, o0, o1, new Vec3(0, -1, 0), 0.05, argb(0.6F * open, 0xFF9CB4));
        }
        Vec3 left = new Vec3(Minecraft.getInstance().gameRenderer.getMainCamera().getLeftVector());
        // (Its middle, and one toward each end.)
        double[][] where = {{middle[0], middle[1], 1}, {-LONG * 0.6, 0.12, 0.42}, {LONG * 0.58, -0.1, 0.5}};
        for (double[] w : where) {
            float size = (float) w[2] * open * beat;
            Vec3 c = at(w[0], w[1], 0.05);
            disc(out, pose, w[0], w[1], 1.75 * size, 1.2 * size, argb(0.7F, 0xFF8A3C), 0x00FF2020);
            disc(out, pose, w[0], w[1], 0.95 * size, 0.62 * size, argb(1, 0xFFF2C8), 0x00FFC060);
            disc(out, pose, w[0], w[1], 0.5 * size, 0.33 * size, argb(1, 0xFFFFFF), argb(0.4F, 0xFFFFE0));
            for (int side = -1; side <= 1; side += 2) {
                LastStandDraw.ribbon(out, pose, c, 0.075 * size, argb(0.9F, 0xFFF0E0), c.add(left.scale(side * 3.1 * size)), 0.006, 0x00FF6060);
                LastStandDraw.ribbon(out, pose, c, 0.2 * size, argb(0.3F, 0xFF5050), c.add(left.scale(side * 1.9 * size)), 0.02, 0x00FF2020);
            }
        }
        // (As it breaks: white over all of it, gone in a moment.)
        float burst = since < 8 ? (1 - since / 8F) * (1 - since / 8F) : 0;
        if (burst > 0) {
            disc(out, pose, 0, 0, LONG * 1.5, WIDE * 2.6, argb(burst, 0xFFE6EA), 0x00FF3050);
        }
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
