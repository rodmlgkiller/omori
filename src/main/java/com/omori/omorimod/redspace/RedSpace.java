package com.omori.omorimod.redspace;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * RED SPACE (dimension omori:red_space; OmoriSource map 465's place): nothing to stand on that can be seen (its floor,
 * RedSpaceBlocks.FLOOR, is invisible), dark red all round with OMORI's red hands (its parallax) on it, and realistic red
 * hands floating far off, big and small, drifting every way (client/RedSpaceClient). bs_listening plays.
 */
public final class RedSpace {

    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "red_space"));
    /** Where one arrives: on the floor (it is at y 0). */
    public static final Vec3 SPAWN = new Vec3(0.5, 1, 0.5);

    private RedSpace() {
    }

    public static boolean isIn(Level level) {
        return level.dimension() == LEVEL;
    }

    /** To RED SPACE (from wherever it is, which it will go back to). */
    public static void send(ServerPlayer player) {
        ServerLevel level = player.server.getLevel(LEVEL);
        if (level == null) {
            return;
        }
        if (!isIn(player.level())) {
            player.setData(ModAttachments.RED_SPACE_RETURN, new ReturnPoint(player.level().dimension(),
                    player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot()));
        }
        player.teleportTo(level, SPAWN.x, SPAWN.y, SPAWN.z, player.getYRot(), 0);
    }

    /** Back to where it was before RED SPACE (or to the world spawn). */
    public static void leave(ServerPlayer player) {
        ReturnPoint back = player.getData(ModAttachments.RED_SPACE_RETURN);
        ServerLevel level = back.known() ? player.server.getLevel(back.dimension()) : null;
        if (level == null) {
            level = player.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            player.teleportTo(level, spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5, level.getSharedSpawnAngle(), 0);
        } else {
            player.teleportTo(level, back.x(), back.y(), back.z(), back.yRot(), back.xRot());
        }
        player.setData(ModAttachments.RED_SPACE_RETURN, ReturnPoint.NONE);
    }
}
