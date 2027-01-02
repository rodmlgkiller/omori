package com.omori.omorimod.balance;

import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.foe.book.FoeBook;
import com.omori.omorimod.foe.book.FoePlace;
import com.omori.omorimod.foe.book.FoeRules;
import com.omori.omorimod.foe.book.FoeSettings;
import com.omori.omorimod.foe.book.FoeSheet;
import com.omori.omorimod.foe.book.FoeSkill;
import com.omori.omorimod.foe.book.FoeStat;
import com.omori.omorimod.foe.book.Others;
import com.omori.omorimod.stats.OmoriStats;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/**
 * How a fight with one of OMORI's enemies goes, as it comes or as it is set (foe/book/): some hundreds of them, tick by tick,
 * against an OMORI of some level, or a player who is none with some weapon and armor (the two of them as in balance/Duel).
 * What the screen of the enemies' settings tells beside them (client/FoesScreen), and /omorifoes.
 * <p>
 * It does one thing at a time: of those it may do again, the one it waits the longest for. Each blow is seen coming for its
 * warning, and then lands, unless whoever it is for gets out of its way: as often as one asks ({@link Rival#dodges}) of those
 * seen coming for a second or more, less of the shorter ones ({@link #seen}). They hit it as soon as their attack is whole again,
 * the part of the time it can be got at (FoeSheet#within); nobody walks, hides, eats or gets any help. So it says how hard one is
 * beside another, and how much harder as it is set than as it comes; not who will win.
 */
public final class FoeDuel {

    /**
     * Who it is fought by: an OMORI of that level, as OMORI comes (stats/AsItComes: with other tables it goes the same), with the
     * knife it has by then; or a player with that weapon and armor. {@code dodges}: of a hundred blows seen coming, how many miss.
     */
    public record Rival(int level, @Nullable Gear gear, int dodges) {
    }

    /**
     * How it goes: of a hundred fights, how many they win; how long one lasts (seconds); what part of their own each side is left
     * with where it wins (-1: it never does); how many of their blows bring it down, and how many of its usual ones, them.
     */
    public record Told(double wins, double seconds, double left, double foeLeft, double blows, double foeBlows) {

        /** A word for it, by what is in it for whoever fights: 0 nothing to it, 1 easy, 2 a fair fight, 3 hard, 4 very hard, 5 next to nobody does; 6 nothing brings it down. */
        public int hard() {
            return blows > NEVER ? 6 : wins >= 99 && left >= 0.75 ? 0 : wins >= 95 && left >= 0.4 ? 1 : wins >= 70 ? 2 : wins >= 35 ? 3 : wins >= 5 ? 4 : 5;
        }
    }

    private static final int FIGHTS = 240, LONGEST = 20 * 60 * 15;
    private static final long CHANCE = 20270102L;
    private static final double VARIANCE = 0.2, CRITICAL = 1.5;
    private static final int LATE = 3, PLOT_ARMOR = 40;
    /** So many blows to bring one down are as good as none (there is time for some 1800 in the longest of these fights). */
    private static final double NEVER = 1e4;
    /** One seen coming for so long, or less, is seen too late; for so long, or more, in good time. */
    private static final int TOO_LATE = 4, IN_TIME = 20;
    /** Of those nothing tells of beforehand (a bite), this part as often: by keeping off. */
    private static final double UNTOLD = 0.3;

    private FoeDuel() {
    }

    /** How often a blow seen coming for so many ticks is got out of the way of, by one who always does in time. */
    static double seen(int warning) {
        return Math.max(UNTOLD, Math.clamp((warning - TOO_LATE) / (double) (IN_TIME - TOO_LATE), 0, 1));
    }

    /**
     * What it does, as it is set: each blow of it that share of the HEART of an OMORI of its level, {@code times} over by its DAMAGE;
     * {@code minecraft}: the damage one of all that HEART would be to whoever is no OMORI.
     */
    private record Act(FoeSkill skill, double share, double times, double minecraft, int blows, double heals, double chance, int least, int most, int warning, int busy,
                       double lands) {

        /** What a blow of it takes of that OMORI, from one of those stats (OmoriFoe#damageTo: what is set of its DAMAGE counts past OMORI's DEFENSE). */
        double on(Duel.Omori omori, OmoriStats stats) {
            return share <= 0 || times <= 0 ? 0 : skill.isOfTheirs() ? share * times * omori.heart()
                    : OmoriFoe.through((float) (share * stats.heart()), (float) stats.defense(), (float) omori.defense()) * times;
        }

        /** ...and would do to whoever is none, before their armor. */
        double onOthers() {
            return minecraft * share * times;
        }

        /** What all of its blows take, a tick, if nobody gets out of their way. */
        double tick() {
            return share * times * blows / Math.max(1, (least + most) / 2.0 + busy);
        }
    }

