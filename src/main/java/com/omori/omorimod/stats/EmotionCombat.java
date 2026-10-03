package com.omori.omorimod.stats;

import com.omori.omorimod.emotion.Emotion;

/**
 * OMORI's emotional advantage, for any attacker and target that have emotions: ANGRY beats SAD, SAD beats HAPPY,
 * HAPPY beats ANGRY. How much depends only on the target's tier. An AFRAID target takes x1.5 from everything.
 */
public final class EmotionCombat {

    /** Target is the weaker emotion: +50% / +100% / +150% damage for its tier 1 / 2 / 3. */
    private static final double[] WEAKNESS_BONUS = {0.5, 1.0, 1.5};
    /** Target is the stronger emotion: -20% / -35% / -50% damage for its tier 1 / 2 / 3. */
    private static final double[] RESISTANCE = {0.2, 0.35, 0.5};
    private static final double AFRAID_TAKEN = 1.5;

    private EmotionCombat() {
    }

    public static double damageMultiplier(Emotion attacker, Emotion target) {
        if (target == Emotion.AFRAID) {
            return AFRAID_TAKEN;
        }
        Emotion attackerFamily = attacker.family();
        Emotion targetFamily = target.family();
        if (beats(attackerFamily, targetFamily)) {
            return 1 + WEAKNESS_BONUS[target.tier() - 1];
        }
        if (beats(targetFamily, attackerFamily)) {
            return 1 - RESISTANCE[target.tier() - 1];
        }
        return 1;
    }

    /** Only the three tier families take part; NEUTRAL and AFRAID never beat or lose to anything. */
    private static boolean beats(Emotion family, Emotion other) {
        return switch (family) {
            case ANGRY -> other == Emotion.SAD;
            case SAD -> other == Emotion.HAPPY;
            case HAPPY -> other == Emotion.ANGRY;
            default -> false;
        };
    }
}
