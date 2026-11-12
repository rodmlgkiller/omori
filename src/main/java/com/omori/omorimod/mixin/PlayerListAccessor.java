package com.omori.omorimod.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The server's players, by themselves and by their id (testplayer/TestPlayers: a test player is put among them, and
 * taken out again, without the coming and going of a connection).
 */
@Mixin(PlayerList.class)
public interface PlayerListAccessor {

    @Accessor("players")
    List<ServerPlayer> omori$players();

    @Accessor("playersByUUID")
    Map<UUID, ServerPlayer> omori$playersByUUID();
}
