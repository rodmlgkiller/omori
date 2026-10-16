package com.omori.omorimod.glitch;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * serverconfig/omori-glitch-server.toml (per world): how the Vast Forest's glitches come (GlitchSpawner), and the GLITCH
 * RIFTS that tear into the Overworld once a part of it is restored (rift/GlitchRifts).
 */
public final class GlitchConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SPAWN;
    public static final ModConfigSpec.IntValue MOST_AROUND;
    public static final ModConfigSpec.IntValue EVERY_SECONDS;
    public static final ModConfigSpec.BooleanValue RIFTS;
    public static final ModConfigSpec.IntValue RIFT_MIN_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_MAX_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_LIFE_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_MOST_ALIVE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SPAWN = builder.comment("Whether glitches come out in the Vast Forest by themselves (each where its OMORI enemy was).",
                        "Off for now: only spawn eggs and /summon bring them.")
                .define("glitch.spawnNaturally", false);
        MOST_AROUND = builder.comment("At most this many glitches around a player (40 blocks) before no more come.")
                .defineInRange("glitch.mostAround", 4, 0, 32);
        EVERY_SECONDS = builder.comment("About how often (seconds) one more comes near each player, while there are fewer.")
                .defineInRange("glitch.everySeconds", 10, 1, 600);
        RIFTS = builder.comment("Whether GLITCH RIFTS tear into the Overworld near players (in survival) once a part of the Vast Forest",
                        "is restored: a distorted piece of it, its glitches coming out while someone is near, gone again after a while.")
                .define("rift.enabled", true);
        RIFT_MIN_MINUTES = builder.comment("Fewest minutes between two rifts near the same player.")
                .defineInRange("rift.minMinutes", 3, 1, 120);
        RIFT_MAX_MINUTES = builder.comment("Most minutes between two rifts near the same player.")
                .defineInRange("rift.maxMinutes", 6, 1, 240);
        RIFT_LIFE_MINUTES = builder.comment("About how many minutes a rift lasts (it goes sooner once nobody has been near it for 2 minutes).")
                .defineInRange("rift.lifeMinutes", 8, 1, 120);
        RIFT_MOST_ALIVE = builder.comment("At most this many of a rift's glitches about at once (more keep coming as they are beaten).")
                .defineInRange("rift.mostAlive", 3, 0, 16);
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

    public static boolean rifts() {
        return SPEC.isLoaded() ? RIFTS.get() : RIFTS.getDefault();
    }

    public static int riftMinMinutes() {
        return SPEC.isLoaded() ? RIFT_MIN_MINUTES.get() : RIFT_MIN_MINUTES.getDefault();
    }

    public static int riftMaxMinutes() {
        return SPEC.isLoaded() ? RIFT_MAX_MINUTES.get() : RIFT_MAX_MINUTES.getDefault();
    }

    public static int riftLifeMinutes() {
        return SPEC.isLoaded() ? RIFT_LIFE_MINUTES.get() : RIFT_LIFE_MINUTES.getDefault();
    }

    public static int riftMostAlive() {
        return SPEC.isLoaded() ? RIFT_MOST_ALIVE.get() : RIFT_MOST_ALIVE.getDefault();
    }
}
