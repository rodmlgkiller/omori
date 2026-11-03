import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Heights written into maps where OMORI draws raised ground the generator left flat (its faces painted on the ground):
 * from a list (pyrefly_plateaus.txt), each line a map, what it sets and where:
 * <pre>
 *   154 1 5:8-10 6:7-12      level 1 on row 5 columns 8 to 10, row 6 columns 7 to 12
 *   154 f 7,8 8,9            kind 'f' (a cliff's face on the tile's south side) on tiles 7,8 and 8,9
 *   156 r 16,11              kind 'r' (stairs up north)
 *   156 sides 17,11          its raised ground's sides drawn with its tile 17,11 (a face of its own) ("sides")
 * </pre>
 * Only "levels" and "kinds" change (as BakeLevels.java writes them). Raised ground's tops are drawn as the map's grass,
 * its 'f' tiles stand their own picture (the face OMORI draws there) on their south side.
 * <p>
 * Usage: java -cp gson.jar Plateaus.java &lt;omori/src/main/resources/assets/omori&gt; pyrefly_plateaus.txt
 */
public class Plateaus {

    public static void main(String[] a) throws Exception {
        Path res = Path.of(a[0]);
        List<String> lines = Files.readAllLines(Path.of(a[1]));
        for (String line : lines) {
            line = line.replaceAll("#.*", "").trim();
            if (line.isEmpty()) continue;
            String[] parts = line.split("\\s+");
            Path file = res.resolve("headspace/" + parts[0] + ".json");
            String text = Files.readString(file);
            JsonObject map = JsonParser.parseString(text).getAsJsonObject();
            JsonArray levels = map.getAsJsonArray("levels"), kinds = map.getAsJsonArray("kinds");
            if (parts[1].equals("sides")) {
                // The tile of its own picture its raised ground's sides are drawn with (HsMap.sidesX).
                String[] xy = parts[2].split(",");
                JsonArray sides = new JsonArray();
                sides.add(Integer.parseInt(xy[0]));
                sides.add(Integer.parseInt(xy[1]));
                map.add("sides", sides);
                Files.writeString(file, map.toString() + (text.endsWith("\n") ? "\n" : ""));
                System.out.printf("map %s: sides drawn with its tile %s%n", parts[0], parts[2]);
                continue;
            }
            int set = 0;
            for (int i = 2; i < parts.length; i++) {
                if (parts[1].matches("\\d")) {
                    // row:from-to
                    String[] rc = parts[i].split(":"), span = rc[1].split("-");
                    int y = Integer.parseInt(rc[0]), x0 = Integer.parseInt(span[0]), x1 = Integer.parseInt(span.length > 1 ? span[1] : span[0]);
                    for (int x = x0; x <= x1; x++) set += put(levels, x, y, parts[1].charAt(0));
                } else {
                    String[] xy = parts[i].split(",");
                    set += put(kinds, Integer.parseInt(xy[0]), Integer.parseInt(xy[1]), parts[1].charAt(0));
                }
            }
            Files.writeString(file, map.toString() + (text.endsWith("\n") ? "\n" : ""));
            System.out.printf("map %s: %s on %d tiles%n", parts[0], parts[1].matches("\\d") ? "level " + parts[1] : "kind '" + parts[1] + "'", set);
        }
    }

    static int put(JsonArray rows, int x, int y, char c) {
        char[] row = rows.get(y).getAsString().toCharArray();
        if (row[x] == c) return 0;
        row[x] = c;
        rows.set(y, new JsonPrimitive(new String(row)));
        return 1;
    }
}
