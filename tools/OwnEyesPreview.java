import com.omori.omorimod.client.AngryOwnEyes;
import com.omori.omorimod.client.SadOwnEyes;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * CRIPPLING STAB and LACERATION as their own player sees them (client/AngryOwnEyes) drawn outside the game, to work on
 * them: what is before its eyes at each moment, as the game shows a hand (seventy degrees from top to bottom, whatever
 * the player's own setting), its arm as two boxes bending at its elbow, its knife as its outline (its edge marked cyan,
 * its back dark), someone of a husk's size as far off as it stabs from; each take a sheet of frames. Under each frame:
 * where its fist and its knife's point are on the screen (-1 to 1 across and up), and whether its arm's far end shows
 * (it should not: an arm that ends in the air).
 * <p>
 * Compiled with the takes' own source (nothing of Minecraft's needed) and JOML:
 * javac -cp joml.jar -d OUT src/main/java/com/omori/omorimod/client/FollowUpMotion.java
 * src/main/java/com/omori/omorimod/client/AngryOwnEyes.java tools/OwnEyesPreview.java;
 * java -cp OUT;joml.jar OwnEyesPreview OUT_DIR [take [first last step]]
 */
public class OwnEyesPreview {

    static final int W = 352, H = 198, PER_ROW = 5, LABEL = 30;
    static final float NEAR = 0.05F, TAN = (float) Math.tan(Math.toRadians(35)), ASPECT = W / (float) H;

    record Face(float[] xs, float[] ys, float depth, Color fill, Color line) {
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        String only = a.length > 1 ? a[1] : null;
        // (And a SAD OMORI's, client/SadOwnEyes: before its neck, a blow turned aside, its knife up, a stab of it, its hand to its chest.)
        Object[][] takes = {{"stab", AngryOwnEyes.stab(3, 15)}, {"lacerate", AngryOwnEyes.lacerate(10, 26)}, {"sad_guard", SadOwnEyes.guard(5)},
                {"sad_parry", SadOwnEyes.parry(2, 9)}, {"sad_raise", SadOwnEyes.raise(5)}, {"sad_stab", SadOwnEyes.stab(2.2F, 10)}, {"sad_heal", SadOwnEyes.heal(5)}};
        for (Object[] one : takes) {
            String name = (String) one[0];
            if (only != null && !only.equals(name)) {
                continue;
            }
            AngryOwnEyes.Take take = (AngryOwnEyes.Take) one[1];
            float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : take.length;
            float step = a.length > 4 ? Float.parseFloat(a[4]) : 0.5F;
            List<Float> times = new ArrayList<>();
            for (float t = first; t <= last + 1e-4F; t += step) {
                times.add(t);
            }
            int rows = (times.size() + PER_ROW - 1) / PER_ROW;
            BufferedImage sheet = new BufferedImage(PER_ROW * (W + 6) + 6, rows * (H + LABEL + 6) + 6, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = sheet.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(24, 26, 32));
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            for (int i = 0; i < times.size(); i++) {
                int x = 6 + (i % PER_ROW) * (W + 6), y = 6 + (i / PER_ROW) * (H + LABEL + 6);
                String says = frame(g, take, times.get(i), x, y);
                g.setColor(new Color(220, 220, 220));
                g.setFont(new Font("SansSerif", Font.PLAIN, 11));
                g.drawString(String.format(Locale.ROOT, "t %.2f", times.get(i)), x + 2, y + H + 12);
                g.setColor(says.contains("SHOWS") ? new Color(255, 120, 120) : new Color(150, 160, 170));
                g.drawString(says, x + 2, y + H + 25);
                System.out.println(String.format(Locale.ROOT, "%s t %.2f: %s", name, times.get(i), says));
            }
            g.dispose();
            ImageIO.write(sheet, "png", new File(out, "own_" + name + ".png"));
            System.out.println("wrote " + new File(out, "own_" + name + ".png"));
        }
    }

