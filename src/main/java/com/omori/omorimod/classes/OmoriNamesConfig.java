package com.omori.omorimod.classes;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * serverconfig/omori-names-server.toml (per world, sent to the players): what OMORI players are called, over their heads,
 * in the player list, the chat and messages (OmoriNames; client/OmoriNameTags).
 */
public final class OmoriNamesConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.ConfigValue<String> NAME;
    private static final ModConfigSpec.BooleanValue NAME_TAG, TAB_LIST, TAB_LIST_FACE, CHAT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("What OMORI players are called.").push("names");
        NAME = builder.comment("The name OMORI players go by.").define("name", "OMORI");
        NAME_TAG = builder.comment("Whether the name tag over an OMORI player shows that name instead of the player's.")
                .define("nameTag", true);
        TAB_LIST = builder.comment("Whether the player list shows an OMORI player's own name struck through in gray, that name after it.")
                .define("tabList", true);
        TAB_LIST_FACE = builder.comment("Whether the player list shows an OMORI player's face as it looks (OMORI's skin, or its avatar), not its own skin's.")
                .define("tabListFace", true);
        CHAT = builder.comment("Whether the chat and every message naming an OMORI player (deaths, joining, its skills...) show its own name struck through in gray, that name after it, as the player list does.")
                .define("chat", true);
        builder.pop();
        SPEC = builder.build();
    }

    private OmoriNamesConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** (A world of before 2026-12-24 has the name as it came then written down, "Omori": the user wants it in capitals.) */
    public static String name() {
        String name = get(NAME);
        return name.equals("Omori") ? "OMORI" : name;
    }

    public static boolean nameTag() {
        return get(NAME_TAG);
    }

    public static boolean tabList() {
        return get(TAB_LIST);
    }

    public static boolean tabListFace() {
        return get(TAB_LIST_FACE);
    }

    public static boolean chat() {
        return get(CHAT);
    }

    /** For tests. */
    public static void setForTests(boolean nameTag, boolean tabList) {
        setForTests(nameTag, tabList, tabList);
    }

    public static void setForTests(boolean nameTag, boolean tabList, boolean tabListFace) {
        NAME_TAG.set(nameTag);
        TAB_LIST.set(tabList);
        TAB_LIST_FACE.set(tabListFace);
        // (The chat's as the player list's.)
        CHAT.set(tabList);
    }
}
