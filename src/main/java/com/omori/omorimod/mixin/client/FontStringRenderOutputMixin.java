package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.omori.omorimod.client.OmoriFont;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Draws OMORI-font glyphs bold (the width side is in {@link FontMixin}). */
@Mixin(targets = "net.minecraft.client.gui.Font$StringRenderOutput")
public abstract class FontStringRenderOutputMixin {

    @ModifyExpressionValue(method = "accept",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Style;isBold()Z"))
    private boolean omori$bold(boolean bold, @Local(argsOnly = true) Style style) {
        return OmoriFont.forceBold(bold, style);
    }
}
