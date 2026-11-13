import java.util.Locale;

/**
 * DpsModel.java: what the mod's own rules make of OMORI's plain knife hits a second (SHINY KNIFE, a hit the tick its
 * attack is whole again, a target with no armor and no emotion), by level, emotion and charm: as they are now, as they
 * were before the user's two rebalances of 2026-11-13, and as any other rules would have them ({@link Rules}: to try numbers
 * before they go in omori-server.toml). The "dps" test section measures the first in the game: this is checked against it.
 */
public class DpsModel {

    static final int[] ATTACK = {5, 6, 8, 9, 10, 12, 13, 15, 16, 17, 19, 21, 22, 25, 26, 29, 30, 31, 33, 35, 36, 37, 39, 41, 42,
            43, 44, 45, 48, 49, 51, 52, 54, 56, 57, 59, 61, 62, 63, 65, 67, 70, 72, 74, 77, 80, 82, 84, 87, 90};
    static final int[] SPEED = {6, 8, 9, 10, 11, 13, 15, 17, 19, 20, 21, 23, 26, 28, 29, 31, 32, 35, 37, 40, 41, 44, 46, 48, 50,
            51, 53, 54, 57, 58, 60, 62, 64, 65, 66, 68, 70, 71, 74, 77, 79, 82, 85, 88, 90, 92, 94, 96, 98, 100};
    static final double LUCK = 5, HIT = 100, KNIFE = 5, KNIFE_SPEED = 1.2;

    /**
     * An emotion as OMORI has it: what it multiplies ATK, SPD and LUCK by, what it takes off HIT; and what it multiplies
     * the damage taken by here (emotions.sadDamageTaken; an ANGRY one's: the rules', {@link Rules#angryTaken}).
     */
    record Emotion(String name, int family, int tier, double attack, double speed, double luck, double hitPenalty, double taken) {
    }

    static final int NONE_FAMILY = 0, HAPPY = 1, ANGRY = 2, SAD = 3;
    static final Emotion[] EMOTIONS = {new Emotion("NEUTRAL", NONE_FAMILY, 0, 1, 1, 1, 0, 1), new Emotion("HAPPY", HAPPY, 1, 1, 1.25, 2, 10, 1),
            new Emotion("ECSTATIC", HAPPY, 2, 1, 1.5, 3, 20, 1), new Emotion("MANIC", HAPPY, 3, 1, 2, 4, 30, 1), new Emotion("ANGRY", ANGRY, 1, 1.3, 1, 1, 0, 1.2),
            new Emotion("ENRAGED", ANGRY, 2, 1.5, 1, 1, 0, 1.3), new Emotion("FURIOUS", ANGRY, 3, 2, 1, 1, 0, 1.4), new Emotion("SAD", SAD, 1, 1, 0.8, 1, 0, 0.9),
            new Emotion("DEPRESSED", SAD, 2, 1, 0.65, 1, 0, 0.85), new Emotion("MISERABLE", SAD, 3, 1, 0.5, 1, 0, 0.8)};

    /** A charm: what it adds to ATK, SPD, LUCK and HIT. */
    record Charm(String name, double attack, double speed, double luck, double hit) {
    }

    static final Charm NONE = new Charm("-", 0, 0, 0, 0), BINOCULARS = new Charm("BINOCULARS", 0, 0, 0, 200), RABBIT_FOOT = new Charm("RABBIT FOOT", 0, 15, 10, 0),
            GLADIOLUS = new Charm("GLADIOLUS HAIRBAND", 10, 0, 10, 100), HIGH_HEELS = new Charm("HIGH HEELS", 10, -10, 0, 0), MUSTACHE = new Charm("MUSTACHE", 5, 0, 10, 0);

