package com.omori.omorimod.followup;

import java.util.ArrayList;
import java.util.List;

/**
 * FRENZY's marks (the user's: "sera estilo guitar hero empezara con un carril con el golpe inicial siedo clickeada la
 * marca con el primer click que activa la animacion, la velocidad de los cortes empezara siendo rapida pero ira
 * acelerando y complicandose mucho ... empezara con el carril del click que tambien funcionara con la tecla a pero
 * despues ... saldran los carriles de la tecla s d y finalmente f ... la animacion total durara como 15 segundos ...
 * aparecera al final todas las teclas haciendo una barra que requiere presionarlas todas al mismo tiempo"): which cut
 * comes when, and on which of its four lanes (the click and A; S; D; F), for the fifteen seconds OMORI drives its target
 * on before it.
 * <p>
 * The same marks every time, here and on its client (made once, from numbers of its own: nothing left to chance between
 * the two): the first at its very beginning, the hit that sets it off (its own: {@link #FREE}); then one every
 * {@link #SLOWEST} ticks at first and every {@link #FASTEST} by its end; its second lane from {@link #LANE_FROM}[1]
 * ticks on, its third and fourth after; now and then, late on, two at once; and {@link #CHORD_AFTER} ticks after its
 * last, all four at once ({@link #chord}).
 * <p>
 * {@link Judge} is the count itself, as a client keeps it for its own player (as {@link StrikeTiming} for FINAL STRIKE,
 * a lane at a time): a key pressed within {@link #WINDOW} ticks of its lane's next mark (half the way to that lane's
 * marks before and after it where they come faster) is that mark hit; pressed for a mark that is on its bar and not due
 * yet ({@link #AHEAD}), that mark is missed, come what may (so every key hammered gets nowhere); not pressed by the end
 * of its window: missed. A key pressed again for a mark judged already (once more for the one it was too soon for, twice
 * for one hit) is nothing: one slip costs one mark, not the ones after it. A mark hit is a cut, which never fails; a mark
 * missed is no cut at all ("fallar las teclas aqui hara que salgan misses completos"), and a tenth of them missed, or its
 * last ones, ends it ({@link #mostMissed}).
 */
public final class FrenzyChart {

    public static final int LANES = 4;
    /** How long its marks go on for (ticks), and how long after the last of them all four come at once. */
    public static final int TICKS = 300, CHORD_AFTER = 16;
    /** A lane's value for the mark that is all of them at once. */
    public static final int ALL = -1;
    /** How long either side of a mark a key is that mark's (ticks). */
    public static final float WINDOW = 2F;
    /**
     * How long before a mark it is on its player's lane (ticks: client/FrenzyBar's, from its top down to its socket): a key
     * pressed for a mark that is on it and not yet due is that mark missed; for one not on it yet, nothing.
     */
    public static final float AHEAD = 20F;
    /** The last mark, all of them at once: only a key this soon before its time is too soon for it (ticks: one a little before that, a slip at the marks before it, is not). */
    public static final float CHORD_SOON = 5F;
    /** How many of its first marks need no key (the hit that sets it off). */
    public static final int FREE = 1;
    /** Between one mark and the next (ticks): at first, at the last. */
    public static final float SLOWEST = 6.5F, FASTEST = 3F;
    /** From when each lane has marks (ticks). */
    public static final int[] LANE_FROM = {0, 70, 130, 190};
    /** From when two marks may come at once (ticks), and how often they do then (of 100). */
    private static final int DOUBLES_FROM = 200, DOUBLES = 16;
    /** A mark: when (ticks since it began), on which lane ({@link #ALL}: every one of them). */
    public record Mark(float at, int lane) {
    }

    private static final List<Mark> MARKS = make();

    private FrenzyChart() {
    }

