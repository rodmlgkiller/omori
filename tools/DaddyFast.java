import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * The "quicker" sign beside DADDY LONGLEGS's countdown and times (TV GIRL's speeding him up: headspace/DaddyLongLegs.fast):
 * two plain arrows, 11 x 9 pixels, white (coloured as it is drawn).
 * Run: java tools/DaddyFast.java src/main/resources/assets/omori/textures/headspace/daddy_fast.png
 */
public class DaddyFast {
    public static void main(String[] args) throws Exception {
        BufferedImage out = new BufferedImage(11, 9, BufferedImage.TYPE_INT_ARGB);
        for (int arrow = 0; arrow < 2; arrow++) {
            for (int y = 0; y < 9; y++) {
                int wide = 5 - Math.abs(4 - y);
                for (int x = 0; x < wide; x++) {
                    out.setRGB(arrow * 6 + x, y, 0xFFFFFFFF);
                }
            }
        }
        ImageIO.write(out, "png", new File(args[0]));
    }
}
