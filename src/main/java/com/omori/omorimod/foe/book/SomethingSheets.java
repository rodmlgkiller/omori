package com.omori.omorimod.foe.book;

import com.omori.omorimod.abyss.AbyssSpawns;
import com.omori.omorimod.deepwell.DeepWellSpawner;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.fear.FearArena;
import com.omori.omorimod.something.ForestSomethings;
import com.omori.omorimod.something.SequenceSomethings;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import com.omori.omorimod.something.SomethingSkill;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The SOMETHINGS (something/SomethingKind): loose in the world, in PYREFLY FOREST, in BLACK SPACE; and the fears, each in its own
 * place (fear/FearArena). Each of them does one of its things on its turn, every three seconds, as often as OMORI's AI picked it:
 * here, so long from one time it does that to the next as it comes to ({@link #turn}).
 */
public final class SomethingSheets {

    /** What each of them does on its turns (something/SomethingMob asks for it by its SomethingSkill). */
    private static final Map<SomethingKind, Map<SomethingSkill, FoeSkill>> TURNS = new EnumMap<>(SomethingKind.class);

    private static final FoeSkill DARK_SHOVE = turn(SomethingKind.SOMETHING_IN_THE_DARK, SomethingSkill.SHOVE, FoeSkill.of("dark_shove"));
    /** In its own place, high up (fear/FearArena): what falling off the landing costs, each time it shoves one off it; the landing giving way. */
    public static final FoeSkill DARK_FALL = its("dark_fall").takes(FearArena.FALL_SHARE).ofTheirs().comesOf(DARK_SHOVE), DARK_CRUMBLES = its("dark_crumbles");

    /** In SOMETHING IN THE WALLS' own room: up into the dark every so long, and one of three things after it, each as often as the others. */
    public static final FoeSkill WALLS_AMBUSH = its("walls_ambush").takes(FearArena.AMBUSH_SHARE).warns(FearArena.AMBUSH_DOWN + FearArena.FALL_TICKS)
                    .busy(FearArena.CLIMB_UP + FearArena.UP_WAIT + FearArena.AMBUSH_DOWN + FearArena.FALL_TICKS).every(3 * FearArena.CLIMB_LAST, 3 * FearArena.CLIMB_FIRST),
            WALLS_CLIMB = its("walls_climb").busy(FearArena.CLIMB_UP + FearArena.UP_WAIT + FearArena.DROP_TICKS).every(3 * FearArena.CLIMB_LAST, 3 * FearArena.CLIMB_FIRST);
    /** ...its BABY SPIDERS: one bite of every two of them, as OMORI gets to them. */
    public static final FoeSkill WALLS_SPIDERS = FoeSkill.of("walls_spiders").takes(SomethingKind.BABY_SPIDER.share(), FearArena.RAIN_MIDDLE).by("baby_spider").brings(FearArena.RAIN_MIDDLE)
            .busy(FearArena.CLIMB_UP + FearArena.UP_WAIT + FearArena.RAIN_TICKS + FearArena.DROP_TICKS).every(3 * FearArena.CLIMB_LAST, 3 * FearArena.CLIMB_FIRST).reaches(0.5F);
    /** ...as each stage of its fight begins; and the last of them. */
    public static final FoeSkill WALLS_SHIELD = its("walls_shield").lasts(FearArena.PHASE_SHIELD), WALLS_LIGHTS = its("walls_lights");
    /** Out of its room, a pair of them out of the walls about it now and then, whatever else it is at. */
    private static final FoeSkill WALLS_CALLS = FoeSkill.of("walls_spiders").takes(SomethingKind.BABY_SPIDER.share(), SomethingMob.CALLS).by("baby_spider").brings(SomethingMob.CALLS)
            .every(SomethingMob.CALLS_EVERY).reaches(0.5F);

    /** In SOMETHING IN THE WATER's own well: a black hand for someone; and the breath its water takes. */
    public static final FoeSkill WATER_HAND = its("water_hand").every(FearArena.GRAB_LAST, FearArena.GRAB_FIRST).lasts(FearArena.GRAB_HOLDS),
            WATER_BREATH = its("water_breath").every(FearArena.BREATH_EVERY);

    static final List<FoeSheet> ALL = List.of(
            lettered(SomethingKind.SALLI,
                    turn(SomethingKind.SALLI, SomethingSkill.SPEED_UP, FoeSkill.of("salli_speed_up").lasts(SomethingMob.FASTER_TICKS)),
                    turn(SomethingKind.SALLI, SomethingSkill.DODGE, FoeSkill.of("salli_dodge").brings(1))),
            lettered(SomethingKind.LILLI,
                    turn(SomethingKind.LILLI, SomethingSkill.SAD_EYES, FoeSkill.of("lilli_sad_eyes").lasts(StatDowns.TICKS))),
            lettered(SomethingKind.DOROTHI,
                    turn(SomethingKind.DOROTHI, SomethingSkill.ATTACK_TWICE, FoeSkill.of("dorothi_twice"))),
            lettered(SomethingKind.NANCI),
            lettered(SomethingKind.MERCI,
                    turn(SomethingKind.MERCI, SomethingSkill.MELODY, FoeSkill.of("merci_melody")),
                    turn(SomethingKind.MERCI, SomethingSkill.SCREAM, FoeSkill.of("merci_scream"))),
            lettered(SomethingKind.CINDI,
                    turn(SomethingKind.CINDI, SomethingSkill.SLAM, FoeSkill.of("cindi_slam"))),
            lettered(SomethingKind.ANGI,
                    turn(SomethingKind.ANGI, SomethingSkill.CRUNCH, FoeSkill.of("angi_crunch"))),
            // (That HEART whatever its level, and the last of it never taken.)
            of(SomethingKind.SOMETHING, turn(SomethingKind.SOMETHING, SomethingSkill.ENGULF, FoeSkill.basic("something_engulf").lasts(SomethingMob.ENGULFED_TICKS)))
                    .heart((float) SomethingMob.SOMETHING_HEART).neverFalls().at(FoePlace.EGG).without(FoeStat.OFTEN, FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_XP),
            fear(SomethingKind.SOMETHING_IN_THE_DARK, blow(SomethingKind.SOMETHING_IN_THE_DARK), DARK_SHOVE,
                    turn(SomethingKind.SOMETHING_IN_THE_DARK, SomethingSkill.REDUCE_ATTACK_ALL, FoeSkill.of("dark_hands").lasts(StatDowns.TICKS)),
                    turn(SomethingKind.SOMETHING_IN_THE_DARK, SomethingSkill.DEFENCE_UP, FoeSkill.of("dark_grows").lasts(StatDowns.TICKS)),
                    DARK_FALL, DARK_CRUMBLES).within(0.9F),
            fear(SomethingKind.SOMETHING_IN_THE_WALLS, blow(SomethingKind.SOMETHING_IN_THE_WALLS),
                    turn(SomethingKind.SOMETHING_IN_THE_WALLS, SomethingSkill.ATTACK_ALL, FoeSkill.of("walls_all")),
                    turn(SomethingKind.SOMETHING_IN_THE_WALLS, SomethingSkill.SPIN_WEB, FoeSkill.of("walls_web").lasts(SomethingMob.WEBS_TICKS)),
                    WALLS_AMBUSH, WALLS_SPIDERS, WALLS_CLIMB, WALLS_SHIELD, WALLS_LIGHTS).doesAt(FoePlace.EGG, WALLS_CALLS).within(0.6F),
            fear(SomethingKind.SOMETHING_IN_THE_WATER, turn(SomethingKind.SOMETHING_IN_THE_WATER, SomethingSkill.WATER_ATTACK, FoeSkill.basic("water_attack")),
                    turn(SomethingKind.SOMETHING_IN_THE_WATER, SomethingSkill.DRAG_DOWN, FoeSkill.of("water_drag").lasts(SomethingMob.DRAGGED_TICKS)),
                    turn(SomethingKind.SOMETHING_IN_THE_WATER, SomethingSkill.WHIRLPOOL, FoeSkill.of("water_whirlpool").lasts(SomethingMob.WHIRLED_TICKS)),
                    WATER_HAND, WATER_BREATH).within(0.6F),
            of(SomethingKind.BABY_SPIDER, turn(SomethingKind.BABY_SPIDER, SomethingSkill.ATTACK, FoeSkill.basic("bite")))
                    .at(FoePlace.CALLED).givesAt(FoePlace.CALLED, 0).at(FoePlace.EGG).without(FoeStat.OFTEN));

    private SomethingSheets() {
    }

    /** What that is of that one's, or null: it does no such thing by itself. */
    @Nullable
    public static FoeSkill of(SomethingKind kind, SomethingSkill skill) {
        return TURNS.getOrDefault(kind, Map.of()).get(skill);
    }

    /**
     * The level of one that is, as it comes, of {@code comes} there (by where it stands: something/ForestSomethings); with levels of
     * its own set there, as far along those as that one is along the ones it comes with.
     */
    public static int level(SomethingKind kind, FoePlace place, int comes) {
        FoeRules rules = FoeRules.of(kind);
        FoeSheet.Home home = rules.sheet.homes().stream().filter(one -> one.place() == place).findFirst().orElseThrow();
        if (!levels(rules, place)) {
            return comes + more(rules);
        }
        int[] two = rules.levels(place);
        float along = home.most() == home.fewest() ? 0.5F : Mth.clamp((comes - home.fewest()) / (float) (home.most() - home.fewest()), 0, 1);
        return Math.round(Mth.lerp(along, two[0], two[1]));
    }

    /** One of those a fear does in its own room alone (fear/FearArena). */
    private static FoeSkill its(String id) {
        return FoeSkill.of(id).only(FoePlace.FEARS, FoePlace.OVERWORLD);
    }

    /** The level of a BABY SPIDER brought by one of that level: the same; with levels of its own set, the nearest of them. */
    public static int brought(int by) {
        return FoeRules.of(SomethingKind.BABY_SPIDER).levelWith(FoePlace.CALLED, by);
    }

    private static boolean levels(FoeRules rules, FoePlace place) {
        return FoeRules.settings().levels(FoeSettings.levels(rules.sheet, place)) != null;
    }

    private static int more(FoeRules rules) {
        return (int) FoeRules.settings().number(FoeSettings.levels(rules.sheet.boss), 0);
    }

    /** One of those it does on its turns: as often as its AI picks it, its blow on its animation's frame. */
    private static FoeSkill turn(SomethingKind kind, SomethingSkill skill, FoeSkill its) {
        int every = kind.every(skill);
        float takes = switch (skill) {
            case REDUCE_ATTACK_ALL, DEFENCE_UP, SPIN_WEB, SPEED_UP, DODGE, SAD_EYES, MELODY -> 0;
            default -> kind.shareOf(skill);
        };
        FoeSkill done = its.takes(takes, skill == SomethingSkill.ATTACK_TWICE ? 2 : 1).fromOne(every, every).warns(kind.strikesAt(skill));
        TURNS.computeIfAbsent(kind, k -> new EnumMap<>(SomethingSkill.class)).put(skill, done);
        return done;
    }

    private static FoeSkill blow(SomethingKind kind) {
        return turn(kind, SomethingSkill.ATTACK, FoeSkill.basic("blow"));
    }

    private static FoeSheet of(SomethingKind kind, FoeSkill... does) {
        String id = kind.name().toLowerCase(Locale.ROOT);
        return (kind.fear() ? FoeSheet.boss(id, kind.id, kind) : FoeSheet.common(id, kind.id, kind)).feelsNothing().does(does);
    }

    /** One of the fears: out of an egg too, where there are others to go after. */
    private static FoeSheet fear(SomethingKind kind, FoeSkill... does) {
        return of(kind, does).at(FoePlace.FEARS).at(FoePlace.OVERWORLD).at(FoePlace.EGG).creatures(Others.ATTACKS);
    }

    /** One of BLACK SPACE's "???", or THE ABYSS's ANGI: wherever else they are met too. Only those of PYREFLY FOREST give anything. */
    private static FoeSheet lettered(SomethingKind kind, FoeSkill... more) {
        List<FoeSkill> does = new ArrayList<>(List.of(more));
        does.addFirst(blow(kind));
        FoeSheet sheet = of(kind, does.toArray(FoeSkill[]::new)).family("something");
        if (kind.common()) {
            int[] levels = ForestSomethings.levels(kind);
            sheet.at(FoePlace.PYREFLY_FOREST, levels[0], levels[1], ForestSomethings.HEART_TIMES, ForestSomethings.SHARE_MOST)
                    .givesAt(FoePlace.PYREFLY_FOREST, ForestSomethings.gives()[0], ForestSomethings.gives()[1], ForestSomethings.TIMES);
        }
        // (Anywhere else it was called up by the place: nothing for it. Out of an egg it is worth CLAMS, as anything beaten.)
        for (FoePlace place : new FoePlace[]{FoePlace.DEEP_WELL, FoePlace.THE_ABYSS, FoePlace.BLACK_SPACE}) {
            sheet.givesAt(place, 0);
        }
        if (kind == SomethingKind.LILLI || kind == SomethingKind.MERCI) {
            sheet.at(FoePlace.DEEP_WELL, DeepWellSpawner.ABYSS_FEWEST, DeepWellSpawner.ABYSS_MOST, DeepWellSpawner.ABYSS_HEART_TIMES, 0);
        }
        if (kind == SomethingKind.LILLI || kind == SomethingKind.MERCI || kind == SomethingKind.ANGI) {
            sheet.at(FoePlace.THE_ABYSS, AbyssSpawns.FEWEST, AbyssSpawns.MOST);
        }
        return sheet.at(FoePlace.BLACK_SPACE, SequenceSomethings.LEVEL, SequenceSomethings.LEVEL, SequenceSomethings.HEART_TIMES, SequenceSomethings.SHARE_MOST)
                .at(FoePlace.EGG);
    }
}
