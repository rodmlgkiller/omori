import com.google.gson.*;
import java.nio.file.*;

/**
 * BLACK SPACE's sequences for the mod (assets/omori/blackspace/sequences.json), in the order its doors lead to them
 * (OmoriSource CommonEvent 217, by variable 1068): each map, where OMORI comes in (and facing), and from the map's
 * events (D<NNN>.json) the door that closes behind it ("Closing Door", CE 218), its BLACK KEY ("Black Key", CE 230)
 * and the RED HANDS that take it back once it holds the key (CE 219, DW_OBJECTS_WSNB character 3: direction).
 * Usage: Bs <vfDir> <omori/src/main/resources>
 */
public class Bs {
    /** CE 217: map, x, y, direction, name. */
    static final Object[][] SEQUENCES = {
            {448, 34, 34, 2, "Suspense"}, {445, 30, 29, 2, "Subconscious Spill"}, {265, 46, 11, 2, "Empty Field"},
            {505, 48, 17, 2, "Neighborhood"}, {454, 13, 8, 2, "Forest of Stumps"}, {451, 9, 11, 2, "Cat Dissection"},
            {458, 8, 21, 2, "Watermelon"}, {508, 31, 13, 2, "Scribbles"}, {459, 53, 26, 2, "Spider"},
            {507, 78, 76, 2, "Safe Spot"}, {509, 15, 15, 2, "Meat Room"}, {460, 27, 77, 2, "Elevator"},
            {510, 34, 34, 2, "Fish out of Water"}, {463, 10, 83, 2, "Raft"}, {512, 14, 2, 2, "Twoside"},
            {511, 20, 22, 2, "Time"}, {506, 36, 19, 2, "Incubation Chamber"}, {464, 10, 159, 8, "Playground"},
            {455, 18, 73, 2, "Snowy Hill"}};

    public static void main(String[] a) throws Exception {
        Path vf = Path.of(a[0]), out = Path.of(a[1]).resolve("assets/omori/blackspace/sequences.json");
        JsonArray all = new JsonArray();
        for (Object[] s : SEQUENCES) {
            int id = (int) s[0];
            JsonObject seq = new JsonObject();
            seq.addProperty("map", id);
            seq.addProperty("x", (int) s[1]);
            seq.addProperty("y", (int) s[2]);
            seq.addProperty("dir", (int) s[3]);
            seq.addProperty("name", (String) s[4]);
            JsonArray hands = new JsonArray();
            // Where BASIL's sequences give the key instead (no "Black Key" there): the event that calls CE 230 (the
            // BUTLER), or else BASIL himself, at their end.
            JsonArray givesKey = null, basil = null;
            Path data = vf.resolve(String.format("D%03d.json", id));
            if (Files.exists(data)) {
                for (JsonElement e : JsonParser.parseString(Files.readString(data)).getAsJsonObject().getAsJsonArray("events")) {
                    if (e == null || e.isJsonNull()) continue;
                    JsonObject ev = e.getAsJsonObject();
                    String name = ev.get("name").getAsString();
                    JsonArray at = new JsonArray();
                    at.add(ev.get("x").getAsInt());
                    at.add(ev.get("y").getAsInt());
                    JsonObject image = ev.getAsJsonArray("pages").get(0).getAsJsonObject().getAsJsonObject("image");
                    if (name.equals("Closing Door")) seq.add("door", at);
                    else if (name.equals("Black Key")) seq.add("key", at);
                    else if (name.startsWith("RED HANDS") && image.get("characterName").getAsString().equals("DW_OBJECTS_WSNB")) {
                        at.add(image.get("direction").getAsInt());
                        hands.add(at);
                    } else if (ev.toString().contains("\"code\":117,\"indent\":0,\"parameters\":[230]") && givesKey == null) givesKey = at;
                    else if (name.equals("Basil") && basil == null) basil = at;
                }
            }
            if (!seq.has("key") && (givesKey != null || basil != null)) seq.add("key", givesKey != null ? givesKey : basil);
            seq.add("hands", hands);
            all.add(seq);
        }
        Files.createDirectories(out.getParent());
        Files.writeString(out, new GsonBuilder().create().toJson(all));
        System.out.println(all.size() + " sequences");
    }
}
