package com.omori.omorimod.client.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How STRANGER's fight's entities are drawn. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class StrangerFightClient {

    private StrangerFightClient() {
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(StrangerEntities.CACTUS.get(), CactusRenderer::new);
    }
}
