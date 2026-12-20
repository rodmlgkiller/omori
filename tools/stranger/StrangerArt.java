import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * STRANGER in BASIL's house (headspace/Stranger) drawn at 70 % (the user, 2026-12-20: "stranger estara a un 70% de
 * opacidad"): OMORI's own $basil_shadow (textures/blackspace/characters/basil_shadow.png, black at 143 of 255, 56 %),
 * every pixel the same, only seen more: its alpha times 0.70 / (143 / 255). Run from the mod's folder:
 *
 *     java tools/stranger/StrangerArt.java
 *
 * writes textures/blackspace/characters/stranger.png.
 */
public class StrangerArt {
    static final String DIR = "src/main/resources/assets/omori/textures/blackspace/characters/";
    static final float OPACITY = 0.70F, DRAWN = 143 / 255F;

    public static void main(String[] args) throws Exception {
        BufferedImage in = ImageIO.read(new File(DIR + "basil_shadow.png"));
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        int shown = 0;
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y), a = c >>> 24;
                if (a > 0) {
                    a = Math.min(255, Math.round(a * OPACITY / DRAWN));
                    shown++;
                }
                out.setRGB(x, y, a << 24 | c & 0xFFFFFF);
            }
        }
        ImageIO.write(out, "png", new File(DIR + "stranger.png"));
        System.out.println("stranger.png: " + shown + " pixels, alpha " + Math.round(143 * OPACITY / DRAWN) + " of 255");
    }
}
