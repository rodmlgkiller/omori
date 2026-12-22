import com.google.gson.*;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;

/**
 * BLACK SPACE's sequences without BASIL nor STRANGER (the user, 2026-12-22: "quita los basil que tenien interacciones con
 * omori como el del segmento 18,14,9 etc y los strangers tambien"). Run after Bs.java, which writes them as OMORI has them:
 * <pre>java -cp gson.jar tools/headspace/NoBasils.java src/main/resources/assets/omori</pre>
 * Taken out of blackspace/sequences.json and insides.json: his events and STRANGER's (basil_shadow), what is only said by
 * them, what only works with him along (the ELEVATOR's and the raft's "needs"), who gives a BLACK KEY by being talked to (it
 * lies there instead), SPIDER's whole scene with him (its web is still there to be cut), his lines down RAFT STUMP's river
 * and himself out of the raft's picture (bs_raft_omori: OMORI's own drawings of the empty raft and of OMORI on it).
 * PLAYGROUND's last scene (his friends and him) is kept, he waiting there with them ("follower" of the scene), with nobody
 * having to bring him.
 */
public class NoBasils {

    /** Their events, by name. */
    static final Set<String> GONE = Set.of("SUSPENSE BASIL", "NEIGHBORHOOD BASIL", "CHURCH BASIL", "Basil", "INIT", "Dialogue", "Friends 2", "Friends 3");

    public static void main(String[] args) throws Exception {
        Path assets = Path.of(args[0]);
        for (String file : new String[]{"sequences", "insides"}) {
            Path path = assets.resolve("blackspace/" + file + ".json");
            JsonArray all = JsonParser.parseString(Files.readString(path)).getAsJsonArray();
            for (JsonElement e : all) {
                without(e.getAsJsonObject());
            }
            Files.writeString(path, new GsonBuilder().disableHtmlEscaping().create().toJson(all));
        }
        raft(assets.resolve("textures/blackspace/characters"));
    }

    static void without(JsonObject s) {
        int map = s.get("map").getAsInt();
        JsonArray kept = new JsonArray();
        List<String> gone = new ArrayList<>();
        for (JsonElement e : s.getAsJsonArray("events")) {
            JsonObject o = e.getAsJsonObject();
            String name = o.get("name").getAsString();
            // (SPIDER's "Block": what stops OMORI going without him. The church's "Scene": BASIL's voice and STRANGER's.)
            if (GONE.contains(name) || map == 459 && name.equals("Block") || map == 456 && name.equals("Scene")) {
                gone.add(name);
                if (name.equals("Basil") && s.has("keyGiven") && s.has("key") && s.getAsJsonArray("key").get(0).getAsInt() == o.get("x").getAsInt()
                        && s.getAsJsonArray("key").get(1).getAsInt() == o.get("y").getAsInt()) {
                    s.remove("keyGiven");
                }
                continue;
            }
            if (o.has("needs") && GONE.contains(o.get("needs").getAsString())) {
                o.remove("needs");
            }
            if (map == 460 && name.equals("Elevator")) {
                // (Only he says anything of it.)
                o.add("lines", new JsonArray());
            }
            if (map == 464 && o.has("scene")) {
                JsonObject basil = JsonParser.parseString("{\"sheet\":\"dw_basil\",\"sw\":384,\"sh\":256,\"fw\":32,\"fh\":32,\"bx\":0,\"by\":0,\"x\":10,\"y\":21,\"dir\":8}").getAsJsonObject();
                o.getAsJsonObject("scene").add("follower", basil);
            }
            kept.add(o);
        }
        s.add("events", kept);
        if (s.has("spider")) {
            s.remove("spider");
            gone.add("(spider)");
        }
        if (s.has("ride")) {
            JsonObject ride = s.getAsJsonObject("ride");
            quiet(ride.getAsJsonObject("scene"));
            quiet(ride.getAsJsonObject("arrival").getAsJsonObject("scene"));
            gone.add("(ride)");
        }
        if (!gone.isEmpty()) {
            System.out.println(map + " " + s.get("name").getAsString() + ": without " + gone);
        }
    }

    /** A ride without his lines, on the raft without him. */
    static void quiet(JsonObject scene) {
        JsonArray ops = new JsonArray();
        for (JsonElement op : scene.getAsJsonArray("ops")) {
            if (!op.getAsJsonObject().get("op").getAsString().equals("say")) {
                ops.add(op);
            }
        }
        scene.add("ops", ops);
        for (JsonElement a : scene.getAsJsonArray("actors")) {
            JsonObject o = a.getAsJsonObject();
            if (o.has("sheet") && o.get("sheet").getAsString().equals("bs_raft")) {
                o.addProperty("sheet", "bs_raft_omori");
            }
        }
    }

    /**
     * The raft's sheet (3 x 4 frames of 64 x 96: both on it; OMORI and what is left of BASIL; nobody; what is left of him):
     * its two first rows OMORI alone (the second's, BASIL's side of it, up to column 35, the empty raft's own), the others
     * nobody.
     */
    static void raft(Path characters) throws Exception {
        BufferedImage in = ImageIO.read(characters.resolve("bs_raft.png").toFile()), out = new BufferedImage(192, 384, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 3; f++) {
            int best = 0, most = -1;
            for (int dy = -3; dy <= 3; dy++) {
                int same = 0;
                for (int y = 4; y < 92; y++) for (int x = 0; x < 64; x++) {
                    int a = in.getRGB(f * 64 + x, 96 + y), b = in.getRGB(f * 64 + x, 192 + y + dy);
                    if (a >>> 24 != 0 && a == b) same++;
                }
                if (same > most) {
                    most = same;
                    best = dy;
                }
            }
            for (int y = 0; y < 96; y++) {
                for (int x = 0; x < 64; x++) {
                    int empty = y + best < 0 || y + best >= 96 ? 0 : in.getRGB(f * 64 + x, 192 + y + best);
                    int omori = x < 35 ? empty : in.getRGB(f * 64 + x, 96 + y);
                    out.setRGB(f * 64 + x, y, omori);
                    out.setRGB(f * 64 + x, 96 + y, omori);
                    out.setRGB(f * 64 + x, 192 + y, in.getRGB(f * 64 + x, 192 + y));
                    out.setRGB(f * 64 + x, 288 + y, in.getRGB(f * 64 + x, 192 + y));
                }
            }
        }
        ImageIO.write(out, "png", characters.resolve("bs_raft_omori.png").toFile());
    }
}
