import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * KITE KID's drawings for the mod (kitekid/, client/kitekid/), from OmoriSource:
 * <ul>
 *     <li>kite_kid.png: his map sprite (img/characters/DW_NPC_3.png, character 4: the bottom row's first), 3 x 4 frames of
 *     32 px (rows down, left, right, up; RPG Maker's walk 0 1 2);</li>
 *     <li>kite_kid_battle.png: his battle drawing's first three rows (img/sv_actors/!battle_kite_kid.png: idle, hurt, the
 *     glitched "dead" one), 4 frames each, cut to what is drawn in any of them and halved;</li>
 *     <li>kids_kite.png: KID'S KITE's (img/sv_actors/!battle_kids_kite.png: idle, hurt, dead), the same way.</li>
 * </ul>
 * Prints each sheet's frame size and, for the kite, where its body's middle is in a frame (the string hangs under it).
 * args: DW_NPC_3.png !battle_kite_kid.png !battle_kids_kite.png outDir
 */
public class KiteKidSheets {

    public static void main(String[] a) throws Exception {
        File out = new File(a[3]);
        out.mkdirs();
        BufferedImage npc = ImageIO.read(new File(a[0]));
        ImageIO.write(npc.getSubimage(0, 128, 96, 128), "png", new File(out, "kite_kid.png"));
        System.out.println("kite_kid.png: 3 x 4 frames of 32 x 32");
        int[] kid = sheet(ImageIO.read(new File(a[1])), 310, 364, new int[]{0, 1, 2}, new File(out, "kite_kid_battle.png"));
        System.out.println("kite_kid_battle.png: frames " + kid[0] + " x " + kid[1]);
        int[] kite = sheet(ImageIO.read(new File(a[2])), 440, 360, new int[]{0, 1, 2}, new File(out, "kids_kite.png"));
        System.out.println("kids_kite.png: frames " + kite[0] + " x " + kite[1] + ", body middle at " + kite[2] + ", " + kite[3]);
        marks(new File(out, "marks.png"));
        System.out.println("marks.png: shadow 64 x 64, ring 64 x 64, white 64 x 64");
    }

    /**
     * Marks on the ground (client/kitekid): a soft dark round shadow (what comes down falls there), a ring round it (it
     * won't move from there now), plain white (KITE KID's rush, tinted). Three squares of 64 side by side.
     */
    static void marks(File to) throws Exception {
        BufferedImage img = new BufferedImage(192, 64, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                double d = Math.hypot(x + 0.5 - 32, y + 0.5 - 32) / 32;
                // The shadow: dark in the middle, fading out to its edge.
                double shade = d >= 1 ? 0 : 0.75 * Math.pow(1 - d * d, 0.6);
                img.setRGB(x, y, (int) Math.round(shade * 255) << 24);
                // The ring: a band near the edge, solid white (tinted when drawn), soft at its sides.
                double ring = Math.max(0, 1 - Math.abs(d - 0.88) / 0.07);
                img.setRGB(64 + x, y, (int) Math.round(Math.min(1, ring * 1.4) * 255) << 24 | 0xFFFFFF);
                img.setRGB(128 + x, y, 0xFFFFFFFF);
            }
        }
        ImageIO.write(img, "png", to);
    }

    /**
     * Rows {@code rows} of a battle sheet (frames cellW x cellH, 4 a row) cut to the box drawn in any of them, halved;
     * written to {@code to}. Returns {frame width, frame height, body middle x, y} (the body: the drawn part of the first
     * frame's top 55%).
     */
    static int[] sheet(BufferedImage in, int cellW, int cellH, int[] rows, File to) throws Exception {
        int x0 = cellW, y0 = cellH, x1 = -1, y1 = -1;
        for (int row : rows) {
            for (int f = 0; f < 4; f++) {
                for (int y = 0; y < cellH; y++) {
                    for (int x = 0; x < cellW; x++) {
                        if ((in.getRGB(f * cellW + x, row * cellH + y) >>> 24) > 16) {
                            x0 = Math.min(x0, x);
                            y0 = Math.min(y0, y);
                            x1 = Math.max(x1, x);
                            y1 = Math.max(y1, y);
                        }
                    }
                }
            }
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1, sw = (w + 1) / 2, sh = (h + 1) / 2;
        BufferedImage sheet = new BufferedImage(sw * 4, sh * rows.length, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = sheet.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        for (int r = 0; r < rows.length; r++) {
            for (int f = 0; f < 4; f++) {
                g.drawImage(in.getSubimage(f * cellW + x0, rows[r] * cellH + y0, w, h), f * sw, r * sh, sw, sh, null);
            }
        }
        g.dispose();
        ImageIO.write(sheet, "png", to);
        // The body: what is drawn in the first frame's top 55% (the string hangs under it).
        int bx0 = sw, by0 = sh, bx1 = -1, by1 = -1;
        for (int y = 0; y < sh * 0.55; y++) {
            for (int x = 0; x < sw; x++) {
                if ((sheet.getRGB(x, y) >>> 24) > 16) {
                    bx0 = Math.min(bx0, x);
                    by0 = Math.min(by0, y);
                    bx1 = Math.max(bx1, x);
                    by1 = Math.max(by1, y);
                }
            }
        }
        return new int[]{sw, sh, (bx0 + bx1) / 2, (by0 + by1) / 2};
    }
}