    private static List<Mark> make() {
        List<Mark> marks = new ArrayList<>();
        // (A count of its own: the same numbers every time, everywhere.)
        long seed = 0x4F4D4F5249L;
        float t = 0;
        int last = 0, run = 0, had = 1;
        marks.add(new Mark(0, 0));
        while (true) {
            float through = Math.min(1, t / TICKS);
            t += SLOWEST + (FASTEST - SLOWEST) * (float) Math.pow(through, 0.9);
            if (t > TICKS) {
                break;
            }
            int lanes = 1;
            while (lanes < LANES && t >= LANE_FROM[lanes]) {
                lanes++;
            }
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            int lane = (int) ((seed >>> 33) % lanes);
            if (lanes > had) {
                // (A lane's first mark is the first there is once it has come: its bar is not there for nothing.)
                lane = had++;
            } else if (lanes > 1 && lane == last && ++run >= 2) {
                // (No more than two running on a lane once there is another to go to: its fingers take turns.)
                lane = (lane + 1 + (int) ((seed >>> 20) % (lanes - 1))) % lanes;
            }
            run = lane == last ? run : 0;
            last = lane;
            marks.add(new Mark(t, lane));
            seed = seed * 6364136223846793005L + 1442695040888963407L;
            if (t >= DOUBLES_FROM && lanes > 1 && (seed >>> 33) % 100 < DOUBLES) {
                marks.add(new Mark(t, (lane + 1 + (int) ((seed >>> 12) % (lanes - 1))) % lanes));
            }
        }
        marks.add(new Mark(marks.get(marks.size() - 1).at + CHORD_AFTER, ALL));
        return List.copyOf(marks);
    }

    /** Its marks, in the order they come (two at once: one after the other). */
    public static List<Mark> marks() {
        return MARKS;
    }

    public static int count() {
        return MARKS.size();
    }

    /** Which of its marks is the last, all four at once. */
    public static int chord() {
        return MARKS.size() - 1;
    }

    /** When it is all over if it is kept up to the end (ticks): its last mark's window gone by. */
    public static float ends() {
        return MARKS.get(chord()).at + WINDOW;
    }

    /** How many of its marks missed end it (the user's: "si el jugador falla un 10% de todas las marcas"). */
    public static int mostMissed() {
        return (int) Math.ceil(count() * 0.1);
    }

    /** How many lanes there are by then (ticks): those that have had a mark, or have one coming within {@code ahead}. */
    public static int lanes(float at, float ahead) {
        int lanes = 1;
        while (lanes < LANES && at + ahead >= LANE_FROM[lanes]) {
            lanes++;
        }
        return lanes;
    }

    /** How long before that mark a key of its lane is already its own (ticks), and how long after. */
    public static float before(int index) {
        Mark mark = MARKS.get(index);
        for (int i = index - 1; i >= 0; i--) {
            if (MARKS.get(i).lane == mark.lane || mark.lane == ALL || MARKS.get(i).lane == ALL) {
                return Math.min(WINDOW, (mark.at - MARKS.get(i).at) / 2);
            }
        }
        return WINDOW;
    }

    public static float after(int index) {
        Mark mark = MARKS.get(index);
        for (int i = index + 1; i < MARKS.size(); i++) {
            if (MARKS.get(i).lane == mark.lane || mark.lane == ALL || MARKS.get(i).lane == ALL) {
                return Math.min(WINDOW, (MARKS.get(i).at - mark.at) / 2);
            }
        }
        return WINDOW;
    }

    /**
     * The server's side: how long after a mark's own tick it waits for word of it before it takes it for missed (ticks:
     * its window, and a little for the word to come; {@code ping}: its player's, in ms).
     */
    public static int waits(int index, int ping) {
        return (int) Math.ceil(after(index)) + 3 + Math.min(6, Math.max(0, ping + 49) / 50);
    }

    /** A mark as a client has it so far: not come to; hit; missed by a key too soon; missed by none. */
    public static final int PENDING = 0, HIT = 1, EARLY = 2, LATE = 3;

    /**
     * The count as a client keeps it for its own player (times in ticks since its FRENZY's drive began there, to the
     * fraction): nothing of the game in it.
     */
    public static final class Judge {
        private static final float SAME_PRESS = 0.6F;
        private final int[] verdicts = new int[MARKS.size()];
        private final float[] judged = new float[MARKS.size()];
        /** The first mark not gone by yet; when each lane's key was last pressed, and since when each is held for the last mark. */
        private int passed = FREE;
        private final float[] pressed = new float[LANES], chordAt = new float[LANES];
        private int missed;

        public Judge() {
            for (int i = 0; i < Math.min(FREE, verdicts.length); i++) {
                verdicts[i] = HIT;
            }
            java.util.Arrays.fill(pressed, Float.NEGATIVE_INFINITY);
            java.util.Arrays.fill(chordAt, Float.NEGATIVE_INFINITY);
        }

