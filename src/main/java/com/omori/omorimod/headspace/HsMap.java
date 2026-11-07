package com.omori.omorimod.headspace;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * One of OMORI's maps as made by the generator (scratchpad gen/Hs.java) from OmoriSource's Tiled map and events:
 * assets/omori/headspace/<id>.json, with its pictures in assets/omori/textures/headspace/<id>_*.png.
 * <p>
 * Cells: '.' walkable, ',' walkable under the trees' tops, '#' forest (raised), '~' water (solid, flat), 'o' solid
 * (a thing standing there, or nothing shown).
 */
public final class HsMap {

    /**
     * The lemonade stand's counter (DW_VastForest's picture: the rows of its top, laid flat): how deep it is (blocks),
     * from its front back; drawn so (HeadspaceAnchorRenderer), solid so (Headspace), "Mari?" just behind it (MariShop).
     */
    public static final int STAND_TOP_ROWS = 17;
    public static final double STAND_DEPTH = STAND_TOP_ROWS / 16.0;
    /** The ladder up to OTHERWORLD's picture (map 117): its rungs the same every this many px, from its top down to its feet. */
    public static final int LADDER_RUNGS = 32;

    /** A way to another map (an event of OMORI's: tiles x0..x1, y0..y1), to tile (tx, ty) facing dir (2, 4, 6, 8). */
    public record Transfer(int x0, int y0, int x1, int y1, int map, int tx, int ty, int dir, int face, String name) {
        public boolean contains(int x, int y) {
            return x >= x0 && x <= x1 && y >= y0 && y <= y1;
        }
    }

    /** A thing standing up: its picture (u, v, w, h) in the map's things atlas, left and top in the map's pixels,
     *  the z (pixels) of the plane it stands on, half the width of its trunk (pixels), whether it keeps facing south
     *  (benches, baskets) rather than turning to the camera; if it moves (a pinwheel turning), how long each of its
     *  drawings shows (ms) and where its other drawings are in the atlas (u, v, u, v...). */
    public record Thing(int u, int v, int w, int h, int left, int top, int planeZ, int trunk, int style, int frameMs, int[] frames) {
        /** How many drawings it has (1 if it doesn't move). */
        public int frameCount() {
            return 1 + frames.length / 2;
        }

        /** Its drawing k (0: its own), as a thing of its own. */
        public Thing frame(int k) {
            return k == 0 ? this : new Thing(frames[2 * k - 2], frames[2 * k - 1], w, h, left, top, planeZ, trunk, style, 0, new int[0]);
        }

        /** Which of its drawings shows at that time (ms): each frameMs in turn, all of them together (as OMORI's tiles). */
        public int frameAt(long millis) {
            return frameMs > 0 ? (int) (millis / frameMs % frameCount()) : 0;
        }

        /** Keeps facing south (benches, baskets) rather than turning to the camera (grass and flowers turn). */
        public boolean fixed() {
            return style >= 1 && !decor();
        }

        /** The playground's hanging bars, built as a frame. */
        public boolean bars() {
            return style == 3;
        }

        /** The playground's swings, built as a swing set. */
        public boolean swing() {
            return style == 4;
        }

        /** The playground's slide, built as a slide. */
        public boolean slide() {
            return style == 5;
        }

        /** A bus stop: its platform and its back wall. */
        public boolean stop() {
            return style == 6;
        }

        /** A crop plot's fence, built as a fence. */
        public boolean fence() {
            return style == 7 || style == 11;
        }

        /** A crop plot turned round: its gate at the top. */
        public boolean turned() {
            return style == 11;
        }

        /** A picket fence piece (one tile; rails to the fence pieces round it). */
        public boolean picket() {
            return style == 8;
        }

        /** A stage: its planks raised a little, its steps in front. */
        public boolean stage() {
            return style == 9;
        }

        /** The lemonade stand: its counter, its sign on posts behind. */
        public boolean stand() {
            return style == 10;
        }

        /** A signpost: its post and the arms across it in its picture, its arm toward the south built. */
        public boolean sign() {
            return style == 12;
        }

        /**
         * The ladder up to OTHERWORLD (map 117): drawn as the one up to KITE KID's island (map 99's), its picture standing
         * with its pixels' edges between front and back.
         */
        public boolean ladder() {
            return style == 13;
        }

