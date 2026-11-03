import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Set;

/**
 * What is left of a tree on the ground (the bottom of its canopy, a piece of its trunk, where Hs stood it up without
 * them) painted out: in each box given (map pixels), every pixel that isn't PYREFLY FOREST's ground (its dark, teal,
 * their band, its pink path and that path's edge) takes the colour of the nearest one that is.
 * <p>
 * Usage: java Remnants.java &lt;omori/src/main/resources/assets/omori&gt; &lt;map&gt; x0,y0,x1,y1...
 */
public class Remnants {

    static final Set<Integer> GROUND = Set.of(0xFF0F78AF, 0xFF0C9CBD, 0xFF0E83B3, 0xFF0D8CB7, 0xFFCF9CB8, 0xFFC995B1, 0xFFC793AF);

    public static void main(String[] a) throws Exception {
        Path file = Path.of(a[0]).resolve("textures/headspace/" + a[1] + ".png");
        BufferedImage img = ImageIO.read(file.toFile());
        int w = img.getWidth(), h = img.getHeight(), painted = 0;
        for (int i = 2; i < a.length; i++) {
            String[] b = a[i].split(",");
            int x0 = Integer.parseInt(b[0]), y0 = Integer.parseInt(b[1]), x1 = Integer.parseInt(b[2]), y1 = Integer.parseInt(b[3]);
            // From every ground pixel of the box (and its rim) outwards, each remnant pixel once, the nearest first.
            int bw = x1 - x0 + 3, bh = y1 - y0 + 3;
            int[] colour = new int[bw * bh];
            boolean[] done = new boolean[bw * bh];
            ArrayDeque<Integer> q = new ArrayDeque<>();
            for (int y = 0; y < bh; y++) for (int x = 0; x < bw; x++) {
                int px = x0 - 1 + x, py = y0 - 1 + y;
                if (px < 0 || py < 0 || px >= w || py >= h) continue;
                int c = img.getRGB(px, py);
                boolean rim = x == 0 || y == 0 || x == bw - 1 || y == bh - 1;
                if (GROUND.contains(c) || rim) {
                    colour[y * bw + x] = c;
                    done[y * bw + x] = true;
                    if (GROUND.contains(c)) q.add(y * bw + x);
                }
            }
            while (!q.isEmpty()) {
                int c = q.poll(), x = c % bw, y = c / bw;
                int[][] nb = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
                for (int[] n : nb) {
                    if (n[0] < 0 || n[1] < 0 || n[0] >= bw || n[1] >= bh || done[n[1] * bw + n[0]]) continue;
                    done[n[1] * bw + n[0]] = true;
                    colour[n[1] * bw + n[0]] = colour[c];
                    img.setRGB(x0 - 1 + n[0], y0 - 1 + n[1], colour[c]);
                    painted++;
                    q.add(n[1] * bw + n[0]);
                }
            }
        }
        ImageIO.write(img, "png", file.toFile());
        System.out.printf("map %s: %d px of trees' remnants painted out%n", a[1], painted);
    }
}
