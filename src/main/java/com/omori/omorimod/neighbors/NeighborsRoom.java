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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI's NEIGHBOR'S ROOM (OmoriSource map 88), where the WHITE DOOR leads: a room floating in space (its own
 * dimension, data/omori/dimension/neighbors_room), built here from the map, 2 blocks a tile. OMORI's tile (tx, ty) is
 * block x 2 * (tx - 15), z 2 * (ty - 18); the floor (tiles 8 to 21, 14 to 22) is at y 0, the wall (tiles 10 to 13) is
 * 8 blocks high at z -9 with the counter of drawers along it, the rainbow stairs go up to the door on its top, and
 * the big yellow cat looks over it. Leaving by the bottom of the room goes back to WHITE SPACE.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class NeighborsRoom {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "neighbors_room"));

    /** Where OMORI comes in (tile 15, 22), facing up the room. */
    public static final Vec3 ARRIVAL = new Vec3(1.0, 1, 9.0);
    public static final float ARRIVAL_YAW = 180;

    public static final int WEST = -14, EAST = 13, NORTH = -8, SOUTH = 9, WALL_Z = -9, WALL_HEIGHT = 8;
    /** The stairs' columns (tiles 19 and 20), and the counter's row. */
    public static final int STAIRS_WEST = 8, STAIRS_EAST = 11, COUNTER_Z = -8;
    /** The way back to WHITE SPACE: the floor's notch at the bottom (tile 15, 23). */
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
            new Placement(WhiteSpaceObject.NR_CLOCK, new BlockPos(-4, 5, COUNTER_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_LEAVES, new BlockPos(0, WALL_HEIGHT + 1, WALL_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_CAT, new BlockPos(2, WALL_HEIGHT + 1, WALL_Z), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TOP_DOOR, new BlockPos(9, WALL_HEIGHT + 1, WALL_Z), Direction.SOUTH),
            // On the floor.
            new Placement(WhiteSpaceObject.NR_TREE, new BlockPos(-12, 1, -7), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TABLE, new BlockPos(-12, 1, -2), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_BEAN, new BlockPos(-12, 2, -2), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_BASEBALL, new BlockPos(4, 1, -6), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_SNAKE, new BlockPos(12, 1, -1), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_CAT_HOLE, new BlockPos(8, 1, 0), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_TV, new BlockPos(10, 1, 6), Direction.NORTH),
            new Placement(WhiteSpaceObject.NR_TENTACLE, new BlockPos(-12, 1, 8), Direction.NORTH),
            new Placement(WhiteSpaceObject.NR_PLANT, new BlockPos(12, 1, -4), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_FLOWER, new BlockPos(10, 1, 1), Direction.SOUTH),
            new Placement(WhiteSpaceObject.NR_FLOWER, new BlockPos(-8, 1, 4), Direction.SOUTH));

    /** The table: 6 x 4 blocks (tiles 9 to 11, 17 and 18) from its corner. */
    public static final BlockPos TABLE = new BlockPos(-12, 1, -2);
    public static final int TABLE_W = 6, TABLE_D = 4;
    /** The cubby with the EYE (tile 11). */
    public static final BlockPos CUBBY = new BlockPos(-8, 1, COUNTER_Z);

    /** Who is on the doorstep (asked once each time). */
    private static final Set<UUID> ON_DOORSTEP = new HashSet<>();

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

    /** Puts the room together where anything of it is missing (it keeps what the drawers hold and the TOAST). */
    public static void ensureRoom(ServerLevel level) {
        List<BlockPos> barriers = new ArrayList<>();
        for (int x = WEST; x <= EAST; x++) {
            for (int z = NORTH; z <= SOUTH; z++) {
                set(level, new BlockPos(x, 0, z), NeighborsBlocks.FLOOR.get().defaultBlockState());
            }
            for (int y = 1; y <= WALL_HEIGHT; y++) {
                set(level, new BlockPos(x, y, WALL_Z), NeighborsBlocks.WALL.get().defaultBlockState());
            }
            boolean stairs = x >= STAIRS_WEST && x <= STAIRS_EAST;
            if (!stairs) {
                BlockPos pos = new BlockPos(x, 1, COUNTER_Z);
                BlockState counter = counter(x);
                if (!level.getBlockState(pos).is(counter.getBlock()) || counter.hasProperty(DrawerBlock.KIND)
                        && level.getBlockState(pos).getValue(DrawerBlock.KIND) != counter.getValue(DrawerBlock.KIND)) {
                    level.setBlock(pos, counter, Block.UPDATE_ALL);
                }
                // Nobody walks along the top of the wall.
                for (int y = WALL_HEIGHT + 1; y <= WALL_HEIGHT + 3; y++) {
                    barriers.add(new BlockPos(x, y, WALL_Z));
                }
            } else {
                stairs(level, x);
            }
            // The bottom edge, but for the notch back to WHITE SPACE.
            if (x < EXIT_WEST || x > EXIT_EAST) {
                for (int y = 1; y <= 3; y++) {
                    barriers.add(new BlockPos(x, y, SOUTH + 1));
                }
            }
        }
        for (int x = EXIT_WEST; x <= EXIT_EAST; x++) {
            set(level, new BlockPos(x, 0, EXIT_Z), NeighborsBlocks.FLOOR.get().defaultBlockState());
            for (int y = 1; y <= 3; y++) {
                barriers.add(new BlockPos(x, y, EXIT_Z + 1));
            }
        }
        for (int z = NORTH; z <= SOUTH + 1; z++) {
            for (int y = 1; y <= 3; y++) {
                barriers.add(new BlockPos(WEST - 1, y, z));
                barriers.add(new BlockPos(EAST + 1, y, z));
            }
        }
        // (Not where the room's things are: the cat and the leaves sit on the wall's top.)
        Set<BlockPos> things = new HashSet<>();
        THINGS.forEach(thing -> things.add(thing.pos()));
        barriers.stream().filter(pos -> !things.contains(pos))
                .forEach(pos -> set(level, pos, NeighborsBlocks.BARRIER.get().defaultBlockState()));
        // The door on the wall's top: its own block and its parts (4 x 4).
        for (int x = STAIRS_WEST; x <= STAIRS_EAST; x++) {
            for (int y = WALL_HEIGHT + 1; y <= WALL_HEIGHT + 4; y++) {
                if (x != 9 || y != WALL_HEIGHT + 1) {
                    set(level, new BlockPos(x, y, WALL_Z), NeighborsBlocks.DOOR_PART.get().defaultBlockState());
                }
            }
        }
        for (int x = 0; x < TABLE_W; x++) {
            for (int z = 0; z < TABLE_D; z++) {
                if (x != 0 || z != 0) {
                    set(level, TABLE.offset(x, 0, z), NeighborsBlocks.TABLE_PART.get().defaultBlockState());
                }
            }
        }
        for (Placement thing : THINGS) {
            BlockState current = level.getBlockState(thing.pos());
            Block block = WhiteSpaceBlocks.object(thing.object());
            if (!current.is(block) || current.getValue(WhiteSpaceObjectBlock.FACING) != thing.facing()) {
                level.setBlock(thing.pos(), block.defaultBlockState().setValue(WhiteSpaceObjectBlock.FACING, thing.facing()),
                        Block.UPDATE_ALL);
            }
        }
    }

    /** A column of the stairs: step k (0 at the bottom) at z -1 - k, y 1 + k, full blocks under it. */
    private static void stairs(ServerLevel level, int x) {
        StepBlock.Side side = x == STAIRS_WEST ? StepBlock.Side.LEFT : x == STAIRS_EAST ? StepBlock.Side.RIGHT : StepBlock.Side.MIDDLE;
        for (int k = 0; k < WALL_HEIGHT; k++) {
            int z = -1 - k;
            for (int y = 1; y <= 1 + k; y++) {
                set(level, new BlockPos(x, y, z), NeighborsBlocks.STEP.get().defaultBlockState().setValue(StepBlock.STEP, k)
                        .setValue(StepBlock.PART, y == 1 + k ? StepBlock.Part.STAIR : StepBlock.Part.FULL)
                        .setValue(StepBlock.SIDE, side));
            }
        }
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state) {
        if (!level.getBlockState(pos).equals(state)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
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

    /** Walking onto the notch at the bottom: "Do you want to go back to WHITE SPACE?" (once each time). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        boolean onDoorstep = isIn(player.level()) && player.getBlockZ() >= EXIT_Z
                && player.getBlockX() >= EXIT_WEST && player.getBlockX() <= EXIT_EAST;
        if (!onDoorstep) {
            ON_DOORSTEP.remove(player.getUUID());
        } else if (ON_DOORSTEP.add(player.getUUID())) {
            NeighborsStory.atExit(player);
        }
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
