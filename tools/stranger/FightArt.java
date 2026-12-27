import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The pictures of STRANGER's fight, drawn by us: the wilted vines' skin and their thorns, the cacti's skin and their
 * spines, and a white square (the red thread and marks, tinted); the GLADIUS's pink gladioli, the ROSE's blue roses
 * and what one they wrap sees. Run from the repository's root:
 * java tools/stranger/FightArt.java
 */
public class FightArt {

    static final String TEXTURES = "src/main/resources/assets/omori/textures/";

    public static void main(String[] args) throws Exception {
        write(vine(), "effect/wilted_vine.png");
        write(thorn(), "effect/wilted_thorn.png");
        write(cactus(), "entity/stranger_cactus.png");
        write(spine(), "entity/stranger_cactus_spine.png");
        BufferedImage white = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                white.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        write(white, "effect/white.png");
        write(gladiusStem(), "effect/gladius_stem.png");
        write(gladiusLeaf(), "effect/gladius_leaf.png");
        write(gladiusPetal(), "effect/gladius_petal.png");
        write(gladiusBud(), "effect/gladius_bud.png");
        write(roseStem(), "effect/rose_stem.png");
        write(roseLeaf(), "effect/rose_leaf.png");
        BufferedImage rose = roseHead();
        write(rose, "effect/rose_head.png");
        write(rosePetal(), "effect/rose_petal.png");
        write(roseGrip(rose), "gui/rose_grip.png");
    }

    // ---------------------------------------------------------------- GLADIUS (the pink gladioli)

