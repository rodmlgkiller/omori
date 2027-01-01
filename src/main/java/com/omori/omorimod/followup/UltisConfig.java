package com.omori.omorimod.followup;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * config/omori-ultis-server.toml (per world): OMORI's four "ultis" (its third follow-ups: FINAL STRIKE, FRENZY, TERMINATE,
 * MEMENTO MORI) on other players: each worth as much as the others ({@link Ultis}), and nobody brought down at once by one
 * ({@link OneShotGuard}). Both on as they come (the user's, 2027-01-01: "haz que sea una configuracion activa de base", "estara
 * activado tambien por defecto").
 */
public final class UltisConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue EVEN, GUARD;
    private static final ModConfigSpec.IntValue GUARD_FROM, GUARD_LEAVES, GUARD_MINUTES;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        EVEN = builder.comment("OMORI's four ultis (its third follow-ups: FINAL STRIKE, FRENZY, TERMINATE, MEMENTO MORI) against other players.",
                        "true: played as well, each is worth as much as the others: enough to bring down a player in netherite who has all their",
                        "health; played badly, little. false: as they are by their own rules (TERMINATE by far the most, FRENZY the least).",
                        "Minecraft's creatures and the mod's own enemies and bosses: as they were, either way.")
                .define("evenAgainstPlayers", true);
        GUARD = builder.comment("true: an ulti that would kill a player who had most of their health leaves them a little of it instead.",
                        "Not another OMORI: that one has its own PLOT ARMOR, as ever.")
                .define("oneShotGuard", true);
        GUARD_FROM = builder.comment("Whom it keeps from dying: who had more than this % of their health before the ulti (and the knife hit that sets it off).")
                .defineInRange("oneShotGuardFrom", 70, 0, 100);
        GUARD_LEAVES = builder.comment("The % of their health they are left with.").defineInRange("oneShotGuardLeaves", 10, 1, 100);
        GUARD_MINUTES = builder.comment("Minutes before it does so again for the same player. A TOTEM OF UNDYING they use takes it away for as long.")
                .defineInRange("oneShotGuardMinutes", 10, 0, 1440);
        SPEC = builder.build();
    }

    private UltisConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    /** Whether the four are worth as much as each other on other players. */
    public static boolean even() {
        return get(EVEN);
    }

    /** Whether an ulti never kills a player with most of their health at once. */
    public static boolean guard() {
        return get(GUARD);
    }

    /** ...how much of it is most of it (a share). */
    static float guardFrom() {
        return get(GUARD_FROM) / 100F;
    }

    /** ...how much of it they are left with (a share). */
    static float guardLeaves() {
        return get(GUARD_LEAVES) / 100F;
    }

    /** ...and how long until it does so again (ticks). */
    public static long guardTicks() {
        return get(GUARD_MINUTES) * 1200L;
    }

    /** For tests: each of the two on or off. */
    public static void setForTests(boolean even, boolean guard) {
        EVEN.set(even);
        GUARD.set(guard);
    }
}
