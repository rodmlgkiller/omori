package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * Pictures with a light of their own: as they are drawn, whatever light, fog or darkness there is (Minecraft's plain
 * position, texture and colour shader, that knows of none of them); and the same added over what is behind, as a glow.
 */
public final class BrightTypes extends RenderType {

    private static final Function<ResourceLocation, RenderType> BRIGHT = Util.memoize(texture -> create("omori_bright", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create("omori_glow", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    private BrightTypes() {
        super(null, null, null, 0, false, false, null, null);
    }

    public static RenderType bright(ResourceLocation texture) {
        return BRIGHT.apply(texture);
    }

    public static RenderType glow(ResourceLocation texture) {
        return GLOW.apply(texture);
    }
}
