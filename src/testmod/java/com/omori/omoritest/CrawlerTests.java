package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.client.crawler.CrawlerClient;
import com.omori.omorimod.client.crawler.CrawlerMusic;
import com.omori.omorimod.crawler.CrawlerFight;
import com.omori.omorimod.crawler.KingCrawler;
import com.omori.omorimod.faceless.FacelessMob;
import com.omori.omorimod.glitch.GlitchSproutMole;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.world.phys.Vec3;

import static com.omori.omoritest.OmoriTestMod.*;

/** INCUBATION CHAMBER's KING CRAWLER (the user's ninth point of 2026-12-24). */
final class CrawlerTests {

    private CrawlerTests() {
    }

    private static final int MAP = CrawlerFight.MAP;

    private static void onServer(java.util.function.Consumer<ServerPlayer> does) {
        serverCheck(1, "(so)", player -> {
            does.accept(player);
            return true;
        });
    }

    /** From so far before it, to its left, up: at so high of it. */
    private static void look(double near, double side, double up, double at) {
        onServer(player -> {
            KingCrawler boss = CrawlerFight.boss();
            if (boss != null) {
                Vec3 way = Vec3.directionFromRotation(0, boss.getYRot()), left = new Vec3(way.z, 0, -way.x);
                Vec3 p = new Vec3(boss.getX(), CrawlerFight.keyAt().y, boss.getZ());
                Minecraft.getInstance().execute(() -> cameraAt(p.add(way.scale(near)).add(left.scale(side)).add(0, up, 0), p.add(0, at, 0)));
            }
        });
    }

    private static void put(ServerPlayer player, Vec3 at) {
        Vec3 to = CrawlerFight.within(at, 1);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(to.x, to.y, to.z, 90, 0);
        player.setHealth(player.getMaxHealth());
    }

    private static void act(KingCrawler.Act act, double far, double near, double side, double up, int... shots) {
        serverUntil(300, act + ": it waits", player -> {
            player.setHealth(player.getMaxHealth());
            return CrawlerFight.boss().act() == KingCrawler.Act.CRAWL;
        });
        onServer(player -> {
            KingCrawler boss = CrawlerFight.boss();
            put(player, boss.position().add(Vec3.directionFromRotation(0, boss.getYRot()).scale(far)));
            boss.forced = act;
        });
        serverUntil(30, "...it does", player -> CrawlerFight.boss().act() == act);
        look(near, side, up, 1.4);
        int now = 1;
        for (int tick : shots) {
            step(Math.max(1, tick - now), () -> screenshot("omoritest_king_" + act.name().toLowerCase() + tick + ".png"));
            now = tick;
        }
    }

