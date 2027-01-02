package com.omori.omorimod.foe.book;

import com.omori.omorimod.stranger.CactusField;
import com.omori.omorimod.stranger.Gladius;
import com.omori.omorimod.stranger.Roses;
import com.omori.omorimod.stranger.StrangerBrain;
import com.omori.omorimod.stranger.StrangerCall;
import com.omori.omorimod.stranger.StrangerCocoon;
import com.omori.omorimod.stranger.StrangerConfig;
import com.omori.omorimod.stranger.StrangerDuel;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.stranger.StrangerKind;
import com.omori.omorimod.stranger.StrangerLastStand;
import com.omori.omorimod.stranger.StrangerLittleOne;
import com.omori.omorimod.stranger.StrangerSunflower;
import com.omori.omorimod.stranger.SunflowerPatch;
import com.omori.omorimod.stranger.Tulips;
import com.omori.omorimod.stranger.WiltedVines;
import com.omori.omorimod.twoside.MirrorBrain;
import com.omori.omorimod.twoside.MirrorFight;
import com.omori.omorimod.twoside.MirrorKind;
import com.omori.omorimod.twoside.MirrorOmori;

import java.util.List;

/**
 * STRANGER (stranger/) and OMORI? (twoside/): the two that are fought as a player is, none of OMORI's other enemies' kind
 * (foe/OmoriFoe).
 */
public final class StrangerSheets {

    /** (All STRANGER's blows are STRESSED OUT's.) */
    private static final float ATTACK = StrangerKind.ATTACK;
    /** As many vines a call, and rose bushes, most often. */
    private static final int VINES_COME = (WiltedVines.LEAST + WiltedVines.MOST) / 2, ROSES_COME = (Roses.LEAST + Roses.MOST) / 2;

    /** Its attack and how it parries OMORI's; its tendril after it, its second phase's. */
    public static final FoeSkill SHEARS = FoeSkill.basic("stranger_shears").takes(StrangerFight.SHEARS * ATTACK).warns(StrangerDuel.STRIKE)
                    .busy(StrangerDuel.STRIKE + StrangerDuel.LATE + StrangerDuel.RECOVERS).every(StrangerBrain.HITS - StrangerDuel.RECOVERS),
            PARRY = FoeSkill.of("stranger_parry"),
            TENDRIL = FoeSkill.of("stranger_tendril").takes(StrangerFight.LASH * ATTACK).warns(StrangerDuel.STRIKE)
                    .busy(StrangerDuel.STRIKE + StrangerDuel.LASH_ENDS).every(400, 600);

    /** What it spends its JUICE on. */
    public static final FoeSkill VINES = FoeSkill.of("stranger_vines").takes(StrangerFight.VINE * ATTACK, VINES_COME).brings(VINES_COME).warns(WiltedVines.TELEGRAPH)
                    .busy(WiltedVines.TELEGRAPH + VINES_COME * (WiltedVines.APART + WiltedVines.APART_MORE / 2))
                    .every(StrangerBrain.EVERY, StrangerBrain.EVERY + StrangerBrain.EVERY_MORE).lasts(StrangerFight.BLEEDS),
            GLADIUS = FoeSkill.of("stranger_gladius").takes(StrangerFight.GLADIUS * ATTACK).warns(Gladius.MARKED).busy(StrangerBrain.GLADIUS_CALLS)
                    .every(StrangerBrain.GLADIUS_EVERY, StrangerBrain.GLADIUS_EVERY + StrangerBrain.GLADIUS_EVERY_MORE).lasts(Gladius.STANDS),
            ROSES = FoeSkill.of("stranger_roses").takes(StrangerFight.ROSE * ATTACK).brings(ROSES_COME).warns(Roses.MARKED).busy(StrangerBrain.ROSE_CALLS)
                    .every(StrangerBrain.ROSE_EVERY, StrangerBrain.ROSE_EVERY + StrangerBrain.ROSE_EVERY_MORE).lasts(Roses.GRIPS),
            TULIPS = FoeSkill.of("stranger_tulips").takes(StrangerFight.TULIPS * ATTACK).warns(Tulips.MARKS).busy(StrangerBrain.TULIPS_CALLS)
                    .every(StrangerBrain.TULIPS_EVERY, StrangerBrain.TULIPS_EVERY + StrangerBrain.TULIPS_EVERY_MORE),
            SUNFLOWERS = FoeSkill.of("stranger_sunflowers").takes(StrangerFight.PETAL * ATTACK, StrangerSunflower.PETALS).brings(SunflowerPatch.MOST_FLOWERS)
                    .warns(StrangerSunflower.WINDUP).busy(StrangerBrain.SUNFLOWERS_CALLS)
                    .every(StrangerBrain.SUNFLOWERS_EVERY, StrangerBrain.SUNFLOWERS_EVERY + StrangerBrain.SUNFLOWERS_EVERY_MORE).lasts(StrangerSunflower.STANDS),
            CACTI = FoeSkill.of("stranger_cacti").takes(StrangerFight.CACTUS * ATTACK).brings(CactusField.SCATTERED).warns(CactusField.MARKS)
                    .busy(StrangerBrain.CACTI_CALLS)
                    .every(StrangerBrain.CACTI_EVERY, StrangerBrain.CACTI_EVERY + StrangerBrain.CACTI_EVERY_MORE).lasts(CactusField.STANDS);

