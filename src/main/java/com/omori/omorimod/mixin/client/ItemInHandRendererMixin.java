package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.KnifeDisplay;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** First person: the hands show what {@link KnifeDisplay} says (the equip animation follows it too). */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$mainHand(LocalPlayer player, Operation<ItemStack> original) {
        return KnifeDisplay.shown(player, InteractionHand.MAIN_HAND, original.call(player));
    }

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$offHand(LocalPlayer player, Operation<ItemStack> original) {
        return KnifeDisplay.shown(player, InteractionHand.OFF_HAND, original.call(player));
    }
}
