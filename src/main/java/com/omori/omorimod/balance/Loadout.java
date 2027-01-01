package com.omori.omorimod.balance;

import com.omori.omorimod.item.ShinyKnifeItem;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The weapon and the armor of the player an OMORI is made as strong as (balance/Balance), enchanted or not: Sharpness on the
 * one, Protection on each piece of the other (what counts of enchantments in a fight of two, one against one). Any item of
 * the game's, other mods' too, by what it gives; AIR: nothing there.
 *
 * @param armor      its helmet, chestplate, leggings and boots
 * @param protection the level of Protection on each of them
 */
public record Loadout(Item weapon, int sharpness, List<Item> armor, List<Integer> protection) {

    /** Where each piece of armor goes, in their order here. */
    public static final List<EquipmentSlot> PIECES = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    /** The most an enchantment can have (Minecraft's own: 5 and 4; a command gives more). */
    public static final int MOST = 255;
    /** A whole armor of one material. */
    public record Armor(ResourceLocation material, List<Item> pieces) {
    }

    private static final List<Item> BARE = List.of(Items.AIR, Items.AIR, Items.AIR, Items.AIR);

    public Loadout {
        armor = List.copyOf(armor);
        protection = List.copyOf(protection);
        if (armor.size() != PIECES.size() || protection.size() != PIECES.size()) {
            throw new IllegalArgumentException("Four pieces of armor: " + armor + " " + protection);
        }
    }

    public Loadout withWeapon(Item weapon) {
        return new Loadout(weapon, sharpness, armor, protection);
    }

    public Loadout withSharpness(int level) {
        return new Loadout(weapon, Math.clamp(level, 0, MOST), armor, protection);
    }

    public Loadout withArmor(List<Item> armor) {
        return new Loadout(weapon, sharpness, armor, protection);
    }

    public Loadout withPiece(int piece, Item item) {
        List<Item> pieces = new ArrayList<>(armor);
        pieces.set(piece, item);
        return withArmor(pieces);
    }

    /** The same Protection on all of it. */
    public Loadout withProtection(int level) {
        int each = Math.clamp(level, 0, MOST);
        return new Loadout(weapon, sharpness, armor, List.of(each, each, each, each));
    }

    /** What a player comes to with it. */
    public Gear gear() {
        AttributeInstance damage = of(Attributes.ATTACK_DAMAGE, 1), swings = of(Attributes.ATTACK_SPEED, 4), health = of(Attributes.MAX_HEALTH, 20),
                points = of(Attributes.ARMOR, 0), toughness = of(Attributes.ARMOR_TOUGHNESS, 0);
        List<AttributeInstance> all = List.of(damage, swings, health, points, toughness);
        gives(weapon, EquipmentSlot.MAINHAND, all);
        int levels = 0;
        for (int i = 0; i < PIECES.size(); i++) {
            gives(armor.get(i), PIECES.get(i), all);
            levels += armor.get(i) == Items.AIR ? 0 : protection.get(i);
        }
        return new Gear(damage.getValue(), weapon == Items.AIR || sharpness <= 0 ? 0 : 0.5 + 0.5 * sharpness, swings.getValue(),
                points.getValue(), toughness.getValue(), Math.min(20, levels), health.getValue());
    }

    private static AttributeInstance of(Holder<Attribute> attribute, double base) {
        AttributeInstance instance = new AttributeInstance(attribute, changed -> {
        });
        instance.setBaseValue(base);
        return instance;
    }

    private static void gives(Item item, EquipmentSlot slot, List<AttributeInstance> to) {
        if (item != Items.AIR) {
            new ItemStack(item).forEachModifier(slot, (attribute, modifier) -> to.stream().filter(instance -> instance.getAttribute().equals(attribute))
                    .forEach(instance -> instance.addOrUpdateTransientModifier(modifier)));
        }
    }

