package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * The fears' dark: plain colour, see-through as its alpha says, both sides, behind what is nearer but writing no depth
 * (whatever is drawn after it, drawn over it: SOMETHING IN THE DARK over its own dark).
 */
public abstract class FearRenderTypes extends RenderType {

    public static final RenderType DARK = create("omori_fear_dark", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096,
            false, false, CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private FearRenderTypes() {
        super(null, null, null, 0, false, false, null, null);
    }
}
