package com.omori.omorimod.foe.book;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.FoeKind;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.stats.OmoriStats;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One of OMORI's enemies as it comes, for the settings, the screen and the fights reckoned with it: who it is, where it is
 * met and of which levels there, what it does. Its HEART, its blows and what it gives are its kind's (foe/FoeKind). Written
 * once, as the game starts (foe/book/FoeBook), from the numbers its own code goes by.
 */
public final class FoeSheet {

    /**
     * Somewhere it is met, and the OMORI levels it is of there; {@code times} the HEART it has elsewhere, none of its blows
     * taking more than {@code most} of an OMORI's (0: as they are).
     */
    public record Home(FoePlace place, int fewest, int most, float times, float shareMost) {
    }

    /** What beating it gives at one place, otherwise than elsewhere: its own EXP and CLAMS (-1: its kind's), and all it gives so many times over (0: nothing). */
    private record Given(int exp, int clams, int times) {
    }

    /** The most health a mob has in Minecraft (more HEART is so much less of each hit: foe/OmoriFoe#heartScale). */
    private static final float MOST_HEALTH = 1024;

    /** In omori-foes.toml, in the texts and its picture's name. */
    public final String id;
    /** What it is called: its entity's, or a name of the texts'. */
    private final String name;
    public final FoeKind kind;
    public final boolean boss;
    private final List<Home> homes = new ArrayList<>();
    private final List<FoeSkill> skills = new ArrayList<>();
    private final Set<FoeStat> stats = EnumSet.allOf(FoeStat.class);
    private final List<String> with = new ArrayList<>();
    /** Those of them it brings with it, and what it does that says how many there are (null: one). */
    private final Map<String, FoeSkill> brought = new HashMap<>();
    private Others others = Others.ATTACKS, creatures;
    /** What it gives as a fight of its own gives it (-1: its kind's). */
    private int exp = -1, clams = -1;
    private final Map<FoePlace, Given> given = new EnumMap<>(FoePlace.class);
    private final Map<FoePlace, Map<String, FoeSkill>> otherwise = new EnumMap<>(FoePlace.class);
    /** Its HEART, if it is the same at any level (0: its kind's hits of an OMORI's of its level). */
    private float heart;
    /** The level its blows are told at, if it is as strong as an OMORI of its level (0: it is not; {@link #asOmori}). */
    private int toldAt;
    /** The part of the time it can be got at (foe/book/FoeSheet#within). */
    private float within = 1;
    /** The part that gets to it of an OMORI's basic hits, and of any other blow ({@link #feels}). */
    private float cuts = 1, rest = 1;
    private String family = "";
    /** Whether it can feel anything; whether it can be beaten. */
    private boolean feels = true, falls = true;
    /** Whether only an OMORI can beat it. */
    private boolean onlyOmori;

    private FoeSheet(String id, String name, FoeKind kind, boolean boss) {
        this.id = id;
        this.name = name;
        this.kind = kind;
        this.boss = boss;
        // (Coming out among others, seeing so far, what else is alive there: those loose in the world.)
        if (boss) {
            stats.remove(FoeStat.OFTEN);
            stats.remove(FoeStat.SIGHT);
        } else {
            creatures = Others.ATTACKS;
        }
    }

    /** One of those that are met by the dozen; {@code entity}: whose name it has. */
    public static FoeSheet common(String id, String entity, FoeKind kind) {
        return new FoeSheet(id, "entity." + OmoriMod.MOD_ID + "." + entity, kind, false);
    }

    /** One that is fought for its own sake, its bar over the screen. */
    public static FoeSheet boss(String id, String entity, FoeKind kind) {
        return new FoeSheet(id, "entity." + OmoriMod.MOD_ID + "." + entity, kind, true);
    }

    /** One with a name of the texts' ("foes.omori.name." + its id) and not an entity's. */
    public static FoeSheet named(String id, FoeKind kind, boolean boss) {
        return new FoeSheet(id, "foes." + OmoriMod.MOD_ID + ".name." + id, kind, boss);
    }

    /** Met there, of these levels. */
    public FoeSheet at(FoePlace place, int fewest, int most) {
        return at(place, fewest, most, 1, 0);
    }

    /** ...and otherwise than elsewhere (see {@link Home}). */
    public FoeSheet at(FoePlace place, int fewest, int most, float times, float shareMost) {
        homes.add(new Home(place, fewest, most, times, shareMost));
        return this;
    }

    /** That HEART, whatever its level. */
    public FoeSheet heart(float heart) {
        this.heart = heart;
        return this;
    }

    /**
     * It is an OMORI as any (OMORI?): with the HEART one of its level has, each blow taking of one of its own level what an
     * OMORI's does. What its skills are said to take is so at level {@code told} ({@link #grown}).
     */
    public FoeSheet asOmori(int told) {
        toldAt = told;
        return this;
    }