    /**
     * The rules. {@code attackSpeed}: what the three tiers of HAPPY and of SAD multiply how fast an attack comes back by,
     * once, its SPEED counting as it is feeling nothing (null: OMORI's own multipliers of SPEED, counted for its SPEED
     * and again by themselves, as it was); {@code wholeHit}: what the three tiers of ANGRY multiply the whole hit by, its
     * knife's part too (null: OMORI's own on its ATK alone, as it was); {@code hitCharm}: how much of an emotion's HIT
     * penalty a charm's HIT over 100 can make up for (1: all of it, as it was); {@code angryTaken}: what the three tiers
     * of ANGRY multiply the damage taken by.
     */
    record Rules(String name, double[] happySpeed, double[] sadSpeed, double[] wholeHit, double hitCharm, double[] angryTaken) {
    }

    static final Rules BEFORE = new Rules("antes (hasta el commit 06b9f7d)", null, null, null, 1, new double[]{1.2, 1.3, 1.4});
    static final Rules FIRST = new Rules("primer ajuste (commit 24342b6)", new double[]{1.15, 1.3, 1.5}, new double[]{0.9, 0.8, 0.7}, new double[]{1.15, 1.3, 1.5}, 0.5,
            new double[]{1.2, 1.3, 1.4});
    static final Rules NOW = new Rules("ahora", new double[]{1.15, 1.3, 1.5}, new double[]{0.9, 0.8, 0.7}, new double[]{1.25, 1.5, 1.8}, 0.5,
            new double[]{1.25, 1.35, 1.5});

    /** What one feeling that takes of a hit, x, by those rules. */
    static double taken(Emotion emotion, Rules rules) {
        return emotion.family == ANGRY ? rules.angryTaken[emotion.tier - 1] : emotion.taken;
    }

    static double dps(int level, Emotion emotion, Charm charm, Rules rules) {
        double attack = ATTACK[level - 1] + charm.attack, speedStat = Math.max(0, SPEED[level - 1] + charm.speed), luck = (LUCK + charm.luck) * emotion.luck;
        double hits = 1, fast = 1;
        if (emotion.family == ANGRY) {
            if (rules.wholeHit == null) {
                attack *= emotion.attack;
            } else {
                hits = rules.wholeHit[emotion.tier - 1];
            }
        }
        if (emotion.family == HAPPY || emotion.family == SAD) {
            double[] once = emotion.family == HAPPY ? rules.happySpeed : rules.sadSpeed;
            if (once == null) {
                speedStat *= emotion.speed;
                fast = emotion.speed;
            } else {
                fast = once[emotion.tier - 1];
            }
        }
        // (A charm's HIT over the hundred is what can make up for an emotion's penalty: so much of it.)
        double all = HIT + charm.hit, over = Math.max(0, all - 100);
        double hit = emotion.hitPenalty <= 0 ? all : Math.max(0, Math.min(all, 100) - emotion.hitPenalty + Math.min(over, emotion.hitPenalty * rules.hitCharm));
        double damage = (KNIFE + attack / 10) * hits, perSecond = KNIFE_SPEED * (1 + speedStat / 200) * fast;
        // (An attack is whole again on a tick: every whole number of them.)
        double rate = 20 / Math.ceil(20 / perSecond - 1e-9), critical = Math.min(1, luck / 100);
        return rate * Math.min(1, hit / 100) * (damage * (1 + 0.5 * critical) + 2 * critical);
    }

