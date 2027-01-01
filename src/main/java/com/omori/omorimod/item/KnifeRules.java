package com.omori.omorimod.item;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.message.OmoriMessages;
import com.omori.omorimod.skill.OmoriDamageTypes;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import com.omori.omorimod.stats.OmoriStatsApplier;
import com.omori.omorimod.stats.OmoriStatsConfig;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The knife of omori players (one of OMORI's knives, KnifeKind; which one each has: ModAttachments.KNIFE, KnifeData):
 * <ul>
 *     <li>always in the first hotbar slot; it never moves, drops or leaves (other code:
 *     ShinyKnifeItem#onDroppedByPlayer, SlotMixin, LocalPlayerMixin);</li>
 *     <li>their melee attacks always use it, whatever is selected (LivingEntityMixin, PlayerMixin);</li>
 *     <li>they can't use other weapons (bows, crossbows, tridents, shields...) nor wear armor;</li>
 *     <li>it wears (the user's): the HEART each of its hits takes off whoever it hits is counted (its OMORI's own melee
 *     hits, with whatever it has selected: not its skills), and after as much as its kind takes (KnifeKind#wears) the
 *     SHINY KNIFE is a KNIFE, that one a DULL KNIFE, that one a RUSTY KNIFE, which stays; only ABBI's gift makes it the
 *     RED KNIFE, whichever it was (abyss/AbbiPools);</li>
 *     <li>the other knives an OMORI may come to carry (out of the creative tab) are no knife of its: kept about its
 *     inventory as anything (never out of it: KeptItems, SlotMixin), they are for changing its knife
 *     (ShinyKnifeItem#use: {@link #swap}).</li>
 * </ul>
 * /omoriknife tells of it and sets it (commands/OmoriKnifeCommand).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class KnifeRules {

    private static final String KEY = "knife." + OmoriMod.MOD_ID + ".";
    public static final int KNIFE_SLOT = 0;
    /** What omori players hold for attribute / enchantment purposes when the real knife isn't there yet (each knife's). */
    private static final Map<KnifeKind, ItemStack> TEMPLATES = new EnumMap<>(KnifeKind.class);
    /** The HEART of who an OMORI's knife is hitting right now, before the hit (no more than that is counted). Server thread. */
    private static final Map<LivingEntity, Float> HEART_BEFORE = new WeakHashMap<>();

    private KnifeRules() {
    }

    public static boolean isOmori(Player player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }

    /** Whether that is one of OMORI's knives. */
    public static boolean isKnife(ItemStack stack) {
        return stack.getItem() instanceof ShinyKnifeItem;
    }

    /** That player's knife as kept with it (the server's). */
    public static KnifeData data(Player player) {
        return player.getData(ModAttachments.KNIFE);
    }

    /**
     * The knife that player has. On a client: the one seen in its knife's slot (its own inventory is known there; of
     * the others only what they hold), the SHINY KNIFE if none is.
     */
    public static KnifeKind kind(Player player) {
        if (player.level().isClientSide) {
            KnifeKind there = KnifeKind.of(player.getInventory().getItem(KNIFE_SLOT));
            return there == null ? KnifeKind.SHINY : there;
        }
        return data(player).worn();
    }

    /** The omori player's knife (the one in its first hotbar slot, if it's there yet). */
    public static ItemStack knifeOf(Player player) {
        ItemStack inSlot = player.getInventory().getItem(KNIFE_SLOT);
        if (isKnife(inSlot)) {
            return inSlot;
        }
        // Created lazily: this class is loaded before items are registered.
        return TEMPLATES.computeIfAbsent(kind(player), kind -> new ItemStack(kind.item()));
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

    // ---------------------------------------------------------------- which knife it has

    /**
     * That OMORI's knife as said from now on: the item in its slot, what it hits for and what it gives its stats, at
     * once.
     */
    private static void set(ServerPlayer player, KnifeData data) {
        player.setData(ModAttachments.KNIFE, data);
        if (isOmori(player) && !WhiteSpaceStory.withoutKnife(player)) {
            enforce(player);
            refreshMainHandModifiers(player);
        }
        OmoriStatsApplier.apply(player, false);
    }

    /**
     * Its knife made that one, new (the creative tab's knives, /omoriknife set): nothing dealt with it yet. The RED
     * KNIFE: over the one it had worn its own into, which is kept under it.
     */
    public static void become(ServerPlayer player, KnifeKind kind) {
        KnifeData data = data(player);
        set(player, kind == KnifeKind.RED ? new KnifeData(data.kind(), true, 0, data.total()) : new KnifeData(kind, false, 0, data.total()));
    }

    /** ABBI's RED KNIFE taken back (her pools as before any gave: AbbiPools#reset): the knife it had worn its own into, again. */
    public static void takeRed(ServerPlayer player) {
        KnifeData data = data(player);
        if (data.red()) {
            set(player, new KnifeData(data.kind(), false, 0, data.total()));
        }
    }

    /** How much HEART it has taken off others with the knife it has now, set (/omoriknife damage): it wears as it would. */
    public static void setDealt(ServerPlayer player, float dealt) {
        KnifeData data = data(player);
        player.setData(ModAttachments.KNIFE, new KnifeData(data.kind(), data.red(), 0, Math.max(0, data.total() - data.dealt())));
        dealt(player, Math.max(0, dealt));
    }

    /**
     * HEART that OMORI took off someone with its knife: counted, and once it is as much as the knife takes to wear, it is
     * the next one (what was dealt past that is not carried over: the next starts new), its OMORI told.
     */
    public static void dealt(ServerPlayer player, float heart) {
        if (heart <= 0 || Float.isNaN(heart)) {
            return;
        }
        KnifeData data = data(player);
        float dealt = data.dealt() + heart;
        double total = data.total() + heart;
        KnifeKind next = data.next();
        if (next == null || dealt < data.needs()) {
            player.setData(ModAttachments.KNIFE, new KnifeData(data.kind(), data.red(), dealt, total));
            return;
        }
        KnifeKind was = data.kind();
        set(player, new KnifeData(next, false, 0, total));
        ModSounds.playAt(player, ModSounds.MENU_EQUIP);
        OmoriMessages.show(player, Component.translatable(KEY + "worn", was.caps(), next.caps()));
    }

    /**
     * Another knife, held by an OMORI, made its knife (ShinyKnifeItem#use): that one in its knife's slot now, the one
     * that was there given back to hold in its place (returned). The same one as it has: nothing changes.
     */
    public static ItemStack swap(ServerPlayer player, ItemStack held) {
        KnifeKind to = KnifeKind.of(held);
        Inventory inventory = player.getInventory();
        ItemStack own = inventory.getItem(KNIFE_SLOT);
        if (to == null || !isKnife(own) || own == held || WhiteSpaceStory.withoutKnife(player)) {
            return held;
        }
        if (to == kind(player)) {
            OmoriMessages.show(player, Component.translatable(KEY + "same", to.caps()));
            return held;
        }
        inventory.setItem(KNIFE_SLOT, held);
        become(player, to);
        ModSounds.playAt(player, ModSounds.MENU_EQUIP);
        OmoriMessages.show(player, Component.translatable(KEY + "swapped", to.caps()));
        return own;
    }

    // ---------------------------------------------------------------- its wear

    /** The OMORI whose knife's hit that is (its own melee hit: no skill of its, nothing it threw), on someone else. */
    @Nullable
    public static ServerPlayer knifeHit(DamageSource source, LivingEntity target) {
        return source.getEntity() instanceof ServerPlayer player && player != target && source.getDirectEntity() == player
                && !source.is(OmoriDamageTypes.IS_SKILL) && isOmori(player) ? player : null;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onKnifeHits(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (!target.level().isClientSide && knifeHit(event.getSource(), target) != null) {
            HEART_BEFORE.put(target, target.getHealth());
        }
    }

    /**
     * What a hit of an OMORI's knife took: the HEART its target lost (no more than it had; of one of OMORI's enemies with
     * more HEART than a mob can have, as much as it lost of it: OmoriFoe#heartScale; of OMORI?, as it comes: AsItComes).
     */
    @SubscribeEvent
    public static void onKnifeHit(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        Float before = HEART_BEFORE.remove(target);
        ServerPlayer attacker = knifeHit(event.getSource(), target);
        if (attacker == null || before == null) {
            return;
        }
        float taken = Math.min(event.getNewDamage(), before);
        dealt(attacker, target instanceof OmoriFoe foe ? taken * foe.heartScale() : AsItComes.own(target) ? taken / AsItComes.heartTimes(target) : taken);
    }

    /** What each of OMORI's knives hits for, as the config has it (OmoriStatsConfig, stats.knives): on it, told of it, and for whoever holds it. */
    @SubscribeEvent
    public static void onModifiers(ItemAttributeModifierEvent event) {
        KnifeKind kind = KnifeKind.of(event.getItemStack());
        if (kind != null && OmoriStatsConfig.knife(kind) != kind.attack()) {
            event.replaceModifier(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, OmoriStatsConfig.knife(kind) - 1,
                    AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        }
    }

    // ---------------------------------------------------------------- always there

    /**
     * OMORI digs with its knife (a pickaxe, an axe and a shovel at once, of the material and with the Efficiency of the
     * knife it has: ShinyKnifeItem, KnifeKind) whatever is selected: as fast as the knife digs that (or what it holds,
     * if that is better).
     */
    @SubscribeEvent
    public static void onBreakSpeed(net.neoforged.neoforge.event.entity.player.PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!isOmori(player)) {
            return;
        }
        float held = Math.max(1, player.getMainHandItem().getDestroySpeed(event.getState()));
        float knife = ShinyKnifeItem.digSpeed(kind(player), event.getState());
        event.setNewSpeed(Math.max(event.getNewSpeed(), event.getOriginalSpeed() / held * knife));
    }

    /** ...and gets what drops with it (or with what it holds). */
    @SubscribeEvent
    public static void onHarvestCheck(net.neoforged.neoforge.event.entity.player.PlayerEvent.HarvestCheck event) {
        if (isOmori(event.getEntity()) && ShinyKnifeItem.digsUp(kind(event.getEntity()), event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        // (OMORI's shell at STRANGER's last stand is of no class, and has the knife it was given: without this it lost it
        // the tick after, and walked with an empty hand.)
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof com.omori.omorimod.stranger.OmoriShell)) {
            if (isOmori(player)) {
                if (WhiteSpaceStory.withoutKnife(player)) {
                    // OMORI has to find it in WHITE SPACE first (WhiteSpaceStory).
                    removeKnives(player);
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
                removeKnives(player);
            }
        }
    }

    /**
     * Its knife (the one it has: {@link #kind}) in the first hotbar slot, no armor worn. Any other knife it carries is
     * left where it is (for changing its knife: {@link #swap}).
     */
    private static void enforce(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        Item own = kind(player).item();
        if (!isKnife(inventory.getItem(KNIFE_SLOT))) {
            int knifeAt = findKnife(inventory, own);
            ItemStack displaced = inventory.getItem(KNIFE_SLOT);
            if (knifeAt >= 0) {
                // Put back where it belongs, swapping with whatever took its place (e.g. a pick-block swap).
                inventory.setItem(KNIFE_SLOT, inventory.getItem(knifeAt));
                inventory.setItem(knifeAt, displaced);
            } else {
                inventory.setItem(KNIFE_SLOT, new ItemStack(own));
                give(player, displaced);
            }
        }
        ItemStack knife = inventory.getItem(KNIFE_SLOT);
        if (!knife.is(own)) {
            // Another knife than the one it has (worn into the next just now, ABBI's RED KNIFE given or taken back): now
            // that one, with whatever was on it (its enchantments, a name); it hits as that one at once, whatever is
            // selected.
            inventory.setItem(KNIFE_SLOT, knife.transmuteCopy(own, 1));
            refreshMainHandModifiers(player);
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.isArmor() && isForbiddenArmor(player.getItemBySlot(slot))) {
                ItemStack armor = player.getItemBySlot(slot);
                player.setItemSlot(slot, ItemStack.EMPTY);
                give(player, armor);
            }
        }
    }

    /** Where in the inventory, out of its slot, a knife of that kind is (-1: nowhere). */
    private static int findKnife(Inventory inventory, Item kind) {
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (i != KNIFE_SLOT && inventory.getItem(i).is(kind)) {
                return i;
            }
        }
        return -1;
    }

    /** Removes every knife from the inventory (whoever is no OMORI, or one that hasn't found its knife yet, has none). */
    private static void removeKnives(Player player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (isKnife(inventory.getItem(i))) {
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
