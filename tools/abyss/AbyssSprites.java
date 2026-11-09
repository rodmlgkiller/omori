import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * THE ABYSS's bits drawn here (the rest is OMORI's own: tools/abyss/AbyssOriginals):
 * <ul>
 * <li>textures/abyss/light_beam.png, light_spot.png: a ray of light across (bright in its middle, nothing at its edges) and where
 * it falls (round), white on black, added to what is behind them (client/AbyssClient: OMORI has no such ray);</li>
 * <li>textures/mob_effect/vulnerable.png: VULNERABLE's icon, a red heart split down the middle (ABBI's TENTACLES' WEAKEN).</li>
 * </ul>
 * java AbyssSprites.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class AbyssSprites {

    static final int CLEAR = 0, OUTLINE = 0xFF4A2BC8;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        File abyss = new File(assets, "textures/abyss");
        abyss.mkdirs();
        ImageIO.write(vulnerable(), "png", new File(assets, "textures/mob_effect/vulnerable.png"));
        BufferedImage beam = new BufferedImage(32, 8, BufferedImage.TYPE_INT_ARGB), spot = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 32; x++) {
                double across = Math.abs((x + 0.5) / 16 - 1);
                int v = (int) Math.round(255 * Math.pow(Math.max(0, 1 - Math.pow(across, 1.6)), 1.5));
                beam.setRGB(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                double r = Math.hypot((x + 0.5) / 16 - 1, (y + 0.5) / 16 - 1);
                int v = (int) Math.round(255 * Math.pow(Math.max(0, 1 - r), 1.8));
                spot.setRGB(x, y, 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
        ImageIO.write(beam, "png", new File(abyss, "light_beam.png"));
        ImageIO.write(spot, "png", new File(abyss, "light_spot.png"));
        System.out.println("vulnerable, light");
    }

    // ---------------------------------------------------------------- drawing bits

    static void paste(BufferedImage to, BufferedImage from, int x, int y) {
        for (int j = 0; j < from.getHeight(); j++) {
            for (int i = 0; i < from.getWidth(); i++) {
                to.setRGB(x + i, y + j, from.getRGB(i, j));
            }
        }
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static void rect(BufferedImage img, int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                set(img, x, y, c);
            }
        }
    }

    static void ellipse(BufferedImage img, double cx, double cy, double rx, double ry, int c) {
        for (int y = (int) (cy - ry) - 1; y <= cy + ry + 1; y++) {
            for (int x = (int) (cx - rx) - 1; x <= cx + rx + 1; x++) {
                double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                if (dx * dx + dy * dy <= 1) {
                    set(img, x, y, c);
                }
            }
        }
    }

    static void set(BufferedImage img, int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
            img.setRGB(x, y, c);
        }
    }

    static int get(BufferedImage img, int x, int y) {
        return x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() ? img.getRGB(x, y) : 0;
    }

    /** Every clear pixel next to a drawn one (not diagonally): the outline's colour. */
    static void outline(BufferedImage img, int colour) {
        BufferedImage copy = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        paste(copy, img, 0, 0);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((copy.getRGB(x, y) >>> 24) != 0) {
                    continue;
                }
                if ((get(copy, x - 1, y) >>> 24) != 0 || (get(copy, x + 1, y) >>> 24) != 0 || (get(copy, x, y - 1) >>> 24) != 0
                        || (get(copy, x, y + 1) >>> 24) != 0) {
                    img.setRGB(x, y, colour);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the HITCHHIKER


    static BufferedImage vulnerable() {
        BufferedImage img = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        int red = rgb(226, 40, 70), dark = rgb(150, 16, 44), shine = rgb(255, 160, 176);
        ellipse(img, 6, 6.5, 3.8, 3.6, red);
        ellipse(img, 12, 6.5, 3.8, 3.6, red);
        for (int y = 7; y <= 15; y++) {
            int half = (int) Math.round((15 - y) * 0.95);
            rect(img, 9 - half, y, 8 + half, y, red);
        }
        rect(img, 4, 5, 5, 6, shine);
        int x = 9;
        for (int y = 3; y <= 15; y++) {
            x += y % 3 == 0 ? 1 : y % 3 == 1 ? -1 : 0;
            set(img, x, y, CLEAR);
            set(img, x - 1, y, dark);
        }
        outline(img, OUTLINE);
        return img;
    }
}
