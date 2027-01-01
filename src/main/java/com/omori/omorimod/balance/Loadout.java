package com.omori.omorimod.balance;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/**
 * The weapon and the armor of the player an OMORI is made as strong as (balance/Balance), enchanted or not: Sharpness on the
 * one, Protection on each piece of the other (what counts of enchantments in a fight of two, one against one). Any item of
 * the game's, other mods' too (the user, 2027-01-01: "hacer que admita armas y armaduras de otros mods"), by what it says it
 * gives (its attributes); AIR: nothing there. What they do not say (what a mod's weapon does by itself, a gun's shot, a
 * sword put together of parts) is written by hand over it, number by number.
 *
 * @param armor      its helmet, chestplate, leggings and boots
 * @param protection the level of Protection on each of them
 * @param byHand     the numbers written by hand, in place of what its things say
 */
public record Loadout(Item weapon, int sharpness, List<Item> armor, List<Integer> protection, Map<Gear.Stat, Double> byHand) {

    /** Where each piece of armor goes, in their order here. */
    public static final List<EquipmentSlot> PIECES = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    /** The most an enchantment can have (Minecraft's own: 5 and 4; a command gives more). */
    public static final int MOST = 255;
    /** What of it is its weapon's, and what its armor's (written by hand, they go with them). */
    private static final Set<Gear.Stat> WEAPONS = Set.of(Gear.Stat.DAMAGE, Gear.Stat.SHARPNESS, Gear.Stat.SWINGS),
            ARMORS = Set.of(Gear.Stat.ARMOR, Gear.Stat.TOUGHNESS, Gear.Stat.PROTECTION, Gear.Stat.HEALTH);

    static final List<Item> BARE = List.of(Items.AIR, Items.AIR, Items.AIR, Items.AIR);
    public static final Loadout NOTHING = new Loadout(Items.AIR, 0, BARE, List.of(0, 0, 0, 0));

    private static final Logger LOGGER = LogUtils.getLogger();
    /** What could not be read, told once each. */
    private static final Set<Item> UNREAD = ConcurrentHashMap.newKeySet();

    public Loadout {
        armor = List.copyOf(armor);
        protection = List.copyOf(protection);
        byHand = Map.copyOf(byHand);
        if (armor.size() != PIECES.size() || protection.size() != PIECES.size()) {
            throw new IllegalArgumentException("Four pieces of armor: " + armor + " " + protection);
        }
    }

    public Loadout(Item weapon, int sharpness, List<Item> armor, List<Integer> protection) {
        this(weapon, sharpness, armor, protection, Map.of());
    }

    /** (What was written by hand of the one before is not its.) */
    public Loadout withWeapon(Item weapon) {
        return new Loadout(weapon, sharpness, armor, protection, without(WEAPONS));
    }

    public Loadout withSharpness(int level) {
        return new Loadout(weapon, Math.clamp(level, 0, MOST), armor, protection, without(Set.of(Gear.Stat.SHARPNESS)));
    }

    public Loadout withArmor(List<Item> armor) {
        return new Loadout(weapon, sharpness, armor, protection, without(ARMORS));
    }

    public Loadout withPiece(int piece, Item item) {
        List<Item> pieces = new ArrayList<>(armor);
        pieces.set(piece, item);
        return withArmor(pieces);
    }

    /** The same Protection on all of it. */
    public Loadout withProtection(int level) {
        int each = Math.clamp(level, 0, MOST);
        return new Loadout(weapon, sharpness, armor, List.of(each, each, each, each), without(Set.of(Gear.Stat.PROTECTION)));
    }

    /** That number written by hand. */
    public Loadout with(Gear.Stat stat, double value) {
        Map<Gear.Stat, Double> numbers = without(Set.of(stat));
        numbers.put(stat, stat.within(value));
        return with(numbers);
    }

    /** Those numbers, and no others, written by hand. */
    public Loadout with(Map<Gear.Stat, Double> byHand) {
        return new Loadout(weapon, sharpness, armor, protection, byHand);
    }

    /** That number as its things say. */
    public Loadout asSaid(Gear.Stat stat) {
        return with(without(Set.of(stat)));
    }

    private Map<Gear.Stat, Double> without(Set<Gear.Stat> stats) {
        Map<Gear.Stat, Double> numbers = new EnumMap<>(Gear.Stat.class);
        numbers.putAll(byHand);
        numbers.keySet().removeAll(stats);
        return numbers;
    }

