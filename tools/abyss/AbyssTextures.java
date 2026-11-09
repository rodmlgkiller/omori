import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.util.Random;

/**
 * THE ABYSS's blocks' pictures, drawn here (pixel art after OMORI's ABYSS maps' look, none of OMORI's own pictures):
 * <ul>
 * <li>abyss_floor.png: its floor, light, a few specks and seams (tinted by how deep its floor is: AbyssClient);</li>
 * <li>abyss_rock.png: its islands' sides, the maps' dark purple bumps (tinted the same way);</li>
 * <li>abyss_ladder.png: its ladders' dark pink;</li>
 * <li>abyss_static.png (+ .mcmeta, 8 frames): ABBI's lair's walls, grey static flickering;</li>
 * <li>abyss_whirlpool.png (+ .mcmeta, 8 frames of 48 x 48: three blocks by three): LOWER 4's dark whirlpools turning;</li>
 * <li>abyss_black.png: the lair's floor.</li>
 * </ul>
 * java AbyssTextures.java BLOCK_TEXTURES_DIR(assets/omori/textures/block)
 */
public class AbyssTextures {

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        ImageIO.write(floor(), "png", new File(out, "abyss_floor.png"));
        ImageIO.write(rock(), "png", new File(out, "abyss_rock.png"));
        ImageIO.write(ladder(), "png", new File(out, "abyss_ladder.png"));
        ImageIO.write(staticWall(), "png", new File(out, "abyss_static.png"));
        meta(new File(out, "abyss_static.png.mcmeta"), 2, false);
        ImageIO.write(whirlpool(), "png", new File(out, "abyss_whirlpool.png"));
        meta(new File(out, "abyss_whirlpool.png.mcmeta"), 3, true);
        BufferedImage black = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(7);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int v = 6 + r.nextInt(6);
                black.setRGB(x, y, 0xFF000000 | v << 16 | v << 8 | (v + 2));
            }
        }
        ImageIO.write(black, "png", new File(out, "abyss_black.png"));
        System.out.println("abyss floor, rock, ladder, static, whirlpool, black");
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
    static BufferedImage rock() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                img.setRGB(x, y, rgb(52, 40, 92));
            }
        }
        // Bumps in staggered rows (as hexagons): centres every 8 px, rows every 5 px, offset by half.
        for (int row = -1; row < 5; row++) {
            for (int col = -1; col < 3; col++) {
                int cx = col * 8 + (row % 2 == 0 ? 4 : 0), cy = row * 5 + 2;
                for (int y = cy - 3; y <= cy + 3; y++) {
                    for (int x = cx - 4; x <= cx + 4; x++) {
                        double d = Math.pow((x - cx) / 3.6, 2) + Math.pow((y - cy) / 2.6, 2);
                        if (d > 1) {
                            continue;
                        }
                        int px = Math.floorMod(x, 16), py = Math.floorMod(y, 16);
                        int shade = y < cy ? 132 : y == cy ? 112 : 92;
                        if (d > 0.72) {
                            shade = 70;
                        }
                        img.setRGB(px, py, rgb(shade - 20, shade - 34, shade + 28));
                    }
                }
            }
        }
        return img;
    }

    /** Two rails and four rungs, OMORI's ladder pink, outlined darker; see-through between. */
    static BufferedImage ladder() {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int rail = rgb(196, 38, 128), light = rgb(236, 92, 170), dark = rgb(108, 10, 70);
        for (int y = 0; y < 16; y++) {
            for (int x : new int[]{2, 3, 12, 13}) {
                img.setRGB(x, y, x == 2 || x == 12 ? light : rail);
            }
            img.setRGB(1, y, dark);
            img.setRGB(4, y, dark);
            img.setRGB(11, y, dark);
            img.setRGB(14, y, dark);
        }
        for (int ry : new int[]{1, 5, 9, 13}) {
            for (int x = 4; x <= 11; x++) {
                img.setRGB(x, ry, light);
                img.setRGB(x, ry + 1, rail);
                img.setRGB(x, ry + 2, dark);
            }
        }
        return img;
    }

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

    /**
     * A dark whirlpool over three blocks by three (8 frames of 48 x 48 stacked: a turn of it): rings of purple going round
     * in a spiral down into black, its rim lighter; the floor round it (outside its circle) is the floor's own, kept dark.
     */
    static BufferedImage whirlpool() {
        int s = 48, frames = 8;
        BufferedImage img = new BufferedImage(s, s * frames, BufferedImage.TYPE_INT_ARGB);
        double c = (s - 1) / 2.0;
        for (int f = 0; f < frames; f++) {
            double turn = f * Math.PI * 2 / frames;
            for (int y = 0; y < s; y++) {
                for (int x = 0; x < s; x++) {
                    double dx = x - c, dy = y - c, d = Math.sqrt(dx * dx + dy * dy) / c;
                    int colour;
                    if (d > 1) {
                        colour = rgb(30, 22, 58);
                    } else {
                        double angle = Math.atan2(dy, dx);
                        double spiral = Math.sin(angle * 3 + d * 11 - turn * 3);
                        double depth = 1 - d;
                        int base = (int) (24 + 60 * d);
                        if (spiral > 0.35) {
                            base += 46 * d + 10;
                        }
                        if (d > 0.9) {
                            base = 120;
                        }
                        int rr = (int) (base * 0.7), gg = (int) (base * 0.42), bb = (int) (base * 1.25);
                        if (depth > 0.8) {
                            rr = gg = bb = 4;
                        }
                        colour = rgb(rr, gg, bb);
                    }
                    img.setRGB(x, f * s + y, colour);
                }
            }
        }
        return img;
    }
}
