import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * A map's water sunk a block below its ground (HsMap.sunk: PYREFLY FOREST's river, its banks' faces standing round it
 * in 3D). Forest tiles ('#') that are only water (their layers moving, water, or banks) are water ('~') too. OMORI
 * draws the banks' faces flat over its water's tiles, among their moving layers (Moving.java's): on each
 * water tile ('~') only the layers that move, or are water themselves, are kept (the kind with just those, as the tiles
 * round have it, or a new one), and its ground picture is drawn again from them (their first frames). The banks' face
 * (16 rows of one of its moving cells, from the row given) goes into the things atlas where it has room, as the map's
 * "banks", the faces the renderer stands round the sunk water; and its bridges' side (16 rows of another cell over its
 * water), "bridges", under the edges of the ground over its water (a bridge).
 * <p>
 * Usage: java -cp gson.jar Sink.java &lt;omori/src/main/resources/assets/omori&gt; &lt;map&gt; &lt;bank cell&gt;:&lt;first row&gt;
 * [&lt;bridge cell&gt;:&lt;first row&gt;]
 */
public class Sink {

    static final int T = 32;
    /** PYREFLY FOREST's water (its frames, its ripples, its waterfall and foam). */
    static final Set<Integer> WATER = Set.of(0x39549E, 0x466CCC, 0x4470CD, 0x4876D7, 0x4579D7, 0x328FD7, 0x545EBE, 0x4B73D7,
            0x4E7DC2, 0x4560AE);

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        String id = a[1];
        String[] bank = a[2].split(":");
        Path mapFile = res.resolve("headspace/" + id + ".json"), movingFile = res.resolve("headspace/" + id + "_moving.json");
        Path groundFile = res.resolve("textures/headspace/" + id + ".png"), cellsFile = res.resolve("textures/headspace/" + id + "_moving.png");
        Path atlasFile = res.resolve("textures/headspace/" + id + "_things.png");
        String mapText = Files.readString(mapFile), movingText = Files.readString(movingFile);
        JsonObject map = JsonParser.parseString(mapText).getAsJsonObject(), moving = JsonParser.parseString(movingText).getAsJsonObject();
        BufferedImage cells = ImageIO.read(cellsFile.toFile()), ground = ImageIO.read(groundFile.toFile()), atlas = ImageIO.read(atlasFile.toFile());
        int row = cells.getWidth() / T;
        JsonArray rows = map.getAsJsonArray("cells"), kinds = moving.getAsJsonArray("kinds"), tiles = moving.getAsJsonArray("tiles");
        int changed = 0, wet = 0;
        // Water drawn on forest tiles ('#': OMORI's water where nobody walks, at the map's edges): water too ('~').
        for (JsonElement e : tiles) {
            JsonArray t = e.getAsJsonArray();
            int x = t.get(0).getAsInt(), y = t.get(1).getAsInt();
            if (rows.get(y).getAsString().charAt(x) != '#') continue;
            JsonArray layers = kinds.get(t.get(2).getAsInt()).getAsJsonArray();
            boolean water = layers.get(0).getAsJsonArray().size() > 1;
            for (JsonElement l : layers) {
                JsonArray frames = l.getAsJsonArray();
                int c = frames.get(0).getAsJsonArray().get(0).getAsInt();
                if (frames.size() == 1 && !water(cells, row, c) && !face(cells, row, c)) water = false;
            }
            if (!water) continue;
            char[] r = rows.get(y).getAsString().toCharArray();
            r[x] = '~';
            rows.set(y, new JsonPrimitive(new String(r)));
            wet++;
        }
        for (JsonElement e : tiles) {
            JsonArray t = e.getAsJsonArray();
            int x = t.get(0).getAsInt(), y = t.get(1).getAsInt();
            if (rows.get(y).getAsString().charAt(x) != '~') continue;
            JsonArray layers = kinds.get(t.get(2).getAsInt()).getAsJsonArray(), kept = new JsonArray();
            for (JsonElement l : layers) {
                JsonArray frames = l.getAsJsonArray();
                if (frames.size() > 1 || water(cells, row, frames.get(0).getAsJsonArray().get(0).getAsInt())) kept.add(frames);
            }
            if (kept.size() == layers.size()) continue;
            int kind = -1;
            for (int k = 0; k < kinds.size() && kind < 0; k++) if (kinds.get(k).equals(kept)) kind = k;
            if (kind < 0) {
                kinds.add(kept);
                kind = kinds.size() - 1;
            }
            t.set(2, new JsonPrimitive(kind));
            // Its ground: its layers' first frames, one over another.
            int[] px = new int[T * T];
            for (JsonElement l : kept) {
                int cell = l.getAsJsonArray().get(0).getAsJsonArray().get(0).getAsInt();
                for (int p = 0; p < T * T; p++) px[p] = over(px[p], cells.getRGB(cell % row * T + p % T, cell / row * T + p / T));
            }
            ground.setRGB(x * T, y * T, T, T, px, 0, T);
            changed++;
        }
        // The banks' face: 16 rows of that cell, into the atlas.
        int cell = Integer.parseInt(bank[0]), from = Integer.parseInt(bank[1]);
        int[] at = room(atlas, T + 2, T / 2 + 2);
        if (at == null) throw new IllegalStateException("no room in the atlas for the banks' face");
        for (int y = 0; y < T / 2; y++) for (int x = 0; x < T; x++) atlas.setRGB(at[0] + 1 + x, at[1] + 1 + y, cells.getRGB(cell % row * T + x, cell / row * T + from + y));
        JsonArray banks = new JsonArray();
        banks.add(at[0] + 1);
        banks.add(at[1] + 1);
        map.add("banks", banks);
        if (a.length > 3) {
            // Its bridges' side (16 rows of that cell over its water's first frame), into the atlas too.
            String[] bridge = a[3].split(":");
            int bc = Integer.parseInt(bridge[0]), bf = Integer.parseInt(bridge[1]), water = -1;
            for (int k = 0; k < kinds.size() && water < 0; k++) {
                JsonArray only = kinds.get(k).getAsJsonArray();
                if (only.size() == 1) water = only.get(0).getAsJsonArray().get(0).getAsJsonArray().get(0).getAsInt();
            }
            int[] bat = room(atlas, T + 2, T / 2 + 2);
            if (bat == null || water < 0) throw new IllegalStateException("no room in the atlas for the bridges' side, or no water");
            for (int y = 0; y < T / 2; y++) for (int x = 0; x < T; x++) {
                int under = cells.getRGB(water % row * T + x, water / row * T + bf + y);
                atlas.setRGB(bat[0] + 1 + x, bat[1] + 1 + y, over(under, cells.getRGB(bc % row * T + x, bc / row * T + bf + y)));
            }
            JsonArray bridges = new JsonArray();
            bridges.add(bat[0] + 1);
            bridges.add(bat[1] + 1);
            map.add("bridges", bridges);
        }
        map.addProperty("sunk", true);
        ImageIO.write(ground, "png", groundFile.toFile());
        ImageIO.write(atlas, "png", atlasFile.toFile());
        Files.writeString(movingFile, moving.toString() + (movingText.endsWith("\n") ? "\n" : ""));
        Files.writeString(mapFile, map.toString() + (mapText.endsWith("\n") ? "\n" : ""));
        System.out.printf("map %s: its water sunk (%d forest tiles of water made water); %d water tiles without their banks' flat faces; "
                + "banks' face at %d,%d of its atlas%n", id, wet, changed, at[0] + 1, at[1] + 1);
    }

    /** OMORI's banks' faces (PYREFLY's purples and their dark lines). */
    static final Set<Integer> FACE = Set.of(0xB46EDD, 0x8B5BD3, 0xA75ADF, 0x8550D6, 0x614B9E, 0x58009F, 0x3134BE);

    /** Whether a cell is (mostly) a bank's face: a fifth or more of what is drawn of it its colours. */
    static boolean face(BufferedImage cells, int row, int cell) {
        int drawn = 0, purple = 0;
        for (int p = 0; p < T * T; p++) {
            int c = cells.getRGB(cell % row * T + p % T, cell / row * T + p / T);
            if ((c >>> 24) == 0) continue;
            drawn++;
            if (FACE.contains(c & 0xFFFFFF)) purple++;
        }
        return drawn > 0 && purple >= drawn * 0.2;
    }

    /** Whether a cell is water: most of what is drawn of it its colours. */
    static boolean water(BufferedImage cells, int row, int cell) {
        int drawn = 0, wet = 0;
        for (int p = 0; p < T * T; p++) {
            int c = cells.getRGB(cell % row * T + p % T, cell / row * T + p / T);
            if ((c >>> 24) == 0) continue;
            drawn++;
            if (WATER.contains(c & 0xFFFFFF)) wet++;
        }
        return drawn > 0 && wet >= drawn * 0.8;
    }

    static int over(int dst, int src) {
        int sa = src >>> 24;
        if (sa == 255) return src;
        if (sa == 0) return dst;
        int da = dst >>> 24, oa = sa + da * (255 - sa) / 255;
        int r = ((src >> 16 & 255) * sa + (dst >> 16 & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        int g = ((src >> 8 & 255) * sa + (dst >> 8 & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        int b = ((src & 255) * sa + (dst & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        return oa << 24 | r << 16 | g << 8 | b;
    }

    /** The first place (from the bottom right) where the atlas is clear for w x h. */
    static int[] room(BufferedImage atlas, int w, int h) {
        for (int y = atlas.getHeight() - h; y >= 0; y--) {
            for (int x = atlas.getWidth() - w; x >= 0; x--) {
                boolean clear = true;
                for (int yy = y; yy < y + h && clear; yy++) for (int xx = x; xx < x + w && clear; xx++) clear = (atlas.getRGB(xx, yy) >>> 24) == 0;
                if (clear) return new int[]{x, y};
            }
        }
        return null;
    }
}
