package com.omori.omorimod.something;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;

/** The SOMETHINGS' entity types (one a kind), each as big as OMORI draws it next to OMORI and its friends. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class SomethingEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);
    public static final Map<SomethingKind, DeferredHolder<EntityType<?>, EntityType<SomethingMob>>> TYPES = new EnumMap<>(SomethingKind.class);
    /** BASIL's SOMETHING as a model (BasilSomething): its body's box; its tendrils reach far past it. */
    public static final DeferredHolder<EntityType<?>, EntityType<BasilSomething>> BASIL = ENTITY_TYPES.register("basil_something",
            () -> EntityType.Builder.of(BasilSomething::new, MobCategory.MONSTER).sized(BasilSomething.WIDTH, BasilSomething.HEIGHT)
                    .clientTrackingRange(16).fireImmune().build("basil_something"));

    static {
        register(SomethingKind.SOMETHING, 0.8F, 2.6F);
        register(SomethingKind.SOMETHING_IN_THE_DARK, 2.5F, 3.5F);
        register(SomethingKind.SOMETHING_IN_THE_WALLS, 2.0F, 4.5F);
        register(SomethingKind.BABY_SPIDER, 0.6F, 0.5F);
        register(SomethingKind.SOMETHING_IN_THE_WATER, 2.5F, 3.5F);
        register(SomethingKind.CINDI, 0.9F, 2.4F);
        register(SomethingKind.DOROTHI, 1.2F, 2.5F);
        register(SomethingKind.LILLI, 1.4F, 1.8F);
        register(SomethingKind.MERCI, 1.0F, 2.7F);
        register(SomethingKind.NANCI, 1.6F, 2.4F);
        register(SomethingKind.SALLI, 0.6F, 2.2F);
        register(SomethingKind.ANGI, 1.6F, 1.6F);
    }

    private SomethingEntities() {
    }

    private static void register(SomethingKind kind, float width, float height) {
        TYPES.put(kind, ENTITY_TYPES.register(kind.id, () -> {
            EntityType.Builder<SomethingMob> builder = EntityType.Builder.<SomethingMob>of(
                    (type, level) -> new SomethingMob(type, level, kind), MobCategory.MONSTER).sized(width, height).clientTrackingRange(10);
            if (kind == SomethingKind.SOMETHING_IN_THE_WALLS) {
                // (Up and down its cord fast in its room, fear/FearArena: where it is sent every tick.)
                builder.updateInterval(1);
            }
            return builder.build(kind.id);
        }));
    }

    public static EntityType<SomethingMob> type(SomethingKind kind) {
        return TYPES.get(kind).get();
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        TYPES.values().forEach(type -> event.put(type.get(), SomethingMob.attributes().build()));
        event.put(BASIL.get(), BasilSomething.attributes().build());
    }
}
