import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The fear arenas' blocks' textures (textures/block/fear_*.png), cut from OMORI's FEAR OF HEIGHTS hallucination (map
 * 322, its tiles drawn whole by tools/headspace/Hs: the debug "flat322.png", 32 px a tile): the deep blue wallpaper with
 * its leaves, the stairs' steps, the house's floor; the black cords hanging over the wallpaper, alone (their black
 * pixels, put in the middle of the tile); and the black of the dark.
 * args: flat322.png outDir
 */
public class FearTiles {
    static final int T = 32;

    public static void main(String[] a) throws Exception {
        BufferedImage map = ImageIO.read(new File(a[0]));
        File out = new File(a[1]);
        write(tile(map, 128, 1600), out, "fear_wallpaper");
        write(tile(map, 320, 1600), out, "fear_stairs");
        write(tile(map, 288, 256), out, "fear_floor");
        write(cord(tile(map, 160, 1600)), out, "fear_cord");
        BufferedImage dark = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) dark.setRGB(x, y, 0xFF000000 | ((x * 7 + y * 13) % 29 == 0 ? 0x020410 : 0));
        write(dark, out, "fear_dark");
    }

    static BufferedImage tile(BufferedImage map, int x0, int y0) {
        BufferedImage t = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) t.setRGB(x, y, map.getRGB(x0 + x, y0 + y) | 0xFF000000);
        return t;
    }

    /** The cord: the tile's near-black pixels only, moved to the middle. */
    static BufferedImage cord(BufferedImage t) {
        int sum = 0, n = 0;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (dark(t.getRGB(x, y))) { sum += x; n++; }
        int shift = n == 0 ? 0 : T / 2 - Math.round(sum / (float) n);
        BufferedImage c = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if (dark(t.getRGB(x, y)) && x + shift >= 0 && x + shift < T) c.setRGB(x + shift, y, 0xFF000000);
        }
        return c;
    }

    static boolean dark(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) < 30;
    }

    static void write(BufferedImage img, File dir, String name) throws Exception {
        ImageIO.write(img, "png", new File(dir, name + ".png"));
        System.out.println(name);
    }
}
