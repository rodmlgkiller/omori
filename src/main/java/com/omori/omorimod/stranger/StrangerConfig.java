package com.omori.omorimod.stranger;

import net.neoforged.neoforge.common.ModConfigSpec;

/** omori-stranger-server.toml: STRANGER's fight (its HEART, how hard it hits). */
public final class StrangerConfig {

    /** The user's, 2026-12-27: "tendra 999 de vida, se que es mucho ya lo bajare si veo que es demasiado". */
    public static final int HEART_DEFAULT = 999;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue HEART;
    private static final ModConfigSpec.DoubleValue DAMAGE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("stranger");
        HEART = builder.comment("STRANGER's HEART in its fight (1024 is the most a player can have).")
                .defineInRange("strangerHeart", HEART_DEFAULT, 20, 1024);
        DAMAGE = builder.comment("Times STRANGER's hits (GARDEN SHEARS, WILTED VINES, cacti, GLADIUS and ROSE).")
                .defineInRange("strangerDamage", 1.0, 0.1, 5.0);
        builder.pop();
        SPEC = builder.build();
    }

    private StrangerConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static int heart() {
        return get(HEART);
    }

    public static double damage() {
        return get(DAMAGE);
    }
}
