package com.omori.omorimod.stranger;

import com.omori.omorimod.classes.OmoriUnmask;

/**
 * The clock of what follows the light of STRANGER's last stand (the user, 2026-12-31, whole in docs/REVISION.md): ticks of
 * its cutscene (stranger/StrangerLastStand: since it began), the same for the server (what happens) and for every client
 * (what is seen: client/LastStandClient, client/stranger/LastSceneRenderer), so that neither needs telling by the other.
 *
 * <p>Seven seconds from the light ("haz esta secuencia desde que se abre la luz que dure 7 segundos"): on their knees,
 * hurt again and again and never under half a heart, the screen darker and darker to 60 %; onto all fours as they begin to
 * flicker between OMORI and themselves; one of BLACK SPACE's RED HANDS in the air behind an OMORI, its touch on their back
 * as they are OMORI, and they are themselves for good; flat on the floor, their head tilted, still looking at STRANGER.
 * A few seconds of nothing ({@link #PAUSE}).
 * Then STRANGER's eleven lines; from the fourth, a door of BLACK SPACE behind it and OMORI's shell out of it, to its side,
 * its knife raised; black; four numbers; the RED HANDS, and what they do with STRANGER ({@link #dragged}); steps; and
 * OMORI again, who sees the last of it: a leg, out of a door that is closing ({@link #legOut}).
 */
public final class LastScene {

    /** Ticks from the light to them flat on the floor, all that is done to them over: seven seconds. */
    public static final int SEVEN = 140;
    /**
     * Onto all fours (as they begin to flicker); the RED HAND is there behind an OMORI, and floats to them; it touches
     * their back, OMORI for the last time, and they are their own for good; they sink flat; lying.
     */
    public static final int FOURS = StrangerLastStand.FLICKER, HAND = FOURS + 34, TOUCH = FOURS + OmoriUnmask.SETTLED, SINKS = TOUCH + 6,
            LAIN = SINKS + 16;
    /** The hand, on their back since {@link #TOUCH}, is gone: at once, as it came. */
    public static final int HAND_GONE = TOUCH + 8;
    /** The seven seconds over: what was thrown about and broken up comes to rest. */
    public static final int OVER = StrangerLastStand.LIGHT + SEVEN;
    /**
     * They lie there and nothing is said, their HUD still and nothing over it (the user, 2026-12-31: "una pausa de unos
     * segundos despues de que el jugador este en el suelo antes del dialogo de stranger para que de esta manera el jugador
     * pueda ver su barra de vida y corazones").
     */
    public static final int PAUSE = 70;
    /** STRANGER's first line. */
    public static final int SPEAKS = OVER + PAUSE;

    /**
     * The ticks at which what is done to them takes of their HEART ("el jugador recibira grandes cantidades de daño"),
     * and how much of all of it each time; the one at the hand's touch the most.
     */
    public static final int[] HURTS = {61, 70, 78, 87, 95, 104, 113, 121, 130, 138, 147, 156, 164, TOUCH, 181, 190};
    public static final float HURT_LEAST = 0.18F, HURT_MOST = 0.32F, HURT_TOUCH = 0.5F;
    /** What is left them, whatever is taken ("no lo podran bajar por debajo de 1 de vida/ medio corazon"). */
    public static final float LEFT = 1;
    /** How dark the screen gets under their HUD ("hasta llegar a un 60%"). */
    public static final float DARK = 0.6F;

    /** One of STRANGER's lines: when it begins, how long its letters take, how long it is up, how many of its last letters come slowly and how slowly. */
    public record Line(int from, int types, int lasts, int slow, int slowTicks) {
        public int until() {
            return from + lasts;
        }
    }

    /** Its eleven lines (lang: headspace.omori.story.stranger.last.1 to .11), one after the other. */
    public static final Line[] LINES = lines(new int[][]{
            // "It doesn't matter how much you try to bury it"
            {45, 77, 0, 0},
            // "The truth was bound to find you one way or another"
            {50, 82, 0, 0},
            // "And this time you have nowhere to hide from it S-": cut short
            {49, 63, 0, 0},
            // "What, who are you?"
            {18, 52, 0, 0},
            // "And where is Sunny?...": "mas lento el dialogo en los puntos del final"
            {49, 79, 3, 10},
            // "This doesn't make any sense, I got rid of that wretched shell"
            {61, 93, 0, 0},
            // "Were you controlling it all this time?"
            {38, 70, 0, 0},
            // "It doesn't matter, now that it's gone he won't go far without it"
            {65, 97, 0, 0},
            // "..."
            {36, 58, 3, 12},
            // "Luckily for me it looks like you are too beaten up to do any more harm"
            {71, 103, 0, 0},
            // "What? You don't have anything to say?"
            {37, 61, 0, 0}});

