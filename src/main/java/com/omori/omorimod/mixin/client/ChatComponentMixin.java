package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.omori.omorimod.client.Unmasked;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The chat's lines: a name of one seen as of no OMORI class its own, in what was said before too (client/Unmasked). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {

    @ModifyExpressionValue(method = "addMessageToDisplayQueue", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GuiMessage;content()Lnet/minecraft/network/chat/Component;"))
    private Component omori$seen(Component content) {
        return Unmasked.seen(content);
    }
}