    /** ...of its kind's. */
    public FoeSheet at(FoePlace place) {
        return at(place, kind.fewestLevel(), kind.mostLevel());
    }

    public FoeSheet does(FoeSkill... its) {
        skills.addAll(List.of(its));
        return this;
    }

    /** ...that one otherwise there than elsewhere (the same of it to set: one of the same name). */
    public FoeSheet doesAt(FoePlace place, FoeSkill its) {
        otherwise.computeIfAbsent(place, there -> new HashMap<>()).put(its.id(), its);
        return this;
    }

    /** What of it there is no setting: nothing of it would change. */
    public FoeSheet without(FoeStat... none) {
        List.of(none).forEach(stats::remove);
        return this;
    }

    /** How it is, as it comes, with a player who is no OMORI. */
    public FoeSheet others(@Nullable Others others) {
        this.others = others;
        return this;
    }

    /** ...and with whatever else is alive (null: there is nothing else where it is). */
    public FoeSheet creatures(@Nullable Others creatures) {
        this.creatures = creatures;
        return this;
    }

    /** What beating it gives an OMORI, given by its fight. */
    public FoeSheet gives(int exp, int clams) {
        this.exp = exp;
        this.clams = clams;
        return this;
    }

    /** ...at that place, otherwise than elsewhere: its kind's so many times over (0: nothing at all). */
    public FoeSheet givesAt(FoePlace place, int times) {
        return givesAt(place, -1, -1, times);
    }

    /** ...that EXP and those CLAMS, so many times over. */
    public FoeSheet givesAt(FoePlace place, int exp, int clams, int times) {
        given.put(place, new Given(exp, clams, times));
        return this;
    }

    /** Fought together with these others (their sheets' ids): a fight with it is one with all of them. */
    public FoeSheet with(String... others) {
        with.addAll(List.of(others));
        return this;
    }

    /**
     * It brings that one with it (its sheet's id), as many as {@code as} of what it does says (null: one): fought by its side,
     * and gone as it falls.
     */
    public FoeSheet brings(String other, @Nullable FoeSkill as) {
        with.add(other);
        brought.put(other, as);
        return this;
    }

    /**
     * The part of a fight with it that one who knows what they are about has it within reach of a knife, and open to it: less of
     * one that keeps off, flies or shuts itself up. What the fights with it are reckoned by (balance/FoeDuel).
     */
    public FoeSheet within(float part) {
        this.within = part;
        return this;
    }

    /**
     * The part of them that gets to it, as it comes: of an OMORI's basic hits ({@code cuts}: STRANGER feels a share of each, and
     * turns many aside) and of everything else ({@code rest}: an OMORI's skills, the blows of whoever is none, past the DEFENSE it
     * has). Reckoned with as {@link #within} is. (One that is an OMORI as any, {@link #asOmori}, has an OMORI's DEFENSE already.)
     */
    public FoeSheet feels(float cuts, float rest) {
        this.cuts = cuts;
        this.rest = rest;
        return this;
    }

    /** One of several of a kind, next to each other where they are listed. */
    public FoeSheet family(String family) {
        this.family = family;
        return this;
    }

    /** It feels nothing: NEUTRAL always, no emotion to come with. */
    public FoeSheet feelsNothing() {
        feels = false;
        return this;
    }

    /** Nobody but an OMORI brings it down: to whoever is none it never falls. */
    public FoeSheet fallsToOmori() {
        onlyOmori = true;
        return this;
    }

    /** It is not to be beaten, whatever is done to it. */
    public FoeSheet neverFalls() {
        falls = false;
        return this;
    }

    // ---------------------------------------------------------------- read

    public List<Home> homes() {
        return homes;
    }

    /** Where it is first met: what it is listed under. */
    public FoePlace home() {
        return homes.isEmpty() ? FoePlace.EGG : homes.getFirst().place;
    }

    /** All it does, wherever. */
    public List<FoeSkill> skills() {
        return skills;
    }

    /** What it does there, as it does it there: some things are done only in a room of its own. */
    public List<FoeSkill> skills(FoePlace place) {
        Map<String, FoeSkill> there = otherwise.getOrDefault(place, Map.of());
        return skills.stream().map(skill -> there.getOrDefault(skill.id(), skill)).filter(skill -> skill.isAt(place)).toList();
    }

    /** That one of them as it does it there, or null: not there. */
    @Nullable
    public FoeSkill skill(FoePlace place, FoeSkill its) {
        return skills(place).stream().filter(skill -> skill.id().equals(its.id())).findFirst().orElse(null);
    }

    /** Where it is met there (how hard it is there, otherwise than elsewhere), or null: that is none of its homes. */
    @Nullable
    public Home home(FoePlace place) {
        return homes.stream().filter(home -> home.place == place).findFirst().orElse(null);
    }

    /** How it is with the players who are no OMORI, as it comes; null: it does nothing to anybody itself (a part of another). */
    @Nullable
    public Others others() {
        return others;
    }

