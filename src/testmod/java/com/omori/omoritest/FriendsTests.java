package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.EnergyBar;
import com.omori.omorimod.client.FearBossBars;
import com.omori.omorimod.client.SkillWheelScreen;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.followup.AngryFollowUps;
import com.omori.omorimod.followup.FollowUp;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.followup.HappyFollowUps;
import com.omori.omorimod.followup.MementoMori;
import com.omori.omorimod.followup.SadFollowUps;
import com.omori.omorimod.client.friends.FriendsClient;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.friends.AubreyBoss;
import com.omori.omorimod.friends.FriendBoss;
import com.omori.omorimod.friends.FriendKind;
import com.omori.omorimod.friends.FriendsFight;
import com.omori.omorimod.friends.HeroBoss;
import com.omori.omorimod.friends.HeroThrown;
import com.omori.omorimod.friends.KelBall;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Locale;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * KEL?, AUBREY? and HERO? at PLAYGROUND's end (friends/): met once the scene has been seen, HERO's whistle, their three
 * bars; each of their skills told to them one at a time, measured on an OMORI of level 40; fought as they please; left and
 * met again whole; beaten one by one, the last leaving the BLACK KEY.
 */
final class FriendsTests {

    private FriendsTests() {
    }

    private static final int MAP = FriendsFight.MAP;

    static Vec3 at(double tx, double ty) {
        HsWorld.Placement at = HsWorld.placement(MAP);
        return new Vec3(at.blockX(0) + 2 * tx, at.y() + 1, at.blockZ(0) + 2 * ty);
    }

    private static void put(ServerPlayer player, double tx, double ty, float yaw) {
        Vec3 to = at(tx, ty);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(to.x, to.y, to.z, yaw, 5);
    }

    private static boolean whole(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return true;
    }

    private static FriendBoss one(FriendKind kind) {
        return FriendsFight.one(kind);
    }

    private static boolean tell(FriendKind kind, FriendBoss.Act act) {
        FriendBoss boss = one(kind);
        if (boss == null) {
            return false;
        }
        boss.forced = act;
        return true;
    }

    private static boolean stand(FriendKind kind, double tx, double ty) {
        FriendBoss boss = one(kind);
        if (boss == null) {
            return false;
        }
        Vec3 to = at(tx, ty);
        boss.moveTo(to.x, to.y, to.z, boss.getYRot(), 0);
        return true;
    }

    private static String share(float lost, LivingEntity of) {
        return String.format(Locale.ROOT, "%.1f %% of its HEART", 100 * lost / of.getMaxHealth());
    }

