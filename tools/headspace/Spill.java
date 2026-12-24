import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Arrays;

/**
 * SUBCONSCIOUS SPILL (BLACK SPACE's segment 2, map 445) gone over (the user, 2026-12-24: "revisa la zona me parece que varias
 * cosas fallan o tienen cajas de interaccion extrañas"), after Hs and Bs made it:
 * <ul>
 * <li>what turns to whoever looks turns round its foot, not round its picture's middle (a lamp's arm to one side had its
 * foot go round with the camera, its collision standing by itself where the middle was): its picture as wide either side of
 * its foot; and its trunk as thick as its foot is drawn;</li>
 * <li>the shadow scribbled by the cat's house (28,7), standing with the house as one thing, lies on the ground;</li>
 * <li>the white dog (57..62, 59), a picture on the ground, lies there as a thing (what is seen is what is used), over the
 * dark under it, that stays on the ground.</li>
 * </ul>
 * java -cp gson.jar tools/headspace/Spill.java src/main/resources/assets/omori   (once: a map done says "spilt")
 */
public final class Spill {

    static final int FOOT_ROWS = 8, LYING = 20, STANDING = 1;
    static BufferedImage atlas;
    static int nextU = 0, nextV, rowH = 0;

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]), file = root.resolve("headspace/445.json"), tex = root.resolve("textures/headspace");
        JsonObject map = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        if (map.has("spilt")) {
            System.out.println("done already");
            return;
        }
        atlas = read(tex.resolve("445_things.png"));
        BufferedImage ground = read(tex.resolve("445.png"));
        JsonArray things = map.getAsJsonArray("things"), out = new JsonArray();
        for (JsonElement e : things) {
            int[] t = ints(e.getAsJsonArray());
            nextV = Math.max(nextV, t[1] + t[3] + 1);
        }
        int moved = 0;
        for (JsonElement e : things) {
            JsonArray a = e.getAsJsonArray();
            int[] t = ints(a);
            if (t[4] == 896 && t[2] == 329) {
                // The house, and its shadow scribbled on the ground by it: what is right of its wall and low down.
                out.add(thing(cut(t, false), t, 24, STANDING));
                out.add(thing(cut(t, true), t, 0, LYING));
                continue;
            }
            if (t[8] != 0 || t.length > 9 && t[9] > 0) {
                out.add(a);
                continue;
            }
            int x0 = t[2], x1 = -1;
            for (int y = t[3] - FOOT_ROWS; y < t[3]; y++) for (int x = 0; x < t[2]; x++) if (on(t, x, y)) {
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
            }
            if (x1 < 0) {
                out.add(a);
                continue;
            }
            int foot = (x0 + x1 + 1) / 2, trunk = Math.max(2, Math.round((x1 + 1 - x0) * 0.42F));
            if (Math.abs(foot - t[2] / 2) <= 3) {
                a.set(7, new com.google.gson.JsonPrimitive(trunk));
                out.add(a);
                continue;
            }
            int half = Math.max(foot, t[2] - foot);
            BufferedImage wide = new BufferedImage(2 * half, t[3], BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < t[3]; y++) for (int x = 0; x < t[2]; x++) wide.setRGB(half - foot + x, y, atlas.getRGB(t[0] + x, t[1] + y));
            out.add(array(place(wide), wide, t[4] + foot - half, t[5], t[6], trunk, 0));
            moved++;
        }
        out.add(dog(ground));
        map.add("things", out);
        atlas = atlas.getSubimage(0, 0, atlas.getWidth(), (nextV + rowH + 63) / 64 * 64);
        map.addProperty("atlasWidth", atlas.getWidth());
        map.addProperty("atlasHeight", atlas.getHeight());
        map.addProperty("spilt", true);
        Files.writeString(file, map.toString());
        ImageIO.write(atlas, "png", tex.resolve("445_things.png").toFile());
        ImageIO.write(ground, "png", tex.resolve("445.png").toFile());
        System.out.println(moved + " turned round their feet; " + out.size() + " things; atlas to row " + (nextV + rowH));
    }

    /** The white dog out of the ground's picture: its white, all it closes in, and its line round it (2 px). */
    static JsonArray dog(BufferedImage ground) {
        int x0 = 1830, y0 = 1900, w = 190, h = 75;
        boolean[] in = new boolean[w * h];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{1920 - x0, 1940 - y0});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h || in[p[1] * w + p[0]]) continue;
            int c = ground.getRGB(x0 + p[0], y0 + p[1]);
            if ((c >>> 24) < 128 || (c & 0xFF) < 128 || (c >> 16 & 0xFF) < 128) continue;
            in[p[1] * w + p[0]] = true;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) open.add(new int[]{p[0] + d[0], p[1] + d[1]});
        }
        boolean[] line = in.clone();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (in[y * w + x])
            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && dx * dx + dy * dy <= 5) line[ny * w + nx] = true;
            }
        // (What it closes in: its eyes, its ear.)
        boolean[] outside = new boolean[w * h];
        open.add(new int[]{0, 0});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h || outside[p[1] * w + p[0]] || line[p[1] * w + p[0]]) continue;
            outside[p[1] * w + p[0]] = true;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) open.add(new int[]{p[0] + d[0], p[1] + d[1]});
        }
        int a = w, b = h, c = -1, d = -1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (!outside[y * w + x] && (ground.getRGB(x0 + x, y0 + y) >>> 24) >= 128) {
            a = Math.min(a, x);
            b = Math.min(b, y);
            c = Math.max(c, x);
            d = Math.max(d, y);
        }
        BufferedImage cut = new BufferedImage(c - a + 1, d - b + 1, BufferedImage.TYPE_INT_ARGB);
        for (int y = b; y <= d; y++) for (int x = a; x <= c; x++) if (!outside[y * w + x]) {
            int argb = ground.getRGB(x0 + x, y0 + y);
            if ((argb >>> 24) >= 128) cut.setRGB(x - a, y - b, argb);
            ground.setRGB(x0 + x, y0 + y, 0);
        }
        System.out.println("dog " + cut.getWidth() + "x" + cut.getHeight() + " at " + (x0 + a) + "," + (y0 + b));
        return array(place(cut), cut, x0 + a, y0 + b, y0 + d, 24, STANDING);
    }

    static boolean on(int[] t, int x, int y) {
        return (atlas.getRGB(t[0] + x, t[1] + y) >>> 24) >= 128;
    }

    /** Whether a pixel of the cat's house's picture is its shadow's. */
    static boolean shadow(int x, int y) {
        return x >= 153 && y >= 90 || x >= 147 && y >= 129;
    }

    /** The house, or its shadow, its empty sides cut: its picture, and how far in it begins. */
    static Object[] cut(int[] t, boolean shadow) {
        int x0 = t[2], y0 = t[3], x1 = -1, y1 = -1;
        for (int y = 0; y < t[3]; y++) for (int x = 0; x < t[2]; x++) if (on(t, x, y) && shadow(x, y) == shadow) {
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            y0 = Math.min(y0, y);
            y1 = Math.max(y1, y);
        }
        BufferedImage img = new BufferedImage(x1 - x0 + 1, y1 - y0 + 1, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (shadow(x, y) == shadow) img.setRGB(x - x0, y - y0, atlas.getRGB(t[0] + x, t[1] + y));
        return new Object[]{img, x0, y0};
    }

    static JsonArray thing(Object[] cut, int[] t, int trunk, int style) {
        BufferedImage img = (BufferedImage) cut[0];
        int left = t[4] + (Integer) cut[1], top = t[5] + (Integer) cut[2];
        return array(place(img), img, left, top, top + img.getHeight() - 1, trunk, style);
    }

    static JsonArray array(int[] at, BufferedImage img, int left, int top, int plane, int trunk, int style) {
        JsonArray a = new JsonArray();
        for (int v : new int[]{at[0], at[1], img.getWidth(), img.getHeight(), left, top, plane, trunk, style}) a.add(v);
        return a;
    }

    /** A picture put in the atlas, under all there is. */
    static int[] place(BufferedImage img) {
        if (nextU + img.getWidth() > atlas.getWidth()) {
            nextU = 0;
            nextV += rowH + 1;
            rowH = 0;
        }
        while (nextV + img.getHeight() > atlas.getHeight()) {
            BufferedImage taller = new BufferedImage(atlas.getWidth(), atlas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
            taller.createGraphics().drawImage(atlas, 0, 0, null);
            atlas = taller;
        }
        int[] at = {nextU, nextV};
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) atlas.setRGB(at[0] + x, at[1] + y, img.getRGB(x, y));
        nextU += img.getWidth() + 1;
        rowH = Math.max(rowH, img.getHeight());
        return at;
    }

    static BufferedImage read(Path p) throws Exception {
        BufferedImage in = ImageIO.read(p.toFile()), out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) for (int x = 0; x < in.getWidth(); x++) out.setRGB(x, y, in.getRGB(x, y));
        return out;
    }

    static int[] ints(JsonArray a) {
        int[] v = new int[a.size()];
        for (int i = 0; i < v.length; i++) v[i] = a.get(i).isJsonPrimitive() ? a.get(i).getAsInt() : 0;
        return v;
    }
}
