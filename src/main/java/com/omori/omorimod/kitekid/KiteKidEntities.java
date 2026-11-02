package com.omori.omorimod.kitekid;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * KITE KID's entity types: him (as tall as his map sprite drawn a little bigger than OMORI's: KiteKidEntity), KID'S
 * KITE and the glitched kites he calls (FlyingKite). All sent every tick: he rushes, they dive.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class KiteKidEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<KiteKidEntity>> KITE_KID = ENTITY_TYPES.register(KiteKidKind.KITE_KID.id,
            () -> EntityType.Builder.of(KiteKidEntity::new, MobCategory.MONSTER).sized(0.72F, 1.84F).clientTrackingRange(10)
                    .updateInterval(1).build(KiteKidKind.KITE_KID.id));
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingKite>> KIDS_KITE = ENTITY_TYPES.register(KiteKidKind.KIDS_KITE.id,
            () -> EntityType.Builder.<FlyingKite>of((type, level) -> new FlyingKite(type, level, KiteKidKind.KIDS_KITE), MobCategory.MONSTER)
                    .sized(1.6F, 0.9F).clientTrackingRange(10).updateInterval(1).build(KiteKidKind.KIDS_KITE.id));
    public static final DeferredHolder<EntityType<?>, EntityType<FlyingKite>> GLITCHED_KITE = ENTITY_TYPES.register(KiteKidKind.GLITCHED_KITE.id,
            () -> EntityType.Builder.<FlyingKite>of((type, level) -> new FlyingKite(type, level, KiteKidKind.GLITCHED_KITE), MobCategory.MONSTER)
                    .sized(1.0F, 0.6F).clientTrackingRange(10).updateInterval(1).build(KiteKidKind.GLITCHED_KITE.id));

    private KiteKidEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(KITE_KID.get(), KiteKidEntity.attributes().build());
        event.put(KIDS_KITE.get(), FlyingKite.attributes().build());
        event.put(GLITCHED_KITE.get(), FlyingKite.attributes().build());
    }
}
