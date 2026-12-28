import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Random;

/**
 * STRANGER once OMORI's STAB has broken its right eye's side open (the user, 2026-12-28: "con el lado del ojo derecho
 * completamente destrozado del avatar no solo en sprite si no que tambien en el modelo, ahora ese lado que estara
 * agujereado goteara un liquido negro"): its skin with that black running down from where its head is broken (the hole
 * itself is its model's: client/StrangerWounds), and its face in the box (the faces/ picture its lines have then), its
 * right eye gone in a torn hole, cracks round it, black running out of it, the other eye left.
 * From the repository's root: java tools/stranger/BrokenArt.java
 */
public class BrokenArt {
    static final Path ASSETS = Path.of("src/main/resources/assets/omori/textures");

    public static void main(String[] args) throws Exception {
        skin();
        face();
    }

    // ---------------------------------------------------------------- its skin

    static void skin() throws Exception {
        BufferedImage skin = ImageIO.read(ASSETS.resolve("entity/stranger_skin.png").toFile());
        BufferedImage out = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(skin, 0, 0, null);
        int black = 0xFF030204, glint = 0xFF3F3A4A;
        // Under the hole, on its face (its front, from 8,8), and its right side (from 0,8: its front edge at u 7).
        int[][] face = {{11, 14}, {11, 15}, {10, 15}, {12, 15}, {8, 15}, {6, 15}, {5, 15}, {4, 14}};
        for (int[] p : face) {
            out.setRGB(p[0], p[1], black);
        }
        out.setRGB(11, 15, glint);
        out.setRGB(5, 15, glint);
        // Down its neck and chest (the body's front from 20,20: its right at u 20), narrowing.
        int[][] chest = {{21, 20}, {22, 20}, {23, 20}, {20, 20}, {21, 21}, {22, 21}, {23, 21}, {22, 22}, {21, 22}, {22, 23}, {22, 24}, {22, 26},
                {20, 23}, {24, 20}};
        for (int[] p : chest) {
            out.setRGB(p[0], p[1], black);
        }
        out.setRGB(22, 21, glint);
        out.setRGB(22, 26, glint);
        // ...and over its right shoulder (a slim arm: its front from 44,20 and its top from 44,16, three wide).
        int[][] shoulder = {{46, 19}, {45, 19}, {46, 18}, {46, 20}, {46, 21}, {45, 20}, {46, 23}};
        for (int[] p : shoulder) {
            out.setRGB(p[0], p[1], black);
        }
        out.setRGB(46, 21, glint);
        ImageIO.write(out, "png", ASSETS.resolve("entity/stranger_skin_broken.png").toFile());
        System.out.println("entity/stranger_skin_broken.png");
    }

    // ---------------------------------------------------------------- its face

    /** Where its right eye is in a frame of its face (as one looking sees it, on the left). */
    static final double EYE_X = 37, EYE_Y = 58;

