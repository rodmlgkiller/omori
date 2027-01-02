package com.omori.omorimod.foe.book;

import com.omori.omorimod.crawler.CrawlerKind;
import com.omori.omorimod.foe.FoeMeleeGoal;
import com.omori.omorimod.glitch.GlitchKind;
import com.omori.omorimod.glitch.GlitchSproutMole;
import com.omori.omorimod.glitch.TutorialMoles;

import java.util.List;
import java.util.Locale;

/** The glitches' (glitch/GlitchKind): loose in the Vast Forest, out of the GLITCH RIFTS, in the DEEP WELL; and those only eggs bring. */
public final class GlitchSheets {

    /** A few blocks at once, closer to whoever it is after (glitch/GlitchMob#skip): all but SNALEY. */
    public static final FoeSkill SKIP = FoeSkill.of("skip").fromOne(60, 199).chance(0.6F);

    /** From one dash of a GHOST BUNNY to the next, about (glitch/GlitchGhostBunny: no count of its own, but floating somewhere first). */
    public static final int ROUND_LEAST = 60, ROUND_MOST = 100;

    /** What each does if nothing else. */
    public static final FoeSkill BITE = FoeSkill.basic("bite").every(FoeMeleeGoal.EVERY), BLOW = FoeSkill.basic("blow").every(FoeMeleeGoal.EVERY),
            BURST = FoeSkill.basic("burst").warns(GlitchSproutMole.MAX_SWELL).last(), HUNGRY_HIT = FoeSkill.basic("hungry_hit").every(FoeMeleeGoal.EVERY).lasts(140),
            POISON_ARROW = FoeSkill.basic("poison_arrow").every(50, 75).lasts(80), GHOST_DASH = FoeSkill.basic("ghost_dash").every(ROUND_LEAST, ROUND_MOST).busy(16).reaches(0.55F),
            HEX = FoeSkill.basic("hex").every(60, 90).lasts(100), HOMING = FoeSkill.basic("homing").every(45, 67), BOLT = FoeSkill.basic("bolt").every(40, 60);

    /** ...and what some do besides. */
    public static final FoeSkill VENOM = FoeSkill.of("venom").lasts(100), SHELL = FoeSkill.of("shell"), ELSEWHERE = FoeSkill.of("elsewhere"),
            RUSH = FoeSkill.of("rush").fromOne(50, 99), INK = FoeSkill.of("ink").fromOne(140, 219).lasts(50);

    // (How often each gets to whoever stands there: as FoesTests measured it, "TOLD;" in its log.)
    static final List<FoeSheet> ALL = List.of(
            of(GlitchKind.SPROUT_MOLE, BURST, SKIP).at(FoePlace.FIRST_ONES, 1, 1).givesAt(FoePlace.FIRST_ONES, TutorialMoles.TIMES).at(FoePlace.VAST_FOREST)
                    .at(FoePlace.PYREFLY_FOREST, GlitchKind.BUG_BUNNY.fewestLevel, GlitchKind.BUG_BUNNY.mostLevel)
                    // (Shaken off KING CRAWLER.)
                    .at(FoePlace.CALLED, CrawlerKind.THEIRS, CrawlerKind.THEIRS),
            of(GlitchKind.FOREST_BUNNY, BITE.reaches(0.68F), SKIP).at(FoePlace.VAST_FOREST).at(FoePlace.OLD_SHOE),
            of(GlitchKind.DUST_BUNNY, BITE.reaches(0.77F), SKIP).at(FoePlace.OLD_SHOE),
            of(GlitchKind.GINGERDEAD_MAN, HUNGRY_HIT, SKIP).at(FoePlace.LADDER_RIFTS),
            of(GlitchKind.BUG_BUNNY, BITE, VENOM, SKIP).at(FoePlace.PYREFLY_FOREST),
            of(GlitchKind.POTTED_PLANT, POISON_ARROW, SKIP).at(FoePlace.PYREFLY_FOREST),
            of(GlitchKind.GHOST_BUNNY, GHOST_DASH, SKIP).at(FoePlace.LOST_FOREST),
            of(GlitchKind.FISH_BUNNY, BITE.reaches(0.94F), SKIP).at(FoePlace.SEA_RIFTS).at(FoePlace.DEEP_WELL),
            of(GlitchKind.REVERSE_MERMAID, BLOW.reaches(0.95F), SKIP).at(FoePlace.SEA_RIFTS).at(FoePlace.DEEP_WELL).at(FoePlace.THE_ABYSS),
            of(GlitchKind.MUSSEL, BLOW.reaches(0.92F), SKIP).at(FoePlace.SEA_RIFTS).at(FoePlace.DEEP_WELL),
            // (It swims on past whoever it has bitten, and comes round again.)
            of(GlitchKind.SHARK_FIN, BITE.busy(28).reaches(0.93F), RUSH, SKIP).at(FoePlace.SEA_RIFTS).at(FoePlace.DEEP_WELL).at(FoePlace.THE_ABYSS),
            of(GlitchKind.SNALEY, BITE, INK).at(FoePlace.SEA_RIFTS).at(FoePlace.DEEP_WELL),
            // (Out of an egg alone: nowhere to come out more often, or never.)
            of(GlitchKind.SQUIZZARD, HEX, SKIP).at(FoePlace.EGG).without(FoeStat.OFTEN),
            of(GlitchKind.WATERMELON_MIMIC, HOMING, SHELL, SKIP).at(FoePlace.EGG).without(FoeStat.OFTEN, FoeStat.SPEED),
            of(GlitchKind.SHADY_MOLE, BOLT, SKIP).at(FoePlace.EGG).without(FoeStat.OFTEN),
            of(GlitchKind.RABBIT, BLOW, ELSEWHERE, SKIP).at(FoePlace.EGG).without(FoeStat.OFTEN));

    private GlitchSheets() {
    }

    private static FoeSheet of(GlitchKind kind, FoeSkill basic, FoeSkill... more) {
        return FoeSheet.common(kind.name().toLowerCase(Locale.ROOT), kind.id, kind).does(basic.takes(kind.share)).does(more);
    }
}
