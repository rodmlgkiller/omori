import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * BASIL's SOMETHING as a model (the user, 2026-12-28: "podrias hacer un modelo de esta criatura en minecraft", with
 * OMORI's drawing of it and its picture with BASIL; "el something que quiero que hagas es el de basil"): the atlas of
 * its face, every piece OMORI's own drawing ($BS_BASIL_SOMETHING_GROW, the frame of it grown whole: its second row), for
 * client/something/BasilSomethingModel to give thickness. Run at the repo's root:
 * {@code java tools/something/BasilSomethingArt.java <dir with img/$BS_BASIL_SOMETHING_GROW.png (OmoriSource's img/characters)>}.
 * <ul>
 * <li>(0,0) 25x11 and (32,0) 16x26: its two eyes (the one over the mouth; the slanted one past its corner), their
 * pupils kept, a black rim round each.</li>
 * <li>(64,0) 8x8: its big fang, at the mouth's upper left.</li>
 * <li>(0,32) 76x24: the upper jaw's teeth as drawn, hanging from the mouth's sloping top; (0,64) 76x16: the lower
 * jaw's, standing on its floor (each tooth where the drawing has it: its root a shade darker).</li>
 * </ul>
 * It prints where each tooth is, so the model can hang them one by one.
 */
public class BasilSomethingArt {

    static final String OUT = "src/main/resources/assets/omori/textures/entity/basil_something.png";
    static final int WHITE = 0xFFF6F4FC, ROOT = 0xFFC9C5DE, PUPIL = 0xFF000000, RIM = 0xFF0A0A18;
    /** STRANGER's copy (client/something/BasilSomethingRound, black all over): the same, the rim round its eyes black. */
    static final String OUT_BLACK = "src/main/resources/assets/omori/textures/entity/basil_something_black.png";
    static final int RIM_BLACK = 0xFF040405;
    /** The grown frame of the sheet (its second row). */
    static final int FRAME_X = 0, FRAME_Y = 224;
    /** Its eyes in that frame: over the mouth; past the mouth's corner (slanted): left, top, width, height. */
    static final int[][] EYES = {{213, 102, 21, 7}, {191, 117, 12, 22}};
    static final int[] FANG = {207, 111, 6, 6};
    /** The mouth: its box; its middle, from its open left end to the hinge at its right (the rows of teeth meet there). */
    static final int[] MOUTH = {213, 112, 76, 28};
    static final float[] MIDDLE_LEFT = {216, 124}, MIDDLE_RIGHT = {288, 133};

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(Path.of(args[0], "img", "$BS_BASIL_SOMETHING_GROW.png").toFile());
        BufferedImage grow = sheet.getSubimage(FRAME_X, FRAME_Y, 480, 224);
        BufferedImage out = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        eye(grow, out, EYES[0], 0, 0);
        eye(grow, out, EYES[1], 32, 0);
        for (int y = 0; y < FANG[3]; y++) {
            for (int x = 0; x < FANG[2]; x++) {
                if (lum(grow.getRGB(FANG[0] + x, FANG[1] + y)) > 150) {
                    out.setRGB(65 + x, 1 + y, y == 0 ? ROOT : WHITE);
                }
            }
        }
        teeth(grow, out);
        ImageIO.write(out, "png", new File(OUT));
        System.out.println("wrote " + OUT);
        for (int y = 0; y < out.getHeight(); y++) {
            for (int x = 0; x < out.getWidth(); x++) {
                if (out.getRGB(x, y) == RIM) {
                    out.setRGB(x, y, RIM_BLACK);
                }
            }
        }
        ImageIO.write(out, "png", new File(OUT_BLACK));
        System.out.println("wrote " + OUT_BLACK);

    }

    static int lum(int argb) {
        return (argb >>> 24) < 128 ? 0 : (((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255)) / 3;
    }

    /** The mouth's middle at that x of the frame. */
    static float middle(float x) {
        float t = (x - MIDDLE_LEFT[0]) / (MIDDLE_RIGHT[0] - MIDDLE_LEFT[0]);
        return MIDDLE_LEFT[1] + (MIDDLE_RIGHT[1] - MIDDLE_LEFT[1]) * Math.max(0, Math.min(1, t));
    }

    /**
     * Its teeth: each light piece of the mouth's box, the upper jaw's (above the mouth's middle) at (0,32), the lower's
     * at (0,64), each where the drawing has it (x as drawn; y from the box's top); the row of a tooth nearest its jaw
     * a shade darker (its root).
     */
    static void teeth(BufferedImage grow, BufferedImage out) {
        int w = MOUTH[2], h = MOUTH[3];
        boolean[][] light = new boolean[h][w], seen = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                light[y][x] = lum(grow.getRGB(MOUTH[0] + x, MOUTH[1] + y)) > 150;
            }
        }
        List<String> upper = new ArrayList<>(), lower = new ArrayList<>();
        for (int y0 = 0; y0 < h; y0++) {
            for (int x0 = 0; x0 < w; x0++) {
                if (!light[y0][x0] || seen[y0][x0]) {
                    continue;
                }
                List<int[]> piece = new ArrayList<>();
                List<int[]> queue = new ArrayList<>(List.of(new int[]{x0, y0}));
                seen[y0][x0] = true;
                while (!queue.isEmpty()) {
                    int[] p = queue.remove(queue.size() - 1);
                    piece.add(p);
                    for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                        int x = p[0] + d[0], y = p[1] + d[1];
                        if (x >= 0 && y >= 0 && x < w && y < h && light[y][x] && !seen[y][x]) {
                            seen[y][x] = true;
                            queue.add(new int[]{x, y});
                        }
                    }
                }
                if (piece.size() < 3) {
                    continue;
                }
                int minX = w, minY = h, maxX = 0, maxY = 0;
                double midX = 0, midY = 0;
                for (int[] p : piece) {
                    minX = Math.min(minX, p[0]);
                    maxX = Math.max(maxX, p[0]);
                    minY = Math.min(minY, p[1]);
                    maxY = Math.max(maxY, p[1]);
                    midX += p[0];
                    midY += p[1];
                }
                midX /= piece.size();
                midY /= piece.size();
                boolean up = MOUTH[1] + midY < middle((float) (MOUTH[0] + midX));
                int v = up ? 32 : 64;
                for (int[] p : piece) {
                    boolean root = up ? p[1] == minY : p[1] == maxY;
                    out.setRGB(p[0], v + p[1] - (up ? 0 : 12), root ? ROOT : WHITE);
                }
                (up ? upper : lower).add((MOUTH[0] + minX) + ".." + (MOUTH[0] + maxX) + " x " + (MOUTH[1] + minY) + ".." + (MOUTH[1] + maxY));
            }
        }
        System.out.println("upper teeth (" + upper.size() + "): " + upper);
        System.out.println("lower teeth (" + lower.size() + "): " + lower);
    }

    /** That eye with its pupil (the black within its outline: its convex hull) and a rim of black, 2 round. */
    static void eye(BufferedImage grow, BufferedImage out, int[] e, int u, int v) {
        int w = e[2], h = e[3];
        List<int[]> white = new ArrayList<>();
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (lum(grow.getRGB(e[0] + x, e[1] + y)) > 150) {
                    white.add(new int[]{x, y});
                }
            }
        }
        List<int[]> hull = hull(white);
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                in[y][x] = lum(grow.getRGB(e[0] + x, e[1] + y)) > 150 || inside(hull, x, y);
                if (in[y][x]) {
                    out.setRGB(u + 2 + x, v + 2 + y, lum(grow.getRGB(e[0] + x, e[1] + y)) > 150 ? WHITE : PUPIL);
                }
            }
        }
        for (int y = -2; y < h + 2; y++) {
            for (int x = -2; x < w + 2; x++) {
                if (out.getRGB(u + 2 + x, v + 2 + y) >>> 24 != 0) {
                    continue;
                }
                near:
                for (int dy = -2; dy <= 2; dy++) {
                    for (int dx = -2; dx <= 2; dx++) {
                        int a = x + dx, b = y + dy;
                        if (Math.abs(dx) + Math.abs(dy) <= 2 && a >= 0 && b >= 0 && a < w && b < h && in[b][a]) {
                            out.setRGB(u + 2 + x, v + 2 + y, RIM);
                            break near;
                        }
                    }
                }
            }
        }
    }

    /** The convex hull of those points (its corners in order). */
    static List<int[]> hull(List<int[]> points) {
        var sorted = new ArrayList<>(points);
        sorted.sort((a, b) -> a[0] != b[0] ? a[0] - b[0] : a[1] - b[1]);
        List<int[]> hull = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = hull.size();
            for (int[] p : pass == 0 ? sorted : sorted.reversed()) {
                while (hull.size() - start >= 2 && cross(hull.get(hull.size() - 2), hull.get(hull.size() - 1), p) <= 0) {
                    hull.remove(hull.size() - 1);
                }
                hull.add(p);
            }
            hull.remove(hull.size() - 1);
        }
        return hull;
    }

    static long cross(int[] o, int[] a, int[] b) {
        return (long) (a[0] - o[0]) * (b[1] - o[1]) - (long) (a[1] - o[1]) * (b[0] - o[0]);
    }

    static boolean inside(List<int[]> hull, int x, int y) {
        int sign = 0;
        for (int i = 0; i < hull.size(); i++) {
            long c = cross(hull.get(i), hull.get((i + 1) % hull.size()), new int[]{x, y});
            if (c != 0) {
                if (sign != 0 && Long.signum(c) != sign) {
                    return false;
                }
                sign = Long.signum(c);
            }
        }
        return true;
    }
}
