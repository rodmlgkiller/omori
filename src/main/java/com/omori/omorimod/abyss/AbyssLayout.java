package com.omori.omorimod.abyss;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.annotation.Nullable;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * THE ABYSS's floors as OMORI has them: its own maps (OmoriSource's 201 and 253 to 258), made into
 * assets/omori/abyss/maps.json by tools/abyss/AbyssMaps and read here; two blocks a tile (as the Vast Forest), every
 * floor at its own height over the same ground, the tile (0, 0) of each at the block (0, 0). The server builds them from
 * this (AbyssBuilder) and puts their creatures and figures there (AbyssSpawns); the client draws their ground, ladders,
 * rocks, whirlpools, waterfalls and rays of light from it (client/AbyssClient).
 * <pre>
 * ENTRANCE TO ABYSS  platforms, dark stretches between them, up to a ladder down; the Z KEY at the end of the first.
 * ABYSS HUB          its ladder up; rooms and paths, WATERMELONS, a REVERSE MERMAID; two ladders down.
 * ABYSS LOWER 1      a big cave round a hole, SHARK FINS; ladders up to the HUB (and its island), one down.
 * ABYSS LOWER 2      darker; LILIS; a ray of light; three ladders down, each to its own part of LOWER 3.
 * ABYSS LOWER 3      three parts of their own (MERCIS; ANGI); a ray of light; the ladder down.
 * ABYSS LOWER 4      rooms joined only by whirlpools; skeletons chained to its walls, AUBREY?'s, LITTLE ONES; the ladder to ABBI.
 * ABYSS FINAL        ABBI'S LAIR: a long hall of static, her picnic and her ladder at its west end, her far along it.
 * </pre>
 * Each floor is a cave: its floor where OMORI draws it (block by block), rock all round and over it.
 */
public final class AbyssLayout {

    /** How many blocks a tile of OMORI's maps is. */
    public static final int SCALE = 2;

    /** The floors, top down: the y of each one's floor blocks (stood on at y + 1), its name in maps.json. */
    public enum Floor {
        ENTRANCE(208, "entrance"),
        HUB(192, "hub"),
        LOWER_1(176, "lower_1"),
        LOWER_2(160, "lower_2"),
        LOWER_3(144, "lower_3"),
        LOWER_4(128, "lower_4"),
        FINAL(64, "lair");

        public final int y;
        public final String key;

        Floor(int y, String key) {
            this.y = y;
            this.key = key;
        }

        /** The floor someone at height y is on (or over): the nearest floor at or under them. */
        public static Floor at(double y) {
            for (Floor f : values()) {
                if (y >= f.y - 6) {
                    return f;
                }
            }
            return FINAL;
        }

        /** The floor with its floor blocks at exactly that y, or null. */
        @Nullable
        public static Floor top(int y) {
            for (Floor f : values()) {
                if (f.y == y) {
                    return f;
                }
            }
            return null;
        }

        @Nullable
        public static Floor of(String key) {
            for (Floor f : values()) {
                if (f.key.equals(key) || f.name().equalsIgnoreCase(key)) {
                    return f;
                }
            }
            return null;
        }

        /** Its map. */
        public FloorMap map() {
            return MAPS.get(this);
        }
    }

    /** How thick a floor is (its floor blocks and the rock under them). */
    public static final int THICK = 3;
    /** How tall its caves are over their floors (blocks of air): at least, at most (each spot its own, as a cave's roof goes). */
    public static final int LOW = 5, HIGH = 7;
    /** How tall the holes through a cave's roof go (a ladder's up, a ray of light's), over the roof's underside. */
    public static final int SHAFT = 3;
    /** How far over a floor such a hole's top is (the first block over its air). */
    public static final int SHAFT_TOP = HIGH + 1 + SHAFT;

    /** What a block of a floor is: rock; floor; a ladder's niche in the wall (walked into, dark). */
    public static final byte SOLID = 0, FLOOR = 1, NICHE = 2;
    /** How deep a ladder's hole goes down under its floor (blocks: dark all the way, its ladder down it). */
    public static final int HOLE_DEEP = 5;

