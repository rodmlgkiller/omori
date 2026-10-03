package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import com.omori.omorimod.client.OmoriFontWeight;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import org.lwjgl.util.freetype.FT_Face;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

/** Tells {@link OmoriFontWeight} which FreeType faces were loaded from the bold (bar numbers) OMORI font file. */
@Mixin(TrueTypeGlyphProviderDefinition.class)
public abstract class TrueTypeGlyphProviderDefinitionMixin {

    @WrapOperation(method = "load", at = @At(value = "NEW",
            target = "(Ljava/nio/ByteBuffer;Lorg/lwjgl/util/freetype/FT_Face;FFFFLjava/lang/String;)Lcom/mojang/blaze3d/font/TrueTypeGlyphProvider;"))
    private TrueTypeGlyphProvider omori$markBoldFace(ByteBuffer fontMemory, FT_Face face, float size, float oversample,
                                                     float shiftX, float shiftY, String skip,
                                                     Operation<TrueTypeGlyphProvider> original) {
        OmoriFontWeight.registerFace(face, ((TrueTypeGlyphProviderDefinition) (Object) this).location());
        return original.call(fontMemory, face, size, oversample, shiftX, shiftY, skip);
    }
}
