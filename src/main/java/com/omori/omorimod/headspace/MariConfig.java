package com.omori.omorimod.headspace;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/omori-mari-server.toml (per world): how "Mari?" behaves, and her shop (MariShop). */
public final class MariConfig {

    /** Whom "Mari?" (at her picnic) fights when they hurt an OMORI. */
    public enum DefendAgainst implements net.neoforged.neoforge.common.TranslatableEnum {
        /** Only players who aren't OMORI. */
        PLAYERS,
        /** Those players, and any other creature (monsters, animals...). */
        ALL;

        @Override
        public net.minecraft.network.chat.Component getTranslatedName() {
            return net.minecraft.network.chat.Component.translatable("omori.configuration.defendAgainst."
                    + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<DefendAgainst> DEFEND_AGAINST;
    public static final ModConfigSpec.IntValue SHOP_ITEMS;
    public static final ModConfigSpec.DoubleValue SHOP_SALE_CHANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        DEFEND_AGAINST = builder
                .comment("Whom \"Mari?\", sitting at her picnic, fights when they hurt an OMORI where she sees it:",
                        "PLAYERS = only players who aren't OMORI; ALL = those, and any creature (monsters too).")
                .defineEnum("mari.defendAgainst", DefendAgainst.PLAYERS);
        SHOP_ITEMS = builder
                .comment("How many different things (SNACKS and TOYS) her MAILBOX at her picnics sells each day, picked anew every",
                        "Minecraft day for each OMORI, better and more of them the higher its level.")
                .defineInRange("mari.shopItems", 10, 1, 30);
        SHOP_SALE_CHANCE = builder
                .comment("How often (0 to 1) a day is one of her sale days (everything cheaper).")
                .defineInRange("mari.shopSaleChance", 0.3, 0, 1);
        SPEC = builder.build();
    }

    private MariConfig() {
    }

    static DefendAgainst defendAgainst() {
        return SPEC.isLoaded() ? DEFEND_AGAINST.get() : DEFEND_AGAINST.getDefault();
    }

    static int shopItems() {
        return SPEC.isLoaded() ? SHOP_ITEMS.get() : SHOP_ITEMS.getDefault();
    }

    static double shopSaleChance() {
        return SPEC.isLoaded() ? SHOP_SALE_CHANCE.get() : SHOP_SALE_CHANCE.getDefault();
    }
}
