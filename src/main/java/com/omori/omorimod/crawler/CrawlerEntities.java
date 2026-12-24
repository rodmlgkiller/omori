package com.omori.omorimod.crawler;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** KING CRAWLER and the pieces of its body: put there by CrawlerFight, not saved, no spawn egg. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class CrawlerEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<KingCrawler>> KING = ENTITY_TYPES.register("king_crawler",
            () -> EntityType.Builder.of(KingCrawler::new, MobCategory.MONSTER).sized(2.8F, 2.9F).clientTrackingRange(12).updateInterval(1)
                    .noSave().fireImmune().build("king_crawler"));
    public static final DeferredHolder<EntityType<?>, EntityType<CrawlerSegment>> SEGMENT = ENTITY_TYPES.register("crawler_segment",
            () -> EntityType.Builder.of(CrawlerSegment::new, MobCategory.MONSTER).sized(2, 2.1F).clientTrackingRange(12).updateInterval(1)
                    .noSave().fireImmune().build("crawler_segment"));

    private CrawlerEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(KING.get(), KingCrawler.attributes().build());
        event.put(SEGMENT.get(), KingCrawler.attributes().build());
    }
}
