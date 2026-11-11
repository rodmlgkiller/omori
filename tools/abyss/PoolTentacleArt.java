import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The TENTACLE of ABBI's pools (NEIGHBOR'S ROOM's and the Vast Forest's: abyss/AbbiPools) as the faces of a thing of
 * blocks (textures/entity/abyss/pool_tentacle.png; client/PoolTentacle builds it: a slab a line of OMORI's drawing, as
 * wide as that line, less deep towards its tip).
 * <p>
 * From OMORI's own drawing of it standing in its puddle (DW_NEIGHBOURSROOM character 6 facing down, as kept in
 * textures/neighbors/objects.png, its sixth row; its first frame: the second is the same one pixel lower, the third the
 * first again): the TENTACLE's own lines, 5 to 25 of the frame (SPAN: where it is in each; its last two lines are in the
 * puddle, where one pixel of its red edge is the puddle's instead: made red again).
 * <ul>
 * <li>FRONT (at 0, 0; 16 x 21): the drawing as it is (its suckers);</li>
 * <li>BACK (at 16, 0): the same outline, white, its edge red (no suckers behind);</li>
 * <li>SIDE (at 32, 0): each line as deep as the slab is (DEPTH: about six tenths of its width, even, never less than
 * the line over it), white, its edge red;</li>
 * <li>EDGE (at 48, 0; 2 x 2): the red of its edge, for what shows of a slab's top and bottom.</li>
 * </ul>
 * It checks the drawing against SPAN and prints each line's span and depth as client/PoolTentacle has them.
 * java PoolTentacleArt.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class PoolTentacleArt {

    static final int FRAME = 32, ROW = 5, TOP = 5, LINES = 21, LEFT = 9;
    /** Where the TENTACLE is in each of its lines (the frame's columns, first to last). */
    static final int[][] SPAN = {{21, 22}, {20, 23}, {18, 23}, {17, 23}, {15, 23}, {14, 23}, {13, 23}, {13, 22}, {12, 23}, {11, 23}, {11, 23},
            {11, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}, {10, 21}};
    static final int RED = 0xFFFF5E55, WHITE = 0xFFFFFFFF, PUDDLE = 0xFF6C0EFF;

    public static void main(String[] a) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(a[0], "textures/neighbors/objects.png"));
        BufferedImage out = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        int[] depth = new int[LINES];
        int mended = 0;
        for (int line = 0; line < LINES; line++) {
            int from = SPAN[line][0], to = SPAN[line][1], y = ROW * FRAME + TOP + line;
            for (int x = from; x <= to; x++) {
                int colour = sheet.getRGB(x, y);
                if (colour == PUDDLE) {
                    // (In the puddle: its edge is the puddle's there. Only at an end of a line.)
                    if (x != from && x != to) {
                        throw new IllegalStateException("the puddle inside the TENTACLE at " + x + ", " + (TOP + line));
                    }
                    colour = RED;
                    mended++;
                } else if (colour != RED && colour != WHITE) {
                    throw new IllegalStateException("not the TENTACLE's at " + x + ", " + (TOP + line) + ": " + Integer.toHexString(colour));
                }
                out.setRGB(x - LEFT, line, colour);
            }
            // (What is next to it in the drawing is not its red edge going on.)
            for (int x : new int[]{from - 1, to + 1}) {
                int beside = sheet.getRGB(x, y);
                if (beside == RED) {
                    throw new IllegalStateException("the TENTACLE goes on at " + x + ", " + (TOP + line));
                }
            }
            int wide = to - from + 1;
            depth[line] = Math.max(line == 0 ? 2 : depth[line - 1], Math.min(8, 2 * Math.max(1, Math.round(0.31F * wide))));
        }
        // BACK: its outline, white inside, red at its edge (under its last line it goes on into the puddle: no edge there).
        boolean[][] back = new boolean[LINES][16], side = new boolean[LINES][16];
        for (int line = 0; line < LINES; line++) {
            for (int x = SPAN[line][0]; x <= SPAN[line][1]; x++) {
                back[line][x - LEFT] = true;
            }
            for (int z = 8 - depth[line] / 2; z < 8 + depth[line] / 2; z++) {
                side[line][z] = true;
            }
        }
        outline(out, back, 16);
        outline(out, side, 32);
        for (int y = 0; y < 2; y++) {
            for (int x = 48; x < 50; x++) {
                out.setRGB(x, y, RED);
            }
        }
        ImageIO.write(out, "png", new File(a[0], "textures/entity/abyss/pool_tentacle.png"));
        StringBuilder x0 = new StringBuilder(), x1 = new StringBuilder(), deep = new StringBuilder();
        for (int line = 0; line < LINES; line++) {
            // (As PoolTentacle has them: from the frame's middle, column 16.)
            x0.append(line == 0 ? "" : ", ").append(SPAN[line][0] - 16);
            x1.append(line == 0 ? "" : ", ").append(SPAN[line][1] + 1 - 16);
            deep.append(line == 0 ? "" : ", ").append(depth[line]);
        }
        System.out.println(LINES + " lines, " + mended + " pixels of its edge made red again (2 expected)");
        System.out.println("FROM  = {" + x0 + "}");
        System.out.println("TO    = {" + x1 + "}");
        System.out.println("DEPTH = {" + deep + "}");
    }

    /** A shape at {@code left} of the picture: red where it ends (to its sides, over it), white inside. */
    static void outline(BufferedImage out, boolean[][] shape, int left) {
        for (int line = 0; line < shape.length; line++) {
            for (int x = 0; x < shape[line].length; x++) {
                if (!shape[line][x]) {
                    continue;
                }
                boolean edge = x == 0 || !shape[line][x - 1] || x == shape[line].length - 1 || !shape[line][x + 1]
                        || line == 0 || !shape[line - 1][x];
                out.setRGB(left + x, line, edge ? RED : WHITE);
            }
        }
    }
}
