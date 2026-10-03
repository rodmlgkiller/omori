package com.omori.omorimod.mixin;

import com.omori.omorimod.item.KnifeRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Omori players can't put armor on from the inventory screen. */
@Mixin(targets = "net.minecraft.world.inventory.ArmorSlot")
public abstract class ArmorSlotMixin {

    @Shadow
    @Final
    private LivingEntity owner;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void omori$noArmor(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (owner instanceof Player player && KnifeRules.isOmori(player) && KnifeRules.isForbiddenArmor(stack)) {
            cir.setReturnValue(false);
        }
    }
}
