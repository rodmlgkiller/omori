package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriWindows;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Behind a screen: OMORI's windows over the world as it is, not the world darkened or blurred (see {@link OmoriWindows}). */
@Mixin(Screen.class)
public abstract class ScreenMixin {

    @Inject(method = "renderBackground", at = @At("HEAD"), cancellable = true)
    private void omori$background(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        if (OmoriWindows.background(screen, graphics)) {
            NeoForge.EVENT_BUS.post(new ScreenEvent.BackgroundRendered(screen, graphics));
            ci.cancel();
        }
    }

    @Inject(method = "renderTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void omori$behind(GuiGraphics graphics, CallbackInfo ci) {
        if (OmoriWindows.behind((Screen) (Object) this, graphics)) ci.cancel();
    }
}