    private static Line[] lines(int[][] of) {
        Line[] lines = new Line[of.length];
        int from = SPEAKS;
        for (int i = 0; i < of.length; i++) {
            lines[i] = new Line(from, of[i][0], of[i][1], of[i][2], of[i][3]);
            from += of[i][1];
        }
        return lines;
    }

    /** The line up at that tick (-1: none). */
    public static int line(float t) {
        for (int i = 0; i < LINES.length; i++) {
            if (t >= LINES[i].from && t < LINES[i].until()) {
                return i;
            }
        }
        return -1;
    }

    /** How many of a line's {@code length} letters are written {@code since} ticks into it. */
    public static int typed(Line line, int length, float since) {
        if (since <= 0 || length <= 0) {
            return 0;
        }
        int slow = Math.min(line.slow, length), quick = length - slow;
        float quickTicks = line.types - slow * line.slowTicks;
        if (quick > 0 && since < quickTicks) {
            return Math.min(quick, (int) (since * quick / Math.max(1, quickTicks)) + 1);
        }
        if (slow <= 0) {
            return length;
        }
        // (The slow ones: each as its own time ends; with nothing before them, the first at once.)
        float into = since - (quick > 0 ? quickTicks : -line.slowTicks + 2);
        return Math.min(length, quick + Math.max(0, (int) (into / line.slowTicks)));
    }

    /** The fourth line: the door shows as it begins. */
    public static final int DOOR = LINES[3].from;
    /**
     * From then: it begins to open, that many times slower than such a door does ("se abre mas lentamente"); OMORI's shell
     * is in its doorway, a hand on it; it begins to walk; and the door shuts behind it.
     */
    public static final int DOOR_OPENS = DOOR + 20, DOOR_SLOW = 3, SHELL = DOOR + 56, WALKS = DOOR + 102, DOOR_SHUTS = DOOR + 190;
    /** Its paces to STRANGER's side ("lentamente paso a paso"): how many, the ticks of each, and those of it in which a foot moves. */
    public static final int PACES = 14, PACE = 24, PACE_MOVES = 15;
    /** It is at STRANGER's side; its knife begins to rise, slowly. */
    public static final int ARRIVES = WALKS + PACES * PACE, RAISES = ARRIVES + 14;
    /** Black: STRANGER's last line over. */
    public static final int BLACK = LINES[LINES.length - 1].until();
    /** The four numbers over where STRANGER was, and when each comes. */
    public static final int[] STAB_DAMAGE = {280, 264, 291, 273}, STABS = {BLACK + 10, BLACK + 19, BLACK + 27, BLACK + 34};
    /** The RED HANDS are heard; STRANGER is theirs (out of its fight, its black on the floor). */
    public static final int HANDS = BLACK + 52, TAKEN = BLACK + 70;
    /**
     * They haul it off along the floor ("las manos rojas aparecen y lo llevan a una sala del blackspace", the user,
     * 2026-12-31), its black trailing behind it: from when; a door of BLACK SPACE at the end of that, there and opening.
     */
    public static final int DRAGS = TAKEN + 6, EXIT = TAKEN + 14, EXIT_OPENS = EXIT + 22;
    /** Ticks from one of their pulls to the next (about), and how much of that it moves. */
    private static final float PULL = 17, PULL_MOVES = 0.62F;
    /**
     * As the black lifts ("podra ver como al final de la trail de sangre de stranger en el suelo hay una puerta negra del
     * blackspace cerrandose con la pierna de stranger sobresaliendo siendo arrastrada a dentro de la puerta"): ticks from
     * then at which the door begins to swing shut and at which it is on the leg; at which the leg is pulled on, how long
     * a pull takes, and how much of it is out of the doorway before and after each (blocks; under 0: none); the door
     * shut on the last; how long it stands shut, and takes to be gone.
     */
    public static final int EXIT_SWINGS = 14, EXIT_RESTS = 34;
    public static final int[] LEG_PULLS = {36, 51, 66};
    public static final int LEG_PULL = 6, EXIT_SHUT = 73, EXIT_STANDS = 10, EXIT_FADES = 20;
    private static final float[] LEG_OUT = {0.72F, 0.55F, 0.32F, -0.2F};
    /** How much of its way in it makes without a jerk, dragged on and on between them. */
    private static final float LEG_CREEPS = 0.3F;
    /** The first of OMORI's steps towards whom it was, and the ticks between them (the user's own sounds: 1.44 s apart). */
    public static final int STEPS = BLACK + 88, STEP = 29;
    /** How long a stride takes, and how long before its step is heard it begins. */
    public static final int STRIDE = 11, STRIDE_BEFORE = 9;
    /** The fewest and the most steps, and the blocks one covers (as many as its way asks, within those). */
    public static final int STEPS_LEAST = 4, STEPS_MOST = 7;
    public static final double STRIDE_BLOCKS = 1.1;

