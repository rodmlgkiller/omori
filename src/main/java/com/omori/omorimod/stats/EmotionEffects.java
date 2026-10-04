package com.omori.omorimod.stats;

import com.omori.omorimod.emotion.Emotion;

/**
 * What each emotion does in OMORI's battle system (omori.wiki/Battle_system): stat multipliers, hit rate penalty and
 * the share of HP damage that is taken from JUICE instead.
 */
public record EmotionEffects(double attack, double defense, double speed, double luck, double hitPenalty,
                             double juiceShare) {

    private static final EmotionEffects NONE = new EmotionEffects(1, 1, 1, 1, 0, 0);

    public static EmotionEffects of(Emotion emotion) {
        return switch (emotion) {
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
