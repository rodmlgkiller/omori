import java.util.Locale;

/**
 * DpsModel.java: what the mod's own rules make of OMORI's plain knife hits a second (SHINY KNIFE, a hit the tick its
 * attack is whole again, a target with no armor and no emotion), by level, emotion and charm; as they are, and as some
 * other rules would have them. (The "dps" test section measures the first in the game: this is checked against it.)
 */
public class DpsModel {

    static final int[] ATTACK = {5, 6, 8, 9, 10, 12, 13, 15, 16, 17, 19, 21, 22, 25, 26, 29, 30, 31, 33, 35, 36, 37, 39, 41, 42,
            43, 44, 45, 48, 49, 51, 52, 54, 56, 57, 59, 61, 62, 63, 65, 67, 70, 72, 74, 77, 80, 82, 84, 87, 90};
    static final int[] SPEED = {6, 8, 9, 10, 11, 13, 15, 17, 19, 20, 21, 23, 26, 28, 29, 31, 32, 35, 37, 40, 41, 44, 46, 48, 50,
            51, 53, 54, 57, 58, 60, 62, 64, 65, 66, 68, 70, 71, 74, 77, 79, 82, 85, 88, 90, 92, 94, 96, 98, 100};
    static final double LUCK = 5, HIT = 100, KNIFE = 5, KNIFE_SPEED = 1.2;

    /** An emotion: what it multiplies ATK, SPD and LUCK by, what it takes off HIT, what it multiplies the damage taken by. */
    record Emotion(String name, double attack, double speed, double luck, double hitPenalty, double taken) {
    }

    static final Emotion[] EMOTIONS = {new Emotion("NEUTRAL", 1, 1, 1, 0, 1), new Emotion("HAPPY", 1, 1.25, 2, 10, 1), new Emotion("ECSTATIC", 1, 1.5, 3, 20, 1),
            new Emotion("MANIC", 1, 2, 4, 30, 1), new Emotion("ANGRY", 1.3, 1, 1, 0, 1.2), new Emotion("ENRAGED", 1.5, 1, 1, 0, 1.3),
            new Emotion("FURIOUS", 2, 1, 1, 0, 1.4), new Emotion("SAD", 1, 0.8, 1, 0, 0.9), new Emotion("DEPRESSED", 1, 0.65, 1, 0, 0.85),
            new Emotion("MISERABLE", 1, 0.5, 1, 0, 0.8)};

    /** A charm: what it adds to ATK, SPD, LUCK and HIT. */
    record Charm(String name, double attack, double speed, double luck, double hit) {
    }

    static final Charm NONE = new Charm("-", 0, 0, 0, 0), BINOCULARS = new Charm("BINOCULARS", 0, 0, 0, 200), RABBIT_FOOT = new Charm("RABBIT FOOT", 0, 15, 10, 0),
            GLADIOLUS = new Charm("GLADIOLUS HAIRBAND", 10, 0, 10, 100), HIGH_HEELS = new Charm("HIGH HEELS", 10, -10, 0, 0), MUSTACHE = new Charm("MUSTACHE", 5, 0, 10, 0);

    /**
     * Other rules to try. {@code speedOnce}: an emotion's speed multiplies its attack's speed once (not its SPD too);
     * {@code happySpeed}, {@code sadSpeed}: what the three tiers multiply it by (null: as they are); {@code wholeHit}: ANGRY
     * multiplies the whole hit, its knife's too; {@code hitCharm}: how much of an emotion's HIT penalty a charm's HIT can
     * cancel (1: all of it, as it is).
     */
    record Rules(String name, boolean speedOnce, double[] happySpeed, double[] sadSpeed, boolean wholeHit, double hitCharm) {
    }

    static final Rules NOW = new Rules("como está ahora", false, null, null, false, 1);

    static double dps(int level, Emotion emotion, Charm charm, Rules rules, boolean whole) {
        int tier = emotion.name.equals("HAPPY") || emotion.name.equals("SAD") || emotion.name.equals("ANGRY") ? 1
                : emotion.name.equals("ECSTATIC") || emotion.name.equals("DEPRESSED") || emotion.name.equals("ENRAGED") ? 2 : emotion.name.equals("NEUTRAL") ? 0 : 3;
        boolean happy = emotion.luck > 1, sad = emotion.speed < 1;
        double emotionSpeed = happy && rules.happySpeed != null ? rules.happySpeed[tier - 1] : sad && rules.sadSpeed != null ? rules.sadSpeed[tier - 1] : emotion.speed;
        double attack = (ATTACK[level - 1] + charm.attack) * (rules.wholeHit ? 1 : emotion.attack);
        double speedStat = Math.max(0, SPEED[level - 1] + charm.speed) * (rules.speedOnce ? 1 : emotionSpeed);
        double luck = (LUCK + charm.luck) * emotion.luck;
        // (A charm's HIT over the hundred is what can cancel an emotion's penalty: all of it, or only so much of it.)
        double spare = Math.max(0, HIT + charm.hit - 100), kept = Math.min(HIT + charm.hit, 100);
        double hit = Math.max(0, kept - emotion.hitPenalty + Math.min(spare, emotion.hitPenalty * rules.hitCharm));
        double damage = (KNIFE + attack / 10) * (rules.wholeHit ? emotion.attack : 1);
        double perSecond = KNIFE_SPEED * (1 + speedStat / 200) * emotionSpeed;
        double rate = whole ? 20 / Math.ceil(20 / perSecond - 1e-9) : perSecond;
        double critical = Math.min(1, luck / 100);
        return rate * Math.min(1, hit / 100) * (damage * (1 + 0.5 * critical) + 2 * critical);
    }

