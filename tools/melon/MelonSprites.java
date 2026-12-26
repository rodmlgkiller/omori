import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * OMORI's own drawings of its WATERMELONS, for the mimic's flat melons made solid (client/melon/MelonSprite): out of
 * DW_IMPORTANTOBJ (green: items) and DW_IMPORTANTOBJ_2 (blue: CHARMS), character 3, the middle frame: whole (its first
 * row) and broken open (its third), each cut to what is drawn.
 *
 * Usage: java tools/melon/MelonSprites.java <folder with the two sheets> src/main/resources
 */
public class MelonSprites {
    public static void main(String[] args) throws Exception {
        Path from = Path.of(args[0]), to = Path.of(args[1]).resolve("assets/omori/textures/entity/melon");
        Files.createDirectories(to);
        String[][] sheets = {{"DW_IMPORTANTOBJ.png", "melon"}, {"DW_IMPORTANTOBJ_2.png", "charm"}};
        for (String[] sheet : sheets) {
            BufferedImage all = ImageIO.read(from.resolve(sheet[0]).toFile());
            for (int row : new int[]{0, 2}) {
                BufferedImage cell = all.getSubimage(3 * 96 + 32, row * 32, 32, 32);
                int x0 = 32, y0 = 32, x1 = 0, y1 = 0;
                for (int y = 0; y < 32; y++) {
                    for (int x = 0; x < 32; x++) {
                        if ((cell.getRGB(x, y) >>> 24) >= 128) {
                            x0 = Math.min(x0, x);
                            y0 = Math.min(y0, y);
                            x1 = Math.max(x1, x + 1);
                            y1 = Math.max(y1, y + 1);
                        }
                    }
                }
                BufferedImage out = new BufferedImage(x1 - x0, y1 - y0, BufferedImage.TYPE_INT_ARGB);
                for (int y = y0; y < y1; y++) {
                    for (int x = x0; x < x1; x++) {
                        out.setRGB(x - x0, y - y0, cell.getRGB(x, y));
                    }
                }
                String name = sheet[1] + (row == 0 ? "" : "_broken");
                ImageIO.write(out, "png", to.resolve(name + ".png").toFile());
                System.out.println(name + ": " + out.getWidth() + "x" + out.getHeight());
            }
        }
    }
}
