package com.omori.omorimod.fear;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * OMORI's three fears out of the mod's own dimensions (fear/WorldFears): what brings each on and how fast
 * (serverconfig omori-fears-server.toml).
 */
public final class FearConfig {

    public static final ModConfigSpec SPEC;
    private static final ModConfigSpec.BooleanValue CREATIVE, DROWNING, DARK, SPIDERS;
    private static final ModConfigSpec.IntValue DARK_LIGHT, SKY_LIGHT, DEEP, WATER_NEAR, DIG_SLOW, DIG_FAST, MOST_SMALL;
    private static final ModConfigSpec.DoubleValue LOSES, SPIDER_HALF, SPIDER_FAR, RESPITE, PITCH, DIM, NIGHT_SECONDS, NIGHT_MOST, SWIMMING, UNDER, BY_WATER, SHORE,
            SPIDER_NEAR, SPIDER, SMALL, SPIDER_FASTEST, HURT, SMALL_HURT, DIG_FROM;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("OMORI's fears everywhere out of this mod's own dimensions. A fear goes from 0 to 1 (100 %); at 1 it takes OMORI to its fight.",
                "Times are seconds from 0 to 1.").push("general");
        CREATIVE = b.comment("Also to an OMORI in creative (never in spectator).").translation("omori.configuration.general.alsoInCreative").define("alsoInCreative", false);
        LOSES = b.comment("Away from it, a fear is lost this many times as fast as it was last gained (SOMETHING's too).")
                .defineInRange("losesTimesFaster", 1.5, 0.05, 100);
        // (Losing is not beating it: afraid again at once unless told otherwise.)
        RESPITE = b.comment("Beaten by a fear: seconds without any of them after getting back (0: afraid again at once).")
                .defineInRange("secondsLeftAloneAfterLosing", 0.0, 0, 36000);
        b.pop().push("dark");
        DARK = b.translation("omori.configuration.dark.enabled").define("enabled", true);
        DARK_LIGHT = b.comment("Afraid at this light or less where OMORI is (0 to 15). NIGHT VISION: no fear of the dark.")
                .defineInRange("light", 5, 0, 15);
        PITCH = b.comment("Seconds in the pitch dark (light 0), not under the sky: a closed room, a cave.")
                .defineInRange("noLightSeconds", 5.0, 0.5, 3600);
        DIM = b.comment("Seconds in some light (1 to 'light'), not under the sky.").defineInRange("dimSeconds", 8.0, 0.5, 3600);
        NIGHT_SECONDS = b.comment("Seconds under the open sky at night.").defineInRange("nightSkySeconds", 12.0, 0.5, 3600);
        NIGHT_MOST = b.comment("The most it comes to under the open sky (1: it takes OMORI; 0.3: uneasy only).")
                .defineInRange("openNightMost", 1.0, 0, 1);
        SKY_LIGHT = b.comment("Sky light from which OMORI counts as under the sky (0 to 15).").defineInRange("skyLight", 8, 1, 15);
        b.pop().push("water");
        DROWNING = b.translation("omori.configuration.water.enabled").define("enabled", true);
        DEEP = b.comment("Blocks of water, one over the other, for it to be deep.").defineInRange("deepBlocks", 3, 1, 64);
        SWIMMING = b.comment("Seconds swimming in deep water.").defineInRange("swimSeconds", 8.0, 0.5, 3600);
        UNDER = b.comment("Seconds with the head under it.").defineInRange("headUnderSeconds", 4.0, 0.5, 3600);
        WATER_NEAR = b.comment("From how far (blocks) deep water is feared from the shore.").defineInRange("shoreDistance", 6, 0, 16);
        BY_WATER = b.comment("Seconds by the water.").defineInRange("shoreSeconds", 40.0, 1, 3600);
        SHORE = b.comment("The most it comes to by the water (1: it takes OMORI).").defineInRange("shoreMost", 0.4, 0, 1);
        b.pop().push("spiders");
        SPIDERS = b.translation("omori.configuration.spiders.enabled").define("enabled", true);
        SPIDER_NEAR = b.comment("From how far (blocks) a spider is feared: seen, or within 4.").defineInRange("distance", 12.0, 1, 48);
        SPIDER = b.comment("Seconds with one spider right by. Several add up.").defineInRange("spiderBesideSeconds", 20.0, 0.5, 3600);
        SPIDER_HALF = b.comment("Seconds with one spider half 'distance' away.").defineInRange("spiderHalfwaySeconds", 30.0, 0.5, 3600);
        SPIDER_FAR = b.comment("Seconds with one spider 'distance' away.").defineInRange("spiderFarSeconds", 50.0, 0.5, 3600);
        SMALL = b.comment("Seconds with one small spider about.").defineInRange("smallSpiderSeconds", 70.0, 1, 3600);
        SPIDER_FASTEST = b.comment("The fewest seconds, however many are about.").defineInRange("fewestSeconds", 8.0, 1, 3600);
        HURT = b.comment("Added by each hurt from anything BANE OF ARTHROPODS is for.").defineInRange("hurtAdds", 0.1, 0, 1);
        SMALL_HURT = b.comment("Added by each hurt from a small spider.").defineInRange("smallHurtAdds", 0.04, 0, 1);
        DIG_FROM = b.comment("From how afraid the small spiders dig out (above 1: never).").defineInRange("smallSpidersFrom", 0.15, 0, 2);
        DIG_SLOW = b.comment("Ticks between two of them at 'smallSpidersFrom'.").defineInRange("digTicksSlow", 110, 1, 72000);
        DIG_FAST = b.comment("Ticks between two of them at the fear's fullest.").defineInRange("digTicksFast", 28, 1, 72000);
        MOST_SMALL = b.comment("The most small spiders at once.").defineInRange("mostSmallSpiders", 12, 0, 64);
        b.pop();
        SPEC = b.build();
    }

    private FearConfig() {
    }

    private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static float number(ModConfigSpec.DoubleValue value) {
        return get(value).floatValue();
    }

    public static boolean inCreative() {
        return get(CREATIVE);
    }

    /** How many times as fast as it was gained a fear is lost. */
    public static float losesTimes() {
        return number(LOSES);
    }

    public static float spiderHalfwaySeconds() {
        return number(SPIDER_HALF);
    }

    public static float spiderFarSeconds() {
        return number(SPIDER_FAR);
    }

    public static long respiteTicks() {
        return (long) (get(RESPITE) * 20);
    }

    public static boolean drowning() {
        return get(DROWNING);
    }

    public static boolean dark() {
        return get(DARK);
    }

    public static boolean spiders() {
        return get(SPIDERS);
    }

    public static int darkLight() {
        return get(DARK_LIGHT);
    }

    public static int skyLight() {
        return get(SKY_LIGHT);
    }

    public static float pitchDarkSeconds() {
        return number(PITCH);
    }

    public static float noSkySeconds() {
        return number(DIM);
    }

    public static float openNightSeconds() {
        return number(NIGHT_SECONDS);
    }

    public static float openNightMost() {
        return number(NIGHT_MOST);
    }

    public static int deepBlocks() {
        return get(DEEP);
    }

    public static float swimmingSeconds() {
        return number(SWIMMING);
    }

    public static float underSeconds() {
        return number(UNDER);
    }

    public static int shoreDistance() {
        return get(WATER_NEAR);
    }

    public static float shoreSeconds() {
        return number(BY_WATER);
    }

    public static float shoreMost() {
        return number(SHORE);
    }

    public static float spiderDistance() {
        return number(SPIDER_NEAR);
    }

    public static float spiderSeconds() {
        return number(SPIDER);
    }

    public static float smallSpiderSeconds() {
        return number(SMALL);
    }

    public static float fewestSpiderSeconds() {
        return number(SPIDER_FASTEST);
    }

    public static float hurtAdds() {
        return number(HURT);
    }

    public static float smallHurtAdds() {
        return number(SMALL_HURT);
    }

    public static float smallSpidersFrom() {
        return number(DIG_FROM);
    }

    public static int digTicksSlow() {
        return get(DIG_SLOW);
    }

    public static int digTicksFast() {
        return get(DIG_FAST);
    }

    public static int mostSmallSpiders() {
        return get(MOST_SMALL);
    }
}