    public static void main(String[] a) {
        int[] levels = {1, 10, 20, 25, 30, 40, 50};
        for (Rules rules : new Rules[]{NOW, FIRST, BEFORE}) {
            System.out.println("### Por las reglas, " + rules.name + ": DPS de cada emoción respecto a NEUTRAL sin charm (x), por nivel");
            table(levels, rules, new Charm[]{NONE, BINOCULARS});
            System.out.println();
        }
        System.out.println("### NEUTRAL sin charm: vida por segundo, por nivel (no cambia)");
        StringBuilder line = new StringBuilder("|");
        for (int level : levels) {
            line.append(String.format(Locale.ROOT, " nivel %d: %.1f |", level, dps(level, EMOTIONS[0], NONE, NOW)));
        }
        System.out.println(line);
        System.out.println();
        System.out.println("### Nivel 25: vida por segundo y x NEUTRAL: antes, tras el primer ajuste y ahora (con y sin charm)");
        System.out.println("| Emoción + charm | Antes | Primer ajuste | Ahora |");
        System.out.println("|---|---|---|---|");
        Object[][] combos = {{"NEUTRAL", NONE}, {"HAPPY", NONE}, {"HAPPY", BINOCULARS}, {"ECSTATIC", NONE}, {"ECSTATIC", BINOCULARS}, {"MANIC", NONE},
                {"MANIC", BINOCULARS}, {"MANIC", RABBIT_FOOT}, {"MANIC", GLADIOLUS}, {"ANGRY", NONE}, {"ENRAGED", NONE}, {"FURIOUS", NONE}, {"FURIOUS", HIGH_HEELS},
                {"FURIOUS", MUSTACHE}, {"FURIOUS", GLADIOLUS}, {"SAD", NONE}, {"DEPRESSED", NONE}, {"MISERABLE", NONE}};
        for (Object[] combo : combos) {
            Emotion emotion = emotion((String) combo[0]);
            Charm charm = (Charm) combo[1];
            double before = dps(25, emotion, charm, BEFORE), first = dps(25, emotion, charm, FIRST), now = dps(25, emotion, charm, NOW), neutral = dps(25, EMOTIONS[0], NONE, NOW);
            System.out.printf(Locale.ROOT, "| %s%s | %.1f (x%.2f) | %.1f (x%.2f) | %.1f (x%.2f) |%n", emotion.name, charm == NONE ? "" : " + " + charm.name, before, before / neutral,
                    first, first / neutral,
                    now, now / neutral);
        }
        System.out.println();
        System.out.println("### Valor de intercambio a nivel 25 (DPS x / daño recibido x): antes, tras el primer ajuste y ahora");
        System.out.println("| Emoción | Antes | Primer ajuste | Ahora |");
        System.out.println("|---|---|---|---|");
        for (Object[] row : new Object[][]{{"HAPPY", NONE}, {"ECSTATIC", NONE}, {"MANIC", NONE}, {"MANIC", BINOCULARS}, {"ANGRY", NONE}, {"ENRAGED", NONE},
                {"FURIOUS", NONE}, {"SAD", NONE}, {"DEPRESSED", NONE}, {"MISERABLE", NONE}}) {
            Emotion emotion = emotion((String) row[0]);
            Charm charm = (Charm) row[1];
            StringBuilder out = new StringBuilder("| " + emotion.name + (charm == NONE ? "" : " + " + charm.name) + " |");
            for (Rules rules : new Rules[]{BEFORE, FIRST, NOW}) {
                double times = dps(25, emotion, charm, rules) / dps(25, EMOTIONS[0], NONE, rules);
                out.append(String.format(Locale.ROOT, " x%.2f / x%.2f = **%.2f** |", times, taken(emotion, rules), times / taken(emotion, rules)));
            }
            System.out.println(out);
        }
    }

    static Emotion emotion(String name) {
        for (Emotion emotion : EMOTIONS) {
            if (emotion.name.equals(name)) {
                return emotion;
            }
        }
        throw new IllegalArgumentException(name);
    }

    static void table(int[] levels, Rules rules, Charm[] charms) {
        StringBuilder head = new StringBuilder("| Emoción |"), rule = new StringBuilder("|---|");
        for (int level : levels) {
            head.append(" Nivel ").append(level).append(" |");
            rule.append("---|");
        }
        System.out.println(head);
        System.out.println(rule);
        for (Emotion emotion : EMOTIONS) {
            for (Charm charm : charms) {
                if (charm != NONE && emotion.hitPenalty == 0) {
                    continue;
                }
                StringBuilder line = new StringBuilder("| " + emotion.name + (charm == NONE ? "" : " + " + charm.name) + " |");
                for (int level : levels) {
                    line.append(String.format(Locale.ROOT, " x%.2f |", dps(level, emotion, charm, rules) / dps(level, EMOTIONS[0], NONE, rules)));
                }
                System.out.println(line);
            }
        }
    }
}
