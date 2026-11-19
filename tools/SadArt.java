import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The pictures of a SAD OMORI's follow-ups that are nobody's but the mod's own (followup/SadFollowUps; their bubbles are
 * tools/FollowUpArt's), all out of OMORI's own drop of JUICE (the one beside its JUICE bar: textures/combat.png, 14 x 14
 * at 30, 944) and its colours:
 * <ul>
 * <li>JUICE LEAK's picture among the effects (textures/mob_effect/juice_leak.png, 18 x 18): that drop, and two small ones
 * off it.</li>
 * <li>JUICE LEAK's drop over those whose JUICE leaks (textures/effect/juice_leak_drop.png; client/JuiceLeakMarkers): nine
 * pictures of 14 x 24 side by side: that drop, a small one growing under it, coming away and falling, eight pictures of
 * it; and that drop all white within its outline (what it goes for a moment as it loses JUICE).</li>
 * <li>A drop of JUICE on the ground (textures/entity/juice_drop.png; client/JuiceDropRenderer): two pictures of 8 x 8
 * side by side, the faces of the two cubes it is made of: its clear outside (its edges darker, a glint in its upper left
 * corner), and its solid inside (deeper).</li>
 * </ul>
 * args: the mod's assets/omori directory
 */
public class SadArt {

    /** OMORI's drop in textures/combat.png. */
    static final int DROP_X = 30, DROP_Y = 944, DROP = 14;
    /** Its colours: its outline, its JUICE, its JUICE where it is darker, lighter, and its glint. */
    static final int OUTLINE = 0xFF030B0C, JUICE = 0xFF20ABB2, DEEP = 0xFF14696F, LIGHT = 0xFF5FD8DE, GLINT = 0xFFC8F6F8;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        BufferedImage combat = ImageIO.read(new File(assets, "textures/combat.png"));
        BufferedImage drop = new BufferedImage(DROP, DROP, BufferedImage.TYPE_INT_ARGB);
        drop.getGraphics().drawImage(combat.getSubimage(DROP_X, DROP_Y, DROP, DROP), 0, 0, null);
        icon(drop, new File(assets, "textures/mob_effect/juice_leak.png"));
        marker(drop, new File(assets, "textures/effect/juice_leak_drop.png"));
        cube(new File(assets, "textures/entity/juice_drop.png"));
    }

    /** JUICE LEAK's picture among the effects: OMORI's drop, and two small ones off it, lower down. */
    static void icon(BufferedImage drop, File file) throws Exception {
        BufferedImage out = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(drop, 2, 0, null);
        // Two small ones off it (as BLEEDING's has: its own colours, no outline of their own).
        out.setRGB(15, 13, JUICE);
        out.setRGB(16, 13, JUICE);
        out.setRGB(15, 14, JUICE);
        out.setRGB(16, 14, DEEP);
        out.setRGB(8, 15, JUICE);
        out.setRGB(9, 15, JUICE);
        out.setRGB(8, 16, JUICE);
        out.setRGB(9, 16, DEEP);
        out.setRGB(1, 14, JUICE);
        out.setRGB(1, 15, DEEP);
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": 18x18");
    }

    /**
     * JUICE LEAK's drop over those that leak: OMORI's drop in the upper 14 rows of each picture; under it a small one:
     * swelling out of its foot (pictures 0 and 1), coming away (2), falling (3 to 6), gone as it is out of the picture
     * (7); and, last, the drop all white within its outline.
     */
    static void marker(BufferedImage drop, File file) throws Exception {
        int w = DROP, h = 24, drips = 8;
        BufferedImage out = new BufferedImage(w * (drips + 1), h, BufferedImage.TYPE_INT_ARGB);
        // Where the small one's top is in each picture (rows; -1: none), and how tall it is.
        int[] top = {13, 13, 14, 16, 18, 20, 22, -1}, tall = {1, 2, 3, 3, 3, 3, 2, 0};
        for (int f = 0; f <= drips; f++) {
            boolean white = f == drips;
            for (int y = 0; y < DROP; y++) {
                for (int x = 0; x < DROP; x++) {
                    int p = drop.getRGB(x, y);
                    if (p >>> 24 == 0) {
                        continue;
                    }
                    // (Its outline: what is as dark as its darkest. Within it, white in the last picture.)
                    boolean edge = (p >> 16 & 255) + (p >> 8 & 255) + (p & 255) < 3 * 0x30;
                    out.setRGB(f * w + x, y, white && !edge ? 0xFFFFFFFF : p);
                }
            }
            if (white || top[f] < 0) {
                continue;
            }
            // The small one: two pixels wide under its foot's middle, its last row darker.
            for (int row = 0; row < tall[f]; row++) {
                int y = top[f] + row;
                if (y >= h) {
                    break;
                }
                int colour = row == tall[f] - 1 && tall[f] > 1 ? DEEP : row == 0 && tall[f] > 2 ? LIGHT : JUICE;
                out.setRGB(f * w + 6, y, colour);
                out.setRGB(f * w + 7, y, colour);
            }
        }
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + out.getWidth() + "x" + out.getHeight() + " (" + (drips + 1) + " of " + w + "x" + h + ")");
    }

    /** A drop of JUICE on the ground: its two cubes' faces, 8 x 8 each: its clear outside, its solid inside. */
    static void cube(File file) throws Exception {
        BufferedImage out = new BufferedImage(16, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                boolean rim = x == 0 || y == 0 || x == 7 || y == 7;
                // Outside: its edges darker (a cube of it, seen through), lighter towards its upper left, a glint there.
                int outside = rim ? DEEP : x + y <= 4 ? LIGHT : JUICE;
                out.setRGB(x, y, outside);
                // Inside: deeper, its own edges darker still, a lighter corner.
                int inside = rim ? 0xFF0F4F54 : x + y <= 3 ? JUICE : 0xFF178289;
                out.setRGB(8 + x, y, inside);
            }
        }
        out.setRGB(1, 1, GLINT);
        out.setRGB(2, 1, GLINT);
        out.setRGB(1, 2, GLINT);
        out.setRGB(9, 1, LIGHT);
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": 16x8 (2 of 8x8)");
    }
}
