package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriWindows;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The pause menu's buttons as the rows of a list of OMORI's (see {@link OmoriWindows}). */
@Mixin(AbstractButton.class)
public abstract class AbstractButtonMixin {

    @Inject(method = "renderWidget", at = @At("HEAD"), cancellable = true)
    private void omori$row(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        if (OmoriWindows.drawRow(graphics, (AbstractButton) (Object) this)) ci.cancel();
    }
}
