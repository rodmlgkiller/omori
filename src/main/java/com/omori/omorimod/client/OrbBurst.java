package com.omori.omorimod.client;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/**
 * THE ABYSS's red sphere burst into pieces, and its pieces drawn into its OMORI (the user's: "el orbe mejor haz que
 * explote en particulas y estas sean absorvidas por omori"; client/RedOrbRenderer draws it by what is said here):
 * <ol>
 * <li>it gathers itself ({@link #CHARGE_MS}): swelling, then drawn in small, shaking more and more, turning faster,
 * brighter ({@link #chargeSize}, {@link #chargeShake}, {@link #chargeSpin});</li>
 * <li>it bursts: its skin breaks into its {@link #SHARD}s (each a block of the ball's own faces: the moment it bursts
 * they are the ball still, then they fly apart, tumbling), its inside is thrown out as {@link #MOTE}s (bits of its glow),
 * its roots break into their {@link #ROOT} bits; all of them thrown fast and slowing at once, to hang about where it
 * was (no further than the rock lets them: {@link Rock}), drifting slowly round;</li>
 * <li>they are drawn into OMORI's chest, the nearest first, each slowly then faster and faster, winding round the way
 * from the sphere to OMORI (all of them the same way round: a whirl down to a point), smaller as they come.</li>
 * </ol>
 * Where a piece is, is a matter of the moment alone ({@link #at}): the same every time, and as smooth as the frames
 * that are drawn of it. Nothing of Minecraft's is in here (tools/OrbBurstPreview draws these same numbers, to work on
 * them). Blocks, from the sphere's middle; milliseconds, at its scene's pace.
 */
public final class OrbBurst {

    /**
     * Its moments (ms): how long it gathers itself before it bursts; then, from its bursting: when the first of its
     * pieces begins to be drawn in, when the last one begins, and how long one takes at least and at most.
     */
    public static final int CHARGE_MS = 430, HANG_MS = 220, LAST_MS = 1000, TAKES_MIN = 380, TAKES_MAX = 560;
    /** From its beginning to the last of its pieces gone into OMORI. */
    public static final int TOTAL_MS = CHARGE_MS + LAST_MS + TAKES_MAX;
    /** How small it has drawn itself as it bursts (of its size), and how much further round it has turned by then. */
    public static final float SQUEEZE = 0.88F, SPIN_UP = 1.5F;
    public static final int SHARD = 0, MOTE = 1, ROOT = 2;
    /** The ball's faces: so many round it, so many from its top to its bottom. */
    public static final int AROUND = 48, DOWN = 24;
    /** A point of the ball for each corner of its faces (its size 1; before it is turned). */
    public static final float[][][] UNIT = new float[DOWN + 1][AROUND + 1][3];
    private static final int MOTES = 230, ROOT_BITS = 8;

    /** A root: from its skin (a point of the unit ball), bending by a point, to its end in the rock (both from its middle, blocks); how thick. */
    public record Root(Vector3f from, Vector3f via, Vector3f to, float thick) {

        /** Its middle line, {@code t} of the way along it (the ball's size as said). */
        public Vector3f at(float t, float radius, Vector3f out) {
            Vector3f a = new Vector3f(from).mul(radius * 0.92F).lerp(via, t), b = new Vector3f(via).lerp(to, t);
            return out.set(a).lerp(b, t);
        }
    }

    public static final List<Root> ROOTS = new ArrayList<>();

