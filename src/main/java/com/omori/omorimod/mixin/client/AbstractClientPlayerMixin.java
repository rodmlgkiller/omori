package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.MonochromeSkins;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Omori players are drawn as OMORI is, in black and white: their own skin turned black and white, or OMORI's skin
 * (their choice, ModAttachments.OMORI_SKIN).
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void omori$monochromeSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        if (KnifeRules.isOmori(player)) {
            cir.setReturnValue(MonochromeSkins.of(player, cir.getReturnValue()));
        }
    }
}
