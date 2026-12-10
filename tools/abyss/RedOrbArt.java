import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * THE ABYSS's red sphere (abyss/RedOrb, drawn by client/RedOrbRenderer): its pictures. The user's: "algo parecido a la
 * esfera que aparece en la habitacion faces of omori pero 3d con un brillo rojo" (OMORI's map 298, FACES OF OMORI: a dark
 * ball caged in a black web, the cells between its strands glowing red, a red glow round it, black roots out of it;
 * drawn there on BS_Beach's tiles, one side of it). A ball seen from every side needs all of its skin, so it is made
 * here in that drawing's manner rather than cut out of it:
 * <ul>
 * <li>textures/entity/abyss/red_orb.png (1024 x 512, laid round the ball as a map of the world is: across, all the way
 * round it; down, from its top to its bottom): about ninety cells (points scattered evenly over the ball, each a
 * little off its place; a cell is what is nearest its point), the web where two cells' points are about as near
 * (thicker here, thinner there), each cell dark red at its rim to bright red in its middle (OMORI's reds), some
 * cells brighter than others;</li>
 * <li>red_orb_shell.png: that skin's web alone, nothing where its cells are (the user's, 2026-12-10: "rehacerlo para
 * que sea hueco y dentro tenga una esfera roja"): the cage the ball is now, what glows inside it seen through it;</li>
 * <li>red_orb_halo.png (128 x 128): a round glow, bright in its middle, nothing at its edge (added to what is behind it);</li>
 * <li>red_orb_root.png (16 x 16): its roots' black, a little red in it.</li>
 * </ul>
 * java RedOrbArt.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class RedOrbArt {

    static final int W = 1024, H = 512, CELLS = 150;
    /** How far apart its cells' points are (the angle between neighbours, about). */
    static final double APART = Math.sqrt(4 * Math.PI / CELLS);

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/entity/abyss");
        Random random = new Random(298);
        // Points evenly over the ball (a spiral round it), each pushed a little aside.
        double[][] points = new double[CELLS][3];
        double golden = Math.PI * (3 - Math.sqrt(5));
        for (int i = 0; i < CELLS; i++) {
            double y = 1 - (i + 0.5) * 2.0 / CELLS, r = Math.sqrt(1 - y * y), turn = i * golden;
            double[] p = {Math.cos(turn) * r, y, Math.sin(turn) * r};
            for (int k = 0; k < 3; k++) {
                p[k] += (random.nextDouble() - 0.5) * APART * 0.9;
            }
            double length = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
            points[i] = new double[] {p[0] / length, p[1] / length, p[2] / length};
        }
        // Each cell's own brightness (most of them bright, a few dim, a few hot), and how far round its point it goes.
        double[] bright = new double[CELLS], reach = new double[CELLS];
        for (int i = 0; i < CELLS; i++) {
            double roll = random.nextDouble();
            bright[i] = roll < 0.15 ? 0.5 + 0.15 * random.nextDouble() : roll > 0.8 ? 1.0 : 0.72 + 0.2 * random.nextDouble();
            reach[i] = APART * (0.40 + 0.22 * random.nextDouble());
        }
        BufferedImage orb = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        BufferedImage shell = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        int web = 0, cage = 0;
        for (int py = 0; py < H; py++) {
            double polar = (py + 0.5) / H * Math.PI, sy = Math.cos(polar), sr = Math.sin(polar);
            for (int px = 0; px < W; px++) {
                double around = (px + 0.5) / W * 2 * Math.PI;
                double x = Math.cos(around) * sr, z = Math.sin(around) * sr;
                // Its nearest two points (by the angle between them and here).
                double first = -2, second = -2;
                int cell = 0;
                for (int i = 0; i < CELLS; i++) {
                    double dot = x * points[i][0] + sy * points[i][1] + z * points[i][2];
                    if (dot > first) {
                        second = first;
                        first = dot;
                        cell = i;
                    } else if (dot > second) {
                        second = dot;
                    }
                }
                double nearest = Math.acos(Math.max(-1, Math.min(1, first)));
                double between = Math.acos(Math.max(-1, Math.min(1, second))) - nearest;
                // The web: where both are about as near (thicker and thinner along it), and past how far a cell goes
                // round its point (a little more or less from place to place: rounded blobs, none quite a circle).
                double thick = APART * 0.26 * (0.7 + 0.6 * noise(x * 3.1, sy * 3.1, z * 3.1));
                double round = reach[cell] * (0.85 + 0.3 * noise(x * 7.3 + 5, sy * 7.3, z * 7.3));
                double in = smooth(Math.min((between - thick) / (APART * 0.34), (round - nearest) / (APART * 0.22)));
                if (in <= 0) {
                    web++;
                }
                // (Its strands black, a little of the red on their edges.)
                double edge = smooth(Math.min((between - thick * 0.45) / (thick * 0.55), (round * 1.15 - nearest) / (APART * 0.1)));
                double glow = Math.pow(in, 0.65) * bright[cell];
                int r, g, b;
                if (in <= 0) {
                    r = (int) (10 + 34 * edge);
                    g = (int) (2 + 2 * edge);
                    b = (int) (4 + 2 * edge);
                } else {
                    // Dark red at its rim, OMORI's red, hot in its middle.
                    double hot = smooth((glow - 0.72) / 0.28);
                    r = (int) Math.min(255, 70 + 185 * glow + 10 * hot);
                    g = (int) (4 + 14 * glow + 34 * hot);
                    b = (int) (4 + 10 * glow + 14 * hot);
                }
                orb.setRGB(px, py, 0xFF000000 | r << 16 | g << 8 | b);
                // Its cage alone (the ball hollow: nothing where a cell is): its strands black, red at their edges, where
                // the light of what is inside it falls on them.
                // (Thinner than the skin's web: only where two cells meet, so more is seen through it.)
                double lip = (between - thick * 0.55) / (thick * 0.5);
                if (lip <= 1) {
                    lip = Math.max(0, lip);
                    cage++;
                    shell.setRGB(px, py, 0xFF000000 | (int) (12 + 150 * lip * lip) << 16 | (int) (2 + 10 * lip) << 8 | (int) (4 + 8 * lip));
                }
            }
        }
        ImageIO.write(orb, "png", new File(dir, "red_orb.png"));
        ImageIO.write(shell, "png", new File(dir, "red_orb_shell.png"));
        System.out.printf(java.util.Locale.ROOT, "red_orb_shell.png: %.0f%% of it cage%n", 100.0 * cage / (W * H));
        System.out.printf(java.util.Locale.ROOT, "red_orb.png: %d cells, %.0f%% of it web%n", CELLS, 100.0 * web / (W * H));

        BufferedImage halo = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                double d = Math.hypot(x - 63.5, y - 63.5) / 63.5;
                // (Added to what is behind it: black is nothing.)
                double v = d >= 1 ? 0 : Math.pow(1 - d, 2.2);
                int c = (int) Math.round(255 * v);
                halo.setRGB(x, y, 0xFF000000 | c << 16 | c << 8 | c);
            }
        }
        ImageIO.write(halo, "png", new File(dir, "red_orb_halo.png"));

        BufferedImage root = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int red = 8 + random.nextInt(14), other = 1 + random.nextInt(3);
                root.setRGB(x, y, 0xFF000000 | red << 16 | other << 8 | other + 1);
            }
        }
        ImageIO.write(root, "png", new File(dir, "red_orb_root.png"));
        System.out.println("red_orb_halo.png, red_orb_root.png");
    }

    static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** 0 to 1, changing smoothly from place to place (a lattice of chances, eased between). */
    static double noise(double x, double y, double z) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double fx = smooth(x - x0), fy = smooth(y - y0), fz = smooth(z - z0), sum = 0;
        for (int dz = 0; dz < 2; dz++) {
            for (int dy = 0; dy < 2; dy++) {
                for (int dx = 0; dx < 2; dx++) {
                    long h = (x0 + dx) * 73856093L ^ (y0 + dy) * 19349663L ^ (z0 + dz) * 83492791L;
                    h = (h ^ h >>> 13) * 1274126177L;
                    double chance = ((h ^ h >>> 16) & 0xFFFF) / 65535.0;
                    sum += chance * (dx == 0 ? 1 - fx : fx) * (dy == 0 ? 1 - fy : fy) * (dz == 0 ? 1 - fz : fz);
                }
            }
        }
        return sum;
    }
}