        public int verdict(int index) {
            return verdicts[index];
        }

        /** When that mark was judged (ticks). */
        public float judged(int index) {
            return judged[index];
        }

        public int missed() {
            return missed;
        }

        /** Whether it has come to nothing: too many of its marks missed, or its last. */
        public boolean failed() {
            return missed >= mostMissed() || verdicts[chord()] > HIT;
        }

        /** Whether it was kept up to the end: its last mark hit. */
        public boolean done() {
            return verdicts[chord()] == HIT;
        }

        private void judge(int index, int verdict, float now) {
            verdicts[index] = verdict;
            judged[index] = now;
            missed += verdict > HIT ? 1 : 0;
        }

        /**
         * Time gone by: the marks whose window is over with no key are missed. The first of them, or -1 (none): they are
         * all the pending ones from that one to before {@link #passedTo}.
         */
        public int pass(float now) {
            int first = -1;
            while (passed < MARKS.size() && now > MARKS.get(passed).at + after(passed)) {
                if (verdicts[passed] == PENDING) {
                    judge(passed, LATE, MARKS.get(passed).at + after(passed));
                    first = first < 0 ? passed : first;
                }
                passed++;
            }
            return first;
        }

        /** The first mark whose window is not over yet (see {@link #pass}). */
        public int passedTo() {
            return passed;
        }

        /**
         * That lane's key pressed now (after {@link #pass}): its lane's next mark, hit if it is within its window, missed if
         * it is before it. Which mark that was, or -1: nobody's (none left on that lane, or the same press as the last).
         * The last mark, all of them at once: hit once every lane's key has been pressed within its window (-1 until then).
         */
        public int press(int lane, float now) {
            if (lane < 0 || lane >= LANES || now - pressed[lane] < SAME_PRESS) {
                return -1;
            }
            pressed[lane] = now;
            // Its lane's first mark still to be judged: due now (hit), or still to come.
            int next = -1;
            for (int i = passed; i < MARKS.size() && next < 0; i++) {
                Mark mark = MARKS.get(i);
                next = verdicts[i] == PENDING && (mark.lane == lane || mark.lane == ALL) ? i : -1;
            }
            if (next >= 0 && now >= MARKS.get(next).at - before(next)) {
                Mark mark = MARKS.get(next);
                if (mark.lane == ALL) {
                    chordAt[lane] = now;
                    for (float at : chordAt) {
                        if (at < mark.at - before(next)) {
                            return -1;
                        }
                    }
                }
                judge(next, HIT, now);
                return next;
            }
            // A key for a mark judged already (pressed again for the one it was too soon for; twice for one hit): nothing
            // more comes of it.
            for (int i = passed; i < MARKS.size() && MARKS.get(i).at - WINDOW <= now; i++) {
                Mark mark = MARKS.get(i);
                if (verdicts[i] != PENDING && (mark.lane == lane || mark.lane == ALL) && now >= mark.at - before(i) && now <= mark.at + after(i)) {
                    return -1;
                }
            }
            if (next < 0) {
                return -1;
            }
            // Too soon for it. (Not on its bar yet: a key for nothing, and nothing lost. The last of them: only a key right
            // before its time is too soon for it.)
            Mark mark = MARKS.get(next);
            if (mark.at - now > AHEAD || mark.lane == ALL && mark.at - before(next) - now > CHORD_SOON) {
                return -1;
            }
            judge(next, EARLY, now);
            return next;
        }

        /** Whether that lane's key pressed now would be a mark hit (its bar shows it: its key lit). */
        public boolean open(int lane, float now) {
            for (int i = passed; i < MARKS.size(); i++) {
                Mark mark = MARKS.get(i);
                if (verdicts[i] == PENDING && (mark.lane == lane || mark.lane == ALL)) {
                    return now >= mark.at - before(i) && now <= mark.at + after(i);
                }
            }
            return false;
        }

        /** Whether that lane's key has been pressed for the last mark, all of them at once (within its window). */
        public boolean chordPressed(int lane) {
            return lane >= 0 && lane < LANES && chordAt[lane] >= MARKS.get(chord()).at - before(chord());
        }
    }
}
