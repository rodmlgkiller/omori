package com.omori.omorimod.whitespace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.WhiteSpaceIntroPayload;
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
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * OMORI's WHITE SPACE: a dimension of endless white floor under a white sky (data/omori/dimension), with OMORI's room
 * in the middle, laid out as on OmoriSource map 87 around where OMORI wakes up (one tile = one block). Omori players
 * arriving get OMORI's "Welcome to White Space" intro (client/WhiteSpaceIntroScreen). For now /whitespace takes
 * players there and back.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class WhiteSpace {

    public static final ResourceKey<Level> LEVEL =
            ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "white_space"));

    /** Where OMORI wakes up (map 87, tile 28, 27), facing down (south). The floor is the layer below y 1. */
    public static final Vec3 SPAWN = new Vec3(0.5, 1, 0.5);
    public static final float SPAWN_YAW = 0;

    /** Where a thing of the room goes, and which way it faces. */
    public record Placement(BlockPos pos, Direction facing) {
    }

    /** Blocks per OMORI tile in the room's layout (the things keep their size: it only spreads them out). */
    public static final int TILE = 2;

    /**
     * OMORI's room, relative to where OMORI wakes up: map 87's events, x right and y down as x east and z south, a
     * tile every {@link #TILE} blocks. All of it faces OMORI's spot, as everything in OMORI faces the camera.
     */
    public static final Map<WhiteSpaceObject, Placement> ROOM = Map.of(
            WhiteSpaceObject.LAPTOP, new Placement(tile(-1, 1, -1), Direction.SOUTH),
            WhiteSpaceObject.SKETCHBOOK, new Placement(tile(1, 1, -1), Direction.SOUTH),
            WhiteSpaceObject.TISSUE_BOX, new Placement(tile(1, 1, 1), Direction.NORTH),
            WhiteSpaceObject.MEWO, new Placement(tile(-2, 1, 2), Direction.NORTH),
            WhiteSpaceObject.WHITE_DOOR, new Placement(tile(-2, 1, -4), Direction.SOUTH),
            // It hangs from the ceiling, "wherever it is", 3 blocks up, above its shadow (the "shadow" event, drawn
            // on the floor at tile 28, 25; see FloorDrawingBlock).
            WhiteSpaceObject.LIGHTBULB, new Placement(new BlockPos(0, 4, -4), Direction.SOUTH));

    /** The floor block under OMORI's spot, which draws OMORI's floor drawings. */
    public static final BlockPos FLOOR_DRAWING = new BlockPos(0, 0, 0);

    /** Where the room's things were before (one block a tile; the LIGHTBULB a block forward): cleared out of older worlds. */
    private static final BlockPos[] OLD_ROOM = {new BlockPos(-1, 1, -1), new BlockPos(1, 1, -1), new BlockPos(1, 1, 1),
            new BlockPos(-2, 1, 2), new BlockPos(-2, 1, -4), new BlockPos(-2, 2, -4), new BlockPos(0, 3, -3),
            new BlockPos(0, 4, -3)};

    private static BlockPos tile(int x, int y, int z) {
        return new BlockPos(x * TILE, y, z * TILE);
    }

    /** Who comes back from NEIGHBOR'S ROOM (no arrival then, as in OMORI: just the white fading). */
    private static final Set<UUID> SKIP_ARRIVAL = new HashSet<>();
    /** Who is being shown their arrival (sent it, not told it is over yet): not sitting down meanwhile (sit/Sitting). */
    private static final Set<UUID> ARRIVING = new HashSet<>();

    private WhiteSpace() {
    }

    /** Whether {@code player} is being shown its arrival in WHITE SPACE now. */
    public static boolean arriving(net.minecraft.world.entity.player.Player player) {
        return ARRIVING.contains(player.getUUID());
    }

    /** Its arrival over (played or skipped, WhiteSpaceStory). */
    static void arrived(ServerPlayer player) {
        ARRIVING.remove(player.getUUID());
    }

    /** The player's next arrival in WHITE SPACE has no intro. */
    public static void skipNextArrival(ServerPlayer player) {
        SKIP_ARRIVAL.add(player.getUUID());
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Puts OMORI's room back together where anything of it is missing. */
    public static void ensureRoom(ServerLevel level) {
        for (BlockPos old : OLD_ROOM) {
            if (level.getBlockState(old).getBlock() instanceof WhiteSpaceObjectBlock || level.getBlockState(old).getBlock() instanceof WhiteDoorTopBlock) {
                level.setBlock(old, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }
        if (!level.getBlockState(FLOOR_DRAWING).is(WhiteSpaceBlocks.FLOOR_DRAWING.get())) {
            level.setBlock(FLOOR_DRAWING, WhiteSpaceBlocks.FLOOR_DRAWING.get().defaultBlockState(), Block.UPDATE_ALL);
        }
        ROOM.forEach((object, placement) -> {
            BlockPos pos = placement.pos();
            BlockState state = WhiteSpaceBlocks.object(object).defaultBlockState().setValue(WhiteSpaceObjectBlock.FACING, placement.facing());
            if (object == WhiteSpaceObject.WHITE_DOOR && !level.getBlockState(pos.above()).equals(WhiteDoorTopBlock.facing(placement.facing()))) {
                // The top first: a door without it would remove itself.
                level.setBlock(pos.above(), WhiteDoorTopBlock.facing(placement.facing()), Block.UPDATE_CLIENTS);
            }
            if (!level.getBlockState(pos).equals(state)) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
            }
        });
    }

    /**
     * To WHITE SPACE, where OMORI wakes up. Remembers where the player was, unless it already was in WHITE SPACE (or
     * NEIGHBOR'S ROOM, the Vast Forest, BLACK SPACE).
     */
    public static void send(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        if (!isIn(player.level()) && !NeighborsRoom.isIn(player.level()) && !Headspace.isIn(player.level())
                && !com.omori.omorimod.blackspace.BlackSpace.anywhere(player.level())) {
            // (Beaten in a fear's arena: back where it was before it, never to the arena, nobody there any more.)
            ReturnPoint before = com.omori.omorimod.fear.FearArena.isIn(player.level()) ? player.getData(ModAttachments.FEAR_ARENA_RETURN)
                    // (And in SOMETHING's corridor: where it was taken from.)
                    : com.omori.omorimod.stalker.SomethingChase.isIn(player.level()) ? player.getData(ModAttachments.SOMETHING_RETURN) : ReturnPoint.NONE;
            player.setData(ModAttachments.WHITE_SPACE_RETURN, before.known() ? before : new ReturnPoint(player.level().dimension(),
                    player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        }
        ensureRoom(level);
        player.teleportTo(level, SPAWN.x, SPAWN.y, SPAWN.z, SPAWN_YAW, 0);
    }

    /** Back to where the player was before WHITE SPACE (or to the world spawn). */
    public static void leave(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.WHITE_SPACE_RETURN);
        ServerLevel level = back.known() ? player.server.getLevel(back.dimension()) : null;
        if (level == null) {
            level = player.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, level.getSharedSpawnAngle(), 0);
        } else {
            player.teleportTo(level, back.x(), back.y(), back.z(), back.yRot(), back.xRot());
        }
        player.setData(ModAttachments.WHITE_SPACE_RETURN, ReturnPoint.NONE);
    }

    /**
     * However a player gets there: the room is there, everyone is NEUTRAL again, omori players get OMORI's intro (every
     * time), and a knife that hadn't landed yet falls again.
     */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getFrom() == LEVEL && event.getEntity() instanceof ServerPlayer player) {
            WhiteSpaceStory.forget(player);
            ARRIVING.remove(player.getUUID());
        }
        if (event.getTo() == LEVEL && event.getEntity() instanceof ServerPlayer player) {
            ensureRoom(player.serverLevel());
            // Nobody feels anything there.
            EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
            if (JuiceUtil.isOmori(player) && !SKIP_ARRIVAL.remove(player.getUUID())) {
                // The long arrival only the first time (map 999's first page), the short one after.
                WhiteSpaceProgress progress = player.getData(ModAttachments.WHITE_SPACE_PROGRESS);
                PacketDistributor.sendToPlayer(player, new WhiteSpaceIntroPayload(!progress.introSeen()));
                ARRIVING.add(player.getUUID());
                player.setData(ModAttachments.WHITE_SPACE_PROGRESS, progress.withIntroSeen());
            }
            WhiteSpaceStory.resume(player);
        }
    }

    /** Also when the world starts, so a room from an older version is brought up to date even if nobody arrives. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        ServerLevel level = event.getServer().getLevel(LEVEL);
        if (level != null) {
            ensureRoom(level);
        }
    }

    /** A door left open by a player who leaves the game closes. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            WhiteSpaceStory.forget(player);
            ARRIVING.remove(player.getUUID());
        }
    }

    /** And for a player who comes back into the game already there (no intro: they never left). */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isIn(player.level())) {
            ensureRoom(player.serverLevel());
            WhiteSpaceStory.resume(player);
        }
    }
}
