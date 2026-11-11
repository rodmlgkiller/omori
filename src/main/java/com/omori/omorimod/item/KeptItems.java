package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.RemoteExecutor;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemStackedOnOtherEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import javax.annotation.Nullable;

/**
 * What an OMORI never lets go of: its SHINY KNIFE (KnifeRules), TV GIRL'S REMOTE EXECUTOR while it is equipped
 * (tvgirl/RemoteExecutor), and LOST DATA. Defeated, it keeps them all (battle/OmoriDefeat#dropLosses); LOST DATA, besides:
 * <ul>
 *     <li>got (KITE KID's, the mirror's), straight into its inventory, "Got LOST DATA!" ({@link #giveLostData}); picked
 *     up, the same words;</li>
 *     <li>moved about its own inventory as anything, but never out of it: not thrown (Q: LostDataItem; out of a menu:
 *     straight back), not into any other container's slots (a chest's, a crafting grid's...: SlotMixin, while an OMORI
 *     clicks: AbstractContainerMenuMixin), not into a bundle, an item frame, an armor stand, an allay or a decorated pot;
 *     dying, kept (had again as it comes back).</li>
 * </ul>
 * Only the RECYCLING MACHINE takes it, out of the inventory itself (recycle/RecycleMachine).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KeptItems {

    /** Whoever is clicking in a menu right now (AbstractContainerMenuMixin): whose slots' rules apply. */
    private static final ThreadLocal<Player> CLICKING = new ThreadLocal<>();

    private KeptItems() {
    }

    public static boolean isLostData(ItemStack stack) {
        return stack.is(ModItems.LOST_DATA.get());
    }

    /** Whether {@code stack} never leaves {@code player}'s inventory: its knife, its equipped REMOTE EXECUTOR, an OMORI's LOST DATA. */
    public static boolean kept(Player player, ItemStack stack) {
        return KnifeRules.isKnife(stack) || RemoteExecutor.isEquippedOne(stack) || isLostData(stack) && KnifeRules.isOmori(player);
    }

    /** The player clicking in a menu now (null: nobody, as far as is known). */
    public static void clicking(@Nullable Player player) {
        if (player == null) {
            CLICKING.remove();
        } else {
            CLICKING.set(player);
        }
    }

    /**
     * Whether {@code stack} may go into a slot of {@code container}: LOST DATA, by an OMORI, only into its own inventory;
     * one of OMORI's knives, by anyone, only into a player's (those carried besides its own, for changing it: KnifeRules).
     */
    public static boolean mayGoInto(Container container, ItemStack stack) {
        if (KnifeRules.isKnife(stack)) {
            return container instanceof Inventory;
        }
        Player player = CLICKING.get();
        return !(isLostData(stack) && player != null && KnifeRules.isOmori(player) && !(container instanceof Inventory));
    }

    /**
     * LOST DATA got: into {@code player}'s inventory (full: something else thrown out for it), with OMORI's "got it" jingle and
     * "Got LOST DATA!" ({@code tell}: or not: whoever gives it says it its own way).
     */
    public static void giveLostData(ServerPlayer player, int count, boolean tell) {
        putIn(player, new ItemStack(ModItems.LOST_DATA.get(), count));
        if (tell) {
            told(player);
        }
    }

    /** Into {@code player}'s inventory, whatever: full, the last thing in it that may go (not kept) thrown out in its place. */
    private static void putIn(Player player, ItemStack stack) {
        Inventory inventory = player.getInventory();
        if (inventory.add(stack) || stack.isEmpty()) {
            return;
        }
        for (int i = inventory.items.size() - 1; i >= 0; i--) {
            ItemStack there = inventory.items.get(i);
            if (!kept(player, there)) {
                inventory.items.set(i, stack.copy());
                stack.setCount(0);
                if (player instanceof ServerPlayer server) {
                    server.drop(there, false, true);
                }
                return;
            }
        }
    }

    private static void told(ServerPlayer player) {
        ModSounds.playAt(player, ModSounds.ITEM_GET);
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.got",
                Component.translatable(ModItems.LOST_DATA.get().getDescriptionId())));
    }

    // ---------------------------------------------------------------- never out of an OMORI's inventory

    /** Thrown out of a menu (or however else it is tossed): straight back into the inventory. */
    @SubscribeEvent
    public static void onToss(ItemTossEvent event) {
        ItemStack stack = event.getEntity().getItem();
        Player player = event.getPlayer();
        if (isLostData(stack) && KnifeRules.isOmori(player)) {
            event.setCanceled(true);
            ItemStack back = stack.copy();
            // (Not there to throw any more: what was throwing it, ctrl+Q's one after another, stops.)
            stack.setCount(0);
            putIn(player, back);
            if (player instanceof ServerPlayer) {
                player.containerMenu.broadcastChanges();
            }
        }
    }

    /** Not into a bundle (or anything that takes what is put on it), nor taking one in. */
    @SubscribeEvent
    public static void onStackedOnOther(ItemStackedOnOtherEvent event) {
        ItemStack carried = event.getCarriedItem(), other = event.getStackedOnItem();
        if (KnifeRules.isOmori(event.getPlayer()) && (isLostData(carried) && !other.isEmpty() && !isLostData(other)
                || isLostData(other) && !carried.isEmpty() && !isLostData(carried))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (holdsLostData(event.getEntity(), event.getItemStack()) && RemoteExecutor.takesHeld(event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractEntityAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (holdsLostData(event.getEntity(), event.getItemStack()) && RemoteExecutor.takesHeld(event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (holdsLostData(event.getEntity(), event.getItemStack())
                && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof net.minecraft.world.level.block.DecoratedPotBlock) {
            event.setCanceled(true);
        }
    }

    private static boolean holdsLostData(Player player, ItemStack stack) {
        return isLostData(stack) && KnifeRules.isOmori(player);
    }

    /**
     * Dying (if an OMORI ever does: its defeat comes instead, battle/OmoriDefeat): its LOST DATA not dropped, but left in
     * its inventory (saved with it, should it leave before it comes back) for the one that comes back.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && KnifeRules.isOmori(player)) {
            event.getDrops().removeIf(drop -> isLostData(drop.getItem()) && player.getInventory().add(drop.getItem().copy()));
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        Inventory now = event.getEntity().getInventory(), was = event.getOriginal().getInventory();
        if (!event.isWasDeath() || now.countItem(ModItems.LOST_DATA.get()) > 0) {
            // (Or it came back with all it had: keepInventory.)
            return;
        }
        for (int i = 0; i < was.getContainerSize(); i++) {
            if (isLostData(was.getItem(i))) {
                now.add(was.getItem(i).copy());
            }
        }
    }

    /** Picked up by an OMORI: the same words as got. */
    @SubscribeEvent
    public static void onPickedUp(ItemEntityPickupEvent.Post event) {
        if (event.getPlayer() instanceof ServerPlayer player && KnifeRules.isOmori(player) && isLostData(event.getOriginalStack())) {
            told(player);
        }
    }
}
