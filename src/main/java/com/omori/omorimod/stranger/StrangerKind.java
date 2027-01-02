package com.omori.omorimod.stranger;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.stats.OmoriStats;

/**
 * STRANGER as the settings of OMORI's enemies know it (foe/book/StrangerSheets): it is none of their mobs (foe/OmoriFoe) but
 * a player's body, its fight's own (stranger/StrangerFight).
 */
public enum StrangerKind implements FoeKind {
    STRANGER;

    /** STRESSED OUT's ATTACK, that all its blows are times (stats/EmotionEffects: the tests see to it that it is). */
    public static final float ATTACK = 1.2F;

    @Override
    public int fewestLevel() {
        return StrangerFight.LEVEL;
    }

    @Override
    public int mostLevel() {
        return StrangerFight.LEVEL;
    }

    /** (Its HEART is a number of its own: what an OMORI of its level would need if its basic hits got to it whole.) */
    @Override
    public float hits() {
        return StrangerConfig.HEART_DEFAULT / OmoriFoe.omoriHit(OmoriStats.defaultsForLevel(StrangerFight.LEVEL));
    }

    @Override
    public float share() {
        return StrangerFight.SHEARS * ATTACK;
    }

    @Override
    public float minecraftDamage() {
        return share() * 20;
    }

    /** (Nothing: what comes after it is the story's.) */
    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{0, 0};
    }
}
