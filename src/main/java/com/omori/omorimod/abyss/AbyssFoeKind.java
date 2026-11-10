package com.omori.omorimod.abyss;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * ABBI and her TENTACLES as enemies (OMORI's: ABBI 8000 HEART, ATTACK 63, DEFENSE 76; a TENTACLE 1200 HEART, ATTACK 72,
 * DEFENSE 50), for one OMORI of level 43 (the user's: "pensada para nivel 43"; first made for one of level 35), the way
 * the mod makes OMORI's enemies fair for one OMORI alone (as the fears: hits = the party's hits / 4; a hit's share =
 * OMORI's formula against that OMORI's DEFENSE and HEART). Worked out against a level 35 OMORI (ATTACK 57, DEFENSE 47,
 * HEART 239), and kept as they came for the level 43 one (ATTACK 72, DEFENSE 61, HEART 300): as many of its hits, as
 * much of its HEART, so she is as hard for it as she was for the other (worked out again for it she would be softer than
 * she was):
 * <ul>
 * <li>ABBI: 8000 / (57 x 2 - 76) = 210 of a party's hits, / 4: about 50 of the SHINY KNIFE's; her ATTACK, 63 x 2 - 47 =
 * 79 of 239: a third;</li>
 * <li>a TENTACLE: 1200 / (114 - 50) = 19, / 4: 5; its slam, 72 x 2 - 47 = 97 of 239: four tenths.</li>
 * </ul>
 * ABBI gives what she gave (20000 EXP and 10000 CLAMS, as her emotion says); a TENTACLE nothing.
 */
public enum AbyssFoeKind implements FoeKind {
    ABBI(43, 43, 50, 0.33F, 9, new int[][]{{20000, 10000}, {20000, 15000}, {15000, 7500}, {30000, 10000}}),
    TENTACLE(43, 43, 5, 0.41F, 7, new int[][]{{0, 0}, {0, 0}, {0, 0}, {0, 0}});

    /** A TENTACLE's GRAB: 100 of HEART whatever its DEFENSE, of a level 35 OMORI's 239. */
    public static final float GRAB_SHARE = 0.42F;

    private final int fewest, most;
    private final float hits, share, minecraftDamage;
    private final int[][] gives;

    AbyssFoeKind(int fewest, int most, float hits, float share, float minecraftDamage, int[][] gives) {
        this.fewest = fewest;
        this.most = most;
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
        this.gives = gives;
    }

    @Override
    public int fewestLevel() {
        return fewest;
    }

    @Override
    public int mostLevel() {
        return most;
    }

    @Override
    public float hits() {
        return hits;
    }

    @Override
    public float share() {
        return share;
    }

    @Override
    public float minecraftDamage() {
        return minecraftDamage;
    }

    @Override
    public int[] gives(Emotion emotion, int level) {
        return switch (emotion.family()) {
            case HAPPY -> gives[1];
            case SAD -> gives[2];
            case ANGRY -> gives[3];
            default -> gives[0];
        };
    }
}
