package com.omori.omorimod.spider;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/** What one of SPIDER's small ones is to the OMORI that meets it: of level 40, a hit or two of its, one of very many. */
public enum SmallSpiderKind implements FoeKind {
    ONE;

    public static final int LEVEL = 40;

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
        return 1.3F;
    }

    @Override
    public float share() {
        return 0.045F;
    }

    @Override
    public float minecraftDamage() {
        return 1.5F;
    }

    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{30, 5};
    }
}
