package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.BentLimbs;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arms bending at the elbow (client/BentLimbs): what is in the hand on the forearm, where the hand is. */
@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin {

    @Inject(method = "translateToHand", at = @At("TAIL"))
    private void omori$forearm(HumanoidArm arm, PoseStack pose, CallbackInfo ci) {
        BentLimbs.toForearm(arm, pose);
    }
}