    static {
        for (int j = 0; j <= DOWN; j++) {
            double polar = Math.PI * j / DOWN;
            for (int i = 0; i <= AROUND; i++) {
                double around = 2 * Math.PI * i / AROUND;
                UNIT[j][i] = new float[]{(float) (Math.cos(around) * Math.sin(polar)), (float) Math.cos(polar), (float) (Math.sin(around) * Math.sin(polar))};
            }
        }
        Random random = new Random(298);
        // Its roots: out and up or down into the rock round it (never straight west, where one comes up to it from).
        for (int k = 0; k < 11; k++) {
            double around = k * 2 * Math.PI / 11 + (random.nextDouble() - 0.5) * 0.4, rise = (random.nextDouble() - 0.35) * 1.5;
            Vector3f way = new Vector3f((float) Math.cos(around), (float) rise, (float) Math.sin(around)).normalize();
            float far = 2.6F + random.nextFloat() * 1.8F;
            Vector3f to = new Vector3f(way).mul(far).add(0, way.y > 0 ? 0.9F : -0.9F, 0);
            Vector3f via = new Vector3f(way).mul(far * 0.5F).add((random.nextFloat() - 0.5F) * 0.9F, (random.nextFloat() - 0.5F) * 0.9F - 0.25F,
                    (random.nextFloat() - 0.5F) * 0.9F);
            ROOTS.add(new Root(way, via, to, 0.11F + random.nextFloat() * 0.07F));
        }
    }

    /** How far something thrown from there that way gets before it meets rock (blocks; no further than {@code far}). */
    public interface Rock {
        float free(Vector3f from, Vector3f way, float far);
    }

    /** One of its pieces. */
    public static final class Piece {
        public final int kind;
        /** Where it is as the sphere bursts; which way it is thrown, and how far; how soon it slows (ms). */
        public final Vector3f from = new Vector3f(), way = new Vector3f();
        public float far, slows;
        /** Hanging: how fast it goes round the sphere's upright (radians a second), how much it rises and sinks, and from when in that. */
        public float swirl, bob, phase;
        /** Drawn in: from when (ms after the burst), for how long, and how far round the way to OMORI it winds meanwhile (radians). */
        public float start, takes, twist;
        /** How big it is (a mote, a root's bit: half its side, blocks), how hot (0 to 1: red to white). */
        public float size, heat;
        /** A shard: what it turns about as it tumbles, how fast (radians a second); which of the ball's faces it is (from, to: not included). */
        public final Vector3f axis = new Vector3f(0, 1, 0);
        public float tumble;
        public int i0, i1, j0, j1;

        Piece(int kind) {
            this.kind = kind;
        }
    }

    public final List<Piece> pieces = new ArrayList<>();
    /** How big the ball is; how far round it has turned as it bursts; OMORI's chest; the way to it. */
    public final float radius, spin;
    public final Vector3f into = new Vector3f(), axis = new Vector3f();
    private final float[] gone;

