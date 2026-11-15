package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.AngryClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** ...and that outline is red, the brighter the more wrath (the colour an outline is drawn in is its team's, as the game has it). Client only. */
@Mixin(Entity.class)
public abstract class EntityGlowMixin {

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void omori$wrathGlow(CallbackInfoReturnable<Integer> cir) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide && AngryClient.glows(self)) {
            cir.setReturnValue(AngryClient.glowColour());
        }
    }
}
