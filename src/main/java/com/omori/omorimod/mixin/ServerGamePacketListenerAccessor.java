package com.omori.omorimod.mixin;

import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** How long a player has floated (deepwell/DeepWell: swimming the DEEP WELL isn't flying, nobody is kicked for it). */
@Mixin(ServerGamePacketListenerImpl.class)
public interface ServerGamePacketListenerAccessor {

    @Accessor("aboveGroundTickCount")
    void omori$setAboveGroundTickCount(int ticks);
}
