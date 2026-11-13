package com.omori.omorimod.stats;

import com.omori.omorimod.emotion.Emotion;

/**
 * What each emotion does in OMORI's battle system (omori.wiki/Battle_system): stat multipliers, hit rate penalty and
 * the share of HP damage that is taken from JUICE instead. With emotions.multiplyDamageTaken (OmoriStatsConfig, on by
 * default) SAD and ANGRY leave DEFENSE alone and change the damage taken instead ({@link #damageTaken}).
 * <p>
 * Two things are not OMORI's own, here where a hit comes when an attack is back and not when a turn does (the user's,
 * after measuring them: the test section "dps", tools/DpsModel):
 * <ul>
 * <li>{@code attackSpeed}: how fast an OMORI's attack comes back, x, counted once (emotions.happyAttackSpeed and
 * sadAttackSpeed: 1.15 / 1.3 / 1.5 and 0.9 / 0.8 / 0.7). Its SPEED as a stat is still OMORI's ({@code speed}: x1.25 /
 * 1.5 / 2 and x0.8 / 0.65 / 0.5: what its menu shows, how it walks). That used to count for its attack as well, twice
 * over (through its SPEED and again by itself): a MANIC OMORI hit two and a half times as often as a NEUTRAL one, a
 * MISERABLE one less than half as often.</li>
 * <li>{@code attack}: ANGRY, ENRAGED and FURIOUS multiply an OMORI's whole hit, its knife's part too
 * (emotions.angryAttack: 1.25 / 1.5 / 1.8; OmoriStatsApplier), and its ATK as shown by as much. It was OMORI's x1.3 /
 * 1.5 / 2 on its ATK alone, a tenth of which is the smaller part of its hit: next to nothing at low levels.</li>
 * </ul>
 * (And what a charm's HIT makes up for of {@code hitPenalty}: OmoriStats#hitFeeling.)
 */
public record EmotionEffects(double attack, double defense, double speed, double luck, double hitPenalty,
                             double juiceShare, double attackSpeed) {

    private static final EmotionEffects NONE = new EmotionEffects(1, 1, 1, 1, 0, 0, 1);

    public static EmotionEffects of(Emotion emotion) {
        EmotionEffects effects = switch (emotion) {
            case HAPPY -> new EmotionEffects(1, 1, 1.25, 2, 10, 0, OmoriStatsConfig.attackSpeed(true, 1));
            case ECSTATIC -> new EmotionEffects(1, 1, 1.5, 3, 20, 0, OmoriStatsConfig.attackSpeed(true, 2));
            case MANIC -> new EmotionEffects(1, 1, 2, 4, 30, 0, OmoriStatsConfig.attackSpeed(true, 3));
            case SAD -> new EmotionEffects(1, 1.25, 0.8, 1, 0, 0.3, OmoriStatsConfig.attackSpeed(false, 1));
            case DEPRESSED -> new EmotionEffects(1, 1.35, 0.65, 1, 0, 0.5, OmoriStatsConfig.attackSpeed(false, 2));
            case MISERABLE -> new EmotionEffects(1, 1.5, 0.5, 1, 0, 1, OmoriStatsConfig.attackSpeed(false, 3));
            case ANGRY -> new EmotionEffects(OmoriStatsConfig.angryAttack(1), 0.5, 1, 1, 0, 0, 1);
            case ENRAGED -> new EmotionEffects(OmoriStatsConfig.angryAttack(2), 0.3, 1, 1, 0, 0, 1);
            case FURIOUS -> new EmotionEffects(OmoriStatsConfig.angryAttack(3), 0.15, 1, 1, 0, 0, 1);
            // Also blocks skills in OMORI (there are none yet).
            case STRESSED_OUT -> new EmotionEffects(1.2, 0.9, 1, 1, 0, 0, 1);
            // AFRAID only changes the damage it takes (see EmotionCombat).
            case NEUTRAL, AFRAID -> NONE;
        };
        if (multipliesDamage(emotion)) {
            // (Their DEFENSE as NEUTRAL's: the damage they take changes instead.)
            effects = new EmotionEffects(effects.attack, 1, effects.speed, effects.luck, effects.hitPenalty, effects.juiceShare, effects.attackSpeed);
        }
        return effects;
    }

    /** Whether {@code emotion} changes the damage taken instead of DEFENSE (SAD or ANGRY family, the config on). */
    private static boolean multipliesDamage(Emotion emotion) {
        Emotion family = emotion.family();
        return (family == Emotion.SAD || family == Emotion.ANGRY) && OmoriStatsConfig.emotionsMultiplyDamage();
    }

    /**
     * The damage (what armor would take from) anyone feeling {@code emotion} takes, x: SAD, DEPRESSED, MISERABLE less,
     * ANGRY, ENRAGED, FURIOUS more (emotions.sadDamageTaken / angryDamageTaken); 1 for the others, or with the config off.
     */
    public static double damageTaken(Emotion emotion) {
        return multipliesDamage(emotion) ? OmoriStatsConfig.damageTaken(emotion.family() == Emotion.SAD, emotion.tier()) : 1;
    }

    /** Movement speed bonus of an emotion: +10% per tier when happy, -10% per tier when sad, nothing otherwise. */
    public static double movementBonus(Emotion emotion) {
        return switch (emotion.family()) {
            case HAPPY -> 0.1 * emotion.tier();
            case SAD -> -0.1 * emotion.tier();
            default -> 0;
        };
    }
}
