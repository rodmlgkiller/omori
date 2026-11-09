package com.omori.omorimod.abyss;

import java.util.ArrayList;
import java.util.List;

/**
 * THE ABYSS's floors as they are laid out (after OMORI's ABYSS maps, one block a tile: each floor a cave, its floor walled
 * and roofed round, its waterfalls, ladders, rays of light, WATERMELONS, whirlpools, those met there), all in one x/z frame, each floor at its own
 * height, a floor's ladder right over where it comes down on the one under it. The server builds it from this
 * (AbyssBuilder) and puts its creatures there (AbyssSpawns); the client draws its waterfalls and KEYS from it.
 * <pre>
 * ENTRANCE TO ABYSS  the long hollow corridor the KEYS float along; a ladder down at its end.
 * ABYSS HUB          islands joined by paths, its waterfalls; an island of its own (its ladder comes up from LOWER 1).
 * ABYSS LOWER 1      a big cave round a hole, SHARK FINS; ladders up (to the HUB's island) and down.
 * ABYSS LOWER 2      darker; LILIS; a ray of light; three ladders down: to two rooms of LOWER 3 and its corridor.
 * ABYSS LOWER 3      rooms of their own (MERCI; ANGI) and the corridor down.
 * ABYSS LOWER 4      rooms joined only by whirlpools; LITTLE ONES, bones, AUBREY?; the checkpoint and its long ladder.
 * ABYSS FINAL        ABBI'S LAIR: a hall of static, her picnic by the ladder, her at its end.
 * </pre>
 */
public final class AbyssLayout {

    /** The floors, top down: the y of each one's top blocks (stood on at y + 1). */
    public enum Floor {
        // (Its floors lit all alike, each its own colour, darker the deeper, as OMORI's maps; their dark, the fog's: AbyssClient.)
        ENTRANCE(208, 0x3359FF, 15),
        HUB(192, 0x456EFF, 15),
        LOWER_1(176, 0x2444FF, 15),
        LOWER_2(160, 0x1D2FE5, 15),
        LOWER_3(144, 0x000EB9, 15),
        LOWER_4(128, 0x141553, 15),
        FINAL(100, 0x141414, 0);

        public final int y;
        /** Its floor's tint (the floor's picture is light: client/AbyssClient), and how much light its floor gives. */
        public final int tint, light;

        Floor(int y, int tint, int light) {
            this.y = y;
            this.tint = tint;
            this.light = light;
        }

        /** The floor someone at height y is on (or over, coming down to it): the nearest top at or under them. */
        public static Floor at(double y) {
            for (Floor f : values()) {
                if (y >= f.y - 6) {
                    return f;
                }
            }
            return FINAL;
        }

        /** The floor with its top at exactly that y, or null. */
        public static Floor top(int y) {
            for (Floor f : values()) {
                if (f.y == y) {
                    return f;
                }
            }
            return null;
        }
    }

    /** How thick a floor's island is (its top included). */
    public static final int THICK = 3;

    // ---------------------------------------------------------------- shapes

