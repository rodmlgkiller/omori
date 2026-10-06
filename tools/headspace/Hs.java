import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.regex.*;

/**
 * OMORI's Vast Forest maps for the mod: per map, its pictures (floor, whole, canopy, standing things) and its data
 * (cells, edges, things, transfers). Usage: Hs <vfDir> <resDir> <debugDir> <mapIds...>
 * <p>
 * Cells: '.' walkable, '#' raised (forest), '~' solid but flat (water: animated tiles), 'o' solid (a standing thing or
 * nothing to show), ',' walkable with canopy over it.
 */
public class Hs {
    static final int T = 32, OBJ_MAX_CELLS = 6, OBJ_MAX_SIDE = 3, MIN_SPRITE_PIXELS = 40;

    record Layer(JsonObject json, int z, int order) {}
    record Sprite(BufferedImage img, int left, int top, int planeZ, int baseY) {}

    public static void main(String[] a) throws Exception {
        Path vf = Path.of(a[0]), res = Path.of(a[1]), dbg = Path.of(a[2]);
        Tiled.dir = vf;
        Files.createDirectories(res.resolve("assets/omori/headspace"));
        Files.createDirectories(res.resolve("assets/omori/textures/headspace"));
        Files.createDirectories(dbg);
        for (int i = 3; i < a.length; i++) map(Integer.parseInt(a[i]), vf, res, dbg);
    }

    static void map(int id, Path vf, Path res, Path dbg) throws Exception {
        JsonObject map = Tiled.json(vf.resolve("map" + id + ".json"));
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt(), pw = w * T, ph = h * T;
        List<Tiled.Ts> tss = Tiled.tilesets(map);
        Set<Long> animated = animatedGids(map, tss);
        List<JsonObject> raw = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) Tiled.collect(e.getAsJsonObject(), raw);
        List<Layer> layers = new ArrayList<>();
        JsonObject collision = null;
        for (int i = 0; i < raw.size(); i++) {
            JsonObject l = raw.get(i);
            String name = l.get("name").getAsString();
            if (name.startsWith("COLLISION")) { collision = l; continue; }
            if (name.startsWith("REGION")) continue;
            layers.add(new Layer(l, zIndex(l), i));
        }
        layers.sort(Comparator.comparingInt(Layer::z).thenComparingInt(Layer::order));

        // The pictures: everything, the floor (all but ABOVE ALL), the canopy (ABOVE ALL), the first ground layer
        // (what's under things), and what isn't ground (no first layer, no terrain tiles).
        BufferedImage full = img(pw, ph), low = img(pw, ph), canopy = img(pw, ph), base = img(pw, ph), things = img(pw, ph);
        boolean firstGround = true;
        for (Layer l : layers) {
            draw(full, l.json, tss, w, h, null);
            if (l.z < 5) draw(low, l.json, tss, w, h, null); else draw(canopy, l.json, tss, w, h, null);
            if (l.z == 1 && firstGround) { draw(base, l.json, tss, w, h, null); firstGround = false; }
            else draw(things, l.json, tss, w, h, "TerrainTiles.json");
        }

