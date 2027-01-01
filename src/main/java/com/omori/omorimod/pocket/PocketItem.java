package com.omori.omorimod.pocket;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.item.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.function.Supplier;

/**
 * Items of OMORI's POCKET (SNACKS, TOYS, IMPORTANT). Each also exists as a Minecraft item (a single, unstackable one)
 * until the omori player puts it in the POCKET (sneak + use), where they pile up; it can't be taken out again.
 * <p>
 * SNACKS (OmoriSource Items.json): eaten, they restore {@code heart} + {@code heartShare} of max HEART and {@code juice}
 * + {@code juiceShare} of max JUICE; a few take {@code loss} of the current HEART first (PRUNE JUICE, ROTTEN MILK) or do
 * more ({@link SnackExtra}). The ones that heal "all friends" in OMORI heal only the eater for now (the user's choice;
 * their text still says so). LIFE JAM, DINO JAM and JAM PACKETS revive a TOAST friend: they are used like toys (see
 * Toy), and with nobody TOAST there is no one to use them on yet.
 */
public enum PocketItem {
    // omori.fandom.com/wiki/BREAD: "A slice of life. Heals 60 HEART."
    BREAD("bread", Category.SNACKS, 60, 0, 0, 0, 0, SnackExtra.NONE, ModItems.BREAD),
    TOFU("tofu", 5, 0, 0, 0, 0, SnackExtra.NONE),
    CANDY("candy", 30, 0, 0, 0, 0, SnackExtra.NONE),
    SMORES("smores", 50, 0, 0, 0, 0, SnackExtra.NONE),
    GRANOLA_BAR("granola_bar", 60, 0, 0, 0, 0, SnackExtra.NONE),
    NACHOS("nachos", 75, 0, 0, 0, 0, SnackExtra.NONE),
    CHICKEN_WING("chicken_wing", 80, 0, 0, 0, 0, SnackExtra.NONE),
    HOT_DOG("hot_dog", 100, 0, 0, 0, 0, SnackExtra.NONE),
    WAFFLE("waffle", 150, 0, 0, 0, 0, SnackExtra.NONE),
    PANCAKE("pancake", 150, 0, 0, 0, 0, SnackExtra.NONE),
    PIZZA_SLICE("pizza_slice", 175, 0, 0, 0, 0, SnackExtra.NONE),
    FISH_TACO("fish_taco", 200, 0, 0, 0, 0, SnackExtra.NONE),
    CHEESEBURGER("cheeseburger", 250, 0, 0, 0, 0, SnackExtra.NONE),
    CHOCOLATE("chocolate", 0, 0, 0.4, 0, 0, SnackExtra.NONE),
    DONUT("donut", 0, 0, 0.6, 0, 0, SnackExtra.NONE),
    RAMEN("ramen", 0, 0, 0.8, 0, 0, SnackExtra.NONE),
    SPAGHETTI("spaghetti", 0, 0, 1, 0, 0, SnackExtra.NONE),
    POPCORN("popcorn", 35, 0, 0, 0, 0, SnackExtra.NONE),
    FRIES("fries", 60, 0, 0, 0, 0, SnackExtra.NONE),
    CHEESE_WHEEL("cheese_wheel", 100, 0, 0, 0, 0, SnackExtra.NONE),
    WHOLE_CHICKEN("whole_chicken", 175, 0, 0, 0, 0, SnackExtra.NONE),
    WHOLE_PIZZA("whole_pizza", 250, 0, 0, 0, 0, SnackExtra.NONE),
    SNO_CONE("sno_cone", 0, 0, 1, 1, 0, SnackExtra.SNO_CONE),
    TOMATO("tomato", 100, 50, 0, 0, 0, SnackExtra.NONE),
    COMBO_MEAL("combo_meal", 250, 100, 0, 0, 0, SnackExtra.NONE),
    DINO_CLUMPS("dino_clumps", 250, 0, 0, 0, 0, SnackExtra.NONE),
    DINO_PASTA("dino_pasta", 0, 0, 1, 0, 0, SnackExtra.NONE),
    PLUM_JUICE("plum_juice", 0, 15, 0, 0, 0, SnackExtra.NONE),
    APPLE_JUICE("apple_juice", 0, 25, 0, 0, 0, SnackExtra.NONE),
    CHERRY_SODA("cherry_soda", 0, 0, 0, 0.25, 0, SnackExtra.NONE),
    STAR_FRUIT_SODA("star_fruit_soda", 0, 0, 0, 0.35, 0, SnackExtra.NONE),
    BREADFRUIT_JUICE("breadfruit_juice", 0, 50, 0, 0, 0, SnackExtra.NONE),
    TASTY_SODA("tasty_soda", 0, 0, 0, 0.5, 0, SnackExtra.NONE),
    LEMONADE("lemonade", 0, 75, 0, 0, 0, SnackExtra.NONE),
    PEACH_SODA("peach_soda", 0, 0, 0, 0.6, 0, SnackExtra.NONE),
    BUTT_PEACH_SODA("butt_peach_soda", 0, 0, 0, 0.61, 0, SnackExtra.NONE),
    ORANGE_JUICE("orange_juice", 0, 100, 0, 0, 0, SnackExtra.NONE),
    PINEAPPLE_JUICE("pineapple_juice", 0, 150, 0, 0, 0, SnackExtra.NONE),
    GRAPE_SODA("grape_soda", 0, 0, 0, 0.8, 0, SnackExtra.NONE),
    BANANA_SMOOTHIE("banana_smoothie", 0, 20, 0, 0, 0, SnackExtra.NONE),
    MANGO_SMOOTHIE("mango_smoothie", 0, 40, 0, 0, 0, SnackExtra.NONE),
    BERRY_SMOOTHIE("berry_smoothie", 0, 60, 0, 0, 0, SnackExtra.NONE),
    MELON_SMOOTHIE("melon_smoothie", 0, 80, 0, 0, 0, SnackExtra.NONE),
    S_BERRY_SMOOTHIE("s_berry_smoothie", 0, 100, 0, 0, 0, SnackExtra.NONE),
    WATERMELON_JUICE("watermelon_juice", 0, 0, 0, 1, 0, SnackExtra.NONE),
    DINO_MELON_SODA("dino_melon_soda", 0, 0, 0, 1, 0, SnackExtra.NONE),
    DINO_SMOOTHIE("dino_smoothie", 0, 150, 0, 0, 0, SnackExtra.NONE),
    BOTTLED_WATER("bottled_water", 0, 100, 0, 0, 0, SnackExtra.NONE),
    FRUIT_JUICE("fruit_juice", 0, 75, 0, 0, 0, SnackExtra.NONE),
    PRUNE_JUICE("prune_juice", 0, 30, 0, 0, 0.3, SnackExtra.NONE),
    ROTTEN_MILK("rotten_milk", 0, 10, 0, 0, 0.5, SnackExtra.NONE),
    MILK("milk", 0, 10, 0, 0, 0, SnackExtra.DEFENSE_UP),
    COFFEE("coffee", 0, 0, 0, 0.1, 0, SnackExtra.SPEED_UP),
    // Revive a TOAST friend (see Toy).
    LIFE_JAM("life_jam", Category.SNACKS, 0, 0, 0, 0, 0, SnackExtra.NONE, ModItems.LIFE_JAM),
    DINO_JAM("dino_jam", Category.SNACKS, 0, 0, 0, 0, 0, SnackExtra.NONE, ModItems.DINO_JAM),
    JAM_PACKETS("jam_packets", Category.SNACKS, 0, 0, 0, 0, 0, SnackExtra.NONE, ModItems.JAM_PACKETS),
    // TOYS (see Toy): used on someone rather than eaten.
    JACKS("jacks", Category.TOYS, ModItems.JACKS),
    RUBBER_BAND("rubber_band", Category.TOYS, ModItems.RUBBER_BAND),
    BIG_RUBBER_BAND("big_rubber_band", Category.TOYS, ModItems.BIG_RUBBER_BAND),
    DYNAMITE("dynamite", Category.TOYS, ModItems.DYNAMITE),
    SPARKLER("sparkler", Category.TOYS, ModItems.SPARKLER),
    POETRY_BOOK("poetry_book", Category.TOYS, ModItems.POETRY_BOOK),
    PRESENT("present", Category.TOYS, ModItems.PRESENT),
    CONFETTI("confetti", Category.TOYS, ModItems.CONFETTI),
    RAIN_CLOUD("rain_cloud", Category.TOYS, ModItems.RAIN_CLOUD),
    AIR_HORN("air_horn", Category.TOYS, ModItems.AIR_HORN),
    DANDELION("dandelion", Category.TOYS, ModItems.DANDELION),
    // IMPORTANT: KITE KID's kite (headspace/Kite); KEL's pet rock, from "Mari?" on the FOGGY BRIDGE's pier (headspace/FoggyPier);
    // TV GIRL's REMOTE EXECUTOR, from the RECYCLING MACHINE (tvgirl/RemoteExecutor: equipped in the last hotbar slot).
    KITE("kite", Category.IMPORTANT, ModItems.KITE),
    HECTOR("hector", Category.IMPORTANT, ModItems.HECTOR),
    REMOTE_EXECUTOR("tv_girls_remote_executor", Category.IMPORTANT, ModItems.TV_GIRLS_REMOTE_EXECUTOR),
    // HERO's guide of the EMOTIONS, found on the way to BASIL's crops (headspace/EmotionChart); used, it is looked at.
    EMOTION_CHART("emotion_chart", Category.IMPORTANT, ModItems.EMOTION_CHART),
    // The KEY at the far end of the RECITAL STAGE's hall (stairs/HandStairs): it opens every door of BLACK SPACE.
    HALL_KEY("hall_key", Category.IMPORTANT, ModItems.HALL_KEY);

