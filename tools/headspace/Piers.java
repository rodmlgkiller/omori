import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * A pier's walkways all seen from above (map 326, VAST FOREST PIER). OMORI draws the ones running north-south from above,
 * but those running east-west as seen from the side: under their planks, the planks' thickness and their posts going
 * down into the water. Under each east-west one (a row's run of walked tiles with water under them), its planks' bottom
 * edge drawn as their top edge (mirrored) and the sea's own tile on down where their side and posts were; where a
 * north-south one goes on down from it, as it is. Under what stands in the sea away from them (lamps, trees), and on the
 * open sea, only the sea (what OMORI's floor has of them: a pole's foot, ripples round a trunk, a lamp cut by the map's
 * edge).
 * <p>
 * Usage: java -cp gson.jar Piers.java &lt;omori/src/main/resources/assets/omori&gt; &lt;mapIds...&gt;
 */
public class Piers {

    static final int T = 32;
    /** Under a walked row's top (map pixels): its planks' bottom edge's two rows, then the sea down to the last. */
    static final int EDGE = 35, LAST = 51;
    /** How far (map pixels) a north-south walkway's planks go past its column. */
    static final int WIDER = 8;

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            JsonObject map = JsonParser.parseString(Files.readString(res.resolve("headspace/" + id + ".json"))).getAsJsonObject();
            JsonArray rows = map.getAsJsonArray("cells");
            int w = map.get("width").getAsInt(), h = map.get("height").getAsInt();
            char[] cells = new char[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) cells[y * w + x] = rows.get(y).getAsString().charAt(x);
            Path file = res.resolve("textures/headspace/" + id + ".png");
            BufferedImage ground = ImageIO.read(file.toFile());
            int[] sea = sea(ground, cells, w, h);
            int changed = 0, runs = 0;
            for (int ty = 0; ty + 1 < h; ty++) {
                for (int tx = 0; tx < w; tx++) {
                    if (cells[ty * w + tx] != '.' || tx > 0 && cells[ty * w + tx - 1] == '.') continue;
                    int end = tx;
                    while (end + 1 < w && cells[ty * w + end + 1] == '.') end++;
                    if (end == tx) continue;
                    runs++;
                    for (int px = tx * T; px < (end + 1) * T; px++) {
                        // (Water under it, no north-south walkway going on down there.)
                        if (cells[(ty + 1) * w + px / T] != '~' || walked(cells, w, (px - WIDER) / T, ty + 1) || walked(cells, w, (px + WIDER) / T, ty + 1)) continue;
                        int top = ty * T;
                        changed += set(ground, px, top + EDGE, ground.getRGB(px, top + 1));
                        changed += set(ground, px, top + EDGE + 1, ground.getRGB(px, top));
                        for (int py = top + EDGE + 2; py <= top + LAST && py < ground.getHeight(); py++) changed += set(ground, px, py, sea[(py % T) * T + px % T]);
                    }
                }
            }
            // What stands in the sea, away from the walkways (its lamps, its trees): under it, only the sea (OMORI's floor
            // has a lamp's pole's foot, a tree's ripples round its trunk; they stand up now).
            int under = 0;
            for (var e : map.getAsJsonArray("things")) {
                JsonArray t = e.getAsJsonArray();
                int tw = t.get(2).getAsInt(), th = t.get(3).getAsInt(), left = t.get(4).getAsInt(), top = t.get(5).getAsInt();
                int footX = (left + tw / 2) / T, footY = t.get(6).getAsInt() / T;
                if (footX < 0 || footY < 0 || footX >= w || footY >= h || cells[footY * w + footX] == '.') continue;
                boolean walkway = false;
                for (int ty = Math.max(0, (top - 1) / T); ty <= Math.min(h - 1, (top + th) / T); ty++) {
                    for (int tx = Math.max(0, (left - 1) / T); tx <= Math.min(w - 1, (left + tw) / T); tx++) walkway |= cells[ty * w + tx] == '.';
                }
                if (walkway) continue;
                for (int py = Math.max(0, top); py < Math.min(ground.getHeight(), top + th); py++) {
                    for (int px = Math.max(0, left); px < Math.min(ground.getWidth(), left + tw); px++) under += set(ground, px, py, sea[(py % T) * T + px % T]);
                }
            }
            // The open sea (no walkway next to it): its own tile only (a lamp cut by the map's edge, standing off it, lay on it).
            int open = 0;
            for (int ty = 0; ty < h; ty++) for (int tx = 0; tx < w; tx++) {
                boolean walkway = cells[ty * w + tx] != '~';
                for (int dy = -1; dy <= 1 && !walkway; dy++) for (int dx = -1; dx <= 1; dx++) walkway |= walked(cells, w, tx + dx, Math.max(0, Math.min(h - 1, ty + dy)));
                if (walkway) continue;
                for (int p = 0; p < T * T; p++) open += set(ground, tx * T + p % T, ty * T + p / T, sea[p]);
            }
            ImageIO.write(ground, "png", file.toFile());
            System.out.printf("map %d: %d east-west walkways, %d pixels drawn again; %d of what stands in the sea off it; %d of the open sea%n",
                    id, runs, changed, under, open);
        }
    }

    static boolean walked(char[] cells, int w, int tx, int ty) {
        return tx >= 0 && tx < w && cells[ty * w + tx] == '.';
    }

    static int set(BufferedImage img, int x, int y, int c) {
        if (img.getRGB(x, y) == c) return 0;
        img.setRGB(x, y, c);
        return 1;
    }

    /** The sea's own tile: the most common picture of the map's water tiles ('~'). */
    static int[] sea(BufferedImage ground, char[] cells, int w, int h) {
        Map<String, int[]> seen = new HashMap<>();
        Map<String, Integer> count = new HashMap<>();
        String best = null;
        for (int ty = 0; ty < h; ty++) for (int tx = 0; tx < w; tx++) {
            if (cells[ty * w + tx] != '~') continue;
            int[] tile = ground.getRGB(tx * T, ty * T, T, T, null, 0, T);
            String key = java.util.Arrays.toString(tile);
            seen.putIfAbsent(key, tile);
            int n = count.merge(key, 1, Integer::sum);
            if (best == null || n > count.get(best)) best = key;
        }
        return seen.get(best);
    }
}
