package com.omori.omorimod.blackspace;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * One of BLACK SPACE's sequences, in the order its doors lead to them (assets/omori/blackspace/sequences.json, made by
 * tools/headspace/Bs.java from OmoriSource's CE 217 and the maps' events): its map (laid out as the Vast Forest's are,
 * see headspace/Headspace, in BlackSpace.SEQUENCES), where OMORI comes in and facing, its parallax (all round it), the
 * door that closes behind it, its BLACK KEY (or who gives it, once talked to; or the events it is in one of, found once
 * used: WATERMELON's melons), the RED HANDS that take it back once it holds a key (tiles, and their direction: 2, 4,
 * 6, 8), its other events, how hard it rains there (OMORI's weather power; 0: it does not), what is shown over
 * it all (or null), how hard it snows there (SNOWY HILL) and the ride its way out takes first (RAFT's), or null.
 */
public record BlackSpaceSequence(int index, int map, int x, int y, int dir, String name, @Nullable Parallax parallax,
                                 @Nullable int[] door, @Nullable int[] key, boolean keyGiven, @Nullable String keyIn, List<int[]> hands,
                                 List<Event> events, @Nullable Spider spider, int rain,
                                 @Nullable Overlay overlay, int snow, @Nullable Ride ride) {

    /**
     * Where a way out takes OMORI first, watched (RAFT's raft down RAFT STUMP's river): its map (laid out with the
     * sequences), its scene (Bs.scene, played by BlackSpaceScene), the tile it is watched from first (south of what the
     * screen is on), and how long it goes on (OMORI's frames) till the raft is at the river's far end; then OMORI's
     * arrival (the raft coming in to the landing on the sequence's own map: a scene there, its map, no watch nor end) and
     * where OMORI is left standing ({x, y, facing}), or none (back to the room).
     */
    public record Ride(int map, JsonObject scene, int[] watch, int ends, @Nullable Ride arrival, @Nullable int[] landing) {
    }

    /**
     * SPIDER's scene: what BASIL says once cut out of the web, what he says going along with OMORI (a group each time),
     * and when the spiders get him and he is left behind (a group each time, BASIL looking round between them, OMORI
     * backing away); where the spiders come onto him, how they look on him with 1, 2, 3 of them (each frame [cell of
     * textures/blackspace/characters/bs_spiders.png, x, y, mirrored: 1]), and how they eat him.
     */
    public record Spider(List<String[]> freed, List<List<String[]>> chatter, List<List<String[]>> left, List<SpiderStep> steps,
                         List<int[][]> clinging, @Nullable Eaten eaten) {
    }

    /**
     * Where a spider comes onto BASIL (OMORI within 2 tiles of it), and the screen then over so many frames: how dark
     * (OMORI's dark_overlay's opacity), the spider's legs over it (their scale %, opacity); -1: as they were.
     */
    public record SpiderStep(int x, int y, int dark, int scale, int opacity, int frames) {
    }

    /** How the spiders eat BASIL: his picture through its frames ([u, v, frames shown]) and its sound. */
    public record Eaten(Sprite sprite, @Nullable Sound sound) {
    }

    /**
     * Something chasing OMORI (TWOSIDE's MARI): there once {@code many} of the events on those tiles are used; how near
     * OMORI sets it off (tiles each way), its lunge then (so many tiles toward OMORI, at that move speed) and its sound;
     * the move speed it follows OMORI at (OMORI's: 2^speed / 256 tiles a frame).
     */
    public record Chase(int speed, int near, int lungeSpeed, int lunge, @Nullable Sound sound, List<int[]> after, int many) {
        /** OMORI's move speed in blocks a second (2 a tile, 60 frames a second). */
        public static double blocksPerSecond(int speed) {
            return Math.pow(2, speed) / 256 * 60 * 2;
        }
    }

    /** A picture shown over the screen all the time there (textures/blackspace/pictures/&lt;name&gt;.png, OMORI's 640 x 544 from
     * 32 px above the top) and how opaque (0-255): TWOSIDE's darkness round the edges. */
    public record Overlay(String name, int opacity) {
    }

    /** A parallax (textures/blackspace/parallax/&lt;name&gt;.png) and how it scrolls (OMORI's parallaxSx, Sy). */
    public record Parallax(String name, int sx, int sy) {
    }

    /**
     * One of its events: its tile, how it is set off (OMORI's trigger: 0 used, 1 / 2 touched, 3 when coming in), whether
     * it stands in the way, what it looks like (or nothing), what it says ([speaker lang key or "", text lang key]) and
     * asks; the variable that picks which of its lines it says, one each time in turn (shared with the events counting
     * by the same one; 0: all of them), and the sound it makes first; what it is once used or touched (OMORI's self
     * switch A: another drawing or none, other lines) and whether it fades away then, the screen's tint it makes then
     * (OMORI's tone: red, green, blue, grey); how near OMORI makes it fade away (tiles; 0: never); whether it lies on
     * the floor (below characters: a footprint); how often (frames) it goes along with OMORI once used, saying its lines
     * again (an extra follower: SOMETHING; 0: never); how often (frames) it says them while OMORI is there (a parallel
     * page; 0: never), the line said the one for how many of those columns OMORI has passed. CAT DISSECTION's: what the
     * BUTLER says later (his later pages, in order), how MEWO stares each time OMORI is asked, and the question. Who has to
     * be along with OMORI for it to do anything, and whether it takes OMORI back then (the ELEVATOR, with BASIL; once
     * answered yes, if it asks: RAFT's raft); whether what goes along says nothing more (BASIL). What it is once the BLACK
     * KEY there is picked up (another drawing or none, its lines, its sound; fading away once used: FISH OUT OF WATER's
     * MARI), or null. How many tiles round it (left, right, up, down) set it off too (OMORI's Hitbox: RAFT's BASIL in the
     * stump), and what goes along with OMORI looks like, if not like it (him, out of the stump). Whether the
     * screen's tint it makes stays (TWOSIDE's mirrors), and what sounds over and over till it is used (TIME's phone
     * ringing), or null; whether what goes along with OMORI is left there once it has said its lines (PLAYGROUND's BASIL). How
     * opaque it is drawn (0-255: TIME's light, over its phone). How it chases OMORI (TWOSIDE's MARI), or null. The scene it
     * plays out once set off (PLAYGROUND's end: Bs.scene's actors and ops, played by BlackSpaceScene), or null.
     */
    public record Event(String name, int x, int y, int trigger, boolean solid, @Nullable Sprite sprite, List<String[]> lines,
                        @Nullable Ask ask, int counter, @Nullable Sound sound, @Nullable After after, boolean fade,
                        @Nullable int[] tint, int vanish, boolean below, int follows, int every, int[] stages,
                        List<List<String[]>> later, List<String[]> stares, @Nullable String[] question,
                        @Nullable String needs, boolean exit, boolean quiet, @Nullable After withKey, int[] hitbox,
                        @Nullable Sprite follower, boolean tintStays, @Nullable Sound loop, boolean leaves, int opacity,
                        @Nullable Chase chase, @Nullable JsonObject scene) {
        /** Whether using it (or stepping on it) does something. */
        public boolean talks() {
            return !lines.isEmpty() || ask != null || after != null || follows > 0;
        }

        /** Whether, once used, it is gone from where it was (nothing after it, or it follows OMORI). */
        public boolean goesOnceUsed() {
            return after != null && after.sprite() == null || follows > 0;
        }

        /** Whether OMORI on that tile sets it off (its own, or within its hitbox). */
        public boolean covers(int tx, int ty) {
            return tx >= x - hitbox[0] && tx <= x + hitbox[1] && ty >= y - hitbox[2] && ty <= y + hitbox[3];
        }

        /** Its key in what is remembered of it ("map:x,y"). */
        public String key(int map) {
            return map + ":" + x + "," + y;
        }

        /** Its key once at that stage of what it is after (2 on: "map:x,y#stage"; 1: its key). */
        public String key(int map, int stage) {
            return stage <= 1 ? key(map) : key(map) + "#" + stage;
        }
    }

    /**
     * What an event is once used: its drawing (or none) and what it says then; if it says that until a variable has
     * counted up to so many (each time one more), the variable, how many and what it says then; and what it is once
     * used like this (its next self switch: SAFE SPOT's MARI?, her mind expanding), or null.
     */
    public record After(@Nullable Sprite sprite, List<String[]> lines, @Nullable Ask ask, @Nullable Sound sound,
                        int counter, int until, List<String[]> reached, @Nullable After next, boolean below) {
        /** What it is at that stage (1: this one, 2: its next...), or null past its last. */
        @Nullable
        public After stage(int stage) {
            return stage <= 1 ? this : next == null ? null : next.stage(stage - 1);
        }
    }

    /** A sound (the mod's "blackspace.se.&lt;name&gt;") and OMORI's volume and pitch for it (100: as it is). */
    public record Sound(String name, int volume, int pitch) {
    }

    /**
     * A question asked (its [speaker, text]), its choices (lang keys), which of them just end it, and the lines that may
     * answer the others (one of them, at random, as OMORI does).
     */
    public record Ask(String[] question, List<String> choices, List<Integer> ends, List<String[]> replies) {
    }

    /**
     * Its drawing: a character sheet (textures/blackspace/characters/&lt;sheet&gt;.png, sw x sh), its frames (fw x fh)
     * along its row, the one shown, and whether it steps through them.
     */
    public record Sprite(String sheet, int sw, int sh, int fw, int fh, int[][] frames, int pattern, boolean step) {
    }

    /** An event's later stages sent to the client as (map, x, y + STAGE_STEP * stage). */
    public static final int STAGE_STEP = 1000;
    /** The stage an event once used as it is with the BLACK KEY picked up is kept as ("map:x,y#99"). */
    public static final int KEYED_STAGE = 99;

    public static final List<BlackSpaceSequence> ALL = load("/assets/omori/blackspace/sequences.json", false);
    /** Each inside's map -> its sequence's map (insides.json's "parent"). */
    private static final java.util.Map<Integer, Integer> PARENT = new java.util.HashMap<>();
    /**
     * Places inside a sequence's (assets/omori/blackspace/insides.json, made by Bs.java): gone into by its ways (OMORI's
     * teleports, SNOWY HILL's church doors into the CHURCH OF SOMETHING), their events as a sequence's, its index theirs
     * (what was found there counts there too); no key, no door, no RED HANDS, never a door of BLACK SPACE's room.
     */
    public static final List<BlackSpaceSequence> INSIDES = load("/assets/omori/blackspace/insides.json", true);

    /** The sequence on that map (or the place inside one), or null. */
    @Nullable
    public static BlackSpaceSequence onMap(int map) {
        for (BlackSpaceSequence sequence : ALL) {
            if (sequence.map == map) {
                return sequence;
            }
        }
        for (BlackSpaceSequence inside : INSIDES) {
            if (inside.map == map) {
                return inside;
            }
        }
        return null;
    }

    /**
     * The Vast Forest's maps BLACK SPACE's sequences are on, those their rides go along (RAFT STUMP) and the places inside
     * them (the CHURCH OF SOMETHING).
     */
    public static int[] maps() {
        return java.util.stream.IntStream.concat(java.util.stream.IntStream.concat(ALL.stream().mapToInt(BlackSpaceSequence::map),
                        ALL.stream().filter(s -> s.ride() != null).mapToInt(s -> s.ride().map())),
                INSIDES.stream().mapToInt(BlackSpaceSequence::map)).distinct().toArray();
    }

    /** Whether one map is the place inside the other (their ways lead between them, in BLACK SPACE too). */
    public static boolean linked(int a, int b) {
        Integer pa = PARENT.get(a), pb = PARENT.get(b);
        return pa != null && pa == b || pb != null && pb == a;
    }

    /** The sequence whose ride goes along that map, or null. */
    @Nullable
    public static BlackSpaceSequence riddenOn(int map) {
        for (BlackSpaceSequence s : ALL) {
            if (s.ride() != null && s.ride().map() == map) {
                return s;
            }
        }
        return null;
    }

    /** Its event on tile (tx, ty) that says something, or null. */
    @Nullable
    public Event talkerAt(int tx, int ty) {
        for (Event event : events) {
            if (event.talks() && event.x == tx && event.y == ty) {
                return event;
            }
        }
        return null;
    }

    private static List<BlackSpaceSequence> load(String path, boolean inside) {
        List<BlackSpaceSequence> out = new ArrayList<>();
        try (InputStream in = BlackSpaceSequence.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            int index = 0;
            for (JsonElement e : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                JsonObject s = e.getAsJsonObject();
                List<int[]> hands = new ArrayList<>();
                for (JsonElement h : s.getAsJsonArray("hands")) {
                    hands.add(ints(h.getAsJsonArray()));
                }
                Parallax parallax = null;
                if (s.has("parallax")) {
                    JsonObject p = s.getAsJsonObject("parallax");
                    parallax = new Parallax(p.get("name").getAsString(), p.get("sx").getAsInt(), p.get("sy").getAsInt());
                }
                List<Event> events = new ArrayList<>();
                for (JsonElement ev : s.has("events") ? s.getAsJsonArray("events") : new JsonArray()) {
                    events.add(event(ev.getAsJsonObject()));
                }
                int at = index++;
                if (inside) {
                    // (A place inside a sequence's: that sequence's index.)
                    int parent = s.get("parent").getAsInt();
                    PARENT.put(s.get("map").getAsInt(), parent);
                    at = ALL.stream().filter(q -> q.map == parent).mapToInt(BlackSpaceSequence::index).findFirst().orElse(0);
                }
                out.add(new BlackSpaceSequence(at, s.get("map").getAsInt(), s.get("x").getAsInt(), s.get("y").getAsInt(),
                        s.get("dir").getAsInt(), s.get("name").getAsString(), parallax, s.has("door") ? ints(s.getAsJsonArray("door")) : null,
                        s.has("key") ? ints(s.getAsJsonArray("key")) : null, s.has("keyGiven") && s.get("keyGiven").getAsBoolean(),
                        s.has("keyIn") ? s.get("keyIn").getAsString() : null, List.copyOf(hands), List.copyOf(events),
                        s.has("spider") ? spider(s.getAsJsonObject("spider")) : null, s.has("rain") ? s.get("rain").getAsInt() : 0,
                        s.has("overlay") ? new Overlay(s.getAsJsonObject("overlay").get("name").getAsString(),
                                s.getAsJsonObject("overlay").get("opacity").getAsInt()) : null, s.has("snow") ? s.get("snow").getAsInt() : 0,
                        s.has("ride") ? ride(s.getAsJsonObject("ride")) : null));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read " + path, e);
        }
        return List.copyOf(out);
    }

    private static Event event(JsonObject o) {
        After after = o.has("after") ? after(o.getAsJsonObject("after")) : null;
        return new Event(o.get("name").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("trigger").getAsInt(),
                o.get("solid").getAsBoolean(), sprite(o), lines(o), ask(o), o.has("counter") ? o.get("counter").getAsInt() : 0,
                sound(o), after, o.has("fade") && o.get("fade").getAsBoolean(), o.has("tint") ? ints(o.getAsJsonArray("tint")) : null,
                o.has("vanish") ? o.get("vanish").getAsInt() : 0, o.has("below") && o.get("below").getAsBoolean(),
                o.has("follows") ? o.get("follows").getAsInt() : 0, o.has("every") ? o.get("every").getAsInt() : 0,
                o.has("stages") ? ints(o.getAsJsonArray("stages")) : new int[0], later(o), o.has("stares") ? lines(o, "stares") : List.of(),
                o.has("question") ? pair(o.getAsJsonArray("question")) : null,
                o.has("needs") ? o.get("needs").getAsString() : null, o.has("exit") && o.get("exit").getAsBoolean(),
                o.has("quiet") && o.get("quiet").getAsBoolean(),
                o.has("withKey") ? after(o.getAsJsonObject("withKey")) : null,
                o.has("hitbox") ? ints(o.getAsJsonArray("hitbox")) : new int[4], o.has("follower") ? sprite(o, "follower") : null,
                o.has("tintStays") && o.get("tintStays").getAsBoolean(), o.has("loop") ? sound(o, "loop") : null,
                o.has("leaves") && o.get("leaves").getAsBoolean(),
                o.has("opacity") ? o.get("opacity").getAsInt() : 255, o.has("chase") ? chase(o.getAsJsonObject("chase")) : null,
                o.has("scene") ? o.getAsJsonObject("scene") : null);
    }

    private static Chase chase(JsonObject c) {
        List<int[]> after = new ArrayList<>();
        for (JsonElement at : c.has("after") ? c.getAsJsonArray("after") : new JsonArray()) {
            after.add(ints(at.getAsJsonArray()));
        }
        return new Chase(c.get("speed").getAsInt(), c.has("near") ? c.get("near").getAsInt() : 0,
                c.has("lungeSpeed") ? c.get("lungeSpeed").getAsInt() : c.get("speed").getAsInt(), c.has("lunge") ? c.get("lunge").getAsInt() : 0,
                sound(c), List.copyOf(after), c.has("many") ? c.get("many").getAsInt() : 0);
    }

    private static After after(JsonObject a) {
        return new After(sprite(a), lines(a), ask(a), sound(a), a.has("counter") ? a.get("counter").getAsInt() : 0,
                a.has("until") ? a.get("until").getAsInt() : 0, a.has("reached") ? lines(a, "reached") : List.of(),
                a.has("next") ? after(a.getAsJsonObject("next")) : null, a.has("below") && a.get("below").getAsBoolean());
    }

    private static Spider spider(JsonObject o) {
        List<SpiderStep> steps = new ArrayList<>();
        for (JsonElement s : o.has("steps") ? o.getAsJsonArray("steps") : new JsonArray()) {
            int[] v = ints(s.getAsJsonArray());
            steps.add(new SpiderStep(v[0], v[1], v[2], v[3], v[4], v[5]));
        }
        List<int[][]> clinging = new ArrayList<>();
        for (JsonElement a : o.has("clinging") ? o.getAsJsonArray("clinging") : new JsonArray()) {
            clinging.add(frames(a.getAsJsonArray()));
        }
        Eaten eaten = null;
        if (o.has("eaten")) {
            JsonObject e = o.getAsJsonObject("eaten");
            eaten = new Eaten(new Sprite(e.get("sheet").getAsString(), e.get("sw").getAsInt(), e.get("sh").getAsInt(),
                    e.get("fw").getAsInt(), e.get("fh").getAsInt(), frames(e.getAsJsonArray("frames")), 0, false), sound(e));
        }
        return new Spider(o.has("freed") ? lines(o, "freed") : List.of(), groups(o, "chatter"), groups(o, "left"),
                List.copyOf(steps), List.copyOf(clinging), eaten);
    }

    private static int[][] frames(JsonArray f) {
        int[][] frames = new int[f.size()][];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = ints(f.get(i).getAsJsonArray());
        }
        return frames;
    }

    /** Lines said a group at a time. */
    private static List<List<String[]>> groups(JsonObject o, String key) {
        List<List<String[]>> out = new ArrayList<>();
        for (JsonElement group : o.has(key) ? o.getAsJsonArray(key) : new JsonArray()) {
            List<String[]> lines = new ArrayList<>();
            group.getAsJsonArray().forEach(l -> lines.add(pair(l.getAsJsonArray())));
            out.add(List.copyOf(lines));
        }
        return List.copyOf(out);
    }

    private static List<List<String[]>> later(JsonObject o) {
        List<List<String[]>> out = new ArrayList<>();
        for (JsonElement page : o.has("later") ? o.getAsJsonArray("later") : new JsonArray()) {
            List<String[]> lines = new ArrayList<>();
            page.getAsJsonArray().forEach(l -> lines.add(pair(l.getAsJsonArray())));
            out.add(List.copyOf(lines));
        }
        return List.copyOf(out);
    }

    private static String[] pair(JsonArray a) {
        return new String[]{a.get(0).getAsString(), a.get(1).getAsString()};
    }

    private static List<String[]> lines(JsonObject o, String key) {
        List<String[]> lines = new ArrayList<>();
        o.getAsJsonArray(key).forEach(l -> lines.add(pair(l.getAsJsonArray())));
        return List.copyOf(lines);
    }

    @Nullable
    private static Sprite sprite(JsonObject o) {
        return o.has("sprite") ? sprite(o, "sprite") : null;
    }

    private static Sprite sprite(JsonObject o, String key) {
        JsonObject s = o.getAsJsonObject(key);
        JsonArray f = s.getAsJsonArray("frames");
        int[][] frames = new int[f.size()][];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = ints(f.get(i).getAsJsonArray());
        }
        return new Sprite(s.get("sheet").getAsString(), s.get("sw").getAsInt(), s.get("sh").getAsInt(), s.get("fw").getAsInt(),
                s.get("fh").getAsInt(), frames, s.get("pattern").getAsInt(), s.get("step").getAsBoolean());
    }

    private static List<String[]> lines(JsonObject o) {
        List<String[]> lines = new ArrayList<>();
        for (JsonElement l : o.getAsJsonArray("lines")) {
            JsonArray a = l.getAsJsonArray();
            lines.add(new String[]{a.get(0).getAsString(), a.get(1).getAsString()});
        }
        return List.copyOf(lines);
    }

    @Nullable
    private static Sound sound(JsonObject o) {
        return o.has("sound") ? sound(o, "sound") : null;
    }

    private static Sound sound(JsonObject o, String key) {
        JsonObject s = o.getAsJsonObject(key);
        return new Sound(s.get("name").getAsString(), s.get("volume").getAsInt(), s.get("pitch").getAsInt());
    }

    @Nullable
    private static Ask ask(JsonObject o) {
        Ask ask = null;
        if (o.has("ask")) {
            JsonObject a = o.getAsJsonObject("ask");
            List<String> choices = new ArrayList<>();
            a.getAsJsonArray("choices").forEach(c -> choices.add(c.getAsString()));
            List<Integer> ends = new ArrayList<>();
            a.getAsJsonArray("ends").forEach(c -> ends.add(c.getAsInt()));
            List<String[]> replies = new ArrayList<>();
            a.getAsJsonArray("replies").forEach(r -> replies.add(new String[]{r.getAsJsonArray().get(0).getAsString(), r.getAsJsonArray().get(1).getAsString()}));
            JsonArray q = a.getAsJsonArray("question");
            ask = new Ask(new String[]{q.get(0).getAsString(), q.get(1).getAsString()}, List.copyOf(choices), List.copyOf(ends), List.copyOf(replies));
        }
        return ask;
    }

    /** A ride (and its arrival, if any: a scene on its own map, no watch nor end). */
    private static Ride ride(JsonObject r) {
        return new Ride(r.get("map").getAsInt(), r.getAsJsonObject("scene"), r.has("watch") ? ints(r.getAsJsonArray("watch")) : null,
                r.has("ends") ? r.get("ends").getAsInt() : 0, r.has("arrival") ? ride(r.getAsJsonObject("arrival")) : null,
                r.has("landing") ? ints(r.getAsJsonArray("landing")) : null);
    }

    private static int[] ints(JsonArray array) {
        int[] out = new int[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsInt();
        }
        return out;
    }
}
