import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

/**
 * STRANGER's skin once BASIL's body is his own (the user's skin, 2026-12-27: "con la saturacion bajada a un 10% y
 * oscurecida un 40%", then "oscurece la skin de basil muchisimo mas"): each pixel's colour a tenth as far from its own
 * grey (the eye's weights of red, green and blue), then a fifth as bright. Its see-through kept. From the repository's root:
 * java tools/stranger/SkinArt.java
 */
public class SkinArt {
    static final double SATURATION = 0.10, BRIGHTNESS = 0.20;

    public static void main(String[] args) throws Exception {
        BufferedImage in = ImageIO.read(Path.of("tools/stranger/skin.png").toFile());
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y), r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
                double grey = 0.2126 * r + 0.7152 * g + 0.0722 * b;
                int rr = level(grey, r), gg = level(grey, g), bb = level(grey, b);
                out.setRGB(x, y, c & 0xFF000000 | rr << 16 | gg << 8 | bb);
            }
        }
        ImageIO.write(out, "png", Path.of("src/main/resources/assets/omori/textures/entity/stranger_skin.png").toFile());
    }

    private static int level(double grey, int channel) {
        return (int) Math.round(Math.max(0, Math.min(255, (grey + (channel - grey) * SATURATION) * BRIGHTNESS)));
    }
}
