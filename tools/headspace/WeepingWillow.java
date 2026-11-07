import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * WEEPING WILLOW (OMORI's "goddess of the lake": $DW_VF_weeping_willow, 3 x 4 frames of 32 x 32, and her crying,
 * $dw_vf_weeping_willow_cry, 3 x 4 frames of 96 x 32, never used in OMORI) glitched past knowing (client/WeepingWillowClient):
 * FRAMES drawings of 64 x 96 side by side, each one of hers twice as big (facing on, her back, crying, her tears' fountains
 * folded in), then torn apart: its columns sorted by light into smears, its rows slid aside, blocks of it copied over
 * others, its colours turned and split, dripping down (weeping), specks of the glitch's colours, rows and holes gone.
 * The same each run (seeded).
 * <p>
 * Usage: java WeepingWillow.java &lt;$DW_VF_weeping_willow.png&gt; &lt;$dw_vf_weeping_willow_cry.png&gt; &lt;out.png&gt;
 */
public class WeepingWillow {

    static final int FRAMES = 8, W = 64, H = 96, SCALE = 2;
    static final int[] GLITCH = {0xFF2B4E, 0x2BF6FF, 0xFFFFFF, 0x000000, 0xF800F8, 0x6C0EFF};

    public static void main(String[] a) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(a[0])), cry = ImageIO.read(new File(a[1]));
        BufferedImage out = new BufferedImage(W * FRAMES, H, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < FRAMES; f++) {
            Random r = new Random(4160 + f * 7919L);
            int[] px = new int[W * H];
            // Hers: one of her frames, twice as big, standing on the frame's 64th row (what is under it: her drips).
            BufferedImage from;
            int sx, sy, sw = 32;
            switch (f % 4) {
                case 0 -> { from = sheet; sx = 32; sy = 0; }
                case 1 -> { from = sheet; sx = 32 * (r.nextInt(3)); sy = 96; }
                case 2 -> { from = cry; sx = 96 * r.nextInt(3) + 32; sy = 0; }
                default -> { from = cry; sx = 96 * r.nextInt(3) + 32; sy = 64; }
            }
            int ox = (W - sw * SCALE) / 2, oy = 64 - 32 * SCALE;
            for (int y = 0; y < 32 * SCALE; y++) {
                for (int x = 0; x < sw * SCALE; x++) {
                    int p = from.getRGB(sx + x / SCALE, sy + y / SCALE);
                    if ((p >>> 24) >= 128) {
                        px[(oy + y) * W + ox + x] = 0xFF000000 | p & 0xFFFFFF;
                    }
                }
            }
            if (f % 4 == 3) {
                // Her tears' fountains, folded in over her (the crying frame's sides).
                for (int y = 0; y < 32; y++) {
                    for (int x = 0; x < 96; x++) {
                        if (x >= 32 && x < 64) continue;
                        int p = cry.getRGB(96 * (f / 4) + x, 64 + y);
                        if ((p >>> 24) < 128) continue;
                        int tx = x < 32 ? x : x - 32, ty = 24 + y * 3 / 2;
                        if (tx >= 0 && tx < W && ty < H) px[ty * W + tx] = 0xFF000000 | p & 0xFFFFFF;
                    }
                }
            }
            sortColumns(px, r);
            slideRows(px, r, 7 + r.nextInt(7), 14);
            mosh(px, r, 10 + r.nextInt(8));
            turnColours(px, r, f);
            split(px, 2 + r.nextInt(3));
            drip(px, r, 26 + r.nextInt(20));
            specks(px, r, 0.035F);
            holes(px, r);
            slideRows(px, r, 3 + r.nextInt(3), 22);
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    out.setRGB(f * W + x, y, px[y * W + x]);
                }
            }
        }
        ImageIO.write(out, "png", new File(a[2]));
        System.out.println("wrote " + a[2]);
    }

    static int light(int p) {
        return (p >> 16 & 255) + (p >> 8 & 255) + (p & 255);
    }

    /** Some columns' runs of seen pixels sorted by light (smears down them). */
    static void sortColumns(int[] px, Random r) {
        for (int x = 0; x < W; x++) {
            if (r.nextFloat() > 0.45F) continue;
            int y0 = r.nextInt(H / 2), y1 = Math.min(H, y0 + 16 + r.nextInt(48));
            java.util.List<Integer> seen = new java.util.ArrayList<>();
            for (int y = y0; y < y1; y++) if (px[y * W + x] != 0) seen.add(px[y * W + x]);
            boolean down = r.nextBoolean();
            seen.sort((p, q) -> down ? light(p) - light(q) : light(q) - light(p));
            int i = 0;
            for (int y = y0; y < y1 && i < seen.size(); y++) {
                if (px[y * W + x] != 0 || r.nextFloat() < 0.3F) px[y * W + x] = seen.get(i++);
            }
        }
    }

    /** {@code n} bands of rows slid aside, up to {@code most} pixels (wrapping round). */
    static void slideRows(int[] px, Random r, int n, int most) {
        for (int k = 0; k < n; k++) {
            int y0 = r.nextInt(H), h = 1 + r.nextInt(8), d = (r.nextBoolean() ? 1 : -1) * (2 + r.nextInt(most));
            for (int y = y0; y < Math.min(H, y0 + h); y++) {
                int[] row = new int[W];
                for (int x = 0; x < W; x++) row[Math.floorMod(x + d, W)] = px[y * W + x];
                System.arraycopy(row, 0, px, y * W, W);
            }
        }
    }

    /** Blocks of 8 copied over others. */
    static void mosh(int[] px, Random r, int n) {
        for (int k = 0; k < n; k++) {
            int fx = r.nextInt(W - 8), fy = r.nextInt(H - 8), tx = r.nextInt(W - 8), ty = r.nextInt(H - 8);
            for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
                int p = px[(fy + y) * W + fx + x];
                if (p != 0 || r.nextFloat() < 0.5F) px[(ty + y) * W + tx + x] = p;
            }
        }
    }

    /** Its colours turned (its channels swapped, some bands inverted). */
    static void turnColours(int[] px, Random r, int f) {
        int swap = f % 3;
        for (int i = 0; i < px.length; i++) {
            int p = px[i];
            if (p == 0) continue;
            int cr = p >> 16 & 255, cg = p >> 8 & 255, cb = p & 255;
            int[] c = swap == 0 ? new int[]{cg, cb, cr} : swap == 1 ? new int[]{cb, cr, cg} : new int[]{cr, cb, cg};
            px[i] = 0xFF000000 | c[0] << 16 | c[1] << 8 | c[2];
        }
        for (int k = 0; k < 3; k++) {
            int y0 = r.nextInt(H), h = 2 + r.nextInt(10);
            for (int y = y0; y < Math.min(H, y0 + h); y++) for (int x = 0; x < W; x++) {
                int p = px[y * W + x];
                if (p != 0) px[y * W + x] = 0xFF000000 | ~p & 0xFFFFFF;
            }
        }
    }

    /** Red one way, blue the other ({@code by} pixels). */
    static void split(int[] px, int by) {
        int[] was = px.clone();
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int left = x - by >= 0 ? was[y * W + x - by] : 0, right = x + by < W ? was[y * W + x + by] : 0, here = was[y * W + x];
            int red = left >> 16 & 255, blue = right & 255, green = here >> 8 & 255;
            boolean seen = (left | right | here) != 0;
            px[y * W + x] = seen ? 0xFF000000 | red << 16 | green << 8 | blue : 0;
        }
    }

    /** Drips down from some of its pixels (in their colour, or the glitch's cyan), fading to nothing. */
    static void drip(int[] px, Random r, int n) {
        for (int k = 0; k < n; k++) {
            int x = r.nextInt(W), y = 20 + r.nextInt(H - 30);
            if (px[y * W + x] == 0) continue;
            int c = r.nextFloat() < 0.4F ? 0xFF2BF6FF : px[y * W + x];
            int len = 6 + r.nextInt(30);
            for (int d = 1; d <= len && y + d < H; d++) {
                if (r.nextFloat() < (float) d / len * 0.6F) continue;
                px[(y + d) * W + x] = c;
            }
        }
    }

    static void specks(int[] px, Random r, float share) {
        for (int i = 0; i < px.length; i++) {
            if (r.nextFloat() < share) px[i] = 0xFF000000 | GLITCH[r.nextInt(GLITCH.length)];
        }
    }

    /** Some rows gone (an interlace), and holes of 4. */
    static void holes(int[] px, Random r) {
        int every = 3 + r.nextInt(3), from = r.nextInt(H / 2), to = from + 10 + r.nextInt(30);
        for (int y = from; y < Math.min(H, to); y += every) for (int x = 0; x < W; x++) px[y * W + x] = 0;
        for (int k = 0; k < 10; k++) {
            int hx = r.nextInt(W - 4), hy = r.nextInt(H - 4);
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) px[(hy + y) * W + hx + x] = 0;
        }
    }
}