    /** What a player comes to with it: what its things say, but for what is written by hand. */
    public Gear gear() {
        Gear gear = says();
        for (Map.Entry<Gear.Stat, Double> number : byHand.entrySet()) {
            gear = gear.with(number.getKey(), number.getKey().within(number.getValue()));
        }
        return gear;
    }

    /** ...by what its things say alone. */
    public Gear says() {
        Reading reading = new Reading();
        reading.add(new ItemStack(weapon), EquipmentSlot.MAINHAND);
        int levels = 0;
        for (int i = 0; i < PIECES.size(); i++) {
            reading.add(new ItemStack(armor.get(i)), PIECES.get(i));
            levels += armor.get(i) == Items.AIR ? 0 : protection.get(i);
        }
        return reading.gear(weapon == Items.AIR || sharpness <= 0 ? 0 : 0.5 + 0.5 * sharpness, levels);
    }

    /** What else its things give, that counts for nothing in such a fight (their attributes: speed, reach...). */
    public void others(BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        others(weapon, EquipmentSlot.MAINHAND, to);
        for (int i = 0; i < PIECES.size(); i++) {
            others(armor.get(i), PIECES.get(i), to);
        }
    }

    private static void others(Item item, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        List<Holder<Attribute>> counted = List.of(Attributes.ATTACK_DAMAGE, Attributes.ATTACK_SPEED, Attributes.MAX_HEALTH, Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS);
        gives(new ItemStack(item), slot, (attribute, modifier) -> {
            if (!counted.contains(attribute) && modifier.amount() != 0) to.accept(attribute, modifier);
        });
    }

    /** What that thing gives in that slot. (Other mods' things say it with their own code: one that fails at it gives nothing, and no more comes of it.) */
    static void gives(ItemStack stack, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> to) {
        if (stack.isEmpty()) {
            return;
        }
        try {
            stack.forEachModifier(slot, to);
        } catch (RuntimeException | LinkageError e) {
            if (UNREAD.add(stack.getItem())) {
                LOGGER.warn("What {} gives could not be read", id(stack.getItem()), e);
            }
        }
    }

    /** A player's five attributes that count, with what its things give of them. */
    static final class Reading {
        private final AttributeInstance damage = of(Attributes.ATTACK_DAMAGE, 1), swings = of(Attributes.ATTACK_SPEED, 4), health = of(Attributes.MAX_HEALTH, 20),
                points = of(Attributes.ARMOR, 0), toughness = of(Attributes.ARMOR_TOUGHNESS, 0);
        private final List<AttributeInstance> all = List.of(damage, swings, health, points, toughness);

        private static AttributeInstance of(Holder<Attribute> attribute, double base) {
            AttributeInstance instance = new AttributeInstance(attribute, changed -> {
            });
            instance.setBaseValue(base);
            return instance;
        }

        void add(ItemStack stack, EquipmentSlot slot) {
            gives(stack, slot, (attribute, modifier) -> all.stream().filter(instance -> instance.getAttribute().equals(attribute))
                    .forEach(instance -> instance.addOrUpdateTransientModifier(modifier)));
        }

        Gear gear(double sharpness, double protection) {
            return new Gear(Math.max(Gear.Stat.DAMAGE.least, damage.getValue()), sharpness, swings.getValue(), points.getValue(), toughness.getValue(),
                    Math.clamp(protection, 0, 20), health.getValue());
        }
    }

    /** Whether there is nothing at all in it. */
    public boolean bare() {
        return weapon == Items.AIR && armor.equals(BARE) && byHand.isEmpty();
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
        return String.join(", ", words);
    }

    /** What it comes to, in words of the game's files: "8 + 3 a hit, 1.6 hits a second, armor 20, ..."; what was written by hand, said so. */
    public String numbers() {
        Gear gear = gear();
        String numbers = String.format("%s + %s a hit, %s hits a second, armor %s, toughness %s, protection %s, health %s", number(gear.damage()), number(gear.sharpness()),
                number(gear.swings()), number(gear.armor()), number(gear.toughness()), number(gear.protection()), number(gear.health()));
        return byHand.isEmpty() ? numbers : numbers + " (by hand: " + byHand.keySet().stream().sorted().map(stat -> stat.id).collect(Collectors.joining(", ")) + ")";
    }

    /** A number as it is best read: 8, 1.6, 12.25. */
    public static String number(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
}
