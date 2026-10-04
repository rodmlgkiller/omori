package com.omori.omorimod.message;

import com.omori.omorimod.network.OmoriMessagePayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Optional;

/**
 * The mod's pop-up lines ("Got BREAD!", "You can't eat again so soon!", WHITE SPACE's things...): typed out quickly in
 * a box like OMORI's message window (client/OmoriMessageBox) instead of Minecraft's action bar.
 */
public final class OmoriMessages {

    private OmoriMessages() {
    }

    public static void show(ServerPlayer player, Component text) {
        PacketDistributor.sendToPlayer(player, new OmoriMessagePayload(Optional.empty(), text));
    }

    /** With OMORI's name box above it ("MEWO"). */
    public static void show(ServerPlayer player, Component speaker, Component text) {
        PacketDistributor.sendToPlayer(player, new OmoriMessagePayload(Optional.of(speaker), text));
    }
}