    /** A way from a tile of one floor to a tile of another (or, a whirlpool, of the same one), as OMORI's event has it. */
    public record Transfer(Floor floor, int x, int y, Kind kind, Floor to, int tx, int ty) {
        public enum Kind {
            /** A hole in the floor with a ladder down it. */
            HOLE,
            /** A ladder up, in its niche in the wall. */
            LADDER,
            /** One of LOWER 4's whirlpools. */
            POOL
        }

        /** Whether that block is one of its tile's. */
        public boolean has(int bx, int bz) {
            return Math.floorDiv(bx, SCALE) == x && Math.floorDiv(bz, SCALE) == y;
        }
    }

    /** A WATERMELON with that one thing in it (its id), on that tile. */
    public record Melon(Floor floor, int x, int y, String item) {
    }

    /** A creature that lives there (its kind: something/glitch names), on that tile. */
    public record Spawn(Floor floor, int x, int y, String kind) {
    }

    /**
     * A ray of light falling on a floor (x, z: blocks) through a hole in its cave's roof, where the HITCHHIKER waits in
     * OMORI: whoever stands under it is asked whether to leave THE ABYSS (TheAbyss).
     */
    public record Light(Floor floor, double x, double z) {
    }

    /** One of LOWER 4's skeletons (its event's tile): chained to the wall there ("chained"; AUBREY?'s, "bow") or lying on the floor ("lying"). */
    public record Skeleton(Floor floor, int x, int y, String kind, boolean sniff) {
    }

    /** A rock on that tile (which of the rocks: the figures' picture's "rock" + sprite). */
    public record Rock(Floor floor, int x, int y, int sprite) {
    }

    /** A waterfall down a cave's wall: the middle of its foot (x, z, against the wall), which way it faces (into the cave), how tall. */
    public record Fall(Floor floor, double x, double z, int nx, int nz, int tall) {
    }

    /** A floor's map: how many tiles across and down, each block of it, what is on it. */
    public static final class FloorMap {
        public final Floor floor;
        public final int w, h;
        private final byte[] cells;
        private final int[] tint;
        /** Which of its blocks are a ladder's hole down. */
        private final boolean[] hole;
        public final List<Transfer> transfers = new ArrayList<>();
        public final List<Melon> melons = new ArrayList<>();
        public final List<Spawn> spawns = new ArrayList<>();
        public final List<Light> lights = new ArrayList<>();
        public final List<Skeleton> skeletons = new ArrayList<>();
        public final List<int[]> littleOnes = new ArrayList<>();
        public final List<Rock> rocks = new ArrayList<>();
        /** Its waterfalls as OMORI has them, out in the dark: tile across, tiles from and to. */
        final List<int[]> rawFalls = new ArrayList<>();

