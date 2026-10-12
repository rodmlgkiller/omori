package com.omori.omorimod.stats;

import com.omori.omorimod.emotion.Emotion;

/**
 * What each emotion does in OMORI's battle system (omori.wiki/Battle_system): stat multipliers, hit rate penalty and
 * the share of HP damage that is taken from JUICE instead. With emotions.multiplyDamageTaken (OmoriStatsConfig, on by
 * default) SAD and ANGRY leave DEFENSE alone and change the damage taken instead ({@link #damageTaken}).
 */
public record EmotionEffects(double attack, double defense, double speed, double luck, double hitPenalty,
                             double juiceShare) {

    private static final EmotionEffects NONE = new EmotionEffects(1, 1, 1, 1, 0, 0);

    public static EmotionEffects of(Emotion emotion) {
        EmotionEffects effects = switch (emotion) {
            case HAPPY -> new EmotionEffects(1, 1, 1.25, 2, 10, 0);
            case ECSTATIC -> new EmotionEffects(1, 1, 1.5, 3, 20, 0);
            case MANIC -> new EmotionEffects(1, 1, 2, 4, 30, 0);
            case SAD -> new EmotionEffects(1, 1.25, 0.8, 1, 0, 0.3);
            case DEPRESSED -> new EmotionEffects(1, 1.35, 0.65, 1, 0, 0.5);
            case MISERABLE -> new EmotionEffects(1, 1.5, 0.5, 1, 0, 1);
            case ANGRY -> new EmotionEffects(1.3, 0.5, 1, 1, 0, 0);
            case ENRAGED -> new EmotionEffects(1.5, 0.3, 1, 1, 0, 0);
            case FURIOUS -> new EmotionEffects(2, 0.15, 1, 1, 0, 0);
            // Also blocks skills in OMORI (there are none yet).
            case STRESSED_OUT -> new EmotionEffects(1.2, 0.9, 1, 1, 0, 0);
            // AFRAID only changes the damage it takes (see EmotionCombat).
            case NEUTRAL, AFRAID -> NONE;
        };
        if (multipliesDamage(emotion)) {
            // (Their DEFENSE as NEUTRAL's: the damage they take changes instead.)
            effects = new EmotionEffects(effects.attack, 1, effects.speed, effects.luck, effects.hitPenalty, effects.juiceShare);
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
