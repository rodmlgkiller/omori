import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * The chase's broken wood, from OMORI's own drawings of SWEETHEART's stage broken through (img/characters/[SF]SW_Hole.png:
 * the splintered hole; [SF]SW_Hole_2.png: its boards), in black and white as the corridor is.
 *
 * <pre>java WoodBreak.java SW_Hole.png SW_Hole_2.png &lt;textures/chase&gt;</pre>
 *
 * wood_hole.png: the hole, its wood's side (dark purple in OMORI) light and widened outward (it is drawn here at a third of
 * OMORI's size, on black), a grey line round it.
 * wood_planks.png: one of its boards whole, then its two pieces, snapped across (three rows).
 */
public class WoodBreak {

    private static final int SIDE = 0xFFC4C4C4, LINE = 0xFF747474, EDGE = 6;

    public static void main(String[] args) throws Exception {
        hole(ImageIO.read(new File(args[0])), new File(args[2], "wood_hole.png"));
        planks(ImageIO.read(new File(args[1])), new File(args[2], "wood_planks.png"));
    }

    private static boolean there(BufferedImage i, int x, int y) {
        return x >= 0 && y >= 0 && x < i.getWidth() && y < i.getHeight() && (i.getRGB(x, y) >>> 24) > 127;
    }

    private static void hole(BufferedImage from, File to) throws Exception {
        int x0 = from.getWidth(), y0 = from.getHeight(), x1 = 0, y1 = 0;
        for (int y = 0; y < from.getHeight(); y++) {
            for (int x = 0; x < from.getWidth(); x++) {
                if (there(from, x, y)) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        int w = x1 - x0 + 2 * EDGE + 1, h = y1 - y0 + 2 * EDGE + 1;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int fx = x0 + x - EDGE, fy = y0 + y - EDGE;
                if (there(from, fx, fy)) {
                    out.setRGB(x, y, (from.getRGB(fx, fy) & 0xFFFFFF) == 0 ? 0xFF000000 : SIDE);
                    continue;
                }
                int near = EDGE + 1;
                for (int dy = -EDGE; dy <= EDGE; dy++) {
                    for (int dx = -EDGE; dx <= EDGE; dx++) {
                        if (there(from, fx + dx, fy + dy)) {
                            near = Math.min(near, Math.abs(dx) + Math.abs(dy));
                        }
                    }
                }
                if (near <= EDGE) {
                    out.setRGB(x, y, near <= EDGE - 2 ? SIDE : LINE);
                }
            }
        }
        ImageIO.write(out, "png", to);
        System.out.println("hole " + w + "x" + h);
    }

    /** A board's pixel: there, and not the hole's black under the boards. */
    private static boolean board(BufferedImage i, int x, int y) {
        return there(i, x, y) && ((i.getRGB(x, y) >> 16) & 255) > 0x30;
    }

    private static void planks(BufferedImage from, File to) throws Exception {
        // (The boards lie over each other; one, up at the right, lies alone: the smallest of the drawing's pieces.)
        boolean[][] seen = new boolean[from.getWidth()][from.getHeight()];
        int[] best = null;
        for (int y = 0; y < from.getHeight(); y++) {
            for (int x = 0; x < from.getWidth(); x++) {
                if (seen[x][y] || !board(from, x, y)) {
                    continue;
                }
                int[] box = {x, y, x, y, 0};
                ArrayDeque<int[]> next = new ArrayDeque<>(List.of(new int[]{x, y}));
                seen[x][y] = true;
                List<int[]> all = new ArrayList<>();
                while (!next.isEmpty()) {
                    int[] p = next.poll();
                    all.add(p);
                    box = new int[]{Math.min(box[0], p[0]), Math.min(box[1], p[1]), Math.max(box[2], p[0]), Math.max(box[3], p[1]), box[4] + 1};
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        int nx = p[0] + d[0], ny = p[1] + d[1];
                        if (board(from, nx, ny) && !seen[nx][ny]) {
                            seen[nx][ny] = true;
                            next.add(new int[]{nx, ny});
                        }
                    }
                }
                if (box[4] > 200 && (best == null || box[4] < best[4])) {
                    best = box;
                }
            }
        }
        // (A speck of the hole's edge comes with it at its left: a board's end is straight.)
        best[0]++;
        int w = best[2] - best[0] + 1, h = best[3] - best[1] + 1;
        BufferedImage out = new BufferedImage(w, h * 3, BufferedImage.TYPE_INT_ARGB);
        // (Where it snaps: toothed, as the hole's edge is.)
        int[] teeth = {0, 3, 6, 2, -2, 4, 8, 5, 1, -3, -1, 2};
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = from.getRGB(best[0] + x, best[1] + y);
                if (!board(from, best[0] + x, best[1] + y)) {
                    continue;
                }
                int grey = (((p >> 16) & 255) * 299 + ((p >> 8) & 255) * 587 + (p & 255) * 114) / 1000;
                int argb = 0xFF000000 | grey << 16 | grey << 8 | grey;
                out.setRGB(x, y, argb);
                int cut = w / 2 + teeth[y % teeth.length];
                out.setRGB(x, y + (x < cut ? h : h * 2), argb);
            }
        }
        ImageIO.write(out, "png", to);
        System.out.println("board " + w + "x" + h + " at " + best[0] + "," + best[1]);
    }
}