        /** A bench, built with its seat and back. */
        public boolean bench() {
            return style == 2;
        }

        /** A tuft of grass or a flower: standing up and turning like the trees, walked through. */
        public boolean decor() {
            return style == 14;
        }

        /** A cloud (BLACK SPACE's sequences): up in the sky, lying flat over where it is drawn, out of reach. */
        public boolean sky() {
            return style == 15;
        }

        /** A table (BLACK SPACE's sequences): its top lying flat at its height, its front and legs standing. */
        public boolean table() {
            return style == 16;
        }

        /** The rows of a table's picture that are its top (lying flat), the rest its front and legs. */
        public int tableTopRows() {
            return Math.round(h * 0.7F);
        }

        /** How high a table's top is (blocks): its front and legs standing (16 px a block). */
        public float tableHeight() {
            return (h - tableTopRows()) / 16F;
        }

        /** SNOWY HILL's church (BLACK SPACE's last sequence): built in 3D (client HeadspaceAnchorRenderer.Church). */
        public boolean church() {
            return style == 17;
        }

        /**
         * NORTH COAST's pier ladder (tools/headspace/PierLadder): standing at the pier's end, its rails up over the planks
         * and down into the sea.
         */
        public boolean pierLadder() {
            return style == 18;
        }
    }

    /**
     * A church's landing before its doors (HeadspaceAnchorRenderer.Church: so wide either side of its middle, from so far
     * north of where it stands to so far), pixels; and how high it is (blocks).
     */
    private static final float LANDING_HALF = 34, LANDING_NORTH = 54, LANDING_SOUTH = 22;
    public static final float LANDING_HEIGHT = 0.5F;

    /** How high the ground is raised over tile (tx, ty) by what is built on it (a church's landing), blocks; or 0. */
    public float raised(int tx, int ty) {
        float px = tx * 32 + 16, pz = ty * 32 + 16;
        for (Thing t : things) {
            if (t.church() && Math.abs(px - (t.left() + t.w() / 2F)) < LANDING_HALF
                    && pz > t.planeZ() - LANDING_NORTH && pz < t.planeZ() - LANDING_SOUTH) {
                return LANDING_HEIGHT;
            }
        }
        return 0;
    }

    public final int id, width, height, atlasWidth, atlasHeight;
    /** OMORI's music there (a sounds' music.<name>), "" none, "-" whatever plays. */
    public final String bgm;
    /** A cliff face's tile (for the sides of raised ground), or -1. */
    public final int wallX, wallY;
    /** A plain grass tile (for raised ground's tops), or -1. */
    public final int grassX, grassY;
    /**
     * A face of its own picture for its raised ground's sides (PYREFLY FOREST's plateaus: their purple, not the
     * playground's cliff), or -1.
     */
    public final int sidesX, sidesY;
    /** Whether its water ('~') lies a block below its ground, its banks standing round it (PYREFLY FOREST's river). */
    public final boolean sunk;
    /** Its sunk water's banks' face: a 32 x 16 picture in its things atlas (u, v), or -1. */
    public final int banksU, banksV;
    /** Its bridges' side over sunk water (their planks' edge, their posts): a 32 x 16 picture in its things atlas, or -1. */
    public final int bridgesU, bridgesV;
    /**
     * Whether its raised ground's edges are sheer cliffs, the picture of their faces on them (what OMORI draws over
     * the drop, as tall as it: SNOWY HILL's terraces); their other sides the wall tile, of the map's own picture.
     */
    public final boolean sheer;
    /** Whether its raised ground is decks, slabs open under them (BASIL's tower, on its scaffolding). */
    public final boolean hollow;
    /** Its ladders' colour: a pixel of its ground picture (its ladders' white), or -1. */
    public final int ladderX, ladderY;
    private final char[] cells;
    /** Heights in tiles, and 'f' cliff faces / 'r' stairs / 'l' ladders (else '.'). */
    private final byte[] levels;
    private final char[] kinds;
    /** x, y and the sides (1 up, 2 right, 4 down, 8 left) that can't be crossed. */
    public final List<int[]> edges = new ArrayList<>();
    /** Its glitch foci (client/GlitchFoci, tools/headspace/Foci.java): x, y (map pixels: the middle), how far it reaches (pixels). */
    public final List<int[]> foci = new ArrayList<>();
    public final List<Thing> things = new ArrayList<>();
    public final List<Transfer> transfers = new ArrayList<>();

