package com.omori.omorimod.balance;

import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.item.KnifeKind;
import com.omori.omorimod.item.ShinyKnifeItem;
import com.omori.omorimod.stats.OmoriCombat;
import com.omori.omorimod.stats.OmoriStats;
import com.omori.omorimod.stats.OmoriStatsConfig;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.DoubleUnaryOperator;

/**
 * The tables that make an OMORI of the highest level as strong as a player with some weapon and armor: the two of them even,
 * one against one. The user's (2027-01-01): "que en el apartado de config ingame y fuera del juego se pudiera elegir un
 * loadout de armas y armaduras con o sin encantamientos y que en base a eso se calcule el escalado de las estadísticas de
 * omori para que a nivel máximo llegara a ese nivel de poder en el sentido de que esos 2 estuvieran igualados en 1 contra 1,
 * ese cálculo daría unos valores como recomendación y la opción de aplicarlos cómodamente"; "en el modo por defecto omori es
 * extremadamente poderoso de manera intencional" (that is how the tables come: {@link #asItComes}).
 * <p>
 * Of a level 50 OMORI with the RED KNIFE, no CHARM, feeling nothing:
 * <ol>
 *     <li>two such players are left to bring each other down ({@link Duel#falls}): so long does one of them last;</li>
 *     <li>OMORI's HEART and DEFENSE (one to the other as OMORI has them) are what lasts as long under that player's blows;</li>
 *     <li>its hit is the one with which it wins half of its duels with that player ({@link Duel#fight}, some hundreds of them
 *     at each try; some thousands once it is near).</li>
 * </ol>
 * (Asked for more or less than even, {@link Asked#power}: as strong as a player worth that much of that one, with the
 * square root of it times its health and as many times its hits.) Then the levels: each stat goes up from level 1 to 50 along
 * OMORI's own table, from where that begins or from a part of where it ends if that is less ({@link #FIRST}), and the knives
 * between the SHINY one and the RED one as theirs do. SPEED, LUCK, HIT and JUICE stay as they are: they are what makes an
 * OMORI play as one.
 * <p>
 * The same numbers each time for the same question (its chance is always the same one).
 */
public final class Balance {

    /**
     * What OMORI's numbers are made of, as omori-server.toml has them (OmoriStatsConfig): HEART, ATTACK and DEFENSE of each
     * level, what each knife hits for, the least a basic hit takes.
     */
    public record Tables(List<Integer> heart, List<Integer> attack, List<Integer> defense, List<Double> knives, double basicLeast) {

        /** Its whole hit at that level with that knife. */
        public double hit(int level, KnifeKind knife) {
            return knives.get(knife.ordinal()) + attack.get(level - 1) / 10.0;
        }
    }

    /**
     * What is asked: even with a player with that gear, or worth {@code power} % of one; what is counted of them: OMORI's
     * skills and follow-ups, the player's healing (it has eaten well), PLOT ARMOR (so many ticks; 0: not), both jumping for
     * their critical hits.
     */
    public record Asked(Gear gear, int power, boolean skills, boolean regeneration, int plotArmor, boolean criticals) {
    }

    /** The answer: the tables; how long one such player lasts against another (seconds); how many of a hundred duels with it this OMORI wins. */
    public record Reckoned(Tables tables, double seconds, double wins) {
    }

    /** The highest level, with the knife that is the best of them: the OMORI that is made even. */
    public static final int LEVEL = OmoriLevels.MAX_LEVEL;
    public static final KnifeKind KNIFE = KnifeKind.RED;

    /** HEART, DEFENSE and its hit begin where OMORI's do, or at this much of where they end if that is less. */
    private static final double FIRST = 0.75;
    /** Duels at each try of a hit, and for the last count. */
    private static final int TRIES = 700, LAST = 2000, LASTS = 300;
    /** Of duels longer than so many ticks, as much fewer (no fewer than those): the more blows there are in one, the less of it is chance. */
    private static final int LONG = 1200, FEWEST = 100;
    private static final long CHANCE = 20270101L;
    /** How many whole hits a second a knife gives, its OMORI having no SPEED. */
    private static final double SWINGS = 4 + ShinyKnifeItem.ATTACK_SPEED_BONUS;

    private Balance() {
    }

    /** The knife an OMORI has by that level, as it gets them one after another (what the screens tell its hits with). */
    public static KnifeKind knife(int level) {
        return level >= LEVEL ? KNIFE : level >= 40 ? KnifeKind.RUSTY : level >= 25 ? KnifeKind.DULL : level >= 10 ? KnifeKind.KNIFE : KnifeKind.SHINY;
    }

