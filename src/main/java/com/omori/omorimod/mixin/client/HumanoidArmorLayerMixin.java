package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.DefeatClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Legs bending at the knee (client/BentLegs: OMORI on one knee in WHITE SPACE): no leggings nor boots meanwhile (they
 * would go on the legs as whole, straight boxes, as the model's own are).
 */
@Mixin(HumanoidArmorLayer.class)
public abstract class HumanoidArmorLayerMixin<T extends LivingEntity, M extends HumanoidModel<T>, A extends HumanoidModel<T>> {

    @Inject(method = "renderArmorPiece(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void omori$bentLegs(PoseStack pose, MultiBufferSource buffers, T entity, EquipmentSlot slot, int light, A model, float limbSwing,
                                float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo ci) {
        if ((slot == EquipmentSlot.LEGS || slot == EquipmentSlot.FEET) && DefeatClient.knees(entity, partialTick) != null) {
            ci.cancel();
        }
    }
}
