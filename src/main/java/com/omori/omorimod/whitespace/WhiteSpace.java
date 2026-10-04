package com.omori.omorimod.whitespace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.WhiteSpaceIntroPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;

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

    /** OMORI's room, relative to where OMORI wakes up: map 87's events, x right and y down as x east and z south. */
    public static final Map<WhiteSpaceObject, BlockPos> ROOM = Map.of(
            WhiteSpaceObject.LAPTOP, new BlockPos(-1, 1, -1),
            WhiteSpaceObject.SKETCHBOOK, new BlockPos(1, 1, -1),
            WhiteSpaceObject.TISSUE_BOX, new BlockPos(1, 1, 1),
            WhiteSpaceObject.MEWO, new BlockPos(-2, 1, 2),
            WhiteSpaceObject.WHITE_DOOR, new BlockPos(-2, 1, -4),
            // It hangs from the ceiling, "wherever it is", drawn a tile lower than its event (28, 23).
            WhiteSpaceObject.LIGHTBULB, new BlockPos(0, 3, -3));

    private WhiteSpace() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** Puts OMORI's room back together where anything of it is missing. */
    public static void ensureRoom(ServerLevel level) {
        ROOM.forEach((object, pos) -> {
            Block block = WhiteSpaceBlocks.object(object);
            if (!level.getBlockState(pos).is(block)) {
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_ALL);
            }
            if (object == WhiteSpaceObject.WHITE_DOOR && !level.getBlockState(pos.above()).is(WhiteSpaceBlocks.WHITE_DOOR_TOP.get())) {
                level.setBlock(pos.above(), WhiteSpaceBlocks.WHITE_DOOR_TOP.get().defaultBlockState(), Block.UPDATE_ALL);
            }
        });
    }

    /** To WHITE SPACE, where OMORI wakes up. Remembers where the player was, unless it already was in WHITE SPACE. */
    public static void send(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        if (!isIn(player.level())) {
            player.setData(ModAttachments.WHITE_SPACE_RETURN, new ReturnPoint(player.level().dimension(),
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

    /** However a player gets there: the room is there, and omori players get OMORI's intro (every time). */
    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() == LEVEL && event.getEntity() instanceof ServerPlayer player) {
            ensureRoom(player.serverLevel());
            if (JuiceUtil.isOmori(player)) {
                PacketDistributor.sendToPlayer(player, WhiteSpaceIntroPayload.INSTANCE);
            }
        }
    }
}
