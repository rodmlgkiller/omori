import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * OMORI's battler sheets (sv_actors: frames side by side, a row a motion) cut down to what is drawn: each frame cropped
 * to the box of all of its rows' frames, laid out again (frames across, motions down). Prints the cell size.
 * args: in out frameW frameH framesPerRow...
 */
public class SomethingSheets {
    public static void main(String[] a) throws Exception {
        BufferedImage in = ImageIO.read(new File(a[0]));
        int fw = Integer.parseInt(a[2]), fh = Integer.parseInt(a[3]);
        int rows = a.length - 4;
        int[] counts = new int[rows];
        for (int r = 0; r < rows; r++) counts[r] = Integer.parseInt(a[4 + r]);
        int x0 = fw, y0 = fh, x1 = -1, y1 = -1;
        for (int r = 0; r < rows; r++) for (int c = 0; c < counts[r]; c++) {
            for (int y = 0; y < fh; y++) for (int x = 0; x < fw; x++) {
                int px = c * fw + x, py = r * fh + y;
                if (px >= in.getWidth() || py >= in.getHeight()) continue;
                if ((in.getRGB(px, py) >>> 24) > 10) {
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
            }
        }
        int cw = x1 - x0 + 1, ch = y1 - y0 + 1, cols = 0;
        for (int n : counts) cols = Math.max(cols, n);
        BufferedImage out = new BufferedImage(cw * cols, ch * rows, BufferedImage.TYPE_INT_ARGB);
        for (int r = 0; r < rows; r++) for (int c = 0; c < counts[r]; c++) {
            for (int y = 0; y < ch; y++) for (int x = 0; x < cw; x++) {
                int px = c * fw + x0 + x, py = r * fh + y0 + y;
                if (px < in.getWidth() && py < in.getHeight()) out.setRGB(c * cw + x, r * ch + y, in.getRGB(px, py));
            }
        }
        ImageIO.write(out, "png", new File(a[1]));
        System.out.println(new File(a[1]).getName() + " cell " + cw + "x" + ch + " (from " + fw + "x" + fh + ", box at " + x0 + "," + y0 + ") rows " + java.util.Arrays.toString(counts));
    }
}