    /** Minecraft's flash: hit again meanwhile, by no more than that blow is harder than the last. */
    private static final class Flash {
        private int left;
        private double last;

        void tick() {
            left = Math.max(0, left - 1);
        }

        double takes(double blow) {
            double more = left > 10 ? Math.max(0, blow - last) : blow;
            last = left > 10 ? Math.max(last, blow) : blow;
            left = left > 10 ? left : 20;
            return more;
        }
    }

    /** One of them in a fight. */
    private static final class Foe {
        final FoeRules rules;
        final int level;
        final OmoriStats stats;
        final double most, guard;
        final List<Act> acts = new ArrayList<>();
        final int[] ready;
        /** The OMORI as any it is (FoeSheet#isOmori), or null: with an OMORI's DEFENSE, and its PLOT ARMOR once. */
        @Nullable
        final Duel.Omori as;
        double heart;
        /** What the blows on it have taken in all these fights, and what of that would have got to it (FoeSheet#feels). */
        double taken, got;
        boolean armor;
        int safe;
        @Nullable
        Act doing;
        int since, landed;

        Foe(FoeRules rules, FoePlace place, int level, Rival rival) {
            this.rules = rules;
            this.level = level;
            stats = OmoriStats.defaultsForLevel(level);
            FoeSheet sheet = rules.sheet;
            FoeSheet.Home home = sheet.home(place);
            most = sheet.heart(level) * (home == null ? 1 : home.times()) * rules.times(FoeStat.HEART);
            as = sheet.isOmori() ? asItComes(level) : null;
            boolean other = rival.gear != null;
            guard = sheet.falls(other) ? (1 - rules.times(FoeStat.DEFENSE)) * (other ? rules.times(FoeStat.OTHERS_HITS) : 1) : 0;
            // (One that leaves whoever is no OMORI alone does nothing to them.)
            for (FoeSkill skill : other && rules.others() == Others.IGNORES ? List.<FoeSkill>of() : sheet.skills(place)) {
                double share = rules.share(skill, place, level), times = rules.damage(skill, other);
                double brought = skill.brings() > 0 ? rules.many(skill) / (double) skill.brings() : 1;
                int blows = (int) Math.ceil(rules.blows(skill) * brought - 1e-6);
                FoeSkill waited = skill.waitedFor();
                if (!rules.may(skill) || !rules.may(waited) || (share * times <= 0 || blows <= 0) && skill.heals() <= 0) {
                    continue;
                }
                int warning = rules.warning(skill);
                acts.add(new Act(skill, share, times, rules.minecraft(skill, level), blows, rules.heals(skill), skill.chance(), rules.wait(waited, waited.least()),
                        rules.wait(waited, waited.most()), warning, rules.busy(skill), skill.reaches() * (1 - rival.dodges / 100.0 * seen(warning))));
            }
            ready = new int[acts.size()];
        }

        /** What a blow of that much takes of it, whatever it has not been set to feel of it aside; {@code least} of it at the least. */
        private double takes(double damage, double least) {
            return Math.max(as == null ? damage : as.takes(damage), least) * guard;
        }

        /** ({@code cut}: whether it is a basic hit of an OMORI's. All of it, whatever of such a one gets to it: {@link #longer}.) */
        void struck(double damage, double least, boolean cut, int tick) {
            double takes = takes(damage, least);
            taken += takes;
            got += takes * rules.sheet.felt(cut);
            heart -= takes;
            if (as != null && heart < as.last()) {
                if (tick >= safe && armor) {
                    armor = false;
                    safe = tick + PLOT_ARMOR;
                }
                heart = tick < safe ? as.last() : 0;
            }
        }

        /** How many blows of that much it takes. */
        double blows(double damage, double least, boolean cut) {
            return most / Math.max(1e-9, takes(damage, least) * rules.sheet.felt(cut));
        }

        void begins(SplittableRandom chance) {
            heart = most;
            armor = true;
            safe = -1;
            doing = null;
            for (int i = 0; i < ready.length; i++) {
                ready[i] = chance.nextInt(Math.max(1, acts.get(i).most + 1));
            }
        }

        /** What its blows take if nobody gets out of their way, a tick. */
        double worst() {
            return acts.stream().mapToDouble(Act::tick).sum();
        }

