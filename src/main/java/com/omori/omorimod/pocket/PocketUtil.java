package com.omori.omorimod.pocket;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SyncPocketPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The POCKET and its snacks. Eating a snack (from the hand or from the POCKET menu) puts every snack on a
 * {@link #SNACK_COOLDOWN_TICKS} cooldown, shown on the items like an ender pearl's.
 */
public final class PocketUtil {

    /** After eating a snack, no snack can be eaten for 5 seconds, whichever way. */
    public static final int SNACK_COOLDOWN_TICKS = 100;

    private PocketUtil() {
    }

    public static PocketData get(Player player) {
        return player.getData(ModAttachments.POCKET);
    }

    public static void add(ServerPlayer player, PocketItem item, int amount) {
        player.setData(ModAttachments.POCKET, get(player).plus(item, amount));
        sync(player);
    }

    public static boolean onSnackCooldown(Player player) {
        for (PocketItem item : PocketItem.values()) {
            if (item.category() == PocketItem.Category.SNACKS && player.getCooldowns().isOnCooldown(item.item())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Eats a snack: restores its HEART / JUICE and starts the snack cooldown. The caller takes the item away.
     *
     * @return false (and a message) if the player can't eat now
     */
    public static boolean eat(ServerPlayer player, PocketItem snack) {
        if (onSnackCooldown(player)) {
            player.displayClientMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.cooldown"), true);
            return false;
        }
        ModSounds.playAt(player, ModSounds.ITEM_MUNCH);
        // BREADPHONES: snacks heal twice as much.
        Charm charm = CharmUtil.worn(player);
        int times = charm != null && charm.has(CharmEffect.SNACKS_X2) ? 2 : 1;
        if (snack.heart() > 0) {
            player.heal(snack.heart() * times);
        }
        if (snack.juice() > 0) {
            JuiceUtil.setCurrentAndSync(player, JuiceUtil.get(player).current() + snack.juice() * times);
        }
        for (PocketItem item : PocketItem.values()) {
            if (item.category() == PocketItem.Category.SNACKS) {
                player.getCooldowns().addCooldown(item.item(), SNACK_COOLDOWN_TICKS);
            }
        }
        return true;
    }

    /** Eats one from the POCKET (menu). */
    public static boolean eatFromPocket(ServerPlayer player, PocketItem snack) {
        if (snack.category() != PocketItem.Category.SNACKS || get(player).count(snack) <= 0 || !eat(player, snack)) {
            return false;
        }
        add(player, snack, -1);
        return true;
    }

    /** Gives the Minecraft item (dropped at the player's feet if the inventory is full), with OMORI's "got it" jingle. */
    public static void give(ServerPlayer player, PocketItem item) {
        ItemStack stack = new ItemStack(item.item());
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
        ModSounds.playAt(player, ModSounds.ITEM_GET);
        player.displayClientMessage(Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.got", item.displayName()), true);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncPocketPayload(get(player)));
    }
}
