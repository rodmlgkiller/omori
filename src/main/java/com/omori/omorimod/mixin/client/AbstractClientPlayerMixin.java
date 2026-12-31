package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.AvatarSkins;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Omori players are drawn as OMORI is: with OMORI's skin, or their own in black and white or in grays (their choice,
 * ModAttachments.AVATAR); blinking with their colours inverted while they don't succumb (client/SuccumbBlink).
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {

    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void omori$avatarSkin(CallbackInfoReturnable<PlayerSkin> cir) {
        AbstractClientPlayer player = (AbstractClientPlayer) (Object) this;
        if (com.omori.omorimod.headspace.StrangerPlayer.is(player.getUUID())) {
            // (STRANGER: the user's skin, greyed and darkened.)
            cir.setReturnValue(com.omori.omorimod.client.AvatarSkins.stranger(com.omori.omorimod.client.StrangerDuelClient.broken(player)));
            return;
        }
        if (com.omori.omorimod.stranger.OmoriShell.is(player.getUUID())) {
            // (The shell that comes through its door after STRANGER's last stand: as the OMORI of whom it was, full of holes.)
            cir.setReturnValue(com.omori.omorimod.client.LastStandClient.shellSkin(player, cir.getReturnValue()));
            return;
        }
        if (com.omori.omorimod.classes.OmoriUnmask.looksOmori(player)) {
            PlayerSkin skin = AvatarSkins.of(player, cir.getReturnValue());
            if (com.omori.omorimod.twoside.MirrorOmori.is(player)) {
                skin = AvatarSkins.cracked(skin);
            }
            // Not succumbing: blinking, its colours inverted every other moment.
            cir.setReturnValue(com.omori.omorimod.client.SuccumbBlink.inverted(player) ? AvatarSkins.inverted(skin) : skin);
        }
    }
}
