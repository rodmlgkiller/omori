package com.omori.omorimod.foe.book;

import com.omori.omorimod.crawler.CrawlerKind;
import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.crawler.KingCrawler;
import com.omori.omorimod.exp.OmoriLevels;
import com.omori.omorimod.faceless.FacelessKind;
import com.omori.omorimod.faceless.FacelessMob;
import com.omori.omorimod.faceless.MeatRoom;
import com.omori.omorimod.melon.boss.MelonKind;
import com.omori.omorimod.melon.boss.MelonMimic;
import com.omori.omorimod.melon.boss.MelonShot;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SmallSpiderKind;
import com.omori.omorimod.spider.SpiderNest;

import java.util.List;

/** BLACK SPACE's own: the faceless ones, KING CRAWLER, the small spiders, MELON MIMIC (faceless/, crawler/, spider/, melon/boss/). */
public final class BlackSpaceSheets {

    /** The faceless ones: each of them; and all of them together, what goes on in MEAT ROOM (faceless/MeatRoom). */
    public static final FoeSkill FACELESS_BLOW = FoeSkill.basic("faceless_blow").takes(FacelessKind.ONE.share()).warns(FacelessMob.HITS).busy(FacelessMob.HIT_TICKS)
                    .every(FacelessMob.HIT_WAIT, FacelessMob.HIT_WAIT + FacelessMob.HIT_MORE - 1),
            FACELESS_DIVE = FoeSkill.of("faceless_dive").takes(FacelessKind.ONE.share()).warns(FacelessMob.CROUCHES)
                    .busy(FacelessMob.CROUCHES + FacelessMob.DIVES + FacelessMob.MISSES).every(FacelessMob.DIVES_FROM).reaches(0.5F),
            // (Only on top of whoever its dive has got down, till they are free: one in ten of them, on the whole.)
            FACELESS_PIN = FoeSkill.of("faceless_pin").takes(FacelessKind.ONE.share()).every(FacelessMob.PIN_HITS).reaches(0.1F),
            FACELESS_RUN = FoeSkill.of("faceless_run").every(MeatRoom.LEARNS_LEAST, MeatRoom.LEARNS),
            FACELESS_CLIMB = theirs("faceless_climb").warns(FacelessMob.RISES + MeatRoom.TREMBLES + MeatRoom.TREMBLES_MORE / 2),
            FACELESS_GRAB = theirs("faceless_grab").every(MeatRoom.GRABS_EVERY),
            FACELESS_HORDE = theirs("faceless_horde").brings(MeatRoom.MOST).every(MeatRoom.OFTEN_LAST, MeatRoom.OFTEN_FIRST + MeatRoom.OFTEN_MORE - 1),
            FACELESS_CORDON = theirs("faceless_cordon"),
            FACELESS_SURVIVAL = theirs("faceless_survival").lasts(MeatRoom.LASTS);
    /** ...those KING CRAWLER shakes off: each dives sooner, and runs from the first. */
    private static final FoeSkill SHAKEN_DIVE = FACELESS_DIVE.every(FacelessMob.SHAKEN_AGAIN), SHAKEN_RUN = FACELESS_RUN.every(0);

    /** The small spiders: each of them, and the nest they come out of (spider/SpiderNest). */
    public static final FoeSkill SPIDER_LEAP = FoeSkill.basic("spider_leap").takes(SmallSpiderKind.ONE.share()).busy(SmallSpider.LEAPS)
                    .every(SmallSpider.LEAP_WAIT, SmallSpider.LEAP_WAIT + SmallSpider.LEAP_MORE - 1),
            SPIDER_CLIMB = FoeSkill.of("spider_climb").takes(SmallSpider.BITE_SHARE).every(SmallSpider.BITE_TICKS).chance(SmallSpider.CLIMBS).brings(SpiderNest.MOST_ON)
                    .lasts(SmallSpider.LIES),
            SPIDER_NEST = FoeSkill.of("spider_nest").brings(SpiderNest.MOST).every(SpiderNest.OFTEN, SpiderNest.OFTEN + SpiderNest.OFTEN_MORE - 1).warns(SmallSpider.DIGS);
    /** ...in the overworld: how long they dig their way out alone (how often and how many is the fears' own: fear/FearConfig). */
    private static final FoeSkill FEARED_NEST = FoeSkill.of("spider_nest").warns(SmallSpider.DIGS);

