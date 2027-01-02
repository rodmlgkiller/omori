package com.omori.omorimod.foe.book;

import com.omori.omorimod.abyss.AbbiEntity;
import com.omori.omorimod.abyss.AbbiTentacle;
import com.omori.omorimod.abyss.AbyssFoeKind;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.emotion.Emotion;

import java.util.List;

/**
 * ABBI and her TENTACLES (abyss/). Each of them has its turns, and what it does in each is picked by chance (AbbiEntity#turn,
 * AbbiTentacle#turn): how long till each thing again, here, is what comes of that, in turns.
 */
public final class AbyssSheets {

    /** A turn of hers; of a TENTACLE's (ticks). */
    private static final int HERS = AbbiEntity.TURN + AbbiEntity.TURN_SPREAD / 2, ITS = AbbiTentacle.TURN + AbbiTentacle.TURN_SPREAD / 2;

    // (Her ATTACK, when it is none of the rest; a turn now and then goes to her TENTACLES.)
    public static final FoeSkill ABBI_ATTACK = FoeSkill.basic("abbi_attack").takes(AbbiEntity.ATTACK_SHARE).warns(AbbiEntity.TELL + AbbiEntity.ATTACK_STRIKE)
            .busy(AbbiEntity.TELL + AbbiEntity.ATTACK_LASTS).fromOne(AbbiEntity.TURN, AbbiEntity.TURN + AbbiEntity.TURN_SPREAD - 1).chance(0.7F),
            ABBI_SEIZE = FoeSkill.of("abbi_seize").takes(AbbiTentacle.SQUEEZE_SHARE, (AbbiTentacle.HOLD - 1) / AbbiTentacle.SQUEEZE_EVERY)
                    .warns(AbbiTentacle.QUICK_RISE + AbbiTentacle.TELL).busy(AbbiTentacle.QUICK_RISE + AbbiTentacle.TELL + AbbiTentacle.HOLD)
                    .lasts(AbbiTentacle.HOLD).fromOne(HERS * 4, HERS * 6),
            // (Two rows of it once ANGRY, or half beaten.)
            ABBI_ERUPT = FoeSkill.of("abbi_erupt").takes(AbbiEntity.ERUPT_SHARE, 2).brings(1).warns(AbbiEntity.ERUPT_TELL).busy(HERS).fromOne(HERS * 5, HERS * 7),
            ABBI_LUNGE = FoeSkill.of("abbi_lunge").takes(AbbiEntity.LUNGE_SHARE, 5).brings(5).warns(AbbiEntity.LUNGE_TELL + AbbiEntity.LUNGE_OUT).busy(HERS)
                    .fromOne(HERS * 4, HERS * 5),
            ABBI_TENTACLES = FoeSkill.of("abbi_tentacles").brings(AbbiEntity.TENTACLES),
            ABBI_REVIVE = FoeSkill.of("abbi_revive").brings(1).warns(AbbiEntity.REVIVE_AT).fromOne(HERS, HERS * 2),
            ABBI_ORDER = FoeSkill.of("abbi_order").lasts(AbbiEntity.ORDER).fromOne(HERS * 5, HERS * 7),
            ABBI_GUARD = FoeSkill.of("abbi_guard").brings(AbbiEntity.MOST_GUARDS).lasts(AbbiTentacle.GUARD_LASTS).every(AbbiEntity.NO_GUARD),
            ABBI_CAGE = FoeSkill.of("abbi_cage");

    public static final FoeSkill TENTACLE_SLAM = FoeSkill.basic("tentacle_slam").takes(AbbiTentacle.SLAM_SHARE).warns(AbbiTentacle.TELL + AbbiTentacle.SLAM_AT)
            .busy(AbbiTentacle.TELL + AbbiTentacle.LASTS).fromOne(AbbiTentacle.TURN, AbbiTentacle.TURN + AbbiTentacle.TURN_SPREAD - 1).chance(0.45F),
            TENTACLE_WEAKEN = FoeSkill.of("tentacle_weaken").warns(AbbiTentacle.TELL + AbbiTentacle.WEAKEN_AT).busy(ITS).lasts(AbbiTentacle.WEAKEN_LASTS)
                    .fromOne(ITS * 5, ITS * 6),
            TENTACLE_GRAB = FoeSkill.of("tentacle_grab").takes(AbbiTentacle.GRAB_SHARE).warns(AbbiTentacle.TELL + AbbiTentacle.GRAB_AT).busy(ITS)
                    .lasts(AbbiTentacle.GRAB_HOLD).fromOne(ITS * 7, ITS * 9),
            TENTACLE_GOOP = FoeSkill.of("tentacle_goop").warns(AbbiTentacle.TELL + AbbiTentacle.GOOP_AT).busy(ITS).lasts(StatDowns.TICKS).fromOne(ITS * 3, ITS * 4);

    static final List<FoeSheet> ALL = List.of(
            // (Her body lies across her lair, never out of reach: but one has to keep out of the way of all of it, and hit her where she is not guarded.)
            FoeSheet.boss("abbi", "abbi", AbyssFoeKind.ABBI).at(FoePlace.THE_ABYSS).brings("abbi_tentacle", ABBI_TENTACLES).within(0.65F).without(FoeStat.SPEED)
                    .gives(AbyssFoeKind.ABBI.gives(Emotion.NEUTRAL, 1)[0], AbyssFoeKind.ABBI.gives(Emotion.NEUTRAL, 1)[1])
                    .does(ABBI_ATTACK, ABBI_SEIZE, ABBI_ERUPT, ABBI_LUNGE, ABBI_ORDER, ABBI_TENTACLES, ABBI_REVIVE, ABBI_GUARD, ABBI_CAGE),
            FoeSheet.common("abbi_tentacle", "abbi_tentacle", AbyssFoeKind.TENTACLE).at(FoePlace.THE_ABYSS).within(0.9F).creatures(null)
                    .without(FoeStat.SPEED, FoeStat.SIGHT, FoeStat.OFTEN, FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_XP)
                    .does(TENTACLE_SLAM, TENTACLE_WEAKEN, TENTACLE_GRAB, TENTACLE_GOOP));

    private AbyssSheets() {
    }
}
