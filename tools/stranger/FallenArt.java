import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

/**
 * BASIL fallen from the church's wall: the user's own picture (tools/stranger/fallen.png, 2026-12-27: "el sprite de
 * basil al caer debe ser este"), drawn at twice its size; here at its own (32 x 32), moved down till its feet are on
 * the frame's bottom row (it stands on the floor). Not a pixel of it changed. From the repository's root:
 * java tools/stranger/FallenArt.java
 */
public class FallenArt {
    public static void main(String[] args) throws Exception {
        BufferedImage in = ImageIO.read(Path.of("tools/stranger/fallen.png").toFile());
        int w = in.getWidth() / 2, h = in.getHeight() / 2, lowest = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if ((in.getRGB(2 * x, 2 * y) >>> 24) > 0) {
                    lowest = y;
                }
            }
        }
        int down = h - 1 - lowest;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y + down < h; y++) {
            for (int x = 0; x < w; x++) {
                out.setRGB(x, y + down, in.getRGB(2 * x, 2 * y));
            }
        }
        ImageIO.write(out, "png", Path.of("src/main/resources/assets/omori/textures/blackspace/characters/bs_basil_fallen.png").toFile());
        System.out.println(w + " x " + h + ", " + down + " down");
    }
}
