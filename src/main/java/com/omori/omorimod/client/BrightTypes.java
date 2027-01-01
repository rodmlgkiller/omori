package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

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

    /** The same, as much of it seen as its points say: coming in, or going out. */
    private static final Function<ResourceLocation, RenderType> FADING = Util.memoize(texture -> create("omori_bright_fading", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, true, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false)));

    /** Only how far it is, nothing of it seen: before the same drawn see-through, so that one sees through it once, not its far side too. */
    private static final Function<ResourceLocation, RenderType> FAR = Util.memoize(texture -> create("omori_bright_far", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setCullState(NO_CULL)
                    .setWriteMaskState(DEPTH_WRITE)
                    .createCompositeState(false)));

    private static final Function<ResourceLocation, RenderType> GLOW = Util.memoize(texture -> create("omori_glow", DefaultVertexFormat.POSITION_TEX_COLOR,
            VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionTexColorShader))
                    .setTextureState(new TextureStateShard(texture, false, false))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)));

    /** A light with no picture, added over what is behind: down to the faintest of it (those with one leave out what is under a tenth). */
    private static final RenderType SHINE = create("omori_shine", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 1536, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    /** One colour and nothing else, over whatever is behind it (and hiding what is drawn behind it after). */
    private static final RenderType PLAIN = create("omori_plain", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    /** The same over whatever there is there, nearer or not (and hiding what is drawn behind it after). */
    private static final RenderType OVER = create("omori_over", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, true,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    // (Not NO_DEPTH_TEST: that turns the depth off, and nothing is written of it either.)
                    .setLayeringState(new LayeringStateShard("omori_over", () -> RenderSystem.depthFunc(GL11.GL_ALWAYS),
                            () -> RenderSystem.depthFunc(GL11.GL_LEQUAL)))
                    .createCompositeState(false));

    /** One colour and nothing else, its own whatever the light: for what is made of many such faces, near ones before far ones. */
    private static final RenderType SOLID = create("omori_solid", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 786432, false, false,
            CompositeState.builder()
                    .setShaderState(new ShaderStateShard(net.minecraft.client.renderer.GameRenderer::getPositionColorShader))
                    .setCullState(NO_CULL)
                    .createCompositeState(false));

    private BrightTypes() {
        super(null, null, null, 0, false, false, null, null);
    }

    public static RenderType bright(ResourceLocation texture) {
        return BRIGHT.apply(texture);
    }

    public static RenderType fading(ResourceLocation texture) {
        return FADING.apply(texture);
    }

    public static RenderType far(ResourceLocation texture) {
        return FAR.apply(texture);
    }

    public static RenderType glow(ResourceLocation texture) {
        return GLOW.apply(texture);
    }

    public static RenderType shine() {
        return SHINE;
    }

    public static RenderType plain() {
        return PLAIN;
    }

    public static RenderType over() {
        return OVER;
    }

    public static RenderType solid() {
        return SOLID;
    }
}
