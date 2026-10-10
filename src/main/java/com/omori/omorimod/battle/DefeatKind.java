package com.omori.omorimod.battle;

/** Which way an OMORI is being taken (OmoriDefeat; DefeatPayload; client/DefeatClient). */
public enum DefeatKind {
    /** Defeated on the ground: on its knees, its WHITE DOOR, the red hands drag it in. */
    GROUND,
    /** Falling into the void: into its door lying under it. */
    FALL,
    /** Defeated in WHITE SPACE itself: on one knee, then up again where it is. */
    STAND,
    /** STAB from its menu: it stabs itself and falls; then WHITE SPACE (RISE). */
    STAB,
    /** After its STAB, in WHITE SPACE: the dark lifts, it gets up off the floor. */
    RISE
}
