package com.omori.omorimod.client;

import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.item.KnifeRules;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What an omori player shows in its hands (first and third person): the knife always in the main hand, and the
 * selected item in the off hand when that one is free. While it eats, drinks or otherwise uses the selected item,
 * the hands show the real items.
 */
public final class KnifeDisplay {

    private KnifeDisplay() {
    }

    /** @param real what vanilla would show in that hand */
    public static ItemStack shown(LivingEntity entity, InteractionHand hand, ItemStack real) {
        // (Its hands over its eyes at SOMETHING's game: nothing in them.)
        if (SomethingPoseClient.emptyHanded(entity) || FearExitClient.acting(entity)) {
            return ItemStack.EMPTY;
        }
        // Without its knife (not found yet in WHITE SPACE): just what it really holds.
        if (!(entity instanceof Player player) || !OmoriUnmask.looksOmori(player)
                || !KnifeRules.isKnife(player.getInventory().getItem(KnifeRules.KNIFE_SLOT))
                || (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND)) {
            return real;
        }
        if (hand == InteractionHand.MAIN_HAND) {
            // (TRICKSHOT: its knife thrown, not back in its hand yet.)
            return ThrownKnife.away(player) ? ItemStack.EMPTY : KnifeRules.knifeOf(player);
        }
        if (DefeatClient.stabbing(player)) {
            // (Its STAB: both hands on its knife.)
            return ItemStack.EMPTY;
        }
        ItemStack selected = player.getMainHandItem();
        ItemStack offHand = player.getOffhandItem();
        // (Its own knife selected: that is the one in its main hand already. Another knife it carries, as anything else:
        // of its own player a client knows which slot is selected; of the others only what they hold.)
        boolean ownKnife = KnifeRules.isKnife(selected) && (!player.isLocalPlayer() || player.getInventory().selected == KnifeRules.KNIFE_SLOT);
        return offHand.isEmpty() && !ownKnife ? selected : offHand;
    }
}