        FloorMap(Floor floor, JsonObject json) {
            this.floor = floor;
            w = json.get("w").getAsInt();
            h = json.get("h").getAsInt();
            cells = new byte[w * SCALE * h * SCALE];
            tint = new int[cells.length];
            hole = new boolean[cells.length];
            JsonArray rows = json.getAsJsonArray("cells"), tints = json.getAsJsonArray("tint"), palette = json.getAsJsonArray("palette");
            for (int bz = 0; bz < h * SCALE; bz++) {
                String row = rows.get(bz).getAsString(), colours = tints.get(bz).getAsString();
                for (int bx = 0; bx < w * SCALE; bx++) {
                    char c = row.charAt(bx);
                    cells[bz * w * SCALE + bx] = c == '.' ? FLOOR : c == ':' ? NICHE : SOLID;
                    char t = colours.charAt(bx);
                    int at = t >= 'a' && t <= 'z' ? t - 'a' : t >= 'A' && t <= 'Z' ? t - 'A' + 26 : t - '0' + 52;
                    tint[bz * w * SCALE + bx] = Integer.parseInt(palette.get(at).getAsString(), 16);
                }
            }
            for (JsonElement e : json.getAsJsonArray("transfers")) {
                JsonObject t = e.getAsJsonObject();
                transfers.add(new Transfer(floor, t.get("x").getAsInt(), t.get("y").getAsInt(),
                        Transfer.Kind.valueOf(t.get("kind").getAsString().toUpperCase(Locale.ROOT)), Floor.of(t.get("to").getAsString()),
                        t.get("tx").getAsInt(), t.get("ty").getAsInt()));
            }
            for (Transfer t : transfers) {
                if (t.kind() == Transfer.Kind.HOLE) {
                    for (int q = 0; q < SCALE * SCALE; q++) {
                        hole[(t.y() * SCALE + q / SCALE) * w * SCALE + t.x() * SCALE + q % SCALE] = true;
                    }
                }
            }
            for (JsonElement e : json.getAsJsonArray("melons")) {
                JsonObject m = e.getAsJsonObject();
                melons.add(new Melon(floor, m.get("x").getAsInt(), m.get("y").getAsInt(), m.get("item").getAsString()));
            }
            for (JsonElement e : json.getAsJsonArray("foes")) {
                JsonObject s = e.getAsJsonObject();
                spawns.add(new Spawn(floor, s.get("x").getAsInt(), s.get("y").getAsInt(), s.get("kind").getAsString()));
            }
            for (JsonElement e : json.getAsJsonArray("lights")) {
                JsonArray l = e.getAsJsonArray();
                lights.add(new Light(floor, l.get(0).getAsInt() * SCALE + 1, l.get(1).getAsInt() * SCALE + 1));
            }
            for (JsonElement e : json.getAsJsonArray("skeletons")) {
                JsonObject s = e.getAsJsonObject();
                skeletons.add(new Skeleton(floor, s.get("x").getAsInt(), s.get("y").getAsInt(), s.get("kind").getAsString(), s.get("sniff").getAsBoolean()));
            }
            for (JsonElement e : json.getAsJsonArray("little")) {
                JsonArray l = e.getAsJsonArray();
                littleOnes.add(new int[]{l.get(0).getAsInt(), l.get(1).getAsInt()});
            }
            for (JsonElement e : json.getAsJsonArray("rocks")) {
                JsonArray r = e.getAsJsonArray();
                rocks.add(new Rock(floor, r.get(0).getAsInt(), r.get(1).getAsInt(), r.get(2).getAsInt()));
            }
            for (JsonElement e : json.getAsJsonArray("falls")) {
                JsonArray f = e.getAsJsonArray();
                rawFalls.add(new int[]{f.get(0).getAsInt(), f.get(1).getAsInt(), f.get(2).getAsInt()});
            }
        }

        /** What that block of it is (off the map: SOLID). */
        public byte cell(int bx, int bz) {
            return bx < 0 || bz < 0 || bx >= w * SCALE || bz >= h * SCALE ? SOLID : cells[bz * w * SCALE + bx];
        }

        /** Whether that block of it is one of a ladder's hole down (open: nothing to stand on). */
        public boolean hole(int bx, int bz) {
            return bx >= 0 && bz >= 0 && bx < w * SCALE && bz < h * SCALE && hole[bz * w * SCALE + bx];
        }

        /** Its floor's colour at that block (what most of OMORI's ground is there; black where there is none). */
        public int tint(int bx, int bz) {
            return bx < 0 || bz < 0 || bx >= w * SCALE || bz >= h * SCALE ? 0 : tint[bz * w * SCALE + bx];
        }
    }

    private static final Map<Floor, FloorMap> MAPS = new EnumMap<>(Floor.class);
    /** Where each thing standing down there is in its picture (textures/entity/abyss/figures.png): x, y, how wide, how tall, how many frames. */
    public static final Map<String, int[]> SPRITES = new HashMap<>();

    /** Where one comes in (from the DEEP WELL's holes): the ENTRANCE's first platform, beside its ray of light, facing up it (north). */
    public static final double ARRIVE_X, ARRIVE_Z;
    public static final float ARRIVE_YAW = 180;
    /** Where the Z KEY is, at the end of the ENTRANCE's first platform (x, z: blocks). */
    public static final double Z_KEY_X, Z_KEY_Z;