    /** One frame of it at ({@code x}, {@code y}); what is to be said under it. */
    static String frame(Graphics2D g, AngryOwnEyes.Take take, float t, int x, int y) {
        float[] v = new float[AngryOwnEyes.CHANNELS];
        take.sample(t, v);
        Matrix4f upper = AngryOwnEyes.arm(v), lower = AngryOwnEyes.forearm(v), knife = AngryOwnEyes.knife(v);
        List<Face> faces = new ArrayList<>();
        // Sky and ground, and someone to stab: a husk's size, as far off as it stabs from.
        g.setClip(x, y, W, H);
        g.setColor(new Color(150, 185, 235));
        g.fillRect(x, y, W, H / 2);
        g.setColor(new Color(74, 110, 58));
        g.fillRect(x, y + H / 2, W, H - H / 2);
        Matrix4f still = new Matrix4f();
        box(faces, still, -0.3F, -1.62F, -1.9F, 0.3F, 0.33F, -1.3F, new Color(120, 104, 78), new Color(70, 60, 44));
        // Its arm: its upper half as its arm is, its lower half as its forearm is (a sleeve's white, a hand's skin at its end).
        box(faces, upper, -3 / 16F, -2 / 16F, -2 / 16F, 1 / 16F, 4 / 16F, 2 / 16F, new Color(232, 232, 236), new Color(120, 120, 130));
        box(faces, lower, -3 / 16F, 4 / 16F, -2 / 16F, 1 / 16F, 8.5F / 16, 2 / 16F, new Color(232, 232, 236), new Color(120, 120, 130));
        box(faces, lower, -3 / 16F, 8.5F / 16, -2 / 16F, 1 / 16F, 10 / 16F, 2 / 16F, new Color(236, 200, 170), new Color(130, 100, 80));
        // Its knife (its arm's own space, x -1: y down its arm, z back): its handle, its blade, its edge (+y) and its back.
        float kx = -1 / 16F;
        float[][] handle = {{9.0F, 1.6F}, {10.2F, 1.6F}, {10.2F, -4.2F}, {9.0F, -4.2F}};
        float[][] blade = {{8.7F, -4.2F}, {8.9F, -10.5F}, {9.46F, -12.61F}, {10.6F, -10.5F}, {11.3F, -7}, {11.3F, -4.6F}, {10.3F, -4.2F}};
        flat(faces, knife, kx, handle, new Color(60, 44, 40), new Color(20, 16, 14));
        flat(faces, knife, kx, blade, new Color(214, 220, 228), new Color(90, 96, 104));
        faces.sort(Comparator.comparingDouble(f -> -f.depth));
        for (Face face : faces) {
            int n = face.xs.length;
            int[] px = new int[n], py = new int[n];
            for (int i = 0; i < n; i++) {
                px[i] = x + Math.round(face.xs[i]);
                py[i] = y + Math.round(face.ys[i]);
            }
            g.setColor(face.fill);
            g.fillPolygon(px, py, n);
            g.setColor(face.line);
            g.setStroke(new BasicStroke(1));
            g.drawPolygon(px, py, n);
        }
        // Its edge, marked.
        float[] e0 = screen(knife.transformPosition(new Vector3f(kx, 11.3F / 16, -4.6F / 16))), e1 = screen(knife.transformPosition(new Vector3f(kx, 11.3F / 16, -7 / 16F))),
                e2 = screen(knife.transformPosition(new Vector3f(kx, 10.6F / 16, -10.5F / 16))), e3 = screen(knife.transformPosition(new Vector3f(kx, 9.46F / 16, -12.61F / 16)));
        g.setColor(new Color(0, 230, 255));
        g.setStroke(new BasicStroke(2));
        float[][] edge = {e0, e1, e2, e3};
        for (int i = 0; i + 1 < edge.length; i++) {
            if (edge[i] != null && edge[i + 1] != null) {
                g.drawLine(x + Math.round(edge[i][0]), y + Math.round(edge[i][1]), x + Math.round(edge[i + 1][0]), y + Math.round(edge[i + 1][1]));
            }
        }
        // Where it looks.
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(1));
        g.drawLine(x + W / 2 - 5, y + H / 2, x + W / 2 + 5, y + H / 2);
        g.drawLine(x + W / 2, y + H / 2 - 5, x + W / 2, y + H / 2 + 5);
        g.setClip(null);
        g.setColor(new Color(10, 10, 12));
        g.drawRect(x, y, W - 1, H - 1);
        // What is said of it: its fist, its point, and whether its arm's far end shows.
        Vector3f fist = lower.transformPosition(new Vector3f(-1 / 16F, 9.6F / 16, -1 / 16F)), point = knife.transformPosition(new Vector3f(kx, 9.46F / 16, -12.61F / 16));
        boolean shows = false;
        for (float sx = -3; sx <= 1; sx += 4) {
            for (float sz = -2; sz <= 2; sz += 4) {
                Vector3f end = upper.transformPosition(new Vector3f(sx / 16, -2 / 16F, sz / 16));
                shows |= end.z < -NEAR && Math.abs(end.x / -end.z / (TAN * ASPECT)) < 1 && Math.abs(end.y / -end.z / TAN) < 1;
            }
        }
        return String.format(Locale.ROOT, "fist %s point %s%s", said(fist), said(point), shows ? " END SHOWS" : "");
    }

    static String said(Vector3f p) {
        return p.z > -NEAR ? "(behind)" : String.format(Locale.ROOT, "(%.2f %.2f)", p.x / -p.z / (TAN * ASPECT), p.y / -p.z / TAN);
    }

    /** Where a point before its eyes is in a frame (pixels from its top left), or null (behind them). */
    static float[] screen(Vector3f p) {
        if (p.z > -NEAR) {
            return null;
        }
        return new float[]{W / 2F * (1 + p.x / -p.z / (TAN * ASPECT)), H / 2F * (1 - p.y / -p.z / TAN)};
    }

    /** A box's six faces, each shaded by where it looks. */
    static void box(List<Face> faces, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, Color fill, Color line) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            c[i] = m.transformPosition(new Vector3f((i & 1) == 0 ? x0 : x1, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? z0 : z1));
        }
        int[][] quads = {{0, 1, 3, 2}, {4, 5, 7, 6}, {0, 1, 5, 4}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 3, 7, 5}};
        float[] shade = {0.8F, 0.8F, 1.0F, 0.6F, 0.7F, 0.9F};
        for (int q = 0; q < 6; q++) {
            Vector3f[] corners = {c[quads[q][0]], c[quads[q][1]], c[quads[q][2]], c[quads[q][3]]};
            face(faces, corners, shaded(fill, shade[q]), line);
        }
    }

    /** A flat thing in the plane x = {@code x} of {@code m}'s space: its outline, ({y, z} pixels). */
    static void flat(List<Face> faces, Matrix4f m, float x, float[][] outline, Color fill, Color line) {
        Vector3f[] corners = new Vector3f[outline.length];
        for (int i = 0; i < outline.length; i++) {
            corners[i] = m.transformPosition(new Vector3f(x, outline[i][0] / 16, outline[i][1] / 16));
        }
        face(faces, corners, fill, line);
    }

    static Color shaded(Color c, float k) {
        return new Color(Math.round(c.getRed() * k), Math.round(c.getGreen() * k), Math.round(c.getBlue() * k));
    }

    /** One face: cut where it comes nearer than its eyes can see, and put on the screen. */
    static void face(List<Face> faces, Vector3f[] corners, Color fill, Color line) {
        List<Vector3f> kept = new ArrayList<>();
        for (int i = 0; i < corners.length; i++) {
            Vector3f a = corners[i], b = corners[(i + 1) % corners.length];
            boolean ain = a.z < -NEAR, bin = b.z < -NEAR;
            if (ain) {
                kept.add(a);
            }
            if (ain != bin) {
                float k = (-NEAR - a.z) / (b.z - a.z);
                kept.add(new Vector3f(a).lerp(b, k));
            }
        }
        if (kept.size() < 3) {
            return;
        }
        float[] xs = new float[kept.size()], ys = new float[kept.size()];
        float depth = 0;
        for (int i = 0; i < kept.size(); i++) {
            Vector3f p = kept.get(i);
            float z = Math.max(NEAR, -p.z);
            xs[i] = W / 2F * (1 + p.x / z / (TAN * ASPECT));
            ys[i] = H / 2F * (1 - p.y / z / TAN);
            depth += z;
        }
        faces.add(new Face(xs, ys, depth / kept.size(), fill, line));
    }
}
