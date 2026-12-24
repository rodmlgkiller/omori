import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import javax.imageio.ImageIO;

/**
 * RED SPACE's arms cut out of OMORI's own picture of them (the user, 2026-12-24: "que las manos rojas esten bien
 * recortadas"): java Arms.java <!red_space.png> <out folder>.
 * Each arm: what is lit red inside a rough outline round it, its holes filled (its shaded side is nearly black: it is
 * the arm's all the same), its edge smoothed, and where it is cut (its shoulder) fading out. Prints where in the picture
 * each one is (client/RedSpaceClient.ROUND puts them back there, round OMORI).
 */
public class Arms {

    /** A piece: its name, where it is lit inside (seed), rough outlines, fades (from x, y, to x, y: gone to whole). */
    record Piece(String name, int[] seed, int[][] outlines, int[][] fades) {
    }

    // (Coordinates in the picture's pixels, times two, from its row 470: as they were read off it enlarged.)
    private static final int ROW = 470;
    private static final Piece[] PIECES = {
            new Piece("arm_reach", new int[]{300, 640}, new int[][]{{0, 430, 250, 240, 330, 240, 450, 380, 445, 440, 236, 524, 300, 616, 420, 744, 515, 800,
                    620, 760, 660, 720, 700, 683, 790, 668, 850, 683, 850, 742, 730, 748, 706, 830, 775, 846, 775, 905, 660, 902, 530, 925, 400, 874, 230, 768, 60, 596, 0, 580}},
                    new int[][]{{425, 440, 330, 385}}),
            new Piece("arm_palm", new int[]{1300, 420}, new int[][]{{1205, 100, 1406, 100, 1416, 180, 1436, 280, 1446, 420, 1400, 480, 1200, 610, 1000, 725, 950, 740,
                    846, 716, 800, 690, 760, 674, 694, 680, 650, 676, 600, 580, 604, 550, 640, 490, 700, 455, 745, 455, 790, 560, 806, 560, 816, 455, 866, 450, 866, 590,
                    950, 628, 1040, 566, 1220, 390, 1268, 330, 1205, 150}},
                    new int[][]{{1310, 116, 1310, 230}}),
            new Piece("arm_low", new int[]{1440, 560}, new int[][]{{1444, 436, 1490, 436, 1544, 520, 1532, 564, 1470, 640, 1380, 716, 1290, 796, 1250, 870, 1120, 884, 1090, 916, 1000, 968, 900, 1012, 840, 1008, 768, 964, 752, 924, 752, 896, 784, 888, 788, 864, 832, 860, 836, 836, 880, 832, 912, 856, 1000, 844, 1060, 796, 1120, 772, 1180, 756, 1196, 728, 1280, 636, 1330, 564, 1380, 484, 1410, 432}},
                    new int[][]{{1450, 420, 1440, 480}}),
            new Piece("arm_reach_right", new int[]{1400, 840}, new int[][]{{1448, 260, 1560, 260, 1670, 360, 1736, 480, 1700, 610, 1580, 770, 1400, 908, 1350, 928, 1280, 916, 1200, 888, 1090, 894, 1076, 860, 1120, 842, 1204, 844, 1212, 820, 1192, 792, 1148, 764, 1144, 750, 1050, 758, 1008, 724, 1032, 696, 1150, 702, 1176, 722, 1200, 742, 1250, 768, 1300, 794, 1360, 812, 1396, 796, 1496, 686, 1566, 616, 1596, 546, 1664, 484, 1590, 536, 1530, 508, 1448, 424}},
                    new int[][]{{1450, 380, 1530, 380}}),
            // (The nearer of the two that go together, alone: two so close belong only round OMORI, not in the sky; the user.)
            new Piece("arm_over", new int[]{400, 180}, new int[][]{{20, 10, 110, 10, 250, 60, 360, 92, 394, 108, 420, 114, 500, 118, 516, 124, 530, 138, 544, 148, 570, 156, 600, 158, 640, 164, 680, 174, 704, 182, 730, 182, 750, 174, 770, 158, 798, 140, 814, 138, 828, 142, 842, 138, 860, 140, 890, 150, 910, 162, 930, 170, 950, 182, 962, 194, 976, 216, 1000, 254, 980, 256, 960, 248, 926, 250, 900, 248, 880, 242, 864, 240, 840, 252, 800, 268, 770, 286, 750, 288, 706, 316, 708, 324, 740, 330, 772, 344, 802, 372, 806, 398, 780, 406, 750, 390, 690, 364, 620, 332, 586, 304, 546, 274, 512, 258, 498, 248, 420, 246, 20, 250}},
                    new int[][]{{60, 150, 190, 150}}),
            new Piece("arms_two", new int[]{400, 180}, new int[][]{{20, 10, 110, 10, 250, 60, 400, 96, 520, 100, 560, 94, 640, 92, 690, 76, 766, 74, 780, 50, 900, 60, 1040, 180,
                    1160, 180, 1240, 290, 1200, 350, 1160, 345, 1070, 280, 1010, 280, 1016, 390, 970, 385, 900, 260, 720, 320, 810, 370, 806, 410, 740, 400, 560, 290, 500, 250, 20, 250}},
                    new int[][]{{60, 150, 190, 150}}),
    };

