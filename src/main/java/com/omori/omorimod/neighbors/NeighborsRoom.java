package com.omori.omorimod.neighbors;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * OMORI's NEIGHBOR'S ROOM (OmoriSource map 88), where the WHITE DOOR leads: a room floating in space (its own
 * dimension, data/omori/dimension/neighbors_room), built here from the map, 2 blocks a tile. OMORI's tile (tx, ty) is
 * block x 2 * (tx - 15), z 2 * (ty - 18); the floor (tiles 8 to 21, 14 to 22) is at y 0, the wall is 7 blocks high
 * at z -9 (as in the map: 6 of wall over the counter) with the counter of drawers along it, the big yellow cat looks
 * over it, and the rainbow stairs go up from where they start in the map (tile row 15) to the door on its top, into
 * a niche in the wall (they can't be as steep as OMORI's). WHITE SPACE's door at the bottom of the room goes back.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class NeighborsRoom {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "neighbors_room"));

    /** Where OMORI comes in (tile 15, 22), facing up the room. */
    public static final Vec3 ARRIVAL = new Vec3(1.0, 1, 9.0);
    public static final float ARRIVAL_YAW = 180;

    public static final int WEST = -14, EAST = 13, NORTH = -8, SOUTH = 9, WALL_Z = -9, WALL_HEIGHT = 7;
    /** The stairs' columns (tiles 19 and 20), where they start (the front of tile row 15) and the counter's row. */
    public static final int STAIRS_WEST = 8, STAIRS_EAST = 11, STAIRS_FRONT = -5, COUNTER_Z = -8;
    /** The stairs' top step, and the niche's back wall where the door is. */
    public static final int STAIRS_TOP = STAIRS_FRONT - (WALL_HEIGHT - 1), NICHE_BACK = STAIRS_TOP - 1;
    /** WHITE SPACE's door, in the floor's notch at the bottom (tile 15, 23). */
    public static final int EXIT_Z = 10, EXIT_WEST = 0, EXIT_EAST = 1;

    /** A thing of the room, where it goes and which way it faces. */
    public record Placement(WhiteSpaceObject object, BlockPos pos, Direction facing) {
    }

    public static final List<Placement> THINGS = List.of(
            // On the counter (tiles 12 to 17, 21 of row 13).
            new Placement(WhiteSpaceObject.NR_PHOTO, new BlockPos(-6, 2, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TOASTER, new BlockPos(-2, 2, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_HEAD, new BlockPos(0, 2, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_PRESENT, new BlockPos(2, 2, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_BLENDER, new BlockPos(4, 2, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_POT_PLANT, new BlockPos(12, 2, COUNTER_Z), Direction.SOUTH),
            // On the wall and over it.
            new Placement(WhiteSpaceObject.NR_CLOCK, new BlockPos(-4, 3, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_LEAVES, new BlockPos(0, WALL_HEIGHT + 1, WALL_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_CAT, new BlockPos(2, WALL_HEIGHT + 1, WALL_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TOP_DOOR, new BlockPos(9, WALL_HEIGHT + 1, NICHE_BACK), Direction.SOUTH),
            // The stairs: SNAKE on them (tile row 14), their posts at the bottom and the top.
            new Placement(WhiteSpaceObject.NR_SNAKE, new BlockPos(10, 4, STAIRS_FRONT - 2), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_POST, new BlockPos(STAIRS_WEST, 1, STAIRS_FRONT + 1), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_POST, new BlockPos(STAIRS_EAST, 1, STAIRS_FRONT + 1), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_POST, new BlockPos(STAIRS_WEST, WALL_HEIGHT + 1, STAIRS_TOP), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_POST, new BlockPos(STAIRS_EAST, WALL_HEIGHT + 1, STAIRS_TOP), Direction.SOUTH),
            // On the floor.
            new Placement(WhiteSpaceObject.NR_FLOOR_DECOR, new BlockPos(WEST, 1, SOUTH), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TREE, new BlockPos(-12, 1, -7), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TABLE, new BlockPos(-12, 1, -2), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_BEAN, new BlockPos(-12, 2, -2), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_BASEBALL, new BlockPos(4, 1, -6), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TV, new BlockPos(10, 1, 6), Direction.NORTH),
            new Placement(WhiteSpaceObject.NR_TENTACLE, new BlockPos(-12, 1, 8), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_FLOWER, new BlockPos(12, 1, -4), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_FLOWER, new BlockPos(10, 1, 0), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_FLOWER, new BlockPos(-8, 1, 4), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_EXIT_DOOR, new BlockPos(EXIT_WEST, 1, EXIT_Z), Direction.NORTH));

    /** The table: 6 x 4 blocks (tiles 9 to 11, 17 and 18) from its corner. */
    public static final BlockPos TABLE = new BlockPos(-12, 1, -2);
    public static final int TABLE_W = 6, TABLE_D = 4;
    /** The cubby with the EYE (tile 11). */
    public static final BlockPos CUBBY = new BlockPos(-8, 1, COUNTER_Z);
    /** The CAT HOLE's window (tile 19, 18): its top-left floor block. */
    public static final BlockPos CAT_HOLE = new BlockPos(8, 0, 0);

    /** Where the room's blocks may be (anything of the room elsewhere in it is from an older room, and goes). */
    private static final BlockPos BOUNDS_MIN = new BlockPos(WEST - 2, 0, NICHE_BACK - 1), BOUNDS_MAX = new BlockPos(EAST + 2, 14, EXIT_Z + 2);

    private NeighborsRoom() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** The counter's blocks along the wall (none at the stairs): drawers, cupboards, and the EYE's cubby. */
    private static BlockState counter(int x) {
        if (x == CUBBY.getX()) {
            return NeighborsBlocks.CUBBY.get().defaultBlockState();
        }
        // Tiles 8, 9 (behind the tree), 17 and 18: chests of drawers, two blocks each; the rest cupboards.
        boolean chest = x <= -11 || x >= 4 && x <= 7;
        DrawerBlock.Kind kind = !chest ? DrawerBlock.Kind.CABINET
                : Math.floorMod(x, 2) == 0 ? DrawerBlock.Kind.CHEST_LEFT : DrawerBlock.Kind.CHEST_RIGHT;
        return NeighborsBlocks.DRAWER.get().defaultBlockState().setValue(DrawerBlock.KIND, kind);
    }

    private static boolean stairs(int x) {
        return x >= STAIRS_WEST && x <= STAIRS_EAST;
    }

    /** The room's blocks (but its things): floor, wall, counter, stairs, invisible walls, the big things' parts. */
    private static Map<BlockPos, BlockState> blocks() {
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        BlockState barrier = NeighborsBlocks.BARRIER.get().defaultBlockState();
        for (int x = WEST; x <= EAST; x++) {
            for (int z = NORTH; z <= SOUTH; z++) {
                blocks.put(new BlockPos(x, 0, z), NeighborsBlocks.FLOOR.get().defaultBlockState());
            }
            if (stairs(x)) {
                stairsColumn(blocks, x);
            } else {
                for (int y = 1; y <= WALL_HEIGHT; y++) {
                    blocks.put(new BlockPos(x, y, WALL_Z), NeighborsBlocks.WALL.get().defaultBlockState());
                }
                blocks.put(new BlockPos(x, 1, COUNTER_Z), counter(x));
                // Nobody walks along the top of the wall.
                for (int y = WALL_HEIGHT + 1; y <= WALL_HEIGHT + 3; y++) {
                    blocks.put(new BlockPos(x, y, WALL_Z), barrier);
                }
            }
            // The bottom edge, but for WHITE SPACE's door.
            if (x < EXIT_WEST || x > EXIT_EAST) {
                for (int y = 1; y <= 3; y++) {
                    blocks.put(new BlockPos(x, y, SOUTH + 1), barrier);
                }
            }
        }
        // The niche the stairs go up into: its sides and its back, with the door on top.
        for (int z = NICHE_BACK; z < WALL_Z; z++) {
            for (int y = 1; y <= WALL_HEIGHT; y++) {
                blocks.put(new BlockPos(STAIRS_WEST - 1, y, z), NeighborsBlocks.WALL.get().defaultBlockState());
                blocks.put(new BlockPos(STAIRS_EAST + 1, y, z), NeighborsBlocks.WALL.get().defaultBlockState());
            }
            for (int y = WALL_HEIGHT + 1; y <= WALL_HEIGHT + 3; y++) {
                blocks.put(new BlockPos(STAIRS_WEST - 1, y, z), barrier);
                blocks.put(new BlockPos(STAIRS_EAST + 1, y, z), barrier);
            }
        }
        for (int x = STAIRS_WEST; x <= STAIRS_EAST; x++) {
            for (int y = 1; y <= WALL_HEIGHT; y++) {
                blocks.put(new BlockPos(x, y, NICHE_BACK), NeighborsBlocks.WALL.get().defaultBlockState());
            }
            for (int y = WALL_HEIGHT + 1; y <= WALL_HEIGHT + 3; y++) {
                if (x != 9 || y != WALL_HEIGHT + 1) {
                    blocks.put(new BlockPos(x, y, NICHE_BACK), NeighborsBlocks.DOOR_PART.get().defaultBlockState());
                }
            }
        }
        // WHITE SPACE's door in the notch (its own block is a thing), and invisible walls behind it.
        for (int x = EXIT_WEST; x <= EXIT_EAST; x++) {
            blocks.put(new BlockPos(x, 0, EXIT_Z), NeighborsBlocks.FLOOR.get().defaultBlockState());
            for (int y = 1; y <= 2; y++) {
                if (x != EXIT_WEST || y != 1) {
                    blocks.put(new BlockPos(x, y, EXIT_Z), NeighborsBlocks.EXIT_PART.get().defaultBlockState());
                }
            }
            blocks.put(new BlockPos(x, 3, EXIT_Z), barrier);
            for (int y = 1; y <= 3; y++) {
                blocks.put(new BlockPos(x, y, EXIT_Z + 1), barrier);
            }
        }
        for (int z = NORTH; z <= SOUTH + 1; z++) {
            for (int y = 1; y <= 3; y++) {
                blocks.put(new BlockPos(WEST - 1, y, z), barrier);
                blocks.put(new BlockPos(EAST + 1, y, z), barrier);
            }
        }
        // The CAT HOLE: a window in the floor.
        for (int q = 0; q < 4; q++) {
            blocks.put(CAT_HOLE.offset(q % 2, 0, q / 2), NeighborsBlocks.WINDOW.get().defaultBlockState().setValue(WindowBlock.QUADRANT, q));
        }
        for (int x = 0; x < TABLE_W; x++) {
            for (int z = 0; z < TABLE_D; z++) {
                if (x != 0 || z != 0) {
                    blocks.put(TABLE.offset(x, 0, z), NeighborsBlocks.TABLE_PART.get().defaultBlockState());
                }
            }
        }
        return blocks;
    }

    /** A column of the stairs: step k (0 at the bottom) at z STAIRS_FRONT - k, y 1 + k, full blocks under it. */
    private static void stairsColumn(Map<BlockPos, BlockState> blocks, int x) {
        StepBlock.Side side = x == STAIRS_WEST ? StepBlock.Side.LEFT : x == STAIRS_EAST ? StepBlock.Side.RIGHT : StepBlock.Side.MIDDLE;
        for (int k = 0; k < WALL_HEIGHT; k++) {
            int z = STAIRS_FRONT - k;
            for (int y = 1; y <= 1 + k; y++) {
                blocks.put(new BlockPos(x, y, z), NeighborsBlocks.STEP.get().defaultBlockState().setValue(StepBlock.STEP, k)
                        .setValue(StepBlock.PART, y == 1 + k ? StepBlock.Part.STAIR : StepBlock.Part.FULL)
                        .setValue(StepBlock.SIDE, side));
            }
        }
    }

    /** Whether a block is one of the room's (or one of its things). */
    private static boolean roomBlock(BlockState state) {
        Block block = state.getBlock();
        return block == NeighborsBlocks.FLOOR.get() || block == NeighborsBlocks.WALL.get() || block instanceof DrawerBlock
                || block instanceof CubbyBlock || block instanceof StepBlock || block instanceof RoomPartBlock
                || block instanceof WindowBlock || block instanceof WhiteSpaceObjectBlock object
                && object.object().place() == WhiteSpaceObject.Place.NEIGHBORS_ROOM;
    }

    /**
     * Puts the room together where anything of it is missing or different, and clears what an older room had
     * elsewhere (it keeps what the drawers hold and the TOAST).
     */
    public static void ensureRoom(ServerLevel level) {
        Map<BlockPos, BlockState> blocks = blocks();
        Map<BlockPos, Placement> things = new HashMap<>();
        THINGS.forEach(thing -> things.put(thing.pos(), thing));
        for (BlockPos pos : BlockPos.betweenClosed(BOUNDS_MIN, BOUNDS_MAX)) {
            BlockState current = level.getBlockState(pos);
            Placement thing = things.get(pos);
            BlockState wanted = blocks.get(pos);
            if (thing != null) {
                Block block = WhiteSpaceBlocks.object(thing.object());
                if (!current.is(block) || current.getValue(WhiteSpaceObjectBlock.FACING) != thing.facing()) {
                    level.setBlock(pos, block.defaultBlockState().setValue(WhiteSpaceObjectBlock.FACING, thing.facing()), Block.UPDATE_ALL);
                }
            } else if (wanted != null) {
                // Drawers keep their contents while they are the same kind.
                boolean sameDrawer = wanted.getBlock() instanceof DrawerBlock && current.is(wanted.getBlock())
                        && current.getValue(DrawerBlock.KIND) == wanted.getValue(DrawerBlock.KIND);
                if (!sameDrawer && !current.equals(wanted)) {
                    level.setBlock(pos.immutable(), wanted, Block.UPDATE_CLIENTS);
                }
            } else if (roomBlock(current)) {
                level.setBlock(pos.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Through the WHITE DOOR: in at the bottom of the room. The way back home (ReturnPoint) is kept. */
    public static void arrive(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        ensureRoom(level);
        player.teleportTo(level, ARRIVAL.x, ARRIVAL.y, ARRIVAL.z, ARRIVAL_YAW, 0);
    }

    /** Back to WHITE SPACE (map 87, tile 26, 24: just in front of its door, facing down), without its arrival. */
    public static void backToWhiteSpace(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(WhiteSpace.LEVEL);
        if (level == null) {
            return;
        }
        WhiteSpace.ensureRoom(level);
        WhiteSpace.skipNextArrival(player);
        Vec3 door = Vec3.atBottomCenterOf(WhiteSpace.ROOM.get(WhiteSpaceObject.WHITE_DOOR).pos()).add(0, 0, 2);
        player.teleportTo(level, door.x, door.y, door.z, 0, 0);
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().getLevel(LEVEL);
        if (level != null) {
            ensureRoom(level);
        }
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() == LEVEL && event.getEntity() instanceof ServerPlayer player) {
            ensureRoom(player.serverLevel());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isIn(player.level())) {
            ensureRoom(player.serverLevel());
        }
    }
}
