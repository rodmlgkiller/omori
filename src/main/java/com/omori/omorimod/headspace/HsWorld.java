package com.omori.omorimod.headspace;

import com.mojang.logging.LogUtils;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Where the Vast Forest's maps lie: in one piece, as OMORI's screens meet. Two maps whose ways lead into each other
 * from facing edges (89's top and 90's bottom...) are put side by side so that those edges touch, and nobody is
 * teleported between them; maps that can't be (the LOST FOREST's ways go round in circles, or the map would lie
 * over another) start a piece of their own, 8192 blocks further, and their ways stay teleports.
 * <p>
 * A piece's tiles: map tile (tx, ty) is block x PIECE * piece + 2 (offX + tx), z 2 (offY + ty). Where maps would
 * overlap, the first one laid keeps the tile (only tiles with something drawn count).
 */
public final class HsWorld {

    public static final int PIECE = 8192, PIECE_CENTRE = 4096;
    /** The inside of the ELEVATOR's tree house (tools/church/TreeHouse). */
    public static final int TREE_HOUSE = 462;

    /** A map laid in a piece, its tiles offX, offY from the piece's. */
    public record Placement(int map, int piece, int offX, int offY, int y) {
        public int blockX(int tx) {
            return PIECE * piece + PIECE_CENTRE + 2 * (offX + tx);
        }

        public int blockZ(int ty) {
            return 2 * (offY + ty);
        }
    }

    /**
     * Maps reached up a ladder (map 99's, column 77, to KITE KID's pinwheels, map 100): from, to, the ladder's foot
     * column and row in "from", how high (blocks) "to" lies over "from", and the column and row of "to"'s edge that
     * lies right over the ladder's top (the ladder is climbed: the ways stay teleports). The ladder stands up from its foot (Hs.java
     * TALL) and "to" is laid in the sky, its way down right over the foot.
     */
    public static final int[][] SKY = {{99, 100, 77, 10, 20, 12, 47}};

    /**
     * Maps OMORI only goes into through its fog (the pier past the EAST FOREST BRIDGE, 326, its way north): never laid
     * beside the map they are gone into from; a piece of their own, their ways teleports (doors of smoke, as the
     * bridges' are).
     */
    public static final Set<Integer> APART = Set.of(326, 349, 350, 351, 352, 353, 354);

    /**
     * The LOST FOREST's puzzle: its six zones, each gone into in its order (its ways out all teleports, all but the right
     * one back to the first zone), so each is a piece of its own: laid beside each other (352 over 351, 354 under 163, as
     * their ways would have them) one could be seen and walked into from the other.
     */
    public static boolean inPuzzle(int map) {
        return map >= 349 && map <= 354;
    }

    /** Whether a map is the LOST FOREST's: the way to it, its clearing, its puzzle, its end. */
    public static boolean inLostForest(int map) {
        return map >= 161 && map <= 163 || inPuzzle(map);
    }

    /**
     * How far into the LOST FOREST a map is, 0 to 1 (the way to it a little, its end all of it); 0 elsewhere. How much it
     * glitches there (client/GlitchFoci).
     */
    public static float lostDepth(int map) {
        return switch (map) {
            case 161 -> 0.12F;
            case 162 -> 0.22F;
            case 349 -> 0.34F;
            case 350 -> 0.46F;
            case 351 -> 0.58F;
            case 352 -> 0.70F;
            case 353 -> 0.82F;
            case 354 -> 0.92F;
            case 163 -> 1F;
            default -> 0;
        };
    }

    /**
     * Maps laid beside another once, their own pieces now: where they lay in worlds already played (map, piece, offX, offY;
     * what is left of them there goes when the map they lay beside is laid out: Headspace). They take the last pieces, so
     * that no other map moves in those worlds.
     */
    public static final int[][] LAID_BEFORE = {{352, 5, -1, -22}, {354, 2, 7, 28}};

    private static final Map<Integer, Placement> PLACED = new HashMap<>();
    /** Per piece and height (layer 0 the ground, 1 the sky): tile (x, y) of the piece -> the map that has it. */
    private static final Map<Integer, Map<Long, Integer>> OWNER = new HashMap<>();
    /** "a>b": a's way to b is walked across, not a teleport. */
    private static final Set<String> SEAMS = new HashSet<>();
    private static final Map<Integer, List<Integer>> NEIGHBOURS = new HashMap<>();
    private static boolean ready;

