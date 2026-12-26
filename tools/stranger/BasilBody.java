import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;

/**
 * BASIL out of his SOMETHING on the CHURCH OF SOMETHING's far wall, as a figure of his own (client/BasilSomethingWall
 * extrudes it): OMORI's drawing of him in the frame where all of him shows (bs_basil_something's second column), cut from
 * the black round him: what differs from the frame with nothing in it, what that shuts in (his eyes), and OMORI's black
 * line a pixel wide round him. His two poses side by side.
 *
 * Run from the repo's root: java tools/stranger/BasilBody.java
 */
public class BasilBody {

    static final String SHEET = "src/main/resources/assets/omori/textures/blackspace/characters/bs_basil_something.png";
    static final String OUT = "src/main/resources/assets/omori/textures/blackspace/characters/bs_basil_body.png";
    static final int FRAME_W = 160, FRAME_H = 200;
    /** Where he lies in the frame, with some black round him. */
    static final int BX = 64, BY = 86, BW = 32, BH = 40;

    public static void main(String[] args) throws IOException {
        BufferedImage sheet = ImageIO.read(new File(SHEET));
        boolean[][][] he = new boolean[2][][];
        int x0 = BW, y0 = BH, x1 = -1, y1 = -1;
        for (int pose = 0; pose < 2; pose++) {
            he[pose] = silhouette(sheet, pose);
            for (int y = 0; y < BH; y++) {
                for (int x = 0; x < BW; x++) {
                    if (he[pose][y][x]) {
                        x0 = Math.min(x0, x);
                        y0 = Math.min(y0, y);
                        x1 = Math.max(x1, x);
                        y1 = Math.max(y1, y);
                    }
                }
            }
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        BufferedImage out = new BufferedImage(2 * w, h, BufferedImage.TYPE_INT_ARGB);
        for (int pose = 0; pose < 2; pose++) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (he[pose][y + y0][x + x0]) {
                        out.setRGB(pose * w + x, y, 0xFF000000 | sheet.getRGB(FRAME_W + BX + x + x0, pose * FRAME_H + BY + y + y0));
                    }
                }
            }
        }
        ImageIO.write(out, "png", new File(OUT));
        // (Where it goes in the frame: its left from the frame's middle, its foot up from the frame's foot.)
        System.out.println(OUT + " " + 2 * w + "x" + h + ": each " + w + " x " + h + ", left " + (BX + x0 - FRAME_W / 2) + ", foot "
                + (FRAME_H - (BY + y0 + h)));
    }

    /** What of the pose is BASIL: the pixels not the empty frame's, those they shut in, and a pixel round them all. */
    static boolean[][] silhouette(BufferedImage sheet, int pose) {
        boolean[][] differs = new boolean[BH][BW];
        for (int y = 0; y < BH; y++) {
            for (int x = 0; x < BW; x++) {
                differs[y][x] = sheet.getRGB(BX + x, pose * FRAME_H + BY + y) != sheet.getRGB(FRAME_W + BX + x, pose * FRAME_H + BY + y);
            }
        }
        // Out of him: all that is reached from the rectangle's edge without going through him.
        boolean[][] outside = new boolean[BH][BW];
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        for (int y = 0; y < BH; y++) {
            for (int x = 0; x < BW; x++) {
                if ((x == 0 || y == 0 || x == BW - 1 || y == BH - 1) && !differs[y][x]) {
                    outside[y][x] = true;
                    queue.add(new int[]{x, y});
                }
            }
        }
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] p = queue.poll();
            for (int[] d : ways) {
                int x = p[0] + d[0], y = p[1] + d[1];
                if (x >= 0 && y >= 0 && x < BW && y < BH && !outside[y][x] && !differs[y][x]) {
                    outside[y][x] = true;
                    queue.add(new int[]{x, y});
                }
            }
        }
        boolean[][] he = new boolean[BH][BW];
        for (int y = 0; y < BH; y++) {
            for (int x = 0; x < BW; x++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx >= 0 && ny >= 0 && nx < BW && ny < BH && !outside[ny][nx]) {
                            he[y][x] = true;
                        }
                    }
                }
            }
        }
        return largest(he);
    }

    /** Only his one piece (the other pose has stray dots over him). */
    static boolean[][] largest(boolean[][] in) {
        int[][] ways = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        boolean[][] seen = new boolean[BH][BW], best = new boolean[BH][BW];
        int most = 0;
        for (int sy = 0; sy < BH; sy++) {
            for (int sx = 0; sx < BW; sx++) {
                if (!in[sy][sx] || seen[sy][sx]) {
                    continue;
                }
                ArrayDeque<int[]> queue = new ArrayDeque<>();
                java.util.List<int[]> piece = new java.util.ArrayList<>();
                seen[sy][sx] = true;
                queue.add(new int[]{sx, sy});
                while (!queue.isEmpty()) {
                    int[] p = queue.poll();
                    piece.add(p);
                    for (int[] d : ways) {
                        int x = p[0] + d[0], y = p[1] + d[1];
                        if (x >= 0 && y >= 0 && x < BW && y < BH && in[y][x] && !seen[y][x]) {
                            seen[y][x] = true;
                            queue.add(new int[]{x, y});
                        }
                    }
                }
                if (piece.size() > most) {
                    most = piece.size();
                    best = new boolean[BH][BW];
                    for (int[] p : piece) {
                        best[p[1]][p[0]] = true;
                    }
                }
            }
        }
        return best;
    }
}
