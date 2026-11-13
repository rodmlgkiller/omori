package com.omori.omorimod.followup;

/**
 * FINAL STRIKE as a follow-up, timed by its player (the user's: "mientras dure habra una barra central ... en la que
 * vendran deslizandose de izquierda a derecha marcas en el que el jugador debera timear los clicks cuando estas pasen por
 * el centro para acertar cada corte de la habilidad"): a mark for each of its cuts comes along a bar (client/StrikeBar)
 * and is in its middle as that cut falls; its player's attack click as it is there is that cut timed.
 * <ul>
 * <li>A click within a cut's window ({@link #WINDOW} ticks either side of it; where its cuts come faster than that, half
 * the way to the cut before it and to the one after it): timed ({@link #HIT}).</li>
 * <li>A click before the next cut's window: that cut is mistimed, come what may ({@link #EARLY}: "si se hace click antes
 * de tiempo el proximo corte fallara").</li>
 * <li>No click by the end of its window: mistimed ({@link #LATE}).</li>
 * </ul>
 * A timed cut deals a quarter more than it did ({@link #TIMED}: "para compensar el riesgo cada corte del follow up hara
 * un 25% mas daño"); a mistimed one a fifth of what it did, is never critical and its damage is shown in grey
 * ({@link #MISTIMED}; skill/OmoriDamageTypes.SKILL_MISTIMED, popup/Popup.HP_WEAK).
 * <p>
 * Its first cut falls a tenth of a second after the knife hit that sets it all off, before anyone could click again: it
 * is that hit's own, timed ({@link #FREE}); and no click counts until it has fallen ({@link #opens}: whoever was hitting
 * away as it began is not made to pay for it).
 * <p>
 * This is the count itself, as a client keeps it for its own player (times in ticks since its FINAL STRIKE began there,
 * to the fraction): nothing of the game in it. What it comes to is told to the server cut by cut
 * (network/StrikeTimingPayload), which deals each as it was timed (followup/FollowUps).
 */
public final class StrikeTiming {

    /** A cut: not come to yet; timed; mistimed by a click too soon; mistimed by none. */
    public static final int PENDING = 0, HIT = 1, EARLY = 2, LATE = 3;
    /** How long either side of a cut a click is that cut's (ticks). */
    public static final float WINDOW = 2.5F;
    /** How many of its first cuts need no click. */
    public static final int FREE = 1;
    /** What a timed cut and a mistimed one deal, of what a cut dealt before any of this. */
    public static final float TIMED = 1.25F, MISTIMED = 0.2F;
    /** Clicks this soon after another are the same click (ticks: a worn mouse's double one). */
    private static final float SAME_CLICK = 0.8F;
    /** How long after its last free cut clicks begin to count (ticks). */
    private static final float OPENS_AFTER = 2;

    private final int[] cuts;
    private final int[] verdicts;
    /** When each was judged, and (a timed one) how far off it its click was (ticks; before it: less than nothing). */
    private final float[] judged, off;
    private int next = FREE;
    private float lastClick = Float.NEGATIVE_INFINITY;

    /** {@code cuts}: when each cut falls (ticks after it begins), in turn. */
    public StrikeTiming(int[] cuts) {
        this.cuts = cuts.clone();
        verdicts = new int[cuts.length];
        judged = new float[cuts.length];
        off = new float[cuts.length];
        for (int i = 0; i < Math.min(FREE, cuts.length); i++) {
            verdicts[i] = HIT;
            judged[i] = cuts[i];
        }
    }

    /** How long before that cut a click is already its own (ticks). */
    public static float before(int[] cuts, int cut) {
        return cut <= 0 ? WINDOW : Math.min(WINDOW, (cuts[cut] - cuts[cut - 1]) / 2F);
    }

    /** How long after that cut a click is still its own (ticks). */
    public static float after(int[] cuts, int cut) {
        return cut >= cuts.length - 1 ? WINDOW : Math.min(WINDOW, (cuts[cut + 1] - cuts[cut]) / 2F);
    }

    /** When clicks begin to count (ticks after it begins). */
    public static float opens(int[] cuts) {
        return FREE <= 0 || cuts.length == 0 ? 0 : cuts[Math.min(FREE, cuts.length) - 1] + OPENS_AFTER;
    }

    /**
     * The server's side: how long after a cut's own tick it waits for word of how it was timed before it takes it for
     * mistimed (ticks: its window, and a little for the word to come; {@code ping}: its player's, in ms).
     */
    public static int waits(int[] cuts, int cut, int ping) {
        return (int) Math.ceil(after(cuts, cut)) + 3 + Math.min(6, Math.max(0, ping + 49) / 50);
    }

    public int count() {
        return cuts.length;
    }

    public int cut(int index) {
        return cuts[index];
    }

    public int verdict(int index) {
        return verdicts[index];
    }

    /** When that cut was judged (ticks; a free one: as it falls). */
    public float judged(int index) {
        return judged[index];
    }

    /** A timed cut: how far off it its click was (ticks). */
    public float off(int index) {
        return off[index];
    }

    /** The next cut to be judged (as many as there are: none left). */
    public int next() {
        return next;
    }

    /** Whether a click now would be the next cut's, timed. */
    public boolean open(float now) {
        return next < cuts.length && now >= opens(cuts) && now >= cuts[next] - before(cuts, next) && now <= cuts[next] + after(cuts, next);
    }

    /**
     * Time gone by: the cuts whose window is over with no click are mistimed ({@link #LATE}). The first of them, or -1
     * (none); they are all of them from that one to before {@link #next}.
     */
    public int pass(float now) {
        int first = -1;
        while (next < cuts.length && now > cuts[next] + after(cuts, next)) {
            verdicts[next] = LATE;
            judged[next] = cuts[next] + after(cuts, next);
            if (first < 0) {
                first = next;
            }
            next++;
        }
        return first;
    }

    /**
     * A click now (after {@link #pass}): the next cut's, timed if it is within its window ({@link #HIT}), mistimed if it
     * is before it ({@link #EARLY}). Which cut that was, or -1: nobody's (none left, too soon after it began, or the same
     * click as the last).
     */
    public int click(float now) {
        if (next >= cuts.length || now < opens(cuts) || now - lastClick < SAME_CLICK) {
            return -1;
        }
        lastClick = now;
        int cut = next++;
        verdicts[cut] = now >= cuts[cut] - before(cuts, cut) ? HIT : EARLY;
        judged[cut] = now;
        off[cut] = now - cuts[cut];
        return cut;
    }

    /** How many of its cuts have been timed so far, the free ones too. */
    public int hits() {
        int hits = 0;
        for (int verdict : verdicts) {
            hits += verdict == HIT ? 1 : 0;
        }
        return hits;
    }
}
