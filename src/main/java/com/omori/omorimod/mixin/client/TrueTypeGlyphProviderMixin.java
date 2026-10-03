package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.omori.omorimod.client.OmoriFontWeight;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Glyph metrics (size, bearing, advance) of the OMORI font come from the reshaped outline (see OmoriFontWeight). */
@Mixin(TrueTypeGlyphProvider.class)
public abstract class TrueTypeGlyphProviderMixin {

    @WrapOperation(method = "getGlyph", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
    private int omori$reshapeMetrics(FT_Face face, int index, int flags, Operation<Integer> original) {
        return OmoriFontWeight.isOmoriFace(face) ? OmoriFontWeight.loadReshaped(face, index) : original.call(face, index, flags);
    }
}
