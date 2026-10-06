package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.GraySkins;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Omori players are drawn in black and white, as everything of OMORI's in WHITE SPACE (their skin in grays). */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void omori$graySkin(CallbackInfoReturnable<PlayerSkin> cir) {
        if (KnifeRules.isOmori((AbstractClientPlayer) (Object) this)) {
            cir.setReturnValue(GraySkins.gray(cir.getReturnValue()));
        }
    }
}
