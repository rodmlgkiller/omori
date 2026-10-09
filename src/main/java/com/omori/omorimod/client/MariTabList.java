package com.omori.omorimod.client;

import com.mojang.authlib.GameProfile;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.mixin.client.ClientPacketListenerAccessor;
import com.omori.omorimod.network.MariTabPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.PlayerTeam;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.UUID;

/**
 * Each OMORI sees its "Mari?" in its player list (Tab), as one more player there. She is shown the way the game shows
 * its OMORI, whatever the server's rules make of that: OMORI's team (its prefix, colour and place in the list), its
 * game mode, its ping; her own skin's face. TOAST, "(TOAST)" after her name.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class MariTabList {

    private static final UUID ID = UUID.nameUUIDFromBytes("omori:mari".getBytes(StandardCharsets.UTF_8));
    private static final PlayerSkin SKIN = new PlayerSkin(OmoriSprites.rl("textures/entity/mari.png"), null, null, null,
            PlayerSkin.Model.SLIM, true);

    private static boolean present, toast;
    @Nullable
    private static Entry entry;

    static {
        MariTabPayload.clientHandler = payload -> {
            present = payload.present();
            toast = payload.toast();
        };
    }

    private MariTabList() {
    }

    /** For tests: whether she is in the list now. */
    public static boolean listed() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection != null && entry != null && connection.getListedOnlinePlayers().contains(entry);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || mc.player == null) {
            return;
        }
        Set<PlayerInfo> listed = ((ClientPacketListenerAccessor) connection).omori$listedPlayers();
        if (present) {
            if (entry == null) {
                entry = new Entry();
            }
            listed.add(entry);
        } else if (entry != null) {
            listed.remove(entry);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        present = toast = false;
        entry = null;
    }

    /** "Mari?" in the list: OMORI's own entry's ways, her own face and name. */
    private static final class Entry extends PlayerInfo {
        Entry() {
            super(new GameProfile(ID, "Mari?"), false);
        }

        @Nullable
        private static PlayerInfo omori() {
            Minecraft mc = Minecraft.getInstance();
            ClientPacketListener connection = mc.getConnection();
            return connection == null || mc.player == null ? null : connection.getPlayerInfo(mc.player.getUUID());
        }

        @Override
        public PlayerSkin getSkin() {
            return SKIN;
        }

        @Override
        public GameType getGameMode() {
            PlayerInfo omori = omori();
            return omori == null ? GameType.SURVIVAL : omori.getGameMode();
        }

        @Override
        public int getLatency() {
            PlayerInfo omori = omori();
            return omori == null ? 0 : omori.getLatency();
        }

        @Nullable
        @Override
        public PlayerTeam getTeam() {
            PlayerInfo omori = omori();
            return omori == null ? null : omori.getTeam();
        }

        @Nullable
        @Override
        public Component getTabListDisplayName() {
            if (!toast) {
                // The list formats her name with OMORI's team, as it does OMORI's.
                return null;
            }
            return PlayerTeam.formatNameForTeam(getTeam(), Component.literal("Mari?").append(Component.literal(" (TOAST)")
                    .withStyle(ChatFormatting.GRAY)));
        }
    }
}
