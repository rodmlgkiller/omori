package com.omori.omorimod.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What one holds and wears counted now in what one hits and bears, not at one's next tick (balance/Worn: with the game paused there is none). */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {

    @Invoker("detectEquipmentUpdates")
    void omori$countEquipment();
}
