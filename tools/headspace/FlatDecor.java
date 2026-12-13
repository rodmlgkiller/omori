import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Grass and flowers still lying flat in the forest maps' grounds, stood up as things of style 14 (the user, 2026-12-13:
 * "hay algunos que aun siguen siendo parte del suelo asique quedan por convertirlos a 3d").
 * <p>
 * {@code Hs} leaves the DECOR tiles out of the grounds it writes and makes a thing of each tuft and flower; the grounds
 * painted by hand ({@code Hs.USER_GROUND}) are never written again, so whatever Hs learnt to stand up after they were
 * painted (the three flowers of DW_VastForest 6,20, among others) lies flat in them still, and the mod paints out of a
 * ground only what stands on it already (client/HeadspaceGrounds.erase: a thing's picture where the ground shows it
 * pixel for pixel).
 * <p>
 * This looks for every known picture (each DECOR tile's parts, cut as Hs cuts them, and every style-14 thing's picture
 * of every map) in each map's ground at every offset, pixel for pixel, biggest pictures first and never twice over the
 * same pixels; a match with no thing of that map at that very place is flat for good. With {@code write}, a thing is
 * added for each (the picture put in the map's own things atlas, at its bottom, unless the map has it already; the
 * atlas grown to the next power of two if it is full), and the mod's loader paints the flat copy out when the ground is
 * made. The ground files are not touched.
 *
 * <pre>
 *     javac -cp gson-2.10.jar -d cls FlatDecor.java
 *     java -cp "gson-2.10.jar;cls" FlatDecor &lt;assets/omori&gt; &lt;DW_VastForest.png or -&gt; &lt;outDir&gt; [write] [mapIds...]
 * </pre>
 *
 * outDir gets report.txt (each flat one: its picture, pixels, tile) and a sheet per map that has flat ones (each in its
 * ground, boxed). Without ids, every map with things is looked at, BLACK SPACE's too: what lies flat there lies flat
 * on purpose (Hs.FLAT_AREAS); never write those. Pictures under {@link #LEAST} pixels are only reported, never written:
 * a few pixels of one colour match too easily.
 */
public class FlatDecor {
    static final int T = 32;
    /** The least pixels of a picture written as a thing. */
    static final int LEAST = 12;
    /** DW_VastForest's DECOR tiles (Hs.DECOR). */
    static final String[] DECOR = {"2,0", "3,0", "4,0", "0,1", "1,1", "2,1", "3,1", "4,1", "0,2", "1,2", "2,2", "3,2", "4,2",
            "0,3", "1,3", "2,3", "3,3", "4,3", "4,6", "4,7", "4,8", "6,20"};

    /** A picture looked for: where it came from, its size, its pixels (ARGB; see-through where under 128 of alpha). */
    record Tpl(String name, int w, int h, int[] px) {
        int count() {
            int n = 0;
            for (int c : px) if ((c >>> 24) >= 128) n++;
            return n;
        }

        String key() {
            return w + "x" + h + ":" + Arrays.hashCode(px);
        }
    }

    /** A picture found in a ground: at (x, y), whether a thing of the map stands just there. */
    record Hit(Tpl t, int x, int y, boolean thing) {}

    public static void main(String[] a) throws Exception {
        Path assets = Path.of(a[0]), out = Path.of(a[2]);
        Files.createDirectories(out);
        boolean write = a.length > 3 && a[3].equals("write");
        List<Integer> only = new ArrayList<>();
        for (int i = write ? 4 : 3; i < a.length; i++) only.add(Integer.parseInt(a[i]));
        List<Tpl> tpls = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (!a[1].equals("-")) {
            BufferedImage vf = ImageIO.read(new File(a[1]));
            for (String d : DECOR) {
                int cx = Integer.parseInt(d.split(",")[0]), cy = Integer.parseInt(d.split(",")[1]);
                for (Tpl t : parts(vf, cx * T, cy * T, "vf@" + d)) add(tpls, seen, t);
            }
        }
        List<Integer> ids = new ArrayList<>();
        try (var s = Files.list(assets.resolve("headspace"))) {
            s.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.matches("\\d+\\.json")) ids.add(Integer.parseInt(n.replace(".json", "")));
            });
        }
        Collections.sort(ids);
        Map<Integer, JsonObject> maps = new HashMap<>();
        for (int id : ids) {
            JsonObject m = JsonParser.parseString(Files.readString(assets.resolve("headspace/" + id + ".json"))).getAsJsonObject();
            if (!m.has("things")) continue;
            maps.put(id, m);
            File atlasF = assets.resolve("textures/headspace/" + id + "_things.png").toFile();
            if (!atlasF.exists()) continue;
            BufferedImage atlas = ImageIO.read(atlasF);
            for (JsonElement e : m.getAsJsonArray("things")) {
                JsonArray t = e.getAsJsonArray();
                if (t.get(8).getAsInt() != 14) continue;
                int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
                if (u + w > atlas.getWidth() || v + h > atlas.getHeight()) continue;
                int[] px = new int[w * h];
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = atlas.getRGB(u + x, v + y);
                add(tpls, seen, new Tpl("things" + id + "@" + u + "," + v, w, h, px));
            }
        }
        tpls.sort(Comparator.comparingInt(Tpl::count).reversed());
        StringBuilder report = new StringBuilder(tpls.size() + " pictures looked for:\n");
        for (Tpl t : tpls) report.append("  ").append(t.name).append(' ').append(t.w).append('x').append(t.h).append(' ').append(t.count()).append(" px\n");
        for (int id : ids) {
            if (!maps.containsKey(id) || !only.isEmpty() && !only.contains(id)) continue;
            File gf = assets.resolve("textures/headspace/" + id + ".png").toFile();
            if (!gf.exists()) continue;
            List<Hit> hits = scan(ImageIO.read(gf), maps.get(id), tpls);
            List<Hit> flat = hits.stream().filter(h -> !h.thing).toList();
            String line = id + ": " + hits.size() + " found, " + (hits.size() - flat.size()) + " with a thing there (painted out when loaded), " + flat.size() + " flat";
            if (write) {
                int n = write(assets, id, maps.get(id), flat);
                line += ", " + n + " stood up";
            }
            System.out.println(line);
            report.append(line).append('\n');
            for (Hit h : flat) report.append("  ").append(h.t.name).append(' ').append(h.t.count()).append(" px at ").append(h.x).append(',').append(h.y)
                    .append(" tile ").append(String.format(java.util.Locale.ROOT, "%.1f,%.1f", (h.x + h.t.w / 2.0) / T, (h.y + h.t.h) / (double) T)).append('\n');
            if (!flat.isEmpty()) sheet(ImageIO.read(gf), flat, out.resolve(id + ".png").toFile(), id);
        }
        Files.writeString(out.resolve("report.txt"), report);
    }

    static void add(List<Tpl> tpls, Set<String> seen, Tpl t) {
        if (seen.add(t.key())) tpls.add(t);
    }

    /** Every picture in a ground, biggest first, never twice over the same pixels. */
    static List<Hit> scan(BufferedImage g, JsonObject m, List<Tpl> tpls) {
        int W = g.getWidth(), H = g.getHeight();
        int[] gp = g.getRGB(0, 0, W, H, null, 0, W);
        boolean[] claimed = new boolean[W * H];
        Set<String> at = new HashSet<>();
        for (JsonElement e : m.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(8).getAsInt() == 14) at.add(t.get(4).getAsInt() + "," + t.get(5).getAsInt() + "," + t.get(2).getAsInt() + "," + t.get(3).getAsInt());
        }
        List<Hit> hits = new ArrayList<>();
        for (Tpl t : tpls) {
            int first = -1;
            for (int i = 0; i < t.px.length; i++) if ((t.px[i] >>> 24) >= 128) { first = i; break; }
            if (first < 0) continue;
            int fx = first % t.w, fy = first / t.w, fc = t.px[first];
            for (int y = 0; y + t.h <= H; y++) {
                for (int x = 0; x + t.w <= W; x++) {
                    if (gp[(y + fy) * W + x + fx] != fc) continue;
                    boolean ok = true;
                    for (int i = 0; i < t.px.length && ok; i++) {
                        if ((t.px[i] >>> 24) < 128) continue;
                        int gx = x + i % t.w, gy = y + i / t.w;
                        if (gp[gy * W + gx] != t.px[i] || claimed[gy * W + gx]) ok = false;
                    }
                    if (!ok) continue;
                    for (int i = 0; i < t.px.length; i++) if ((t.px[i] >>> 24) >= 128) claimed[(y + i / t.w) * W + x + i % t.w] = true;
                    hits.add(new Hit(t, x, y, at.contains(x + "," + y + "," + t.w + "," + t.h)));
                }
            }
        }
        return hits;
    }

    /**
     * The flat ones stood up: a thing of style 14 each (its picture from the map's atlas where the map has it, else put
     * at the atlas's bottom), the json written back compact as Hs writes it. How many.
     */
    static int write(Path assets, int id, JsonObject m, List<Hit> flat) throws Exception {
        Path atlasP = assets.resolve("textures/headspace/" + id + "_things.png"), jsonP = assets.resolve("headspace/" + id + ".json");
        BufferedImage atlas = ImageIO.read(atlasP.toFile());
        JsonArray things = m.getAsJsonArray("things");
        // The map's own pictures of style 14, by their pixels.
        Map<String, int[]> own = new HashMap<>();
        int low = -1;
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
            if (t.get(8).getAsInt() != 14 || u + w > atlas.getWidth() || v + h > atlas.getHeight()) continue;
            int[] px = new int[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = atlas.getRGB(u + x, v + y);
            own.putIfAbsent(new Tpl("", w, h, px).key(), new int[]{u, v});
        }
        for (int y = 0; y < atlas.getHeight(); y++) for (int x = 0; x < atlas.getWidth(); x++) if ((atlas.getRGB(x, y) >>> 24) > 0) low = Math.max(low, y);
        int shelfY = low + 2, shelfX = 0, shelfH = 0, n = 0;
        List<Hit> sorted = new ArrayList<>(flat);
        sorted.sort(Comparator.comparingInt(Hit::y).thenComparingInt(Hit::x));
        for (Hit h : sorted) {
            if (h.t.count() < LEAST) continue;
            int[] uv = own.get(h.t.key());
            if (uv == null) {
                if (shelfX + h.t.w > atlas.getWidth()) {
                    shelfY += shelfH + 1;
                    shelfX = 0;
                    shelfH = 0;
                }
                while (shelfY + h.t.h > atlas.getHeight()) {
                    BufferedImage bigger = new BufferedImage(atlas.getWidth(), atlas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
                    bigger.getGraphics().drawImage(atlas, 0, 0, null);
                    atlas = bigger;
                }
                for (int y = 0; y < h.t.h; y++) for (int x = 0; x < h.t.w; x++) atlas.setRGB(shelfX + x, shelfY + y, h.t.px[y * h.t.w + x]);
                uv = new int[]{shelfX, shelfY};
                own.put(h.t.key(), uv);
                shelfX += h.t.w + 1;
                shelfH = Math.max(shelfH, h.t.h);
            }
            JsonArray t = new JsonArray();
            t.add(uv[0]); t.add(uv[1]); t.add(h.t.w); t.add(h.t.h); t.add(h.x); t.add(h.y); t.add(h.y + h.t.h - 1); t.add(trunk(h.t)); t.add(14);
            things.add(t);
            n++;
        }
        m.addProperty("atlasWidth", atlas.getWidth());
        m.addProperty("atlasHeight", atlas.getHeight());
        ImageIO.write(atlas, "png", atlasP.toFile());
        Files.writeString(jsonP, new Gson().toJson(m));
        return n;
    }

    /** Hs.trunk: half the width of what a thing stands on, the narrowest run of its pixels round its middle low down. */
    static int trunk(Tpl t) {
        int best = t.w;
        for (int y = t.h * 7 / 10; y < t.h * 9 / 10; y++) {
            int mid = t.w / 2, l = mid, r = mid;
            if ((t.px[y * t.w + mid] >>> 24) < 128) continue;
            while (l > 0 && (t.px[y * t.w + l - 1] >>> 24) >= 128) l--;
            while (r < t.w - 1 && (t.px[y * t.w + r + 1] >>> 24) >= 128) r++;
            best = Math.min(best, r - l + 1);
        }
        return Math.max(4, Math.min(24, best / 2));
    }

    /** A tile's parts as Hs cuts them: pixels within 2 px of each other together, specks under 4 px left. */
    static List<Tpl> parts(BufferedImage ts, int sx, int sy, String name) {
        List<Tpl> out = new ArrayList<>();
        boolean[] taken = new boolean[T * T];
        int k = 0;
        for (int p = 0; p < T * T; p++) {
            if (taken[p] || (ts.getRGB(sx + p % T, sy + p / T) >>> 24) < 128) continue;
            List<Integer> part = new ArrayList<>();
            Deque<Integer> q = new ArrayDeque<>(List.of(p));
            taken[p] = true;
            while (!q.isEmpty()) {
                int c = q.poll();
                part.add(c);
                for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                    int nx = c % T + dx, ny = c / T + dy;
                    if (nx < 0 || ny < 0 || nx >= T || ny >= T) continue;
                    int n = ny * T + nx;
                    if (!taken[n] && (ts.getRGB(sx + nx, sy + ny) >>> 24) >= 128) { taken[n] = true; q.add(n); }
                }
            }
            if (part.size() < 4) continue;
            int x0 = T, y0 = T, x1 = -1, y1 = -1;
            for (int c : part) { x0 = Math.min(x0, c % T); x1 = Math.max(x1, c % T); y0 = Math.min(y0, c / T); y1 = Math.max(y1, c / T); }
            int w = x1 - x0 + 1, h = y1 - y0 + 1;
            int[] px = new int[w * h];
            for (int c : part) px[(c / T - y0) * w + c % T - x0] = ts.getRGB(sx + c % T, sy + c / T);
            out.add(new Tpl(name + "#" + k++, w, h, px));
        }
        return out;
    }

    /** The flat ones of a map, each in its ground, boxed (the first 64). */
    static void sheet(BufferedImage g, List<Hit> hits, File f, int id) throws Exception {
        int cell = 64, z = 3, cols = 8, n = Math.min(hits.size(), 64), rows = (n + cols - 1) / cols;
        BufferedImage s = new BufferedImage(cols * (cell * z + 8), rows * (cell * z + 20) + 20, BufferedImage.TYPE_INT_ARGB);
        Graphics2D gr = s.createGraphics();
        gr.setColor(new Color(40, 40, 40));
        gr.fillRect(0, 0, s.getWidth(), s.getHeight());
        gr.setColor(Color.WHITE);
        gr.drawString("map " + id + ": " + hits.size() + " flat (first " + n + ")", 4, 14);
        for (int i = 0; i < n; i++) {
            Hit h = hits.get(i);
            int ox = i % cols * (cell * z + 8), oy = 20 + i / cols * (cell * z + 20);
            int cx = h.x + h.t.w / 2 - cell / 2, cy = h.y + h.t.h / 2 - cell / 2;
            for (int y = 0; y < cell; y++) for (int x = 0; x < cell; x++) {
                int gx = cx + x, gy = cy + y;
                int c = gx >= 0 && gy >= 0 && gx < g.getWidth() && gy < g.getHeight() ? g.getRGB(gx, gy) : 0xFF202020;
                for (int j = 0; j < z; j++) for (int k = 0; k < z; k++) s.setRGB(ox + x * z + k, oy + y * z + j, c | 0xFF000000);
            }
            gr.setColor(Color.RED);
            gr.drawRect(ox + (h.x - cx) * z - 1, oy + (h.y - cy) * z - 1, h.t.w * z + 1, h.t.h * z + 1);
            gr.setColor(Color.WHITE);
            gr.drawString(String.format(java.util.Locale.ROOT, "%.1f,%.1f %s %dpx", (h.x + h.t.w / 2.0) / T, (h.y + h.t.h) / (double) T, h.t.name, h.t.count()), ox, oy + cell * z + 14);
        }
        ImageIO.write(s, "png", f);
    }
}