    /** Part of a floor: a blob of it (round, its edge wavering), a path along points, or a hole cut out of it. */
    public record Shape(Floor floor, boolean cut, double[] points, double size, int seed) {
        /** Whether (x, z), a block's middle, is in it. */
        boolean has(double x, double z) {
            if (points.length == 2) {
                double dx = x - points[0], dz = z - points[1];
                double d = Math.sqrt(dx * dx + dz * dz);
                double angle = Math.atan2(dz, dx);
                double wobble = 1 + 0.13 * Math.sin(angle * 3 + seed) + 0.07 * Math.sin(angle * 7 + seed * 1.7);
                return d <= size * wobble;
            }
            for (int i = 0; i + 3 < points.length; i += 2) {
                double ax = points[i], az = points[i + 1], bx = points[i + 2], bz = points[i + 3];
                double vx = bx - ax, vz = bz - az, len2 = vx * vx + vz * vz;
                double t = len2 == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * vx + (z - az) * vz) / len2));
                double px = ax + vx * t - x, pz = az + vz * t - z;
                double wobble = 1 + 0.12 * Math.sin((ax + vx * t) * 0.7 + (az + vz * t) * 0.5 + seed);
                if (px * px + pz * pz <= Math.pow(size / 2 * wobble, 2)) {
                    return true;
                }
            }
            return false;
        }
    }

    public static final List<Shape> SHAPES = new ArrayList<>();

    private static int seeds;

    private static void blob(Floor f, double x, double z, double r) {
        SHAPES.add(new Shape(f, false, new double[]{x, z}, r, ++seeds));
    }

    private static void cut(Floor f, double x, double z, double r) {
        SHAPES.add(new Shape(f, true, new double[]{x, z}, r, ++seeds));
    }

    private static void path(Floor f, double width, double... xz) {
        SHAPES.add(new Shape(f, false, xz, width, ++seeds));
    }

    /** How far the floors reach (blocks): x from, x to, z from, z to. */
    public static final int MIN_X = -40, MAX_X = 150, MIN_Z = -52, MAX_Z = 120;
    private static final int SPAN_Z = MAX_Z - MIN_Z + 1;

    /** Each floor's blocks of floor, worked out once (x, then z). */
    private static final java.util.Map<Floor, boolean[]> GRIDS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Whether the block (x, z) of that floor is floor (walked on). ABBI'S LAIR: its hall. */
    public static boolean floorAt(Floor f, int x, int z) {
        if (f == Floor.FINAL) {
            return x >= LAIR_X0 && x <= LAIR_X1 && z >= LAIR_Z0 && z <= LAIR_Z1;
        }
        if (x < MIN_X || x > MAX_X || z < MIN_Z || z > MAX_Z) {
            return false;
        }
        return GRIDS.computeIfAbsent(f, AbyssLayout::grid)[(x - MIN_X) * SPAN_Z + (z - MIN_Z)];
    }

    private static boolean[] grid(Floor f) {
        boolean[] grid = new boolean[(MAX_X - MIN_X + 1) * SPAN_Z];
        List<Shape> mine = SHAPES.stream().filter(s -> s.floor() == f).toList();
        for (int x = MIN_X; x <= MAX_X; x++) {
            for (int z = MIN_Z; z <= MAX_Z; z++) {
                boolean in = false;
                for (Shape s : mine) {
                    if (s.has(x + 0.5, z + 0.5)) {
                        if (s.cut()) {
                            in = false;
                            break;
                        }
                        in = true;
                    }
                }
                grid[(x - MIN_X) * SPAN_Z + (z - MIN_Z)] = in;
            }
        }
        // (LOWER 4's whirlpools all on its floor, all three blocks by three of each.)
        if (f == Floor.LOWER_4) {
            for (Whirlpool w : WHIRLPOOLS) {
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        grid[(w.x() + dx - MIN_X) * SPAN_Z + (w.z() + dz - MIN_Z)] = true;
                    }
                }
            }
        }
        // (LOWER 4's walls of rock: walls of its caves, not floor.)
        for (Wall w : WALLS) {
            if (w.floor() != f) {
                continue;
            }
            int n = Math.max(Math.abs(w.x1() - w.x0()), Math.abs(w.z1() - w.z0()));
            for (int i = 0; i <= n; i++) {
                int x = w.x0() + (n == 0 ? 0 : (w.x1() - w.x0()) * i / n), z = w.z0() + (n == 0 ? 0 : (w.z1() - w.z0()) * i / n);
                if (x >= MIN_X && x <= MAX_X && z >= MIN_Z && z <= MAX_Z) {
                    grid[(x - MIN_X) * SPAN_Z + (z - MIN_Z)] = false;
                }
            }
        }
        return grid;
    }

    // ---------------------------------------------------------------- its caves

    /** How tall its caves are over their floors (blocks of air): at least, at most (each spot its own, as a cave's roof goes). */
    public static final int LOW = 5, HIGH = 7;
    /** How tall the holes through a cave's roof go (a ladder's up, a ray of light's), over the roof's underside. */
    public static final int SHAFT = 3;

    /** How many blocks of air there are over a floor's (x, z) (its cave's roof just over that): ABBI'S LAIR's, its walls'. */
    public static int ceiling(Floor f, int x, int z) {
        if (f == Floor.FINAL) {
            return LAIR_TALL;
        }
        int k = f.ordinal();
        double n = Math.sin(x * 0.31 + k * 1.7) * Math.sin(z * 0.27 - x * 0.11 + k) + 0.5 * Math.sin((x + z) * 0.19 + k * 2.3);
        int h = LOW + (int) Math.round((n + 1.5) / 3 * (HIGH - LOW));
        return Math.max(LOW, Math.min(HIGH, h));
    }

    /** Whether (x, z) of that floor is one of its caves' walls: not floor, but beside some (corners too). */
    public static boolean wallAt(Floor f, int x, int z) {
        if (floorAt(f, x, z)) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && floorAt(f, x + dx, z + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Where one stands by (x, z) of a floor (a ladder's foot, a ladder's hole), facing away from it: the first spot of floor
     * beside it (south, north, east, west, then the corners) that is nothing else; its x, z and yaw.
     */
    public static double[] beside(Floor f, int x, int z) {
        int[][] ways = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}, {1, 1}, {-1, 1}, {1, -1}, {-1, -1}};
        for (int[] w : ways) {
            int bx = x + w[0], bz = z + w[1];
            if (floorAt(f, bx, bz) && free(f, bx, bz)) {
                float yaw = (float) Math.toDegrees(Math.atan2(-w[0], w[1]));
                return new double[]{bx + 0.5, bz + 0.5, yaw};
            }
        }
        return new double[]{x + 0.5, z + 1.5, 0};
    }

    /** Whether nothing is on (x, z) of that floor (no ladder, WATERMELON, whirlpool, ray of light). */
    private static boolean free(Floor f, int x, int z) {
        for (Ladder l : LADDERS) {
            if ((l.upper() == f || l.lower() == f) && l.x() == x && l.z() == z) {
                return false;
            }
        }
        for (Melon m : MELONS) {
            if (m.floor() == f && m.x() == x && m.z() == z) {
                return false;
            }
        }
        for (Light l : LIGHTS) {
            if (l.floor() == f && Math.abs(l.x() - (x + 0.5)) < 1 && Math.abs(l.z() - (z + 0.5)) < 1) {
                return false;
            }
        }
        return f != Floor.LOWER_4 || whirlpoolAt(x, z) < 0;
    }

    /** A waterfall down a cave's wall: the middle of its foot (x, z, against the wall), which way it faces (into the cave), how tall. */
    public record Fall(Floor floor, double x, double z, int nx, int nz, int tall) {
    }

    private static volatile List<Fall> falls;

    /** Its waterfalls, each on the bit of cave wall nearest where it was put (worked out once). */
    public static List<Fall> falls() {
        List<Fall> out = falls;
        if (out == null) {
            out = new ArrayList<>();
            for (Waterfall w : WATERFALLS) {
                Fall best = null;
                double far = Double.MAX_VALUE;
                int cx = (int) Math.floor(w.x()), cz = (int) Math.floor(w.z());
                for (int x = cx - 14; x <= cx + 14; x++) {
                    for (int z = cz - 14; z <= cz + 14; z++) {
                        if (!floorAt(w.floor(), x, z) || !free(w.floor(), x, z)) {
                            continue;
                        }
                        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                            if (!wallAt(w.floor(), x + d[0], z + d[1])) {
                                continue;
                            }
                            double fx = x + 0.5 + d[0] * 0.47, fz = z + 0.5 + d[1] * 0.47;
                            double dd = (fx - w.x()) * (fx - w.x()) + (fz - w.z()) * (fz - w.z());
                            boolean taken = false;
                            for (Fall o : out) {
                                taken |= o.floor() == w.floor() && Math.abs(o.x() - fx) + Math.abs(o.z() - fz) < 3;
                            }
                            if (!taken && dd < far) {
                                far = dd;
                                best = new Fall(w.floor(), fx, fz, -d[0], -d[1], ceiling(w.floor(), x, z));
                            }
                        }
                    }
                }
                if (best != null) {
                    out.add(best);
                }
            }
            falls = out;
        }
        return out;
    }

    // ---------------------------------------------------------------- what is on them

    /** A ladder between two floors: its shaft at (x, z) through the upper one, its post on (x, z + 1). */
    public record Ladder(Floor upper, Floor lower, int x, int z) {
    }

    /** A WATERMELON with that one thing in it (its id), at (x, z) of a floor. */
    public record Melon(Floor floor, int x, int z, String item) {
    }

    /** A whirlpool (three blocks by three round (x, z), LOWER 4's) and the one it takes you to. */
    public record Whirlpool(int x, int z, int to) {
    }

    /** Those met there: who, where, facing (degrees, Minecraft's yaw). */
    public record Figure(Floor floor, double x, double z, String who, float yaw) {
    }

    /** A creature that lives there (its kind: something/glitch names), where. */
    public record Spawn(Floor floor, double x, double z, String kind) {
    }

    /** A waterfall falling past a floor out of the dark into the dark (x, z its middle, how wide). */
    public record Waterfall(Floor floor, double x, double z, float wide) {
    }

    /** A wall of rock standing on a floor along its edge (bones hang on some): from (x0, z0) to (x1, z1), so tall. */
    public record Wall(Floor floor, int x0, int z0, int x1, int z1, int tall) {
    }

    /**
     * A ray of light falling on (x, z) of a floor through a hole in its cave's roof, where the HITCHHIKER waits in OMORI:
     * whoever stands under it is asked whether to leave THE ABYSS (TheAbyss).
     */
    public record Light(Floor floor, double x, double z) {
    }

    public static final List<Ladder> LADDERS = new ArrayList<>();
    public static final List<Melon> MELONS = new ArrayList<>();
    public static final List<Whirlpool> WHIRLPOOLS = new ArrayList<>();
    public static final List<Figure> FIGURES = new ArrayList<>();
    public static final List<Spawn> SPAWNS = new ArrayList<>();
    public static final List<Waterfall> WATERFALLS = new ArrayList<>();
    public static final List<Wall> WALLS = new ArrayList<>();
    public static final List<Light> LIGHTS = new ArrayList<>();

    /** Where one comes in (from the DEEP WELL's holes): the ENTRANCE's west end, facing east along it. */
    public static final double ARRIVE_X = -27.5, ARRIVE_Z = -29.5;
    public static final float ARRIVE_YAW = -90;

    /** ABBI'S LAIR: its hall (x from, x to, z from, z to), its walls' height; ABBI's head's middle, how big it is. */
    public static final int LAIR_X0 = 54, LAIR_X1 = 144, LAIR_Z0 = 95, LAIR_Z1 = 107, LAIR_TALL = 9;
    public static final double ABBI_X = 137.5, ABBI_Z = 101.5;
    /** Coming this far east (x) into the lair, ABBI wakes. */
    public static final double ABBI_WAKES_AT = 118;
    /** Her picnic, by the ladder's foot. */
    public static final int PICNIC_X = 59, PICNIC_Z = 103;

    static {
        Floor E = Floor.ENTRANCE, H = Floor.HUB, L1 = Floor.LOWER_1, L2 = Floor.LOWER_2, L3 = Floor.LOWER_3, L4 = Floor.LOWER_4,
                F = Floor.FINAL;

        // ENTRANCE TO ABYSS: one long hollow corridor, the KEYS float along it (client); the ladder down at its end.
        path(E, 5, -31, -29.5, 13, -29.5);
        LADDERS.add(new Ladder(E, H, 10, -30));
        LIGHTS.add(new Light(E, -24.5, -31.5));

        // ABYSS HUB.
        blob(H, 8, -28, 5);
        path(H, 3, 11, -31, 20, -35, 28, -35);
        blob(H, 26, -36, 4);
        path(H, 3, 28, -35, 36, -33, 40, -30);
        blob(H, 42, -30, 4);
        path(H, 3, 30, -34, 30, -22);
        blob(H, 30, -18, 5);
        path(H, 3, 34, -18, 44, -16);
        blob(H, 46, -14, 4);
        path(H, 3, 46, -10, 46, 4);
        blob(H, 45, 9, 5);
        blob(H, 7, 9, 5);
        LADDERS.add(new Ladder(H, L1, 46, 12));
        LADDERS.add(new Ladder(H, L1, 8, 11));
        MELONS.add(new Melon(H, 27, -38, "cheeseburger"));
        MELONS.add(new Melon(H, 32, -15, "watermelon_juice"));
        MELONS.add(new Melon(H, 44, -32, "rain_cloud"));
        MELONS.add(new Melon(H, 5, 6, "whole_pizza"));
        SPAWNS.add(new Spawn(H, 29.5, -18.5, "reverse_mermaid"));
        for (double[] w : new double[][]{{-4, -38}, {0, -46}, {18, -24}, {38, -46}, {56, -36}, {59, -22}, {22, 4}, {-6, 0}, {34, 14}}) {
            WATERFALLS.add(new Waterfall(H, w[0], w[1], 1.6F));
        }

        // ABYSS LOWER 1: a big cave round a hole.
        blob(L1, 46, 14, 4);
        path(L1, 4, 44, 17, 36, 24);
        blob(L1, 28, 28, 9);
        cut(L1, 24, 24, 3);
        path(L1, 3, 20, 24, 10, 14);
        blob(L1, 8, 12, 3);
        path(L1, 3, 22, 34, 12, 40);
        blob(L1, 11, 42, 3);
        LADDERS.add(new Ladder(L1, L2, 11, 43));
        MELONS.add(new Melon(L1, 34, 33, "air_horn"));
        MELONS.add(new Melon(L1, 20, 33, "confetti"));
        SPAWNS.add(new Spawn(L1, 30.5, 30.5, "shark_fin"));
        SPAWNS.add(new Spawn(L1, 24.5, 32.5, "shark_fin"));
        for (double[] w : new double[][]{{52, 24}, {40, 40}, {4, 30}, {34, 10}, {16, 2}}) {
            WATERFALLS.add(new Waterfall(L1, w[0], w[1], 1.4F));
        }

        // ABYSS LOWER 2: darker; LILIS; three ladders down.
        blob(L2, 11, 41, 4);
        blob(L2, 11, 47, 3);
        path(L2, 3, 14, 41, 26, 36);
        blob(L2, 29, 35, 5);
        path(L2, 3, 30, 40, 32, 50);
        blob(L2, 32, 55, 7);
        blob(L2, 40, 58, 3);
        path(L2, 3, 24, 33, 6, 28);
        blob(L2, 4, 28, 3);
        path(L2, 3, 26, 57, 8, 62);
        blob(L2, 6, 62, 4);
        LADDERS.add(new Ladder(L2, L3, 40, 58));
        LADDERS.add(new Ladder(L2, L3, 3, 27));
        LADDERS.add(new Ladder(L2, L3, 5, 63));
        LIGHTS.add(new Light(L2, 12.5, 39.5));
        MELONS.add(new Melon(L2, 11, 48, "combo_meal"));
        SPAWNS.add(new Spawn(L2, 30.5, 54.5, "lilli"));
        SPAWNS.add(new Spawn(L2, 36.5, 57.5, "lilli"));
        SPAWNS.add(new Spawn(L2, 9.5, 60.5, "lilli"));
        WATERFALLS.add(new Waterfall(L2, 20, 28, 1.2F));

        // ABYSS LOWER 3: rooms of their own, and the corridor down.
        blob(L3, 40, 60, 5);
        MELONS.add(new Melon(L3, 37, 63, "life_jam"));
        MELONS.add(new Melon(L3, 43, 62, "spaghetti"));
        SPAWNS.add(new Spawn(L3, 41.5, 63.5, "merci"));
        blob(L3, 3, 26, 4);
        MELONS.add(new Melon(L3, 1, 23, "s_berry_smoothie"));
        SPAWNS.add(new Spawn(L3, 5.5, 23.5, "angi"));
        blob(L3, 5, 63, 3);
        path(L3, 3, 5, 63, 28, 66);
        blob(L3, 29, 66, 3);
        SPAWNS.add(new Spawn(L3, 16.5, 64.5, "merci"));
        LIGHTS.add(new Light(L3, 27.5, 67.5));
        LADDERS.add(new Ladder(L3, L4, 29, 66));

        // ABYSS LOWER 4: rooms joined only by whirlpools (two ways each: k and k ^ 1 are a pair).
        blob(L4, 29, 64, 6);
        blob(L4, 52, 40, 6);
        blob(L4, 68, 26, 3.5);
        blob(L4, 46, 74, 4);
        blob(L4, 62, 76, 4);
        blob(L4, 72, 62, 4);
        blob(L4, 22, 90, 6);
        blob(L4, 58, 90, 5);
        path(L4, 3, 58, 93, 63, 98);
        blob(L4, 64, 101, 6);
        path(L4, 5, -10, 110, 30, 110);
        int[][] pools = {
                {33, 60}, {49, 42},   // ROOM 1 <-> ROOM 2 (its top right one)
                {33, 68}, {45, 74},   // ROOM 1 <-> the upper rooms (its bottom right one)
                {48, 45}, {24, 87},   // ROOM 2 <-> ROOM 3 (its bottom left one)
                {56, 36}, {68, 27},   // ROOM 2 <-> the little room (its top right one)
                {49, 76}, {60, 76},   // upper rooms
                {64, 78}, {71, 63},
                {18, 94}, {56, 90},   // ROOM 3 <-> ROOM 4 (by the ray of light)
                {27, 94}, {27, 110},  // ROOM 3 <-> the long room
        };
        for (int i = 0; i < pools.length; i++) {
            WHIRLPOOLS.add(new Whirlpool(pools[i][0], pools[i][1], i ^ 1));
        }
        LADDERS.add(new Ladder(L4, F, 64, 100));
        MELONS.add(new Melon(L4, 69, 24, "watermelon_juice"));
        MELONS.add(new Melon(L4, 74, 59, "sno_cone"));
        MELONS.add(new Melon(L4, 61, 87, "baseball_cap"));
        MELONS.add(new Melon(L4, -8, 110, "paper_bag"));
        SPAWNS.add(new Spawn(L4, 73.5, 60.5, "angi"));
        SPAWNS.add(new Spawn(L4, 20.5, 92.5, "angi"));
        SPAWNS.add(new Spawn(L4, 20.5, 109.5, "angi"));
        SPAWNS.add(new Spawn(L4, 5.5, 110.5, "merci"));
        SPAWNS.add(new Spawn(L4, 14.5, 111.5, "merci"));
        SPAWNS.add(new Spawn(L4, 60.5, 103.5, "merci"));
        SPAWNS.add(new Spawn(L4, 68.0, 103.0, "lilli"));
        SPAWNS.add(new Spawn(L4, 60.5, 98.5, "lilli"));
        LIGHTS.add(new Light(L4, 19.5, 90.5));
        FIGURES.add(new Figure(L4, 18.5, 86.5, "aubrey", 135));
        for (double[] o : new double[][]{{25.5, 61.5}, {26.5, 67.5}, {53.5, 43.5}, {23.5, 92.5}, {10.5, 109.5}, {67.5, 104.5}, {46.5, 72.5}}) {
            FIGURES.add(new Figure(L4, o[0], o[1], "little_one", (float) (o[0] * 37 % 360)));
        }
        WALLS.add(new Wall(L4, 48, 34, 56, 34, 4));
        WALLS.add(new Wall(L4, 16, 86, 16, 93, 4));
        WALLS.add(new Wall(L4, 62, 95, 69, 95, 4));
        double[][] bones = {{50.5, 35.5}, {54.5, 35.5}, {17.5, 89.5}, {63.5, 96.5}, {65.5, 96.5}, {67.5, 96.5}};
        for (int i = 0; i < bones.length; i++) {
            // (Whose: AUBREY's, KEL's, HERO's, BASIL's, one more: AbyssFigure's variant.)
            FIGURES.add(new Figure(L4, bones[i][0], bones[i][1], "bones:" + i % 5, bones[i][1] > 95 || bones[i][1] < 36 ? 0 : -90));
        }

        // ABYSS FINAL: ABBI'S LAIR (built as a hall: AbyssBuilder), the dark picnic by the ladder (rested at: AbyssFigure).
        LIGHTS.add(new Light(F, 62.5, 98.5));
        FIGURES.add(new Figure(F, PICNIC_X + 0.5, PICNIC_Z + 0.5, "picnic", 0));
    }

    private AbyssLayout() {
    }

    /** The whirlpool whose three blocks by three (x, z) of LOWER 4 is one of, or -1. */
    public static int whirlpoolAt(int x, int z) {
        for (int i = 0; i < WHIRLPOOLS.size(); i++) {
            Whirlpool w = WHIRLPOOLS.get(i);
            if (Math.abs(w.x() - x) <= 1 && Math.abs(w.z() - z) <= 1) {
                return i;
            }
        }
        return -1;
    }
}
