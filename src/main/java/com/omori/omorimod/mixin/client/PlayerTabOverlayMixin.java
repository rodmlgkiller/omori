package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.OmoriNameTags;
import com.omori.omorimod.client.Unmasked;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The player list: an OMORI player's face as it looks (client/OmoriNameTags.tabSkin); one seen as of no OMORI class under
 * its own name (client/Unmasked).
 */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/PlayerInfo;getSkin()Lnet/minecraft/client/resources/PlayerSkin;"))
    private PlayerSkin omori$face(PlayerInfo info, Operation<PlayerSkin> original) {
        return OmoriNameTags.tabSkin(info, original.call(info));
    }

    @Inject(method = "getNameForDisplay", at = @At("HEAD"), cancellable = true)
    private void omori$ownName(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        Component name = Unmasked.tabName(info);
        if (name != null) {
            cir.setReturnValue(name);
        }
    }
}
