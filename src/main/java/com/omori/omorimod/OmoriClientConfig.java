package com.omori.omorimod;

import net.neoforged.neoforge.common.ModConfigSpec;

/** config/omori-client.toml */
public final class OmoriClientConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SHOW_PORTRAIT;
    public static final ModConfigSpec.IntValue PORTRAIT_PIXEL_SCALE;
    public static final ModConfigSpec.BooleanValue USE_OMORI_FONT;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("portrait");
        SHOW_PORTRAIT = builder
                .comment("Show the emotion portrait (bottom left) when you have the omori class.")
                .define("show", true);
        PORTRAIT_PIXEL_SCALE = builder
                .comment("Screen pixels per sprite pixel. It is lowered automatically if the portrait would not fit.")
                .defineInRange("pixelScale", 2, 1, 8);
        builder.pop();
        USE_OMORI_FONT = builder
                .comment("Draw all text with the OMORI font while you have the omori class.")
                .define("omoriFont", true);
        SPEC = builder.build();
    }

    private OmoriClientConfig() {
    }
}
