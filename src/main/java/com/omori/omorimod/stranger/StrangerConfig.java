package com.omori.omorimod.stranger;

import net.neoforged.neoforge.common.ModConfigSpec;

/** omori-stranger-server.toml: STRANGER's fight (its HEART, how hard it hits). */
public final class StrangerConfig {

    /** The user's, 2026-12-27: "tendra 999 de vida, se que es mucho ya lo bajare si veo que es demasiado". */
    public static final int HEART_DEFAULT = 999;
    /**
     * Its JUICE in the fight (the user, 2026-12-27: "que stranger tenga 999 de juice"): each of its skills takes 50
     * (StrangerDuel), the last one of them its cacti.
     */
    public static final int JUICE_DEFAULT = 999;

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.IntValue HEART;
    private static final ModConfigSpec.DoubleValue DAMAGE;
    private static final ModConfigSpec.IntValue JUICE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("stranger");
        HEART = builder.comment("STRANGER's HEART in its fight (1024 is the most a player can have).")
                .defineInRange("strangerHeart", HEART_DEFAULT, 20, 1024);
        DAMAGE = builder.comment("Times STRANGER's hits (GARDEN SHEARS, WILTED VINES, cacti, GLADIUS, ROSE, TULIPS and SUNFLOWERS).")
                .defineInRange("strangerDamage", 1.0, 0.1, 5.0);
        JUICE = builder.comment("STRANGER's JUICE: each of its skills takes 50; the last it can use is its cacti, and it falls to its knees.")
                // (A new name: the 200 an older file kept would stay under the old one.)
                .defineInRange("strangerMaxJuice", JUICE_DEFAULT, 50, 1000);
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

    public static int juice() {
        return get(JUICE);
    }
}