        // Collision: full, or the sides that can't be crossed.
        int[] coll = new int[w * h];
        Arrays.fill(coll, -1);
        if (collision != null) {
            JsonArray d = collision.getAsJsonArray("data");
            Tiled.Ts cts = null;
            for (Tiled.Ts t : tss) if (t.name().startsWith("Tile_Collisions")) cts = t;
            JsonObject props = Tiled.json(vf.resolve("ts_Tile_Collisions_32x32.json")).getAsJsonObject("tileproperties");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0 || cts == null) continue;
                int local = (int) (gid - cts.first());
                JsonObject p = props.has("" + local) ? props.getAsJsonObject("" + local) : null;
                if (p == null) continue;
                if (p.has("collision")) coll[i] = 0;
                else if (p.has("arrowImpassable")) {
                    int mask = 0;
                    for (String s : p.get("arrowImpassable").getAsString().split("&")) {
                        mask |= switch (s) { case "up" -> 1; case "right" -> 2; case "down" -> 4; default -> 8; };
                    }
                    coll[i] = mask;
                }
            }
        }
        boolean[] water = new boolean[w * h];
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) if (animated.contains(d.get(i).getAsLong() & 0x1FFFFFFFL)) water[i] = true;
        }

        char[] cells = new char[w * h];
        Arrays.fill(cells, '.');
        // Solid groups: small ones are things standing up, big ones the forest (raised), water stays flat.
        boolean[] seen = new boolean[w * h];
        List<Sprite> sprites = new ArrayList<>();
        boolean[] claimed = new boolean[pw * ph];
        List<List<Integer>> groups = new ArrayList<>();
        for (int i = 0; i < w * h; i++) {
            if (coll[i] != 0 || seen[i]) continue;
            List<Integer> g = new ArrayList<>();
            Deque<Integer> q = new ArrayDeque<>(List.of(i));
            seen[i] = true;
            while (!q.isEmpty()) {
                int c = q.poll(); g.add(c);
                int cx = c % w, cy = c / w;
                int[][] n = {{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}};
                for (int[] p : n) {
                    if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h) continue;
                    int j = p[1] * w + p[0];
                    if (!seen[j] && coll[j] == 0) { seen[j] = true; q.add(j); }
                }
            }
            groups.add(g);
        }
        for (List<Integer> g : groups) {
            int x0 = w, x1 = 0, y0 = h, y1 = 0, wet = 0;
            for (int c : g) { x0 = Math.min(x0, c % w); x1 = Math.max(x1, c % w); y0 = Math.min(y0, c / w); y1 = Math.max(y1, c / w); if (water[c]) wet++; }
            boolean small = g.size() <= OBJ_MAX_CELLS && x1 - x0 < OBJ_MAX_SIDE && y1 - y0 < OBJ_MAX_SIDE;
            if (small) {
                for (int c : g) cells[c] = 'o';
                Sprite s = extract(g, w, h, x0, x1, y0, y1, things, base, full, low, canopy, claimed);
                if (s != null) sprites.add(s);
            } else {
                for (int c : g) cells[c] = water[c] ? '~' : '#';
            }
        }
        // Walkable cells under the canopy.
        for (int i = 0; i < w * h; i++) {
            if (cells[i] != '.') continue;
            int cx = i % w, cy = i / w, n = 0;
            for (int y = cy * T; y < cy * T + T; y++) for (int x = cx * T; x < cx * T + T; x++) if ((canopy.getRGB(x, y) >>> 24) > 0) n++;
            if (n > 0) cells[i] = ',';
        }

        // The standing things' atlas.
        int atlasW = 512, x = 0, y = 0, rowH = 0;
        sprites.sort(Comparator.comparingInt((Sprite s) -> -s.img.getHeight()));
        List<int[]> uv = new ArrayList<>();
        for (Sprite s : sprites) {
            int sw = s.img.getWidth(), sh = s.img.getHeight();
            if (x + sw > atlasW) { x = 0; y += rowH + 1; rowH = 0; }
            uv.add(new int[]{x, y});
            x += sw + 1; rowH = Math.max(rowH, sh);
        }
        int atlasH = Math.max(1, Integer.highestOneBit(Math.max(1, y + rowH)) * 2);
        BufferedImage atlas = img(atlasW, atlasH);
        Graphics2D ag = atlas.createGraphics();
        for (int i = 0; i < sprites.size(); i++) ag.drawImage(sprites.get(i).img, uv.get(i)[0], uv.get(i)[1], null);

        Path tex = res.resolve("assets/omori/textures/headspace");
        ImageIO.write(full, "png", tex.resolve(id + "_full.png").toFile());
        ImageIO.write(low, "png", tex.resolve(id + "_low.png").toFile());
        ImageIO.write(canopy, "png", tex.resolve(id + "_canopy.png").toFile());
        ImageIO.write(atlas, "png", tex.resolve(id + "_things.png").toFile());

        JsonObject out = new JsonObject();
        out.addProperty("id", id);
        out.addProperty("width", w);
        out.addProperty("height", h);
        out.addProperty("atlasWidth", atlasW);
        out.addProperty("atlasHeight", atlasH);
        JsonArray rows = new JsonArray();
        for (int r = 0; r < h; r++) rows.add(new String(cells, r * w, w));
        out.add("cells", rows);
        JsonArray edges = new JsonArray();
        for (int i = 0; i < w * h; i++) if (coll[i] > 0) { JsonArray e = new JsonArray(); e.add(i % w); e.add(i / w); e.add(coll[i]); edges.add(e); }
        out.add("edges", edges);
        JsonArray things2 = new JsonArray();
        for (int i = 0; i < sprites.size(); i++) {
            Sprite s = sprites.get(i);
            JsonArray t = new JsonArray();
            // u, v, w, h in the atlas; left and top in the map's pixels; the plane's z and the base line in pixels.
            t.add(uv.get(i)[0]); t.add(uv.get(i)[1]); t.add(s.img.getWidth()); t.add(s.img.getHeight());
            t.add(s.left); t.add(s.top); t.add(s.planeZ); t.add(s.baseY);
            things2.add(t);
        }
        out.add("things", things2);
        out.add("transfers", transfers(vf, id, w));
        Files.writeString(res.resolve("assets/omori/headspace/" + id + ".json"), new GsonBuilder().create().toJson(out));

        // Debug: the whole picture, the cells and the things' boxes.
        BufferedImage dimg = img(pw, ph);
        Graphics2D g = dimg.createGraphics();
        g.drawImage(low, 0, 0, null);
        for (int i = 0; i < w * h; i++) {
            Color c = switch (cells[i]) { case '#' -> new Color(0, 0, 0, 110); case '~' -> new Color(0, 0, 255, 90); case 'o' -> new Color(255, 0, 0, 90); case ',' -> new Color(0, 255, 0, 40); default -> null; };
            if (c != null) { g.setColor(c); g.fillRect(i % w * T, i / w * T, T, T); }
        }
        g.setColor(Color.YELLOW);
        for (Sprite s : sprites) { g.drawImage(s.img, s.left, s.top, null); g.drawRect(s.left, s.top, s.img.getWidth() - 1, s.img.getHeight() - 1); g.drawLine(s.left, s.planeZ, s.left + s.img.getWidth(), s.planeZ); }
        ImageIO.write(dimg, "png", dbg.resolve("hs" + id + ".png").toFile());
        System.out.println(id + ": " + w + "x" + h + ", " + sprites.size() + " things, atlas " + atlasW + "x" + atlasH);
    }

    /** A small solid group's art (what isn't ground, connected to it) standing on its bottom row. */
    static Sprite extract(List<Integer> g, int w, int h, int x0, int x1, int y0, int y1, BufferedImage things, BufferedImage base,
                          BufferedImage full, BufferedImage low, BufferedImage canopy, boolean[] claimed) {
        int pw = w * T;
        int rx0 = Math.max(0, (x0 - 1) * T), rx1 = Math.min(w * T, (x1 + 2) * T), ry0 = Math.max(0, (y0 - 3) * T), ry1 = (y1 + 1) * T;
        Deque<Integer> q = new ArrayDeque<>();
        boolean[] in = new boolean[pw * h * T];
        for (int c : g) {
            int cx = c % w, cy = c / w;
            for (int y = cy * T; y < cy * T + T; y++) for (int x = cx * T; x < cx * T + T; x++) {
                int p = y * pw + x;
                if (!claimed[p] && (things.getRGB(x, y) >>> 24) > 0) { in[p] = true; q.add(p); }
            }
        }
        List<Integer> pix = new ArrayList<>();
        while (!q.isEmpty()) {
            int p = q.poll(); pix.add(p);
            int px = p % pw, py = p / pw;
            int[][] n = {{px - 1, py}, {px + 1, py}, {px, py - 1}, {px, py + 1}};
            for (int[] o : n) {
                if (o[0] < rx0 || o[0] >= rx1 || o[1] < ry0 || o[1] >= ry1) continue;
                int r = o[1] * pw + o[0];
                if (!in[r] && !claimed[r] && (things.getRGB(o[0], o[1]) >>> 24) > 0) { in[r] = true; q.add(r); }
            }
        }
        if (pix.size() < MIN_SPRITE_PIXELS) return null;
        int sx0 = Integer.MAX_VALUE, sx1 = 0, sy0 = Integer.MAX_VALUE, sy1 = 0;
        for (int p : pix) { sx0 = Math.min(sx0, p % pw); sx1 = Math.max(sx1, p % pw); sy0 = Math.min(sy0, p / pw); sy1 = Math.max(sy1, p / pw); }
        // Part of something bigger (it reaches the search's sides or top), or lying flat (nothing over its cells).
        if ((sx0 == rx0 && rx0 > 0) || (sx1 == rx1 - 1 && rx1 < w * T) || (sy0 == ry0 && ry0 > 0)) return null;
        if (sy0 > y0 * T - 6 && y1 > y0) return null;
        BufferedImage s = img(sx1 - sx0 + 1, sy1 - sy0 + 1);
        for (int p : pix) {
            int px = p % pw, py = p / pw;
            claimed[p] = true;
            s.setRGB(px - sx0, py - sy0, full.getRGB(px, py));
            int under = base.getRGB(px, py);
            full.setRGB(px, py, under);
            low.setRGB(px, py, under);
            canopy.setRGB(px, py, 0);
        }
        return new Sprite(s, sx0, sy0, (y1 * T + T / 2), (y1 + 1) * T);
    }

    static JsonArray transfers(Path vf, int id, int w) throws Exception {
        JsonArray out = new JsonArray();
        Path p = vf.resolve(String.format("D%03d.json", id));
        if (!Files.exists(p)) return out;
        JsonObject data = Tiled.json(p);
        Pattern set = Pattern.compile("setValue\\((9|10|11|12), *(\\d+)\\)");
        Pattern hit = Pattern.compile("Hitbox (Right|Left|Up|Down): *(\\d+)");
        Pattern row = Pattern.compile("Activation Row: *(\\d+)");
        for (JsonElement e : data.getAsJsonArray("events")) {
            if (e.isJsonNull()) continue;
            JsonObject ev = e.getAsJsonObject();
            for (JsonElement pe : ev.getAsJsonArray("pages")) {
                JsonObject page = pe.getAsJsonObject();
                StringBuilder notes = new StringBuilder(ev.get("note").getAsString());
                int[] vals = {-1, -1, -1, -1};
                int face = 0;
                for (JsonElement ce : page.getAsJsonArray("list")) {
                    JsonObject c = ce.getAsJsonObject();
                    int code = c.get("code").getAsInt();
                    JsonArray params = c.getAsJsonArray("parameters");
                    if (code == 108 || code == 408) notes.append(params.get(0).getAsString());
                    if (code == 111 && params.get(0).getAsInt() == 6 && params.get(1).getAsInt() == -1) face = params.get(2).getAsInt();
                    if ((code == 355 || code == 655) && params.get(0).isJsonPrimitive()) {
                        Matcher m = set.matcher(params.get(0).getAsString());
                        if (m.find()) vals[Integer.parseInt(m.group(1)) - 9] = Integer.parseInt(m.group(2));
                    }
                }
                if (vals[0] < 0) continue;
                int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt(), l = 0, r = 0, u = 0, d = 0;
                Matcher m = hit.matcher(notes);
                while (m.find()) {
                    int n = Integer.parseInt(m.group(2));
                    switch (m.group(1)) { case "Right" -> r = n; case "Left" -> l = n; case "Up" -> u = n; default -> d = n; }
                }
                Matcher rm = row.matcher(notes);
                JsonObject t = new JsonObject();
                if (rm.find()) { t.addProperty("x0", 0); t.addProperty("x1", w - 1); y = Integer.parseInt(rm.group(1)); t.addProperty("y0", y); t.addProperty("y1", y); }
                else { t.addProperty("x0", x - l); t.addProperty("x1", x + r); t.addProperty("y0", y - u); t.addProperty("y1", y + d); }
                t.addProperty("map", vals[0]); t.addProperty("tx", vals[1]); t.addProperty("ty", vals[2]); t.addProperty("dir", vals[3]);
                t.addProperty("face", face);
                t.addProperty("name", ev.get("name").getAsString());
                out.add(t);
                break;
            }
        }
        return out;
    }

    static int zIndex(JsonObject l) {
        if (l.has("properties")) {
            JsonElement p = l.get("properties");
            if (p.isJsonObject() && p.getAsJsonObject().has("zIndex")) return Integer.parseInt(p.getAsJsonObject().get("zIndex").getAsString());
            if (p.isJsonArray()) for (JsonElement e : p.getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("name").getAsString().equals("zIndex")) return Integer.parseInt(o.get("value").getAsString());
            }
        }
        return 3;
    }

    static Set<Long> animatedGids(JsonObject map, List<Tiled.Ts> tss) throws Exception {
        Set<Long> out = new HashSet<>();
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            JsonObject t = e.getAsJsonObject();
            if (!t.has("source")) continue;
            JsonObject tj = Tiled.json(Tiled.dir.resolve("ts_" + t.get("source").getAsString()));
            if (!tj.has("tiles") || !tj.get("tiles").isJsonObject()) continue;
            for (Map.Entry<String, JsonElement> te : tj.getAsJsonObject("tiles").entrySet()) {
                if (te.getValue().getAsJsonObject().has("animation")) out.add(t.get("firstgid").getAsLong() + Long.parseLong(te.getKey()));
            }
        }
        return out;
    }

    static BufferedImage img(int w, int h) { return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); }

    /** A layer (tiles or tile objects), leaving out the tiles of {@code skipTileset}. */
    static void draw(BufferedImage out, JsonObject l, List<Tiled.Ts> tss, int w, int h, String skipTileset) {
        Graphics2D g = out.createGraphics();
        if (l.has("data")) {
            JsonArray d = l.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null || ts.name().equals(skipTileset) || ts.name().startsWith("Tile_")) continue;
                int local = (int) (gid - ts.first());
                int x = (i % w) * T, y = (i / w) * T;
                if (ts.img() != null) {
                    int sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
                    g.drawImage(ts.img(), x, y + T - ts.th(), x + ts.tw(), y + T, sx, sy, sx + ts.tw(), sy + ts.th(), null);
                } else if (ts.images().containsKey(local)) {
                    BufferedImage im = ts.images().get(local);
                    g.drawImage(im, x, y + T - im.getHeight(), null);
                }
            }
        } else if (l.has("objects")) {
            Tiled.drawObjects(g, l, tss);
        }
        g.dispose();
    }
}
