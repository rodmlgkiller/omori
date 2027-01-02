package com.omori.omorimod.melon.boss;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * The melon that is a mimic (MelonMimic), WATERMELON's end (BLACK SPACE's seventh sequence), and each of its arms: for an OMORI
 * of level 42 (the user's: "estadisticas pensadas para un omori de nivel 42"), alone. A fear of about that level takes 37 of
 * that OMORI's hits and up; this one's body 40, open to them for seven seconds each time an arm is broken, an arm 8.
 */
public enum MelonKind implements FoeKind {
    BODY(40, 0.10F, 7), ARM(8, 0.15F, 9);

    public static final int LEVEL = 42;
    /** What it gives each OMORI that beat it. */
    public static final int EXP = 12000, CLAMS = 1200;

    private final float hits, share, minecraftDamage;

    MelonKind(float hits, float share, float minecraftDamage) {
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
    }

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

    /** (Given all at once when it goes: MelonFight.) */
    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{0, 0};
    }

    @Override
    public int orbs() {
        return this == BODY ? 60 : 0;
    }
}
