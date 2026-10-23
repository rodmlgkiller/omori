package com.omori.omorimod.headspace;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.neoforged.fml.loading.FMLPaths;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The Vast Forest's heights as changed in game with the LEVEL WAND (item/LevelWandItem), before they are written into
 * the maps' own files: per map, each tile changed, its height and kind ('.', 'f' a cliff's face, 'r' stairs) and what
 * they were. Kept in the game's folder (omori_level_edits.json: read from there to be put into the maps), put on the
 * maps as they are loaded (HsMap.load), so they stay changed from one game to the next.
 */
public final class LevelEdits {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** A tile changed: its height and kind now, and before. */
    public record Edit(int level, char kind, int wasLevel, char wasKind) {
    }

    /** Map -> tile (y * 65536 + x) -> its change; null until read from the file. */
    private static Map<Integer, Map<Long, Edit>> edits;
    /** When the file was changed as last read or written (changed since, from outside: read again). */
    private static long readAt;

    private LevelEdits() {
    }

    public static Path file() {
        return FMLPaths.GAMEDIR.get().resolve("omori_level_edits.json");
    }

    private static long key(int tx, int ty) {
        return (long) ty * 65536 + tx;
    }

    private static long modified() {
        try {
            return Files.getLastModifiedTime(file()).toMillis();
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * The edits; as the file has them now if it was changed from outside (written into the maps, and emptied: their
     * tiles as they are now, not to be written back).
     */
    private static Map<Integer, Map<Long, Edit>> edits() {
        if (edits != null && modified() == readAt) {
            return edits;
        }
        edits = new TreeMap<>();
        readAt = modified();
        Path file = file();
        if (!Files.exists(file)) {
            return edits;
        }
        try {
            JsonObject maps = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonObject("maps");
            for (String id : maps.keySet()) {
                Map<Long, Edit> tiles = new TreeMap<>();
                JsonObject m = maps.getAsJsonObject(id);
                for (String at : m.keySet()) {
                    String[] xy = at.split(",");
                    JsonObject e = m.getAsJsonObject(at);
                    tiles.put(key(Integer.parseInt(xy[0].trim()), Integer.parseInt(xy[1].trim())), new Edit(e.get("level").getAsInt(),
                            e.get("kind").getAsString().charAt(0), e.get("wasLevel").getAsInt(), e.get("wasKind").getAsString().charAt(0)));
                }
                if (!tiles.isEmpty()) edits.put(Integer.parseInt(id), tiles);
            }
        } catch (Exception e) {
            LOGGER.warn("Couldn't read {}", file, e);
        }
        return edits;
    }

    private static void save() {
        JsonObject root = new JsonObject();
        root.addProperty("about", "Heights changed in game with OMORI's LEVEL WAND, per map: tile \"x,y\" -> its height (in tiles of 2"
                + " blocks) and kind ('.', 'f' a cliff's face on its south side, 'r' stairs up to the north) now, and what they were.");
        JsonObject maps = new JsonObject();
        for (var m : edits().entrySet()) {
            JsonObject tiles = new JsonObject();
            for (var e : m.getValue().entrySet()) {
                JsonObject t = new JsonObject();
                t.addProperty("level", e.getValue().level());
                t.addProperty("kind", String.valueOf(e.getValue().kind()));
                t.addProperty("wasLevel", e.getValue().wasLevel());
                t.addProperty("wasKind", String.valueOf(e.getValue().wasKind()));
                tiles.add(e.getKey() % 65536 + "," + e.getKey() / 65536, t);
            }
            maps.add(String.valueOf(m.getKey()), tiles);
        }
        root.add("maps", maps);
        try {
            Files.writeString(file(), GSON.toJson(root), StandardCharsets.UTF_8);
            readAt = modified();
        } catch (Exception e) {
            LOGGER.warn("Couldn't write {}", file(), e);
        }
    }

    /** A map just loaded: its tiles as changed. */
    static synchronized void applyTo(HsMap map) {
        Map<Long, Edit> tiles = edits().get(map.id);
        if (tiles == null) return;
        for (var e : tiles.entrySet()) {
            map.edit((int) (e.getKey() % 65536), (int) (e.getKey() / 65536), e.getValue().level(), e.getValue().kind());
        }
    }

    /** A tile changed (or put back as it was: forgotten), on the map and in the file. */
    public static synchronized void set(HsMap map, int tx, int ty, int level, char kind) {
        Map<Long, Edit> tiles = edits().computeIfAbsent(map.id, id -> new TreeMap<>());
        Edit before = tiles.get(key(tx, ty));
        int wasLevel = before != null ? before.wasLevel() : map.level(tx, ty);
        char wasKind = before != null ? before.wasKind() : map.kind(tx, ty);
        map.edit(tx, ty, level, kind);
        if (level == wasLevel && kind == wasKind) {
            tiles.remove(key(tx, ty));
        } else {
            tiles.put(key(tx, ty), new Edit(level, kind, wasLevel, wasKind));
        }
        if (tiles.isEmpty()) edits().remove(map.id);
        save();
    }

    /** What a tile was before it was changed (its height and kind now, if it wasn't). */
    public static synchronized Edit original(HsMap map, int tx, int ty) {
        Map<Long, Edit> tiles = edits().get(map.id);
        Edit e = tiles == null ? null : tiles.get(key(tx, ty));
        return e != null ? e : new Edit(map.level(tx, ty), map.kind(tx, ty), map.level(tx, ty), map.kind(tx, ty));
    }

    /** The tiles changed on a map: x, y each. */
    public static synchronized List<int[]> tiles(int map) {
        List<int[]> out = new ArrayList<>();
        Map<Long, Edit> tiles = edits().get(map);
        if (tiles != null) for (long k : tiles.keySet()) out.add(new int[]{(int) (k % 65536), (int) (k / 65536)});
        return out;
    }

    /** How many tiles are changed, per map. */
    public static synchronized Map<Integer, Integer> counts() {
        Map<Integer, Integer> out = new TreeMap<>();
        edits().forEach((id, tiles) -> out.put(id, tiles.size()));
        return out;
    }

    /**
     * A map's changes (or all of them, null) undone: its tiles as they were, nothing of it left in the file; per map,
     * its tiles put back (x, y, height, kind).
     */
    public static synchronized Map<Integer, List<int[]>> clear(@Nullable Integer map) {
        Map<Integer, List<int[]>> cleared = new TreeMap<>();
        for (var m : new ArrayList<>(edits().entrySet())) {
            if (map != null && !m.getKey().equals(map)) continue;
            HsMap loaded = Headspace.map(m.getKey());
            List<int[]> tiles = new ArrayList<>();
            for (var e : m.getValue().entrySet()) {
                int tx = (int) (e.getKey() % 65536), ty = (int) (e.getKey() / 65536);
                loaded.edit(tx, ty, e.getValue().wasLevel(), e.getValue().wasKind());
                tiles.add(new int[]{tx, ty, e.getValue().wasLevel(), e.getValue().wasKind()});
            }
            edits().remove(m.getKey());
            cleared.put(m.getKey(), tiles);
        }
        save();
        return cleared;
    }
}