    /** KING CRAWLER. (Which it does next, and when, is as it comes out: every so long each, on the whole.) */
    public static final FoeSkill CRAWLER_BITE = FoeSkill.basic("crawler_bite").takes(KingCrawler.BITE_SHARE).warns(KingCrawler.BITE_LANDS).busy(KingCrawler.BITE_OVER)
                    .every(KingCrawler.BITE_AGAIN),
            CRAWLER_CHARGE = FoeSkill.of("crawler_charge").takes(KingCrawler.CHARGE_SHARE).warns(KingCrawler.CHARGES).busy(KingCrawler.CHARGE_OVER).every(400, 600)
                    .lasts(KingCrawler.STUN),
            CRAWLER_BURROW = FoeSkill.of("crawler_burrow").takes(KingCrawler.ERUPT_SHARE).warns(KingCrawler.ERUPTED).busy(KingCrawler.ERUPT_OVER).every(350, 550),
            CRAWLER_COIL = FoeSkill.of("crawler_coil").takes(KingCrawler.BITE_SHARE).warns(KingCrawler.COILS + KingCrawler.BITE_LANDS)
                    .busy(KingCrawler.COILS + KingCrawler.BITE_OVER).every(600, 900),
            // (Let be as often as not, by whoever hits it on its way there.)
            CRAWLER_EAT = FoeSkill.of("crawler_eat").heals(KingCrawler.EATEN_PART).busy(60).every(600, 1000).lasts(CrawlerFight.BODY_BACK),
            CRAWLER_FEAST = FoeSkill.of("crawler_feast").takes(0, (KingCrawler.FEAST_LEAST + KingCrawler.FEAST_MOST) / 2).brings((KingCrawler.FEAST_LEAST + KingCrawler.FEAST_MOST) / 2)
                    .heals(KingCrawler.EATEN_PART).busy(160).fromOne(KingCrawler.FEAST_AGAIN, KingCrawler.FEAST_AGAIN),
            CRAWLER_BROOD = FoeSkill.of("crawler_brood").brings((KingCrawler.MOLES + KingCrawler.FACELESS + 2) / 2),
            CRAWLER_TOUCH = FoeSkill.of("crawler_touch").takes(KingCrawler.TOUCH_SHARE).every(KingCrawler.TOUCHES);

    /** MELON MIMIC. (Which it does next, as KING CRAWLER: every so long each, on the whole.) */
    public static final FoeSkill MELON_SLAM = FoeSkill.basic("melon_slam").takes(MelonMimic.SLAM_SHARE).warns(MelonMimic.DOWN).busy(MelonMimic.SLAM_OVER)
                    .every(MelonMimic.WAIT, MelonMimic.WAIT + MelonMimic.WAIT_MORE - 1),
            MELON_BOTH = FoeSkill.of("melon_both").takes(MelonMimic.BOTH_SHARE).warns(MelonMimic.BOTH_DOWN).busy(MelonMimic.BOTH_OVER).every(250, 450),
            MELON_SPIT = FoeSkill.of("melon_spit").takes(MelonShot.WHOLE_SHARE, MelonMimic.SPIT_MANY).brings(MelonMimic.SPIT_MANY).warns(MelonMimic.SPITS + MelonMimic.SPIT_FLIES)
                    .busy(MelonMimic.SPITS + MelonMimic.SPIT_MANY * MelonMimic.SPITS_EVERY + MelonMimic.SPIT_OVER).every(400, 650).lasts(MelonShot.BLINDS),
            // (Three of its seeds hurt, one after another: the rest come while whoever they hit is flashing still.)
            MELON_SEEDS = FoeSkill.of("melon_seeds").takes(MelonShot.SEED_SHARE, 3).brings(MelonMimic.SEEDS_TO - MelonMimic.SEEDS_FROM).warns(MelonMimic.SEEDS_FROM)
                    .busy(MelonMimic.SEEDS_OVER).every(330, 560),
            // (One after another while OMORI is far from it; of a whole fight, a few.)
            MELON_DRAG = FoeSkill.of("melon_drag").takes(MelonMimic.TOUCH_SHARE).warns(MelonMimic.REACHES).busy(MelonMimic.DRAGS).every(40, 60).chance(0.15F).reaches(0.2F),
            MELON_GUARD = FoeSkill.of("melon_guard").lasts(MelonMimic.GROWS);

