import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * STRANGER's LITTLE ONES (stranger/StrangerLittleOne): OMORI's own "Lil Basil", the black mound with an eye of
 * img/characters/BS_BASIL.png (its fifth character, turned left, its three steps), extruded as a blocky mound
 * (client/stranger/LittleOneRenderer): the three frames as they are on the first row; under them the same eaten in by
 * one and by three pixels (not from below: it sits on the floor), each drawn thicker than the last.
 * java tools/stranger/LittleOneArt.java <BS_BASIL.png>   (from the repository's root)
 */
public class LittleOneArt {

    static final int CELL = 32;

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(args[0]));
        BufferedImage out = new BufferedImage(3 * CELL, 3 * CELL, BufferedImage.TYPE_INT_ARGB);
        for (int frame = 0; frame < 3; frame++) {
            // (The fifth character: the first of the second row of them; its second row of frames is turned left.)
            BufferedImage cell = sheet.getSubimage(frame * CELL, 4 * CELL + CELL, CELL, CELL);
            int[] eaten = {0, 1, 3};
            for (int layer = 0; layer < eaten.length; layer++) {
                boolean[][] keep = solid(cell);
                for (int i = 0; i < eaten[layer]; i++) {
                    keep = eroded(keep);
                }
                int count = 0;
                for (int y = 0; y < CELL; y++) {
                    for (int x = 0; x < CELL; x++) {
                        if (keep[y][x]) {
                            out.setRGB(frame * CELL + x, layer * CELL + y, cell.getRGB(x, y));
                            count++;
                        }
                    }
                }
                System.out.println("frame " + frame + " eaten " + eaten[layer] + ": " + count + " pixels");
                if (count == 0) {
                    throw new IllegalStateException("nothing left of a layer");
                }
            }
        }
        ImageIO.write(out, "png", new File("src/main/resources/assets/omori/textures/entity/stranger_little_one.png"));
    }

    static boolean[][] solid(BufferedImage cell) {
        boolean[][] in = new boolean[CELL][CELL];
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                in[y][x] = cell.getRGB(x, y) >>> 24 >= 128;
            }
        }
        return in;
    }

    /** Without its edge pixels (those with nothing beside or over them; what is under them does not count). */
    static boolean[][] eroded(boolean[][] in) {
        boolean[][] out = new boolean[CELL][CELL];
        for (int y = 0; y < CELL; y++) {
            for (int x = 0; x < CELL; x++) {
                out[y][x] = in[y][x] && x > 0 && in[y][x - 1] && x < CELL - 1 && in[y][x + 1] && y > 0 && in[y - 1][x];
            }
        }
        return out;
    }
}
