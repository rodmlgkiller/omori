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
 * tools/headspace/Bs.java from OmoriSource's CE 217 and the maps' events): its map (one of the Vast Forest's, see
 * headspace/Headspace), where OMORI comes in and facing, the door that closes behind it, its BLACK KEY, and the RED
 * HANDS that take it back once it holds a key (tiles, and their direction: 2, 4, 6, 8).
 */
public record BlackSpaceSequence(int index, int map, int x, int y, int dir, String name, @Nullable int[] door, @Nullable int[] key,
                                 List<int[]> hands) {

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
                out.add(new BlackSpaceSequence(index++, s.get("map").getAsInt(), s.get("x").getAsInt(), s.get("y").getAsInt(),
                        s.get("dir").getAsInt(), s.get("name").getAsString(), s.has("door") ? ints(s.getAsJsonArray("door")) : null,
                        s.has("key") ? ints(s.getAsJsonArray("key")) : null, List.copyOf(hands)));
            }
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read " + path, e);
        }
        return List.copyOf(out);
    }

    private static int[] ints(JsonArray array) {
        int[] out = new int[array.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = array.get(i).getAsInt();
        }
        return out;
    }
}
