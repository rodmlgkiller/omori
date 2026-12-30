import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The faces STRANGER's last stand shows in OMORI's portrait (client/EmotionPortraitLayer), from OmoriSource's
 * project/img/system/faceset, three 106x106 frames a row:
 *
 * <ul>
 * <li>OMORI's own AFRAID: row 7 of 01_OMORI_BATTLE.png. The game never shows it (OMORI cannot be AFRAID there, and the
 * state's own StateFaceIndex, 3, is the face of its second chance on that sheet); the user pointed at it (2026-12-30,
 * the wiki's "OMORI AFRAID (UNUSED)": "omori si tiene una cara de afraid").</li>
 * <li>SUNNY's AFRAID and STRESSED OUT: rows 3 and 14 of 01_FA_OMORI_BATTLE.png, as project/data/States.json's
 * StateFaceIndex has them.</li>
 * </ul>
 *
 * <pre>java tools/LastStandArt.java &lt;folder with those pngs&gt; &lt;src/main/resources&gt;</pre>
 */
public final class LastStandArt {

    private static final int FRAME = 106, FRAMES = 3;

    public static void main(String[] args) throws Exception {
        rows(new File(args[0], "01_OMORI_BATTLE.png"), new int[]{7}, new File(args[1], "assets/omori/textures/battle/omori_afraid.png"));
        rows(new File(args[0], "01_FA_OMORI_BATTLE.png"), new int[]{3, 14}, new File(args[1], "assets/omori/textures/battle/sunny_faces.png"));
    }

    /** Those rows of that sheet, one under another. */
    private static void rows(File from, int[] rows, File to) throws Exception {
        BufferedImage sheet = ImageIO.read(from);
        BufferedImage out = new BufferedImage(FRAMES * FRAME, rows.length * FRAME, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        for (int i = 0; i < rows.length; i++) {
            int y = rows[i] * FRAME;
            g.drawImage(sheet, 0, i * FRAME, FRAMES * FRAME, (i + 1) * FRAME, 0, y, FRAMES * FRAME, y + FRAME, null);
        }
        g.dispose();
        ImageIO.write(out, "png", to);
        System.out.println("wrote " + to + " " + out.getWidth() + "x" + out.getHeight());
    }
}
