import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The DEEP WELL's other pictures (client/DeepWellClient), from OMORI's (OmoriSource, downloaded with the user's leave):
 * its view all round (img/pictures/view_deepwell.png: three times round, made 2048 wide), its light on the floor
 * (img/tilesets/DW_Underwater_Anim.png: 6 frames of 64 x 64, as is), and a bubble (8 x 8, OMORI's bubbles' ring and shine).
 * <p>
 * java DeepWellPictures.java SHEETS_DIR TEXTURES_DIR(assets/omori/textures/deepwell)
 */
public class DeepWellPictures {

    public static void main(String[] a) throws Exception {
        File in = new File(a[0]), out = new File(a[1]);
        out.mkdirs();
        // (It is the same three times round: one of them, 1024 wide, drawn three times round. Its own ends don't meet, so
        // its start is faded in from what comes before its end: round and round with no seam.)
        BufferedImage view = ImageIO.read(new File(in, "view_deepwell.png"));
        int period = view.getWidth() / 3, fade = 72, round = period - fade, tall = view.getHeight();
        BufferedImage once = new BufferedImage(round, tall, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < tall; y++) {
            for (int x = 0; x < round; x++) {
                once.setRGB(x, y, x < fade ? mix(view.getRGB(x + round, y), view.getRGB(x, y), (x + 0.5F) / fade) : view.getRGB(x, y));
            }
        }
        int w = 1024, h = Math.round(tall * (float) w / round);
        BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = small.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(once, 0, 0, w, h, null);
        g.dispose();
        // Above it and below it, a band fading into its top's and its bottom's colour all round (the lids over and under
        // the view are those colours: client/DeepWellClient's TOP and BOTTOM).
        int band = BAND, top = average(small, 0, 8), bottom = average(small, h - 8, h);
        BufferedImage banded = new BufferedImage(w, h + 2 * band, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < band; y++) {
                float t = (y + 0.5F) / band;
                banded.setRGB(x, y, mix(top, small.getRGB(x, 0), t * t * (3 - 2 * t)));
                banded.setRGB(x, h + 2 * band - 1 - y, mix(bottom, small.getRGB(x, h - 1), t * t * (3 - 2 * t)));
            }
            for (int y = 0; y < h; y++) {
                banded.setRGB(x, band + y, small.getRGB(x, y));
            }
        }
        ImageIO.write(banded, "png", new File(out, "view.png"));
        System.out.printf("view %dx%d (picture %d high, bands %d); top 0x%06X, bottom 0x%06X%n", w, h + 2 * band, h, band, top & 0xFFFFFF, bottom & 0xFFFFFF);
        // (Its light added over the floor: nothing where it is see-through, and as much as it shows where it shows.)
        BufferedImage caustics = ImageIO.read(new File(in, "DW_Underwater_Anim.png"));
        BufferedImage added = new BufferedImage(caustics.getWidth(), caustics.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < caustics.getHeight(); y++) {
            for (int x = 0; x < caustics.getWidth(); x++) {
                int c = caustics.getRGB(x, y), al = c >>> 24;
                int r = (c >> 16 & 255) * al / 255, gr = (c >> 8 & 255) * al / 255, b = (c & 255) * al / 255;
                added.setRGB(x, y, 0xFF000000 | r << 16 | gr << 8 | b);
            }
        }
        ImageIO.write(added, "png", new File(out, "caustics.png"));
        // A bubble: a light blue ring, its top left shine.
        BufferedImage bubble = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        int ring = 0xFF9FE8FF, shine = 0xFFFFFFFF, inside = 0x4080D8FF;
        String[] rows = {"..rrrr..", ".r....r.", "r.ss...r", "r.s....r", "r......r", "r......r", ".r....r.", "..rrrr.."};
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                char c = rows[y].charAt(x);
                boolean in2 = x > 0 && x < 7 && y > 0 && y < 7 && !(x == 1 && (y == 1 || y == 6)) && !(x == 6 && (y == 1 || y == 6));
                bubble.setRGB(x, y, c == 'r' ? ring : c == 's' ? shine : in2 ? inside : 0);
            }
        }
        ImageIO.write(bubble, "png", new File(out, "bubble.png"));
    }

    /** The bands over and under the view (pixels). */
    static final int BAND = 160;

    /** From c (t 0) to d (t 1). */
    static int mix(int c, int d, float t) {
        int r = Math.round((c >> 16 & 255) * (1 - t) + (d >> 16 & 255) * t);
        int g = Math.round((c >> 8 & 255) * (1 - t) + (d >> 8 & 255) * t);
        int b = Math.round((c & 255) * (1 - t) + (d & 255) * t);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** The average colour of rows y0..y1 (not y1). */
    static int average(BufferedImage image, int y0, int y1) {
        long r = 0, g = 0, b = 0, n = 0;
        for (int y = y0; y < y1; y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getRGB(x, y);
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
                n++;
            }
        }
        return 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }
}
