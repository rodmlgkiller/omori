import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * Some of a map's ground tiles drawn again as OMORI's floor is there (its layers under ABOVE ALL, as Hs and Moving take
 * them: not what stands up, nor lights), without the tiles Moving.HIDDEN leaves out of that map (seen in 3D where OMORI's
 * canopy hid them, or drawn over what should go on): their first frames, over the ground's picture at those tiles. Or, as
 * x,y=sx,sy, the ground's own tile sx, sy copied there (where OMORI's floor goes on unlike what is round it). Run
 * Moving.java on the map afterwards.
 * <p>
 * Usage: javac -cp gson.jar -d cls Tiled.java Hs.java Moving.java Repaint.java; java -cp "gson.jar;cls" Repaint &lt;workDir&gt;
 * &lt;omori/src/main/resources/assets/omori&gt; &lt;mapId&gt; x,y[=sx,sy]...
 */
public class Repaint {

    static final int T = 32;

    public static void main(String[] a) throws Exception {
        Tiled.dir = Path.of(a[0]);
        Path res = Path.of(a[1]);
        int id = Integer.parseInt(a[2]);
        Hs.MAP_ID = id;
        // (OMORI's map only when a tile is drawn from its floor: copies need nothing of it.)
        List<List<Moving.Op>> stacks = null;
        int w = 0;
        for (int i = 3; i < a.length && stacks == null; i++) {
            if (a[i].contains("=")) continue;
            JsonObject map = Tiled.json(Tiled.fetch("maps/map" + id + ".json", "map" + id + ".json"));
            w = map.get("width").getAsInt();
            stacks = Moving.stacks(map, w, map.get("height").getAsInt());
        }
        Path file = res.resolve("textures/headspace/" + id + ".png");
        BufferedImage ground = ImageIO.read(file.toFile());
        for (int i = 3; i < a.length; i++) {
            String[] parts = a[i].split("="), xy = parts[0].split(",");
            int tx = Integer.parseInt(xy[0]), ty = Integer.parseInt(xy[1]);
            int[] drawn;
            if (parts.length > 1) {
                String[] from = parts[1].split(",");
                int sx = Integer.parseInt(from[0]), sy = Integer.parseInt(from[1]);
                drawn = ground.getRGB(sx * T, sy * T, T, T, null, 0, T);
            } else {
                drawn = Moving.composite(stacks.get(ty * w + tx), 0);
            }
            int changed = 0;
            for (int p = 0; p < T * T; p++) {
                if ((drawn[p] >>> 24) == 0) continue;
                if (ground.getRGB(tx * T + p % T, ty * T + p / T) != drawn[p]) changed++;
                ground.setRGB(tx * T + p % T, ty * T + p / T, drawn[p]);
            }
            System.out.printf("map %d tile %d,%d: %d pixels changed%n", id, tx, ty, changed);
        }
        ImageIO.write(ground, "png", file.toFile());
    }
}