    private HsWorld() {
    }

    private static long key(int x, int y) {
        return ((long) x << 32) | (y & 0xFFFFFFFFL);
    }

    private static synchronized void init() {
        if (ready) {
            return;
        }
        int piece = 0;
        // (Those that lay elsewhere once, last: LAID_BEFORE.)
        List<Integer> order = new ArrayList<>();
        for (int id : Headspace.MAPS) {
            if (id != TREE_HOUSE && id != Headspace.RECITAL_STAGE && java.util.Arrays.stream(LAID_BEFORE).noneMatch(was -> was[0] == id)) {
                order.add(id);
            }
        }
        for (int[] was : LAID_BEFORE) {
            order.add(was[0]);
        }
        // (Come after all of them were laid in worlds already made: the last, theirs where they were.)
        order.add(TREE_HOUSE);
        order.add(Headspace.RECITAL_STAGE);
        for (int start : order) {
            if (PLACED.containsKey(start)) {
                continue;
            }
            place(start, piece, 0, 0, 0);
            Deque<Integer> queue = new ArrayDeque<>(List.of(start));
            while (!queue.isEmpty()) {
                int a = queue.poll();
                HsMap ma = Headspace.map(a);
                Placement pa = PLACED.get(a);
                for (HsMap.Transfer t : ma.transfers) {
                    int b = t.map();
                    // (Nor a sequence and the place inside it: its doors are no edge, the church is gone into.)
                    if (b == a || !Headspace.known(b) || PLACED.containsKey(b) || APART.contains(a) || APART.contains(b)
                            || com.omori.omorimod.blackspace.BlackSpaceSequence.linked(a, b)) {
                        continue;
                    }
                    int[] sky = sky(a, b);
                    char side = sky != null ? 'S' : side(ma, t);
                    HsMap mb = Headspace.map(b);
                    HsMap.Transfer back = null;
                    for (HsMap.Transfer r : mb.transfers) {
                        if (r.map() == a && (sky != null || side(mb, r) == opposite(side))) {
                            back = r;
                        }
                    }
                    if (side == 0 || back == null) {
                        continue;
                    }
                    int offX, offY, y = pa.y;
                    if (sky != null) {
                        offX = pa.offX + sky[2] - sky[5];
                        // The edge one row north of the ladder: it is climbed up to the edge, then walked onto.
                        offY = pa.offY + sky[3] - 1 - sky[6];
                        y = pa.y + sky[4];
                    } else if (side == 'N' || side == 'S') {
                        offY = pa.offY + t.y0() + (side == 'N' ? -1 : 1) - back.y0();
                        offX = pa.offX + Math.round(along(ma, t, back, true) - along(mb, back, t, true));
                    } else {
                        offX = pa.offX + t.x0() + (side == 'W' ? -1 : 1) - back.x0();
                        offY = pa.offY + Math.round(along(ma, t, back, false) - along(mb, back, t, false));
                    }
                    if (overlap(mb, layer(piece, y), offX, offY) > 0.03F) {
                        continue;
                    }
                    place(b, piece, offX, offY, y);
                    if (sky == null) {
                        SEAMS.add(a + ">" + b);
                        SEAMS.add(b + ">" + a);
                    }
                    NEIGHBOURS.computeIfAbsent(a, k -> new ArrayList<>()).add(b);
                    NEIGHBOURS.computeIfAbsent(b, k -> new ArrayList<>()).add(a);
                    queue.add(b);
                }
            }
            piece++;
        }
        for (Placement p : PLACED.values()) {
            LogUtils.getLogger().info("Vast Forest: map {} in piece {} at {}, {} height {}", p.map, p.piece, p.offX, p.offY, p.y);
        }
        ready = true;
    }

