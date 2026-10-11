package com.omori.omorimod.glitch;

import net.neoforged.neoforge.common.ModConfigSpec;

/** serverconfig/omori-glitch-server.toml (per world): how the Vast Forest's glitches come (GlitchSpawner). */
public final class GlitchConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SPAWN;
    public static final ModConfigSpec.IntValue MOST_AROUND;
    public static final ModConfigSpec.IntValue EVERY_SECONDS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SPAWN = builder.comment("Whether glitches come out in the Vast Forest by themselves (each where its OMORI enemy was).",
                        "Off for now: only spawn eggs and /summon bring them.")
                .define("glitch.spawnNaturally", false);
        MOST_AROUND = builder.comment("At most this many glitches around a player (40 blocks) before no more come.")
                .defineInRange("glitch.mostAround", 4, 0, 32);
        EVERY_SECONDS = builder.comment("About how often (seconds) one more comes near each player, while there are fewer.")
                .defineInRange("glitch.everySeconds", 10, 1, 600);
        SPEC = builder.build();
    }

    private GlitchConfig() {
    }

    static boolean spawn() {
        return SPEC.isLoaded() ? SPAWN.get() : SPAWN.getDefault();
    }

    static int mostAround() {
        return SPEC.isLoaded() ? MOST_AROUND.get() : MOST_AROUND.getDefault();
    }

    static int everySeconds() {
        return SPEC.isLoaded() ? EVERY_SECONDS.get() : EVERY_SECONDS.getDefault();
    }
}
