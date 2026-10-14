import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The glitches where the Vast Forest isn't there yet (headspace/ForestSegments, client/ForestGlitchTraces): frames of a
 * 2 x 4 block curtain (32 x 64 px each, under each other; the renderer picks them), see-through, its glitches thick at
 * the ground and thinning out going up: streaks rising, blocks of static, rows torn sideways, in black, white, red,
 * cyan and missing-texture magenta.
 * args: outTexture.png
 */
public class GlitchTrace {
    static final int W = 32, H = 64, FRAMES = 16;
    static final int[] COLORS = {0xFF000000, 0xFF0A0A0A, 0xFFF4F4F4, 0xFFFF2B4E, 0xFF2BF6FF, 0xFFF800F8};

    public static void main(String[] a) throws Exception {
        Random r = new Random(0x6117C8L);
        BufferedImage strip = new BufferedImage(W, H * FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < FRAMES; f++) {
            BufferedImage img = frame(r, f % 4 == 3);
            for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) strip.setRGB(x, f * H + y, img.getRGB(x, y));
        }
        ImageIO.write(strip, "png", new File(a[0]));
        System.out.println("glitch_trace: " + FRAMES + " frames");
    }

    /** How likely something is at that height (0 at the ground, 1 at the top): thick low, thin high. */
    static double density(int y) {
        double up = 1 - (y + 0.5) / H;
        return Math.pow(1 - up, 2.2);
    }

    static int color(Random r) {
        return COLORS[r.nextInt(COLORS.length)];
    }

    static void set(BufferedImage img, int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < W && y < H) img.setRGB(x, y, c);
    }

    static BufferedImage frame(Random r, boolean wild) {
        BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        // Streaks rising from the ground, some broken.
        int streaks = wild ? 18 : 11;
        for (int i = 0; i < streaks; i++) {
            int x = r.nextInt(W), len = 6 + r.nextInt(wild ? 50 : 34), c = color(r);
            for (int k = 0; k < len; k++) {
                int y = H - 1 - k;
                if (r.nextFloat() < 0.12F) continue;
                set(img, x, y, c);
                if (r.nextFloat() < 0.15F) set(img, x + 1, y, color(r));
            }
        }
        // Blocks of static, most of them low.
        int blocks = wild ? 26 : 14;
        for (int i = 0; i < blocks; i++) {
            int y = r.nextInt(H);
            if (r.nextDouble() > density(y) + 0.08) continue;
            int x = r.nextInt(W), bw = 2 + r.nextInt(7), bh = 1 + r.nextInt(4), c = color(r);
            boolean checker = r.nextFloat() < 0.3F;
            for (int yy = y; yy < y + bh; yy++) for (int xx = x; xx < x + bw; xx++) {
                set(img, xx, yy, checker && ((xx + yy) % 2 == 0) ? 0xFF000000 : c);
            }
        }
        // Single dead pixels everywhere, thicker low.
        for (int i = 0; i < (wild ? 140 : 80); i++) {
            int x = r.nextInt(W), y = r.nextInt(H);
            if (r.nextDouble() < density(y) + 0.05) set(img, x, y, color(r));
        }
        // Rows torn sideways.
        for (int i = 0; i < (wild ? 6 : 3); i++) {
            int y = H - 1 - r.nextInt(H * 2 / 3), by = (r.nextBoolean() ? 1 : -1) * (2 + r.nextInt(8));
            int[] row = new int[W];
            for (int x = 0; x < W; x++) row[x] = img.getRGB(x, y);
            for (int x = 0; x < W; x++) img.setRGB(Math.floorMod(x + by, W), y, row[x]);
        }
        return img;
    }
}
