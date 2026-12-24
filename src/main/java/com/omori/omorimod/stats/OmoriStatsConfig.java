package com.omori.omorimod.stats;

import com.omori.omorimod.exp.OmoriLevels;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.stream.IntStream;

/**
 * serverconfig/omori-server.toml (per world, synced to clients): OMORI's stats per level, one list of 50 values
 * (levels 1 to 50) per stat. A list with the wrong length falls back to the default table.
 */
public final class OmoriStatsConfig {

    static final List<Integer> DEFAULT_HEART = List.of(
            33, 36, 41, 49, 55, 59, 66, 71, 74, 81, 88, 94, 97, 106, 112, 120, 126, 131, 138, 141, 148, 153, 160, 166, 172,
            177, 184, 189, 195, 205, 213, 219, 224, 231, 239, 246, 255, 260, 268, 276, 283, 294, 300, 310, 318, 324, 332, 342, 350, 360);
    static final List<Integer> DEFAULT_JUICE = List.of(
            20, 25, 29, 31, 35, 39, 41, 46, 50, 53, 57, 61, 64, 73, 75, 82, 83, 86, 90, 95, 96, 100, 103, 106, 110,
            112, 116, 121, 127, 129, 137, 142, 146, 150, 151, 154, 158, 161, 166, 173, 179, 186, 194, 203, 210, 218, 226, 232, 239, 250);
    static final List<Integer> DEFAULT_ATTACK = List.of(
            5, 6, 8, 9, 10, 12, 13, 15, 16, 17, 19, 21, 22, 25, 26, 29, 30, 31, 33, 35, 36, 37, 39, 41, 42,
            43, 44, 45, 48, 49, 51, 52, 54, 56, 57, 59, 61, 62, 63, 65, 67, 70, 72, 74, 77, 80, 82, 84, 87, 90);
    static final List<Integer> DEFAULT_DEFENSE = List.of(
            6, 7, 8, 8, 9, 10, 11, 13, 15, 15, 17, 18, 19, 22, 23, 25, 26, 27, 28, 30, 30, 31, 32, 33, 35,
            35, 36, 37, 37, 39, 42, 43, 44, 46, 47, 49, 50, 51, 52, 54, 56, 59, 61, 63, 65, 68, 70, 72, 74, 77);
    static final List<Integer> DEFAULT_SPEED = List.of(
            6, 8, 9, 10, 11, 13, 15, 17, 19, 20, 21, 23, 26, 28, 29, 31, 32, 35, 37, 40, 41, 44, 46, 48, 50,
            51, 53, 54, 57, 58, 60, 62, 64, 65, 66, 68, 70, 71, 74, 77, 79, 82, 85, 88, 90, 92, 94, 96, 98, 100);
    static final List<Integer> DEFAULT_LUCK = constant(5);
    static final List<Integer> DEFAULT_HIT = constant(100);

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.ConfigValue<List<? extends Integer>> HEART, JUICE, ATTACK, DEFENSE, SPEED, LUCK, HIT;
    private static final ModConfigSpec.DoubleValue BLEEDING_MOST, MAX_ARMOR_REDUCTION;
    /** Damage taken by SAD / DEPRESSED / MISERABLE and ANGRY / ENRAGED / FURIOUS (see {@link #EMOTIONS_MULTIPLY_DAMAGE}). */
    static final List<Double> DEFAULT_SAD_TAKEN = List.of(0.9, 0.85, 0.8), DEFAULT_ANGRY_TAKEN = List.of(1.25, 1.35, 1.5);
    /**
     * What an emotion multiplies as a whole, once, and not through a stat (EmotionEffects): how fast an OMORI's attack
     * comes back (HAPPY / ECSTATIC / MANIC, SAD / DEPRESSED / MISERABLE) and its whole hit, its knife's part too (ANGRY /
     * ENRAGED / FURIOUS): the user's numbers.
     */
    static final List<Double> DEFAULT_HAPPY_ATTACK_SPEED = List.of(1.15, 1.3, 1.5), DEFAULT_SAD_ATTACK_SPEED = List.of(0.9, 0.8, 0.7),
            DEFAULT_ANGRY_ATTACK = List.of(1.25, 1.5, 1.8);
    private static final ModConfigSpec.BooleanValue EMOTIONS_MULTIPLY_DAMAGE;
    private static final ModConfigSpec.ConfigValue<List<? extends Double>> SAD_TAKEN, ANGRY_TAKEN, HAPPY_ATTACK_SPEED, SAD_ATTACK_SPEED, ANGRY_ATTACK;
    /** How much of an emotion's HIT penalty a charm's HIT over 100 can make up for (OmoriStats#hitFeeling). */
    private static final ModConfigSpec.DoubleValue HIT_CHARM_CANCELS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.comment("OMORI stats per level for players with the omori class: 50 values each, for levels 1 to 50.",
                "Changes apply to online players right away.").push("stats");
        HEART = list(builder, "heart", "Max health (replaces Minecraft's 20).", DEFAULT_HEART);
        JUICE = list(builder, "juice", "Max juice.", DEFAULT_JUICE);
        ATTACK = list(builder, "attack", "Adds attack / 10 to the attack damage.", DEFAULT_ATTACK);
        DEFENSE = list(builder, "defense", "Adds this much armor (for omori the armor value has no cap).", DEFAULT_DEFENSE);
        SPEED = list(builder, "speed", "Attack speed x (1 + speed / 200), movement speed x (1 + speed / 1000).", DEFAULT_SPEED);
        LUCK = list(builder, "luck", "Critical hit chance in % (critical: damage x 1.5 + 2).", DEFAULT_LUCK);
        HIT = list(builder, "hit", "Chance in % that an attack hits; otherwise it is a MISS.", DEFAULT_HIT);
        builder.pop();
        MAX_ARMOR_REDUCTION = builder
                .comment("Highest damage reduction armor can give an omori player (vanilla: 0.8 for everyone).",
                        "Reached with (this x 25) effective armor points; strong hits still pierce armor as in vanilla.")
                .defineInRange("armor.maxReduction", 0.95, 0.0, 1.0);
        builder.comment("What OMORI's emotions do here that is not OMORI's own (each list: its three tiers).").push("emotions");
        EMOTIONS_MULTIPLY_DAMAGE = builder
                .comment("true: SAD and ANGRY don't change DEFENSE (OMORI's +25%..+50% / -50%..-85%); instead they multiply the",
                        "damage taken (what armor would take from: not falls, fire, drowning...) by the lists below, the same for",
                        "everyone with that emotion (omori players, other players, mobs). false: they change DEFENSE, as in OMORI.")
                .define("multiplyDamageTaken", true);
        SAD_TAKEN = taken(builder, "sadDamageTaken", "Damage taken when SAD, DEPRESSED, MISERABLE.", DEFAULT_SAD_TAKEN);
        ANGRY_TAKEN = taken(builder, "angryDamageTaken", "Damage taken when ANGRY, ENRAGED, FURIOUS.", DEFAULT_ANGRY_TAKEN);
        HAPPY_ATTACK_SPEED = taken(builder, "happyAttackSpeed", "How fast an omori's attack comes back when HAPPY, ECSTATIC, MANIC: x this, once"
                + " (its SPEED as a stat stays OMORI's x1.25 / x1.5 / x2, which no longer counts for its attack).", DEFAULT_HAPPY_ATTACK_SPEED);
        SAD_ATTACK_SPEED = taken(builder, "sadAttackSpeed", "How fast an omori's attack comes back when SAD, DEPRESSED, MISERABLE: x this, once.",
                DEFAULT_SAD_ATTACK_SPEED);
        ANGRY_ATTACK = taken(builder, "angryAttack", "What an omori's whole hit (its knife's part too) and its ATK are multiplied by when ANGRY, ENRAGED,"
                + " FURIOUS.", DEFAULT_ANGRY_ATTACK);
        HIT_CHARM_CANCELS = builder
                .comment("How much of an emotion's HIT penalty (HAPPY -10, ECSTATIC -20, MANIC -30) a charm's HIT over 100 can make up for.",
                        "0.5: half of it (a MANIC omori with BINOCULARS still misses 15 hits in 100). 1.0: all of it, as in OMORI.")
                .defineInRange("hitCharmCancels", 0.5, 0.0, 1.0);
        builder.pop();
        BLEEDING_MOST = builder
                .comment("The most HEART BLEEDING takes each time (every two seconds: a tenth of the HEART left, never more than this).",
                        "It is taken as it is: no armor, enchantment nor effect makes it less.")
                .defineInRange("bleeding.mostDamage", 15.0, 0.0, 1000000.0);
        SPEC = builder.build();
    }

    private OmoriStatsConfig() {
    }

    /** The most HEART BLEEDING takes each time (bleeding.mostDamage). */
    public static float bleedingMost() {
        return (float) (double) (SPEC.isLoaded() ? BLEEDING_MOST.get() : BLEEDING_MOST.getDefault());
    }

    /** For tests. */
    public static void setBleedingMost(double most) {
        BLEEDING_MOST.set(most);
    }

    static double maxArmorReduction() {
        return SPEC.isLoaded() ? MAX_ARMOR_REDUCTION.get() : MAX_ARMOR_REDUCTION.getDefault();
    }

    /** Whether SAD and ANGRY multiply the damage taken instead of changing DEFENSE (emotions.multiplyDamageTaken). */
    public static boolean emotionsMultiplyDamage() {
        return SPEC.isLoaded() ? EMOTIONS_MULTIPLY_DAMAGE.get() : EMOTIONS_MULTIPLY_DAMAGE.getDefault();
    }

    /** Sets emotions.multiplyDamageTaken (the tests switch it). */
    public static void setEmotionsMultiplyDamage(boolean on) {
        EMOTIONS_MULTIPLY_DAMAGE.set(on);
    }

    /** The damage taken by a SAD (else ANGRY) family emotion of tier {@code tier} (1 to 3) when they multiply it. */
    static double damageTaken(boolean sad, int tier) {
        return tiered(sad ? SAD_TAKEN : ANGRY_TAKEN, sad ? DEFAULT_SAD_TAKEN : DEFAULT_ANGRY_TAKEN, tier);
    }

    /** How fast an omori's attack comes back, x, feeling a HAPPY (else SAD) family emotion of tier {@code tier} (1 to 3). */
    static double attackSpeed(boolean happy, int tier) {
        return tiered(happy ? HAPPY_ATTACK_SPEED : SAD_ATTACK_SPEED, happy ? DEFAULT_HAPPY_ATTACK_SPEED : DEFAULT_SAD_ATTACK_SPEED, tier);
    }

    /** What an omori's whole hit (and its ATK) is multiplied by, feeling an ANGRY family emotion of tier {@code tier} (1 to 3). */
    static double angryAttack(int tier) {
        return tiered(ANGRY_ATTACK, DEFAULT_ANGRY_ATTACK, tier);
    }

    /** How much of an emotion's HIT penalty a charm's HIT over 100 can make up for (0: none of it; 1: all of it). */
    static double hitCharmCancels() {
        return SPEC.isLoaded() ? HIT_CHARM_CANCELS.get() : HIT_CHARM_CANCELS.getDefault();
    }

    /** A tier's value (1 to 3) of one of the lists of three; its default one's if the config isn't loaded or its list is not three long. */
    private static double tiered(ModConfigSpec.ConfigValue<List<? extends Double>> config, List<Double> defaults, int tier) {
        List<? extends Double> values = SPEC.isLoaded() ? config.get() : defaults;
        if (values.size() != 3) {
            values = defaults;
        }
        return values.get(Math.clamp(tier, 1, 3) - 1);
    }

    private static ModConfigSpec.ConfigValue<List<? extends Double>> taken(ModConfigSpec.Builder builder, String name,
                                                                          String comment, List<Double> defaults) {
        return builder.comment(comment, "Three values, one per tier (1.0 = as NEUTRAL).")
                .defineList(name, defaults, () -> 1.0, value -> value instanceof Double d && d >= 0 && d <= 10);
    }

    private static ModConfigSpec.ConfigValue<List<? extends Integer>> list(ModConfigSpec.Builder builder, String name,
                                                                           String comment, List<Integer> defaults) {
        return builder.comment(comment).defineList(name, defaults, () -> 0, value -> value instanceof Integer i && i >= 0);
    }

    private static List<Integer> constant(int value) {
        return IntStream.range(0, OmoriLevels.MAX_LEVEL).mapToObj(level -> value).toList();
    }
}
