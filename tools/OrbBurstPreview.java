import com.omori.omorimod.client.OrbBurst;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * THE ABYSS's red sphere bursting and its pieces drawn into OMORI (client/OrbBurst) drawn outside the game, to work on
 * it: the ball's faces in its skin's own colours, its shards tumbling, its motes with what they leave behind them, a box
 * where OMORI stands, seen from one side as its scene's camera sees them; a sheet of frames, each with its moment (ms
 * from its beginning) and how much of it has gone into OMORI.
 * <p>
 * Compiled with the burst's own source (nothing of Minecraft's needed) and JOML:
 * javac -cp joml.jar -d OUT src/main/java/com/omori/omorimod/client/OrbBurst.java tools/OrbBurstPreview.java;
 * java -cp OUT;joml.jar OrbBurstPreview OUT_DIR SKIN_PNG(textures/entity/abyss/red_orb.png) [first last step [per_row]]
 */
public class OrbBurstPreview {

    static final int W = 520, H = 292;
    static final float RADIUS = 1.35F, FLOOR = -2.1F, TRAIL_MS = 38;
    /** OMORI's chest and feet from the sphere's middle; the camera, and what it looks at. */
    static final Vector3f INTO = new Vector3f(-5.0F, -0.93F, 0), FEET = new Vector3f(-5.0F, FLOOR, 0);
    static final Vector3f EYE = new Vector3f(-3.3F, 0.25F, 6.3F), LOOKS = new Vector3f(-2.75F, -0.5F, 0);
    static final Vector3f FORWARD = new Vector3f(LOOKS).sub(EYE).normalize(), RIGHT = new Vector3f(FORWARD).cross(0, 1, 0).normalize(),
            UP = new Vector3f(RIGHT).cross(FORWARD).normalize();
    static final float FOCAL = (float) (H / 2 / Math.tan(Math.toRadians(35)));

    record Face(float[] xs, float[] ys, float depth, int colour) {
    }

