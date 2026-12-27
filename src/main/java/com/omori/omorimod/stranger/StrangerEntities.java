package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** STRANGER's fight's entities. */
public final class StrangerEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StrangerCactus>> CACTUS = ENTITY_TYPES.register("stranger_cactus",
            () -> EntityType.Builder.<StrangerCactus>of(StrangerCactus::new, MobCategory.MISC).sized(0.6F, 1.45F).noSave()
                    .clientTrackingRange(8).updateInterval(20).build("stranger_cactus"));

    private StrangerEntities() {
    }
}
