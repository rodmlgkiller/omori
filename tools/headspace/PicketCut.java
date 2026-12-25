import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The TRAIN STATION's picket fences (map 105's style 8 pieces) as the fences of BASIL's crops (the user, 2026-12-25):
 * OMORI's own picket (9 x 20 px) and rail (7 x 8), out of a crop plot's picture of map 95, copied into free room of map
 * 105's things, and each piece told to look for them there (HeadspaceAnchorRenderer.addPicket; the piece's own place,
 * size and collision stay).
 * <p>
 * java PicketCut.java &lt;assets/omori&gt;: map 105's picture and json written again. Done already: the same. (After Hs.java.)
 */
public class PicketCut {
    /** Where they go in map 105's things: the picket at the left, the rail beside it, as high as between two pickets. */
    static final int U = 0, V = 480, W = 16, H = 20;

    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0]);
        File from = assets.resolve("textures/headspace/95_things.png").toFile(), to = assets.resolve("textures/headspace/105_things.png").toFile();
        Path json = assets.resolve("headspace/105.json");
        Matcher plot = Pattern.compile("\\[(\\d+),(\\d+),224,192,\\d+,\\d+,\\d+,\\d+,7]").matcher(Files.readString(assets.resolve("headspace/95.json")));
        if (!plot.find()) {
            throw new IllegalStateException("no crop plot on map 95");
        }
        int u = Integer.parseInt(plot.group(1)), v = Integer.parseInt(plot.group(2));
        BufferedImage crops = ImageIO.read(from), in = ImageIO.read(to);
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.setRGB(0, 0, in.getWidth(), in.getHeight(), in.getRGB(0, 0, in.getWidth(), in.getHeight(), null, 0, in.getWidth()), 0, in.getWidth());
        String text = Files.readString(json);
        Matcher piece = Pattern.compile("\\[\\d+,\\d+,2,1(,\\d+,\\d+,\\d+,\\d+,8])").matcher(text);
        StringBuilder written = new StringBuilder();
        int n = 0;
        boolean cut = text.contains("[" + U + "," + V + ",2,1,");
        while (piece.find()) {
            piece.appendReplacement(written, Matcher.quoteReplacement("[" + U + "," + V + ",2,1" + piece.group(1)));
            n++;
        }
        piece.appendTail(written);
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                if (!cut && out.getRGB(U + x, V + y) >>> 24 != 0) {
                    throw new IllegalStateException("no room at " + (U + x) + "," + (V + y));
                }
                int c = x < 9 ? crops.getRGB(u + 27 + x, v + 5 + y) : y >= 7 && y < 15 ? crops.getRGB(u + 36 + x - 9, v + 12 + y - 7) : 0;
                out.setRGB(U + x, V + y, c);
            }
        }
        ImageIO.write(out, "png", to);
        Files.writeString(json, written.toString());
        System.out.println(n + " pieces of fence, their picket and rail at " + U + "," + V);
    }
}
