package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.LastStandClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The hotbar of one held by STRANGER's last stand: OMORI's knife not in it while they are seen as of no OMORI class
 * (client/LastStandClient#knifeGone), as it is gone from their hand.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Inject(method = "renderSlot", at = @At("HEAD"), cancellable = true)
    private void omori$knifeGone(GuiGraphics graphics, int x, int y, DeltaTracker delta, Player player, ItemStack stack, int seed, CallbackInfo ci) {
        if (LastStandClient.knifeGone(player, stack)) {
            ci.cancel();
        }
    }
}
