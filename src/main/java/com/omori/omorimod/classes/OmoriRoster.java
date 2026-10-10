package com.omori.omorimod.classes;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.OmoriRosterPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Who is OMORI and how each looks, told to everyone (OmoriRosterPayload) when a player's class or avatar changes
 * (ClassUtil.sync, AvatarPayload.sync) or someone leaves: the player list shows their faces as they look
 * (mixin/client/PlayerTabOverlayMixin, OmoriNamesConfig.tabListFace).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriRoster {

    private OmoriRoster() {
    }

    public static void broadcast(MinecraftServer server) {
        broadcast(server, null);
    }

    private static void broadcast(MinecraftServer server, UUID leaving) {
        Map<UUID, Integer> avatars = new HashMap<>();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.getUUID().equals(leaving) && ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
                avatars.put(player.getUUID(), player.getData(ModAttachments.AVATAR).ordinal());
            }
        }
        PacketDistributor.sendToAllPlayers(new OmoriRosterPayload(avatars));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            broadcast(player.server, player.getUUID());
        }
    }
}
