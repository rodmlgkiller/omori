import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * SNOWY HILL (OMORI's map 455) in 3D, from its own tiles: a mountain of snowy terraces joined by flights of steps, the
 * CHURCH OF SOMETHING on its top one.
 *
 * How its flat picture is read: a snow tile is ground at its terrace's height; a flight of steps climbs two blocks a
 * row of tiles (four steps a row, as drawn); the rock drawn under a terrace's snowy rim is that terrace's sheer face,
 * standing where it ends (the terrace's top goes on over the rows where the face is drawn); rock that ends in nothing
 * goes down into the dark.
 */
final class Outside {
    static final String L1 = "GROUND - I", L2 = "GROUND - II", L3 = "GROUND- III", L4 = "Copy of GROUND - II", L5 = "GROUND - V", L8 = "ABOVE ALL - I";
    static final int VOID = 0, SNOW = 1, RIM = 2, ROCK = 3, FOOT = 4, STAIR = 5, OVER = 6;
    /** How far down the mountain's sides go (blocks under its lowest ground): out of sight. */
    static final double BASE = -60;
    /** An invented side's rock before it goes dark, and how long it takes to (px). */
    static final int ROCK_PX = 64, FADE_PX = 96;

    final Tmap m;
    final int w, h;
    final Mesh mesh;
    /**
     * The map's own picture of its ground: all but its trees, its statues and the church; see-through where nothing is drawn.
     * (Its snow's edges put right for the model by snowEdges(), once the heights are known.)
     */
    final Img ground;
    /** Where the model's picture is not OMORI's (map pixels): what a flat drawing of round cliffs leaves where no edge is. */
    final boolean[] altered;
    final int[][] cls;
    /** Each tile's ground (blocks over the lowest terrace): NaN none. For steps: their highest (northmost) one. */
    final double[][] top;
    /** For a terrace's top gone on over its face: the rows of the face's picture {first, last}. */
    final int[][][] face;
    /** For a snow tile with rock under it that ends in nothing: that rock's rows {first, last}. */
    final int[][][] drop;
    final List<String> notes = new ArrayList<>();
    /** The pines found: {picture, tile x, tile y (its top left one), the ground it stands on}. */
    final List<Object[]> pineList = new ArrayList<>();
    /** The picnic baskets found: {picture, tile x, tile y, the ground it stands on}. */
    final List<Object[]> basketList = new ArrayList<>();
    /** Whether the pines are stood in the model too (to look it over: in the mod they are its own things). */
    boolean preview = true;
    final Img snow, snowLeft, snowRight, rock, rockLeft, rockRight, rim, rimLeft, rimRight, tread, riser, black;

    Outside(Tmap map) {
        m = map;
        w = m.w;
        h = m.h;
        mesh = new Mesh(w, h);
        cls = new int[w][h];
        top = new double[w][h];
        face = new int[w][h][];
        drop = new int[w][h][];
        altered = new boolean[w * 32 * h * 32];
        ground = ground();
        snow = m.tile("SnowForest", 894);
        snowLeft = m.tile("SnowForest", 893).onto(0);
        snowRight = m.tile("SnowForest", 895).onto(0);
        rock = m.tile("SnowForest", 955).onto(0);
        rockLeft = m.tile("SnowForest", 989).onto(0);
        rockRight = m.tile("SnowForest", 991).onto(0);
        rim = rock.with(m.tile("SnowForest", 923));
        rimLeft = rockLeft.with(m.tile("SnowForest", 957)).onto(0);
        rimRight = rockRight.with(m.tile("SnowForest", 959)).onto(0);
        // A step as it is drawn (8 px: its tread's light rows, its lip, its riser's grey ones), made as deep as it is high.
        Img step = m.tile("SnowForest", 602);
        // (Its riser keeps the snow's edge over its stone: seen from below, the flight is banded as OMORI draws it.)
        tread = rows(step, 0, 0, 0, 0, 1, 2, 3, 3);
        riser = rows(step, 2, 3, 4, 5, 5, 6, 7, 7);
        black = Img.flat(32, 32, 0xFF000000);
    }

    /** A picture made of those rows of another. */
    static Img rows(Img from, int... rows) {
        Img o = new Img(from.w, rows.length);
        for (int j = 0; j < rows.length; j++) {
            System.arraycopy(from.p, rows[j] * from.w, o.p, j * from.w, from.w);
        }
        return o;
    }

    static int classOf(int local) {
        return switch (local) {
            case 861, 862, 863, 894, 893, 895, 733, 732, 700, 701 -> SNOW;
            case 957, 924, 922, 959, 923 -> RIM;
            case 989, 956, 954, 991, 955 -> ROCK;
            case 988, 986, 987, 1023 -> FOOT;
            case 602 -> STAIR;
            default -> VOID;
        };
    }

    static boolean pine(int local) {
        return local == 665 || local == 666 || local == 697 || local == 698;
    }

    boolean snowForest(long gid) {
        return gid != 0 && m.set(gid).name().contains("SnowForest");
    }

    /** The layers the ground's picture is made of, the undermost first. */
    static final String[] LAYERS = {L1, L2, L3, L4, L5, L8};

    /** Whether a layer's tile is part of the ground's picture (0: none there). */
    private boolean inGround(String layer, long g) {
        if (g == 0) {
            return false;
        }
        String set = m.set(g).name();
        int local = (int) (g - m.set(g).first());
        return layer.equals(L1) || layer.equals(L2) || set.contains("SnowForest") && !pine(local) || set.contains("general_use");
    }

    /** A layer's tile there if it is one of the snow forest's of that class, or 0. */
    private long classed(String layer, int x, int y, int... classes) {
        long g = m.gid(layer, x, y);
        if (snowForest(g)) {
            int c = classOf((int) (g - m.set(g).first()));
            for (int k : classes) {
                if (c == k) {
                    return g;
                }
            }
        }
        return 0;
    }

    private Img ground() {
        Img out = new Img(w * 32, h * 32);
        out.sx = 0;
        out.sy = 0;
        for (String layer : LAYERS) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    long g = m.gid(layer, x, y);
                    if (inGround(layer, g)) {
                        out.blit(m.tile(g), x * 32, y * 32);
                    }
                }
            }
        }
        return out;
    }

    /** A tile of the ground's picture drawn again (the model's own), and where it is no longer OMORI's noted. */
    private void redraw(int x, int y, Img tile) {
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 32; i++) {
                int at = (y * 32 + j) * ground.w + x * 32 + i;
                if (ground.p[at] != tile.p[j * 32 + i]) {
                    ground.p[at] = tile.p[j * 32 + i];
                    altered[at] = true;
                }
            }
        }
    }

    // ---------------------------------------------------------------- a flat drawing of round cliffs, put right

    /*
     * OMORI draws each cliff as a round tower: its end columns stand a row further back, its foot curves up at its two
     * ends, and its tiles are see-through there, the lower terrace's snow showing; the snow on its top ends in an edge
     * (scallops, an outline, nothing beyond) wherever the drawing has something else beside it, a face too. Here a cliff
     * is a sheer flat face and its top a flat floor that goes on over the rows where the face is drawn: so the snow's
     * edges are drawn again from where the model's floor really ends (snowEdges), and a face is drawn over its own rock
     * and not over the ground OMORI lays under it (faceStrip). The user's word (2026-12-06), on seeing dark slivers lying
     * on the snow and white corners at the cliffs' feet: where a texture stands for something round and lets the ground
     * show, the part of it that is plain goes on there instead.
     */

    static final int PLAIN = 0, EDGE_N = 1, EDGE_W = 2, EDGE_E = 3, CORNER_NW = 4, CORNER_NE = 5, NOOK_NW = 6, NOOK_NE = 7, OTHER = 8;

    /** What each quarter (north-west, north-east, south-west, south-east) of one of OMORI's snow tiles shows. */
    static int[] quarters(int local) {
        return switch (local) {
            case 894 -> new int[]{PLAIN, PLAIN, PLAIN, PLAIN};
            case 862 -> new int[]{EDGE_N, EDGE_N, PLAIN, PLAIN};
            case 861 -> new int[]{CORNER_NW, EDGE_N, EDGE_W, PLAIN};
            case 863 -> new int[]{EDGE_N, CORNER_NE, PLAIN, EDGE_E};
            case 893 -> new int[]{EDGE_W, PLAIN, EDGE_W, PLAIN};
            case 895 -> new int[]{PLAIN, EDGE_E, PLAIN, EDGE_E};
            case 700 -> new int[]{NOOK_NW, PLAIN, PLAIN, PLAIN};
            case 701 -> new int[]{PLAIN, NOOK_NE, PLAIN, PLAIN};
            // (The snow beside a cliff's end column: a west / an east edge with a deeper shade to it.)
            case 732 -> new int[]{EDGE_W, PLAIN, EDGE_W, PLAIN};
            case 733 -> new int[]{PLAIN, EDGE_E, PLAIN, EDGE_E};
            default -> new int[]{OTHER, OTHER, OTHER, OTHER};
        };
    }

    /** The tile whose quarter q shows that kind. */
    static int tileOf(int kind) {
        return switch (kind) {
            case EDGE_N -> 862;
            case EDGE_W -> 893;
            case EDGE_E -> 895;
            case CORNER_NW -> 861;
            case CORNER_NE -> 863;
            case NOOK_NW -> 700;
            case NOOK_NE -> 701;
            default -> 894;
        };
    }

    /** Whether the ground there is lower than `than` (or none): the floor ends on that side. */
    private boolean lower(int x, int y, double than) {
        return !(low(x, y) >= than);
    }

    /**
     * What each quarter of a snow tile of the model's floor must show: an edge only where the floor ends. (The bit in a
     * corner the floor turns round: only where the floor goes on, level, on both sides of it. Against a wall there, the
     * neighbour's edge ends at the wall and nothing is owed in this tile.)
     */
    private int[] wanted(int x, int y) {
        double t = top[x][y];
        boolean n = lower(x, y - 1, t), w = lower(x - 1, y, t), e = lower(x + 1, y, t);
        boolean on = low(x, y - 1) == t, ow = low(x - 1, y) == t, oe = low(x + 1, y) == t;
        return new int[]{
                n && w ? CORNER_NW : n ? EDGE_N : w ? EDGE_W : on && ow && lower(x - 1, y - 1, t) ? NOOK_NW : PLAIN,
                n && e ? CORNER_NE : n ? EDGE_N : e ? EDGE_E : on && oe && lower(x + 1, y - 1, t) ? NOOK_NE : PLAIN,
                w ? EDGE_W : PLAIN, e ? EDGE_E : PLAIN};
    }

    static final String[] KINDS = {"plain", "N", "W", "E", "NW", "NE", "nook NW", "nook NE", "other"};

    /** The snow tiles whose edges were drawn again, each "x,y tile: quarter was -> is ..." (to read them over). */
    final List<String> edged = new ArrayList<>();

    /**
     * The snow tiles' edges as the model's floor has them: each quarter of a snow tile that shows an edge where the
     * floor goes on (under a higher terrace's face, beside a top gone on over its face), or none where it ends, is
     * drawn with the quarter of OMORI's tile that fits. The rest of the tile, and what lies over and under it, as drawn.
     */
    private void snowEdges() {
        int changed = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (cls[x][y] != SNOW) {
                    continue;
                }
                int[] want = wanted(x, y);
                Img tile = new Img(32, 32);
                boolean redrawn = false;
                for (String layer : LAYERS) {
                    long g = m.gid(layer, x, y);
                    if (!inGround(layer, g)) {
                        continue;
                    }
                    Img part = m.tile(g);
                    if (classed(layer, x, y, SNOW) != 0) {
                        int local = (int) (g - m.set(g).first());
                        int[] has = quarters(local);
                        boolean plain = want[0] == PLAIN && want[1] == PLAIN && want[2] == PLAIN && want[3] == PLAIN;
                        // (An edge tile's own snow is a hair darker than the plain tile's: a quarter of it made plain
                        // takes its own; a tile with no edge left is the plain tile.)
                        int own = common(part);
                        part = part.copy();
                        StringBuilder said = new StringBuilder(x + "," + y + " " + local + ":");
                        for (int q = 0; q < 4; q++) {
                            if (has[q] != want[q]) {
                                Img from = m.tile("SnowForest", tileOf(want[q]));
                                for (int j = 0; j < 16; j++) {
                                    for (int i = 0; i < 16; i++) {
                                        part.set(q % 2 * 16 + i, q / 2 * 16 + j, want[q] == PLAIN && !plain ? own : from.get(q % 2 * 16 + i, q / 2 * 16 + j));
                                    }
                                }
                                redrawn = true;
                                said.append(' ').append(new String[]{"nw", "ne", "sw", "se"}[q]).append(' ').append(KINDS[has[q]]).append(" -> ").append(KINDS[want[q]]);
                            }
                        }
                        if (said.charAt(said.length() - 1) != ':') {
                            edged.add(said.toString());
                            if (plain) {
                                part = m.tile("SnowForest", 894);
                            }
                        }
                    }
                    tile.blit(part, 0, 0);
                }
                if (redrawn) {
                    redraw(x, y, tile);
                    changed++;
                }
            }
        }
        System.out.println(changed + " snow tiles' edges drawn as the floor ends" + (Boolean.getBoolean("edges") ? ":" : " (-Dedges=true lists them)"));
        if (Boolean.getBoolean("edges")) {
            edged.forEach(line -> System.out.println("  " + line));
        }
    }

    /** The colour most of a picture is of (of what is not see-through in it). */
    static int common(Img img) {
        Map<Integer, Integer> count = new HashMap<>();
        int best = 0, most = 0;
        for (int c : img.p) {
            if ((c >>> 24) >= 128) {
                int n = count.merge(c, 1, Integer::sum);
                if (n > most) {
                    most = n;
                    best = c;
                }
            }
        }
        return best;
    }

    /** A face's own plain rock in a column (its rows y0..y1): the rock tile drawn in it, or the one its rim or foot goes with. */
    private Img rockOf(int x, int y0, int y1) {
        int kind = 955;
        for (int y = y1; y >= y0; y--) {
            for (String layer : LAYERS) {
                long g = classed(layer, x, y, ROCK, RIM, FOOT);
                if (g == 0) {
                    continue;
                }
                int local = (int) (g - m.set(g).first());
                if (classOf(local) == ROCK) {
                    return m.tile(g);
                }
                kind = switch (local) {
                    case 957, 986 -> 989;
                    case 959, 988 -> 991;
                    case 922 -> 954;
                    case 924 -> 956;
                    default -> kind;
                };
            }
        }
        return m.tile("SnowForest", kind);
    }

    /**
     * A face's picture (a column of it: the rows y0..y1 of the map's) for the model: as OMORI draws it, but for the
     * lower terrace's snow that OMORI lays under it (seen round the foot's curve and beside the face's ends), which is
     * its own rock over again here; and its foot's curve stands on that rock all along.
     */
    private Img faceStrip(int x, int y0, int y1) {
        // (An inner end's rock has a line of see-through dots down its side: black there, as OMORI lays under it.)
        boolean plain = inner(x, y0, y1);
        Img rock = (plain ? m.tile("SnowForest", 955) : rockOf(x, y0, y1)).onto(0);
        for (int y = y0; y <= y1; y++) {
            Img tile = new Img(32, 32);
            boolean face = false;
            for (String layer : LAYERS) {
                long g = m.gid(layer, x, y);
                if (!inGround(layer, g)) {
                    continue;
                }
                if (classed(layer, x, y, SNOW) != 0) {
                    // (The lower terrace's snow under the face: its rock there. Snow over the face: not the face's.)
                    if (!face) {
                        tile.blit(rock, 0, 0);
                    }
                    continue;
                }
                if (m.set(g).name().contains("general_use")) {
                    // (The dark OMORI lets a round cliff's end sink into: the model's face is flat and stands on snow.)
                    continue;
                }
                if (classed(layer, x, y, FOOT) != 0) {
                    // (A foot's curve stands on its rock whatever OMORI lays under it, the dark too.)
                    tile.blit(rock, 0, 0);
                }
                tile.blit(plain && snowForest(g) ? m.tile("SnowForest", plainOf((int) (g - m.set(g).first()))) : m.tile(g), 0, 0);
                face |= classed(layer, x, y, ROCK, RIM, FOOT) != 0;
            }
            redraw(x, y, tile);
        }
        return ground.sub(x * 32, y0 * 32, 32, (y1 - y0 + 1) * 32);
    }

    /** An end's tile as the middle of a face has it. */
    static int plainOf(int local) {
        return switch (local) {
            case 922, 924, 957, 959 -> 923;
            case 954, 956, 989, 991 -> 955;
            default -> local;
        };
    }

    /**
     * Whether a face's column is drawn as the end of a round cliff's front (its rim turning down, its rock dark at the
     * side) though the face goes on beside it: OMORI draws a round cliff's last column a row further back, as round a
     * tower; the model's face is flat, so there that column is the middle of a face.
     */
    private boolean inner(int x, int y0, int y1) {
        int side = 0;
        for (int y = y0; y <= y1 && side == 0; y++) {
            for (String layer : LAYERS) {
                long g = classed(layer, x, y, ROCK, RIM);
                int local = g == 0 ? 0 : (int) (g - m.set(g).first());
                side = local == 922 || local == 954 ? -1 : local == 924 || local == 956 ? 1 : side;
            }
        }
        int nx = x + side;
        return side != 0 && nx >= 0 && nx < w && face[nx][y1] != null && face[nx][y1][1] == y1 && top[nx][y1] == top[x][y1];
    }

    int cls(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? VOID : cls[x][y];
    }

    /** The ground's height at a tile's quarter row (4 a tile, 0 its northmost): NaN none. */
    double g(int x, int s) {
        if (x < 0 || x >= w || s < 0 || s >= h * 4) {
            return Double.NaN;
        }
        int y = s / 4;
        return cls[x][y] == STAIR ? top[x][y] - 0.5 * (s % 4) : top[x][y];
    }

    /** Where a tile's ground is lowest. */
    double low(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? Double.NaN : cls[x][y] == STAIR ? top[x][y] - 1.5 : top[x][y];
    }

    boolean walkable(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && m.coll(x, y) != 0;
    }

    // ---------------------------------------------------------------- the heights

    void heights() {
        for (double[] col : top) {
            Arrays.fill(col, Double.NaN);
        }
        TreeMap<Integer, Integer> unknown = new TreeMap<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                long g2 = m.gid(L2, x, y), g4 = m.gid(L4, x, y);
                int c = snowForest(g2) ? classOf(m.local(L2, x, y)) : VOID;
                if (g2 != 0 && c == VOID) {
                    unknown.merge(m.local(L2, x, y), 1, Integer::sum);
                }
                int over = snowForest(g4) ? classOf(m.local(L4, x, y)) : VOID;
                if (over == FOOT || over == RIM || over == ROCK) {
                    c = over;
                }
                // (A face's foot drawn a layer higher, over the lower terrace's snow: the same foot, the face's last row.)
                if (c == SNOW && snowForest(m.gid(L3, x, y)) && classOf(m.local(L3, x, y)) == FOOT) {
                    c = FOOT;
                }
                cls[x][y] = c;
            }
        }
        if (!unknown.isEmpty()) {
            notes.add("tiles of " + L2 + " not read: " + unknown);
        }
        // The terraces: snow that touches snow.
        int[][] terrace = new int[w][h];
        int count = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (cls[x][y] != SNOW || terrace[x][y] != 0) {
                    continue;
                }
                count++;
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                queue.add(new int[]{x, y});
                terrace[x][y] = count;
                while (!queue.isEmpty()) {
                    int[] c = queue.poll();
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int nx = c[0] + d[0], ny = c[1] + d[1];
                        if (cls(nx, ny) == SNOW && terrace[nx][ny] == 0) {
                            terrace[nx][ny] = count;
                            queue.add(new int[]{nx, ny});
                        }
                    }
                }
            }
        }
        // The flights of steps between them: two blocks up a row.
        double[] height = new double[count + 1];
        Arrays.fill(height, Double.NaN);
        List<int[]> flights = new ArrayList<>();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                if (cls[x][y] != STAIR || cls(x, y - 1) == STAIR) {
                    continue;
                }
                int b = y;
                while (cls(x, b + 1) == STAIR) {
                    b++;
                }
                if (cls(x, y - 1) != SNOW || cls(x, b + 1) != SNOW) {
                    notes.add("steps at " + x + "," + y + ".." + b + " not between two terraces");
                    continue;
                }
                flights.add(new int[]{x, y, b, terrace[x][y - 1], terrace[x][b + 1]});
            }
        }
        int lowest = terrace[18][73];
        height[lowest] = 0;
        for (boolean more = true; more; ) {
            more = false;
            for (int[] f : flights) {
                double rise = 2 * (f[2] - f[1] + 1);
                if (!Double.isNaN(height[f[4]]) && Double.isNaN(height[f[3]])) {
                    height[f[3]] = height[f[4]] + rise;
                    more = true;
                } else if (!Double.isNaN(height[f[3]]) && Double.isNaN(height[f[4]])) {
                    height[f[4]] = height[f[3]] - rise;
                    more = true;
                } else if (!Double.isNaN(height[f[3]]) && height[f[3]] != height[f[4]] + rise) {
                    notes.add("steps at " + f[0] + "," + f[1] + ".." + f[2] + " do not agree with the others: " + height[f[3]] + " over " + height[f[4]]);
                }
            }
        }
        StringBuilder sb = new StringBuilder("terraces:");
        for (int t = 1; t <= count; t++) {
            sb.append(' ').append(t).append('=').append(height[t]);
            if (Double.isNaN(height[t])) {
                notes.add("terrace " + t + " reached by no steps");
            }
        }
        System.out.println(sb);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (cls[x][y] == SNOW) {
                    top[x][y] = height[terrace[x][y]];
                }
            }
        }
        for (int[] f : flights) {
            for (int y = f[1]; y <= f[2]; y++) {
                top[f[0]][y] = height[f[3]] - 2 * (y - f[1]);
            }
        }
        // The faces: rock under snow. On a lower terrace: the upper one's top goes on over them. On nothing: a drop.
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                if (!rocky(x, y) || rocky(x, y - 1)) {
                    continue;
                }
                int b = y;
                while (rocky(x, b + 1)) {
                    b++;
                }
                if (cls(x, y - 1) != SNOW) {
                    notes.add("rock at " + x + "," + y + ".." + b + " under no snow");
                    continue;
                }
                double upper = top[x][y - 1];
                if (cls(x, b + 1) == SNOW && top[x][b + 1] < upper) {
                    for (int r = y; r <= b; r++) {
                        cls[x][r] = OVER;
                        top[x][r] = upper;
                        face[x][r] = new int[]{y, b};
                    }
                } else {
                    if (cls(x, b + 1) != VOID) {
                        notes.add("rock at " + x + "," + y + ".." + b + " ends on " + cls(x, b + 1));
                    }
                    drop[x][y - 1] = new int[]{y, b};
                    for (int r = y; r <= b; r++) {
                        cls[x][r] = VOID;
                    }
                }
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (walkable(x, y) && Double.isNaN(top[x][y])) {
                    notes.add("OMORI walks on " + x + "," + y + " but nothing is there");
                }
            }
        }
        snowEdges();
    }

    private boolean rocky(int x, int y) {
        int c = cls(x, y);
        return c == RIM || c == ROCK || c == FOOT;
    }

    /** The heights as a grid of letters (to read them): a digit / letter a terrace, ^ steps, : a top gone on over its face. */
    String grid() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            sb.append(String.format("%3d  ", y));
            for (int x = 0; x < w; x++) {
                sb.append(switch (cls[x][y]) {
                    case SNOW -> (char) ('0' + (int) (top[x][y] / 2) % 75);
                    case STAIR -> '^';
                    case OVER -> ':';
                    default -> drop(x, y) ? '!' : ' ';
                });
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private boolean drop(int x, int y) {
        return false;
    }

    // ---------------------------------------------------------------- the ground and its sides

    void terrain() {
        tops();
        southFaces();
        northFaces();
        sideFaces();
        solids();
    }

    private void tops() {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                switch (cls[x][y]) {
                    case SNOW -> mesh.floorHere(ground.sub(x * 32, y * 32, 32, 32).onto(0), top[x][y]);
                    case OVER -> {
                        boolean left = !(low(x - 1, y) >= top[x][y]), right = !(low(x + 1, y) >= top[x][y]);
                        Img tile = !left && !right ? snow : left && !right ? snowLeft : right && !left ? snowRight
                                : new Img(32, 32).blit(snowLeft.sub(0, 0, 16, 32), 0, 0).blit(snowRight.sub(16, 0, 16, 32), 16, 0);
                        mesh.floor(tile, 2 * x, 2 * y, top[x][y]);
                    }
                    case STAIR -> {
                        for (int k = 0; k < 4; k++) {
                            mesh.floor(tread, 2 * x, 2 * y + 0.5 * k, top[x][y] - 0.5 * k);
                        }
                        used(x * 32, y * 32, 32, 32);
                    }
                    default -> {
                    }
                }
            }
        }
    }

    private void used(int px, int py, int pw, int ph) {
        for (int j = py; j < py + ph; j++) {
            for (int i = px; i < px + pw; i++) {
                if (i >= 0 && j >= 0 && i < w * 32 && j < h * 32) {
                    mesh.used[j * w * 32 + i]++;
                }
            }
        }
    }

    /** What faces south: the steps' risers, the terraces' faces as drawn, the rock that goes down into the dark. */
    private void southFaces() {
        mesh.shade = 1;
        for (int x = 0; x < w; x++) {
            for (int s = 0; s < h * 4; s++) {
                double a = g(x, s), b = g(x, s + 1);
                if (Double.isNaN(a) || a <= b) {
                    continue;
                }
                int y = s / 4;
                double z = (s + 1) * 0.5;
                if (cls[x][y] == STAIR) {
                    mesh.south(riser, 2 * x, z, a);
                    if (a - b != 0.5) {
                        notes.add("a step at " + x + "," + y + " of " + (a - b));
                    }
                } else if (!Double.isNaN(b) && face[x][y] != null) {
                    int[] rows = face[x][y];
                    Img strip = faceStrip(x, rows[0], rows[1]);
                    int tall = Mesh.px(a - b), above = Math.min(tall, strip.h) - 32;
                    if (above > 0) {
                        mesh.south(strip.sub(0, 0, 32, above).onto(0), 2 * x, z, a);
                    }
                    int gap = tall - 32 - Math.max(0, above);
                    if (gap > 0) {
                        // (Taller than drawn: its rock again.)
                        mesh.south(strip.sub(0, Math.max(0, strip.h - 64), 32, 32).onto(0).loose().tile(32, gap), 2 * x, z, a - Math.max(0, above) * Mesh.PX);
                    }
                    Img foot = strip.sub(0, strip.h - 32, 32, 32).onto(0);
                    mesh.south(tall >= 32 ? foot : foot.sub(0, 32 - tall, 32, tall), 2 * x, z, b + Math.min(32, tall) * Mesh.PX);
                } else if (Double.isNaN(b) && drop[x][y] != null) {
                    int[] rows = drop[x][y];
                    Img strip = ground.sub(x * 32, rows[0] * 32, 32, (Math.min(h - 1, rows[1]) - rows[0] + 1) * 32).onto(0);
                    mesh.south(strip, 2 * x, z, a);
                    double under = a - strip.h * Mesh.PX;
                    Img last = strip.sub(0, strip.h - 32, 32, 32).loose();
                    if (light(last.sub(0, 24, 32, 8)) > 10) {
                        mesh.south(fade(last.sub(0, 16, 32, 16).tile(32, FADE_PX)), 2 * x, z, under);
                        under -= FADE_PX * Mesh.PX;
                    }
                    dark(2 * x, z, 2 * x + 2, z, under);
                } else {
                    // (Made up: no rock is drawn under this edge.)
                    made(x * 32, 32, 0, new int[]{0, 32}, new double[]{Double.isNaN(b) ? Double.NaN : b}, a, 2 * x, z, 0);
                }
            }
        }
    }

    static double light(Img img) {
        long sum = 0;
        for (int c : img.p) {
            sum += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
        }
        return sum / 3.0 / img.p.length;
    }

    /** A picture going dark downwards, in bands of 8 px. */
    static Img fade(Img img) {
        Img o = img.copy();
        for (int y = 0; y < o.h; y++) {
            float f = 1 - (float) (y / 8 + 1) / (o.h / 8 + 1);
            for (int x = 0; x < o.w; x++) {
                int c = o.p[y * o.w + x];
                o.p[y * o.w + x] = 0xFF000000 | Math.round((c >> 16 & 255) * f) << 16 | Math.round((c >> 8 & 255) * f) << 8 | Math.round((c & 255) * f);
            }
        }
        return o;
    }

    /** Black, from a line on the ground (x0, z0)-(x1, z1) at height top down to the bottom of everything. */
    private void dark(double x0, double z0, double x1, double z1, double top) {
        if (top <= BASE) {
            return;
        }
        float was = mesh.shade;
        mesh.shade = 1;
        mesh.quad(black, Mesh.v(x0, top, z0), Mesh.v(x0, BASE, z0), Mesh.v(x1, BASE, z1), Mesh.v(x1, top, z1), 1, 1, 31, 31);
        mesh.shade = was;
    }

    /**
     * A made-up side of the mountain (none is drawn: OMORI shows only what faces south): rock with the snowy rim along
     * its top, its ends darker as the drawn faces' are; where it has nothing at its foot it goes dark. Its picture is
     * `wide` px long; `cuts` are where its foot changes (px along it), `feet` each stretch's foot (NaN: nothing).
     * way: 0 facing south (x0 its west end, at z0), 1 north (x0 its east end), 2 west (z0 its north end, at x0), 3 east
     * (z0 its south end).
     */
    private void made(int phase, int wide, int unused, int[] cuts, double[] feet, double top, double x0, double z0, int way) {
        int tall = 0;
        for (double f : feet) {
            tall = Math.max(tall, Double.isNaN(f) ? ROCK_PX + FADE_PX : Mesh.px(top - f));
        }
        tall = (tall + 31) / 32 * 32;
        Img wall = new Img(wide, tall);
        for (int ty = 0; ty < tall; ty += 32) {
            for (int tx = 0; tx < wide; tx += 32) {
                boolean first = tx == 0, last = tx + 32 >= wide;
                Img tile = ty == 0 ? (first ? rimLeft : last ? rimRight : rim) : first ? rockLeft : last ? rockRight : rock;
                if (wide <= 32) {
                    tile = new Img(32, 32).blit((ty == 0 ? rimLeft : rockLeft).sub(0, 0, 16, 32), 0, 0).blit((ty == 0 ? rimRight : rockRight).sub(16, 0, 16, 32), 16, 0);
                } else if (last && wide % 32 != 0) {
                    // (Its last tile cut short: its right end kept.)
                    tile = tile.sub(32 - wide % 32, 0, 32, 32);
                }
                wall.blit(tile, tx, ty);
            }
        }
        Img dim = wall.copy();
        if (tall >= ROCK_PX + FADE_PX) {
            dim.blit(fade(wall.sub(0, ROCK_PX, wide, FADE_PX)), 0, ROCK_PX);
        }
        float was = mesh.shade;
        mesh.shade = way == 0 ? 1 : way == 1 ? 0.7F : 0.82F;
        for (int k = 0; k + 1 < cuts.length; k++) {
            int u0 = cuts[k], u1 = cuts[k + 1];
            boolean none = Double.isNaN(feet[k]);
            int rows = none ? ROCK_PX + FADE_PX : Mesh.px(top - feet[k]);
            if (rows <= 0) {
                continue;
            }
            double along0 = u0 * Mesh.PX, along1 = u1 * Mesh.PX;
            double[] o, du, dv = Mesh.v(0, -Mesh.PX, 0);
            double ax, az, bx, bz;
            switch (way) {
                case 0 -> {
                    o = Mesh.v(x0 + along0, top, z0);
                    du = Mesh.v(Mesh.PX, 0, 0);
                    ax = x0 + along0;
                    bx = x0 + along1;
                    az = bz = z0;
                }
                case 1 -> {
                    o = Mesh.v(x0 - along0, top, z0);
                    du = Mesh.v(-Mesh.PX, 0, 0);
                    ax = x0 - along0;
                    bx = x0 - along1;
                    az = bz = z0;
                }
                case 2 -> {
                    o = Mesh.v(x0, top, z0 + along0);
                    du = Mesh.v(0, 0, Mesh.PX);
                    az = z0 + along0;
                    bz = z0 + along1;
                    ax = bx = x0;
                }
                default -> {
                    o = Mesh.v(x0, top, z0 - along0);
                    du = Mesh.v(0, 0, -Mesh.PX);
                    az = z0 - along0;
                    bz = z0 - along1;
                    ax = bx = x0;
                }
            }
            part(none ? dim : wall, u0, 0, u1 - u0, rows, o, du, dv);
            if (none) {
                dark(ax, az, bx, bz, top - rows * Mesh.PX);
            }
        }
        mesh.shade = was;
    }

    /**
     * A part of a picture ((u0, v0), w x h px) laid with its top left at o, cut along the picture's own 32 px grid: what
     * repeats in it is kept once.
     */
    void part(Img img, int u0, int v0, int pw, int ph, double[] o, double[] du, double[] dv) {
        for (int cy = v0 / 32; cy * 32 < v0 + ph; cy++) {
            for (int cx = u0 / 32; cx * 32 < u0 + pw; cx++) {
                int a0 = Math.max(u0, cx * 32), a1 = Math.min(u0 + pw, cx * 32 + 32), b0 = Math.max(v0, cy * 32), b1 = Math.min(v0 + ph, cy * 32 + 32);
                Img cell = img.sub(cx * 32, cy * 32, 32, 32).loose();
                if (a1 <= a0 || b1 <= b0 || cell.blank()) {
                    continue;
                }
                mesh.quad(cell, at(o, du, dv, a0 - u0, b0 - v0), at(o, du, dv, a0 - u0, b1 - v0), at(o, du, dv, a1 - u0, b1 - v0), at(o, du, dv, a1 - u0, b0 - v0),
                        a0 - cx * 32, b0 - cy * 32, a1 - cx * 32, b1 - cy * 32);
            }
        }
    }

    static double[] at(double[] o, double[] du, double[] dv, double s, double t) {
        return new double[]{o[0] + du[0] * s + dv[0] * t, o[1] + du[1] * s + dv[1] * t, o[2] + du[2] * s + dv[2] * t};
    }

    /** What faces north (never drawn by OMORI): made up. */
    private void northFaces() {
        for (int s = -1; s < h * 4 - 1; s++) {
            for (int x = 0; x < w; ) {
                double a = g(x, s), b = g(x, s + 1);
                if (Double.isNaN(b) || b <= a) {
                    x++;
                    continue;
                }
                // (A stretch of one height.)
                int end = x;
                while (end + 1 < w && g(end + 1, s + 1) == b && !(g(end + 1, s) >= b)) {
                    end++;
                }
                List<Integer> cuts = new ArrayList<>();
                List<Double> feet = new ArrayList<>();
                // (Seen from the north, its left is east.)
                for (int k = end; k >= x; k--) {
                    double foot = g(k, s);
                    if (feet.isEmpty() || !same(feet.get(feet.size() - 1), foot)) {
                        cuts.add((end - k) * 32);
                        feet.add(foot);
                    }
                }
                cuts.add((end - x + 1) * 32);
                made(0, (end - x + 1) * 32, 0, cuts.stream().mapToInt(i -> i).toArray(), feet.stream().mapToDouble(d -> d).toArray(), b, 2 * (end + 1), (s + 1) * 0.5, 1);
                x = end + 1;
            }
        }
    }

    static boolean same(double a, double b) {
        return a == b || Double.isNaN(a) && Double.isNaN(b);
    }

    /** What faces east or west (never drawn either): made up. */
    private void sideFaces() {
        for (int x = -1; x < w; x++) {
            for (int east = 0; east < 2; east++) {
                // (east: the left tile is the higher one, its side seen from the east.)
                int hi = east == 1 ? x : x + 1, lo = east == 1 ? x + 1 : x;
                for (int s = 0; s < h * 4; ) {
                    double a = g(hi, s), b = g(lo, s);
                    if (Double.isNaN(a) || b >= a) {
                        s++;
                        continue;
                    }
                    int end = s;
                    while (end + 1 < h * 4 && g(hi, end + 1) == a && !(g(lo, end + 1) >= a)) {
                        end++;
                    }
                    List<Integer> cuts = new ArrayList<>();
                    List<Double> feet = new ArrayList<>();
                    for (int k = 0; k <= end - s; k++) {
                        // (Seen from the east its left is south; from the west, north.)
                        double foot = g(lo, east == 1 ? end - k : s + k);
                        if (feet.isEmpty() || !same(feet.get(feet.size() - 1), foot)) {
                            cuts.add(k * 8);
                            feet.add(foot);
                        }
                    }
                    cuts.add((end - s + 1) * 8);
                    made(0, (end - s + 1) * 8, 0, cuts.stream().mapToInt(i -> i).toArray(), feet.stream().mapToDouble(d -> d).toArray(), a, 2 * (x + 1),
                            east == 1 ? (end + 1) * 0.5 : s * 0.5, east == 1 ? 3 : 2);
                    s = end + 1;
                }
            }
        }
    }

    // ---------------------------------------------------------------- what is solid

    /**
     * (What is walked on and what is in the way is the mod's own tiles' work: their heights, their steps, what OMORI does
     * not walk on, written by data(); the model only adds what tiles cannot say: ChurchOut's stoop.)
     */
    private void solids() {
    }

    // ---------------------------------------------------------------- what stands on it

    /** The pines (2 x 2 tiles): standing turned to whoever looks, as the mod's trees. */
    void pines() {
        int count = 0;
        for (String layer : new String[]{L4, L5}) {
            for (int y = 0; y + 1 < h; y++) {
                for (int x = 0; x + 1 < w; x++) {
                    if (!snowForest(m.gid(layer, x, y)) || m.local(layer, x, y) != 665) {
                        continue;
                    }
                    Img pine = new Img(64, 64);
                    for (int j = 0; j < 2; j++) {
                        for (int i = 0; i < 2; i++) {
                            long g = m.gid(layer, x + i, y + j);
                            if (g != 0 && snowForest(g) && pine((int) (g - m.set(g).first()))) {
                                pine.blit(m.tile(g), i * 32, j * 32);
                            }
                        }
                    }
                    int[] box = pine.bounds();
                    double ground = Math.max(nan(low(x, y + 1)), nan(low(x + 1, y + 1)));
                    if (box == null || ground == Double.NEGATIVE_INFINITY) {
                        notes.add("a pine at " + x + "," + y + " on nothing");
                        continue;
                    }
                    Img cut = pine.sub(0, 0, 64, box[1] + box[3]).loose();
                    pineList.add(new Object[]{cut, x, y, ground});
                    if (preview) {
                        mesh.stand(cut, 2 * (x + 1), ground, 2 * (y + 1) + 1);
                    }
                    used(x * 32, y * 32, 64, 64);
                    count++;
                }
            }
        }
        System.out.println(count + " pines");
    }

    /**
     * The picnic basket (a tile of the third layer, not the snow forest's nor the church's): standing turned to whoever
     * looks, as the pines.
     */
    void baskets() {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                long g = m.gid(L3, x, y);
                if (g == 0 || !m.set(g).name().contains("BasilDeathTrap") || g - m.set(g).first() == 0 || Double.isNaN(top[x][y])) {
                    continue;
                }
                Img img = m.tile(g);
                int[] box = img.bounds();
                if (box == null) {
                    continue;
                }
                Img cut = img.sub(0, 0, 32, box[1] + box[3]).loose();
                basketList.add(new Object[]{cut, x, y, top[x][y]});
                if (preview) {
                    mesh.stand(cut, 2 * x + 1, top[x][y], 2 * y + 1);
                }
                used(x * 32, y * 32, 32, 32);
            }
        }
        System.out.println(basketList.size() + " baskets");
    }

    /** The stone figures (a tile each): solids of square slices, as drawn. */
    void statues() {
        int count = 0;
        for (String layer : new String[]{L4, L5}) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    long g = m.gid(layer, x, y);
                    if (g == 0 || !m.set(g).name().contains("Church") || g - m.set(g).first() != 981 || Double.isNaN(top[x][y])) {
                        continue;
                    }
                    Img img = m.tile(g);
                    int[] box = img.bounds();
                    // (Slices two rows high, as the inside's figures: with four its neck and feet were lost in a block.)
                    ChurchOut.lathe(mesh, img.sub(box[0], box[1], box[2], box[3]), 2 * x + (box[0] + box[2] / 2.0) * Mesh.PX, top[x][y], 2 * y + 1.25, 2, 0.6, true);
                    used(x * 32, y * 32, 32, 32);
                    count++;
                }
            }
        }
        System.out.println(count + " statues");
    }

    static double nan(double v) {
        return Double.isNaN(v) ? Double.NEGATIVE_INFINITY : v;
    }

    // ---------------------------------------------------------------- for the mod

    /**
     * The map as the mod's tiles: OMORI's own collision on the ground as it is here; the tops gone on over their faces
     * walked on too (in OMORI they are the cliff's picture: nobody walks on a picture; here they are ground like the
     * rest of their terrace, its edge where the face stands), their edges shut; the pines its own things; the stoop
     * before the church's door a block over its tiles.
     */
    void data(Path assets, Path omori) throws IOException {
        Data d = new Data(455, w, h);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (Double.isNaN(top[x][y])) {
                    continue;
                }
                d.level[x][y] = (int) Math.round(top[x][y] / 2);
                d.kind[x][y] = cls[x][y] == STAIR ? 'r' : '.';
                d.cell[x][y] = walkable(x, y) || cls[x][y] == OVER ? '.' : 'o';
                if (Math.abs(top[x][y] / 2 - d.level[x][y]) > 1e-6) {
                    notes.add("ground at " + x + "," + y + " not a whole tile high: " + top[x][y]);
                }
            }
        }
        for (Object[] p : pineList) {
            Img img = (Img) p[0];
            int x = (int) p[1], y = (int) p[2];
            double ground = (double) p[3];
            // (It stands between its two lower tiles: counted on the one whose ground it stands on.)
            boolean right = !Double.isNaN(top[x + 1][y + 1]) && 2 * d.level[x + 1][y + 1] == ground;
            int left = right ? 32 * x : 32 * x - 1, plane = 32 * (y + 1) + 16;
            if (!right && (Double.isNaN(top[x][y + 1]) || 2 * d.level[x][y + 1] != ground)) {
                notes.add("a pine at " + x + "," + y + ": neither tile under it at its ground");
            }
            d.things.add(new int[]{d.picture(img), 0, img.w, img.h, left, plane - img.h, plane, 6, 0, 0});
        }
        for (Object[] p : basketList) {
            Img img = (Img) p[0];
            int x = (int) p[1], y = (int) p[2], plane = 32 * y + 16;
            d.things.add(new int[]{d.picture(img), 0, img.w, img.h, 32 * x, plane - img.h, plane, 6, 0, 0});
            // (Rested at, as ABBI's: the user's, 2026-12-10.)
            d.rests.add(new int[]{x, y});
        }
        // The stoop before the doors: a block over the snow; the doors themselves are met from on it.
        for (int x = 19; x <= 20; x++) {
            d.raised.add(new int[]{x, 13, 16});
            d.raised.add(new int[]{x, 12, 16});
        }
        // The doors as tall as drawn, used (gone through) anywhere up them: their frame's top down to the stoop's.
        d.doors.add(new int[]{19, 12, Math.round((ChurchOut.STOOP_TOP - ChurchOut.DOOR_TOP) / 16F)});
        d.sides(m);
        d.events(omori);
        System.out.print(d.grid());
        d.write(assets, 512);
        mesh.write(assets, 455, 2048);
        notes.addAll(d.notes);
    }

    // ---------------------------------------------------------------- looking at it

    void views(Path out) throws IOException {
        List<String> names = new ArrayList<>();
        List<java.awt.image.BufferedImage> shots = new ArrayList<>();
        // {name, tile x, tile y, yaw, pitch}: as OMORI standing there.
        Object[][] eyes = {
                {"front, from the stairs head 20,15.7", 20.0, 15.7, 180.0, -22.0}, {"front, from 20,14.6", 20.0, 14.6, 180.0, -30.0},
                {"its door, from the stoop", 20.0, 13.7, 180.0, -8.0}, {"from its south-west 14.6,14.6", 14.6, 14.6, -122.0, -22.0},
                {"from its south-east 25.4,14.6", 25.4, 14.6, 122.0, -22.0}, {"its west side, from 14.6,11.5", 14.6, 11.5, -90.0, -25.0},
                {"its east side, from 25.4,11.5", 25.4, 11.5, 90.0, -25.0}, {"statues and bushes, from 17.5,14.4", 17.5, 14.4, 180.0, 5.0},
                {"up the great stairs, from 20,31", 20.0, 31.5, 180.0, -30.0}, {"from 20,35 north", 20.0, 35.5, 180.0, -20.0},
                {"from 18,46 north", 18.0, 46.5, 180.0, -10.0}, {"from 22,54 north", 22.5, 54.5, 180.0, -10.0},
                {"from 13,62 north", 13.0, 62.5, 180.0, -10.0}, {"from 20,64 north", 20.0, 64.5, 180.0, -12.0},
                {"from 28,75 north", 28.0, 75.5, 180.0, -5.0}, {"from 20,74 north", 20.0, 74.5, 180.0, -8.0},
        };
        for (Object[] e : eyes) {
            double tx = (double) e[1], ty = (double) e[2];
            double ground = g((int) tx, (int) (ty * 4));
            names.add((String) e[0]);
            shots.add(View.look(mesh, new double[]{tx * 2, (Double.isNaN(ground) ? 0 : ground) + 1.62, ty * 2}, (double) e[3], (double) e[4], 70, 560, 350));
        }
        // {name, x, y, z, yaw, pitch, fov}: from the air.
        Object[][] air = {
                {"air: the church from the south", 40.0, 84.0, 48.0, 180.0, 22.0, 60.0}, {"air: from the south-west", 14.0, 84.0, 42.0, -128.0, 20.0, 60.0},
                {"air: from the north-east (its back)", 64.0, 86.0, 2.0, 50.0, 22.0, 60.0}, {"air: from above", 40.0, 110.0, 21.0, 180.0, 89.0, 60.0},
                {"air: the mountain from the south", 40.0, 50.0, 300.0, 180.0, 0.0, 38.0}, {"air: from the south-east", 150.0, 70.0, 240.0, 146.0, 10.0, 38.0},
                {"air: from the west", -120.0, 60.0, 80.0, -90.0, 8.0, 50.0}, {"air: from the north-west", -60.0, 100.0, -60.0, -45.0, 20.0, 45.0},
        };
        for (Object[] e : air) {
            names.add((String) e[0]);
            shots.add(View.look(mesh, new double[]{(double) e[1], (double) e[2], (double) e[3]}, (double) e[4], (double) e[5], (double) e[6], 560, 350));
        }
        View.sheet(out, 4, names, shots);
    }

    /**
     * OMORI's own picture of the map with what of it is on the model: green once, yellow more than once, red not at all,
     * blue where the model draws something else on purpose.
     */
    void coverage(Path out) throws IOException {
        Img all = m.layer(L1, L2, L3, L4, L5, L8);
        Img o = new Img(all.w, all.h);
        // (Black that is on no face of the model: the dark OMORI lays round the hill and under its cliffs. Not counted.)
        int missing = 0, dark = 0, redrawn = 0;
        for (int k = 0; k < o.p.length; k++) {
            int c = all.p[k];
            if ((c >>> 24) < 128) {
                o.p[k] = 0xFF000000;
                continue;
            }
            int grey = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
            int n = mesh.used[k];
            if (altered[k] && n > 0) {
                // (What the model draws otherwise there on purpose, snowEdges() and faceStrip(): not OMORI's picture on it.)
                redrawn++;
                o.p[k] = 0xFF000000 | grey / 3 << 16 | grey / 3 << 8 | Math.min(255, grey / 2 + 120);
                continue;
            }
            if (n == 0 && grey <= 2) {
                dark++;
                o.p[k] = 0xFF000000;
                continue;
            }
            missing += n == 0 ? 1 : 0;
            o.p[k] = n == 0 ? 0xFF000000 | Math.min(255, grey / 2 + 120) << 16 | grey / 3 << 8 | grey / 3
                    : n == 1 ? 0xFF000000 | grey / 2 << 16 | Math.min(255, grey / 2 + 90) << 8 | grey / 2
                    : 0xFF000000 | Math.min(255, grey / 2 + 110) << 16 | Math.min(255, grey / 2 + 110) << 8 | grey / 3;
        }
        System.out.println(missing + " px of OMORI's picture not on the model; " + redrawn + " px of it drawn otherwise on purpose (the snow's edges where the floor"
                + " goes on, the cliffs' feet over their own rock); " + dark + " px of black on no face of it: the dark round the hill");
        o.write(out);
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        // (With a third argument, the mod's assets/omori: its data written there, the pines left to the mod.)
        Path assets = args.length > 2 ? Path.of(args[2]) : null;
        Outside o = new Outside(Tmap.load(dl, "455"));
        o.preview = assets == null;
        o.heights();
        System.out.print(o.grid());
        o.terrain();
        o.pines();
        o.baskets();
        o.statues();
        new ChurchOut(o).build();
        System.out.println(o.mesh.quads.size() + " quads, " + o.mesh.atlas.imgs.size() + " pictures, " + o.mesh.floors.size() + " floors, " + o.mesh.walls.size() + " walls");
        if (assets != null) {
            o.data(assets, dl);
        } else {
            o.views(out.resolve("outside_views.png"));
            o.coverage(out.resolve("outside_coverage.png"));
        }
        o.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