    public static void main(String[] a) {
        int[] levels = {1, 10, 20, 25, 30, 40, 50};
        System.out.println("### Por las reglas del mod, como está ahora: DPS de cada emoción respecto a NEUTRAL sin charm (x), por nivel");
        table(levels, NOW, new Charm[]{NONE, BINOCULARS});
        System.out.println();
        System.out.println("### NEUTRAL sin charm: vida por segundo, por nivel");
        StringBuilder line = new StringBuilder("|");
        for (int level : levels) {
            line.append(String.format(Locale.ROOT, " nivel %d: %.1f |", level, dps(level, EMOTIONS[0], NONE, NOW, true)));
        }
        System.out.println(line);
        System.out.println();
        System.out.println("### Con otros charms (nivel 25 y 50), respecto a NEUTRAL sin charm");
        System.out.println("| Emoción + charm | Nivel 25 | Nivel 50 |");
        System.out.println("|---|---|---|");
        Object[][] combos = {{"NEUTRAL", NONE}, {"MANIC", NONE}, {"MANIC", BINOCULARS}, {"MANIC", RABBIT_FOOT}, {"MANIC", GLADIOLUS}, {"FURIOUS", NONE},
                {"FURIOUS", HIGH_HEELS}, {"FURIOUS", MUSTACHE}, {"FURIOUS", GLADIOLUS}, {"MISERABLE", NONE}, {"MISERABLE", GLADIOLUS}};
        for (Object[] combo : combos) {
            Emotion emotion = emotion((String) combo[0]);
            Charm charm = (Charm) combo[1];
            System.out.printf(Locale.ROOT, "| %s%s | x%.2f | x%.2f |%n", emotion.name, charm == NONE ? "" : " + " + charm.name,
                    dps(25, emotion, charm, NOW, true) / dps(25, EMOTIONS[0], NONE, NOW, true), dps(50, emotion, charm, NOW, true) / dps(50, EMOTIONS[0], NONE, NOW, true));
        }
        Rules[] others = {
                new Rules("A: la velocidad de la emoción cuenta una sola vez", true, null, null, false, 1),
                new Rules("B: A + ANGRY multiplica el golpe entero", true, null, null, true, 1),
                new Rules("C: B + velocidad HAPPY x1,15/1,3/1,5 y SAD x0,9/0,8/0,7 + un charm de HIT solo anula la mitad del fallo", true,
                        new double[]{1.15, 1.3, 1.5}, new double[]{0.9, 0.8, 0.7}, true, 0.5)};
        for (Rules rules : others) {
            System.out.println();
            System.out.println("### Alternativa " + rules.name + ": x NEUTRAL, por nivel");
            table(new int[]{1, 25, 50}, rules, new Charm[]{NONE, BINOCULARS});
        }
        System.out.println();
        System.out.println("### Valor de intercambio a nivel 25 (DPS x / daño recibido x): ahora y con cada alternativa");
        System.out.println("| Emoción | Ahora | A | B | C |");
        System.out.println("|---|---|---|---|---|");
        for (Object[] row : new Object[][]{{"HAPPY", NONE}, {"ECSTATIC", NONE}, {"MANIC", NONE}, {"MANIC", BINOCULARS}, {"ANGRY", NONE}, {"ENRAGED", NONE},
                {"FURIOUS", NONE}, {"SAD", NONE}, {"DEPRESSED", NONE}, {"MISERABLE", NONE}}) {
            Emotion emotion = emotion((String) row[0]);
            Charm charm = (Charm) row[1];
            StringBuilder out = new StringBuilder("| " + emotion.name + (charm == NONE ? "" : " + " + charm.name) + " |");
            for (Rules rules : new Rules[]{NOW, others[0], others[1], others[2]}) {
                double times = dps(25, emotion, charm, rules, true) / dps(25, EMOTIONS[0], NONE, rules, true);
                out.append(String.format(Locale.ROOT, " x%.2f / x%.2f = **%.2f** |", times, emotion.taken, times / emotion.taken));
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
                    line.append(String.format(Locale.ROOT, " x%.2f |", dps(level, emotion, charm, rules, true) / dps(level, EMOTIONS[0], NONE, rules, true)));
                }
                System.out.println(line);
            }
        }
    }
}
