/**
 * How much HEART an OMORI takes off its enemies on its way up its 50 levels (the mod's own tables: OmoriLevels' EXP to
 * the next level, OmoriStatsConfig's ATTACK, GlitchKind's levels, hits and EXP): at each level, the enemies of that
 * level (each of them hits x that OMORI's hit of HEART for its EXP), as many as the EXP to the next level asks.
 */
public class KnifeWear {
    static final int[] TO_NEXT = {50, 110, 199, 319, 467, 644, 850, 1083, 1343, 1630, 1943, 2281, 2643, 3029, 3436, 3865, 4314, 4783, 5271, 5774,
            6295, 6830, 7380, 7941, 8515, 9098, 9693, 10293, 10903, 11517, 12138, 12762, 13389, 14018, 14649, 15280, 15911, 16539, 17166, 17791,
            18411, 19027, 19638, 20245, 20844, 21437, 22023, 22603, 23173};
    static final int[] ATTACK = {5, 6, 8, 9, 10, 12, 13, 15, 16, 17, 19, 21, 22, 25, 26, 29, 30, 31, 33, 35, 36, 37, 39, 41, 42,
            43, 44, 45, 48, 49, 51, 52, 54, 56, 57, 59, 61, 62, 63, 65, 67, 70, 72, 74, 77, 80, 82, 84, 87, 90};
    // fewest level, most level, hits, EXP (neutral): the twelve that come one after another.
    static final int[][] KINDS = {{1, 4, 3, 18}, {3, 7, 4, 16}, {5, 8, 4, 36}, {8, 11, 5, 53}, {11, 16, 6, 202}, {15, 19, 6, 274}, {18, 25, 7, 300},
            {24, 29, 7, 707}, {28, 33, 7, 1200}, {32, 38, 9, 4000}, {37, 43, 8, 5000}, {42, 50, 10, 5000}};

    public static void main(String[] a) {
        double total = 0;
        long exp = 0;
        System.out.println("level  hit   HEART/EXP   to next: HEART   HEART so far   kills so far");
        double kills = 0;
        for (int level = 1; level <= 50; level++) {
            double hit = 5 + ATTACK[level - 1] / 10.0;
            double perExp = 0, killsHere = 0;
            int n = 0;
            for (int[] k : KINDS) {
                if (level >= k[0] && level <= k[1]) {
                    perExp += k[2] * hit / k[3];
                    killsHere += 1.0 / k[3];
                    n++;
                }
            }
            perExp /= n;
            killsHere /= n;
            System.out.printf("%5d %5.1f %9.3f %14.0f %14.0f %12.0f%n", level, hit, perExp, level < 50 ? TO_NEXT[level - 1] * perExp : 0, total, kills);
            if (level < 50) {
                total += TO_NEXT[level - 1] * perExp;
                kills += TO_NEXT[level - 1] * killsHere;
                exp += TO_NEXT[level - 1];
            }
        }
    }
}
