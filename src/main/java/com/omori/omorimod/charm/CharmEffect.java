package com.omori.omorimod.charm;

import com.omori.omorimod.emotion.Emotion;
import org.jetbrains.annotations.Nullable;

/**
 * What a CHARM does besides its stats (OmoriSource Armors.json / States.json), as adapted to Minecraft:
 * <ul>
 *     <li>START_*: when the wearer enters combat while NEUTRAL, it starts feeling that emotion (OMORI: "Wearer starts
 *     HAPPY in battle"); START_RANDOM picks HAPPY, SAD or ANGRY (MAGICAL BEAN). See OmoriBattle.</li>
 *     <li>CLAMS_X2: CLAMS from defeated foes are doubled (CLAM COIN).</li>
 *     <li>SECOND_CHANCE: a blow that would kill leaves the wearer at 1 HEART, if it had more than 1 (LUCKY TOKEN).</li>
 *     <li>OBSERVE_AROUND: every entity within 16 blocks stays OBSERVED (ABBI'S EYE).</li>
 *     <li>JUICE_REGEN: +5% of max JUICE every 3 s (CHEF'S HAT).</li>
 *     <li>SNACKS_X2: SNACKS heal twice as much (BREADPHONES; LIFE JAM in OMORI).</li>
 *     <li>NO_EMOTION: the wearer can't feel any emotion (PAPER BAG).</li>
 *     <li>SKILL_DISCOUNT: the first skill of each combat costs half its JUICE (SALES TAG).</li>
 * </ul>
 */
public enum CharmEffect {
    START_HAPPY, START_SAD, START_ANGRY, START_RANDOM,
    CLAMS_X2, SECOND_CHANCE, OBSERVE_AROUND, JUICE_REGEN, SNACKS_X2, NO_EMOTION, SKILL_DISCOUNT;

    /** The emotion a START_ effect gives (null for START_RANDOM and the other effects). */
    @Nullable
    public Emotion startEmotion() {
        return switch (this) {
            case START_HAPPY -> Emotion.HAPPY;
            case START_SAD -> Emotion.SAD;
            case START_ANGRY -> Emotion.ANGRY;
            default -> null;
        };
    }
}
