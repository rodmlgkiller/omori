package com.omori.omorimod.exp;

/** OMORI's level table: EXP needed from each level to the next, levels 1 to 50. */
public final class OmoriLevels {

    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 50;

    /** TO_NEXT[level - 1] = EXP to go from {@code level} to {@code level + 1}. */
    private static final int[] TO_NEXT = {
            50, 110, 199, 319, 467, 644, 850, 1083, 1343, 1630,
            1943, 2281, 2643, 3029, 3436, 3865, 4314, 4783, 5271, 5774,
            6295, 6830, 7380, 7941, 8515, 9098, 9693, 10293, 10903, 11517,
            12138, 12762, 13389, 14018, 14649, 15280, 15911, 16539, 17166, 17791,
            18411, 19027, 19638, 20245, 20844, 21437, 22023, 22603, 23173
    };

    /** TOTAL[level - 1] = total EXP at which {@code level} is reached (level 1 = 0, level 50 = 469543). */
    private static final int[] TOTAL = new int[MAX_LEVEL];

    static {
        for (int level = 2; level <= MAX_LEVEL; level++) {
            TOTAL[level - 1] = TOTAL[level - 2] + TO_NEXT[level - 2];
        }
    }

    private OmoriLevels() {
    }

    /** Total EXP needed to reach {@code level}. */
    public static int totalFor(int level) {
        return TOTAL[clampLevel(level) - 1];
    }

    /** EXP from {@code level} to the next one; 0 at the max level. */
    public static int toNext(int level) {
        return level >= MAX_LEVEL ? 0 : TO_NEXT[clampLevel(level) - 1];
    }

    public static int levelFor(int totalExp) {
        int level = MIN_LEVEL;
        while (level < MAX_LEVEL && totalExp >= TOTAL[level]) {
            level++;
        }
        return level;
    }

    /** How full the bar is inside the current level, 0 to 1 (always 1 at the max level). */
    public static float progress(int totalExp) {
        int level = levelFor(totalExp);
        if (level >= MAX_LEVEL) {
            return 1;
        }
        return (float) (totalExp - totalFor(level)) / toNext(level);
    }

    public static int maxTotal() {
        return TOTAL[MAX_LEVEL - 1];
    }

    private static int clampLevel(int level) {
        return Math.clamp(level, MIN_LEVEL, MAX_LEVEL);
    }
}