    /**
     * Which edge of the map a way is on (N, S, W, E), or 0: a row or column of tiles with no walkable ground beyond it
     * (OMORI's maps may have empty rows round them).
     */
    private static char side(HsMap map, HsMap.Transfer t) {
        boolean row = t.y0() == t.y1(), column = t.x0() == t.x1();
        if (row && clear(map, t.x0(), t.x1(), 0, t.y0() - 1)) return 'N';
        if (row && clear(map, t.x0(), t.x1(), t.y0() + 1, map.height - 1)) return 'S';
        if (column && clear(map, 0, t.x0() - 1, t.y0(), t.y1())) return 'W';
        if (column && clear(map, t.x0() + 1, map.width - 1, t.y0(), t.y1())) return 'E';
        return 0;
    }

    /** Whether nothing in those tiles can be walked on. */
    private static boolean clear(HsMap map, int x0, int x1, int y0, int y1) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                char c = map.cell(x, y);
                if (c == '.' || c == ',') {
                    return false;
                }
            }
        }
        return true;
    }

    private static char opposite(char side) {
        return switch (side) {
            case 'N' -> 'S';
            case 'S' -> 'N';
            case 'W' -> 'E';
            case 'E' -> 'W';
            default -> 1;
        };
    }

    /**
     * Where along its edge a way is: its middle, or, for a whole row (PYREFLY FOREST's top), where the way back
     * comes in.
     */
    private static float along(HsMap map, HsMap.Transfer t, HsMap.Transfer back, boolean horizontal) {
        int from = horizontal ? t.x0() : t.y0(), to = horizontal ? t.x1() : t.y1();
        if (to - from > 8) {
            return (horizontal ? back.tx() : back.ty()) + 0.5F;
        }
        // The middle of the walkable opening there (the way's own span may be wider or narrower than the path).
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int k = from - 2; k <= to + 2; k++) {
            char c = horizontal ? map.cell(k, t.y0()) : map.cell(t.x0(), k);
            if (c == '.' || c == ',') {
                lo = Math.min(lo, k);
                hi = Math.max(hi, k);
            }
        }
        return lo <= hi ? (lo + hi + 1) / 2F : (from + to + 1) / 2F;
    }

    /** How much of the map's walkable ground would lie on another's walkable ground (forest over forest is fine). */
    private static float overlap(HsMap map, int layer, int offX, int offY) {
        Map<Long, Integer> owner = OWNER.computeIfAbsent(layer, k -> new HashMap<>());
        int cells = 0, taken = 0;
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                if (map.solid(x, y) || map.cell(x, y) == ' ') {
                    continue;
                }
                cells++;
                Integer other = owner.get(key(offX + x, offY + y));
                if (other != null && !walkableOf(other, offX + x, offY + y)) {
                    continue;
                }
                if (other != null) {
                    taken++;
                }
            }
        }
        return cells == 0 ? 0 : (float) taken / cells;
    }

    /** Whether the map that has a piece tile can be walked there. */
    private static boolean walkableOf(int id, int pieceX, int pieceY) {
        Placement p = PLACED.get(id);
        HsMap map = Headspace.map(id);
        return !map.solid(pieceX - p.offX, pieceY - p.offY);
    }

    /**
     * Its tiles: those nobody has yet, and its walkable ground over another's forest; and the solid bits standing in
     * its walkable ground (rocks, bushes, a tree: solid tiles not joined to its edges by solid tiles) over another's
     * forest too, so that forest's raised ground doesn't come up inside it (the TRAIN STATION's, map 105, over 103).
     */
    private static void place(int id, int piece, int offX, int offY, int height) {
        HsMap map = Headspace.map(id);
        PLACED.put(id, new Placement(id, piece, offX, offY, height));
        Map<Long, Integer> owner = OWNER.computeIfAbsent(layer(piece, height), k -> new HashMap<>());
        boolean[] inside = enclosedSolid(map);
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                if (map.cell(x, y) == ' ') {
                    continue;
                }
                long k = key(offX + x, offY + y);
                Integer other = owner.get(k);
                boolean overForest = !walkableOf(other == null ? id : other, offX + x, offY + y);
                if (other == null || (!map.solid(x, y) || inside[y * map.width + x]) && overForest) {
                    owner.put(k, id);
                }
            }
        }
    }

    /** The map's solid tiles not joined to its edges by solid tiles (standing in its walkable ground). */
    private static boolean[] enclosedSolid(HsMap map) {
        int w = map.width, h = map.height;
        boolean[] outer = new boolean[w * h];
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((x == 0 || y == 0 || x == w - 1 || y == h - 1) && map.solid(x, y)) {
                    outer[y * w + x] = true;
                    queue.add(y * w + x);
                }
            }
        }
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % w, y = i / w;
            int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
            for (int[] p : around) {
                if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h) continue;
                int j = p[1] * w + p[0];
                if (!outer[j] && map.solid(p[0], p[1])) {
                    outer[j] = true;
                    queue.add(j);
                }
            }
        }
        boolean[] inside = new boolean[w * h];
        for (int i = 0; i < w * h; i++) {
            inside[i] = map.solid(i % w, i / w) && !outer[i] && map.cell(i % w, i / w) != ' ';
        }
        return inside;
    }

    public static Placement placement(int id) {
        init();
        return PLACED.get(id);
    }

    /** Where a map of LAID_BEFORE lay in worlds already played (as a placement), by the map that was its neighbour; or null. */
    @Nullable
    public static Placement laidBeside(int neighbour, int[] was) {
        return placement(neighbour).piece() == was[1] ? new Placement(was[0], was[1], was[2], was[3], 0) : null;
    }

    /** Whether the map has this tile of its own (not another's laid over it, not empty). */
    public static boolean owns(int id, int tx, int ty) {
        init();
        Placement p = PLACED.get(id);
        Integer owner = OWNER.get(layer(p.piece, p.y)).get(key(p.offX + tx, p.offY + ty));
        return owner != null && owner == id;
    }

    /** The map that has the piece's tile at map id's tile (tx, ty) (itself, another laid there), or -1. */
    public static int owner(int id, int tx, int ty) {
        init();
        Placement p = PLACED.get(id);
        Integer owner = OWNER.get(layer(p.piece, p.y)).get(key(p.offX + tx, p.offY + ty));
        return owner == null ? -1 : owner;
    }

    /** Whether any map has the piece tile next to map id's tile (tx, ty). */
    public static boolean anyone(int id, int tx, int ty) {
        init();
        Placement p = PLACED.get(id);
        return OWNER.get(layer(p.piece, p.y)).containsKey(key(p.offX + tx, p.offY + ty));
    }

    /** The ground map at block x, z, or -1. */
    public static int mapAt(double x, double z) {
        return mapAt(x, 0, z);
    }

    /** The map at block x, y, z (up high, the sky's first), or -1. */
    public static int mapAt(double x, double y, double z) {
        init();
        int piece = Mth.floor(x / PIECE);
        int tx = Mth.floor((x - PIECE * piece - PIECE_CENTRE) / 2), ty = Mth.floor(z / 2);
        if (y >= SKY_FROM) {
            Map<Long, Integer> sky = OWNER.get(layer(piece, 1));
            Integer id = sky == null ? null : sky.get(key(tx, ty));
            if (id != null) {
                return id;
            }
        }
        Map<Long, Integer> owner = OWNER.get(layer(piece, 0));
        Integer id = owner == null ? null : owner.get(key(tx, ty));
        return id == null ? -1 : id;
    }

    /** Over this height (blocks), the sky's maps come first. */
    private static final int SKY_FROM = 18;

    private static int layer(int piece, int y) {
        return piece * 2 + (y > 0 ? 1 : 0);
    }

    @Nullable
    private static int[] sky(int a, int b) {
        for (int[] s : SKY) {
            if (s[0] == a && s[1] == b) {
                return s;
            }
        }
        return null;
    }

    /** Whether a and b are joined by a ladder (climbed: no teleport between them). */
    public static boolean climbed(int a, int b) {
        return sky(a, b) != null || sky(b, a) != null;
    }

    /** Whether going from a to b is walked (no teleport). */
    public static boolean seam(int a, int b) {
        init();
        return SEAMS.contains(a + ">" + b);
    }

    public static List<Integer> neighbours(int id) {
        init();
        return NEIGHBOURS.getOrDefault(id, List.of());
    }

    @Nullable
    public static Placement at(double x, double z) {
        int id = mapAt(x, z);
        return id < 0 ? null : placement(id);
    }
}
