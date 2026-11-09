package com.omori.omorimod.abyss;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** THE ABYSS's own: ABBI (her head as big as OMORI draws it lying there), her TENTACLES, and its figures. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class AbyssEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<AbbiEntity>> ABBI = ENTITY_TYPES.register("abbi",
            () -> EntityType.Builder.<AbbiEntity>of(AbbiEntity::new, MobCategory.MONSTER).sized(7.0F, 5.5F).clientTrackingRange(12)
                    .updateInterval(2).build("abbi"));
    public static final DeferredHolder<EntityType<?>, EntityType<AbbiTentacle>> TENTACLE = ENTITY_TYPES.register("abbi_tentacle",
            () -> EntityType.Builder.<AbbiTentacle>of(AbbiTentacle::new, MobCategory.MONSTER).sized(1.2F, 7.0F).clientTrackingRange(12)
                    .updateInterval(2).build("abbi_tentacle"));
    public static final DeferredHolder<EntityType<?>, EntityType<AbyssFigure>> FIGURE = ENTITY_TYPES.register("abyss_figure",
            () -> EntityType.Builder.<AbyssFigure>of(AbyssFigure::new, MobCategory.MISC).sized(0.9F, 2.0F).clientTrackingRange(10)
                    .updateInterval(10).build("abyss_figure"));

    private AbyssEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(ABBI.get(), AbbiEntity.attributes().build());
        event.put(TENTACLE.get(), AbbiTentacle.attributes().build());
    }
}
