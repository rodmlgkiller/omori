package com.omori.omorimod.twoside;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.FoeKind;

/**
 * OMORI? as the settings of OMORI's enemies know it (foe/book/StrangerSheets): a player's body that fights as an OMORI does, of
 * whatever level whoever it is as is, and none of their mobs (foe/OmoriFoe). Its HEART and its blows are an OMORI's of its level
 * (FoeSheet#asOmori): these, one's of {@link #TOLD_AT}.
 */
public enum MirrorKind implements FoeKind {
    OMORI;

    /** The level what it does is told at. */
    public static final int TOLD_AT = 30;
    /**
     * What it takes of an OMORI of its own level, feeling nothing, as seen in the game (the tests measure it): a cut of its
     * knife (the least there is of one, 3: stats.basicLeast); each blow of a skill, and of a follow-up; its big rubber band. And
     * what a snack gives it back.
     */
    public static final float KNIFE = 3 / 205F, SKILL = 0.0045F, FOLLOW_UP = 0.04F, TOY = 0.137F, SNACK = 0.5F;
    /** What a cut of its knife takes of anyone else (an OMORI's hit, with its SHINY KNIFE, of that level); each blow of a skill, and its toy. */
    private static final float HIT = 9.9F;
    public static final float SKILL_HIT = 15, TOY_HIT = 28;

    @Override
    public int fewestLevel() {
        return OmoriLevels.MIN_LEVEL;
    }

    @Override
    public int mostLevel() {
        return OmoriLevels.MAX_LEVEL;
    }

    /** (As many as it takes an OMORI as it: its HEART is not worked out of these.) */
    @Override
    public float hits() {
        return 1 / KNIFE;
    }

    @Override
    public float share() {
        return KNIFE;
    }

    @Override
    public float minecraftDamage() {
        return HIT;
    }

    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{MirrorFight.EXP, MirrorFight.CLAMS};
    }
}