    public static void main(String[] a) throws Exception {
        File out = new File(a[0]);
        out.mkdirs();
        BufferedImage skin = ImageIO.read(new File(a[1]));
        float first = a.length > 2 ? Float.parseFloat(a[2]) : 0, last = a.length > 3 ? Float.parseFloat(a[3]) : OrbBurst.TOTAL_MS + 300;
        float step = a.length > 4 ? Float.parseFloat(a[4]) : 50;
        int perRow = a.length > 5 ? Integer.parseInt(a[5]) : 5;
        float spin0 = 0.7F;
        // (The rock round it: its floor, a roof, and the wall the narrow way goes into, east of it.)
        OrbBurst.Rock rock = (from, way, far) -> {
            Vector3f p = new Vector3f();
            for (float d = 0; d < far; d += 0.05F) {
                p.set(way).mul(d).add(from);
                if (p.y < FLOOR || p.y > 4.5F || p.x > 1.6F && Math.abs(p.z) > 1) {
                    return d;
                }
            }
            return far;
        };
        OrbBurst burst = new OrbBurst(RADIUS, spin0 + 0.16F * OrbBurst.CHARGE_MS / 1000F + OrbBurst.SPIN_UP, INTO, rock);
        int n = (int) Math.floor((last - first) / step) + 1, rows = (n + perRow - 1) / perRow;
        BufferedImage sheet = new BufferedImage(perRow * (W + 4) + 4, rows * (H + 4) + 4, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = sheet.createGraphics();
        g.setColor(new Color(0x15161A));
        g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
        for (int k = 0; k < n; k++) {
            g.drawImage(frame(skin, burst, spin0, first + k * step), 4 + k % perRow * (W + 4), 4 + k / perRow * (H + 4), null);
        }
        g.dispose();
        File file = new File(out, "orb_" + (int) first + "_" + (int) last + ".png");
        ImageIO.write(sheet, "png", file);
        int shards = 0, motes = 0, roots = 0;
        for (OrbBurst.Piece p : burst.pieces) {
            shards += p.kind == OrbBurst.SHARD ? 1 : 0;
            motes += p.kind == OrbBurst.MOTE ? 1 : 0;
            roots += p.kind == OrbBurst.ROOT ? 1 : 0;
        }
        System.out.println(file.getName() + ": " + n + " frames; " + shards + " shards, " + motes + " motes, " + roots + " root bits; " + OrbBurst.TOTAL_MS + " ms");
    }

    static float[] seen(Vector3f p) {
        Vector3f d = new Vector3f(p).sub(EYE);
        float z = d.dot(FORWARD);
        return z < 0.15F ? null : new float[]{W / 2F + d.dot(RIGHT) / z * FOCAL, H / 2F - d.dot(UP) / z * FOCAL, z};
    }

    /** The frame {@code t} ms from its beginning. */
    static BufferedImage frame(BufferedImage skin, OrbBurst burst, float spin0, float t) {
        BufferedImage image = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(0x0B0818));
        g.fillRect(0, 0, W, H);
        // Its floor: lines every two blocks.
        g.setColor(new Color(0x221C3C));
        for (int k = -6; k <= 6; k++) {
            line(g, new Vector3f(-12, FLOOR, k * 2), new Vector3f(6, FLOOR, k * 2));
            line(g, new Vector3f(k * 2 - 3, FLOOR, -12), new Vector3f(k * 2 - 3, FLOOR, 12));
        }
        float[] glow = new float[W * H * 3];
        List<Face> faces = new ArrayList<>();
        // OMORI: a box.
        box(faces, FEET, 0.3F, 1.8F, 0.15F, 0x3A3D4C);
        float ms = t - OrbBurst.CHARGE_MS;
        if (ms < 0) {
            float c = Math.max(0, t) / OrbBurst.CHARGE_MS, size = RADIUS * OrbBurst.chargeSize(c), spin = spin0 + 0.16F * t / 1000F + OrbBurst.chargeSpin(c);
            Vector3f shake = OrbBurst.chargeShake(Math.max(0, t), new Vector3f());
            for (int j = 0; j < OrbBurst.DOWN; j++) {
                for (int i = 0; i < OrbBurst.AROUND; i++) {
                    Vector3f[] corners = new Vector3f[4];
                    int[][] at = {{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
                    Vector3f normal = new Vector3f();
                    for (int k = 0; k < 4; k++) {
                        float[] u = OrbBurst.UNIT[at[k][0]][at[k][1]];
                        corners[k] = new Vector3f(u[0], u[1], u[2]).rotateY(-spin);
                        normal.add(corners[k]);
                        corners[k].mul(size).add(shake);
                    }
                    face(faces, corners, normal.normalize(), texel(skin, i, j), 1 + 0.9F * c * c, false);
                }
            }
            splat(glow, new Vector3f(shake), RADIUS * (3.1F + 1.2F * c), 0.5F + 0.5F * c, 0.92F, 0.08F, 0.06F);
        } else {
            Vector3f at = new Vector3f(), before = new Vector3f();
            float small = RADIUS * OrbBurst.SQUEEZE;
            for (OrbBurst.Piece p : burst.pieces) {
                if (OrbBurst.gone(p, ms)) {
                    continue;
                }
                float e = OrbBurst.drawn(p, ms);
                burst.at(p, ms, at);
                if (p.kind == OrbBurst.SHARD) {
                    Quaternionf turn = new Quaternionf().rotationAxis(p.tumble * ms / 1000F * (1 + 1.5F * e), p.axis.x, p.axis.y, p.axis.z);
                    float size = 1 - 0.82F * (float) Math.pow(e, 1.5);
                    for (int j = p.j0; j < p.j1; j++) {
                        for (int i = p.i0; i < p.i1; i++) {
                            Vector3f[] corners = new Vector3f[4];
                            int[][] of = {{j, i}, {j, i + 1}, {j + 1, i + 1}, {j + 1, i}};
                            Vector3f normal = new Vector3f();
                            for (int k = 0; k < 4; k++) {
                                float[] u = OrbBurst.UNIT[of[k][0]][of[k][1]];
                                Vector3f unit = burst.turned(new Vector3f(u[0], u[1], u[2]));
                                normal.add(unit);
                                corners[k] = turn.transform(unit.mul(small).sub(p.from).mul(size)).add(at);
                            }
                            face(faces, corners, turn.transform(normal.normalize()), texel(skin, i, j), 1 + 0.8F * e, true);
                        }
                    }
                } else if (p.kind == OrbBurst.MOTE) {
                    burst.at(p, ms - TRAIL_MS, before);
                    float size = p.size * (1 - 0.7F * e) * 2.2F;
                    float r = 0.82F + 0.18F * p.heat, gr = 0.06F + 0.6F * p.heat * p.heat, b = 0.05F + 0.45F * p.heat * p.heat * p.heat;
                    for (int k = 0; k <= 5; k++) {
                        float w = k / 5F;
                        splat(glow, new Vector3f(before).lerp(at, w), size * (0.5F + 0.5F * w), 0.25F + 0.75F * w, r, gr, b);
                    }
                } else {
                    float[] s = seen(at);
                    if (s != null) {
                        float half = p.size * (1 - 0.7F * e) / s[2] * FOCAL;
                        faces.add(new Face(new float[]{s[0] - half, s[0] + half, s[0] + half, s[0] - half}, new float[]{s[1] - half, s[1] - half, s[1] + half, s[1] + half},
                                s[2], 0x1A0508));
                    }
                }
            }
            if (ms < 280) {
                // It bursts: a flash, wide at once.
                float f = ms / 280F;
                splat(glow, new Vector3f(), RADIUS * (2.2F + 5.5F * f), 1.6F * (1 - f) * (1 - f), 1, 0.45F, 0.3F);
            }
            float arrived = burst.arrived(ms);
            splat(glow, new Vector3f(INTO), 0.4F + 0.9F * (float) Math.sqrt(arrived), 0.15F + 0.85F * arrived, 0.95F, 0.12F, 0.08F);
            if (t > OrbBurst.TOTAL_MS) {
                float f = Math.min(1, (t - OrbBurst.TOTAL_MS) / 700F);
                splat(glow, new Vector3f(INTO), 0.8F + 2.6F * f, 1.5F * (1 - f) * (1 - f), 1, 0.3F, 0.2F);
            }
        }
        faces.sort(Comparator.comparingDouble(f -> -f.depth()));
        for (Face face : faces) {
            Polygon polygon = new Polygon();
            for (int i = 0; i < 4; i++) {
                polygon.addPoint(Math.round(face.xs()[i]), Math.round(face.ys()[i]));
            }
            g.setColor(new Color(face.colour()));
            g.fillPolygon(polygon);
        }
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int k = (y * W + x) * 3, rgb = image.getRGB(x, y);
                int r = Math.min(255, (rgb >> 16 & 255) + (int) (glow[k] * 255)), gr = Math.min(255, (rgb >> 8 & 255) + (int) (glow[k + 1] * 255)),
                        b = Math.min(255, (rgb & 255) + (int) (glow[k + 2] * 255));
                image.setRGB(x, y, r << 16 | gr << 8 | b);
            }
        }
        g.setColor(new Color(0xD8DCE8));
        g.setFont(new Font("SansSerif", Font.BOLD, 13));
        String label = String.format("%4.0f ms", t) + (ms < 0 ? "  gathering" : String.format("  burst +%.0f  in OMORI %.0f%%", ms, burst.arrived(ms) * 100));
        g.drawString(label, 8, 18);
        g.dispose();
        return image;
    }

