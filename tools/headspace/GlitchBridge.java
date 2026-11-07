import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The glitched bridge at the end of PYREFLY FOREST's train tracks (map 160, headspace/GlitchBridge,
 * client/GlitchBridgeClient): its texture, 64 x 32, in the colours of the tracks drawn on map 160 (its sleepers' browns,
 * its rails' greys, taken from where they run north, x 680 to 695 of its picture):
 * <ul>
 *     <li>0, 0: a sleeper's wood, its grain across (16 x 16);</li>
 *     <li>16, 0: the beams', darker;</li>
 *     <li>32, 0: a rail's steel (its top light);</li>
 *     <li>48, 0: the glitch (its colours, in pixels of 2);</li>
 *     <li>0, 16: the posts' wood, its grain up;</li>
 *     <li>16, 16: the posts', darker.</li>
 * </ul>
 * And DADDY LONG LEGS (OMORI's $DW_NPC_18: 3 x 4 frames of 64 x 96, facing down, left, right, up), copied as it is.
 * <p>
 * Usage: java GlitchBridge.java &lt;omori/src/main/resources/assets/omori&gt; &lt;DW_NPC_18.png&gt;
 */
public class GlitchBridge {

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        BufferedImage map = ImageIO.read(res.resolve("textures/headspace/160.png").toFile());
        // The tracks' colours where they run north (the rails' greys, the sleepers' browns): the most seen of each.
        List<Integer> browns = new ArrayList<>(), greys = new ArrayList<>();
        for (int y = 0; y < 160; y++) {
            for (int x = 680; x < 696; x++) {
                int p = map.getRGB(x, y) & 0xFFFFFF, r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                if (Math.abs(r - g) < 12 && Math.abs(g - b) < 12 && r > 60 && r < 200) {
                    greys.add(p);
                } else if (r > g + 30 && r > b && g < 120) {
                    browns.add(p);
                }
            }
        }
        int dark = darkest(browns, 0x82364B), light = lightest(browns, 0x985C44);
        int steel = darkest(greys, 0x737373), shine = lightest(greys, 0x9E9E9E);
        System.out.printf("browns %06X %06X, greys %06X %06X (%d, %d seen)%n", dark, light, steel, shine, browns.size(), greys.size());

        BufferedImage out = new BufferedImage(64, 32, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(160);
        wood(out, 0, 0, light, dark, random, false);
        wood(out, 16, 0, mix(light, 0x1A1030, 0.45F), mix(dark, 0x1A1030, 0.45F), random, false);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int c = y < 3 ? shine : y > 13 ? mix(steel, 0, 0.3F) : steel;
                out.setRGB(32 + x, y, 0xFF000000 | noise(c, random, 6));
            }
        }
        int[] glitch = {0xFF2B4E, 0x2BF6FF, 0xFFFFFF, 0x000000, 0xF800F8, 0x6C0EFF};
        for (int y = 0; y < 16; y += 2) {
            for (int x = 0; x < 16; x += 2) {
                int c = glitch[random.nextInt(glitch.length)];
                for (int d = 0; d < 4; d++) {
                    out.setRGB(48 + x + d % 2, y + d / 2, 0xFF000000 | c);
                }
            }
        }
        wood(out, 0, 16, light, dark, random, true);
        wood(out, 16, 16, mix(light, 0x1A1030, 0.45F), mix(dark, 0x1A1030, 0.45F), random, true);
        File bridge = res.resolve("textures/headspace/glitch_bridge.png").toFile();
        ImageIO.write(out, "png", bridge);
        System.out.println("wrote " + bridge);

        Path daddy = res.resolve("textures/headspace/daddy_longlegs.png");
        BufferedImage sheet = ImageIO.read(new File(a[1]));
        if (sheet.getWidth() != 192 || sheet.getHeight() != 384) {
            throw new IllegalArgumentException("not DW_NPC_18 (3 x 4 frames of 64 x 96): " + sheet.getWidth() + " x " + sheet.getHeight());
        }
        Files.copy(Path.of(a[1]), daddy, StandardCopyOption.REPLACE_EXISTING);
        System.out.println("wrote " + daddy);
    }

    /** Wood, 16 x 16 at (x0, y0): its grain across (or up), a darker line every few, knots. */
    private static void wood(BufferedImage out, int x0, int y0, int light, int dark, Random random, boolean up) {
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int along = up ? x : y, across = up ? y : x;
                boolean line = along % 5 == 0 || (along * 7 + across / 6) % 11 == 0;
                int c = line ? dark : light;
                if (along == 15 || along == 0) {
                    c = mix(dark, 0, 0.25F);
                }
                out.setRGB(x0 + x, y0 + y, 0xFF000000 | noise(c, random, 8));
            }
        }
        for (int k = 0; k < 2; k++) {
            int kx = 2 + random.nextInt(12), ky = 3 + random.nextInt(10);
            out.setRGB(x0 + kx, y0 + ky, 0xFF000000 | mix(dark, 0, 0.35F));
            out.setRGB(x0 + kx + 1, y0 + ky, 0xFF000000 | dark);
        }
    }

    private static int noise(int c, Random random, int by) {
        int d = random.nextInt(2 * by + 1) - by;
        int r = clamp((c >> 16 & 255) + d), g = clamp((c >> 8 & 255) + d), b = clamp((c & 255) + d);
        return r << 16 | g << 8 | b;
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    private static int brightness(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
    }

    private static int darkest(List<Integer> colours, int otherwise) {
        return colours.stream().min((p, q) -> brightness(p) - brightness(q)).orElse(otherwise);
    }

    private static int lightest(List<Integer> colours, int otherwise) {
        return colours.stream().max((p, q) -> brightness(p) - brightness(q)).orElse(otherwise);
    }
}
