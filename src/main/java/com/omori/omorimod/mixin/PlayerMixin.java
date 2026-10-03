package com.omori.omorimod.mixin;

import com.omori.omorimod.item.KnifeRules;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The weapon an omori player attacks with is always its knife: its enchantments, sweep and on-hit effects apply,
 * never those of the selected item (a sword, a mace...).
 */
@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(method = "getWeaponItem", at = @At("HEAD"), cancellable = true)
    private void omori$knifeIsTheWeapon(CallbackInfoReturnable<ItemStack> cir) {
        Player player = (Player) (Object) this;
        if (KnifeRules.isOmori(player)) {
            cir.setReturnValue(KnifeRules.knifeOf(player));
        }
    }
}
