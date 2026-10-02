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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Function;

/** Swaps the default font for the OMORI one while {@link OmoriFont#replaces} says so (drawing and width alike). */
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
}