    public enum Category { SNACKS, TOYS, IMPORTANT }

    /** What a snack does besides healing: MILK (DEFENSE up a stage), COFFEE (SPEED way up), SNO-CONE (all stats up). */
    public enum SnackExtra { NONE, DEFENSE_UP, SPEED_UP, SNO_CONE }

    private final String id;
    private final Category category;
    private final int heart;
    private final int juice;
    private final double heartShare;
    private final double juiceShare;
    private final double loss;
    private final SnackExtra extra;
    private final Supplier<? extends Item> item;

    /** A snack whose item is registered by ModItems from this list. */
    PocketItem(String id, int heart, int juice, double heartShare, double juiceShare, double loss, SnackExtra extra) {
        this(id, Category.SNACKS, heart, juice, heartShare, juiceShare, loss, extra, () -> ModItems.snack(id));
    }

    /** A toy. */
    PocketItem(String id, Category category, Supplier<? extends Item> item) {
        this(id, category, 0, 0, 0, 0, 0, SnackExtra.NONE, item);
    }

    PocketItem(String id, Category category, int heart, int juice, double heartShare, double juiceShare, double loss,
               SnackExtra extra, Supplier<? extends Item> item) {
        this.id = id;
        this.category = category;
        this.heart = heart;
        this.juice = juice;
        this.heartShare = heartShare;
        this.juiceShare = juiceShare;
        this.loss = loss;
        this.extra = extra;
        this.item = item;
    }