    /** What that one holds and wears (an OMORI's knife is not a player's weapon: none). */
    public static Loadout worn(LivingEntity player) {
        ItemStack held = player.getMainHandItem();
        List<Item> armor = new ArrayList<>();
        List<Integer> protection = new ArrayList<>();
        for (EquipmentSlot slot : PIECES) {
            ItemStack piece = player.getItemBySlot(slot);
            armor.add(piece.isEmpty() ? Items.AIR : piece.getItem());
            protection.add(level(piece, Enchantments.PROTECTION));
        }
        boolean knife = held.isEmpty() || held.getItem() instanceof ShinyKnifeItem;
        return new Loadout(knife ? Items.AIR : held.getItem(), knife ? 0 : level(held, Enchantments.SHARPNESS), armor, protection);
    }

    private static int level(ItemStack stack, ResourceKey<Enchantment> enchantment) {
        return stack.getEnchantments().entrySet().stream().filter(entry -> entry.getKey().is(enchantment)).mapToInt(Map.Entry::getValue).max().orElse(0);
    }

    /** Whether there is nothing at all in it. */
    public boolean bare() {
        return weapon == Items.AIR && armor.equals(BARE);
    }

    /** The weapons there are to choose from: none, then every sword, axe, trident and the like (no tools, not OMORI's knives). */
    public static List<Item> weapons() {
        List<Item> weapons = new ArrayList<>(List.of(Items.AIR));
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof ShinyKnifeItem) && !(item instanceof DiggerItem && !(item instanceof AxeItem)) && hits(item)) {
                weapons.add(item);
            }
        }
        return weapons;
    }

    private static boolean hits(Item item) {
        AttributeInstance damage = of(Attributes.ATTACK_DAMAGE, 1);
        gives(item, EquipmentSlot.MAINHAND, List.of(damage));
        return damage.getValue() > 1;
    }

    /** What there is to choose from for that piece of armor: none, then all there is. */
    public static List<Item> pieces(int piece) {
        List<Item> pieces = new ArrayList<>(List.of(Items.AIR));
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ArmorItem armor && armor.getType() != ArmorItem.Type.BODY && armor.getEquipmentSlot() == PIECES.get(piece)) {
                pieces.add(item);
            }
        }
        return pieces;
    }

    /** The whole armors there are: none, then each material with its four pieces. */
    public static List<Armor> armors() {
        Map<Holder<ArmorMaterial>, Item[]> found = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item instanceof ArmorItem armor && armor.getType() != ArmorItem.Type.BODY) {
                Item[] pieces = found.computeIfAbsent(armor.getMaterial(), material -> new Item[PIECES.size()]);
                int piece = PIECES.indexOf(armor.getEquipmentSlot());
                if (pieces[piece] == null) {
                    pieces[piece] = item;
                }
            }
        }
        List<Armor> armors = new ArrayList<>(List.of(new Armor(ResourceLocation.withDefaultNamespace("none"), BARE)));
        found.forEach((material, pieces) -> {
            if (List.of(0, 1, 2, 3).stream().allMatch(i -> pieces[i] != null)) {
                armors.add(new Armor(material.unwrapKey().map(ResourceKey::location).orElseGet(() -> BuiltInRegistries.ITEM.getKey(pieces[1])), List.of(pieces)));
            }
        });
        return armors;
    }

    /** That item of the game's (an id that is none: nothing). */
    public static Item item(String id) {
        ResourceLocation key = ResourceLocation.tryParse(id.trim());
        return key == null ? Items.AIR : BuiltInRegistries.ITEM.get(key);
    }

    /** ...and its id ("": nothing). */
    public static String id(Item item) {
        return item == Items.AIR ? "" : BuiltInRegistries.ITEM.getKey(item).toString();
    }

    /** In words of the game's files: "minecraft:netherite_sword (Sharpness 5), ...". */
    public String words() {
        List<String> words = new ArrayList<>();
        words.add((weapon == Items.AIR ? "no weapon" : id(weapon)) + (weapon != Items.AIR && sharpness > 0 ? " (Sharpness " + sharpness + ")" : ""));
        for (int i = 0; i < PIECES.size(); i++) {
            if (armor.get(i) != Items.AIR) {
                words.add(id(armor.get(i)) + (protection.get(i) > 0 ? " (Protection " + protection.get(i) + ")" : ""));
            }
        }
        if (armor.equals(BARE)) {
            words.add("no armor");
        }
        return words.stream().collect(Collectors.joining(", "));
    }
}