    /**
     * @param radius the ball's size
     * @param spin how far round its upright it has turned as it bursts (radians)
     * @param into OMORI's chest, from its middle
     * @param rock what stops its pieces (null: nothing)
     */
    public OrbBurst(float radius, float spin, Vector3f into, Rock rock) {
        this.radius = radius;
        this.spin = spin;
        this.into.set(into);
        if (into.lengthSquared() < 1e-4F) {
            axis.set(1, 0, 0);
        } else {
            axis.set(into).normalize();
        }
        Random random = new Random(2981);
        float small = radius * SQUEEZE, cos = (float) Math.cos(spin), sin = (float) Math.sin(spin);
        // Its skin: rows of two faces, each row cut into blocks of its own widths (wider by its poles, where a face is a sliver).
        for (int j = 0; j < DOWN; j += 2) {
            int fromPole = Math.min(j, DOWN - 2 - j) / 2;
            for (int i = 0; i < AROUND; ) {
                int wide = fromPole == 0 ? 6 + 2 * random.nextInt(2) : fromPole == 1 ? 3 + random.nextInt(3) : 2 + random.nextInt(3);
                int to = Math.min(AROUND, i + wide);
                if (AROUND - to == 1) {
                    to = AROUND;
                }
                Piece p = new Piece(SHARD);
                p.i0 = i;
                p.i1 = to;
                p.j0 = j;
                p.j1 = j + 2;
                Vector3f middle = new Vector3f();
                for (int b = p.j0; b <= p.j1; b++) {
                    for (int a = p.i0; a <= p.i1; a++) {
                        middle.add(UNIT[b][a][0], UNIT[b][a][1], UNIT[b][a][2]);
                    }
                }
                middle.normalize();
                turned(middle, cos, sin);
                p.from.set(middle).mul(small);
                p.way.set(middle).add(aside(random, 0.42F)).normalize();
                p.far = 0.8F + 2.1F * (float) Math.pow(random.nextFloat(), 0.85);
                p.slows = 120 + random.nextFloat() * 90;
                p.tumble = (2.5F + 6.5F * random.nextFloat()) * (random.nextBoolean() ? 1 : -1);
                p.axis.set(aside(random, 1)).normalize();
                p.size = 1;
                p.heat = random.nextFloat();
                pieces.add(p);
                i = to;
            }
        }
        // Its inside: bits of its glow, more of them near its skin, thrown further and faster than its skin is.
        for (int k = 0; k < MOTES; k++) {
            Piece p = new Piece(MOTE);
            Vector3f out = onBall(random);
            p.from.set(out).mul(small * (0.5F + 0.5F * (float) Math.sqrt(random.nextFloat())));
            p.way.set(out).add(aside(random, 0.55F)).normalize();
            p.far = 1.0F + 2.8F * random.nextFloat();
            p.slows = 85 + random.nextFloat() * 115;
            float big = random.nextFloat();
            p.size = 0.032F + 0.085F * big * big;
            p.heat = random.nextFloat();
            pieces.add(p);
        }
        // Its roots: their bits, from the ball out along each (the thinner the further), hardly thrown at all.
        for (Root root : ROOTS) {
            for (int k = 0; k < ROOT_BITS; k++) {
                float t = 0.05F + 0.1F * k + 0.04F * random.nextFloat();
                Piece p = new Piece(ROOT);
                root.at(t, radius, p.from);
                p.way.set(onBall(random));
                p.far = 0.2F + 0.65F * random.nextFloat();
                p.slows = 200 + random.nextFloat() * 160;
                p.size = root.thick() * (1 - 0.8F * t) * (1.05F + 0.5F * random.nextFloat());
                p.tumble = (2 + 5 * random.nextFloat()) * (random.nextBoolean() ? 1 : -1);
                pieces.add(p);
            }
        }
        for (Piece p : pieces) {
            if (rock != null && p.kind != ROOT) {
                p.far = Math.max(0.15F, Math.min(p.far, rock.free(p.from, p.way, p.far + 0.25F) - 0.25F));
            }
            p.swirl = 0.16F + 0.3F * random.nextFloat();
            p.bob = 0.04F + 0.08F * random.nextFloat();
            p.phase = random.nextFloat() * 6.28F;
            p.twist = 1.1F + 1.5F * random.nextFloat();
        }
        // Drawn in: the nearest to OMORI first, the furthest last and longest; the last of them all gone at TOTAL_MS exactly.
        List<Piece> byFar = new ArrayList<>(pieces);
        Vector3f hangs = new Vector3f();
        byFar.sort(Comparator.comparingDouble(p -> hangs(p, hangs).distanceSquared(this.into)));
        float furthest = Math.max(0.5F, hangs(byFar.get(byFar.size() - 1), hangs).distance(this.into));
        float last = 0;
        for (int k = 0; k < byFar.size(); k++) {
            Piece p = byFar.get(k);
            float rank = (float) k / (byFar.size() - 1), far = hangs(p, hangs).distance(this.into) / furthest;
            p.start = HANG_MS + (LAST_MS - HANG_MS) * Math.min(1, 0.72F * (float) Math.pow(rank, 0.8) + 0.28F * random.nextFloat());
            p.takes = TAKES_MIN + (TAKES_MAX - TAKES_MIN) * (0.6F * far + 0.4F * random.nextFloat());
            last = Math.max(last, p.start + p.takes);
        }
        float stretch = (LAST_MS + TAKES_MAX) / last;
        gone = new float[pieces.size()];
        for (int k = 0; k < pieces.size(); k++) {
            Piece p = pieces.get(k);
            p.start *= stretch;
            p.takes *= stretch;
            gone[k] = p.start + p.takes;
        }
        java.util.Arrays.sort(gone);
    }

