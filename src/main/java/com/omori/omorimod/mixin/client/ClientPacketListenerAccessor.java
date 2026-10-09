package com.omori.omorimod.mixin.client;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Set;

/** The player list's shown entries (client/MariTabList adds "Mari?" to them). */
@Mixin(ClientPacketListener.class)
public interface ClientPacketListenerAccessor {
    @Accessor("listedPlayers")
    Set<PlayerInfo> omori$listedPlayers();
}
