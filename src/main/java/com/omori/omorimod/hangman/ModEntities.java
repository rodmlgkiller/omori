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

    /** One of the POCKET's IMPORTANT things lying about as a KEY does (TV GIRL'S REMOTE EXECUTOR): a KEY's size. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.tvgirl.ImportantItemEntity>> IMPORTANT_ITEM =
            ENTITY_TYPES.register("important_item", () -> EntityType.Builder.<com.omori.omorimod.tvgirl.ImportantItemEntity>of(
                            com.omori.omorimod.tvgirl.ImportantItemEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("important_item"));

    /** "Mari?" (the Vast Forest's playground): a player's size. */
    public static final DeferredHolder<EntityType<?>, EntityType<MariEntity>> MARI = ENTITY_TYPES.register("mari",
            () -> EntityType.Builder.<MariEntity>of(MariEntity::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(10)
                    .build("mari"));

    /** "Mari?"'s picnic (its basket, then all of it). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.PicnicEntity>> PICNIC = ENTITY_TYPES.register("picnic",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.PicnicEntity>of(com.omori.omorimod.headspace.PicnicEntity::new, MobCategory.MISC)
                    .sized(1.0F, 0.7F)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("picnic"));

    /** The MAILBOX at "Mari?"'s picnics, once it is her shop (MariShop). */
    /** TV GIRL's house, the giant television (headspace/LadderStory). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.TvHouseEntity>> TV_HOUSE = ENTITY_TYPES.register("tv_house",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.TvHouseEntity>of(com.omori.omorimod.headspace.TvHouseEntity::new, MobCategory.MISC)
                    .sized(4, 10)
                    .clientTrackingRange(16)
                    .noSummon()
                    .build("tv_house"));

    /** DADDY LONGLEGS at the playground (headspace/DaddyLongLegs). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.DaddyLongLegsEntity>> DADDY_LONG_LEGS = ENTITY_TYPES.register("daddy_long_legs",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.DaddyLongLegsEntity>of(com.omori.omorimod.headspace.DaddyLongLegsEntity::new, MobCategory.MISC)
                    .sized(com.omori.omorimod.headspace.DaddyLongLegsEntity.WIDE, com.omori.omorimod.headspace.DaddyLongLegsEntity.TALL)
                    .clientTrackingRange(12)
                    .noSummon()
                    .build("daddy_long_legs"));

    /** The DEEPER WELL's residents, in the DEEP WELL (deepwell/DeeperWellResident; its size its own, by who it is). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.deepwell.DeeperWellResident>> DEEPER_WELL_RESIDENT = ENTITY_TYPES.register("deeper_well_resident",
            () -> EntityType.Builder.<com.omori.omorimod.deepwell.DeeperWellResident>of(com.omori.omorimod.deepwell.DeeperWellResident::new, MobCategory.MISC)
                    .sized(1.6F, 3.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .build("deeper_well_resident"));

    /** What a player rides going up and down the FOREST PLAYGROUND's slide (headspace/SlideRide): never seen, never kept. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.SlideSeatEntity>> SLIDE_SEAT = ENTITY_TYPES.register("slide_seat",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.SlideSeatEntity>of(com.omori.omorimod.headspace.SlideSeatEntity::new, MobCategory.MISC)
                    .sized(0.3F, 0.3F)
                    .clientTrackingRange(10)
                    .updateInterval(1)
                    .noSummon()
                    .noSave()
                    .build("slide_seat"));

    /** Where TV GIRL's house's power cord's plug lies, unplugged (headspace/LadderStory). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.TvPlugEntity>> TV_PLUG = ENTITY_TYPES.register("tv_plug",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.TvPlugEntity>of(com.omori.omorimod.headspace.TvPlugEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.5F)
                    .clientTrackingRange(16)
                    .noSummon()
                    .build("tv_plug"));

    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.MariMailboxEntity>> MARI_MAILBOX = ENTITY_TYPES.register("mari_mailbox",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.MariMailboxEntity>of(com.omori.omorimod.headspace.MariMailboxEntity::new, MobCategory.MISC)
                    .sized(0.9F, 2.0F)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("mari_mailbox"));

    /** What "Mari?" throws from her picnic. */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.headspace.MariThrown>> MARI_THROWN = ENTITY_TYPES.register("mari_thrown",
            () -> EntityType.Builder.<com.omori.omorimod.headspace.MariThrown>of(com.omori.omorimod.headspace.MariThrown::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(6)
                    .updateInterval(10)
                    .noSummon()
                    .build("mari_thrown"));

    /** The WHITE DOOR come for a defeated OMORI, or WHITE SPACE's way back (battle/OmoriDefeat). */
    public static final DeferredHolder<EntityType<?>, EntityType<com.omori.omorimod.battle.WhiteDoorEntity>> WHITE_DOOR = ENTITY_TYPES.register("white_door",
            () -> EntityType.Builder.<com.omori.omorimod.battle.WhiteDoorEntity>of(com.omori.omorimod.battle.WhiteDoorEntity::new, MobCategory.MISC)
                    .sized(0.8F, 2.0F)
                    .clientTrackingRange(10)
                    .updateInterval(20)
                    .noSummon()
                    .build("white_door"));

    private ModEntities() {
    }

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent event) {
        event.put(MARI.get(), MariEntity.attributes().build());
    }
}
