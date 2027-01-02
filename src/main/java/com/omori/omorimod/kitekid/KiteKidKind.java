package com.omori.omorimod.kitekid;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.foe.FoeKind;

/**
 * KITE KID, corrupted, at the edge of his island over PINWHEEL FOREST (map 100), and his kites: as strong as OMORI's
 * KITE KID (enemy 340: 750 HP, ATTACK 24, DEFENSE 15, SPEED 25; beaten, 1000 EXP and 350 CLAMS) and KID'S KITE
 * (enemy 344: 175 HP, ATTACK 26; troop 462, "Kite Kid (Summons)") were for the OMORI that would meet them.
 * <p>
 * Of OMORI levels 8 to 12: his ATTACK is a GINGERDEAD MAN's or a BUG BUNNY's (levels 8-16 here), and in the Vast Forest's
 * story OMORI only gets up to his island once its fear of heights is overcome (the ladder past the stump, after the
 * crops', the train's and the windmills' requests): by then the moles (1-4) and bunnies (3-7) of the open forest and the
 * EXP of the overworld (1:1) have it at about level 6 to 10. Fought by OMORI alone, as the fears are: 30 of that OMORI's
 * hits (a fear takes 36-48), his hits a fixed share of its HEART (each skill its own: KiteKidEntity), the most a
 * telegraphed one's. KID'S KITE a quarter of him as in OMORI (7 hits); the glitched kites he calls, 2. Beaten, he gives
 * what OMORI's KITE KID gave; his kites, being his, nothing.
 */
public enum KiteKidKind implements FoeKind {
    //            id                levels  hits  share  Minecraft's  EXP   CLAMS
    KITE_KID("kite_kid", 8, 12, 30, 0.12F, 6, 1000, 350),
    KIDS_KITE("kids_kite", 8, 12, 7, 0.10F, 4, 0, 0),
    GLITCHED_KITE("glitched_kite", 8, 12, 2, 0.06F, 3, 0, 0);

    public final String id;
    private final int fewestLevel, mostLevel;
    private final float hits, share, minecraftDamage;
    private final int exp, clams;

    KiteKidKind(String id, int fewestLevel, int mostLevel, float hits, float share, float minecraftDamage, int exp, int clams) {
        this.id = id;
        this.fewestLevel = fewestLevel;
        this.mostLevel = mostLevel;
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
        this.exp = exp;
        this.clams = clams;
    }

    @Override
    public int fewestLevel() {
        return fewestLevel;
    }

    @Override
    public int mostLevel() {
        return mostLevel;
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

    /** What OMORI's own gave (whatever the emotion: KITE KID's, 1000 EXP and 350 CLAMS). */
    @Override
    public int[] gives(Emotion emotion, int level) {
        return new int[]{exp, clams};
    }

    @Override
    public int orbs() {
        return this == KITE_KID ? 30 : 0;
    }
}
