package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** RED SPACE's sky: its picture, behind everything (no depth written nor tested), both sides. */
public abstract class RedSpaceRenderTypes extends RenderType {

    private RedSpaceRenderTypes() {
        super(null, null, null, 0, false, false, null, null);
    }

    public static RenderType sky(ResourceLocation texture) {
        return create("omori_red_space_sky", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .createCompositeState(false));
    }
}