    /** A gladiolus' stem: smooth green, a node's paler band every few rows (the boxes take its left columns). */
    static BufferedImage gladiusStem() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 3 == 0 ? rgb(52, 104, 52) : x % 3 == 1 ? rgb(84, 148, 70) : rgb(68, 126, 62);
                if (y % 6 == 5) {
                    colour = rgb(126, 170, 92);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A long sword of a leaf, its point up: a pale midrib, darker edges. */
    static BufferedImage gladiusLeaf() {
        int w = 16, h = 32;
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            double down = y / (double) (h - 1);
            double half = down < 0.65 ? 0.6 + 3.9 * Math.sin(down / 0.65 * Math.PI / 2) : 4.5 - (down - 0.65) * 4;
            for (int x = 0; x < w; x++) {
                double off = x - 7.5 - (down - 0.5) * 1.2;
                if (Math.abs(off) > half) {
                    continue;
                }
                int colour = Math.abs(off) > half - 1 ? rgb(40, 86, 44) : off < 0 ? rgb(74, 138, 66) : rgb(62, 120, 58);
                if (Math.abs(off) < 0.6) {
                    colour = rgb(130, 176, 96);
                }
                if (down < 0.12) {
                    colour = rgb(150, 160, 96);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A petal, its rim ruffled at the top, narrow at the bottom (its throat): pale pink rim, deeper toward the throat. */
    static BufferedImage gladiusPetal() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            double up = 1 - y / 15.0;
            double half = up > 0.8 ? 7.2 * Math.sqrt(Math.max(0, 1 - Math.pow((up - 0.8) / 0.22, 2))) : 2.2 + 5.0 * Math.pow(up / 0.8, 0.7);
            for (int x = 0; x < 16; x++) {
                double off = x - 7.5;
                boolean ruffle = up > 0.86 && (x % 4 == 1);
                if (Math.abs(off) > half || ruffle && up > 0.93) {
                    continue;
                }
                int colour = up > 0.75 || Math.abs(off) > half - 1.2 ? rgb(255, 184, 214) : up > 0.4 ? rgb(246, 128, 180) : rgb(214, 72, 140);
                if (Math.abs(off) < 0.6 && up < 0.7) {
                    colour = rgb(255, 214, 228);
                }
                if (up < 0.35 && (x == 6 || x == 9)) {
                    colour = rgb(150, 30, 92);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A gladiolus' bud and throat: folded pink, darker streaks (the boxes take its left columns). */
    static BufferedImage gladiusBud() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 4 == 1 ? rgb(198, 66, 128) : y < 5 ? rgb(250, 164, 204) : y < 11 ? rgb(232, 110, 166) : rgb(166, 118, 96);
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    // ---------------------------------------------------------------- ROSE (the blue roses)

    /** A rose's stem: dark green, scarred. */
    static BufferedImage roseStem() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(12);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 2 == 0 ? rgb(36, 74, 46) : rgb(48, 92, 56);
                if (random.nextInt(11) == 0) {
                    colour = rgb(78, 52, 46);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A rose's leaf, its point up: toothed, veined. */
    static BufferedImage roseLeaf() {
        String[] shape = {
                ".......##.......",
                "......#oo#......",
                ".....#oooo#.....",
                "....#oo|ooo#....",
                "...#ooo|oooo#...",
                "..#oo\\o|o/oo#...",
                "...#oo\\|/ooo#...",
                "..#oooo|ooooo#..",
                "..#oo\\o|o/ooo#..",
                "...#oo\\|/ooo#...",
                "..#ooooo|oooo#..",
                "...#ooo|oooo#...",
                "....#oo|ooo#....",
                ".....##|##......",
                ".......|........",
                ".......|........"};
        return drawn(shape, new char[]{'#', 'o', '|', '\\', '/'}, new int[]{rgb(24, 56, 34), rgb(52, 104, 62), rgb(110, 150, 92),
                rgb(96, 136, 84), rgb(96, 136, 84)});
    }

    /** A blue rose from above: scalloped petals one within another, a swirl at its heart. */
    static BufferedImage roseHead() {
        int size = 32;
        BufferedImage picture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double[] radius = {15.6, 12.4, 9.2, 6.2};
        int[] petals = {5, 5, 4, 3};
        double[] turned = {0, 0.65, 1.3, 2.2};
        int[] light = {rgb(96, 148, 240), rgb(82, 130, 232), rgb(68, 108, 218), rgb(56, 88, 196)};
        int[] shade = {rgb(52, 96, 196), rgb(44, 80, 184), rgb(36, 64, 164), rgb(30, 50, 140)};
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - (size - 1) / 2.0, dy = y - (size - 1) / 2.0;
                double r = Math.hypot(dx, dy), angle = Math.atan2(dy, dx);
                for (int k = 0; k < radius.length; k++) {
                    double wave = Math.abs(Math.cos(petals[k] * (angle + turned[k]) / 2));
                    double rim = radius[k] * (0.86 + 0.14 * Math.sqrt(wave));
                    if (r > rim) {
                        break;
                    }
                    int colour = r > rim - 1.1 ? rgb(176, 208, 255) : r > rim - 2.6 ? light[k] : shade[k];
                    if (wave < 0.16 && r > radius[k] * 0.45) {
                        colour = rgb(24, 38, 112);
                    }
                    picture.setRGB(x, y, colour);
                }
                if (r < 4.2) {
                    // The swirl: an arm of light going in.
                    double swirl = ((angle + r * 1.5) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                    picture.setRGB(x, y, swirl < 2.0 ? rgb(120, 166, 250) : swirl < 2.8 ? rgb(176, 208, 255) : rgb(22, 34, 104));
                }
            }
        }
        return picture;
    }

    /** One of its petals, its wide rim up: pale at the rim, deep at the foot. */
    static BufferedImage rosePetal() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            double up = 1 - y / 15.0;
            double half = up > 0.6 ? 7.6 * Math.sqrt(Math.max(0, 1 - Math.pow((up - 0.6) / 0.42, 2))) : 3.0 + 4.6 * (up / 0.6);
            for (int x = 0; x < 16; x++) {
                double off = x - 7.5;
                if (Math.abs(off) > half || up > 0.93 && Math.abs(off) < 0.8) {
                    continue;
                }
                int colour = up > 0.8 || Math.abs(off) > half - 1.1 ? rgb(160, 196, 255) : up > 0.45 ? rgb(84, 132, 234)
                        : up > 0.2 ? rgb(56, 92, 204) : rgb(34, 56, 150);
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** What one wrapped sees: thorned stems winding round the edges of the view, blue roses on them, the middle clear. */
    static BufferedImage roseGrip(BufferedImage rose) {
        int w = 256, h = 144;
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = picture.createGraphics();
        Random random = new Random(45);
        // Two stems along each edge, winding, thorns on the side toward the middle.
        for (int edge = 0; edge < 4; edge++) {
            boolean flat = edge < 2;
            int length = flat ? w : h;
            for (int strand = 0; strand < 2; strand++) {
                double phase = random.nextDouble() * 6, deep = 4 + strand * 6;
                int lastX = 0, lastY = 0;
                for (int s = -4; s <= length + 4; s += 3) {
                    double in = deep + Math.sin(s * (0.055 + strand * 0.02) + phase) * (3.5 + strand) + random.nextDouble() * 1.5;
                    int x = flat ? s : (int) (edge == 2 ? in : w - 1 - in);
                    int y = flat ? (int) (edge == 0 ? in : h - 1 - in) : s;
                    if (s > -4) {
                        g.setColor(new java.awt.Color(16, 36, 24));
                        g.setStroke(new java.awt.BasicStroke(4 - strand, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                        g.drawLine(lastX, lastY, x, y);
                        g.setColor(new java.awt.Color(48, 92, 56));
                        g.setStroke(new java.awt.BasicStroke(2 - strand * 0.6F));
                        g.drawLine(lastX, lastY, x, y);
                    }
                    if (random.nextInt(3) == 0) {
                        // A thorn, toward the middle of the view, leaning.
                        int dx = flat ? random.nextInt(5) - 2 : edge == 2 ? 1 : -1, dy = flat ? (edge == 0 ? 1 : -1) : random.nextInt(5) - 2;
                        int far = 5 + random.nextInt(3);
                        int tx = x + (flat ? dx : dx * far), ty = y + (flat ? dy * far : dy);
                        g.setColor(new java.awt.Color(70, 50, 40));
                        g.fillPolygon(new int[]{x - (flat ? 2 : 0), x + (flat ? 2 : 0), tx}, new int[]{y - (flat ? 0 : 2), y + (flat ? 0 : 2), ty}, 3);
                        picture.setRGB(Math.clamp(tx, 0, w - 1), Math.clamp(ty, 0, h - 1), rgb(226, 214, 190));
                    }
                    lastX = x;
                    lastY = y;
                }
            }
        }
        // Roses: the corners, and here and there along the edges.
        int[][] at = {{12, 12, 26}, {w - 14, 10, 22}, {10, h - 12, 22}, {w - 13, h - 13, 28}, {78, 7, 14}, {172, 9, 17}, {96, h - 8, 16},
                {190, h - 9, 13}, {7, 70, 15}, {w - 8, 80, 14}};
        for (int[] r : at) {
            g.drawImage(rose, r[0] - r[2] / 2, r[1] - r[2] / 2, r[2], r[2], null);
        }
        g.dispose();
        return picture;
    }

    static void write(BufferedImage picture, String path) throws Exception {
        File file = new File(TEXTURES + path);
        file.getParentFile().mkdirs();
        ImageIO.write(picture, "png", file);
        System.out.println("wrote " + file);
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Dry, dark bark: long fibres, pale here and there, a few reddish scars. */
    static BufferedImage vine() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(27);
        int[] fibres = new int[16];
        for (int x = 0; x < 16; x++) {
            fibres[x] = x % 4 == 0 ? rgb(38, 30, 28) : x % 4 == 2 ? rgb(92, 76, 64) : rgb(62, 50, 44);
        }
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = fibres[x];
                int roll = random.nextInt(20);
                if (roll == 0) {
                    colour = rgb(112, 94, 80);
                } else if (roll == 1) {
                    colour = rgb(96, 36, 34);
                } else if (roll < 5) {
                    colour = rgb(48, 38, 34);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A thorn pointing up: broad and dark at its foot, bone at its tip. */
    static BufferedImage thorn() {
        String[] shape = {
                "...##...",
                "...##...",
                "..#oo#..",
                "..#oo#..",
                "..#++#..",
                ".#++++#.",
                ".#mmmm#.",
                "#mmmmmm#"};
        return drawn(shape, new char[]{'#', 'o', '+', 'm'}, new int[]{rgb(42, 30, 28), rgb(232, 224, 204), rgb(178, 160, 140), rgb(108, 84, 72)});
    }

    /** Green, ribbed, the ribs set with pale tufts (areoles). */
    static BufferedImage cactus() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(20);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int k = x % 4;
                int colour = k == 0 ? rgb(34, 66, 44) : k == 1 ? rgb(70, 118, 74) : k == 2 ? rgb(56, 100, 62) : rgb(46, 84, 52);
                if (random.nextInt(9) == 0) {
                    colour = rgb(42, 80, 50);
                }
                if (k == 1 && (y + x / 4 * 2) % 5 == 1) {
                    colour = rgb(206, 208, 170);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A tuft of needles fanning out from the foot. */
    static BufferedImage spine() {
        String[] shape = {
                "#..#...#",
                ".#.#..#.",
                ".#.#..#.",
                "..#o.#..",
                "..#o#...",
                "...oo...",
                "...oo...",
                "..mmmm.."};
        return drawn(shape, new char[]{'#', 'o', 'm'}, new int[]{rgb(232, 228, 196), rgb(206, 198, 160), rgb(150, 138, 108)});
    }

    static BufferedImage drawn(String[] shape, char[] keys, int[] colours) {
        BufferedImage picture = new BufferedImage(shape[0].length(), shape.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length(); x++) {
                for (int i = 0; i < keys.length; i++) {
                    if (shape[y].charAt(x) == keys[i]) {
                        picture.setRGB(x, y, colours[i]);
                    }
                }
            }
        }
        return picture;
    }
}
