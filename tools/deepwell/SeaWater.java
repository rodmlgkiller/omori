import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The water of the GLITCH RIFTS of the sea (rift/SeaWater) out of HEADSPACE's beach's own: OMORI's sea tile as the mod
 * already has it (textures/headspace/90_moving.png's first three cells, drawn 1, 2, 3, 2, a fifth of a second each:
 * headspace/90_moving.json, kind 3), nothing of it repainted. A tile is 2 x 2 blocks: its four quarters, a picture each
 * (block/headspace_sea_&lt;column&gt;&lt;row&gt;.png), drawn by where the block is; and for where it flows the whole tile, sliding
 * down as it goes (block/headspace_sea_flow.png). How see-through it is, the game's (client/SeaWaterClient.TINT).
 * <p>
 * java tools/deepwell/SeaWater.java src/main/resources/assets/omori/textures
 */
public class SeaWater {

    static final int TILE = 32, HALF = 16;
    static final int[] ORDER = {0, 1, 2, 1};

    public static void main(String[] args) throws Exception {
        Path textures = Path.of(args[0]);
        BufferedImage cells = ImageIO.read(textures.resolve("headspace/90_moving.png").toFile());
        for (int qx = 0; qx < 2; qx++) {
            for (int qy = 0; qy < 2; qy++) {
                BufferedImage out = new BufferedImage(HALF, HALF * 3, BufferedImage.TYPE_INT_ARGB);
                for (int f = 0; f < 3; f++) {
                    for (int y = 0; y < HALF; y++) {
                        for (int x = 0; x < HALF; x++) out.setRGB(x, f * HALF + y, pixel(cells, f, qx * HALF + x, qy * HALF + y));
                    }
                }
                write(textures, "headspace_sea_" + qx + qy, out, "{\"animation\": {\"frametime\": 4, \"frames\": [0, 1, 2, 1]}}");
            }
        }
        // Flowing: a pixel down every two ticks, its picture changed every four as the still one's: round again after 32.
        BufferedImage flow = new BufferedImage(TILE, TILE * TILE, BufferedImage.TYPE_INT_ARGB);
        for (int k = 0; k < TILE; k++) {
            for (int y = 0; y < TILE; y++) {
                for (int x = 0; x < TILE; x++) flow.setRGB(x, k * TILE + y, pixel(cells, ORDER[k / 2 % 4], x, Math.floorMod(y - k, TILE)));
            }
        }
        write(textures, "headspace_sea_flow", flow, "{\"animation\": {\"frametime\": 2}}");
    }

    static int pixel(BufferedImage cells, int cell, int x, int y) {
        int argb = cells.getRGB(cell * TILE + x, y);
        if (argb >>> 24 != 255) throw new IllegalStateException("not solid: cell " + cell + " " + x + "," + y);
        return argb;
    }

    static void write(Path textures, String name, BufferedImage image, String meta) throws Exception {
        File file = textures.resolve("block/" + name + ".png").toFile();
        ImageIO.write(image, "png", file);
        Files.writeString(Path.of(file.getPath() + ".mcmeta"), meta + "\n");
        long r = 0, g = 0, b = 0, n = (long) image.getWidth() * image.getHeight();
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getRGB(x, y);
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
        }
        System.out.printf("%s %dx%d, about #%02X%02X%02X%n", name, image.getWidth(), image.getHeight(), r / n, g / n, b / n);
    }
}
