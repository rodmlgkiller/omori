package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.AvatarSkins;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Omori players are drawn as OMORI is: with OMORI's skin, or their own in black and white or in grays (their choice,
 * ModAttachments.AVATAR).
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void omori$avatarSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        if (KnifeRules.isOmori(player)) {
            cir.setReturnValue(AvatarSkins.of(player, cir.getReturnValue()));
        }
    }
}
