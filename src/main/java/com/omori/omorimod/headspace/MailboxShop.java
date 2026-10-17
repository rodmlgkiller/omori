package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.network.ShopPayload;
import com.omori.omorimod.pocket.PocketItem;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * The playground's MAILBOX (map 92, event 24, a copy of map 346's MAILBOX SHOP), nobody in it: its shop (OMORI's
 * Omori Item Shop) with ten early things, each in a few that never come back (the world's). Everything is free, while
 * "Mari?" isn't near (10 blocks, on her feet): then she tells OMORI off, and things cost what they cost in OMORI.
 */
public final class MailboxShop {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mailbox.";

    /** A thing for sale: its price in OMORI (the mailbox's own for its four), how many there are. */
    public record Good(PocketItem item, int price, int stock) {
    }

    public static final List<Good> GOODS = List.of(
            // The MAILBOX's own (map 346, event 265: CANDY 9, APPLE JUICE 18, JACKS 23, PRESENT 90).
            new Good(PocketItem.CANDY, 9, 5), new Good(PocketItem.APPLE_JUICE, 18, 5), new Good(PocketItem.JACKS, 23, 3),
            new Good(PocketItem.PRESENT, 90, 2),
            // Early ones at OMORI's prices (Items.json).
            new Good(PocketItem.TOFU, 2, 5), new Good(PocketItem.PLUM_JUICE, 5, 5), new Good(PocketItem.GRANOLA_BAR, 40, 3),
            new Good(PocketItem.CHERRY_SODA, 70, 3), new Good(PocketItem.RUBBER_BAND, 75, 2), new Good(PocketItem.LIFE_JAM, 300, 1));

    private MailboxShop() {
    }

    /** "Mari?" on her feet within 10 blocks: things cost something. */
    private static boolean watched(ServerPlayer player) {
        return !player.serverLevel().getEntities(ModEntities.MARI.get(), m -> !m.isToast() && m.distanceTo(player) <= 10).isEmpty();
    }

    /** Told off by "Mari?" since the shop was opened: things cost something while she is near. */
    private static final java.util.Set<java.util.UUID> SCOLDED = new java.util.HashSet<>();

    /** Opened (used): its list (all free), and "... On a closer look, there is no one inside." */
    public static void open(ServerPlayer player) {
        SCOLDED.remove(player.getUUID());
        send(player, Component.translatable(KEY + "empty"), false);
    }

    private static void send(ServerPlayer player, Component message, boolean mari) {
        Stock stock = stock(player);
        boolean paid = SCOLDED.contains(player.getUUID()) && watched(player);
        List<ShopPayload.Entry> entries = new ArrayList<>();
        for (int i = 0; i < GOODS.size(); i++) {
            Good g = GOODS.get(i);
            entries.add(new ShopPayload.Entry(new ItemStack(g.item().item()), paid ? g.price() : 0, stock.left(i)));
        }
        PacketDistributor.sendToPlayer(player, new ShopPayload(ShopPayload.MAILBOX, Component.literal("MAILBOX"), entries, message, mari));
    }

    /** One taken (at the price the player saw). */
    public static void buy(ServerPlayer player, int index, int seenPrice) {
        if (index < 0 || index >= GOODS.size()) {
            return;
        }
        Good g = GOODS.get(index);
        Stock stock = stock(player);
        if (stock.left(index) <= 0) {
            send(player, Component.translatable(KEY + "none_left"), false);
            return;
        }
        int price = watched(player) ? g.price() : 0;
        if (price > seenPrice) {
            // Taking it for nothing in front of her: she tells OMORI off; the prices are OMORI's now.
            SCOLDED.add(player.getUUID());
            send(player, Component.translatable(KEY + "scold." + player.getRandom().nextInt(3)), true);
            return;
        }
        if (ClamsUtil.get(player) < price) {
            send(player, Component.translatable(KEY + "no_clams"), false);
            return;
        }
        ClamsUtil.add(player, -price);
        stock.take(index);
        ItemStack bought = new ItemStack(g.item().item());
        if (!player.getInventory().add(bought) || !bought.isEmpty()) {
            // No room: in front of OMORI, on the ground (what didn't fit).
            Vec3 look = player.getLookAngle();
            ItemEntity dropped = new ItemEntity(player.level(), player.getX() + look.x * 1.2, player.getEyeY() - 0.4, player.getZ() + look.z * 1.2, bought);
            dropped.setDeltaMovement(look.x * 0.1, 0.1, look.z * 0.1);
            dropped.setPickUpDelay(20);
            player.level().addFreshEntity(dropped);
        }
        com.omori.omorimod.sound.ModSounds.playAt(player, com.omori.omorimod.sound.ModSounds.MENU_EQUIP);
        send(player, Component.translatable(KEY + (price == 0 ? "taken" : "bought"), g.item().displayName()), false);
    }

    private static Stock stock(ServerPlayer player) {
        return player.server.overworld().getDataStorage().computeIfAbsent(new SavedData.Factory<>(Stock::new, Stock::load, null), "omori_mailbox");
    }

    /** How many of each have been taken (the world's; they never come back). */
    static final class Stock extends SavedData {
        final int[] taken = new int[GOODS.size()];

        int left(int i) {
            return Math.max(0, GOODS.get(i).stock() - taken[i]);
        }

        void take(int i) {
            taken[i]++;
            setDirty();
        }

        static Stock load(CompoundTag tag, HolderLookup.Provider registries) {
            Stock s = new Stock();
            int[] t = tag.getIntArray("Taken");
            System.arraycopy(t, 0, s.taken, 0, Math.min(t.length, s.taken.length));
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
            tag.putIntArray("Taken", taken);
            return tag;
        }
    }

    /** For tests: everything back in stock. */
    public static void restock(ServerPlayer player) {
        Stock s = stock(player);
        java.util.Arrays.fill(s.taken, 0);
        s.setDirty();
    }
}
