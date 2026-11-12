package com.omori.omorimod.mixin;

import com.omori.omorimod.testplayer.TestPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A test player (testplayer/TestPlayer) is nobody's: nothing of it is written to the world's folder when its players are saved. */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {

    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void omori$testPlayersNotSaved(ServerPlayer player, CallbackInfo ci) {
        if (player instanceof TestPlayer) {
            ci.cancel();
        }
    }
}
