package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.OmoriFont;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/** OMORI text style (see {@link OmoriFont}): font swap and no drop shadow. Its weight: {@link com.omori.omorimod.client.OmoriFontWeight}. */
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

    @ModifyVariable(method = {
            "drawInternal(Ljava/lang/String;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;IIZ)I",
            "drawInternal(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)I"
    }, at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean omori$noShadow(boolean dropShadow) {
        return OmoriFont.dropShadow(dropShadow);
    }
}
