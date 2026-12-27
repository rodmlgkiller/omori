import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;

/**
 * STRANGER's skin once BASIL's body is his own (the user's skin, 2026-12-27: "con la saturacion bajada a un 10% y
 * oscurecida un 40%", then "oscurece la skin de basil muchisimo mas"): each pixel's colour a tenth as far from its own
 * grey (the eye's weights of red, green and blue), then a fifth as bright. Its see-through kept. Then its eyes bright
 * red ("ponle los ojos rojos brillantes al stranger jugador"), two rows high as his fallen sprite's: in the skin, and in
 * the texture they glow with (client/StrangerEyes: nothing but them, lit whatever the light round them).
 * From the repository's root: java tools/stranger/SkinArt.java
 */
public class SkinArt {
    static final double SATURATION = 0.10, BRIGHTNESS = 0.20;
    /** Its eyes, on its face's front (x, y of its 8 x 8 from its top left, as one facing it sees them). */
    static final int[][] EYES = {{2, 4}, {2, 5}, {5, 4}, {5, 5}};
    static final int RED = 0xFFFF1A1A;
    /** Where the face's front is on a skin (its first layer). */
    static final int FACE_U = 8, FACE_V = 8;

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
        BufferedImage glow = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int[] eye : EYES) {
            out.setRGB(FACE_U + eye[0], FACE_V + eye[1], RED);
            glow.setRGB(FACE_U + eye[0], FACE_V + eye[1], RED);
        }
        ImageIO.write(out, "png", Path.of("src/main/resources/assets/omori/textures/entity/stranger_skin.png").toFile());
        ImageIO.write(glow, "png", Path.of("src/main/resources/assets/omori/textures/entity/stranger_eyes.png").toFile());
    }

    private static int level(double grey, int channel) {
        return (int) Math.round(Math.max(0, Math.min(255, (grey + (channel - grey) * SATURATION) * BRIGHTNESS)));
    }
}
