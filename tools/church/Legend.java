import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The distinct tiles one layer of an OMORI map lays: Legend <dl> <mapId> <layer> <out.png> [x0 y0 x1 y1]
 *
 * A picture of them, enlarged, in order of first use, each under a two-letter code with its tileset and its number in
 * it; and, in words, the layer (or the tiles x0..x1, y0..y1 of it) as a grid of those codes. What stands where at a
 * glance, and the list to sort into roles: ground, face, rim, foot, steps, a thing's top or front.
 */
public class Legend {
    public static void main(String[] a) throws Exception {
        Tmap m = Tmap.load(Path.of(a[0]), a[1]);
        String layer = a[2];
        int x0 = a.length > 4 ? Integer.parseInt(a[4]) : 0, y0 = a.length > 5 ? Integer.parseInt(a[5]) : 0;
        int x1 = a.length > 6 ? Integer.parseInt(a[6]) : m.w - 1, y1 = a.length > 7 ? Integer.parseInt(a[7]) : m.h - 1;
        Map<Long, String> code = new LinkedHashMap<>();
        StringBuilder head = new StringBuilder("    ");
        for (int x = x0; x <= x1; x++) {
            head.append(String.format("%2d ", x));
        }
        System.out.println("== " + layer + "\n" + head);
        for (int y = y0; y <= y1; y++) {
            StringBuilder sb = new StringBuilder(String.format("%3d ", y));
            for (int x = x0; x <= x1; x++) {
                long g = m.gid(layer, x, y);
                if (g == 0) {
                    sb.append(" . ");
                    continue;
                }
                int n = code.size();
                sb.append(code.computeIfAbsent(g, k -> "" + (char) ('A' + n / 26) + (char) ('a' + n % 26))).append(' ');
            }
            System.out.println(sb);
        }
        int per = 16, cell = 100;
        BufferedImage out = new BufferedImage(per * cell, Math.max(1, (code.size() + per - 1) / per) * (cell + 18), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(70, 0, 70));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setFont(new Font("SansSerif", Font.BOLD, 12));
        int i = 0;
        for (Map.Entry<Long, String> en : code.entrySet()) {
            long gid = en.getKey();
            int px = i % per * cell, py = i / per * (cell + 18);
            g.drawImage(m.tile(gid).image(), px + 2, py + 2, 96, 96, null);
            g.setColor(Color.YELLOW);
            String set = m.set(gid).name();
            g.drawString(en.getValue() + " " + set.substring(0, Math.min(5, set.length())) + ":" + (gid - m.set(gid).first()), px + 3, py + cell + 13);
            i++;
        }
        g.dispose();
        ImageIO.write(out, "png", Path.of(a[3]).toFile());
        System.out.println(code.size() + " distinct tiles -> " + a[3]);
    }
}