    public String id() {
        return id;
    }

    public Category category() {
        return category;
    }

    public int heart() {
        return heart;
    }

    public int juice() {
        return juice;
    }

    /** Share of max HEART restored (CHOCOLATE 0.4, SPAGHETTI 1...). */
    public double heartShare() {
        return heartShare;
    }

    /** Share of max JUICE restored (CHERRY SODA 0.25, WATERMELON JUICE 1...). */
    public double juiceShare() {
        return juiceShare;
    }

    /** Share of the current HEART lost first (PRUNE JUICE 0.3, ROTTEN MILK 0.5). */
    public double loss() {
        return loss;
    }

    public SnackExtra extra() {
        return extra;
    }

    public Item item() {
        return item.get();
    }

    public Component displayName() {
        return Component.translatable("item." + OmoriMod.MOD_ID + "." + id);
    }

    /** OMORI's flavor text, then what it does. */
    public Component description() {
        return Component.translatable("pocket." + OmoriMod.MOD_ID + "." + id + ".description");
    }

    /** What it does (so many points of HEART or JUICE: as many as they are for who reads it, stats/StatWords). */
    public Component effect() {
        return com.omori.omorimod.stats.StatWords.snack(Component.translatable("pocket." + OmoriMod.MOD_ID + "." + id + ".effect"));
    }

    @Nullable
    public static PocketItem byId(String id) {
        return Arrays.stream(values()).filter(item -> item.id.equals(id)).findFirst().orElse(null);
    }

    @Nullable
    public static PocketItem byItem(Item item) {
        return Arrays.stream(values()).filter(pocketItem -> pocketItem.item() == item).findFirst().orElse(null);
    }
}
