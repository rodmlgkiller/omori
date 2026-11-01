import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A world entrance's flag (TV GIRL'S REMOTE EXECUTOR, WORLD ENTRANCE MANIPULATOR): Minesweeper's flag in 3D, a sixteenth
 * of a block a pixel: its black stand of two steps, its black pole, its red pennant pointing away from it (rows of
 * pixels, widest in the middle), a pixel thick. Writes its texture (swatches of its colours, 4 x 4 each) and its block
 * model (boxes, each face on its swatch). args: texture.png model.json
 */
public class EntranceFlag {

    /** Swatches: [x, y] in the texture (4 x 4 px each) and their colour. */
    static final int[][] SWATCHES = {
            {0, 0, 0xFF19181F}, // black
            {4, 0, 0xFF34323C}, // the stand's sides
            {8, 0, 0xFFE3242B}, // red
            {12, 0, 0xFFA3161C}, // red, its underside
            {0, 4, 0xFFFF6464}, // red, lit (its tops)
            {4, 4, 0xFF4A4752}, // the pole, lit
    };
    static final int BLACK = 0, STAND = 1, RED = 2, RED_DARK = 3, RED_LIT = 4, POLE = 5;

    record Box(String name, double[] from, double[] to, int side, int top, int bottom) {
    }

    public static void main(String[] a) throws Exception {
        BufferedImage texture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int[] swatch : SWATCHES) {
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    texture.setRGB(swatch[0] + x, swatch[1] + y, swatch[2]);
                }
            }
        }
        ImageIO.write(texture, "png", new File(a[0]));

        List<Box> boxes = new ArrayList<>();
        boxes.add(new Box("stand", new double[]{3, 0, 3}, new double[]{13, 1.5, 13}, STAND, BLACK, BLACK));
        boxes.add(new Box("stand top", new double[]{5, 1.5, 5}, new double[]{11, 3, 11}, STAND, BLACK, BLACK));
        boxes.add(new Box("pole", new double[]{7.25, 3, 7.25}, new double[]{8.75, 15.5, 8.75}, BLACK, POLE, BLACK));
        // The pennant, from the pole towards -x: its rows' reach, top to bottom.
        double[] reach = {1.35, 2.85, 4.35, 2.85, 1.35};
        double rowH = 1.2, top = 15.2;
        for (int i = 0; i < reach.length; i++) {
            double y1 = top - i * rowH, y0 = y1 - rowH;
            boxes.add(new Box("pennant " + i, new double[]{7.25 - reach[i], y0, 7.4}, new double[]{7.25, y1, 8.6}, RED, RED_LIT, RED_DARK));
        }

        StringBuilder json = new StringBuilder();
        json.append("{\n  \"_how\": \"tools/EntranceFlag: Minesweeper's flag, a world entrance's (tvgirl/EntranceFlagBlock).\",\n");
        json.append("  \"ambientocclusion\": false,\n");
        json.append("  \"textures\": {\"flag\": \"omori:block/entrance_flag\", \"particle\": \"omori:block/entrance_flag\"},\n");
        json.append("  \"elements\": [\n");
        for (int i = 0; i < boxes.size(); i++) {
            Box b = boxes.get(i);
            json.append("    {\"__comment\": \"").append(b.name).append("\", \"from\": ").append(vec(b.from)).append(", \"to\": ").append(vec(b.to))
                    .append(", \"faces\": {");
            String[] faces = {"north", "south", "west", "east", "up", "down"};
            for (int f = 0; f < faces.length; f++) {
                int swatch = faces[f].equals("up") ? b.top : faces[f].equals("down") ? b.bottom : b.side;
                int[] s = SWATCHES[swatch];
                json.append(String.format(Locale.ROOT, "\"%s\": {\"uv\": [%.1f, %.1f, %.1f, %.1f], \"texture\": \"#flag\"}", faces[f],
                        s[0] + 0.5, s[1] + 0.5, s[0] + 3.5, s[1] + 3.5));
                json.append(f < faces.length - 1 ? ", " : "");
            }
            json.append("}}").append(i < boxes.size() - 1 ? ",\n" : "\n");
        }
        json.append("  ]\n}\n");
        Files.writeString(new File(a[1]).toPath(), json.toString());
    }

    static String vec(double[] v) {
        return String.format(Locale.ROOT, "[%s, %s, %s]", num(v[0]), num(v[1]), num(v[2]));
    }

    static String num(double d) {
        return d == Math.rint(d) ? String.valueOf((int) d) : String.format(Locale.ROOT, "%.2f", d);
    }
}
