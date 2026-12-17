package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.rift.SeaWater;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.textures.FluidSpriteCache;

/**
 * How the sea's rifts' water looks (rift/SeaWater; being of water's own fluid type, it would be drawn as plain water:
 * mixin/client/LiquidBlockRendererMixin asks here): HEADSPACE's beach's water, as OMORI animates it, each block the quarter
 * of its tile that falls there (a tile is 2 x 2 blocks); the user's, 2026-12-17: "con una transparencia del 80%".
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SeaWaterClient {

    /** How much of it is seen: the rest, what is behind it. */
    public static final float OPACITY = 0.2F;
    /** Its colour over its picture (white: as it is), see-through. */
    public static final int TINT = Math.round(OPACITY * 255) << 24 | 0xFFFFFF;
    /** Its picture's colour about (tools/deepwell/SeaWater.java). */
    private static final int COLOR = 0x46BCFF;

    private static final ResourceLocation[] STILL = {sprite("00"), sprite("01"), sprite("10"), sprite("11")};
    private static final ResourceLocation FLOW = sprite("flow");

    private SeaWaterClient() {
    }

    private static ResourceLocation sprite(String part) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "block/headspace_sea_" + part);
    }

    /** Its pictures at a block: still, flowing (as the game asks for a fluid's; no other against glass). */
    public static TextureAtlasSprite[] sprites(BlockPos pos) {
        return new TextureAtlasSprite[]{FluidSpriteCache.getSprite(STILL[(pos.getX() & 1) * 2 + (pos.getZ() & 1)]), FluidSpriteCache.getSprite(FLOW), null};
    }

    /** Under it: its own blue all round, not the land's water's (as light as the day is). */
    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Camera camera = event.getCamera();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || camera.getFluidInCamera() != FogType.WATER || !SeaWater.is(mc.level.getFluidState(camera.getBlockPosition()))) {
            return;
        }
        float day = 0.15F + 0.85F * mc.level.getSkyDarken((float) event.getPartialTick());
        event.setRed((COLOR >> 16 & 255) / 255F * day * 0.8F);
        event.setGreen((COLOR >> 8 & 255) / 255F * day * 0.8F);
        event.setBlue((COLOR & 255) / 255F * day * 0.9F);
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        private Setup() {
        }

        @SubscribeEvent
        @SuppressWarnings("deprecation")
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemBlockRenderTypes.setRenderLayer(SeaWater.SOURCE.get(), RenderType.translucent());
                ItemBlockRenderTypes.setRenderLayer(SeaWater.FLOWING.get(), RenderType.translucent());
            });
        }
    }
}
