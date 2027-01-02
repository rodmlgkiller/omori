package com.omori.omorimod.foe.book;

/**
 * How what one of OMORI's enemies does goes by, its blow seen coming for longer or for less than it comes (FoeRules#warning): up
 * to its blow slower, or faster; from there on as ever. Every tick of what it does happens once and in its order all the same: what
 * is done "at tick 11" of it is done, however fast that goes by. The server counts them ({@link #steps}); the client, to draw it,
 * has how long it is since it began ({@link #age}).
 */
public final class Pace {

    private float over;

    /** It begins to do something. */
    public void begins() {
        over = 0;
    }

    /**
     * How many ticks of what it does go by in this one of the game's (1 if nothing is set; 0, 1, 2... if it is): {@code age} of
     * them have already; its blow is at {@code comes} (0: no blow), to be seen coming for {@code set} ticks.
     */
    public int steps(int age, int comes, int set) {
        if (comes == set || age >= comes) {
            return 1;
        }
        if (set <= 0) {
            return comes - age;
        }
        over += comes / (float) set;
        int whole = (int) (over + 1e-3F);
        over -= whole;
        // (Its blow is the last of this tick: what follows it is as it comes.)
        return Math.min(whole, comes - age);
    }

    /** How far into it one is so many ticks after it began. */
    public static float age(float ticks, int comes, int set) {
        return comes == set ? ticks : ticks >= set ? ticks - set + comes : ticks * comes / set;
    }
}
