import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * NORTH COAST's pier ladder (map 90) standing in 3D. OMORI draws the ladder down into the sea at its pier's end on the
 * sea's tile north of the pier (one of that tile's layers, over the moving sea: Moving.java's), so in 3D it lay flat on
 * the water. It goes out of the ground: that tile moves as the sea round it (its kind the sea's own, without the
 * ladder's layer) and its ground picture is the sea's first frame; its picture goes into the things atlas (where the
 * atlas has room) and it stands there as a thing of its own (HsMap.Thing.pierLadder, style 18) at the pier's end, which
 * HeadspaceAnchorRenderer builds going down into the sea. Run after Hs and Moving on map 90 (does nothing if it stands).
 * <p>
 * Usage: java -cp gson.jar PierLadder.java &lt;omori/src/main/resources/assets/omori&gt; 90 9 6
 */
public class PierLadder {

    static final int T = 32, STYLE = 18;

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        int id = Integer.parseInt(a[1]), tx = Integer.parseInt(a[2]), ty = Integer.parseInt(a[3]);
        Path mapFile = res.resolve("headspace/" + id + ".json"), movingFile = res.resolve("headspace/" + id + "_moving.json");
        Path groundFile = res.resolve("textures/headspace/" + id + ".png"), atlasFile = res.resolve("textures/headspace/" + id + "_things.png");
        Path cellsFile = res.resolve("textures/headspace/" + id + "_moving.png");
        String mapText = Files.readString(mapFile), movingText = Files.readString(movingFile);
        JsonObject map = JsonParser.parseString(mapText).getAsJsonObject(), moving = JsonParser.parseString(movingText).getAsJsonObject();
        JsonArray things = map.getAsJsonArray("things");
        for (JsonElement e : things) {
            if (e.getAsJsonArray().get(8).getAsInt() == STYLE) {
                System.out.printf("map %d: its pier ladder stands already%n", id);
                return;
            }
        }
        // The tile's moving layers: the sea's, then the ladder's (one still drawing).
        JsonArray kinds = moving.getAsJsonArray("kinds"), tiles = moving.getAsJsonArray("tiles");
        JsonArray tile = null;
        for (JsonElement e : tiles) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(0).getAsInt() == tx && t.get(1).getAsInt() == ty) tile = t;
        }
        if (tile == null) throw new IllegalStateException("tile " + tx + "," + ty + " doesn't move");
        JsonArray layers = kinds.get(tile.get(2).getAsInt()).getAsJsonArray();
        if (layers.size() != 2 || layers.get(1).getAsJsonArray().size() != 1) throw new IllegalStateException("tile " + tx + "," + ty + " isn't the sea and a ladder: " + layers);
        int ladderCell = layers.get(1).getAsJsonArray().get(0).getAsJsonArray().get(0).getAsInt();
        int sea = -1;
        for (int k = 0; k < kinds.size(); k++) {
            JsonArray other = kinds.get(k).getAsJsonArray();
            if (other.size() == 1 && other.get(0).equals(layers.get(0))) sea = k;
        }
        if (sea < 0) throw new IllegalStateException("no kind of only the sea");
        tile.set(2, new com.google.gson.JsonPrimitive(sea));
        // The ladder's picture (its cell's drawn pixels), and the sea's first frame.
        BufferedImage cells = ImageIO.read(cellsFile.toFile());
        int row = cells.getWidth() / T, cx = ladderCell % row * T, cy = ladderCell / row * T;
        int x0 = T, y0 = T, x1 = -1, y1 = -1;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if ((cells.getRGB(cx + x, cy + y) >>> 24) == 0) continue;
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        int seaCell = layers.get(0).getAsJsonArray().get(0).getAsJsonArray().get(0).getAsInt();
        BufferedImage ground = ImageIO.read(groundFile.toFile());
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            ground.setRGB(tx * T + x, ty * T + y, cells.getRGB(seaCell % row * T + x, seaCell / row * T + y));
        }
        // Into the atlas where it has room (a pixel clear all round).
        BufferedImage atlas = ImageIO.read(atlasFile.toFile());
        int[] at = room(atlas, w + 2, h + 2);
        if (at == null) throw new IllegalStateException("no room in the atlas for " + w + " x " + h);
        int u = at[0] + 1, v = at[1] + 1;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) atlas.setRGB(u + x, v + y, cells.getRGB(cx + x0 + x, cy + y0 + y));
        // Standing on the tile's south side: the pier's end.
        JsonArray thing = new JsonArray();
        for (int n : new int[]{u, v, w, h, tx * T + x0, ty * T + y0, (ty + 1) * T, 0, STYLE}) thing.add(n);
        things.add(thing);
        ImageIO.write(ground, "png", groundFile.toFile());
        ImageIO.write(atlas, "png", atlasFile.toFile());
        Files.writeString(movingFile, moving.toString() + (movingText.endsWith("\n") ? "\n" : ""));
        Files.writeString(mapFile, map.toString() + (mapText.endsWith("\n") ? "\n" : ""));
        System.out.printf("map %d: its pier ladder (%d x %d, atlas %d,%d) stands at tile %d,%d's south side; that tile moves as the sea (kind %d)%n",
                id, w, h, u, v, tx, ty, sea);
    }

    /** The first place (by rows, from the bottom right) where the atlas is clear for w x h. */
    static int[] room(BufferedImage atlas, int w, int h) {
        for (int y = atlas.getHeight() - h; y >= 0; y--) {
            for (int x = atlas.getWidth() - w; x >= 0; x--) {
                if (clear(atlas, x, y, w, h)) return new int[]{x, y};
            }
        }
        return null;
    }

    static boolean clear(BufferedImage atlas, int x0, int y0, int w, int h) {
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) if ((atlas.getRGB(x, y) >>> 24) != 0) return false;
        return true;
    }
}
