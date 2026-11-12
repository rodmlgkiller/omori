package com.omori.omorimod.mixin;

import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long a player that has just come can't be hurt yet (testplayer/TestPlayer: a test player can be, at once). */
@Mixin(ServerPlayer.class)
public interface ServerPlayerAccessor {

    @Accessor("spawnInvulnerableTime")
    void omori$setSpawnInvulnerableTime(int ticks);
}
