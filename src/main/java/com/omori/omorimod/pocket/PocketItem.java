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
    BREAD("bread", Category.SNACKS, 60, 0, ModItems.BREAD);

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
