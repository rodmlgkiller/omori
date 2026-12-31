package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.whitespace.Scene;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The Vast Forest around the stump (OmoriSource maps 89 STUMP, 90 NORTH COAST, 92 FOREST PLAYGROUND, 117 the way to
 * OTHERWORLD, 152 to 163 PYREFLY FOREST and the LOST FOREST, 349 to 354), without anyone in them: their own
 * dimension (data/omori/dimension/vast_forest), each map 2 blocks a tile, side by side 512 blocks apart (map slot s
 * at x 512 s; tile (tx, ty) is block x 512 s + 2 tx, z 2 ty; the floor's top at y 1). Their art is drawn by
 * HeadspaceAnchorRenderer; here are the invisible blocks that hold and stop players, and the ways between maps
 * (OMORI's teleport events). NEIGHBOR'S ROOM's door up the stairs comes out at the stump, and the stump goes back.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Headspace {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "vast_forest"));

    public static final int[] MAPS = java.util.stream.IntStream.concat(java.util.stream.IntStream.concat(java.util.stream.IntStream.of(89, 90,
            92, 117, 152, 153, 154, 155, 156, 157, 158, 159, 160, 161, 162, 163, 349, 350, 351, 352, 353, 354,
            // The Vast Forest past the playground: PINWHEEL FOREST (south, east, west), the old shoe, the coasts, the train station.
            95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105),
            // BLACK SPACE's sequences (blackspace/BlackSpaceSequence), each a piece of its own, black all round.
            java.util.Arrays.stream(com.omori.omorimod.blackspace.BlackSpaceSequence.maps()).filter(m -> m != HsWorld.TREE_HOUSE)),
            // The pier past the EAST FOREST BRIDGE, in the fog (HsWorld.APART). Last: each map's anchors are a level under the
            // one before it (anchorY), the others' where they were.
            // (And the tree house's inside, later still; and the RECITAL STAGE, later than it.)
            java.util.stream.IntStream.of(326, HsWorld.TREE_HOUSE, 381)).toArray();
    /**
     * The RECITAL STAGE (OMORI's map 381; tools/church/Recital): where STRANGER brings OMORI from the CHURCH OF SOMETHING
     * (headspace/ChurchStranger). In BLACK SPACE's sequences' dimension, black all round.
     */
    public static final int RECITAL_STAGE = 381;
    public static final int SLOT = 512, CHUNK = 16;
    /** The forest's (and walls') height in blocks. */
    public static final int WALL_HEIGHT = 3;
    public static final int STUMP = 89, NEIGHBORS_ROOM = 88, PLAYGROUND = 92;
    /** Out of NEIGHBOR'S ROOM: in front of the stump (tile 10, 15), facing down. */
    public static final int ARRIVAL_X = 10, ARRIVAL_Y = 15;
    /** FOREST PLAYGROUND's mirror (event 8) and where it is looked into from (event 51). */
    public static final int MIRROR_X = 20, MIRROR_Y = 28;
    /** FOREST PLAYGROUND's MAILBOX (event 24, a copy of map 346's MAILBOX SHOP). */
    public static final int MAILBOX_X = 20, MAILBOX_Y = 39;

    private static final Map<Integer, HsMap> LOADED = new ConcurrentHashMap<>();
    /** The maps laid out this server run ("dimension:map"). */
    private static final Set<String> BUILT = new HashSet<>();
    /** Players who came in on a way out: it won't take them until they have stepped off it. */
    private static final Set<UUID> ON_ARRIVAL = new HashSet<>();
    /**
     * A way taken: the screen fades to black first (OMORI's map changes: 60 frames, ScreenFadePayload), the player still;
     * then it takes them (from map {@code from}, at game time {@code at}).
     */
    private record Taking(int from, HsMap.Transfer way, long at) {
    }

    private static final Map<UUID, Taking> TAKING = new HashMap<>();
    public static final int WAY_FADE_TICKS = 20;
    private static final Map<UUID, Long> SAID_AFRAID = new HashMap<>();

    private Headspace() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** The dimension a map is laid in: BLACK SPACE's sequences have their own (blackspace/BlackSpace.SEQUENCES). */
    public static ResourceKey<Level> levelOf(int id) {
        return com.omori.omorimod.blackspace.BlackSpace.isSequence(id) ? com.omori.omorimod.blackspace.BlackSpace.SEQUENCES : LEVEL;
    }

    /** Whether maps are laid in that level (the Vast Forest's, or BLACK SPACE's sequences'). */
    public static boolean hasMaps(Level level) {
        return isIn(level) || com.omori.omorimod.blackspace.BlackSpace.inSequences(level);
    }

    public static boolean known(int id) {
        return slot(id) >= 0;
    }

    public static int slot(int id) {
        for (int i = 0; i < MAPS.length; i++) {
            if (MAPS[i] == id) {
                return i;
            }
        }
        return -1;
    }

    /** The map at block x, z, or -1. */
    public static int mapAt(double x, double z) {
        return HsWorld.mapAt(x, z);
    }

    /** The map at block x, y, z (up in the sky first, if that high). */
    public static int mapAt(double x, double y, double z) {
        return HsWorld.mapAt(x, y, z);
    }

    public static HsMap map(int id) {
        return LOADED.computeIfAbsent(id, HsMap::load);
    }

    private static final java.util.Map<Integer, java.util.Set<Integer>> BURIED = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Whether a map's tree (its index-th thing, standing up and turning) is buried: where two maps are laid over each
     * other, both draw their forest; a tree of the lower one under another map's raised ground, next to a tree of that
     * map on it, isn't drawn nor stands (the trees on the way from the stump to the playground). Where two maps only
     * meet, their trees all stand (the CROPS' east edge by the WINDMILLS' raised ground).
     */
    public static boolean buried(int id, int index) {
        return BURIED.computeIfAbsent(id, Headspace::findBuried).contains(index);
    }

    private static java.util.Set<Integer> findBuried(int id) {
        java.util.Set<Integer> out = new java.util.HashSet<>();
        HsMap map = map(id);
        for (int i = 0; i < map.things.size(); i++) {
            HsMap.Thing t = map.things.get(i);
            if (t.style() != 0) {
                continue;
            }
            double[] p = standsAt(id, t);
            search:
            for (int n : HsWorld.neighbours(id)) {
                HsMap other = map(n);
                // (Only under the other map's ground: where it is laid over this one.)
                HsWorld.Placement on = HsWorld.placement(n);
                int ux = Mth.floor((p[0] - on.blockX(0)) / 2), uy = Mth.floor((p[2] - on.blockZ(0)) / 2);
                if (ux < 0 || uy < 0 || ux >= other.width || uy >= other.height || other.cell(ux, uy) == ' ') {
                    continue;
                }
                for (HsMap.Thing o : other.things) {
                    int otx = Mth.clamp(Math.floorDiv(o.left() + o.w() / 2, 32), 0, other.width - 1);
                    int oty = Mth.clamp(Math.floorDiv(o.planeZ(), 32), 0, other.height - 1);
                    // (Only for one that is drawn there: on its own map's tile.)
                    if (o.style() != 0 || !HsWorld.owns(n, otx, oty)) {
                        continue;
                    }
                    double[] q = standsAt(n, o);
                    if (q[1] > p[1] && Math.abs(q[0] - p[0]) < 2.4 && Math.abs(q[2] - p[2]) < 2.4) {
                        out.add(i);
                        break search;
                    }
                }
            }
        }
        return out;
    }

    /** Where a thing stands: block x, the ground's y, block z. */
    private static double[] standsAt(int id, HsMap.Thing t) {
        HsMap map = map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        int tx = Mth.clamp(Math.floorDiv(t.left() + t.w() / 2, 32), 0, map.width - 1), ty = Mth.clamp(Math.floorDiv(t.planeZ(), 32), 0, map.height - 1);
        return new double[]{at.blockX(0) + (t.left() + t.w() / 2.0) / 16, at.y() + 2 * map.level(tx, ty), at.blockZ(0) + t.planeZ() / 16.0};
    }

    /** Tile coordinates (fractional) of block position x, z on map id. */
    public static float tileX(int id, double x) {
        return (float) ((x - HsWorld.placement(id).blockX(0)) / 2);
    }

    public static float tileY(int id, double z) {
        return (float) ((z - HsWorld.placement(id).blockZ(0)) / 2);
    }

    /** OMORI's directions (2 down, 4 left, 6 right, 8 up) as yaw, and back. */
    public static float yaw(int dir) {
        return switch (dir) {
            case 4 -> 90;
            case 6 -> -90;
            case 8 -> 180;
            default -> 0;
        };
    }

    public static int facing(float yaw) {
        int quarter = Math.floorMod(Math.round(yaw / 90), 4);
        return switch (quarter) {
            case 1 -> 4;
            case 2 -> 8;
            case 3 -> 6;
            default -> 2;
        };
    }

    // ---------------------------------------------------------------- building

    /** The floor's y of the anchors of map id: under the floor, one level a map (see HeadspaceAnchorRenderer). */
    public static int anchorY(int id) {
        return -2 - slot(id);
    }

    /** The map whose anchors are at that y, or -1. */
    public static int anchorMap(int y) {
        int slot = -2 - y;
        return slot >= 0 && slot < MAPS.length ? MAPS[slot] : -1;
    }

    /**
     * Lays out a map's blocks where anything is missing or different (once a server run): on its own tiles only (where
     * maps meet, the other's are the other's), invisible walls round where no map goes on.
     */
    public static void ensure(ServerLevel level, int id) {
        // (Only in its own dimension: a BLACK SPACE sequence met by a Vast Forest map isn't laid out there.)
        if (levelOf(id) != level.dimension()) {
            return;
        }
        String key = level.dimension().location() + ":" + id;
        Laying laying = LAYING.remove(key);
        if (laying != null && BUILT.contains(key)) {
            // (Being laid a few columns a tick, ensureSoon: whoever asks here needs all of it now.)
            laying.finish();
            return;
        }
        if (!BUILT.add(key)) {
            return;
        }
        if (!ForestSegments.open(level.getServer(), id)) {
            // Not there yet: nothing of it laid out (what meets it walls it off; the client doesn't draw it).
            return;
        }
        ensureMap(level, id);
        laid(level, id);
    }

    /** What goes on a map once its blocks are there. */
    private static void laid(ServerLevel level, int id) {
        placeLadders(level, id);
        placeTallLadder(level, id);
        clearWhereItLay(level, id);
        // (PYREFLY FOREST's tracks going on north over the void.)
        GlitchBridge.place(level, id);
    }

    /**
     * What is left in a world already played of a map laid beside this one once (HsWorld.LAID_BEFORE): its floor, its walls
     * and the anchors it was drawn from, gone (but for what is this piece's now).
     */
    private static void clearWhereItLay(ServerLevel level, int id) {
        for (int[] was : HsWorld.LAID_BEFORE) {
            HsWorld.Placement old = HsWorld.laidBeside(id, was);
            if (old == null || level.dimension() != LEVEL) {
                continue;
            }
            HsMap gone = map(was[0]);
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int ty = -1; ty <= gone.height; ty++) {
                for (int tx = -1; tx <= gone.width; tx++) {
                    // (A tile of the map still there, or the walls it has next to it.)
                    int x = old.blockX(tx), z = old.blockZ(ty);
                    boolean taken = HsWorld.mapAt(x, z) >= 0 || nearOwner(x, z);
                    for (int dx = 0; dx < 2; dx++) {
                        for (int dz = 0; dz < 2; dz++) {
                            if (!taken) {
                                for (int y = 0; y <= WALL_HEIGHT + 2 * maxLevel(gone); y++) {
                                    pos.set(x + dx, y, z + dz);
                                    if (!level.getBlockState(pos).isAir()) {
                                        level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                                    }
                                }
                            }
                            pos.set(x + dx, anchorY(was[0]), z + dz);
                            if (!level.getBlockState(pos).isAir()) {
                                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            }
                        }
                    }
                }
            }
        }
    }

    /** Whether a map has a tile next to the tile at block (x, z). */
    private static boolean nearOwner(int x, int z) {
        for (int dx = -2; dx <= 2; dx += 2) {
            for (int dz = -2; dz <= 2; dz += 2) {
                if (HsWorld.mapAt(x + dx, z + dz) >= 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void ensureMap(ServerLevel level, int id) {
        Layout layout = layout(level, id);
        for (int column = 0; column < layout.columns(); column++) {
            layout.place(level, column);
        }
    }

    private static Layout layout(ServerLevel level, int id) {
        // (The way to BASIL's house without its picnic, once that is gone: BasilStage.)
        HsMap map = BasilStage.noPicnic(id, BasilStage.kept()) ? BasilStage.look(id, BasilStage.kept()) : map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        BlockState floor = HeadspaceBlocks.FLOOR.get().defaultBlockState(), wall = HeadspaceBlocks.WALL.get().defaultBlockState();
        boolean[] mine = new boolean[(map.width + 2) * (map.height + 2)];
        int highest = 2 * maxLevel(map);
        for (int ty = -1; ty <= map.height; ty++) {
            for (int tx = -1; tx <= map.width; tx++) {
                boolean own = tx >= 0 && ty >= 0 && tx < map.width && ty < map.height && HsWorld.owns(id, tx, ty);
                // (Another map's not there yet, ForestSegments: walled as where none goes on.)
                boolean edge = !own && !openOwned(level, id, tx, ty) && nextToOwn(id, map, tx, ty) && !ladderTop(id, tx, ty)
                        && !GlitchBridge.opens(id, tx, ty) && !HandStairs.opens(id, tx, ty);
                if (!own && !edge) {
                    continue;
                }
                mine[(ty + 1) * (map.width + 2) + tx + 1] = true;
                // Trees and things at the forest's edge stop players at their trunks, not a whole tile; but not where
                // the ground beside it is higher (a deck's or a terrace's edge): a drop, walled.
                boolean solid = asDrawn(id) ? edge || blockedWay(level, map, tx, ty) || beyond(map, tx, ty)
                        : edge || blockedWay(level, map, tx, ty) || map.solid(tx, ty) && !underStop(map, tx, ty)
                        && (!trunksOnly(map, tx, ty) || own && highestBeside(id, map, tx, ty) > 2 * map.level(tx, ty));
                // Raised ground: floor up to its height (stairs: half steps up to it, going north).
                int ground = own ? 2 * map.level(tx, ty) : 0;
                boolean stairs = own && map.kind(tx, ty) == 'r' && ground > 0;
                for (int dx = 0; dx < 2; dx++) {
                    for (int dz = 0; dz < 2; dz++) {
                        int x = at.blockX(tx) + dx, z = at.blockZ(ty) + dz;
                        if (own) {
                            int top = stairs ? ground - 2 : ground;
                            for (int y = 0; y <= top; y++) {
                                // (Decks: the ground, and their slab, open between.)
                                if (!map.hollow || y == 0 || y >= top - 1) {
                                    blocks.put(new BlockPos(x, y, z), floor);
                                }
                            }
                            // A cave's roof: its top's last two blocks (walked under).
                            for (int y = 2 * map.roof(tx, ty) - 1; map.roof(tx, ty) > 0 && y <= 2 * map.roof(tx, ty); y++) {
                                blocks.put(new BlockPos(x, y, z), floor);
                            }
                            if (stairs) {
                                if (dz == 0) {
                                    blocks.put(new BlockPos(x, ground - 1, z), floor);
                                }
                                blocks.put(new BlockPos(x, dz == 0 ? ground : ground - 1, z), HeadspaceBlocks.STEP.get().defaultBlockState());
                            }
                            if (dz == 0 && map.ladderUp(tx, ty)) {
                                // A deck's ladder on its north side, climbed straight up to the deck over it.
                                for (int y = ground + 1; y <= 2 * map.level(tx, ty - 1); y++) {
                                    blocks.put(new BlockPos(x, y, z), HeadspaceBlocks.LADDER.get().defaultBlockState());
                                }
                            }
                        }
                        if (solid) {
                            // (Up over the highest ground walked beside it: nobody walks off a deck or a terrace.)
                            int beside = edge ? highest : Math.max(0, highestBeside(id, map, tx, ty) - ground);
                            for (int y = ground + 1; y <= ground + beside + WALL_HEIGHT; y++) {
                                blocks.put(new BlockPos(x, y, z), wall);
                            }
                        }
                    }
                }
            }
        }
        // A map built as a model (HsBuilt): what of it is solid that its tiles cannot say (a stoop, the walls round a
        // ladder), shaped as built (builtShape), wherever nothing of the tiles' is; its ladders, climbed.
        // (BASIL's house: as it is at its stage, BasilStage.)
        HsBuilt model = HsBuilt.of(BasilStage.model(id));
        if (model != null) {
            for (float[] b : model.solids) {
                for (int x = Mth.floor(b[0]); x < b[3] - 1e-4; x++) {
                    for (int y = Mth.floor(b[1]); y < b[4] - 1e-4; y++) {
                        for (int z = Mth.floor(b[2]); z < b[5] - 1e-4; z++) {
                            if (Math.min(b[3], x + 1) - Math.max(b[0], x) < 1e-4 || Math.min(b[4], y + 1) - Math.max(b[1], y) < 1e-4
                                    || Math.min(b[5], z + 1) - Math.max(b[2], z) < 1e-4) {
                                continue;
                            }
                            blocks.putIfAbsent(new BlockPos(at.blockX(0) + x, y, at.blockZ(0) + z), HeadspaceBlocks.BUILT.get().defaultBlockState());
                        }
                    }
                }
            }
            for (float[] b : model.ladders) {
                for (int x = Mth.floor(b[0]); x < b[3] - 1e-4; x++) {
                    for (int y = Mth.floor(b[1]); y < b[4] - 1e-4; y++) {
                        for (int z = Mth.floor(b[2]); z < b[5] - 1e-4; z++) {
                            blocks.put(new BlockPos(at.blockX(0) + x, y, at.blockZ(0) + z), HeadspaceBlocks.LADDER.get().defaultBlockState());
                        }
                    }
                }
            }
        }
        // The trunks (and things' feet): boxes round where they stand.
        for (int index = 0; index < map.things.size(); index++) {
            HsMap.Thing thing = map.things.get(index);
            if (thing.decor() || thing.sky() || map.built || map.gone(index)) {
                // Grass and flowers: walked through; clouds: up in the sky. A built map's things: in nobody's way (what is,
                // is its solid tiles and its model's solids).
                continue;
            }
            int tileX = Mth.clamp(Math.floorDiv(thing.left() + thing.w() / 2, 32), 0, map.width - 1);
            int tileY = Mth.clamp(Math.floorDiv(thing.planeZ(), 32), 0, map.height - 1);
            if (thing.bench() && HsWorld.owns(id, tileX, tileY)) {
                // Its seat, sat on (its picture's lower half lies flat 0.55 up, north of where it stands).
                double cx = at.blockX(0) + (thing.left() + thing.w() / 2.0) / 16, w = thing.w() / 16.0;
                double depth = (thing.h() - thing.h() / 2 - 3) / 16.0, cz = at.blockZ(0) + thing.planeZ() / 16.0 - depth / 2;
                for (int x = Mth.floor(cx - w / 2 + 0.25); x <= Mth.floor(cx + w / 2 - 0.25); x++) {
                    blocks.put(new BlockPos(x, 2 * map.level(tileX, tileY) + 1, Mth.floor(cz)), HeadspaceBlocks.BENCH.get().defaultBlockState());
                }
                continue;
            }
            if (buried(id, index) || !HsWorld.owns(id, tileX, tileY) || !asDrawn(id) && !house(id, thing) && !houseStep(id, thing) && (inWay(map, tileX, tileY)
                    || map.solid(tileX, tileY) && !trunksOnly(map, tileX, tileY))) {
                continue;
            }
            if (thing.stage() && HsWorld.owns(id, tileX, tileY)) {
                // Its planks half a block up, where its picture (laid flat) is drawn: a block wherever most of it is.
                boolean[] pic = thingMask(id, thing);
                double left = at.blockX(0) + thing.left() / 16.0, front = at.blockZ(0) + thing.planeZ() / 16.0 + 6 / 16.0;
                int y = 2 * map.level(tileX, tileY) + 1;
                for (int bx = Mth.floor(left); bx < left + thing.w() / 16.0; bx++) {
                    for (int bz = Mth.floor(front - thing.h() / 16.0); bz < front; bz++) {
                        int filled = 0, all = 0;
                        for (int sx = 0; sx < 16; sx++) for (int sz = 0; sz < 16; sz++) {
                            int px = (int) Math.floor((bx + (sx + 0.5) / 16 - left) * 16);
                            // (Its picture's top row lies furthest north, its bottom at its front.)
                            int py = thing.h() - 1 - (int) Math.floor((front - (bz + (sz + 0.5) / 16)) * 16);
                            if (px < 0 || py < 0 || px >= thing.w() || py >= thing.h()) continue;
                            all++;
                            if (pic[py * thing.w() + px]) filled++;
                        }
                        if (all > 0 && filled * 2 > 256) {
                            blocks.put(new BlockPos(bx, y, bz), HeadspaceBlocks.STAGE.get().defaultBlockState());
                        }
                    }
                }
                continue;
            }
            if (thing.sign()) {
                // Read where it is drawn (OMORI's event: a message): blocks all along its picture (signShape: what of
                // each is pointed at, its post walked into).
                int sz = Mth.floor(at.blockZ(0) + thing.planeZ() / 16.0);
                int sx0 = Mth.floor(at.blockX(0) + thing.left() / 16.0), sx1 = Mth.ceil(at.blockX(0) + (thing.left() + thing.w()) / 16.0);
                for (int sx = sx0; sx < sx1; sx++) {
                    for (int y = 2 * map.level(tileX, tileY) + 1; y <= 2 * map.level(tileX, tileY) + 3; y++) {
                        blocks.put(new BlockPos(sx, y, sz), HeadspaceBlocks.SIGN.get().defaultBlockState());
                    }
                }
                continue;
            }
            if (built(id, thing)) {
                // The playground's frames, the station by it: blocks wherever they are built, shaped as built (frameShape:
                // what is seen is what is walked into); the slide gone up and down where it is used (SlideRide), the
                // station's bench sat on (stopSeat).
                double cx = at.blockX(0) + (thing.left() + thing.w() / 2.0) / 16, cz = at.blockZ(0) + thing.planeZ() / 16.0;
                int y0 = 1 + 2 * map.level(tileX, tileY);
                for (float[] b : builtBoxes(id, thing)) {
                    for (int x = Mth.floor(cx + b[0]); x < cx + b[3]; x++) {
                        for (int y = Mth.floor(y0 + b[1]); y < y0 + b[4]; y++) {
                            for (int z = Mth.floor(cz + b[2]); z < cz + b[5]; z++) {
                                BlockPos p = new BlockPos(x, y, z);
                                BlockState there = blocks.get(p);
                                if (there == null || there.is(HeadspaceBlocks.TRUNK.get())) {
                                    blocks.put(p, HeadspaceBlocks.FRAME.get().defaultBlockState());
                                }
                            }
                        }
                    }
                }
                continue;
            }
            if (thing.lies()) {
                continue;
            }
            if (thing.fence() || thing.picket() || thing.paling()) {
                frame(blocks, map, thing, at.blockX(0) + (thing.left() + thing.w() / 2.0) / 16, 1 + 2 * map.level(tileX, tileY),
                        at.blockZ(0) + thing.planeZ() / 16.0);
                continue;
            }
            double cx = at.blockX(0) + (thing.left() + thing.w() / 2.0) / 16, cz = at.blockZ(0) + thing.planeZ() / 16.0;
            double half = asDrawn(id) ? footHalf(id, thing) : thing.trunk() / 16.0;
            if (half <= 0) {
                // (A flower, a stone: walked over.)
                continue;
            }
            // Its trunk's square round where it stands; the lemonade stand's, its counter as drawn (its width, from its
            // front back: nothing in front of it, nor behind, where "Mari?" serves from: MariShop).
            double west = cx - half, east = cx + half, north = cz - half, south = cz + half;
            if (thing.stand()) {
                west = cx - thing.w() / 32.0;
                east = cx + thing.w() / 32.0;
                north = cz - HsMap.STAND_DEPTH;
                south = cz;
            }
            // (On what is built on its tile: the trees on the mound before the OLD SHOE stand up its hill.)
            int ground = 2 * map.level(tileX, tileY) + Mth.ceil(map.raised(tileX, tileY));
            for (int x = Mth.floor(west); x < east; x++) {
                for (int z = Mth.floor(north); z < south; z++) {
                    // Only on OMORI's solid tiles (a tree drawn over a path's edge doesn't stand in the path).
                    int btx = Math.floorDiv(x - at.blockX(0), 2), bty = Math.floorDiv(z - at.blockZ(0), 2);
                    if (!asDrawn(id) && !map.solid(btx, bty) && map.cell(tileX, tileY) != 'o') {
                        continue;
                    }
                    int x0 = (int) Math.floor((Math.max(west, x) - x) * 4), x1 = (int) Math.ceil((Math.min(east, x + 1) - x) * 4);
                    int z0 = (int) Math.floor((Math.max(north, z) - z) * 4), z1 = (int) Math.ceil((Math.min(south, z + 1) - z) * 4);
                    for (int y = ground + 1; y <= ground + (asDrawn(id) ? Math.min(WALL_HEIGHT, Mth.ceil(thing.h() / 16.0)) : WALL_HEIGHT); y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        BlockState there = blocks.get(p);
                        if (there != null && !there.is(HeadspaceBlocks.TRUNK.get())) {
                            continue;
                        }
                        if (there != null) {
                            x0 = Math.min(x0, there.getValue(HsTrunkBlock.X0));
                            x1 = Math.max(x1, there.getValue(HsTrunkBlock.X1));
                            z0 = Math.min(z0, there.getValue(HsTrunkBlock.Z0));
                            z1 = Math.max(z1, there.getValue(HsTrunkBlock.Z1));
                        }
                        blocks.put(p, HeadspaceBlocks.TRUNK.get().box(Math.min(3, x0), Math.min(3, z0), x1, z1));
                    }
                }
            }
        }
        // Where each part of the map is drawn from.
        for (int cy = 0; cy < map.height; cy += CHUNK) {
            for (int cx = 0; cx < map.width; cx += CHUNK) {
                blocks.put(new BlockPos(at.blockX(cx), anchorY(id), at.blockZ(cy)), HeadspaceBlocks.ANCHOR.get().defaultBlockState());
            }
        }
        // The sides that can't be crossed.
        for (int[] edge : map.edges) {
            int tx = edge[0], ty = edge[1], mask = edge[2];
            if (map.solid(tx, ty) || !HsWorld.owns(id, tx, ty)) {
                continue;
            }
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    int sides = mask & ((dz == 0 ? 1 : 4) | (dx == 0 ? 8 : 2));
                    if (sides != 0) {
                        BlockPos edgeAt = new BlockPos(at.blockX(tx) + dx, 1 + 2 * map.level(tx, ty), at.blockZ(ty) + dz);
                        // (Not over a stage's planks: they are its edge; nor a ladder's foot; nor what a built map has there.)
                        if (!(blocks.get(edgeAt) instanceof BlockState s && (s.is(HeadspaceBlocks.STAGE.get()) || s.is(HeadspaceBlocks.LADDER.get())
                                || s.is(HeadspaceBlocks.BUILT.get())))) {
                            blocks.put(edgeAt, HeadspaceBlocks.EDGE.get().withSides(sides));
                        }
                    }
                }
            }
        }
        com.omori.omorimod.blackspace.BlackSpaceSequence sequence = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(id);
        for (var event : sequence == null ? java.util.List.<com.omori.omorimod.blackspace.BlackSpaceSequence.Event>of() : sequence.events()) {
            if (map.later(event.x(), event.y())) {
                // (What only comes later in OMORI's story: not there.)
                continue;
            }
            if (map.onWall(event.x(), event.y())) {
                // On a wall OMORI climbs (not ground): what says something is used where it is on the wall, its cell's two
                // blocks, just before the wall (BlackSpace.talk tells it by how high it is).
                if (event.talks() && event.trigger() == 0) {
                    for (int dx = 0; dx < 2; dx++) for (int dy = 0; dy < 2; dy++) {
                        blocks.put(new BlockPos(at.blockX(event.x()) + dx, 1 + map.wallBase(event.y()) + dy, at.blockZ(0) + map.wallZ()),
                                HeadspaceBlocks.TALK_WALL.get().defaultBlockState());
                    }
                }
                continue;
            }
            if (!HsWorld.owns(id, event.x(), event.y())) {
                continue;
            }
            // (On what is built on its tile: the stoop before the church's doors.)
            int ground = 2 * map.level(event.x(), event.y()) + Mth.ceil(map.raised(event.x(), event.y()));
            double cx = at.blockX(event.x()) + 1, cz = at.blockZ(event.y()) + 1;
            if (asDrawn(id)) {
                // Walked into as it is drawn, and no other way: what stands there says its words itself (thingEvent); the
                // rest (an object OMORI puts there, a picture on the ground) used where it is seen (talkShape), in nobody's way.
                if (event.talks() && event.trigger() == 0 && thingOf(id, event) < 0) {
                    for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int y = ground + 1; y <= ground + 2; y++) {
                        blocks.putIfAbsent(new BlockPos(at.blockX(event.x()) + dx, y, at.blockZ(event.y()) + dz), HeadspaceBlocks.TALK.get().defaultBlockState());
                    }
                }
            } else if (id == NEIGHBORHOOD && doorEvent(event)) {
                // (Used on the house's door itself: houseEvent.)
            } else if (com.omori.omorimod.blackspace.BlackSpace.metByComingNear(map, event)) {
                // (Nothing to use: it is met by coming up to it. The FLOWER CROWN before the church's doors, whose blocks
                // were in the way of the doors behind it.)
            } else if (event.talks() && event.trigger() == 0) {
                // What says something: used where it stands (its tile's blocks, two high); walked through, but in a wall
                // or someone standing there.
                // (In a built map, not what is gone once used: its blocks could not go with it. The FLOWER CROWN.)
                boolean inWay = map.solid(event.x(), event.y()) || event.solid() && event.sprite() != null && !(map.built && event.goesOnceUsed());
                // (Where OMORI draws it, if off its tile: the crown, before the middle of the doors.)
                float[] shift = map.shift(event.x(), event.y());
                int sx = shift == null ? 0 : Math.round(shift[0]), sz = shift == null ? 0 : Math.round(shift[1]);
                BlockState talk = (inWay ?HeadspaceBlocks.TALK_WALL : HeadspaceBlocks.TALK).get().defaultBlockState();
                // (A built map's door: as wide as its way in is, OMORI's hitbox; and as tall as it is drawn.)
                int last = event.x(), tall = map.usedTall(event.x(), event.y());
                for (HsMap.Transfer t : map.built ? map.transfers : java.util.List.<HsMap.Transfer>of()) {
                    if (t.x0() == event.x() && t.y0() == event.y() && t.y1() == t.y0()) {
                        last = Math.max(last, t.x1());
                    }
                }
                for (int tx = event.x(); tx <= last; tx++) for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int y = ground + 1; y <= ground + tall; y++) {
                    blocks.put(new BlockPos(at.blockX(tx) + dx + sx, y, at.blockZ(event.y()) + dz + sz), talk);
                }
            } else if (event.solid() && event.sprite() != null && !map.solid(event.x(), event.y())) {
                // Someone standing there: in the way, as a tree's trunk.
                box(blocks, cx - 0.4, ground + 1, cz - 0.4, cx + 0.4, ground + 3, cz + 0.4);
            }
        }
        for (HsMap.Transfer t : map.built ? map.transfers : java.util.List.<HsMap.Transfer>of()) {
            // A built map's way between a sequence and the place inside it, with nothing of OMORI's on it to use (the CHURCH
            // OF SOMETHING's doors out): used where it is, as tall as its doors (the user, 2026-12-20: "para salir
            // simplemente hacer click derecho a la entrada o tocar el cuerpo del personaje servira"). Walked into, as before.
            if (!com.omori.omorimod.blackspace.BlackSpaceSequence.linked(id, t.map()) || t.y0() != t.y1()) {
                continue;
            }
            if (sequence != null && sequence.talkerAt(t.x0(), t.y0()) != null) {
                continue;
            }
            int ground = 2 * map.level(t.x0(), t.y0()) + Mth.ceil(map.raised(t.x0(), t.y0())), tall = map.usedTall(t.x0(), t.y0());
            // (In its wall: a wall still, used.)
            for (int tx = t.x0(); tx <= t.x1(); tx++) for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int y = ground + 1; y <= ground + tall; y++) {
                blocks.put(new BlockPos(at.blockX(tx) + dx, y, at.blockZ(t.y0()) + dz), HeadspaceBlocks.TALK_WALL.get().defaultBlockState());
            }
        }
        for (int[] rest : map.rests) {
            // A picnic rested at (SNOWY HILL's basket): used on its tile, two blocks up.
            int ground = 2 * map.level(rest[0], rest[1]);
            for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) for (int y = ground + 1; y <= ground + 2; y++) {
                blocks.put(new BlockPos(at.blockX(rest[0]) + dx, y, at.blockZ(rest[1]) + dz), HeadspaceBlocks.TALK.get().defaultBlockState());
            }
        }
        for (int[] p : PICNICS) {
            if (p[0] != id || BasilStage.noPicnic(id, BasilStage.kept())) continue;
            // The picnic's food is used by its sparkles (OMORI's event there): two blocks, up through them.
            for (int y = 1; y <= 2; y++) {
                blocks.put(new BlockPos(at.blockX(p[3]) + 1, 2 * map.level(p[3], p[4]) + y, at.blockZ(p[4]) + 1),
                        HeadspaceBlocks.PICNIC.get().defaultBlockState());
            }
        }
        if (id == PLAYGROUND) {
            // The MAILBOX (event 24): solid, and used (its shop); until "Mari?" takes it (MariShop).
            for (int dx = 0; dx < 2 && !MariShop.mailboxTaken(level.getServer()); dx++) for (int dz = 0; dz < 2; dz++) for (int y = 1; y <= 2; y++) {
                blocks.put(new BlockPos(at.blockX(MAILBOX_X) + dx, 2 * map.level(MAILBOX_X, MAILBOX_Y) + y, at.blockZ(MAILBOX_Y) + dz),
                        HeadspaceBlocks.MAILBOX.get().defaultBlockState());
            }
            // The RECYCLING MACHINE by the hopscotch: solid, used (its list), drawn from its block.
            com.omori.omorimod.recycle.RecycleMachine.place(blocks, level.getServer());
            // The way out (ForestStory), once it came.
            ForestStory.place(blocks, level.getServer());
        }
        if (id == Kite.MAP) {
            // KITE KID's kite, lying there (for the OMORIs that haven't taken it).
            Kite.place(blocks, at, map);
        }
        if (id == EmotionChart.MAP) {
            // The EMOTION CHART, lying on the way to the crops (for the OMORIs that haven't taken it).
            EmotionChart.place(blocks, at, map);
        }
        if (id == FoggyPier.MAP) {
            // The pier's walkways that come and go (each player's).
            FoggyPier.place(blocks, at, map);
        }
        if (id == HandStairs.MAP) {
            // The way down off the stage and the way on from its hall's far end (each player's).
            HandStairs.place(blocks, at);
        }
        if (id == WEB_MAP) {
            // The spider web on the way to the LOST FOREST: nobody gets past it (but OMORI, not afraid, cuts it).
            for (BlockPos p : webBlocks(false)) {
                blocks.put(p, HeadspaceBlocks.WEB.get().defaultBlockState());
            }
        }
        if (id == PLAYGROUND) {
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    for (int y = 1; y <= 2; y++) {
                        blocks.put(new BlockPos(at.blockX(MIRROR_X) + dx, y, at.blockZ(MIRROR_Y) + dz), HeadspaceBlocks.MIRROR.get().defaultBlockState());
                    }
                }
            }
        }
        // Its WATERMELONS (not smashed yet).
        com.omori.omorimod.melon.ForestMelons.place(blocks, level.getServer(), id);
        // ABBI's pools there, one of her TENTACLES in each (what it brings once she is forgiven: abyss/AbbiPools).
        com.omori.omorimod.abyss.AbbiPools.place(blocks, id, at, map);
        // How high it is laid out: over its highest ground, and whatever a built map has higher (a ladder up a wall, what
        // is used up there); a built map also clears what stood there before it was built this way (SNOWY HILL's old
        // terraces, in a world that had them).
        int top = WALL_HEIGHT + highest;
        if (map.built && id != HandStairs.MAP) {
            // (But the RECITAL STAGE's: nothing ever stood in its long hall.)
            top = Math.max(top, BUILT_CLEARS);
        }
        if (map.built || HsBuilt.of(id) != null || id == NEIGHBORHOOD) {
            // (A model's solids reach where no tile's blocks do: the mound's crest, the cave's dome; and the houses' roofs.)
            for (BlockPos p : blocks.keySet()) {
                top = Math.max(top, p.getY());
            }
        }
        return new Layout(id, map, at, blocks, mine, top);
    }

    /**
     * A map's blocks worked out: placed a column of it at a time (a tile's 2x2 blocks, and its anchor if it has one);
     * column (ty + 1) * (width + 2) + tx + 1, from the walls round it (tx or ty -1) on.
     */
    private record Layout(int id, HsMap map, HsWorld.Placement at, Map<BlockPos, BlockState> blocks, boolean[] mine, int top) {

        int columns() {
            return mine.length;
        }

        void place(ServerLevel level, int column) {
            int tx = column % (map.width + 2) - 1, ty = column / (map.width + 2) - 1;
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            boolean tile = mine[column];
            for (int dx = 0; dx < 2; dx++) {
                for (int dz = 0; dz < 2; dz++) {
                    int x = at.blockX(tx) + dx, z = at.blockZ(ty) + dz;
                    for (int y = 0; tile && y <= top; y++) {
                        // (Laid out from the ground's 0; a map in the sky, at.y higher.)
                        pos.set(x, y, z);
                        BlockState wanted = blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
                        pos.set(x, y + at.y(), z);
                        if (!level.getBlockState(pos).equals(wanted)) {
                            level.setBlock(pos.immutable(), wanted, Block.UPDATE_CLIENTS);
                        }
                    }
                    // The anchors' own level (nobody else's).
                    pos.set(x, anchorY(id), z);
                    BlockState anchor = blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
                    if (!level.getBlockState(pos).equals(anchor)) {
                        level.setBlock(pos.immutable(), anchor, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }

        /** How far (blocks, on the ground) a column is from (x, z): one with an anchor, the part of the map drawn from it. */
        double distance(int column, double x, double z) {
            int tx = column % (map.width + 2) - 1, ty = column / (map.width + 2) - 1;
            boolean anchor = tx >= 0 && ty >= 0 && tx < map.width && ty < map.height && tx % CHUNK == 0 && ty % CHUNK == 0;
            int size = anchor ? 2 * CHUNK : 2;
            return away(x, z, at.blockX(tx), at.blockZ(ty), at.blockX(tx) + size, at.blockZ(ty) + size);
        }
    }

    /** How far (x, z) is from a rectangle of the ground, blocks. */
    private static double away(double x, double z, double x0, double z0, double x1, double z1) {
        double dx = Math.max(0, Math.max(x0 - x, x - x1)), dz = Math.max(0, Math.max(z0 - z, z - z1));
        return Math.sqrt(dx * dx + dz * dz);
    }

    // ---------------------------------------------------------------- laid out a bit at a time

    /** How far round a player the Vast Forest is laid at once, blocks; the rest, this long a tick (nanoseconds). */
    private static final double LAID_NEAR = 32;
    private static final long LAY_NANOS = 6_000_000;

    /** The maps being laid, by BUILT's key, in the order they were first needed. */
    private static final Map<String, Laying> LAYING = new java.util.LinkedHashMap<>();

    private static final class Laying {
        final ServerLevel level;
        final int id;
        /** Where it was first needed: the nearest of it laid first. */
        final double x, z;
        Layout layout;
        int[] order;
        boolean[] done;
        int next, left;

        Laying(ServerLevel level, int id, double x, double z) {
            this.level = level;
            this.id = id;
            this.x = x;
            this.z = z;
        }

        void work() {
            if (layout != null) return;
            layout = layout(level, id);
            double[] far = new double[layout.columns()];
            Integer[] sorted = new Integer[far.length];
            for (int i = 0; i < far.length; i++) {
                far[i] = layout.distance(i, x, z);
                sorted[i] = i;
            }
            java.util.Arrays.sort(sorted, java.util.Comparator.comparingDouble(i -> far[i]));
            order = java.util.Arrays.stream(sorted).mapToInt(Integer::intValue).toArray();
            done = new boolean[far.length];
            left = far.length;
        }

        void place(int column) {
            if (done[column]) return;
            done[column] = true;
            left--;
            layout.place(level, column);
        }

        /** Whether any of the map is within LAID_NEAR of (x, z). */
        boolean near(double px, double pz) {
            HsMap map = map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            return away(px, pz, at.blockX(-1), at.blockZ(-1), at.blockX(map.width) + 2, at.blockZ(map.height) + 2) <= LAID_NEAR;
        }

        void placeNear(double px, double pz) {
            work();
            for (int i = 0; i < layout.columns(); i++) {
                if (!done[i] && layout.distance(i, px, pz) <= LAID_NEAR) place(i);
            }
        }

        /** All that is left, and what goes on it. */
        void finish() {
            work();
            while (next < order.length) place(order[next++]);
            laid(level, id);
        }
    }

    /**
     * The Vast Forest as a player needs it (walked into, or about): what is near (x, z) laid now, the rest a few
     * columns a tick, the nearest first (all of it at once froze the game, the user 2026-12-26). Elsewhere, as
     * {@link #ensure}.
     */
    public static void ensureSoon(ServerLevel level, int id, double x, double z) {
        if (level.dimension() != LEVEL || levelOf(id) != LEVEL) {
            ensure(level, id);
            return;
        }
        String key = level.dimension().location() + ":" + id;
        Laying laying = LAYING.get(key);
        if (laying == null) {
            if (!BUILT.add(key) || !ForestSegments.open(level.getServer(), id)) return;
            laying = new Laying(level, id, x, z);
            LAYING.put(key, laying);
        }
        if (laying.near(x, z)) {
            laying.placeNear(x, z);
            if (laying.left == 0) {
                LAYING.remove(key);
                laying.finish();
            }
        }
    }

    /** For tests: how many maps are still being laid. */
    public static int laying() {
        return LAYING.size();
    }

    @SubscribeEvent
    public static void onLayingTick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) {
        long until = System.nanoTime() + LAY_NANOS;
        while (!LAYING.isEmpty() && System.nanoTime() < until) {
            var first = LAYING.entrySet().iterator().next();
            Laying laying = first.getValue();
            laying.work();
            while (laying.next < laying.order.length && System.nanoTime() < until) {
                laying.place(laying.order[laying.next++]);
            }
            if (laying.next >= laying.order.length) {
                LAYING.remove(first.getKey());
                laying.finish();
            }
        }
    }

    /** A map built as a model is laid out (and what was there before, cleared) at least this high over its own height. */
    private static final int BUILT_CLEARS = 84;

    /** Each block's shape where a built map's solids are (by block, packed BlockPos), built at first need. */
    private static volatile Map<Long, net.minecraft.world.phys.shapes.VoxelShape> builtShapes;
    /** The same of BASIL's house at each of its stages (BasilStage). */
    @SuppressWarnings("unchecked")
    private static final Map<Long, net.minecraft.world.phys.shapes.VoxelShape>[] HOUSE_SHAPES = new Map[3];

    /**
     * A built map's solid's block's shape (HeadspaceBlocks.BUILT): the parts of its model's solids there (HsBuilt.solids),
     * cut to the block; empty if none. The same for the client as for the server: both read it from the model
     * (BASIL's house's, from that of the stage it is at on that side: BasilStage).
     */
    public static net.minecraft.world.phys.shapes.VoxelShape builtShape(BlockPos pos, int stage) {
        Map<Long, net.minecraft.world.phys.shapes.VoxelShape> shapes = builtShapes;
        if (shapes == null) {
            Map<String, Integer> models = new java.util.LinkedHashMap<>();
            for (int id : MAPS) {
                if (id != BasilStage.HOUSE) models.put(Integer.toString(id), id);
            }
            builtShapes = shapes = shapesOf(models);
        }
        var shape = shapes.get(pos.asLong());
        if (shape != null) {
            return shape;
        }
        if (HOUSE_SHAPES[stage] == null) {
            HOUSE_SHAPES[stage] = shapesOf(Map.of(BasilStage.houseKey(stage), BasilStage.HOUSE));
        }
        return HOUSE_SHAPES[stage].getOrDefault(pos.asLong(), net.minecraft.world.phys.shapes.Shapes.empty());
    }

    /** The shapes, block by block, of these models' solids (their files' names, their maps). */
    private static Map<Long, net.minecraft.world.phys.shapes.VoxelShape> shapesOf(Map<String, Integer> models) {
        Map<Long, java.util.List<net.minecraft.world.phys.shapes.VoxelShape>> pieces = new HashMap<>();
        for (Map.Entry<String, Integer> each : models.entrySet()) {
            HsBuilt model = HsBuilt.of(each.getKey());
            if (model == null) continue;
            HsWorld.Placement at = HsWorld.placement(each.getValue());
            for (float[] b : model.solids) {
                double x0 = at.blockX(0) + b[0], y0 = at.y() + b[1], z0 = at.blockZ(0) + b[2];
                double x1 = at.blockX(0) + b[3], y1 = at.y() + b[4], z1 = at.blockZ(0) + b[5];
                for (int x = Mth.floor(x0); x < x1; x++) {
                    for (int y = Mth.floor(y0); y < y1; y++) {
                        for (int z = Mth.floor(z0); z < z1; z++) {
                            double a0 = Math.max(0, x0 - x), a1 = Math.min(1, x1 - x), b0 = Math.max(0, y0 - y), b1 = Math.min(1, y1 - y);
                            double c0 = Math.max(0, z0 - z), c1 = Math.min(1, z1 - z);
                            if (a1 - a0 < 1e-4 || b1 - b0 < 1e-4 || c1 - c0 < 1e-4) continue;
                            pieces.computeIfAbsent(BlockPos.asLong(x, y, z), k -> new java.util.ArrayList<>())
                                    .add(net.minecraft.world.phys.shapes.Shapes.box(a0, b0, c0, a1, b1, c1));
                        }
                    }
                }
            }
        }
        Map<Long, net.minecraft.world.phys.shapes.VoxelShape> built = new HashMap<>();
        pieces.forEach((key, list) -> {
            net.minecraft.world.phys.shapes.VoxelShape shape = net.minecraft.world.phys.shapes.Shapes.empty();
            for (var piece : list) {
                shape = net.minecraft.world.phys.shapes.Shapes.joinUnoptimized(shape, piece, net.minecraft.world.phys.shapes.BooleanOp.OR);
            }
            built.put(key, shape.optimize());
        });
        return built;
    }

    /** The highest ground walked on round that tile (its eight neighbours of this map's, not solid), in blocks; or 0. */
    private static int highestBeside(int id, HsMap map, int tx, int ty) {
        int high = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int nx = tx + dx, ny = ty + dy;
                if ((dx != 0 || dy != 0) && nx >= 0 && ny >= 0 && nx < map.width && ny < map.height && HsWorld.owns(id, nx, ny)
                        && !map.solid(nx, ny)) {
                    high = Math.max(high, 2 * map.level(nx, ny));
                }
            }
        }
        return high;
    }

    /** The map's highest ground, in tiles. */
    private static int maxLevel(HsMap map) {
        int max = 0;
        for (int y = 0; y < map.height; y++) {
            for (int x = 0; x < map.width; x++) {
                max = Math.max(max, map.level(x, y));
            }
        }
        return max;
    }

    private static boolean nextToOwn(int id, HsMap map, int tx, int ty) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = tx + dx, y = ty + dy;
                if (x >= 0 && y >= 0 && x < map.width && y < map.height && HsWorld.owns(id, x, y)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Fences stop players where they are (as HeadspaceAnchorRenderer builds them): a picket fence's pieces and rails, a
     * crop plot's fence round it but its gate. (The playground's frames: PlaygroundFrames, frameShape.)
     */
    private static void frame(Map<BlockPos, BlockState> blocks, HsMap map, HsMap.Thing thing, double cx, int y, double cz) {
        if (thing.picket()) {
            // Its middle, and a rail toward each fence piece round it.
            int tx = (thing.left() + 1) / 32, ty = thing.top() / 32;
            box(blocks, cx - 0.12, y, cz - 0.12, cx + 0.12, y + 1.5, cz + 0.12);
            for (HsMap.Thing o : map.things) {
                if (!o.picket()) continue;
                int dx = (o.left() + 1) / 32 - tx, dz = o.top() / 32 - ty;
                if (Math.abs(dx) + Math.abs(dz) != 1) continue;
                box(blocks, cx + Math.min(0, dx) - 0.12, y, cz + Math.min(0, dz) - 0.12, cx + Math.max(0, dx) + 0.12, y + 1.5,
                        cz + Math.max(0, dz) + 0.12);
            }
            return;
        }
        if (thing.paling()) {
            // As wide as it is drawn, as thick as it is built.
            double half = thing.w() / 32.0, deep = 0.125;
            box(blocks, cx - half, y, cz - deep, cx + half, y + 1.5, cz + deep);
            return;
        }
        if (thing.fence()) {
            double w = thing.w() / 16.0, left = -w / 2, top = (14 - thing.h() / 2.0) / 16, bottom = (172 - thing.h() / 2.0) / 16;
            if (thing.turned()) {
                // Its gate at the top.
                double full = bottom;
                bottom = top;
                top = full;
            }
            double lx = left + 0.5, rx = left + w - 0.5;
            double[][] runs = {{lx, top, rx, top}, {lx, top, lx, bottom}, {rx, top, rx, bottom},
                    {lx, bottom, lx + HsMap.GATE_SIDE, bottom}, {rx - HsMap.GATE_SIDE, bottom, rx, bottom}};
            for (double[] r : runs) {
                box(blocks, cx + Math.min(r[0], r[2]) - 0.1, y, cz + Math.min(r[1], r[3]) - 0.1, cx + Math.max(r[0], r[2]) + 0.1, y + 1.5,
                        cz + Math.max(r[1], r[3]) + 0.1);
            }
        }
    }

    /**
     * Whether a thing is built of boxes that are walked into as they are drawn: the playground's frames, the station by
     * it, the OLD SHOE.
     */
    private static boolean built(int id, HsMap.Thing t) {
        return PlaygroundFrames.frame(t) || t.stop() || shoe(id, t) || asDrawn(id) && t.style() == 1 || house(id, t) || houseStep(id, t);
    }

    private static java.util.List<float[]> builtBoxes(int id, HsMap.Thing t) {
        if (shoe(id, t)) {
            return shoeBoxes(id, t);
        }
        if (asDrawn(id) || house(id, t) || houseStep(id, t)) {
            return pictureBoxes(id, t);
        }
        return t.stop() ? StopParts.boxes() : PlaygroundFrames.boxes(t);
    }

    /** The OLD SHOE, BASIL's house: the cave's one picture that faces south whatever looks at it (map 97). */
    private static boolean shoe(int id, HsMap.Thing t) {
        return id == BasilStage.CAVE && t.fixed() && !t.decor();
    }

    /** Its doorway in its picture (pixels, x from its left; down to its foot from this row): open, walked into. */
    static final int SHOE_DOOR_X0 = 35, SHOE_DOOR_X1 = 58, SHOE_DOOR_TOP = 61;

    private static volatile java.util.List<float[]> shoeBoxes;

    /**
     * What of the OLD SHOE is walked into: its picture as drawn, pixel for pixel, as thick as the mod draws a thing
     * (HeadspaceAnchorRenderer.THING_DEPTH, 4 px), but its doorway, open down to the ground so that one walks in (the
     * user, 2026-12-20: "que la colision fuera 1:1 el modelo del zapato no bloques invisibles"). Boxes round where it
     * stands (its middle, its foot, its plane), each a run of a row of its pixels, runs the same in the rows under it
     * made one.
     */
    private static java.util.List<float[]> shoeBoxes(int id, HsMap.Thing t) {
        java.util.List<float[]> boxes = shoeBoxes;
        if (boxes != null) {
            return boxes;
        }
        boolean[] pic = thingMask(id, t);
        int w = t.w(), h = t.h();
        boolean[] solid = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                solid[y * w + x] = pic[y * w + x] && !(x >= SHOE_DOOR_X0 && x < SHOE_DOOR_X1 && y >= SHOE_DOOR_TOP);
            }
        }
        boxes = new java.util.ArrayList<>();
        float half = 2 / 16F;
        boolean[] used = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            int x = 0;
            while (x < w) {
                if (!solid[y * w + x] || used[y * w + x]) {
                    x++;
                    continue;
                }
                int end = x;
                while (end + 1 < w && solid[y * w + end + 1] && !used[y * w + end + 1]) end++;
                // (Down while the row under it is the same run.)
                int bottom = y;
                while (bottom + 1 < h && sameRun(solid, used, w, bottom + 1, x, end)) bottom++;
                for (int yy = y; yy <= bottom; yy++) for (int xx = x; xx <= end; xx++) used[yy * w + xx] = true;
                boxes.add(new float[]{(x - w / 2F) / 16, (h - 1 - bottom) / 16F, -half, (end + 1 - w / 2F) / 16, (h - y) / 16F, half});
                x = end + 1;
            }
        }
        shoeBoxes = boxes;
        return boxes;
    }

    // ---------------------------------------------------------------- walked into as drawn

    /**
     * Whether a flat map of BLACK SPACE's is walked into as it is drawn, and in no other way: SUBCONSCIOUS SPILL (the user,
     * 2026-12-24: "varias cosas fallan o tienen cajas de interaccion extrañas") and WATERMELON ("eliminas las colisiones
     * invisibles que no sean de los arboles o del perimetro del mapa"). OMORI's shut tiles there are none; what faces south
     * is as solid as its picture, what turns has its foot's trunk, the map's sides are shut.
     */
    public static boolean asDrawn(int id) {
        return id == 445 || id == 458;
    }

    /** NEIGHBORHOOD (BLACK SPACE's fourth sequence). */
    private static final int NEIGHBORHOOD = 505, HOUSE_W = 120;

    /**
     * One of NEIGHBORHOOD's houses (tools/headspace/Houses): as solid as its picture is, from its foot to its roof, nothing
     * else of its tiles in the way (the user, 2026-12-24: "en el segmento 4 haz que las casas tengan colision igual a su
     * modelo"); the rest of that map as any other.
     */
    public static boolean house(int id, HsMap.Thing t) {
        return id == NEIGHBORHOOD && t.style() == 1 && t.w() > HOUSE_W && t.trunk() == 24 && t.planeZ() - t.top() < 140;
    }

    /** The step before such a house's door: as solid as it is drawn too, stepped on. */
    private static boolean houseStep(int id, HsMap.Thing t) {
        return id == NEIGHBORHOOD && t.style() == 1 && t.trunk() == 0 && t.h() <= 8 && t.w() > 24 && t.w() < 40;
    }

    /** What is said (or comes out) by the house a block is part of, as it is used at its door; or null. */
    @Nullable
    private static com.omori.omorimod.blackspace.BlackSpaceSequence.Event houseEvent(BlockPos pos) {
        HsWorld.Placement at = HsWorld.placement(NEIGHBORHOOD);
        double x = pos.getX() + 0.5 - at.blockX(0), z = pos.getZ() + 0.5 - at.blockZ(0);
        var sequence = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(NEIGHBORHOOD);
        for (var event : sequence == null ? java.util.List.<com.omori.omorimod.blackspace.BlackSpaceSequence.Event>of() : sequence.events()) {
            if (doorEvent(event) && Math.abs(2 * event.x() + 1 - x) < 1.6 && Math.abs(2 * event.y() + 2.5 - z) < 1.6 && pos.getY() <= at.y() + 3) {
                return event;
            }
        }
        return null;
    }

    /** Whether that is what a house's door does (used on the house itself): there is nothing of it to be seen before. */
    private static boolean doorEvent(com.omori.omorimod.blackspace.BlackSpaceSequence.Event event) {
        if (!event.talks() || event.trigger() != 0 || event.sprite() != null) {
            return false;
        }
        int x = event.x() * 32 + 16;
        return map(NEIGHBORHOOD).things.stream().anyMatch(t -> house(NEIGHBORHOOD, t) && x > t.left() && x < t.left() + t.w()
                && Math.floorDiv(t.planeZ(), 32) - event.y() >= 0 && Math.floorDiv(t.planeZ(), 32) - event.y() <= 2);
    }

    /** WATERMELON's way: its rows of ground, between OMORI's black above and below it. */
    private static final int MELON_FIRST = 11, MELON_LAST = 24;

    private static boolean beyond(HsMap map, int tx, int ty) {
        return map.id == 458 && (ty < MELON_FIRST || ty > MELON_LAST) && map.solid(tx, ty);
    }

    /** How high (px) what is drawn there is walked into: over that nobody gets. And the smallest of what is in anyone's way. */
    private static final int REACHED = 64, SMALL_W = 34, SMALL_H = 40;

    private static final Map<String, java.util.List<float[]>> PICTURE_BOXES = new java.util.concurrent.ConcurrentHashMap<>();

    /** A picture's boxes, two pixels by two (what most of each is), up to where anyone gets: as the OLD SHOE's (shoeBoxes). */
    private static java.util.List<float[]> pictureBoxes(int id, HsMap.Thing t) {
        return PICTURE_BOXES.computeIfAbsent(id + ":" + t.u() + "," + t.v(), key -> {
            boolean[] pic = thingMask(id, t);
            int w = (t.w() + 1) / 2, h = (house(id, t) ? t.h() : Math.min(REACHED, t.h())) / 2;
            boolean[] solid = new boolean[w * h], used = new boolean[w * h];
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int filled = 0;
                for (int k = 0; k < 4; k++) {
                    int px = 2 * x + k % 2, py = t.h() - 2 * h + 2 * y + k / 2;
                    if (px < t.w() && pic[py * t.w() + px]) filled++;
                }
                solid[y * w + x] = filled >= 2;
            }
            java.util.List<float[]> boxes = new java.util.ArrayList<>();
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                if (!solid[y * w + x] || used[y * w + x]) continue;
                int end = x;
                while (end + 1 < w && solid[y * w + end + 1] && !used[y * w + end + 1]) end++;
                int bottom = y;
                while (bottom + 1 < h && sameRun(solid, used, w, bottom + 1, x, end)) bottom++;
                for (int yy = y; yy <= bottom; yy++) for (int xx = x; xx <= end; xx++) used[yy * w + xx] = true;
                boxes.add(new float[]{x / 8F - t.w() / 32F, (h - 1 - bottom) / 8F, -2 / 16F, (end + 1) / 8F - t.w() / 32F, (h - y) / 8F, 2 / 16F});
            }
            return boxes;
        });
    }

    /** Half as wide (blocks) as what turns there is in anyone's way, its trunk or foot; 0: too small to be. */
    private static double footHalf(int id, HsMap.Thing t) {
        return t.w() <= SMALL_W && t.h() <= SMALL_H ? 0 : t.trunk() / 16.0;
    }

    /** What stands in such a map that an event of OMORI's without a drawing of its own is about (its place among the things), or -1. */
    private static int thingOf(int id, com.omori.omorimod.blackspace.BlackSpaceSequence.Event event) {
        if (event.sprite() != null) {
            return -1;
        }
        HsMap map = map(id);
        int found = -1, x = event.x() * 32 + 16;
        double nearest = Double.MAX_VALUE;
        for (int i = 0; i < map.things.size(); i++) {
            HsMap.Thing t = map.things.get(i);
            int rows = Math.abs(Math.floorDiv(t.planeZ(), 32) - event.y());
            if (t.decor() || t.sky() || t.lies() || rows > 2 || x < t.left() - 16 || x > t.left() + t.w() + 16
                    || !t.fixed() && footHalf(id, t) <= 0) {
                continue;
            }
            double far = rows * 1000 + Math.abs(t.left() + t.w() / 2 - x);
            if (far < nearest) {
                nearest = far;
                found = i;
            }
        }
        return found;
    }

    private static final Map<Long, java.util.Optional<com.omori.omorimod.blackspace.BlackSpaceSequence.Event>> THING_EVENTS = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * What is said by what stands at a block of such a map (its FRAME and TRUNK blocks): the event about it that is nearest
     * to where it is used; null: nothing, or another map.
     */
    @Nullable
    public static com.omori.omorimod.blackspace.BlackSpaceSequence.Event thingEvent(BlockPos pos) {
        int id = mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (id == NEIGHBORHOOD) {
            return houseEvent(pos);
        }
        if (!asDrawn(id)) {
            return null;
        }
        return THING_EVENTS.computeIfAbsent(pos.asLong(), key -> {
            HsMap map = map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            double x = pos.getX() + 0.5 - at.blockX(0), z = pos.getZ() + 0.5 - at.blockZ(0);
            int found = -1;
            double nearest = 1.1;
            for (int i = 0; i < map.things.size(); i++) {
                HsMap.Thing t = map.things.get(i);
                if (t.decor() || t.sky() || t.lies()) continue;
                double half = t.fixed() ? t.w() / 32.0 : footHalf(id, t);
                double out = Math.max(Math.abs(x - (t.left() + t.w() / 2.0) / 16) - half, 0) + Math.max(Math.abs(z - t.planeZ() / 16.0) - (t.fixed() ? 0 : half), 0);
                if (half > 0 && out < nearest) {
                    nearest = out;
                    found = i;
                }
            }
            com.omori.omorimod.blackspace.BlackSpaceSequence.Event said = null;
            var sequence = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(id);
            for (var event : found < 0 || sequence == null ? java.util.List.<com.omori.omorimod.blackspace.BlackSpaceSequence.Event>of() : sequence.events()) {
                if (event.talks() && event.trigger() == 0 && thingOf(id, event) == found
                        && (said == null || Math.abs(2 * event.x() + 1 - x) < Math.abs(2 * said.x() + 1 - x))) {
                    said = event;
                }
            }
            return java.util.Optional.ofNullable(said);
        }).orElse(null);
    }

    /**
     * What of a TALK block is aimed at in such a map: its part of the object OMORI puts on the tile, in the tile's middle, as
     * big as it is drawn (a watermelon); or of a picture on the ground, a hand's breadth over it. Null: another map.
     */
    @Nullable
    static net.minecraft.world.phys.shapes.VoxelShape talkShape(BlockPos pos) {
        int id = mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (!asDrawn(id)) {
            return null;
        }
        HsWorld.Placement at = HsWorld.placement(id);
        int bx = Math.floorMod(pos.getX() - at.blockX(0), 2), bz = Math.floorMod(pos.getZ() - at.blockZ(0), 2), by = pos.getY() - at.y() - 1;
        var sequence = com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(id);
        var event = sequence == null ? null : sequence.talkerAt(Math.floorDiv(pos.getX() - at.blockX(0), 2), Math.floorDiv(pos.getZ() - at.blockZ(0), 2));
        if (event == null || event.sprite() == null) {
            return by == 0 ? net.minecraft.world.level.block.Block.box(0, 0, 0, 16, 2, 16) : net.minecraft.world.phys.shapes.Shapes.empty();
        }
        // (12 px either side of the middle, 24 high: a 32 px frame's drawing.)
        return net.minecraft.world.level.block.Block.box(bx == 0 ? 4 : 0, 0, bz == 0 ? 4 : 0, bx == 0 ? 16 : 12, by == 0 ? 16 : 8, bz == 0 ? 16 : 12);
    }

    /** Whether row y holds exactly x0..x1 of that run (solid there, not further either side, none of it used). */
    private static boolean sameRun(boolean[] solid, boolean[] used, int w, int y, int x0, int x1) {
        for (int x = x0; x <= x1; x++) if (!solid[y * w + x] || used[y * w + x]) return false;
        return (x0 == 0 || !solid[y * w + x0 - 1] || used[y * w + x0 - 1]) && (x1 == w - 1 || !solid[y * w + x1 + 1] || used[y * w + x1 + 1]);
    }

    /** Whether a tile is under the station's platform (StopParts): walked on there but for what stands on it. */
    private static boolean underStop(HsMap map, int tx, int ty) {
        for (HsMap.Thing t : map.things) {
            if (t.stop() && tx >= t.left() / 32 && tx <= (t.left() + t.w() - 1) / 32
                    && ty >= Mth.floor((t.planeZ() / 16.0 + StopParts.z(StopParts.WALL_ROW)) / 2) && ty <= (t.planeZ() - 1) / 32) {
                return true;
            }
        }
        return false;
    }

    /** Where one sits (the chair: over its seat) on the station's bench, its block used at a point; null: not its bench. */
    @Nullable
    public static net.minecraft.world.phys.Vec3 stopSeat(net.minecraft.world.phys.Vec3 used) {
        int id = mapAt(used.x, used.y, used.z);
        HsMap map = id < 0 ? null : map(id);
        for (HsMap.Thing t : map == null ? java.util.List.<HsMap.Thing>of() : map.things) {
            if (!t.stop()) continue;
            double[] at = standsAt(id, t);
            net.minecraft.world.phys.Vec3 seat = StopParts.seat(used.x - at[0], used.y - at[1] - 1, used.z - at[2]);
            if (seat != null) {
                return seat.add(at[0], at[1] + 1, at[2]);
            }
        }
        return null;
    }

    /** Each block's shape where the playground's frames are (by block, packed BlockPos), built at first need. */
    private static volatile Map<Long, net.minecraft.world.phys.shapes.VoxelShape> frameShapes;

    /**
     * A playground frame's block's shape (HeadspaceBlocks.FRAME): the parts of the frames built there (PlaygroundFrames:
     * as drawn), cut to the block; empty if none. The same for the client as for the server: both build it from the maps.
     */
    public static net.minecraft.world.phys.shapes.VoxelShape frameShape(BlockPos pos) {
        Map<Long, net.minecraft.world.phys.shapes.VoxelShape> shapes = frameShapes;
        if (shapes == null) {
            Map<Long, java.util.List<net.minecraft.world.phys.shapes.VoxelShape>> pieces = new HashMap<>();
            for (int id : MAPS) {
                HsMap map = map(id);
                HsWorld.Placement at = HsWorld.placement(id);
                for (HsMap.Thing t : map.things) {
                    if (!built(id, t)) continue;
                    int tileX = Mth.clamp(Math.floorDiv(t.left() + t.w() / 2, 32), 0, map.width - 1);
                    int tileY = Mth.clamp(Math.floorDiv(t.planeZ(), 32), 0, map.height - 1);
                    double cx = at.blockX(0) + (t.left() + t.w() / 2.0) / 16, cz = at.blockZ(0) + t.planeZ() / 16.0;
                    double cy = at.y() + 1 + 2 * map.level(tileX, tileY);
                    for (float[] b : builtBoxes(id, t)) {
                        double x0 = cx + b[0], y0 = cy + b[1], z0 = cz + b[2], x1 = cx + b[3], y1 = cy + b[4], z1 = cz + b[5];
                        for (int x = Mth.floor(x0); x < x1; x++) {
                            for (int y = Mth.floor(y0); y < y1; y++) {
                                for (int z = Mth.floor(z0); z < z1; z++) {
                                    double a0 = Math.max(0, x0 - x), a1 = Math.min(1, x1 - x), b0 = Math.max(0, y0 - y), b1 = Math.min(1, y1 - y);
                                    double c0 = Math.max(0, z0 - z), c1 = Math.min(1, z1 - z);
                                    if (a1 - a0 < 1e-4 || b1 - b0 < 1e-4 || c1 - c0 < 1e-4) continue;
                                    pieces.computeIfAbsent(BlockPos.asLong(x, y, z), k -> new java.util.ArrayList<>())
                                            .add(net.minecraft.world.phys.shapes.Shapes.box(a0, b0, c0, a1, b1, c1));
                                }
                            }
                        }
                    }
                }
            }
            Map<Long, net.minecraft.world.phys.shapes.VoxelShape> built = new HashMap<>();
            pieces.forEach((key, list) -> {
                net.minecraft.world.phys.shapes.VoxelShape shape = net.minecraft.world.phys.shapes.Shapes.empty();
                for (var piece : list) {
                    shape = net.minecraft.world.phys.shapes.Shapes.joinUnoptimized(shape, piece, net.minecraft.world.phys.shapes.BooleanOp.OR);
                }
                built.put(key, shape.optimize());
            });
            frameShapes = shapes = built;
        }
        return shapes.getOrDefault(pos.asLong(), net.minecraft.world.phys.shapes.Shapes.empty());
    }

    /** Boxes (quarters of a block, HsTrunkBlock) filling (x0, y0, z0)..(x1, y1, z1), merged with what is there. */
    private static void box(Map<BlockPos, BlockState> blocks, double x0, double y0, double z0, double x1, double y1, double z1) {
        for (int x = Mth.floor(x0); x < x1; x++) {
            for (int z = Mth.floor(z0); z < z1; z++) {
                int qx0 = (int) Math.floor((Math.max(x0, x) - x) * 4), qx1 = (int) Math.ceil((Math.min(x1, x + 1) - x) * 4);
                int qz0 = (int) Math.floor((Math.max(z0, z) - z) * 4), qz1 = (int) Math.ceil((Math.min(z1, z + 1) - z) * 4);
                for (int y = Mth.floor(y0); y < y1; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState there = blocks.get(p);
                    int a0 = qx0, a1 = qx1, b0 = qz0, b1 = qz1;
                    if (there != null && there.is(HeadspaceBlocks.TRUNK.get())) {
                        a0 = Math.min(a0, there.getValue(HsTrunkBlock.X0));
                        a1 = Math.max(a1, there.getValue(HsTrunkBlock.X1));
                        b0 = Math.min(b0, there.getValue(HsTrunkBlock.Z0));
                        b1 = Math.max(b1, there.getValue(HsTrunkBlock.Z1));
                    } else if (there != null) {
                        continue;
                    }
                    blocks.put(p, HeadspaceBlocks.TRUNK.get().box(Math.min(3, a0), Math.min(3, b0), a1, b1));
                }
            }
        }
    }

    /** How near the side between two tiles (map pixels) a thing's middle is to stand on both. */
    private static final int BETWEEN_TILES = 6;

    /**
     * A solid tile that only stops players at its trees' trunks: a standing thing's tile, or the forest's tiles next
     * to walkable ground (deeper in, the forest stays solid); never a way to another map (the stump's hole) or water.
     */

    private static boolean trunksOnly(HsMap map, int tx, int ty) {
        char c = map.cell(tx, ty);
        // (Never in a map built as a model: its solid tiles are what stands there, as built.)
        if (c == '~' || map.built || inWay(map, tx, ty) || tx < 0 || ty < 0 || tx >= map.width || ty >= map.height) {
            return false;
        }
        if (c == 'o') {
            // Only if something stands there (a lying thing, like the picnic blanket, stays solid).
            for (HsMap.Thing thing : map.things) {
                if (!thing.decor() && !thing.sky() && !thing.lies() && Math.floorDiv(thing.planeZ(), 32) == ty) {
                    int middle = thing.left() + thing.w() / 2;
                    // (In the LOST FOREST also the tile either side of one standing just between two: only under its top.)
                    if (Math.floorDiv(middle, 32) == tx || HsWorld.inLostForest(map.id)
                            && (Math.floorDiv(middle + BETWEEN_TILES, 32) == tx || Math.floorDiv(middle - BETWEEN_TILES, 32) == tx)) {
                        return true;
                    }
                }
            }
            return false;
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                char n = map.cell(tx + dx, ty + dy);
                if (n == '.' || n == ',') {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean walkable(HsMap map, int x, int y) {
        char c = map.cell(x, y);
        return c == '.' || c == ',';
    }

    /** Whether one of the map's ways to elsewhere is there. */
    private static boolean inWay(HsMap map, int tx, int ty) {
        for (HsMap.Transfer t : map.transfers) {
            // (Where maps meet, the way is walked: open like the ground round it.)
            if (t.contains(tx, ty) && !HsWorld.seam(map.id, t.map())) {
                return true;
            }
        }
        return false;
    }

    /**
     * A way on tiles that can't be stepped on (a door in a wall): the way one faces walking into it from the side one
     * can stand on (8 up, 2 down, 4 left, 6 right); 0 if it is stepped on.
     */
    private static int intoFace(HsMap map, HsMap.Transfer t) {
        if (walkable(map, t.x0(), t.y0())) {
            return 0;
        }
        if (t.y1() + 1 < map.height && walkable(map, t.x0(), t.y1() + 1)) {
            return 8;
        }
        if (t.y0() > 0 && walkable(map, t.x0(), t.y0() - 1)) {
            return 2;
        }
        if (t.x1() + 1 < map.width && walkable(map, t.x1() + 1, t.y0())) {
            return 4;
        }
        return t.x0() > 0 && walkable(map, t.x0() - 1, t.y0()) ? 6 : 0;
    }

    /**
     * A way out to somewhere not here (further than the fears let anyone go, or not there yet: ForestSegments):
     * closed. Not at a tall ladder's foot: OMORI's way up it there (map 117's "To Otherworld") is the ladder, climbed
     * (LadderStory), its foot walked onto.
     */
    private static boolean blockedWay(ServerLevel level, HsMap map, int tx, int ty) {
        for (HsMap.Transfer t : map.transfers) {
            if (t.contains(tx, ty) && t.map() != NEIGHBORS_ROOM && (!known(t.map()) || !ForestSegments.open(level.getServer(), t.map()))
                    && !tallLadderFoot(map, tx, ty) && !houseDoor(map, tx, ty)) {
                return true;
            }
        }
        return false;
    }

    /** Whether that tile is under one of NEIGHBORHOOD's houses: the house itself is in the way, no wall before it. */
    private static boolean houseDoor(HsMap map, int tx, int ty) {
        return map.id == NEIGHBORHOOD && map.things.stream().anyMatch(t -> house(map.id, t) && Math.floorDiv(t.planeZ(), 32) == ty
                && tx * 32 + 16 > t.left() && tx * 32 + 16 < t.left() + t.w());
    }

    /** Whether that tile is a tall ladder's foot (HsMap.Thing.ladder: the tile under its middle). */
    private static boolean tallLadderFoot(HsMap map, int tx, int ty) {
        for (HsMap.Thing t : map.things) {
            if (t.ladder() && Math.floorDiv(t.left() + t.w() / 2, 32) == tx && Math.floorDiv(t.planeZ(), 32) == ty) {
                return true;
            }
        }
        return false;
    }

    /** Whether a map that is there (ForestSegments) has the piece's tile at map id's tile (tx, ty). */
    private static boolean openOwned(ServerLevel level, int id, int tx, int ty) {
        int owner = HsWorld.owner(id, tx, ty);
        return owner >= 0 && ForestSegments.open(level.getServer(), owner);
    }

    /** The forest's segments changed (ForestSegments): each map laid out again as players come by. */
    public static void relayOut() {
        BUILT.clear();
        LAYING.clear();
    }

    /** A map changed: laid out again now if it was laid out (else when someone comes by). */
    static void relayOutIfLaid(ServerLevel level, int id) {
        if (BUILT.remove(level.dimension().location() + ":" + id)) {
            ensure(level, id);
        }
    }

    /** One map's heights changed (the LEVEL WAND: LevelEdits): laid out again now, and the maps it meets. */
    public static void relayOut(ServerLevel level, int id) {
        BURIED.remove(id);
        BUILT.remove(level.dimension().location() + ":" + id);
        ensure(level, id);
        for (int next : HsWorld.neighbours(id)) {
            BURIED.remove(next);
            BUILT.remove(level.dimension().location() + ":" + next);
            ensure(level, next);
        }
    }

    // ---------------------------------------------------------------- going places

    /** Up NEIGHBOR'S ROOM's stairs and through its door: out in front of the stump. */
    public static void enterFromNeighbors(ServerPlayer player) {
        go(player, STUMP, ARRIVAL_X, ARRIVAL_Y, 2);
    }

    public static void go(ServerPlayer player, int id, int tx, int ty, int dir) {
        ServerLevel level = player.server.getLevel(levelOf(id));
        if (level == null || !known(id) || !ForestSegments.open(player.server, id)) {
            return;
        }
        // A target tile that isn't there any more (a ladder taken off the map): the nearest walkable one, off the ways.
        HsMap target = map(id);
        if (!walkable(target, tx, ty)) {
            int best = Integer.MAX_VALUE, bx = tx, by = ty;
            for (int y = 0; y < target.height; y++) {
                for (int x = 0; x < target.width; x++) {
                    int d = (x - tx) * (x - tx) + (y - ty) * (y - ty);
                    if (d < best && walkable(target, x, y) && !inWay(target, x, y) && HsWorld.owns(id, x, y)) {
                        best = d;
                        bx = x;
                        by = y;
                    }
                }
            }
            tx = bx;
            ty = by;
        }
        HsWorld.Placement laid = HsWorld.placement(id);
        ensureSoon(level, id, laid.blockX(tx) + 1, laid.blockZ(ty) + 1);
        ON_ARRIVAL.add(player.getUUID());
        player.resetFallDistance();
        // Direction 0: as the player was facing.
        HsWorld.Placement at = HsWorld.placement(id);
        // (Onto what is built on that tile: the stoop before the church's doors.)
        player.teleportTo(level, at.blockX(tx) + 1, at.y() + 1 + 2 * target.level(tx, ty) + target.raised(tx, ty), at.blockZ(ty) + 1,
                dir == 0 ? player.getYRot() : yaw(dir), player.getXRot());
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !hasMaps(player.level())) {
            return;
        }
        boolean forest = isIn(player.level());
        int id = mapAt(player.getX(), player.getY(), player.getZ());
        if (player.getY() < -16) {
            // Fallen off: back to the stump (out of BLACK SPACE's sequences, back to its room).
            if (forest) {
                enterFromNeighbors(player);
            } else {
                com.omori.omorimod.blackspace.BlackSpace.backToRoom(player, false);
            }
            return;
        }
        if (id < 0) {
            return;
        }
        if (levelOf(id) != player.level().dimension()) {
            // On a map of the other dimension (a BLACK SPACE sequence entered when they were in the Vast Forest): there.
            go(player, id, Mth.floor(tileX(id, player.getX())), Mth.floor(tileY(id, player.getZ())), 0);
            return;
        }
        if (forest && !ForestSegments.open(player.server, id) && !player.isSpectator()) {
            // A part of the forest not there yet (ForestSegments; /tp, or locked with them in it): back at the stump.
            enterFromNeighbors(player);
            return;
        }
        // However the player got there (/tp too), the map is there, and the ones it meets.
        ensureSoon(player.serverLevel(), id, player.getX(), player.getZ());
        for (int next : HsWorld.neighbours(id)) {
            ensureSoon(player.serverLevel(), next, player.getX(), player.getZ());
        }
        if (forest) {
            web(player, id);
        }

        seats(player);
        HsMap map = map(id);
        float x = tileX(id, player.getX()), y = tileY(id, player.getZ());
        if (com.omori.omorimod.blackspace.BlackSpace.sequenceTick(player, id, x, y)) {
            return;
        }
        if (forest) {
            MariStory.tick(player, id, x, y);
            LadderStory.tick(player, id, x, y);
            ForestStory.tick(player, id, x, y);
            FoggyPier.tick(player, id, x, y);
            WeepingWillow.tick(player, id, x, y);
            HiddenCharms.tick(player, id, x, y);
            com.omori.omorimod.recycle.RecycleCharms.tick(player, id);
        }
        Taking taking = TAKING.get(player.getUUID());
        if (taking != null) {
            // (The screen going black: taken there once it is; not if it went elsewhere meanwhile.)
            if (taking.from != id) {
                TAKING.remove(player.getUUID());
            } else if (player.level().getGameTime() >= taking.at) {
                TAKING.remove(player.getUUID());
                take(player, taking.way);
            }
            return;
        }
        int facing = facing(player.getYRot());
        HsMap.Transfer way = null;
        // Only walking on the ground (not flying over, not spectating).
        boolean walking = !player.isSpectator() && player.getY() < HsWorld.placement(id).y() + 3 + 2 * map.level(Mth.floor(x), Mth.floor(y));
        for (HsMap.Transfer t : walking ? map.transfers : java.util.List.<HsMap.Transfer>of()) {
            boolean on = t.contains(Mth.floor(x), Mth.floor(y));
            // Between a sequence and the place inside it (SNOWY HILL's church doors): open in BLACK SPACE too.
            boolean inside = com.omori.omorimod.blackspace.BlackSpaceSequence.linked(id, t.map());
            int face = t.face() != 0 ? t.face() : inside ? intoFace(map, t) : 0;
            if (face != 0) {
                // Walking into it (the stump's hole is solid; the church's doors): just in front of it, facing it.
                float ax = x + (facing == 4 ? -0.6F : facing == 6 ? 0.6F : 0), ay = y + (facing == 8 ? -0.6F : facing == 2 ? 0.6F : 0);
                on = facing == face && t.contains(Mth.floor(ax), Mth.floor(ay));
            }
            if (on && com.omori.omorimod.blackspace.BlackSpace.wayShut(player, id, t)) {
                com.omori.omorimod.blackspace.BlackSpace.knock(player, id, t, false);
            } else if (on && wayOpen(player, id, t)) {
                way = t;
            }
        }
        if (way == null) {
            ON_ARRIVAL.remove(player.getUUID());
        } else if (!ON_ARRIVAL.contains(player.getUUID())) {
            TAKING.put(player.getUUID(), new Taking(id, way, player.level().getGameTime() + WAY_FADE_TICKS));
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.ScreenFadePayload(WAY_FADE_TICKS));
            return;
        }
        afraid(player, id, x, y);
    }

    /**
     * Whether a way of a map is one that is gone through from it now. Where maps meet, the way is walked; up a ladder,
     * climbed. (Not in BLACK SPACE's sequences: their ways out are their own, RAFT's raft asking first; but between a
     * sequence and the place inside it, SNOWY HILL's church doors.)
     */
    private static boolean wayOpen(ServerPlayer player, int id, HsMap.Transfer t) {
        boolean inside = com.omori.omorimod.blackspace.BlackSpaceSequence.linked(id, t.map());
        return !HsWorld.seam(id, t.map()) && !HsWorld.climbed(id, t.map()) && (known(t.map()) && ForestSegments.open(player.server, t.map()) || t.map() == NEIGHBORS_ROOM)
                && (inside || !com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level()));
    }

    /**
     * A way used where it stands (its doors right-clicked: SNOWY HILL's church's) and not walked into: gone through
     * the same, the screen going black first. Whether there is one on that tile, open (or one being gone through).
     */
    /** Whether a map lists a door ("doors") on the tile block pos is in: the OLD SHOE's, a block of its model (HsBuilt). */
    public static boolean doorAt(BlockPos pos) {
        int id = mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        HsMap map = map(id);
        return map != null && map.door(Mth.floor(tileX(id, pos.getX() + 0.5)), Mth.floor(tileY(id, pos.getZ() + 0.5)));
    }

    /** Such a door used (right-clicked): its way gone through, as the church's doors are (useWay). */
    public static void useDoor(ServerPlayer player, BlockPos pos) {
        int id = mapAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        useWay(player, id, Mth.floor(tileX(id, pos.getX() + 0.5)), Mth.floor(tileY(id, pos.getZ() + 0.5)));
    }

    public static boolean useWay(ServerPlayer player, int id, int tx, int ty) {
        if (TAKING.containsKey(player.getUUID())) {
            return true;
        }
        HsMap map = map(id);
        for (HsMap.Transfer t : map == null ? java.util.List.<HsMap.Transfer>of() : map.transfers) {
            if (t.contains(tx, ty) && com.omori.omorimod.blackspace.BlackSpace.wayShut(player, id, t)) {
                // (Shut till something is taken: only that asked about. SNOWY HILL's church doors, the FLOWER CROWN.)
                com.omori.omorimod.blackspace.BlackSpace.knock(player, id, t, true);
                return true;
            }
            if (t.contains(tx, ty) && wayOpen(player, id, t)) {
                TAKING.put(player.getUUID(), new Taking(id, t, player.level().getGameTime() + WAY_FADE_TICKS));
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, new com.omori.omorimod.network.ScreenFadePayload(WAY_FADE_TICKS));
                return true;
            }
        }
        return false;
    }

    /**
     * Through a way taken, the screen black: to the map it leads to (or NEIGHBOR'S ROOM, the stump's hole); its "Mari?"
     * along with it (MariStory.comeAlong): onto the FOGGY BRIDGE's pier with her, what comes of it there (FoggyPier).
     */
    private static void take(ServerPlayer player, HsMap.Transfer way) {
        if (way.map() == NEIGHBORS_ROOM) {
            NeighborsRoom.arriveFromForest(player);
        } else {
            ServerLevel from = player.serverLevel();
            net.minecraft.world.phys.Vec3 was = player.position();
            go(player, way.map(), way.tx(), way.ty(), way.dir());
            if (MariStory.comeAlong(player, from, was) && way.map() == FoggyPier.MAP) {
                FoggyPier.arrived(player);
            }
        }
    }

    /** Whether a player is on its way through a way to another map (the screen fading to black). */
    public static boolean taking(ServerPlayer player) {
        return TAKING.containsKey(player.getUUID());
    }

    /** At a fear's fullest, OMORI's line about it (the push back is the client's, see HeadspaceClient). */
    private static void afraid(ServerPlayer player, int id, float x, float y) {
        HsFear fear = HsFear.in(id, x, y);
        if (fear == null || !fear.stops() || fear.at(x, y) < 1 || overcome(player, fear.kind())) {
            return;
        }
        long now = player.level().getGameTime();
        Long last = SAID_AFRAID.get(player.getUUID());
        if (last == null || now - last > 200) {
            SAID_AFRAID.put(player.getUUID(), now);
            OmoriMessages.show(player, Component.translatable("headspace." + OmoriMod.MOD_ID + ".afraid."
                    + fear.kind().name().toLowerCase(java.util.Locale.ROOT)));
        }
    }

    /** The spider web (map 152, $objects_Web at tile 11, 10: 3 tiles across). */
    public static final int WEB_MAP = 152, WEB_X = 11, WEB_Y = 10;
    /** Cut, it is back after 20 s (game ticks). */
    private static final int WEB_GONE = 400;
    /** When the cut web comes back (game time), or -1 (whole). */
    private static long webBack = -1;

    /**
     * The web's blocks: 6 across (its 3 tiles), on its tile's south half, 4 high from the ground; in the world, or as
     * ensureMap lays them out (from the ground's 0).
     */
    public static java.util.List<BlockPos> webBlocks(boolean inWorld) {
        HsWorld.Placement at = HsWorld.placement(WEB_MAP);
        int ground = 2 * map(WEB_MAP).level(WEB_X, WEB_Y) + (inWorld ? at.y() : 0);
        int x0 = at.blockX(WEB_X) - 2, z = at.blockZ(WEB_Y) + 1;
        java.util.List<BlockPos> out = new java.util.ArrayList<>();
        for (int dx = 0; dx < 6; dx++) {
            for (int y = ground + 1; y <= ground + 4; y++) {
                out.add(new BlockPos(x0 + dx, y, z));
            }
        }
        return out;
    }

    /**
     * An OMORI who isn't afraid of spiders any more, coming up to the web from either side, cuts it (OMORI's knife slash, its broken
     * drawings: the client's, seeing its blocks go): gone for 20 s. Then back, once nobody stands in it.
     */
    private static void web(ServerPlayer player, int id) {
        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        java.util.List<BlockPos> web = webBlocks(true);
        if (webBack >= 0 && now >= webBack) {
            net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(web.get(0)).minmax(new net.minecraft.world.phys.AABB(web.get(web.size() - 1)));
            if (level.getEntitiesOfClass(net.minecraft.world.entity.player.Player.class, box).isEmpty()) {
                for (BlockPos p : web) {
                    level.setBlock(p, HeadspaceBlocks.WEB.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                webBack = -1;
            }
        }
        // (Not while "Mari?" talks it out of its fear: once that scene is over.)
        if (id != WEB_MAP || webBack >= 0 || player.isSpectator() || ForestStory.busy(player)
                || !com.omori.omorimod.classes.ClassUtil.hasClass(player, com.omori.omorimod.classes.OmoriClassRules.OMORI)
                || !overcome(player, HsFear.Kind.SPIDERS) || !level.getBlockState(web.get(0)).is(HeadspaceBlocks.WEB.get())) {
            return;
        }
        BlockPos first = web.get(0);
        double dx = player.getX() - (first.getX() + 3), dz = player.getZ() - (first.getZ() + 0.5);
        // (From either side of it.)
        if (Math.abs(dx) > 3.5 || Math.abs(dz) > 2.5) {
            return;
        }
        for (BlockPos p : web) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        webBack = now + WEB_GONE;
        level.playSound(null, first.getX() + 3, first.getY() + 1.5, first.getZ() + 0.5,
                com.omori.omorimod.sound.ModSounds.KNIFE_HIT.get(), net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
    }

    /**
     * The picnics (OMORI's "Picnic Save" / "Picnic Basket" events, and their sparkles' "EV" events, DW_IMPORTANTOBJ 7):
     * map, the picnic's tile, its sparkles' tile.
     */
    public static final int[][] PICNICS = {{92, 12, 15, 14, 17}, {96, 12, 25, 12, 25}, {100, 13, 10, 15, 12}, {158, 17, 13, 19, 15}};

    /**
     * Whether that map's picnic is there for that player: KITE KID's island's (map 100) only once it has beaten him (until
     * then its food doesn't heal, and "Mari?" doesn't come to it); the path to BASIL's house's, until it is gone (BasilStage).
     */
    public static boolean picnicOpen(ServerPlayer player, int map) {
        return !BasilStage.noPicnic(map, BasilStage.kept())
                && (map != com.omori.omorimod.kitekid.KiteKidFight.MAP || com.omori.omorimod.kitekid.KiteKidFight.beatenBy(player));
    }

    /**
     * A picnic's food used ({@code pos}: its block): OMORI's picnic scene (Scene.PICNIC; the player stays put while it
     * plays). KITE KID's island's before it has beaten him: glitched, nothing to eat.
     */
    public static void eatPicnic(ServerPlayer player, BlockPos pos) {
        if (!picnicOpen(player, mapAt(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5))) {
            player.level().playSound(null, pos, com.omori.omorimod.sound.ModSounds.MARI_GLITCH.get(), net.minecraft.sounds.SoundSource.BLOCKS, 0.8F, 1.3F);
            com.omori.omorimod.message.OmoriMessages.show(player, Component.translatable("headspace." + OmoriMod.MOD_ID + ".picnic.glitched"));
            return;
        }
        eatPicnic(player);
    }

    /** A picnic's food used, any picnic ("Mari?"'s own too: MariPicnic): OMORI's picnic scene. */
    public static void eatPicnic(ServerPlayer player) {
        com.omori.omorimod.whitespace.WhiteSpaceStory.play(player, com.omori.omorimod.whitespace.Scene.PICNIC);
    }

    /**
     * The picnic eaten (its scene's end, XX_SYSTEM.message_3): back to full HEART and JUICE; "Mari?" too (her JUICE
     * full), and back on her feet if she was TOAST.
     */
    public static void picnicEaten(ServerPlayer player) {
        if (!com.omori.omorimod.whitespace.WhiteSpaceStory.endScene(player, com.omori.omorimod.whitespace.Scene.PICNIC)) {
            return;
        }
        player.setHealth(player.getMaxHealth());
        if (com.omori.omorimod.juice.JuiceUtil.isOmori(player)) {
            com.omori.omorimod.juice.Juice juice = com.omori.omorimod.juice.JuiceUtil.get(player);
            com.omori.omorimod.juice.JuiceUtil.setAndSync(player, juice.withCurrent(juice.max()));
        }
        boolean revived = MariStory.revive(player);
        MariStory.healFollowing(player);
        OmoriMessages.show(player, Component.translatable("headspace." + OmoriMod.MOD_ID + (revived ? ".picnic.revived" : ".picnic.eaten")));
    }

    /** Who sits on a bench, on what (an empty item display there). */
    private static final Map<java.util.UUID, net.minecraft.world.entity.Entity> SEATS = new HashMap<>();
    private static final String SEAT_TAG = "omori_seat";

    /** Sat down on a bench (the block of its seat), facing south as it does; up again by sneaking. */
    public static void sit(ServerPlayer player, BlockPos seat) {
        sit(player, new net.minecraft.world.phys.Vec3(seat.getX() + 0.5, seat.getY() + SEAT_Y, seat.getZ() + 0.5));
    }

    /** Sat down there (where its chair is, over the seat). */
    public static void sit(ServerPlayer player, net.minecraft.world.phys.Vec3 at) {
        if (player.isPassenger() || player.isSpectator()) {
            return;
        }
        net.minecraft.world.entity.Display.ItemDisplay chair = new net.minecraft.world.entity.Display.ItemDisplay(
                net.minecraft.world.entity.EntityType.ITEM_DISPLAY, player.level());
        chair.moveTo(at.x, at.y, at.z, 0, 0);
        chair.addTag(SEAT_TAG);
        player.level().addFreshEntity(chair);
        // (Its back to the bench's back whichever way it looked as it used it: client/BenchClient keeps its legs so.)
        player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0, 0);
        player.startRiding(chair, true);
        SEATS.put(player.getUUID(), chair);
    }

    /** Where the chair is, over the seat block's bottom: a rider is 0.6 under it, its thighs on the seat (0.56 up). */
    private static final double SEAT_Y = 0.5625 + StopParts.OVER_SEAT;

    /** A chair nobody sits on goes (got up, or left behind by a restart). */
    private static void seats(ServerPlayer player) {
        net.minecraft.world.entity.Entity chair = SEATS.get(player.getUUID());
        if (chair != null && player.getVehicle() != chair) {
            chair.discard();
            SEATS.remove(player.getUUID());
        }
        if (player.tickCount % 40 == 0) {
            for (net.minecraft.world.entity.Display.ItemDisplay left : player.level().getEntitiesOfClass(
                    net.minecraft.world.entity.Display.ItemDisplay.class, player.getBoundingBox().inflate(8),
                    e -> e.getTags().contains(SEAT_TAG) && e.getPassengers().isEmpty())) {
                left.discard();
            }
        }
    }

    /** A thing's picture's shape (opaque pixels, row by row), from its map's things atlas. */
    private static java.awt.image.BufferedImage lastAtlas;
    private static int lastAtlasId;

    private static synchronized boolean[] thingMask(int id, HsMap.Thing t) {
        boolean[] out = new boolean[t.w() * t.h()];
        String path = "/assets/omori/textures/headspace/" + id + "_things.png";
        try (java.io.InputStream in = Headspace.class.getResourceAsStream(path)) {
            java.awt.image.BufferedImage atlas = lastAtlas != null && lastAtlasId == id ? lastAtlas : in == null ? null : javax.imageio.ImageIO.read(in);
            if (asDrawn(id)) {
                // (Asked for of a hundred things one after another.)
                lastAtlasId = id;
                lastAtlas = atlas;
            }
            if (atlas == null) {
                java.util.Arrays.fill(out, true);
                return out;
            }
            for (int y = 0; y < t.h(); y++) for (int x = 0; x < t.w(); x++) {
                out[y * t.w() + x] = (atlas.getRGB(t.u() + x, t.v() + y) >>> 24) >= 128;
            }
        } catch (java.io.IOException e) {
            java.util.Arrays.fill(out, true);
        }
        return out;
    }

    /** Each signpost block: what of it is pointed at (its picture's plane there), and what is walked into (its post). */
    private static volatile Map<BlockPos, net.minecraft.world.phys.shapes.VoxelShape[]> signShapes;

    /**
     * A signpost block's shape where its picture is drawn (HeadspaceAnchorRenderer: on its plane, its post 15.5 px in):
     * to point at ({@code collision} false: the picture, post and arms) or to walk into (its post); null if no
     * signpost is drawn there.
     */
    @Nullable
    public static net.minecraft.world.phys.shapes.VoxelShape signShape(BlockPos pos, boolean collision) {
        Map<BlockPos, net.minecraft.world.phys.shapes.VoxelShape[]> shapes = signShapes;
        if (shapes == null) {
            shapes = new HashMap<>();
            for (int id : MAPS) {
                HsMap map = map(id);
                HsWorld.Placement at = HsWorld.placement(id);
                for (HsMap.Thing t : map.things) {
                    if (!t.sign()) continue;
                    int tileX = Math.floorDiv(t.left() + t.w() / 2, 32), tileY = Math.floorDiv(t.planeZ(), 32);
                    double x0 = at.blockX(0) + t.left() / 16.0, x1 = x0 + t.w() / 16.0, post = at.blockX(0) + (t.left() + 15.5) / 16.0;
                    double z = at.blockZ(0) + t.planeZ() / 16.0, y0 = at.y() + 1 + 2 * map.level(tileX, tileY), y1 = y0 + t.h() / 16.0;
                    int bz = Mth.floor(z);
                    double dz = z - bz;
                    for (int bx = Mth.floor(x0); bx < Mth.ceil(x1); bx++) {
                        for (int by = (int) y0; by < y0 + 3; by++) {
                            double top = Math.min(1, y1 - by);
                            if (top <= 0) continue;
                            var seen = net.minecraft.world.phys.shapes.Shapes.box(Math.max(0, x0 - bx), 0, Math.max(0, dz - 0.12),
                                    Math.min(1, x1 - bx), top, Math.min(1, dz + 0.12));
                            double p0 = Math.max(0, post - 0.1 - bx), p1 = Math.min(1, post + 0.1 - bx);
                            var walked = p1 > p0 ? net.minecraft.world.phys.shapes.Shapes.box(p0, 0, Math.max(0, dz - 0.1), p1, 1, Math.min(1, dz + 0.1))
                                    : net.minecraft.world.phys.shapes.Shapes.empty();
                            shapes.put(new BlockPos(bx, by, bz), new net.minecraft.world.phys.shapes.VoxelShape[]{seen, walked});
                        }
                    }
                }
            }
            signShapes = shapes;
        }
        var s = shapes.get(pos);
        return s == null ? null : s[collision ? 1 : 0];
    }

    /** The signpost out of the playground read (map 95's "Basil Sign": signs.message_100). */
    public static void readSign(ServerPlayer player) {
        OmoriMessages.show(player, Component.translatable("headspace." + OmoriMod.MOD_ID + ".sign"));
    }

    /** FOREST PLAYGROUND's mirror: from just in front of it, facing it, OMORI alone in it (event 51, CE 403). */
    public static void useMirror(ServerPlayer player) {
        // (The LOST DATA in it, ForestStory: it gives it.)
        if (ForestStory.mirror(player)) {
            return;
        }
        int id = mapAt(player.getX(), player.getY(), player.getZ());
        float x = tileX(id, player.getX()), y = tileY(id, player.getZ());
        float side = mirrorSide(player);
        if (side >= 0 && (side < 60 || side > 300)) {
            WhiteSpaceStory.play(player, Scene.MIRROR);
        } else {
            OmoriMessages.show(player, Component.translatable("headspace." + OmoriMod.MOD_ID + ".mirror"));
        }
    }

    /**
     * Whether the player is by FOREST PLAYGROUND's mirror (within 3 blocks of it, any side): how far (degrees, 0..360)
     * the way they look is turned from the mirror; else -1.
     */
    public static float mirrorSide(net.minecraft.world.entity.player.Player player) {
        if (mapAt(player.getX(), player.getY(), player.getZ()) != PLAYGROUND) {
            return -1;
        }
        HsWorld.Placement at = HsWorld.placement(PLAYGROUND);
        double mx = at.blockX(MIRROR_X) + 1, mz = at.blockZ(MIRROR_Y) + 1, dx = mx - player.getX(), dz = mz - player.getZ();
        if (dx * dx + dz * dz > 9 || dx * dx + dz * dz < 0.01) {
            return -1;
        }
        float toMirror = (float) Math.toDegrees(Math.atan2(-dx, dz));
        return Mth.positiveModulo(player.getYRot() - toMirror, 360);
    }

    @Nullable
    public static HsFear fearOf(ServerPlayer player) {
        int id = mapAt(player.getX(), player.getY(), player.getZ());
        return id < 0 ? null : HsFear.in(id, tileX(id, player.getX()), tileY(id, player.getZ()));
    }

    // ---------------------------------------------------------------- ladders up to the sky, and fears overcome

    /** Whether a map in the sky's tile is where its ladder from below comes up (no wall there). */
    private static boolean ladderTop(int id, int tx, int ty) {
        for (int[] s : HsWorld.SKY) {
            if (s[1] == id && tx == s[5] && ty == s[6] + 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * The ladders up to maps in the sky (HsWorld.SKY): climbable blocks from the ground at their foot up to the map
     * above's edge (just south of it), on both of the foot tile's columns.
     */
    private static void placeLadders(ServerLevel level, int id) {
        for (int[] s : HsWorld.SKY) {
            if (s[0] != id && s[1] != id) {
                continue;
            }
            HsWorld.Placement below = HsWorld.placement(s[0]), above = HsWorld.placement(s[1]);
            if (below == null || above == null) {
                continue;
            }
            int bottom = below.y() + 1 + 2 * map(s[0]).level(s[2], s[3]), top = above.y() + 1;
            for (int dx = 0; dx < 2; dx++) {
                // Its tile kept clear (over its top, and beside it, from the ground up): the way out onto the map above.
                for (int y = bottom; y < top + 4; y++) {
                    for (int dz = y < top ? 1 : 0; dz < 2; dz++) {
                        BlockPos over = new BlockPos(below.blockX(s[2]) + dx, y, below.blockZ(s[3]) + dz);
                        if (!level.getBlockState(over).isAir()) {
                            level.setBlock(over, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
                for (int y = bottom; y < top; y++) {
                    BlockPos pos = new BlockPos(below.blockX(s[2]) + dx, y, below.blockZ(s[3]));
                    if (!level.getBlockState(pos).is(HeadspaceBlocks.LADDER.get())) {
                        level.setBlock(pos, HeadspaceBlocks.LADDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** How many times its picture's height the ladder up to OTHERWORLD (map 117) is: drawn so, and climbed so. */
    public static final int TALL_LADDER = 2;

    /**
     * The ladder up to OTHERWORLD (map 117's: a thing, HsMap.Thing.ladder): climbable where it is drawn, from the ground at
     * its foot up to its top (TALL_LADDER times its picture's height), from its south side.
     */
    private static void placeTallLadder(ServerLevel level, int id) {
        HsMap map = map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        for (HsMap.Thing t : map.things) {
            if (!t.ladder()) {
                continue;
            }
            int bottom = tallLadderBottom(id, t), top = bottom + t.h() * TALL_LADDER / 16;
            int z = at.blockZ(0) + Math.floorDiv(t.planeZ(), 16);
            for (int x = at.blockX(0) + Math.floorDiv(t.left(), 16); x <= at.blockX(0) + Math.floorDiv(t.left() + t.w() - 1, 16); x++) {
                for (int y = bottom; y < top; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).is(HeadspaceBlocks.LADDER.get())) {
                        level.setBlock(pos, HeadspaceBlocks.LADDER.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }

    /** Where a map's tall ladder stands (its foot: the first block over the ground, blocks). */
    public static int tallLadderBottom(int id, HsMap.Thing t) {
        return HsWorld.placement(id).y() + 1 + 2 * map(id).level(Math.floorDiv(t.left() + t.w() / 2, 32), Math.floorDiv(t.planeZ(), 32));
    }

    /** The map's tall ladder (HsMap.Thing.ladder), or null. */
    @Nullable
    public static HsMap.Thing tallLadder(int id) {
        for (HsMap.Thing t : map(id).things) {
            if (t.ladder()) {
                return t;
            }
        }
        return null;
    }

    /**
     * Whether the player has overcome that fear in the Vast Forest (HEADSPACE: ModAttachments.FEARS_OVERCOME); not the
     * same as elsewhere ({@link #overcomeElsewhere}).
     */
    public static boolean overcome(net.minecraft.world.entity.player.Player player, HsFear.Kind kind) {
        return (player.getData(com.omori.omorimod.ModAttachments.FEARS_OVERCOME) & (1 << kind.ordinal())) != 0;
    }

    public static void setOvercome(ServerPlayer player, HsFear.Kind kind, boolean overcome) {
        int mask = player.getData(com.omori.omorimod.ModAttachments.FEARS_OVERCOME);
        mask = overcome ? mask | (1 << kind.ordinal()) : mask & ~(1 << kind.ordinal());
        player.setData(com.omori.omorimod.ModAttachments.FEARS_OVERCOME, mask);
        syncFears(player);
    }

    /**
     * Whether the player has overcome that fear everywhere else (the overworld; its arena: fear/FearArena,
     * ModAttachments.WORLD_FEARS_OVERCOME); overcome in the Vast Forest, it may still not be there, and the other way.
     */
    public static boolean overcomeElsewhere(net.minecraft.world.entity.player.Player player, HsFear.Kind kind) {
        return (player.getData(com.omori.omorimod.ModAttachments.WORLD_FEARS_OVERCOME) & (1 << kind.ordinal())) != 0;
    }

    public static void setOvercomeElsewhere(ServerPlayer player, HsFear.Kind kind, boolean overcome) {
        int mask = player.getData(com.omori.omorimod.ModAttachments.WORLD_FEARS_OVERCOME);
        player.setData(com.omori.omorimod.ModAttachments.WORLD_FEARS_OVERCOME,
                overcome ? mask | (1 << kind.ordinal()) : mask & ~(1 << kind.ordinal()));
    }

    private static void syncFears(ServerPlayer player) {
        net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player,
                new com.omori.omorimod.network.SyncFearsPayload(player.getData(com.omori.omorimod.ModAttachments.FEARS_OVERCOME)));
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if ((event.getTo() == LEVEL || event.getTo() == com.omori.omorimod.blackspace.BlackSpace.SEQUENCES)
                && event.getEntity() instanceof ServerPlayer player) {
            int id = mapAt(player.getX(), player.getY(), player.getZ());
            if (id >= 0) {
                ensureSoon(player.serverLevel(), id, player.getX(), player.getZ());
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            syncFears(player);
        }
        if (event.getEntity() instanceof ServerPlayer player && hasMaps(player.level())) {
            int id = mapAt(player.getX(), player.getY(), player.getZ());
            if (id >= 0) {
                ensureSoon(player.serverLevel(), id, player.getX(), player.getZ());
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ON_ARRIVAL.remove(event.getEntity().getUUID());
        TAKING.remove(event.getEntity().getUUID());
        SAID_AFRAID.remove(event.getEntity().getUUID());
    }

    /** A new server run (another world) builds again on the next visit. */
    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        BUILT.clear();
        LAYING.clear();
        ON_ARRIVAL.clear();
        TAKING.clear();
        SAID_AFRAID.clear();
    }
}
