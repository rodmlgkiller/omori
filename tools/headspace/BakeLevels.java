import com.google.gson.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/**
 * The heights changed in game with the LEVEL WAND (omori_level_edits.json) made the maps' own: each tile's height and
 * kind written into headspace/&lt;id&gt;.json ("levels", "kinds": row y, column x), nothing else of the files changed
 * (checked); then the edits' file emptied (they are the maps' now). Run Unface.java on those maps afterwards.
 * <p>
 * Usage: java -cp gson.jar BakeLevels.java &lt;omori_level_edits.json&gt; &lt;resources/assets/omori&gt; [--keep]
 */
public class BakeLevels {

    public static void main(String[] args) throws Exception {
        Path editsFile = Path.of(args[0]), res = Path.of(args[1]);
        boolean keep = args.length > 2 && args[2].equals("--keep");
        Gson gson = new GsonBuilder().disableHtmlEscaping().create();
        JsonObject edits = JsonParser.parseString(Files.readString(editsFile, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonObject maps = edits.getAsJsonObject("maps");
        for (String id : maps.keySet()) {
            Path file = res.resolve("headspace/" + id + ".json");
            String before = Files.readString(file, StandardCharsets.UTF_8);
            JsonObject map = JsonParser.parseString(before).getAsJsonObject();
            JsonArray levels = map.getAsJsonArray("levels"), kinds = map.getAsJsonArray("kinds");
            char[][] lv = new char[levels.size()][], kd = new char[kinds.size()][];
            for (int y = 0; y < levels.size(); y++) {
                lv[y] = levels.get(y).getAsString().toCharArray();
                kd[y] = kinds.get(y).getAsString().toCharArray();
            }
            JsonObject tiles = maps.getAsJsonObject(id);
            int changed = 0, unlike = 0;
            for (String at : tiles.keySet()) {
                String[] xy = at.split(",");
                int x = Integer.parseInt(xy[0].trim()), y = Integer.parseInt(xy[1].trim());
                JsonObject t = tiles.getAsJsonObject(at);
                int level = t.get("level").getAsInt();
                char kind = t.get("kind").getAsString().charAt(0);
                // (What the edit says the tile was, and what the file has.)
                if (lv[y][x] - '0' != t.get("wasLevel").getAsInt() || kd[y][x] != t.get("wasKind").getAsString().charAt(0)) unlike++;
                if (level < 0 || level > 9) throw new IllegalStateException("Height " + level + " at " + at + " on map " + id);
                lv[y][x] = (char) ('0' + level);
                kd[y][x] = kind;
                changed++;
            }
            JsonArray newLevels = new JsonArray(), newKinds = new JsonArray();
            for (int y = 0; y < lv.length; y++) {
                newLevels.add(new String(lv[y]));
                newKinds.add(new String(kd[y]));
            }
            map.add("levels", newLevels);
            map.add("kinds", newKinds);
            String after = gson.toJson(map);
            // Nothing else of it changed: the same once its heights are put back.
            JsonObject check = JsonParser.parseString(after).getAsJsonObject(), orig = JsonParser.parseString(before).getAsJsonObject();
            check.remove("levels");
            check.remove("kinds");
            orig.remove("levels");
            orig.remove("kinds");
            if (!check.equals(orig)) throw new IllegalStateException("Map " + id + ": something else would change");
            Files.writeString(file, after, StandardCharsets.UTF_8);
            System.out.printf("map %s: %d tiles written%s%n", id, changed, unlike > 0 ? " (" + unlike + " weren't what the edits said they were)" : "");
        }
        if (!keep) {
            JsonObject empty = new JsonObject();
            empty.add("about", edits.get("about"));
            empty.add("maps", new JsonObject());
            Files.writeString(editsFile, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(empty), StandardCharsets.UTF_8);
            System.out.println("edits file emptied");
        }
    }
}
