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
 * door that closes behind it, its BLACK KEY, the RED HANDS that take it back once it holds a key (tiles, and their
 * direction: 2, 4, 6, 8), and its other events.
 */
public record BlackSpaceSequence(int index, int map, int x, int y, int dir, String name, @Nullable Parallax parallax,
                                 @Nullable int[] door, @Nullable int[] key, List<int[]> hands, List<Event> events) {

    /** A parallax (textures/blackspace/parallax/&lt;name&gt;.png) and how it scrolls (OMORI's parallaxSx, Sy). */
    public record Parallax(String name, int sx, int sy) {
    }

    /**
     * One of its events: its tile, how it is set off (OMORI's trigger: 0 used, 1 / 2 touched, 3 when coming in), whether
     * it stands in the way, what it looks like (or nothing), what it says ([speaker lang key or "", text lang key]) and
     * asks; the variable that picks which of its lines it says, one each time in turn (shared with the events counting
     * by the same one; 0: all of them), and the sound it makes first.
     */
    public record Event(String name, int x, int y, int trigger, boolean solid, @Nullable Sprite sprite, List<String[]> lines,
                        @Nullable Ask ask, int counter, @Nullable Sound sound) {
        public boolean talks() {
            return !lines.isEmpty() || ask != null;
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

    public static final List<BlackSpaceSequence> ALL = load();

    /** The sequence on that map, or null. */
    @Nullable
    public static BlackSpaceSequence onMap(int map) {
        for (BlackSpaceSequence sequence : ALL) {
            if (sequence.map == map) {
                return sequence;
            }
        }
        return null;
    }

    /** The Vast Forest's maps BLACK SPACE's sequences are on. */
    public static int[] maps() {
        return ALL.stream().mapToInt(BlackSpaceSequence::map).toArray();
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

    private static List<BlackSpaceSequence> load() {
        String path = "/assets/omori/blackspace/sequences.json";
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
                out.add(new BlackSpaceSequence(index++, s.get("map").getAsInt(), s.get("x").getAsInt(), s.get("y").getAsInt(),
                        s.get("dir").getAsInt(), s.get("name").getAsString(), parallax, s.has("door") ? ints(s.getAsJsonArray("door")) : null,
                        s.has("key") ? ints(s.getAsJsonArray("key")) : null, List.copyOf(hands), List.copyOf(events)));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read " + path, e);
        }
        return List.copyOf(out);
    }

    private static Event event(JsonObject o) {
        Sprite sprite = null;
        if (o.has("sprite")) {
            JsonObject s = o.getAsJsonObject("sprite");
            JsonArray f = s.getAsJsonArray("frames");
            int[][] frames = new int[f.size()][];
            for (int i = 0; i < frames.length; i++) {
                frames[i] = ints(f.get(i).getAsJsonArray());
            }
            sprite = new Sprite(s.get("sheet").getAsString(), s.get("sw").getAsInt(), s.get("sh").getAsInt(), s.get("fw").getAsInt(),
                    s.get("fh").getAsInt(), frames, s.get("pattern").getAsInt(), s.get("step").getAsBoolean());
        }
        List<String[]> lines = new ArrayList<>();
        for (JsonElement l : o.getAsJsonArray("lines")) {
            JsonArray a = l.getAsJsonArray();
            lines.add(new String[]{a.get(0).getAsString(), a.get(1).getAsString()});
        }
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
        Sound sound = null;
        if (o.has("sound")) {
            JsonObject s = o.getAsJsonObject("sound");
            sound = new Sound(s.get("name").getAsString(), s.get("volume").getAsInt(), s.get("pitch").getAsInt());
        }
        return new Event(o.get("name").getAsString(), o.get("x").getAsInt(), o.get("y").getAsInt(), o.get("trigger").getAsInt(),
                o.get("solid").getAsBoolean(), sprite, List.copyOf(lines), ask, o.has("counter") ? o.get("counter").getAsInt() : 0, sound);
    }

    private static int[] ints(JsonArray array) {
        int[] out = new int[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsInt();
        }
        return out;
    }
}
