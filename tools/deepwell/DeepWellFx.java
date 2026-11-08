import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The DEEP WELL's effects' pictures, drawn here (pixel art in OMORI's sea colours, no picture of OMORI's for them):
 * <ul>
 * <li>smoke.png (64 x 256, its top and bottom meeting): the black smoke rising out of the holes the KEYS leave
 * (client/DeepWellHoles), in wisps, its edges thinning out;</li>
 * <li>splash.png (6 frames of 48 x 48, side by side): water splashing up where something falls into the sea (a crown of
 * it going up and coming down, its drops; client/DeepWellDive);</li>
 * <li>ripple.png (4 frames of 64 x 64): the rings spreading on the sea from there.</li>
 * </ul>
 * java DeepWellFx.java TEXTURES_DIR(assets/omori/textures/deepwell)
 */
public class DeepWellFx {

    static final int OUTLINE = 0xFF2D1E8A, WATER = 0xFFA8E8FF, SHINE = 0xFFFFFFFF, DEEP = 0xFF6FB6F2;

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        ImageIO.write(smoke(), "png", new File(out, "smoke.png"));
        ImageIO.write(splash(), "png", new File(out, "splash.png"));
        ImageIO.write(ripple(), "png", new File(out, "ripple.png"));
        System.out.println("smoke, splash, ripple");
    }

    // ---------------------------------------------------------------- smoke

    static double lattice(int x, int y, int salt, int px, int py) {
        x = Math.floorMod(x, px);
        y = Math.floorMod(y, py);
        int h = x * 0x27D4EB2D ^ y * 0x165667B1 ^ salt * 0x3C6EF372;
        h ^= h >>> 15;
        h *= 0x85EBCA6B;
        h ^= h >>> 13;
        h *= 0xC2B2AE35;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }

    /** Smooth noise, repeating every px x py cells, of cells this big. */
    static double noise(double x, double y, int cell, int salt, int w, int h) {
        double fx = x / cell, fy = y / cell;
        int ix = (int) Math.floor(fx), iy = (int) Math.floor(fy), px = w / cell, py = h / cell;
        double tx = fx - ix, ty = fy - iy, sx = tx * tx * (3 - 2 * tx), sy = ty * ty * (3 - 2 * ty);
        double a = lattice(ix, iy, salt, px, py), b = lattice(ix + 1, iy, salt, px, py), c = lattice(ix, iy + 1, salt, px, py), d = lattice(ix + 1, iy + 1, salt, px, py);
        double top = a + (b - a) * sx, bottom = c + (d - c) * sx;
        return top + (bottom - top) * sy;
    }

    static BufferedImage smoke() {
        int w = 64, h = 256;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                // Wisps (several sizes of noise, the big ones stretched up), thinning out to its sides.
                double n = 0.5 * noise(x, y, 16, 1, w, h) + 0.3 * noise(x, y * 0.5, 8, 2, w, h / 2) + 0.2 * noise(x, y, 4, 3, w, h);
                double side = 1 - Math.pow(Math.abs(x + 0.5 - w / 2.0) / (w / 2.0), 1.6);
                double v = n * (0.35 + 0.65 * side) + 0.35 * side - 0.28;
                // (Pixel art: a few steps of see-through, not a smooth ramp.)
                int alpha = v > 0.52 ? 235 : v > 0.42 ? 170 : v > 0.32 ? 100 : v > 0.24 ? 45 : 0;
                img.setRGB(x, y, alpha << 24 | 0x0A0612);
            }
        }
        return img;
    }

    // ---------------------------------------------------------------- splash

    /** Its water (a mask), then outlined and shone. */
    static BufferedImage splash() {
        int s = 48, frames = 6;
        BufferedImage img = new BufferedImage(s * frames, s, BufferedImage.TYPE_INT_ARGB);
        // Per frame: the crown's height and spread, the column's height, drops (x, y from the bottom, r).
        double[][] crown = {{5, 8}, {14, 11}, {22, 13}, {15, 15}, {7, 16}, {2, 17}};
        double[] column = {3, 10, 22, 14, 4, 0};
        double[][][] drops = {
                {},
                {{-9, 18, 1.5}, {9, 19, 1.5}},
                {{-14, 27, 2}, {13, 28, 2}, {0, 30, 2.2}, {-5, 33, 1.3}},
                {{-17, 30, 2}, {16, 31, 2}, {0, 36, 2}, {6, 26, 1.5}, {-7, 24, 1.5}},
                {{-19, 22, 1.8}, {18, 20, 1.8}, {1, 30, 1.8}, {-9, 14, 1.3}, {10, 13, 1.3}},
                {{-20, 10, 1.5}, {19, 8, 1.5}, {0, 16, 1.5}}};
        for (int f = 0; f < frames; f++) {
            boolean[][] m = new boolean[s][s];
            double cx = s / 2.0 - 0.5, base = s - 6;
            // The crown: a ring of water seen from the side, its sides going up (a "U" opened up).
            double ch = crown[f][0], spread = crown[f][1];
            for (int x = 0; x < s; x++) {
                double dx = x - cx;
                if (Math.abs(dx) <= spread) {
                    double edge = Math.abs(dx) / spread;
                    // (Higher at its sides, lower in the middle: its rim seen from the side; a little dome at its foot.)
                    double top = base - ch * (0.25 + 0.75 * Math.pow(edge, 2.2)) - 2;
                    for (int y = 0; y < s; y++) {
                        if (y >= top && y <= base + 1) m[y][x] = true;
                    }
                }
            }
            // The column up the middle.
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    double dx = x - cx, up = base - y;
                    if (up >= 0 && up <= column[f] && Math.abs(dx) <= 2.2 - up / Math.max(1, column[f]) * 1.2) m[y][x] = true;
                }
            }
            for (double[] d : drops[f]) {
                for (int y = 0; y < s; y++) {
                    for (int x = 0; x < s; x++) {
                        double dx = x - (cx + d[0]), dy = y - (base - d[1]);
                        if (dx * dx + dy * dy <= d[2] * d[2]) m[y][x] = true;
                    }
                }
            }
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    int c = 0;
                    if (m[y][x]) {
                        boolean shine = y > 0 && x > 0 && !m[y - 1][x] && !m[y][x - 1];
                        boolean deep = y + 1 < s && m[y + 1][x] && y > base - 3;
                        c = shine ? SHINE : deep ? DEEP : WATER;
                    } else if (near(m, x, y)) {
                        c = OUTLINE;
                    }
                    img.setRGB(f * s + x, y, c);
                }
            }
        }
        return img;
    }

    static boolean near(boolean[][] m, int x, int y) {
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            int nx = x + d[0], ny = y + d[1];
            if (ny >= 0 && ny < m.length && nx >= 0 && nx < m[0].length && m[ny][nx]) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- ripples

    static BufferedImage ripple() {
        int s = 64, frames = 4;
        BufferedImage img = new BufferedImage(s * frames, s, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            double r = 9 + f * 7.5;
            int alpha = 230 - f * 50;
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    double dx = x - s / 2.0 + 0.5, dy = y - s / 2.0 + 0.5, d = Math.sqrt(dx * dx + dy * dy);
                    int c = 0;
                    if (Math.abs(d - r) < 1.1) c = alpha << 24 | 0xFFFFFF;
                    else if (Math.abs(d - (r - 4)) < 0.8 && f < 3) c = (alpha / 2) << 24 | 0xC8F2FF;
                    img.setRGB(f * s + x, y, c);
                }
            }
        }
        return img;
    }
}
