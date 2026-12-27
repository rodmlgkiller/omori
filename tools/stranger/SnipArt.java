import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The GARDEN SHEARS' cut (textures/effect/snip), a drawing of our own, not a knife's slash (the user: "hazle un corte
 * diferente al del cuchillo"): two blades of light closing on each other as shears snap shut, in four frames of 174 x
 * 294 one under the other (as effect/slash.png is laid out): wide open and short; long, closing; shut, a spark where
 * they meet (red at its heart, as STRANGER's eyes); the two parting in slivers, a few bits of light flying.
 * java tools/stranger/SnipArt.java src/main/resources/assets/omori
 */
public class SnipArt {

    static final int W = 174, H = 294, FRAMES = 4;
    static final double CX = W / 2.0, CY = H / 2.0;
    static final Color RIM = new Color(0x101014), EDGE = new Color(0x9A9AA2), CORE = new Color(0xFFFFFF),
            SPARK_RED = new Color(0xE0262B);

    public static void main(String[] a) throws Exception {
        BufferedImage out = new BufferedImage(W, H * FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < FRAMES; f++) {
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.clipRect(0, f * H, W, H);
            g.translate(0, f * H);
            frame(g, f);
            g.dispose();
        }
        ImageIO.write(out, "png", new File(a[0], "textures/effect/snip.png"));
    }

    static void frame(Graphics2D g, int f) {
        switch (f) {
            case 0 -> {
                // Open wide: the two blades' points coming.
                for (int s : new int[]{-1, 1}) {
                    blade(g, s * 34, 92, 8, s * 10, -1, 1);
                }
            }
            case 1 -> {
                for (int s : new int[]{-1, 1}) {
                    blade(g, s * 19, 132, 11, s * 14, -1, 1);
                }
            }
            case 2 -> {
                for (int s : new int[]{-1, 1}) {
                    blade(g, s * 6, 140, 9, s * 8, -1, 1);
                }
                spark(g, 40);
            }
            default -> {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.75F));
                for (int s : new int[]{-1, 1}) {
                    blade(g, s * 11, 140, 4.5, s * 8, -1, -0.2);
                    blade(g, s * 11, 140, 4.5, s * 8, 0.2, 1);
                }
                for (int[] bit : new int[][]{{-46, -12, 7}, {42, 6, 6}, {-30, 34, 5}, {34, -40, 5}, {4, 52, 4}, {-6, -58, 4}}) {
                    g.setColor(RIM);
                    g.fillRect((int) CX + bit[0] - 1, (int) CY + bit[1] - 1, bit[2] + 2, bit[2] + 2);
                    g.setColor(CORE);
                    g.fillRect((int) CX + bit[0], (int) CY + bit[1], bit[2], bit[2]);
                }
            }
        }
    }

    /**
     * A blade of light through the frame's middle, {@code degrees} off the vertical, {@code half} long either way, {@code
     * wide} at its middle and thinning to points, bowed {@code bow} toward its ends; only from {@code from} to {@code to}
     * of it (-1 to 1: all).
     */
    static void blade(Graphics2D g, double degrees, double half, double wide, double bow, double from, double to) {
        g.setColor(RIM);
        g.setStroke(new BasicStroke(3.5F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        Path2D outer = shape(degrees, half, wide, bow, from, to);
        g.draw(outer);
        g.setColor(EDGE);
        g.fill(outer);
        g.setColor(CORE);
        g.fill(shape(degrees, half * 0.92, wide * 0.55, bow, from, to));
    }

    static Path2D shape(double degrees, double half, double wide, double bow, double from, double to) {
        double r = Math.toRadians(degrees), dx = Math.sin(r), dy = Math.cos(r), nx = dy, ny = -dx;
        Path2D p = new Path2D.Double();
        int n = 40;
        for (int i = 0; i <= n; i++) {
            double t = from + (to - from) * i / n, w = wide * (1 - Math.pow(Math.abs(t), 1.6)), o = bow * t * t + w / 2;
            double x = CX + dx * t * half + nx * o, y = CY + dy * t * half + ny * o;
            if (i == 0) {
                p.moveTo(x, y);
            } else {
                p.lineTo(x, y);
            }
        }
        for (int i = n; i >= 0; i--) {
            double t = from + (to - from) * i / n, w = wide * (1 - Math.pow(Math.abs(t), 1.6)), o = bow * t * t - w / 2;
            p.lineTo(CX + dx * t * half + nx * o, CY + dy * t * half + ny * o);
        }
        p.closePath();
        return p;
    }

    /** Where the blades shut: a four pointed star of light, red at its heart. */
    static void spark(Graphics2D g, double r) {
        Path2D star = new Path2D.Double();
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i + Math.PI / 8 * 0, len = i % 2 == 0 ? r : r * 0.22;
            double x = CX + Math.cos(angle) * len, y = CY + Math.sin(angle) * len;
            if (i == 0) {
                star.moveTo(x, y);
            } else {
                star.lineTo(x, y);
            }
        }
        star.closePath();
        g.setColor(RIM);
        g.setStroke(new BasicStroke(3.5F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(star);
        g.setColor(CORE);
        g.fill(star);
        g.setColor(SPARK_RED);
        g.fill(new java.awt.geom.Ellipse2D.Double(CX - 6.5, CY - 6.5, 13, 13));
    }
}