    static void all(Minecraft mc) {
        section("bs_17_king");
        onServer(player -> KingCrawler.holdForTests = true);
        ZoneTests.enter(17);
        commands(1, "gamemode survival");
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(MAP);
        serverCheck(1, "no key lying about", player -> sequence.key() == null);
        serverCheck(1, "far from its key", player -> {
            put(player, CrawlerFight.keyAt().add(-16, 0, 1));
            return CrawlerFight.boss() == null;
        });
        Music numbers = new Music(ModSounds.HEADSPACE_MUSIC.get("bs_numbered"), 0, 0, true);
        step(20, () -> {
            check("its map's own music, Numbers", mc.getMusicManager().isPlayingMusic(numbers) && "none".equals(CrawlerMusic.stateForTests()));
            check("its key seen at the far end", CrawlerClient.key() != null);
            cameraAt(CrawlerFight.keyAt().add(-6, 2, 1), CrawlerFight.keyAt().add(0, 1, 0));
        });
        step(3, () -> screenshot("omoritest_king_key.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "nearer", player -> {
            boolean none = CrawlerFight.boss() == null;
            put(player, CrawlerFight.keyAt().add(-11, 0, 1));
            return none;
        });
        serverUntil(20, "it comes", player -> CrawlerFight.boss() != null && CrawlerFight.boss().act() == KingCrawler.Act.COME);
        until(20, "...watched", () -> CrawlerClient.playing() && mc.screen instanceof CinematicScreen);
        until(10, "...the map's music quiet as it comes, Stasis not yet",
                () -> "quiet".equals(CrawlerMusic.stateForTests()) && !mc.getMusicManager().isPlayingMusic(numbers));
        for (int i = 0; i < 18; i++) {
            int n = i;
            step(i == 0 ? 6 : 9, () -> screenshot("omoritest_king_come" + (n < 10 ? "0" : "") + n + ".png"));
        }
        until(60, "...and over: OMORI's own eyes again", () -> !CrawlerClient.playing() && mc.screen == null);
        step(1, () -> check("its key eaten", CrawlerClient.key() == null));
        serverCheck(4, "...it fights", player -> {
            KingCrawler boss = CrawlerFight.boss();
            LOGGER.info("[OMORITEST] KING CRAWLER HEART {} x{}, pieces {}; OMORI's {}", boss.getMaxHealth(), boss.heartScale(), boss.piecesForTests().size(), player.getMaxHealth());
            return boss.fights() && boss.piecesForTests().size() == KingCrawler.SEGMENTS;
        });
        until(10, "...Stasis playing, its name in the corner, and whose it is a remix of", () -> "fight".equals(CrawlerMusic.stateForTests())
                && "Stasis".equals(NowPlaying.shownForTests()) && "Sweet Paralysis - Pedro Silva".equals(NowPlaying.originalShownForTests()));
        step(10, () -> screenshot("omoritest_king_stasis.png"));
        step(4, () -> screenshot("omoritest_king_eyes.png"));
        look(6, 2, 2, 1.8);
        step(3, () -> screenshot("omoritest_king_front.png"));
        look(1, 7, 2.4, 1.4);
        step(3, () -> screenshot("omoritest_king_side.png"));
        look(-9, 9, 9, 1);
        step(3, () -> screenshot("omoritest_king_all.png"));
        float[] was = {0};
        serverCheck(1, "a piece of it hit: its HEART's", player -> {
            KingCrawler boss = CrawlerFight.boss();
            was[0] = boss.getHealth();
            boss.invulnerableTime = 0;
            boss.piecesForTests().get(3).hurt(player.damageSources().generic(), 10);
            return boss.getHealth() < was[0];
        });
        act(KingCrawler.Act.BITE, 3.6, 3, 7, 2.6, 8, 14);
        act(KingCrawler.Act.CHARGE, 9, 5, 8, 7, 20, 30, 38);
        act(KingCrawler.Act.BURROW, 8, 6, 9, 5, 12, 22, 50, 74, 85, 92, 104);
        act(KingCrawler.Act.COIL, 6, 1, 13, 13, 40, 70);
        // What reaches many at once, four of its pieces and no more.
        serverUntil(200, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL);
        serverCheck(1, "a skill or a toy on all of it: four pieces; one on another foe too", player -> {
            KingCrawler boss = CrawlerFight.boss();
            java.util.List<net.minecraft.world.entity.LivingEntity> all = new java.util.ArrayList<>(player.serverLevel().getEntitiesOfClass(
                    net.minecraft.world.entity.LivingEntity.class, boss.getBoundingBox().inflate(40), e -> e instanceof KingCrawler || e instanceof com.omori.omorimod.crawler.CrawlerSegment));
            int had = all.size();
            all.add(player);
            var reached = KingCrawler.atOnce(all);
            LOGGER.info("[OMORITEST] of {} pieces {} reached", had, reached.size() - 1);
            return had > 10 && reached.size() == KingCrawler.AT_ONCE + 1 && reached.contains(player);
        });
        int[] hit = {0};
        serverCheck(1, "FINAL STRIKE at all of it", player -> {
            KingCrawler boss = CrawlerFight.boss();
            boss.setHealth(boss.getMaxHealth());
            player.setData(com.omori.omorimod.ModAttachments.SKILLS, com.omori.omorimod.skill.SkillUtil.get(player).with(0, com.omori.omorimod.skill.Skill.HACK_AWAY.id()));
            com.omori.omorimod.skill.SkillUtil.sync(player);
            put(player, boss.position().add(3, 0, 0));
            return true;
        });
        step(6, () -> {
            com.omori.omorimod.client.SkillTargeting.start(com.omori.omorimod.skill.Skill.HACK_AWAY);
        });
        step(4, () -> {
            var marked = com.omori.omorimod.client.SkillTargeting.targets();
            LOGGER.info("[OMORITEST] marked: {}", marked.size());
            check("...and marked so on the screen: four at most", marked.stream().filter(e -> e instanceof KingCrawler || e instanceof com.omori.omorimod.crawler.CrawlerSegment).count() <= 4);
            screenshot("omoritest_king_marked.png");
        });
        step(1, com.omori.omorimod.client.SkillTargeting::stopForTests);
        // Hurt: it eats.
        int[] body = {0};
        serverUntil(200, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL);
        serverCheck(1, "hurt; to a body", player -> {
            KingCrawler boss = CrawlerFight.boss();
            boss.setHealth(boss.getMaxHealth() * 0.88F);
            was[0] = boss.getHealth();
            boss.forced = KingCrawler.Act.EAT;
            return true;
        });
        look(2, 8, 5, 1);
        step(18, () -> screenshot("omoritest_king_eat0.png"));
        serverUntil(200, "...eaten, its HEART more", player -> {
            for (int i = 0; i < CrawlerFight.bodies().size(); i++) {
                if (!CrawlerFight.thereStill(i)) {
                    body[0] = i;
                    LOGGER.info("[OMORITEST] HEART {} from {}", CrawlerFight.boss().getHealth(), was[0]);
                    return Math.abs((CrawlerFight.boss().getHealth() - was[0]) * CrawlerFight.boss().heartScale() - KingCrawler.EATEN) < 1;
                }
            }
            return false;
        });
        look(4, 7, 3, 1);
        step(4, () -> screenshot("omoritest_king_eat1.png"));
        long[] since = {0};
        serverCheck(30, "(it goes on)", player -> {
            since[0] = player.level().getGameTime() - CrawlerFight.eatenForTests(body[0]);
            return !CrawlerFight.thereStill(body[0]);
        });
        // Fifteen hundredths less: it shakes.
        serverUntil(200, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL);
        serverCheck(1, "fifteen hundredths of its HEART lost", player -> {
            KingCrawler boss = CrawlerFight.boss();
            boss.setHealth(boss.getMaxHealth() * 0.84F);
            return true;
        });
        serverUntil(10, "...it shakes", player -> CrawlerFight.boss().act() == KingCrawler.Act.SHAKE);
        look(0, 9, 6, 1);
        step(10, () -> screenshot("omoritest_king_shake10.png"));
        step(10, () -> screenshot("omoritest_king_shake20.png"));
        serverCheck(1, "...SPROUT MOLES and faceless ones off it, of level 40", player -> {
            var brood = CrawlerFight.boss().broodForTests();
            long moles = brood.stream().filter(m -> m instanceof GlitchSproutMole).count(), faceless = brood.stream().filter(m -> m instanceof FacelessMob f && f.runs()).count();
            LOGGER.info("[OMORITEST] shaken off: {} moles, {} faceless", moles, faceless);
            return moles >= 1 && moles <= 5 && faceless >= 1 && moles + faceless == brood.size()
                    && brood.stream().allMatch(m -> ((com.omori.omorimod.foe.OmoriFoe) m).omoriLevel() == 40);
        });
        step(22, () -> screenshot("omoritest_king_shake42.png"));
        // One of those faceless ones dives, and has OMORI (the user: "no parece que puedan agarrar al jugador").
        int[] pinned = {0};
        serverCheck(1, "the moles gone, OMORI before a faceless one", player -> {
            var brood = CrawlerFight.boss().broodForTests();
            brood.stream().filter(m -> m instanceof GlitchSproutMole).forEach(net.minecraft.world.entity.Entity::discard);
            FacelessMob one = (FacelessMob) brood.stream().filter(m -> m instanceof FacelessMob).findFirst().orElseThrow();
            put(player, com.omori.omorimod.crawler.CrawlerFight.within(one.position().add(-6, 0, 0), 2));
            return true;
        });
        serverUntil(700, "...caught, and held", player -> {
            player.setHealth(player.getMaxHealth());
            pinned[0] = com.omori.omorimod.faceless.Grip.held(player) ? pinned[0] + 1 : 0;
            if (player.tickCount % 40 == 0) {
                CrawlerFight.boss().broodForTests().forEach(m -> LOGGER.info("[OMORITEST] . {} {} at {}", m.getType(), m instanceof FacelessMob f ? f.state() : null, m.distanceTo(player)));
            }
            if (pinned[0] == 12) {
                Vec3 at = player.position();
                mc.execute(() -> cameraAt(at.add(2.5, 1.8, 2.5), at.add(0, 0.4, 0)));
            }
            return pinned[0] > 40;
        });
        step(1, () -> screenshot("omoritest_king_pinned.png"));
        serverCheck(1, "...till it is beaten", player -> {
            CrawlerFight.boss().broodForTests().stream().filter(m -> m instanceof FacelessMob).forEach(m -> m.hurt(player.damageSources().genericKill(), 1e6F));
            return true;
        });
        serverUntil(20, "...let go", player -> !com.omori.omorimod.faceless.Grip.held(player));
        // Its HEART back over that part, and lost again: it shakes again.
        serverUntil(200, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL);
        serverCheck(1, "its HEART back over that", player -> {
            CrawlerFight.boss().setHealth(CrawlerFight.boss().getMaxHealth() * 0.9F);
            return true;
        });
        serverCheck(4, "...lost again", player -> {
            CrawlerFight.boss().setHealth(CrawlerFight.boss().getMaxHealth() * 0.83F);
            return CrawlerFight.boss().act() == KingCrawler.Act.CRAWL;
        });
        serverUntil(10, "...it shakes again", player -> CrawlerFight.boss().act() == KingCrawler.Act.SHAKE);
        // (It goes away from there.)
        act(KingCrawler.Act.CHARGE, 12, 5, 8, 7, 36);
        serverUntil(500, "the body back, twenty seconds after", player -> {
            player.setHealth(player.getMaxHealth());
            if (CrawlerFight.eatenForTests(body[0]) == CrawlerFight.BODY_BACK + 12) {
                Vec3 at = CrawlerFight.bodies().get(body[0]);
                mc.execute(() -> cameraAt(at.add(0, 1.2, -3), at.add(0, 0.2, 0)));
            }
            return CrawlerFight.eatenForTests(body[0]) >= CrawlerFight.BODY_BACK + 18;
        });
        step(1, () -> screenshot("omoritest_king_body_rises.png"));
        serverUntil(60, "...whole", player -> CrawlerFight.thereStill(body[0]) && Math.abs(player.level().getGameTime() - since[0] - 434) <= 14);
        step(6, () -> screenshot("omoritest_king_body_back.png"));
        step(1, () -> cameraAt(null, null));
        // A feast.
        int[] before = {0, 0};
        serverUntil(300, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL);
        serverCheck(1, "a feast", player -> {
            KingCrawler boss = CrawlerFight.boss();
            boss.broodForTests().forEach(net.minecraft.world.entity.Entity::discard);
            boss.setHealth(boss.getMaxHealth() * 0.3F);
            before[0] = (int) java.util.stream.IntStream.range(0, CrawlerFight.bodies().size()).filter(CrawlerFight::thereStill).count();
            before[1] = (int) player.level().getGameTime();
            return true;
        });
        serverUntil(80, "(shaken)", player -> CrawlerFight.boss().act() == KingCrawler.Act.SHAKE);
        serverUntil(500, "it waits", player -> {
            CrawlerFight.boss().setHealth(CrawlerFight.boss().getMaxHealth() * 0.3F);
            CrawlerFight.boss().forced = KingCrawler.Act.FEAST;
            return CrawlerFight.boss().act() == KingCrawler.Act.FEAST;
        });
        look(4, 10, 8, 1);
        step(50, () -> screenshot("omoritest_king_feast.png"));
        serverUntil(900, "...over: two to six of them eaten, 75 HEART each", player -> {
            KingCrawler boss = CrawlerFight.boss();
            player.setHealth(player.getMaxHealth());
            if (boss.act() == KingCrawler.Act.FEAST) {
                return false;
            }
            int gone = before[0] - (int) java.util.stream.IntStream.range(0, CrawlerFight.bodies().size()).filter(CrawlerFight::thereStill).count();
            LOGGER.info("[OMORITEST] {} bodies of {} eaten in {} ticks: HEART {} of {}", gone, before[0], player.level().getGameTime() - before[1], boss.getHealth(), boss.getMaxHealth());
            return gone >= 2 && gone <= 6 && boss.getHealth() > boss.getMaxHealth() * 0.3F + 1.9F * KingCrawler.EATEN / boss.heartScale();
        });
        step(1, () -> cameraAt(null, null));
        long[] took = {0};
        serverCheck(1, "left to fight a while", player -> {
            KingCrawler.holdForTests = false;
            took[0] = player.level().getGameTime();
            return true;
        });
        java.util.Set<KingCrawler.Act> kinds = java.util.EnumSet.noneOf(KingCrawler.Act.class);
        java.util.Set<FacelessMob.State> dives = java.util.EnumSet.noneOf(FacelessMob.State.class);
        int[] hits = {0}, shots = {0};
        serverUntil(1100, "...of all it does, and it hits", player -> {
            KingCrawler boss = CrawlerFight.boss();
            kinds.add(boss.act());
            boss.broodForTests().stream().filter(m -> m instanceof FacelessMob).forEach(m -> dives.add(((FacelessMob) m).state()));
            if (player.getHealth() < player.getMaxHealth() - 0.5F) {
                hits[0]++;
                LOGGER.info("[OMORITEST] {} took {} of {}", boss.act(), player.getMaxHealth() - player.getHealth(), player.getMaxHealth());
                player.setHealth(player.getMaxHealth());
            }
            long t = player.level().getGameTime() - took[0];
            if (t % 90 == 40 && shots[0] < 8) {
                int n = shots[0]++;
                mc.execute(() -> screenshot("omoritest_king_fight" + n + ".png"));
            }
            return t > 800 && kinds.size() >= 5 && hits[0] >= 3;
        });
        step(1, () -> LOGGER.info("[OMORITEST] it did {}; its faceless ones {}", kinds, dives));
        step(1, () -> {
            int played = CrawlerMusic.playedForTests();
            LOGGER.info("[OMORITEST] Stasis on for {} ticks (one play of it: 1382)", played);
            check("...past its end: round again and still playing", played > 1423 && "fight".equals(CrawlerMusic.stateForTests()));
        });
        serverCheck(1, "hurt badly", player -> {
            KingCrawler.holdForTests = true;
            CrawlerFight.boss().setHealth(CrawlerFight.boss().getMaxHealth() * 0.1F);
            return true;
        });
        serverUntil(400, "it waits", player -> CrawlerFight.boss().act() == KingCrawler.Act.CRAWL || CrawlerFight.boss().act() == KingCrawler.Act.SHAKE);
        look(4, 9, 6, 1);
        serverCheck(1, "beaten", player -> {
            // (Off from where it falls: its key is taken by whoever stands there.)
            Vec3 off = new Vec3(CrawlerFight.boss().getX() - 12, player.getY(), CrawlerFight.boss().getZ());
            player.connection.teleport(off.x, off.y, off.z, -90, 0);
            CrawlerFight.boss().hurt(player.damageSources().genericKill(), 1e6F);
            return CrawlerFight.boss().isDeadOrDying();
        });
        for (int t : new int[]{20, 50, 80, 98, 104}) {
            step(t == 20 ? 20 : t == 98 ? 18 : t == 104 ? 6 : 30, () -> {
                screenshot("omoritest_king_dies" + t + ".png");
                if (t == 20) {
                    check("beaten: Stasis fading away", "fading".equals(CrawlerMusic.stateForTests()));
                } else if (t == 80) {
                    check("...gone quiet while it bursts", "quiet".equals(CrawlerMusic.stateForTests()));
                }
            });
        }
        serverUntil(40, "...gone, none of its brood left, the key on the ground", player -> CrawlerFight.boss() == null && DroppedKeys.at(player, MAP) != null
                && player.level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(80),
                m -> m instanceof FacelessMob || m instanceof GlitchSproutMole || m instanceof com.omori.omorimod.crawler.CrawlerSegment).isEmpty());
        until(40, "...Numbers back", () -> "none".equals(CrawlerMusic.stateForTests()) && mc.getMusicManager().isPlayingMusic(numbers));
        step(20, () -> screenshot("omoritest_king_left.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "to the key", player -> {
            Vec3 at = DroppedKeys.at(player, MAP);
            player.connection.teleport(at.x, at.y, at.z, 0, 0);
            return true;
        });
        serverUntil(60, "...had", player -> BlackSpace.progress(player).keyFound(sequence.index()));
        serverCheck(80, "...and no other KING CRAWLER", player -> {
            KingCrawler.holdForTests = false;
            return CrawlerFight.boss() == null;
        });
        step(1, () -> mc.setScreen(null));
    }
}
