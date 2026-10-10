import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Colours OMORI's white menu icons (white silhouette, grey shading) for "Mari?"'s thrown things: each pixel's
 * shade (light / mid / dark / darkest) picks a colour from its region's ramp; a dark outline round the silhouette.
 * args: itemDir outDir
 */
public class Colorize {

    /** A region's colours, from lightest to darkest, and its outline. */
    record Ramp(int light, int mid, int dark, int darkest) {
        int pick(int lum) {
            return lum > 200 ? light : lum > 120 ? mid : lum > 50 ? dark : darkest;
        }
    }

    interface Rule {
        Ramp at(int x, int y);
    }

    public static void main(String[] a) throws Exception {
        String in = a[0], out = a[1];
        // CANDY: a pink sweet, its wrapper's twisted ends lighter.
        Ramp candyBody = new Ramp(0xFF7EB6, 0xE8559A, 0xB02E6E, 0x6E1440);
        Ramp candyEnds = new Ramp(0xFFD6EA, 0xF7A8CC, 0xD97AA8, 0x8E3A64);
        make(in, out, "candy", (x, y) -> (x >= 21 && y <= 14) || (x <= 13 && y >= 20) ? candyEnds : candyBody, 0x4A0E2C);
        // A JAM jar (LIFE JAM's icon): strawberry jam behind the glass, a golden lid.
        Ramp jam = new Ramp(0xF0506A, 0xC9304A, 0x8E1830, 0x560A1C);
        Ramp lid = new Ramp(0xFFE07A, 0xE8B23C, 0xB07A1E, 0x6E4A10);
        make(in, out, "life_jam", (x, y) -> y <= 11 ? lid : jam, 0x3A0612);
        // ROTTEN MILK: a yellowed carton with green mould, its stink green.
        Ramp stink = new Ramp(0xB8E05A, 0x8CC43C, 0x5E9424, 0x3A6414);
        Ramp carton = new Ramp(0xEDE6B8, 0xCFC58C, 0x7E8A2E, 0x4E5A18);
        make(in, out, "rotten_milk", (x, y) -> y <= 9 || x <= 9 || x >= 25 && y <= 16 ? stink : carton, 0x2E3410);
        // TOFU: a cream block.
        Ramp tofu = new Ramp(0xFAF0D2, 0xE3CF9E, 0xB89A64, 0x7A6038);
        make(in, out, "tofu", (x, y) -> tofu, 0x4A3820);
        // POPCORN: buttery popcorn over a red and white striped bucket.
        Ramp corn = new Ramp(0xFFF6CC, 0xF5D36A, 0xC9952E, 0x8A5E14);
        Ramp red = new Ramp(0xE8414E, 0xC22A38, 0x8A1622, 0x560A12);
        Ramp white = new Ramp(0xFFFFFF, 0xE6E0E0, 0xB4A8A8, 0x6E6060);
        make(in, out, "popcorn", (x, y) -> y <= 13 ? corn : ((x - 10) / 3) % 2 == 0 ? red : white, 0x3A0A0E);
        // CHERRY SODA: a red can, silver rims, a pale label with cherries.
        Ramp can = new Ramp(0xE8505E, 0xC23040, 0x8A1824, 0x560A14);
        Ramp rim = new Ramp(0xEEF0F6, 0xC4C8D4, 0x8C90A0, 0x50546A);
        Ramp label = new Ramp(0xFFE8EE, 0xF7A8BC, 0xD6304A, 0x7A0C20);
        make(in, out, "cherry_soda", (x, y) -> y <= 10 || y >= 28 ? rim : x >= 12 && x <= 24 && y >= 11 && y <= 26 ? label : can, 0x3A0610);
    }

    static void make(String in, String out, String name, Rule rule, int outline) throws Exception {
        BufferedImage s = ImageIO.read(new File(in, name + ".png"));
        int w = s.getWidth(), h = s.getHeight();
        BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = s.getRGB(x, y), al = c >>> 24;
                if (al < 40) {
                    continue;
                }
                int lum = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
                o.setRGB(x, y, 0xFF000000 | rule.at(x, y).pick(lum));
            }
        }
        // The outline: see-through pixels next to the silhouette.
        BufferedImage done = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = o.getRGB(x, y);
                if ((c >>> 24) != 0) {
                    done.setRGB(x, y, c);
                    continue;
                }
                boolean edge = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int nx = x + d[0], ny = y + d[1];
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && (o.getRGB(nx, ny) >>> 24) != 0) edge = true;
                }
                if (edge) done.setRGB(x, y, 0xFF000000 | outline);
            }
        }
        ImageIO.write(done, "png", new File(out, name + ".png"));
    }
}
