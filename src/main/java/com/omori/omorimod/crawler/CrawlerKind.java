package com.omori.omorimod.crawler;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * KING CRAWLER, INCUBATION CHAMBER's end (BLACK SPACE's seventeenth sequence), for an OMORI of level 44: two over WATERMELON's
 * mimic, its HEART more too (it is hit all along its body; what it eats gives it some back).
 */
public enum CrawlerKind implements FoeKind {
    KING;

    public static final int LEVEL = 44;
    /** Those it shakes off (the user's: "con el nivel ajustado al 40"). */
    public static final int THEIRS = 40;
    /** What it gives each OMORI that beat it. */
    public static final int EXP = 16000, CLAMS = 1600;

    @Override
    public int fewestLevel() {
        return LEVEL;
    }

    @Override
    public int mostLevel() {
        return LEVEL;
    }

    @Override
    public float hits() {
        return 58;
    }

    @Override
    public float share() {
        return 0.12F;
    }

    @Override
    public float minecraftDamage() {
        return 8;
    }

    /** (Given all at once when it goes: CrawlerFight.) */
    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{0, 0};
    }

    @Override
    public int orbs() {
        return 80;
    }
}
