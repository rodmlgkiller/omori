package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TridentItem;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * The SHINY KNIFE of omori players:
 * <ul>
 *     <li>always in the first hotbar slot, the only knife they have; it never moves, drops or leaves (other code:
 *     ShinyKnifeItem#onDroppedByPlayer, SlotMixin, LocalPlayerMixin);</li>
 *     <li>their melee attacks always use it, whatever is selected (LivingEntityMixin, PlayerMixin);</li>
 *     <li>they can't use other weapons (bows, crossbows, tridents, shields...) nor wear armor.</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KnifeRules {

    public static final int KNIFE_SLOT = 0;
    /** What omori players hold for attribute / enchantment purposes when the real knife isn't there yet. */
    private static ItemStack knifeTemplate;

    private KnifeRules() {
    }

    public static boolean isOmori(Player player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }

    public static boolean isKnife(ItemStack stack) {
        return stack.is(ModItems.SHINY_KNIFE.get());
    }

    /** The omori player's knife (the one in its first hotbar slot, if it's there yet). */
    public static ItemStack knifeOf(Player player) {
        ItemStack inSlot = player.getInventory().getItem(KNIFE_SLOT);
        if (isKnife(inSlot)) {
            return inSlot;
        }
        // Created lazily: this class is loaded before items are registered.
        if (knifeTemplate == null) {
            knifeTemplate = new ItemStack(ModItems.SHINY_KNIFE.get());
        }
        return knifeTemplate;
    }

    /** Weapons other than the knife; omori players can't use them. */
    public static boolean isForbiddenWeapon(ItemStack stack) {
        Item item = stack.getItem();
        return !isKnife(stack) && (item instanceof ProjectileWeaponItem || item instanceof TridentItem
                || item instanceof ShieldItem || item instanceof MaceItem);
    }

    public static boolean isForbiddenArmor(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem;
    }

    /**
     * OMORI digs with its knife (an iron pickaxe, axe and shovel at once: ShinyKnifeItem) whatever is selected: as fast
     * as the knife digs that (or what it holds, if that is better).
     */
    @SubscribeEvent
    public static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!isOmori(player)) {
            return;
        }
        float held = Math.max(1, player.getMainHandItem().getDestroySpeed(event.getState()));
        float knife = ShinyKnifeItem.digSpeed(event.getState());
        event.setNewSpeed(Math.max(event.getNewSpeed(), event.getOriginalSpeed() / held * knife));
    }

    /** ...and gets what drops with it (or with what it holds). */
    @SubscribeEvent
    public static void onHarvestCheck(net.neoforged.neoforge.event.entity.player.PlayerEvent.HarvestCheck event) {
        if (isOmori(event.getEntity()) && ShinyKnifeItem.digsUp(event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (isOmori(player)) {
                if (WhiteSpaceStory.withoutKnife(player)) {
                    // OMORI has to find it in WHITE SPACE first (WhiteSpaceStory).
                    removeKnives(player, -1);
                } else {
                    enforce(player);
                }
                // Vanilla only adds the new main hand item's modifiers when it isn't empty: switching to an empty
                // slot drops the knife's (see LivingEntityMixin). Put them back.
                AttributeInstance attack = player.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attack != null && attack.getModifier(Item.BASE_ATTACK_DAMAGE_ID) == null) {
                    refreshMainHandModifiers(player);
                }
            } else {
                removeKnives(player, -1);
            }
        }
    }

    /** Knife in the first hotbar slot, no other knife anywhere, no armor worn. */
    private static void enforce(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        if (!isKnife(inventory.getItem(KNIFE_SLOT))) {
            int knifeAt = findKnife(inventory);
            ItemStack displaced = inventory.getItem(KNIFE_SLOT);
            if (knifeAt >= 0) {
                // Put back where it belongs, swapping with whatever took its place (e.g. a pick-block swap).
                inventory.setItem(KNIFE_SLOT, inventory.getItem(knifeAt));
                inventory.setItem(knifeAt, displaced);
            } else {
                inventory.setItem(KNIFE_SLOT, new ItemStack(ModItems.SHINY_KNIFE.get()));
                give(player, displaced);
            }
        }
        removeKnives(player, KNIFE_SLOT);
        if (isKnife(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() && isForbiddenArmor(player.getItemBySlot(slot))) {
                ItemStack armor = player.getItemBySlot(slot);
                player.setItemSlot(slot, ItemStack.EMPTY);
                give(player, armor);
            }
        }
    }

    private static int findKnife(Inventory inventory) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i != KNIFE_SLOT && isKnife(inventory.getItem(i))) {
                return i;
            }
        }
        return -1;
    }

    /** Removes every knife from the inventory except the one in {@code keepSlot} (-1: remove all). */
    private static void removeKnives(Player player, int keepSlot) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i != keepSlot && isKnife(inventory.getItem(i))) {
                inventory.setItem(i, ItemStack.EMPTY);
            }
        }
    }

    /** Into the inventory, or on the ground if it's full. */
    private static void give(ServerPlayer player, ItemStack stack) {
        if (!stack.isEmpty() && !player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** Dying never drops the knife (the new player gets it back on its first tick). */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        event.getDrops().removeIf(drop -> isKnife(drop.getItem()));
    }

    /** No knife ever lies on the ground, however it got there. */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ItemEntity item && isKnife(item.getItem())) {
            event.setCanceled(true);
        }
    }

    /** F (swap hands) can't move the knife to the off hand. */
    @SubscribeEvent
    public static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (isKnife(event.getItemSwappedToMainHand()) || isKnife(event.getItemSwappedToOffHand())) {
            event.setCanceled(true);
        }
    }

    /** Bows, crossbows, tridents, shields... and putting on armor with right click. */
    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        ItemStack stack = event.getItemStack();
        if (isOmori(event.getEntity()) && (isForbiddenWeapon(stack) || isForbiddenArmor(stack))) {
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
        }
    }

    /**
     * Re-applies the main hand attack modifiers right away after a class change: the knife's when becoming omori,
     * the selected item's when leaving it (vanilla only does it when the held item changes).
     */
    public static void refreshMainHandModifiers(Player player) {
        ItemStack held = isOmori(player) ? knifeOf(player) : player.getMainHandItem();
        for (Holder<Attribute> attribute : List.of(Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED)) {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(Item.BASE_ATTACK_DAMAGE_ID);
                instance.removeModifier(Item.BASE_ATTACK_SPEED_ID);
            }
        }
        held.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifier.id());
                instance.addTransientModifier(modifier);
            }
        });
    }
}
