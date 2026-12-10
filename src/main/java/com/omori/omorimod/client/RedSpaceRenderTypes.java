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

    /** A picture behind everything, blended by its points' own see-throughness (client/SkyBox.dome). */
    public static RenderType skyBlended(ResourceLocation texture) {
        return create("omori_sky_blended", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .setDepthTestState(NO_DEPTH_TEST)
                        .createCompositeState(false));
    }

    private static RenderType flat;

    /** Plain colour behind everything. */
    public static RenderType skyFlat() {
        if (flat == null) {
            flat = create("omori_sky_flat", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
                    CompositeState.builder()
                            .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                            .setTransparencyState(NO_TRANSPARENCY)
                            .setCullState(NO_CULL)
                            .setWriteMaskState(COLOR_WRITE)
                            .setDepthTestState(NO_DEPTH_TEST)
                            .createCompositeState(false));
        }
        return flat;
    }
}
