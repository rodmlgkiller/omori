import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * One of OMORI's maps as OMORI draws it, to read before anything is decided about it:
 * MapRender <dl> <mapId> <outDir> [x,y ...]
 * (dl: OMORI's files laid out as in its repo: maps/map<id>.json, the tilesets' maps/*.json and img/tilesets/*.png it
 * names, and data/Map<NNN>.json for its events.)
 *
 * <id>_all.png: all its layers of tiles, the first under the others. <id>_L<n>_<layer>.png: each layer alone, on purple
 * (what it leaves see-through shows). <id>_grid.png: twice the size, with the tiles' grid and numbers and its events'
 * ids where they are; <id>_grid_collision.png: the same under OMORI's collision tiles.
 * With tiles after the folder, no pictures: what every layer lays on each of them (tileset and the tile's number in it).
 */
public class MapRender {
    public static void main(String[] a) throws Exception {
        Path dl = Path.of(a[0]), out = Path.of(a[2]);
        String id = a[1];
        Tmap m = Tmap.load(dl, id);
        if (a.length > 3) {
            for (int k = 3; k < a.length; k++) {
                int x = Integer.parseInt(a[k].split(",")[0]), y = Integer.parseInt(a[k].split(",")[1]);
                StringBuilder sb = new StringBuilder(x + "," + y + ":");
                for (String layer : m.layers.keySet()) {
                    long g = m.gid(layer, x, y);
                    if (g != 0) {
                        sb.append("  ").append(layer).append(" = ").append(m.set(g).name()).append(':').append(g - m.set(g).first());
                    }
                }
                System.out.println(sb);
            }
            return;
        }
        Files.createDirectories(out);
        int w = m.w * 32, h = m.h * 32, n = 0;
        Img all = Img.flat(w, h, 0xFF000000);
        for (String layer : m.layers.keySet()) {
            n++;
            if (layer.equals(m.collision) || layer.startsWith("Region")) {
                continue;
            }
            Img one = m.layer(layer);
            if (one.blank()) {
                continue;
            }
            all.blit(one, 0, 0);
            Img.flat(w, h, 0xFF460046).blit(one, 0, 0).write(out.resolve(String.format("%s_L%02d_%s.png", id, n, layer.replaceAll("[^A-Za-z0-9]+", "_"))));
        }
        all.write(out.resolve(id + "_all.png"));
        BufferedImage shut = all.image();
        if (m.collision != null) {
            Graphics2D g = shut.createGraphics();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.55F));
            g.drawImage(m.layer(m.collision).image(), 0, 0, null);
            g.dispose();
        }
        Path data = dl.resolve("data/Map" + String.format("%03d", Integer.parseInt(id)) + ".json");
        for (int pass = 0; pass < 2; pass++) {
            BufferedImage grid = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = grid.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(pass == 0 ? all.image() : shut, 0, 0, w * 2, h * 2, null);
            g.setColor(new Color(255, 255, 0, 70));
            for (int x = 0; x <= m.w; x++) {
                g.drawLine(x * 64, 0, x * 64, h * 2);
            }
            for (int y = 0; y <= m.h; y++) {
                g.drawLine(0, y * 64, w * 2, y * 64);
            }
            g.setFont(new Font("SansSerif", Font.BOLD, 11));
            for (int y = 0; y < m.h; y++) {
                for (int x = 0; x < m.w; x++) {
                    if (x % 2 == 0 && y % 2 == 0 || x == 0 || y == 0) {
                        g.setColor(Color.BLACK);
                        g.drawString(x + "," + y, x * 64 + 3, y * 64 + 13);
                        g.setColor(Color.YELLOW);
                        g.drawString(x + "," + y, x * 64 + 2, y * 64 + 12);
                    }
                }
            }
            if (Files.exists(data)) {
                g.setFont(new Font("SansSerif", Font.BOLD, 13));
                g.setStroke(new BasicStroke(2));
                for (JsonElement e : JsonParser.parseString(Files.readString(data)).getAsJsonObject().getAsJsonArray("events")) {
                    if (e.isJsonNull()) {
                        continue;
                    }
                    JsonObject ev = e.getAsJsonObject();
                    int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt();
                    g.setColor(new Color(0, 255, 255, 200));
                    g.drawRect(x * 64 + 2, y * 64 + 2, 60, 60);
                    g.setColor(Color.BLACK);
                    g.drawString("E" + ev.get("id").getAsInt(), x * 64 + 6, y * 64 + 56);
                    g.setColor(Color.CYAN);
                    g.drawString("E" + ev.get("id").getAsInt(), x * 64 + 5, y * 64 + 55);
                }
            }
            g.dispose();
            ImageIO.write(grid, "png", out.resolve(id + (pass == 0 ? "_grid.png" : "_grid_collision.png")).toFile());
        }
        System.out.println("map " + id + ", " + m.w + " x " + m.h + " tiles, layers " + m.layers.keySet() + " -> " + out);
    }
}
