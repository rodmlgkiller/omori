package com.omori.omorimod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.item.KeptItems;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.server.commands.GiveCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * /give: once it has given what it was asked for, it throws one more out for show, to be seen picked up. LOST DATA thrown goes
 * straight back into an OMORI's inventory ({@link KeptItems#onToss}): that one would be had as well. None of it thrown.
 */
@Mixin(GiveCommand.class)
public abstract class GiveCommandMixin {

    @WrapOperation(method = "giveItem", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/server/level/ServerPlayer;drop(Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/entity/item/ItemEntity;"))
    private static ItemEntity omori$forShow(ServerPlayer player, ItemStack stack, boolean named, Operation<ItemEntity> original) {
        return KeptItems.isLostData(stack) && KnifeRules.isOmori(player) ? null : original.call(player, stack, named);
    }
}