    /** Where a piece hangs once thrown (before it drifts). */
    private static Vector3f hangs(Piece p, Vector3f out) {
        return out.set(p.way).mul(p.far).add(p.from);
    }

    /** A point of the ball turned as the ball is as it bursts. */
    public Vector3f turned(Vector3f unit) {
        return turned(unit, (float) Math.cos(spin), (float) Math.sin(spin));
    }

    private static Vector3f turned(Vector3f v, float cos, float sin) {
        return v.set(v.x * cos - v.z * sin, v.y, v.x * sin + v.z * cos);
    }

    private static Vector3f onBall(Random random) {
        double around = random.nextDouble() * 2 * Math.PI, y = random.nextDouble() * 2 - 1, r = Math.sqrt(1 - y * y);
        return new Vector3f((float) (Math.cos(around) * r), (float) y, (float) (Math.sin(around) * r));
    }

    private static Vector3f aside(Random random, float much) {
        return new Vector3f(random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1, random.nextFloat() * 2 - 1).mul(much);
    }

    /** How far drawn into OMORI a piece is {@code ms} after the burst (0: not yet; 1: gone into it): slowly, then faster and faster. */
    public static float drawn(Piece p, float ms) {
        float u = Math.max(0, Math.min(1, (ms - p.start) / p.takes));
        return u * u * (0.35F + 0.65F * u);
    }

    public static boolean gone(Piece p, float ms) {
        return ms >= p.start + p.takes;
    }

    /** Where a piece is {@code ms} after the burst (into {@code out}). */
    public Vector3f at(Piece p, float ms, Vector3f out) {
        ms = Math.max(0, ms);
        // Thrown: fast, and slowing at once; then hanging there: slowly round the sphere's upright, rising and sinking.
        float thrown = 1 - (float) Math.exp(-ms / p.slows), s = ms / 1000F;
        out.set(p.way).mul(p.far * thrown).add(p.from);
        out.rotateY(p.swirl * s * thrown);
        out.y += p.bob * thrown * (float) Math.sin(p.phase + s * 3.1F);
        float e = drawn(p, ms);
        if (e > 0) {
            // Drawn in: what is left of its way to OMORI, wound round the way from the sphere to it.
            out.sub(into).mul(1 - e).rotateAxis(p.twist * e, axis.x, axis.y, axis.z).add(into);
        }
        return out;
    }

    /** How much of it has gone into OMORI {@code ms} after the burst (0 to 1). */
    public float arrived(float ms) {
        int low = 0, high = gone.length;
        while (low < high) {
            int middle = (low + high) / 2;
            if (gone[middle] <= ms) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return (float) low / gone.length;
    }

    // ---------------------------------------------------------------- gathering itself (c: 0 to 1 of CHARGE_MS)

    /** Its size as it gathers itself: swelling first, then drawn in small ({@link #SQUEEZE}) for its bursting. */
    public static float chargeSize(float c) {
        float swell = (float) Math.sin(Math.PI * Math.max(0, Math.min(1, c / 0.8F))), in = Math.max(0, Math.min(1, (c - 0.68F) / 0.32F));
        return 1 + 0.085F * swell * swell - (1 - SQUEEZE) * in * in * (3 - 2 * in);
    }

    /** How much further round it has turned: faster and faster. */
    public static float chargeSpin(float c) {
        return SPIN_UP * c * c * c;
    }

    /** How far off its place it is shaken at that moment (ms from its beginning): more and more. */
    public static Vector3f chargeShake(float ms, Vector3f out) {
        float c = Math.max(0, Math.min(1, ms / CHARGE_MS)), much = 0.075F * c * c;
        return out.set((float) Math.sin(ms * 0.171F + 1.3F), (float) Math.sin(ms * 0.203F + 4.1F), (float) Math.sin(ms * 0.149F + 2.2F)).mul(much);
    }
}
