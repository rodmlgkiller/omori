package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.KnifeDisplay;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Third person arm poses follow what the hands show ({@link KnifeDisplay}), not the real items. */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {

    @WrapOperation(method = "getArmPose", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/AbstractClientPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack omori$shownItem(AbstractClientPlayer player, InteractionHand hand, Operation<ItemStack> original) {
        return KnifeDisplay.shown(player, hand, original.call(player, hand));
    }
}
