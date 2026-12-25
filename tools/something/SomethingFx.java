import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * SOMETHING's sheet for its chase: the same, with the pupil of its walking frames filled in, so that the chase draws that
 * pupil itself, turned on OMORI (client/SomethingChaseFigure). Run from the repo's root: java tools/something/SomethingFx.java
 */
public class SomethingFx {
    static final String DIR = "src/main/resources/assets/omori/textures/entity/";

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(DIR + "something_stalker.png"));
        BufferedImage out = new BufferedImage(sheet.getWidth(), sheet.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.createGraphics().drawImage(sheet, 0, 0, null);
        // (Its three walking frames; their pupil: 3 x 4 pixels from 14, 13.)
        for (int frame = 0; frame < 3; frame++) {
            for (int y = 13; y < 17; y++) {
                for (int x = 14; x < 17; x++) {
                    out.setRGB(frame * 32 + x, y, 0xFFFFFFFF);
                }
            }
        }
        ImageIO.write(out, "png", new File(DIR + "something_chase.png"));
        System.out.println("something_chase.png");
    }
}
