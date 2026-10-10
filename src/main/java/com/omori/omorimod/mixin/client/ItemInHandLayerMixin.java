package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.KnifeDisplay;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Third person (any omori player seen by anyone): the hands show what {@link KnifeDisplay} says. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$mainHand(LivingEntity entity, Operation<ItemStack> original) {
        return KnifeDisplay.shown(entity, InteractionHand.MAIN_HAND, original.call(entity));
    }

    /**
     * OMORI's STAB (client/DefeatClient.knifeTurn): the knife turned round in its hand, about where it holds it, the
     * blade towards itself.
     */
    @WrapOperation(method = "renderArmWithItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void omori$knifeTurned(net.minecraft.client.renderer.ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack,
                                   net.minecraft.world.item.ItemDisplayContext context, boolean left, com.mojang.blaze3d.vertex.PoseStack pose,
                                   net.minecraft.client.renderer.MultiBufferSource buffers, int light, Operation<Void> original) {
        float turn = left ? 0 : com.omori.omorimod.client.DefeatClient.knifeTurn(entity,
                net.minecraft.client.Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        if (turn <= 0) {
            original.call(renderer, entity, stack, context, left, pose, buffers, light);
            return;
        }
        pose.pushPose();
        // About its hand (where ItemInHandLayer put it), round the arm's side axis.
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(KNIFE_TURN * turn));
        original.call(renderer, entity, stack, context, left, pose, buffers, light);
        pose.popPose();
    }

    /** How far the knife turns in its hand for the STAB. */
    @org.spongepowered.asm.mixin.Unique
    private static final float KNIFE_TURN = 150;

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$offHand(LivingEntity entity, Operation<ItemStack> original) {
        return KnifeDisplay.shown(entity, InteractionHand.OFF_HAND, original.call(entity));
    }
}
