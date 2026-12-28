package com.omori.omorimod.client.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerEntities;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/** How STRANGER's fight's entities are drawn, and what one its roses wrap sees. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class StrangerFightClient {

    private StrangerFightClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StrangerEntities.CACTUS.get(), CactusRenderer::new);
        event.registerEntityRenderer(StrangerEntities.SUNFLOWER.get(), SunflowerRenderer::new);
        event.registerEntityRenderer(StrangerEntities.PETAL.get(), PetalRenderer::new);
        event.registerEntityRenderer(StrangerEntities.LITTLE_ONE.get(), LittleOneRenderer::new);
    }

    /** (Under everything on the screen: the frame of thorns round the view, not over its bars.) */
    @SubscribeEvent
    public static void layers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "rose_grip"), RoseGripClient::renderView);
    }
}
