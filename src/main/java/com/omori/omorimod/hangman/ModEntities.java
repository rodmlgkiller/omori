package com.omori.omorimod.hangman;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    /** A HANGMAN KEY: about one block, like OMORI's 32 px KEY on a 32 px tile. */
    public static final DeferredHolder<EntityType<?>, EntityType<KeyEntity>> KEY = ENTITY_TYPES.register("key",
            () -> EntityType.Builder.<KeyEntity>of(KeyEntity::new, MobCategory.MISC)
                    .sized(0.8F, 0.8F)
                    .clientTrackingRange(10)
                    .noSummon()
                    .build("key"));

    private ModEntities() {
    }
}
