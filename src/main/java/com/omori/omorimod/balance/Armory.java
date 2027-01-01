package com.omori.omorimod.balance;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.ShinyKnifeItem;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.AnimalArmorItem;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MinecartItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShovelItem;
import net.neoforged.neoforge.common.Tags;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * What there is to choose a player's weapon and armor from (Loadout): every thing of the game's and of any mod's, told by
 * what it gives and not by what it is made of. A weapon: whatever hits harder than a bare hand (but OMORI's knives); a piece
 * of armor: whatever is worn in that place and gives something that counts; a whole armor: the pieces of one material (two
 * of them at least: some have no leggings), or of one name where a mod made all of its armors of the same. There too, to be
 * found by whoever looks for them, the tools, and what may be a weapon and does not say what it does (Kind). As it is now:
 * some of it is only known with a world open (its tags; what some mods' files say).
 *
 * @param pieces helmets, chestplates, leggings and boots
 */
public record Armory(List<Choice> weapons, List<List<Choice>> pieces, List<Choice> armors) {

    /**
     * Something to choose: a thing, or the four pieces of an armor (AIR: none there).
     *
     * @param id   its name among the game's files (an armor's: its material's)
     * @param mod  whose it is
     * @param gear what a player with that and nothing else comes to
     */
    public record Choice(ResourceLocation id, String mod, List<Item> items, Gear gear, Kind kind) {

        public Item item() {
            return items.getFirst();
        }

        public boolean nothing() {
            return items.stream().allMatch(item -> item == Items.AIR);
        }

        /** How much of a weapon it is: what it takes in a second (more than two hits are not felt). */
        public double hits() {
            return gear.damage() * Math.min(2, gear.swings());
        }

        /** How much of an armor it is: how long one lasts in it. */
        public double lasts() {
            return gear.health() / gear.takes(10);
        }
    }

    public enum Kind {
        /** A weapon, a piece of armor, an armor. */
        ARMS,
        /** It hits, but to work with it is what it is for. */
        TOOL,
        /** What it does it does not say: a bow, a gun, a staff, a sword put together of parts; worn, and nothing that counts. */
        UNTOLD
    }

    private static final Gear BARE = Loadout.NOTHING.says();
    private static final ResourceLocation NONE = ResourceLocation.withDefaultNamespace("none");

    /** All there is now: none of each first, then in the game's own order. */
    public static Armory look() {
        List<Choice> weapons = new ArrayList<>(List.of(none(1)));
        List<List<Choice>> pieces = Stream.generate(() -> (List<Choice>) new ArrayList<>(List.of(none(1)))).limit(Loadout.PIECES.size()).toList();
        // The armors: each material's pieces; where they are not armor as Minecraft makes it, each mod's.
        Map<Object, List<Item>> kinds = new LinkedHashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR || item instanceof ShinyKnifeItem) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            Gear held = Loadout.NOTHING.withWeapon(item).says();
            int piece = piece(item);
            boolean hits = held.damage() > BARE.damage();
            if (hits || piece < 0 && untold(item, id.getNamespace())) {
                weapons.add(new Choice(id, id.getNamespace(), List.of(item), held, !hits ? Kind.UNTOLD : tool(item) ? Kind.TOOL : Kind.ARMS));
            }
            if (piece >= 0) {
                Gear worn = Loadout.NOTHING.withPiece(piece, item).says();
                boolean gives = !worn.equals(BARE);
                pieces.get(piece).add(new Choice(id, id.getNamespace(), List.of(item), worn, gives ? Kind.ARMS : Kind.UNTOLD));
                if (gives) {
                    kinds.computeIfAbsent(item instanceof ArmorItem armor ? material(armor) : id.getNamespace(), kind -> new ArrayList<>()).add(item);
                }
            }
        }
        List<Choice> armors = new ArrayList<>(List.of(none(Loadout.PIECES.size())));
        kinds.forEach((kind, items) -> armors.addAll(armors(kind, items)));
        return new Armory(weapons, pieces, armors);
    }

    private static Choice none(int items) {
        return new Choice(NONE, NONE.getNamespace(), Collections.nCopies(items, Items.AIR), BARE, Kind.ARMS);
    }

    /** Whether that may be a weapon all the same: whatever shoots; another mod's thing that one has but one of in a place, and is nothing else known. */
    private static boolean untold(Item item, String mod) {
        return item instanceof ProjectileWeaponItem || item.getDefaultMaxStackSize() == 1 && !mod.equals(NONE.getNamespace()) && !mod.equals(OmoriMod.MOD_ID)
                && !(item instanceof BlockItem || item instanceof BucketItem || item instanceof BoatItem || item instanceof MinecartItem || item instanceof PotionItem
                || item instanceof AnimalArmorItem) && !item.components().has(DataComponents.FOOD) && !item.components().has(DataComponents.JUKEBOX_PLAYABLE);
    }

    /** Which of the four places that is worn in (-1: none of them). */
    private static int piece(Item item) {
        try {
            ItemStack stack = new ItemStack(item);
            EquipmentSlot slot = stack.getEquipmentSlot();
            Equipable worn = slot == null ? Equipable.get(stack) : null;
            slot = worn == null ? slot : worn.getEquipmentSlot();
            return slot == null ? -1 : Loadout.PIECES.indexOf(slot);
        } catch (RuntimeException | LinkageError e) {
            return -1;
        }
    }

    /** Pickaxes, shovels, hoes and the like, unless they are told to be weapons too (a paxel; a hoe made a scythe). */
    private static boolean tool(Item item) {
        Holder<Item> holder = item.builtInRegistryHolder();
        boolean weapon = Stream.of(ItemTags.SWORDS, ItemTags.AXES, ItemTags.SHARP_WEAPON_ENCHANTABLE, ItemTags.WEAPON_ENCHANTABLE, Tags.Items.MELEE_WEAPON_TOOLS).anyMatch(holder::is);
        return !weapon && (item instanceof PickaxeItem || item instanceof ShovelItem || item instanceof HoeItem
                || item instanceof DiggerItem && Stream.of(ItemTags.PICKAXES, ItemTags.SHOVELS, ItemTags.HOES).anyMatch(holder::is));
    }

    /** The key of what it is made of (a mod that has none of it among the game's: the thing itself). */
    private static Object material(ArmorItem armor) {
        Holder<ArmorMaterial> material = armor.getMaterial();
        return material.unwrapKey().<Object>map(key -> key).orElseGet(material::value);
    }

    /** The armors those pieces make: one, if they are of one material and no more than one for each place; if not, one of each name. */
    private static List<Choice> armors(Object kind, List<Item> items) {
        boolean made = !(kind instanceof String);
        ResourceLocation material = kind instanceof ResourceKey<?> key ? key.location() : null;
        Map<String, Item[]> sets = new LinkedHashMap<>();
        items.forEach(item -> put(sets, "", item));
        Item[] first = sets.get("");
        if (!made || items.size() > count(first)) {
            sets.clear();
            items.forEach(item -> put(sets, name(item), item));
            sets.values().removeIf(set -> count(set) < 2);
            if (sets.isEmpty() && made) {
                sets.put("", first);
            }
        }
        List<Choice> armors = new ArrayList<>();
        sets.forEach((name, set) -> {
            if (count(set) < 2) {
                return;
            }
            ResourceLocation of = ResourceLocation.parse(name(Arrays.stream(set).filter(item -> item != Items.AIR).findFirst().orElseThrow()));
            // (The first of a material's is the material's own, if they are of the same mod.)
            boolean own = material != null && (name.isEmpty() || armors.isEmpty() && of.getNamespace().equals(material.getNamespace()));
            List<Item> four = List.of(set);
            armors.add(new Choice(own ? material : of, of.getNamespace(), four, Loadout.NOTHING.withArmor(four).says(), Kind.ARMS));
        });
        return armors;
    }

    private static void put(Map<String, Item[]> sets, String name, Item item) {
        Item[] set = sets.computeIfAbsent(name, n -> new Item[]{Items.AIR, Items.AIR, Items.AIR, Items.AIR});
        int piece = piece(item);
        if (set[piece] == Items.AIR) {
            set[piece] = item;
        }
    }

    private static long count(Item[] set) {
        return Arrays.stream(set).filter(item -> item != Items.AIR).count();
    }

    /** What the pieces of an armor have in common of their names, as a rule: all but the last word ("mod:steel_helmet": "mod:steel"). */
    private static String name(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        int last = id.getPath().lastIndexOf('_');
        return id.getNamespace() + ":" + (last > 0 ? id.getPath().substring(0, last) : id.getPath());
    }

    /** Those of them that are that and nothing else, one after another. */
    public static List<Choice> arms(List<Choice> all) {
        return all.stream().filter(choice -> choice.kind() == Kind.ARMS).toList();
    }

    /** The armor those four pieces are, if they are one. */
    @Nullable
    public Choice armor(List<Item> pieces) {
        return armors.stream().filter(choice -> choice.items().equals(pieces)).findFirst().orElse(null);
    }
}