    private HsMap(JsonObject json) {
        id = json.get("id").getAsInt();
        width = json.get("width").getAsInt();
        height = json.get("height").getAsInt();
        atlasWidth = json.get("atlasWidth").getAsInt();
        atlasHeight = json.get("atlasHeight").getAsInt();
        bgm = json.has("bgm") ? json.get("bgm").getAsString() : "-";
        cells = new char[width * height];
        JsonArray rows = json.getAsJsonArray("cells");
        for (int y = 0; y < height; y++) {
            rows.get(y).getAsString().getChars(0, width, cells, y * width);
        }
        grassX = json.has("grass") ? json.getAsJsonArray("grass").get(0).getAsInt() : -1;
        grassY = json.has("grass") ? json.getAsJsonArray("grass").get(1).getAsInt() : -1;
        wallX = json.has("wall") ? json.getAsJsonArray("wall").get(0).getAsInt() : -1;
        wallY = json.has("wall") ? json.getAsJsonArray("wall").get(1).getAsInt() : -1;
        sidesX = json.has("sides") ? json.getAsJsonArray("sides").get(0).getAsInt() : -1;
        sidesY = json.has("sides") ? json.getAsJsonArray("sides").get(1).getAsInt() : -1;
        sunk = json.has("sunk") && json.get("sunk").getAsBoolean();
        banksU = json.has("banks") ? json.getAsJsonArray("banks").get(0).getAsInt() : -1;
        banksV = json.has("banks") ? json.getAsJsonArray("banks").get(1).getAsInt() : -1;
        bridgesU = json.has("bridges") ? json.getAsJsonArray("bridges").get(0).getAsInt() : -1;
        bridgesV = json.has("bridges") ? json.getAsJsonArray("bridges").get(1).getAsInt() : -1;
        sheer = json.has("sheer") && json.get("sheer").getAsBoolean();
        hollow = json.has("hollow") && json.get("hollow").getAsBoolean();
        ladderX = json.has("ladder") ? json.getAsJsonArray("ladder").get(0).getAsInt() : -1;
        ladderY = json.has("ladder") ? json.getAsJsonArray("ladder").get(1).getAsInt() : -1;
        levels = new byte[width * height];
        kinds = new char[width * height];
        java.util.Arrays.fill(kinds, '.');
        if (json.has("levels")) {
            JsonArray lv = json.getAsJsonArray("levels"), kd = json.getAsJsonArray("kinds");
            for (int y = 0; y < height; y++) {
                String l = lv.get(y).getAsString(), k = kd.get(y).getAsString();
                for (int x = 0; x < width; x++) {
                    levels[y * width + x] = (byte) (l.charAt(x) - '0');
                    kinds[y * width + x] = k.charAt(x);
                }
            }
        }
        for (JsonElement e : json.getAsJsonArray("edges")) {
            JsonArray a = e.getAsJsonArray();
            edges.add(new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()});
        }
        if (json.has("foci")) {
            for (JsonElement e : json.getAsJsonArray("foci")) {
                JsonArray a = e.getAsJsonArray();
                foci.add(new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt()});
            }
        }
        for (JsonElement e : json.getAsJsonArray("things")) {
            JsonArray a = e.getAsJsonArray();
            int[] frames = new int[Math.max(0, a.size() - 10)];
            for (int k = 0; k < frames.length; k++) {
                frames[k] = a.get(10 + k).getAsInt();
            }
            things.add(new Thing(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt(),
                    a.get(4).getAsInt(), a.get(5).getAsInt(), a.get(6).getAsInt(), a.size() > 7 ? a.get(7).getAsInt() : 8, a.size() > 8 ? a.get(8).getAsInt() : 0,
                    a.size() > 9 ? a.get(9).getAsInt() : 0, frames));
        }
        for (JsonElement e : json.getAsJsonArray("transfers")) {
            JsonObject t = e.getAsJsonObject();
            transfers.add(new Transfer(t.get("x0").getAsInt(), t.get("y0").getAsInt(), t.get("x1").getAsInt(), t.get("y1").getAsInt(),
                    t.get("map").getAsInt(), t.get("tx").getAsInt(), t.get("ty").getAsInt(), t.get("dir").getAsInt(),
                    t.get("face").getAsInt(), t.get("name").getAsString()));
        }
    }

    static HsMap load(int id) {
        String path = "/assets/omori/headspace/" + id + ".json";
        try (InputStream in = HsMap.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Missing " + path);
            }
            HsMap map = new HsMap(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject());
            // (With its heights as changed in game, not yet in its file: LevelEdits.)
            LevelEdits.applyTo(map);
            map.open(OPEN_SIDES);
            map.beforeTheirTrees();
            return map;
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Can't read " + path, e);
        }
    }

    /**
     * Tiles' sides OMORI's maps can't be crossed by that are crossed here (map, x, y, sides: 1 up, 2 right, 4 down, 8
     * left): the ladder up to OTHERWORLD's foot (map 117, tile 32, 29) walled on both sides in OMORI (its event's own
     * way in, straight from below), come up to from anywhere in front of it here.
     */
    private static final int[][] OPEN_SIDES = {{117, 31, 29, 2}, {117, 33, 29, 8}};

    /**
     * The LOST FOREST's clearing (map 162): OMORI goes out of it behind a big tree standing right in each path, under its top;
     * here, where it stands up in the way, each way out is taken a tile sooner, just before it (nobody walks through its trunk).
     */
    private void beforeTheirTrees() {
        if (id == 162) {
            transfers.replaceAll(t -> t.y0() == t.y1() && t.y0() < height - 1 ? new Transfer(t.x0(), t.y0(), t.x1(), t.y1() + 1, t.map(), t.tx(), t.ty(), t.dir(), t.face(), t.name()) : t);
        } else if (id == 349) {
            // (Back from the first zone of its puzzle: in front of that tree, not in its trunk.)
            transfers.replaceAll(t -> t.map() == 162 ? new Transfer(t.x0(), t.y0(), t.x1(), t.y1(), t.map(), t.tx(), t.ty() + 1, t.dir(), t.face(), t.name()) : t);
        } else if (id == GlitchBridge.MAP) {
            // (PYREFLY FOREST's tracks' way north, to PYREFLY TO SWEETHEART, not here: they go on over the void instead, on a
            // glitched bridge, GlitchBridge.)
            transfers.removeIf(t -> t.y0() == 0 && t.y1() == 0 && t.x0() <= GlitchBridge.TX0 && t.x1() >= GlitchBridge.TX1);
        }
    }

    /** Those of its tiles' sides opened (OPEN_SIDES: its own). */
    private void open(int[][] sides) {
        for (int[] s : sides) {
            if (s[0] != id) continue;
            edges.removeIf(e -> {
                if (e[0] == s[1] && e[1] == s[2]) {
                    e[2] &= ~s[3];
                    return e[2] == 0;
                }
                return false;
            });
        }
    }

    /** Outside the map counts as forest. */
    public char cell(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? '#' : cells[y * width + x];
    }

    /** The ground's height there, in tiles (2 blocks each). */
    public int level(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? 0 : levels[y * width + x];
    }

    /**
     * 'f' a cliff's face (it stands on the tile's south side), 'r' stairs going up north, 'l' a deck's ladder (its floor;
     * where the tile north of it is higher, the ladder standing on its north side straight up to it), else '.'.
     */
    public char kind(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? '.' : kinds[y * width + x];
    }

    /** A cave's roof over walkable ground ('c': the mound's top going on over its way in), in tiles; else 0. */
    public int roof(int x, int y) {
        return kind(x, y) == 'c' ? 2 : 0;
    }

    /** Whether a deck's ladder stands on that tile's north side, up to the higher ground north of it. */
    public boolean ladderUp(int x, int y) {
        return kind(x, y) == 'l' && level(x, y - 1) > level(x, y);
    }

    /** Whether that tile is its water lying a block below the ground (sunk). */
    public boolean sunken(int x, int y) {
        return sunk && x >= 0 && y >= 0 && x < width && y < height && cells[y * width + x] == '~';
    }

    public boolean solid(int x, int y) {
        char c = cell(x, y);
        return c == '#' || c == '~' || c == 'o';
    }

    /** A tile's height and kind changed in game (the LEVEL WAND: LevelEdits); outside the map, nothing. */
    public void edit(int x, int y, int level, char kind) {
        if (x < 0 || y < 0 || x >= width || y >= height) return;
        levels[y * width + x] = (byte) level;
        kinds[y * width + x] = kind;
    }
}