    /** Its JUICE spent, or its HEART in danger; their clash. */
    public static final FoeSkill REMEDY = FoeSkill.of("stranger_remedy").heals(StrangerDuel.HEALS_SHARE - StrangerFight.FLOOR_SHARE).warns(StrangerDuel.TIRED)
                    .busy(StrangerDuel.TIRED + StrangerDuel.HERBAL).every(1200, 1800),
            COCOON = FoeSkill.of("stranger_cocoon").takes(StrangerFight.CACTUS * ATTACK).warns(StrangerCocoon.FUSE).reaches(0),
            CLASH = FoeSkill.of("stranger_clash").takes(StrangerDuel.STAB_SHARE).reaches(0);

    /** Its second phase's call, and its end. */
    public static final FoeSkill LITTLE_ONES = FoeSkill.of("stranger_little_ones").heals(StrangerLittleOne.HEART / StrangerConfig.HEART_DEFAULT)
                    .brings(StrangerCall.MOST_LITTLE).every(StrangerSunflower.SHAKES_EVERY).reaches(0.1F),
            SOMETHINGS = FoeSkill.of("stranger_somethings").brings(StrangerCall.MOST_SOMETHINGS),
            LAST_STAND = FoeSkill.of("stranger_last_stand").takes(StrangerLastStand.SHARE_ONE * ATTACK).reaches(0);

    /**
     * (Nothing for beating it but what comes after: the story's. What gets to it of OMORI's: of a basic hit a fifth, three of each
     * four turned aside, and in its second phase two fifths, rather more than half of them turned aside; with what the clashes it
     * loses take, and its half-way one, told as so much more of each. Of all else, what the DEFENSE of an OMORI of its level leaves.
     * Whoever is no OMORI never gets it out of its first phase: what ends that is between it and an OMORI.)
     */
    public static final FoeSheet STRANGER = FoeSheet.named("stranger", StrangerKind.STRANGER, true).at(FoePlace.CHURCH).at(FoePlace.EGG)
            .heart((float) StrangerConfig.HEART_DEFAULT).gives(0, 0).without(FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_XP).within(0.4F).feels(0.165F, 0.05F).fallsToOmori()
            .does(SHEARS, PARRY, TENDRIL, VINES, GLADIUS, ROSES, TULIPS, SUNFLOWERS, CACTI, REMEDY, COCOON, CLASH, LITTLE_ONES, SOMETHINGS, LAST_STAND);

    /**
     * OMORI?: what an OMORI does, by an OMORI's own rules (its JUICE, its ENERGY, how long each skill is not to be had again): what
     * is set of it is on top of those, and how often it does each, as its tests measure it in a fight. (Its knife's wait: how soon
     * an OMORI of its level's is ready again. Within reach: what part of an OMORI's swings lands on it. Of its snacks the fights told
     * count few, which tip an even one: whoever fights it has theirs too, and those are not told of.)
     */
    public static final FoeSkill MIRROR_KNIFE = FoeSkill.basic("mirror_knife").takes(MirrorKind.KNIFE).warns(MirrorBrain.REACTS).fromOne(24, 44),
            MIRROR_SKILLS = FoeSkill.of("mirror_skills").takes(MirrorKind.SKILL, 3).onOthers(MirrorKind.SKILL_HIT).busy(24)
                    .every(MirrorBrain.SKILLS_APART * 2 / 3, MirrorBrain.SKILLS_APART * 4 / 3),
            MIRROR_FOLLOW_UPS = FoeSkill.of("mirror_follow_ups").takes(MirrorKind.FOLLOW_UP, 6).busy(60)
                    .every(MirrorBrain.FOLLOW_UPS_APART * 3 / 5, MirrorBrain.FOLLOW_UPS_APART * 7 / 5),
            MIRROR_TOYS = FoeSkill.of("mirror_toys").takes(MirrorKind.TOY).onOthers(MirrorKind.TOY_HIT).brings(1)
                    .every(MirrorBrain.TOYS_APART * 4 / 5, MirrorBrain.TOYS_APART * 6 / 5),
            MIRROR_SNACKS = FoeSkill.of("mirror_snacks").heals(MirrorKind.SNACK).brings(MirrorOmori.EATS).every(MirrorBrain.SNACKS_APART, MirrorBrain.SNACKS_APART * 2)
                    .reaches(0.15F),
            MIRROR_DODGES = FoeSkill.of("mirror_dodges");

    public static final FoeSheet MIRROR = FoeSheet.named("mirror_omori", MirrorKind.OMORI, true).at(FoePlace.MIRRORS).at(FoePlace.EGG).asOmori(MirrorKind.TOLD_AT)
            .gives(MirrorFight.EXP, MirrorFight.CLAMS).without(FoeStat.OTHERS_XP).within(0.55F)
            .does(MIRROR_KNIFE, MIRROR_SKILLS, MIRROR_FOLLOW_UPS, MIRROR_TOYS, MIRROR_SNACKS, MIRROR_DODGES);

    static final List<FoeSheet> ALL = List.of(STRANGER, MIRROR);

    private StrangerSheets() {
    }
}
