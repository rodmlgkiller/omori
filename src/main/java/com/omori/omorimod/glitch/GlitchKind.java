package com.omori.omorimod.glitch;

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
 */
public enum GlitchKind {
    SPROUT_MOLE("glitch_sprout_mole", 1),
    FOREST_BUNNY("glitch_forest_bunny", 2),
    DUST_BUNNY("glitch_dust_bunny", 3),
    BUG_BUNNY("glitch_bug_bunny", 4),
    GHOST_BUNNY("glitch_ghost_bunny", 5);

    public final String id;
    /** How far into OMORI it comes (1: first). */
    public final int stage;

    GlitchKind(String id, int stage) {
        this.id = id;
        this.stage = stage;
    }
}
