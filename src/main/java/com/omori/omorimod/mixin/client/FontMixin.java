package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.omori.omorimod.client.OmoriFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/** OMORI text style (see {@link OmoriFont}): font swap, forced bold and no drop shadow. */
@Mixin(Font.class)
public abstract class FontMixin {

    @Shadow
    @Final
    private Function<ResourceLocation, FontSet> fonts;

    @Inject(method = "getFontSet", at = @At("HEAD"), cancellable = true)
    private void omori$useOmoriFont(ResourceLocation font, CallbackInfoReturnable<FontSet> cir) {
        if (OmoriFont.replaces(font)) {
            cir.setReturnValue(fonts.apply(OmoriFont.ID));
        }
    }

    /** Text width (constructor lambda of the StringSplitter) and the 8x outline used by glowing signs. */
    @ModifyExpressionValue(method = {"lambda$new$0", "lambda$drawInBatch8xOutline$1"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/network/chat/Style;isBold()Z"))
    private boolean omori$bold(boolean bold, @Local(argsOnly = true) Style style) {
        return OmoriFont.forceBold(bold, style);
    }

    @ModifyVariable(method = {
            "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean omori$noShadow(boolean dropShadow) {
        return OmoriFont.dropShadow(dropShadow);
    }
}
