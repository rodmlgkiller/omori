package com.omori.omorimod.mixin;

import com.omori.omorimod.tvgirl.PassiveCleanup;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Two piles of a thing lying about become one: what never goes to a PASSIVE CLEANUP in either, still never does. */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMergeMixin {

    @Inject(method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"))
    private static void omori$stillKept(ItemEntity destination, ItemStack destinationStack, ItemEntity origin, ItemStack originStack, CallbackInfo ci) {
        if (PassiveCleanup.kept(origin)) {
            PassiveCleanup.keep(destination);
        }
    }
}
