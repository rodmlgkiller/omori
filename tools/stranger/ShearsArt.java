import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * STRANGER's GARDEN SHEARS (textures/item/garden_shears, and garden_shears_hand for in the hand): a drawing of our own
 * (not a copy of any other picture), in the manner of the mod's knives: 108 x 108, black handles, steel blades, a black
 * rim round all of it. In the hand: the grips at the bottom left, their middle where the SHINY KNIFE's handle's middle is
 * (client/StabKnife), the two long blades a little open toward the top right. In menus: the same turned half round.
 * <p>
 * Drawn in its own coordinates: u along the shears from the grips' middle toward the tips, v across them.
 * java tools/stranger/ShearsArt.java src/main/resources/assets/omori
 */
public class ShearsArt {

    static final int N = 108;
    static final double HANDLE_X = 22.13, HANDLE_Y = 86.61, ANGLE = Math.toRadians(47);

    static final Color RIM = new Color(0x000000), STEEL = new Color(0xECECF0), SHINE = new Color(0xFFFFFF),
            BEVEL = new Color(0xA9A9AF), GRIP = new Color(0x141416), GRIP_LIGHT = new Color(0x5A5A60), RIVET = new Color(0x3A3A40);

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/item");
        BufferedImage held = draw();
        ImageIO.write(held, "png", new File(dir, "garden_shears_hand.png"));
        ImageIO.write(turned(held), "png", new File(dir, "garden_shears.png"));
    }

    static BufferedImage draw() {
        BufferedImage img = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        double dx = Math.cos(ANGLE), dy = -Math.sin(ANGLE);
        g.transform(new AffineTransform(dx, dy, -dy, dx, HANDLE_X, HANDLE_Y));
        // Each half: its grip behind the rivet on one side, its blade before it on the other (they cross at the rivet).
        half(g, -1);
        half(g, 1);
        // The rivet.
        Shape rivet = new Ellipse2D.Double(23.5, -5, 10, 10);
        rim(g, rivet, 2.6F);
        g.setColor(RIVET);
        g.fill(rivet);
        g.setColor(STEEL);
        g.fill(new Ellipse2D.Double(26.5, -2.2, 4.2, 4.2));
        g.dispose();
        return img;
    }

    /** One half of the shears: its blade on the side {@code s} of the axis (-1 or 1), its grip on the other. */
    static void half(Graphics2D g, int s) {
        // The neck of steel between the grip and the rivet.
        Path2D neck = poly(28, -3 * s, 29, 2 * s, 14, -3 * s, 12, -7.5 * s, 15, -8 * s);
        rim(g, neck, 2.6F);
        g.setColor(BEVEL);
        g.fill(neck);
        // The grip: a thick black bar, splayed toward its end, with a knob.
        Line2D grip = new Line2D.Double(13, -5.5 * s, -12, -9.5 * s);
        g.setStroke(new BasicStroke(10.6F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(RIM);
        g.draw(grip);
        g.setStroke(new BasicStroke(8F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(GRIP);
        g.draw(grip);
        g.setStroke(new BasicStroke(1.4F, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(GRIP_LIGHT);
        g.draw(new Line2D.Double(11, -5.5 * s - 1.6, -10, -8.8 * s - 1.6));
        // Its collar, where the grip takes the steel.
        g.setStroke(new BasicStroke(3.2F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(BEVEL);
        g.draw(new Line2D.Double(11.8, -5.3 * s - 3.6, 10.8, -5.3 * s + 3.6));
        // The blade: a long point from the rivet, its back straight, its cutting edge toward the other's.
        Path2D blade = poly(26, -4 * s, 36, 8.6 * s, 62, 10 * s, 97, 9.4 * s, 78, 4.2 * s, 52, 0.6 * s, 30, -0.8 * s);
        rim(g, blade, 2.8F);
        g.setColor(STEEL);
        g.fill(blade);
        g.setStroke(new BasicStroke(2.2F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(BEVEL);
        g.draw(new Line2D.Double(36, 0.9 * s, 80, 5.6 * s));
        g.setStroke(new BasicStroke(1F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(SHINE);
        g.draw(new Line2D.Double(40, 6.6 * s, 80, 7.8 * s));
    }

    static void rim(Graphics2D g, Shape shape, float width) {
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(RIM);
        g.draw(shape);
    }

    static Path2D poly(double... uv) {
        Path2D p = new Path2D.Double();
        p.moveTo(uv[0], uv[1]);
        for (int i = 2; i < uv.length; i += 2) {
            p.lineTo(uv[i], uv[i + 1]);
        }
        p.closePath();
        return p;
    }

    /** The picture turned half round, its drawing in the middle of its square. */
    static BufferedImage turned(BufferedImage in) {
        int x0 = N, y0 = N, x1 = -1, y1 = -1;
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                if (in.getRGB(N - 1 - x, N - 1 - y) >>> 24 != 0) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        int mx = (N - (x1 - x0 + 1)) / 2 - x0, my = (N - (y1 - y0 + 1)) / 2 - y0;
        BufferedImage out = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                out.setRGB(x + mx, y + my, in.getRGB(N - 1 - x, N - 1 - y));
            }
        }
        return out;
    }
}
