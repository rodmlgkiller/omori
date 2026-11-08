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
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchGingerdeadMan>> GINGERDEAD_MAN =
            register(GlitchKind.GINGERDEAD_MAN, () -> EntityType.Builder.of(GlitchGingerdeadMan::new, MobCategory.MONSTER).sized(0.7F, 1.8F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchPottedPlant>> POTTED_PLANT =
            register(GlitchKind.POTTED_PLANT, () -> EntityType.Builder.of(GlitchPottedPlant::new, MobCategory.MONSTER).sized(0.7F, 1.7F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchReverseMermaid>> REVERSE_MERMAID =
            register(GlitchKind.REVERSE_MERMAID, () -> EntityType.Builder.of(GlitchReverseMermaid::new, MobCategory.MONSTER).sized(0.7F, 1.85F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchSquizzard>> SQUIZZARD =
            register(GlitchKind.SQUIZZARD, () -> EntityType.Builder.of(GlitchSquizzard::new, MobCategory.MONSTER).sized(0.7F, 1.9F));
    /** (Shut: a block; as a shulker.) */
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchWatermelonMimic>> WATERMELON_MIMIC =
            register(GlitchKind.WATERMELON_MIMIC, () -> EntityType.Builder.of(GlitchWatermelonMimic::new, MobCategory.MONSTER).sized(1.0F, 1.0F).fireImmune());
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchShadyMole>> SHADY_MOLE =
            register(GlitchKind.SHADY_MOLE, () -> EntityType.Builder.of(GlitchShadyMole::new, MobCategory.MONSTER).sized(0.7F, 1.8F));
    /** (Tall: an enderman's height, nearly.) */
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchRabbit>> RABBIT =
            register(GlitchKind.RABBIT, () -> EntityType.Builder.of(GlitchRabbit::new, MobCategory.MONSTER).sized(0.7F, 2.6F));
    // The DEEP WELL's: the swimmers about as long as their fish, MUSSEL a turtle's width, SNALEY big.
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchFishBunny>> FISH_BUNNY =
            register(GlitchKind.FISH_BUNNY, () -> EntityType.Builder.of(GlitchFishBunny::new, MobCategory.MONSTER).sized(0.9F, 0.9F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchMussel>> MUSSEL =
            register(GlitchKind.MUSSEL, () -> EntityType.Builder.of(GlitchMussel::new, MobCategory.MONSTER).sized(1.1F, 1.2F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchSharkFin>> SHARK_FIN =
            register(GlitchKind.SHARK_FIN, () -> EntityType.Builder.of(GlitchSharkFin::new, MobCategory.MONSTER).sized(1.0F, 0.85F));
    public static final DeferredHolder<EntityType<?>, EntityType<GlitchSnaley>> SNALEY =
            register(GlitchKind.SNALEY, () -> EntityType.Builder.of(GlitchSnaley::new, MobCategory.MONSTER).sized(1.5F, 1.9F));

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
            case GINGERDEAD_MAN -> GINGERDEAD_MAN.get();
            case POTTED_PLANT -> POTTED_PLANT.get();
            case REVERSE_MERMAID -> REVERSE_MERMAID.get();
            case SQUIZZARD -> SQUIZZARD.get();
            case WATERMELON_MIMIC -> WATERMELON_MIMIC.get();
            case SHADY_MOLE -> SHADY_MOLE.get();
            case RABBIT -> RABBIT.get();
            case FISH_BUNNY -> FISH_BUNNY.get();
            case MUSSEL -> MUSSEL.get();
            case SHARK_FIN -> SHARK_FIN.get();
            case SNALEY -> SNALEY.get();
        };
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(SPROUT_MOLE.get(), GlitchSproutMole.attributes().build());
        event.put(FOREST_BUNNY.get(), GlitchForestBunny.attributes().build());
        event.put(DUST_BUNNY.get(), GlitchDustBunny.attributes().build());
        event.put(BUG_BUNNY.get(), GlitchBugBunny.attributes().build());
        event.put(GHOST_BUNNY.get(), GlitchGhostBunny.attributes().build());
        event.put(GINGERDEAD_MAN.get(), GlitchGingerdeadMan.attributes().build());
        event.put(POTTED_PLANT.get(), GlitchPottedPlant.attributes().build());
        event.put(REVERSE_MERMAID.get(), GlitchReverseMermaid.attributes().build());
        event.put(SQUIZZARD.get(), GlitchSquizzard.attributes().build());
        event.put(WATERMELON_MIMIC.get(), GlitchWatermelonMimic.attributes().build());
        event.put(SHADY_MOLE.get(), GlitchShadyMole.attributes().build());
        event.put(RABBIT.get(), GlitchRabbit.attributes().build());
        event.put(FISH_BUNNY.get(), GlitchFishBunny.attributes().build());
        event.put(MUSSEL.get(), GlitchMussel.attributes().build());
        event.put(SHARK_FIN.get(), GlitchSharkFin.attributes().build());
        event.put(SNALEY.get(), GlitchSnaley.attributes().build());
    }
}
