package com.omori.omorimod.faceless;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** MEAT ROOM's faceless ones (FacelessMob), put there by MeatRoom: not saved, no spawn egg. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FacelessEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<FacelessMob>> FACELESS = ENTITY_TYPES.register("faceless",
            () -> EntityType.Builder.of(FacelessMob::new, MobCategory.MONSTER).sized(0.75F, 1.75F).clientTrackingRange(10).updateInterval(1)
                    .noSave().build("faceless"));

    private FacelessEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(FACELESS.get(), FacelessMob.attributes().build());
    }
}
