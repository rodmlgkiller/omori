import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * PYREFLY FOREST's grounds without the squares its trees left. OMORI paints its forest floor dark and its clearings
 * teal, their edges organic: a band of a colour between them, blades of it into the dark. Under its trees the floor
 * goes on in plain tiles, so where Hs stood the trees up the ground shows squares: teal or dark tiles cut straight along
 * the tile grid, no band. Here a straight run (8 px or more along a row or column) where dark meets teal with nothing
 * between is such a cut. Each piece of dark or teal whose edges are mostly such cuts (a tile's floor showing where a
 * tree stood) takes the colour round it (its marks with it); near the cuts left (a clearing's edge under a tree) the
 * edge is smoothed (its squares and steps rounded off) and gets the band and its blades as OMORI's edges have them.
 * <p>
 * Usage: java Clearings.java &lt;omori/src/main/resources/assets/omori&gt; [--debug dir] ids...
 */
public class Clearings {

    static final int DARK = 0xFF0F78AF, TEAL = 0xFF0C9CBD, BAND = 0xFF0E83B3, LIGHT_BAND = 0xFF0D8CB7;
    /** A cut: so many pixels in a straight run where dark meets teal. */
    static final int RUN = 8;
    /** Marks within dark or teal (their grass, the canopy's strokes): at most so many pixels. */
    static final int MARK = 30;
    /** A piece takes the colour round it when this much of its edge is cuts, and it is no bigger than so many tiles. */
    static final double CUT_SHARE = 0.45;
    static final int MOST_TILES = 24;
    /** Kinds of pixel. */
    static final byte OTHER = 0, D = 1, T = 2, B = 3;

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        Path debug = null;
        int i = 1;
        if (a.length > 2 && a[1].equals("--debug")) {
            debug = Path.of(a[2]);
            Files.createDirectories(debug);
            i = 3;
        }
        for (; i < a.length; i++) {
            Path file = res.resolve("textures/headspace/" + a[i] + ".png");
            BufferedImage img = ImageIO.read(file.toFile());
            String report = clean(img, debug == null ? null : debug.resolve(a[i] + "_debug.png"));
            ImageIO.write(img, "png", file.toFile());
            System.out.printf("map %s: %s%n", a[i], report);
        }
    }

    static String clean(BufferedImage img, Path debug) throws Exception {
        int w = img.getWidth(), h = img.getHeight();
        byte[] k = kinds(img);
        int converted = 0, pieces = 0;
        // Pieces whose edges are mostly cuts take the colour round them (again: one taken may leave another so).
        for (int pass = 0; pass < 4; pass++) {
            boolean[] cut = cuts(k, w, h);
            int[] comp = new int[w * h];
            java.util.Arrays.fill(comp, -1);
            int changed = 0;
            for (int p = 0; p < w * h; p++) {
                if (comp[p] >= 0 || k[p] != D && k[p] != T) continue;
                List<Integer> piece = flood(k, comp, w, h, p, pieces++);
                int edge = 0, cuts = 0, toD = 0, toT = 0;
                for (int q : piece) {
                    int x = q % w, y = q / w;
                    int[][] nb = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
                    for (int[] n : nb) {
                        if (n[0] < 0 || n[1] < 0 || n[0] >= w || n[1] >= h) continue;
                        int o = n[1] * w + n[0];
                        if (k[o] == k[q]) continue;
                        edge++;
                        if (cut[q] && cut[o] && (k[o] == D || k[o] == T)) {
                            cuts++;
                            if (k[o] == D) toD++; else toT++;
                        }
                    }
                }
                if (edge == 0 || piece.size() > MOST_TILES * 1024 || cuts < CUT_SHARE * edge) continue;
                byte to = toD >= toT ? D : T;
                if (to == k[p]) continue;
                for (int q : piece) {
                    k[q] = to;
                    img.setRGB(q % w, q / w, to == D ? DARK : TEAL);
                }
                changed += piece.size();
            }
            converted += changed;
            if (changed == 0) break;
        }
        // The cuts left (a clearing's edge under a tree): near them, the edge smoothed (its squares and steps rounded
        // off), then the band and its blades all along the new edge.
        boolean[] cut = cuts(k, w, h);
        boolean[] zone = near(cut, w, h, ZONE);
        int smoothed = 0;
        for (int pass = 0; pass < 2; pass++) smoothed += smooth(img, k, zone, w, h);
        int banded = band(img, k, zone, w, h);
        if (debug != null) {
            BufferedImage d = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            for (int p = 0; p < w * h; p++) d.setRGB(p % w, p / w, cut[p] ? 0xFFFF0000 : zone[p] ? mix(img.getRGB(p % w, p / w)) : img.getRGB(p % w, p / w));
            ImageIO.write(d, "png", debug.toFile());
        }
        return String.format("%d px of pieces taken by the colour round them, %d px smoothed, %d px of band", converted, smoothed, banded);
    }

    /** How far from a cut its edge is smoothed and banded (px); the window each pixel takes its colour from (half). */
    static final int ZONE = 12, WINDOW = 9;

    static int mix(int c) {
        return 0xFF000000 | ((c >> 16 & 255) + 255) / 2 << 16 | ((c >> 8 & 255) + 200) / 2 << 8 | (c & 255) / 2;
    }

    /** The pixels within d (each way) of a marked one. */
    static boolean[] near(boolean[] mark, int w, int h, int d) {
        boolean[] rows = new boolean[w * h], out = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            int last = -1_000_000;
            for (int x = 0; x < w; x++) { if (mark[y * w + x]) last = x; if (x - last <= d) rows[y * w + x] = true; }
            last = 1_000_000;
            for (int x = w - 1; x >= 0; x--) { if (mark[y * w + x]) last = x; if (last - x <= d) rows[y * w + x] = true; }
        }
        for (int x = 0; x < w; x++) {
            int last = -1_000_000;
            for (int y = 0; y < h; y++) { if (rows[y * w + x]) last = y; if (y - last <= d) out[y * w + x] = true; }
            last = 1_000_000;
            for (int y = h - 1; y >= 0; y--) { if (rows[y * w + x]) last = y; if (last - y <= d) out[y * w + x] = true; }
        }
        return out;
    }

    /**
     * Each dark or teal pixel of the zone takes the colour most of the dark and teal round it have (a square window:
     * steps become slopes, squares round off); what is neither stays.
     */
    static int smooth(BufferedImage img, byte[] k, boolean[] zone, int w, int h) {
        int[] dark = new int[(w + 1) * (h + 1)], teal = new int[(w + 1) * (h + 1)];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = y * w + x, s = (y + 1) * (w + 1) + x + 1;
            dark[s] = dark[s - 1] + dark[s - w - 1] - dark[s - w - 2] + (k[p] == D ? 1 : 0);
            teal[s] = teal[s - 1] + teal[s - w - 1] - teal[s - w - 2] + (k[p] == T ? 1 : 0);
        }
        byte[] next = k.clone();
        int n = 0;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = y * w + x;
            if (!zone[p] || k[p] != D && k[p] != T) continue;
            int x0 = Math.max(0, x - WINDOW), y0 = Math.max(0, y - WINDOW), x1 = Math.min(w, x + WINDOW + 1), y1 = Math.min(h, y + WINDOW + 1);
            int d = sum(dark, w, x0, y0, x1, y1), t = sum(teal, w, x0, y0, x1, y1);
            byte to = d > t ? D : t > d ? T : k[p];
            if (to != k[p]) {
                next[p] = to;
                img.setRGB(x, y, to == D ? DARK : TEAL);
                n++;
            }
        }
        System.arraycopy(next, 0, k, 0, k.length);
        return n;
    }

    static int sum(int[] s, int w, int x0, int y0, int x1, int y1) {
        return s[y1 * (w + 1) + x1] - s[y0 * (w + 1) + x1] - s[y1 * (w + 1) + x0] + s[y0 * (w + 1) + x0];
    }

    /** Each pixel's kind; marks inside dark or teal (small, all round one of them) counted as it. */
    static byte[] kinds(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        byte[] k = new byte[w * h];
        for (int p = 0; p < w * h; p++) {
            int c = img.getRGB(p % w, p / w);
            k[p] = c == DARK ? D : c == TEAL ? T : c == BAND || c == LIGHT_BAND ? B : OTHER;
        }
        boolean[] seen = new boolean[w * h];
        for (int p = 0; p < w * h; p++) {
            if (seen[p] || k[p] != OTHER) continue;
            List<Integer> blob = new ArrayList<>();
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(p);
            seen[p] = true;
            int darkRound = 0, tealRound = 0;
            boolean mixed = false;
            while (!q.isEmpty() && blob.size() <= MARK) {
                int c = q.poll();
                blob.add(c);
                int x = c % w, y = c / w;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h) { mixed = true; continue; }
                    int o = ny * w + nx;
                    if (k[o] == OTHER) {
                        if (!seen[o]) { seen[o] = true; q.add(o); }
                    } else if (k[o] == B) {
                        mixed = true;
                    } else if (k[o] == D) {
                        darkRound++;
                    } else {
                        tealRound++;
                    }
                }
            }
            if (blob.size() > MARK || !q.isEmpty() || mixed || darkRound + tealRound == 0) continue;
            int x0 = w, x1 = -1, y0 = h, y1 = -1;
            for (int c : blob) {
                x0 = Math.min(x0, c % w); x1 = Math.max(x1, c % w); y0 = Math.min(y0, c / w); y1 = Math.max(y1, c / w);
            }
            byte round = darkRound >= tealRound ? D : T;
            if (x1 - x0 < 2 && y1 - y0 >= SLIVER) {
                // A tree's sliver left standing in the ground (a column or two of its trunk's edge): the ground there.
                for (int c : blob) {
                    k[c] = round;
                    img.setRGB(c % w, c / w, round == D ? DARK : TEAL);
                }
            } else if (darkRound == 0 || tealRound == 0) {
                for (int c : blob) k[c] = round;
            }
        }
        return k;
    }

    /** A sliver of a tree: a mark at most 2 px wide and at least this tall. */
    static final int SLIVER = 10;

    /** Pixels on either side of a cut: dark right against teal along a straight run of RUN or more. */
    static boolean[] cuts(byte[] k, int w, int h) {
        boolean[] cut = new boolean[w * h];
        // Between columns x and x + 1, down a run of rows; between rows y and y + 1, along a run of columns.
        for (int x = 0; x + 1 < w; x++) {
            int start = -1;
            for (int y = 0; y <= h; y++) {
                boolean meet = y < h && meets(k[y * w + x], k[y * w + x + 1]);
                if (meet && start < 0) start = y;
                if (!meet && start >= 0) {
                    if (y - start >= RUN) for (int yy = start; yy < y; yy++) { cut[yy * w + x] = true; cut[yy * w + x + 1] = true; }
                    start = -1;
                }
            }
        }
        for (int y = 0; y + 1 < h; y++) {
            int start = -1;
            for (int x = 0; x <= w; x++) {
                boolean meet = x < w && meets(k[y * w + x], k[(y + 1) * w + x]);
                if (meet && start < 0) start = x;
                if (!meet && start >= 0) {
                    if (x - start >= RUN) for (int xx = start; xx < x; xx++) { cut[y * w + xx] = true; cut[(y + 1) * w + xx] = true; }
                    start = -1;
                }
            }
        }
        return cut;
    }

    static boolean meets(byte p, byte q) {
        return p == D && q == T || p == T && q == D;
    }

    static List<Integer> flood(byte[] k, int[] comp, int w, int h, int start, int id) {
        List<Integer> piece = new ArrayList<>();
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start);
        comp[start] = id;
        while (!q.isEmpty()) {
            int c = q.poll();
            piece.add(c);
            int x = c % w, y = c / w;
            int[][] nb = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
            for (int[] n : nb) {
                if (n[0] < 0 || n[1] < 0 || n[0] >= w || n[1] >= h) continue;
                int o = n[1] * w + n[0];
                if (comp[o] < 0 && k[o] == k[start]) {
                    comp[o] = id;
                    q.add(o);
                }
            }
        }
        return piece;
    }

    /**
     * Along each cut, OMORI's edge as its painted ones are: a band of its colour 3 or 4 px into the dark, tufts of
     * blades out of it into the dark (2 to 4 px high, a pixel lower each side of their tip, every 4 to 7 px), and its
     * streaks a little into the teal. Where the pattern falls along a cut is fixed by where the cut is (the same each run).
     */
    static int band(BufferedImage img, byte[] k, boolean[] zone, int w, int h) {
        List<int[]> meets = new ArrayList<>();
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = y * w + x;
            if (!zone[p] || k[p] != D) continue;
            int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] d : nb) {
                int tx = x + d[0], ty = y + d[1];
                if (tx < 0 || ty < 0 || tx >= w || ty >= h || k[ty * w + tx] != T) continue;
                // Dark at (x, y), teal at (tx, ty): into the dark is -d.
                meets.add(new int[]{x, y, -d[0], -d[1]});
            }
        }
        int n = 0;
        for (int[] m : meets) {
            int x = m[0], y = m[1], ux = m[2], uy = m[3];
            // Along the cut (s) and which cut (line): the pattern's place.
            int s = ux != 0 ? y : x, line = ux != 0 ? x * 2 + ux : y * 2 + uy;
            int depth = 3 + (hash(line, s, 1) & 1);
            int blade = 0;
            for (int c = s - 2; c <= s + 2; c++) {
                if (hash(line, c, 2) % 5 == 0) blade = Math.max(blade, 2 + hash(line, c, 3) % 3 - Math.abs(s - c));
            }
            for (int i = 0; i < depth + blade; i++) {
                int px = x + ux * i, py = y + uy * i;
                if (px < 0 || py < 0 || px >= w || py >= h || k[py * w + px] != D && k[py * w + px] != B) break;
                n += paint(img, k, px, py, BAND);
            }
            // Its streaks into the teal.
            int streak = hash(line, s, 4) % 10 < 7 ? 1 + (hash(line, s, 5) % 10 < 4 ? 1 : 0) + (hash(line, s, 6) % 10 < 2 ? 1 : 0) : 0;
            for (int i = 1; i <= streak; i++) {
                int px = x - ux * i, py = y - uy * i;
                if (px < 0 || py < 0 || px >= w || py >= h || k[py * w + px] != T) break;
                n += paint(img, k, px, py, BAND);
            }
        }
        return n;
    }

    static int hash(int line, int s, int salt) {
        long v = line * 0x9E3779B97F4A7C15L + s * 0xC2B2AE3D27D4EB4FL + salt * 0x165667B19E3779F9L;
        v ^= v >>> 31;
        v *= 0xBF58476D1CE4E5B9L;
        v ^= v >>> 29;
        return (int) (v & 0x7FFFFFFF);
    }

    static int paint(BufferedImage img, byte[] k, int x, int y, int c) {
        int w = img.getWidth();
        if (img.getRGB(x, y) == c) return 0;
        img.setRGB(x, y, c);
        k[y * w + x] = B;
        return 1;
    }
}