        private int waits(Act act, SplittableRandom chance) {
            return act.least + chance.nextInt(Math.max(1, act.most - act.least + 1));
        }

        /** A tick of it: what a blow of lands now on whoever fights it, or null: none does; {@code friends}: whom it may mend. */
        @Nullable
        Act tick(int tick, List<Foe> friends, SplittableRandom chance) {
            if (doing == null) {
                int next = -1;
                for (int i = 0; i < ready.length; i++) {
                    if (ready[i] <= tick && (next < 0 || acts.get(i).least > acts.get(next).least) && (acts.get(i).heals <= 0 || hurt(friends, acts.get(i)) != null)) {
                        next = i;
                    }
                }
                if (next < 0) {
                    return null;
                }
                Act act = acts.get(next);
                if (act.chance < 1 && chance.nextDouble() >= act.chance) {
                    ready[next] = tick + Math.max(1, waits(act, chance));
                    return null;
                }
                doing = act;
                since = tick;
                landed = 0;
                ready[next] = tick + waits(act, chance) + (act.skill.running() ? 0 : act.busy);
            }
            Act act = doing, lands = null;
            // (Its blows one after another, in what is left of it once it has been seen coming.)
            int apart = Math.max(4, (act.busy - act.warning) / Math.max(1, act.blows));
            if (landed < Math.max(1, act.blows) && tick - since >= act.warning + landed * apart) {
                landed++;
                // (What gives it HEART back may not get to it: FoeSkill#reaches.)
                if (act.heals > 0 && (act.skill.reaches() >= 1 || chance.nextDouble() < act.skill.reaches())) {
                    Foe one = hurt(friends, act);
                    if (one != null) one.heart = Math.min(one.most, one.heart + one.most * act.heals);
                }
                if (act.share > 0 && chance.nextDouble() < act.lands) {
                    lands = act;
                }
            }
            if (landed >= Math.max(1, act.blows) && tick - since >= act.busy) {
                doing = null;
                if (act.skill.isLast()) {
                    heart = 0;
                }
            }
            return lands;
        }

        /** Of those that act mends, the one that needs it most, or null. */
        @Nullable
        private static Foe hurt(List<Foe> friends, Act act) {
            Foe most = null;
            for (Foe one : friends) {
                if (!act.skill.mends().isEmpty() && !act.skill.mends().equals(one.rules.sheet.id)) continue;
                if (one.heart > 0 && one.heart < one.most * 0.8 && (most == null || one.heart / one.most < most.heart / most.most)) most = one;
            }
            return most;
        }
    }

    /** The level of the OMORI that one is meant for, there, as it comes: a boss's the highest it is of; the middle one of any other's. */
    public static int meant(FoeSheet sheet, FoePlace place) {
        int[] two = new FoeRules(FoeSettings.AS_IT_COMES, sheet).levels(place);
        return sheet.boss ? two[1] : (two[0] + two[1] + 1) / 2;
    }

    /** The level it is of there, as it is set, met by an OMORI of that level: a boss's the nearest to theirs; the middle one of any other's. */
    public static int met(FoeSettings settings, FoeSheet sheet, FoePlace place, int omori) {
        FoeRules rules = new FoeRules(settings.about(sheet), sheet);
        int[] two = rules.levels(place);
        return sheet.boss ? rules.level(place, omori) : (two[0] + two[1] + 1) / 2;
    }

    /**
     * That one (and those it is fought together with) against that rival, as set in {@code settings}, met {@code place}, of that
     * level ({@code many} of them at once, if it comes alone).
     */
    public static Told reckon(FoeSettings settings, FoeSheet sheet, FoePlace place, int level, int many, Rival rival) {
        List<Foe> foes = foes(settings, sheet, place, level, many, rival);
        Foe first = foes.getFirst();
        // (Of those fought together, the one whose blows are the worst brought down first: the same fight whichever is asked about.
        // But one that brings the rest with it: that one.)
        if (!sheet.leads()) {
            foes.sort(Comparator.comparingDouble((Foe foe) -> -foe.worst()).thenComparing(foe -> foe.rules.sheet.id));
        }
        List<Foe> brought = sheet.leads() ? List.of(first) : foes;
        Duel.Omori omori = omori(rival);
        List<Duel.Cast> skills = Duel.skills(rival.level);
        int won = 0, lost = 0;
        double ticks = 0, left = 0, foeLeft = 0;
        for (int i = 0; i < FIGHTS; i++) {
            SplittableRandom chance = new SplittableRandom(CHANCE + i);
            foes.forEach(foe -> foe.begins(chance));
            double[] end = omori != null ? omoris(omori, skills, foes, chance) : players(rival.gear, foes, chance);
            ticks += end[0];
            if (end[1] > 0) {
                won++;
                left += end[1];
            } else {
                lost++;
                foeLeft += brought.stream().mapToDouble(foe -> Math.max(0, foe.heart)).sum() / brought.stream().mapToDouble(foe -> foe.most).sum();
            }
        }
        double hit = omori != null ? omori.hit() : rival.gear.damage() + rival.gear.sharpness(), least = omori != null ? omori.least() : 0;
        double takes = first.acts.stream().filter(act -> act.skill.always()).findFirst()
                .map(act -> omori != null ? act.on(omori, first.stats) / omori.heart() : rival.gear.takes(act.onOthers()) / rival.gear.health()).orElse(0.0);
        return new Told(100.0 * won / FIGHTS, ticks / FIGHTS / 20 * longer(foes), won == 0 ? -1 : left / won, lost == 0 ? -1 : foeLeft / lost,
                brought.stream().mapToDouble(foe -> foe.blows(hit, least, omori != null)).sum(), takes <= 0 ? Double.POSITIVE_INFINITY : 1 / takes);
    }

