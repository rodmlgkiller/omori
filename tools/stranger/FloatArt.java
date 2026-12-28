import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * BASIL's SOMETHING round STRANGER's waist as an extruded sprite (the user, 2026-12-28: "el something de basil hazlo
 * sprite extruido usando de base puedes usar el something de la church y ponerle la cara y los dientes de los sprites
 * del juego"): its atlas, made of OMORI's own drawings. Run at the repo's root:
 * {@code java tools/stranger/FloatArt.java <dir with img/$BS_BASIL_SOMETHING_GROW.png (OmoriSource's img/characters)>}.
 * <ul>
 * <li>(0,0) and (80,0), 80x100: the church's SOMETHING at half its size (the mod's bs_basil_something, BASIL sunk in it out of sight),
 * its two poses, its black a dark blue (seen on the stage's black, as in the user's picture of it).</li>
 * <li>(0,200) 60x4: its mouth's long row of jagged teeth, roots at the top, and the same turned round beside it.</li>
 * <li>(64,200) 6x6: its big fang.</li>
 * <li>(0,212) 25x11 and (32,212) 16x26: its two eyes, their pupils kept, a black rim round each.</li>
 * <li>(64,212) 96x8: a band of its stippled black for the gums, ragged along its top.</li>
 * </ul>
 */
public class FloatArt {

    static final String CHURCH = "src/main/resources/assets/omori/textures/blackspace/characters/bs_basil_something.png";
    static final String OUT = "src/main/resources/assets/omori/textures/blackspace/characters/bs_stranger_float.png";
    static final int NAVY = 0xFF262660, ROOT = 0xFFC9C5DE, WHITE = 0xFFF6F4FC, PUPIL = 0xFF000000, RIM = 0xFF0A0A18;
    /** Its mouth's long row of jagged teeth in the game's frame (roots up) and its big fang: left, top, width, height. */
    static final int[] ROW = {1205, 132, 30, 4}, FANG = {1167, 111, 6, 6};
    /** Its eyes there: over the mouth, and past the mouth's corner (slanted). */
    static final int[][] EYES = {{1173, 102, 21, 7}, {1151, 117, 12, 22}};

    public static void main(String[] args) throws Exception {
        BufferedImage grow = ImageIO.read(Path.of(args[0], "img", "$BS_BASIL_SOMETHING_GROW.png").toFile());
        BufferedImage church = ImageIO.read(new File(CHURCH));
        BufferedImage out = new BufferedImage(320, 240, BufferedImage.TYPE_INT_ARGB);
        for (int pose = 0; pose < 2; pose++) {
            for (int y = 0; y < 100; y++) {
                for (int x = 0; x < 80; x++) {
                    // (At half its size: a pixel of it where half or more of its four are.)
                    int there = 0;
                    for (int i = 0; i < 4; i++) {
                        there += (church.getRGB(2 * x + i % 2, pose * 200 + 2 * y + i / 2) >>> 24) >= 128 ? 1 : 0;
                    }
                    if (there >= 2) {
                        out.setRGB(pose * 80 + x, y, NAVY);
                    }
                }
            }
        }

        for (int y = 0; y < ROW[3]; y++) {
            for (int x = 0; x < ROW[2]; x++) {
                if (lum(grow.getRGB(ROW[0] + x, ROW[1] + y)) > 150) {
                    out.setRGB(x, 200 + y, y == 0 ? ROOT : WHITE);
                    out.setRGB(2 * ROW[2] - 1 - x, 200 + y, y == 0 ? ROOT : WHITE);
                }
            }
        }
        for (int y = 0; y < FANG[3]; y++) {
            for (int x = 0; x < FANG[2]; x++) {
                if (lum(grow.getRGB(FANG[0] + x, FANG[1] + y)) > 150) {
                    out.setRGB(64 + x, 200 + y, y == 0 ? ROOT : WHITE);
                }
            }
        }
        eye(grow, out, EYES[0], 0, 212);
        eye(grow, out, EYES[1], 32, 212);
        gums(grow, out, 64, 212);
        ImageIO.write(out, "png", new File(OUT));
        System.out.println("wrote " + OUT);
    }

    static int lum(int argb) {
        return (argb >>> 24) < 128 ? 0 : (((argb >> 16) & 255) + ((argb >> 8) & 255) + (argb & 255)) / 3;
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

    /** 96x8 of the game's stippled black: the window of its first frame whose top fades from sparse to whole. */
    static void gums(BufferedImage grow, BufferedImage out, int u, int v) {
        double[] want = {0.3, 0.55, 0.8, 1, 1, 1, 1, 1};
        int bestX = 0, bestY = 0;
        double best = 1e9;
        for (int y = 0; y + 8 <= 224; y++) {
            for (int x = 0; x + 96 <= 480; x += 2) {
                double off = 0;
                // (Each sixth of it ragged, not only the whole on average.)
                for (int block = 0; block < 96 && off < best; block += 16) {
                    for (int r = 0; r < 8; r++) {
                        int n = 0;
                        for (int c = block; c < block + 16; c++) {
                            int p = grow.getRGB(x + c, y + r);
                            n += (p >>> 24) >= 128 && lum(p) < 80 ? 1 : 0;
                        }
                        off += (n / 16.0 - want[r]) * (n / 16.0 - want[r]);
                    }
                }
                if (off < best) {
                    best = off;
                    bestX = x;
                    bestY = y;
                }
            }
        }
        System.out.println("gums: the game's frame at " + bestX + "," + bestY + " (off " + best + ")");
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 96; c++) {
                int p = grow.getRGB(bestX + c, bestY + r);
                if ((p >>> 24) >= 128 && lum(p) < 80) {
                    out.setRGB(u + c, v + r, NAVY);
                }
            }
        }
    }
}
