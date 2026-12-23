import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * RAFT (map 463, BLACK SPACE's sequence 14) as a passage with no roof (the user, 2026-12-22: "se debe entender como un pasillo
 * sin techo en el que el jugador esta rodeado por plantas y troncos que no le permiten ir hacia los lados [...] solo se
 * representa como el contorno de arbustos en el plano 2d").
 *
 * <p>How OMORI's picture is read: the wood is all that is black. Where its edge faces the viewer (north of the clearing, the
 * notches beside the path) OMORI draws it: a face of trunks (BS_BasilDeathTrap 617 and 618, four tiles tall) under a crest of
 * leaves (1020 to 1022). On its other sides only the outline of its leaves is seen from above, lying over the path. Here the
 * wood stands all round what is walked on, with that same face on every side: its trunks in relief, its crest standing up
 * over it, leaves hanging on it as OMORI hangs them (987, 991), a low hedge at its foot (924, the outline's own). The outline
 * itself is off the floor, which goes on to the wood's foot. Along the river the wood is a low hedge, the trees a tile
 * behind it, higher and higher down the path: the raft is seen over it as it comes in.
 *
 * <p>Run after Recut 463: <pre>Hedges &lt;omoriFiles&gt; &lt;assets/omori&gt; [out.png]</pre>
 */
final class Hedges {
    static final String BLACK = "BS_BasilDeathTrap", CURLED = "BS_Blackspace";
    static final int T = 32, FLOOR = 314, WATER = 289;
    static final double PX = Mesh.PX;
    /** The leaves of the wood's outline, the trunks, the curls that grow on the path. */
    static final Set<Integer> LEAVES = Set.of(886, 887, 892, 917, 918, 924, 987, 991, 1020, 1021, 1022),
            TRUNKS = Set.of(617, 618, 619, 649, 650, 651, 681, 682, 683, 713, 714, 715), CURLS = Set.of(785, 786, 817, 818);
    /** What a tile is: nothing (beyond), walked on (or a plant on it), the river, the wood. */
    static final int NONE = 0, OPEN = 1, RIVER = 2, WOOD = 3;
    /** How far a hedge comes out of the wood, px (players stop there). */
    static final int HEDGE = 7, CREST = 10;

    final Tmap m;
    final Mesh mesh;
    final int[][] is, high;
    final boolean[][] bank;

    Hedges(Tmap m, JsonArray cells) {
        this.m = m;
        mesh = new Mesh(m.w, m.h);
        is = new int[m.w][m.h];
        high = new int[m.w][m.h];
        bank = new boolean[m.w][m.h];
        for (int y = 24; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                boolean land = has(x, y, "TerrainTiles", null) || has(x, y, BLACK, LEAVES);
                char cell = cells.get(y).getAsString().charAt(x);
                if (m.local("GROUND - I", x, y) == WATER && !land) {
                    is[x][y] = RIVER;
                } else if (has(x, y, BLACK, Set.of(FLOOR)) && !has(x, y, BLACK, TRUNKS) && (cell != '#' || has(x, y, CURLED, CURLS))) {
                    is[x][y] = OPEN;
                }
            }
        }
        for (int ring = 0; ring < 2; ring++) {
            int[][] was = new int[m.w][];
            for (int x = 0; x < m.w; x++) {
                was[x] = is[x].clone();
            }
            for (int y = 24; y < m.h; y++) {
                for (int x = 0; x < m.w; x++) {
                    if (is[x][y] != NONE) {
                        continue;
                    }
                    boolean path = false, river = false, front = false;
                    for (int k = 0; k < 9; k++) {
                        int n = at(was, x + k % 3 - 1, y + k / 3 - 1);
                        path |= ring == 0 && n == OPEN;
                        river |= ring == 0 && n == RIVER;
                        front |= ring == 1 && n == WOOD && k % 3 - 1 + x >= 0 && bank[x + k % 3 - 1][y + k / 3 - 1];
                    }
                    if (!path && !river && !front) {
                        continue;
                    }
                    is[x][y] = WOOD;
                    bank[x][y] = river;
                    // The wood's height: twice a player's four times over, lower towards the river.
                    int full = 104 + 4 * (hash(x, y, 1) % 7);
                    high[x][y] = river ? 22 + 2 * (hash(x, y, 1) % 4) : front && !path ? 30 + 2 * (hash(x, y, 1) % 4) : Math.min(full, 40 + Math.max(0, y - 30) * 9);
                }
            }
        }
    }

    static int at(int[][] of, int x, int y) {
        return x < 0 || y < 0 || x >= of.length || y >= of[0].length ? NONE : of[x][y];
    }

    static int hash(int x, int y, int salt) {
        int h = x * 73856093 ^ y * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return (h ^ h >>> 15) & 0x7FFFFFFF;
    }

    /** Whether any layer lays one of those tiles there (null: any of that tileset). */
    boolean has(int x, int y, String set, Set<Integer> tiles) {
        for (String layer : m.layers.keySet()) {
            long g = Recut.skipped(m, layer) ? 0 : m.gid(layer, x, y);
            if (g != 0 && m.set(g).name().equals(set) && (tiles == null || tiles.contains((int) (g - m.set(g).first())))) {
                return true;
            }
        }
        return false;
    }

    /** A tile of the wood's face, tall px: OMORI's trunks (their plain rows gone on), black between them, its crest over them. */
    Img face(int x, int y, int side, int tall, boolean leaves) {
        int column = 617 + hash(x, y, 2 + side) % 2;
        Img trunk = new Img(T, 4 * T);
        for (int k = 0; k < 4; k++) {
            trunk.blit(m.tile(BLACK, column + k * T), 0, k * T);
        }
        int[] b = trunk.bounds();
        int foot = b[1] + b[3], plain0 = b[1] + 24, plain = b[3] - 40;
        Img out = new Img(T, tall + CREST);
        for (int r = 0; r < tall; r++) {
            // (From its foot up: its last rows, then its plain ones over and over.)
            // (There and back again: no seam where they start over.)
            int turn = Math.floorMod(r - 16, 2 * plain), row = r < 16 ? foot - 1 - r : plain0 + (turn < plain ? plain - 1 - turn : turn - plain);
            for (int i = 0; i < T; i++) {
                int c = trunk.get(i, row);
                out.set(i, tall + CREST - 1 - r, c >>> 24 < 128 ? 0xFF000000 : c | 0xFF000000);
            }
        }
        if (leaves) {
            int n = hash(x, y, 5 + side);
            if (n % 3 != 0 && tall > 70) {
                out.blit(m.tile(BLACK, n % 2 == 0 ? 987 : 991), 0, CREST + 24 + n / 7 % (tall - 70));
            }
            if (n % 5 == 0 && tall > 90) {
                out.blit(m.tile(BLACK, n % 2 == 0 ? 991 : 987), 0, CREST + 50 + n / 11 % (tall - 88));
            }
        }
        out.blit(m.tile(BLACK, 1020 + hash(x, y, 9 + side) % 3), 0, 0);
        return out;
    }

    /** A hedge's face: the outline's leaves at its top, black under them, more of them further down. */
    Img hedge(int x, int y, int side, int tall) {
        Img out = new Img(T, tall);
        for (int k = 0; k < T * tall; k++) {
            out.set(k % T, k / T, 0xFF000000);
        }
        Img leaf = m.tile(BLACK, 924);
        int[] b = leaf.bounds();
        for (int top = 0; top < tall; top += 11) {
            Img row = leaf.sub(0, b[1], T, Math.min(b[3], tall - top));
            int turn = top == 0 ? 0 : 8 + hash(x, y, 20 + side + top) % 16;
            out.blit(row, turn, top);
            out.blit(row, turn - T, top);
        }
        return out;
    }

    /** From a side's own places (px along it from its left as looked at, px out of it, px up) to the map's. */
    double[] on(int x, int y, int side, double along, double out, double up) {
        double a = along * PX, o = out * PX, x0 = 2 * x, z0 = 2 * y;
        return switch (side) {
            case 0 -> Mesh.v(x0 + a, up * PX, z0 + 2 + o);
            case 1 -> Mesh.v(x0 + 2 - a, up * PX, z0 - o);
            case 2 -> Mesh.v(x0 - o, up * PX, z0 + a);
            default -> Mesh.v(x0 + 2 + o, up * PX, z0 + 2 - a);
        };
    }

    /** A picture on a plane of that side: its left at along, so far out, its top at up; through: its left end nearest the wood, going out (1) or in (-1). */
    void put(Img img, int x, int y, int side, double along, double out, double up, int through) {
        double[] o = on(x, y, side, along, out, up), r = through == 0 ? on(x, y, side, along + 1, out, up) : on(x, y, side, along, out + through, up);
        mesh.surf(img.loose(), o, new double[]{r[0] - o[0], 0, r[2] - o[2]}, new double[]{0, -PX, 0});
    }

    static final int[][] SIDES = {{0, 1}, {0, -1}, {-1, 0}, {1, 0}};
    static final float[] LIGHT = {1, 0.8F, 0.9F, 0.9F};

    void build() {
        Img dark = Img.flat(T, T, 0xFF000000);
        for (int y = 24; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                if (is[x][y] != WOOD) {
                    continue;
                }
                int tall = high[x][y];
                mesh.shade = 1;
                Img top = dark.loose();
                top.blit(m.tile(BLACK, 1021), 0, hash(x, y, 30) % 8);
                mesh.floor(top, 2 * x, 2 * y, tall * PX);
                for (int s = 0; s < 4; s++) {
                    int nx = x + SIDES[s][0], ny = y + SIDES[s][1], next = at(is, nx, ny);
                    if (next == WOOD && high[nx][ny] >= tall) {
                        continue;
                    }
                    mesh.shade = LIGHT[s];
                    if (next != OPEN) {
                        // The river's hedge; the wood seen over something lower, or from behind.
                        put(bank[x][y] ? hedge(x, y, s, tall) : face(x, y, s, tall, true), x, y, s, 0, 0, bank[x][y] ? tall : tall + CREST, 0);
                        continue;
                    }
                    // Beside the path: its trunks in relief, four to a tile, its hedge before them.
                    Img face = face(x, y, s, tall, true);
                    for (int k = 0; k < 4; k++) {
                        int out = 2 * (hash(x * 4 + k, y, 40 + s) % 3);
                        Img strip = face.sub(8 * k, 0, 8, face.h);
                        put(strip, x, y, s, 8 * k, out, tall + CREST, 0);
                        if (out > 0) {
                            mesh.shade = LIGHT[s] * 0.7F;
                            put(face.sub(8 * k, CREST, out, tall), x, y, s, 8 * k, 0, tall, 1);
                            put(face.sub(8 * k + 8 - out, CREST, out, tall), x, y, s, 8 * k + 8, out, tall, -1);
                            mesh.shade = LIGHT[s];
                        }
                    }
                    for (int k = 0; k < 2; k++) {
                        int h = 14 + 2 * (hash(x * 2 + k, y, 50 + s) % 5), out = HEDGE - hash(x * 2 + k, y, 60 + s) % 2;
                        Img hedge = hedge(x, y, s, h);
                        put(hedge.sub(16 * k, 0, 16, h), x, y, s, 16 * k, out, h, 0);
                        mesh.shade = LIGHT[s] * 0.8F;
                        put(hedge.sub(0, 0, out, h), x, y, s, 16 * k, 0, h, 1);
                        put(hedge.sub(T - out, 0, out, h), x, y, s, 16 * k + 16, out, h, -1);
                        mesh.shade = LIGHT[s] * 0.9F;
                        // (Its top: the same leaves, from the wood out.)
                        double[] o = on(x, y, s, 16 * k, 0, h), a = on(x, y, s, 16 * k + 1, 0, h), d = on(x, y, s, 16 * k, 1, h);
                        mesh.surf(hedge.sub(16 * k, 0, 16, out).loose(), o, new double[]{a[0] - o[0], 0, a[2] - o[2]}, new double[]{d[0] - o[0], 0, d[2] - o[2]});
                        mesh.shade = LIGHT[s];
                    }
                    double[] a = on(x, y, s, 0, 0, 0), b = on(x, y, s, T, HEDGE, 0);
                    mesh.wall(Math.min(a[0], b[0]), 0, Math.min(a[2], b[2]), Math.max(a[0], b[0]), 3, Math.max(a[2], b[2]));
                }
            }
        }
    }

    /** The ground: the floor whole on to the wood's foot, without the outline of its leaves; black under the wood. */
    void ground(Path file) throws Exception {
        Img ground = Img.read(file);
        int floor = 0, under = 0;
        for (int y = 24; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                if (is[x][y] == NONE || is[x][y] == RIVER) {
                    continue;
                }
                Img cell = Img.flat(T, T, 0xFF000000);
                if (is[x][y] == OPEN) {
                    cell.blit(m.tile(BLACK, FLOOR), 0, 0);
                    floor++;
                } else {
                    under++;
                }
                for (int k = 0; k < T * T; k++) {
                    ground.set(x * T + k % T, y * T + k / T, cell.get(k % T, k / T));
                }
            }
        }
        ground.write(file);
        System.out.println("463: " + floor + " tiles of floor, " + under + " under the wood");
    }

    /** Where OMORI draws the stump on its path (map px): its picture's left and top, its foot's row, its size. */
    static final int STUMP_X = 295, STUMP_Y = 1583, STUMP_W = 79, STUMP_H = 38;

    /**
     * The stump on the path, of boxes, walked into as built (the user, 2026-12-23: "haz que el stump no siga la camara del
     * jugador y quita las cajas de colision invisibles que tenga la misma colision que su modelo"). How its picture is read (px,
     * from its left; rows from its top): rows 0 to 6 its top, cut flat, black with its rim; from row 7 down its bark, columns 18
     * to 58, dark in the middle, where it is hollow; to both sides its roots, lower and lower. Here its trunk is two boxes
     * crossed (its corners cut), its hollow is one, ten pixels deep; each root goes down in steps of two rows, as long at each
     * as it is drawn; two more behind, shorter, and one to the north, which OMORI does not see, of the same bark.
     */
    void stump(Img pic) {
        int foot = 35, top = 7, tall = foot - top;
        double x0 = STUMP_X * PX, z = (STUMP_Y + STUMP_H) * PX;
        Img front = pic.onto(0).loose();
        // (Its bark for the sides OMORI does not draw: its left part, there and back.)
        Img part = front.sub(19, top, 14, tall), bark = new Img(28, tall);
        bark.blit(part, 0, 0);
        bark.blit(part.flipX(), 14, 0);
        Img black = Img.flat(T, T, 0xFF000000);
        // Its trunk: across, and through, with the hollow left open in this one's front.
        Object[][] trunk = {{18, 0, -28, 22, tall, -4}, {54, 0, -28, 58, tall, -4}, {22, 0, -32, 54, tall, -10}, {22, 0, -10, 34, tall, 0},
                {50, 0, -10, 54, tall, 0}, {34, 19, -10, 50, tall, 0}};
        for (Object[] b : trunk) {
            int ax = (int) b[0], ay = (int) b[1], az = (int) b[2], bx = (int) b[3], by = (int) b[4], bz = (int) b[5];
            mesh.shade = 1;
            // (The one behind the hollow: nothing seen in it. North, all of its bark.)
            boolean back = az == -32;
            Img face = back ? black : front.sub(ax, foot - by, bx - ax, by - ay);
            mesh.box(x0 + ax * PX, ay * PX, z + az * PX, x0 + bx * PX, by * PX, z + bz * PX, null, face,
                    ax == 34 || !back && az == -10 ? null : bark.sub(0, tall - by, 28, by - ay), ax == 50 || ax == 34 ? null : bark.sub(0, tall - by, 28, by - ay),
                    bx == 34 || ax == 34 ? null : bark.sub(0, tall - by, 28, by - ay));
            mesh.solid(x0 + ax * PX, ay * PX, z + az * PX, x0 + bx * PX, by * PX, z + bz * PX);
        }
        // Its hollow's sides and what is over it: black.
        mesh.shade = 1;
        mesh.east(black.sub(0, 0, 10, 19), x0 + 34 * PX, z, 19 * PX);
        mesh.west(black.sub(0, 0, 10, 19), x0 + 50 * PX, z - 10 * PX, 19 * PX);
        mesh.surf(black.sub(0, 0, 16, 10), Mesh.v(x0 + 34 * PX, 19 * PX, z), Mesh.v(PX, 0, 0), Mesh.v(0, 0, -PX));
        // Its top: black, its rim's grey round it.
        Img lid = new Img(40, 32);
        int rim = pic.get(18, 5);
        for (int k = 0; k < 40 * 32; k++) {
            int x = k % 40, y = k / 40;
            if (lid(x, y)) {
                lid.set(x, y, lid(x - 1, y) && lid(x + 1, y) && lid(x, y - 1) && lid(x, y + 1) ? 0xFF000000 : rim);
            }
        }
        mesh.floor(lid, x0 + 18 * PX, z - 32 * PX, tall * PX);
        // Its roots, two rows a step.
        for (int r = 14; r < foot; r += 2) {
            int h = Math.min(2, foot - r), a = 18, b = 58;
            for (int x = 0; x < STUMP_W; x++) {
                if (pic.opaque(x, r) || h > 1 && pic.opaque(x, r + 1)) {
                    a = Math.min(a, x);
                    b = Math.max(b, x + 1);
                }
            }
            root(front, x0, z, a, 18, r, h, -14, -4, foot);
            root(front, x0, z, 58, b, r, h, -14, -4, foot);
            // (The ones behind: two thirds as long, their pictures' from their tips.)
            root(front, x0, z, 18 - (18 - a) * 2 / 3, 18, r, h, -27, -18, foot);
            root(front, x0, z, 58, 58 + (b - 58) * 2 / 3, r, h, -27, -18, foot);
        }
        for (int r = 23; r < foot; r += 2) {
            int h = Math.min(2, foot - r), out = r - 21;
            Img step = bark.sub(0, r - 14, 10, h);
            double y0 = (foot - r - h) * PX, y1 = (foot - r) * PX, z0 = z - (32 + out) * PX, z1 = z - 32 * PX;
            mesh.shade = 1;
            mesh.box(x0 + 33 * PX, y0, z0, x0 + 43 * PX, y1, z1, step.sub(0, 0, 10, 1).tile(10, out), null, step, step.tile(out, h), step.tile(out, h));
            mesh.solid(x0 + 33 * PX, y0, z0, x0 + 43 * PX, y1, z1);
        }
        mesh.shade = 1;
    }

    private static boolean lid(int x, int y) {
        return x >= 0 && y >= 0 && x < 40 && y < 32 && (x >= 4 && x < 36 || y >= 4 && y < 28);
    }

    /** A step of a root: columns a to b, rows r on, from z0 to z1 (px from the stump's front). */
    private void root(Img front, double x0, double z, int a, int b, int r, int h, int z0, int z1, int foot) {
        if (b - a < 1 || z1 - z0 < 1) {
            return;
        }
        // (Its end: the bark next to its outline.)
        Img face = front.sub(a, r, b - a, h), end = front.sub(a < 18 ? Math.min(a + 3, 17) : Math.max(b - 4, 58), r, 1, h), top = front.sub(a, r, b - a, 1).tile(b - a, z1 - z0);
        mesh.shade = 1;
        double y0 = (foot - r - h) * PX, y1 = (foot - r) * PX;
        mesh.box(x0 + a * PX, y0, z + z0 * PX, x0 + b * PX, y1, z + z1 * PX, top, face, face.flipX(), end.tile(z1 - z0, h), end.tile(z1 - z0, h));
        mesh.solid(x0 + a * PX, y0, z + z0 * PX, x0 + b * PX, y1, z + z1 * PX);
    }

    /**
     * What happens there, otherwise than OMORI's (the user, 2026-12-23: "que el jugador entre mirando al lado opuesto al que mira
     * ahora [...] quita la animacion de la barca, que ahora este la llave en vez de la barca"): OMORI comes in looking up the
     * path, the door shut behind; no raft at the landing, the BLACK KEY there. (Its ride's scene stays in sequences.json, never
     * begun: RAFT STUMP, which it goes along, keeps its place in the world, and so every map after it.)
     */
    static void story(Path assets, JsonObject map) throws Exception {
        Path file = assets.resolve("blackspace/sequences.json");
        JsonArray all = JsonParser.parseString(Files.readString(file)).getAsJsonArray();
        for (com.google.gson.JsonElement e : all) {
            JsonObject s = e.getAsJsonObject();
            if (s.get("map").getAsInt() != 463) {
                continue;
            }
            s.addProperty("dir", 8);
            s.add("door", JsonParser.parseString("[10,84]"));
            s.add("key", JsonParser.parseString("[10,30]"));
            JsonArray events = new JsonArray();
            for (com.google.gson.JsonElement event : s.getAsJsonArray("events")) {
                if (!event.getAsJsonObject().get("name").getAsString().equals("Board")) {
                    events.add(event);
                }
            }
            s.add("events", events);
        }
        Files.writeString(file, new com.google.gson.GsonBuilder().disableHtmlEscaping().create().toJson(all));
        JsonArray ways = new JsonArray();
        for (com.google.gson.JsonElement way : map.getAsJsonArray("transfers")) {
            if (!way.getAsJsonObject().get("name").getAsString().equals("Board")) {
                ways.add(way);
            }
        }
        map.add("transfers", ways);
    }

    /** The stump's picture out of the map's things, no longer one of them; the tiles it stood on walked on but for its boxes. */
    static Img stumpOut(Path assets, JsonObject json) throws Exception {
        JsonArray kept = new JsonArray();
        Img pic = null;
        for (com.google.gson.JsonElement e : json.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(4).getAsInt() == STUMP_X && t.get(5).getAsInt() == STUMP_Y) {
                pic = Img.read(assets.resolve("textures/headspace/463_things.png")).sub(t.get(0).getAsInt(), t.get(1).getAsInt(), STUMP_W, STUMP_H);
            } else {
                kept.add(t);
            }
        }
        if (pic == null) {
            throw new IllegalStateException("no stump: run Recut 463 first");
        }
        json.add("things", kept);
        JsonArray cells = json.getAsJsonArray("cells");
        cells.set(50, new com.google.gson.JsonPrimitive(cells.get(50).getAsString().replace('o', '.')));
        return pic;
    }

    public static void main(String[] args) throws Exception {
        Tmap m = Tmap.load(Path.of(args[0]), "463");
        Path assets = Path.of(args[1]);
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/463.json"))).getAsJsonObject();
        Img stump = stumpOut(assets, json);
        story(assets, json);
        Hedges h = new Hedges(m, json.getAsJsonArray("cells"));
        int alone = 0;
        for (int y = 24; y < m.h; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < m.w; x++) {
                row.append(" .~#".charAt(h.is[x][y]));
                char cell = json.getAsJsonArray("cells").get(y).getAsString().charAt(x);
                // (Everything walked on is open, and nothing open has the void beside it.)
                alone += y > 29 && cell == '.' && h.is[x][y] != OPEN ? 1 : 0;
                for (int[] s : SIDES) {
                    alone += h.is[x][y] == OPEN && at(h.is, x + s[0], y + s[1]) == NONE ? 1 : 0;
                }
            }
            System.out.printf("%3d %s%n", y, row);
        }
        System.out.println("463: " + alone + " places wrong");
        h.build();
        h.stump(stump);
        h.ground(assets.resolve("textures/headspace/463.png"));
        // The curls that grew over the outline: each over the tiles of the path it shuts, a little out of the hedge.
        int moved = 0;
        for (com.google.gson.JsonElement e : json.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            int w = t.get(2).getAsInt(), left = t.get(4).getAsInt(), row = t.get(6).getAsInt() / T, sum = 0, n = 0, off = 0;
            String cells = json.getAsJsonArray("cells").get(row).getAsString();
            for (int x = left / T; x <= (left + w - 1) / T; x++) {
                if (at(h.is, x, row) == OPEN && cells.charAt(x) == '#') {
                    sum += x * T + T / 2;
                    n++;
                    off += at(h.is, x - 1, row) == WOOD ? 5 : at(h.is, x + 1, row) == WOOD ? -5 : 0;
                }
            }
            if (t.get(8).getAsInt() == 0 && n > 0 && sum / n + off - w / 2 != left) {
                moved++;
                t.set(4, new com.google.gson.JsonPrimitive(sum / n + off - w / 2));
            }
        }
        Files.writeString(assets.resolve("headspace/463.json"), json.toString());
        System.out.println("463: " + moved + " plants out of the wood");
        h.mesh.write(assets, "463", 512);
        if (args.length > 2) {
            // (Looked at offline: the ground laid under it.)
            Img ground = Img.read(assets.resolve("textures/headspace/463.png"));
            h.mesh.shade = 1;
            h.mesh.floor(ground, 0, 0, 0);
            double[][] views = {{21, 1.62, 168, 180, 0}, {21, 1.62, 130, 180, 5}, {21, 1.62, 108, 180, 5}, {21, 1.62, 100, 90, 0}, {21, 1.62, 90, 0, 5}, {21, 1.62, 70, 200, 0},
                    {21, 9, 68, 180, 45}, {21, 2, 50, 0, 5}, {40, 30, 120, 135, 40}, {21, 2.6, 107, 180, 12}, {26, 2.6, 104, 125, 15}, {15.5, 2.6, 97, 305, 18}, {21, 6, 105, 180, 50}, {21, 2.6, 94, 0, 15}, {21, 1.62, 104, 180, 20}};
            java.util.List<String> names = new java.util.ArrayList<>();
            java.util.List<java.awt.image.BufferedImage> seen = new java.util.ArrayList<>();
            for (double[] v : views) {
                names.add(java.util.Arrays.toString(v));
                seen.add(View.look(h.mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], 70, 640, 360));
            }
            View.sheet(Path.of(args[2]), 3, names, seen);
        }
    }
}
