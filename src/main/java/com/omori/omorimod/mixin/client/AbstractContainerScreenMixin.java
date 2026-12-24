package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriWindows;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A container's windows, words and slot pointed at as in OMORI's menu (see {@link OmoriWindows}). */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {

    @Inject(method = "renderBackground", at = @At("RETURN"))
    private void omori$drawn(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        OmoriWindows.drawn();
    }

    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void omori$labels(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        OmoriWindows.labels((AbstractContainerScreen<?>) (Object) this);
    }

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderLabels(Lnet/minecraft/client/gui/GuiGraphics;II)V"))
    private void omori$labelsDone(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        OmoriWindows.labels(null);
    }

    @Inject(method = "renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/world/inventory/Slot;IIF)V",
            at = @At("HEAD"), cancellable = true)
    private void omori$pointed(GuiGraphics graphics, Slot slot, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (OmoriWindows.pointed(graphics, slot)) ci.cancel();
    }
}
