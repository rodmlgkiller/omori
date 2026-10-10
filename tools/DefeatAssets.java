import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * OMORI's PLOT ARMOR and defeat pictures for the mod, from OmoriSource:
 * <ul>
 *     <li>textures/battle/omori_extra_faces.png: OMORI's battle faces (img/faces/01_OMORI_BATTLE.png, 106 px, 3 frames a
 *     row) of "did not succumb" (row 3: $gameTemp._secondChance's statusFaceIndex) and of TOAST (row 8, the
 *     UNCONSCIOUS state's StateFaceIndex), one row each;</li>
 *     <li>textures/battle/faceset_extra.png: their backgrounds (img/system/faceset_states.png, 100 px, 4 a row):
 *     statusBackIndex 11 and UNCONSCIOUS's StateBackIndex 1;</li>
 *     <li>textures/effect/low_health.png: img/pictures/battle_lowhealth.png as it is (Sprite_BattleLowHpOverlay);</li>
 *     <li>textures/effect/defeat_arm.png: the left arm of img/animations/o_real_red_hands.png (x 0-191, y 40-159);</li>
 *     <li>textures/gui/plot_armor.png: the PLOT ARMOR heart beside the portrait (drawn here, 9 x 8): ready, used (empty),
 *     its grey fill (rising as it recharges) and a white heart for its glow, 17 px each.</li>
 * </ul>
 * Usage: DefeatAssets <01_OMORI_BATTLE.png> <faceset_states.png> <battle_lowhealth.png> <o_real_red_hands.png> <assets/omori dir>
 */
public class DefeatAssets {
    static final int FACE = 106, BACK = 100, BADGE_W = 9, BADGE_H = 8;

    public static void main(String[] a) throws Exception {
        File out = new File(a[4]);
        BufferedImage faces = ImageIO.read(new File(a[0]));
        BufferedImage extraFaces = new BufferedImage(FACE * 3, FACE * 2, BufferedImage.TYPE_INT_ARGB);
        copy(faces, 0, FACE * 3, extraFaces, 0, 0, FACE * 3, FACE);
        copy(faces, 0, FACE * 8, extraFaces, 0, FACE, FACE * 3, FACE);
        write(extraFaces, new File(out, "textures/battle/omori_extra_faces.png"));

        BufferedImage backs = ImageIO.read(new File(a[1]));
        BufferedImage extraBacks = new BufferedImage(BACK * 2, BACK, BufferedImage.TYPE_INT_ARGB);
        copy(backs, 11 % 4 * BACK, 11 / 4 * BACK, extraBacks, 0, 0, BACK, BACK);
        copy(backs, 1 % 4 * BACK, 1 / 4 * BACK, extraBacks, BACK, 0, BACK, BACK);
        write(extraBacks, new File(out, "textures/battle/faceset_extra.png"));

        write(argb(ImageIO.read(new File(a[2]))), new File(out, "textures/effect/low_health.png"));
        // One arm (its left one: the arm from the left, the hand at the right), cropped to it.
        write(argb(ImageIO.read(new File(a[3])).getSubimage(0, 40, 192, 120)), new File(out, "textures/effect/defeat_arm.png"));
        write(badges(), new File(out, "textures/gui/plot_armor.png"));
    }

    /** The heart in the badge's middle (7 x 6). */
    static final String[] HEART = {
            ".##.##.",
            "#######",
            "#######",
            ".#####.",
            "..###..",
            "...#..."};

    static BufferedImage badges() {
        BufferedImage o = new BufferedImage(BADGE_W * 4, BADGE_H, BufferedImage.TYPE_INT_ARGB);
        int outline = 0xB0000000, grey = 0xFF5A5A5A, light = 0xFFB4B4B4, hollow = 0x80000000;
        int red = 0xFFE0312E, dark = 0xFF8E1414, shine = 0xFFFF9A8C, white = 0xFFFFFFFF;
        for (int f = 0; f < 4; f++) {
            int x0 = f * BADGE_W;
            for (int y = 0; y < HEART.length; y++) for (int x = 0; x < HEART[y].length(); x++) {
                if (HEART[y].charAt(x) != '#') continue;
                boolean edge = isEdge(x, y);
                int c = switch (f) {
                    // Ready: OMORI's red HEART, darker at its rim, a glint at its top left.
                    case 0 -> (x == 1 && y == 1) ? shine : edge ? dark : red;
                    // Used: its rim, dim, see-through inside.
                    case 1 -> edge ? grey : hollow;
                    // Its fill coming back.
                    case 2 -> edge ? light : 0xFF8A8A8A;
                    default -> white;
                };
                o.setRGB(x0 + 1 + x, 1 + y, c);
            }
            // A thin dark outline round it, so it shows on anything (not on the white one, its glow).
            if (f < 3) {
                for (int y = 0; y < BADGE_H; y++) for (int x = 0; x < BADGE_W; x++) {
                    if ((o.getRGB(x0 + x, y) >>> 24) != 0) continue;
                    int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
                    for (int[] p : around) {
                        int hx = p[0] - 1, hy = p[1] - 1;
                        if (hy >= 0 && hy < HEART.length && hx >= 0 && hx < HEART[hy].length() && HEART[hy].charAt(hx) == '#') {
                            o.setRGB(x0 + x, y, outline);
                            break;
                        }
                    }
                }
            }
        }
        return o;
    }

    static boolean isEdge(int x, int y) {
        int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
        for (int[] p : around) {
            if (p[1] < 0 || p[1] >= HEART.length || p[0] < 0 || p[0] >= HEART[p[1]].length() || HEART[p[1]].charAt(p[0]) != '#') return true;
        }
        return false;
    }

    static void copy(BufferedImage from, int fx, int fy, BufferedImage to, int tx, int ty, int w, int h) {
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) to.setRGB(tx + x, ty + y, from.getRGB(fx + x, fy + y));
    }

    static BufferedImage argb(BufferedImage s) {
        BufferedImage o = new BufferedImage(s.getWidth(), s.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < s.getHeight(); y++) for (int x = 0; x < s.getWidth(); x++) o.setRGB(x, y, s.getRGB(x, y));
        return o;
    }

    static void write(BufferedImage image, File file) throws Exception {
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
    }
}
