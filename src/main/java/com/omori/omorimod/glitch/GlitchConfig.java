package com.omori.omorimod.glitch;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/omori-glitch-server.toml (per world): how the Vast Forest's glitches come (GlitchSpawner), and the GLITCH
 * RIFTS that tear into the Overworld once a part of it is restored (rift/GlitchRifts).
 */
public final class GlitchConfig {

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue SPAWN;
    public static final ModConfigSpec.BooleanValue DEEP_WELL_SPAWN;
    public static final ModConfigSpec.IntValue MOST_AROUND;
    public static final ModConfigSpec.IntValue EVERY_SECONDS;
    public static final ModConfigSpec.BooleanValue RIFTS;
    public static final ModConfigSpec.IntValue RIFT_MIN_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_MAX_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_LIFE_MINUTES;
    public static final ModConfigSpec.IntValue RIFT_MOST_ALIVE;
    public static final ModConfigSpec.DoubleValue RIFT_LOWER_SHARE;
    public static final ModConfigSpec.DoubleValue RIFT_FASTER_EACH_TIER;
    public static final ModConfigSpec.DoubleValue RIFT_MELON_CHANCE;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SPAWN = builder.comment("Whether glitches come out in the Vast Forest by themselves (each where its OMORI enemy was).",
                        "Off for now: only spawn eggs and /summon bring them.")
                .define("glitch.spawnNaturally", false);
        DEEP_WELL_SPAWN = builder.comment("Whether the DEEP WELL's glitches (its FISH BUNNIES, MUSSELS, SHARK FINS, REVERSE MERMAIDS and, now and then,",
                        "SNALEY) come out by themselves round players down there (not round the sunken ship). Its own: on.")
                .define("glitch.deepWellSpawn", true);
        MOST_AROUND = builder.comment("At most this many glitches around a player (40 blocks) before no more come.")
                .defineInRange("glitch.mostAround", 4, 0, 32);
        EVERY_SECONDS = builder.comment("About how often (seconds) one more comes near each player, while there are fewer.")
                .defineInRange("glitch.everySeconds", 10, 1, 600);
        RIFTS = builder.comment("Whether GLITCH RIFTS tear into the Overworld near players of OMORI's class (in survival, their REMOTE",
                        "EXECUTOR's Firewall not on) once a part of the Vast Forest",
                        "is restored: a distorted piece of it, its glitches coming out while someone is near, gone again after a while.")
                .translation("omori.configuration.rift.enabled").define("rift.enabled", true);
        RIFT_MIN_MINUTES = builder.comment("Fewest minutes between two rifts near the same player.")
                .defineInRange("rift.minMinutes", 3, 1, 120);
        RIFT_MAX_MINUTES = builder.comment("Most minutes between two rifts near the same player.")
                .defineInRange("rift.maxMinutes", 6, 1, 240);
        RIFT_LIFE_MINUTES = builder.comment("About how many minutes a rift lasts (it goes sooner once nobody has been near it for 2 minutes).")
                .defineInRange("rift.lifeMinutes", 8, 1, 120);
        RIFT_MOST_ALIVE = builder.comment("At most this many of a rift's glitches about at once (more keep coming as they are beaten).")
                .defineInRange("rift.mostAlive", 3, 0, 16);
        RIFT_LOWER_SHARE = builder.comment("With rifts of more than one restored segment: how often (0 to 1) one comes from a segment below the",
                        "highest restored (shared among them alike); the rest of the time, from the highest.")
                .defineInRange("rift.lowerShare", 0.4, 0, 1);
        RIFT_FASTER_EACH_TIER = builder.comment("For each restored segment with rifts beyond the first, rifts come this much (0 to 1) sooner.")
                .defineInRange("rift.fasterEachTier", 0.1, 0, 0.9);
        RIFT_MELON_CHANCE = builder.comment("How often (0 to 1) a rift comes with a WATERMELON in it: one of its level's (its glitches' OMORI",
                        "levels: the stage of the game OMORI would be at), gone with the rift if nobody smashes it.")
                .defineInRange("rift.melonChance", 0.25, 0, 1);
        SPEC = builder.build();
    }

    private GlitchConfig() {
    }

    static boolean spawn() {
        return SPEC.isLoaded() ? SPAWN.get() : SPAWN.getDefault();
    }

    public static boolean deepWellSpawn() {
        return SPEC.isLoaded() ? DEEP_WELL_SPAWN.get() : DEEP_WELL_SPAWN.getDefault();
    }

    public static int mostAround() {
        return SPEC.isLoaded() ? MOST_AROUND.get() : MOST_AROUND.getDefault();
    }

    public static int everySeconds() {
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

    public static double riftLowerShare() {
        return SPEC.isLoaded() ? RIFT_LOWER_SHARE.get() : RIFT_LOWER_SHARE.getDefault();
    }

    public static double riftFasterEachTier() {
        return SPEC.isLoaded() ? RIFT_FASTER_EACH_TIER.get() : RIFT_FASTER_EACH_TIER.getDefault();
    }

    public static double riftMelonChance() {
        return SPEC.isLoaded() ? RIFT_MELON_CHANCE.get() : RIFT_MELON_CHANCE.getDefault();
    }
}
