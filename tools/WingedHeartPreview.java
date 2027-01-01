import com.omori.omorimod.client.WingedHeart;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The heart with wings and a halo breaking (client/WingedHeart) drawn outside the game, to work on it: a sheet of its frames,
 * each with its moment (ms), and the frames one by one (for a GIF).
 * <p>
 * javac -d OUT src/main/java/com/omori/omorimod/client/WingedHeart.java tools/WingedHeartPreview.java;
 * java -cp OUT WingedHeartPreview OUT_DIR textures/effect/winged_heart.png STEP_MS PER_ROW PIXEL
 */
public class WingedHeartPreview {

    static final int W = 46, H = 40, MIDDLE_Y = 20;

    static BufferedImage frame(BufferedImage art, float ms, int pixel, Color behind) {
        BufferedImage out = new BufferedImage(W * pixel, H * pixel, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(behind);
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        int cw = WingedHeart.CELL_W, ch = WingedHeart.CELL_H;
        WingedHeart.at(ms, piece -> {
            AffineTransform at = new AffineTransform();
            at.scale(pixel, pixel);
            at.translate(W / 2.0 + piece.x(), MIDDLE_Y + piece.y());
            at.rotate(piece.turn());
            at.scale(piece.mirrored() ? -piece.size() : piece.size(), piece.size());
            at.translate(-cw / 2.0, -ch / 2.0);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, piece.alpha()));
            g.drawImage(art.getSubimage(piece.picture() * cw, 0, cw, ch), at, null);
        });
        g.dispose();
        return out;
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        BufferedImage art = ImageIO.read(new File(a[1]));
        int step = Integer.parseInt(a[2]), perRow = Integer.parseInt(a[3]), pixel = Integer.parseInt(a[4]);
        int n = WingedHeart.LASTS / step + 1, rows = (n + perRow - 1) / perRow;
        BufferedImage sheet = new BufferedImage(perRow * (W * pixel + 4), rows * (H * pixel + 4), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setFont(new Font("SansSerif", Font.PLAIN, 12));
        for (int i = 0; i < n; i++) {
            BufferedImage frame = frame(art, i * step, pixel, new Color(0x6E8FA8));
            ImageIO.write(frame, "png", new File(out, String.format("f%03d.png", i)));
            int x = i % perRow * (W * pixel + 4), y = i / perRow * (H * pixel + 4);
            g.drawImage(frame, x, y, null);
            g.setColor(Color.WHITE);
            g.drawString(i * step + " ms", x + 4, y + 14);
        }
        ImageIO.write(sheet, "png", new File(out, "sheet.png"));
        System.out.println(n + " frames of " + W * pixel + "x" + H * pixel);
    }
}
