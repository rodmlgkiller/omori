import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The pictures of STRANGER's fight, drawn by us: the wilted vines' skin and their thorns, the cacti's skin and their
 * spines, and a white square (the red thread and marks, tinted). Run from the repository's root:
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