    @Nullable
    public Others creatures() {
        return creatures;
    }

    /** What it does if nothing else, or null. */
    @Nullable
    public FoeSkill basic() {
        return skills.stream().filter(FoeSkill::always).findFirst().orElse(null);
    }

    /** Whether the emotion it comes with can be set: one of those that come with any. */
    public boolean anyEmotion() {
        return !boss && feels;
    }

    /** Whether it can be beaten at all ({@code other}: by one who is no OMORI). */
    public boolean falls(boolean other) {
        return falls && !(other && onlyOmori);
    }

    public List<String> with() {
        return with;
    }

    /** How many of that one of them there are in a fight with it, as set. */
    public int with(String other, FoeRules rules) {
        FoeSkill as = brought.get(other);
        return as == null ? 1 : rules.may(as) ? rules.many(as) : 0;
    }

    /** Whether those it is fought with are there for it, and gone with it. */
    public boolean leads() {
        return !brought.isEmpty();
    }

    public float within() {
        return within;
    }

    /** What part gets to it of an OMORI's basic hits ({@code cut}), or of any other blow: {@link #feels}. */
    public float felt(boolean cut) {
        return cut ? cuts : rest;
    }

    public String family() {
        return family;
    }

    /** Its HEART, at that level (its kind's: a home may have it otherwise). */
    public float heart(int level) {
        return heart > 0 ? heart : toldAt > 0 ? OmoriStats.defaultsForLevel(level).heart() : kind.hits() * OmoriFoe.omoriHit(OmoriStats.defaultsForLevel(level));
    }

    /** Whether it is an OMORI as any of its level ({@link #asOmori}): what an OMORI's DEFENSE makes of a blow it makes of one on it. */
    public boolean isOmori() {
        return toldAt > 0;
    }

    /**
     * How many times what its blows are said to take of the HEART of an OMORI of its level they take at that one (1, but for an
     * OMORI as any: past the DEFENSE of another of its level its cuts take the same few points whatever it is, and its skills and
     * follow-ups fewer the older the two are; the whole of them as its tests measured it at levels 15, 30 and 50, three times).
     */
    public float grown(int level) {
        return toldAt <= 0 || toldAt == level ? 1 : (float) Math.pow(OmoriStats.defaultsForLevel(toldAt).heart() / (double) OmoriStats.defaultsForLevel(level).heart(), 1.8);
    }

    /**
     * How many times what is said of its blows on whoever is no OMORI, so much of that share ({@link #grown}), they are at that level
     * (1, but for an OMORI as any: on them they grow as its ATTACK does).
     */
    public float harder(int level) {
        return toldAt <= 0 || toldAt == level ? 1
                : OmoriFoe.omoriHit(OmoriStats.defaultsForLevel(level)) / OmoriFoe.omoriHit(OmoriStats.defaultsForLevel(toldAt)) / grown(level);
    }

    /** Whether that number of its can be set. */
    public boolean has(FoeStat stat) {
        return stats.contains(stat) && (stat != FoeStat.WARNINGS || skills.stream().anyMatch(skill -> skill.warning() > 0));
    }

    /**
     * {EXP, CLAMS} an OMORI with no charm gets for beating it there at that level, NEUTRAL, as it comes: what it gave in OMORI,
     * the CLAMS anything beaten is worth (clams/ClamsUtil#worth; not of one whose fight gives it all), and an EXP for each point
     * of Minecraft's it leaves, which is all the EXP there is down in the DEEP WELL and THE ABYSS.
     */
    public int[] gives(FoePlace place, int level) {
        Given there = given.get(place);
        int times = there == null ? 1 : there.times;
        if (times == 0 || !falls || !stats.contains(FoeStat.EXP) && !stats.contains(FoeStat.CLAMS)) {
            return new int[2];
        }
        boolean fight = exp >= 0;
        int[] its = there != null && there.exp >= 0 ? new int[]{there.exp, there.clams} : fight ? new int[]{exp, clams}
                : kind.gives(com.omori.omorimod.emotion.Emotion.NEUTRAL, level);
        Home home = home(place);
        float heart = heart(level) * (home == null ? 1 : home.times);
        int worth = fight ? 0 : Math.max(1, Math.round(Math.min(MOST_HEALTH, heart) / 2));
        boolean below = !fight && (place == FoePlace.DEEP_WELL || place == FoePlace.THE_ABYSS);
        return new int[]{((below ? 0 : its[0]) + kind.orbs()) * times, (its[1] + worth) * times};
    }

    public Component title() {
        return Component.translatable(name);
    }

    /** A line or two on who it is. */
    public Component about() {
        return Component.translatable("foes." + OmoriMod.MOD_ID + ".about." + id);
    }

    /** What the screen shows of it: a picture 64 pixels wide and as many high. */
    public ResourceLocation picture() {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/gui/foes/" + id + ".png");
    }

    @Override
    public String toString() {
        return id;
    }
}
