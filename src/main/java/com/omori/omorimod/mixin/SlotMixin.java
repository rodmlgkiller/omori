package com.omori.omorimod.mixin;

import com.omori.omorimod.item.KeptItems;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * In every menu, an omori player's first hotbar slot (its knife's) can't be taken from or put into (click, shift-click,
 * number keys, drag, double click, Q...). The same for its last hotbar slot while TV GIRL'S REMOTE EXECUTOR is equipped
 * there, and for the equipped one (tvgirl/RemoteExecutor). An OMORI's LOST DATA goes into no slot but its own
 * inventory's, and none of OMORI's knives (the others one may carry, for changing its own: KnifeRules) into any slot
 * but a player's (item/KeptItems).
 */
@Mixin(Slot.class)
public abstract class SlotMixin {

    @Shadow
    @Final
    public Container container;

    @Shadow
    public abstract int getContainerSlot();

    @Shadow
    public abstract ItemStack getItem();

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void omori$lockKnife(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (isOmoriKnifeSlot() || isExecutorSlot() || RemoteExecutor.isEquippedOne(getItem())) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void omori$lockKnifeSlot(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (isOmoriKnifeSlot() || isExecutorSlot() || RemoteExecutor.isEquippedOne(stack)
                || !KeptItems.mayGoInto(container, stack)) {
            cir.setReturnValue(false);
        }
    }

    private boolean isOmoriKnifeSlot() {
        return container instanceof Inventory inventory && getContainerSlot() == KnifeRules.KNIFE_SLOT
                && KnifeRules.isOmori(inventory.player);
    }

    private boolean isExecutorSlot() {
        return container instanceof Inventory inventory && RemoteExecutor.lockedSlot(inventory, getContainerSlot());
    }
}
