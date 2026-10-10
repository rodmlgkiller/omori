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
 * OMORI players in the player list (OmoriNamesConfig.tabList): their own name struck through in gray, the name OMORI
 * players go by after it. Told again when a player's class changes (ClassUtil.sync) or the config does. (Their name
 * tags: client/OmoriNameTags.)
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriNames {

    private OmoriNames() {
    }

    @SubscribeEvent
    public static void onTabListName(PlayerEvent.TabListNameFormat event) {
        Player player = event.getEntity();
        if (OmoriNamesConfig.tabList() && ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            event.setDisplayName(Component.empty()
                    .append(Component.literal(player.getGameProfile().getName()).withStyle(ChatFormatting.GRAY, ChatFormatting.STRIKETHROUGH))
                    .append(" ")
                    .append(Component.literal(OmoriNamesConfig.name())));
        }
    }

    /** Every player's name in the list worked out again. */
    public static void refreshAll(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.refreshTabListName();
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
