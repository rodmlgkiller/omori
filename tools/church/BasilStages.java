import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * The way to BASIL's house, the OLD SHOE's cave and the house as they get later in OMORI's story (the user, 2026-12-16:
 * "tanto el tramo hacia la casa de basil como el interior de la cueva y su casa va cambiando a medida que avanza la historia
 * en omori [...] primer cambio como en el juego y cuando esten todas las keys correctas desbloqueadas hace el cambio
 * completo como en el juego"): other looks of the mod's maps 96, 97 and 98, each its own files beside theirs
 * (headspace/97_s1.json, textures/headspace/97_s1.png, _things.png, _built.bin, _built.png, _moving.json, _moving.png),
 * which the mod draws in their place (headspace/BasilStage). Where everything is and where one walks stay as they are.
 * <pre>
 *   stage 1   97_s1  map 357, OLD SHOE ENTRANCE (ALT I): pale ground, most trees dead, the rest alive
 *             96_s1  its path, where OMORI changes nothing yet: a very few of its trees bare (the user's)
 *             98_s1  map 431, OLD SHOE INTERIOR ROT: the room faded, a stain on its floor, weeds between its boards
 *   stage 2   96_s2  what map 497, PATH TO BASIL (BS), does to its path: the forest dying tree by tree on the way
 *                    down, its ground losing its green; no picnic
 *             97_s2  map 358, OLD SHOE ENTRANCE (ALT II): everything dead, the water red (the black hands: the mod's own)
 *             98_s2  map 434, OLD SHOE INTERIOR VOID: most of the floor gone, black growing in from the walls
 * </pre>
 * The dead forest's tilesets (DW_DeadForest, DW_DeadForest2) are DW_VastForest's redrawn, tile for tile under the same
 * numbers: so each thing's picture is that of its own tile there, and the grounds (97's painted by hand for the mod: its
 * shapes stay) are recoloured colour by colour, each by what OMORI puts there most where it had that colour.
 */
public final class BasilStages {
    static final int COLS = 32;
    /** DW_VastForest's standing things in the maps' atlases: tile x, y, tiles wide, tall. The trees first. */
    static final int[] TREE = {19, 0, 2, 2}, NARROW = {21, 0, 1, 2}, WATER_TREE = {1, 22, 3, 3};
    static final int[][] STAMPS = {TREE, NARROW, WATER_TREE, {16, 0, 1, 1}, {8, 11, 1, 1}, {4, 8, 4, 3}, {0, 20, 1, 1}, {1, 20, 1, 1}, {1, 21, 1, 1}};
    /** DW_DeadForest's tree still in leaf but grey (map 497's lower half). */
    static final int[] GREY = {13, 3, 2, 2};
    /** 358's water (DW_DeadForest 542, 543, 574), each so long (ms). The forest's own: textures/headspace/water.png. */
    static final int[][] RED_WATER = {{542, 300}, {543, 300}, {574, 300}};
    /** Map 96: the rows the forest begins to die at and is all dead at (497 does it from row 30 to 130 of its 200; 96 has 80, the mound at 60). */
    static final int DIE_FROM = 8, DIE_TO = 52;
    /** How many of map 96's trees are bare at the first change, from its mound on (1: all). */
    static final double FEW = 0.1;
    /** The ground's steps of colour on the way down (497 has bands; these are narrower). */
    static final int BANDS = 11;
    /** The picnic's tiles in 96 (x0, y0, x1, y1), gone in 497. */
    static final int[] PICNIC = {9, 22, 13, 26};
    /** The looks' tints (HsMap.tint), after OMORI's lighting overlay over each, lightened to be played in. */
    static final double TINT_357 = 0.58, TINT_358 = 0.46, TINT_PATH = 0.8, TINT_VOID = 0.72;

    final Path dl, assets;
    final Img live, dead1, dead2, water;
    final List<String> notes = new ArrayList<>();

    BasilStages(Path dl, Path assets) throws IOException {
        this.dl = dl;
        this.assets = assets;
        live = Img.read(dl.resolve("img/tilesets/DW_VastForest.png"));
        dead1 = Img.read(dl.resolve("img/tilesets/DW_DeadForest.png"));
        dead2 = Img.read(dl.resolve("img/tilesets/DW_DeadForest2.png"));
        water = Img.read(assets.resolve("textures/headspace/water.png"));
    }

    static Img tiles(Img set, int[] s) {
        return set.sub(s[0] * 32, s[1] * 32, s[2] * 32, s[3] * 32).loose();
    }

    // ---------------------------------------------------------------- colours

    /** What each colour of one picture becomes in another: votes, pixel by pixel. */
    static final class Colours {
        final Map<Integer, Map<Integer, Integer>> votes = new HashMap<>();
        final Map<Integer, Integer> missing = new TreeMap<>();

        void vote(Img from, Img to) {
            for (int k = 0; k < from.p.length; k++) {
                if ((from.p[k] >>> 24) >= 128 && (to.p[k] >>> 24) >= 128) {
                    votes.computeIfAbsent(from.p[k] | 0xFF000000, c -> new HashMap<>()).merge(to.p[k] | 0xFF000000, 1, Integer::sum);
                }
            }
        }

        /** The colour it becomes most; one never seen: moved as the nearest one seen is. */
        int of(int c) {
            int key = c | 0xFF000000;
            Map<Integer, Integer> v = votes.get(key);
            if (v != null) {
                return c & 0xFF000000 | best(v) & 0xFFFFFF;
            }
            missing.merge(key, 1, Integer::sum);
            int near = 0, least = Integer.MAX_VALUE;
            for (int o : votes.keySet()) {
                int d = distance(o, key);
                if (d < least || d == least && o < near) {
                    least = d;
                    near = o;
                }
            }
            if (near == 0) {
                return c;
            }
            int to = best(votes.get(near)), out = c & 0xFF000000;
            for (int s = 0; s < 24; s += 8) {
                out |= Math.max(0, Math.min(255, (key >> s & 255) + (to >> s & 255) - (near >> s & 255))) << s;
            }
            return out;
        }

        static int best(Map<Integer, Integer> v) {
            return v.entrySet().stream().max(Comparator.comparingInt((Map.Entry<Integer, Integer> e) -> e.getValue()).thenComparing(Map.Entry::getKey)).get().getKey();
        }

        Img on(Img img) {
            Img o = img.copy();
            for (int k = 0; k < o.p.length; k++) {
                if ((o.p[k] >>> 24) > 0) {
                    o.p[k] = of(o.p[k]);
                }
            }
            return o;
        }
    }

    static int distance(int a, int b) {
        int r = (a >> 16 & 255) - (b >> 16 & 255), g = (a >> 8 & 255) - (b >> 8 & 255), l = (a & 255) - (b & 255);
        return r * r + g * g + l * l;
    }

    static int mix(int a, int b, double f) {
        int out = a & 0xFF000000;
        for (int s = 0; s < 24; s += 8) {
            out |= (int) Math.round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s;
        }
        return out;
    }

    static Img mix(Img a, Img b, double f) {
        Img o = a.copy();
        for (int k = 0; k < o.p.length; k++) {
            if ((o.p[k] >>> 24) > 0) {
                o.p[k] = mix(a.p[k], b.p[k], f);
            }
        }
        return o;
    }

    /**
     * The grounds' colours: what stands at each pixel of map 97's ground layers and of the later map's (the two are one
     * layout), then, for the colours not met there, the two tilesets' tiles that have the same outline.
     */
    Colours ground(Tmap now, Tmap later, Img deadSet) {
        Colours c = new Colours();
        c.vote(now.layer(BasilCave.E, BasilCave.L2, BasilCave.L4), later.layer("GROUND - I", "GROUND - II", "GROUND- IV"));
        tilesets(deadSet).votes.forEach((k, v) -> c.votes.putIfAbsent(k, v));
        return c;
    }

    /** The colours of the tiles drawn alike in both tilesets (the same outline), all of them. */
    Colours tilesets(Img deadSet) {
        Colours c = new Colours();
        for (int ty = 0; ty < 32; ty++) {
            for (int tx = 0; tx < 32; tx++) {
                Img a = live.sub(tx * 32, ty * 32, 32, 32), b = deadSet.sub(tx * 32, ty * 32, 32, 32);
                int both = 0, either = 0;
                for (int k = 0; k < 1024; k++) {
                    boolean x = (a.p[k] >>> 24) >= 128, y = (b.p[k] >>> 24) >= 128;
                    both += x && y ? 1 : 0;
                    either += x || y ? 1 : 0;
                }
                if (either > 0 && both >= either * 0.97) {
                    c.vote(a, b);
                }
            }
        }
        return c;
    }

    /** The grass's and flowers' colours (BasilCave.DECOR's tiles). */
    Colours decor(Img deadSet) {
        Colours c = new Colours();
        for (String t : BasilCave.DECOR) {
            String[] at = t.split(",");
            int x = Integer.parseInt(at[0]) * 32, y = Integer.parseInt(at[1]) * 32;
            c.vote(live.sub(x, y, 32, 32), deadSet.sub(x, y, 32, 32));
        }
        tilesets(deadSet).votes.forEach((k, v) -> c.votes.putIfAbsent(k, v));
        return c;
    }

    static String hex(Map<Integer, Integer> m) {
        StringBuilder b = new StringBuilder();
        m.entrySet().stream().sorted((a, z) -> z.getValue() - a.getValue()).limit(8).forEach(e -> b.append(String.format("%06X x%d ", e.getKey() & 0xFFFFFF, e.getValue())));
        return b.isEmpty() ? "none" : b.toString().trim();
    }

    // ---------------------------------------------------------------- things

    /** A map's things, each with the picture it has (cut from its atlas), to be given others and packed again. */
    static final class Things {
        final List<int[]> at = new ArrayList<>();
        final List<Img> pic = new ArrayList<>();
        final java.util.Set<Integer> gone = new java.util.TreeSet<>();

        static Things of(JsonObject json, Img atlas) {
            Things t = new Things();
            for (JsonElement e : json.getAsJsonArray("things")) {
                JsonArray a = e.getAsJsonArray();
                if (a.size() != 9) {
                    throw new IllegalStateException("a moving thing: " + a);
                }
                int[] v = new int[9];
                for (int i = 0; i < 9; i++) {
                    v[i] = a.get(i).getAsInt();
                }
                t.at.add(v);
                t.pic.add(atlas.sub(v[0], v[1], v[2], v[3]).loose());
            }
            return t;
        }

        /** Another picture for a thing, laid (dx, dy) from where its own began. */
        void put(int i, Img img, int dx, int dy) {
            int[] v = at.get(i);
            v[4] += dx;
            v[5] += dy;
            v[2] = img.w;
            v[3] = img.h;
            pic.set(i, img);
        }

        /** One not there in this look: it keeps its place in the list (the mod knows things by it: Headspace.buried), "gone". */
        void remove(int i) {
            put(i, new Img(1, 1), 0, 0);
            gone.add(i);
        }

        Img pack(JsonObject json) {
            Atlas atlas = new Atlas();
            int[] id = new int[at.size()];
            for (int i = 0; i < id.length; i++) {
                id[i] = atlas.add(pic.get(i));
            }
            atlas.pack(512);
            Img sheet = atlas.image();
            JsonArray out = new JsonArray();
            for (int i = 0; i < id.length; i++) {
                int[] v = at.get(i);
                v[0] = atlas.ax[id[i]];
                v[1] = atlas.ay[id[i]];
                JsonArray a = new JsonArray();
                for (int n : v) {
                    a.add(n);
                }
                out.add(a);
            }
            json.add("things", out);
            if (!gone.isEmpty()) {
                JsonArray g = new JsonArray();
                gone.forEach(g::add);
                json.add("gone", g);
            }
            json.addProperty("atlasWidth", sheet.w);
            json.addProperty("atlasHeight", sheet.h);
            return sheet;
        }
    }

    /** Which of DW_VastForest's standing drawings a thing's picture is, or null. */
    int[] stampOf(Img pic) {
        for (int[] s : STAMPS) {
            Img t = tiles(live, s).hard();
            int[] b = t.bounds();
            if (b == null || b[2] != pic.w || b[3] != pic.h) {
                continue;
            }
            int same = 0, all = 0;
            for (int y = 0; y < pic.h; y++) {
                for (int x = 0; x < pic.w; x++) {
                    int c = t.get(b[0] + x, b[1] + y);
                    if ((c >>> 24) >= 128) {
                        all++;
                        same += pic.get(x, y) == c ? 1 : 0;
                    }
                }
            }
            if (same >= all * 0.9) {
                return s;
            }
        }
        return null;
    }

    /** A thing given the drawing at a tile of a set instead of the living one at s: where that is drawn in the same tiles. */
    void swap(Things t, int i, int[] s, Img set, int[] tile) {
        int[] b = tiles(live, s).hard().bounds(), d = tiles(set, tile).hard().bounds();
        t.put(i, tiles(set, tile).hard().sub(d[0], d[1], d[2], d[3]).loose(), d[0] - b[0], d[1] - b[1]);
        // (A bare trunk is no wider than it was.)
        t.at.get(i)[7] = Math.min(t.at.get(i)[7], d[2] / 2);
    }

    /** Whether the later map still has the living drawing where the thing stands: its pixels in that map's picture. */
    static boolean alive(Img later, Img pic, int left, int top) {
        int same = 0, all = 0;
        // (Its top half: the lower one is behind the next row's trees.)
        for (int y = 0; y < pic.h / 2; y++) {
            for (int x = 0; x < pic.w; x++) {
                int c = pic.get(x, y);
                if ((c >>> 24) < 128 || left + x < 0 || top + y < 0 || left + x >= later.w || top + y >= later.h) {
                    continue;
                }
                all++;
                same += later.get(left + x, top + y) == c ? 1 : 0;
            }
        }
        return all > 0 && same * 2 > all;
    }

    /** A number from 0 to 1 out of a place, always the same. */
    static double roll(int x, int y) {
        long v = x * 73856093L ^ y * 19349663L ^ 0x5DEECE66DL;
        v ^= v >>> 33;
        v *= 0xff51afd7ed558ccdL;
        v ^= v >>> 33;
        return (v >>> 11) / (double) (1L << 53);
    }

    // ---------------------------------------------------------------- the files

    JsonObject json(String name) throws IOException {
        return JsonParser.parseString(Files.readString(assets.resolve("headspace/" + name + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    Img picture(String name) throws IOException {
        return Img.read(assets.resolve("textures/headspace/" + name + ".png"));
    }

    void save(JsonObject json, String key, String bgm, double tint) throws IOException {
        json.addProperty("key", key);
        json.addProperty("bgm", bgm);
        json.remove("tint");
        if (tint < 1) {
            json.addProperty("tint", tint);
        }
        Files.writeString(assets.resolve("headspace/" + key + ".json"), new Gson().toJson(json), StandardCharsets.UTF_8);
    }

    /** A map's moving tiles as the mod reads them: one kind, one layer, these frames; on those tiles. */
    void moving(String key, String about, List<Img> frames, List<Integer> lasting, JsonArray tiles) throws IOException {
        Img cells = new Img(32 * 16, 32);
        JsonArray turn = new JsonArray();
        for (int f = 0; f < frames.size(); f++) {
            int same = f;
            for (int g = f - 1; g >= 0; g--) {
                same = Arrays.equals(frames.get(g).p, frames.get(f).p) ? g : same;
            }
            cells.blit(frames.get(f), f * 32, 0);
            JsonArray one = new JsonArray();
            one.add(same);
            one.add(lasting.get(f));
            turn.add(one);
        }
        JsonArray layers = new JsonArray(), kinds = new JsonArray();
        layers.add(turn);
        kinds.add(layers);
        JsonObject json = new JsonObject();
        json.addProperty("about", about);
        json.add("kinds", kinds);
        json.add("tiles", tiles);
        cells.write(assets.resolve("textures/headspace/" + key + "_moving.png"));
        Files.writeString(assets.resolve("headspace/" + key + "_moving.json"), new Gson().toJson(json), StandardCharsets.UTF_8);
    }

    static boolean wet(Img painted, Img water, int x, int y) {
        int c = painted.get(x, y);
        return (c >>> 24) >= 128 && c == water.get(Math.floorMod(x, 32), Math.floorMod(y, 32));
    }

    // ---------------------------------------------------------------- the clearing and its cave (97)

    /**
     * Map 97 as 357 (stage 1) or 358 (stage 2) has it: its ground recoloured, its water theirs, each tree dead where theirs
     * is, the water's trees gone in 358; the cave's model made again over that ground.
     */
    void cave(int stage) throws IOException {
        String key = "97_s" + stage;
        Tmap now = Tmap.load(dl, "97"), later = Tmap.load(dl, stage == 1 ? "357" : "358");
        Img set = stage == 1 ? dead2 : dead1;
        Colours c = ground(now, later, set);
        Img painted = picture("97"), ground = c.on(painted);
        // Its water: the forest's picture found in it tile by tile, the later map's put in its place.
        List<Img> frames = new ArrayList<>();
        List<Integer> lasting = new ArrayList<>();
        Tmap.Ts lake = later.set(later.gid("GROUND - I", 9, 9));
        JsonObject lakeJson = JsonParser.parseString(Files.readString(Tmap.find(dl.resolve("maps"), lake.name() + ".json"))).getAsJsonObject();
        for (int[] f : stage == 1 ? animation(lakeJson, later.local("GROUND - I", 9, 9)) : List.of(RED_WATER)) {
            frames.add(lake.img().sub(f[0] % lake.cols() * 32, f[0] / lake.cols() * 32, 32, 32).loose().onto(0));
            lasting.add(f[1]);
        }
        JsonArray tiles = new JsonArray();
        int px = 0;
        for (int ty = 0; ty < now.h; ty++) {
            for (int tx = 0; tx < now.w; tx++) {
                int n = 0;
                for (int y = ty * 32; y < ty * 32 + 32; y++) {
                    for (int x = tx * 32; x < tx * 32 + 32; x++) {
                        if (wet(painted, water, x, y)) {
                            ground.set(x, y, frames.get(0).get(x % 32, y % 32));
                            n++;
                        }
                    }
                }
                if (n > 0) {
                    JsonArray t = new JsonArray();
                    t.add(tx);
                    t.add(ty);
                    t.add(0);
                    tiles.add(t);
                    px += n;
                }
            }
        }
        // What floats in the forest's water and not in the later map's (358 has nothing in it): water there too.
        int floating = 0;
        Img after = later.layer("GROUND - I", "GROUND - II", "GROUND- IV");
        for (int y = 0; y < ground.h; y++) {
            for (int x = 0; x < ground.w; x++) {
                int w0 = frames.get(0).get(x % 32, y % 32);
                if (stage == 2 && ground.get(x, y) != w0 && after.get(x, y) == w0 && round(painted, x, y)) {
                    ground.set(x, y, w0);
                    floating++;
                }
            }
        }
        if (stage == 2) {
            stain(ground, later);
        }
        ground.write(assets.resolve("textures/headspace/" + key + ".png"));
        moving(key, "Map 97's water at stage " + stage + " (tools/church/BasilStages): per kind, its layers (bottom first), each its frames [cell of " + key
                + "_moving.png, ms]; tiles [x, y, kind].", frames, lasting, tiles);

        // Its things.
        JsonObject json = json("97");
        Things things = Things.of(json, picture("97_things"));
        Img seen = later.layer(later.layers.keySet().stream().filter(l -> !l.startsWith("COLL") && !shade(later, l)).toArray(String[]::new));
        Colours small = decor(set);
        int deadTrees = 0, aliveTrees = 0, gone = 0, other = 0, plain = 0;
        for (int i = things.at.size() - 1; i >= 0; i--) {
            Img pic = things.pic.get(i);
            int[] s = stampOf(pic), v = things.at.get(i);
            if (stage == 2 && (s == WATER_TREE || afloat(after, frames.get(0), v))) {
                // (What floats in the water too, the dumbbells: 358 has nothing in it but the hands.)
                things.remove(i);
                gone++;
            } else if (s == TREE || s == NARROW || s == WATER_TREE) {
                if (alive(seen, pic, v[4], v[5])) {
                    aliveTrees++;
                } else {
                    swap(things, i, s, set, s);
                    deadTrees++;
                }
            } else if (s != null) {
                swap(things, i, s, set, s);
                other++;
            } else {
                things.put(i, small.on(pic), 0, 0);
                plain++;
            }
        }
        notes.add(key + ": " + px + " px of water on " + tiles.size() + " tiles (" + floating + " px of what floated in it), " + deadTrees + " trees dead, " + aliveTrees
                + " alive, " + gone + " gone; " + other + " other drawings, " + plain + " tufts and flowers recoloured; colours never met: " + hex(c.missing));
        things.pack(json).write(assets.resolve("textures/headspace/" + key + "_things.png"));
        save(json, key, stage == 1 ? "" : "theme_basil", stage == 1 ? TINT_357 : TINT_358);

        for (int y = 0; y < now.h; y++) {
            for (int x = 0; x < now.w; x++) {
                int a = now.local(BasilCave.SHADE, x, y), b = later.local(stage == 1 ? "ABOVE ALL - III" : "ABOVE ALL - II", x, y);
                if (a != b && (BasilCave.POOLS.contains(a) || BasilCave.POOLS.contains(b) || a == BasilCave.BEAM_END || b == BasilCave.BEAM_END)) {
                    notes.add(key + ": the light at " + x + "," + y + " differs: " + a + " in 97, " + b + " there");
                }
            }
        }
        BasilCave cave = new BasilCave(now, assets);
        cave.lit = ground;
        cave.build(false);
        cave.mesh.write(assets, key, 512);
    }

    /** Whether a layer is the map's shade (general_use's see-through black over everything). */
    static boolean shade(Tmap m, String layer) {
        int n = 0;
        for (int y = 0; y < m.h; y++) {
            for (int x = 0; x < m.w; x++) {
                n += m.local(layer, x, y) == 224 ? 1 : 0;
            }
        }
        return n > m.w * m.h / 4;
    }

    /** Whether the later map has water over most of where a thing is drawn. */
    static boolean afloat(Img after, Img water, int[] v) {
        int wet = 0;
        for (int y = v[5]; y < v[5] + v[3]; y++) {
            for (int x = v[4]; x < v[4] + v[2]; x++) {
                if (x >= 0 && y >= 0 && x < after.w && y < after.h && after.get(x, y) == water.get(x % 32, y % 32)) {
                    wet++;
                }
            }
        }
        return wet * 4 > v[2] * v[3] * 3;
    }

    /** Whether there is water on three sides of a pixel at least, not far (something floating in it). */
    boolean round(Img painted, int x, int y) {
        int sides = 0;
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int d = 1; d <= 28; d++) {
                if (wet(painted, water, x + s[0] * d, y + s[1] * d)) {
                    sides++;
                    break;
                }
            }
        }
        return sides >= 3;
    }

    static List<int[]> animation(JsonObject tileset, int tile) {
        List<int[]> out = new ArrayList<>();
        JsonElement tiles = tileset.get("tiles");
        JsonObject t = null;
        if (tiles.isJsonObject()) {
            t = tiles.getAsJsonObject().getAsJsonObject("" + tile);
        } else {
            for (JsonElement e : tiles.getAsJsonArray()) {
                if (e.getAsJsonObject().get("id").getAsInt() == tile) {
                    t = e.getAsJsonObject();
                }
            }
        }
        for (JsonElement f : t.getAsJsonArray("animation")) {
            out.add(new int[]{f.getAsJsonObject().get("tileid").getAsInt(), f.getAsJsonObject().get("duration").getAsInt()});
        }
        return out;
    }

    /** 358's black under the shoe's door: on the ground. */
    void stain(Img ground, Tmap later) {
        int n = 0;
        for (String l : later.layers.keySet()) {
            if (l.startsWith("COLL") || shade(later, l)) {
                continue;
            }
            for (int y = 12; y <= 13; y++) {
                for (int x = 9; x <= 13; x++) {
                    long g = later.gid(l, x, y);
                    if (g == 0) {
                        continue;
                    }
                    Img t = later.tile(g);
                    for (int k = 0; k < 1024; k++) {
                        if ((t.p[k] >>> 24) >= 128 && (t.p[k] & 0xFFFFFF) == 0) {
                            ground.set(x * 32 + k % 32, y * 32 + k / 32, 0xFF000000);
                            n++;
                        }
                    }
                }
            }
        }
        notes.add("97_s2: " + n + " px of black at the shoe's door");
    }

    // ---------------------------------------------------------------- the path (96)

    /** How far gone the forest is at a map pixel row of 96, 0 to 1. */
    static double gone(double py) {
        return Math.max(0, Math.min(1, (py / 32 - DIE_FROM) / (DIE_TO - DIE_FROM)));
    }

    /** A colour as dark as the way is that far gone (497 gets darker on the way down): TINT_PATH at its end. */
    static int darker(int c, double f) {
        return mix(c, 0, f * (1 - TINT_PATH));
    }

    static Img darker(Img img, double f) {
        Img o = img.copy();
        for (int k = 0; k < o.p.length; k++) {
            if ((o.p[k] >>> 24) > 0) {
                o.p[k] = darker(o.p[k], f);
            }
        }
        return o;
    }

    /** The same in the ground's steps. */
    static double band(double py) {
        return Math.round(gone(py) * (BANDS - 1)) / (double) (BANDS - 1);
    }

    /**
     * Map 96 as 497 treats its path: from row DIE_FROM down to DIE_TO its trees die one by one (a place's roll), first to
     * bare trunks among the living, then the living left grey; the ground and what grows on it lose their green in steps;
     * no picnic; the mound's own pictures as far gone as its rows.
     */
    void path() throws IOException {
        Colours c = ground(Tmap.load(dl, "97"), Tmap.load(dl, "358"), dead1), small = decor(dead1);
        JsonObject json = json("96");
        Img ground = picture("96");
        JsonArray g = json.getAsJsonArray("grass");
        int gx = g.get(0).getAsInt() * 32, gy = g.get(1).getAsInt() * 32, cleared = 0;
        for (int y = PICNIC[1] * 32; y < (PICNIC[3] + 1) * 32; y++) {
            for (int x = PICNIC[0] * 32; x < (PICNIC[2] + 1) * 32; x++) {
                int grass = ground.get(gx + x % 32, gy + y % 32);
                if (ground.get(x, y) != grass) {
                    ground.set(x, y, grass);
                    cleared++;
                }
            }
        }
        Img gone = c.on(ground);
        for (int y = 0; y < ground.h; y++) {
            // (A whole row of tiles alike.)
            double f = band(y / 32 * 32 + 16);
            for (int x = 0; x < ground.w; x++) {
                ground.set(x, y, darker(mix(ground.get(x, y), gone.get(x, y), f), f));
            }
        }
        ground.write(assets.resolve("textures/headspace/96_s2.png"));
        bands(json, ground, c, gx / 32, gy / 32);
        Things things = Things.of(json, picture("96_things"));
        int trunks = 0, grey = 0, alive = 0, plain = 0, off = 0;
        for (int i = things.at.size() - 1; i >= 0; i--) {
            int[] v = things.at.get(i);
            Img pic = things.pic.get(i);
            int foot = v[5] + v[3], mid = v[4] + v[2] / 2;
            double f = gone(foot);
            int[] s = stampOf(pic);
            if (s == TREE || s == NARROW) {
                // (497: bare trunks from the first tenth on, hardly any in leaf at the end; what is left in leaf grey from two thirds on.)
                if (roll(v[4], v[5]) < f) {
                    swap(things, i, s, dead1, s);
                    trunks++;
                } else if (f > 0.6 && s == TREE) {
                    swap(things, i, s, dead1, GREY);
                    grey++;
                } else {
                    alive++;
                }
            } else if (s == null && v[8] == 0 && mid / 32 >= PICNIC[0] && mid / 32 <= PICNIC[2] && foot / 32 >= PICNIC[1] && foot / 32 <= PICNIC[3] + 1) {
                things.remove(i);
                off++;
            } else if (s != null) {
                int[] b = tiles(live, s).hard().bounds(), d = tiles(dead1, s).hard().bounds();
                if (Arrays.equals(b, d)) {
                    things.put(i, mix(pic, tiles(dead1, s).hard().sub(d[0], d[1], d[2], d[3]).loose(), band(foot)), 0, 0);
                } else if (f > 0.5) {
                    swap(things, i, s, dead1, s);
                }
                plain++;
            } else {
                things.put(i, mix(pic, small.on(pic), band(foot)), 0, 0);
                plain++;
            }
            things.pic.set(i, darker(things.pic.get(i), band(foot)));
        }
        things.pack(json).write(assets.resolve("textures/headspace/96_s2_things.png"));
        // (Where the picnic's basket and food stood, one walks.)
        JsonArray cells = json.getAsJsonArray("cells");
        for (int y = PICNIC[1]; y <= PICNIC[3]; y++) {
            char[] row = cells.get(y).getAsString().toCharArray();
            for (int x = PICNIC[0]; x <= PICNIC[2]; x++) {
                row[x] = row[x] == 'o' ? '.' : row[x];
            }
            cells.set(y, new com.google.gson.JsonPrimitive(new String(row)));
        }
        notes.add("96_s2: " + cleared + " px of the picnic off the ground, " + off + " of its things; " + trunks + " trees bare, " + grey + " grey, " + alive + " alive; " + plain
                + " other things recoloured; colours never met: " + hex(c.missing));
        // The mound: its pictures (the forest's cliff, its grass) as far gone as its rows; its shape as it is.
        Img built = picture("96_built");
        double f = band((BasilMound.IN0 + 2) * 32);
        darker(mix(built, c.on(built), f), f).write(assets.resolve("textures/headspace/96_s2_built.png"));
        Files.copy(assets.resolve("headspace/96_built.bin"), assets.resolve("headspace/96_s2_built.bin"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        save(json, "96_s2", "fat_cemetary", 1);
    }

    /**
     * Map 96 at the first change (the user, 2026-12-16: "que en la etapa 1 ya haya algunos muy pocos arboles secos por fuera
     * de la cueva y en el camino hacia esta"; OMORI has none there until 497): a very few of its trees bare, as 357's are,
     * more of them the nearer the mound, FEW of them all round it. They are the first of those that die at the last change;
     * all the rest, its ground, its flowers and its picnic, as ever.
     */
    void pathFirst() throws IOException {
        JsonObject json = json("96");
        JsonArray cells = json.getAsJsonArray("cells");
        Things things = Things.of(json, picture("96_things"));
        int bare = 0, near = 0, trees = 0;
        StringBuilder where = new StringBuilder();
        for (int i = things.at.size() - 1; i >= 0; i--) {
            int[] v = things.at.get(i), s = stampOf(things.pic.get(i));
            if (s != TREE && s != NARROW) {
                continue;
            }
            trees++;
            int foot = v[5] + v[3], tx = (v[4] + v[2] / 2) / 32, ty = (foot - 1) / 32;
            if (roll(v[4], v[5]) >= gone(foot) * FEW) {
                continue;
            }
            swap(things, i, s, dead2, s);
            bare++;
            boolean by = false;
            for (int y = Math.max(0, ty - 1); y <= Math.min(cells.size() - 1, ty + 1); y++) {
                for (int x = Math.max(0, tx - 1); x <= Math.min(cells.get(y).getAsString().length() - 1, tx + 1); x++) {
                    by |= cells.get(y).getAsString().charAt(x) == '.';
                }
            }
            if (by) {
                near++;
                where.append(' ').append(tx).append(',').append(ty);
            }
        }
        things.pack(json).write(assets.resolve("textures/headspace/96_s1_things.png"));
        for (String same : new String[]{"textures/headspace/96%s.png", "textures/headspace/96%s_built.png", "headspace/96%s_built.bin"}) {
            Files.copy(assets.resolve(String.format(same, "")), assets.resolve(String.format(same, "_s1")), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        save(json, "96_s1", json.get("bgm").getAsString(), 1);
        notes.add("96_s1: " + bare + " of " + trees + " trees bare, " + near + " of them by where one walks:" + where);
    }

    /**
     * Its raised ground, which the mod draws with one tile of grass and one face of cliff everywhere, as far gone as its
     * rows: each row's step ("bands"), a tile of plain grass as that step has it ("grassRows"), and the cliff's face at
     * every step, one under the other (96_s2_cliff.png).
     */
    void bands(JsonObject json, Img ground, Colours c, int gx, int gy) throws IOException {
        Img cliff = picture("cliff"), strip = new Img(32, 32 * BANDS);
        Img plain = picture("96").sub(gx * 32, gy * 32, 32, 32).loose(), dead = c.on(plain);
        int[][] grass = new int[BANDS][];
        int h = ground.h / 32, w = ground.w / 32;
        for (int b = 0; b < BANDS; b++) {
            double f = b / (double) (BANDS - 1);
            strip.blit(darker(mix(cliff, c.on(cliff), f), f), 0, b * 32);
            Img wanted = darker(mix(plain, dead, f), f);
            for (int y = 0; y < h && grass[b] == null; y++) {
                for (int x = 0; x < w && grass[b] == null; x++) {
                    if (Arrays.equals(ground.sub(x * 32, y * 32, 32, 32).p, wanted.p)) {
                        grass[b] = new int[]{x, y};
                    }
                }
            }
            if (grass[b] == null) {
                throw new IllegalStateException("no tile of plain grass at step " + b);
            }
        }
        strip.write(assets.resolve("textures/headspace/96_s2_cliff.png"));
        JsonArray rows = new JsonArray(), tiles = new JsonArray();
        for (int y = 0; y < h; y++) {
            int b = (int) Math.round(band(y * 32 + 16) * (BANDS - 1));
            rows.add(b);
            JsonArray t = new JsonArray();
            t.add(grass[b][0]);
            t.add(grass[b][1]);
            tiles.add(t);
        }
        json.add("bands", rows);
        json.add("grassRows", tiles);
    }

    /** The forest's sky with its purple a slightly brown grey, its stars and furniture as pale (the mod lays it over the sky: client/DrySky). */
    void sky() throws IOException {
        Img sky = Img.read(assets.resolve("textures/neighbors/space.png")), dry = new Img(sky.w, sky.h);
        for (int i = 0; i < sky.p.length; i++) {
            dry.p[i] = sky.p[i] == 0xFFFFFFFF ? SKY_LINES : SKY_GREY;
        }
        dry.write(assets.resolve("textures/neighbors/space_dry.png"));
    }

    static final int SKY_GREY = 0xFF7F766C, SKY_LINES = 0xFFE6DFD5;

    // ---------------------------------------------------------------- the house (98)

    BasilHouse room(int stage) throws IOException {
        Tmap rot = BasilHouse.rot(Tmap.load(dl, "431"));
        return new BasilHouse(stage == 1 ? rot : BasilHouse.eaten(Tmap.load(dl, "434")), rot, stage);
    }

    void house(int stage, Path out) throws IOException {
        String key = "98_s" + stage;
        BasilHouse h = room(stage);
        h.build(false);
        JsonObject json = h.data(assets, key);
        // (OMORI plays BASIL's theme in 434 slowed to three fifths; in 431, too low to be heard.)
        save(json, key, stage == 1 ? "" : "theme_basil_slow", stage == 1 ? 1 : TINT_VOID);
        Img ground = new Img(json.get("width").getAsInt() * 32, json.get("height").getAsInt() * 32);
        Arrays.fill(ground.p, 0xFF000000);
        ground.write(assets.resolve("textures/headspace/" + key + ".png"));
        if (stage == 1) {
            // (431's stove: its fire all but out.)
            List<Img> embers = new ArrayList<>();
            for (int f = 908; f <= 910; f++) {
                embers.add(dead2.sub(f % COLS * 32, f / COLS * 32, 32, 32).loose());
            }
            moving(key, "The embers in BASIL's stove at stage 1 (tools/church/BasilStages; DW_DeadForest2 908, 909, 910).", embers, List.of(400, 400, 400), new JsonArray());
        }
        h.notes.forEach(n -> notes.add(key + ": " + n));
        Files.createDirectories(out);
        BasilHouse v = room(stage);
        v.build(true);
        v.views(out.resolve(key + "_views.png"));
    }

    // ---------------------------------------------------------------- the black hands (358)

    /** Where 358's black hands come up, in the mod's map 97: each one's foot as drawn, or the nearest water of the mod's pond with half a block of it round (px of the map). */
    void hands() throws IOException {
        Tmap later = Tmap.load(dl, "358");
        Img painted = picture("97");
        StringBuilder b = new StringBuilder();
        for (int y = 0; y < later.h; y++) {
            for (int x = 0; x < later.w; x++) {
                long g = later.gid("GROUND - V", x, y);
                if (g == 0 || !later.set(g).name().startsWith("Hallucination")) {
                    continue;
                }
                int fx = x * 32 + 16, fy = y * 32 + 28, bx = 0, by = 0;
                double best = 1e9;
                for (int py = 0; py < painted.h; py++) {
                    for (int px = 0; px < painted.w; px++) {
                        double d = Math.hypot(px - fx, py - fy);
                        if (d < best && wet(painted, water, px, py) && wet(painted, water, px - 10, py) && wet(painted, water, px + 10, py)
                                && wet(painted, water, px, py - 10) && wet(painted, water, px, py + 10)) {
                            best = d;
                            bx = px;
                            by = py;
                        }
                    }
                }
                b.append(String.format(Locale.ROOT, "{%d, %d, %d}, ", bx, by, later.local("GROUND - V", x, y)));
                notes.add(String.format(Locale.ROOT, "hand at %d,%d kind %d: foot %d,%d to %d,%d (%.0f px)", x, y, later.local("GROUND - V", x, y), fx, fy, bx, by, best));
            }
        }
        System.out.println("HANDS " + b);
    }

    /** BasilStages &lt;omoriFiles&gt; &lt;outDir&gt; [assets]: writes the six looks into assets, views of the house into outDir. */
    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        BasilStages s = new BasilStages(dl, args.length > 2 ? Path.of(args[2]) : Path.of("src/main/resources/assets/omori"));
        s.pathFirst();
        s.path();
        s.cave(1);
        s.cave(2);
        s.house(1, out);
        s.house(2, out);
        s.hands();
        s.sky();
        s.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
