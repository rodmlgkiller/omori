package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

import java.io.IOException;
import java.util.function.Function;

/**
 * The Vast Forest's pictures' shader (shaders/core/rendertype_headspace: Minecraft's entity cutout no cull, its fog how
 * far each vertex is from the camera). Its pictures are GPU buffers moved into place (HeadspaceAnchorRenderer): with
 * Minecraft's own, their fog went by how far from where each buffer begins, not from the camera (the ground's pieces
 * each fogged their own way, the trees never).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HeadspaceShaders {

    private static ShaderInstance shader;

    private HeadspaceShaders() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "rendertype_headspace"),
                DefaultVertexFormat.NEW_ENTITY), loaded -> shader = loaded);
    }

    /** Whether it is loaded (tests). */
    public static boolean loaded() {
        return shader != null;
    }

    /** Minecraft's entity cutout no cull with this shader: for a picture drawn from a GPU buffer moved into place. */
    public static RenderType cutout(ResourceLocation texture) {
        return Types.CUTOUT.apply(texture);
    }

    /**
     * The same, see-through (a picture's alpha blended over what is behind), writing no depth: a model's lights
     * (HsBuilt.glow), drawn after everything else (HeadspaceAnchorRenderer.drawLate) so that they blend in any order.
     * (The shader still drops what is under a tenth opaque.)
     */
    public static RenderType translucent(ResourceLocation texture) {
        return Types.TRANSLUCENT.apply(texture);
    }

    /** (A RenderType's own, to make one.) */
    private static final class Types extends RenderType {
        private static final Function<ResourceLocation, RenderType> CUTOUT = Util.memoize(texture -> create(OmoriMod.MOD_ID + "_headspace_cutout",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(NO_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .createCompositeState(true)));

        private static final Function<ResourceLocation, RenderType> TRANSLUCENT = Util.memoize(texture -> create(OmoriMod.MOD_ID + "_headspace_translucent",
                DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> shader))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setOverlayState(OVERLAY)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false)));

        private Types(String name, VertexFormat format, VertexFormat.Mode mode, int size, boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
            super(name, format, mode, size, crumbling, sort, setup, clear);
        }
    }
}
