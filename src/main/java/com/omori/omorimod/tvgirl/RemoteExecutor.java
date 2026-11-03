package com.omori.omorimod.tvgirl;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.network.ExecutorPayload;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * TV GIRL'S REMOTE EXECUTOR (from the RECYCLING MACHINE, set down as a KEY is: ImportantItemEntity) is one of an omori
 * player's IMPORTANT things in its POCKET. Used there (OMORI menu), it is equipped: its Minecraft item in OMORI's last
 * hotbar slot (whatever was there into the inventory, or dropped), held there as the SHINY KNIFE is in the first (it
 * can't be taken, moved, dropped or put anywhere else: SlotMixin, LocalPlayerMixin, RemoteExecutorItem, and here: it is put
 * back if it ever goes) until it is unequipped there again, or put away from the hand (sneak + use). Used from the hand:
 * TV GIRL's menu of hacks (client/RemoteExecutorScreen), once she has talked the player through it in front of her house
 * (headspace/LadderStory, beat "tv_girl_executor"); before that, she says so.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class RemoteExecutor {

    /** Its hotbar slot when equipped: OMORI's last, the 9th. */
    public static final int SLOT = 8;
    /** What marks the one equipped (in its custom data). */
    private static final String EQUIPPED = "OmoriEquipped";
    /** Set by the client code: TV GIRL's menu of hacks opened. */
    public static Runnable openScreen = () -> {
    };

    private RemoteExecutor() {
    }

    public static ExecutorData data(Player player) {
        return player.getData(ModAttachments.TV_GIRL);
    }

    public static void set(ServerPlayer player, ExecutorData data) {
        player.setData(ModAttachments.TV_GIRL, data);
        sync(player);
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ExecutorPayload(data(player)));
    }

    /** Whether the player has it (in its POCKET's IMPORTANT things). */
    public static boolean has(Player player) {
        return PocketUtil.get(player).count(PocketItem.REMOTE_EXECUTOR) > 0;
    }

    /** Whether its hacks work for the player: OMORI, with it, TV GIRL having talked it through. */
    public static boolean usable(Player player) {
        return JuiceUtil.isOmori(player) && has(player) && data(player).talked();
    }

    public static boolean isExecutor(ItemStack stack) {
        return stack.is(ModItems.TV_GIRLS_REMOTE_EXECUTOR.get());
    }

    /** Whether that is an equipped one (held in its slot). */
    public static boolean isEquippedOne(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return isExecutor(stack) && data != null && data.contains(EQUIPPED);
    }

    private static ItemStack equippedOne() {
        ItemStack stack = new ItemStack(ModItems.TV_GIRLS_REMOTE_EXECUTOR.get());
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(EQUIPPED, true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    /** Whether that slot of an inventory is held for it now (an omori player's last hotbar slot, equipped). */
    public static boolean lockedSlot(Inventory inventory, int slot) {
        return slot == SLOT && JuiceUtil.isOmori(inventory.player) && data(inventory.player).equipped();
    }

    /** Its name as said: an epic thing's. */
    public static Component name() {
        return PocketItem.REMOTE_EXECUTOR.displayName().copy().withStyle(style -> style.withColor(0xFF55FF));
    }

    /** Equipped (OMORI menu, IMPORTANT): into the last hotbar slot, whatever was there into the inventory or dropped. */
    public static void equip(ServerPlayer player) {
        if (!JuiceUtil.isOmori(player) || !has(player)) {
            return;
        }
        Inventory inventory = player.getInventory();
        removeEquipped(inventory);
        ItemStack there = inventory.getItem(SLOT);
        inventory.setItem(SLOT, equippedOne());
        give(player, there);
        set(player, data(player).withEquipped(true));
        ModSounds.playAt(player, ModSounds.MENU_EQUIP);
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".executor.equipped", name()));
    }

    /** Unequipped (OMORI menu, IMPORTANT): gone from the hotbar, still in the POCKET. */
    public static void unequip(ServerPlayer player) {
        removeEquipped(player.getInventory());
        if (player.containerMenu != null && isEquippedOne(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
        set(player, data(player).withEquipped(false));
    }

    /** Sneak + use: the one in the hand put away (into the POCKET, unless it is there already; equipped: unequipped). */
    public static void store(ServerPlayer player, ItemStack stack) {
        if (isEquippedOne(stack)) {
            unequip(player);
        } else {
            if (!has(player)) {
                PocketUtil.add(player, PocketItem.REMOTE_EXECUTOR, 1);
            }
            stack.shrink(1);
        }
        ModSounds.playAt(player, ModSounds.MENU_SELECT);
        OmoriMessages.show(player, Component.translatable("message." + OmoriMod.MOD_ID + ".pocket.stored", name()));
    }

    /** Used (its menu of hacks opened, TV GIRL having talked it through): once is enough for her word on it (LadderStory). */
    public static void used(ServerPlayer player) {
        if (!data(player).used()) {
            set(player, data(player).atLeast(ExecutorData.USED));
        }
    }

    /** Used before TV GIRL has talked the player through it: she wants to, in front of her house (it's more dramatic). */
    public static void talkFirst(ServerPlayer player) {
        ModSounds.playAt(player, ModSounds.HEADSPACE_TV_BLIP);
        OmoriMessages.show(player, Component.literal("TV GIRL"), Component.translatable("message." + OmoriMod.MOD_ID + ".executor.talk_first"));
    }

    private static void removeEquipped(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isEquippedOne(inventory.getItem(i))) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** Into the inventory, or on the ground if it's full. */
    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !isEquippedOne(stack) && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!data(player).equipped()) {
            if (player.tickCount % 20 == 0) {
                // (None held for it: an equipped one left over anywhere goes.)
                removeEquipped(player.getInventory());
            }
            return;
        }
        if (!JuiceUtil.isOmori(player) || !has(player)) {
            // No longer OMORI (or it is gone from the POCKET): off the hotbar.
            unequip(player);
            return;
        }
        Inventory inventory = player.getInventory();
        if (!isEquippedOne(inventory.getItem(SLOT))) {
            // Put back where it belongs (swapped with whatever took its place), or made again if it is gone.
            int at = -1;
            for (int i = 0; i < inventory.getContainerSize() && at < 0; i++) {
                if (i != SLOT && isEquippedOne(inventory.getItem(i))) {
                    at = i;
                }
            }
            ItemStack displaced = inventory.getItem(SLOT);
            if (at >= 0) {
                inventory.setItem(SLOT, inventory.getItem(at));
                inventory.setItem(at, displaced);
            } else {
                inventory.setItem(SLOT, equippedOne());
                give(player, displaced);
            }
        }
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i != SLOT && isEquippedOne(inventory.getItem(i))) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
        if (isEquippedOne(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    /** F (swap hands) can't move it to the off hand. */
    @SubscribeEvent
    public static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (isEquippedOne(event.getItemSwappedToMainHand()) || isEquippedOne(event.getItemSwappedToOffHand())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(drop -> isEquippedOne(drop.getItem()));
    }

    /** Nothing that takes what is held takes it (item frames, armor stands, allays). */
    @SubscribeEvent
    public static void onInteractEntity(PlayerInteractEvent.EntityInteract event) {
        if (isEquippedOne(event.getItemStack()) && takesHeld(event.getTarget())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onInteractEntityAt(PlayerInteractEvent.EntityInteractSpecific event) {
        if (isEquippedOne(event.getItemStack()) && takesHeld(event.getTarget())) {
            event.setCanceled(true);
        }
    }

    /** Whether {@code entity} takes what is held out to it (an item frame, an armor stand, an allay): also item/KeptItems. */
    public static boolean takesHeld(net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.decoration.ItemFrame || entity instanceof net.minecraft.world.entity.decoration.ArmorStand
                || entity instanceof net.minecraft.world.entity.animal.allay.Allay;
    }

    /** ...decorated pots neither (opened, used, as anything else). */
    @SubscribeEvent
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (isEquippedOne(event.getItemStack()) && event.getLevel().getBlockState(event.getPos()).getBlock()
                instanceof net.minecraft.world.level.block.DecoratedPotBlock) {
            event.setCanceled(true);
        }
    }

    /** An equipped one never lies on the ground, however it got there. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && isEquippedOne(item.getItem())) {
            event.setCanceled(true);
        }
    }
}
