package com.omori.omorimod.foe.book;

import com.omori.omorimod.kitekid.FlyingKite;
import com.omori.omorimod.kitekid.KiteKidEntity;
import com.omori.omorimod.kitekid.KiteKidFight;
import com.omori.omorimod.kitekid.KiteKidKind;

import java.util.List;

/**
 * KITE KID, KID'S KITE and the GLITCHED KITES (kitekid/). What he does next, rested, is picked by chance (KiteKidEntity#pick), and
 * whether KID'S KITE dives or FLIES too: how long till each of those again, here, is what comes of that.
 */
public final class KiteSheets {

    /** From up where a kite flies round to where its target was, and past it (ticks, about). */
    private static final int DOWN = 10;

    public static final FoeSkill KITE_KID_SWIPE = FoeSkill.basic("kite_kid_swipe").takes(KiteKidKind.KITE_KID.share()).warns(KiteKidEntity.WIND_UP)
            .busy(KiteKidEntity.WIND_UP + KiteKidEntity.SWUNG).every(KiteKidEntity.REST, KiteKidEntity.REST + KiteKidEntity.REST_MORE - 1),
            // (Two of them in a row under half his HEART.)
            KITE_KID_RUSH = FoeSkill.of("kite_kid_rush").takes(KiteKidEntity.RUSH_SHARE).brings(1).warns(KiteKidEntity.AIMING)
                    .busy(KiteKidEntity.AIMING + KiteKidEntity.RUSH_TICKS + KiteKidEntity.DIZZY_TICKS).lasts(KiteKidEntity.DIZZY_TICKS).fromOne(150, 250),
            KITE_KID_BRAG = FoeSkill.of("kite_kid_brag").warns(KiteKidEntity.BRAGS).busy(KiteKidEntity.BRAGS).fromOne(KiteKidEntity.BRAG_WAIT, KiteKidEntity.BRAG_WAIT * 2),
            KITE_KID_CALL = FoeSkill.of("kite_kid_call").brings(KiteKidEntity.CALLED).warns(KiteKidEntity.CALLS).busy(KiteKidEntity.CALLS)
                    .fromOne(KiteKidEntity.CALL_WAIT, KiteKidEntity.CALL_WAIT * 3 / 2),
            KITE_KID_REPAIR = FoeSkill.of("kite_kid_repair").heals(KiteKidFight.REPAIRED, "kids_kite").warns(KiteKidEntity.REPAIRS).busy(KiteKidEntity.REPAIRS)
                    .fromOne(KiteKidEntity.REPAIR_WAIT, KiteKidEntity.REPAIR_WAIT * 3 / 2);

    /** What both of them do: down at whoever it is after, and back up. */
    public static final FoeSkill KITE_DIVE = FoeSkill.basic("kite_dive").takes(KiteKidKind.KIDS_KITE.share()).warns(FlyingKite.AIMS)
            .busy(FlyingKite.AIMS + DOWN + FlyingKite.CLIMBS).every(FlyingKite.REST, FlyingKite.REST + FlyingKite.REST_MORE - 1),
            GLITCHED_DIVE = FoeSkill.basic("kite_dive").takes(KiteKidKind.GLITCHED_KITE.share()).warns(FlyingKite.GLITCHED_AIMS)
                    .busy(FlyingKite.GLITCHED_AIMS + DOWN + FlyingKite.CLIMBS).every(FlyingKite.GLITCHED_REST, FlyingKite.GLITCHED_REST + FlyingKite.REST_MORE - 1),
            // (Round them again after it too, before anything else.)
            KITE_FLY = FoeSkill.of("kite_fly").takes(FlyingKite.SLAM_SHARE).warns(FlyingKite.SHADOW_TICKS + FlyingKite.LOCK_TICKS)
                    .busy(FlyingKite.GOES_UP + FlyingKite.SHADOW_TICKS + FlyingKite.LOCK_TICKS + FlyingKite.GROUNDED_TICKS + FlyingKite.CLIMBS + FlyingKite.REST + FlyingKite.REST_MORE / 2)
                    .lasts(FlyingKite.GROUNDED_TICKS).fromOne(300, 400);

    static final List<FoeSheet> ALL = List.of(
            // (He goes after OMORIS only, as he comes; but his blows are for whoever is in their way: KiteKidEntity#spares.)
            FoeSheet.boss("kite_kid", "kite_kid", KiteKidKind.KITE_KID).at(FoePlace.KITE_ISLAND).others(Others.IGNORES).within(0.75F)
                    .brings("kids_kite", null).brings("glitched_kite", KITE_KID_CALL)
                    .does(KITE_KID_SWIPE, KITE_KID_RUSH, KITE_KID_CALL, KITE_KID_BRAG, KITE_KID_REPAIR),
            kite("kids_kite", KiteKidKind.KIDS_KITE).does(KITE_DIVE, KITE_FLY),
            kite("glitched_kite", KiteKidKind.GLITCHED_KITE).does(GLITCHED_DIVE));

    private KiteSheets() {
    }

    /** One of his: after whoever he is after, never loose, and it gives nothing. */
    private static FoeSheet kite(String id, KiteKidKind kind) {
        return FoeSheet.common(id, id, kind).at(FoePlace.KITE_ISLAND).within(0.6F).creatures(null)
                .without(FoeStat.SIGHT, FoeStat.OFTEN, FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_XP);
    }
}
