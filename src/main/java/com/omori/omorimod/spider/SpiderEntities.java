package com.omori.omorimod.spider;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** SPIDER's small ones (SmallSpider), put there by SpiderNest: not saved, no spawn egg. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class SpiderEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<SmallSpider>> SMALL = ENTITY_TYPES.register("small_spider",
            () -> EntityType.Builder.of(SmallSpider::new, MobCategory.MONSTER).sized(0.7F, 0.55F).clientTrackingRange(8).updateInterval(1)
                    .noSave().build("small_spider"));

    private SpiderEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(SMALL.get(), SmallSpider.attributes().build());
    }
}
