import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The red record of the "now playing" box (client/NowPlaying, "disc": "red"): the black and white one (vinyl_dark) with red
 * where it has black (the user, 2026-12-27, of "Stasis": "su discor sera el disco negro pero con color rojo en vez de negro"):
 * black becomes {@link #RED}, white stays white, the greys between them in between; its see-through pixels as they were.
 *
 * <pre>java tools/RedVinyl.java src/main/resources/assets/omori/textures/gui/now_playing</pre>
 */
public final class RedVinyl {

    private static final int RED = 0xC40E1E;

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        BufferedImage dark = ImageIO.read(new File(dir, "vinyl_dark.png"));
        BufferedImage red = new BufferedImage(dark.getWidth(), dark.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < dark.getHeight(); y++) {
            for (int x = 0; x < dark.getWidth(); x++) {
                int argb = dark.getRGB(x, y);
                double v = (0.299 * (argb >> 16 & 255) + 0.587 * (argb >> 8 & 255) + 0.114 * (argb & 255)) / 255;
                int out = argb & 0xFF000000;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    int from = RED >> shift & 255;
                    out |= (int) Math.round(from + (255 - from) * v) << shift;
                }
                red.setRGB(x, y, out);
            }
        }
        ImageIO.write(red, "png", new File(dir, "vinyl_red.png"));
        System.out.println("vinyl_red.png: " + red.getWidth() + "x" + red.getHeight());
    }
}
