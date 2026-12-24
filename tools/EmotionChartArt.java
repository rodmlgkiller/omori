import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import javax.imageio.ImageIO;

/**
 * The EMOTION CHART's pictures out of OMORI's own: java tools/EmotionChartArt.java <itemImportant.png>
 * <emotions_guide.png> <out folder>.
 * item.png (32 x 32): its drawing in the menus (cell 115: squared paper, three arrows), the black off it and its real
 * colours on: the paper and its squares, each arrow the colour of the emotion that is strong there, as on the chart
 * (from the top, HAPPY's; from there on, ANGRY's; back up, SAD's).
 * lying.png: the chart itself without what is round its paper, smaller: it lying on the ground.
 */
public class EmotionChartArt {

    private static final int CELL = 108, ACROSS = 8, INDEX = 115, SIZE = 32;
    private static final int PAPER = 0xF4FBFF, SQUARES = 0xB4DDEE, RIM = 0x4C5A66, HAPPY = 0xF0A020, ANGRY = 0xE8484A, SAD = 0x4169D8;

    public static void main(String[] a) throws Exception {
        BufferedImage cell = ImageIO.read(new File(a[0])).getSubimage(INDEX % ACROSS * CELL, INDEX / ACROSS * CELL, CELL, CELL);
        int[][] v = new int[CELL][CELL];
        for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) v[y][x] = cell.getRGB(x, y) & 255;
        // What its rim goes round, and the arrows (solid white: 3 x 3 all of it), each by where it is.
        boolean[][] outside = new boolean[CELL][CELL];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[]{0, 0});
        outside[0][0] = true;
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = p[0] + d[0], y = p[1] + d[1];
                if (x < 0 || y < 0 || x >= CELL || y >= CELL || outside[y][x] || v[y][x] > 90) continue;
                outside[y][x] = true;
                queue.add(new int[]{x, y});
            }
        }
        int x0 = CELL, x1 = 0, y0 = CELL, y1 = 0;
        for (int y = 0; y < CELL; y++) for (int x = 0; x < CELL; x++) if (!outside[y][x]) {
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            y0 = Math.min(y0, y);
            y1 = Math.max(y1, y);
        }
        BufferedImage item = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        double scale = (x1 - x0 + 1) / (double) SIZE, top = (y0 + y1 + 1) / 2.0 - SIZE / 2.0 * scale;
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int in = 0, near = 0, all = 0, white = 0, lines = 0, sx = 0, sy = 0;
            for (double fy = 0.1; fy < 1; fy += 0.2) for (double fx = 0.1; fx < 1; fx += 0.2) {
                int px = (int) (x0 + (x + fx) * scale), py = (int) Math.floor(top + (y + fy) * scale);
                all++;
                if (px < 0 || py < 0 || px >= CELL || py >= CELL || outside[py][px]) continue;
                in++;
                sx = px;
                sy = py;
                if (arrow(v, px, py)) white++;
                if (v[py][px] > 70) lines++;
            }
            if (in * 2 < all) continue;
            boolean rim = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int px = (int) (x0 + (x + 0.5 + d[0] * 0.9) * scale), py = (int) Math.floor(top + (y + 0.5 + d[1] * 0.9) * scale);
                rim |= px < 0 || py < 0 || px >= CELL || py >= CELL || outside[py][px];
            }
            int c = rim ? RIM : white * 2 >= all && sx > x0 + 12 && sx < x1 - 12 ? sx > 59 && sy < 61 && sx + sy > 104 ? SAD : sy > 55 ? ANGRY : HAPPY
                    : lines * 5 > all * 3 ? SQUARES : PAPER;
            item.setRGB(x, y, 0xFF000000 | c);
        }
        ImageIO.write(item, "png", new File(a[2], "item.png"));

        BufferedImage chart = ImageIO.read(new File(a[1]));
        int cx0 = chart.getWidth(), cx1 = 0, cy0 = chart.getHeight(), cy1 = 0;
        for (int y = 0; y < chart.getHeight(); y++) for (int x = 0; x < chart.getWidth(); x++) if (chart.getRGB(x, y) >>> 24 > 200) {
            cx0 = Math.min(cx0, x);
            cx1 = Math.max(cx1, x);
            cy0 = Math.min(cy0, y);
            cy1 = Math.max(cy1, y);
        }
        int w = 128, h = Math.round(128F * (cy1 - cy0 + 1) / (cx1 - cx0 + 1));
        BufferedImage lying = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = lying.createGraphics();
        g.drawImage(chart.getSubimage(cx0, cy0, cx1 - cx0 + 1, cy1 - cy0 + 1).getScaledInstance(w, h, Image.SCALE_AREA_AVERAGING), 0, 0, null);
        ImageIO.write(lying, "png", new File(a[2], "lying.png"));
        System.out.println("the chart's paper " + cx0 + ", " + cy0 + " to " + cx1 + ", " + cy1 + "; lying " + w + " x " + h);
    }

    /** On an arrow: solid white, or next to it. */
    private static boolean arrow(int[][] v, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) if (solid(v, x + dx, y + dy)) return true;
        return false;
    }

    private static boolean solid(int[][] v, int x, int y) {
        for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            if (x + dx < 0 || y + dy < 0 || x + dx >= CELL || y + dy >= CELL || v[y + dy][x + dx] < 200) return false;
        }
        return true;
    }
}
