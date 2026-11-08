import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The DEEP WELL's ground blocks' pictures (16 x 16, tiling), in OMORI's DEEP WELL colours (img/tilesets/DW_DeepWell.png:
 * its floor's light blue #3EB1FF and the pebbles and cracks drawn over it; its cliffs' blues #2F7ED0 / #3670CF / #318DE1,
 * their highlights #5CC1FF, their purple lines #5406CA).
 * <p>
 * java SeabedTextures.java OUT_DIR  (writes deep_well_sand.png, deep_well_rock.png)
 */
public class SeabedTextures {

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        ImageIO.write(sand(), "png", new File(out, "deep_well_sand.png"));
        ImageIO.write(rock(), "png", new File(out, "deep_well_rock.png"));
    }

    private static int h(int x, int y, int s) {
        int v = x * 0x27D4EB2D ^ y * 0x165667B1 ^ s * 0x3C6EF372;
        v ^= v >>> 15;
        v *= 0x85EBCA6B;
        v ^= v >>> 13;
        return v & 0x7FFFFFFF;
    }

    /** The floor's light blue, a little darker here and there, pebbles (dark rings with a light top) and a crack. */
    static BufferedImage sand() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = 0xFF3EB1FF, dim = 0xFF39A6F6, dot = 0xFF4280F8, light = 0xFF5CC1FF, crack = 0xFF3F68D0;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, h(x, y, 1) % 9 == 0 ? dim : base);
            }
        }
        // Pebbles: a 2-wide dark dot with a light pixel over it (as the tileset's floor decals).
        int[][] pebbles = {{3, 4}, {11, 2}, {7, 11}, {13, 13}};
        for (int[] p : pebbles) {
            img.setRGB(p[0], p[1], dot);
            img.setRGB((p[0] + 1) % 16, p[1], dot);
            img.setRGB(p[0], (p[1] + 15) % 16, light);
        }
        // A small crack (wrapping round the edge so it tiles).
        int[][] crackPx = {{1, 8}, {2, 8}, {3, 9}, {4, 9}, {5, 9}, {6, 8}, {15, 6}, {0, 7}};
        for (int[] p : crackPx) img.setRGB(p[0], p[1], crack);
        return img;
    }

    /** The cliffs' blue in waves (each row's wave tiling over 16), lighter lines, a purple line now and then. */
    static BufferedImage rock() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int base = 0xFF2F7ED0, wave = 0xFF3670CF, light = 0xFF318DE1, high = 0xFF4280F8, purple = 0xFF5406CA, dots = 0xFF4065D6;
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, base);
            }
        }
        // Three wavy bands across (a sine with a whole number of waves over 16 px: it tiles).
        int[] rows = {2, 7, 12};
        for (int i = 0; i < rows.length; i++) {
            for (int x = 0; x < 16; x++) {
                int y = rows[i] + (int) Math.round(1.2 * Math.sin((x + 5 * i) * 2 * Math.PI / 16));
                y = (y + 16) % 16;
                img.setRGB(x, y, i == 1 ? light : wave);
                img.setRGB(x, (y + 1) % 16, wave);
                if (i == 0 && x % 4 == 1) img.setRGB(x, (y + 15) % 16, high);
            }
        }
        // A purple line's bits and a few dots (as the cliffs' edges drawn in OMORI's purple).
        int[][] lines = {{4, 15}, {5, 15}, {6, 0}, {12, 5}, {13, 5}};
        for (int[] p : lines) img.setRGB(p[0], p[1], purple);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if (h(x, y, 7) % 23 == 0) img.setRGB(x, y, dots);
        return img;
    }
}
