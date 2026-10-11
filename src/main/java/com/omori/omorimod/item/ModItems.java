package com.omori.omorimod.item;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyItem;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.toy.Toy;
import com.omori.omorimod.whitespace.WhiteSpaceBlocks;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.world.item.BlockItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OmoriMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OmoriMod.MOD_ID);

    public static final DeferredItem<ShinyKnifeItem> SHINY_KNIFE = ITEMS.register("shiny_knife", ShinyKnifeItem::new);
    public static final DeferredItem<SnackItem> BREAD = ITEMS.register("bread", () -> new SnackItem(() -> PocketItem.BREAD));

    // TOYS (see Toy).
    public static final DeferredItem<ToyItem> JACKS = toy("jacks", () -> Toy.JACKS);
    public static final DeferredItem<ToyItem> RUBBER_BAND = toy("rubber_band", () -> Toy.RUBBER_BAND);
    public static final DeferredItem<ToyItem> BIG_RUBBER_BAND = toy("big_rubber_band", () -> Toy.BIG_RUBBER_BAND);
    public static final DeferredItem<ToyItem> DYNAMITE = toy("dynamite", () -> Toy.DYNAMITE);
    public static final DeferredItem<ToyItem> SPARKLER = toy("sparkler", () -> Toy.SPARKLER);
    public static final DeferredItem<ToyItem> POETRY_BOOK = toy("poetry_book", () -> Toy.POETRY_BOOK);
    public static final DeferredItem<ToyItem> PRESENT = toy("present", () -> Toy.PRESENT);
    public static final DeferredItem<ToyItem> CONFETTI = toy("confetti", () -> Toy.CONFETTI);
    public static final DeferredItem<ToyItem> RAIN_CLOUD = toy("rain_cloud", () -> Toy.RAIN_CLOUD);
    public static final DeferredItem<ToyItem> AIR_HORN = toy("air_horn", () -> Toy.AIR_HORN);
    public static final DeferredItem<ToyItem> DANDELION = toy("dandelion", () -> Toy.DANDELION);
    // The reviving snacks are used like toys (on a TOAST friend).
    public static final DeferredItem<ToyItem> LIFE_JAM = toy("life_jam", () -> Toy.LIFE_JAM);
    public static final DeferredItem<ToyItem> DINO_JAM = toy("dino_jam", () -> Toy.DINO_JAM);
    public static final DeferredItem<ToyItem> JAM_PACKETS = toy("jam_packets", () -> Toy.JAM_PACKETS);

    /** The HANGMAN KEYS (placed like spawn eggs), A to Z: key_a ... key_z. */
    public static final Map<Character, DeferredItem<KeyItem>> KEYS = new LinkedHashMap<>();

    static {
        for (char letter : Hangman.ALPHABET.toCharArray()) {
            KEYS.put(letter, ITEMS.register("key_" + Character.toLowerCase(letter), () -> new KeyItem(letter)));
        }
    }

    /** WHITE SPACE's floor and things, as blocks to place anywhere but in WHITE SPACE itself. */
    public static final DeferredItem<BlockItem> WHITE_SPACE_FLOOR = ITEMS.registerSimpleBlockItem(WhiteSpaceBlocks.FLOOR);

    static {
        // (The fallen SHINY KNIFE is only ever put there by WHITE SPACE itself.)
        WhiteSpaceBlocks.OBJECTS.forEach((object, block) -> {
            if (object.place() == WhiteSpaceObject.Place.WHITE_SPACE && object != WhiteSpaceObject.KNIFE) {
                ITEMS.registerSimpleBlockItem(block);
            }
        });
    }

    /** The other SNACKS (CANDY, NACHOS...), registered from PocketItem by id. */
    private static final Map<String, DeferredItem<SnackItem>> SNACKS = new LinkedHashMap<>();

    static {
        // Last: PocketItem reads the fields above while it is being set up.
        for (PocketItem pocketItem : PocketItem.values()) {
            if (pocketItem.category() == PocketItem.Category.SNACKS && pocketItem != PocketItem.BREAD
                    && Toy.of(pocketItem) == null) {
                SNACKS.put(pocketItem.id(), ITEMS.register(pocketItem.id(), () -> new SnackItem(() -> pocketItem)));
            }
        }
    }

    /** The glitches (glitch/GlitchKind), in the order they come: their OMORI enemy's colour, their mob's. */
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SPROUT_MOLE_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SPROUT_MOLE, 0xD9A46C, 0x0DA70B);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_FOREST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.FOREST_BUNNY, 0xFBE7F0, 0x995F40);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_DUST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.DUST_BUNNY, 0xB5AC9E, 0x7EBF6E);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_GINGERDEAD_MAN_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.GINGERDEAD_MAN, 0xB5703A, 0xE6D49A);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_BUG_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.BUG_BUNNY, 0xFFDDEE, 0xA80E0E);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_POTTED_PLANT_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.POTTED_PLANT, 0x8B3FB0, 0x5E6B3A);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_GHOST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.GHOST_BUNNY, 0x3A1A6E, 0x8C9DB6);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_REVERSE_MERMAID_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.REVERSE_MERMAID, 0x7FB6D6, 0x56A68B);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SQUIZZARD_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SQUIZZARD, 0xB58BD6, 0x340000);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_WATERMELON_MIMIC_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.WATERMELON_MIMIC, 0x3FA34D, 0x956795);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SHADY_MOLE_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SHADY_MOLE, 0xE8B07A, 0x535353);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_RABBIT_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.RABBIT, 0xC8C8C8, 0x161616);

    /** OMORI's own creative tab, with the SHINY KNIFE on it: every item of the mod. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("omori", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + OmoriMod.MOD_ID))
            .icon(() -> SHINY_KNIFE.get().getDefaultInstance())
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
            .build());

    private ModItems() {
    }

    /** A snack's item, by its POCKET id. */
    public static Item snack(String id) {
        return SNACKS.get(id).get();
    }

    private static DeferredItem<ToyItem> toy(String id, Supplier<Toy> toy) {
        return ITEMS.register(id, () -> new ToyItem(toy));
    }

    private static DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> glitchEgg(
            net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, ? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type,
            int back, int spots) {
        return ITEMS.register(type.getId().getPath() + "_spawn_egg",
                () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(type, back, spots, new net.minecraft.world.item.Item.Properties()));
    }
}
