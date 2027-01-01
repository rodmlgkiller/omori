package com.omori.omorimod.pocket;

import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.CharmEffect;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.SyncPocketPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The POCKET and its snacks. Eating a snack (from the hand or from the POCKET menu) puts every snack on a
 * {@link #SNACK_COOLDOWN_TICKS} cooldown, using a TOY every toy on a {@link #TOY_COOLDOWN_TICKS} one (each kind its
 * own), shown on the items like an ender pearl's.
 */
public final class PocketUtil {

    /** After eating a snack, no snack can be eaten for 5 seconds, whichever way. */
    public static final int SNACK_COOLDOWN_TICKS = 100;
    /** After using a TOY, no TOY can be used for 5 seconds, whichever way. */
    public static final int TOY_COOLDOWN_TICKS = 100;

    private PocketUtil() {
    }

    /** How long every item of that kind waits once one is used. */
    public static int cooldownTicks(PocketItem.Category category) {
        return category == PocketItem.Category.TOYS ? TOY_COOLDOWN_TICKS : SNACK_COOLDOWN_TICKS;
    }

    /** Whether that kind (SNACKS, TOYS) is waiting after one was used. */
    public static boolean onCooldown(Player player, PocketItem.Category category) {
        for (PocketItem item : PocketItem.values()) {
            if (item.category() == category && player.getCooldowns().isOnCooldown(item.item())) {
                return true;
            }
        }
        return false;
    }

    /** One of that kind used: all of them wait. */
    public static void startCooldown(Player player, PocketItem.Category category) {
        for (PocketItem item : PocketItem.values()) {
            if (item.category() == category) {
                player.getCooldowns().addCooldown(item.item(), cooldownTicks(category));
            }
        }
    }

    public static PocketData get(Player player) {
        return player.getData(ModAttachments.POCKET);
    }

    public static void add(ServerPlayer player, PocketItem item, int amount) {
        player.setData(ModAttachments.POCKET, get(player).plus(item, amount));
        sync(player);
    }

    public static boolean onSnackCooldown(Player player) {
        return onCooldown(player, PocketItem.Category.SNACKS);
    }

    /**
     * Eats a snack: restores its HEART / JUICE and starts the snack cooldown. The caller takes the item away.
     *
     * @return false (and a message) if the player can't eat now
     */
    public static boolean eat(ServerPlayer player, PocketItem snack) {
        if (onSnackCooldown(player)) {
            OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.cooldown"));
            return false;
        }
        ModSounds.playAt(player, ModSounds.ITEM_MUNCH);
        // PRUNE JUICE, ROTTEN MILK: part of the current HEART goes first (as in OMORI: lost, not damage).
        if (snack.loss() > 0) {
            // (Whole points of the HEART it has as it comes, and never the last: with other tables, the same share of it.)
            float each = AsItComes.heartTimes(player);
            player.setHealth(Math.max(AsItComes.last(player), player.getHealth() - Mth.floor(player.getHealth() / each * snack.loss()) * each));
        }
        // BREADPHONES: snacks heal twice as much.
        Charm charm = CharmUtil.worn(player);
        int times = charm != null && charm.has(CharmEffect.SNACKS_X2) ? 2 : 1;
        // (So many points of them: with other tables than OMORI's own, the same share of what it can hold; stats/AsItComes.)
        float heart = heart(player, snack) + (float) (snack.heartShare() * player.getMaxHealth());
        if (heart > 0) {
            AsItComes.heal(player, heart * times);
        }
        Juice juice = JuiceUtil.get(player);
        int juiceGained = juice(player, snack) + Mth.floor(snack.juiceShare() * juice.max());
        if (juiceGained > 0) {
            JuiceUtil.setCurrentAndSync(player, Math.min(juice.max(), juice.current() + juiceGained * times));
        }
        switch (snack.extra()) {
            case DEFENSE_UP -> StatDowns.raise(player, ModEffects.DEFENSE_UP, 1);
            // COFFEE: straight to OMORI's SPEED UP 3.
            case SPEED_UP -> StatDowns.raise(player, ModEffects.SPEED_UP, StatDowns.MAX_TIER);
            case SNO_CONE -> {
                player.addEffect(new MobEffectInstance(ModEffects.SNO_CONE, StatDowns.TICKS), player);
                ModSounds.playAt(player, ModSounds.STAT_UP);
            }
            case NONE -> {
            }
        }
        startCooldown(player, PocketItem.Category.SNACKS);
        return true;
    }

    /** The points of HEART that snack gives that player, besides a share of its own (PocketItem#heart). Both sides. */
    public static float heart(Player player, PocketItem snack) {
        return snack.heart() * AsItComes.heartTimes(player);
    }

    /** ...and of JUICE. */
    public static int juice(Player player, PocketItem snack) {
        return Math.round(snack.juice() * AsItComes.juiceTimes(player));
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
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.got", item.displayName()));
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new SyncPocketPayload(get(player)));
    }
}
