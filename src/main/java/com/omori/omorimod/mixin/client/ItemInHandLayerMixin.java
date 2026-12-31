package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.KnifeDisplay;
import com.omori.omorimod.client.SitClient;
import com.omori.omorimod.client.StabKnife;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Third person (any omori player seen by anyone): the hands show what {@link KnifeDisplay} says. */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {

    /** (StabKnife: the model's own space, where its hands and chest are.) */
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"))
    private void omori$modelPose(PoseStack pose, MultiBufferSource buffers, int light, LivingEntity entity, float limbSwing,
                                 float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        StabKnife.modelPose(pose);
    }

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getMainHandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$mainHand(LivingEntity entity, Operation<ItemStack> original) {
        // (Falling into the hole in BASIL's house: nothing in its hands, as in OMORI's picture of it.)
        if (com.omori.omorimod.client.BasilHoleScenes.drawing()) {
            return ItemStack.EMPTY;
        }
        // (WHITE SPACE's chase: OMORI's knife out, whether it has found it yet or not. Sitting on the ground: its hands
        // resting, empty.)
        if (entity instanceof net.minecraft.world.entity.player.Player player && com.omori.omorimod.client.WhiteSpaceChaseClient.knifeOut(player)) {
            return com.omori.omorimod.item.KnifeRules.knifeOf(player);
        }
        ItemStack shown = SitClient.handsInLap(entity) ? ItemStack.EMPTY : KnifeDisplay.shown(entity, InteractionHand.MAIN_HAND, original.call(entity));
        // (STRANGER's last stand: seen as of no OMORI class, OMORI's knife gone from their hand with it, and back with it.)
        return com.omori.omorimod.client.LastStandClient.knifeGone(entity, shown) ? ItemStack.EMPTY : shown;
    }

    /** OMORI's STAB: its knife where StabKnife puts it (in its hand, then between both hands, aimed at its chest). */
    @WrapOperation(method = "renderArmWithItem",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void omori$stabKnife(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean left,
                                 PoseStack pose, MultiBufferSource buffers, int light, Operation<Void> original) {
        com.omori.omorimod.client.LastStandClient.shellKnife(entity, stack);
        Object model = ((RenderLayer<?, ?>) (Object) this).getParentModel();
        // (STRANGER driving its stab out of the clash: its shears along its arm.)
        pose.pushPose();
        com.omori.omorimod.client.StrangerDuelClient.alongTheArm(entity, pose);
        if (!StabKnife.render(model, entity, stack, context, left, pose, buffers,
                into -> original.call(renderer, entity, stack, context, left, pose, into, light))) {
            original.call(renderer, entity, stack, context, left, pose, buffers, light);
        }
        pose.popPose();
    }

    @WrapOperation(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack omori$offHand(LivingEntity entity, Operation<ItemStack> original) {
        // (Falling into the hole in BASIL's house: nothing in its hands, as in OMORI's picture of it.)
        if (com.omori.omorimod.client.BasilHoleScenes.drawing()) {
            return ItemStack.EMPTY;
        }
        ItemStack shown = SitClient.handsInLap(entity) ? ItemStack.EMPTY : KnifeDisplay.shown(entity, InteractionHand.OFF_HAND, original.call(entity));
        return com.omori.omorimod.client.LastStandClient.knifeGone(entity, shown) ? ItemStack.EMPTY : shown;
    }
}
