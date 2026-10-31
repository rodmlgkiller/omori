import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The glitched portal TV GIRL's house comes out of over OMORI up the ladder to OTHERWORLD (client/LadderClient): a hole
 * in the sky, dark, swirling, specks of static in it, a line of glitch across it now and then; round it a ragged ring of
 * the house's static (its colour bars' colours over greys), a bright rim; its rows torn aside, more at its edge, stray
 * bits of it off its edge. FRAMES of it one under the other (SIZE x SIZE each), each torn its own way.
 * args: out.png
 */
public class GlitchPortal {

    static final int SIZE = 64, FRAMES = 8;
    /** The house's static's specks (tools/TvHouse), its dark; the hole's colours. */
    static final int[] SPECKS = {0xFFF1FF37, 0xFFAD33CB, 0xFF00FF2D, 0xFFFF45ED, 0xFFECECEC, 0xFF76E3FF};
    static final int HOLE = 0xFF0E0428, SWIRL = 0xFF2A0F5E, SWIRL_LIGHT = 0xFF4B1E9C, RIM = 0xFFF4EEFF;

    public static void main(String[] a) throws Exception {
        BufferedImage out = new BufferedImage(SIZE, SIZE * FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < FRAMES; f++) {
            Random random = new Random(9100 + f);
            double c = (SIZE - 1) / 2.0;
            // Each row its own ragged edge and its own tear aside (more of them torn at the edge).
            double[] edge = new double[SIZE];
            int[] tear = new int[SIZE];
            for (int y = 0; y < SIZE; y++) {
                edge[y] = 27 + 2.2 * Math.sin(y * 0.7 + f * 1.3) + random.nextDouble() * 2.5;
                tear[y] = random.nextInt(4) == 0 ? random.nextInt(9) - 4 : 0;
            }
            // A line of glitch across the hole, now and then.
            int line = random.nextInt(3) == 0 ? 18 + random.nextInt(28) : -1;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    double dx = x - tear[y] - c, dy = y - c, r = Math.sqrt(dx * dx + dy * dy), turn = Math.atan2(dy, dx);
                    int colour = 0;
                    if (r < edge[y] - 7) {
                        // The hole: dark, swirling (lighter arms winding in), specks of static in it.
                        double swirl = Math.sin(turn * 3 + r * 0.35 - f * 0.8);
                        colour = swirl > 0.55 ? SWIRL_LIGHT : swirl > -0.1 ? SWIRL : HOLE;
                        if (r < 6) {
                            colour = HOLE;
                        }
                        if (random.nextInt(18) == 0) {
                            colour = SPECKS[random.nextInt(SPECKS.length)];
                        }
                        if (y == line || y == line + 1) {
                            colour = random.nextBoolean() ? 0xFF76E3FF : 0xFFFF45ED;
                        }
                    } else if (r < edge[y] - 1) {
                        // The ring: the house's static, its colours over greys.
                        int grey = 40 + random.nextInt(130);
                        colour = random.nextInt(3) == 0 ? SPECKS[random.nextInt(SPECKS.length)] : 0xFF000000 | grey << 16 | grey << 8 | Math.min(255, grey + 30);
                    } else if (r < edge[y] + 0.6) {
                        // Its rim, bright (flickering into its colours).
                        colour = random.nextInt(4) == 0 ? SPECKS[random.nextInt(SPECKS.length)] : RIM;
                    } else if (r < edge[y] + 4 && random.nextInt(14) == 0) {
                        // Stray bits off its edge.
                        colour = SPECKS[random.nextInt(SPECKS.length)];
                    }
                    out.setRGB(x, f * SIZE + y, colour);
                }
            }
        }
        ImageIO.write(out, "png", new File(a[0]));
    }
}
