package com.omori.omorimod.classes;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.CanPlayerSleepEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;

/**
 * OMORI and beds: it never sleeps ("OMORI doesn't need to sleep."), and no bed of any kind is its spawn point. The bed
 * a player had for one before becoming OMORI is kept aside (ModAttachments.BED_SPAWN) and given back when it stops being
 * OMORI.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriBeds {

    private OmoriBeds() {
    }

    private static boolean isOmori(Player player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }

    /** No sleeping. */
    @SubscribeEvent
    public static void onCanSleep(CanPlayerSleepEvent event) {
        ServerPlayer player = event.getEntity();
        if (isOmori(player)) {
            event.setProblem(Player.BedSleepingProblem.OTHER_PROBLEM);
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".no_sleep"));
        }
    }

    /** No bed for a spawn point (a bed sets it before it is slept in, whether it is or not). */
    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isOmori(player) && event.getNewSpawn() != null && !event.isForced()
                && isBed(player.server.getLevel(event.getSpawnLevel()), event.getNewSpawn(), player)) {
            event.setCanceled(true);
        }
    }

    private static boolean isBed(ServerLevel level, BlockPos pos, Player player) {
        return level != null && level.getBlockState(pos).isBed(level, pos, player);
    }

    /** Becoming OMORI (or OMORI already, a bed its spawn point from before): the bed kept aside, OMORI without one. */
    static void becameOmori(ServerPlayer player) {
        BlockPos bed = player.getRespawnPosition();
        if (bed == null || player.isRespawnForced() || !isBed(player.server.getLevel(player.getRespawnDimension()), bed, player)) {
            return;
        }
        player.setData(ModAttachments.BED_SPAWN, new ReturnPoint(player.getRespawnDimension(), bed.getX(), bed.getY(), bed.getZ(),
                player.getRespawnAngle(), 0));
        player.setRespawnPosition(Level.OVERWORLD, null, 0, false, false);
    }

    /** No longer OMORI: its bed from before is its spawn point again. */
    static void leftOmori(ServerPlayer player) {
        ReturnPoint bed = player.getData(ModAttachments.BED_SPAWN);
        if (!bed.known()) {
            return;
        }
        player.removeData(ModAttachments.BED_SPAWN);
        player.setRespawnPosition(bed.dimension(), BlockPos.containing(bed.x(), bed.y(), bed.z()), bed.yRot(), false, false);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isOmori(player)) {
            becameOmori(player);
        }
    }
}
