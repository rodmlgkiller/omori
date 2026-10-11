package com.omori.omorimod.glitch;

import com.omori.omorimod.emotion.Emotion;

/**
 * The Vast Forest's enemies come out wrong: each a glitch, half of it OMORI's enemy, half a Minecraft mob, as big as each
 * other. In the order they come in OMORI (its maps, see GlitchSpawner):
 * <ol>
 *     <li>LOST SPROUT MOLE (the way to BASIL's, day 1) and a creeper;</li>
 *     <li>FOREST BUNNY (PINWHEEL FOREST) and a rabbit;</li>
 *     <li>DUST BUNNY (the OLD SHOE) and a slime;</li>
 *     <li>BUG BUNNY (PYREFLY FOREST) and a spider;</li>
 *     <li>GHOST BUNNY (LOST FOREST) and a vex.</li>
 * </ol>
 * Each one an enemy for the OMORI it would meet there: of an OMORI level (in its kind's range, as OMORI would be by then),
 * as tough and hitting as hard as that OMORI's stats (the configurable table) say ({@link GlitchMob#applyLevel}).
 * Beaten by an OMORI, besides what any foe gives, OMORI's EXP and CLAMS as its enemy gave them (by its emotion).
 */
public enum GlitchKind {
    //            id                    stage levels  hits  share  Minecraft's damage
    SPROUT_MOLE("glitch_sprout_mole", 1, 1, 4, 3, 0.35F, 2,
            // EXP, CLAMS: NEUTRAL, HAPPY, SAD, ANGRY (LOST SPROUT MOLE)
            new int[][]{{18, 2}, {18, 3}, {14, 1}, {27, 2}}),
    FOREST_BUNNY("glitch_forest_bunny", 2, 3, 7, 4, 0.08F, 4,
            new int[][]{{16, 4}, {16, 6}, {12, 3}, {24, 4}}),
    DUST_BUNNY("glitch_dust_bunny", 3, 5, 8, 4, 0.07F, 4,
            new int[][]{{36, 5}, {36, 8}, {27, 4}, {54, 5}}),
    BUG_BUNNY("glitch_bug_bunny", 4, 11, 16, 6, 0.10F, 4,
            new int[][]{{202, 16}, {202, 24}, {152, 12}, {303, 16}}),
    GHOST_BUNNY("glitch_ghost_bunny", 5, 18, 25, 7, 0.12F, 5,
            new int[][]{{300, 0}, {300, 0}, {225, 0}, {450, 0}});

    /** PYREFLY FOREST's LOST SPROUT MOLES (OMORI's stronger ones): what one gives from this level up. */
    static final int STRONG_MOLE_LEVEL = 11;
    private static final int[][] STRONG_MOLE = {{210, 12}, {210, 18}, {158, 9}, {315, 12}};

    public final String id;
    /** How far into OMORI it comes (1: first). */
    public final int stage;
    /** The OMORI levels it is of (as OMORI would be where it comes). */
    public final int fewestLevel, mostLevel;
    /** How many hits of that OMORI's (with its SHINY KNIFE) it takes. */
    public final int hits;
    /** How much of that OMORI's HEART one of its hits takes, after OMORI's DEFENSE (the mole: its burst, right at it). */
    public final float share;
    /** Its hits on anyone but an OMORI: as its Minecraft mob's. */
    public final float minecraftDamage;
    private final int[][] gives;

    GlitchKind(String id, int stage, int fewestLevel, int mostLevel, int hits, float share, float minecraftDamage, int[][] gives) {
        this.id = id;
        this.stage = stage;
        this.fewestLevel = fewestLevel;
        this.mostLevel = mostLevel;
        this.hits = hits;
        this.share = share;
        this.minecraftDamage = minecraftDamage;
        this.gives = gives;
    }

    /** {EXP, CLAMS} its OMORI enemy gave, beaten with that emotion (its family's: HAPPY, SAD, ANGRY, otherwise NEUTRAL). */
    public int[] gives(Emotion emotion, int level) {
        int[][] table = this == SPROUT_MOLE && level >= STRONG_MOLE_LEVEL ? STRONG_MOLE : gives;
        return switch (emotion.family()) {
            case HAPPY -> table[1];
            case SAD -> table[2];
            case ANGRY -> table[3];
            default -> table[0];
        };
    }
}
