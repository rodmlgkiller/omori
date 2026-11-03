import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * NORTH COAST's pink sand patches (map 90) whole again where its trees ate them. OMORI draws them on the tile grid's
 * corners: each 32 px grid point sand or grass, each tile drawn by its four corners (TL TR BL BR), the sand's edge and
 * its blades along the tile's middle lines. Where the canopy of OMORI's trees hid them, the ground came out cut (straight
 * or canopy-shaped edges without blades), and with the canopy's pink touches left on the grass. Each corner is read
 * from the ground (the colour at it and round it), and every tile from row y0 down whose drawing isn't its corners' own
 * (the commonest drawing of those corners on the map) is drawn as its corners' own: the cut edges close with their
 * blades, the stray marks go (sand all through keeps its speckles).
 * <p>
 * Usage: java SandEdges.java &lt;omori/src/main/resources/assets/omori&gt; 90 17
 */
public class SandEdges {

    static final int T = 32, SAND = 0xFFFAE5FD, GRASS = 0xFFD2FFDD;

    public static void main(String[] a) throws Exception {
        Path file = Path.of(a[0]).resolve("textures/headspace/" + a[1] + ".png");
        int y0 = Integer.parseInt(a[2]);
        BufferedImage in = ImageIO.read(file.toFile());
        int w = in.getWidth() / T, h = in.getHeight() / T;
        int[][] v = new int[h + 1][w + 1];
        for (int y = 0; y <= h; y++) for (int x = 0; x <= w; x++) v[y][x] = corner(in, Math.min(x * T, in.getWidth() - 1), Math.min(y * T, in.getHeight() - 1));
        // Each corners' own drawing: the commonest of theirs that is as its corners are (each quarter's middle sand or
        // grass as its corner: not a cut one), the first found of those as common.
        Map<Integer, Map<String, Integer>> counts = new HashMap<>();
        Map<String, int[]> drawings = new HashMap<>();
        for (int ty = y0; ty < h; ty++) for (int tx = 0; tx < w; tx++) {
            int key = key(v, tx, ty);
            if (key < 0 || !asCorners(in, tx, ty, key)) continue;
            int[] px = in.getRGB(tx * T, ty * T, T, T, null, 0, T);
            String hash = key + ":" + Arrays.hashCode(px);
            drawings.putIfAbsent(hash, px);
            counts.computeIfAbsent(key, k -> new LinkedHashMap<>()).merge(hash, 1, Integer::sum);
        }
        Map<Integer, String> own = new HashMap<>();
        counts.forEach((key, c) -> own.put(key, Collections.max(c.entrySet(), Map.Entry.comparingByValue()).getKey()));
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(in, 0, 0, null);
        int redrawn = 0;
        for (int ty = y0; ty < h; ty++) for (int tx = 0; tx < w; tx++) {
            int key = key(v, tx, ty);
            // (Grass: only a cut piece of sand in it, or the canopy's stray pink touches.)
            if (key < 0 || key == 0 && sand(in, tx, ty) <= 40 && !strayMarks(in, tx, ty) || key == 15 && fullSand(in, tx, ty)) continue;
            int[] px = in.getRGB(tx * T, ty * T, T, T, null, 0, T);
            String mine = own.get(key);
            if (mine == null || mine.equals(key + ":" + Arrays.hashCode(px))) continue;
            out.setRGB(tx * T, ty * T, T, T, drawings.get(mine), 0, T);
            redrawn++;
        }
        ImageIO.write(out, "png", file.toFile());
        System.out.printf("map %s: %d tiles drawn as their corners' own%n", a[1], redrawn);
    }

    /** 1 sand, 0 grass, -1 something else (water, the shore, a cliff...). */
    static int kind(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        if (c == GRASS) return 0;
        if (c == SAND) return 1;
        if (b < 200) return -1;
        return g > r ? 0 : r > 220 && b > 220 ? 1 : -1;
    }

    /** A grid point: sand or grass as most of it and the middles of the four quarters round it are (a speck can't sway it). */
    static int corner(BufferedImage in, int x, int y) {
        int sand = 0, grass = 0;
        for (int[] d : new int[][]{{0, 0}, {-8, -8}, {8, -8}, {-8, 8}, {8, 8}}) {
            int k = kind(in.getRGB(Math.max(0, Math.min(in.getWidth() - 1, x + d[0])), Math.max(0, Math.min(in.getHeight() - 1, y + d[1]))));
            if (k == 1) sand++;
            else if (k == 0) grass++;
        }
        return sand >= 3 ? 1 : grass >= 3 ? 0 : -1;
    }

    /** Whether each quarter's middle is sand or grass as its corner is (TL, TR, BL, BR: the key's bits, high first). */
    static boolean asCorners(BufferedImage in, int tx, int ty, int key) {
        for (int q = 0; q < 4; q++) {
            int k = kind(in.getRGB(tx * T + (q % 2 == 0 ? 8 : 24), ty * T + (q < 2 ? 8 : 24)));
            if (k != (key >> (3 - q) & 1)) return false;
        }
        return true;
    }

    static int key(int[][] v, int tx, int ty) {
        int tl = v[ty][tx], tr = v[ty][tx + 1], bl = v[ty + 1][tx], br = v[ty + 1][tx + 1];
        return tl < 0 || tr < 0 || bl < 0 || br < 0 ? -1 : tl * 8 + tr * 4 + bl * 2 + br;
    }

    static int sand(BufferedImage in, int tx, int ty) {
        int n = 0;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (kind(in.getRGB(tx * T + x, ty * T + y)) == 1) n++;
        return n;
    }

    /** A few pixels (under 30) not grass: what's left of OMORI's canopy pattern (its pink touches). */
    static boolean strayMarks(BufferedImage in, int tx, int ty) {
        int other = 0;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (in.getRGB(tx * T + x, ty * T + y) != GRASS) other++;
        return other > 0 && other < 30;
    }

    /** Sand all through (speckles and all): nothing of grass or blades in it. */
    static boolean fullSand(BufferedImage in, int tx, int ty) {
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (kind(in.getRGB(tx * T + x, ty * T + y)) == 0) return false;
        return true;
    }
}
