package com.omori.omorimod;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/omori-client.toml */
public final class OmoriClientConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SHOW_PORTRAIT;
    public static final ModConfigSpec.IntValue PORTRAIT_PIXEL_SCALE;
    public static final ModConfigSpec.IntValue BAR_GUI_SCALE;
    public static final ModConfigSpec.BooleanValue USE_OMORI_FONT;
    public static final ModConfigSpec.BooleanValue OMORI_GUIS;
    public static final ModConfigSpec.IntValue MESSAGE_BOX_SIZE;
    public static final ModConfigSpec.BooleanValue NOW_PLAYING;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("portrait");
        SHOW_PORTRAIT = builder
                .comment("Show the emotion portrait (bottom left) when you have the omori class.")
                .translation("omori.configuration.portrait.show")
                .define("show", true);
        PORTRAIT_PIXEL_SCALE = builder
                .comment("Screen pixels per sprite pixel. It is lowered automatically if the portrait would not fit.")
                .defineInRange("pixelScale", 2, 1, 8);
        builder.pop();
        builder.push("bars");
        BAR_GUI_SCALE = builder
                .comment("The heart and juice bars are drawn as big (next to the hotbar) as they look at this GUI scale.",
                        "0 = follow your real GUI scale (always pixel-perfect, but smaller at some scales).")
                .defineInRange("guiScale", 3, 0, 6);
        builder.pop();
        builder.push("messageBox");
        MESSAGE_BOX_SIZE = builder
                .comment("Size of OMORI's message box (the pop-up lines), in % of its normal size (as big as the OMORI menu).")
                .defineInRange("size", 50, 50, 200);
        builder.pop();
        builder.push("nowPlaying");
        NOW_PLAYING = builder
                .comment("Show OMORI's songs (bottom right) for 3 seconds as they start, and in the pause menu: their title, composer and how far into them they are.",
                        "Also switched on and off from the pause menu.")
                .translation("omori.configuration.nowPlaying.show")
                .define("show", true);
        builder.pop();
        USE_OMORI_FONT = builder
                .comment("While you have the omori class: draw all text with the OMORI font, in bold and without shadows.")
                .define("omoriFont", true);
        OMORI_GUIS = builder
                .comment("While you have the omori class: every screen (inventories, chests, furnaces..., buttons, sliders, the hotbar,",
                        "tooltips) in the style of OMORI's menu: black windows with white edges, white words.")
                .define("omoriGuis", true);
        SPEC = builder.build();
    }

    private OmoriClientConfig() {
    }
}
