package com.omori.omorimod.deepwell;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.omori.omorimod.OmoriMod;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * The DEEP WELL's drawings as both sides need them (deepwell/decor.json, made by tools/deepwell/DeepWellAtlas): how big
 * each is (its pixels), and, for the paintings (DeepWellSites), which of their pixels are drawn (their walls follow them).
 * Read from the mod's own files (the server has them too), once.
 */
public final class DeepWellDrawings {

    /** A drawing's size; its drawn pixels (rows, a bit each; null: not kept). */
    public record Drawing(int w, int h, long[][] rows) {
        public boolean drawn(int x, int y) {
            if (rows == null || x < 0 || y < 0 || x >= w || y >= h) {
                return false;
            }
            return (rows[y][x >> 6] >>> (x & 63) & 1) != 0;
        }
    }

    private static Map<String, Drawing> drawings;

    private DeepWellDrawings() {
    }

    /** The drawing of that name (its first frame's size), or null. */
    public static Drawing get(String name) {
        return all().get(name);
    }

    private static synchronized Map<String, Drawing> all() {
        if (drawings != null) {
            return drawings;
        }
        Map<String, Drawing> out = new HashMap<>();
        try (InputStream in = DeepWellDrawings.class.getResourceAsStream("/assets/" + OmoriMod.MOD_ID + "/deepwell/decor.json")) {
            if (in != null) {
                JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject walls = json.has("walls") ? json.getAsJsonObject("walls") : new JsonObject();
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("sprites").entrySet()) {
                    JsonArray first = e.getValue().getAsJsonArray().get(0).getAsJsonArray();
                    int w = first.get(2).getAsInt(), h = first.get(3).getAsInt();
                    long[][] rows = null;
                    if (walls.has(e.getKey())) {
                        JsonArray lines = walls.getAsJsonArray(e.getKey());
                        rows = new long[h][(w + 63) / 64];
                        for (int y = 0; y < h && y < lines.size(); y++) {
                            String line = lines.get(y).getAsString();
                            for (int x = 0; x < w && x < line.length(); x++) {
                                if (line.charAt(x) == '#') {
                                    rows[y][x >> 6] |= 1L << (x & 63);
                                }
                            }
                        }
                    }
                    out.put(e.getKey(), new Drawing(w, h, rows));
                }
            }
        } catch (Exception e) {
            com.mojang.logging.LogUtils.getLogger().warn("Couldn't read the DEEP WELL's drawings", e);
        }
        drawings = out;
        return out;
    }
}
