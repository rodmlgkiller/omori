import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The fears' bar (textures/gui/enemy/fear_bar.png): OMORI's enemy HP bar (system/enemy_box_gradients: 93 x 12, the
 * full bar over the empty one) made longer as new, not stretched: its pixels at their own size, its outline drawn
 * again round the new length, its ends as OMORI's, and in between pieces of its scribbles (a few columns each) taken
 * from about the same place along it (the scribbles thick on the left, fading out on the right, as in OMORI), each
 * piece the one of a few that follows on best from the column before.
 * args: enemy_box_gradients.png out.png width
 */
public class FearBar {
    static final int SRC_W = 93, H = 12, END = 5;

    public static void main(String[] a) throws Exception {
        BufferedImage src = ImageIO.read(new File(a[0]));
        int width = Integer.parseInt(a[2]);
        BufferedImage out = new BufferedImage(width, H * 2, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(143);
        for (int half = 0; half < 2; half++) {
            int top = half * H;
            // The outline: as OMORI's (its top and bottom rows, its sides, the corners left out).
            int line = src.getRGB(1, top);
            for (int x = 1; x < width - 1; x++) {
                out.setRGB(x, top, line);
                out.setRGB(x, top + H - 1, line);
            }
            for (int y = 1; y < H - 1; y++) {
                out.setRGB(0, top + y, src.getRGB(0, top + y));
                out.setRGB(width - 1, top + y, src.getRGB(SRC_W - 1, top + y));
            }
            // Its ends, as they are.
            for (int x = 1; x <= END; x++) {
                copyColumn(src, x, out, x, top);
                copyColumn(src, SRC_W - 1 - x, out, width - 1 - x, top);
            }
            // In between: pieces from about the same place along OMORI's.
            int x = END + 1, last = width - 1 - END;
            while (x < last) {
                int piece = Math.min(last - x, 3 + random.nextInt(6));
                float along = (x - END - 1) / (float) (last - END - 1);
                int around = END + 1 + Math.round(along * (SRC_W - 2 * END - 2 - piece));
                int best = -1;
                long bestDiff = Long.MAX_VALUE;
                for (int tries = 0; tries < 12; tries++) {
                    int from = clamp(around + random.nextInt(21) - 10, END + 1, SRC_W - 2 - END - piece);
                    long diff = columnDiff(src, from - 1, out, x - 1, top);
                    if (diff < bestDiff) {
                        bestDiff = diff;
                        best = from;
                    }
                }
                for (int i = 0; i < piece; i++) {
                    copyColumn(src, best + i, out, x + i, top);
                }
                x += piece;
            }
        }
        ImageIO.write(out, "png", new File(a[1]));
        System.out.println("fear bar: " + width + " x " + H * 2);
    }

    static void copyColumn(BufferedImage src, int from, BufferedImage out, int to, int top) {
        for (int y = 1; y < H - 1; y++) {
            out.setRGB(to, top + y, src.getRGB(from, top + y));
        }
    }

    /** How unlike the source's column {@code a} is the out column {@code b} (the bar's inside rows). */
    static long columnDiff(BufferedImage src, int a, BufferedImage out, int b, int top) {
        long diff = 0;
        for (int y = 1; y < H - 1; y++) {
            int p = src.getRGB(a, top + y), q = out.getRGB(b, top + y);
            for (int s = 0; s < 24; s += 8) {
                int d = (p >> s & 255) - (q >> s & 255);
                diff += (long) d * d;
            }
        }
        return diff;
    }

    static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