    /**
     * ABBI'S LAIR: its hall (blocks: x from, x to, z from, z to), how tall it is; OMORI walks along one row of static there:
     * here the hall is three tiles wide to each side of that row, the static its walls and roof.
     */
    public static final int LAIR_X0, LAIR_X1, LAIR_Z0, LAIR_Z1;
    public static final int LAIR_TALL = 38;
    /** ABBI, where OMORI has her along it; coming this far east into it (x), she wakes. */
    public static final double ABBI_X, ABBI_Z, ABBI_WAKES_AT;
    /** Her picnic, by the ladder's foot (x, z: blocks). */
    public static final double PICNIC_X, PICNIC_Z;
    /** Her lair's ladder, up its north wall: its two blocks across (x from), and where one stands coming down it. */
    public static final int LAIR_LADDER_X;
    public static final double LAIR_ARRIVE_X, LAIR_ARRIVE_Z;

    static {
        JsonObject all;
        try (InputStream in = AbyssLayout.class.getResourceAsStream("/assets/omori/abyss/maps.json")) {
            if (in == null) {
                throw new IllegalStateException("assets/omori/abyss/maps.json is missing");
            }
            all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
        JsonObject floors = all.getAsJsonObject("floors");
        for (Floor f : Floor.values()) {
            MAPS.put(f, new FloorMap(f, floors.getAsJsonObject(f.key)));
        }
        for (Map.Entry<String, JsonElement> e : all.getAsJsonObject("sprites").entrySet()) {
            JsonArray r = e.getValue().getAsJsonArray();
            int[] rect = new int[r.size()];
            for (int i = 0; i < rect.length; i++) {
                rect[i] = r.get(i).getAsInt();
            }
            SPRITES.put(e.getKey(), rect);
        }
        JsonObject entrance = floors.getAsJsonObject(Floor.ENTRANCE.key), lair = floors.getAsJsonObject(Floor.FINAL.key);
        ARRIVE_X = entrance.getAsJsonArray("arrive").get(0).getAsInt() * SCALE + 1;
        ARRIVE_Z = entrance.getAsJsonArray("arrive").get(1).getAsInt() * SCALE + 1;
        Z_KEY_X = entrance.getAsJsonArray("zKey").get(0).getAsInt() * SCALE + 1;
        Z_KEY_Z = entrance.getAsJsonArray("zKey").get(1).getAsInt() * SCALE + 1;
        FloorMap hall = MAPS.get(Floor.FINAL);
        int x0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z0 = Integer.MAX_VALUE, z1 = Integer.MIN_VALUE;
        for (int bz = 0; bz < hall.h * SCALE; bz++) {
            for (int bx = 0; bx < hall.w * SCALE; bx++) {
                if (hall.cell(bx, bz) == FLOOR) {
                    x0 = Math.min(x0, bx);
                    x1 = Math.max(x1, bx);
                    z0 = Math.min(z0, bz);
                    z1 = Math.max(z1, bz);
                }
            }
        }
        LAIR_X0 = x0;
        LAIR_X1 = x1;
        LAIR_Z0 = z0;
        LAIR_Z1 = z1;
        ABBI_X = lair.getAsJsonArray("abbi").get(0).getAsInt() * SCALE + 1;
        ABBI_Z = lair.getAsJsonArray("abbi").get(1).getAsInt() * SCALE + 1;
        ABBI_WAKES_AT = ABBI_X - 19.5;
        PICNIC_X = lair.getAsJsonArray("picnic").get(0).getAsInt() * SCALE + 1;
        PICNIC_Z = lair.getAsJsonArray("picnic").get(1).getAsInt() * SCALE + 1;
        LAIR_LADDER_X = lair.get("ladderX").getAsInt() * SCALE;
        LAIR_ARRIVE_X = LAIR_LADDER_X + 1;
        LAIR_ARRIVE_Z = LAIR_Z0 + 2.5;
    }

    private AbyssLayout() {
    }

    // ---------------------------------------------------------------- its blocks

    /** Whether the block (x, z) of that floor is floor (walked on). */
    public static boolean floorAt(Floor f, int x, int z) {
        byte c = f.map().cell(x, z);
        return c == FLOOR || c == NICHE;
    }

    /** Whether the block (x, z) of that floor is open (not rock). */
    public static boolean openAt(Floor f, int x, int z) {
        return f.map().cell(x, z) != SOLID;
    }

    /** Whether (x, z) of that floor is one of its caves' walls: not open, but beside what is (corners too). */
    public static boolean wallAt(Floor f, int x, int z) {
        if (openAt(f, x, z)) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && openAt(f, x + dx, z + dz)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** How many blocks of air there are over a floor's (x, z) (its cave's roof just over that): ABBI'S LAIR's, its hall's. */
    public static int ceiling(Floor f, int x, int z) {
        if (f == Floor.FINAL) {
            return LAIR_TALL;
        }
        int k = f.ordinal();
        double n = Math.sin(x * 0.31 + k * 1.7) * Math.sin(z * 0.27 - x * 0.11 + k) + 0.5 * Math.sin((x + z) * 0.19 + k * 2.3);
        int h = LOW + (int) Math.round((n + 1.5) / 3 * (HIGH - LOW));
        return Math.max(LOW, Math.min(HIGH, h));
    }

    /** The middle of a tile (x, z: blocks). */
    public static double[] centre(int tx, int ty) {
        return new double[]{tx * SCALE + SCALE / 2.0, ty * SCALE + SCALE / 2.0};
    }

    // ---------------------------------------------------------------- its ways

    /** The way of that kind whose tile the block (x, z) of that floor is one of, or null. */
    @Nullable
    public static Transfer transferAt(Floor f, int x, int z, Transfer.Kind kind) {
        for (Transfer t : f.map().transfers) {
            if (t.kind() == kind && t.has(x, z)) {
                return t;
            }
        }
        return null;
    }

    /**
     * Where a way sets one down (x, z: blocks; the yaw it faces, NaN: as it was): the middle of the tile OMORI's event
     * leads to, facing away from the ladder or hole next to it there. Into ABBI'S LAIR: at its ladder's foot.
     */
    public static double[] arrival(Transfer t) {
        if (t.to() == Floor.FINAL) {
            return new double[]{LAIR_ARRIVE_X, LAIR_ARRIVE_Z, 0};
        }
        double[] at = centre(t.tx(), t.ty());
        double yaw = Double.NaN;
        if (t.kind() != Transfer.Kind.POOL) {
            for (Transfer other : t.to().map().transfers) {
                int dx = t.tx() - other.x(), dy = t.ty() - other.y();
                if (other.kind() != Transfer.Kind.POOL && Math.abs(dx) + Math.abs(dy) == 1) {
                    yaw = Math.toDegrees(Math.atan2(-dx, dy));
                }
            }
        }
        return new double[]{at[0], at[1], yaw};
    }

    /** Which way a ladder up's niche opens (dx, dz: towards the floor one comes to it from), its ladder against the wall across from that. */
    public static int[] opening(Transfer ladder) {
        FloorMap map = ladder.floor().map();
        for (int[] d : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            int bx = (ladder.x() + d[0]) * SCALE, bz = (ladder.y() + d[1]) * SCALE;
            if (map.cell(bx, bz) != SOLID || map.cell(bx + 1, bz + 1) != SOLID) {
                return d;
            }
        }
        return new int[]{0, 1};
    }

    /**
     * Which side of its hole a ladder down stands against (dx, dz from the hole's middle): across from where one comes to
     * it (where the ladder back up from the floor below sets one down beside it; else across from the first side with
     * floor), so it is seen from there, going down into the dark.
     */
    public static int[] ladderSide(Transfer hole) {
        for (Floor f : Floor.values()) {
            for (Transfer t : f.map().transfers) {
                int dx = t.tx() - hole.x(), dy = t.ty() - hole.y();
                if (t.to() == hole.floor() && t.kind() != Transfer.Kind.POOL && Math.abs(dx) + Math.abs(dy) == 1) {
                    return new int[]{-dx, -dy};
                }
            }
        }
        FloorMap map = hole.floor().map();
        for (int[] d : new int[][]{{0, 1}, {0, -1}, {1, 0}, {-1, 0}}) {
            int bx = (hole.x() + d[0]) * SCALE, bz = (hole.y() + d[1]) * SCALE;
            if (map.cell(bx, bz) == FLOOR && map.cell(bx + 1, bz + 1) == FLOOR) {
                return new int[]{-d[0], -d[1]};
            }
        }
        return new int[]{0, -1};
    }

    // ---------------------------------------------------------------- what else is there

    /** The block a WATERMELON stands on (x, z): of its tile's four, the first that is floor. */
    public static int[] melonBlock(Melon m) {
        for (int q = 0; q < 4; q++) {
            int bx = m.x() * SCALE + (q & 1), bz = m.y() * SCALE + (q >> 1);
            if (m.floor().map().cell(bx, bz) == FLOOR) {
                return new int[]{bx, bz};
            }
        }
        return new int[]{m.x() * SCALE, m.y() * SCALE};
    }

    private static volatile List<Fall> falls;

    /**
     * Its waterfalls (OMORI draws them falling out in the dark beside its floors): each down the bit of its cave's wall
     * nearest where OMORI's ends, two blocks wide (worked out once).
     */
    public static List<Fall> falls() {
        List<Fall> out = falls;
        if (out == null) {
            out = new ArrayList<>();
            for (Floor f : Floor.values()) {
                FloorMap map = f.map();
                for (int[] raw : map.rawFalls) {
                    double wx = raw[0] * SCALE + 1, wz = raw[2] * SCALE + 1;
                    Fall best = null;
                    double far = Double.MAX_VALUE;
                    for (int x = (int) wx - 24; x <= wx + 24; x++) {
                        for (int z = (int) wz - 24; z <= wz + 24; z++) {
                            if (map.cell(x, z) != FLOOR) {
                                continue;
                            }
                            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                                // (Two blocks of floor side by side along the wall, rock behind both.)
                                int tx = -d[1], tz = d[0];
                                if (map.cell(x + tx, z + tz) != FLOOR || !wallAt(f, x + d[0], z + d[1]) || !wallAt(f, x + tx + d[0], z + tz + d[1])
                                        || busy(map, x, z) || busy(map, x + tx, z + tz)) {
                                    continue;
                                }
                                double fx = x + 0.5 + tx * 0.5 + d[0] * 0.48, fz = z + 0.5 + tz * 0.5 + d[1] * 0.48;
                                double dd = (fx - wx) * (fx - wx) + (fz - wz) * (fz - wz);
                                boolean taken = false;
                                for (Fall o : out) {
                                    taken |= o.floor() == f && Math.abs(o.x() - fx) + Math.abs(o.z() - fz) < 5;
                                }
                                if (!taken && dd < far) {
                                    far = dd;
                                    best = new Fall(f, fx, fz, -d[0], -d[1], Math.min(ceiling(f, x, z), ceiling(f, x + tx, z + tz)));
                                }
                            }
                        }
                    }
                    if (best != null) {
                        out.add(best);
                    }
                }
            }
            falls = out;
        }
        return out;
    }

    /** Whether something is on that block of a floor already (one of its ways, a WATERMELON, a ray of light). */
    private static boolean busy(FloorMap map, int bx, int bz) {
        int tx = Math.floorDiv(bx, SCALE), ty = Math.floorDiv(bz, SCALE);
        for (Transfer t : map.transfers) {
            if (Math.abs(t.x() - tx) <= 1 && Math.abs(t.y() - ty) <= 1) {
                return true;
            }
        }
        for (Melon m : map.melons) {
            if (m.x() == tx && m.y() == ty) {
                return true;
            }
        }
        for (Light l : map.lights) {
            if (Math.abs(l.x() - (bx + 0.5)) < 2 && Math.abs(l.z() - (bz + 0.5)) < 2) {
                return true;
            }
        }
        return false;
    }
}
