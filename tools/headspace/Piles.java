import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * NORTH COAST's rock piles (map 90) each standing whole. OMORI draws its sea's rocky sides with one pile of rocks
 * (DW_NorthLake, 55 x 47 pixels) over and over, overlapping; Hs stood most of them up whole, but some came out in the
 * tiles' pieces (its lower left 29 x 31, lower right 26 or 27 x 31, upper left 16 x 16, upper right 19 x 14; or a
 * tile-sized 32 x 32 or 32 x 64 piece of where several meet), and the ones at the map's sides only their half on the map:
 * each piece standing on its own, turned to the camera, shows where it was cut. Each pile those pieces are of (where each
 * piece is in it gives its corner) stands whole instead, where OMORI draws it (the ones at the sides on past the map's
 * edge), as the pile drawing already in the atlas; the pieces go.
 * <p>
 * Usage: java -cp gson.jar Piles.java &lt;omori/src/main/resources/assets/omori&gt; 90
 */
public class Piles {

    /** A whole pile's drawing: so big; its plane (from its top) and trunk as Hs gives the whole ones. */
    static final int W = 55, H = 47, PLANE = 41, TRUNK = 11;

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        int id = Integer.parseInt(a[1]);
        Path file = res.resolve("headspace/" + id + ".json");
        String text = Files.readString(file);
        JsonObject map = JsonParser.parseString(text).getAsJsonObject();
        JsonArray things = map.getAsJsonArray("things");
        // The drawing of a whole pile (the first one standing whole).
        int[] whole = null;
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(2).getAsInt() == W && t.get(3).getAsInt() == H && t.get(8).getAsInt() == 0) {
                whole = new int[]{t.get(0).getAsInt(), t.get(1).getAsInt()};
                break;
            }
        }
        if (whole == null) {
            throw new IllegalStateException("map " + id + " has no whole pile of rocks");
        }
        // Each piece's pile: its top left corner (map pixels).
        Set<List<Integer>> corners = new LinkedHashSet<>();
        JsonArray kept = new JsonArray();
        int pieces = 0;
        List<JsonArray> tiles = new ArrayList<>();
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            int w = t.get(2).getAsInt(), h = t.get(3).getAsInt(), left = t.get(4).getAsInt(), top = t.get(5).getAsInt();
            boolean standing = t.get(8).getAsInt() == 0;
            int[] corner = !standing ? null : w == 29 && h == 31 ? new int[]{left, top - 16}
                    : (w == 26 || w == 27) && h == 31 ? new int[]{left - 29, top - 16}
                    : w == 16 && h == 16 ? new int[]{left - 13, top}
                    : w == 19 && h == 14 ? new int[]{left - 29, top - 2} : null;
            if (corner != null) {
                corners.add(List.of(corner[0], corner[1]));
                pieces++;
            } else if (standing && w == 32 && (h == 32 || h == 64) && left % 32 == 0 && top % 32 == 0) {
                // (A tile-sized piece: its piles' other pieces give their corners.)
                tiles.add(t);
                pieces++;
            } else {
                kept.add(t);
            }
        }
        for (List<Integer> c : corners) {
            JsonArray pile = new JsonArray();
            for (int v : new int[]{whole[0], whole[1], W, H, c.get(0), c.get(1), c.get(1) + PLANE, TRUNK, 0}) pile.add(v);
            kept.add(pile);
        }
        // The tile-sized pieces must each be within the piles found (else what they had would be lost).
        for (JsonArray t : tiles) {
            int left = t.get(4).getAsInt(), top = t.get(5).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt();
            boolean covered = false;
            for (List<Integer> c : corners) {
                covered |= c.get(0) < left + w && c.get(0) + W > left && c.get(1) < top + h && c.get(1) + H > top;
            }
            if (!covered) {
                throw new IllegalStateException("map " + id + ": the piece at " + left + "," + top + " (" + w + "x" + h + ") is in no pile");
            }
        }
        map.add("things", kept);
        Files.writeString(file, map.toString() + (text.endsWith("\n") ? "\n" : ""));
        System.out.printf("map %d: %d pieces of rock piles left out, %d whole piles stood in their place (%d things now)%n",
                id, pieces, corners.size(), kept.size());
    }
}