    public static void main(String[] a) throws Exception {
        BufferedImage red = ImageIO.read(new File(a[0]));
        // (The post OMORI draws over the lowest hand: its red gone on across it.)
        for (int y = 944; y < 985; y++) for (int x = 426; x < 437; x++) red.setRGB(x, y, red.getRGB(x < 431 ? 424 : 439, y));
        // (Under row 950 that hand is all one red, as it goes into the dark there: its underside shaded, as the others'.)
        for (int y = 950; y < 985; y++) for (int x = 370; x < 520; x++) {
            int c = red.getRGB(x, y);
            float k = 1 - 0.7F * (y - 950) / 26F;
            red.setRGB(x, y, c & 0xFF000000 | Math.max(0, Math.round((c >> 16 & 255) * k)) << 16 | Math.max(0, Math.round((c >> 8 & 255) * k)) << 8 | Math.max(0, Math.round((c & 255) * k)));
        }
        for (Piece p : PIECES) {
            BufferedImage cut = cut(red, p);
            ImageIO.write(cut, "png", new File(a[1], p.name + ".png"));
            System.out.println(p.name + " " + cut.getWidth() + " x " + cut.getHeight());
        }
    }

    private static BufferedImage cut(BufferedImage from, Piece p) {
        int w = from.getWidth(), h = 520;
        boolean[] rough = new boolean[w * h];
        for (int[] o : p.outlines) {
            Polygon shape = new Polygon();
            for (int i = 0; i < o.length; i += 2) shape.addPoint(o[i], o[i + 1]);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) if (shape.contains(x * 2 + 1, y * 2 + 1)) rough[y * w + x] = true;
        }
        boolean[] lit = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = from.getRGB(x, y + ROW), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
                lit[y * w + x] = rough[y * w + x] && c >>> 24 > 128 && r > 9 && r > b * 1.6F && r > g * 1.15F;
            }
        }
        boolean[] mask = piece(lit, w, h, p.seed[1] / 2 * w + p.seed[0] / 2);
        mask = filled(mask, w, h);
        for (int k = 0; k < 3; k++) mask = smooth(mask, w, h);
        mask = piece(mask, w, h, p.seed[1] / 2 * w + p.seed[0] / 2);
        // A pixel in, so that no black of the background is left round it; then its edge softened.
        boolean[] in = new boolean[w * h];
        for (int y = 1; y < h - 1; y++) for (int x = 1; x < w - 1; x++) {
            int i = y * w + x;
            in[i] = mask[i] && mask[i - 1] && mask[i + 1] && mask[i - w] && mask[i + w];
        }
        int x0 = w, y0 = h, x1 = 0, y1 = 0;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 1; y < h - 1; y++) {
            for (int x = 1; x < w - 1; x++) {
                float sum = 0;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) if (in[(y + dy) * w + x + dx]) sum += (dx == 0 ? 2 : 1) * (dy == 0 ? 2 : 1);
                float alpha = sum / 16;
                for (int[] f : p.fades) {
                    float dx = f[2] - f[0], dy = f[3] - f[1];
                    float t = ((x * 2 - f[0]) * dx + (y * 2 - f[1]) * dy) / (dx * dx + dy * dy);
                    // (Only near where it is cut: past twice its length the picture is another part of the arm.)
                    if (t < 1 && near(x * 2, y * 2, f)) alpha *= smoothstep(t);
                }
                if (alpha <= 0.01F) continue;
                int c = from.getRGB(x, y + ROW);
                if (c >>> 24 < 128) c = nearest(from, x, y + ROW);
                out.setRGB(x, y, Math.round(alpha * 255) << 24 | c & 0xFFFFFF);
                x0 = Math.min(x0, x);
                x1 = Math.max(x1, x);
                y0 = Math.min(y0, y);
                y1 = Math.max(y1, y);
            }
        }
        BufferedImage cut = new BufferedImage(x1 - x0 + 3, y1 - y0 + 3, BufferedImage.TYPE_INT_ARGB);
        cut.getGraphics().drawImage(out, 1 - x0, 1 - y0, null);
        System.out.print("at " + (x0 - 1) + ", " + (y0 - 1 + ROW) + ": ");
        return cut;
    }

    private static boolean near(int x, int y, int[] f) {
        return Math.hypot(x - f[0], y - f[1]) < 2.2 * Math.hypot(f[2] - f[0], f[3] - f[1]);
    }

    private static float smoothstep(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    private static int nearest(BufferedImage from, int x, int y) {
        for (int r = 1; r < 8; r++) for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
            int nx = x + dx, ny = y + dy;
            if (nx >= 0 && ny >= 0 && nx < from.getWidth() && ny < from.getHeight() && from.getRGB(nx, ny) >>> 24 > 128) return from.getRGB(nx, ny);
        }
        return 0xFF000000;
    }

    /** The piece of a mask a pixel is in. */
    private static boolean[] piece(boolean[] m, int w, int h, int seed) {
        boolean[] out = new boolean[m.length];
        if (!m[seed]) throw new IllegalStateException("the seed isn't on it");
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        queue.add(seed);
        out[seed] = true;
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % w;
            for (int j : new int[]{x > 0 ? i - 1 : -1, x < w - 1 ? i + 1 : -1, i - w, i + w}) {
                if (j >= 0 && j < m.length && m[j] && !out[j]) {
                    out[j] = true;
                    queue.add(j);
                }
            }
        }
        return out;
    }

    /** A mask with what it goes all round filled. */
    private static boolean[] filled(boolean[] m, int w, int h) {
        boolean[] not = new boolean[m.length];
        for (int i = 0; i < m.length; i++) not[i] = !m[i];
        boolean[] outside = piece(not, w, h, w * h - 1), out = new boolean[m.length];
        for (int i = 0; i < m.length; i++) out[i] = !outside[i];
        return out;
    }

    /** Each pixel as most of the 5 x 5 round it. */
    private static boolean[] smooth(boolean[] m, int w, int h) {
        boolean[] out = new boolean[m.length];
        for (int y = 2; y < h - 2; y++) for (int x = 2; x < w - 2; x++) {
            int n = 0;
            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) if (m[(y + dy) * w + x + dx]) n++;
            out[y * w + x] = n >= 13;
        }
        return out;
    }
}
