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
    /** CE 217: map, x, y, direction, name. (463's direction, door, key and raft: changed after this by tools/church/Hedges.story.) */
    static final Object[][] SEQUENCES = {
            {448, 34, 34, 2, "Suspense"}, {445, 30, 29, 2, "Subconscious Spill"}, {265, 46, 11, 2, "Empty Field"},
            {505, 48, 17, 2, "Neighborhood"}, {454, 13, 8, 2, "Forest of Stumps"}, {451, 9, 11, 2, "Cat Dissection"},
            {458, 8, 21, 2, "Watermelon"}, {508, 31, 13, 2, "Scribbles"}, {459, 53, 26, 2, "Spider"},
            {507, 78, 76, 2, "Safe Spot"}, {509, 15, 15, 2, "Meat Room"}, {460, 27, 77, 2, "Elevator"},
            {510, 34, 34, 2, "Fish out of Water"}, {463, 10, 83, 2, "Raft"}, {512, 14, 2, 2, "Twoside"},
            {511, 20, 22, 2, "Time"}, {506, 36, 19, 2, "Incubation Chamber"}, {464, 10, 159, 8, "Playground"},
            {455, 18, 73, 2, "Snowy Hill"}};
    /**
     * Places inside a sequence's (assets/omori/blackspace/insides.json), gone into by its ways (OMORI's teleports): map,
     * where its way in comes out, facing, name, the sequence's map. SNOWY HILL's church: the CHURCH OF SOMETHING.
     */
    static final Object[][] INSIDES = {{456, 10, 46, 8, "Church of Something", 455}};
    static final String RAW = "https://raw.githubusercontent.com/Escartem/OmoriSource/master/project/";
    /** OMORI's name box codes for its friends. */
    static final Map<String, String> FRIENDS = Map.of("bas", "BASIL", "kel", "KEL", "aub", "AUBREY", "her", "HERO", "mar", "MARI",
            "omo", "OMORI", "sun", "SUNNY");

    /** Events left out of a sequence (map -> names): WATERMELON without BASIL (nor what he does there). */
    static final Map<Integer, Set<String>> NO_EVENTS = Map.of(
            // (WATERMELON: nor the FLOWER CROWN, the user's "que ya no este la flower crown en esa zona".)
            458, Set.of("Basil", "initialize", "INIT", "Dialogue", "Crown"),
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
     * RAFT's BASIL on its path, the raft (yes: away on it); PLAYGROUND's friends, as they are once BASIL is gone (their
     * last page, switch 234).
     */
    static final Map<Integer, Map<String, Object[]>> NEEDS = Map.of(460, Map.of("Elevator", new Object[]{1, "Basil", true}),
            463, Map.of("Dialogue", new Object[]{-1, "INIT", false}, "Board", new Object[]{-1, null, true}),
            464, Map.of("HERO", new Object[]{1, null, false}, "KEL", new Object[]{1, null, false}, "AUBREY", new Object[]{1, null, false}));
    /**
     * Events moved to another tile and drawn see-through (map -> name -> [x, y, opacity 0-255]): TIME's light, over
     * its phone (in OMORI it hangs over it, drawn above characters), a quarter see-through.
     */
    static final Map<Integer, Map<String, int[]>> LOOKS = Map.of(511, Map.of("EV003", new int[]{14, 7, 191}),
            // (PLAYGROUND's HERO where his scene leaves him, to be talked to there.)
            464, Map.of("HERO", new int[]{10, 18, 255}));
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
        JsonArray all = new JsonArray(), insides = new JsonArray();
        List<Object[]> both = new ArrayList<>(Arrays.asList(SEQUENCES));
        both.addAll(Arrays.asList(INSIDES));
        for (Object[] s : both) {
            int id = (int) s[0];
            boolean inside = s.length > 5;
            JsonObject seq = new JsonObject();
            seq.addProperty("map", id);
            if (inside) seq.addProperty("parent", (int) s[5]);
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
                    else if (name.equals("Black Key") && id == 512) {
                        // (Not lying about: left by OMORI?, behind TWOSIDE's last mirror (twoside/MirrorFight).)
                    } else if (name.equals("Black Key")) {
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
                            moving(ev, MOVING.get(id)[1], map, id).forEach(events::add);
                            continue;
                        }
                        JsonObject out = event(ev, id);
                        // (Chasing OMORI once there: TWOSIDE's MARI.)
                        JsonObject chase = out == null ? null : chase(ev, map);
                        if (chase != null) out.add("chase", chase);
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
            // (Its way out, ridden first: RAFT's raft.)
            if (RIDES.containsKey(id)) seq.add("ride", ride(vf, RIDES.get(id)));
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
            if (inside) {
                // (Inside a sequence's place: no key there, no RED HANDS; its events only.)
                seq.remove("key");
                seq.remove("door");
                seq.add("hands", new JsonArray());
                seq.add("events", events);
                insides.add(seq);
                continue;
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
            } else if (!seq.has("key") && id != 512 && id != 506 && (givesKey != null || basil != null)) {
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
        Files.writeString(out.resolveSibling("insides.json"), new GsonBuilder().create().toJson(insides));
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
            // (Looking otherwise going along: PLAYGROUND's BASIL walking, not taking pictures.)
            JsonObject drawn = followerLooks(list);
            if (drawn != null && sprite != null && !(drawn.get("sheet").equals(sprite.get("sheet")) && drawn.get("frames").equals(sprite.get("frames")))) {
                out.add("follower", drawn);
            }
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
                if (next.getAsJsonArray("list").toString().contains("addExtraFollower(")) {
                    JsonObject drawn = followerLooks(next.getAsJsonArray("list").toString());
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
    static List<JsonObject> moving(JsonObject ev, String who, JsonObject map, int mapId) throws Exception {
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
            // (Played out as a scene, its friends' routes and all: PLAYGROUND's end.)
            if (page.getAsJsonArray("list").toString().contains("setCustomFrameXY")) e.add("scene", scene(page, map, ev.get("id").getAsInt(), mapId));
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

    /**
     * A page played out as a scene (PLAYGROUND's end): who is in it ("actors": the map's events its commands move or
     * place, or that a switch it turns on shows, as their first page has them: picture, facing, tile, move speed, and
     * the variable (at least so much) or switch they need to be seen) and what happens, in order ("ops"): waiting
     * (frames), lines said (each group waited for), sounds, the screen shaken, someone put on a tile, someone's move
     * route (see route; waited for or not), a variable or switch set, the follower there again or gone. The one going
     * along with OMORI is "follower", OMORI "player"; the variables the page needs start as so much ("vars").
     */
    static JsonObject scene(JsonObject page, JsonObject map, int self, int mapId) throws Exception {
        JsonArray ops = new JsonArray();
        Set<Integer> who = new TreeSet<>(), shownBy = new TreeSet<>();
        boolean instructed = false;
        JsonArray said = null;
        Pattern placed = Pattern.compile("\\$gameMap\\.event\\((\\d+)\\)\\.setPosition\\((\\d+), (\\d+)\\)");
        Pattern located = Pattern.compile("follower\\(0\\)\\.locate\\((\\d+), (\\d+)\\)");
        for (JsonElement c : page.getAsJsonArray("list")) {
            JsonObject cmd = c.getAsJsonObject();
            int code = cmd.get("code").getAsInt();
            JsonArray p = cmd.getAsJsonArray("parameters");
            String m = message(cmd);
            if (m != null) {
                JsonArray line = line(m);
                if (line != null) {
                    if (said == null) {
                        said = new JsonArray();
                        ops.add(op("say", "lines", said));
                    }
                    said.add(line);
                }
                continue;
            }
            if (code == 0 || code == 108 || code == 408) continue;
            said = null;
            switch (code) {
                case 230 -> ops.add(op("wait", "frames", p.get(0)));
                case 250 -> ops.add(op("se", "sound", seSound(p.get(0).getAsJsonObject())));
                case 225 -> {
                    JsonObject shake = op("shake", "power", p.get(0));
                    shake.add("speed", p.get(1));
                    shake.add("frames", p.get(2));
                    ops.add(shake);
                }
                case 121 -> {
                    for (int id = p.get(0).getAsInt(); id <= p.get(1).getAsInt(); id++) {
                        JsonObject set = op("switch", "id", new JsonPrimitive(id));
                        set.addProperty("on", p.get(2).getAsInt() == 0);
                        ops.add(set);
                        if (p.get(2).getAsInt() == 0) shownBy.add(id);
                    }
                }
                case 122 -> {
                    if (p.get(2).getAsInt() != 0 || p.get(3).getAsInt() != 0) break;
                    for (int id = p.get(0).getAsInt(); id <= p.get(1).getAsInt(); id++) {
                        JsonObject set = op("var", "id", new JsonPrimitive(id));
                        set.add("value", p.get(4));
                        ops.add(set);
                    }
                }
                case 203 -> {
                    int id = p.get(0).getAsInt();
                    if (id > 0 && id != self && p.get(1).getAsInt() == 0) {
                        ops.add(place(String.valueOf(id), p.get(2).getAsInt(), p.get(3).getAsInt()));
                        who.add(id);
                    }
                }
                case 205 -> {
                    int id = p.get(0).getAsInt();
                    if (id == 0 || id == self) break;
                    JsonObject route = op("route", "who", new JsonPrimitive(id < 0 ? instructed ? "follower" : "player" : String.valueOf(id)));
                    JsonObject list = p.get(1).getAsJsonObject();
                    route.add("moves", route(list.getAsJsonArray("list")));
                    route.addProperty("wait", list.get("wait").getAsBoolean());
                    route.addProperty("repeat", list.get("repeat").getAsBoolean());
                    ops.add(route);
                    if (id > 0) who.add(id);
                }
                case 355, 655 -> {
                    String script = p.get(0).getAsString();
                    Matcher at = placed.matcher(script);
                    if (at.find() && Integer.parseInt(at.group(1)) != self) {
                        ops.add(place(at.group(1), Integer.parseInt(at.group(2)), Integer.parseInt(at.group(3))));
                        who.add(Integer.parseInt(at.group(1)));
                    }
                    Matcher there = located.matcher(script);
                    if (there.find()) ops.add(place("follower", Integer.parseInt(there.group(1)), Integer.parseInt(there.group(2))));
                    if (script.contains("clearExtraFollowers")) ops.add(op("followerGone", null, null));
                    if (script.contains("addExtraFollower")) ops.add(op("followerThere", null, null));
                }
                case 356 -> {
                    String plugin = p.get(0).getAsString();
                    if (plugin.startsWith("exaFC.followerInstruct true")) instructed = true;
                    else if (plugin.startsWith("exaFC.clearAll")) instructed = false;
                    // (The screen on someone: watched from a little way south of them.)
                    Matcher cam = Pattern.compile("^CAM EVENT (\\d+)").matcher(plugin);
                    if (cam.find() && Integer.parseInt(cam.group(1)) != self) {
                        JsonObject watched = op("camera", "who", new JsonPrimitive(cam.group(1)));
                        watched.addProperty("back", WATCH_BACK);
                        ops.add(watched);
                        who.add(Integer.parseInt(cam.group(1)));
                    } else if (plugin.startsWith("CAM PLAYER") || plugin.startsWith("CAM DISABLE")) {
                        ops.add(op("camera", null, null));
                    }
                }
                default -> {
                }
            }
        }
        JsonObject out = new JsonObject();
        JsonArray actors = new JsonArray();
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e == null || e.isJsonNull()) continue;
            JsonObject ev = e.getAsJsonObject(), first = ev.getAsJsonArray("pages").get(0).getAsJsonObject(), c = first.getAsJsonObject("conditions");
            int id = ev.get("id").getAsInt();
            boolean shown = c.get("switch1Valid").getAsBoolean() && shownBy.contains(c.get("switch1Id").getAsInt());
            // (Not what is there anyway, as an event of its own or its BLACK KEY: the footprints to it.)
            String named = ev.get("name").getAsString();
            if (shown && !who.contains(id) && (named.equals("Black Key") || !NO_EVENTS.getOrDefault(mapId, Set.of()).contains(named) && event(ev, mapId) != null)) continue;
            if (!who.contains(id) && !shown) continue;
            JsonObject image = first.getAsJsonObject("image");
            String sheet = image.get("characterName").getAsString();
            // (Unseen ones too, moved about or followed by the screen: RAFT STUMP's camera.)
            boolean unseen = sheet.isEmpty() || SKIP_SHEETS.contains(sheet);
            if (unseen && !who.contains(id)) continue;
            JsonObject actor = unseen ? new JsonObject() : looks(sheet, image.get("characterIndex").getAsInt());
            if (actor == null) continue;
            actor.addProperty("id", String.valueOf(id));
            actor.addProperty("name", ev.get("name").getAsString());
            actor.addProperty("dir", image.get("direction").getAsInt());
            actor.addProperty("pattern", image.get("pattern").getAsInt());
            actor.addProperty("x", ev.get("x").getAsInt());
            actor.addProperty("y", ev.get("y").getAsInt());
            actor.addProperty("speed", first.get("moveSpeed").getAsInt());
            actor.addProperty("walks", first.get("walkAnime").getAsBoolean());
            // (Facing as it is whatever way it goes: a ball, the raft; stepping through its frames standing still: the raft.)
            actor.addProperty("fixed", first.get("directionFix").getAsBoolean());
            actor.addProperty("steps", first.get("stepAnime").getAsBoolean());
            if (c.get("variableValid").getAsBoolean()) {
                JsonArray needs = new JsonArray();
                needs.add(c.get("variableId").getAsInt());
                needs.add(c.get("variableValue").getAsInt());
                actor.add("needsVar", needs);
            }
            if (c.get("switch1Valid").getAsBoolean()) actor.addProperty("needsSwitch", c.get("switch1Id").getAsInt());
            actors.add(actor);
        }
        out.add("actors", actors);
        JsonObject needs = page.getAsJsonObject("conditions"), vars = new JsonObject();
        if (needs.get("variableValid").getAsBoolean()) vars.add(needs.get("variableId").getAsString(), needs.get("variableValue"));
        out.add("vars", vars);
        out.add("ops", ops);
        return out;
    }

    /**
     * Where a sequence's way out takes OMORI first (map -> [the map, its event, the page played]): RAFT's raft down the
     * river of RAFT STUMP.
     */
    static final Map<Integer, Object[]> RIDES = Map.of(463, new Object[]{304, "Boat Ride", 1});
    /**
     * How far south (tiles) of who OMORI's screen is on a scene is watched from (what happens round them in view, as on
     * OMORI's screen): PLAYGROUND's; a ride's, further (the raft, its picture as tall as three of OMORI's, a little south).
     */
    static final int WATCH_BACK = 6, RIDE_WATCH_BACK = 9;

    /**
     * That ride: its map, its scene (that event's page), the tile it is watched from first (WATCH_BACK south of the one
     * the screen follows), and how long (frames) till the one riding (what moves on and on, seen) is at the map's far end.
     */
    static JsonObject ride(Path vf, Object[] ride) throws Exception {
        int id = (int) ride[0];
        JsonObject map = JsonParser.parseString(Files.readString(vf.resolve(String.format("D%03d.json", id)))).getAsJsonObject();
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e == null || e.isJsonNull() || !e.getAsJsonObject().get("name").getAsString().equals(ride[1])) continue;
            JsonObject ev = e.getAsJsonObject();
            JsonObject scene = scene(ev.getAsJsonArray("pages").get((int) ride[2]).getAsJsonObject(), map, ev.get("id").getAsInt(), id);
            JsonObject out = new JsonObject();
            out.addProperty("map", id);
            out.add("scene", scene);
            Map<String, JsonObject> actors = new HashMap<>();
            for (JsonElement a : scene.getAsJsonArray("actors")) actors.put(a.getAsJsonObject().get("id").getAsString(), a.getAsJsonObject());
            int waited = 0;
            for (JsonElement o : scene.getAsJsonArray("ops")) {
                JsonObject op = o.getAsJsonObject();
                String kind = op.get("op").getAsString();
                if (kind.equals("camera") && op.has("who")) op.addProperty("back", RIDE_WATCH_BACK);
                if (kind.equals("camera") && op.has("who") && !out.has("watch")) {
                    JsonObject cam = actors.get(op.get("who").getAsString());
                    JsonArray at = new JsonArray();
                    at.add(cam.get("x"));
                    at.add(cam.get("y").getAsInt() + RIDE_WATCH_BACK);
                    out.add("watch", at);
                }
                if (kind.equals("wait")) waited += op.get("frames").getAsInt();
                JsonObject rider = kind.equals("route") && op.get("repeat").getAsBoolean() ? actors.get(op.get("who").getAsString()) : null;
                if (rider != null && rider.has("sheet") && !out.has("ends")) {
                    int speed = rider.get("speed").getAsInt(), far = map.get("width").getAsInt() - 1 - rider.get("x").getAsInt();
                    out.addProperty("ends", waited + far * 256 / (1 << speed));
                }
            }
            if (id == 304) rideOn(map, scene, out, vf);
            return out;
        }
        return null;
    }

    /**
     * RAFT STUMP's ride as OMORI's "Boat Ride" plays it to its end, not only its first page.
     * <p>
     * The raft goes as it does with BASIL along (switch 231: its picture's second row). Its second page waits for the
     * raft at the river's far end (event 3's x 99), then the Fadeout Screen. Then ("next") it goes down the river again
     * from the start with BASIL no longer along: the raft's first page, its picture's first row, BASIL beheaded. That
     * runs 480 frames between a Fadein and a Fadeout. Then OMORI's arrival on CONSTRUCTION IN THE LAKE (map 463's own
     * "Boat Ride", switch 1607): the raft comes in from the west to the landing (event 4 to 10, 24, the screen on
     * event 6 to 10, 21), the screen goes black, and OMORI stands on the landing (10, 30, facing up).
     */
    static void rideOn(JsonObject map, JsonObject scene, JsonObject out, Path vf) throws Exception {
        JsonArray ops = scene.getAsJsonArray("ops");
        for (JsonElement a : scene.getAsJsonArray("actors")) {
            JsonObject actor = a.getAsJsonObject();
            JsonObject along = page(map, Integer.parseInt(actor.get("id").getAsString()), 231);
            if (along != null) actor.add("dir", along.getAsJsonObject("image").get("direction"));
        }
        JsonObject until = op("until", "who", new JsonPrimitive("3"));
        until.addProperty("x", 99);
        ops.add(until);
        ops.add(op("wait", "frames", new JsonPrimitive(45)));
        ops.add(fade(true));
        JsonObject cam = op("camera", "who", new JsonPrimitive("1"));
        cam.addProperty("back", RIDE_WATCH_BACK);
        ops.add(cam);
        ops.add(turn("3", 2));
        ops.add(place("1", 0, 22));
        ops.add(place("3", 0, 25));
        ops.add(op("wait", "frames", new JsonPrimitive(120)));
        ops.add(fade(false));
        ops.add(op("wait", "frames", new JsonPrimitive(120)));
        for (String who : new String[]{"1", "3"}) {
            JsonObject on = op("route", "who", new JsonPrimitive(who));
            JsonArray moves = new JsonArray();
            JsonObject right = op("step", "dir", new JsonPrimitive(6));
            moves.add(right);
            on.add("moves", moves);
            on.addProperty("wait", false);
            on.addProperty("repeat", true);
            ops.add(on);
        }
        ops.add(op("wait", "frames", new JsonPrimitive(480)));
        ops.add(fade(true));

        // The arrival, on CONSTRUCTION IN THE LAKE.
        JsonObject lake = JsonParser.parseString(Files.readString(vf.resolve("D463.json"))).getAsJsonObject();
        JsonObject arrival = new JsonObject(), there = new JsonObject();
        JsonArray actors = new JsonArray(), steps = new JsonArray();
        for (int id : new int[]{6, 4}) {
            JsonObject ev = eventById(lake, id), first = ev.getAsJsonArray("pages").get(0).getAsJsonObject(), image = first.getAsJsonObject("image");
            String sheet = image.get("characterName").getAsString();
            JsonObject actor = sheet.isEmpty() || SKIP_SHEETS.contains(sheet) ? new JsonObject() : looks(sheet, image.get("characterIndex").getAsInt());
            actor.addProperty("id", String.valueOf(id));
            actor.addProperty("name", ev.get("name").getAsString());
            actor.addProperty("dir", image.get("direction").getAsInt());
            actor.addProperty("pattern", image.get("pattern").getAsInt());
            actor.addProperty("x", ev.get("x").getAsInt());
            actor.addProperty("y", ev.get("y").getAsInt());
            actor.addProperty("speed", first.get("moveSpeed").getAsInt());
            actor.addProperty("walks", first.get("walkAnime").getAsBoolean());
            actor.addProperty("fixed", first.get("directionFix").getAsBoolean());
            actor.addProperty("steps", first.get("stepAnime").getAsBoolean());
            actors.add(actor);
        }
        JsonObject watched = op("camera", "who", new JsonPrimitive("6"));
        watched.addProperty("back", RIDE_WATCH_BACK);
        steps.add(watched);
        steps.add(op("wait", "frames", new JsonPrimitive(120)));
        steps.add(fade(false));
        steps.add(op("wait", "frames", new JsonPrimitive(120)));
        steps.add(moveTo("6", 10, 21, false));
        steps.add(moveTo("4", 10, 24, true));
        steps.add(op("wait", "frames", new JsonPrimitive(75)));
        steps.add(fade(true));
        there.add("actors", actors);
        there.add("vars", new JsonObject());
        there.add("ops", steps);
        // (Its landing's raft, there before it: not there meanwhile, as OMORI's is not, switch 1607 on.)
        JsonArray hides = new JsonArray();
        hides.add("Board");
        there.add("hides", hides);
        arrival.addProperty("map", 463);
        arrival.add("scene", there);
        out.add("arrival", arrival);
        JsonArray landing = new JsonArray();
        landing.add(10);
        landing.add(30);
        landing.add(8);
        out.add("landing", landing);
    }

    /** That event of a map's. */
    static JsonObject eventById(JsonObject map, int id) {
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e != null && !e.isJsonNull() && e.getAsJsonObject().get("id").getAsInt() == id) return e.getAsJsonObject();
        }
        throw new IllegalArgumentException("No event " + id);
    }

    /** That event's page shown with that switch on, or null. */
    static JsonObject page(JsonObject map, int id, int switchId) {
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e == null || e.isJsonNull() || e.getAsJsonObject().get("id").getAsInt() != id) continue;
            for (JsonElement p : e.getAsJsonObject().getAsJsonArray("pages")) {
                JsonObject c = p.getAsJsonObject().getAsJsonObject("conditions");
                if (c.get("switch1Valid").getAsBoolean() && c.get("switch1Id").getAsInt() == switchId) return p.getAsJsonObject();
            }
        }
        return null;
    }

    /** OMORI's Fadeout Screen (out) or Fadein Screen: 24 frames. */
    static JsonObject fade(boolean out) {
        JsonObject o = op("fade", "out", new JsonPrimitive(out));
        o.addProperty("frames", 24);
        return o;
    }

    /** Someone (facing fixed) turned that way, fixed again. */
    static JsonObject turn(String who, int dir) {
        JsonObject route = op("route", "who", new JsonPrimitive(who));
        JsonArray moves = new JsonArray();
        JsonObject free = op("fix", "on", new JsonPrimitive(false)), face = op("face", "dir", new JsonPrimitive(dir)), fixed = op("fix", "on", new JsonPrimitive(true));
        moves.add(free);
        moves.add(face);
        moves.add(fixed);
        route.add("moves", moves);
        route.addProperty("wait", true);
        route.addProperty("repeat", false);
        return route;
    }

    /** Someone's "MOVE TO: x, y" (waited for or not). */
    static JsonObject moveTo(String who, int x, int y, boolean wait) {
        JsonObject route = op("route", "who", new JsonPrimitive(who));
        JsonArray moves = new JsonArray();
        JsonObject to = op("to", "x", new JsonPrimitive(x));
        to.addProperty("y", y);
        moves.add(to);
        route.add("moves", moves);
        route.addProperty("wait", wait);
        route.addProperty("repeat", false);
        return route;
    }

    static JsonObject op(String op, String key, JsonElement value) {
        JsonObject o = new JsonObject();
        o.addProperty("op", op);
        if (key != null) o.add(key, value);
        return o;
    }

    static JsonObject place(String who, int x, int y) {
        JsonObject o = op("place", "who", new JsonPrimitive(who));
        o.addProperty("x", x);
        o.addProperty("y", y);
        return o;
    }

    /** A sound (OMORI's SE: name, volume, pitch), given to the mod. */
    static JsonObject seSound(JsonObject se) {
        String name = se.get("name").getAsString();
        SE_NAMES.put(sheetName(name), name);
        SOUNDS.add(name);
        JsonObject out = new JsonObject();
        out.addProperty("name", sheetName(name));
        out.addProperty("volume", se.get("volume").getAsInt());
        out.addProperty("pitch", se.get("pitch").getAsInt());
        return out;
    }

    /** A character's picture: its sheet's frame size and where its block starts (by its index), or null. */
    static JsonObject looks(String sheet, int index) throws Exception {
        BufferedImage img = sheet(sheet);
        if (img == null) return null;
        int w = img.getWidth(), h = img.getHeight(), fw, fh, bx = 0, by = 0;
        String bare = sheet.replace("!", "");
        if (bare.startsWith("[SF]")) {
            fw = w;
            fh = h;
        } else if (bare.startsWith("$")) {
            fw = w / 3;
            fh = h / 4;
        } else {
            fw = w / 12;
            fh = h / 8;
            bx = index % 4 * 3 * fw;
            by = index / 4 * 4 * fh;
        }
        JsonObject out = new JsonObject();
        out.addProperty("sheet", sheetName(sheet));
        out.addProperty("sw", w);
        out.addProperty("sh", h);
        out.addProperty("fw", fw);
        out.addProperty("fh", fh);
        out.addProperty("bx", bx);
        out.addProperty("by", by);
        return out;
    }

    /**
     * A move route as the mod plays it, each move one of: step (facing 2, 4, 6, 8), back, jump (dx, dy), jumpTo (x, y),
     * to (x, y: walking there), wait (frames), face (2, 4, 6, 8), facePlayer, fix (its facing kept or not), speed, image
     * (another picture), frame (col, row of its sheet, or none: as it walks), opacity, blend (0 normal, else darker), fade
     * (frames), tremble (on), lower (px), se.
     */
    static JsonArray route(JsonArray list) throws Exception {
        JsonArray out = new JsonArray();
        Pattern xy = Pattern.compile("setCustomFrameXY\\((null|\\d+),\\s*(null|\\d+)\\)"), to = Pattern.compile("(MOVE|JUMP) TO: (\\d+), (\\d+)"),
                steps = Pattern.compile("^(UP|DOWN|LEFT|RIGHT): (\\d+)"), fade = Pattern.compile("fadeOut\\((\\d+)\\)"),
                lower = Pattern.compile("_spriteOffsetY \\+= (\\d+)");
        for (JsonElement r : list) {
            JsonObject move = r.getAsJsonObject();
            int code = move.get("code").getAsInt();
            JsonArray p = move.has("parameters") ? move.getAsJsonArray("parameters") : new JsonArray();
            switch (code) {
                case 1, 2, 3, 4 -> out.add(op("step", "dir", new JsonPrimitive(new int[]{2, 4, 6, 8}[code - 1])));
                case 13 -> out.add(op("back", null, null));
                case 14 -> {
                    JsonObject jump = op("jump", "dx", p.get(0));
                    jump.add("dy", p.get(1));
                    out.add(jump);
                }
                case 15 -> out.add(op("wait", "frames", p.get(0)));
                case 16, 17, 18, 19 -> out.add(op("face", "dir", new JsonPrimitive(new int[]{2, 4, 6, 8}[code - 16])));
                case 25 -> out.add(op("facePlayer", null, null));
                case 35, 36 -> out.add(op("fix", "on", new JsonPrimitive(code == 35)));
                case 29 -> out.add(op("speed", "speed", p.get(0)));
                case 41 -> {
                    JsonObject looks = looks(p.get(0).getAsString(), p.get(1).getAsInt());
                    if (looks != null) {
                        looks.addProperty("op", "image");
                        out.add(looks);
                    }
                }
                case 42 -> out.add(op("opacity", "value", p.get(0)));
                case 43 -> out.add(op("blend", "mode", p.get(0)));
                case 44 -> out.add(op("se", "sound", seSound(p.get(0).getAsJsonObject())));
                case 45 -> {
                    String script = p.get(0).getAsString();
                    Matcher m;
                    if ((m = xy.matcher(script)).find()) {
                        JsonObject frame = op("frame", null, null);
                        if (!m.group(1).equals("null")) {
                            frame.addProperty("col", Integer.parseInt(m.group(1)));
                            frame.addProperty("row", Integer.parseInt(m.group(2)));
                        }
                        out.add(frame);
                    } else if ((m = to.matcher(script)).find()) {
                        JsonObject there = op(m.group(1).equals("MOVE") ? "to" : "jumpTo", "x", new JsonPrimitive(Integer.parseInt(m.group(2))));
                        there.addProperty("y", Integer.parseInt(m.group(3)));
                        out.add(there);
                    } else if ((m = steps.matcher(script)).find()) {
                        int dir = Map.of("DOWN", 2, "LEFT", 4, "RIGHT", 6, "UP", 8).get(m.group(1));
                        for (int i = 0; i < Integer.parseInt(m.group(2)); i++) out.add(op("step", "dir", new JsonPrimitive(dir)));
                    } else if ((m = fade.matcher(script)).find()) {
                        out.add(op("fade", "frames", new JsonPrimitive(Integer.parseInt(m.group(1)))));
                    } else if ((m = lower.matcher(script)).find()) {
                        out.add(op("lower", "px", new JsonPrimitive(Integer.parseInt(m.group(1)))));
                    } else if (script.contains("EventTremble.start")) {
                        out.add(op("tremble", "on", new JsonPrimitive(true)));
                    } else if (script.contains("EventTremble.stop")) {
                        out.add(op("tremble", "on", new JsonPrimitive(false)));
                    }
                }
                default -> {
                }
            }
        }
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
     * along (the "Scene" event's lines, a group each time it waits a while), and when he is left behind (its later
     * pages, a group each time someone moves: BASIL looking round, OMORI backing away). Where the spiders come onto him
     * ("Step": OMORI within 2 tiles, one more each; how dark the screen gets then and how the spider's legs over it are,
     * OMORI's Move Picture of its dark_overlay and fear_spiders_effect: opacity, scale %, opacity, over how many frames;
     * -1: as they were), the spiders on him ("Align": the animation played on him over and over with 1, 2, 3 of them,
     * each frame [cell of its strip, x, y, mirrored]) and how they eat him (his picture then, each frame [u, v, frames
     * shown]; its sound).
     */
    static JsonObject spider(JsonObject map) throws Exception {
        JsonObject out = new JsonObject();
        JsonArray chatter = new JsonArray(), left = new JsonArray(), steps = new JsonArray(), clinging = new JsonArray();
        // (The pictures shown there, by number.)
        Map<Integer, String> pictures = new HashMap<>();
        Matcher shown = Pattern.compile("\"code\":231,\"indent\":\\d+,\"parameters\":\\[(\\d+),\"([^\"]+)\"").matcher(map.toString());
        while (shown.find()) pictures.put(Integer.parseInt(shown.group(1)), shown.group(2));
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
                        int code = cmd.get("code").getAsInt();
                        boolean wait = code == 230 && cmd.getAsJsonArray("parameters").get(0).getAsInt() >= 50;
                        if ((i == 1 ? wait : code == 205) && !group.isEmpty()) {
                            (i == 1 ? chatter : left).add(group);
                            group = new JsonArray();
                        }
                        // (How they eat him: the route of what stands in for him, through BS_BASIL's frames.)
                        if (code == 205 && cmd.toString().contains("setCustomFrameXY")) {
                            out.add("eaten", eaten(cmd.getAsJsonArray("parameters").get(1).getAsJsonObject()));
                        }
                        String m = message(cmd);
                        JsonArray line = m == null ? null : line(m);
                        if (line != null) group.add(line);
                    }
                    if (!group.isEmpty()) (i == 1 ? chatter : left).add(group);
                }
            } else if (name.equals("Step")) {
                JsonArray step = new JsonArray();
                step.add(ev.get("x").getAsInt());
                step.add(ev.get("y").getAsInt());
                int dark = -1, scale = -1, opacity = -1, frames = 0;
                for (JsonElement p : pages) {
                    for (JsonElement c : p.getAsJsonObject().getAsJsonArray("list")) {
                        JsonObject cmd = c.getAsJsonObject();
                        if (cmd.get("code").getAsInt() != 232) continue;
                        JsonArray q = cmd.getAsJsonArray("parameters");
                        String picture = pictures.getOrDefault(q.get(0).getAsInt(), "");
                        if (picture.contains("overlay")) {
                            dark = q.get(8).getAsInt();
                            picture("dark_overlay");
                        } else if (picture.contains("spiders")) {
                            scale = q.get(6).getAsInt();
                            opacity = q.get(8).getAsInt();
                        }
                        frames = Math.max(frames, q.get(10).getAsInt());
                    }
                }
                step.add(dark);
                step.add(scale);
                step.add(opacity);
                step.add(frames);
                steps.add(step);
            } else if (name.equals("Align")) {
                // (With how many spiders on him, which animation; the frames of each.)
                Map<Integer, Integer> played = new TreeMap<>();
                for (JsonElement p : pages) {
                    int many = 0;
                    for (JsonElement c : p.getAsJsonObject().getAsJsonArray("list")) {
                        JsonObject cmd = c.getAsJsonObject();
                        JsonArray q = cmd.getAsJsonArray("parameters");
                        if (cmd.get("code").getAsInt() == 111 && q.get(0).getAsInt() == 1) many = q.get(3).getAsInt();
                        Matcher anim = Pattern.compile("follower\\(0\\)\\.requestAnimation\\((\\d+)\\)").matcher(cmd.toString());
                        if (cmd.get("code").getAsInt() == 205 && anim.find()) played.put(many, Integer.parseInt(anim.group(1)));
                    }
                }
                for (int animation : played.values()) clinging.add(animation(animation));
            }
        }
        out.add("chatter", chatter);
        out.add("left", left);
        out.add("steps", steps);
        out.add("clinging", clinging);
        return out;
    }

    /**
     * Chasing OMORI (a page moving toward the player: TWOSIDE's MARI): there once so many of the events setting the
     * variable her pages need are used ("after": their tiles, "many"); how near OMORI sets her off (Activation Square,
     * tiles), her lunge then (so many steps toward OMORI at that move speed) and its sound; the move speed she follows
     * OMORI at (OMORI's: 2^speed / 256 tiles a frame). Null if it doesn't.
     */
    static JsonObject chase(JsonObject ev, JsonObject map) {
        JsonArray pages = ev.getAsJsonArray("pages");
        JsonObject follows = null;
        for (JsonElement p : pages) if (p.getAsJsonObject().get("moveType").getAsInt() == 2) follows = p.getAsJsonObject();
        if (follows == null) return null;
        JsonObject out = new JsonObject();
        out.addProperty("speed", follows.get("moveSpeed").getAsInt());
        for (JsonElement p : pages) {
            String list = p.getAsJsonObject().getAsJsonArray("list").toString();
            Matcher near = Pattern.compile("<Activation Square: (\\d+)>").matcher(list);
            if (!list.contains("\"code\":205") || !near.find()) continue;
            out.addProperty("near", Integer.parseInt(near.group(1)));
            int steps = 0;
            for (JsonElement c : p.getAsJsonObject().getAsJsonArray("list")) {
                JsonObject cmd = c.getAsJsonObject();
                if (cmd.get("code").getAsInt() != 205) continue;
                for (JsonElement r : cmd.getAsJsonArray("parameters").get(1).getAsJsonObject().getAsJsonArray("list")) {
                    JsonObject move = r.getAsJsonObject();
                    if (move.get("code").getAsInt() == 10) steps++;
                    if (move.get("code").getAsInt() == 29 && !out.has("lungeSpeed")) {
                        out.addProperty("lungeSpeed", move.getAsJsonArray("parameters").get(0).getAsInt());
                    }
                }
            }
            out.addProperty("lunge", steps);
            JsonObject sound = sound(p.getAsJsonObject());
            if (sound != null) {
                out.add("sound", sound);
                SOUNDS.add(SE_NAMES.get(sound.get("name").getAsString()));
            }
        }
        JsonObject needs = pages.get(0).getAsJsonObject().getAsJsonObject("conditions");
        if (needs.get("variableValid").getAsBoolean()) {
            int v = needs.get("variableId").getAsInt();
            Pattern sets = Pattern.compile("\"code\":122,\"indent\":\\d+,\"parameters\":\\[" + v + "," + v + ",0,0,\\d+\\]");
            JsonArray after = new JsonArray();
            for (JsonElement e : map.getAsJsonArray("events")) {
                if (e == null || e.isJsonNull() || !sets.matcher(e.toString()).find()) continue;
                JsonArray at = new JsonArray();
                at.add(e.getAsJsonObject().get("x").getAsInt());
                at.add(e.getAsJsonObject().get("y").getAsInt());
                after.add(at);
            }
            out.add("after", after);
            out.addProperty("many", needs.get("variableValue").getAsInt());
        }
        return out;
    }

    /** How an extra follower looks (addExtraFollower's sheet and index, facing down), or null. */
    static JsonObject followerLooks(String list) throws Exception {
        Matcher follower = Pattern.compile("addExtraFollower\\('([^']*)', '([^']*)', (\\d+)").matcher(list);
        if (!follower.find()) return null;
        JsonObject image = new JsonObject();
        image.addProperty("characterName", follower.group(2));
        image.addProperty("characterIndex", Integer.parseInt(follower.group(3)));
        image.addProperty("direction", 2);
        image.addProperty("pattern", 1);
        JsonObject looks = new JsonObject();
        looks.add("image", image);
        looks.addProperty("stepAnime", false);
        return sprite(looks);
    }

    /** OMORI's animations (Animations.json, next to chars), once read. */
    static JsonArray animations;
    /** The cells of an animation's picture (192 px) cut down to the middle of them, where its spiders are. */
    static final int CELL = 192, CELL_KEPT = 48;

    /**
     * An animation played on a character, over and over: each frame [cell, x, y, mirrored] of its picture's cells (cut
     * down to CELL_KEPT, side by side: textures/blackspace/characters/&lt;its name&gt;.png).
     */
    static JsonArray animation(int id) throws Exception {
        if (animations == null) animations = JsonParser.parseString(Files.readString(chars.resolveSibling("Animations.json"))).getAsJsonArray();
        JsonObject a = animations.get(id).getAsJsonObject();
        String picture = a.get("animation1Name").getAsString();
        Path p = chars.resolveSibling("animations").resolve(picture + ".png");
        Files.createDirectories(p.getParent());
        if (!Files.exists(p)) fetch("img/animations/" + picture + ".png", p);
        BufferedImage img = ImageIO.read(p.toFile());
        int cells = img.getWidth() / CELL * (img.getHeight() / CELL);
        BufferedImage strip = new BufferedImage(cells * CELL_KEPT, CELL_KEPT, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < cells; i++) {
            int x0 = i % (img.getWidth() / CELL) * CELL + (CELL - CELL_KEPT) / 2, y0 = i / (img.getWidth() / CELL) * CELL + (CELL - CELL_KEPT) / 2;
            for (int y = 0; y < CELL_KEPT; y++) for (int x = 0; x < CELL_KEPT; x++) strip.setRGB(i * CELL_KEPT + x, y, img.getRGB(x0 + x, y0 + y));
        }
        ImageIO.write(strip, "png", facesOut.resolveSibling("characters").resolve(sheetName(picture.replace("[MAP]", "").replace('-', '_')) + ".png").toFile());
        JsonArray frames = new JsonArray();
        for (JsonElement f : a.getAsJsonArray("frames")) {
            JsonArray cell = f.getAsJsonArray().get(0).getAsJsonArray(), frame = new JsonArray();
            frame.add(cell.get(0).getAsInt());
            frame.add(cell.get(1).getAsInt());
            frame.add(cell.get(2).getAsInt());
            frame.add(cell.get(5).getAsInt());
            frames.add(frame);
        }
        return frames;
    }

    /** A picture shown over the screen (img/pictures), given to the mod (textures/blackspace/pictures). */
    static void picture(String name) throws Exception {
        Path pic = chars.resolveSibling("pictures").resolve(name + ".png");
        Files.createDirectories(pic.getParent());
        if (!Files.exists(pic)) fetch("img/pictures/" + name + ".png", pic);
        Path to = facesOut.resolveSibling("pictures").resolve(sheetName(name) + ".png");
        Files.createDirectories(to.getParent());
        if (Files.exists(pic)) Files.copy(pic, to, StandardCopyOption.REPLACE_EXISTING);
    }

    /** What a move route plays: its sheet and frames (Change Image, setCustomFrameXY, the waits after each), its sound. */
    static JsonObject eaten(JsonObject route) throws Exception {
        JsonObject out = new JsonObject();
        String sheet = null;
        List<int[]> cells = new ArrayList<>();
        for (JsonElement c : route.getAsJsonArray("list")) {
            JsonObject m = c.getAsJsonObject();
            JsonArray p = m.has("parameters") ? m.getAsJsonArray("parameters") : new JsonArray();
            switch (m.get("code").getAsInt()) {
                case 44 -> {
                    JsonObject se = p.get(0).getAsJsonObject();
                    String name = se.get("name").getAsString();
                    SE_NAMES.put(sheetName(name), name);
                    SOUNDS.add(name);
                    JsonObject sound = new JsonObject();
                    sound.addProperty("name", sheetName(name));
                    sound.addProperty("volume", se.get("volume").getAsInt());
                    sound.addProperty("pitch", se.get("pitch").getAsInt());
                    out.add("sound", sound);
                }
                case 41 -> sheet = p.get(0).getAsString();
                case 45 -> {
                    Matcher xy = Pattern.compile("setCustomFrameXY\\((\\d+),\\s*(\\d+)\\)").matcher(p.get(0).getAsString());
                    if (xy.find()) cells.add(new int[]{Integer.parseInt(xy.group(1)), Integer.parseInt(xy.group(2)), 0});
                }
                case 15 -> {
                    if (!cells.isEmpty()) cells.get(cells.size() - 1)[2] = p.get(0).getAsInt();
                }
                default -> {
                }
            }
        }
        BufferedImage img = sheet(sheet);
        int fw = img.getWidth() / 12, fh = img.getHeight() / 8;
        out.addProperty("sheet", sheetName(sheet));
        out.addProperty("sw", img.getWidth());
        out.addProperty("sh", img.getHeight());
        out.addProperty("fw", fw);
        out.addProperty("fh", fh);
        JsonArray frames = new JsonArray();
        for (int[] cell : cells) {
            JsonArray f = new JsonArray();
            f.add(cell[0] * fw);
            f.add(cell[1] * fh);
            f.add(cell[2]);
            frames.add(f);
        }
        out.add("frames", frames);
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
            // (Named otherwise in its files than where it is played: BA_Scatter, BA_scatter.ogg.)
            if (!Files.exists(p)) fetch("audio/se/" + name.substring(0, name.indexOf('_') + 1) + name.substring(name.indexOf('_') + 1).toLowerCase(Locale.ROOT) + ".ogg", p);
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
        // (OMORI's actors' names: OMORI, AUBREY, KEL, HERO, and the player's, SUNNY.)
        s = s.replace("\\n[1]", "OMORI").replace("\\n[2]", "AUBREY").replace("\\n[3]", "KEL").replace("\\n[4]", "HERO")
                .replace("\\n[8]", "SUNNY").replaceAll("\\\\n\\[\\d+\\]", "OMORI");
        // (And its text effects: \SINV[1], KEL's wavy "Maaaaaaannnnn...".)
        s = s.replaceAll("\\\\[A-Za-z]{1,4}\\[[^\\]]*\\]", "").replaceAll("\\\\[!|.^<>{}]", "");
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
