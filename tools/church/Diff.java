import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The 32 px tiles in which two pictures of one size differ, with how many pixels: Diff <a.png> <b.png>
 * (java tools/church/Diff.java a.png b.png). After a change to a generator: its pictures before and after (Tops's, the
 * coverage's, Look's from one place), to see that it changed what it was meant to and nothing else.
 */
public class Diff {
    public static void main(String[] a) throws Exception {
        BufferedImage p = ImageIO.read(new File(a[0])), q = ImageIO.read(new File(a[1]));
        if (p.getWidth() != q.getWidth() || p.getHeight() != q.getHeight()) {
            System.out.println("not of one size: " + p.getWidth() + " x " + p.getHeight() + ", " + q.getWidth() + " x " + q.getHeight());
            return;
        }
        int tiles = 0, all = 0;
        StringBuilder sb = new StringBuilder();
        for (int ty = 0; ty * 32 < p.getHeight(); ty++) {
            for (int tx = 0; tx * 32 < p.getWidth(); tx++) {
                int n = 0;
                for (int j = ty * 32; j < Math.min(p.getHeight(), ty * 32 + 32); j++) {
                    for (int i = tx * 32; i < Math.min(p.getWidth(), tx * 32 + 32); i++) {
                        if (p.getRGB(i, j) != q.getRGB(i, j)) {
                            n++;
                        }
                    }
                }
                if (n > 0) {
                    tiles++;
                    all += n;
                    sb.append(tx).append(',').append(ty).append(':').append(n).append(tiles % 10 == 0 ? "\n" : "  ");
                }
            }
        }
        System.out.println(sb);
        System.out.println(tiles + " tiles differ, " + all + " px");
    }
}
