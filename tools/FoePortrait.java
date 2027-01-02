import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The little pictures of OMORI's enemies in the screen of their settings (assets/omori/textures/gui/foes, 64x64): one of those the
 * test section foes.portraits writes (run-test/portraits, each enemy as the game draws it, on nothing), cut to what is drawn in
 * it and made to fit, {@code room} pixels left round it.
 * <pre>java tools/FoePortrait.java 64 1 src/main/resources/assets/omori/textures/gui/foes/kel.png run-test/portraits/kel.png [x y w h]</pre>
 * (x y w h: only that part of it.)
 */
public class FoePortrait {

    public static void main(String[] args) throws Exception {
        int size = Integer.parseInt(args[0]), room = Integer.parseInt(args[1]);
        BufferedImage in = ImageIO.read(new File(args[3]));
        int left = 0, top = 0, wide = in.getWidth(), high = in.getHeight();
        if (args.length > 7) {
            left = Integer.parseInt(args[4]);
            top = Integer.parseInt(args[5]);
            wide = Integer.parseInt(args[6]);
            high = Integer.parseInt(args[7]);
        }
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = -1, y1 = -1;
        for (int y = top; y < top + high; y++) {
            for (int x = left; x < left + wide; x++) {
                if ((in.getRGB(x, y) >>> 24) > 24) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 < 0) {
            throw new IllegalStateException("nothing drawn in " + args[3]);
        }
        double w = x1 - x0 + 1, h = y1 - y0 + 1, step = Math.max(w, h) / (size - 2.0 * room);
        double fromX = x0 + w / 2 - size / 2.0 * step, fromY = y0 + h / 2 - size / 2.0 * step;
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        int samples = Math.max(1, (int) Math.ceil(step * 2));
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double r = 0, g = 0, b = 0, alpha = 0;
                for (int j = 0; j < samples; j++) {
                    for (int i = 0; i < samples; i++) {
                        int px = (int) Math.floor(fromX + (x + (i + 0.5) / samples) * step), py = (int) Math.floor(fromY + (y + (j + 0.5) / samples) * step);
                        if (px < x0 || py < y0 || px > x1 || py > y1) {
                            continue;
                        }
                        int color = in.getRGB(px, py);
                        double a = (color >>> 24) / 255.0;
                        r += (color >> 16 & 255) * a;
                        g += (color >> 8 & 255) * a;
                        b += (color & 255) * a;
                        alpha += a;
                    }
                }
                if (alpha > 0) {
                    int a = (int) Math.round(255 * alpha / (samples * samples));
                    out.setRGB(x, y, a << 24 | (int) Math.round(r / alpha) << 16 | (int) Math.round(g / alpha) << 8 | (int) Math.round(b / alpha));
                }
            }
        }
        ImageIO.write(out, "png", new File(args[2]));
    }
}
