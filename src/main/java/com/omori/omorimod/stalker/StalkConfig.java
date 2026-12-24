package com.omori.omorimod.stalker;

import net.neoforged.neoforge.common.ModConfigSpec;

/** SOMETHING's stalking and chase (serverconfig omori-something-server.toml). */
public final class StalkConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED, CREATIVE;
    private static final ModConfigSpec.DoubleValue QUIET, GROWS;
    private static final ModConfigSpec.IntValue CHASE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("something");
        ENABLED = builder.comment("Whether SOMETHING comes to watch an OMORI out of the mod's own dimensions.")
                .define("enabled", true);
        CREATIVE = builder.comment("Also to an OMORI in creative (never in spectator).").define("alsoInCreative", true);
        QUIET = builder.comment("Minutes out there (since the last time) before it may first show up.")
                .defineInRange("quietMinutes", 8.0, 0, 600);
        GROWS = builder.comment("Minutes after that over which its coming grows likelier: at their end, about once a minute.")
                .defineInRange("growMinutes", 15.0, 0.1, 600);
        CHASE = builder.comment("Seconds the chase lasts.").defineInRange("chaseSeconds", 45, 10, 180);
        builder.pop();
        SPEC = builder.build();
    }

    private StalkConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean enabled() {
        return get(ENABLED);
    }

    public static boolean inCreative() {
        return get(CREATIVE);
    }

    public static long quietTicks() {
        return (long) (get(QUIET) * 1200);
    }

    public static long growTicks() {
        return (long) (get(GROWS) * 1200);
    }

    public static int chaseTicks() {
        return get(CHASE) * 20;
    }
}
