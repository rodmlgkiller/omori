package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.OmoriNameTags;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The player list's faces: an OMORI player's as it looks (client/OmoriNameTags.tabSkin). */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {

    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/PlayerInfo;getSkin()Lnet/minecraft/client/resources/PlayerSkin;"))
    private PlayerSkin omori$face(PlayerInfo info, Operation<PlayerSkin> original) {
        return OmoriNameTags.tabSkin(info, original.call(info));
    }
}
