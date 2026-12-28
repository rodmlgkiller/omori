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
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(OmoriMod.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, OmoriMod.MOD_ID);

    /**
     * OMORI's knives (KnifeKind): the one an OMORI has is always in its first hotbar slot (KnifeRules), worn from one
     * into the next as it is used, the RED KNIFE given by one of ABBI's TENTACLES (abyss/AbbiPools). Taken out of the
     * creative tab, they are for changing it (ShinyKnifeItem#use).
     */
    public static final DeferredItem<ShinyKnifeItem> SHINY_KNIFE = ITEMS.register("shiny_knife", () -> new ShinyKnifeItem(KnifeKind.SHINY));
    public static final DeferredItem<ShinyKnifeItem> KNIFE = ITEMS.register("knife", () -> new ShinyKnifeItem(KnifeKind.KNIFE));
    public static final DeferredItem<ShinyKnifeItem> DULL_KNIFE = ITEMS.register("dull_knife", () -> new ShinyKnifeItem(KnifeKind.DULL));
    public static final DeferredItem<ShinyKnifeItem> RUSTY_KNIFE = ITEMS.register("rusty_knife", () -> new ShinyKnifeItem(KnifeKind.RUSTY));
    public static final DeferredItem<ShinyKnifeItem> RED_KNIFE = ITEMS.register("red_knife", () -> new ShinyKnifeItem(KnifeKind.RED));
    /** STRANGER's weapon (GardenShearsItem). */
    public static final DeferredItem<GardenShearsItem> GARDEN_SHEARS = ITEMS.register("garden_shears", GardenShearsItem::new);
    /** STRANGER's egg (headspace/LooseStranger): its icon BASIL's sprite with red eyes (bs_basil.png, as it is). */
    public static final DeferredItem<com.omori.omorimod.headspace.StrangerEggItem> STRANGER_SPAWN_EGG = ITEMS.register("stranger_spawn_egg",
            () -> new com.omori.omorimod.headspace.StrangerEggItem(new net.minecraft.world.item.Item.Properties()));
    public static final DeferredItem<SnackItem> BREAD = ITEMS.register("bread", () -> new SnackItem(() -> PocketItem.BREAD));
    /** What the playground's RECYCLING MACHINE asks for first (recycle/RecycleMachine): glitching all over. */
    public static final DeferredItem<LostDataItem> LOST_DATA = ITEMS.register("lost_data", LostDataItem::new);
    /** KITE KID's kite: one of OMORI's IMPORTANT things (headspace/Kite); used (from the creative tab), into its POCKET. */
    public static final DeferredItem<KiteItem> KITE = ITEMS.register("kite", KiteItem::new);
    /** HECTOR, KEL's pet rock: one of OMORI's IMPORTANT things (headspace/FoggyPier); used, into its POCKET. */
    public static final DeferredItem<HectorItem> HECTOR = ITEMS.register("hector", HectorItem::new);
    /** The EMOTION CHART: one of OMORI's IMPORTANT things (headspace/EmotionChart); used, into its POCKET. */
    public static final DeferredItem<EmotionChartItem> EMOTION_CHART = ITEMS.register("emotion_chart", EmotionChartItem::new);
    /** The LEVEL WAND (creative): the Vast Forest's heights changed in game (LevelWandItem). */
    public static final DeferredItem<LevelWandItem> LEVEL_WAND = ITEMS.register("level_wand", LevelWandItem::new);
    /**
     * TV GIRL'S REMOTE EXECUTOR: what the RECYCLING MACHINE gives for the request she typed into it (her monitors' scene:
     * recycle/RecycleMachine.TV_GIRLS_REQUEST), set down as a KEY is. A television remote of hers (tools/RemoteExecutor),
     * extra fancy: glinting, its name as an epic thing's. What it does: RemoteExecutorItem, tvgirl/RemoteExecutor.
     */
    public static final DeferredItem<RemoteExecutorItem> TV_GIRLS_REMOTE_EXECUTOR = ITEMS.register("tv_girls_remote_executor",
            RemoteExecutorItem::new);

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

    /**
     * OMORI's WATERMELONS (melon/WatermelonBlock), to be placed: the green ones (SNACKS, TOYS), then the blue ones
     * (CHARMS), each of OMORI's four stages in turn.
     */
    public static final List<DeferredItem<BlockItem>> WATERMELONS = java.util.stream.Stream.concat(
                    com.omori.omorimod.melon.WatermelonBlocks.WATERMELONS.stream(), com.omori.omorimod.melon.WatermelonBlocks.CHARM_WATERMELONS.stream())
            .map(ITEMS::registerSimpleBlockItem).toList();
    /** The first stage's. */
    public static final DeferredItem<BlockItem> WATERMELON = WATERMELONS.get(0);
    public static final DeferredItem<BlockItem> CHARM_WATERMELON = WATERMELONS.get(com.omori.omorimod.melon.WatermelonLoot.Stage.values().length);

    /**
     * The glitches (glitch/GlitchKind), in the order they come. Each egg its own icon, not tinted: half its mob's spawn egg,
     * half its OMORI enemy, glitching (textures/item/glitch_*_spawn_egg.png, animated; made by tools/GlitchEggs).
     */
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SPROUT_MOLE_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SPROUT_MOLE);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_FOREST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.FOREST_BUNNY);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_DUST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.DUST_BUNNY);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_GINGERDEAD_MAN_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.GINGERDEAD_MAN);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_BUG_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.BUG_BUNNY);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_POTTED_PLANT_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.POTTED_PLANT);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_GHOST_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.GHOST_BUNNY);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_REVERSE_MERMAID_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.REVERSE_MERMAID);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SQUIZZARD_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SQUIZZARD);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_WATERMELON_MIMIC_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.WATERMELON_MIMIC);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SHADY_MOLE_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SHADY_MOLE);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_RABBIT_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.RABBIT);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_FISH_BUNNY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.FISH_BUNNY);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_MUSSEL_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.MUSSEL);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SHARK_FIN_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SHARK_FIN);
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> GLITCH_SNALEY_EGG =
            glitchEgg(com.omori.omorimod.glitch.GlitchEntities.SNALEY);

    /** The SOMETHINGS (something/SomethingKind): black, their eye's white (the fears' purple). */
    static {
        for (com.omori.omorimod.something.SomethingKind kind : com.omori.omorimod.something.SomethingKind.values()) {
            ITEMS.register(kind.id + "_spawn_egg", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(
                    com.omori.omorimod.something.SomethingEntities.TYPES.get(kind), 0x0B0B0F, kind.fear() ? 0x6A3FA8 : 0xE8E8EC,
                    new net.minecraft.world.item.Item.Properties()));
        }
    }

    /** BASIL's SOMETHING as a model (something/BasilSomething): black, the white of its teeth. */
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> BASIL_SOMETHING_EGG = ITEMS.register("basil_something_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(com.omori.omorimod.something.SomethingEntities.BASIL, 0x0B0B0F, 0xF6F4FC,
                    new net.minecraft.world.item.Item.Properties()));

    /** OMORI?, the two of it (twoside/MirrorOmori): eggs shaped as TWOSIDE's mirrors (tools/MirrorEggs). */
    public static final DeferredItem<com.omori.omorimod.twoside.MirrorEggItem> PERFECT_MIRROR_EGG = ITEMS.register("perfect_mirror_spawn_egg",
            () -> new com.omori.omorimod.twoside.MirrorEggItem(com.omori.omorimod.twoside.MirrorOmori.Version.PERFECT, new net.minecraft.world.item.Item.Properties()));
    public static final DeferredItem<com.omori.omorimod.twoside.MirrorEggItem> IMPERFECT_MIRROR_EGG = ITEMS.register("imperfect_mirror_spawn_egg",
            () -> new com.omori.omorimod.twoside.MirrorEggItem(com.omori.omorimod.twoside.MirrorOmori.Version.IMPERFECT, new net.minecraft.world.item.Item.Properties()));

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
            net.neoforged.neoforge.registries.DeferredHolder<net.minecraft.world.entity.EntityType<?>, ? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type) {
        return ITEMS.register(type.getId().getPath() + "_spawn_egg",
                () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(type, 0xFFFFFF, 0xFFFFFF, new net.minecraft.world.item.Item.Properties()));
    }
}
