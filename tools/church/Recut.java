import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * BLACK SPACE's sequences cut again by OMORI's own tiles (the user's list of 2026-12-22: "hay muchisimos sprites de vallas
 * de madera y flores sin recortar, acuerdate de separar cada floor en un modelo diferente para que se mantengan tocando el
 * suelo"; "repara tambien los recortes para que la textura de abajo mantenga el patron de su textura"). tools/headspace/Hs
 * cut whatever pixels hung together: two trees that overlap came out as one, a tree under another's top as a half, a thing
 * lying on its own tile not at all, and the floor under each was guessed.
 * <p>
 * Here every kind of thing is a stamp: a rectangle of a tileset's tiles, as OMORI's mappers laid it. Wherever a layer lays
 * any of its tiles, the whole of it stands there by itself, on its own foot's row. The ground under it is what OMORI's other
 * layers lay on those tiles, so its pattern goes on. All else of the map's json (cells, ways, clouds, events) is kept, and
 * the things no stamp speaks of are kept as they were.
 *
 *     java -cp "cls;gson.jar" Recut &lt;omoriFiles&gt; &lt;omori/src/main/resources/assets/omori&gt; &lt;map&gt;
 */
public class Recut {
    static final int T = 32;
    /** How near two pixels hang together (1 for the moving grass: its blades stand close). */
    static int reach = 2;

    /** How a stamp is cut: WHOLE as drawn; SOLID, all its strokes close in filled black; CLUMPS, a thing a clump of it. */
    enum Cut {WHOLE, SOLID, CLUMPS}

    /**
     * @param set   the tileset, by its name in the map
     * @param first its top left tile, wide x tall tiles
     * @param style the mod's (HsMap.Thing); -1: turns to the camera, walked through where OMORI walks, else not
     * @param trunk half its trunk's side, px
     * @param ms    how long each of its drawings shows (0: it does not move); frames: the other drawings' first tiles
     */
    record Stamp(String set, int first, int wide, int tall, Cut cut, int style, int trunk, int ms, int... frames) {
        boolean has(String tileset, int local) {
            // (860, 863: beside the electric poles' feet in the sheet, another thing.)
            if (!set.equals(tileset) || first == 700 && (local == 860 || local == 863)) {
                return false;
            }
            int c = local % 32 - first % 32, r = local / 32 - first / 32;
            return c >= 0 && r >= 0 && c < wide && r < tall;
        }
    }

    static Stamp s(String set, int first, int wide, int tall, Cut cut, int style, int trunk) {
        return new Stamp(set, first, wide, tall, cut, style, trunk, 0);
    }

    static final String TRAP = "BS_BasilDeathTrap", BLACK = "BS_Blackspace", STAGE = "BS_Stage", TREES = "BS_Treehouse_Hallucination", ABYSS = "DW_Abyss";
    /** INCUBATION CHAMBER's far wall: falls of blood (OMORI's tile 792, moving), whole columns 16 tiles tall from the map's top. */
    static final int FALLS = 16;

    /** Each map's stamps. */
    static List<Stamp> stamps(int map) {
        return switch (map) {
            case 460 -> List.of(s(TRAP, 192, 2, 2, Cut.SOLID, 0, 8), s(TRAP, 700, 4, 6, Cut.WHOLE, 1, 24),
                    s(STAGE, 885, 2, 5, Cut.WHOLE, 0, 8), s(STAGE, 887, 2, 5, Cut.WHOLE, 0, 8), s(TRAP, 699, 1, 3, Cut.WHOLE, 1, 0));
            case 459 -> List.of(s(TREES, 6, 2, 2, Cut.WHOLE, 0, 9), s(TREES, 105, 1, 1, Cut.CLUMPS, 14, 0),
                    s(TREES, 230, 4, 1, Cut.WHOLE, 19, 16), s(BLACK, 261, 1, 1, Cut.CLUMPS, 14, 0), s(BLACK, 262, 1, 1, Cut.CLUMPS, 14, 0),
                    s(BLACK, 263, 1, 1, Cut.CLUMPS, 14, 0), s(BLACK, 192, 6, 4, Cut.WHOLE, 1, 24));
            case 508 -> List.of(s("DW_Beach", 177, 1, 1, Cut.WHOLE, -1, 4), s("DW_Beach", 178, 1, 1, Cut.WHOLE, -1, 4),
                    s("DW_Beach", 179, 1, 1, Cut.WHOLE, -1, 4), s("DW_Beach", 180, 1, 1, Cut.WHOLE, -1, 4),
                    s("DW_RAINTOWN", 454, 1, 1, Cut.WHOLE, 19, 16));
            case 505 -> List.of(s(TRAP, 675, 1, 2, Cut.WHOLE, 0, 8), s(TRAP, 676, 2, 2, Cut.WHOLE, 0, 10), s(TRAP, 699, 1, 3, Cut.WHOLE, 1, 0),
                    s(TRAP, 700, 4, 6, Cut.WHOLE, 1, 24), s(BLACK, 608, 5, 6, Cut.WHOLE, 1, 24), s(BLACK, 613, 2, 4, Cut.WHOLE, 0, 8), s(BLACK, 717, 4, 2, Cut.WHOLE, 15, 15),
                    s(BLACK, 138, 1, 4, Cut.WHOLE, 0, 11), s(BLACK, 171, 1, 3, Cut.WHOLE, 0, 13),
                    s(TRAP, 233, 1, 1, Cut.CLUMPS, 14, 0));
            case 454 -> List.of(s(TRAP, 129, 1, 1, Cut.WHOLE, -1, 8), new Stamp(BLACK, 472, 2, 3, Cut.CLUMPS, 14, 0, 600, 506));
            case 458 -> List.of(s(TRAP, 192, 2, 2, Cut.SOLID, 0, 10), s(TRAP, 231, 1, 1, Cut.CLUMPS, 14, 0), s(TRAP, 233, 1, 1, Cut.CLUMPS, 14, 0));
            // (INCUBATION CHAMBER: its bodies lie on their side as OMORI draws them and turn to whoever looks, as segment 11's do: the
            // user, 2026-12-23, "deben estar como los del 11 [...] tumbados de lado y siguen la camara del jugador"; a pixel thick, style 21.)
            case 506 -> List.of(s(ABYSS, 792, 1, 1, Cut.WHOLE, 1, 24), s(ABYSS, 953, 3, 3, Cut.WHOLE, 0, 16), new Stamp(ABYSS, 573, 1, 2, Cut.WHOLE, 0, 4, 500, 574, 575),
                    s(ABYSS, 859, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 890, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 891, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 892, 1, 1, Cut.WHOLE, 21, 0),
                    s(ABYSS, 979, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 981, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 982, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 983, 1, 1, Cut.WHOLE, 21, 0),
                    s(ABYSS, 984, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 1011, 1, 1, Cut.WHOLE, 21, 0), s(ABYSS, 1012, 1, 1, Cut.WHOLE, 21, 0));
            // (RAFT: its hanging roots are walls(); the arches over its water, half off the map, whole, what the water shows of them left on it; its stump, its curls.)
            case 463 -> List.of(s(TRAP, 442, 6, 3, Cut.WHOLE, 1, 24), s(TRAP, 26, 3, 2, Cut.WHOLE, 0, 24), s(BLACK, 785, 2, 2, Cut.WHOLE, -1, 8));
            // (Nothing to cut: only what moves of their ground.)
            case 445, 448, 464, 510 -> List.of();
            default -> throw new IllegalArgumentException("no stamps for " + map);
        };
    }

    /**
     * Tiles that are not ground though no stamp cuts them: things kept as they are cut (the spider, ELEVATOR's scaffolding,
     * its treehouse, its bed), and what OMORI's mappers left hidden under others (ELEVATOR's blue lamps under its black ones).
     */
    static Set<String> notGround(int map) {
        return switch (map) {
            case 460 -> tiles("FA_Church", "190", TRAP, "528 529 562 563 594 595 626 627 658 659 688 691 692 693 724 725 756 757 788 789 161 162 170 171 202 203", BLACK, "136");
            case 459 -> tiles(BLACK, "192 193 194 195 224 225 226 227 228 256 257 258 259 260 288 289 290 291 292 293");
            case 505 -> tiles(BLACK, "173 205 237 320 321 976 977 1008 1009",
                    "BS_Blackspace3", "423 425 426 898 899 900 930 931 932");
            case 506 -> tiles(ABYSS, "730 731 732 762 763 764 794 795 796 826 827 828 918 919 920 950 951");
            default -> Set.of();
        };
    }

    /** RAFT's hanging roots (BS_Blackspace's four tiles tall face): a wall's face, seen from the south. */
    static final Set<Integer> ROOTS = Set.of(617, 618, 619, 649, 650, 651, 681, 682, 683, 713, 714, 715);

    /** Maps whose whole ground is drawn again, not only where something was cut. */
    static final Set<Integer> WHOLE = Set.of(460, 459, 505, 463);
    /** Maps with no ground of their own (WATERMELON: its backdrop is what is under it): only the things. */
    static final Set<Integer> BARE = Set.of(458);

    /** Things Hs stood up that are the ground's: {map, left, top}: ELEVATOR's hopscotch. */
    /** How high ELEVATOR's moon hangs over the top deck, px: over the tree house's roof. */
    static final int MOON = 118;
    static final int[][] LYING = {{460, 449, 1184}};

    static Set<String> tiles(String... setThenNumbers) {
        Set<String> out = new HashSet<>();
        for (int i = 0; i < setThenNumbers.length; i += 2) {
            for (String n : setThenNumbers[i + 1].split(" ")) {
                out.add(setThenNumbers[i] + ":" + n);
            }
        }
        return out;
    }

    /** Drawings whose clumps touch: which of them each pixel is (SPIDER's three flowers: orange, green, blue). */
    static int flower(int x, int y) {
        return x >= 20 && y >= 9 ? 2 : x == 12 && y <= 11 || x > 12 && y <= 14 ? 0 : 1;
    }

    record Standing(Stamp stamp, int tx, int ty) {
    }

    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[1]);
        int id = Integer.parseInt(args[2]);
        if (id == 451) {
            table(assets);
            return;
        }
        Tmap m = Tmap.load(Path.of(args[0]), args[2]);
        List<Stamp> stamps = stamps(id);
        // Where each stands (its top left tile), over every layer; the tiles that are theirs.
        Map<String, Standing> found = new LinkedHashMap<>();
        Map<String, Set<Integer>> theirs = new TreeMap<>();
        boolean[][] claimed = new boolean[m.w][m.h];
        for (String layer : m.layers.keySet()) {
            if (skipped(m, layer)) {
                continue;
            }
            for (int y = 0; y < m.h; y++) {
                for (int x = 0; x < m.w; x++) {
                    long g = m.gid(layer, x, y);
                    if (g == 0) {
                        continue;
                    }
                    Tmap.Ts ts = m.set(g);
                    int local = (int) (g - ts.first());
                    for (Stamp s : stamps) {
                        if (s.has(ts.name(), local)) {
                            if (s.first == 792 && y >= FALLS) {
                                // (Under the floor: not seen.)
                                break;
                            }
                            int tx = x - (local % 32 - s.first % 32), ty = s.first == 792 ? 0 : y - (local / 32 - s.first / 32);
                            found.putIfAbsent(stamps.indexOf(s) + ":" + tx + "," + ty, new Standing(s, tx, ty));
                            theirs.computeIfAbsent(layer, k -> new HashSet<>()).add(y * m.w + x);
                            claimed[x][y] = true;
                            break;
                        }
                    }
                }
            }
        }
        JsonObject out = JsonParser.parseString(Files.readString(assets.resolve("headspace/" + id + ".json"))).getAsJsonObject();
        Sheet sheet = new Sheet();
        JsonArray things = new JsonArray();
        // (RAFT: its trunks are part of the wood round it, tools/church/Hedges; here only where they are.)
        int[][] face = id == 463 ? walls(m, stamps, new Sheet(), new JsonArray()) : null;
        if (!BARE.contains(id) && !stamps.isEmpty()) {
            ground(m, id, assets, theirs, claimed, face);
        }
        moving(m, id, Path.of(args[0]), assets, theirs, face);
        if (id == 464) {
            // (PLAYGROUND plays FRIENDS all the while: the user, 2026-12-22.)
            out.addProperty("bgm", "bs_friend1");
            Files.writeString(assets.resolve("headspace/464.json"), out.toString());
        }
        if (stamps.isEmpty()) {
            return;
        }

        // The things kept: those none of whose picture is on tiles now cut (their pictures taken along).
        Img old = Img.read(assets.resolve("textures/headspace/" + id + "_things.png"));
        int kept = 0, gone = 0;
        for (JsonElement e : out.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            boolean lying = java.util.Arrays.stream(LYING).anyMatch(l -> l[0] == id && l[1] == t.get(4).getAsInt() && l[2] == t.get(5).getAsInt());
            if (lying || id == 463 || covered(old, t, stamps, m, found)) {
                gone++;
                continue;
            }
            int w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
            JsonArray k = t.deepCopy();
            if (id == 460 && t.get(4).getAsInt() == 771 && t.get(5).getAsInt() == 194) {
                // The moon OMORI draws over the tree house, up and to its right (the user, 2026-12-22: "una luna que debe estar
                // en el ultimo piso como en el juego original"): standing behind the house on the top deck, so much of
                // nothing under it; turned to whoever looks (style 14), so that it is always round.
                Img moon = new Img(w, h + MOON);
                moon.blit(old.sub(t.get(0).getAsInt(), t.get(1).getAsInt(), w, h), 0, 0);
                int[] u = sheet.put(moon);
                int foot = 10 * T + 2;
                int[] now = {u[0], u[1], w, h + MOON, 771, foot + 1 - h - MOON, foot, 0, 14};
                for (int i = 0; i < now.length; i++) {
                    k.set(i, new com.google.gson.JsonPrimitive(now[i]));
                }
                things.add(k);
                kept++;
                continue;
            }
            if (id == 460 && w == T && h > 500) {
                // ELEVATOR's scaffolding: its first tile's upper half is the deck's own edge, which the deck has: under the deck
                // (a block thick), its front a hair behind the deck's edge, so that nothing of the two is on one plane (the user,
                // 2026-12-22: "hay un poco de zfighting aqui").
                k.set(1, new com.google.gson.JsonPrimitive(t.get(1).getAsInt() + 16));
                k.set(3, new com.google.gson.JsonPrimitive(h - 16));
                k.set(5, new com.google.gson.JsonPrimitive(t.get(5).getAsInt() + 16));
                k.set(6, new com.google.gson.JsonPrimitive(t.get(6).getAsInt() - 3));
                h -= 16;
            }
            if (id == 460 && t.get(4).getAsInt() == 706 && t.get(5).getAsInt() == 1124) {
                // Its bench, of boxes and sat on (style 22, HsMap.slatted; the user, 2026-12-23): the two tiles it closed open,
                // its seat's blocks what is in the way there.
                k.set(8, new com.google.gson.JsonPrimitive(22));
                JsonArray rows = out.getAsJsonArray("cells");
                StringBuilder row = new StringBuilder(rows.get(35).getAsString());
                row.setCharAt(22, '.');
                row.setCharAt(23, '.');
                rows.set(35, new com.google.gson.JsonPrimitive(row.toString()));
            }
            if (id == 506) {
                // INCUBATION CHAMBER: the falls (whole columns now) and its pools, which end where its floor begins, so that
                // what swims in them (HsMap.onWall) is as high on them as OMORI draws it.
                if (h > 500) {
                    gone++;
                    continue;
                }
                if (t.get(8).getAsInt() == 1) {
                    h = FALLS * T - t.get(5).getAsInt();
                    k.set(3, new com.google.gson.JsonPrimitive(h));
                    k.set(6, new com.google.gson.JsonPrimitive(FALLS * T + 14));
                }
            }
            for (int f = 0; f == 0 || 10 + 2 * f - 1 < t.size(); f++) {
                int at = f == 0 ? 0 : 10 + 2 * f - 2;
                if (f > 0 && at + 1 >= t.size()) {
                    break;
                }
                int[] uv = sheet.put(old.sub(k.get(at).getAsInt(), k.get(at + 1).getAsInt(), w, h));
                k.set(at, new com.google.gson.JsonPrimitive(uv[0]));
                k.set(at + 1, new com.google.gson.JsonPrimitive(uv[1]));
            }
            things.add(k);
            kept++;
        }
        Map<Stamp, Integer> count = new LinkedHashMap<>();
        for (Standing st : found.values()) {
            count.merge(st.stamp, stand(st, m, out, sheet, things), Integer::sum);
        }
        if (id == 460) {
            holes(out, assets);
        }
        Img atlas = sheet.pack();
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            for (int at = 0; at + 1 < t.size(); at = at == 0 ? 10 : at + 2) {
                int[] uv = sheet.at.get(t.get(at).getAsInt());
                t.set(at, new com.google.gson.JsonPrimitive(uv[0]));
                t.set(at + 1, new com.google.gson.JsonPrimitive(uv[1]));
            }
        }
        out.add("things", things);
        if (id == 506) {
            // (The pools' face: what OMORI puts on it is up on it.)
            JsonArray wall = new JsonArray();
            for (int v : new int[]{0, 0, m.w - 1, FALLS - 1, 33, 0}) {
                wall.add(v);
            }
            out.add("onWall", wall);
        }
        out.addProperty("atlasWidth", atlas.w);
        out.addProperty("atlasHeight", atlas.h);
        Files.writeString(assets.resolve("headspace/" + id + ".json"), out.toString());
        atlas.write(assets.resolve("textures/headspace/" + id + "_things.png"));
        StringBuilder b = new StringBuilder(id + ": " + things.size() + " things (" + kept + " kept, " + gone + " cut again); atlas " + atlas.w + " x " + atlas.h + ";");
        count.forEach((s, n) -> b.append(' ').append(s.set).append(':').append(s.first).append(" x").append(n));
        System.out.println(b);
    }

    /**
     * RAFT's hanging roots: each run of them down a column of tiles is a face standing at its foot, a block thick, with the
     * leaves over it that OMORI's layers lay on the same tiles; next to each other and as tall, one. What each tile has of
     * them: [x][y] = so many of its rows of pixels from its top: nothing is seen on the ground there (dark, as beyond).
     */
    static int[][] walls(Tmap m, List<Stamp> stamps, Sheet sheet, JsonArray things) {
        int[][] face = new int[m.w][m.h];
        int[][] run = new int[m.w][m.h];
        for (int x = 0; x < m.w; x++) {
            for (int y = 0; y < m.h; y++) {
                boolean root = false;
                for (String layer : m.layers.keySet()) {
                    long g = skipped(m, layer) ? 0 : m.gid(layer, x, y);
                    root |= g != 0 && m.set(g).name().equals(TRAP) && ROOTS.contains((int) (g - m.set(g).first()));
                }
                run[x][y] = root ? 1 + (y > 0 ? run[x][y - 1] : 0) : 0;
            }
        }
        boolean[][] done = new boolean[m.w][m.h];
        for (int y = 0; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                if (run[x][y] == 0 || done[x][y] || y + 1 < m.h && run[x][y + 1] > 0) {
                    continue;
                }
                int wide = 1, tall = run[x][y];
                while (x + wide < m.w && run[x + wide][y] == tall && (y + 1 >= m.h || run[x + wide][y + 1] == 0)) {
                    wide++;
                }
                Img img = new Img(wide * T, tall * T);
                int foot = 0;
                for (int c = 0; c < wide; c++) {
                    done[x + c][y] = true;
                    for (int r = 0; r < tall; r++) {
                        int ty = y - tall + 1 + r;
                        boolean ground = true;
                        for (String layer : m.layers.keySet()) {
                            long g = skipped(m, layer) ? 0 : m.gid(layer, x + c, ty);
                            boolean first = ground;
                            ground = false;
                            if (g == 0 || first || m.set(g).name().equals("general_use")) {
                                continue;
                            }
                            int local = (int) (g - m.set(g).first());
                            if (stamps.stream().anyMatch(s -> s.has(m.set(g).name(), local))) {
                                continue;
                            }
                            img.blit(m.tile(g), c * T, r * T);
                            if (m.set(g).name().equals(TRAP) && ROOTS.contains(local)) {
                                int[] b = m.tile(g).bounds();
                                foot = Math.max(foot, r * T + b[1] + b[3]);
                            }
                        }
                    }
                }
                int[] b = img.sub(0, 0, img.w, foot).bounds();
                for (int c = 0; c < wide; c++) {
                    for (int r = 0; r < tall; r++) {
                        face[x + c][y - tall + 1 + r] = Math.min(T, foot - r * T);
                    }
                }
                JsonArray t = new JsonArray();
                int u = sheet.put(img.sub(b[0], b[1], b[2], b[3]))[0], top = (y - tall + 1) * T;
                for (int v : new int[]{u, 0, b[2], b[3], x * T + b[0], top + b[1], top + foot - 1 - 8, 8, 20, 0}) {
                    t.add(v);
                }
                things.add(t);
            }
        }
        return face;
    }

    /**
     * What of the map's ground moves (OMORI's animated tiles: water, puddles, the sea and its shore), for the mod to draw
     * under it (client/HeadspaceWater; the same files as tools/headspace/Moving.java's): each tile's stack of layers, as
     * the ground is drawn here.
     */
    static void moving(Tmap m, int id, Path dl, Path assets, Map<String, Set<Integer>> theirs, int[][] face) throws Exception {
        Map<String, Map<Integer, int[]>> anims = new TreeMap<>();
        for (JsonElement e : JsonParser.parseString(Files.readString(dl.resolve("maps/map" + id + ".json"))).getAsJsonObject().getAsJsonArray("tilesets")) {
            String source = e.getAsJsonObject().get("source").getAsString();
            Path file = Tmap.find(dl.resolve("maps"), source);
            JsonElement tiles = file == null ? null : JsonParser.parseString(Files.readString(file)).getAsJsonObject().get("tiles");
            Map<Integer, int[]> its = new TreeMap<>();
            if (tiles != null && tiles.isJsonObject()) {
                tiles.getAsJsonObject().entrySet().forEach(t -> anim(its, Integer.parseInt(t.getKey()), t.getValue().getAsJsonObject()));
            } else if (tiles != null) {
                tiles.getAsJsonArray().forEach(t -> anim(its, t.getAsJsonObject().get("id").getAsInt(), t.getAsJsonObject()));
            }
            anims.put(source.replace(".json", ""), its);
        }
        Img ground = Img.read(assets.resolve("textures/headspace/" + id + ".png"));
        Set<String> not = notGround(id);
        List<Img> cells = new ArrayList<>();
        Map<String, Integer> cellOf = new LinkedHashMap<>(), kindOf = new LinkedHashMap<>();
        JsonArray kinds = new JsonArray(), tiles = new JsonArray();
        for (int y = 0; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                if (face != null && face[x][y] > 0) {
                    continue;
                }
                StringBuilder key = new StringBuilder();
                List<int[]> stack = new ArrayList<>();
                List<Tmap.Ts> sets = new ArrayList<>();
                boolean moves = false;
                for (String layer : m.layers.keySet()) {
                    long g = skipped(m, layer) || theirs.getOrDefault(layer, Set.of()).contains(y * m.w + x) ? 0 : m.gid(layer, x, y);
                    if (g == 0 || m.set(g).name().equals("general_use") || not.contains(m.set(g).name() + ":" + (g - m.set(g).first()))) {
                        continue;
                    }
                    int local = (int) (g - m.set(g).first());
                    int[] frames = anims.getOrDefault(m.set(g).name(), Map.of()).get(local);
                    moves |= frames != null;
                    stack.add(frames == null ? new int[]{local, 1000} : frames);
                    sets.add(m.set(g));
                    key.append(m.set(g).name()).append(':').append(local).append(' ');
                }
                if (!moves) {
                    continue;
                }
                // (Only where the ground shows it as drawn.)
                Img drawn = new Img(T, T);
                for (int k = 0; k < stack.size(); k++) {
                    drawn.blit(m.tile(sets.get(k).name(), stack.get(k)[0]), 0, 0);
                }
                int same = 0;
                for (int p = 0; p < T * T; p++) {
                    same += drawn.opaque(p % T, p / T) && drawn.get(p % T, p / T) == ground.get(x * T + p % T, y * T + p / T) ? 1 : 0;
                }
                if (same == 0) {
                    continue;
                }
                Integer kind = kindOf.get(key.toString());
                if (kind == null) {
                    kind = kindOf.size();
                    kindOf.put(key.toString(), kind);
                    JsonArray layers = new JsonArray();
                    for (int k = 0; k < stack.size(); k++) {
                        JsonArray fs = new JsonArray();
                        for (int f = 0; f < stack.get(k).length; f += 2) {
                            String name = sets.get(k).name() + ":" + stack.get(k)[f];
                            Img cell = m.tile(sets.get(k).name(), stack.get(k)[f]);
                            JsonArray one = new JsonArray();
                            one.add(cellOf.computeIfAbsent(name, n -> {
                                cells.add(cell);
                                return cells.size() - 1;
                            }));
                            one.add(stack.get(k)[f + 1]);
                            fs.add(one);
                        }
                        layers.add(fs);
                    }
                    kinds.add(layers);
                }
                JsonArray t = new JsonArray();
                t.add(x);
                t.add(y);
                t.add(kind);
                tiles.add(t);
            }
        }
        Path json = assets.resolve("headspace/" + id + "_moving.json"), png = assets.resolve("textures/headspace/" + id + "_moving.png");
        if (tiles.isEmpty()) {
            Files.deleteIfExists(json);
            Files.deleteIfExists(png);
            System.out.println(id + ": nothing of its ground moves");
            return;
        }
        JsonObject out = new JsonObject();
        out.add("kinds", kinds);
        out.add("tiles", tiles);
        Files.writeString(json, out.toString());
        Img sheet = new Img(16 * T, (cells.size() + 15) / 16 * T);
        for (int k = 0; k < cells.size(); k++) {
            sheet.blit(cells.get(k), k % 16 * T, k / 16 * T);
        }
        sheet.write(png);
        System.out.println(id + ": " + tiles.size() + " tiles of its ground move, of " + kinds.size() + " kinds");
    }

    private static void anim(Map<Integer, int[]> its, int id, JsonObject tile) {
        if (tile.has("animation")) {
            JsonArray fs = tile.getAsJsonArray("animation");
            int[] out = new int[2 * fs.size()];
            for (int f = 0; f < fs.size(); f++) {
                out[2 * f] = fs.get(f).getAsJsonObject().get("tileid").getAsInt();
                out[2 * f + 1] = fs.get(f).getAsJsonObject().get("duration").getAsInt();
            }
            its.put(id, out);
        }
    }

    /**
     * ELEVATOR's deck under the foot of its scaffolding (27, 46 to 48): OMORI draws the scaffolding there and no deck; in 3D
     * it stands elsewhere, under the deck above: a deck there as beside it, walked on.
     */
    static void holes(JsonObject out, Path assets) throws Exception {
        Path png = assets.resolve("textures/headspace/460.png");
        Img ground = Img.read(png);
        for (int y = 46; y <= 48; y++) {
            for (int p = 0; p < T * T; p++) {
                ground.set(27 * T + p % T, y * T + p / T, ground.get(26 * T + p % T, y * T + p / T));
            }
            for (String rows : new String[]{"cells", "levels", "kinds"}) {
                JsonArray all = out.getAsJsonArray(rows);
                StringBuilder row = new StringBuilder(all.get(y).getAsString());
                row.setCharAt(27, row.charAt(26));
                all.set(y, new com.google.gson.JsonPrimitive(row.toString()));
            }
        }
        // The decks' edges, which OMORI draws under each on the tiles south of it: in 3D those tiles are the ground far below,
        // and the edges lay there in strips (the user, 2026-12-22: "se quedaron en la planta baja trozos que formaban parte de
        // los bordes de la estructura"); the decks have their own.
        int strips = 0;
        for (int y = 0; y < 68; y++) {
            for (int x = 0; x < ground.w / T; x++) {
                if (out.getAsJsonArray("levels").get(y).getAsString().charAt(x) != '0' || out.getAsJsonArray("cells").get(y).getAsString().charAt(x) != '#') {
                    continue;
                }
                for (int p = 0; p < T * T; p++) {
                    strips += p == 0 && ground.opaque(x * T, y * T) ? 1 : 0;
                    ground.set(x * T + p % T, y * T + p / T, 0);
                }
            }
        }
        System.out.println("460: " + strips + " tiles of the decks' edges off the ground far below");
        ground.write(png);
        // The hopscotch drawn on its deck: a raised ground's tiles are drawn as its plain one, but those of kind 'k', as drawn.
        JsonArray kinds = out.getAsJsonArray("kinds");
        for (int[] t : new int[][]{{16, 37}, {14, 38}, {15, 38}, {16, 38}, {17, 38}, {16, 39}}) {
            StringBuilder row = new StringBuilder(kinds.get(t[1]).getAsString());
            row.setCharAt(t[0], 'k');
            kinds.set(t[1], new com.google.gson.JsonPrimitive(row.toString()));
        }
    }

    /** Its tools, each lying on it, a thing of its own: their columns, their rows in its picture. */
    static final int[][] TOOLS = {{5, 5, 19, 18}, {68, 2, 74, 24}, {75, 2, 82, 26}};
    static final int TABLE_TOP = 24;

    /**
     * CAT DISSECTION's operating table: under it, between its legs, Hs left two pieces of the floor in its picture (the
     * user, 2026-12-22: "la mesa esta cogiendo un trozo del suelo en su modelo 3d esta justo a los lados de las patas").
     * What is on it (scissors, a scalpel, a syringe) OMORI draws over its top and down its edge: taken out of its picture,
     * each a thing lying on it (style 20; the user, 2026-12-23: "la jeringuilla de la mesa se escalonea parte de su sprite en
     * el borde de la mesa en vez de estar aparte").
     */
    static void table(Path assets) throws Exception {
        Path png = assets.resolve("textures/headspace/451_things.png"), file = assets.resolve("headspace/451.json");
        Img atlas = Img.read(png);
        JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        JsonArray things = json.getAsJsonArray("things"), tools = new JsonArray();
        int px = 0;
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(8).getAsInt() != 16) {
                continue;
            }
            int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
            for (int y = 28; y < h; y++) {
                for (int x = 5; x < w - 5; x++) {
                    px += atlas.opaque(u + x, v + y) ? 1 : 0;
                    atlas.set(u + x, v + y, 0);
                }
            }
            // Its own picture, nothing on it: each row's plain pixels, from its middle, three by three (its rim's dots).
            Img was = atlas.sub(u, v, w, h), bare = was.copy();
            for (int y = 1; y < 28; y++) {
                for (int x = 4; x < w - 4; x++) {
                    bare.set(x, y, was.get(30 + (x - 30 + 300) % 3, y));
                }
            }
            for (int x : new int[]{0, w - 1}) {
                bare.set(x, 0, 0xFF000000);
                bare.set(x, 25, 0xFF000000);
            }
            for (int k = 0; k < w * h; k++) {
                atlas.set(u + k % w, v + k / w, bare.get(k % w, k / w));
            }
            int at = u + w + 2;
            for (int[] b : TOOLS) {
                Img tool = new Img(b[2] - b[0] + 1, b[3] - b[1] + 1);
                for (int k = 0; k < tool.p.length; k++) {
                    int x = b[0] + k % tool.w, y = b[1] + k / tool.w;
                    tool.p[k] = was.get(x, y) == bare.get(x, y) ? 0 : was.get(x, y);
                }
                int[] c = tool.bounds();
                tool = tool.sub(c[0], c[1], c[2], c[3]);
                if (!atlas.sub(at, v, tool.w, tool.h).blank()) {
                    throw new IllegalStateException("no room for the table's tools");
                }
                for (int k = 0; k < tool.p.length; k++) {
                    atlas.set(at + k % tool.w, v + k / tool.w, tool.p[k]);
                }
                // (On the table's top from its first row on: the syringe is a pixel longer than the table is deep.)
                int row = Math.max(0, Math.min(b[1] + c[1], TABLE_TOP - 1 - tool.h)), foot = t.get(6).getAsInt() - TABLE_TOP + row + tool.h;
                JsonArray one = new JsonArray();
                for (int n : new int[]{at, v, tool.w, tool.h, t.get(4).getAsInt() + b[0] + c[0], foot + 1 - tool.h, foot, 0, 20}) {
                    one.add(n);
                }
                tools.add(one);
                at += tool.w + 2;
            }
        }
        things.addAll(tools);
        atlas.write(png);
        Files.writeString(file, json.toString());
        System.out.println("451: " + px + " px of floor out of the table's picture, " + tools + " on it");
    }

    static boolean skipped(Tmap m, String layer) {
        return layer.equals(m.collision) || layer.toUpperCase().startsWith("REGION") || layer.toUpperCase().startsWith("COLLIS");
    }

    /** What the stamp draws, whole (its drawing k). */
    static Img picture(Tmap m, Stamp s, int k) {
        Img img = new Img(s.wide * T, s.tall * T);
        int first = k == 0 ? s.first : s.frames[k - 1];
        for (int r = 0; r < s.tall; r++) {
            for (int c = 0; c < s.wide; c++) {
                if (k > 0 || s.has(s.set, first + r * T + c)) {
                    img.blit(m.tile(s.set, first + r * T + c), c * T, r * T);
                }
            }
        }
        return s.cut == Cut.SOLID ? solid(img) : img;
    }

    /** One of them put among the things: whole, or a thing for each of its clumps, each on its own foot. */
    static int stand(Standing st, Tmap m, JsonObject json, Sheet sheet, JsonArray things) {
        Stamp s = st.stamp;
        reach = s.ms > 0 ? 1 : 2;
        if (s.first == 792) {
            JsonArray t = new JsonArray();
            for (int k = 0; k < 4; k++) {
                Img tile = m.tile(s.set, 792 + 32 * k), column = new Img(T, FALLS * T);
                for (int p = 0; p < T * T; p++) {
                    // (Seen through, over black: as dark as OMORI's.)
                    int c = tile.get(p % T, p / T), a = c >>> 24;
                    int over = a == 0 ? 0 : 0xFF000000 | (c >> 16 & 255) * a / 255 << 16 | (c >> 8 & 255) * a / 255 << 8 | (c & 255) * a / 255;
                    for (int r = 0; r < FALLS; r++) {
                        column.set(p % T, r * T + p / T, over);
                    }
                }
                int u = sheet.put(column)[0];
                for (int v : k == 0 ? new int[]{u, 0, T, FALLS * T, st.tx * T, 0, FALLS * T + 4, s.trunk, 1, 100} : new int[]{u, 0}) {
                    t.add(v);
                }
            }
            things.add(t);
            return 1;
        }
        // (A run of fence: only the tiles laid.)
        Img img = picture(m, s, 0);
        if (s.style == 19 && s.wide > 1) {
            for (int c = 0; c < s.wide; c++) {
                boolean laid = false;
                for (String layer : m.layers.keySet()) {
                    long g = skipped(m, layer) ? 0 : m.gid(layer, st.tx + c, st.ty);
                    laid |= g != 0 && s.has(m.set(g).name(), (int) (g - m.set(g).first()));
                }
                for (int y = 0; !laid && y < img.h; y++) {
                    for (int x = c * T; x < (c + 1) * T; x++) {
                        img.set(x, y, 0);
                    }
                }
            }
        }
        // (One house's clock tells another time: tiles laid over its own.)
        for (String layer : m.layers.keySet()) {
            for (int k = 0; s.first == 608 && k < s.wide * s.tall; k++) {
                long g = skipped(m, layer) ? 0 : m.gid(layer, st.tx + k % s.wide, st.ty + k / s.wide);
                if (g != 0 && Set.of("976", "977", "1008", "1009").contains("" + (g - m.set(g).first())) && m.set(g).name().equals(BLACK)) {
                    img.blit(m.tile(g), k % s.wide * T, k / s.wide * T);
                }
            }
        }
        List<int[]> parts = s.cut == Cut.CLUMPS ? clumps(img) : List.of(img.bounds());
        boolean flowers = s.set.equals(TREES) && s.first == 105;
        List<Img> pieces = new ArrayList<>();
        if (flowers) {
            parts = new ArrayList<>();
            for (int f = 0; f < 3; f++) {
                Img one = new Img(T, T);
                for (int k = 0; k < T * T; k++) {
                    if (img.opaque(k % T, k / T) && flower(k % T, k / T) == f) {
                        one.set(k % T, k / T, img.get(k % T, k / T));
                    }
                }
                int[] b = one.bounds();
                parts.add(b);
                pieces.add(one.sub(b[0], b[1], b[2], b[3]));
            }
        } else {
            for (int[] b : parts) {
                pieces.add(s.cut == Cut.CLUMPS ? clump(img, b) : img.sub(b[0], b[1], b[2], b[3]));
            }
        }
        List<List<Img>> more = new ArrayList<>();
        for (int n = 0; n < parts.size() && s.cut == Cut.CLUMPS && s.frames.length > 0; n++) {
            // (Moving: each clump with the clump nearest it in each other drawing, all of them over the same rectangle.)
            int[] b = parts.get(n), box = {b[0], b[1], b[0] + b[2], b[1] + b[3]};
            List<int[]> its = new ArrayList<>();
            for (int k = 1; k <= s.frames.length; k++) {
                int[] near = clumps(picture(m, s, k)).stream().min(java.util.Comparator.comparingInt(c -> Math.abs(2 * c[0] + c[2] - 2 * b[0] - b[2])
                        + Math.abs(2 * c[1] + c[3] - 2 * b[1] - b[3]))).orElseThrow();
                its.add(near);
                box = new int[]{Math.min(box[0], near[0]), Math.min(box[1], near[1]), Math.max(box[2], near[0] + near[2]), Math.max(box[3], near[1] + near[3])};
            }
            List<Img> drawings = new ArrayList<>();
            for (int k = 0; k <= s.frames.length; k++) {
                int[] c = k == 0 ? b : its.get(k - 1);
                Img one = new Img(box[2] - box[0], box[3] - box[1]);
                one.blit(clump(picture(m, s, k), c), c[0] - box[0], c[1] - box[1]);
                drawings.add(one);
            }
            pieces.set(n, drawings.remove(0));
            more.add(drawings);
            parts.set(n, new int[]{box[0], box[1], box[2] - box[0], box[3] - box[1]});
        }
        if (s.set.equals(TRAP) && s.first == 699) {
            // The birds on the electric poles' wires: as high as they are drawn over the poles' feet, just before the wires.
            int down = picture(m, s(TRAP, 700, 4, 6, Cut.WHOLE, 1, 0), 0).bounds()[3];
            int[] b = parts.get(0);
            Img high = new Img(b[2], down - b[1]);
            high.blit(pieces.get(0), 0, 0);
            pieces.set(0, high);
            parts = List.of(new int[]{b[0], b[1], b[2], down - b[1]});
        }
        for (int n = 0; n < parts.size(); n++) {
            int[] b = parts.get(n);
            Img piece = pieces.get(n);
            int left = st.tx * T + b[0], top = st.ty * T + b[1];
            int foot = top + b[3] - 1 + (s.first == 699 ? 5 : 0);
            if (s.set.equals(STAGE)) {
                // A street lamp stands where its post does, not in the middle of its picture: as wide on both sides of the
                // post, so that it turns round it and its height is its post's tile's (the user, 2026-12-22: ELEVATOR's lamps
                // were on the ground floor, the middle of their pictures being off their decks).
                int sum = 0, n0 = 0;
                for (int x = 0; x < piece.w; x++) {
                    if (piece.opaque(x, piece.h - 1)) {
                        sum += x;
                        n0++;
                    }
                }
                int post = sum / n0, half = Math.max(post, piece.w - post);
                Img wide = new Img(2 * half, piece.h);
                wide.blit(piece, half - post, 0);
                piece = wide;
                left += post - half;
                b = new int[]{b[0], b[1], wide.w, wide.h};
            }
            int style = s.style;
            if (style == -1) {
                char cell = json.getAsJsonArray("cells").get(Math.min(m.h - 1, foot / T)).getAsString().charAt(Math.min(m.w - 1, (left + b[2] / 2) / T));
                style = cell == '.' ? 14 : 0;
            }
            if (s.set.equals(ABYSS) && style == 21) {
                // (Its bodies walked through: no unseen block round a picture that turns.)
                JsonArray rows = json.getAsJsonArray("cells");
                StringBuilder row = new StringBuilder(rows.get(foot / T).getAsString());
                row.setCharAt((left + b[2] / 2) / T, '.');
                rows.set(foot / T, new com.google.gson.JsonPrimitive(row.toString()));
            }
            JsonArray t = new JsonArray();
            int u = sheet.put(piece)[0];
            for (int v : new int[]{u, 0, b[2], b[3], left, top, foot, s.trunk, style, s.ms}) {
                t.add(v);
            }
            for (int k = 1; k <= s.frames.length; k++) {
                t.add(sheet.put(more.isEmpty() ? picture(m, s, k).sub(b[0], b[1], b[2], b[3]) : more.get(n).get(k - 1))[0]);
                t.add(0);
            }
            things.add(t);
        }
        return parts.size();
    }

    /** The ground drawn again on the tiles where something was cut: what OMORI's other layers lay there, the first under the others. */
    static void ground(Tmap m, int id, Path assets, Map<String, Set<Integer>> theirs, boolean[][] claimed, int[][] face) throws Exception {
        Path file = assets.resolve("textures/headspace/" + id + ".png");
        Img ground = Img.read(file);
        if (ground.w != m.w * T || ground.h != m.h * T) {
            throw new IllegalStateException("a ground of " + ground.w + " x " + ground.h);
        }
        Set<String> not = notGround(id);
        int tiles = 0, changed = 0;
        for (int y = 0; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                if (!claimed[x][y] && !WHOLE.contains(id)) {
                    continue;
                }
                Img cell = new Img(T, T);
                for (String layer : m.layers.keySet()) {
                    long g = skipped(m, layer) || theirs.getOrDefault(layer, Set.of()).contains(y * m.w + x) ? 0 : m.gid(layer, x, y);
                    if (g != 0 && !m.set(g).name().equals("general_use") && !not.contains(m.set(g).name() + ":" + (g - m.set(g).first()))) {
                        cell.blit(m.tile(g), 0, 0);
                    }
                }
                tiles++;
                for (int k = 0; k < T * T; k++) {
                    int was = ground.get(x * T + k % T, y * T + k / T), now = face != null && k / T < face[x][y] ? 0xFF000000 : cell.get(k % T, k / T);
                    if (was != now && (was >>> 24 != 0 || now >>> 24 != 0)) {
                        changed++;
                        ground.set(x * T + k % T, y * T + k / T, now);
                    }
                }
            }
        }
        ground.write(file);
        System.out.println(id + ": the ground drawn again on " + tiles + " tiles, " + changed + " px of it changed");
    }

    /** Whether a thing Hs cut is now cut by a stamp: more than half of its drawn pixels are on a stamp's drawing. */
    static boolean covered(Img atlas, JsonArray t, List<Stamp> stamps, Tmap m, Map<String, Standing> found) {
        int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt(), left = t.get(4).getAsInt(), top = t.get(5).getAsInt();
        int all = 0, on = 0;
        List<Standing> near = found.values().stream().filter(s -> s.tx * T < left + w && (s.tx + s.stamp.wide) * T > left
                && s.ty * T < top + h && (s.ty + s.stamp.tall) * T > top).toList();
        if (near.isEmpty()) {
            return false;
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!atlas.opaque(u + x, v + y)) {
                    continue;
                }
                all++;
                for (Standing s : near) {
                    int px = left + x - s.tx * T, py = top + y - s.ty * T;
                    if (px >= 0 && py >= 0 && px < s.stamp.wide * T && py < s.stamp.tall * T) {
                        on++;
                        break;
                    }
                }
            }
        }
        return on * 2 > all;
    }

    /** The clumps of a drawing: what hangs together within reach pixels, each {x, y, w, h, one of its pixels}. */
    static List<int[]> clumps(Img img) {
        int[][] of = new int[img.w][img.h];
        List<int[]> out = new ArrayList<>();
        for (int y = 0; y < img.h; y++) {
            for (int x = 0; x < img.w; x++) {
                if (of[x][y] != 0 || !img.opaque(x, y)) {
                    continue;
                }
                int[] b = {x, y, x, y};
                java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
                open.add(new int[]{x, y});
                of[x][y] = out.size() + 1;
                while (!open.isEmpty()) {
                    int[] p = open.poll();
                    b = new int[]{Math.min(b[0], p[0]), Math.min(b[1], p[1]), Math.max(b[2], p[0]), Math.max(b[3], p[1])};
                    for (int dy = -reach; dy <= reach; dy++) {
                        for (int dx = -reach; dx <= reach; dx++) {
                            int nx = p[0] + dx, ny = p[1] + dy;
                            if (nx >= 0 && ny >= 0 && nx < img.w && ny < img.h && of[nx][ny] == 0 && img.opaque(nx, ny)) {
                                of[nx][ny] = out.size() + 1;
                                open.add(new int[]{nx, ny});
                            }
                        }
                    }
                }
                out.add(new int[]{b[0], b[1], b[2] - b[0] + 1, b[3] - b[1] + 1, x, y});
            }
        }
        return out;
    }

    /** One clump alone, out of the drawing it is in. */
    static Img clump(Img img, int[] b) {
        Img out = new Img(b[2], b[3]);
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        open.add(new int[]{b[4], b[5]});
        out.set(b[4] - b[0], b[5] - b[1], img.get(b[4], b[5]));
        while (!open.isEmpty()) {
            int[] p = open.poll();
            for (int dy = -reach; dy <= reach; dy++) {
                for (int dx = -reach; dx <= reach; dx++) {
                    int nx = p[0] + dx, ny = p[1] + dy, ox = nx - b[0], oy = ny - b[1];
                    if (ox >= 0 && oy >= 0 && ox < b[2] && oy < b[3] && img.opaque(nx, ny) && !out.opaque(ox, oy)) {
                        out.set(ox, oy, img.get(nx, ny));
                        open.add(new int[]{nx, ny});
                    }
                }
            }
        }
        return out;
    }

    /** The drawing with all that its strokes close in black, as OMORI's tree is on its black floor (closed over gaps of 4 px). */
    static Img solid(Img in) {
        int pad = 8, gap = 4, w = in.w + 2 * pad, h = in.h + 2 * pad;
        boolean[][] ink = new boolean[w][h], closed = new boolean[w][h], outside = new boolean[w][h];
        for (int y = 0; y < in.h; y++) {
            for (int x = 0; x < in.w; x++) {
                ink[x + pad][y + pad] = in.opaque(x, y) && (in.get(x, y) & 0xFFFFFF) != 0;
            }
        }
        boolean[][] wide = near(ink, gap, true), shut = near(wide, gap, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                closed[x][y] = shut[x][y] || ink[x][y];
            }
        }
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        open.add(new int[]{0, 0});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            if (p[0] < 0 || p[0] >= w || p[1] < 0 || p[1] >= h || outside[p[0]][p[1]] || closed[p[0]][p[1]]) {
                continue;
            }
            outside[p[0]][p[1]] = true;
            open.add(new int[]{p[0] + 1, p[1]});
            open.add(new int[]{p[0] - 1, p[1]});
            open.add(new int[]{p[0], p[1] + 1});
            open.add(new int[]{p[0], p[1] - 1});
        }
        Img out = new Img(in.w, in.h);
        for (int y = 0; y < in.h; y++) {
            for (int x = 0; x < in.w; x++) {
                out.set(x, y, ink[x + pad][y + pad] ? in.get(x, y) | 0xFF000000 : outside[x + pad][y + pad] ? 0 : 0xFF000000);
            }
        }
        return out;
    }

    /** Within reach of any (or, not any, only where all in reach are). */
    static boolean[][] near(boolean[][] of, int reach, boolean any) {
        int w = of.length, h = of[0].length;
        boolean[][] out = new boolean[w][h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean r = !any;
                for (int dy = -reach; dy <= reach && r != any; dy++) {
                    for (int dx = -reach; dx <= reach; dx++) {
                        if (dx * dx + dy * dy > reach * reach) {
                            continue;
                        }
                        boolean there = x + dx >= 0 && y + dy >= 0 && x + dx < w && y + dy < h && of[x + dx][y + dy];
                        if (there == any) {
                            r = any;
                            break;
                        }
                    }
                }
                out[x][y] = r;
            }
        }
        return out;
    }

    /** The things' sheet: each picture once, packed in rows of like height. */
    static final class Sheet {
        final List<Img> imgs = new ArrayList<>();
        final Map<String, Integer> same = new LinkedHashMap<>();
        final List<int[]> at = new ArrayList<>();

        /** Its number (put where a thing's u goes until the sheet is packed), and 0. */
        int[] put(Img img) {
            StringBuilder k = new StringBuilder(img.w + "x" + img.h);
            int hash = 1;
            long sum = 7;
            for (int y = 0; y < img.h; y++) {
                for (int x = 0; x < img.w; x++) {
                    int c = img.opaque(x, y) ? img.get(x, y) : 0;
                    hash = 31 * hash + c;
                    sum = sum * 1000003 + c;
                }
            }
            return new int[]{same.computeIfAbsent(k.append(hash).append(sum).toString(), q -> {
                imgs.add(img);
                return imgs.size() - 1;
            }), 0};
        }

        Img pack() {
            int wide = 256;
            for (Img i : imgs) {
                while (wide < i.w) {
                    wide *= 2;
                }
            }
            for (; ; wide *= 2) {
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < imgs.size(); i++) {
                    order.add(i);
                    if (at.size() <= i) {
                        at.add(null);
                    }
                }
                order.sort((a, b) -> imgs.get(b).h - imgs.get(a).h);
                int x = 0, y = 0, row = 0;
                for (int i : order) {
                    Img g = imgs.get(i);
                    if (x + g.w > wide) {
                        x = 0;
                        y += row + 1;
                        row = 0;
                    }
                    at.set(i, new int[]{x, y});
                    x += g.w + 1;
                    row = Math.max(row, g.h);
                }
                int tall = 64;
                while (tall < y + row) {
                    tall *= 2;
                }
                if (tall > 2 * wide && wide < 4096) {
                    continue;
                }
                Img out = new Img(wide, tall);
                for (int i = 0; i < imgs.size(); i++) {
                    Img g = imgs.get(i);
                    for (int py = 0; py < g.h; py++) {
                        for (int px = 0; px < g.w; px++) {
                            out.set(at.get(i)[0] + px, at.get(i)[1] + py, g.get(px, py));
                        }
                    }
                }
                return out;
            }
        }
    }
}
