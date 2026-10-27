package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.DefeatClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A defeated OMORI's pose (on its knees, then dragged by its arms), OMORI sitting down, "Mari?" at her basket: see DefeatClient; KITE KID's kite held up (KiteClient). */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void omori$defeatPose(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw,
                                  float headPitch, CallbackInfo ci) {
        DefeatClient.pose((HumanoidModel<?>) (Object) this, entity, ageInTicks);
        // KITE KID's kite held up (its left arm raised).
        com.omori.omorimod.client.KiteClient.pose((HumanoidModel<?>) (Object) this, entity, ageInTicks);
    }
}
