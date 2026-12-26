package com.omori.omorimod.stalker;

import net.neoforged.neoforge.common.ModConfigSpec;

/** SOMETHING's stalking and chase (serverconfig omori-something-server.toml). */
public final class StalkConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue ENABLED, CREATIVE;
    private static final ModConfigSpec.DoubleValue QUIET, GROWS, SPEED, LOSES, MOVES;
    private static final ModConfigSpec.BooleanValue DISORIENTS;
    private static final ModConfigSpec.IntValue CHASE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("something");
        ENABLED = builder.comment("Whether SOMETHING comes to watch an OMORI out of the mod's own dimensions.")
                .translation("omori.configuration.something.enabled").define("enabled", true);
        CREATIVE = builder.comment("Also to an OMORI in creative (never in spectator).").translation("omori.configuration.something.alsoInCreative").define("alsoInCreative", true);
        QUIET = builder.comment("Minutes out there (since the last time) before it may first show up.")
                .defineInRange("quietMinutes", 8.0, 0, 600);
        GROWS = builder.comment("Minutes after that over which its coming grows likelier: at their end, about once a minute.")
                .defineInRange("growMinutes", 15.0, 0.1, 600);
        CHASE = builder.comment("Seconds the chase lasts.").defineInRange("runSeconds", 90, 10, 180);
        SPEED = builder.comment("How fast SOMETHING comes in the chase (1: nearly impossible to get away; 0.9: fair).")
                .defineInRange("somethingSpeed", 1.0, 0.5, 1.5);
        LOSES = builder.comment("The fear of SOMETHING is lost this many times as fast as it was gained, while in the mod's own places",
                        "(out there, once it has shown itself, it only grows).")
                .defineInRange("fearLostTimesGained", 0.75, 0.0, 5.0);
        MOVES = builder.comment("Chance that a scare in the chase moves the obstacles ahead about.")
                .defineInRange("scareMovesObstacles", 0.5, 0.0, 1.0);
        DISORIENTS = builder.comment("The chase's disorienting effects (turning over, inverted colours, stretching).")
                .define("disorientingEffects", true);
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

    public static float chaseSpeed() {
        return get(SPEED).floatValue();
    }

    public static float fearLosesTimes() {
        return get(LOSES).floatValue();
    }

    public static float scareMoves() {
        return get(MOVES).floatValue();
    }

    public static boolean disorients() {
        return get(DISORIENTS);
    }
}
