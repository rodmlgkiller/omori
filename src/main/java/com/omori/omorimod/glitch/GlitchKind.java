package com.omori.omorimod.glitch;

import com.omori.omorimod.emotion.Emotion;

/**
 * OMORI's enemies come out wrong: each a glitch, half of it OMORI's enemy, half a Minecraft mob, as big as each other.
 * In the order they come in OMORI (by the EXP they gave), one after another from OMORI's level 1 to 50:
 * <ol>
 *     <li>LOST SPROUT MOLE (the way to BASIL's, day 1) and a creeper;</li>
 *     <li>FOREST BUNNY (PINWHEEL FOREST) and a rabbit;</li>
 *     <li>DUST BUNNY (the OLD SHOE) and a slime;</li>
 *     <li>GINGERDEAD MAN and a husk;</li>
 *     <li>BUG BUNNY (PYREFLY FOREST) and a spider;</li>
 *     <li>POTTED PLANT (PYREFLY FOREST) and a bogged;</li>
 *     <li>GHOST BUNNY (LOST FOREST) and a vex;</li>
 *     <li>REVERSE MERMAID and a drowned;</li>
 *     <li>SQUIZZARD and a witch;</li>
 *     <li>WATERMELON MIMIC and a shulker;</li>
 *     <li>SHADY MOLE and a pillager;</li>
 *     <li>RABBIT? and an enderman.</li>
 * </ol>
 * And the DEEP WELL's (with the REVERSE MERMAIDS there), after them only so as not to change those before: FISH BUNNY and
 * a pufferfish, MUSSEL and a turtle, SHARK FIN and a dolphin, and SNALEY and a glow squid.
 * Each one an enemy for the OMORI it would meet: of an OMORI level (in its kind's range, as OMORI would be by then),
 * as tough and hitting as hard as that OMORI's stats (the configurable table) say ({@link GlitchMob#applyLevel}).
 * Beaten by an OMORI, besides what any foe gives, OMORI's EXP and CLAMS as its enemy gave them (by its emotion).
 */
public enum GlitchKind implements com.omori.omorimod.foe.FoeKind {
    //               id                       stage levels  hits  share  Minecraft's damage
    SPROUT_MOLE("glitch_sprout_mole", 1, 1, 4, 3, 0.35F, 2,
            // EXP, CLAMS: NEUTRAL, HAPPY, SAD, ANGRY (LOST SPROUT MOLE)
            new int[][]{{18, 2}, {18, 3}, {14, 1}, {27, 2}}),
    FOREST_BUNNY("glitch_forest_bunny", 2, 3, 7, 4, 0.08F, 4,
            new int[][]{{16, 4}, {16, 6}, {12, 3}, {24, 4}}),
    DUST_BUNNY("glitch_dust_bunny", 3, 5, 8, 4, 0.07F, 4,
            new int[][]{{36, 5}, {36, 8}, {27, 4}, {54, 5}}),
    GINGERDEAD_MAN("glitch_gingerdead_man", 4, 8, 11, 5, 0.09F, 3,
            new int[][]{{53, 12}, {53, 18}, {40, 9}, {80, 12}}),
    BUG_BUNNY("glitch_bug_bunny", 5, 11, 16, 6, 0.10F, 4,
            new int[][]{{202, 16}, {202, 24}, {152, 12}, {303, 16}}),
    POTTED_PLANT("glitch_potted_plant", 6, 15, 19, 6, 0.08F, 3,
            new int[][]{{274, 44}, {274, 66}, {206, 33}, {411, 44}}),
    GHOST_BUNNY("glitch_ghost_bunny", 7, 18, 25, 7, 0.12F, 5,
            new int[][]{{300, 0}, {300, 0}, {225, 0}, {450, 0}}),
    REVERSE_MERMAID("glitch_reverse_mermaid", 8, 24, 29, 7, 0.11F, 5,
            new int[][]{{707, 707}, {707, 707}, {707, 707}, {707, 707}}),
    SQUIZZARD("glitch_squizzard", 9, 28, 33, 7, 0.10F, 6,
            new int[][]{{1200, 250}, {1200, 375}, {900, 188}, {1800, 256}}),
    WATERMELON_MIMIC("glitch_watermelon_mimic", 10, 32, 38, 9, 0.09F, 4,
            new int[][]{{4000, 400}, {4000, 600}, {3000, 300}, {6000, 400}}),
    SHADY_MOLE("glitch_shady_mole", 11, 37, 43, 8, 0.11F, 6,
            new int[][]{{5000, 0}, {5000, 0}, {3750, 0}, {7500, 0}}),
    RABBIT("glitch_rabbit", 12, 42, 50, 10, 0.15F, 7,
            new int[][]{{5000, 500}, {5000, 750}, {3750, 375}, {7500, 500}}),
    // The DEEP WELL's (deepwell/DeepWellSpawner), met there with REVERSE MERMAIDS, of their levels (as in OMORI's DEEP WELL).
    FISH_BUNNY("glitch_fish_bunny", 8, 24, 28, 5, 0.09F, 3,
            new int[][]{{600, 100}, {600, 150}, {450, 75}, {900, 100}}),
    MUSSEL("glitch_mussel", 8, 25, 29, 9, 0.12F, 5,
            new int[][]{{1376, 400}, {1376, 600}, {1032, 300}, {2064, 400}}),
    SHARK_FIN("glitch_shark_fin", 9, 26, 31, 7, 0.11F, 6,
            new int[][]{{1400, 240}, {1400, 360}, {1050, 180}, {2100, 240}}),
    /** (OMORI's three fights with it gave nothing: here, a rare one, as much as two SHARK FINS.) */
    SNALEY("glitch_snaley", 9, 28, 33, 24, 0.16F, 8,
            new int[][]{{2800, 480}, {2800, 720}, {2100, 360}, {4200, 480}});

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

    /** (A dust slime's pieces, fewer: GlitchDustBunny#setSize.) */
    @Override
    public int orbs() {
        return 3 + 2 * stage;
    }

    /** {EXP, CLAMS} its OMORI enemy gave, beaten with that emotion (its family's: HAPPY, SAD, ANGRY, otherwise NEUTRAL). */
    @Override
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
