package com.omori.omorimod.foe.book;

import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What the settings (omori-foes.toml: foe/book/FoesConfig) make of one of OMORI's enemies: what its code asks, instead of going
 * by its own numbers alone. With nothing set every answer is the number it was asked with. Its own settings, and those for all
 * the bosses or for all the rest, together (foe/book/FoeStat#with).
 */
public final class FoeRules {

    /** One of OMORI's enemies that is there as it is told of a change in them. */
    public interface Ruled {
        void rulesChanged();
    }

    private static volatile FoeSettings settings = FoeSettings.AS_IT_COMES;
    private static volatile Map<FoeSheet, FoeRules> now = new ConcurrentHashMap<>();

    public final FoeSheet sheet;
    private final double[] stats = new double[FoeStat.values().length];
    private final Others others, creatures;
    @Nullable
    private final Emotion emotion;
    /** {the fewest, the most}, in each of its homes. */
    private final int[][] levels;
    /** ...and wherever else: as in the first of them where it is of its kind's own. */
    private int[] elsewhere;
    private final int more;
    /** Of each thing it does: whether it does (0: no), then its knobs in their order. */
    private final Map<String, double[]> skills = new HashMap<>();
    /** Those whose blows it sets on one (FoeSkill#by), as they are set themselves. */
    private final Map<String, FoeRules> theirs = new HashMap<>();

    public FoeRules(FoeSettings set, FoeSheet sheet) {
        this.sheet = sheet;
        String own = FoeSettings.of(sheet), group = FoeSettings.group(sheet.boss);
        for (FoeStat stat : FoeStat.values()) {
            stats[stat.ordinal()] = !sheet.has(stat) ? stat.comes : stat.with(set.number(FoeSettings.stat(group, stat), stat.comes), set.number(FoeSettings.stat(own, stat), stat.comes));
        }
        others = set.withOthers(sheet);
        creatures = set.withCreatures(sheet);
        emotion = set.itsEmotion(sheet);
        more = (int) set.number(FoeSettings.levels(sheet.boss), 0);
        levels = new int[sheet.homes().size()][];
        for (int i = 0; i < levels.length; i++) {
            FoeSheet.Home home = sheet.homes().get(i);
            int[] two = set.levels(FoeSettings.levels(sheet, home.place()));
            levels[i] = between(two == null ? home.fewest() : two[0], two == null ? home.most() : two[1]);
            if (elsewhere == null && home.fewest() == sheet.kind.fewestLevel() && home.most() == sheet.kind.mostLevel()) {
                elsewhere = levels[i];
            }
        }
        if (elsewhere == null) {
            elsewhere = between(sheet.kind.fewestLevel(), sheet.kind.mostLevel());
        }
        for (FoeSkill skill : sheet.skills()) {
            double[] its = new double[1 + FoeSkill.Knob.values().length];
            its[0] = skill.always() || set.yes(FoeSettings.does(sheet, skill), true) ? 1 : 0;
            for (FoeSkill.Knob knob : FoeSkill.Knob.values()) {
                its[1 + knob.ordinal()] = set.number(FoeSettings.knob(sheet, skill, knob), 1);
            }
            skills.put(skill.id(), its);
            FoeSheet by = skill.by().isEmpty() ? null : FoeBook.of(skill.by());
            if (by != null) {
                theirs.put(skill.by(), new FoeRules(set, by));
            }
        }
    }

    private int[] between(int fewest, int most) {
        int a = Mth.clamp(fewest + more, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL), b = Mth.clamp(most + more, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL);
        return new int[]{Math.min(a, b), Math.max(a, b)};
    }

    // ---------------------------------------------------------------- those there are now

    /** As it is set now. */
    public static FoeRules of(FoeSheet sheet) {
        return now.computeIfAbsent(sheet, its -> new FoeRules(settings, its));
    }

    public static FoeRules of(FoeKind kind) {
        return of(FoeBook.of(kind));
    }

    /** All that is set now. */
    public static FoeSettings settings() {
        return settings;
    }

    /** From now on, these; told to those that are there, if a world is open. */
    static void use(FoeSettings set) {
        boolean changed = !set.equals(settings);
        settings = set;
        now = new ConcurrentHashMap<>();
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (changed && server != null) {
            server.execute(() -> tell(server));
        }
    }

    private static void tell(MinecraftServer server) {
        for (ServerLevel level : server.getAllLevels()) {
            List<Ruled> there = new ArrayList<>();
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Ruled ruled) there.add(ruled);
            }
            there.forEach(Ruled::rulesChanged);
        }
    }

    // ---------------------------------------------------------------- its numbers

    /** How many times what it comes with (DEFENSE: the part of a hit it does not feel). */
    public float times(FoeStat stat) {
        return (float) stats[stat.ordinal()];
    }

    /** How it is with the players who are no OMORI. */
    public Others others() {
        return others;
    }

    /** ...and with whatever else is alive. */
    public Others creatures() {
        return creatures;
    }

    /** The emotion it comes with, or null: as it comes. */
    @Nullable
    public Emotion emotion() {
        return emotion;
    }

    /** What its fight gives an OMORI who has won it. */
    public int exp(int comes) {
        return Math.round(comes * times(FoeStat.EXP));
    }

    public int clams(int comes) {
        return Math.round(comes * times(FoeStat.CLAMS));
    }

    /** {the fewest, the most} of the OMORI levels it is of there (not one of its homes: its kind's). */
    public int[] levels(FoePlace place) {
        for (int i = 0; i < levels.length; i++) {
            if (sheet.homes().get(i).place() == place) {
                return levels[i].clone();
            }
        }
        return elsewhere.clone();
    }

    /** That of one another of OMORI's enemies brings with it there: {@code bringer}'s, within its own only where those are set. */
    public int levelWith(FoePlace place, int bringer) {
        int[] two = levels(place);
        for (FoeSheet.Home home : sheet.homes()) {
            if (home.place() == place && home.fewest() == two[0] && home.most() == two[1]) {
                return bringer;
            }
        }
        return within(place, bringer);
    }

    /** One of them, whichever. */
    public int level(FoePlace place, RandomSource random) {
        int[] two = levels(place);
        return two[0] + random.nextInt(two[1] - two[0] + 1);
    }

    /** That of one made for an OMORI of that level (the strongest there): theirs, or the nearest of its own; so many more, if that is set for all. */
    public int level(FoePlace place, int strongest) {
        return within(place, strongest + more);
    }

    /** The nearest of them to that one. */
    public int within(FoePlace place, int level) {
        int[] two = levels(place);
        return Mth.clamp(level, two[0], two[1]);
    }

    // ---------------------------------------------------------------- what it does

    private double knob(FoeSkill skill, FoeSkill.Knob knob) {
        double[] its = skills.get(skill.id());
        return its == null ? 1 : its[1 + knob.ordinal()];
    }

    /** Whether it does that at all. */
    public boolean may(FoeSkill skill) {
        double[] its = skills.get(skill.id());
        return its == null || its[0] > 0;
    }

    /** How many times what it takes (or gives back) as it comes. */
    public float power(FoeSkill skill) {
        return (float) knob(skill, FoeSkill.Knob.POWER);
    }

    /** ...of what it does if nothing else (OmoriFoe#damageTo counts it). */
    public float basicPower() {
        FoeSkill basic = sheet.basic();
        return basic == null ? 1 : power(basic);
    }

    /** That long a wait between two of those. */
    public int waitBasic(int ticks) {
        FoeSkill basic = sheet.basic();
        return basic == null ? wait(ticks) : wait(basic, ticks);
    }

    /** The HEART a blow of it takes, of an OMORI of its level (before {@link FoeStat#DAMAGE}: OmoriFoe#damageTo counts that). */
    public float share(FoeSkill skill) {
        return skill.share() * power(skill);
    }

    /** Whoever lands the blows of it: itself, or one it brings. */
    private FoeRules by(FoeSkill skill) {
        return theirs.getOrDefault(skill.by(), this);
    }

    /** ...with no more than any of its blows takes in that place, at that level of its. */
    public double share(FoeSkill skill, FoePlace place, int level) {
        double share = share(skill) * sheet.grown(level);
        return capped(skill, place, level) ? sheet.home(place).shareMost() : share;
    }

    /** Whether it takes no more there than any of its blows may, whatever it is set to. */
    public boolean capped(FoeSkill skill, FoePlace place, int level) {
        FoeSheet.Home home = sheet.home(place);
        return home != null && home.shareMost() > 0 && share(skill) * sheet.grown(level) > home.shareMost();
    }

    /** How many times what it takes it does, past that: the DAMAGE of whoever lands it ({@code other}: on one who is no OMORI). */
    public double damage(FoeSkill skill, boolean other) {
        FoeRules by = by(skill);
        return by.times(FoeStat.DAMAGE) * (other ? by.times(FoeStat.OTHERS_DAMAGE) : 1);
    }

    /** What a blow of its that took all the HEART of an OMORI of its level, that one, would do to one who is none, before their armor. */
    public double minecraft(FoeSkill skill, int level) {
        com.omori.omorimod.foe.FoeKind kind = by(skill).sheet.kind;
        return (skill.onOthers() > 0 ? skill.onOthers() / skill.share() : kind.minecraftDamage() / Math.max(0.01, kind.share())) * sheet.harder(level);
    }

    /** How many blows there are of it each time, if all of them land. */
    public int blows(FoeSkill skill) {
        return skill.apart() > 0 ? Math.max(0, lasts(skill, skill.lasts()) - 1) / skill.apart() : skill.blows();
    }

    /** How long it is at it (ticks): its warning as set, and so much longer as it lasts longer, where its blows come as long as it does. */
    public int busy(FoeSkill skill) {
        return skill.busy() - skill.warning() + warning(skill) + (skill.apart() > 0 ? lasts(skill, skill.lasts()) - skill.lasts() : 0);
    }

    /** The part of its HEART it gives back. */
    public float heals(FoeSkill skill) {
        return skill.heals() * power(skill);
    }

    /** How many it brings with it, or lets go of. */
    public int many(FoeSkill skill) {
        return many(skill, skill.brings());
    }

    /** ...where as it comes they would be {@code comes}. */
    public int many(FoeSkill skill, int comes) {
        double times = knob(skill, FoeSkill.Knob.MANY);
        return times == 1 || comes <= 0 ? comes : times == 0 ? 0 : Math.max(1, (int) Math.round(comes * times));
    }

    /** That long a wait, before the next time it does that. */
    public int wait(FoeSkill skill, int ticks) {
        return ticks(ticks, times(FoeStat.WAITS) * knob(skill, FoeSkill.Knob.WAIT));
    }

    /** That long a wait between whatever it does and whatever comes next. */
    public int wait(int ticks) {
        return ticks(ticks, times(FoeStat.WAITS));
    }

    /**
     * How many times as often as it comes it does that, of what it picks by chance and does not wait for: half as often, its
     * wait twice as long (0: never).
     */
    public float often(FoeSkill skill) {
        return may(skill) ? (float) (1 / knob(skill, FoeSkill.Knob.WAIT)) : 0;
    }

    /** How long it is seen coming (ticks). */
    public int warning(FoeSkill skill) {
        return warning(skill, skill.warning());
    }

    /** ...that part of it. */
    public int warning(FoeSkill skill, int ticks) {
        double times = times(FoeStat.WARNINGS) * knob(skill, FoeSkill.Knob.WARNING);
        return times == 1 ? ticks : (int) Math.round(ticks * times);
    }

    /** How long what it leaves lasts. */
    public int lasts(FoeSkill skill, int ticks) {
        double times = knob(skill, FoeSkill.Knob.LASTS);
        return times == 1 ? ticks : (int) Math.round(ticks * times);
    }

    // ---------------------------------------------------------------- which of them comes out

    /**
     * How many of {@code kinds} (each as many times as it comes out more often than the rest) come out now, when one of them
     * would as they come, each one's own {@link FoeStat#OFTEN} counted: one of them more often, or never, and the rest as
     * often as they did.
     */
    public static int coming(FoeKind[] kinds, RandomSource random) {
        float often = 0;
        for (FoeKind kind : kinds) {
            often += of(kind).times(FoeStat.OFTEN);
        }
        float many = kinds.length == 0 ? 1 : often / kinds.length;
        int whole = (int) many;
        return whole + (random.nextFloat() < many - whole ? 1 : 0);
    }

    /** Which of them, or null if none of them ever does. */
    @Nullable
    public static <K extends FoeKind> K which(K[] kinds, RandomSource random) {
        float all = 0;
        for (K kind : kinds) {
            all += of(kind).times(FoeStat.OFTEN);
        }
        float at = random.nextFloat() * all;
        for (K kind : kinds) {
            at -= of(kind).times(FoeStat.OFTEN);
            if (at < 0) {
                return kind;
            }
        }
        return null;
    }

    /** The level of the strongest OMORI among those (0: none): a boss's, within its own ({@link #level(FoePlace, int)}). */
    public static int strongest(Collection<? extends Player> players) {
        return players.stream().filter(JuiceUtil::isOmori).mapToInt(OmoriExp::getLevel).max().orElse(0);
    }

    /** (At least one, unless there was none.) */
    private static int ticks(int ticks, double times) {
        return times == 1 || ticks <= 0 ? ticks : Math.max(1, (int) Math.round(ticks * times));
    }
}
