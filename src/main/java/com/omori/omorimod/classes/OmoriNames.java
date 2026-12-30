package com.omori.omorimod.classes;

import com.omori.omorimod.OmoriMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * OMORI players (but one seen as of no OMORI class, OmoriUnmask) in the player list (OmoriNamesConfig.tabList), and in
 * the chat and every message naming them: deaths, joining, their skills... (OmoriNamesConfig.chat: their display
 * name): their own name struck through in gray, the name OMORI players go by after it. Told again when a player's class
 * changes (ClassUtil.sync) or the config does. (Their name tags: client/OmoriNameTags.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriNames {

    private OmoriNames() {
    }

    /** Its own name struck through in gray, the name OMORI players go by after it. */
    public static Component struck(Player player) {
        return Component.empty()
                .append(Component.literal(player.getGameProfile().getName()).withStyle(ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH))
                .append(" ")
                .append(Component.literal(OmoriNamesConfig.name()));
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        Player player = event.getEntity();
        if (!com.omori.omorimod.twoside.MirrorOmori.is(player) && OmoriNamesConfig.tabList() && OmoriUnmask.looksOmori(player)) {
            event.setDisplayName(struck(player));
        }
    }

    @SubscribeEvent
    public static void onName(PlayerEvent.NameFormat event) {
        Player player = event.getEntity();
        if (!com.omori.omorimod.twoside.MirrorOmori.is(player) && OmoriNamesConfig.chat() && OmoriUnmask.looksOmori(player)) {
            event.setDisplayname(struck(player));
        }
    }

    /** Every player's name in the list, the chat and messages worked out again. */
    public static void refreshAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.refreshTabListName();
            player.refreshDisplayName();
        }
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
    public static final class ConfigChanges {

        private ConfigChanges() {
        }

        @SubscribeEvent
        public static void onReload(ModConfigEvent.Reloading event) {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (event.getConfig().getSpec() == OmoriNamesConfig.SPEC && server != null) {
                server.execute(() -> refreshAll(server));
            }
        }
    }
}
