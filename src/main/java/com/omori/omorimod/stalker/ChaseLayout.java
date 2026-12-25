package com.omori.omorimod.stalker;

/**
 * SOMETHING's corridor (dimension omori:something_chase), shared by both sides: OMORI's PHOTO FRAME (map 213, past the
 * CATTAIL barn's picture), its 3 tiles across as 6 blocks, covered. The portrait's wall at z 0, the way on to +z. Each
 * chase has its own, so far apart in x.
 */
public final class ChaseLayout {

    /** Blocks across, high (floor to ceiling). */
    public static final int WIDTH = 6, HEIGHT = 7;

    /** How long the corridor of a chase of so many ticks is built. */
    public static int length(int chaseTicks) {
        return chaseTicks * 2 / 5 + 80;
    }
    /** The top of its floor (the floor's blocks are under it). */
    public static final int FLOOR = 64;
    /** Each chase's corridor this far from the next. */
    public static final int APART = 64;
    /** Where OMORI comes in (z), and where SOMETHING takes shape behind it. */
    public static final double START_Z = 7.5, FORMS_Z = 2.2;

    /** The middle of corridor {@code instance} (x). */
    public static double middle(int originX) {
        return originX + WIDTH / 2.0;
    }

    // ---------------------------------------------------------------- the intro, in ticks

    /** Fade in; SOMETHING heard, OMORI turns back to it; it takes shape; RUN!; OMORI turns forward; the chase. */
    public static final int TURNS_BACK = 14, FORMS = 20, FORMED = 44, SAYS_RUN = 48, TURNS_ON = 58, RUNS = 70;
    public static final int TURN_TICKS = 8;

    // ---------------------------------------------------------------- the chase

    /** Blocks a tick OMORI runs; how much of it is left while it stumbles, and for how long. */
    public static final double RUN = 0.375, STUMBLING = 0.45;
    public static final int STUMBLE_TICKS = 18;
    /** How long SOMETHING's surges last (ticks). */
    public static final int LUNGE_TICKS = 16;
    /** SOMETHING this near (behind OMORI, blocks): caught. */
    public static final double CATCHES = 1.4;

    /**
     * An obstacle across the corridor: a low fallen wall (jumped), a hole (jumped), walls in two lanes, hands in two, and
     * an arm unseen till OMORI is all but on it, then bursting out of a wall, the floor or the ceiling.
     */
    public static final int BAR = 0, PIT = 1, WALLS = 2, HANDS = 3, ARM = 4;
    /** Where an arm bursts from; SWEEP: low across the whole corridor from a wall, to be jumped. */
    public static final int FROM_LEFT = 0, FROM_RIGHT = 1, FROM_FLOOR = 2, FROM_CEILING = 3, SWEEP = 4;
    /** An arm bursts when OMORI is this near (blocks); it is warned of this long (ticks) before it is out. */
    public static final double BURSTS_AT = 9;
    public static final int WARNS = 7;
    /**
     * The little scares on the way: the lights out and its eye, its face, the corridor turning over, the colours turned
     * inside out, the world stretching, arms that are not there. The first two alone with disorientingEffects off.
     */
    public static final int BLINK = 0, FACE = 1, FLIP = 2, INVERT = 3, WARP = 4, PHANTOM = 5, SCARES = 6;
    /** Its lanes: 3 of 2 blocks. */
    public static final int LANES = 3, LANE = 2;
    /** How deep along the corridor hands reach (blocks). */
    public static final int HANDS_DEEP = 2;

    private ChaseLayout() {
    }
}
