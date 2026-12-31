import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The coloured records of the "now playing" box (client/NowPlaying): the black and white one (vinyl_dark) with a colour
 * where it has black: black becomes the colour, white stays white, the greys between them in between; its see-through
 * pixels as they were.
 * <ul>
 * <li>Red ("disc": "red"), a remix's (the user, 2026-12-27, of "Stasis": "su discor sera el disco negro pero con color rojo
 * en vez de negro").
 * <li>Purple ("disc": "purple"), the user's own songs' (2026-12-31, of "Duelo" and "Dominium": "estos ponlos en un disco
 * color morado ya que no son un remix de ninguna cancion existente").
 * </ul>
 *
 * <pre>java tools/ColorVinyl.java src/main/resources/assets/omori/textures/gui/now_playing</pre>
 */
public final class ColorVinyl {

    private static final int RED = 0xC40E1E, PURPLE = 0x7A1FC0;

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0]);
        BufferedImage dark = ImageIO.read(new File(dir, "vinyl_dark.png"));
        write(dark, RED, new File(dir, "vinyl_red.png"));
        write(dark, PURPLE, new File(dir, "vinyl_purple.png"));
    }

    private static void write(BufferedImage dark, int color, File to) throws Exception {
        BufferedImage out = new BufferedImage(dark.getWidth(), dark.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < dark.getHeight(); y++) {
            for (int x = 0; x < dark.getWidth(); x++) {
                int argb = dark.getRGB(x, y);
                double v = (0.299 * (argb >> 16 & 255) + 0.587 * (argb >> 8 & 255) + 0.114 * (argb & 255)) / 255;
                int pixel = argb & 0xFF000000;
                for (int shift = 16; shift >= 0; shift -= 8) {
                    int from = color >> shift & 255;
                    pixel |= (int) Math.round(from + (255 - from) * v) << shift;
                }
                out.setRGB(x, y, pixel);
            }
        }
        ImageIO.write(out, "png", to);
        System.out.println(to.getName() + ": " + out.getWidth() + "x" + out.getHeight());
    }
}
