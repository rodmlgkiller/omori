import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * GreyDigits.java: the digits a mistimed cut's damage is shown in (the follow-up FINAL STRIKE's: followup/StrikeTiming;
 * popup/Popup.HP_WEAK; the user's: "su damage prop sera gris"): OMORI's own red digits of the mod's textures/combat.png
 * (the row HP damage is shown in), each pixel grey by how much red it has (their fill's red is their light: a plain
 * grey of a red is dark and flat), as see-through as it was. The same strip textures/crit_digits.png is: 325 x 38, from
 * combat.png's u = 970.
 * args: the mod's assets/omori directory
 */
public class GreyDigits {

    static final int U = 970, V = 1157, W = 325, H = 38;
    /** How light the lightest of it is (a digit's fill), and how much of a pixel's grey is its red (the rest: its green and blue). */
    static final double LIGHT = 0.78, RED = 0.72;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        BufferedImage combat = ImageIO.read(new File(assets, "textures/combat.png"));
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int p = combat.getRGB(U + x, V + y);
                double grey = (RED * (p >> 16 & 255) + (1 - RED) * ((p >> 8 & 255) + (p & 255)) / 2.0) / 255;
                int value = (int) Math.round(255 * Math.min(1, grey) * LIGHT);
                out.setRGB(x, y, p & 0xFF000000 | value << 16 | value << 8 | value);
            }
        }
        ImageIO.write(out, "png", new File(assets, "textures/grey_digits.png"));
        System.out.println("grey_digits.png (" + W + "x" + H + ")");
    }
}
