package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriGuiStyle;
import com.omori.omorimod.client.OmoriWindows;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The screens in OMORI's menu's style while the player is an OMORI (see {@link OmoriGuiStyle}): every picture a screen
 * draws (a texture, or the GUI sprites' atlas) from its OMORI version; Minecraft's dark grey words white.
 */
@Mixin(GuiGraphics.class)
public abstract class GuiGraphicsMixin {

    @ModifyVariable(method = {
            "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFF)V",
            "innerBlit(Lnet/minecraft/resources/ResourceLocation;IIIIIFFFFFFFF)V"
    }, at = @At("HEAD"), argsOnly = true)
    private ResourceLocation omori$style(ResourceLocation texture) {
        return OmoriGuiStyle.texture(texture);
    }

    @ModifyVariable(method = {
            "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;FFIZ)I",
            "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;FFIZ)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int omori$words(int color) {
        return OmoriGuiStyle.color(color);
    }

    /** A container's words in capitals; its title not here but in its own window. */
    @Inject(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I", at = @At("HEAD"), cancellable = true)
    private void omori$label(Font font, Component words, int x, int y, int color, boolean shadow, CallbackInfoReturnable<Integer> cir) {
        Component as = OmoriWindows.label(words);
        if (as == words) return;
        cir.setReturnValue(as == null ? x : ((GuiGraphics) (Object) this).drawString(font, as.getVisualOrderText(), x, y + OmoriWindows.down(words), color, shadow));
    }
}
