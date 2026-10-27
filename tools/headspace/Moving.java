import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * The Vast Forest's grounds' moving tiles, as OMORI animates them (its Tiled maps' tile animations: the sea and its waves on
 * the shore, PYREFLY FOREST's water, falls and glowing buds...). For each map tile whose floor (its layers under ABOVE ALL,
 * as Hs draws the ground: not what stands up, nor lights) has any, its stack of tiles there, layer over
 * layer, each with its frames (picture and time); kept where the map's ground still shows some of what moves as it was
 * drawn (each tile's first frame). The mod draws them moving under the ground where it shows them so
 * (client/HeadspaceWater). DW_VastForest's water (its tile 38, alone) is left to the mod: it finds it in the grounds itself,
 * hand-painted ones too.
 * <p>
 * Writes headspace/&lt;id&gt;_moving.json (its stacks: per kind, its layers' frames [cell, ms]; its tiles [x, y, kind])
 * and textures/headspace/&lt;id&gt;_moving.png (the cells, 32 x 32, 16 a row); removes them where nothing moves.
 * <p>
 * Usage: javac -cp gson.jar -d cls Tiled.java Hs.java Moving.java; java -cp "gson.jar;cls" Moving &lt;workDir&gt;
 * &lt;omori/src/main/resources/assets/omori&gt; ids... (workDir as Hs's; the maps and tilesets are fetched into it.)
 */
public class Moving {

    static final int T = 32, ROW = 16;
    /** Animated tiles the mod finds in the grounds on its own (alone in their stack). */
    static final Set<String> LOOSE = Set.of("DW_VastForest.json:38");
    /** The longest a stack's moving is followed (ms) to see which of its pixels change. */
    static final long LONGEST = 60000;
    /**
     * Tiles left out of a map's floor (Repaint.java drew its ground again without them): NORTH COAST's grass under the
     * trees at its edges (OMORI's canopy hid it; in 3D, squares of grass on the beach), those trees' own pieces there (they
     * stand up) and the wave piece by its pier (sand standing out over the sea).
     */
    static final Map<Integer, Set<String>> HIDDEN = Map.of(90, Set.of("DW_NorthLake.json:256", "DW_NorthLake.json:257", "DW_VastForest.json:14",
            "DW_VastForest.json:50", "DW_BeachPiece.json:0"));
    /**
     * Tiles drawn as another tile of the map, mirrored left to right (its layers flipped but the sea under them), moving
     * as it does: NORTH COAST's shore round its pier, its left side as its right (OMORI's left side was the wave piece
     * HIDDEN takes away; what was under it never moved). Repaint.java draws their ground so.
     */
    static final Map<Integer, Map<String, String>> MIRRORED = Map.of(90, Map.of("7,12", "11,12", "7,13", "11,13"));

    record Anim(int[] tiles, int[] ms, int total) {
        int at(long t) {
            long m = t % total;
            for (int k = 0; k < ms.length; k++) {
                if (m < ms[k]) return tiles[k];
                m -= ms[k];
            }
            return tiles[0];
        }
    }

    /** A tile's part drawn on a map tile: its picture (local), where in it (dx, dy), its animation (or none), whether flipped. */
    record Op(Tiled.Ts ts, int local, int dx, int dy, Anim anim, boolean flipped) {
        String key() {
            return ts.name() + ":" + local + ":" + dx + ":" + dy + (flipped ? ":flipped" : "");
        }
    }

    public static void main(String[] a) throws Exception {
        Tiled.dir = Path.of(a[0]);
        Path res = Path.of(a[1]);
        for (int i = 2; i < a.length; i++) map(Integer.parseInt(a[i]), res);
    }

    static Map<String, Map<Integer, Anim>> animations(JsonObject map) throws Exception {
        Map<String, Map<Integer, Anim>> out = new HashMap<>();
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            JsonObject t = e.getAsJsonObject();
            if (!t.has("source")) continue;
            String src = t.get("source").getAsString();
            JsonObject tj = Tiled.json(Tiled.fetch("maps/" + src, "ts_" + src));
            Map<Integer, Anim> m = new HashMap<>();
            if (tj.has("tiles") && tj.get("tiles").isJsonObject()) {
                for (Map.Entry<String, JsonElement> te : tj.getAsJsonObject("tiles").entrySet()) {
                    JsonObject o = te.getValue().getAsJsonObject();
                    if (!o.has("animation")) continue;
                    JsonArray fr = o.getAsJsonArray("animation");
                    int[] tiles = new int[fr.size()], ms = new int[fr.size()];
                    int total = 0;
                    for (int k = 0; k < fr.size(); k++) {
                        tiles[k] = fr.get(k).getAsJsonObject().get("tileid").getAsInt();
                        ms[k] = fr.get(k).getAsJsonObject().get("duration").getAsInt();
                        total += ms[k];
                    }
                    if (total > 0) m.put(Integer.parseInt(te.getKey()), new Anim(tiles, ms, total));
                }
            }
            out.put(src, m);
        }
        return out;
    }

    static void map(int id, Path res) throws Exception {
        Hs.MAP_ID = id;
        Path json = res.resolve("headspace/" + id + "_moving.json"), atlasFile = res.resolve("textures/headspace/" + id + "_moving.png");
        Path groundFile = res.resolve("textures/headspace/" + id + ".png");
        if (!Files.exists(groundFile)) {
            System.out.println("map " + id + ": no ground");
            return;
        }
        JsonObject map = Tiled.json(Tiled.fetch("maps/map" + id + ".json", "map" + id + ".json"));
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt();
        List<List<Op>> stacks = stacks(map, w, h);
        BufferedImage ground = ImageIO.read(groundFile.toFile());
        Map<String, Integer> kindIds = new LinkedHashMap<>(), cellIds = new LinkedHashMap<>();
        List<JsonArray> kinds = new ArrayList<>();
        List<int[]> cells = new ArrayList<>();
        List<Object[]> cellSources = new ArrayList<>();
        JsonArray tiles = new JsonArray();
        int moving = 0;
        long shown = 0;
        for (int i = 0; i < w * h; i++) {
            List<Op> st = stacks.get(i);
            if (st.stream().noneMatch(o -> o.anim != null && !LOOSE.contains(o.ts.name() + ":" + o.local))) continue;
            // What changes as it moves, and whether the ground still shows it as drawn (first frames).
            long period = 1;
            int step = 0;
            for (Op o : st) {
                if (o.anim == null) continue;
                period = lcm(period, o.anim.total);
                for (int ms : o.anim.ms) step = step == 0 ? ms : gcd(step, ms);
            }
            period = Math.min(period, LONGEST);
            int[] first = composite(st, 0);
            boolean[] varies = new boolean[T * T];
            for (long t = step; t < period; t += step) {
                int[] now = composite(st, t);
                for (int p = 0; p < T * T; p++) if (now[p] != first[p]) varies[p] = true;
            }
            int tx = i % w, ty = i / w, asDrawn = 0;
            for (int p = 0; p < T * T; p++) {
                if (varies[p] && tx * T + p % T < ground.getWidth() && ty * T + p / T < ground.getHeight()
                        && ground.getRGB(tx * T + p % T, ty * T + p / T) == first[p]) asDrawn++;
            }
            if (asDrawn == 0) continue;
            moving++;
            shown += asDrawn;
            StringBuilder sig = new StringBuilder();
            for (Op o : st) sig.append(o.key()).append(o.anim != null ? "*" : "").append('|');
            Integer kind = kindIds.get(sig.toString());
            if (kind == null) {
                JsonArray kl = new JsonArray();
                for (Op o : st) {
                    JsonArray frames = new JsonArray();
                    int n = o.anim == null ? 1 : o.anim.tiles.length;
                    for (int k = 0; k < n; k++) {
                        int local = o.anim == null ? o.local : o.anim.tiles[k];
                        String ck = o.ts.name() + ":" + local + ":" + o.dx + ":" + o.dy + (o.flipped ? ":flipped" : "");
                        Integer cell = cellIds.get(ck);
                        if (cell == null) {
                            cell = cells.size();
                            cellIds.put(ck, cell);
                            cells.add(null);
                            cellSources.add(new Object[]{o.ts, local, o.dx, o.dy, o.flipped});
                        }
                        JsonArray f = new JsonArray();
                        f.add(cell);
                        f.add(o.anim == null ? 0 : o.anim.ms[k]);
                        frames.add(f);
                    }
                    kl.add(frames);
                }
                kind = kinds.size();
                kindIds.put(sig.toString(), kind);
                kinds.add(kl);
            }
            JsonArray t = new JsonArray();
            t.add(tx);
            t.add(ty);
            t.add(kind);
            tiles.add(t);
        }
        if (moving == 0) {
            boolean had = Files.deleteIfExists(json) | Files.deleteIfExists(atlasFile);
            System.out.println("map " + id + ": nothing moving" + (had ? " (its files removed)" : ""));
            return;
        }
        // The cells' pictures, 16 a row.
        BufferedImage atlas = new BufferedImage(ROW * T, (cellSources.size() + ROW - 1) / ROW * T, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = atlas.createGraphics();
        for (int c = 0; c < cellSources.size(); c++) {
            Object[] s = cellSources.get(c);
            Tiled.Ts ts = (Tiled.Ts) s[0];
            int local = (int) s[1], sx = (local % ts.cols()) * ts.tw() + (int) s[2], sy = (local / ts.cols()) * ts.th() + (int) s[3];
            int ax = c % ROW * T, ay = c / ROW * T;
            if ((boolean) s[4]) {
                g.drawImage(ts.img(), ax + T, ay, ax, ay + T, sx, sy, sx + T, sy + T, null);
            } else {
                g.drawImage(ts.img(), ax, ay, ax + T, ay + T, sx, sy, sx + T, sy + T, null);
            }
        }
        g.dispose();
        JsonObject out = new JsonObject();
        out.addProperty("about", "Map " + id + "'s moving tiles (tools/headspace/Moving.java): per kind, its layers (bottom first), each its"
                + " frames [cell of " + id + "_moving.png, ms]; tiles [x, y, kind].");
        JsonArray kindsJson = new JsonArray();
        kinds.forEach(kindsJson::add);
        out.add("kinds", kindsJson);
        out.add("tiles", tiles);
        Files.writeString(json, new GsonBuilder().disableHtmlEscaping().create().toJson(out), StandardCharsets.UTF_8);
        ImageIO.write(atlas, "png", atlasFile.toFile());
        System.out.printf("map %d: %d tiles moving (%d kinds, %d cells), %d of their pixels that change shown as drawn%n", id, moving, kinds.size(),
                cellSources.size(), shown);
    }

    /** A map's floor, tile by tile: each tile's stack (a bigger tile's parts on each tile it covers, from its foot's left). */
    static List<List<Op>> stacks(JsonObject map, int w, int h) throws Exception {
        List<Tiled.Ts> tss = Tiled.tilesets(map);
        Map<String, Map<Integer, Anim>> anims = animations(map);
        Set<String> hidden = HIDDEN.getOrDefault(Hs.MAP_ID, Set.of());
        // The floor's layers, as Hs orders them.
        List<JsonObject> raw = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) Tiled.collect(e.getAsJsonObject(), raw);
        List<Object[]> layers = new ArrayList<>();
        for (int i = 0; i < raw.size(); i++) {
            JsonObject l = raw.get(i);
            String name = l.get("name").getAsString();
            if (name.startsWith("COLLISION") || name.startsWith("REGION") || !l.has("data")) continue;
            if (Hs.zIndex(l) < 5) layers.add(new Object[]{l, Hs.zIndex(l), i});
        }
        layers.sort(Comparator.<Object[]>comparingInt(o -> (int) o[1]).thenComparingInt(o -> (int) o[2]));
        // Each map tile's stack (a bigger tile's parts on each tile it covers, from its foot's left).
        List<List<Op>> stacks = new ArrayList<>();
        for (int i = 0; i < w * h; i++) stacks.add(new ArrayList<>());
        for (Object[] lo : layers) {
            JsonArray d = ((JsonObject) lo[0]).getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null || ts.name().startsWith("Tile_") || ts.img() == null) continue;
                int local = (int) (gid - ts.first());
                // (Not what stands up: the ground under it is what is under it. Nor what the map leaves out.)
                if (Hs.decor(ts, local) || Hs.standing(ts, local) || Hs.inStamp(ts.name(), local % ts.cols(), local / ts.cols())
                        || hidden.contains(ts.name() + ":" + local)) continue;
                int sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
                if (Hs.glow(ts.img(), sx, sy, ts.tw(), ts.th())) continue;
                Anim anim = anims.getOrDefault(ts.name(), Map.of()).get(local);
                int tx = i % w, ty = i / w, cw = ts.tw() / T, ch = ts.th() / T;
                for (int cy = 0; cy < ch; cy++) {
                    for (int cx = 0; cx < cw; cx++) {
                        int mx = tx + cx, my = ty - ch + 1 + cy;
                        if (mx >= 0 && my >= 0 && mx < w && my < h) stacks.get(my * w + mx).add(new Op(ts, local, cx * T, cy * T, anim, false));
                    }
                }
            }
        }
        for (Map.Entry<String, String> m : MIRRORED.getOrDefault(Hs.MAP_ID, Map.of()).entrySet()) {
            String[] to = m.getKey().split(","), from = m.getValue().split(",");
            List<Op> mirrored = new ArrayList<>(), source = stacks.get(Integer.parseInt(from[1]) * w + Integer.parseInt(from[0]));
            for (int k = 0; k < source.size(); k++) {
                Op o = source.get(k);
                // (The sea under it all, a whole tile, as it is: it goes on from the tiles round it.)
                mirrored.add(k == 0 && o.anim != null && whole(o) ? o : new Op(o.ts, o.local, o.dx, o.dy, o.anim, !o.flipped));
            }
            stacks.set(Integer.parseInt(to[1]) * w + Integer.parseInt(to[0]), mirrored);
        }
        return stacks;
    }

    /** Whether an op's part of its tile (its first picture) covers the map tile wholly. */
    static boolean whole(Op o) {
        int sx = (o.local % o.ts.cols()) * o.ts.tw() + o.dx, sy = (o.local / o.ts.cols()) * o.ts.th() + o.dy;
        for (int y = 0; y < T; y++) {
            for (int x = 0; x < T; x++) {
                if ((o.ts.img().getRGB(sx + x, sy + y) >>> 24) < 255) return false;
            }
        }
        return true;
    }

    /** The stack drawn at time t (ms), as Hs draws tiles. */
    static int[] composite(List<Op> st, long t) {
        BufferedImage img = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        for (Op o : st) {
            int local = o.anim != null ? o.anim.at(t) : o.local;
            int sx = (local % o.ts.cols()) * o.ts.tw() + o.dx, sy = (local / o.ts.cols()) * o.ts.th() + o.dy;
            if (o.flipped) {
                g.drawImage(o.ts.img(), T, 0, 0, T, sx, sy, sx + T, sy + T, null);
            } else {
                g.drawImage(o.ts.img(), 0, 0, T, T, sx, sy, sx + T, sy + T, null);
            }
        }
        g.dispose();
        return img.getRGB(0, 0, T, T, null, 0, T);
    }

    static long lcm(long a, long b) {
        return a / gcd(a, b) * b;
    }

    static long gcd(long a, long b) {
        return b == 0 ? a : gcd(b, a % b);
    }

    static int gcd(int a, int b) {
        return b == 0 ? a : gcd(b, a % b);
    }
}
