import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/**
 * BLACK SPACE's sequences for the mod (assets/omori/blackspace/sequences.json), in the order its doors lead to them
 * (OmoriSource CommonEvent 217, by variable 1068): each map, where OMORI comes in (and facing), its parallax, and from
 * the map's events (D<NNN>.json): the door that closes behind it ("Closing Door", CE 218), its BLACK KEY ("Black Key",
 * CE 230), the RED HANDS that take it back once it holds the key (CE 219), and its other events: their drawing (a
 * character sheet's frames), whether they step through them, how they are set off (trigger) and what they say. The
 * lines said go into the mod's en_us lang ("blackspace.omori.<file>.<message>", speakers "blackspace.omori.speaker.*").
 * Usage: Bs <vfDir> <charactersDir> <languagesDir> <omori/src/main/resources>
 * (character sheets and language files are fetched from OmoriSource into their dirs when missing).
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
    static final String RAW = "https://raw.githubusercontent.com/Escartem/OmoriSource/master/project/";
    /** OMORI's name box codes for its friends. */
    static final Map<String, String> FRIENDS = Map.of("bas", "BASIL", "kel", "KEL", "aub", "AUBREY", "her", "HERO", "mar", "MARI",
            "omo", "OMORI", "sun", "SUNNY");

    /** Events left out of a sequence (map -> names): WATERMELON without BASIL (nor what he does there). */
    static final Map<Integer, Set<String>> NO_EVENTS = Map.of(458, Set.of("Basil", "initialize", "INIT", "Dialogue"),
            // (SPIDER: BASIL freed, going along, left behind: the "spider" scene.)
            459, Set.of("Basil2 The Second", "Basil Follower", "Scene"),
            // (ELEVATOR: what is only so on the way back there, BASIL's head.)
            460, Set.of("Beheading", "EV034"),
            // (RAFT: the raft of the ride away, off its edge.)
            463, Set.of("Raft"),
            // (PLAYGROUND: what is only so once BASIL is gone, or on the way back.)
            464, Set.of("Dead Basil", "Ball 1", "Ball 2", "Block", "Initialize", "EV047"));
    /**
     * Events that move on after each of their pages (setting their own position), each page said where it stands then
     * (map -> name), with someone along (who): PLAYGROUND's friends, waiting further on along BASIL's way; the last
     * where he is left.
     */
    static final Map<Integer, String[]> MOVING = Map.of(464, new String[]{"Friends", "Basil"});
    /**
     * Events read from one of their pages (-1: as usual), needing someone along to do anything (an event's name, or
     * null), and whether they take OMORI back (map -> name -> [page, who, exit]): the ELEVATOR, with BASIL (switch 21);
     * RAFT's BASIL on its path, the raft (yes: away on it).
     */
    static final Map<Integer, Map<String, Object[]>> NEEDS = Map.of(460, Map.of("Elevator", new Object[]{1, "Basil", true}),
            463, Map.of("Dialogue", new Object[]{-1, "INIT", false}, "Board", new Object[]{-1, null, true}));
    /**
     * Events moved to another tile and drawn see-through (map -> name -> [x, y, opacity 0-255]): TIME's light, over
     * its phone (in OMORI it hangs over it, drawn above characters), a quarter see-through.
     */
    static final Map<Integer, Map<String, int[]>> LOOKS = Map.of(511, Map.of("EV003", new int[]{14, 7, 191}));
    /** Events drawn lying on the floor, whatever their priority (map -> names): RAFT's raft, on the water. */
    static final Map<Integer, Set<String>> LYING = Map.of(463, Set.of("Board"));
    /** Sequences whose BLACK KEY is in one of their events (map -> name): one of WATERMELON's melons. */
    static final Map<Integer, String> KEY_IN = Map.of(458, "Melon");

    /** Events handled on their own, or never seen (OMORI's debug markers). */
    static final Set<String> SKIP_SHEETS = Set.of("DEV_TEST", "!OBJ_DW_DOORS");

    static Path chars, langs;
    /** Lines said: lang key -> text; speakers: key -> name. */
    static final Map<String, String> LANG = new TreeMap<>();
    /** The sounds events make (OMORI's SE names), fetched into chars' sibling "se" and given to the mod. */
    static final Set<String> SOUNDS = new TreeSet<>();
    /** Of those, the ones that are OMORI's music (fetched from audio/bgm: TIME's phone ringing). */
    static final Set<String> MUSIC = new TreeSet<>();
    /**
     * Events that sound over and over until used (map -> name), the music a parallel event of the map plays meanwhile:
     * TIME's phone, ringing till answered.
     */
    static final Map<Integer, String> RINGING = Map.of(511, "MOMS PHONE CALL");
    /** Their names in the mod -> OMORI's. */
    static final Map<String, String> SE_NAMES = new HashMap<>();
    /**
     * The faces lines are said with (OMORI's faceset and faceindex: lang key -> "sheet_index"), each one's picture (106 x
     * 106 cells, 4 a row; fetched into chars' sibling "faces") given to the mod as a 3-frame strip, as MARI's are.
     */
    static final Map<String, String> FACES = new TreeMap<>();
    static Path facesOut;
    /** The switch the BLACK KEY of the map being read turns on (0: none). */
    static int keySwitch;

    public static void main(String[] a) throws Exception {
        Path vf = Path.of(a[0]);
        chars = Path.of(a[1]);
        langs = Path.of(a[2]);
        Path res = Path.of(a[3]);
        Files.createDirectories(chars);
        Files.createDirectories(langs);
        Path sheetsOut = res.resolve("assets/omori/textures/blackspace/characters");
        Files.createDirectories(sheetsOut);
        facesOut = res.resolve("assets/omori/textures/blackspace/faces");
        Files.createDirectories(facesOut);
        JsonArray all = new JsonArray();
        for (Object[] s : SEQUENCES) {
            int id = (int) s[0];
            JsonObject seq = new JsonObject();
            seq.addProperty("map", id);
            seq.addProperty("x", (int) s[1]);
            seq.addProperty("y", (int) s[2]);
            seq.addProperty("dir", (int) s[3]);
            seq.addProperty("name", (String) s[4]);
            JsonArray hands = new JsonArray(), events = new JsonArray();
            // Where BASIL's sequences give the key instead (no "Black Key" there): the event that calls CE 230 (the
            // BUTLER), or else BASIL himself, at their end.
            JsonArray givesKey = null, basil = null;
            Path data = vf.resolve(String.format("D%03d.json", id));
            if (Files.exists(data)) {
                JsonObject map = JsonParser.parseString(Files.readString(data)).getAsJsonObject();
                // The switch its BLACK KEY turns on, picked up (what is so from then on: FISH OUT OF WATER's MARI).
                keySwitch = 0;
                for (JsonElement e : map.getAsJsonArray("events")) {
                    if (e == null || e.isJsonNull() || !e.getAsJsonObject().get("name").getAsString().equals("Black Key")) continue;
                    Matcher on = Pattern.compile("\"code\":121,\"indent\":\\d+,\"parameters\":\\[(\\d+),\\1,0\\]").matcher(e.toString());
                    if (on.find()) keySwitch = Integer.parseInt(on.group(1));
                }
                String parallax = map.get("parallaxName").getAsString();
                if (!parallax.isEmpty()) {
                    JsonObject p = new JsonObject();
                    p.addProperty("name", parallax.replace("!", "").replaceFirst("^_", "").toLowerCase(Locale.ROOT));
                    p.addProperty("sx", map.get("parallaxLoopX").getAsBoolean() ? map.get("parallaxSx").getAsInt() : 0);
                    p.addProperty("sy", map.get("parallaxLoopY").getAsBoolean() ? map.get("parallaxSy").getAsInt() : 0);
                    seq.add("parallax", p);
                }
                for (JsonElement e : map.getAsJsonArray("events")) {
                    if (e == null || e.isJsonNull()) continue;
                    JsonObject ev = e.getAsJsonObject();
                    String name = ev.get("name").getAsString();
                    JsonArray at = new JsonArray();
                    at.add(ev.get("x").getAsInt());
                    at.add(ev.get("y").getAsInt());
                    JsonObject image = ev.getAsJsonArray("pages").get(0).getAsJsonObject().getAsJsonObject("image");
                    // (Its weather: SAFE SPOT's rain, so strong.)
                    Matcher rain = Pattern.compile("\"code\":236,\"indent\":\\d+,\"parameters\":\\[\"rain\",(\\d+)").matcher(ev.toString());
                    if (rain.find()) seq.addProperty("rain", Integer.parseInt(rain.group(1)));
                    // (Or snow: SNOWY HILL's.)
                    Matcher snow = Pattern.compile("\"code\":236,\"indent\":\\d+,\"parameters\":\\[\"snow\",(\\d+)").matcher(ev.toString());
                    if (snow.find()) seq.addProperty("snow", Integer.parseInt(snow.group(1)));
                    if (name.equals("Closing Door")) seq.add("door", at);
                    else if (name.equals("Black Key")) {
                        seq.add("key", at);
                        // (What is there once it is picked up: SAFE SPOT's daisy.)
                        JsonObject there = keySpot(ev);
                        if (there != null) events.add(there);
                    }
                    else if (name.startsWith("RED HANDS") && image.get("characterName").getAsString().equals("DW_OBJECTS_WSNB")) {
                        at.add(image.get("direction").getAsInt());
                        hands.add(at);
                    } else if (NO_EVENTS.getOrDefault(id, Set.of()).contains(name)) {
                        // (Left out: BASIL in WATERMELON.)
                        continue;
                    } else {
                        if (ev.toString().contains("\"code\":117,\"indent\":0,\"parameters\":[230]") && givesKey == null) givesKey = at;
                        else if (name.equals("Basil") && basil == null) basil = at;
                        if (MOVING.containsKey(id) && name.equals(MOVING.get(id)[0])) {
                            moving(ev, MOVING.get(id)[1]).forEach(events::add);
                            continue;
                        }
                        JsonObject out = event(ev, id);
                        if (out != null && name.equals(RINGING.get(id))) {
                            // (Ringing meanwhile: the music a parallel event plays, till it is used.)
                            Matcher bgm = Pattern.compile("\"code\":241,\"indent\":\\d+,\"parameters\":\\[\\{\"name\":\"([^\"]+)\",\"volume\":(\\d+),\"pitch\":(\\d+)")
                                    .matcher(map.toString());
                            if (bgm.find()) {
                                JsonObject loop = new JsonObject();
                                loop.addProperty("name", sheetName(bgm.group(1)));
                                loop.addProperty("volume", Integer.parseInt(bgm.group(2)));
                                loop.addProperty("pitch", Integer.parseInt(bgm.group(3)));
                                out.add("loop", loop);
                                SOUNDS.add(bgm.group(1));
                                MUSIC.add(bgm.group(1));
                            }
                        }
                        if (out != null) events.add(out);
                    }
                }
            }
            if (id == 459 && Files.exists(data)) seq.add("spider", spider(JsonParser.parseString(Files.readString(data)).getAsJsonObject()));
            // A picture shown over it all the time (a parallel event's Show Picture of an overlay: TWOSIDE's darkness round the
            // edges), and how opaque.
            if (Files.exists(data)) {
                Matcher shown = Pattern.compile("\"code\":231,\"indent\":\\d+,\"parameters\":\\[\\d+,\"([^\"]*overlay[^\"]*)\",(?:-?\\d+,){6}(\\d+)")
                        .matcher(Files.readString(data));
                if (shown.find() && Integer.parseInt(shown.group(2)) > 0) {
                    JsonObject overlay = new JsonObject();
                    overlay.addProperty("name", sheetName(shown.group(1)));
                    overlay.addProperty("opacity", Integer.parseInt(shown.group(2)));
                    Path pic = chars.resolveSibling("pictures").resolve(shown.group(1) + ".png");
                    Files.createDirectories(pic.getParent());
                    if (!Files.exists(pic)) fetch("img/pictures/" + shown.group(1) + ".png", pic);
                    if (Files.exists(pic)) {
                        Path to = facesOut.resolveSibling("pictures").resolve(sheetName(shown.group(1)) + ".png");
                        Files.createDirectories(to.getParent());
                        Files.copy(pic, to, StandardCopyOption.REPLACE_EXISTING);
                        seq.add("overlay", overlay);
                    }
                }
            }
            if (KEY_IN.containsKey(id)) {
                // (In one of those events, found once it is used: WATERMELON's melons. Without BASIL to lead the way
                // out, the RED HANDS come where OMORI came in.)
                seq.addProperty("keyIn", KEY_IN.get(id));
                if (hands.isEmpty()) {
                    JsonArray in = new JsonArray();
                    in.add((int) s[1]);
                    in.add((int) s[2]);
                    in.add(2);
                    hands.add(in);
                }
            } else if (!seq.has("key") && (givesKey != null || basil != null)) {
                // (Given by someone there once talked to, not lying about.)
                seq.add("key", givesKey != null ? givesKey : basil);
                seq.addProperty("keyGiven", true);
            }
            if (hands.isEmpty() && seq.has("key") && !seq.has("keyGiven")) {
                // (No RED HANDS there, its way on being elsewhere: SNOWY HILL. They come where OMORI came in.)
                JsonArray in = new JsonArray();
                in.add((int) s[1]);
                in.add((int) s[2]);
                in.add(2);
                hands.add(in);
            }
            seq.add("hands", hands);
            seq.add("events", events);
            all.add(seq);
        }
        // The sheets used, as the mod's textures (names it can have).
        try (DirectoryStream<Path> ds = Files.newDirectoryStream(chars, "*.png")) {
            for (Path p : ds) Files.copy(p, sheetsOut.resolve(sheetName(p.getFileName().toString().replace(".png", "")) + ".png"),
                    StandardCopyOption.REPLACE_EXISTING);
        }
        Path out = res.resolve("assets/omori/blackspace/sequences.json");
        Files.createDirectories(out.getParent());
        Files.writeString(out, new GsonBuilder().create().toJson(all));
        Files.writeString(out.resolveSibling("faces.json"), new GsonBuilder().create().toJson(FACES));
        mergeLang(res.resolve("assets/omori/lang/en_us.json"));
        sounds(res);
        System.out.println(all.size() + " sequences, " + LANG.size() + " lines");
    }

    /**
     * An event as the mod needs it (its last page that needs nothing to be on), or null if nothing to see or say. If
     * that page turns its self switch A on, what it is then ("after": its drawing, or none, and what it says), whether
     * it fades away doing so ("fade"), the screen's tint it makes ("tint": OMORI's tone); and if it fades away once OMORI
     * comes near (Activation Square), how near ("vanish", tiles).
     */
    static JsonObject event(JsonObject ev, int map) throws Exception {
        JsonArray pages = ev.getAsJsonArray("pages");
        JsonObject page = pages.get(0).getAsJsonObject();
        for (JsonElement p : pages) if (unconditional(p.getAsJsonObject())) page = p.getAsJsonObject();
        JsonObject out = new JsonObject();
        out.addProperty("x", ev.get("x").getAsInt());
        out.addProperty("y", ev.get("y").getAsInt());
        out.addProperty("name", ev.get("name").getAsString());
        int[] moved = LOOKS.getOrDefault(map, Map.of()).get(ev.get("name").getAsString());
        if (moved != null) {
            out.addProperty("x", moved[0]);
            out.addProperty("y", moved[1]);
            out.addProperty("opacity", moved[2]);
        }
        // (Read from the page it does something on, with someone along: the ELEVATOR, with BASIL, the way out.)
        Object[] needs = NEEDS.getOrDefault(map, Map.of()).get(ev.get("name").getAsString());
        if (needs != null) {
            if ((int) needs[0] >= 0) page = pages.get((int) needs[0]).getAsJsonObject();
            if (needs[1] != null) out.addProperty("needs", (String) needs[1]);
            if ((boolean) needs[2]) out.addProperty("exit", true);
        }
        // (Its hitbox: OMORI's "<Hitbox Left: n>" and so on, tiles round it that set it off too: left, right, up, down.)
        JsonArray hitbox = new JsonArray();
        boolean wider = false;
        for (String side : new String[]{"Left", "Right", "Up", "Down"}) {
            Matcher m = Pattern.compile("<Hitbox " + side + ": (\\d+)>").matcher(page.getAsJsonArray("list").toString());
            int n = m.find() ? Integer.parseInt(m.group(1)) : 0;
            hitbox.add(n);
            wider |= n > 0;
        }
        if (wider) out.add("hitbox", hitbox);
        out.addProperty("trigger", page.get("trigger").getAsInt());
        out.addProperty("solid", page.get("priorityType").getAsInt() == 1 && !page.get("through").getAsBoolean());
        JsonObject sprite = sprite(page);
        if (sprite != null) out.add("sprite", sprite);
        // (Below characters: lying on the floor, a footprint.)
        if (sprite != null && page.get("priorityType").getAsInt() == 0
                || sprite != null && LYING.getOrDefault(map, Set.of()).contains(ev.get("name").getAsString())) out.addProperty("below", true);
        boolean says = says(page, out);
        String list = page.getAsJsonArray("list").toString();
        boolean fades = list.contains("fadeOut(");
        // Saying it again and again while OMORI is there (a parallel page: its first wait, in frames), maybe more as
        // OMORI goes on ("$gamePlayer.x >= N": the line said is the one for how many of those it has passed).
        if (page.get("trigger").getAsInt() == 4 && says) {
            int every = firstWait(page);
            if (every > 0) out.addProperty("every", every);
            JsonArray stages = new JsonArray();
            Matcher past = Pattern.compile("\\$gamePlayer\\.x >= (\\d+)").matcher(list);
            while (past.find()) stages.add(Integer.parseInt(past.group(1)));
            if (!stages.isEmpty()) out.add("stages", stages);
        }
        // Going along with OMORI once used (an extra follower: SOMETHING), saying its lines again every so often (the
        // wait of its page that does, in frames); or saying nothing more
        // ("quiet": BASIL, at the top of his tower).
        if (list.contains("addExtraFollower(")) {
            int every = 0;
            for (JsonElement p : pages) {
                if (p.getAsJsonObject() == page || p.getAsJsonObject().get("trigger").getAsInt() != 4) continue;
                int wait = firstWait(p.getAsJsonObject());
                if (wait > 0) every = wait;
            }
            out.addProperty("follows", every > 0 ? every : 600);
            if (every == 0) out.addProperty("quiet", true);
        }
        Matcher square = Pattern.compile("<Activation Square: (\\d+)>").matcher(list);
        if (square.find() && fades) out.addProperty("vanish", Integer.parseInt(square.group(1)));
        // (The self switch it turns on: A mostly; MEWO, cut open, B.)
        Matcher turned = Pattern.compile("\"parameters\":\\[\"([A-D])\",0\\]|'([A-D])'\\], true").matcher(list);
        String letter = turned.find() ? (turned.group(1) != null ? turned.group(1) : turned.group(2)) : null;
        if (letter != null) {
            JsonObject after = after(pages, letter, new HashSet<>(Set.of(letter)));
            JsonObject next = null;
            for (JsonElement p : pages) {
                JsonObject c = p.getAsJsonObject().getAsJsonObject("conditions");
                if (c.get("selfSwitchValid").getAsBoolean() && c.get("selfSwitchCh").getAsString().equals(letter)) next = p.getAsJsonObject();
            }
            if (after != null && next != null && next.get("trigger").getAsInt() == 3 && !says && !out.has("ask")
                    && !after.getAsJsonArray("lines").isEmpty()) {
                // (Set off, saying nothing, then going on at once by itself (an autorun page): what that says is what
                // it says, then it is gone; someone going along with OMORI from there on: RAFT's BASIL, out of the stump.)
                out.add("lines", after.getAsJsonArray("lines"));
                if (after.has("sound") && !out.has("sound")) out.add("sound", after.get("sound"));
                Matcher follower = Pattern.compile("addExtraFollower\\('([^']*)', '([^']*)', (\\d+)").matcher(next.getAsJsonArray("list").toString());
                if (follower.find()) {
                    JsonObject image = new JsonObject();
                    image.addProperty("characterName", follower.group(2));
                    image.addProperty("characterIndex", Integer.parseInt(follower.group(3)));
                    image.addProperty("direction", 2);
                    image.addProperty("pattern", 1);
                    JsonObject looks = new JsonObject();
                    looks.add("image", image);
                    looks.addProperty("stepAnime", false);
                    JsonObject drawn = sprite(looks);
                    if (drawn != null) out.add("follower", drawn);
                    out.addProperty("follows", 600);
                    out.addProperty("quiet", true);
                }
                after = new JsonObject();
                after.add("lines", new JsonArray());
            }
            if (after != null) {
                out.add("after", after);
                if (fades) out.addProperty("fade", true);
            }
            for (JsonElement c : page.getAsJsonArray("list")) {
                JsonObject cmd = c.getAsJsonObject();
                if (cmd.get("code").getAsInt() != 223) continue;
                JsonArray tone = cmd.getAsJsonArray("parameters").get(0).getAsJsonArray();
                if (tone.get(0).getAsInt() == 0 && tone.get(1).getAsInt() == 0 && tone.get(2).getAsInt() == 0) continue;
                out.add("tint", tone);
                // (Kept so if nothing tints it back: TWOSIDE's mirrors, darker each one broken.)
                if (!page.getAsJsonArray("list").toString().contains("[[0,0,0,0]")) {
                    out.addProperty("tintStays", true);
                }
                break;
            }
            // (Something that only changes, saying nothing: its sound is what it does.)
            JsonObject sound = sound(page);
            if (sound != null && !out.has("sound")) {
                out.add("sound", sound);
                SOUNDS.add(SE_NAMES.get(sound.get("name").getAsString()));
            }
        }
        // SPIDER's web round BASIL: cut, gone.
        if (ev.get("name").getAsString().equals("omoriWeb")) {
            JsonObject gone = new JsonObject();
            gone.add("lines", new JsonArray());
            out.add("after", gone);
        }
        // CAT DISSECTION's BUTLER: what his later pages say, in order (once he has given the key, once MEWO is cut
        // open and after).
        if (ev.get("name").getAsString().equals("BUTLER")) {
            JsonArray later = new JsonArray();
            boolean past = false;
            for (JsonElement p : pages) {
                if (p.getAsJsonObject() == page) { past = true; continue; }
                if (!past) continue;
                JsonObject said = new JsonObject();
                if (says(p.getAsJsonObject(), said)) later.add(said.getAsJsonArray("lines"));
            }
            out.add("later", later);
        }
        // CAT DISSECTION's MEWO: how she stares each time OMORI is asked (if variable 1000 = n), and the question.
        if (ev.get("name").getAsString().equals("MEWO")) {
            JsonArray stares = new JsonArray();
            JsonArray question = null;
            for (JsonElement c : page.getAsJsonArray("list")) {
                JsonObject cmd = c.getAsJsonObject();
                if (cmd.toString().contains("ShowChoices")) break;
                String m = message(cmd);
                if (m == null) continue;
                JsonArray line = line(m);
                if (line == null) continue;
                if (cmd.get("indent").getAsInt() > 0) stares.add(line);
                else question = line;
            }
            out.add("stares", stares);
            if (question != null) out.add("question", question);
        }
        // What it is once the BLACK KEY is picked up (its page for the switch the key turns on): another drawing or none,
        // what it says, its sound; fading away once used then ("withKey").
        for (JsonElement p : pages) {
            JsonObject c = p.getAsJsonObject().getAsJsonObject("conditions");
            if (keySwitch == 0 || !c.get("switch1Valid").getAsBoolean() || c.get("switch1Id").getAsInt() != keySwitch
                    || c.get("selfSwitchValid").getAsBoolean()) continue;
            JsonObject keyed = new JsonObject();
            JsonObject then = sprite(p.getAsJsonObject());
            if (then != null) keyed.add("sprite", then);
            says(p.getAsJsonObject(), keyed);
            JsonObject sound = sound(p.getAsJsonObject());
            if (sound != null && !keyed.has("sound")) {
                keyed.add("sound", sound);
                SOUNDS.add(SE_NAMES.get(sound.get("name").getAsString()));
            }
            out.add("withKey", keyed);
        }
        return sprite != null || says || out.has("after") ? out : null;
    }

    /**
     * What an event is once its self switch (letter) is on: that page's drawing (or none) and what it says; if it says
     * one line until a variable counts up to n ("if variable V = n": that line then, the other till then, counting),
     * which ("until" n, "counter" V, "reached": the line then); and what it is once that page turns another self
     * switch on ("next", the same way: SAFE SPOT's MARI?, her mind expanding). Null if no page needs that one.
     */
    static JsonObject after(JsonArray pages, String letter, Set<String> seen) throws Exception {
        for (JsonElement p : pages) {
            JsonObject page = p.getAsJsonObject(), c = page.getAsJsonObject("conditions");
            if (!c.get("selfSwitchValid").getAsBoolean() || !c.get("selfSwitchCh").getAsString().equals(letter)) continue;
            JsonObject after = new JsonObject();
            JsonObject then = sprite(page);
            if (then != null) after.add("sprite", then);
            // (Lying on the floor, below characters: TWOSIDE's broken mirrors' glass.)
            if (then != null && page.get("priorityType").getAsInt() == 0) after.addProperty("below", true);
            JsonArray list = page.getAsJsonArray("list");
            JsonObject first = list.get(0).getAsJsonObject();
            JsonArray cond = first.getAsJsonArray("parameters");
            if (first.get("code").getAsInt() == 111 && cond.get(0).getAsInt() == 1 && cond.get(2).getAsInt() == 0
                    && cond.get(4).getAsInt() == 0 && list.toString().contains("\"code\":411")) {
                JsonArray reached = new JsonArray(), till = new JsonArray();
                boolean otherwise = false;
                for (JsonElement e : list) {
                    JsonObject cmd = e.getAsJsonObject();
                    if (cmd.get("code").getAsInt() == 411 && cmd.get("indent").getAsInt() == 0) otherwise = true;
                    String m = message(cmd);
                    JsonArray line = m == null ? null : line(m);
                    if (line != null) (otherwise ? till : reached).add(line);
                }
                after.add("lines", till);
                after.add("reached", reached);
                after.addProperty("until", cond.get(3).getAsInt());
                after.addProperty("counter", cond.get(1).getAsInt());
            } else {
                says(page, after);
                // (Only a sound once used: TIME's phone, its dial tone.)
                JsonObject sound = sound(page);
                if (sound != null && !after.has("sound")) {
                    after.add("sound", sound);
                    SOUNDS.add(SE_NAMES.get(sound.get("name").getAsString()));
                }
            }
            Matcher turned = Pattern.compile("\"code\":123,\"indent\":\\d+,\"parameters\":\\[\"([A-D])\",0\\]").matcher(list.toString());
            while (turned.find()) {
                String next = turned.group(1);
                if (!seen.add(next)) continue;
                JsonObject more = after(pages, next, seen);
                if (more != null) after.add("next", more);
                break;
            }
            return after;
        }
        return null;
    }

    /**
     * An event moving on after each of its pages (MOVING): an event for each page that says something, where it stands
     * then (touched within 3 tiles across the way), once, with that one along; the last leaves him there.
     */
    static List<JsonObject> moving(JsonObject ev, String who) throws Exception {
        List<JsonObject> out = new ArrayList<>();
        int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt(), n = 0;
        Pattern moves = Pattern.compile("\\$gameMap\\.event\\(this\\._eventId\\)\\.setPosition\\((\\d+), (\\d+)\\)");
        for (JsonElement p : ev.getAsJsonArray("pages")) {
            JsonObject page = p.getAsJsonObject();
            JsonObject e = new JsonObject();
            e.addProperty("x", x);
            e.addProperty("y", y);
            e.addProperty("name", ev.get("name").getAsString() + " " + n++);
            e.addProperty("needs", who);
            JsonArray hitbox = new JsonArray();
            for (int side : new int[]{3, 3, 0, 0}) hitbox.add(side);
            e.add("hitbox", hitbox);
            e.addProperty("trigger", 1);
            e.addProperty("solid", false);
            boolean says = says(page, e);
            JsonObject gone = new JsonObject();
            gone.add("lines", new JsonArray());
            e.add("after", gone);
            if (says && page.get("trigger").getAsInt() != 3 && page.get("trigger").getAsInt() != 4) out.add(e);
            Matcher m = moves.matcher(page.getAsJsonArray("list").toString());
            while (m.find()) {
                x = Integer.parseInt(m.group(1));
                y = Integer.parseInt(m.group(2));
            }
        }
        if (!out.isEmpty()) out.get(out.size() - 1).addProperty("leaves", true);
        return out;
    }

    /** What the BLACK KEY's place says once it is picked up (its page for self switch A), as an event; or null. */
    static JsonObject keySpot(JsonObject ev) throws Exception {
        for (JsonElement p : ev.getAsJsonArray("pages")) {
            JsonObject page = p.getAsJsonObject(), c = page.getAsJsonObject("conditions");
            if (!c.get("selfSwitchValid").getAsBoolean()) continue;
            JsonObject out = new JsonObject();
            out.addProperty("x", ev.get("x").getAsInt());
            out.addProperty("y", ev.get("y").getAsInt());
            out.addProperty("name", ev.get("name").getAsString());
            out.addProperty("trigger", 0);
            out.addProperty("solid", false);
            return says(page, out) ? out : null;
        }
        return null;
    }

    /**
     * SPIDER's scene: what BASIL says once OMORI has cut him out of the web ("Basil2 The Second"), what he says going
     * along (the "Scene" event's lines, a group each time it waits a while), and when he is left behind (its last page).
     */
    static JsonObject spider(JsonObject map) throws Exception {
        JsonObject out = new JsonObject();
        JsonArray chatter = new JsonArray(), left = new JsonArray();
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e == null || e.isJsonNull()) continue;
            JsonObject ev = e.getAsJsonObject();
            String name = ev.get("name").getAsString();
            JsonArray pages = ev.getAsJsonArray("pages");
            if (name.equals("Basil2 The Second")) {
                for (JsonElement p : pages) {
                    JsonObject said = new JsonObject();
                    if (says(p.getAsJsonObject(), said)) out.add("freed", said.getAsJsonArray("lines"));
                }
            } else if (name.equals("Scene")) {
                for (int i = 1; i < pages.size(); i++) {
                    JsonArray group = new JsonArray();
                    for (JsonElement c : pages.get(i).getAsJsonObject().getAsJsonArray("list")) {
                        JsonObject cmd = c.getAsJsonObject();
                        boolean wait = cmd.get("code").getAsInt() == 230 && cmd.getAsJsonArray("parameters").get(0).getAsInt() >= 50;
                        if (wait && !group.isEmpty() && i == 1) {
                            chatter.add(group);
                            group = new JsonArray();
                        }
                        String m = message(cmd);
                        JsonArray line = m == null ? null : line(m);
                        if (line != null) (i == 1 ? group : left).add(line);
                    }
                    if (i == 1 && !group.isEmpty()) chatter.add(group);
                }
            }
        }
        out.add("chatter", chatter);
        out.add("left", left);
        return out;
    }

    /** A page's first Wait at its top level (frames), or 0. */
    static int firstWait(JsonObject page) {
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            if (cmd.get("code").getAsInt() == 230 && cmd.get("indent").getAsInt() == 0) return cmd.getAsJsonArray("parameters").get(0).getAsInt();
        }
        return 0;
    }

    /** A page's drawing (a character sheet's frames), or null. */
    static JsonObject sprite(JsonObject page) throws Exception {
        JsonObject image = page.getAsJsonObject("image");
        String sheet = image.get("characterName").getAsString();
        if (sheet.isEmpty() || SKIP_SHEETS.contains(sheet)) return null;
        BufferedImage img = sheet(sheet);
        if (img == null) return null;
        int w = img.getWidth(), h = img.getHeight(), fw, fh, bx = 0, by = 0, frames = 3;
        String bare = sheet.replace("!", "");
        // (TDS: "%(N)" N frames a row instead of 3.)
        Matcher many = Pattern.compile("%\\((\\d+)\\)").matcher(bare);
        int across = many.find() ? Integer.parseInt(many.group(1)) : 3;
        if (bare.startsWith("[SF]")) { fw = w; fh = h; frames = 1; }
        else if (bare.startsWith("$")) { fw = w / across; fh = h / 4; frames = across; }
        else { fw = w / 12; fh = h / 8; int i = image.get("characterIndex").getAsInt(); bx = i % 4 * 3 * fw; by = i / 4 * 4 * fh; }
        int row = Math.max(0, image.get("direction").getAsInt() / 2 - 1);
        JsonObject sprite = new JsonObject();
        sprite.addProperty("sheet", sheetName(sheet));
        sprite.addProperty("sw", w);
        sprite.addProperty("sh", h);
        sprite.addProperty("fw", fw);
        sprite.addProperty("fh", fh);
        JsonArray uv = new JsonArray();
        for (int f = 0; f < frames; f++) {
            JsonArray one = new JsonArray();
            one.add(bx + f * fw);
            one.add(frames == 1 ? 0 : by + row * fh);
            uv.add(one);
        }
        sprite.add("frames", uv);
        sprite.addProperty("pattern", frames == 1 ? 0 : image.get("pattern").getAsInt());
        sprite.addProperty("step", page.get("stepAnime").getAsBoolean());
        return sprite;
    }

    /**
     * What a page says, into out: its ShowMessage lines at their shallowest depth (the lines always said), or its
     * question; the variable picking one of them each time ("counter"); the sound before them. Whether it says anything.
     */
    static boolean says(JsonObject page, JsonObject out) throws Exception {
        int indent = Integer.MAX_VALUE;
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            if (message(cmd) != null) indent = Math.min(indent, cmd.get("indent").getAsInt());
        }
        JsonArray lines = new JsonArray();
        JsonObject ask = ask(page);
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            String m = message(cmd);
            // (Asking: only what is said before the question, at the top: SNOWY HILL's FLOWER CROWN.)
            if (ask != null && (cmd.toString().contains("AddChoice") || m != null && line(m) != null && ask.getAsJsonArray("question").equals(line(m)))) break;
            if (m == null || cmd.get("indent").getAsInt() != indent) continue;
            JsonArray line = line(m);
            if (line != null) lines.add(line);
        }
        out.add("lines", lines);
        if (ask != null) out.add("ask", ask);
        int counter = counter(page, indent);
        if (counter != 0 && lines.size() > 1) out.addProperty("counter", counter);
        JsonObject sound = sound(page);
        if (sound != null && (lines.size() > 0 || ask != null)) {
            out.add("sound", sound);
            SOUNDS.add(SE_NAMES.get(sound.get("name").getAsString()));
        }
        return lines.size() > 0 || ask != null;
    }

    /**
     * The variable its lines are said by, one each time in turn (each in "if variable V = n", V counting up: SCRIBBLE's
     * lines), or 0 if they are all said.
     */
    static int counter(JsonObject page, int indent) {
        int variable = 0;
        JsonObject last = null;
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            if (message(cmd) != null && cmd.get("indent").getAsInt() == indent) {
                JsonArray p = last == null ? null : last.getAsJsonArray("parameters");
                if (p == null || last.get("code").getAsInt() != 111 || p.get(0).getAsInt() != 1) return 0;
                if (variable != 0 && variable != p.get(1).getAsInt()) return 0;
                variable = p.get(1).getAsInt();
            }
            if (cmd.get("code").getAsInt() == 111 && cmd.get("indent").getAsInt() == indent - 1) last = cmd;
        }
        return variable;
    }

    /** The sound it plays before saying anything (Play SE: its name, volume and pitch), or null. */
    static JsonObject sound(JsonObject page) {
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            if (message(cmd) != null) return null;
            if (cmd.get("code").getAsInt() != 250) continue;
            JsonObject se = cmd.getAsJsonArray("parameters").get(0).getAsJsonObject();
            String name = se.get("name").getAsString();
            if (name.isEmpty()) continue;
            SE_NAMES.put(sheetName(name), name);
            JsonObject out = new JsonObject();
            out.addProperty("name", sheetName(name));
            out.addProperty("volume", se.get("volume").getAsInt());
            out.addProperty("pitch", se.get("pitch").getAsInt());
            return out;
        }
        return null;
    }

    /**
     * The sounds events make: fetched (audio/se), as the mod's sounds/blackspace/se/&lt;name&gt;.ogg, and in its
     * sounds.json as "blackspace.se.&lt;name&gt;" (added before its last line when missing).
     */
    static void sounds(Path res) throws Exception {
        Path cache = chars.resolveSibling("se"), to = res.resolve("assets/omori/sounds/blackspace/se");
        Files.createDirectories(cache);
        Files.createDirectories(to);
        Path json = res.resolve("assets/omori/sounds.json");
        String text = Files.readString(json);
        StringBuilder added = new StringBuilder();
        for (String name : SOUNDS) {
            Path p = cache.resolve(name + ".ogg");
            if (!Files.exists(p)) fetch((MUSIC.contains(name) ? "audio/bgm/" : "audio/se/") + name + ".ogg", p);
            if (!Files.exists(p)) continue;
            String id = sheetName(name);
            Files.copy(p, to.resolve(id + ".ogg"), StandardCopyOption.REPLACE_EXISTING);
            if (!text.contains("\"blackspace.se." + id + "\"")) {
                added.append(",\n  \"blackspace.se.").append(id).append("\": {\"sounds\": [\"omori:blackspace/se/").append(id).append("\"]}");
            }
        }
        if (!added.isEmpty()) {
            int end = text.lastIndexOf('}');
            String head = text.substring(0, end).stripTrailing();
            Files.writeString(json, head + added + "\n}\n");
        }
    }

    /**
     * A question with choices (TDS' AddChoice ... ShowMessage ... ShowChoices): the question, its choices, which of them
     * just end it (their label isn't the first choice's), and the lines that may answer (after the first label; one of
     * them, as OMORI picks by a random variable). Null if the page asks nothing.
     */
    static JsonObject ask(JsonObject page) throws Exception {
        JsonArray list = page.getAsJsonArray("list");
        JsonArray choices = new JsonArray(), ends = new JsonArray(), replies = new JsonArray();
        String answerLabel = null, question = null;
        int choice = 0;
        boolean afterLabel = false;
        for (JsonElement c : list) {
            JsonObject cmd = c.getAsJsonObject();
            int code = cmd.get("code").getAsInt();
            String p = cmd.getAsJsonArray("parameters").size() > 0 && cmd.getAsJsonArray("parameters").get(0).isJsonPrimitive()
                    ? cmd.getAsJsonArray("parameters").get(0).getAsString() : "";
            if (code == 356 && p.startsWith("AddChoice ")) {
                String[] parts = p.split(" ");
                String id = parts[1], label = parts.length > 2 ? parts[2] : "";
                if (answerLabel == null) answerLabel = label;
                if (!label.equals(answerLabel)) ends.add(choice);
                int dot = id.indexOf('.');
                String text = yamlText(id.substring(0, dot), id.substring(dot + 1));
                if (text == null) return null;
                String key = "blackspace.omori." + id.substring(0, dot) + "." + id.substring(dot + 1);
                LANG.put(key, clean(text));
                choices.add(key);
                choice++;
            } else if (message(cmd) != null && choices.size() > 0 && !afterLabel && question == null) {
                question = message(cmd);
            } else if (code == 118 && answerLabel != null) {
                afterLabel = p.equals(answerLabel);
            } else if (afterLabel && message(cmd) != null) {
                JsonArray line = line(message(cmd));
                if (line != null) replies.add(line);
            }
        }
        if (choices.size() == 0 || question == null) return null;
        JsonObject out = new JsonObject();
        out.add("question", line(question));
        out.add("choices", choices);
        out.add("ends", ends);
        out.add("replies", replies);
        return out;
    }

    static boolean unconditional(JsonObject page) {
        JsonObject c = page.getAsJsonObject("conditions");
        for (String k : List.of("actorValid", "itemValid", "selfSwitchValid", "switch1Valid", "switch2Valid", "variableValid"))
            if (c.get(k).getAsBoolean()) return false;
        return true;
    }

    /** "file.message_N" of a ShowMessage command, or null. */
    static String message(JsonObject cmd) {
        if (cmd.get("code").getAsInt() != 356) return null;
        String p = cmd.getAsJsonArray("parameters").get(0).getAsString();
        return p.startsWith("ShowMessage ") ? p.substring("ShowMessage ".length()).trim() : null;
    }

    /** [speaker key or "", text key] of a line, its texts put in LANG. */
    static JsonArray line(String id) throws Exception {
        int dot = id.indexOf('.');
        String file = id.substring(0, dot), msg = id.substring(dot + 1);
        String raw = yamlText(file, msg);
        if (raw == null) return null;
        String speaker = "";
        Matcher n = Pattern.compile("\\\\n<([^>]*)>").matcher(raw);
        // (Or OMORI's codes for its friends' name boxes: \bas BASIL...)
        Matcher friend = Pattern.compile("^\\s*\\\\(bas|kel|aub|her|mar|omo|sun)(?![a-z])").matcher(raw);
        String who = n.find() ? n.group(1).trim() : friend.find() ? FRIENDS.get(friend.group(1)) : null;
        if (who != null) {
            speaker = "blackspace.omori.speaker." + who.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
            LANG.put(speaker, who);
        }
        String key = "blackspace.omori." + file + "." + msg;
        LANG.put(key, clean(raw));
        face(key, yamlField(file, msg, "faceset"), yamlField(file, msg, "faceindex"));
        JsonArray out = new JsonArray();
        out.add(speaker);
        out.add(key);
        return out;
    }

    /** OMORI's message codes out: names, fonts, colours, icons, waits; actors' names in; &lt;br&gt;: a new line. */
    static String clean(String s) {
        StringBuilder out = new StringBuilder();
        for (String part : s.split("<br>")) {
            String line = cleanLine(part);
            if (!line.isEmpty()) out.append(out.isEmpty() ? "" : "\n").append(line);
        }
        return out.toString();
    }

    static String cleanLine(String s) {
        // (Quotes in what is said: TIME's MOM on the phone.)
        s = s.replace("\\\"", "\"").replaceAll("\\\\$", "\"");
        s = s.replaceAll("\\\\n<[^>]*>", "").replaceAll("\\\\fn<[^>]*>", "");
        s = s.replace("\\n[1]", "OMORI").replace("\\n[8]", "SUNNY").replaceAll("\\\\n\\[\\d+\\]", "OMORI");
        s = s.replaceAll("\\\\[A-Za-z]{1,3}\\[[^\\]]*\\]", "").replaceAll("\\\\[!|.^<>{}]", "");
        s = s.replaceAll("\\\\[a-z]{2,4}(?=[A-Z])", "");
        // (A friend's name box and nothing said: the BLANK FACES.)
        s = s.replaceAll("^\\s*\\\\(bas|kel|aub|her|mar|omo|sun)\\s*$", "");
        return s.replaceAll("\\s+", " ").trim();
    }

    /** message_N's text in languages/en/<file>.yaml (fetched once). */
    /** A line's face, if it has one whose sheet there is: into FACES, its picture into the mod. */
    static void face(String key, String sheet, String index) throws Exception {
        if (sheet == null || index == null || sheet.isEmpty()) return;
        String name = sheetName(sheet) + "_" + index.trim();
        Path out = facesOut.resolve(name + ".png");
        if (!Files.exists(out)) {
            Path p = chars.resolveSibling("faces").resolve(sheet + ".png");
            Files.createDirectories(p.getParent());
            if (!Files.exists(p)) fetch("img/faces/" + sheet + ".png", p);
            if (!Files.exists(p)) return;
            BufferedImage img = ImageIO.read(p.toFile());
            int i = Integer.parseInt(index.trim()), s = 106;
            if ((i / 4 + 1) * s > img.getHeight()) return;
            BufferedImage strip = new BufferedImage(s, s * 3, BufferedImage.TYPE_INT_ARGB);
            for (int f = 0; f < 3; f++) strip.getGraphics().drawImage(img.getSubimage(i % 4 * s, i / 4 * s, s, s), 0, f * s, null);
            ImageIO.write(strip, "png", out.toFile());
        }
        FACES.put(key, name);
    }

    /** One of message_N's other fields (faceset, faceindex) in languages/en/&lt;file&gt;.yaml, or null. */
    static String yamlField(String file, String msg, String field) throws Exception {
        Path p = langs.resolve(file + ".yaml");
        if (!Files.exists(p)) return null;
        List<String> lines = Files.readAllLines(p);
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).trim().equals(msg + ":")) continue;
            for (int j = i + 1; j < lines.size(); j++) {
                String l = lines.get(j);
                if (!l.isEmpty() && !Character.isWhitespace(l.charAt(0))) break;
                if (l.trim().startsWith(field + ":")) return l.trim().substring(field.length() + 1).trim().replaceAll("^\"|\"$", "");
            }
        }
        return null;
    }

    static String yamlText(String file, String msg) throws Exception {
        Path p = langs.resolve(file + ".yaml");
        if (!Files.exists(p)) fetch("languages/en/" + file + ".yaml", p);
        if (!Files.exists(p)) return null;
        List<String> lines = Files.readAllLines(p);
        for (int i = 0; i < lines.size(); i++) {
            if (!lines.get(i).trim().equals(msg + ":")) continue;
            for (int j = i + 1; j < lines.size(); j++) {
                String l = lines.get(j);
                if (!l.isEmpty() && !Character.isWhitespace(l.charAt(0))) break;
                String t = l.trim();
                if (t.startsWith("text:")) {
                    StringBuilder text = new StringBuilder(t.substring(5).trim());
                    for (int k = j + 1; k < lines.size(); k++) {
                        String more = lines.get(k).trim();
                        if (more.isEmpty() || more.matches("[a-z_]+:.*") || !Character.isWhitespace(lines.get(k).charAt(0))) break;
                        text.append(' ').append(more);
                    }
                    return text.toString().replaceAll("^\"|\"$", "");
                }
            }
        }
        return null;
    }

    static BufferedImage sheet(String sheet) throws Exception {
        Path p = chars.resolve(sheet + ".png");
        if (!Files.exists(p)) fetch("img/characters/" + sheet + ".png", p);
        return Files.exists(p) ? ImageIO.read(p.toFile()) : null;
    }

    static void fetch(String path, Path to) throws Exception {
        String url = RAW + path.replace("%", "%25").replace("!", "%21").replace("$", "%24").replace("[", "%5B").replace("]", "%5D").replace(" ", "%20");
        try (var in = new java.net.URL(url).openStream()) {
            Files.copy(in, to);
        } catch (java.io.IOException e) {
            System.out.println("missing " + path);
        }
    }

    /** A sheet's name as a texture name ($, !, [SF] off, lower case). */
    static String sheetName(String sheet) {
        return sheet.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
    }

    /** The lines into the lang file (replacing older ones of BLACK SPACE's sequences). */
    static void mergeLang(Path lang) throws Exception {
        JsonObject json = JsonParser.parseString(Files.readString(lang)).getAsJsonObject();
        LANG.forEach(json::addProperty);
        Files.writeString(lang, new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create().toJson(json));
    }
}
