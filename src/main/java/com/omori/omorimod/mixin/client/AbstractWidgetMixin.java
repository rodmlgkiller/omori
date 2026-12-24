package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriWindows;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Buttons' and sliders' words in capitals, as OMORI's menu's (see {@link OmoriWindows}). */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {

    @ModifyVariable(method = "renderScrollingString(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIIII)V",
            at = @At("HEAD"), argsOnly = true)
    private static Component omori$caps(Component words) {
        return OmoriWindows.button(words);
    }
}
