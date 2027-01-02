package com.omori.omorimod.foe.book;

import com.omori.omorimod.friends.AubreyBoss;
import com.omori.omorimod.friends.FriendKind;
import com.omori.omorimod.friends.HeroBoss;
import com.omori.omorimod.friends.KelBall;
import com.omori.omorimod.friends.KelBoss;

import java.util.List;

/** KEL?, AUBREY? and HERO? (friends/), fought together: a third each of what the three give. */
public final class FriendSheets {

    public static final FoeSkill KEL_THROW = FoeSkill.basic("kel_throw").takes(FriendKind.KEL.share()).warns(KelBoss.WIND_UP).busy(KelBoss.THROW_END).every(24, 46),
            KEL_CHARGE = FoeSkill.of("kel_charge").takes(KelBall.CHARGED_SHARE, 2).warns(KelBoss.CHARGE_TICKS).busy(KelBoss.CHARGE_END).fromOne(230, 310);

    public static final FoeSkill AUBREY_SWING = FoeSkill.basic("aubrey_swing").takes(FriendKind.AUBREY.share()).warns(AubreyBoss.RAISES).busy(AubreyBoss.SWUNG).every(8, 22),
            AUBREY_DASH = FoeSkill.of("aubrey_dash").takes(AubreyBoss.DASH_SHARE).warns(AubreyBoss.MARKED)
                    .busy(AubreyBoss.MARKED + AubreyBoss.DASH_TICKS + AubreyBoss.RESTS).fromOne(130, 200);

    public static final FoeSkill HERO_FOOD = FoeSkill.basic("hero_food").takes(FriendKind.HERO.share()).warns(HeroBoss.FOOD_OUT).busy(HeroBoss.FOOD_END).every(20, 34),
            HERO_COOKIE = FoeSkill.of("hero_cookie").heals(HeroBoss.COOKIE).warns(HeroBoss.COOKIE_OUT).busy(HeroBoss.LANDED).fromOne(280, 359),
            HERO_WHISTLE = FoeSkill.of("hero_whistle").warns(HeroBoss.WHISTLES).busy(HeroBoss.WHISTLED).fromOne(240, 319).lasts(HeroBoss.RAISED_TICKS);

    static final List<FoeSheet> ALL = List.of(
            of("kel", FriendKind.KEL, "aubrey", "hero").does(KEL_THROW, KEL_CHARGE),
            of("aubrey", FriendKind.AUBREY, "kel", "hero").does(AUBREY_SWING, AUBREY_DASH),
            of("hero", FriendKind.HERO, "kel", "aubrey").does(HERO_FOOD, HERO_COOKIE, HERO_WHISTLE));

    private FriendSheets() {
    }

    private static FoeSheet of(String id, FriendKind kind, String... with) {
        return FoeSheet.boss(id, kind.id, kind).at(FoePlace.PLAYGROUND).with(with).gives(FriendKind.EXP / 3, FriendKind.CLAMS / 3);
    }
}
