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
    /** How far a crop plot's fence goes from its corners along its gate's side (blocks): three pickets, as OMORI draws it. */
    public static final float GATE_SIDE = 2;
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

        /**
         * Keeps facing south (benches, baskets, the OLD SHOE) rather than turning to the camera; not the grass, flowers
         * and plant pots (decor), which turn as the trees do. (The round of 2026-12-12 that stood them crossed made every
         * style fixed; undoing it on 2026-12-13 left that, and they stood facing south in every map: put right the same
         * day on the user's "las plantas que hay en el suelo deben seguir la camara del jugador".)
         */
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

        /** The station by the playground: its platform, its back wall and what stands on it (StopParts). */
        public boolean stop() {
            return style == 6;
        }

        /** A crop plot's fence, built as a fence (HeadspaceAnchorRenderer.addFence; its gate's sides: GATE_SIDE). */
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

        /**
         * CONSTRUCTION IN THE LAKE's bench (style 22: 60 x 25, seen from its front): of boxes, sat on as the Vast Forest's
         * (the user, 2026-12-23: "podrias hacero modelo de cubos como los bancos del vast forest y que el jugador se pueda
         * sentar en el").
         */
        public boolean slatted() {
            return style == 22;
        }

        /** A bench, built with its seat and back. */
        public boolean bench() {
            return style == 2 || slatted();
        }

        /**
         * A tuft of grass, a flower, a plant pot: standing up and turning to whoever looks, as the trees, walked through
         * (the maps' data has them as things so that they are not drawn flat on the ground: tools/headspace Hs.DECOR; the
         * OLD SHOE's clearing's pots and jars, tools/church/BasilPlants). (A round of 2026-12-12 stood them as two crossed
         * pictures: undone on the user's "deja las flores y las plantas como estaban", 2026-12-13.)
         */
        public boolean decor() {
            return style == 14 || thin();
        }

        /** Such a thing a pixel thick (style 21: INCUBATION CHAMBER's bodies; the user, 2026-12-23: "el equivalente a 1 pixel"). */
        public boolean thin() {
            return style == 21;
        }

        /** A cloud (BLACK SPACE's sequences): up in the sky, lying flat over where it is drawn, out of reach. */
        public boolean sky() {
            return style == 15;
        }

        /** A table (BLACK SPACE's sequences): its top lying flat at its height, its front and legs standing. */
        public boolean table() {
            return style == 16;
        }

        /**
         * A wooden fence standing as OMORI draws it (style 19: SPIDER's, SCRIBBLES'), facing south, stopping players all along
         * it (the user, 2026-12-22: "convierte la valla de madera del suelo en una valla 3d despegada del suelo").
         */
        public boolean paling() {
            return style == 19;
        }

        /**
         * What lies flat (style 20): its picture on the ground where OMORI draws it, a pixel thick, walked over; or on the
         * table there (CAT DISSECTION's scissors, scalpel and syringe: tools/church/Recut.table).
         */
        public boolean lies() {
            return style == 20;
        }

        /** The rows of a table's picture that are its top (lying flat), the rest its front and legs. */
        public int tableTopRows() {
            return Math.round(h * 0.7F);
        }

        /** How high a table's top is (blocks): its front and legs standing (16 px a block). */
        public float tableHeight() {
            return (h - tableTopRows()) / 16F;
        }

        /** Where what is on it lies (blocks): its top is as thick as two pixels more. */
        public float tableTop() {
            return tableHeight() + 2 / 16F;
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
     * How high the ground is raised over tile (tx, ty) by what is built on it (a built map's "raised": the stoop before
     * SNOWY HILL's church's doors), blocks; or 0. What stands or is used on that tile is that much higher.
     */
    public float raised(int tx, int ty) {
        return raised == null || tx < 0 || ty < 0 || tx >= width || ty >= height ? 0 : raised[ty * width + tx] / 16F;
    }

    /**
     * How many blocks up what is used on tile (x, y) is used (a built map's "doors": SNOWY HILL's church's, as tall as
     * they are drawn over the stoop before them); two, a tile's height, where none is told.
     */
    public int usedTall(int x, int y) {
        return doors.getOrDefault(y * width + x, 2);
    }

    /**
     * Whether a door is listed on tile (x, y) ("doors"): in a map not built as a whole (the OLD SHOE's cave, map 97, its
     * shoe the model's), that is what makes the model's blocks there a door that is used (HsBlock, Headspace.doorAt).
     */
    public boolean door(int x, int y) {
        return doors.containsKey(y * width + x);
    }

    /**
     * Whether tile (x, y) is not ground but a cell of a wall's face (a built map's "onWall": the CHURCH OF SOMETHING's
     * back wall, drawn by OMORI over its platform, which OMORI climbs): what OMORI puts on that tile is on the wall.
     */
    public boolean onWall(int x, int y) {
        return onWall != null && x >= onWall[0] && x <= onWall[2] && y >= onWall[1] && y <= onWall[3];
    }

    /** That wall's plane: how many blocks south of the map's north side it stands (what is on it, just south of it). */
    public int wallZ() {
        return onWall[4];
    }

    /** How high the bottom of the wall's cells of row y is, blocks over the map's lowest ground (each cell two blocks). */
    public int wallBase(int y) {
        return onWall[5] + 2 * (onWall[3] - y);
    }

    /** The wall's row of cells at that height (blocks over the map's lowest ground), or -1: none there. */
    public int wallRow(double height) {
        if (onWall == null || height < onWall[5]) {
            return -1;
        }
        int row = onWall[3] - (int) Math.floor((height - onWall[5]) / 2);
        return row < onWall[1] ? -1 : row;
    }

    /**
     * How far off its tile OMORI draws what it puts on tile (x, y) (a built map's "shifts": that event's own
     * {@code <Sprite Offset>}), in blocks: how far east, and how far down the screen (south over the ground, down a
     * wall). Null: where its tile is.
     */
    @javax.annotation.Nullable
    public float[] shift(int x, int y) {
        return x < 0 || y < 0 || x >= width || y >= height ? null : shifts.get(y * width + x);
    }

    /**
     * Whether what OMORI puts on tile (x, y) only comes there later in its story (a built map's "later": its first
     * page waits for a variable of the story's, and using it does nothing): not there to be seen.
     */
    public boolean later(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height && later.contains(y * width + x);
    }

    public final int id, width, height, atlasWidth, atlasHeight;
    /**
     * Whether its look is a model built for it (HsBuilt, tools/church) and not its tiles' picture: its tiles then only
     * say where one walks and how high; its things stand where they are without being in anybody's way (what is in the
     * way is its solid tiles and its model's solids).
     */
    public final boolean built;
    /** The tiles x0, y0 .. x1, y1 of a model built for part of it only (the mound before the OLD SHOE, map 96), or null. */
    private final int[] builtArea;
    /** Sixteenths of a block each tile's ground is raised by what is built on it, or null: none is. */
    private final byte[] raised;
    /**
     * How lit the map is drawn, 1 as drawn ("tint": OMORI's shade laid over a whole map, its "ABOVE ALL" layer of
     * general_use 224: the OLD SHOE's cave, map 97, 0.7): everything of it, but its lights (HsBuilt.glow).
     */
    public final float tint;
    /** Its wall's cells: tiles x0, y0 .. x1, y1; the wall's plane (blocks south of the map's north side); its lowest cells' bottom (blocks over the lowest ground); or null. */
    private final int[] onWall;
    /** Where OMORI draws what it puts on a tile, off that tile (tile -> blocks east, blocks down the screen). */
    private final java.util.Map<Integer, float[]> shifts = new java.util.HashMap<>();
    /** The tiles of what only comes later in OMORI's story. */
    private final java.util.Set<Integer> later = new java.util.HashSet<>();
    /** How tall the doors drawn at a way's first tile are (tile -> blocks over what OMORI stands on before them); in a map not built as a whole, where its model's blocks are a door that is used. */
    private final java.util.Map<Integer, Integer> doors = new java.util.HashMap<>();
    /** The tiles where a picnic stands that is rested at (a built map's "rests": SNOWY HILL's basket). */
    public final java.util.List<int[]> rests = new java.util.ArrayList<>();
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

    /** What its files are called (its pictures', its model's): its id, or a later look's of it ("97_s1": BasilStage). */
    public final String key;
    /** A later look's things that are not there in it (their places in things: "gone"). */
    private final java.util.Set<Integer> gone = new java.util.HashSet<>();

    /**
     * A later look that changes on the way down it (BasilStage: the path to BASIL's house): each row of tiles' step, its
     * cliffs' faces being cut from a picture of its own with one face a step, one under the other; and each row's plain
     * grass tile. Null: one cliff's face and one grass tile for all of it.
     */
    private final int[] bands;
    private final int[][] grassRows;
    /** How many steps its cliffs' picture has (textures/headspace/&lt;key&gt;_cliff.png), or 0: the playground's one. */
    public final int cliffs;

    /** A row of tiles' step (0 with none). */
    public int band(int ty) {
        return bands == null ? 0 : bands[Math.max(0, Math.min(height - 1, ty))];
    }

    /** A row of tiles' plain grass tile (for raised ground's tops), as grassX, grassY. */
    public int grassX(int ty) {
        return grassRows == null ? grassX : grassRows[ty][0];
    }

    public int grassY(int ty) {
        return grassRows == null ? grassY : grassRows[ty][1];
    }

    /** Whether its index-th thing is not there in this look of it. */
    public boolean gone(int index) {
        return gone.contains(index);
    }

    private HsMap(JsonObject json) {
        id = json.get("id").getAsInt();
        key = json.has("key") ? json.get("key").getAsString() : Integer.toString(id);
        if (json.has("gone")) {
            json.getAsJsonArray("gone").forEach(e -> gone.add(e.getAsInt()));
        }
        width = json.get("width").getAsInt();
        height = json.get("height").getAsInt();
        if (json.has("bands")) {
            bands = new int[height];
            grassRows = new int[height][];
            int most = 0;
            for (int y = 0; y < height; y++) {
                bands[y] = json.getAsJsonArray("bands").get(y).getAsInt();
                most = Math.max(most, bands[y]);
                JsonArray g = json.getAsJsonArray("grassRows").get(y).getAsJsonArray();
                grassRows[y] = new int[]{g.get(0).getAsInt(), g.get(1).getAsInt()};
            }
            cliffs = most + 1;
        } else {
            bands = null;
            grassRows = null;
            cliffs = 0;
        }
        atlasWidth = json.get("atlasWidth").getAsInt();
        atlasHeight = json.get("atlasHeight").getAsInt();
        bgm = json.has("bgm") ? json.get("bgm").getAsString() : "-";
        built = json.has("built") && json.get("built").getAsBoolean();
        if (json.has("builtArea")) {
            JsonArray a = json.getAsJsonArray("builtArea");
            builtArea = new int[]{a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt()};
        } else {
            builtArea = null;
        }
        tint = json.has("tint") ? json.get("tint").getAsFloat() : 1;
        if (json.has("raised")) {
            raised = new byte[width * height];
            for (JsonElement e : json.getAsJsonArray("raised")) {
                JsonArray a = e.getAsJsonArray();
                raised[a.get(1).getAsInt() * width + a.get(0).getAsInt()] = a.get(2).getAsByte();
            }
        } else {
            raised = null;
        }
        if (json.has("onWall")) {
            JsonArray a = json.getAsJsonArray("onWall");
            onWall = new int[6];
            for (int k = 0; k < 6; k++) {
                onWall[k] = a.get(k).getAsInt();
            }
        } else {
            onWall = null;
        }
        if (json.has("shifts")) {
            for (JsonElement e : json.getAsJsonArray("shifts")) {
                JsonArray a = e.getAsJsonArray();
                shifts.put(a.get(1).getAsInt() * width + a.get(0).getAsInt(), new float[]{a.get(2).getAsInt() / 16F, a.get(3).getAsInt() / 16F});
            }
        }
        if (json.has("later")) {
            for (JsonElement e : json.getAsJsonArray("later")) {
                JsonArray a = e.getAsJsonArray();
                later.add(a.get(1).getAsInt() * width + a.get(0).getAsInt());
            }
        }
        if (json.has("rests")) {
            for (JsonElement e : json.getAsJsonArray("rests")) {
                JsonArray a = e.getAsJsonArray();
                rests.add(new int[]{a.get(0).getAsInt(), a.get(1).getAsInt()});
            }
        }
        if (json.has("doors")) {
            for (JsonElement e : json.getAsJsonArray("doors")) {
                JsonArray a = e.getAsJsonArray();
                doors.put(a.get(1).getAsInt() * width + a.get(0).getAsInt(), a.get(2).getAsInt());
            }
        }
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
        return load(Integer.toString(id));
    }

    /** A map by its files' name: its id, or one of its later looks' (BasilStage). */
    static HsMap load(String name) {
        String path = "/assets/omori/headspace/" + name + ".json";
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

    /**
     * Whether tile (x, y)'s look is a model built for it (HsBuilt): the whole map's (built), or the part of it the model
     * covers ("builtArea": the mound before the OLD SHOE, tools/church/BasilMound). The tile engine draws nothing there;
     * its tiles still say where one walks and how high, and the model's solids what else is in the way.
     */
    public boolean builtAt(int x, int y) {
        return built || builtArea != null && x >= builtArea[0] && y >= builtArea[1] && x <= builtArea[2] && y <= builtArea[3];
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
