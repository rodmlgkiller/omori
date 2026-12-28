package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** STRANGER's fight's entities. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class StrangerEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StrangerCactus>> CACTUS = ENTITY_TYPES.register("stranger_cactus",
            () -> EntityType.Builder.<StrangerCactus>of(StrangerCactus::new, MobCategory.MISC).sized(0.6F, 1.45F).noSave()
                    .clientTrackingRange(8).updateInterval(20).build("stranger_cactus"));
    public static final DeferredHolder<EntityType<?>, EntityType<StrangerSunflower>> SUNFLOWER = ENTITY_TYPES.register("stranger_sunflower",
            () -> EntityType.Builder.<StrangerSunflower>of(StrangerSunflower::new, MobCategory.MISC).sized(0.8F, 2.7F).noSave()
                    .clientTrackingRange(8).updateInterval(20).build("stranger_sunflower"));
    public static final DeferredHolder<EntityType<?>, EntityType<StrangerPetal>> PETAL = ENTITY_TYPES.register("stranger_petal",
            () -> EntityType.Builder.<StrangerPetal>of(StrangerPetal::new, MobCategory.MISC).sized(0.25F, 0.25F).noSave()
                    .clientTrackingRange(8).updateInterval(20).build("stranger_petal"));
    public static final DeferredHolder<EntityType<?>, EntityType<StrangerLittleOne>> LITTLE_ONE = ENTITY_TYPES.register("stranger_little_one",
            () -> EntityType.Builder.<StrangerLittleOne>of(StrangerLittleOne::new, MobCategory.MISC).sized(0.45F, 0.3F).noSave()
                    .clientTrackingRange(8).updateInterval(2).build("stranger_little_one"));

    private StrangerEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(LITTLE_ONE.get(), StrangerLittleOne.attributes().build());
    }
}
