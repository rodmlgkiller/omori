package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.AngryClient;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Those near an OMORI in its TERMINATE's charge are outlined on its own screen as those that glow are (client/AngryClient;
 * the user's: "empieza a ver auras estilo effecto de glowing rojas a los objetivos cercanos"). Its red: {@link EntityGlowMixin}.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftGlowMixin {

    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void omori$wrathGlow(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() && AngryClient.glows(entity)) {
            cir.setReturnValue(true);
        }
    }
}
