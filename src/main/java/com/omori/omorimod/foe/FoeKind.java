package com.omori.omorimod.foe;

import com.omori.omorimod.emotion.Emotion;

/** What one kind of OMORI's enemies is, for the OMORI that meets it (see OmoriFoe#applyLevel). */
public interface FoeKind {

    /** The OMORI levels it is of (as OMORI would be where it is met). */
    int fewestLevel();

    int mostLevel();

    /** How many hits of that OMORI's (with its SHINY KNIFE) it takes. */
    float hits();

    /** How much of that OMORI's HEART one of its hits takes, after OMORI's DEFENSE. */
    float share();

    /** Its hits on anyone but an OMORI. */
    float minecraftDamage();

    /** {EXP, CLAMS} it gave in OMORI, beaten with that emotion, at that level. */
    int[] gives(Emotion emotion, int level);

    /** The points of Minecraft's experience it leaves, beaten. */
    default int orbs() {
        return 0;
    }
}
