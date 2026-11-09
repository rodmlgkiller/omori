import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.util.Random;

/**
 * THE ABYSS's blocks' pictures drawn here (its rock, ladders, whirlpools are OMORI's own: tools/abyss/AbyssOriginals):
 * <ul>
 * <li>abyss_floor.png: its floor, light, a few specks and seams (tinted by how deep its floor is: AbyssClient);</li>
 * <li>abyss_static.png (+ .mcmeta, 8 frames): ABBI's lair's walls and roof, grey static flickering;</li>
 * <li>abyss_black.png: the lair's floor, its ladder's shaft.</li>
 * </ul>
 * java AbyssTextures.java BLOCK_TEXTURES_DIR(assets/omori/textures/block)
 */
public class AbyssTextures {

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        ImageIO.write(floor(), "png", new File(out, "abyss_floor.png"));
        ImageIO.write(staticWall(), "png", new File(out, "abyss_static.png"));
        meta(new File(out, "abyss_static.png.mcmeta"), 2, false);
        BufferedImage black = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(7);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = 6 + r.nextInt(6);
                black.setRGB(x, y, 0xFF000000 | v << 16 | v << 8 | (v + 2));
            }
        }
        ImageIO.write(black, "png", new File(out, "abyss_black.png"));
        System.out.println("abyss floor, static, black");
    }

    static void meta(File f, int frametime, boolean interpolate) throws Exception {
        try (FileWriter w = new FileWriter(f)) {
            w.write("{\n  \"animation\": {\n    \"frametime\": " + frametime + (interpolate ? ",\n    \"interpolate\": false" : "") + "\n  }\n}\n");
        }
    }

    static int grey(int v) {
        v = Math.max(0, Math.min(255, v));
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | Math.max(0, Math.min(255, r)) << 16 | Math.max(0, Math.min(255, g)) << 8 | Math.max(0, Math.min(255, b));
    }

    /** Light (tinted blue later), a faint grain, a few darker specks, a seam along two sides (tiles meeting). */
    static BufferedImage floor() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(11);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = 228 + r.nextInt(14);
                img.setRGB(x, y, rgb(v - 8, v - 4, v));
            }
        }
        int[][] specks = {{3, 4}, {11, 2}, {7, 10}, {13, 12}, {2, 13}, {9, 6}};
        for (int[] s : specks) {
            img.setRGB(s[0], s[1], rgb(150, 156, 178));
            if (r.nextBoolean()) {
                img.setRGB(s[0] + 1, s[1], rgb(184, 190, 208));
            }
        }
        for (int i = 0; i < 16; i++) {
            img.setRGB(i, 15, rgb(196, 200, 220));
            img.setRGB(15, i, rgb(204, 208, 226));
        }
        return img;
    }

    /** The maps' rocky edges: rounded bumps, each lit on top, dark between (tinted the floor's way, darker). */
    /** Grey static (8 frames of 32 x 32 stacked), blotchy as OMORI's: noise over a slow, darker cloud. */
    static BufferedImage staticWall() {
        int s = 32, frames = 8;
        BufferedImage img = new BufferedImage(s, s * frames, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(23);
        double[][] cloud = new double[s][s];
        for (int y = 0; y < s; y++) {
            for (int x = 0; x < s; x++) {
                cloud[y][x] = 0.5 + 0.25 * Math.sin(x * 0.39 + y * 0.21) * Math.cos(y * 0.33 - x * 0.12);
            }
        }
        for (int f = 0; f < frames; f++) {
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    double n = r.nextDouble();
                    int v = n < 0.16 ? 52 : n > 0.9 ? 212 : (int) (96 + 96 * cloud[(y + f * 3) % s][x] * n);
                    img.setRGB(x, f * s + y, grey(v));
                }
            }
        }
        return img;
    }
}