    /** None of KEL?'s balls left up in the air, on a trunk or the bars (friends_balls). */
    static void ballsOffThings(net.minecraft.client.Minecraft mc) {
        section("friends_balls");
        int[] seen = {0, 0, 0, 0};
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 18");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "in PLAYGROUND, its scene seen before", player -> {
            FriendBoss.holdForTests = true;
            BlackSpace.seeScene(player, BlackSpaceSequence.onMap(MAP));
            return true;
        });
        serverUntil(120, "...no fight on", player -> !FriendsFight.on());
        // (The fight on: balls with no fight are taken away at once.)
        commands(1, "blackspace @s sequence 18");
        step(40, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "up to them", player -> {
            put(player, 10.5, 25, 180);
            return true;
        });
        serverUntil(200, "...the fight on", player -> FriendsFight.fighting());
        // (Dropped on top of every thing with a body there: trunks, bars, the slide.)
        serverCheck(1, "balls dropped on trunks and bars", player -> {
            var level = player.serverLevel();
            int put = 0;
            for (double tx = 2.25; tx < 19; tx += 1.5) {
                for (double ty = 18.25; ty < 34; ty += 0.75) {
                    var up = at(tx, ty);
                    var hit = level.clip(new net.minecraft.world.level.ClipContext(up.add(0, 9, 0), up.add(0, 0.5, 0), net.minecraft.world.level.ClipContext.Block.COLLIDER,
                            net.minecraft.world.level.ClipContext.Fluid.NONE, player));
                    if (hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS || hit.getLocation().y > up.y + 5 || put >= 60) {
                        continue;
                    }
                    KelBall ball = new KelBall(com.omori.omorimod.friends.FriendEntities.KEL_BALL.get(), level);
                    ball.moveTo(hit.getLocation().x, hit.getLocation().y + 0.6, hit.getLocation().z);
                    level.addFreshEntity(ball);
                    put++;
                }
            }
            seen[3] = put;
            LOGGER.info("[OMORITEST] {} balls dropped on things", put);
            return put > 5;
        });
        boolean[] high = {false};
        int[] down = {0}, flownBalls = {0, 0};
        java.util.Map<Integer, String> where = new java.util.TreeMap<>();
        serverUntil(330, "...none left up in the air: down on the ground, then gone", player -> {
            var balls = player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(80));
            for (KelBall ball : balls) {
                if (ball.rests()) {
                    where.remove(ball.getId());
                } else {
                    where.put(ball.getId(), String.format("%.1f,%.1f up %.1f", (ball.getX() - at(0, 0).x) / 2, (ball.getZ() - at(0, 0).z) / 2, ball.getY() - at(0, 0).y));
                }
                if (ball.rests()) {
                    down[0] = Math.max(down[0], (int) balls.stream().filter(KelBall::rests).count());
                    if (Math.abs(ball.getY() - at(0, 0).y) > 0.02 && !high[0]) {
                        high[0] = true;
                        LOGGER.info("[OMORITEST] a ball left at {}", ball.position());
                    }
                }
            }
            if (balls.isEmpty()) {
                if (seen[3] > 0 && flownBalls[0]++ == 0) {
                    LOGGER.info("[OMORITEST] at most {} of {} resting at once; those never at rest last seen at {}", down[0], seen[3], where);
                }
            }
            return balls.isEmpty() && !high[0] && down[0] > seen[3] / 2;
        });
        serverCheck(1, "(let go)", player -> !(FriendBoss.holdForTests = false));
    }

    static void friendsFight(Minecraft mc) {
        section("friends_fight");
        float[] had = {0};
        double[] from = {0, 0};
        int[] seen = {0, 0, 0, 0};
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral",
                "clear @s", "charm @s equip none", "omoriexp @s level 40", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 18");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "in PLAYGROUND, its scene seen before", player -> {
            FriendBoss.holdForTests = true;
            BlackSpace.seeScene(player, BlackSpaceSequence.onMap(MAP));
            return whole(player);
        });
        serverUntil(120, "...no fight on", player -> !FriendsFight.on());
        // (Come in again: the client told it was seen, BASIL lying there as the scene leaves him.)
        commands(1, "blackspace @s sequence 18");
        step(40, () -> {
            com.omori.omorimod.client.BlackSpaceClient.hush();
            mc.gui.getChat().clearMessages(false);
        });
        serverCheck(1, "at the way in, 31: nobody met yet", player -> {
            put(player, 10.5, 31, 180);
            return true;
        });
        serverCheck(20, "...", player -> !FriendsFight.on());
        serverCheck(1, "up to them", player -> {
            put(player, 10.5, 25, 180);
            return true;
        });
        serverUntil(20, "the three there, of level 40, not to be hurt yet", player -> {
            List<FriendBoss> all = FriendsFight.standing(player.serverLevel());
            return all.size() == 3 && all.stream().allMatch(b -> b.omoriLevel() == 40 && !b.fights() && b.isInvulnerable());
        });
        until(40, "...OMORI's eyes on HERO", com.omori.omorimod.client.FearRevealClient::playing);
        step(14, () -> screenshot("omoritest_friends_whistle.png"));
        serverUntil(80, "...then the fight", player -> FriendsFight.fighting() && FriendsFight.standing(player.serverLevel()).stream().allMatch(FriendBoss::fights));
        step(20, () -> {
            check("...their bars; no ENERGY bar yet, nothing struck", net.minecraft.Util.getMillis() - FearBossBars.lastDrawn < 500 && FriendsClient.fightNear()
                    && !com.omori.omorimod.client.EnergyBar.shown());
            screenshot("omoritest_friends_bars.png");
        });
        serverCheck(1, "(measured)", player -> {
            float hit = 0;
            for (FriendKind kind : FriendKind.values()) {
                FriendBoss boss = one(kind);
                LOGGER.info("[OMORITEST] {}: HEART {}, whole {}; OMORI's own HEART {} at level 40", boss.getDisplayName().getString(), boss.getMaxHealth(),
                        boss.getHealth() == boss.getMaxHealth(), player.getMaxHealth());
                if (boss.getHealth() != boss.getMaxHealth()) {
                    return false;
                }
            }
            return player.getMaxHealth() > 0;
        });

        // ---- how many of OMORI's hits they take
        int[] hits = {0};
        serverCheck(1, "KEL? before OMORI, to be hit", player -> {
            put(player, 16.5, 27, 180);
            return stand(FriendKind.KEL, 16.5, 26);
        });
        for (int i = 0; i < 8; i++) {
            serverCheck(14, "(a hit)", player -> {
                FriendBoss kel = one(FriendKind.KEL);
                kel.invulnerableTime = 0;
                float was = kel.getHealth();
                player.attack(kel);
                if (kel.getHealth() < was) {
                    hits[0]++;
                }
                return true;
            });
        }
        serverCheck(1, "(measured)", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            float each = (kel.getMaxHealth() - kel.getHealth()) / Math.max(1, hits[0]);
            LOGGER.info("[OMORITEST] {} hits of OMORI's on KEL?, {} each: KEL? {}, AUBREY? {}, HERO? {} of them", hits[0], each, kel.getMaxHealth() / each,
                    one(FriendKind.AUBREY).getMaxHealth() / each, one(FriendKind.HERO).getMaxHealth() / each);
            kel.setHealth(kel.getMaxHealth());
            return hits[0] >= 6;
        });

        // ---- KEL?
        serverCheck(1, "KEL? told to throw", player -> {
            put(player, 16.5, 27, 180);
            whole(player);
            had[0] = player.getHealth();
            return stand(FriendKind.KEL, 16.5, 21.5) && tell(FriendKind.KEL, FriendBoss.Act.THROW);
        });
        close(16.5, 21.5, -2.2, 0.5, 3.2);
        step(5, () -> screenshot("omoritest_friends_kel_throw.png"));
        step(3, () -> screenshot("omoritest_friends_kel_throw2.png"));
        serverUntil(60, "...his ball hits OMORI, a little (3.5 to 10 %)", player -> {
            float lost = had[0] - player.getHealth();
            if (lost <= 0) {
                return false;
            }
            LOGGER.info("[OMORITEST] KEL?'s ball: {}", share(lost, player));
            return lost > 0.035F * player.getMaxHealth() && lost < 0.1F * player.getMaxHealth();
        });
        serverUntil(80, "...and is left lying on the ground", player -> player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(20))
                .stream().anyMatch(b -> b.rests() && Math.abs(b.getY() - at(0, 0).y) < 0.02));
        step(5, () -> {
            Vec3 ball = mc.level.getEntitiesOfClass(KelBall.class, mc.player.getBoundingBox().inflate(20)).stream().filter(KelBall::rests).findFirst()
                    .map(KelBall::position).orElse(mc.player.position());
            cameraAt(ball.add(1.6, 1, 2), ball);
        });
        step(10, () -> screenshot("omoritest_friends_ball_rests.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(150, "...gone after a while", player -> player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(40)).isEmpty());
        serverCheck(1, "KEL? told to charge one", player -> {
            put(player, 16.5, 27, 180);
            seen[0] = seen[1] = seen[2] = 0;
            whole(player);
            return tell(FriendKind.KEL, FriendBoss.Act.CHARGE);
        });
        close(16.5, 21.5, -2.2, 0.5, 3.2);
        step(26, () -> screenshot("omoritest_friends_kel_charge.png"));
        step(1, () -> cameraAt(null, null));
        serverUntil(40, "...thrown, ten bounces in it", player -> {
            var balls = player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(40));
            return balls.size() == 1 && balls.get(0).charged() && balls.get(0).bouncesLeft() >= 8;
        });
        step(1, () -> screenshot("omoritest_friends_kel_ball.png"));
        float[] least = {1};
        int[] flown = {0};
        serverUntil(300, "...bounced ten times, its target hit more than once", player -> {
            var balls = player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(60));
            least[0] = Math.min(least[0], player.getHealth() / player.getMaxHealth());
            flown[0]++;
            if (!balls.isEmpty()) {
                seen[0] = Math.max(seen[0], KelBall.BOUNCES - balls.get(0).bouncesLeft());
                seen[1] = Math.max(seen[1], balls.get(0).hits());
                if (balls.get(0).charged()) {
                    return false;
                }
            }
            if (flown[0] < 1000) {
                LOGGER.info("[OMORITEST] KEL?'s charged ball: {} bounces, {} on OMORI, standing still; {} ticks; at least {} of its HEART left", seen[0], seen[1], flown[0], least[0]);
                flown[0] = 1000;
            }
            return seen[0] == KelBall.BOUNCES && seen[1] >= 3;
        });

        // ---- AUBREY?
        serverCheck(20, "AUBREY? told to swing", player -> {
            put(player, 10.5, 25, 180);
            whole(player);
            had[0] = player.getHealth();
            return stand(FriendKind.AUBREY, 10.5, 23.9) && tell(FriendKind.AUBREY, FriendBoss.Act.SWING);
        });
        close(10.5, 23.9, 3.6, 0.6, 1.4);
        step(6, () -> screenshot("omoritest_friends_aubrey_raises.png"));
        serverUntil(30, "...her bat hits OMORI (7.5 to 16 %)", player -> {
            float lost = had[0] - player.getHealth();
            if (lost <= 0) {
                return false;
            }
            from[1] = player.getZ();
            LOGGER.info("[OMORITEST] AUBREY?'s bat: {}", share(lost, player));
            return lost > 0.075F * player.getMaxHealth() && lost < 0.16F * player.getMaxHealth();
        });
        step(1, () -> screenshot("omoritest_friends_aubrey_swings.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(20, "...and is thrown back by it, more than 3 blocks", player -> {
            LOGGER.info("[OMORITEST] ...thrown {} blocks", player.getZ() - at(10.5, 25).z);
            return player.getZ() - at(10.5, 25).z > 3;
        });
        for (int turn = 1; turn <= 2; turn++) {
            int which = turn;
            serverCheck(10, "AUBREY? told to dash (" + turn + ")", player -> {
                put(player, 10.5, 25, 180);
                whole(player);
                had[0] = player.getHealth();
                if (which == 1) {
                    player.removeEffect(ModEffects.DEFENSE_DOWN);
                }
                return stand(FriendKind.AUBREY, 10.5, 20.5) && tell(FriendKind.AUBREY, FriendBoss.Act.DASH_AIM);
            });
            if (turn == 1) {
                step(8, () -> screenshot("omoritest_friends_dash_marked.png"));
                serverUntil(20, "...her way marked, set, OMORI on it", player -> one(FriendKind.AUBREY) instanceof AubreyBoss a && a.aimSet() && a.onMarkedWay(player.position()));
                step(1, () -> {
                    Vec3 mid = at(10.5, 22.8);
                    cameraAt(mid.add(6, 5, 1), mid);
                });
                step(3, () -> screenshot("omoritest_friends_dash_set.png"));
                step(1, () -> cameraAt(null, null));
            }
            serverUntil(40, "...hit harder (14 to 28 %), DEFENSE DOWN " + turn, player -> {
                float lost = had[0] - player.getHealth();
                if (lost <= 0) {
                    return false;
                }
                LOGGER.info("[OMORITEST] AUBREY?'s dash: {}, DEFENSE DOWN {}", share(lost, player), StatDowns.tier(player, ModEffects.DEFENSE_DOWN));
                return lost > 0.14F * player.getMaxHealth() && lost < 0.28F * player.getMaxHealth() && StatDowns.tier(player, ModEffects.DEFENSE_DOWN) == which;
            });
            serverCheck(18, "...and thrown further", player -> {
                LOGGER.info("[OMORITEST] ...thrown {} blocks", player.getZ() - at(10.5, 25).z);
                return player.getZ() - at(10.5, 25).z > 4;
            });
            serverUntil(60, "...she gets her breath, then ready again", player -> one(FriendKind.AUBREY).act() == FriendBoss.Act.NONE);
        }
        serverCheck(10, "AUBREY? told to dash, OMORI stepping aside", player -> {
            put(player, 10.5, 25, 180);
            whole(player);
            had[0] = player.getHealth();
            return stand(FriendKind.AUBREY, 10.5, 20.5) && tell(FriendKind.AUBREY, FriendBoss.Act.DASH_AIM);
        });
        serverUntil(40, "...once it is set", player -> one(FriendKind.AUBREY) instanceof AubreyBoss a && a.act() == FriendBoss.Act.DASH_AIM && a.aimSet()
                && a.actAge(0) >= 0);
        serverCheck(1, "...2.2 blocks aside", player -> {
            put(player, 11.6, 25, 180);
            return true;
        });
        serverCheck(30, "...not hit", player -> player.getHealth() >= had[0]);

        // ---- HERO?
        serverCheck(1, "HERO? told to give KEL?, at 40 %, a cookie", player -> {
            put(player, 10.5, 26, 180);
            FriendBoss kel = one(FriendKind.KEL);
            stand(FriendKind.KEL, 7.5, 22);
            stand(FriendKind.HERO, 12.5, 21);
            kel.setHealth(kel.getMaxHealth() * 0.4F);
            return tell(FriendKind.HERO, FriendBoss.Act.COOKIE);
        });
        close(12.5, 21, 1.5, 0.5, 4);
        step(9, () -> screenshot("omoritest_friends_hero_jumps.png"));
        close(7.5, 22, 1.2, 0.5, 3.4);
        step(16, () -> screenshot("omoritest_friends_cookie.png"));
        serverUntil(100, "...a quarter of his HEART back", player -> {
            float now = one(FriendKind.KEL).getHealth() / one(FriendKind.KEL).getMaxHealth();
            return now > 0.6F && Math.abs(now - 0.65F) < 0.03F;
        });
        serverCheck(1, "...then to himself, at half", player -> {
            FriendBoss hero = one(FriendKind.HERO);
            one(FriendKind.KEL).setHealth(one(FriendKind.KEL).getMaxHealth());
            hero.setHealth(hero.getMaxHealth() * 0.5F);
            return tell(FriendKind.HERO, FriendBoss.Act.COOKIE);
        });
        serverUntil(120, "...a quarter back too", player -> Math.abs(one(FriendKind.HERO).getHealth() / one(FriendKind.HERO).getMaxHealth() - 0.75F) < 0.03F);
        serverCheck(1, "HERO? told to whistle", player -> tell(FriendKind.HERO, FriendBoss.Act.WHISTLE));
        close(12.5, 21, 1.5, 0.5, 4);
        step(15, () -> screenshot("omoritest_friends_hero_whistles.png"));
        serverCheck(20, "...one of the three things raised in all of them", player -> HeroBoss.RAISES.stream().filter(e ->
                FriendsFight.standing(player.serverLevel()).stream().allMatch(b -> StatDowns.tier(b, e) == 1)).count() == 1);
        for (int i = 0; i < 8; i++) {
            serverCheck(i == 0 ? 10 : 42, "(again)", player -> tell(FriendKind.HERO, FriendBoss.Act.WHISTLE));
        }
        serverCheck(42, "...after eight more: all three things, higher and higher", player -> {
            FriendBoss aubrey = one(FriendKind.AUBREY);
            int[] tiers = HeroBoss.RAISES.stream().mapToInt(e -> StatDowns.tier(aubrey, e)).toArray();
            LOGGER.info("[OMORITEST] HERO?'s whistles: tiers {}", java.util.Arrays.toString(tiers));
            return tiers[0] + tiers[1] + tiers[2] >= 7;
        });
        serverCheck(1, "(as they were)", player -> {
            FriendsFight.standing(player.serverLevel()).forEach(net.minecraft.world.entity.LivingEntity::removeAllEffects);
            return true;
        });
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "HERO? told to throw food", player -> {
            put(player, 12.5, 24, 180);
            whole(player);
            had[0] = player.getHealth();
            return tell(FriendKind.HERO, FriendBoss.Act.FOOD);
        });
        step(9, () -> screenshot("omoritest_friends_food.png"));
        serverUntil(40, "...a small hit, nothing given back", player -> {
            float lost = had[0] - player.getHealth();
            if (lost <= 0) {
                return false;
            }
            LOGGER.info("[OMORITEST] HERO?'s food: {}; on it now: {}", share(lost, player), player.getActiveEffects());
            return lost < 0.09F * player.getMaxHealth();
        });

        // ---- as they please
        serverCheck(1, "the three let go", player -> {
            FriendBoss.holdForTests = false;
            player.removeAllEffects();
            put(player, 10.5, 25, 180);
            had[0] = 0;
            seen[0] = seen[1] = 0;
            return whole(player);
        });
        java.util.Set<String> did = new java.util.TreeSet<>();
        for (int i = 0; i < 24; i++) {
            int shot = i;
            // (OMORI running to and fro across the place, as someone does who fights.)
            step(1, () -> {
                mc.options.keyLeft.setDown(shot % 4 < 2);
                mc.options.keyRight.setDown(shot % 4 >= 2);
            });
            for (int k = 0; k < 4; k++) {
                serverCheck(4, "(fighting)", player -> {
                    if (player.getZ() > at(0, 34).z) {
                        // (Thrown down the way out: back up.)
                        put(player, 10.5, 25, 180);
                    }
                    FriendsFight.standing(player.serverLevel()).forEach(b -> did.add(b.friend + " " + b.act()));
                    for (KelBall ball : player.serverLevel().getEntitiesOfClass(KelBall.class, player.getBoundingBox().inflate(60))) {
                        if (ball.getY() < at(0, 0).y - 0.01 || ball.rests() && ball.getY() > at(0, 0).y + 0.01) {
                            LOGGER.info("[OMORITEST] a ball at {}: rests {}, charged {}, {}", ball.position(), ball.rests(), ball.charged(), ball.look());
                        }
                    }
                    had[0] += player.getMaxHealth() - player.getHealth();
                    player.setHealth(player.getMaxHealth());
                    return FriendsFight.standing(player.serverLevel()).stream().allMatch(b -> FriendsTests.inside(b.position()));
                });
            }
            if (i % 3 == 1) {
                step(1, () -> screenshot("omoritest_friends_play_" + String.format("%02d", shot) + ".png"));
            }
        }
        step(1, () -> {
            mc.options.keyLeft.setDown(false);
            mc.options.keyRight.setDown(false);
        });
        serverCheck(1, "20 s of them as they please: what they did", player -> {
            LOGGER.info("[OMORITEST] in 20 s: {}; OMORI lost {}, never hitting back", did, share(had[0], player));
            return did.contains("AUBREY SWING") || did.contains("AUBREY DASH");
        });

        // ---- left, met again
        serverCheck(1, "one of them hurt, OMORI off down the way", player -> {
            FriendBoss.holdForTests = true;
            player.removeAllEffects();
            one(FriendKind.AUBREY).setHealth(10);
            put(player, 10.5, 60, 0);
            return whole(player);
        });
        serverUntil(FriendsFight.AWAY_TICKS + 20, "...they are gone, the fight off", player -> !FriendsFight.on());
        step(30, () -> check("...no bars", net.minecraft.Util.getMillis() - FearBossBars.lastDrawn > 300));
        serverCheck(1, "back up there", player -> {
            put(player, 10.5, 25, 180);
            return true;
        });
        serverUntil(100, "...the three again, whole, HERO whistling first; then the fight", player -> FriendsFight.fighting()
                && FriendsFight.standing(player.serverLevel()).size() == 3 && FriendsFight.standing(player.serverLevel()).stream()
                .allMatch(b -> b.getHealth() == b.getMaxHealth()));

        // ---- beaten one by one
        int[] exp = {0}, clams = {0};
        for (FriendKind kind : new FriendKind[]{FriendKind.KEL, FriendKind.AUBREY, FriendKind.HERO}) {
            serverCheck(5, kind + "? beaten", player -> {
                put(player, 10.5, 25, 180);
                whole(player);
                exp[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
                clams[0] = com.omori.omorimod.clams.ClamsUtil.get(player);
                FriendBoss boss = one(kind);
                stand(kind, kind == FriendKind.HERO ? 13.5 : 10.5, 22);
                from[0] = boss.getX();
                from[1] = boss.getZ();
                boss.setHealth(1);
                boss.invulnerableTime = 0;
                boss.hurt(player.damageSources().playerAttack(player), 50);
                return boss.isDeadOrDying();
            });
            close(kind == FriendKind.HERO ? 13.5 : 10.5, 22, 1.4, 0.4, 3.4);
            for (int k = 0; k < 3; k++) {
                int shot = k;
                step(4, () -> screenshot("omoritest_friends_going_" + kind.id + "_" + shot + ".png"));
            }
            serverUntil(20, "...gone at once, in a glitch", player -> one(kind) == null);
            if (kind != FriendKind.HERO) {
                serverCheck(5, "...no key yet, the fight on", player -> com.omori.omorimod.blackspace.DroppedKeys.at(player, MAP) == null && FriendsFight.fighting());
            }
        }
        serverCheck(2, "the last gone: the BLACK KEY where it was; EXP and CLAMS", player -> {
            Vec3 key = com.omori.omorimod.blackspace.DroppedKeys.at(player, MAP);
            LOGGER.info("[OMORITEST] the key at {}, HERO? gone at {}, {}; EXP +{}, CLAMS +{}", key, from[0], from[1],
                    com.omori.omorimod.exp.OmoriExp.getTotal(player) - exp[0], com.omori.omorimod.clams.ClamsUtil.get(player) - clams[0]);
            return key != null && Math.hypot(key.x - from[0], key.z - from[1]) < 1.5 && com.omori.omorimod.clams.ClamsUtil.get(player) - clams[0] == FriendKind.CLAMS;
        });
        step(1, () -> {
            check("...seen by its player", com.omori.omorimod.client.BlackSpaceClient.droppedKey(MAP) != null && !FriendsClient.fightNear());
            cameraAt(com.omori.omorimod.client.BlackSpaceClient.droppedKey(MAP).add(1.4, 1.6, 4), com.omori.omorimod.client.BlackSpaceClient.droppedKey(MAP).add(0, 0.7, 0));
        });
        step(30, () -> screenshot("omoritest_friends_key.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "...taken", player -> {
            Vec3 key = com.omori.omorimod.blackspace.DroppedKeys.at(player, MAP);
            player.connection.teleport(key.x, key.y, key.z, 180, 20);
            return true;
        });
        serverUntil(20, "...the sequence's key had", player -> BlackSpace.progress(player).keyFound(17) && com.omori.omorimod.blackspace.DroppedKeys.at(player, MAP) == null);
        step(1, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "back where they were", player -> {
            put(player, 10.5, 24, 180);
            return true;
        });
        serverCheck(40, "...nobody there any more, no scene", player -> !FriendsFight.on());
        step(1, () -> {
            check("...", !com.omori.omorimod.client.BlackSpaceScene.running());
            screenshot("omoritest_friends_after.png");
        });

        // ---- beaten by them
        commands(1, "blackspace @s reset", "blackspace @s sequence 18");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "met again after a reset", player -> {
            BlackSpace.seeScene(player, BlackSpaceSequence.onMap(MAP));
            put(player, 10.5, 25, 180);
            return whole(player);
        });
        serverUntil(100, "...the fight", player -> FriendsFight.fighting());
        // (Once held up by PLOT ARMOR: hit till it is.)
        serverUntil(200, "OMORI beaten by AUBREY?", player -> {
            if (com.omori.omorimod.battle.OmoriDefeat.active(player) || !player.isAlive()) {
                return true;
            }
            player.setHealth(1);
            player.invulnerableTime = 0;
            player.removeAllEffects();
            player.hurt(player.damageSources().mobAttack(one(FriendKind.AUBREY)), 500);
            return false;
        });
        serverUntil(200, "...the fight off, the three gone", player -> !FriendsFight.on());
        serverUntil(400, "...OMORI taken back, alive", player -> player.isAlive() && !com.omori.omorimod.battle.OmoriDefeat.active(player));
        serverCheck(1, "(let go)", player -> !(FriendBoss.holdForTests = false));
        commands(1, "effect clear @s", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    // ---------------------------------------------------------------- its follow-ups on them

    /**
     * OMORI's twelve follow-ups, each used on them as its player would (the user's: "que en la secuencia del black space 18
     * pueda usar follow ups y se muestre la energy bar"): its ENERGY bar over theirs, its wheel lit, and after each the fight
     * as it was (nobody gone from the playground, none left with its mind off), one of them beaten in the middle of one too.
     */
    static void followUps(Minecraft mc) {
        section("friends_followups");
        int[] ids = new int[3];
        int[] mark = {0};
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty normal", "effect clear @s", "emotion @s neutral",
                "clear @s", "charm @s equip none", "omoriexp @s level 40", "omoriknife set shiny_knife", "followup stage unlocked", "testplayer remove",
                "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        commands(20, "blackspace @s sequence 18");
        step(60, com.omori.omorimod.client.BlackSpaceClient::hush);
        serverCheck(1, "in PLAYGROUND, its scene seen before", player -> {
            FriendBoss.holdForTests = true;
            BlackSpace.seeScene(player, BlackSpaceSequence.onMap(MAP));
            return whole(player);
        });
        serverUntil(120, "...no fight on", player -> !FriendsFight.on());
        commands(1, "blackspace @s sequence 18");
        step(40, () -> {
            com.omori.omorimod.client.BlackSpaceClient.hush();
            mc.gui.getChat().clearMessages(false);
        });
        serverCheck(1, "up to them", player -> {
            put(player, 10.5, 25, 180);
            return true;
        });
        serverUntil(200, "...the fight on", player -> FriendsFight.fighting() && FriendsFight.standing(player.serverLevel()).stream().allMatch(FriendBoss::fights));
        serverCheck(2, "(HEART enough for every follow-up on them)", player -> {
            for (FriendKind kind : FriendKind.values()) {
                FriendBoss boss = one(kind);
                boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(4000);
                boss.setHealth(boss.getMaxHealth());
                ids[kind.ordinal()] = boss.getId();
            }
            return true;
        });

        // ---- its ENERGY bar, over their three
        ready(FollowUp.ATTACK_AGAIN, Emotion.NEUTRAL, 10.5, 25, 10.5, 23.9);
        step(5, () -> {
            check("...its ENERGY bar up over their three, half see-through", EnergyBar.shown() && EnergyBar.alpha() == 0.5F && FriendsClient.fightNear()
                    && net.minecraft.Util.getMillis() - FearBossBars.lastDrawn < 500);
            screenshot("omoritest_friends_energy.png");
        });
        step(1, () -> mc.setScreen(new SkillWheelScreen()));
        step(6, () -> screenshot("omoritest_friends_wheel.png"));
        step(1, () -> mc.setScreen(null));

        // ---- NEUTRAL
        choose(FollowUp.ATTACK_AGAIN);
        hits("...its knife hit sets it off", player -> FollowUps.running(player) == FollowUp.ATTACK_AGAIN);
        done(FollowUp.ATTACK_AGAIN, 100, ids, true);

        ready(FollowUp.TRIP, Emotion.NEUTRAL, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.TRIP);
        serverUntil(20, "...it trips KEL?, by it", player -> FollowUps.running(player) == FollowUp.TRIP);
        step(6, () -> screenshot("omoritest_friends_trip.png"));
        done(FollowUp.TRIP, 150, ids, true);

        ready(FollowUp.FINAL_STRIKE, Emotion.NEUTRAL, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.FINAL_STRIKE);
        hits("...its knife hit sets it off", player -> FollowUps.running(player) == FollowUp.FINAL_STRIKE);
        step(20, () -> screenshot("omoritest_friends_final_strike.png"));
        done(FollowUp.FINAL_STRIKE, 250, ids, true);

        // ---- HAPPY
        ready(FollowUp.SPRINT, Emotion.HAPPY, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.SPRINT);
        serverUntil(30, "...its knife at its fastest: a dash past KEL?", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            kel.invulnerableTime = 0;
            HappyFollowUps.chargeForTests(player, 1);
            KnifeTests.fullSwing(player);
            player.attack(kel);
            return kel.getHealth() < kel.getMaxHealth();
        });
        step(5, () -> screenshot("omoritest_friends_sprint.png"));
        done(FollowUp.SPRINT, 200, ids, true);

        ready(FollowUp.TRICKSHOT, Emotion.HAPPY, 10.5, 34, 10.5, 26);
        serverCheck(2, "...TRICKSHOT at KEL?, 16 blocks off", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            LOGGER.info("[OMORITEST] TRICKSHOT: in sight {}, {} blocks off", com.omori.omorimod.skill.SkillUtil.sees(player, kel), player.distanceTo(kel));
            HappyFollowUps.use(player, FollowUp.TRICKSHOT, kel);
            return HappyFollowUps.goingForTests(player) == FollowUp.TRICKSHOT;
        });
        step(14, () -> screenshot("omoritest_friends_trickshot.png"));
        done(FollowUp.TRICKSHOT, 300, ids, true);

        ready(FollowUp.FRENZY, Emotion.HAPPY, 10.5, 30, 10.5, 27);
        choose(FollowUp.FRENZY);
        serverUntil(60, "...its run's knife lands on KEL?: it drives it on", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            if (HappyFollowUps.phaseForTests(player) == HappyFollowUps.RUNNING) {
                kel.invulnerableTime = 0;
                player.attack(kel);
            }
            return HappyFollowUps.phaseForTests(player) == HappyFollowUps.PUSHING;
        });
        step(1, () -> {
            mark[0] = 0;
            alongside = () -> HappyTests.happyPlay(mark, index -> false, 4);
        });
        step(100, () -> screenshot("omoritest_friends_frenzy.png"));
        step(120, () -> screenshot("omoritest_friends_frenzy_2.png"));
        done(FollowUp.FRENZY, 500, ids, true);
        step(1, () -> alongside = null);
        // (Down the way it came: its run stops at the playground's end, or the fight would start over in the middle of it.)
        ready(FollowUp.FRENZY, Emotion.HAPPY, 10.5, 32, 10.5, 35);
        serverCheck(10, "(turned south, KEL? between it and the way it came)", player -> {
            put(player, 10.5, 32, 0);
            return true;
        });
        choose(FollowUp.FRENZY);
        serverUntil(60, "...its run's knife lands on KEL? going south", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            if (HappyFollowUps.phaseForTests(player) == HappyFollowUps.RUNNING) {
                kel.invulnerableTime = 0;
                player.attack(kel);
            }
            return HappyFollowUps.phaseForTests(player) == HappyFollowUps.PUSHING;
        });
        step(1, () -> {
            mark[0] = 0;
            alongside = () -> HappyTests.happyPlay(mark, index -> false, 4);
        });
        step(100, () -> screenshot("omoritest_friends_frenzy_south.png"));
        serverUntil(500, "...FRENZY over", player -> !FollowUps.busy(player));
        step(1, () -> alongside = null);
        serverCheck(130, "...OMORI kept at the playground, KEL? (thrown past its end) back on it: the fight on", player -> {
            FriendBoss kel = one(FriendKind.KEL);
            double row = com.omori.omorimod.headspace.Headspace.tileY(MAP, player.getZ());
            double kelRow = com.omori.omorimod.headspace.Headspace.tileY(MAP, kel.getZ());
            LOGGER.info("[OMORITEST] FRENZY south: OMORI at row {}, KEL? at row {}", String.format(Locale.ROOT, "%.1f", row), String.format(Locale.ROOT, "%.1f", kelRow));
            return FriendsFight.fighting() && FriendsFight.fighters(player.serverLevel()).contains(player) && row < 39 && kelRow < 39
                    && !kel.isNoAi() && FriendsFight.standing(player.serverLevel()).size() == 3;
        });

        // ---- ANGRY
        ready(FollowUp.CRIPPLING_STAB, Emotion.ANGRY, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.CRIPPLING_STAB);
        hits("...its knife hit sets it off", player -> FollowUps.armed(player) == null && AngryFollowUps.goingForTests(player) == FollowUp.CRIPPLING_STAB);
        done(FollowUp.CRIPPLING_STAB, 200, ids, true);

        ready(FollowUp.LACERATION, Emotion.ANGRY, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.LACERATION);
        step(14, () -> screenshot("omoritest_friends_laceration.png"));
        done(FollowUp.LACERATION, 100, ids, true);

        ready(FollowUp.TERMINATE, Emotion.ANGRY, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.TERMINATE);
        serverCheck(20, "...its charge let go of: its wrath kept", player -> {
            AngryFollowUps.releaseForTests(player);
            return AngryFollowUps.phaseForTests(player) == 3;
        });
        step(5, () -> screenshot("omoritest_friends_terminate_kept.png"));
        hits("...its knife hit: done to KEL?", player -> AngryFollowUps.phaseForTests(player) == 4);
        step(20, () -> screenshot("omoritest_friends_terminate.png"));
        done(FollowUp.TERMINATE, 300, ids, true);

        // ---- SAD
        for (FollowUp stance : new FollowUp[]{FollowUp.DEFENSIVE_RECOVERY, FollowUp.STABBING_STANCE}) {
            ready(stance, Emotion.SAD, 10.5, 25, 10.5, 23.9);
            choose(stance);
            serverCheck(16, "...a hit of its knife meanwhile", player -> {
                FriendBoss kel = one(FriendKind.KEL);
                kel.invulnerableTime = 0;
                KnifeTests.fullSwing(player);
                player.attack(kel);
                return SadFollowUps.goingForTests(player) == stance;
            });
            step(14, () -> screenshot("omoritest_friends_" + stance.name().toLowerCase(Locale.ROOT) + ".png"));
            serverCheck(1, "...its time over", SadFollowUps::expireForTests);
            done(stance, 60, ids, false);
        }

        ready(FollowUp.MEMENTO_MORI, Emotion.SAD, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.MEMENTO_MORI);
        for (int word = 0; word < MementoMori.PHRASES_EACH; word++) {
            serverCheck(4, "(a word typed)", MementoMori::typeForTests);
        }
        serverUntil(80, "...up, its hit ahead of it", player -> MementoMori.phaseForTests(player) == 1);
        hits("...its knife hit sets it off", player -> MementoMori.phaseForTests(player) == 2);
        step(30, () -> screenshot("omoritest_friends_memento.png"));
        done(FollowUp.MEMENTO_MORI, 400, ids, true);

        // ---- one of them beaten in the middle of one
        ready(FollowUp.FINAL_STRIKE, Emotion.NEUTRAL, 10.5, 25, 10.5, 23.9);
        choose(FollowUp.FINAL_STRIKE);
        serverCheck(1, "(KEL? nearly beaten)", player -> {
            one(FriendKind.KEL).setHealth(20);
            return true;
        });
        hits("...its knife hit sets it off", player -> FollowUps.running(player) == FollowUp.FINAL_STRIKE);
        serverUntil(100, "...KEL? beaten by one of its cuts, gone", player -> one(FriendKind.KEL) == null);
        serverUntil(200, "...the follow-up over, OMORI its own again", player -> !FollowUps.busy(player));
        serverCheck(10, "...the fight on with the two", player -> FriendsFight.fighting() && FriendsFight.standing(player.serverLevel()).size() == 2);
        step(1, () -> screenshot("omoritest_friends_two.png"));
        serverCheck(1, "(let go)", player -> !(FriendBoss.holdForTests = false));
        commands(1, "emotion @s neutral", "effect clear @s", "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /** OMORI feeling {@code feeling}, whole, its ENERGY full, before KEL? (the other two aside); its follow-up lit on its wheel. */
    private static void ready(FollowUp what, Emotion feeling, double tx, double ty, double kelTx, double kelTy) {
        serverCheck(20, what + ": (ready)", player -> {
            EmotionUtil.setAndSync(player, feeling);
            player.removeAllEffects();
            whole(player);
            put(player, tx, ty, 180);
            OmoriBattle.setEnergyForTests(player, 10);
            FriendsFight.standing(player.serverLevel()).forEach(b -> {
                b.removeAllEffects();
                b.setHealth(b.getMaxHealth());
                b.invulnerableTime = 0;
            });
            return stand(FriendKind.KEL, kelTx, kelTy) && stand(FriendKind.AUBREY, 7.5, 22) && stand(FriendKind.HERO, 12.5, 21);
        });
        step(4, () -> check("..." + what + " usable", SkillWheelScreen.unusable(what) == null));
    }

    /** That one chosen on its wheel. */
    private static void choose(FollowUp what) {
        serverCheck(1, "..." + what + " chosen", player -> {
            FollowUps.choose(player, what);
            return FollowUps.armed(player) == what || FollowUps.busy(player);
        });
    }

    /** OMORI's knife at KEL?, whole swings of it, till {@code begun}. */
    private static void hits(String name, java.util.function.Predicate<ServerPlayer> begun) {
        serverUntil(60, name, player -> {
            if (begun.test(player)) {
                return true;
            }
            FriendBoss kel = one(FriendKind.KEL);
            kel.invulnerableTime = 0;
            KnifeTests.fullSwing(player);
            player.attack(kel);
            return begun.test(player);
        });
    }

    /** That one over; the fight as it was: all three there, at the playground, their minds on ({@code hurts}: KEL? hurt by it). */
    private static void done(FollowUp what, int within, int[] ids, boolean hurts) {
        serverUntil(within, "..." + what + " over", player -> !FollowUps.busy(player) && FollowUps.armed(player) == null);
        serverCheck(20, "...the fight as it was after it", player -> {
            List<FriendBoss> all = FriendsFight.standing(player.serverLevel());
            FriendBoss kel = one(FriendKind.KEL);
            HsWorld.Placement place = HsWorld.placement(MAP);
            LOGGER.info("[OMORITEST] {}: OMORI at tile {} {}, KEL? at {} {}, {} HEART gone; mind on: {}", what,
                    String.format(Locale.ROOT, "%.1f", (player.getX() - place.blockX(0)) / 2), String.format(Locale.ROOT, "%.1f", (player.getZ() - place.blockZ(0)) / 2),
                    String.format(Locale.ROOT, "%.1f", (kel.getX() - place.blockX(0)) / 2), String.format(Locale.ROOT, "%.1f", (kel.getZ() - place.blockZ(0)) / 2),
                    kel.getMaxHealth() - kel.getHealth(), all.stream().noneMatch(Mob::isNoAi));
            return FriendsFight.fighting() && FriendsFight.fighters(player.serverLevel()).contains(player) && all.size() == 3
                    && all.stream().allMatch(b -> b.getId() == ids[b.friend.ordinal()] && !b.isNoAi() && inside(b.position()))
                    && (!hurts || kel.getHealth() < kel.getMaxHealth());
        });
    }

    /** The camera near that tile (one of the three put there), so far aside, up and before it. */
    private static void close(double tx, double tz, double aside, double up, double before) {
        step(1, () -> cameraAt(at(tx, tz).add(aside, 1 + up, before), at(tx, tz).add(0, 0.9, 0)));
    }

    /** Whether that is still at the playground (nobody run off out of it or through a hedge). */
    static boolean inside(Vec3 at) {
        HsWorld.Placement place = HsWorld.placement(MAP);
        double tx = (at.x - place.blockX(0)) / 2, ty = (at.z - place.blockZ(0)) / 2;
        return ty > 15 && ty < 41 && tx > -0.5 && tx < 21.5 && at.y > place.y() - 1;
    }
}
