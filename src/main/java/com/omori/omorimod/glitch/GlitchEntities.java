package com.omori.omorimod.glitch;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

/**
 * The glitches' entity types, each as big as both its halves made the same size: bigger than its Minecraft mob (a
 * rabbit, a vex), a creeper and a spider brought down to OMORI's enemy.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class GlitchEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<GlitchSproutMole>> SPROUT_MOLE =
            register(GlitchKind.SPROUT_MOLE, () -> EntityType.Builder.of(GlitchSproutMole::new, MobCategory.MONSTER).sized(0.8F, 1.35F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchForestBunny>> FOREST_BUNNY =
            register(GlitchKind.FOREST_BUNNY, () -> EntityType.Builder.of(GlitchForestBunny::new, MobCategory.MONSTER).sized(0.8F, 1.15F));
    /** (Its smallest; bigger ones are two and three times as big.) */
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchDustBunny>> DUST_BUNNY =
            register(GlitchKind.DUST_BUNNY, () -> EntityType.Builder.of(GlitchDustBunny::new, MobCategory.MONSTER).sized(0.55F, 0.55F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchBugBunny>> BUG_BUNNY =
            register(GlitchKind.BUG_BUNNY, () -> EntityType.Builder.of(GlitchBugBunny::new, MobCategory.MONSTER).sized(1.4F, 0.8F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchGhostBunny>> GHOST_BUNNY =
            register(GlitchKind.GHOST_BUNNY, () -> EntityType.Builder.of(GlitchGhostBunny::new, MobCategory.MONSTER).sized(1.0F, 0.8F).fireImmune());

    private GlitchEntities() {
    }

    private static <T extends GlitchMob> DeferredHolder<EntityType<?>, EntityType<T>> register(GlitchKind kind, Supplier<EntityType.Builder<T>> builder) {
        return ENTITY_TYPES.register(kind.id, () -> builder.get().clientTrackingRange(10).build(kind.id));
    }

    public static EntityType<? extends GlitchMob> type(GlitchKind kind) {
        return switch (kind) {
            case SPROUT_MOLE -> SPROUT_MOLE.get();
            case FOREST_BUNNY -> FOREST_BUNNY.get();
            case DUST_BUNNY -> DUST_BUNNY.get();
            case BUG_BUNNY -> BUG_BUNNY.get();
            case GHOST_BUNNY -> GHOST_BUNNY.get();
        };
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(SPROUT_MOLE.get(), GlitchSproutMole.attributes().build());
        event.put(FOREST_BUNNY.get(), GlitchForestBunny.attributes().build());
        event.put(DUST_BUNNY.get(), GlitchDustBunny.attributes().build());
        event.put(BUG_BUNNY.get(), GlitchBugBunny.attributes().build());
        event.put(GHOST_BUNNY.get(), GlitchGhostBunny.attributes().build());
    }
}
