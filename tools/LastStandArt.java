import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The faces STRANGER's last stand shows in OMORI's portrait besides OMORI's own (client/EmotionPortraitLayer): SUNNY's
 * AFRAID and STRESSED OUT, from OmoriSource's project/img/system/faceset/01_FA_OMORI_BATTLE.png (their rows 3 and 14,
 * as project/data/States.json's StateFaceIndex has them: three 106x106 frames a row).
 *
 * <pre>java tools/LastStandArt.java &lt;folder with that png&gt; &lt;src/main/resources&gt;</pre>
 */
public final class LastStandArt {

    private static final int FRAME = 106, FRAMES = 3;
    private static final int[] ROWS = {3, 14};

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(args[0], "01_FA_OMORI_BATTLE.png"));
        BufferedImage out = new BufferedImage(FRAMES * FRAME, ROWS.length * FRAME, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        for (int i = 0; i < ROWS.length; i++) {
            int y = ROWS[i] * FRAME;
            g.drawImage(sheet, 0, i * FRAME, FRAMES * FRAME, (i + 1) * FRAME, 0, y, FRAMES * FRAME, y + FRAME, null);
        }
        g.dispose();
        File to = new File(args[1], "assets/omori/textures/battle/sunny_faces.png");
        ImageIO.write(out, "png", to);
        System.out.println("wrote " + to + " " + out.getWidth() + "x" + out.getHeight());
    }
}
