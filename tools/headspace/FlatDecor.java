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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The forest's grass and flowers as things of style 14, one thing a tuft or a flower, each standing on its own foot
 * (the user, 2026-12-13: "hay algunos que aun siguen siendo parte del suelo asique quedan por convertirlos a 3d", then
 * "se estan tomando 3 flores como 1 solo sprite y se esta representando con 1 floor en el suelo y las otras 2 flotando
 * en el aire cuando deberian estar las 3 tocando el suelo como sprites/modelos individuales").
 * <p>
 * {@code Hs} leaves the DECOR tiles out of the grounds it writes and makes a thing of each tuft and flower; the grounds
 * painted by hand ({@code Hs.USER_GROUND}) are never written again, so whatever Hs learnt to stand up after they were
 * painted lies flat in them still, and the mod paints out of a ground only what stands on it already
 * (client/HeadspaceGrounds.erase: a thing's picture where the ground shows it pixel for pixel). Some pictures hold
 * several things (a tile's three flowers, three tufts, the jars at the OLD SHOE's foot): stood up as one picture, the
 * lowest touches the ground and the others hang in the air.
 * <p>
 * Three jobs, all on the mod's data (the ground files are never touched):
 * <ul>
 *     <li>{@code split ids...}: every thing of style 14 of those maps whose picture holds several objects ({@link #cut})
 *     is replaced by one thing an object, each standing where its own foot is drawn.</li>
 *     <li>{@code write ids...}: what still lies flat in those maps' grounds is stood up: every known picture (each DECOR
 *     tile's parts and every style-14 picture of every map, each cut into its objects) is looked for in the ground at
 *     every offset, pixel for pixel, biggest first and never twice over the same pixels, after the things that stand
 *     there already have been painted out, pixel by pixel, as the mod paints them out when the ground is made (so none is stood up
 *     twice: the first run of 2026-12-13 did, the tufts under the file's pixels). A thing is added for each match
 *     (its picture put in the map's own things atlas, at its bottom, unless the map has it already; the atlas grown to
 *     the next power of two if it is full); the mod's loader paints the flat copy out.</li>
 *     <li>Neither: every map with things is only looked at (BLACK SPACE's too: what lies flat there lies flat on
 *     purpose, Hs.FLAT_AREAS; never write those).</li>
 * </ul>
 *
 * <pre>
 *     javac -cp gson-2.10.jar -d cls FlatDecor.java
 *     java -cp "gson-2.10.jar;cls" FlatDecor &lt;assets/omori&gt; &lt;DW_VastForest.png or -&gt; &lt;outDir&gt; [split|write] [mapIds...]
 * </pre>
 *
 * outDir gets report.txt (each flat one: its picture, pixels, tile; each split: into how many) and a sheet per map that
 * has flat ones (each in its ground, boxed). Pictures under {@link #LEAST} pixels are only reported, never written: a
 * few pixels of one colour match too easily. The colours that tell a flower's leaves and a tuft's blades are the VAST
 * FOREST's ({@link #LEAF}, {@link #TEAL}): run split only where those grow (PYREFLY FOREST's are other colours).
 */
public class FlatDecor {
    static final int T = 32;
    /** The least pixels of a picture written as a thing. */
    static final int LEAST = 12;
    /** DW_VastForest's DECOR tiles (Hs.DECOR). */
    static final String[] DECOR = {"2,0", "3,0", "4,0", "0,1", "1,1", "2,1", "3,1", "4,1", "0,2", "1,2", "2,2", "3,2", "4,2",
            "0,3", "1,3", "2,3", "3,3", "4,3", "4,6", "4,7", "4,8", "6,20"};
    /** The VAST FOREST's flowers' leaves and stems (two blues) and its tufts' blades (three teals); the flowers' white lights. */
    static final Set<Integer> LEAF = Set.of(0x2261b0, 0x268bc4), TEAL = Set.of(0xa8ebdb, 0x7dd7d9, 0x92e1da);
    static final int WHITE = 0xffffff;

    /** A picture: where it came from, its size, its pixels (ARGB; see-through where under 128 of alpha). */
    record Tpl(String name, int w, int h, int[] px) {
        int count() {
            int n = 0;
            for (int c : px) if ((c >>> 24) >= 128) n++;
            return n;
        }

        String key() {
            return w + "x" + h + ":" + Arrays.hashCode(px);
        }

        boolean on(int x, int y) {
            return x >= 0 && y >= 0 && x < w && y < h && (px[y * w + x] >>> 24) >= 128;
        }

        int rgb(int x, int y) {
            return px[y * w + x] & 0xFFFFFF;
        }
    }

    /** An object of a picture: at (x0, y0) in it, its own picture. */
    record Obj(int x0, int y0, Tpl t) {}

    /** A picture found in a ground: at (x, y). */
    record Hit(Tpl t, int x, int y) {}

    public static void main(String[] a) throws Exception {
        Path assets = Path.of(a[0]), out = Path.of(a[2]);
        Files.createDirectories(out);
        boolean write = a.length > 3 && a[3].equals("write"), split = a.length > 3 && a[3].equals("split");
        List<Integer> only = new ArrayList<>();
        for (int i = write || split ? 4 : 3; i < a.length; i++) only.add(Integer.parseInt(a[i]));
        List<Integer> ids = new ArrayList<>();
        try (var s = Files.list(assets.resolve("headspace"))) {
            s.forEach(p -> {
                String n = p.getFileName().toString();
                if (n.matches("\\d+\\.json")) ids.add(Integer.parseInt(n.replace(".json", "")));
            });
        }
        Collections.sort(ids);
        StringBuilder report = new StringBuilder();
        BufferedImage vf = a[1].equals("-") ? null : ImageIO.read(new File(a[1]));
        if (vf != null) learn(vf);
        else System.out.println("(no DW_VastForest.png: touching flowers of two kinds are not told apart)");
        if (split) {
            for (int id : ids) {
                if (!only.contains(id)) continue;
                String line = splitThings(assets, id);
                System.out.println(line);
                report.append(line).append('\n');
            }
            Files.writeString(out.resolve("report.txt"), report);
            return;
        }
        // The pictures looked for: each tile's parts and each map's style-14 pictures, every one cut into its objects.
        List<Tpl> tpls = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        if (vf != null) {
            for (String d : DECOR) {
                int cx = Integer.parseInt(d.split(",")[0]), cy = Integer.parseInt(d.split(",")[1]);
                for (Tpl t : parts(vf, cx * T, cy * T, "vf@" + d)) for (Obj o : cut(t)) add(tpls, seen, o.t);
            }
        }
        Map<Integer, JsonObject> maps = new HashMap<>();
        for (int id : ids) {
            JsonObject m = JsonParser.parseString(Files.readString(assets.resolve("headspace/" + id + ".json"))).getAsJsonObject();
            if (!m.has("things")) continue;
            maps.put(id, m);
            File atlasF = assets.resolve("textures/headspace/" + id + "_things.png").toFile();
            if (!atlasF.exists()) continue;
            BufferedImage atlas = ImageIO.read(atlasF);
            for (JsonElement e : m.getAsJsonArray("things")) {
                Tpl t = picture(atlas, e.getAsJsonArray(), "things" + id);
                if (t != null) for (Obj o : cut(t)) add(tpls, seen, o.t);
            }
        }
        tpls.sort(Comparator.comparingInt(Tpl::count).reversed());
        report.append(tpls.size()).append(" pictures looked for:\n");
        for (Tpl t : tpls) report.append("  ").append(t.name).append(' ').append(t.w).append('x').append(t.h).append(' ').append(t.count()).append(" px\n");
        for (int id : ids) {
            if (!maps.containsKey(id) || !only.isEmpty() && !only.contains(id)) continue;
            File gf = assets.resolve("textures/headspace/" + id + ".png").toFile();
            if (!gf.exists()) continue;
            int[] erased = new int[1];
            List<Hit> flat = scan(ImageIO.read(gf), maps.get(id), ImageIO.read(assets.resolve("textures/headspace/" + id + "_things.png").toFile()), tpls, erased);
            String line = id + ": " + erased[0] + " things standing there painted out first, " + flat.size() + " flat";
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

    /** A thing's picture out of its map's atlas (style 14 only), or null. */
    static Tpl picture(BufferedImage atlas, JsonArray t, String name) {
        if (t.get(8).getAsInt() != 14) return null;
        int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
        if (u + w > atlas.getWidth() || v + h > atlas.getHeight()) return null;
        int[] px = new int[w * h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = atlas.getRGB(u + x, v + y);
        return new Tpl(name + "@" + u + "," + v, w, h, px);
    }

    /**
     * A picture's objects, each a tuft or a flower (or whatever else stands apart in it). A flower is a head (its own
     * colours, four-connected, its white lights with it) with the leaves and stem reached from it through such pixels:
     * where two flowers' leaves touch, each leaf pixel goes to the flower whose foot (its head's bottom row's middle) is
     * nearest (a pixel above a foot counts double). What is left (a tuft's blades, leaves of no head) stands together
     * when within 2 px of each other, as Hs cuts a tile. Specks under 4 px join what is within 2 px of them, else are
     * left out. One object: the picture as it is.
     */
    static List<Obj> cut(Tpl t) {
        boolean[] claimed = new boolean[t.px.length];
        List<Obj> out = new ArrayList<>(placeKnown(t, claimed));
        int[] px = t.px.clone();
        for (int i = 0; i < px.length; i++) {
            if (claimed[i]) px[i] = 0;
        }
        Tpl rest = new Tpl(t.name, t.w, t.h, px);
        if (rest.count() > 0) out.addAll(cutRest(rest, out.size()));
        if (out.size() == 1 && out.get(0).x0 == 0 && out.get(0).y0 == 0 && Arrays.equals(out.get(0).t.px, t.px)) return List.of(new Obj(0, 0, t));
        return out;
    }

    /**
     * The known flowers in a picture, each whole: a kind's template ({@link #KINDS}) placed where every pixel of its
     * head (its white lights too) is drawn exactly so and at least one of its leaves, biggest templates first, never
     * two over one head pixel. The object is the template entire (what another flower drew over is given back: the
     * first cut gave two pixels of one flower's leaf to the flower drawn over it, and the user saw it: "la flor
     * amarilla tiene una parte mal recortada", 2026-12-13); the picture's pixels it matches are claimed.
     */
    static List<Obj> placeKnown(Tpl t, boolean[] claimed) {
        List<Obj> out = new ArrayList<>();
        List<Tpl> kinds = new ArrayList<>(KINDS);
        kinds.sort(Comparator.comparingInt(Tpl::count).reversed());
        for (Tpl k : kinds) {
            for (int oy = 0; oy + k.h <= t.h; oy++) {
                for (int ox = 0; ox + k.w <= t.w; ox++) {
                    boolean ok = true;
                    int leaves = 0;
                    for (int p = 0; p < k.px.length && ok; p++) {
                        if (!k.on(p % k.w, p / k.w)) continue;
                        int q = (oy + p / k.w) * t.w + ox + p % k.w;
                        boolean same = t.px[q] == k.px[p];
                        if (LEAF.contains(k.rgb(p % k.w, p / k.w))) {
                            if (same && !claimed[q]) leaves++;
                        } else if (!same || claimed[q]) {
                            ok = false;
                        }
                    }
                    if (!ok || leaves == 0) continue;
                    for (int p = 0; p < k.px.length; p++) {
                        if (!k.on(p % k.w, p / k.w)) continue;
                        int q = (oy + p / k.w) * t.w + ox + p % k.w;
                        if (t.px[q] == k.px[p]) claimed[q] = true;
                    }
                    out.add(new Obj(ox, oy, new Tpl(t.name + "#" + out.size(), k.w, k.h, k.px)));
                }
            }
        }
        return out;
    }

    /** The rest of a picture cut into objects (see {@link #cut}); their names numbered from k0. */
    static List<Obj> cutRest(Tpl t, int k0) {
        int w = t.w, h = t.h;
        int[] obj = new int[w * h];
        Arrays.fill(obj, -1);
        List<List<Integer>> objs = new ArrayList<>();
        int[][] n4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        // 1. Heads: four-connected over the head colours and white together. A group with the colours of one kind of
        // flower (or of none known: a pot, a jar) is one seed; a group with the colours of two kinds (two heads touching)
        // a seed a kind, its other pixels (white lights, colours shared by kinds) with the nearest seed of the group.
        int[] group = headGroups(t);
        Map<String, Integer> seedOf = new HashMap<>();
        List<Integer> seedGroup = new ArrayList<>();
        Map<Integer, Set<Integer>> kindsOf = new HashMap<>();
        for (int p = 0; p < w * h; p++) {
            if (group[p] < 0) continue;
            int k = kind(t.rgb(p % w, p / w));
            if (k >= 0) kindsOf.computeIfAbsent(group[p], g -> new HashSet<>()).add(k);
        }
        for (int p = 0; p < w * h; p++) {
            if (group[p] < 0) continue;
            Set<Integer> kinds = kindsOf.getOrDefault(group[p], Set.of());
            int k = kind(t.rgb(p % w, p / w));
            if (kinds.size() >= 2 && k < 0) continue;
            String key = group[p] + ":" + (kinds.size() >= 2 ? k : 0);
            Integer s = seedOf.get(key);
            if (s == null) {
                s = objs.size();
                objs.add(new ArrayList<>());
                seedGroup.add(group[p]);
                seedOf.put(key, s);
            }
            obj[p] = s;
            objs.get(s).add(p);
        }
        int seeds = objs.size();
        double[] fx = new double[seeds], fy = new double[seeds];
        for (int s = 0; s < seeds; s++) {
            int x0 = w, x1 = -1, y1 = -1;
            for (int p : objs.get(s)) {
                x0 = Math.min(x0, p % w);
                x1 = Math.max(x1, p % w);
                y1 = Math.max(y1, p / w);
            }
            fx[s] = (x0 + x1) / 2.0;
            fy[s] = y1;
        }
        // (A touching pair's white lights and shared colours: with the seed of their own group that has a pixel nearest.)
        for (int p = 0; p < w * h; p++) {
            if (group[p] < 0 || obj[p] >= 0) continue;
            int best = -1;
            double bd = Double.MAX_VALUE;
            for (int s = 0; s < seeds; s++) {
                if (seedGroup.get(s) != group[p]) continue;
                for (int q : objs.get(s)) {
                    double dx = p % w - q % w, dy = p / w - q / w, d = dx * dx + dy * dy;
                    if (d < bd) { bd = d; best = s; }
                }
            }
            obj[p] = best;
            if (best >= 0) objs.get(best).add(p);
        }
        // 2. Leaves and stems: reached from a head through leaf pixels, to the nearest foot.
        boolean[] reach = new boolean[w * h];
        Deque<Integer> q = new ArrayDeque<>();
        for (int p = 0; p < w * h; p++) if (obj[p] >= 0) { reach[p] = true; q.add(p); }
        while (!q.isEmpty()) {
            int k = q.poll();
            for (int[] d : n4) {
                int nx = k % w + d[0], ny = k / w + d[1];
                if (!t.on(nx, ny) || reach[ny * w + nx] || !LEAF.contains(t.rgb(nx, ny))) continue;
                reach[ny * w + nx] = true;
                q.add(ny * w + nx);
            }
        }
        for (int p = 0; p < w * h; p++) {
            if (obj[p] >= 0 || !reach[p]) continue;
            obj[p] = nearest(p % w, p / w, fx, fy, seeds);
            objs.get(obj[p]).add(p);
        }
        // 3. The rest: four-connected, then together within 2 px of each other; specks to what is within 2 px.
        int first = objs.size();
        for (int p = 0; p < w * h; p++) {
            if (obj[p] >= 0 || !t.on(p % w, p / w)) continue;
            List<Integer> o = new ArrayList<>();
            q.add(p);
            obj[p] = objs.size();
            while (!q.isEmpty()) {
                int k = q.poll();
                o.add(k);
                for (int[] d : n4) {
                    int nx = k % w + d[0], ny = k / w + d[1];
                    if (!t.on(nx, ny) || obj[ny * w + nx] >= 0) continue;
                    obj[ny * w + nx] = objs.size();
                    q.add(ny * w + nx);
                }
            }
            objs.add(o);
        }
        int[] par = new int[objs.size()];
        for (int i = 0; i < par.length; i++) par[i] = i;
        for (int i = 0; i < objs.size(); i++) {
            for (int j = i + 1; j < objs.size(); j++) {
                // (Of the rest, only blades stand together: a candle beside a jar are two things.)
                boolean speck = objs.get(i).size() < 4 || objs.get(j).size() < 4, rest = i >= first && j >= first && teal(t, objs.get(i)) && teal(t, objs.get(j));
                if (!speck && !rest) continue;
                int best = 99;
                for (int a : objs.get(i)) for (int b : objs.get(j)) best = Math.min(best, Math.max(Math.abs(a % w - b % w), Math.abs(a / w - b / w)));
                if (best <= 2) par[root(par, i)] = root(par, j);
            }
        }
        Map<Integer, List<Integer>> joined = new LinkedHashMap<>();
        for (int i = 0; i < objs.size(); i++) joined.computeIfAbsent(root(par, i), k -> new ArrayList<>()).addAll(objs.get(i));
        List<Obj> out = new ArrayList<>();
        int k = k0;
        for (List<Integer> o : joined.values()) {
            if (o.size() < 4) continue;
            int x0 = w, y0 = h, x1 = -1, y1 = -1;
            for (int p : o) { x0 = Math.min(x0, p % w); x1 = Math.max(x1, p % w); y0 = Math.min(y0, p / w); y1 = Math.max(y1, p / w); }
            int ow = x1 - x0 + 1, oh = y1 - y0 + 1;
            int[] px = new int[ow * oh];
            for (int p : o) px[(p / w - y0) * ow + p % w - x0] = t.px[p];
            out.add(new Obj(x0, y0, new Tpl(t.name + "#" + k++, ow, oh, px)));
        }
        return out;
    }

    /** A head's pixel: a colour of neither leaves nor blades (white too, when asked). */
    static boolean head(Tpl t, int x, int y, boolean white) {
        if (!t.on(x, y)) return false;
        int c = t.rgb(x, y);
        return !LEAF.contains(c) && !TEAL.contains(c) && (white || c != WHITE);
    }

    /** The picture's head groups (four-connected over the head colours and white): a group's number a pixel, else -1. */
    static int[] headGroups(Tpl t) {
        int w = t.w, h = t.h;
        int[] group = new int[w * h];
        Arrays.fill(group, -1);
        int groups = 0;
        int[][] n4 = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int p = 0; p < w * h; p++) {
            if (group[p] >= 0 || !head(t, p % w, p / w, true)) continue;
            Deque<Integer> q = new ArrayDeque<>(List.of(p));
            group[p] = groups;
            while (!q.isEmpty()) {
                int k = q.poll();
                for (int[] d : n4) {
                    int nx = k % w + d[0], ny = k / w + d[1];
                    if (!head(t, nx, ny, true) || group[ny * w + nx] >= 0) continue;
                    group[ny * w + nx] = groups;
                    q.add(ny * w + nx);
                }
            }
            groups++;
        }
        return group;
    }

    /**
     * The kinds of flower: each the head colours of one, learnt from DW_VastForest's DECOR tiles (a part of a tile with
     * one head group, no wider than 12 px, is one flower). Empty until {@link #learn}: then touching heads are not told apart.
     */
    static List<Set<Integer>> KIND_COLOURS = new ArrayList<>();
    /** The kinds' pictures themselves, one flower each. */
    static List<Tpl> KINDS = new ArrayList<>();

    /** Whether every pixel of an object (indices into t) is a blade's teal. */
    static boolean teal(Tpl t, List<Integer> o) {
        for (int p : o) if (!TEAL.contains(t.px[p] & 0xFFFFFF)) return false;
        return true;
    }

    static void learn(BufferedImage vf) {
        for (String d : DECOR) {
            int cx = Integer.parseInt(d.split(",")[0]), cy = Integer.parseInt(d.split(",")[1]);
            for (Tpl t : parts(vf, cx * T, cy * T, "vf@" + d)) {
                if (t.w > 12) continue;
                int[] group = headGroups(t);
                int groups = 0;
                for (int g : group) groups = Math.max(groups, g + 1);
                if (groups != 1) continue;
                Set<Integer> colours = new HashSet<>();
                for (int p = 0; p < t.px.length; p++) if (head(t, p % t.w, p / t.w, false)) colours.add(t.rgb(p % t.w, p / t.w));
                if (!colours.isEmpty() && !KIND_COLOURS.contains(colours)) {
                    KIND_COLOURS.add(colours);
                    KINDS.add(t);
                }
            }
        }
    }

    /** The one kind a colour belongs to, or -1 (none, or several: white, a shade two kinds share). */
    static int kind(int c) {
        int found = -1;
        for (int k = 0; k < KIND_COLOURS.size(); k++) {
            if (KIND_COLOURS.get(k).contains(c)) {
                if (found >= 0) return -1;
                found = k;
            }
        }
        return found;
    }
    /** The seed whose foot is nearest to (x, y), or -1. */
    static int nearest(int x, int y, double[] fx, double[] fy, int seeds) {
        int best = -1;
        double bd = Double.MAX_VALUE;
        for (int s = 0; s < seeds; s++) {
            double dx = x - fx[s], dy = y - fy[s], d = dx * dx + (dy < 0 ? 4 * dy * dy : dy * dy);
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }

    static int root(int[] par, int i) {
        while (par[i] != i) i = par[i] = par[par[i]];
        return i;
    }

    /**
     * Every picture in a ground, biggest first, never twice over the same pixels, once the things standing there
     * already have been painted out (as the mod paints them out: a style-14 thing's picture where the ground shows it
     * pixel for pixel at its left and top). erased[0]: how many were.
     */
    static List<Hit> scan(BufferedImage g, JsonObject m, BufferedImage atlas, List<Tpl> tpls, int[] erased) {
        int W = g.getWidth(), H = g.getHeight();
        int[] gp = g.getRGB(0, 0, W, H, null, 0, W);
        boolean[] claimed = new boolean[W * H];
        for (JsonElement e : m.getAsJsonArray("things")) {
            JsonArray a = e.getAsJsonArray();
            Tpl t = picture(atlas, a, "");
            if (t == null) continue;
            int left = a.get(4).getAsInt(), top = a.get(5).getAsInt();
            if (left < 0 || top < 0 || left + t.w > W || top + t.h > H) continue;
            // (As the loader does it: each pixel the ground shows as the picture has it, on its own; a flower drawn over
            // by another keeps its whole picture and the ground has the other's pixels there, erased by that other.)
            boolean any = false;
            for (int i = 0; i < t.px.length; i++) {
                if ((t.px[i] >>> 24) >= 128 && gp[(top + i / t.w) * W + left + i % t.w] == t.px[i]) {
                    claimed[(top + i / t.w) * W + left + i % t.w] = true;
                    any = true;
                }
            }
            if (any) erased[0]++;
        }
        List<Hit> hits = new ArrayList<>();
        for (Tpl t : tpls) {
            int first = -1;
            for (int i = 0; i < t.px.length; i++) if ((t.px[i] >>> 24) >= 128) { first = i; break; }
            if (first < 0) continue;
            int fx = first % t.w, fy = first / t.w, fc = t.px[first];
            for (int y = 0; y + t.h <= H; y++) {
                for (int x = 0; x + t.w <= W; x++) {
                    if (gp[(y + fy) * W + x + fx] != fc || claimed[(y + fy) * W + x + fx]) continue;
                    boolean ok = true;
                    for (int i = 0; i < t.px.length && ok; i++) {
                        if ((t.px[i] >>> 24) < 128) continue;
                        int gx = x + i % t.w, gy = y + i / t.w;
                        if (gp[gy * W + gx] != t.px[i] || claimed[gy * W + gx]) ok = false;
                    }
                    if (!ok) continue;
                    for (int i = 0; i < t.px.length; i++) if ((t.px[i] >>> 24) >= 128) claimed[(y + i / t.w) * W + x + i % t.w] = true;
                    hits.add(new Hit(t, x, y));
                }
            }
        }
        return hits;
    }

    /** A map's things atlas with room for more pictures: where each picture is (by its pixels), the shelf at its bottom. */
    static final class Shelf {
        BufferedImage atlas;
        final Map<String, int[]> own = new HashMap<>();
        int shelfY, shelfX, shelfH;

        Shelf(BufferedImage atlas, JsonArray things) {
            this.atlas = atlas;
            int low = -1;
            for (JsonElement e : things) {
                JsonArray t = e.getAsJsonArray();
                Tpl p = picture(atlas, t, "");
                if (p != null) own.putIfAbsent(p.key(), new int[]{t.get(0).getAsInt(), t.get(1).getAsInt()});
            }
            for (int y = 0; y < atlas.getHeight(); y++) for (int x = 0; x < atlas.getWidth(); x++) if ((atlas.getRGB(x, y) >>> 24) > 0) low = Math.max(low, y);
            shelfY = low + 2;
        }

        /** Where the picture is in the atlas, put there if it wasn't. */
        int[] place(Tpl t) {
            int[] uv = own.get(t.key());
            if (uv != null) return uv;
            if (shelfX + t.w > atlas.getWidth()) {
                shelfY += shelfH + 1;
                shelfX = 0;
                shelfH = 0;
            }
            while (shelfY + t.h > atlas.getHeight()) {
                BufferedImage bigger = new BufferedImage(atlas.getWidth(), atlas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
                bigger.getGraphics().drawImage(atlas, 0, 0, null);
                atlas = bigger;
            }
            for (int y = 0; y < t.h; y++) for (int x = 0; x < t.w; x++) atlas.setRGB(shelfX + x, shelfY + y, t.px[y * t.w + x]);
            uv = new int[]{shelfX, shelfY};
            own.put(t.key(), uv);
            shelfX += t.w + 1;
            shelfH = Math.max(shelfH, t.h);
            return uv;
        }
    }

    /** A thing of style 14: its picture at uv, standing at (left, top), on its bottom row. */
    static JsonArray thing(int[] uv, Tpl t, int left, int top) {
        JsonArray a = new JsonArray();
        a.add(uv[0]); a.add(uv[1]); a.add(t.w); a.add(t.h); a.add(left); a.add(top); a.add(top + t.h - 1); a.add(trunk(t)); a.add(14);
        return a;
    }

    static void save(Path assets, int id, JsonObject m, Shelf shelf) throws Exception {
        m.addProperty("atlasWidth", shelf.atlas.getWidth());
        m.addProperty("atlasHeight", shelf.atlas.getHeight());
        ImageIO.write(shelf.atlas, "png", assets.resolve("textures/headspace/" + id + "_things.png").toFile());
        Files.writeString(assets.resolve("headspace/" + id + ".json"), new Gson().toJson(m));
    }

    /** The flat ones stood up: a thing each, the json written back compact as Hs writes it. How many. */
    static int write(Path assets, int id, JsonObject m, List<Hit> flat) throws Exception {
        JsonArray things = m.getAsJsonArray("things");
        Shelf shelf = new Shelf(ImageIO.read(assets.resolve("textures/headspace/" + id + "_things.png").toFile()), things);
        List<Hit> sorted = new ArrayList<>(flat);
        sorted.sort(Comparator.comparingInt(Hit::y).thenComparingInt(Hit::x));
        int n = 0;
        for (Hit h : sorted) {
            if (h.t.count() < LEAST) continue;
            things.add(thing(shelf.place(h.t), h.t, h.x, h.y));
            n++;
        }
        save(assets, id, m, shelf);
        return n;
    }

    /** A map's things of style 14 that hold several objects, each replaced by its objects (in its place in the list). */
    static String splitThings(Path assets, int id) throws Exception {
        JsonObject m = JsonParser.parseString(Files.readString(assets.resolve("headspace/" + id + ".json"))).getAsJsonObject();
        if (!m.has("things")) return id + ": no things";
        JsonArray things = m.getAsJsonArray("things");
        Shelf shelf = new Shelf(ImageIO.read(assets.resolve("textures/headspace/" + id + "_things.png").toFile()), things);
        JsonArray out = new JsonArray();
        int splitN = 0, into = 0;
        Map<String, Integer> kinds = new LinkedHashMap<>();
        for (JsonElement e : things) {
            JsonArray a = e.getAsJsonArray();
            Tpl t = picture(shelf.atlas, a, "things" + id);
            List<Obj> objs = t == null ? List.of() : cut(t);
            // (One object whose picture is not the thing's: a flower made whole again.)
            if (objs.isEmpty() || objs.size() == 1 && Arrays.equals(objs.get(0).t.px, t.px)) {
                out.add(a);
                continue;
            }
            int left = a.get(4).getAsInt(), top = a.get(5).getAsInt();
            for (Obj o : objs) out.add(thing(shelf.place(o.t), o.t, left + o.x0, top + o.y0));
            splitN++;
            into += objs.size();
            kinds.merge(t.w + "x" + t.h + " -> " + objs.size(), 1, Integer::sum);
        }
        if (splitN == 0) return id + ": nothing to split (" + things.size() + " things)";
        m.remove("things");
        m.add("things", out);
        save(assets, id, m, shelf);
        return id + ": " + splitN + " things split into " + into + " (" + things.size() + " -> " + out.size() + " things) " + kinds;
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
