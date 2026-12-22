import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * The OLD SHOE's picture without the three tufts of the clearing's grass that OMORI draws over its sole (the user,
 * 2026-12-22: "hay algunas partes de la bota que tienen restos de cesped [...] eliminalos manteniendo el patron del
 * pixelart"): in 3D the shoe stands free of the ground and they hung from it. Where each was, the sole goes on as it is
 * drawn beside it: its pink, its white rim a step down every two or three pixels, its dark line under it.
 *
 * <pre>java ShoeGrass.java src/main/resources/assets/omori/textures/headspace   (97_things, 97_s1_things, 97_s2_things; again: the same)</pre>
 */
public class ShoeGrass {
    /** Each picture and where the shoe is in it. */
    static final Object[][] SHOES = {{"97_things", 97, 73}, {"97_s1_things", 1, 1}, {"97_s2_things", 1, 1}};
    /** Rows drawn again: x, y in the shoe, then its pixels: # its dark line, a its white rim, b the line in it, c its pink, p the heel's purple, . nothing. */
    static final Object[][] ROWS = {
            // Under the toe.
            {3, 89, "...##aaabbcc"}, {3, 90, ".....##aaabbb"}, {5, 91, ".....###aaa"}, {13, 92, "##"},
            // Right of the door.
            {58, 83, "ccccccbbbaaaa###"}, {58, 84, "ccbbbaaaa####.."}, {58, 85, "bbaa###......."},
            // Under the heel.
            {112, 55, "ppp#..."}, {103, 56, "#########pp#...."}, {102, 57, "############....."}};

    public static void main(String[] args) throws Exception {
        for (Object[] shoe : SHOES) {
            File file = new File(args[0], shoe[0] + ".png");
            BufferedImage img = ImageIO.read(file);
            int x0 = (int) shoe[1], y0 = (int) shoe[2], changed = 0;
            int dark = img.getRGB(x0, y0 + 80), rim = img.getRGB(x0 + 20, y0 + 92), line = img.getRGB(x0 + 16, y0 + 91), pink = img.getRGB(x0 + 16, y0 + 89),
                    purple = img.getRGB(x0 + 112, y0 + 54);
            for (Object[] row : ROWS) {
                String pixels = (String) row[2];
                for (int i = 0; i < pixels.length(); i++) {
                    int colour = switch (pixels.charAt(i)) {
                        case '#' -> dark;
                        case 'a' -> rim;
                        case 'b' -> line;
                        case 'c' -> pink;
                        case 'p' -> purple;
                        default -> 0;
                    };
                    int x = x0 + (int) row[0] + i, y = y0 + (int) row[1];
                    if (img.getRGB(x, y) != colour) {
                        img.setRGB(x, y, colour);
                        changed++;
                    }
                }
            }
            ImageIO.write(img, "png", file);
            System.out.println(shoe[0] + ": " + changed + " px");
        }
    }
}
