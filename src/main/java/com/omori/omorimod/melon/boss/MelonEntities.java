package com.omori.omorimod.melon.boss;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mimic made of melons, its arms, what it spits: put there by MelonFight, not saved, no spawn egg. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class MelonEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MelonMimic>> MIMIC = ENTITY_TYPES.register("melon_mimic",
            () -> EntityType.Builder.of(MelonMimic::new, MobCategory.MONSTER).sized(3.6F, 3.9F).clientTrackingRange(12).updateInterval(1)
                    .noSave().fireImmune().build("melon_mimic"));
    public static final DeferredHolder<EntityType<?>, EntityType<MelonArm>> ARM = ENTITY_TYPES.register("melon_arm",
            () -> EntityType.Builder.of(MelonArm::new, MobCategory.MONSTER).sized(1.7F, 1.6F).clientTrackingRange(12).updateInterval(1)
                    .noSave().fireImmune().build("melon_arm"));
    public static final DeferredHolder<EntityType<?>, EntityType<MelonShot>> SHOT = ENTITY_TYPES.register("melon_shot",
            () -> EntityType.Builder.<MelonShot>of(MelonShot::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(12).updateInterval(1)
                    .noSave().build("melon_shot"));

    private MelonEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(MIMIC.get(), MelonMimic.attributes().build());
        event.put(ARM.get(), MelonMimic.attributes().build());
    }
}
