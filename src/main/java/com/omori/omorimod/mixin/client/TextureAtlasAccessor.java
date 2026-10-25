package com.omori.omorimod.mixin.client;

import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** An atlas's sprites (a new map each time it is put together): the GUI sprites drawn again in OMORI's style (OmoriGuiStyle). */
@Mixin(TextureAtlas.class)
public interface TextureAtlasAccessor {

    @Accessor("texturesByName")
    Map<ResourceLocation, TextureAtlasSprite> omori$sprites();
}
