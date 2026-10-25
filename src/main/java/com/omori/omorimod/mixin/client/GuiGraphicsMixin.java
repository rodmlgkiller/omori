package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriGuiStyle;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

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
}
