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
 *
 * @param heart HEART restored when eaten
 * @param juice JUICE restored when eaten
 */
public enum PocketItem {
    // omori.fandom.com/wiki/BREAD: "A slice of life. Heals 60 HEART."
    BREAD("bread", Category.SNACKS, 60, 0, ModItems.BREAD),
    // TOYS (see Toy): used on someone rather than eaten.
    JACKS("jacks", Category.TOYS, 0, 0, ModItems.JACKS),
    RUBBER_BAND("rubber_band", Category.TOYS, 0, 0, ModItems.RUBBER_BAND),
    BIG_RUBBER_BAND("big_rubber_band", Category.TOYS, 0, 0, ModItems.BIG_RUBBER_BAND),
    DYNAMITE("dynamite", Category.TOYS, 0, 0, ModItems.DYNAMITE),
    SPARKLER("sparkler", Category.TOYS, 0, 0, ModItems.SPARKLER),
    POETRY_BOOK("poetry_book", Category.TOYS, 0, 0, ModItems.POETRY_BOOK),
    PRESENT("present", Category.TOYS, 0, 0, ModItems.PRESENT),
    CONFETTI("confetti", Category.TOYS, 0, 0, ModItems.CONFETTI),
    RAIN_CLOUD("rain_cloud", Category.TOYS, 0, 0, ModItems.RAIN_CLOUD),
    AIR_HORN("air_horn", Category.TOYS, 0, 0, ModItems.AIR_HORN),
    DANDELION("dandelion", Category.TOYS, 0, 0, ModItems.DANDELION);

    public enum Category { SNACKS, TOYS, IMPORTANT }

    private final String id;
    private final Category category;
    private final int heart;
    private final int juice;
    private final Supplier<? extends Item> item;

    PocketItem(String id, Category category, int heart, int juice, Supplier<? extends Item> item) {
        this.id = id;
        this.category = category;
        this.heart = heart;
        this.juice = juice;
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

    public Component effect() {
        return Component.translatable("pocket." + OmoriMod.MOD_ID + "." + id + ".effect");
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
