package com.omori.omorimod.friends;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** KEL?, AUBREY? and HERO?, as tall as their map sprites are drawn (30 px, 16 a block), and what KEL and HERO throw. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class FriendEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<KelBoss>> KEL = ENTITY_TYPES.register(FriendKind.KEL.id,
            () -> body(EntityType.Builder.of(KelBoss::new, MobCategory.MONSTER)).build(FriendKind.KEL.id));
    public static final DeferredHolder<EntityType<?>, EntityType<AubreyBoss>> AUBREY = ENTITY_TYPES.register(FriendKind.AUBREY.id,
            () -> body(EntityType.Builder.of(AubreyBoss::new, MobCategory.MONSTER)).build(FriendKind.AUBREY.id));
    public static final DeferredHolder<EntityType<?>, EntityType<HeroBoss>> HERO = ENTITY_TYPES.register(FriendKind.HERO.id,
            () -> body(EntityType.Builder.of(HeroBoss::new, MobCategory.MONSTER)).build(FriendKind.HERO.id));
    public static final DeferredHolder<EntityType<?>, EntityType<KelBall>> KEL_BALL = ENTITY_TYPES.register("kel_ball",
            () -> EntityType.Builder.<KelBall>of(KelBall::new, MobCategory.MISC).sized(0.5F, 0.5F).clientTrackingRange(8).updateInterval(1)
                    .noSave().build("kel_ball"));
    public static final DeferredHolder<EntityType<?>, EntityType<HeroThrown>> HERO_THROWN = ENTITY_TYPES.register("hero_thrown",
            () -> EntityType.Builder.<HeroThrown>of(HeroThrown::new, MobCategory.MISC).sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1)
                    .noSave().build("hero_thrown"));

    private FriendEntities() {
    }

    private static <T extends FriendBoss> EntityType.Builder<T> body(EntityType.Builder<T> builder) {
        return builder.sized(0.8F, 1.85F).clientTrackingRange(10).updateInterval(1).noSave();
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(KEL.get(), FriendBoss.attributes(0.3).build());
        event.put(AUBREY.get(), FriendBoss.attributes(AubreyBoss.SPEED).build());
        event.put(HERO.get(), FriendBoss.attributes(0.29).build());
    }
}
