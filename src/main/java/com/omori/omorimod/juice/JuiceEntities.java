package com.omori.omorimod.juice;

import com.omori.omorimod.OmoriMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** JUICE's own things in the world: a drop of it on the ground ({@link JuiceDropEntity}: what JUICE LEAK lets fall). */
public final class JuiceEntities {

    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, OmoriMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<JuiceDropEntity>> JUICE_DROP = ENTITY_TYPES.register("juice_drop",
            () -> EntityType.Builder.<JuiceDropEntity>of(JuiceDropEntity::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(6)
                    .updateInterval(2).fireImmune().build("juice_drop"));

    private JuiceEntities() {
    }
}
