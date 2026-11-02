package com.omori.omorimod.mixin;

import com.omori.omorimod.item.KeptItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While someone clicks in a menu (a click, shift-click, number key, drag...), who it is: so that slots know whose rules
 * they keep (an OMORI's LOST DATA into no slot but its own inventory's: item/KeptItems, SlotMixin).
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {

    @Inject(method = "clicked", at = @At("HEAD"))
    private void omori$clicking(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        KeptItems.clicking(player);
    }

    @Inject(method = "clicked", at = @At("RETURN"))
    private void omori$clicked(int slotId, int button, ClickType clickType, Player player, CallbackInfo ci) {
        KeptItems.clicking(null);
    }
}