    /**
     * How many times as long such a fight goes on, for what does not get to them of the blows on them (STRANGER parries most). It is
     * told as the same fight, only longer: in one so long there is time to eat, and nobody does in these.
     */
    private static double longer(List<Foe> foes) {
        double taken = foes.stream().mapToDouble(foe -> foe.taken).sum(), got = foes.stream().mapToDouble(foe -> foe.got).sum();
        return got <= 0 ? 1 : taken / got;
    }

    private static List<Foe> foes(FoeSettings settings, FoeSheet sheet, FoePlace place, int level, int many, Rival rival) {
        List<Foe> foes = new ArrayList<>();
        for (int i = 0; i < (sheet.with().isEmpty() ? Math.max(1, many) : 1); i++) {
            foes.add(new Foe(new FoeRules(settings, sheet), place, level, rival));
        }
        FoeRules first = foes.getFirst().rules;
        for (String other : sheet.with()) {
            FoeSheet its = FoeBook.of(other);
            for (int n = its == null ? 0 : sheet.with(other, first); n > 0; n--) {
                // (Of its own level: as near whoever fights them as it may be; one that is brought, as near the one that brings it.)
                FoeRules rules = new FoeRules(settings, its);
                foes.add(new Foe(rules, place, sheet.leads() ? rules.levelWith(place, level) : rules.level(place, rival.level), rival));
            }
        }
        return foes;
    }

    @Nullable
    private static Duel.Omori omori(Rival rival) {
        return rival.gear != null ? null : asItComes(rival.level);
    }

    /** An OMORI of that level, as OMORI comes, with the knife it has by then. */
    private static Duel.Omori asItComes(int level) {
        return Balance.omori(Balance.asItComes(), OmoriStats.defaultsForLevel(level), level, Balance.knife(level));
    }

    /** What part of their whole HEART they take a second of whoever stands there and lets them, over so many seconds. */
    public static double takes(FoeSettings settings, FoeSheet sheet, FoePlace place, int level, int many, Rival rival, int seconds) {
        List<Foe> foes = foes(settings, sheet, place, level, many, rival);
        Duel.Omori omori = omori(rival);
        double took = 0;
        for (int i = 0; i < FIGHTS; i++) {
            SplittableRandom chance = new SplittableRandom(CHANCE + i);
            foes.forEach(foe -> foe.begins(chance));
            Flash flash = new Flash();
            for (int tick = 0; tick < seconds * 20; tick++) {
                flash.tick();
                for (Foe foe : foes) {
                    Act act = foe.heart <= 0 ? null : foe.tick(tick, foes, chance);
                    if (act == null) continue;
                    took += omori != null ? flash.takes(act.on(omori, foe.stats)) / omori.heart()
                            : act.skill.isOfTheirs() ? act.share * act.times : rival.gear.takes(flash.takes(act.onOthers())) / rival.gear.health();
                }
            }
        }
        return took / FIGHTS / seconds;
    }

    /** Whoever of them is fought: the first that stands. Null: none does (or those left were there for the one that fell). */
    @Nullable
    private static Foe standing(List<Foe> foes) {
        for (Foe foe : foes) {
            if (foe.heart > 0) return foe;
            if (foe.rules.sheet.leads()) return null;
        }
        return null;
    }

