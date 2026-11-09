package com.omori.omorimod.deepwell;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the DEEP WELL's things are that its server and its clients both have to know alike (on DeepWellTerrain's sites
 * and floor, the same for everyone):
 * <ul>
 * <li>the paintings: the great things of its places that were ways in, in OMORI (the sunken ship, the SEACOW FARMS' barn,
 * the shark fin's hut, the yellow submarine, the anglerfish's mouth), standing still as they are drawn (not turned to
 * whoever looks), walled all along their drawing (DeepWellFurnish: invisible), their doors only painted ones (DeepWell
 * says so to whoever tries to go in);</li>
 * <li>the twelve DEEPER WELL residents' places (DeeperWellResident), one by each of the twelve sites nearest the ship;</li>
 * <li>the holes the KEYS leave, rare, mostly down in the trenches, black smoke going up out of them (the client's);</li>
 * <li>the WATERMELONS on the sand (DeepWellFurnish sets them down).</li>
 * </ul>
 */
public final class DeepWellSites {

    /** Which way a painting faces (its front drawn towards): south, west, north, east; their yaws. */
    public static final float[] YAW = {0, -90, 180, 90};
    /** Along a painting (its drawing's left to right, seen from its front), and out of its front, by facing (x, z). */
    private static final int[][] ACROSS = {{1, 0}, {0, 1}, {-1, 0}, {0, -1}}, OUT = {{0, 1}, {-1, 0}, {0, -1}, {1, 0}};

    private DeepWellSites() {
    }

    // ---------------------------------------------------------------- paintings

    /**
     * A painting: its drawing (deepwell/decor.json's), where its foot's middle is (a block's middle), how big (its pixels
     * 16 a block, times this), which way it faces (0-3), how thick it is drawn (its pixels), its door (its drawing's
     * pixels x0, y0, x1, y1).
     */
    public record Painting(String sprite, double x, double z, float scale, int facing, float depth, int[] door) {
        public int acrossX() {
            return ACROSS[facing][0];
        }

        public int acrossZ() {
            return ACROSS[facing][1];
        }

        public int outX() {
            return OUT[facing][0];
        }

        public int outZ() {
            return OUT[facing][1];
        }

        /** Blocks a pixel of its drawing. */
        public double pixel() {
            return scale / 16.0;
        }

        public float yaw() {
            return YAW[facing];
        }
    }

    /** The doors drawn on them (their drawings' pixels: x0, y0, x1, y1). */
    private static final int[] SHIP_DOOR = {160, 324, 192, 369}, HUT_DOOR = {37, 42, 53, 64}, BARN_DOOR = {30, 148, 98, 184},
            SUBMARINE_DOOR = {78, 112, 108, 150}, ANGLER_DOOR = {55, 95, 170, 189};

    /** A site's paintings (the square (i, j)'s: DeepWellTerrain). */
    public static List<Painting> paintings(int i, int j) {
        double[] at = DeepWellTerrain.siteAt(i, j);
        int facing = (int) (DeepWellTerrain.hash(i, j, 44) * 4) & 3;
        return switch (DeepWellTerrain.site(i, j)) {
            // (The ship facing where OMORI comes down, south of it.)
            case SHIP -> List.of(painting("ship", at[0], at[1] - 16, 0.8F, 0, 16, SHIP_DOOR));
            case REEF -> List.of(painting("fin_hut", at[0] + 10, at[1] + 7, 1, facing, 12, HUT_DOOR));
            case FARM -> List.of(painting("barn", at[0], at[1] - 4, 1, facing, 14, BARN_DOOR));
            case SUBMARINE -> List.of(painting("submarine", at[0], at[1], 1, facing, 14, SUBMARINE_DOOR));
            case ANGLER -> List.of(painting("angler", at[0], at[1], 1.1F, facing, 14, ANGLER_DOOR));
            case ROAD -> List.of();
        };
    }

    private static Painting painting(String sprite, double x, double z, float scale, int facing, float depth, int[] door) {
        return new Painting(sprite, Math.floor(x) + 0.5, Math.floor(z) + 0.5, scale, facing, depth, door);
    }

    /** The paintings of the sites near (x, z) (within a site's square). */
    public static List<Painting> paintingsNear(double x, double z) {
        List<Painting> out = new ArrayList<>();
        int s = DeepWellTerrain.SITE;
        for (int i = (int) Math.floor(x / s) - 1; i <= (int) Math.floor(x / s) + 2; i++) {
            for (int j = (int) Math.floor(z / s) - 1; j <= (int) Math.floor(z / s) + 2; j++) {
                out.addAll(paintings(i, j));
            }
        }
        return out;
    }

    /** How wide and tall it is (blocks). */
    public static double width(Painting p) {
        DeepWellDrawings.Drawing d = DeepWellDrawings.get(p.sprite());
        return d == null ? 0 : d.w() * p.pixel();
    }

    public static double height(Painting p) {
        DeepWellDrawings.Drawing d = DeepWellDrawings.get(p.sprite());
        return d == null ? 0 : d.h() * p.pixel();
    }

    private static final Map<Painting, Integer> FEET = new HashMap<>();

    /** Where its foot stands (y): the lowest sand along it (higher sand hides its bottom). */
    public static int foot(Painting p) {
        synchronized (FEET) {
            Integer known = FEET.get(p);
            if (known != null) {
                return known;
            }
        }
        double half = width(p) / 2;
        int lowest = Integer.MAX_VALUE;
        for (int a = (int) -Math.ceil(half); a <= Math.ceil(half); a++) {
            int x = (int) Math.floor(p.x() + p.acrossX() * a), z = (int) Math.floor(p.z() + p.acrossZ() * a);
            lowest = Math.min(lowest, DeepWellTerrain.top(x, z) + 1);
        }
        synchronized (FEET) {
            if (FEET.size() > 512) FEET.clear();
            FEET.put(p, lowest);
        }
        return lowest;
    }

    /**
     * Its wall's blocks (x, y, z each): a row of them along it, through its middle, wherever its drawing covers a third of
     * a block or more, and all over its door (so nothing goes in there either).
     */
    public static List<int[]> wall(Painting p) {
        synchronized (WALLS) {
            List<int[]> known = WALLS.get(p);
            if (known != null) {
                return known;
            }
        }
        List<int[]> out = wallOf(p);
        synchronized (WALLS) {
            if (WALLS.size() > 256) WALLS.clear();
            WALLS.put(p, out);
        }
        return out;
    }

    private static final Map<Painting, List<int[]>> WALLS = new HashMap<>();

    private static List<int[]> wallOf(Painting p) {
        List<int[]> out = new ArrayList<>();
        DeepWellDrawings.Drawing d = DeepWellDrawings.get(p.sprite());
        if (d == null || d.rows() == null) {
            return out;
        }
        double px = p.pixel(), w = d.w() * px, h = d.h() * px;
        int foot = foot(p), reach = (int) Math.ceil(w / 2);
        for (int a = -reach; a <= reach; a++) {
            // (This block along it: from a - 1/2 to a + 1/2 of it; its drawing's columns there.)
            int u0 = (int) Math.floor((a - 0.5 + w / 2) / px), u1 = (int) Math.ceil((a + 0.5 + w / 2) / px);
            for (int r = 0; r < Math.ceil(h); r++) {
                int v1 = (int) Math.ceil(d.h() - r / px), v0 = (int) Math.floor(d.h() - (r + 1) / px);
                int drawn = 0, all = 0;
                boolean door = false;
                for (int v = Math.max(0, v0); v < Math.min(d.h(), v1); v++) {
                    for (int u = Math.max(0, u0); u < Math.min(d.w(), u1); u++) {
                        all++;
                        if (d.drawn(u, v)) drawn++;
                    }
                }
                int[] dr = p.door();
                if (dr != null && u0 < dr[2] && u1 > dr[0] && v0 < dr[3] && v1 > dr[1]) {
                    door = true;
                }
                if (door || all > 0 && drawn * 3 >= all) {
                    out.add(new int[]{(int) Math.floor(p.x() + p.acrossX() * a), foot + r, (int) Math.floor(p.z() + p.acrossZ() * a)});
                }
            }
        }
        return out;
    }

    /**
     * Whether a body at (x, feet y, z) is up against a painting's door (as if trying to go in through it): within its
     * width (and a little), its height, touching its wall from either side.
     */
    public static boolean atDoor(Painting p, double x, double y, double z) {
        DeepWellDrawings.Drawing d = DeepWellDrawings.get(p.sprite());
        if (d == null || p.door() == null) {
            return false;
        }
        double px = p.pixel(), w = d.w() * px;
        double dx = x - p.x(), dz = z - p.z();
        double along = dx * p.acrossX() + dz * p.acrossZ(), out = dx * p.outX() + dz * p.outZ();
        double a0 = p.door()[0] * px - w / 2 - 0.35, a1 = p.door()[2] * px - w / 2 + 0.35;
        double top = (d.h() - p.door()[1]) * px, bottom = (d.h() - p.door()[3]) * px, feet = y - foot(p);
        return along >= a0 && along <= a1 && feet <= top && feet >= bottom - 1.2 && Math.abs(out) <= 1.2;
    }

    // ---------------------------------------------------------------- the residents

    /** Where one lives: which (DeeperWellResident's, 0-11) and where it stands (a block's middle). */
    public record Home(int index, double x, double z) {
    }

    private static List<Home> homes;

    /** The twelve residents' places: by each of the twelve sites nearest the ship (nearest first), on its side towards the ship. */
    public static synchronized List<Home> homes() {
        if (homes == null) {
            List<int[]> sites = new ArrayList<>();
            for (int i = -4; i <= 4; i++) {
                for (int j = -4; j <= 4; j++) {
                    if (i != 0 || j != 0) sites.add(new int[]{i, j});
                }
            }
            sites.sort(Comparator.comparingDouble((int[] s) -> {
                double[] at = DeepWellTerrain.siteAt(s[0], s[1]);
                return at[0] * at[0] + at[1] * at[1];
            }).thenComparingInt(s -> s[0]).thenComparingInt(s -> s[1]));
            List<Home> out = new ArrayList<>();
            for (int k = 0; k < 12; k++) {
                double[] at = DeepWellTerrain.siteAt(sites.get(k)[0], sites.get(k)[1]);
                double d = Math.sqrt(at[0] * at[0] + at[1] * at[1]);
                out.add(new Home(k, Math.floor(at[0] - at[0] / d * 15) + 0.5, Math.floor(at[1] - at[1] / d * 15) + 0.5));
            }
            homes = List.copyOf(out);
        }
        return homes;
    }

    // ---------------------------------------------------------------- the holes

    /** One hole at most in each of these squares (blocks). */
    public static final int HOLE_CELL = 96;

    /** Each square's hole as worked out once (none: an empty array); the server's and the client's alike. */
    private static final Map<Long, int[]> HOLES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int[] NO_HOLE = new int[0];
    /** How far round each of the places tried a flat bit of floor is looked for (blocks). */
    private static final int FLAT_REACH = 5;

    /**
     * The hole in the square (ci, cj): its middle block's x and z, or null (most have none). Rare; where there is one,
     * at the deepest of a few places in it (a trench's bottom, if it has one; one out of a trench even rarer), always on a
     * flat bit of sand three blocks by three (its picture lies on them: DeepWellBlocks.HOLE, set by DeepWellFurnish), the
     * nearest such bit round each place tried.
     */
    public static int[] hole(int ci, int cj) {
        int[] at = HOLES.computeIfAbsent(((long) ci << 32) ^ (cj & 0xFFFFFFFFL), k -> {
            int[] found = findHole(ci, cj);
            return found == null ? NO_HOLE : found;
        });
        return at.length == 0 ? null : at;
    }

    private static int[] findHole(int ci, int cj) {
        if (DeepWellTerrain.hash(ci, cj, 51) >= 0.22) {
            return null;
        }
        double best = -1;
        int[] at = null;
        for (int k = 0; k < 10; k++) {
            int x0 = ci * HOLE_CELL + 6 + (int) (DeepWellTerrain.hash(ci * 31 + k, cj, 53) * (HOLE_CELL - 12));
            int z0 = cj * HOLE_CELL + 6 + (int) (DeepWellTerrain.hash(ci, cj * 31 + k, 54) * (HOLE_CELL - 12));
            int[] flat = null;
            int nearest = Integer.MAX_VALUE;
            for (int dx = -FLAT_REACH; dx <= FLAT_REACH; dx++) {
                for (int dz = -FLAT_REACH; dz <= FLAT_REACH; dz++) {
                    int x = x0 + dx, z = z0 + dz, far = dx * dx + dz * dz;
                    if (far < nearest && x * (double) x + z * (double) z >= Math.pow(DeepWellTerrain.HUB + 24, 2)
                            && Math.floorDiv(x - 1, HOLE_CELL) == ci && Math.floorDiv(x + 1, HOLE_CELL) == ci
                            && Math.floorDiv(z - 1, HOLE_CELL) == cj && Math.floorDiv(z + 1, HOLE_CELL) == cj
                            && DeepWellTerrain.outOfSites(x, z) >= 1 && flat(x, z)) {
                        nearest = far;
                        flat = new int[]{x, z};
                    }
                }
            }
            if (flat == null) {
                continue;
            }
            double deep = DeepWellTerrain.trench(flat[0], flat[1]);
            if (deep > best) {
                best = deep;
                at = flat;
            }
        }
        if (at == null || best < 0.25 && DeepWellTerrain.hash(ci, cj, 52) >= 0.25) {
            return null;
        }
        return at;
    }

    /** Whether the three blocks by three round (x, z) are sand all of one height. */
    public static boolean flat(int x, int z) {
        int top = DeepWellTerrain.top(x, z);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!DeepWellTerrain.sand(x + dx, z + dz) || DeepWellTerrain.top(x + dx, z + dz) != top) {
                    return false;
                }
            }
        }
        return true;
    }

    /** The hole whose three blocks by three (x, z) is one of, or null. */
    public static int[] holeAt(int x, int z) {
        for (int ci = Math.floorDiv(x - 1, HOLE_CELL); ci <= Math.floorDiv(x + 1, HOLE_CELL); ci++) {
            for (int cj = Math.floorDiv(z - 1, HOLE_CELL); cj <= Math.floorDiv(z + 1, HOLE_CELL); cj++) {
                int[] at = hole(ci, cj);
                if (at != null && Math.abs(at[0] - x) <= 1 && Math.abs(at[1] - z) <= 1) {
                    return at;
                }
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- the watermelons

    /**
     * The WATERMELON in the chunk (cx, cz): x, z, and 1 if it is a blue one (a CHARM in it), else 0; or null (most
     * chunks have none). On the sand, out of the ship's crater, away from the sites' middles and from the holes.
     */
    public static int[] melon(int cx, int cz) {
        if (DeepWellTerrain.hash(cx, cz, 61) >= 0.07) {
            return null;
        }
        int x = cx * 16 + 2 + (int) (DeepWellTerrain.hash(cx, cz, 63) * 12), z = cz * 16 + 2 + (int) (DeepWellTerrain.hash(cx, cz, 64) * 12);
        if (x * (double) x + z * (double) z < Math.pow(DeepWellTerrain.HUB + 6, 2) || !DeepWellTerrain.sand(x, z)) {
            return null;
        }
        int s = DeepWellTerrain.SITE;
        for (int i = (int) Math.floor(x / (double) s) - 1; i <= (int) Math.floor(x / (double) s) + 2; i++) {
            for (int j = (int) Math.floor(z / (double) s) - 1; j <= (int) Math.floor(z / (double) s) + 2; j++) {
                double[] at = DeepWellTerrain.siteAt(i, j);
                if ((at[0] - x) * (at[0] - x) + (at[1] - z) * (at[1] - z) < 22 * 22) {
                    return null;
                }
            }
        }
        int[] hole = hole(Math.floorDiv(x, HOLE_CELL), Math.floorDiv(z, HOLE_CELL));
        if (hole != null && Math.abs(hole[0] - x) < 5 && Math.abs(hole[1] - z) < 5) {
            return null;
        }
        return new int[]{x, z, DeepWellTerrain.hash(cx, cz, 62) < 0.25 ? 1 : 0};
    }
}
