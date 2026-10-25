import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * The pinwheels as Hs makes them now (their grass foot only where they stand on grass, the pole going on down to the
 * ground elsewhere; their heads turning, DW_VastForestPINWHEEL's animation) put into maps that can't be made again
 * whole (their grounds the user's, USER_GROUND, Unface; their heights baked from the LEVEL WAND): Hs makes the maps
 * aside, and only their pinwheels are carried over, each drawn again where it is in the map's things atlas, its other
 * drawings where the atlas is free (under all it holds), the rest of the map as it was. And what was left of their
 * feet drawn on the ground (their blades apart from the pole, Hs.footLeft) taken off it, the ground round carried in
 * (the same place in the tiles beside it, where they agree: water's pattern goes on).
 * <p>
 * Usage: javac -cp gson.jar -d cls Tiled.java Hs.java Pinwheels.java; java -cp "gson.jar;cls" Pinwheels &lt;workDir&gt;
 * &lt;omori/src/main/resources/assets/omori&gt; &lt;mapIds...&gt;
 */
public class Pinwheels {

    static final int T = 32;

    public static void main(String[] a) throws Exception {
        Path vf = Path.of(a[0]), res = Path.of(a[1]), made = Files.createTempDirectory("pinwheels");
        List<String> hs = new ArrayList<>(List.of(a[0], made.resolve("res").toString(), made.resolve("dbg").toString()));
        hs.addAll(Arrays.asList(a).subList(2, a.length));
        Hs.main(hs.toArray(String[]::new));
        for (int i = 2; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            graft(id, made.resolve("res/assets/omori"), res);
            unfoot(id, vf, res);
        }
    }

    /** The map's things that move, as made, into its things (each where its own is) and its atlas. */
    static void graft(int id, Path made, Path res) throws Exception {
        Path jf = res.resolve("headspace/" + id + ".json"), af = res.resolve("textures/headspace/" + id + "_things.png");
        String text = Files.readString(jf);
        JsonObject map = JsonParser.parseString(text).getAsJsonObject();
        // (Written back as it is read: nothing else changes.)
        if (!map.toString().equals(text.strip())) throw new IllegalStateException(id + ".json wouldn't be written back as it was");
        JsonArray things = map.getAsJsonArray("things"), madeThings = Tiled.json(made.resolve("headspace/" + id + ".json")).getAsJsonArray("things");
        BufferedImage atlas = ImageIO.read(af.toFile()), madeAtlas = ImageIO.read(made.resolve("textures/headspace/" + id + "_things.png").toFile());
        int aw = atlas.getWidth();
        // Free: under everything the atlas holds.
        int y = 0;
        for (int r = 0; r < atlas.getHeight(); r++) for (int x = 0; x < aw; x++) if ((atlas.getRGB(x, r) >>> 24) > 0) y = r + 2;
        int x = 0, rowH = 0, grafted = 0;
        for (JsonElement e : madeThings) {
            JsonArray m = e.getAsJsonArray();
            if (m.size() <= 9) continue;
            // (Its own: as big, where it is, standing so; its trunk as its pole is now.)
            int found = -1, n = 0;
            for (int k = 0; k < things.size(); k++) {
                JsonArray t = things.get(k).getAsJsonArray();
                boolean same = t.size() >= 9;
                for (int j = 2; j < 9 && same; j++) same = j == 7 || t.get(j).equals(m.get(j));
                if (same) { found = k; n++; }
            }
            if (n != 1) {
                System.out.println("map " + id + ": " + m + " found " + n + " times, left");
                continue;
            }
            JsonArray t = things.get(found).getAsJsonArray(), out = new JsonArray();
            int w = m.get(2).getAsInt(), h = m.get(3).getAsInt();
            for (int j = 0; j < 9; j++) out.add(j == 7 ? m.get(j) : t.get(j));
            out.add(m.get(9));
            for (int f = 0; f * 2 + 10 < m.size(); f++) {
                int u, v;
                if (t.size() == m.size()) {
                    // (Already moving: its drawings again where they are.)
                    u = t.get(10 + 2 * f).getAsInt();
                    v = t.get(11 + 2 * f).getAsInt();
                } else {
                    if (x + w > aw) { x = 0; y += rowH + 1; rowH = 0; }
                    u = x;
                    v = y;
                    x += w + 1;
                    rowH = Math.max(rowH, h);
                }
                while (v + h > atlas.getHeight()) {
                    BufferedImage taller = new BufferedImage(aw, atlas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
                    copy(atlas, 0, 0, taller, 0, 0, aw, atlas.getHeight());
                    atlas = taller;
                }
                copy(madeAtlas, m.get(10 + 2 * f).getAsInt(), m.get(11 + 2 * f).getAsInt(), atlas, u, v, w, h);
                out.add(u);
                out.add(v);
            }
            copy(madeAtlas, m.get(0).getAsInt(), m.get(1).getAsInt(), atlas, t.get(0).getAsInt(), t.get(1).getAsInt(), w, h);
            things.set(found, out);
            grafted++;
        }
        map.addProperty("atlasHeight", atlas.getHeight());
        // (atlasHeight's place in the object is kept: only its value changes.)
        Files.writeString(jf, map.toString() + (text.endsWith("\n") ? "\n" : ""));
        ImageIO.write(atlas, "png", af.toFile());
        System.out.println("map " + id + ": " + grafted + " pinwheels, atlas " + aw + "x" + atlas.getHeight());
    }

    static void copy(BufferedImage from, int fu, int fv, BufferedImage to, int u, int v, int w, int h) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) to.setRGB(u + x, v + y, from.getRGB(fu + x, fv + y));
    }

    /** What's left of the map's pinwheels' feet on its ground taken off. */
    static void unfoot(int id, Path vf, Path res) throws Exception {
        Tiled.Ts vfTs = null;
        for (Tiled.Ts ts : Tiled.tilesets(Tiled.json(vf.resolve("map" + id + ".json")))) if (ts.name().equals("DW_VastForest.json")) vfTs = ts;
        Path gf = res.resolve("textures/headspace/" + id + ".png");
        BufferedImage ground = ImageIO.read(gf.toFile());
        List<int[]> left = new ArrayList<>();
        Set<Long> at = new HashSet<>();
        for (Hs.Pole pole : Hs.POLES.getOrDefault(id, List.of())) {
            for (int[] p : Hs.footLeft(pole, vfTs, ground)) {
                left.add(p);
                at.add(key(p[0], p[1]));
            }
        }
        int[] carried = new int[left.size()];
        for (int i = 0; i < left.size(); i++) carried[i] = carried(ground, left.get(i)[0], left.get(i)[1], at);
        for (int i = 0; i < left.size(); i++) ground.setRGB(left.get(i)[0], left.get(i)[1], carried[i]);
        if (!left.isEmpty()) ImageIO.write(ground, "png", gf.toFile());
        System.out.println("map " + id + ": " + Hs.POLES.getOrDefault(id, List.of()).size() + " poles, " + left.size() + " pixels of their feet off the ground");
    }

    /**
     * The ground at (x, y) without what was drawn over it: the same place in the tiles beside it if they agree (the
     * ground's tiles repeat, water's pattern), else that of theirs most round it, else what's most round it.
     */
    static int carried(BufferedImage g, int x, int y, Set<Long> left) {
        Map<Integer, Integer> tiles = new LinkedHashMap<>(), near = new HashMap<>();
        for (int[] o : new int[][]{{-T, 0}, {T, 0}, {0, -T}, {0, T}}) {
            int px = x + o[0], py = y + o[1];
            if (px >= 0 && py >= 0 && px < g.getWidth() && py < g.getHeight() && !left.contains(key(px, py))) tiles.merge(g.getRGB(px, py), 1, Integer::sum);
        }
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            int px = x + dx, py = y + dy;
            if ((dx != 0 || dy != 0) && px >= 0 && py >= 0 && px < g.getWidth() && py < g.getHeight() && !left.contains(key(px, py))) {
                near.merge(g.getRGB(px, py), 1, Integer::sum);
            }
        }
        if (tiles.size() == 1) return tiles.keySet().iterator().next();
        int best = g.getRGB(x, y), most = 0;
        for (int c : tiles.keySet()) if (near.getOrDefault(c, 0) > most) { best = c; most = near.get(c); }
        if (most > 0) return best;
        for (Map.Entry<Integer, Integer> e : near.entrySet()) if (e.getValue() > most) { best = e.getKey(); most = e.getValue(); }
        return best;
    }

    static long key(int x, int y) {
        return (long) y << 32 | x & 0xFFFFFFFFL;
    }
}
