import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * The RUBBER BAND's and BIG RUBBER BAND's item drawings (36 x 36): the band's inside cut out (it was left black), and the
 * big one drawn bigger than the other (it was the same).
 * <ul>
 *     <li>The inside: what is (nearly) black inside the band, reached from its middle, see-through; the dark greys between
 *     it and the white band (black blended into white) too, the lighter ones white.</li>
 *     <li>The big one: the band cut out so, BIG times as big, its middle where it was; each pixel the band where most of
 *     it (sampled 4 x 4) falls on the band, as light as there.</li>
 * </ul>
 * Usage: java RubberBands.java &lt;omori/src/main/resources/assets/omori/textures/item&gt; [the band's drawing as it was]
 */
public class RubberBands {

    /** How many times bigger the BIG RUBBER BAND is drawn. */
    static final double BIG = 1.45;
    /** Darker than this (0 to 255) is the inside (black, or black blended in). */
    static final int INSIDE = 0x80;

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0]);
        BufferedImage band = ImageIO.read(a.length > 1 ? new File(a[1]) : new File(dir, "rubber_band.png"));
        BufferedImage small = cutOut(band);
        ImageIO.write(small, "png", new File(dir, "rubber_band.png"));
        ImageIO.write(bigger(small, BIG), "png", new File(dir, "big_rubber_band.png"));
        System.out.println("wrote rubber_band.png, big_rubber_band.png");
    }

    static int light(int argb) {
        return ((argb >> 16 & 255) + (argb >> 8 & 255) + (argb & 255)) / 3;
    }

    /** The band with its inside see-through. */
    static BufferedImage cutOut(BufferedImage in) {
        int w = in.getWidth(), h = in.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        // Its middle: the middle of what is opaque.
        long sx = 0, sy = 0, n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((in.getRGB(x, y) >>> 24) > 0) {
                    sx += x;
                    sy += y;
                    n++;
                }
            }
        }
        int mx = (int) (sx / n), my = (int) (sy / n);
        boolean[] inside = new boolean[w * h];
        ArrayDeque<int[]> open = new ArrayDeque<>();
        if (light(in.getRGB(mx, my)) < INSIDE) {
            inside[my * w + mx] = true;
            open.add(new int[]{mx, my});
        }
        while (!open.isEmpty()) {
            int[] c = open.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = c[0] + d[0], y = c[1] + d[1];
                if (x < 0 || y < 0 || x >= w || y >= h || inside[y * w + x]) {
                    continue;
                }
                int p = in.getRGB(x, y);
                if ((p >>> 24) > 0 && light(p) < INSIDE) {
                    inside[y * w + x] = true;
                    open.add(new int[]{x, y});
                }
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = in.getRGB(x, y);
                if (inside[y * w + x]) {
                    out.setRGB(x, y, 0);
                } else if ((p >>> 24) > 0 && light(p) < 0xC8 && touches(inside, w, h, x, y)) {
                    // (Black blended into the white band at its inner edge: the band's white.)
                    out.setRGB(x, y, 0xFFFFFFFF);
                } else {
                    out.setRGB(x, y, p);
                }
            }
        }
        return out;
    }

    static boolean touches(boolean[] inside, int w, int h, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && inside[ny * w + nx]) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The band {@code times} as big, round the middle of the picture. */
    static BufferedImage bigger(BufferedImage band, double times) {
        int w = band.getWidth(), h = band.getHeight();
        // Round what it covers' middle.
        double cx = 0, cy = 0;
        int n = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((band.getRGB(x, y) >>> 24) >= 128) {
                    cx += x + 0.5;
                    cy += y + 0.5;
                    n++;
                }
            }
        }
        cx /= n;
        cy /= n;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        double ox = w / 2.0, oy = h / 2.0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int on = 0;
                long light = 0;
                for (int sy = 0; sy < 4; sy++) {
                    for (int sx = 0; sx < 4; sx++) {
                        double px = cx + (x + (sx + 0.5) / 4 - ox) / times, py = cy + (y + (sy + 0.5) / 4 - oy) / times;
                        int ix = (int) Math.floor(px), iy = (int) Math.floor(py);
                        if (ix >= 0 && iy >= 0 && ix < w && iy < h && (band.getRGB(ix, iy) >>> 24) >= 128) {
                            on++;
                            light += light(band.getRGB(ix, iy));
                        }
                    }
                }
                if (on >= 8) {
                    int l = (int) (light / on);
                    out.setRGB(x, y, 0xFF000000 | l << 16 | l << 8 | l);
                }
            }
        }
        return out;
    }
}
