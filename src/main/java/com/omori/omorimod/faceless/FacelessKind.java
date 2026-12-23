package com.omori.omorimod.faceless;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * What one of MEAT ROOM's faceless ones is to the OMORI that meets it: of level 35 whatever its level who comes, three of
 * that OMORI's hits each (many at once, and always more of them), 7 % of its HEART a hit. By itself it gives nothing: what
 * they give comes with the BLACK KEY (MeatRoom), so that standing there beating them for ever is worth nothing.
 */
public enum FacelessKind implements FoeKind {
    ONE;

    public static final int LEVEL = 35;
    /** What the room gives each OMORI with its key: half a fear's. */
    public static final int EXP = 5000, CLAMS = 500;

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
        return 3;
    }

    @Override
    public float share() {
        return 0.07F;
    }

    @Override
    public float minecraftDamage() {
        return 3;
    }

    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{0, 0};
    }
}