    static void line(Graphics2D g, Vector3f a, Vector3f b) {
        float[] p = seen(a), q = seen(b);
        if (p != null && q != null) {
            g.drawLine(Math.round(p[0]), Math.round(p[1]), Math.round(q[0]), Math.round(q[1]));
        }
    }

    /** A face of the ball's skin: in its colour, lighter as it looks at the camera; its inside dark. */
    static void face(List<Face> faces, Vector3f[] corners, Vector3f normal, int texel, float bright, boolean bothSides) {
        float[] xs = new float[4], ys = new float[4];
        Vector3f middle = new Vector3f();
        float depth = 0;
        for (int k = 0; k < 4; k++) {
            float[] s = seen(corners[k]);
            if (s == null) {
                return;
            }
            xs[k] = s[0];
            ys[k] = s[1];
            depth += s[2] / 4;
            middle.add(corners[k]);
        }
        float facing = normal.dot(new Vector3f(EYE).sub(middle.div(4)).normalize());
        if (facing <= 0 && !bothSides) {
            return;
        }
        float lit = facing > 0 ? (0.56F + 0.44F * facing) * bright : 0.24F;
        faces.add(new Face(xs, ys, depth, Math.min(255, (int) ((texel >> 16 & 255) * lit)) << 16 | Math.min(255, (int) ((texel >> 8 & 255) * lit)) << 8
                | Math.min(255, (int) ((texel & 255) * lit))));
    }

    /** The skin's colour in the middle of that face. */
    static int texel(BufferedImage skin, int i, int j) {
        int x = Math.min(skin.getWidth() - 1, (int) ((i + 0.5F) / OrbBurst.AROUND * skin.getWidth()));
        int y = Math.min(skin.getHeight() - 1, (int) ((j + 0.5F) / OrbBurst.DOWN * skin.getHeight()));
        return skin.getRGB(x, y) & 0xFFFFFF;
    }

    static void box(List<Face> faces, Vector3f feet, float halfWide, float tall, float halfDeep, int colour) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            c[i] = new Vector3f(feet).add((i & 1) == 0 ? -halfDeep : halfDeep, (i & 2) == 0 ? 0 : tall, (i & 4) == 0 ? -halfWide : halfWide);
        }
        int[][] quads = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};
        Vector3f middle = new Vector3f(feet).add(0, tall / 2, 0);
        for (int[] q : quads) {
            Vector3f[] corners = {c[q[0]], c[q[1]], c[q[2]], c[q[3]]};
            Vector3f faceMiddle = new Vector3f(c[q[0]]).add(c[q[1]]).add(c[q[2]]).add(c[q[3]]).div(4);
            face(faces, corners, new Vector3f(faceMiddle).sub(middle).normalize(), colour, 1, false);
        }
    }

    /** A round glow there, so big (blocks) and so bright, added to what is there. */
    static void splat(float[] glow, Vector3f at, float size, float bright, float r, float g, float b) {
        float[] s = seen(at);
        if (s == null || bright <= 0) {
            return;
        }
        float radius = Math.max(1.2F, size / s[2] * FOCAL);
        int x0 = Math.max(0, (int) (s[0] - radius)), x1 = Math.min(W - 1, (int) (s[0] + radius)), y0 = Math.max(0, (int) (s[1] - radius)),
                y1 = Math.min(H - 1, (int) (s[1] + radius));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                float d = (float) Math.hypot(x - s[0], y - s[1]) / radius;
                if (d >= 1) {
                    continue;
                }
                float k = (1 - d) * (1 - d) * bright;
                int at3 = (y * W + x) * 3;
                glow[at3] += r * k;
                glow[at3 + 1] += g * k;
                glow[at3 + 2] += b * k;
            }
        }
    }
}