    static void face() throws Exception {
        BufferedImage in = ImageIO.read(ASSETS.resolve("blackspace/faces/maincharacter_basil_8.png").toFile());
        int size = in.getWidth();
        BufferedImage out = new BufferedImage(size, in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(in, 0, 0, null);
        // (The same hole in each of its frames; the drips longer frame by frame.)
        double[] edge = new double[64];
        Random random = new Random(27);
        for (int i = 0; i < edge.length; i++) {
            edge[i] = 0.8 + random.nextDouble() * 0.36 + (random.nextInt(5) == 0 ? 0.26 : 0);
        }
        for (int frame = 0; frame < in.getHeight() / size; frame++) {
            hole(in, out, frame * size, size, edge);
            cracks(out, frame * size, new Random(5));
            drips(out, frame * size, frame);
        }
        ImageIO.write(out, "png", ASSETS.resolve("blackspace/faces/stranger_broken.png").toFile());
        System.out.println("blackspace/faces/stranger_broken.png");
    }

    /** How far into the hole that pixel is (0 at its edge, over 0 inside), its edge jagged; further out to its side. */
    static double inside(double x, double y, double[] edge) {
        double dx = x - EYE_X, dy = y - EYE_Y;
        double angle = Math.atan2(dy, dx);
        double rx = dx < 0 ? 30 : 15, ry = dy < 0 ? 19 : 22;
        double at = (angle + Math.PI) / (Math.PI * 2) * edge.length;
        int i = (int) Math.floor(at) % edge.length, j = (i + 1) % edge.length;
        double f = at - Math.floor(at);
        double jag = edge[i] * (1 - f) + edge[j] * f;
        double r = Math.sqrt(dx * dx / (rx * rx) + dy * dy / (ry * ry));
        return jag - r;
    }

    static void hole(BufferedImage in, BufferedImage out, int top, int size, double[] edge) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if ((in.getRGB(x, top + y) >>> 24) < 128) {
                    continue;
                }
                double deep = inside(x, y, edge);
                if (deep > 0) {
                    // (Its far side bitten clean out of its outline; the rest of it a black hole.)
                    boolean bitten = x < 9 && deep < 0.55;
                    out.setRGB(x, top + y, bitten ? 0 : deep < 0.16 ? 0xFF17131F : 0xFF000000);
                } else if (deep > -0.09) {
                    // (Its torn edge, caught by the light on its upper side.)
                    boolean lit = y < EYE_Y - 4 && (x + y) % 3 != 0;
                    out.setRGB(x, top + y, lit ? 0xFFB7AFC8 : (x * 7 + y) % 4 == 0 ? 0xFF8A829C : 0xFF5F5870);
                } else if (deep > -0.17 && (x * 3 + y * 5) % 7 == 0) {
                    out.setRGB(x, top + y, 0xFF3B3548);
                }
            }
        }
        // (Splinters of it flung off it, black, caught by the light on one side.)
        String[][] shards = {{"ll.", ".bb", "..b"}, {"l.", "bl", "b."}, {".l", "lb", ".b", ".b"}, {"lll", "bb."}};
        int[][] at = {{6, 39}, {3, 63}, {9, 82}, {14, 31}};
        for (int s = 0; s < shards.length; s++) {
            for (int dy = 0; dy < shards[s].length; dy++) {
                for (int dx = 0; dx < shards[s][dy].length(); dx++) {
                    char c = shards[s][dy].charAt(dx);
                    if (c != '.') {
                        set(out, at[s][0] + dx, top + at[s][1] + dy, c == 'l' ? 0xFF9C94AE : 0xFF2A2535);
                    }
                }
            }
        }
    }

    /** Cracks running out from the hole over the rest of its face. */
    static void cracks(BufferedImage out, int top, Random random) {
        double[][] from = {{45, 46, -0.9}, {53, 60, -0.1}, {46, 74, 0.8}, {30, 36, -1.9}, {24, 80, 2.0}};
        int[] long_ = {22, 14, 16, 12, 10};
        for (int c = 0; c < from.length; c++) {
            double x = from[c][0], y = from[c][1], way = from[c][2];
            for (int i = 0; i < long_[c]; i++) {
                way += (random.nextDouble() - 0.5) * 1.1;
                x += Math.cos(way) * 1.1;
                y += Math.sin(way) * 1.1;
                int px = (int) x, py = (int) y;
                if (px < 0 || py < 0 || px >= out.getWidth() || py >= out.getWidth() || (out.getRGB(px, top + py) >>> 24) < 128
                        || (out.getRGB(px, top + py) & 0xFFFFFF) > 0x808080) {
                    break;
                }
                out.setRGB(px, top + py, i < long_[c] / 2 ? 0xFF736B86 : 0xFF433D52);
            }
        }
    }

    /** Black running out of it, glinting down one side, a drop at each end; further down each frame. */
    static void drips(BufferedImage out, int top, int frame) {
        int[][] drips = {{27, 72, 20}, {36, 78, 17}, {44, 71, 12}, {18, 70, 9}};
        int size = out.getWidth();
        for (int d = 0; d < drips.length; d++) {
            int x = drips[d][0], y0 = drips[d][1], length = drips[d][2] + (frame + d) % 3 * 3;
            for (int i = 0; i < length && y0 + i < size - 4; i++) {
                set(out, x, top + y0 + i, 0xFF100D17);
                set(out, x + 1, top + y0 + i, i % 7 == 3 ? 0xFFA49DB6 : 0xFF5A536B);
                set(out, x - 1, top + y0 + i, 0xFF1D1927);
            }
            int end = top + Math.min(size - 4, y0 + length);
            for (int dy = 0; dy < 4; dy++) {
                for (int dx = -1; dx <= 2; dx++) {
                    if ((dy == 0 || dy == 3) && (dx == -1 || dx == 2)) {
                        continue;
                    }
                    set(out, x + dx, end + dy, dx == 2 || dy == 3 ? 0xFF5A536B : 0xFF0B0910);
                }
            }
            set(out, x + 1, end + 1, 0xFFD4CEE0);
        }
    }

    static void set(BufferedImage out, int x, int y, int argb) {
        if (x >= 0 && y >= 0 && x < out.getWidth() && y < out.getHeight()) {
            out.setRGB(x, y, argb);
        }
    }
}
