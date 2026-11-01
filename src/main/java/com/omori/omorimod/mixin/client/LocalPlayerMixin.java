package com.omori.omorimod.mixin.client;

import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Q with the knife (or the equipped REMOTE EXECUTOR) selected does nothing. The server refuses anyway
 * (ShinyKnifeItem / RemoteExecutorItem #onDroppedByPlayer), but vanilla removes the item on the client first and nothing
 * would ever put it back.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {

    @Inject(method = "drop", at = @At("HEAD"), cancellable = true)
    private void omori$keepKnife(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        if (KnifeRules.isKnife(player.getInventory().getSelected()) || RemoteExecutor.isEquippedOne(player.getInventory().getSelected())) {
            cir.setReturnValue(false);
        }
    }
}
