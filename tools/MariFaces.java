import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * "Mari?"'s talking faces: MARI's faces from OMORI's face sheet (img/faces/MainCharacter_Mari.png, 106 x 106 cells,
 * 4 a row) glitched as her menu portrait is (textures/mari/portrait.png): BASIL's face in a band or two where hers is,
 * rows slid, a smear, a dark block, cyan / magenta fringes; 3 frames stacked (106 x 318), each broken differently.
 * Usage: MariFaces <MainCharacter_Mari.png> <MainCharacter_Basil.png> <out dir> [index:name ...]
 */
public class MariFaces {
    static final int S = 106, CYAN = 0xFF54E8FF, MAGENTA = 0xFFFF3CC8, DARK = 0xFF1C1A8C;

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(args[0]));
        BufferedImage basil = ImageIO.read(new File(args[1])).getSubimage(0, 0, S, S);
        File out = new File(args[2]);
        out.mkdirs();
        for (int a = 3; a < args.length; a++) {
            String[] p = args[a].split(":");
            int index = Integer.parseInt(p[0]);
            BufferedImage face = sheet.getSubimage(index % 4 * S, index / 4 * S, S, S);
            // (Faceless: no BASIL showing through, she has no face to show.)
            ImageIO.write(glitched(face, p[1].startsWith("faceless") ? null : basil, 40 + index * 13), "png", new File(out, p[1] + ".png"));
        }
    }

    static BufferedImage glitched(BufferedImage face, BufferedImage basil, int seed) {
        BufferedImage out = new BufferedImage(S, S * 3, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 3; f++) {
            Random r = new Random(seed + f * 7);
            BufferedImage o = copy(face);
            // BASIL's face in a band or two, where hers is.
            for (int i = 0; basil != null && i < 1 + f; i++) {
                int y = 30 + r.nextInt(50), h = 4 + r.nextInt(8);
                for (int yy = y; yy < Math.min(S, y + h); yy++) for (int x = 20; x < 90; x++) {
                    int c = basil.getRGB(x, yy);
                    if ((c >>> 24) >= 128 && (o.getRGB(x, yy) >>> 24) >= 128) o.setRGB(x, yy, c);
                }
            }
            // Rows slid, a smear, a dark block.
            BufferedImage snap = copy(o);
            for (int i = 0; i < 6; i++) {
                int y = r.nextInt(S - 6), h = 2 + r.nextInt(6), dx = (r.nextBoolean() ? 1 : -1) * (2 + r.nextInt(6));
                for (int yy = y; yy < y + h; yy++) for (int x = 0; x < S; x++) o.setRGB(x, yy, snap.getRGB(Math.floorMod(x - dx, S), yy));
            }
            int sy = 20 + r.nextInt(60), sx = 30 + r.nextInt(40), c = o.getRGB(sx, sy);
            for (int x = sx; x < Math.min(S, sx + 25); x++) o.setRGB(x, sy, c);
            int bx = r.nextInt(70), by = r.nextInt(90);
            for (int y = by; y < by + 4; y++) for (int x = bx; x < bx + 20; x++) if ((o.getRGB(x, y) >>> 24) >= 128) o.setRGB(x, y, DARK);
            // Cyan / magenta fringes.
            BufferedImage fr = copy(o);
            for (int y = 0; y < S; y++) for (int x = 1; x < S - 1; x++) {
                boolean in = (o.getRGB(x, y) >>> 24) >= 128;
                if (!in && (o.getRGB(x + 1, y) >>> 24) >= 128) fr.setRGB(x, y, CYAN);
                else if (!in && (o.getRGB(x - 1, y) >>> 24) >= 128) fr.setRGB(x, y, MAGENTA);
            }
            out.getGraphics().drawImage(fr, 0, f * S, null);
        }
        return out;
    }

    static BufferedImage copy(BufferedImage b) {
        BufferedImage o = new BufferedImage(b.getWidth(), b.getHeight(), BufferedImage.TYPE_INT_ARGB);
        o.getGraphics().drawImage(b, 0, 0, null);
        return o;
    }
}
