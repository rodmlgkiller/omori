import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * ATTACK UP's icon (textures/mob_effect/attack_up.png) out of the mod's others: ATTACK DOWN's sword with the hand that
 * points up of DEFENSE UP and SPEED UP. The hand of each kind is what its icons have the same on them; what ATTACK DOWN's
 * hid of the sword is the sword's own, from further along it (it lies on the diagonal).
 *   java tools/AttackUpIcon.java src/main/resources/assets/omori/textures/mob_effect
 */
class AttackUpIcon {
    public static void main(String[] a) throws Exception {
        BufferedImage attack = read(a[0], "attack_down"), defense = read(a[0], "defense_down"), speed = read(a[0], "speed_down");
        BufferedImage defenseUp = read(a[0], "defense_up"), speedUp = read(a[0], "speed_up");
        int w = attack.getWidth(), h = attack.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean[][] down = new boolean[w][h];
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int p = attack.getRGB(x, y);
            // (Its rim is mixed with what is under it: told by its red.)
            boolean red = (p >> 16 & 255) - (p >> 8 & 255) > 25 && Math.abs((p >> 8 & 255) - (p & 255)) < 24;
            if (p >>> 24 > 0 && (red || p == defense.getRGB(x, y) && p == speed.getRGB(x, y))) {
                down[x][y] = true;
            }
        }
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int up = defenseUp.getRGB(x, y);
            if (up >>> 24 > 0 && up == speedUp.getRGB(x, y)) {
                out.setRGB(x, y, up);
            } else if (!down[x][y]) {
                out.setRGB(x, y, attack.getRGB(x, y));
            } else {
                // Up the blade by the picture's own steps (2 px), the first that shows.
                for (int k = 2; x + k < w && y - k >= 0; k += 2) {
                    if (!down[x + k][y - k]) {
                        out.setRGB(x, y, attack.getRGB(x + k, y - k));
                        break;
                    }
                }
            }
        }
        ImageIO.write(out, "png", new File(a[0], "attack_up.png"));
    }

    static BufferedImage read(String dir, String name) throws Exception {
        return ImageIO.read(new File(dir, name + ".png"));
    }
}
