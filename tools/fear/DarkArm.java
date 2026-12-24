import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * The hand out of the dark that takes OMORI in the overworld (fear/WorldFears, client/WorldFearClient): SOMETHING IN THE
 * DARK's own longest arm, cut out of its drawing (its first frame) and turned upright, its hand up.
 * <p>
 * java tools/fear/DarkArm.java [assets/omori/textures]
 */
public class DarkArm {

    /** A pixel of it; its shoulder's end and its hand's, in the drawing. */
    static final int[] SEED = {60, 205}, SHOULDER = {216, 60}, HAND = {28, 318};

    public static void main(String[] args) throws Exception {
        String dir = args.length > 0 ? args[0] : "src/main/resources/assets/omori/textures";
        BufferedImage sheet = ImageIO.read(new File(dir, "entity/something/in_the_dark.png"));
        int w = sheet.getWidth() / 4, h = sheet.getHeight();
        boolean[][] of = new boolean[w][h];
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(SEED);
        while (!next.isEmpty()) {
            int[] p = next.poll();
            if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h || of[p[0]][p[1]] || (sheet.getRGB(p[0], p[1]) >>> 24) < 40) {
                continue;
            }
            of[p[0]][p[1]] = true;
            for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                next.add(new int[]{p[0] + dx, p[1] + dy});
            }
        }
        // (Up in the picture: from its shoulder to its hand.)
        double ux = HAND[0] - SHOULDER[0], uy = HAND[1] - SHOULDER[1], length = Math.hypot(ux, uy);
        ux /= length;
        uy /= length;
        int tall = (int) length + 26, wide = 96;
        BufferedImage out = new BufferedImage(wide, tall, BufferedImage.TYPE_INT_ARGB);
        int least = wide, most = 0;
        for (int y = 0; y < tall; y++) for (int x = 0; x < wide; x++) {
            double along = tall - 12 - y, side = x - 26; // (Its hand over the middle.)
            int sx = (int) Math.round(SHOULDER[0] + ux * along - uy * side), sy = (int) Math.round(SHOULDER[1] + uy * along + ux * side);
            if (sx >= 0 && sy >= 0 && sx < w && sy < h && of[sx][sy]) {
                out.setRGB(x, y, sheet.getRGB(sx, sy) | 0xFF000000);
                least = Math.min(least, x);
                most = Math.max(most, x);
            }
        }
        ImageIO.write(out, "png", new File(dir, "effect/dark_arm.png"));
        System.out.println(wide + " x " + tall + ", drawn from " + least + " to " + most);
    }
}
