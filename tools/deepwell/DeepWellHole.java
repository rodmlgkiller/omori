import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The hole the KEYS leave, as a block's top over three blocks by three (deepwell/DeepWellBlocks.HOLE): the DEEP WELL's sand
 * (textures/block/deep_well_sand.png) tiled three by three, the biggest of OMORI's key holes (BS_Objects', as cut into the
 * DEEP WELL's atlas: textures/deepwell/decor.png's "key_hole") laid over all of it, stretched to the square as it was drawn
 * lying on the floor before (its see-through edges darkening the sand under them). 48 x 48: each block its sixteenth.
 * java DeepWellHole.java RESOURCES_DIR(src/main/resources)
 */
public class DeepWellHole {

    public static void main(String[] a) throws Exception {
        File res = new File(a[0], "assets/omori");
        BufferedImage sand = ImageIO.read(new File(res, "textures/block/deep_well_sand.png"));
        BufferedImage atlas = ImageIO.read(new File(res, "textures/deepwell/decor.png"));
        String json = new String(java.nio.file.Files.readAllBytes(new File(res, "deepwell/decor.json").toPath()));
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"key_hole\"\\s*:\\s*\\[\\[(\\d+),\\s*(\\d+),\\s*(\\d+),\\s*(\\d+)\\]").matcher(json);
        if (!m.find()) {
            throw new IllegalStateException("no key_hole in decor.json");
        }
        int hx = Integer.parseInt(m.group(1)), hy = Integer.parseInt(m.group(2)), hw = Integer.parseInt(m.group(3)), hh = Integer.parseInt(m.group(4));
        int size = 48;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int base = sand.getRGB(x % sand.getWidth(), y % sand.getHeight()) | 0xFF000000;
                int over = atlas.getRGB(hx + x * hw / size, hy + y * hh / size);
                out.setRGB(x, y, over(base, over));
            }
        }
        ImageIO.write(out, "png", new File(res, "textures/block/deep_well_hole.png"));
        System.out.println("deep_well_hole.png from key_hole " + hw + "x" + hh);
    }

    /** {@code top} over {@code under} (opaque). */
    static int over(int under, int top) {
        int a = top >>> 24;
        if (a == 0) {
            return under;
        }
        int r = ((top >> 16) & 255) * a / 255 + ((under >> 16) & 255) * (255 - a) / 255;
        int g = ((top >> 8) & 255) * a / 255 + ((under >> 8) & 255) * (255 - a) / 255;
        int b = (top & 255) * a / 255 + (under & 255) * (255 - a) / 255;
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
