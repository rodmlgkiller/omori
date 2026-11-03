import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * PYREFLY FOREST's glitch foci (HsMap.foci, client/GlitchFoci): where the forest's heights didn't come through (OMORI's
 * cliff faces still lying flat on ground with no height), and a few places anywhere. Each tile on the ground (no height,
 * not a raised cliff's face) a sixteenth or more of whose picture is a face's purple (a whole face, or what is left of
 * one's outline) is such a place; two or more near each other make one focus (by blocks of 6 x 6 tiles), at their
 * middle, as wide as they are. Then a few more where nothing
 * is (one for every 300 tiles of the map, at least one), on ground that is walked on, away from the ways out and from
 * the other foci (by its id: the same each run). Written as "foci": [[x, y, r], ...] (map pixels: middle, reach).
 * <p>
 * Usage: java -cp gson.jar Foci.java &lt;omori/src/main/resources/assets/omori&gt; ids...
 */
public class Foci {

    static final int T = 32, BLOCK = 6;
    /** PYREFLY FOREST's faces' purples. */
    static final Set<Integer> FACE = Set.of(0xB46EDD, 0xA75ADF, 0x8B5BD3, 0x8550D6);
    /** A focus's reach (map pixels): at least, at most; a random one's. */
    static final int LEAST = 96, MOST = 160, RANDOM = 112;

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        for (int i = 1; i < a.length; i++) {
            int id = Integer.parseInt(a[i]);
            Path file = res.resolve("headspace/" + id + ".json");
            String text = Files.readString(file);
            JsonObject map = JsonParser.parseString(text).getAsJsonObject();
            BufferedImage ground = ImageIO.read(res.resolve("textures/headspace/" + id + ".png").toFile());
            int w = map.get("width").getAsInt(), h = map.get("height").getAsInt();
            JsonArray cells = map.getAsJsonArray("cells"), levels = map.getAsJsonArray("levels"), kinds = map.getAsJsonArray("kinds");
            // Flat faces: tiles on the ground a sixteenth of whose picture is a face.
            boolean[] flat = new boolean[w * h];
            for (int ty = 0; ty < h; ty++) for (int tx = 0; tx < w; tx++) {
                if (levels.get(ty).getAsString().charAt(tx) != '0' || kinds.get(ty).getAsString().charAt(tx) == 'f') continue;
                int n = 0;
                for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (FACE.contains(ground.getRGB(tx * T + x, ty * T + y) & 0xFFFFFF)) n++;
                flat[ty * w + tx] = n >= T * T / 16;
            }
            List<int[]> foci = new ArrayList<>();
            for (int by = 0; by < h; by += BLOCK) for (int bx = 0; bx < w; bx += BLOCK) {
                int n = 0, sx = 0, sy = 0, x0 = w, x1 = -1, y0 = h, y1 = -1;
                for (int ty = by; ty < Math.min(h, by + BLOCK); ty++) for (int tx = bx; tx < Math.min(w, bx + BLOCK); tx++) {
                    if (!flat[ty * w + tx]) continue;
                    n++;
                    sx += tx;
                    sy += ty;
                    x0 = Math.min(x0, tx); x1 = Math.max(x1, tx); y0 = Math.min(y0, ty); y1 = Math.max(y1, ty);
                }
                if (n < 2) continue;
                int r = Math.max(LEAST, Math.min(MOST, Math.max(x1 - x0 + 1, y1 - y0 + 1) * T / 2 + T));
                foci.add(new int[]{(int) ((sx / (double) n + 0.5) * T), (int) ((sy / (double) n + 0.5) * T), r});
            }
            int flats = foci.size();
            // A few anywhere: on walked ground, away from the ways out and the other foci.
            Random random = new Random(id * 7919L);
            int want = Math.max(1, w * h / 300);
            JsonArray transfers = map.getAsJsonArray("transfers");
            for (int tries = 0; tries < 2000 && foci.size() < flats + want; tries++) {
                int tx = random.nextInt(w), ty = random.nextInt(h);
                if (cells.get(ty).getAsString().charAt(tx) != '.') continue;
                int px = tx * T + T / 2, py = ty * T + T / 2;
                boolean clear = true;
                for (int[] f : foci) clear &= Math.hypot(f[0] - px, f[1] - py) > 8 * T;
                for (int t = 0; t < transfers.size() && clear; t++) {
                    JsonObject way = transfers.get(t).getAsJsonObject();
                    double dx = Math.max(0, Math.max(way.get("x0").getAsInt() - tx, tx - way.get("x1").getAsInt()));
                    double dy = Math.max(0, Math.max(way.get("y0").getAsInt() - ty, ty - way.get("y1").getAsInt()));
                    clear = Math.hypot(dx, dy) > 5;
                }
                if (clear) foci.add(new int[]{px, py, RANDOM});
            }
            JsonArray list = new JsonArray();
            for (int[] f : foci) {
                JsonArray one = new JsonArray();
                for (int n : f) one.add(n);
                list.add(one);
            }
            map.add("foci", list);
            Files.writeString(file, map.toString() + (text.endsWith("\n") ? "\n" : ""));
            System.out.printf("map %d: %d foci where its heights are flat, %d anywhere%n", id, flats, foci.size() - flats);
        }
    }
}