    static final List<FoeSheet> ALL = List.of(
            // (What is over their heads is "???": here, a name one can tell them by.)
            FoeSheet.named("faceless", FacelessKind.ONE, false).at(FoePlace.MEAT_ROOM).at(FoePlace.CALLED, CrawlerKind.THEIRS, CrawlerKind.THEIRS)
                    .gives(FacelessKind.EXP, FacelessKind.CLAMS).givesAt(FoePlace.CALLED, 0).creatures(null).without(FoeStat.SIGHT, FoeStat.OFTEN, FoeStat.OTHERS_XP)
                    .does(FACELESS_BLOW, FACELESS_DIVE, FACELESS_PIN, FACELESS_RUN, FACELESS_CLIMB, FACELESS_GRAB, FACELESS_HORDE, FACELESS_CORDON, FACELESS_SURVIVAL)
                    .doesAt(FoePlace.CALLED, SHAKEN_DIVE).doesAt(FoePlace.CALLED, SHAKEN_RUN),
            // (Nothing is given for them: SmallSpider#givesNothing. In the overworld, of the level of whoever fears them.)
            FoeSheet.common("small_spider", "small_spider", SmallSpiderKind.ONE).at(FoePlace.SPIDERS).at(FoePlace.OVERWORLD, OmoriLevels.MIN_LEVEL, OmoriLevels.MAX_LEVEL)
                    .gives(0, 0).creatures(null).without(FoeStat.SIGHT, FoeStat.OFTEN, FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_XP)
                    .does(SPIDER_LEAP, SPIDER_CLIMB, SPIDER_NEST).doesAt(FoePlace.OVERWORLD, FEARED_NEST),
            FoeSheet.boss("king_crawler", "king_crawler", CrawlerKind.KING).at(FoePlace.CRAWLER).gives(CrawlerKind.EXP, CrawlerKind.CLAMS).within(0.7F).creatures(null)
                    .does(CRAWLER_BITE, CRAWLER_CHARGE, CRAWLER_BURROW, CRAWLER_COIL, CRAWLER_EAT, CRAWLER_FEAST, CRAWLER_BROOD, CRAWLER_TOUCH),
            FoeSheet.boss("melon_mimic", "melon_mimic", MelonKind.BODY).at(FoePlace.WATERMELON).gives(MelonKind.EXP, MelonKind.CLAMS).within(0.65F).creatures(null).family("melon")
                    .does(MELON_SLAM, MELON_BOTH, MELON_SPIT, MELON_SEEDS, MELON_DRAG, MELON_GUARD),
            // (Its arms do nothing by themselves: where the body puts them, and its blows are the body's.)
            FoeSheet.boss("melon_arm", "melon_arm", MelonKind.ARM).at(FoePlace.WATERMELON).gives(0, 0).others(null).creatures(null).family("melon")
                    .without(FoeStat.DAMAGE, FoeStat.SPEED, FoeStat.WAITS, FoeStat.WARNINGS, FoeStat.EXP, FoeStat.CLAMS, FoeStat.OTHERS_DAMAGE, FoeStat.OTHERS_XP));

    private BlackSpaceSheets() {
    }

    /** One of those of MEAT ROOM alone (faceless/MeatRoom). */
    private static FoeSkill theirs(String id) {
        return FoeSkill.of(id).only(FoePlace.MEAT_ROOM);
    }
}
