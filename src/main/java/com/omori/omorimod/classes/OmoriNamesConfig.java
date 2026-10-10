package com.omori.omorimod.classes;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * serverconfig/omori-names-server.toml (per world, sent to the players): what OMORI players are called, over their heads
 * and in the player list (OmoriNames; client/OmoriNameTags).
 */
public final class OmoriNamesConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<String> NAME;
    private static final ModConfigSpec.BooleanValue NAME_TAG, TAB_LIST;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("What OMORI players are called.").push("names");
        NAME = builder.comment("The name OMORI players go by.").define("name", "Omori");
        NAME_TAG = builder.comment("Whether the name tag over an OMORI player shows that name instead of the player's.")
                .define("nameTag", true);
        TAB_LIST = builder.comment("Whether the player list shows an OMORI player's own name struck through in gray, that name after it.")
                .define("tabList", true);
        builder.pop();
        SPEC = builder.build();
    }

    private OmoriNamesConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static String name() {
        return get(NAME);
    }

    public static boolean nameTag() {
        return get(NAME_TAG);
    }

    public static boolean tabList() {
        return get(TAB_LIST);
    }

    /** For tests. */
    public static void setForTests(boolean nameTag, boolean tabList) {
        NAME_TAG.set(nameTag);
        TAB_LIST.set(tabList);
    }
}
