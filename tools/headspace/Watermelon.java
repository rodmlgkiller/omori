import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * WATERMELON (BLACK SPACE's map 458) cut again, with care (the user's, 2026-12-10: "teniendo mas cuidado al recortar los
 * sprites y hacerlos 3d"). What Hs wrote for it cut its trees as whatever hung together (two or three trees that overlap
 * as one picture, some with a lump of the floor's black) and took all their black for nothing, so each was a net of
 * loose dots, seen through. Here:
 * - every tree is OMORI's own stamp (BS_BasilDeathTrap's tiles 192, 193 over 224, 225; wherever a layer lays its foot or
 *   its top), one picture for all of them, each standing by itself on its own foot's row;
 * - its inside is black as OMORI draws it on its black floor: all that its strokes close in (their outline closed over
 *   gaps of 4 px, then whatever the outside cannot reach), so a tree hides what is behind it;
 * - its tufts of grass (tiles 231, 233) stand up as the forests' do (style 14);
 * - its ground picture is nothing at all (the sequence's own backdrop is its floor: client/SkyBox.horizon).
 * Its clouds and all else of headspace/458.json are kept as Hs wrote them.
 *
 *     java -cp gson.jar Watermelon.java <workDir with maps/map458.json and img/tilesets> <omori/src/main/resources/assets/omori>
 */
public class Watermelon {
    static final int T = 32;

    public static void main(String[] args) throws Exception {
        Path work = Path.of(args[0]), assets = Path.of(args[1]);
        JsonObject map = JsonParser.parseString(Files.readString(work.resolve("maps/map458.json"))).getAsJsonObject();
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt(), first = -1;
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            if (e.getAsJsonObject().get("source").getAsString().equals("BS_BasilDeathTrap.json")) {
                first = e.getAsJsonObject().get("firstgid").getAsInt();
            }
        }
        JsonObject set = JsonParser.parseString(Files.readString(work.resolve("maps/BS_BasilDeathTrap.json"))).getAsJsonObject();
        int cols = set.get("columns").getAsInt();
        BufferedImage sheet = ImageIO.read(work.resolve("img/tilesets/" + new File(set.get("image").getAsString()).getName()).toFile());
        // Where trees stand (their top left tile) and tufts lie, over every layer.
        TreeSet<Integer> trees = new TreeSet<>();
        List<int[]> tufts = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) {
            JsonObject layer = e.getAsJsonObject();
            if (!layer.has("data") || layer.get("name").getAsString().equals("COLLISION")) {
                continue;
            }
            JsonArray data = layer.getAsJsonArray("data");
            for (int i = 0; i < data.size(); i++) {
                int local = (int) (data.get(i).getAsLong() & 0x1FFFFFFF) - first;
                int x = i % w, y = i / w;
                if (local == 192) trees.add(y * w + x);
                if (local == 193) trees.add(y * w + x - 1);
                if (local == 224) trees.add((y - 1) * w + x);
                if (local == 225) trees.add((y - 1) * w + x - 1);
                if (local == 231 || local == 233) tufts.add(new int[]{x, y, local});
            }
        }
        BufferedImage tree = new BufferedImage(2 * T, 2 * T, BufferedImage.TYPE_INT_ARGB);
        for (int k = 0; k < 4; k++) {
            int local = new int[]{192, 193, 224, 225}[k];
            tree.getGraphics().drawImage(sheet.getSubimage(local % cols * T, local / cols * T, T, T), k % 2 * T, k / 2 * T, null);
        }
        tree = solid(tree);
        int[] tb = bounds(tree);
        JsonObject out = JsonParser.parseString(Files.readString(assets.resolve("headspace/458.json"))).getAsJsonObject();
        BufferedImage atlas = ImageIO.read(assets.resolve("textures/headspace/458_things.png").toFile());
        BufferedImage fresh = new BufferedImage(256, 128, BufferedImage.TYPE_INT_ARGB);
        JsonArray things = new JsonArray();
        // (Its clouds: one picture for the eight of them.)
        int clouds = 0;
        for (JsonElement e : out.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(8).getAsInt() != 15) {
                continue;
            }
            if (clouds++ == 0) {
                fresh.getGraphics().drawImage(atlas.getSubimage(t.get(0).getAsInt(), t.get(1).getAsInt(), t.get(2).getAsInt(), t.get(3).getAsInt()), 0, 0, null);
            }
            t.set(0, new com.google.gson.JsonPrimitive(0));
            t.set(1, new com.google.gson.JsonPrimitive(0));
            things.add(t);
        }
        fresh.getGraphics().drawImage(tree.getSubimage(tb[0], tb[1], tb[2], tb[3]), 0, 48, null);
        for (int at : trees) {
            int x = at % w, y = at / w;
            things.add(thing(0, 48, tb[2], tb[3], x * T + tb[0], y * T + tb[1], (y + 2) * T - 2, 10, 0));
        }
        for (int k = 0; k < 2; k++) {
            int local = k == 0 ? 231 : 233;
            fresh.getGraphics().drawImage(sheet.getSubimage(local % cols * T, local / cols * T, T, T), 128 + k * T, 0, null);
        }
        for (int[] tuft : tufts) {
            things.add(thing(128 + (tuft[2] == 231 ? 0 : T), 0, T, T, tuft[0] * T, tuft[1] * T, (tuft[1] + 1) * T - 2, 0, 14));
        }
        out.add("things", things);
        out.addProperty("atlasWidth", fresh.getWidth());
        out.addProperty("atlasHeight", fresh.getHeight());
        Files.writeString(assets.resolve("headspace/458.json"), out.toString());
        ImageIO.write(fresh, "png", assets.resolve("textures/headspace/458_things.png").toFile());
        // Its ground: nothing drawn on it.
        BufferedImage ground = ImageIO.read(assets.resolve("textures/headspace/458.png").toFile());
        ImageIO.write(new BufferedImage(ground.getWidth(), ground.getHeight(), BufferedImage.TYPE_INT_ARGB), "png", assets.resolve("textures/headspace/458.png").toFile());
        System.out.println(trees.size() + " trees, " + tufts.size() + " tufts, " + clouds + " clouds; a tree " + tb[2] + " x " + tb[3] + " px");
    }

    static JsonArray thing(int... f) {
        JsonArray a = new JsonArray();
        for (int v : f) {
            a.add(v);
        }
        a.add(0);
        return a;
    }

    static int[] bounds(BufferedImage img) {
        int x0 = img.getWidth(), y0 = img.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if (img.getRGB(x, y) >>> 24 >= 128) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        return new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
    }

    /** The drawing with all that its strokes close in black: OMORI's tree as it is on its black floor, cut out of it. */
    static BufferedImage solid(BufferedImage in) {
        int pad = 8, w = in.getWidth() + 2 * pad, h = in.getHeight() + 2 * pad, reach = 4;
        boolean[][] ink = new boolean[w][h], wide = new boolean[w][h], closed = new boolean[w][h];
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                ink[x + pad][y + pad] = c >>> 24 >= 128 && (c & 0xFFFFFF) != 0;
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            for (int dy = -reach; dy <= reach && !wide[x][y]; dy++) for (int dx = -reach; dx <= reach; dx++) {
                if (dx * dx + dy * dy <= reach * reach && x + dx >= 0 && x + dx < w && y + dy >= 0 && y + dy < h && ink[x + dx][y + dy]) {
                    wide[x][y] = true;
                    break;
                }
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            closed[x][y] = true;
            for (int dy = -reach; dy <= reach && closed[x][y]; dy++) for (int dx = -reach; dx <= reach; dx++) {
                if (dx * dx + dy * dy <= reach * reach && (x + dx < 0 || x + dx >= w || y + dy < 0 || y + dy >= h || !wide[x + dx][y + dy])) {
                    closed[x][y] = false;
                    break;
                }
            }
            closed[x][y] |= ink[x][y];
        }
        // What the outside cannot reach is inside too.
        boolean[][] outside = new boolean[w][h];
        ArrayDeque<int[]> open = new ArrayDeque<>();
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
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                out.setRGB(x, y, ink[x + pad][y + pad] ? in.getRGB(x, y) | 0xFF000000 : outside[x + pad][y + pad] ? 0 : 0xFF000000);
            }
        }
        return out;
    }
}