    /** OMORI's tables as they come: extremely strong, on purpose. */
    public static Tables asItComes() {
        List<Integer> heart = new ArrayList<>(), attack = new ArrayList<>(), defense = new ArrayList<>();
        for (int level = OmoriLevels.MIN_LEVEL; level <= LEVEL; level++) {
            OmoriStats row = OmoriStats.defaultsForLevel(level);
            heart.add(row.heart());
            attack.add((int) Math.round(row.attack()));
            defense.add((int) Math.round(row.defense()));
        }
        List<Double> knives = new ArrayList<>();
        for (KnifeKind knife : KnifeKind.values()) {
            knives.add((double) knife.attack());
        }
        return new Tables(heart, attack, defense, knives, OmoriStatsConfig.DEFAULT_BASIC_LEAST);
    }

    /** An OMORI of that level with that knife and those tables, no CHARM, feeling nothing; the rest of its stats {@code row}'s. */
    static Duel.Omori omori(Tables tables, OmoriStats row, int level, KnifeKind knife) {
        OmoriStats comes = OmoriStats.defaultsForLevel(level);
        double defense = tables.defense.get(level - 1), hit = tables.hit(level, knife);
        // (What the knife gives of DEFENSE, and what a critical hit adds: worth as much as the tables are, OmoriStats.Worth.)
        return new Duel.Omori(tables.heart.get(level - 1), defense + knife.defense() * defense / comes.defense(), hit,
                SWINGS * (1 + (row.speed() + knife.speed()) / 200), row.luck() + knife.luck(), row.hit(),
                OmoriCombat.CRIT_BONUS * hit / (knife.attack() + comes.attack() / 10), tables.basicLeast, row.juice(), OmoriStatsConfig.maxArmorReduction(),
                comes.heart());
    }

    /** How many of a hundred duels with a player with that gear an OMORI of the highest level with those tables wins. */
    public static double wins(Tables tables, OmoriStats row, Asked asked) {
        return 100 * wins(omori(tables, row, LEVEL, KNIFE), asked.gear, 1, counts(asked), LAST);
    }

    /** How many such players (their health and their hits, multiplied: {@link Asked#power} / 100) an OMORI of the highest level with those tables is worth. */
    public static double worth(Tables tables, OmoriStats row, Asked asked) {
        Duel.Omori omori = omori(tables, row, LEVEL, KNIFE);
        double strength = most(0.02, 1000, 26, s -> 0.5 - wins(omori, asked.gear, s, counts(asked), TRIES));
        return strength * strength;
    }

    /** For tests (real duels beside these): {how many of a hundred it wins, how many ticks they last}. */
    public static double[] duelsForTests(Tables tables, OmoriStats row, Asked asked) {
        Duel.Omori omori = omori(tables, row, LEVEL, KNIFE);
        int won = 0;
        long ticks = 0;
        for (int i = 0; i < LAST; i++) {
            Duel.End end = Duel.fight(omori, asked.gear, 1, counts(asked), new SplittableRandom(CHANCE + i));
            won += end.omori() ? 1 : 0;
            ticks += end.ticks();
        }
        return new double[]{100.0 * won / LAST, ticks / (double) LAST};
    }

    private static Duel.Counts counts(Asked asked) {
        return new Duel.Counts(asked.skills, asked.regeneration, asked.plotArmor, asked.criticals);
    }

    private static double wins(Duel.Omori omori, Gear gear, double strength, Duel.Counts counts, int duels) {
        int won = 0, fought = 0;
        for (long ticks = 0; fought < duels && (fought < FEWEST || ticks < (long) LONG * duels); fought++) {
            Duel.End end = Duel.fight(omori, gear, strength, counts, new SplittableRandom(CHANCE + fought));
            won += end.omori() ? 1 : 0;
            ticks += end.ticks();
        }
        return won / (double) fought;
    }

    private static double lasts(Duel.Omori omori, Gear gear, double strength, Duel.Counts counts) {
        long ticks = 0;
        for (int i = 0; i < LASTS; i++) {
            ticks += Duel.falls(omori, gear, strength, counts, new SplittableRandom(CHANCE + i));
        }
        return ticks / (double) LASTS;
    }

