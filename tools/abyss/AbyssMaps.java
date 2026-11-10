import com.google.gson.*;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * THE ABYSS as OMORI has it, made from OmoriSource's own maps (github.com/Escartem/OmoriSource: project/maps/map201,
 * 253..258.json, the Tiled maps; project/data/Map201, 253..258.json, their events), two blocks a tile as the Vast Forest:
 * <ul>
 * <li>assets/omori/abyss/maps.json: each floor's cells, block by block ('.' floor, '#' rock, ':' a ladder's niche in
 * the wall, '_' the dark round the ENTRANCE's platforms, the KEYS floating in it round the first one), its floor's colours for the blocks
 * under its picture, and what is on it where OMORI has it: its ladders down (holes) and up, LOWER 4's whirlpools, where
 * each leads; its WATERMELONS and what each holds; its creatures; where the HITCHHIKER waits (the mod's rays of light);
 * LOWER 4's skeletons and LITTLE ONES; its rocks; its waterfalls; the ENTRANCE's KEYS; ABBI, her picnic, her ladder;</li>
 * <li>textures/abyss/ground_(floor).png: each floor's ground as OMORI draws it (its rocks, standing ladders, whirlpools,
 * chained skeletons and waterfalls left out: the mod stands those up); lair.png: the static ABBI's room is drawn on;</li>
 * <li>textures/entity/abyss/figures.png: what stands there (their places in maps.json's "sprites"): a LITTLE ONE's three
 * frames, the whirlpool's four, the dark picnic, a skeleton chained to the wall, AUBREY?'s (its bow), ABBI'S EYE, the
 * rocks.</li>
 * </ul>
 * A floor's cells: a tile OMORI lets through is floor (a ladder's own tile, in the wall: its niche); one it doesn't,
 * drawn as floor (the rounded edges of its rooms, what is under a rock), is floor where it is drawn so, block by block;
 * the rest is rock. Needs a work dir with map(id).json, D(id).json (project/data/Map(id).json) and ../tree.json (the
 * repo's file list); tilesets and pictures are downloaded into it (tools/headspace/Tiled).
 * <pre>
 * javac -cp gson.jar -d cls ../headspace/Tiled.java AbyssMaps.java
 * java -cp "gson.jar;cls" AbyssMaps WORK_DIR RESOURCES_DIR(src/main/resources) DEBUG_DIR
 * </pre>
 */
public class AbyssMaps {

    static final int[] IDS = {201, 253, 254, 255, 256, 257, 258};
    static final String[] KEYS = {"entrance", "hub", "lower_1", "lower_2", "lower_3", "lower_4", "lair"};
    static final int T = 32;
    static final char SOLID = '#', FLOOR = '.', VOID = '_', NICHE = ':';

    /** DW_Abyss's rocks (col, row), each stood up by the mod; its tiles left out of the ground. */
    static final int[][] ROCKS = {{15, 0}, {16, 0}, {16, 1}, {17, 1}, {14, 2}, {16, 2}, {17, 2}};
    static final Map<String, String> MELONS = Map.ofEntries(Map.entry("melonWatermelonJuice", "watermelon_juice"),
            Map.entry("melonCheeseBurger", "cheeseburger"), Map.entry("melonRainCloud", "rain_cloud"), Map.entry("melonWholePizza", "whole_pizza"),
            Map.entry("melonAirhorn", "air_horn"), Map.entry("melonConfetti", "confetti"), Map.entry("melonComboMeal", "combo_meal"),
            Map.entry("melonStrawberrySmoothie", "s_berry_smoothie"), Map.entry("melonLifeJam", "life_jam"), Map.entry("melonSpaghetti", "spaghetti"),
            Map.entry("melonSnowCone", "sno_cone"), Map.entry("melonPaperBag", "paper_bag"), Map.entry("melonBaseballCap", "baseball_cap"));
    static final Map<String, String> FOES = Map.of("enemyReverseMermaid2", "reverse_mermaid", "enemySharkFin", "shark_fin", "enemyLili", "lilli",
            "enemyMerci", "merci", "enemyAngi", "angi");

    public static void main(String[] a) throws Exception {
        Path work = Path.of(a[0]), res = Path.of(a[1], "assets/omori"), debug = Path.of(a[2]);
        Files.createDirectories(debug);
        Files.createDirectories(res.resolve("abyss"));
        Files.createDirectories(res.resolve("textures/abyss"));
        Tiled.dir = work;
        JsonObject all = new JsonObject();
        all.addProperty("scale", 2);
        JsonObject floors = new JsonObject();
        BufferedImage abyssTiles = null, sweetheart = null;
        for (int n = 0; n < IDS.length; n++) {
            Made made = floor(n, work, res, debug);
            floors.add(KEYS[n], made.json);
            if (made.abyss != null) abyssTiles = made.abyss;
            if (made.sweetheart != null) sweetheart = made.sweetheart;
        }
        all.add("sprites", figures(res, abyssTiles, sweetheart));
        all.add("floors", floors);
        check(floors);
        Files.writeString(res.resolve("abyss/maps.json"), new GsonBuilder().create().toJson(all).replace("],\"", "],\n\"").replace("},\"", "},\n\"")
                .replace("\",\"", "\",\n\"") + "\n");
        System.out.println("maps.json, grounds, lair, figures");
    }

    record Made(JsonObject json, BufferedImage abyss, BufferedImage sweetheart) {
    }

    /** Whether any block of that tile of a floor is floor (walked on). */
    static boolean open(JsonObject floor, int tx, int ty) {
        JsonArray cells = floor.getAsJsonArray("cells");
        for (int q = 0; q < 4; q++) {
            int bx = tx * 2 + (q & 1), bz = ty * 2 + (q >> 1);
            if (bz < 0 || bz >= cells.size() || bx < 0 || bx >= cells.get(bz).getAsString().length()) continue;
            char c = cells.get(bz).getAsString().charAt(bx);
            if (c == FLOOR || c == NICHE) return true;
        }
        return false;
    }

    /** Says what, of what is on the floors, isn't on floor (a way's tile or where it leads, a WATERMELON, a creature...). */
    static void check(JsonObject floors) {
        int wrong = 0;
        for (String key : KEYS) {
            JsonObject f = floors.getAsJsonObject(key);
            for (JsonElement e : f.getAsJsonArray("transfers")) {
                JsonObject t = e.getAsJsonObject();
                if (!key.equals("lair") && !open(f, t.get("x").getAsInt(), t.get("y").getAsInt())) {
                    System.out.println("   !! " + key + ": way at " + t.get("x") + "," + t.get("y") + " not on floor");
                    wrong++;
                }
                JsonObject to = floors.getAsJsonObject(t.get("to").getAsString());
                if (!t.get("to").getAsString().equals("lair") && !open(to, t.get("tx").getAsInt(), t.get("ty").getAsInt())) {
                    System.out.println("   !! " + key + ": way at " + t.get("x") + "," + t.get("y") + " leads off the floor of " + t.get("to") + " (" + t.get("tx") + ","
                            + t.get("ty") + ")");
                    wrong++;
                }
            }
            for (String what : new String[]{"melons", "foes"}) {
                for (JsonElement e : f.getAsJsonArray(what)) {
                    JsonObject o = e.getAsJsonObject();
                    if (!open(f, o.get("x").getAsInt(), o.get("y").getAsInt())) {
                        System.out.println("   !! " + key + ": one of its " + what + " at " + o.get("x") + "," + o.get("y") + " not on floor");
                        wrong++;
                    }
                }
            }
            for (String what : new String[]{"lights", "little", "rocks"}) {
                for (JsonElement e : f.getAsJsonArray(what)) {
                    JsonArray o = e.getAsJsonArray();
                    if (!open(f, o.get(0).getAsInt(), o.get(1).getAsInt())) {
                        System.out.println("   !! " + key + ": one of its " + what + " at " + o.get(0) + "," + o.get(1) + " not on floor");
                        wrong++;
                    }
                }
            }
            for (JsonElement e : f.getAsJsonArray("skeletons")) {
                JsonObject s = e.getAsJsonObject();
                boolean lying = s.get("kind").getAsString().equals("lying");
                int x = s.get("x").getAsInt(), y = s.get("y").getAsInt();
                if (lying ? !open(f, x, y) : !open(f, x, y + 1) || open(f, x, y)) {
                    System.out.println("   !! " + key + ": the " + s.get("kind").getAsString() + " skeleton at " + x + "," + y + ": floor where it shouldn't be, or none");
                    wrong++;
                }
            }
        }
        System.out.println(wrong == 0 ? "everything stands on floor" : wrong + " things not on floor");
    }

    static Made floor(int n, Path work, Path res, Path debug) throws Exception {
        int id = IDS[n];
        JsonObject map = Tiled.json(work.resolve("map" + id + ".json"));
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt();
        List<Tiled.Ts> tss = Tiled.tilesets(map);
        List<JsonObject> layers = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) Tiled.collect(e.getAsJsonObject(), layers);
        BufferedImage ground = new BufferedImage(w * T, h * T, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = ground.createGraphics();
        g.setColor(java.awt.Color.BLACK);
        g.fillRect(0, 0, w * T, h * T);
        int[] collision = new int[w * h];   // 0 free, 1 full, 2 one-way
        boolean[] wallArt = new boolean[w * h], holeArt = new boolean[w * h], poolArt = new boolean[w * h], ladderArt = new boolean[w * h],
                lying = new boolean[w * h], fall = new boolean[w * h];
        int[] rock = new int[w * h], chained = new int[w * h];
        Arrays.fill(rock, -1);
        BufferedImage abyss = null, sweet = null;
        for (JsonObject l : layers) {
            if (!l.has("data")) continue;
            String name = l.get("name").getAsString();
            JsonArray d = l.getAsJsonArray("data");
            boolean isCollision = name.toUpperCase(Locale.ROOT).startsWith("COLLISION"), isRegion = name.toLowerCase(Locale.ROOT).startsWith("region");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null) continue;
                int local = (int) (gid - ts.first()), col = local % ts.cols(), row = local / ts.cols();
                if (isCollision) {
                    collision[i] = local == 0 ? 1 : 2;
                    continue;
                }
                if (isRegion || ts.img() == null) continue;
                boolean draw = true;
                if (ts.name().startsWith("DW_Abyss")) {
                    abyss = ts.img();
                    for (int r = 0; r < ROCKS.length; r++) {
                        if (ROCKS[r][0] == col && ROCKS[r][1] == row) {
                            rock[i] = r;
                            draw = false;
                        }
                    }
                    if (row == 4 && col >= 4 && col <= 7) wallArt[i] = true;
                    // (A black tile laid over what was there: the ENTRANCE's dark covers walls drawn under it.)
                    if (col == 6 && row == 2 || col == 1 && row == 1) {
                        wallArt[i] = false;
                        holeArt[i] = false;
                    }
                    if (col == 12 && row == 2) holeArt[i] = true;
                    if (col == 13 && (row == 2 || row == 3)) {
                        ladderArt[i] = true;
                        draw = false;
                    }
                    if (row == 23 && col <= 3) {
                        poolArt[i] = true;
                        draw = false;
                    }
                    if ((col == 14 || col == 15) && row >= 4 && row <= 7) {
                        fall[i] |= col == 14;
                        draw = false;
                    }
                } else if (ts.name().startsWith("DW_Sweetheart")) {
                    sweet = ts.img();
                    if ((col == 12 || col == 13) && (row == 30 || row == 31)) {
                        if (row == 30) chained[i] = col == 12 ? 1 : 2;
                        draw = false;
                    }
                    if (col == 12 && row == 29) lying[i] = true;
                } else if (ts.name().startsWith("general_use")) {
                    // (The shades that fade its waterfalls and ladders into the dark.)
                    draw = false;
                }
                if (draw) {
                    int x = (i % w) * T, y = (i / w) * T, sx = col * ts.tw(), sy = row * ts.th();
                    g.drawImage(ts.img(), x, y + T - ts.th(), x + ts.tw(), y + T, sx, sy, sx + ts.tw(), sy + ts.th(), null);
                }
            }
        }
        g.dispose();
        boolean lair = id == 258;
        // Its cells, block by block.
        char[][] cells = new char[h * 2][w * 2];
        for (char[] row : cells) Arrays.fill(row, SOLID);
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                int i = ty * w + tx;
                for (int q = 0; q < 4; q++) {
                    int bx = tx * 2 + (q & 1), bz = ty * 2 + (q >> 1);
                    char c;
                    if (lair) {
                        // ABBI's room: OMORI walks along one row of it; here a hall three tiles to each side of that row.
                        c = tx >= 6 && tx <= 69 && ty >= 15 && ty <= 21 ? FLOOR : SOLID;
                    } else if (collision[i] != 1) {
                        // A tile OMORI lets through: floor (a ladder's own tile in the wall: its niche); where its corner is drawn
                        // black, rock there (unless all of it is: the ENTRANCE's dark passages; or it is a ladder's hole).
                        boolean any = false;
                        for (int k = 0; k < 4; k++) any |= drawn(ground, (tx * 2 + (k & 1)) * 16, (ty * 2 + (k >> 1)) * 16) > 0.5;
                        c = wallArt[i] ? NICHE : !any || holeArt[i] || drawn(ground, bx * 16, bz * 16) > 0.5 ? FLOOR : SOLID;
                    } else if (wallArt[i]) {
                        c = SOLID;
                    } else {
                        c = drawn(ground, bx * 16, bz * 16) > 0.5 ? FLOOR : SOLID;
                    }
                    // The ENTRANCE: platforms in the dark (the KEYS floating round the first one). Open all round them: dark
                    // wherever OMORI draws black (whatever lies under its black: the walls its map keeps beside the platforms),
                    // rock only where its purple rock is to be seen.
                    if (id == 201 && c == SOLID && drawn(ground, bx * 16, bz * 16) <= 0.5) c = VOID;
                    cells[bz][bx] = c;
                }
            }
        }
        // (Floor nobody could reach, cut off by rock: rock too. Reached: from where one comes in, by its ladders and whirlpools.)
        JsonObject data = Tiled.json(work.resolve("D" + id + ".json"));
        JsonObject out = new JsonObject();
        out.addProperty("id", id);
        out.addProperty("w", w);
        out.addProperty("h", h);
        JsonArray transfers = new JsonArray(), melons = new JsonArray(), foes = new JsonArray(), lights = new JsonArray(), skeletons = new JsonArray(),
                little = new JsonArray(), rocks = new JsonArray(), falls = new JsonArray();
        JsonObject keys = new JsonObject();
        Pattern set = Pattern.compile("gameVariables[.]setValue[(](\\d+), *(-?\\d+)[)]"), copy = Pattern.compile("<Copy Event: *([^>]+)>");
        List<int[]> starts = new ArrayList<>();
        for (JsonElement e : data.getAsJsonArray("events")) {
            if (e.isJsonNull()) continue;
            JsonObject ev = e.getAsJsonObject();
            String name = ev.get("name").getAsString(), note = ev.get("note").getAsString();
            int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt();
            Matcher copied = copy.matcher(note);
            String from = copied.find() ? copied.group(1).trim() : "";
            if (name.equals("To Abyss")) {
                for (JsonElement pe : ev.getAsJsonArray("pages")) {
                    Map<Integer, Integer> vars = new HashMap<>();
                    for (JsonElement ce : pe.getAsJsonObject().getAsJsonArray("list")) {
                        Matcher m = set.matcher(ce.getAsJsonObject().getAsJsonArray("parameters").toString());
                        if (m.find()) vars.putIfAbsent(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)));
                    }
                    if (vars.containsKey(9)) {
                        JsonObject t = new JsonObject();
                        int to = vars.get(9);
                        t.addProperty("x", x);
                        t.addProperty("y", y);
                        t.addProperty("kind", to == id ? "pool" : holeArt[y * w + x] ? "hole" : "ladder");
                        t.addProperty("to", KEYS[indexOf(to)]);
                        t.addProperty("tx", vars.get(10));
                        t.addProperty("ty", vars.get(11));
                        transfers.add(t);
                        starts.add(new int[]{x, y});
                        break;
                    }
                }
            } else if (MELONS.containsKey(from)) {
                JsonObject m = new JsonObject();
                m.addProperty("x", x);
                m.addProperty("y", y);
                m.addProperty("item", MELONS.get(from));
                melons.add(m);
            } else if (FOES.containsKey(from)) {
                JsonObject f = new JsonObject();
                f.addProperty("x", x);
                f.addProperty("y", y);
                f.addProperty("kind", FOES.get(from));
                foes.add(f);
            } else if (name.equals("HITCHHIKER")) {
                lights.add(pair(x, y));
            } else if (name.equals("Lil Basil")) {
                little.add(pair(x, y));
            } else if (name.startsWith("Blackletter ")) {
                keys.add(name.substring(name.length() - 1), pair(x, y));
            } else if (name.equals("BLACKLETTER_Z")) {
                out.add("zKey", pair(x, y));
            } else if (name.equals("ABBY_1")) {
                out.add("abbi", pair(x, y));
            } else if (name.equals("Picnic Save")) {
                out.add("picnic", pair(x, y));
            } else if (name.startsWith("EV0")) {
                String commands = ev.getAsJsonArray("pages").toString();
                if (commands.contains("dw_flavor_text.message_511")) {
                    int i = y * w + x;
                    JsonObject s = new JsonObject();
                    s.addProperty("x", x);
                    s.addProperty("y", y);
                    s.addProperty("kind", chained[i] == 1 ? "chained" : chained[i] == 2 ? "bow" : lying[i] ? "lying" : "spot");
                    s.addProperty("sniff", commands.contains("new_npcs.message_444"));
                    skeletons.add(s);
                }
            }
        }
        if (id == 201) {
            // (Where OMORI comes in: beside the HITCHHIKER, at its foot.)
            out.add("arrive", pair(9, 57));
            starts.add(new int[]{9, 57});
        }
        if (lair) {
            out.addProperty("ladderX", 7);
            starts.add(new int[]{7, 18});
        }
        if (!lair) reach(cells, starts, w, h);
        for (int i = 0; i < w * h; i++) {
            if (rock[i] >= 0) {
                JsonArray r = new JsonArray();
                r.add(i % w);
                r.add(i / w);
                r.add(rock[i]);
                rocks.add(r);
            }
        }
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                if (fall[y * w + x] && (y == 0 || !fall[(y - 1) * w + x])) {
                    int y1 = y;
                    while (y1 + 1 < h && fall[(y1 + 1) * w + x]) y1++;
                    JsonArray f = new JsonArray();
                    f.add(x);
                    f.add(y);
                    f.add(y1);
                    falls.add(f);
                }
            }
        }
        // Its floor's colours block by block (what most of each block's ground is): its palette, a letter a block.
        List<Integer> palette = new ArrayList<>();
        JsonArray cellRows = new JsonArray(), tintRows = new JsonArray();
        for (int bz = 0; bz < h * 2; bz++) {
            StringBuilder tint = new StringBuilder();
            for (int bx = 0; bx < w * 2; bx++) {
                char c = cells[bz][bx];
                int colour = c == FLOOR && !lair ? most(ground, bx * 16, bz * 16) : 0;
                int at = palette.indexOf(colour);
                if (at < 0) {
                    palette.add(colour);
                    at = palette.size() - 1;
                }
                tint.append((char) (at < 26 ? 'a' + at : at < 52 ? 'A' + at - 26 : '0' + at - 52));
            }
            cellRows.add(new String(cells[bz]));
            tintRows.add(tint.toString());
        }
        if (palette.size() > 62) throw new IllegalStateException(id + ": " + palette.size() + " floor colours");
        JsonArray pal = new JsonArray();
        for (int c : palette) pal.add(String.format("%06x", c & 0xFFFFFF));
        out.add("cells", cellRows);
        out.add("palette", pal);
        out.add("tint", tintRows);
        out.add("transfers", transfers);
        out.add("melons", melons);
        out.add("foes", foes);
        out.add("lights", lights);
        out.add("skeletons", skeletons);
        out.add("little", little);
        out.add("rocks", rocks);
        out.add("falls", falls);
        if (keys.size() > 0) out.add("keys", keys);
        if (lair) {
            // The static it is drawn on: the wall OMORI walks along (tiles 6..69 across, 0..18 down).
            ImageIO.write(ground.getSubimage(6 * T, 0, 64 * T, 19 * T), "png", res.resolve("textures/abyss/lair.png").toFile());
        } else {
            ImageIO.write(ground, "png", res.resolve("textures/abyss/ground_" + KEYS[n] + ".png").toFile());
        }
        // (To look at: its ground, its cells over it.)
        BufferedImage seen = new BufferedImage(w * T, h * T, BufferedImage.TYPE_INT_RGB);
        Graphics2D sg = seen.createGraphics();
        sg.drawImage(ground, 0, 0, null);
        for (int bz = 0; bz < h * 2; bz++) {
            for (int bx = 0; bx < w * 2; bx++) {
                char c = cells[bz][bx];
                sg.setColor(c == FLOOR ? new java.awt.Color(0, 255, 0, 70) : c == NICHE ? new java.awt.Color(255, 255, 0, 110) : c == VOID
                        ? new java.awt.Color(255, 0, 255, 50) : new java.awt.Color(255, 0, 0, 40));
                sg.fillRect(bx * 16, bz * 16, 16, 16);
            }
        }
        sg.dispose();
        ImageIO.write(seen, "png", debug.resolve(KEYS[n] + "_cells.png").toFile());
        int open = 0;
        for (char[] row : cells) for (char c : row) if (c == FLOOR || c == NICHE) open++;
        System.out.println(KEYS[n] + " (" + id + ") " + w + "x" + h + ": " + open + " blocks of floor, " + transfers.size() + " ways, " + melons.size()
                + " melons, " + foes.size() + " creatures, " + lights.size() + " lights, " + skeletons.size() + " skeletons, " + little.size() + " little ones, "
                + rocks.size() + " rocks, " + falls.size() + " waterfalls, " + palette.size() + " colours");
        return new Made(out, abyss, sweet);
    }

    static int indexOf(int id) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i] == id) return i;
        throw new IllegalArgumentException("map " + id);
    }

    static JsonArray pair(int x, int y) {
        JsonArray p = new JsonArray();
        p.add(x);
        p.add(y);
        return p;
    }

    /** How much of that block (16 x 16 pixels of the ground) is drawn (not black). */
    static double drawn(BufferedImage ground, int x0, int y0) {
        int n = 0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = ground.getRGB(x0 + x, y0 + y);
                if ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255) > 12) n++;
            }
        }
        return n / 256.0;
    }

    /** The colour most of that block of the ground is. */
    static int most(BufferedImage ground, int x0, int y0) {
        Map<Integer, Integer> count = new HashMap<>();
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                count.merge(ground.getRGB(x0 + x, y0 + y) & 0xFFFFFF, 1, Integer::sum);
            }
        }
        return count.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    /** Floor not reached from any of those tiles (its ways in), walking: rock (rooms drawn that nobody gets to). */
    static void reach(char[][] cells, List<int[]> starts, int w, int h) {
        boolean[][] seen = new boolean[h * 2][w * 2];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int[] s : starts) {
            for (int q = 0; q < 4; q++) {
                int bx = s[0] * 2 + (q & 1), bz = s[1] * 2 + (q >> 1);
                if (bz >= 0 && bz < h * 2 && bx >= 0 && bx < w * 2 && cells[bz][bx] != SOLID && cells[bz][bx] != VOID && !seen[bz][bx]) {
                    seen[bz][bx] = true;
                    queue.add(new int[]{bx, bz});
                }
            }
        }
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : ways) {
                int bx = p[0] + d[0], bz = p[1] + d[1];
                if (bz >= 0 && bz < h * 2 && bx >= 0 && bx < w * 2 && cells[bz][bx] != SOLID && cells[bz][bx] != VOID && !seen[bz][bx]) {
                    seen[bz][bx] = true;
                    queue.add(new int[]{bx, bz});
                }
            }
        }
        int lost = 0;
        for (int bz = 0; bz < h * 2; bz++) {
            for (int bx = 0; bx < w * 2; bx++) {
                if ((cells[bz][bx] == FLOOR || cells[bz][bx] == NICHE) && !seen[bz][bx]) {
                    cells[bz][bx] = SOLID;
                    lost++;
                }
            }
        }
        if (lost > 0) System.out.println("   (" + lost + " blocks of floor nobody reaches: rock)");
    }

    /**
     * What stands down there, one picture (textures/entity/abyss/figures.png): each one's place in it (x, y, how wide, how
     * tall, how many frames side by side).
     */
    static JsonObject figures(Path res, BufferedImage abyss, BufferedImage sweetheart) throws Exception {
        BufferedImage basil = ImageIO.read(Tiled.fetch("img/characters/BS_BASIL.png", "img_img_characters_BS_BASIL.png").toFile());
        BufferedImage objects = ImageIO.read(Tiled.fetch("img/characters/BS_Objects.png", "img_img_characters_BS_Objects.png").toFile());
        BufferedImage npc = ImageIO.read(Tiled.fetch("img/characters/DW_NPC_20.png", "img_img_characters_DW_NPC_20.png").toFile());
        BufferedImage out = new BufferedImage(256, 96, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        JsonObject sprites = new JsonObject();
        // A LITTLE ONE: BS_BASIL's fifth character, turned left, its three steps.
        g.drawImage(basil.getSubimage(0, 160, 96, 32), 0, 0, null);
        sprites.add("little", rect(0, 0, 32, 32, 3));
        // LOWER 4's whirlpool turning.
        g.drawImage(abyss.getSubimage(0, 23 * T, 4 * T, T), 96, 0, null);
        sprites.add("pool", rect(96, 0, 32, 32, 4));
        // ABBI'S LAIR's picnic (BS_Objects' seventh, turned right).
        g.drawImage(objects.getSubimage(192, 192, 32, 32), 224, 0, null);
        sprites.add("picnic", rect(224, 0, 32, 32, 1));
        // The skeletons chained to LOWER 4's walls (DW_SweetheartCastle's): one, and AUBREY?'s with its bow.
        g.drawImage(sweetheart.getSubimage(12 * T, 30 * T, T, 2 * T), 0, 32, null);
        sprites.add("chained", rect(0, 32, 32, 64, 1));
        g.drawImage(sweetheart.getSubimage(13 * T, 30 * T, T, 2 * T), 32, 32, null);
        sprites.add("bow", rect(32, 32, 32, 64, 1));
        // ABBI'S EYE, left where she was (DW_NPC_20's fifth): cut round what is drawn of it.
        BufferedImage cell = npc.getSubimage(0, 256, 128, 64);
        int x0 = 128, y0 = 64, x1 = -1, y1 = -1;
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 128; x++) {
                if ((cell.getRGB(x, y) >>> 24) > 10) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        int ew = x1 - x0 + 1, eh = y1 - y0 + 1;
        g.drawImage(cell.getSubimage(x0, y0, ew, eh), 64 + (32 - ew) / 2, 32 + 32 - eh, null);
        sprites.add("eye", rect(64, 32, 32, 32, 1));
        System.out.println("   ABBI'S EYE: " + ew + " x " + eh + " pixels, at " + x0 + "," + y0 + " of its cell");
        // The rocks.
        for (int r = 0; r < ROCKS.length; r++) {
            int x = 96 + (r % 5) * 32, y = 32 + (r / 5) * 32;
            g.drawImage(abyss.getSubimage(ROCKS[r][0] * T, ROCKS[r][1] * T, T, T), x, y, null);
            sprites.add("rock" + r, rect(x, y, 32, 32, 1));
        }
        g.dispose();
        ImageIO.write(out, "png", res.resolve("textures/entity/abyss/figures.png").toFile());
        return sprites;
    }

    static JsonArray rect(int... v) {
        JsonArray a = new JsonArray();
        for (int i : v) a.add(i);
        return a;
    }
}