    /** One of them, by an OMORI: {how long, what part of its HEART it is left with (0: it lost)}. */
    private static double[] omoris(Duel.Omori omori, List<Duel.Cast> skills, List<Foe> foes, SplittableRandom chance) {
        double heart = omori.heart(), last = omori.last();
        Flash flash = new Flash();
        int juice = omori.juice(), safe = -1, mine = Duel.every(omori.swings()), next = chance.nextInt(LATE + 1),
                nextSkill = mine / 2 + chance.nextInt(Duel.SKILL_MORE), skill = 0;
        boolean armor = true;
        double[] coming = new double[64];
        boolean[] sure = new boolean[64];
        for (int tick = 0; tick < LONGEST; tick++) {
            flash.tick();
            Foe at = standing(foes);
            // (The last of them gone by itself: one that bursts.)
            if (at == null) {
                return new double[]{tick, Math.max(1e-6, heart / omori.heart())};
            }
            if (tick >= next) {
                next = tick + mine + chance.nextInt(LATE + 1);
                if (chance.nextDouble() < at.rules.sheet.within() && chance.nextDouble() * 100 < omori.lands()) {
                    boolean critical = chance.nextDouble() * 100 < omori.luck();
                    double blow = omori.hit() * (critical ? CRITICAL : 1) * varies(chance) + (critical ? omori.critical() : 0);
                    at.struck(blow, omori.least(), true, tick);
                }
            }
            if (!skills.isEmpty()) {
                Duel.Cast cast = skills.get(skill);
                if (tick >= nextSkill && juice >= cast.juice()) {
                    juice -= cast.juice();
                    for (int i = 0; i < cast.at().length; i++) {
                        int when = tick + cast.at()[i] & 63;
                        coming[when] += cast.hits()[i] * omori.hit();
                        sure[when] |= cast.critical();
                    }
                    skill = (skill + 1) % skills.size();
                    nextSkill = tick + Duel.SKILL_EVERY + chance.nextInt(Duel.SKILL_MORE + 1);
                }
            }
            int now = tick & 63;
            if (coming[now] > 0) {
                boolean critical = sure[now] || chance.nextDouble() * 100 < omori.luck();
                if (at.heart > 0 && chance.nextDouble() * 100 < omori.lands()) {
                    at.struck(coming[now] * (critical ? CRITICAL : 1) * varies(chance) + (critical ? omori.critical() : 0), 0, false, tick);
                }
                coming[now] = 0;
                sure[now] = false;
            }
            if (standing(foes) == null) {
                return new double[]{tick, Math.max(1e-6, heart / omori.heart())};
            }
            for (Foe foe : foes) {
                if (foe.heart <= 0) continue;
                Act act = foe.tick(tick, foes, chance);
                if (act == null) continue;
                heart -= flash.takes(act.on(omori, foe.stats)) * varies(chance);
                if (tick < safe) {
                    heart = Math.max(last, heart);
                } else if (heart < last) {
                    if (!armor) {
                        return new double[]{tick, 0};
                    }
                    armor = false;
                    heart = last;
                    safe = tick + PLOT_ARMOR;
                }
            }
        }
        return new double[]{LONGEST, 0};
    }

    /** ...by a player who is no OMORI. */
    private static double[] players(Gear gear, List<Foe> foes, SplittableRandom chance) {
        Duel.Body body = new Duel.Body(gear, 1, true);
        int mine = Math.max(10, Duel.every(gear.swings())), next = chance.nextInt(LATE + 1);
        for (int tick = 0; tick < LONGEST; tick++) {
            body.tick();
            Foe at = standing(foes);
            if (at == null) {
                return new double[]{tick, Math.max(1e-6, body.left())};
            }
            if (tick >= next) {
                next = tick + mine + chance.nextInt(LATE + 1);
                if (chance.nextDouble() < at.rules.sheet.within()) {
                    at.struck(gear.damage() + gear.sharpness(), 0, false, tick);
                    if (standing(foes) == null) {
                        return new double[]{tick, Math.max(1e-6, body.left())};
                    }
                }
            }
            for (Foe foe : foes) {
                if (foe.heart <= 0) continue;
                Act act = foe.tick(tick, foes, chance);
                if (act == null) continue;
                if (act.skill.isOfTheirs()) {
                    body.loses(act.share * act.times);
                } else {
                    body.hurt(act.onOthers());
                }
                if (body.left() <= 0) {
                    return new double[]{tick, 0};
                }
            }
        }
        return new double[]{LONGEST, 0};
    }

    private static double varies(SplittableRandom chance) {
        return 1 + (chance.nextDouble() * 2 - 1) * VARIANCE;
    }
}