    private LastScene() {
    }

    /** With that many steps: it is there (a sound); the black begins to lift; they begin to get up; they are free, all of it over. */
    public static int meets(int steps) {
        return STEPS + steps * STEP - 4;
    }

    public static int lifts(int steps) {
        return meets(steps) + 16;
    }

    /** STRANGER is through its door, all but a leg: a little before the black lifts. */
    public static int through(int steps) {
        return lifts(steps) - 12;
    }

    public static int rises(int steps) {
        return lifts(steps) + 8;
    }

    public static int ends(int steps) {
        return rises(steps) + RISING + 4;
    }

    /**
     * Ticks the black takes to lift; and they to get up off the floor: onto their hands and knees, onto their knees, where
     * they stay until that door has shut, and onto their feet.
     */
    public static final int LIFTING = 30, UP_FOURS = 14, UP_KNEES = UP_FOURS + 10, WATCHES = 48, UP_FEET = 20,
            RISING = UP_KNEES + WATCHES + UP_FEET;

    private static float clamp(float x, float least, float most) {
        return Math.max(least, Math.min(most, x));
    }

    private static float ease(float x) {
        x = clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** How far along its way from the door to STRANGER's side OMORI's shell is at that tick (0 to 1): a pace at a time. */
    public static float walked(float t) {
        float s = t - WALKS;
        if (s <= 0) {
            return 0;
        }
        if (s >= PACES * PACE) {
            return 1;
        }
        int pace = (int) (s / PACE);
        return (pace + ease((s - pace * PACE) / PACE_MOVES)) / PACES;
    }

    /** How far along the floor to its door STRANGER has been hauled (0 to 1): a pull at a time. */
    public static float dragged(float t, int steps) {
        float s = t - DRAGS, all = through(steps) - DRAGS;
        if (s <= 0) {
            return 0;
        }
        if (s >= all) {
            return 1;
        }
        int pulls = Math.max(3, Math.round(all / PULL)), pull = (int) (s * pulls / all);
        float each = all / pulls;
        return (pull + ease((s - pull * each) / (each * PULL_MOVES))) / pulls;
    }

    /** How much of its leg is out of its doorway (blocks; 0 or less: none), from when the rest of it is through. */
    public static float legOut(float t, int steps) {
        float s = t - lifts(steps), first = LEG_OUT[0], last = LEG_OUT[LEG_OUT.length - 1], out = first;
        if (s >= EXIT_SHUT) {
            return last;
        }
        for (int k = 0; k < LEG_PULLS.length; k++) {
            // (Yanked: fastest at once, then slower.)
            float left = 1 - clamp((s - LEG_PULLS[k]) / LEG_PULL, 0, 1);
            out += (LEG_OUT[k + 1] - LEG_OUT[k]) * (1 - left * left) * (1 - LEG_CREEPS);
        }
        return out + (last - first) * LEG_CREEPS * clamp((s - LEG_PULLS[0]) / (float) (EXIT_SHUT - LEG_PULLS[0]), 0, 1);
    }

    /** Ticks since the last of those pulls on its leg (-1: none yet). */
    public static float pulled(float t, int steps) {
        float since = -1;
        for (int at : LEG_PULLS) {
            float s = t - lifts(steps) - at;
            since = s >= 0 ? s : since;
        }
        return since;
    }

    /** How far along its way from STRANGER's side to whom it was (0 to 1), a stride to each step heard. */
    public static float neared(float t, int steps) {
        float done = 0;
        for (int k = 0; k < steps; k++) {
            done += ease((t - (STEPS + k * STEP - STRIDE_BEFORE)) / STRIDE);
        }
        return done / steps;
    }

    // ---------------------------------------------------------------- what is seen of it, by tick

    /** How dark the world is under their HUD (0 to 1): more and more to 60 %; black; and light again. */
    public static float dark(float t, int steps) {
        if (t < StrangerLastStand.LIGHT + 5) {
            return 0;
        }
        float lift = 1 - ease((t - lifts(steps)) / LIFTING);
        if (t >= BLACK) {
            return lift;
        }
        return DARK * clamp((t - StrangerLastStand.LIGHT - 5) / (OVER - StrangerLastStand.LIGHT - 5F), 0, 1);
    }

    /** Whether all is black then, their HUD too. */
    public static boolean black(float t, int steps) {
        return t >= BLACK && t < lifts(steps) + LIFTING;
    }

    /** How much of the black over everything there is (0 to 1): at once, and lifting slowly. */
    public static float blackness(float t, int steps) {
        return t < BLACK ? 0 : 1 - ease((t - lifts(steps)) / LIFTING);
    }

    /** How hard each thing of their HUD is thrown about (pixels of the GUI; 0: still). */
    public static float shake(float t) {
        if (t < StrangerLastStand.AFRAID || t >= OVER + 8) {
            return 0;
        }
        if (t < StrangerLastStand.SHAKES) {
            return 1.2F;
        }
        if (t < TOUCH) {
            return 1.6F + 3.6F * (t - StrangerLastStand.SHAKES) / (TOUCH - StrangerLastStand.SHAKES);
        }
        // (The touch: all of it at once, then less and less as they lie.)
        float after = t - TOUCH;
        return after < 6 ? 8 - 0.4F * after : 5.6F * (1 - clamp((after - 6) / (OVER + 8 - TOUCH - 6F), 0, 1));
    }

    /** How broken up what is seen is (0 to 1). */
    public static float glitch(float t) {
        if (t < StrangerLastStand.LIGHT + 3 || t >= OVER + 14) {
            return 0;
        }
        if (t < TOUCH) {
            return 0.18F + 0.62F * (t - StrangerLastStand.LIGHT - 3) / (TOUCH - StrangerLastStand.LIGHT - 3F);
        }
        float after = t - TOUCH;
        return after < 7 ? 1 : 0.8F * (1 - clamp((after - 7) / (OVER + 14 - TOUCH - 7F), 0, 1));
    }

    /** On their knees (0 to 1). */
    public static float knelt(float t) {
        return ease((t - StrangerLastStand.KNEEL) / 9F);
    }

    /** On all fours (0 to 1). */
    public static float onFours(float t) {
        return ease((t - FOURS) / 10F);
    }

    /** Flat on the floor (0 to 1). */
    public static float lain(float t) {
        return ease((t - SINKS) / (float) (LAIN - SINKS));
    }

    /** Up again (0 to 1), with that many steps. */
    public static float risen(float t, int steps) {
        return ease((t - rises(steps)) / (float) RISING);
    }

    /**
     * How far the RED HAND behind an OMORI has floated to their back (0: where it is as it appears, at {@link #HAND};
     * 1: on it, from {@link #TOUCH}). All that it does (the user, 2026-12-31: "no debe tener otra animacion que aparecer y
     * flotando tocar al personaje").
     */
    public static float handNear(float t) {
        return ease((t - HAND) / (float) (TOUCH - HAND));
    }

    /** The same of those round STRANGER as it is taken: there at {@link #HANDS}, on it a little before {@link #TAKEN}. */
    public static float handsNear(float t) {
        return ease((t - HANDS) / (float) (TAKEN - 4 - HANDS));
    }
}
