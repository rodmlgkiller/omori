package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.omori.omorimod.client.OmoriFontWeight;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The OMORI font glyph bitmaps uploaded to the font atlas are rasterized from the reshaped outline (see OmoriFontWeight). */
@Mixin(NativeImage.class)
public abstract class NativeImageMixin {

    @WrapOperation(method = "copyFromFont", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/util/freetype/FreeType;FT_Load_Glyph(Lorg/lwjgl/util/freetype/FT_Face;II)I"))
    private int omori$reshapeBitmap(FT_Face face, int index, int flags, Operation<Integer> original) {
        return OmoriFontWeight.isOmoriFace(face) ? OmoriFontWeight.loadReshaped(face, index) : original.call(face, index, flags);
    }
}