    /** What is asked, answered. {@code row}: the rest of the stats (SPEED, LUCK, HIT, JUICE) of an OMORI of the highest level. */
    public static Reckoned reckon(Asked asked, OmoriStats row) {
        Gear gear = asked.gear;
        Duel.Counts counts = counts(asked);
        double strength = Math.sqrt(asked.power / 100.0);
        long ticks = 0;
        for (int i = 0; i < LASTS; i++) {
            ticks += Duel.falls(gear, counts, new SplittableRandom(CHANCE + i));
        }
        double lasts = ticks / (double) LASTS;
        // Its HEART and DEFENSE, as much of OMORI's as last that long (its DEFENSE whole points: its HEART makes up for that).
        Tables comes = asItComes();
        Duel.Omori base = omori(comes, row, LEVEL, KNIFE);
        double heart = base.heart(), defense = base.defense(), points = comes.defense.get(LEVEL - 1), tallest = most(Attributes.MAX_HEALTH);
        double part = most(1e-4, 1e4, 48, t -> lasts(base.with(heart * t, defense * t, 1, 0, 0), gear, strength, counts) - lasts);
        int guard = (int) Math.round(points * part);
        double guarded = defense * guard / points, needs = most(0.5, 1e6, 48, h -> lasts(base.with(h, guarded, 1, 0, 0), gear, strength, counts) - lasts);
        if (needs > tallest) {
            // (More HEART than the game lets anyone have, as some mods' weapons would need: all there can be, and DEFENSE for the rest, as far as that goes.)
            double top = 25 + gear.damage() * 1.5 + gear.sharpness();
            guard = (int) Math.round(most(Math.min(Math.max(1, guard), top), top, 48, d -> lasts(base.with(tallest, defense * d / points, 1, 0, 0), gear, strength, counts) - lasts));
        }
        int most = (int) Math.max(1, Math.round(Math.min(needs, tallest)));
        // Its hit: the one that wins half of the duels.
        Duel.Omori lasting = base.with(most, defense * guard / points, 1, 0, 0);
        double wholeHit = comes.hit(LEVEL, KNIFE);
        DoubleUnaryOperator tries = x -> wins(hitting(lasting, x, wholeHit), gear, strength, counts, TRIES) - 0.5, last = x -> wins(hitting(lasting, x, wholeHit), gear, strength, counts, LAST) - 0.5;
        double near = most(0.02, 1e5, 11, tries), hit = Math.min(most(near / 1.06, near * 1.08, 9, last), most(Attributes.ATTACK_DAMAGE));
        Tables tables = tables(comes, most, guard, hit, Math.min(OmoriStatsConfig.DEFAULT_BASIC_LEAST, gear.takes(hit * 0.8)));
        return new Reckoned(tables, lasts / 20, wins(tables, row, asked));
    }

    private static Duel.Omori hitting(Duel.Omori omori, double hit, double wholeHit) {
        return omori.with(omori.heart(), omori.defense(), hit, OmoriCombat.CRIT_BONUS * hit / wholeHit, 0);
    }

    /** As much of that as the game lets anyone have. */
    private static double most(Holder<Attribute> attribute) {
        return attribute.value().sanitizeValue(Integer.MAX_VALUE);
    }

    /** The most of what makes that no more than nothing, between those two (each try halves, in times, what is left between them). */
    private static double most(double least, double most, int tries, DoubleUnaryOperator of) {
        double low = Math.log(least), high = Math.log(most);
        for (int i = 0; i < tries && high - low > 5e-4; i++) {
            double middle = (low + high) / 2;
            if (of.applyAsDouble(Math.exp(middle)) <= 0) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return Math.exp(low);
    }

    /** The tables that end there: each level as far along as OMORI's own. */
    private static Tables tables(Tables comes, int heart, int defense, double hit, double least) {
        List<Integer> hearts = along(comes.heart, heart), defenses = along(comes.defense, defense);
        // Its hit: the SHINY KNIFE's 5 and a tenth of its ATTACK; how many times that it begins at, and how much faster it grows.
        double first = comes.hit(OmoriLevels.MIN_LEVEL, KnifeKind.SHINY), last = comes.hit(LEVEL, KNIFE);
        double times = Math.min(1, hit * FIRST / first), grows = (hit / times - first) / (last - first);
        double shiny = KnifeKind.SHINY.attack(), weakest = comes.attack.getFirst();
        List<Integer> attacks = comes.attack.stream().map(a -> (int) Math.round(times * (weakest + grows * (a - weakest)))).toList();
        List<Double> knives = new ArrayList<>();
        // (ATTACK is whole points, a tenth of a hit each: the knives make up for what that leaves.)
        double off = hit - times * (shiny + grows * (KNIFE.attack() - shiny)) - attacks.get(LEVEL - 1) / 10.0;
        for (KnifeKind knife : KnifeKind.values()) {
            knives.add(thousandths(Math.max(0, times * (shiny + grows * (knife.attack() - shiny)) + off)));
        }
        return new Tables(hearts, attacks, defenses, knives, thousandths(least));
    }

    /** (Hundredths are not enough: of the hit that is even with bare hands, 0.6, one is two hundredths of it, seven more duels of a hundred.) */
    private static double thousandths(double hit) {
        return Math.round(hit * 1000) / 1000.0;
    }

    private static List<Integer> along(List<Integer> comes, int last) {
        double from = comes.getFirst(), to = comes.getLast(), first = Math.min(from, last * FIRST);
        return comes.stream().map(v -> (int) Math.round(first + (last - first) * (v - from) / (to - from))).toList();
    }
}
