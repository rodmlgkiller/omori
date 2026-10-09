package com.omori.omorimod.hangman;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    /** A HANGMAN KEY: about one block, like OMORI's 32 px KEY on a 32 px tile. */
    public static final DeferredHolder<EntityType<?>, EntityType<KeyEntity>> KEY = ENTITY_TYPES.register("key",
            () -> EntityType.Builder.<KeyEntity>of(KeyEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("key"));

    /** "Mari?" (the Vast Forest's playground): a player's size. */
    public static final DeferredHolder<EntityType<?>, EntityType<MariEntity>> MARI = ENTITY_TYPES.register("mari",
            () -> EntityType.Builder.<MariEntity>of(MariEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("mari"));

    private ModEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(MARI.get(), MariEntity.attributes().build());
    }
}
