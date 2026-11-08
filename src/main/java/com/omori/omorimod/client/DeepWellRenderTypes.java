package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * The DEEP WELL's view all round (client/DeepWellClient): its picture as it is (no fog over it), both sides, writing no
 * depth (the sea floor drawn after it is drawn over it).
 */
public abstract class DeepWellRenderTypes extends RenderType {

    /** The lids over and under the view: its bands' colours. */
    public static final RenderType LID = create("omori_deep_well_lid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1024, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    public static RenderType view(ResourceLocation texture) {
        return create("omori_deep_well_view", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 4096, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setCullState(NO_CULL)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    private DeepWellRenderTypes() {
        super(null, null, null, 0, false, false, null, null);
    }
}
