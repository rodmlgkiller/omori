import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The TENTACLE of ABBI's pools (NEIGHBOR'S ROOM's and the Vast Forest's: abyss/AbbiPools), alone, without its puddle
 * (textures/entity/abyss/pool_tentacle.png; client/PoolTentacle stands it in the puddle, turned to the camera, a
 * cut-out with some depth).
 * <p>
 * From OMORI's own sheet of it (img/characters/DW_NEIGHBOURSROOM.png, 32 px a drawing), six drawings in a row:
 * <ul>
 * <li>0..2, standing: its three drawings as it steps (character 6 facing down: 6,4 7,4 8,4; the middle one a pixel
 * lower);</li>
 * <li>3..5, going under: the three the event shows as it sinks (setCustomFrameXY 3,5 then 4,5 then 5,5; after them the
 * empty puddle).</li>
 * </ul>
 * The TENTACLE is red and white, its puddle purple and white: in each line it is what lies from its first red pixel to
 * its last. At its waterline the puddle covers its edges: its left one only goes out as it goes down, so the line over
 * it holds; to the right its white is followed as far as the line over it went. A pixel of its edge that is the puddle's
 * there is made red again, one inside it (at the waterline) as the line over it has it. Prints each drawing's lines and
 * the mended.
 * <p>
 * java PoolTentacleArt.java DW_NEIGHBOURSROOM.png ASSETS_DIR(src/main/resources/assets/omori)
 */
public class PoolTentacleArt {

    static final int FRAME = 32;
    /** The drawings, as columns and rows of the sheet. */
    static final int[][] FRAMES = {{6, 4}, {7, 4}, {8, 4}, {3, 5}, {4, 5}, {5, 5}};
    static final int RED = 0xFFFF5E55, WHITE = 0xFFFFFFFF;

    public static void main(String[] a) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(a[0]));
        BufferedImage out = new BufferedImage(FRAME * FRAMES.length, FRAME, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < FRAMES.length; f++) {
            int fx = FRAMES[f][0] * FRAME, fy = FRAMES[f][1] * FRAME, left = FRAME, right = -1, mended = 0, top = -1, bottom = -1;
            for (int y = 0; y < FRAME; y++) {
                int first = -1, last = -1;
                for (int x = 0; x < FRAME; x++) {
                    if (sheet.getRGB(fx + x, fy + y) == RED) {
                        first = first < 0 ? x : first;
                        last = x;
                    }
                }
                if (first < 0) {
                    continue;
                }
                top = top < 0 ? y : top;
                bottom = y;
                left = Math.min(left, first);
                int end = last;
                while (end < right && sheet.getRGB(fx + end + 1, fy + y) == WHITE) {
                    end++;
                }
                if (end > last && end == right - 1) {
                    end = right;
                }
                right = end;
                for (int x = left; x <= end; x++) {
                    int colour = sheet.getRGB(fx + x, fy + y);
                    if (colour != RED && colour != WHITE) {
                        int over = y > 0 ? out.getRGB(f * FRAME + x, y - 1) : 0;
                        if (x == left || x == end) {
                            colour = RED;
                        } else if (y >= 24 && (over == RED || over == WHITE)) {
                            colour = over;
                        } else {
                            throw new IllegalStateException("the puddle inside the TENTACLE at " + x + ", " + y + " of drawing " + f);
                        }
                        mended++;
                    }
                    out.setRGB(f * FRAME + x, y, colour);
                }
            }
            System.out.println("drawing " + f + " (" + FRAMES[f][0] + "," + FRAMES[f][1] + "): lines " + top + ".." + bottom + ", " + mended + " mended");
        }
        ImageIO.write(out, "png", new File(a[1], "textures/entity/abyss/pool_tentacle.png"));
    }
}
