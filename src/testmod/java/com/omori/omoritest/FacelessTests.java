package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.faceless.FacelessScene;
import com.omori.omorimod.faceless.FacelessKind;
import com.omori.omorimod.faceless.FacelessMob;
import com.omori.omorimod.faceless.MeatRoom;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * MEAT ROOM survived (faceless/): no key there; the faceless ones begin to come out of its holes after five seconds, watched;
 * hit while they climb they fall; out, they walk after OMORI and hit it; more and more of them; after three minutes the
 * next one beaten leaves the BLACK KEY, and they go on coming till OMORI is gone, and
 * again when it is back. None beaten, they learn to run one after another; a hole stepped on may have one that takes OMORI's
 * leg; one that runs dives at it. OMORI only running, in circles: some of them wait for it on its way.
 */
final class FacelessTests {

    private FacelessTests() {
    }

    private static final int MAP = MeatRoom.MAP, INDEX = 10;

    private static Vec3 tile(double tx, double ty) {
        return BlackSpace.tileCentre(MAP, new int[]{0, 0}).add(2 * tx, 0, 2 * ty);
    }

    private static void put(ServerPlayer player, double tx, double ty, float yaw) {
        Vec3 to = tile(tx, ty);
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.teleport(to.x, to.y, to.z, yaw, 10);
    }

    /** Beaten by OMORI, however often its blows MISS. */
    private static void beat(ServerPlayer player, FacelessMob mob) {
        for (int i = 0; i < 40 && !mob.isDeadOrDying(); i++) {
            mob.invulnerableTime = 0;
            mob.hurt(player.damageSources().playerAttack(player), 1000);
        }
    }

    private static boolean whole(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return true;
    }

    private static void enter() {
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "clear @s", "charm @s equip none", "omoriexp @s level 35", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "nothing held", player -> {
            MeatRoom.holdForTests = MeatRoom.noneForTests = MeatRoom.blindForTests = MeatRoom.plainForTests = false;
            MeatRoom.grabsForTests = -1;
            MeatRoom.speedForTests = 1;
            return true;
        });
    }

    /** The camera on a hole from one of its sides (0 before it: where it faces, OMORI's side; 1, 2 its sides; 3 behind). */
    private static void look(double tx, double ty, double dx, double dz, double up) {
        step(1, () -> cameraAt(tile(tx, ty).add(dx, up, dz), tile(tx, ty).add(0, 0.55, 0)));
    }

    static void opening(Minecraft mc) {
        section("bs_11_opening");
        long[] since = {0, 0};
        float[] heart = {0};
        enter();
        commands(20, "blackspace @s sequence 11");
        serverCheck(1, "in MEAT ROOM", player -> {
            since[0] = player.level().getGameTime();
            return com.omori.omorimod.headspace.Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == MAP;
        });
        step(60, BlackSpaceClient::hush);
        step(1, () -> check("no BLACK KEY there", com.omori.omorimod.blackspace.BlackSpaceSequence.onMap(MAP).key() == null && BlackSpaceClient.droppedKey(MAP) == null));
        serverCheck(1, "...nobody yet", player -> !MeatRoom.on() && whole(player));
        serverUntil(80, "...five seconds in, they begin", player -> {
            since[1] = player.level().getGameTime() - since[0];
            return MeatRoom.on();
        });
        serverCheck(1, "...no sooner, no later", player -> {
            LOGGER.info("[OMORITEST] they begin {} ticks after OMORI is seen there", since[1]);
            return since[1] >= 75 && since[1] <= 115;
        });
        until(10, "...watched as a film", () -> FacelessScene.playing() && mc.screen instanceof CinematicScreen && mc.getCameraEntity() != mc.player);
        int[] at = {12, 22, 34, 50, 64, 76, 88, 98, 108, 120, 134, 150};
        int before = 6;
        for (int t : at) {
            step(t - before, () -> screenshot("omoritest_bs11_opening_" + t + ".png"));
            before = t + 1;
        }
        until(40, "...over, back in OMORI's head", () -> !FacelessScene.playing() && mc.screen == null && mc.getCameraEntity() == mc.player);
        serverCheck(1, "...some of them out and walking, OMORI not touched", player -> {
            var ones = MeatRoom.ones();
            LOGGER.info("[OMORITEST] {} of them: {}", ones.size(), ones.stream().map(o -> o.who() + " " + o.state()).toList());
            return ones.size() == 6 && ones.stream().filter(o -> o.state() == FacelessMob.State.WALK).count() >= 4 && player.getHealth() >= player.getMaxHealth() - 0.01F;
        });
        step(2, () -> screenshot("omoritest_bs11_after.png"));
        serverUntil(10, "...the survival on", player -> MeatRoom.surviving());

        // As they come, five times as fast: how many, from how far; whoever they reach is hit.
        Set<Integer> seen = new HashSet<>();
        int[] most = {0}, blows = {0}, full = {0};
        double[] slow = {0};
        double[] nearest = {99, 0};
        serverUntil(900, "...more and more of them come", player -> {
            MeatRoom.speedForTests = 5;
            var ones = MeatRoom.ones();
            for (FacelessMob one : ones) {
                if (seen.add(one.getId()) && one.tickCount < 5) {
                    double far = one.position().subtract(player.position()).horizontalDistance() / 2;
                    nearest[0] = Math.min(nearest[0], far);
                    nearest[1] = Math.max(nearest[1], far);
                }
            }
            most[0] = Math.max(most[0], MeatRoom.many());
            if (MeatRoom.many() == MeatRoom.MOST) {
                full[0]++;
                slow[0] = Math.max(slow[0], player.server.getAverageTickTimeNanos() / 1e6);
            }
            if (player.getHealth() < player.getMaxHealth() - 0.01F) {
                heart[0] = Math.max(heart[0], (player.getMaxHealth() - player.getHealth()) / player.getMaxHealth());
                blows[0]++;
            }
            whole(player);
            // (One beaten now and then, so that there is room.)
            if (player.level().getGameTime() % 100 == 0) {
                ones.stream().filter(o -> o.state() == FacelessMob.State.WALK).findFirst().ifPresent(o -> o.hurt(player.damageSources().playerAttack(player), 1000));
            }
            return MeatRoom.survived();
        });
        step(1, () -> screenshot("omoritest_bs11_many.png"));
        serverCheck(1, "...twenty at once, no more, never on top of OMORI; hit by those that reach it", player -> {
            LOGGER.info("[OMORITEST] {} in all, {} at most at once, come {} to {} tiles away; {} blows, the hardest {} % of its HEART", seen.size(), most[0],
                    String.format(Locale.ROOT, "%.1f", nearest[0]), String.format(Locale.ROOT, "%.1f", nearest[1]), blows[0], String.format(Locale.ROOT, "%.1f", 100 * heart[0]));
            LOGGER.info("[OMORITEST] twenty of them for {} ticks; a server tick then {} ms on average at most", full[0], String.format(Locale.ROOT, "%.1f", slow[0]));
            return seen.size() >= 25 && most[0] == MeatRoom.MOST && full[0] > 20 && slow[0] < 50 && nearest[0] >= 2.2 && nearest[1] <= 8.3 && blows[0] > 0 && heart[0] < 0.2F;
        });
        serverCheck(1, "left: all of it over", player -> {
            MeatRoom.speedForTests = 1;
            return whole(player);
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverUntil(20, "...nobody there any more", player -> !MeatRoom.on() && MeatRoom.ones().isEmpty());
    }

    static void survival(Minecraft mc) {
        section("bs_11_survival");
        int[] wallet = {0, 0}, one = {0};
        float[] was = {0, 0};
        enter();
        commands(20, "blackspace @s sequence 11");
        step(60, BlackSpaceClient::hush);
        serverUntil(400, "the survival on", player -> MeatRoom.surviving());
        serverCheck(1, "none by itself; those there gone", player -> {
            MeatRoom.noneForTests = MeatRoom.plainForTests = true;
            MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
            put(player, 15, 18, 180);
            return whole(player);
        });
        // One hanging on at the edge, seen from its four sides (hole 16, 13: OMORI south of it).
        serverCheck(2, "one coming out of a hole", player -> {
            FacelessMob mob = MeatRoom.come(player.serverLevel(), new int[]{16, 13}, 400);
            one[0] = mob.getId();
            put(player, 16, 16, 180);
            return mob.state() == FacelessMob.State.CLIMB && MeatRoom.holes().stream().anyMatch(h -> h[0] == 16 && h[1] == 13);
        });
        double[][] sides = {{0.4, 3}, {3, 0.4}, {-3, 0.4}, {0.4, -3}};
        for (int i = 0; i < sides.length; i++) {
            int n = i;
            look(16, 13, sides[i][0], sides[i][1], 1.3);
            step(i == 0 ? 3 : 8, () -> screenshot("omoritest_bs11_climb_" + n + ".png"));
        }
        look(16, 13, 0.6, 2.4, 2.6);
        step(8, () -> screenshot("omoritest_bs11_climb_above.png"));
        serverCheck(1, "...hit: it falls, not hurt nor beaten", player -> {
            put(player, 16, 14.2, 180);
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            boolean climbing = mob.state() == FacelessMob.State.CLIMB;
            player.attack(mob);
            LOGGER.info("[OMORITEST] climbing {}, hit: {}", climbing, mob.state());
            return climbing && mob.state() == FacelessMob.State.FALL && mob.getHealth() == mob.getMaxHealth();
        });
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(i == 0 ? 2 : 4, () -> screenshot("omoritest_bs11_fall_" + n + ".png"));
        }
        serverUntil(20, "...gone down it", player -> player.level().getEntity(one[0]) == null);

        // The same from over the hole.
        serverCheck(1, "another, seen from above", player -> {
            put(player, 16, 16, 180);
            one[0] = MeatRoom.come(player.serverLevel(), new int[]{16, 13}, 400).getId();
            return true;
        });
        look(16, 13, 0.2, 1.1, 3);
        step(26, () -> screenshot("omoritest_bs11_over_0.png"));
        serverCheck(1, "...hit", player -> player.level().getEntity(one[0]).hurt(player.damageSources().playerAttack(player), 1));
        for (int i = 1; i < 6; i++) {
            int n = i;
            step(i == 1 ? 1 : 3, () -> screenshot("omoritest_bs11_over_" + n + ".png"));
        }
        serverUntil(30, "...gone", player -> player.level().getEntity(one[0]) == null);

        // Each of the five, half out.
        serverCheck(1, "the five of them", player -> {
            put(player, 9, 15.5, 180);
            int[][] row = {{7, 11}, {9, 11}, {11, 11}, {13, 11}, {15, 11}};
            for (int[] h : row) {
                MeatRoom.come(player.serverLevel(), h, 80);
            }
            return MeatRoom.ones().size() >= 5;
        });
        look(11, 11, 0, 6.5, 2.2);
        step(30, () -> screenshot("omoritest_bs11_row.png"));
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(i == 0 ? 63 : 4, () -> screenshot("omoritest_bs11_jump_" + n + ".png"));
        }
        serverUntil(60, "...all of them out, walking", player -> MeatRoom.ones().stream().allMatch(o -> o.state() == FacelessMob.State.WALK) && whole(player));
        step(10, () -> screenshot("omoritest_bs11_walk.png"));
        step(1, () -> cameraAt(null, null));

        // How fast one walks: as they were at first, and as they are now.
        java.util.List<Double> before = new java.util.ArrayList<>(), now = new java.util.ArrayList<>();
        serverCheck(1, "one to be timed", player -> {
            MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
            put(player, 16, 18, 180);
            one[0] = MeatRoom.come(player.serverLevel(), new int[]{7, 11}, 1).getId();
            return whole(player);
        });
        serverUntil(60, "...on its feet", player -> ((FacelessMob) player.level().getEntity(one[0])).state() == FacelessMob.State.WALK);
        Vec3[] last = {null};
        int[] n0 = {0, 0};
        serverUntil(60, "...timed", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            int t = n0[0]++;
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.235 * (t < 24 ? 1 : Math.sqrt(FacelessMob.QUICKER)));
            // (By its own ticks: a server that was behind gives two of them between one look and the next.)
            int ticks = mob.tickCount - n0[1];
            if (last[0] != null && t % 24 > 10 && ticks > 0) {
                (t < 24 ? before : now).add(mob.position().subtract(last[0]).horizontalDistance() / ticks);
            }
            last[0] = mob.position();
            n0[1] = mob.tickCount;
            return t >= 46;
        });
        serverCheck(1, "...half as fast again", player -> {
            before.sort(null);
            now.sort(null);
            double a = 20 * before.get(before.size() / 2), b = 20 * now.get(now.size() / 2);
            LOGGER.info("[OMORITEST] walking: {} blocks a second before, {} now: x{}", String.format(Locale.ROOT, "%.2f", a), String.format(Locale.ROOT, "%.2f", b), String.format(Locale.ROOT, "%.2f", b / a));
            return b / a > 1.4 && b / a < 1.6;
        });

        // One comes up to OMORI and hits it.
        serverCheck(1, "one of them left", player -> {
            var ones = MeatRoom.ones();
            for (int i = 1; i < ones.size(); i++) {
                ones.get(i).discard();
            }
            one[0] = ones.get(0).getId();
            was[0] = player.getHealth();
            return whole(player);
        });
        serverUntil(200, "...comes to OMORI and hits it", player -> {
            was[1] = 100 * (player.getMaxHealth() - player.getHealth()) / player.getMaxHealth();
            return was[1] > 0.1F;
        });
        step(1, () -> screenshot("omoritest_bs11_hits.png"));
        serverCheck(1, "...for about 5 % of its HEART", player -> {
            LOGGER.info("[OMORITEST] its hit: {} % of OMORI's HEART", String.format(Locale.ROOT, "%.1f", was[1]));
            return was[1] > 3 && was[1] < 8 && whole(player);
        });
        // Hurt, then beaten: too soon for the key.
        serverCheck(1, "hurt", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            mob.invulnerableTime = 0;
            mob.hurt(player.damageSources().playerAttack(player), mob.getMaxHealth() * 0.2F);
            was[0] = mob.getMaxHealth() / com.omori.omorimod.foe.OmoriFoe.omoriHit(com.omori.omorimod.stats.OmoriStats.forLevel(35));
            LOGGER.info("[OMORITEST] {} HEART, {} of OMORI's hits", mob.getMaxHealth(), was[0]);
            return mob.isAlive() && mob.getHealth() < mob.getMaxHealth();
        });
        step(2, () -> screenshot("omoritest_bs11_hurt.png"));
        serverCheck(8, "...beaten", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            beat(player, mob);
            return mob.isDeadOrDying();
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            step(4, () -> screenshot("omoritest_bs11_going_" + n + ".png"));
        }
        serverUntil(20, "...gone in a glitch, no key: too soon", player -> player.level().getEntity(one[0]) == null && DroppedKeys.at(player, MAP) == null);

        // Three minutes survived: one sent back down takes nothing; the next beaten on its feet has the key.
        serverUntil(60, "three minutes survived", player -> {
            MeatRoom.speedForTests = 100;
            whole(player);
            return MeatRoom.survived();
        });
        serverCheck(1, "one more comes, another beyond", player -> {
            MeatRoom.speedForTests = 1;
            put(player, 16, 16, 180);
            one[0] = MeatRoom.come(player.serverLevel(), new int[]{16, 13}, 20).getId();
            MeatRoom.come(player.serverLevel(), new int[]{9, 11}, 300);
            return true;
        });
        serverCheck(20, "...sent back down", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            mob.hurt(player.damageSources().playerAttack(player), 1000);
            return mob.state() == FacelessMob.State.FALL;
        });
        serverCheck(30, "...no key", player -> DroppedKeys.at(player, MAP) == null && MeatRoom.survived());
        serverCheck(1, "the next one", player -> {
            one[0] = MeatRoom.come(player.serverLevel(), new int[]{16, 13}, 10).getId();
            return true;
        });
        serverUntil(80, "...on its feet, beaten", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            whole(player);
            if (mob.state() != FacelessMob.State.WALK) {
                return false;
            }
            wallet[0] = com.omori.omorimod.exp.OmoriExp.getTotal(player);
            wallet[1] = com.omori.omorimod.clams.ClamsUtil.get(player);
            beat(player, mob);
            return mob.isDeadOrDying();
        });
        serverUntil(24, "...it leaves the BLACK KEY, with EXP and CLAMS", player -> DroppedKeys.at(player, MAP) != null
                && com.omori.omorimod.clams.ClamsUtil.get(player) - wallet[1] == FacelessKind.CLAMS && com.omori.omorimod.exp.OmoriExp.getTotal(player) - wallet[0] >= FacelessKind.EXP);
        step(1, () -> {
            Vec3 key = BlackSpaceClient.droppedKey(MAP);
            check("...seen by its player", key != null);
            cameraAt(key.add(1, 1.5, 3.6), key.add(0, 0.7, 0));
        });
        step(24, () -> screenshot("omoritest_bs11_key.png"));
        step(1, () -> cameraAt(null, null));
        int[] many = {0, 0};
        serverCheck(1, "...the others still there, after OMORI", player -> {
            many[0] = MeatRoom.many();
            many[1] = DroppedKeys.at(player, MAP) == null ? 1 : 0;
            MeatRoom.noneForTests = false;
            return MeatRoom.surviving() && many[0] >= 1 && many[1] == 0 && whole(player);
        });
        serverUntil(120, "...and more of them coming, the key lying there", player -> {
            whole(player);
            return MeatRoom.many() >= many[0] + 3 && DroppedKeys.at(player, MAP) != null;
        });
        step(1, () -> screenshot("omoritest_bs11_key_more.png"));
        serverUntil(200, "...another beaten: no second key nor reward", player -> {
            whole(player);
            if (one[0] >= 0) {
                MeatRoom.ones().stream().filter(o -> o.isAlive() && o.state() == FacelessMob.State.WALK).findFirst().ifPresent(o -> {
                    wallet[1] = com.omori.omorimod.clams.ClamsUtil.get(player);
                    beat(player, o);
                    many[1] = o.getId();
                    one[0] = -1;
                });
                return false;
            }
            return player.level().getEntity(many[1]) == null && com.omori.omorimod.clams.ClamsUtil.get(player) == wallet[1];
        });
        serverCheck(1, "...taken", player -> {
            Vec3 key = DroppedKeys.at(player, MAP);
            player.connection.teleport(key.x, key.y, key.z, 180, 20);
            return true;
        });
        serverUntil(20, "...the sequence's key had", player -> BlackSpace.progress(player).keyFound(INDEX) && DroppedKeys.at(player, MAP) == null);
        step(1, BlackSpaceClient::hush);
        serverCheck(1, "...taken, they still come", player -> {
            many[0] = MeatRoom.many();
            return MeatRoom.surviving() && whole(player);
        });
        serverUntil(120, "...more of them", player -> whole(player) && MeatRoom.many() >= many[0] + 2);
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverUntil(20, "...OMORI gone: over", player -> !MeatRoom.on() && MeatRoom.ones().isEmpty());
        commands(20, "blackspace @s sequence 11");
        boolean[] film = {false};
        until(260, "...back with its key: they come again", () -> {
            film[0] |= FacelessScene.playing();
            return !mc.level.getEntitiesOfClass(FacelessMob.class, mc.player.getBoundingBox().inflate(60)).isEmpty();
        });
        serverUntil(300, "...more and more of them", player -> whole(player) && MeatRoom.many() >= 8);
        step(1, () -> check("...no film again", !film[0] && !FacelessScene.playing()));
        serverUntil(200, "...one beaten: no other key, nothing given", player -> {
            whole(player);
            if (one[0] != -2) {
                MeatRoom.ones().stream().filter(o -> o.isAlive() && o.state() == FacelessMob.State.WALK).findFirst().ifPresent(o -> {
                    wallet[1] = com.omori.omorimod.clams.ClamsUtil.get(player);
                    beat(player, o);
                    many[1] = o.getId();
                    one[0] = -2;
                });
                return false;
            }
            return player.level().getEntity(many[1]) == null && DroppedKeys.at(player, MAP) == null && com.omori.omorimod.clams.ClamsUtil.get(player) == wallet[1];
        });
        serverCheck(1, "nothing held", player -> {
            MeatRoom.noneForTests = false;
            return whole(player);
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /** OMORI only runs, sprinting, in a circle, and along the walls (radius 0), jumping as it goes, the quickest there is: how often it is hit in so long, all of them after it, and as they are. */
    static void running(Minecraft mc) {
        section("bs_11_running");
        enter();
        commands(20, "blackspace @s sequence 11");
        step(60, BlackSpaceClient::hush);
        serverUntil(400, "the survival on", player -> MeatRoom.surviving());
        until(40, "...in OMORI's head", () -> !FacelessScene.playing() && mc.screen == null);
        int[][] hits = new int[3][2];
        int[] radii = {8, 13, 0};
        for (int r = 0; r < 3; r++) {
            for (int way = 0; way < 2; way++) {
                int radius = radii[r], row = r, column = way, lasts = radius == 0 ? 860 : 500;
                double fromX = radius == 0 ? 15 : 15 + radius / 2.0, fromY = radius == 0 ? 0.2 : 15;
                serverCheck(1, "twenty of them about OMORI", player -> {
                    MeatRoom.noneForTests = MeatRoom.plainForTests = true;
                    MeatRoom.blindForTests = column == 0;
                    MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
                    put(player, fromX, fromY, radius == 0 ? -90 : 0);
                    whole(player);
                    return true;
                });
                serverCheck(3, "...out of their holes", player -> {
                    int[] n = {0};
                    MeatRoom.holes().stream().filter(h -> (radius == 0 || h[0] % 3 == 0) && Math.hypot(h[0] - fromX, h[1] - fromY) > 4 && Math.hypot(h[0] - fromX, h[1] - fromY) < 11)
                            .limit(MeatRoom.MOST).forEach(h -> {
                                MeatRoom.come(player.serverLevel(), h, 5);
                                n[0]++;
                            });
                    return n[0] == MeatRoom.MOST;
                });
                int[] t = {0};
                Vec3 middle = tile(15, 15);
                double[] speed = {0};
                int[] posted = {0};
                float[] heart = {0};
                until(lasts + 5, radius == 0 ? "...run along the walls" : "...run round, " + radius + " blocks from the middle", () -> {
                    double x = mc.player.getX() - middle.x, z = mc.player.getZ() - middle.z, a = Math.atan2(z, x);
                    double way2 = a + Math.PI / 2 + Math.max(-1.2, Math.min(1.2, (Math.hypot(x, z) - radius) * 0.5));
                    if (radius == 0) {
                        // (Round by the walls: x more to the south wall, west, north, east again.)
                        double in = 28.6;
                        way2 = z < -in + 1 && x < in - 0.6 ? 0 : x > in - 1 && z < in - 0.6 ? Math.PI / 2 : z > in - 1 && x > -in + 0.6 ? Math.PI : -Math.PI / 2;
                        mc.options.keyJump.setDown(true);
                    }
                    mc.player.setYRot((float) Math.toDegrees(way2) - 90);
                    mc.options.keyUp.setDown(true);
                    mc.options.keySprint.setDown(true);
                    speed[0] += Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo);
                    withServerPlayer(player -> {
                        player.getFoodData().setFoodLevel(20);
                        if (player.getHealth() < player.getMaxHealth() - 0.01F) {
                            if (t[0] > 60) {
                                hits[row][column]++;
                            }
                            player.setHealth(player.getMaxHealth());
                        }
                        posted[0] = Math.max(posted[0], (int) MeatRoom.ones().stream().filter(o -> o.post() != null).count());
                    });
                    // (Not along the walls: with the camera away OMORI stands still.)
                    if (t[0] == 200 && column == 1 && radius > 0) {
                        cameraAt(middle.add(0, 21, 15), middle.add(0, 0, 1));
                    }
                    if (column == 1 && (t[0] == 215 || t[0] == 235 || t[0] == 255 || radius == 0 && t[0] % 60 == 0)) {
                        screenshot("omoritest_bs11_running_" + radius + "_" + t[0] + ".png");
                    }
                    if (t[0] == 260 && radius > 0) {
                        cameraAt(null, null);
                    }
                    if (column == 1 && t[0] == 330) {
                        screenshot("omoritest_bs11_running_" + radius + "_own.png");
                    }
                    return ++t[0] >= lasts;
                });
                step(1, () -> {
                    mc.options.keyUp.setDown(false);
                    mc.options.keySprint.setDown(false);
                    mc.options.keyJump.setDown(false);
                    LOGGER.info("[OMORITEST] {} blocks round (0: along the walls), {}: {} blocks a second, hit {} times in {} s; {} at most shutting its ways", radius, column == 0 ? "all after it" : "as they are",
                            String.format(Locale.ROOT, "%.2f", speed[0] * 20 / lasts), hits[row][column], (lasts - 60) / 20, posted[0]);
                });
            }
            int row = r;
            boolean radius0 = radii[r] == 0;
            step(1, () -> check(radius0 ? "...caught now, running along the walls" : "...caught now, running in circles", hits[row][1] >= 8 && hits[row][1] > 2 * hits[row][0]));
        }
        serverCheck(1, "nothing held", player -> {
            MeatRoom.noneForTests = MeatRoom.blindForTests = false;
            return whole(player);
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /** The survival on, nobody there but those asked for, OMORI at that tile. */
    private static void alone(Minecraft mc, double tx, double ty, float yaw) {
        enter();
        commands(20, "blackspace @s sequence 11");
        step(60, BlackSpaceClient::hush);
        serverUntil(400, "the survival on", player -> MeatRoom.surviving());
        until(40, "...in OMORI's head", () -> !FacelessScene.playing() && mc.screen == null);
        serverCheck(1, "none by itself; those there gone", player -> {
            MeatRoom.noneForTests = true;
            MeatRoom.grabsForTests = 0;
            MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
            put(player, tx, ty, yaw);
            return whole(player);
        });
    }

    private static void done() {
        serverCheck(1, "nothing held", player -> {
            MeatRoom.noneForTests = false;
            MeatRoom.grabsForTests = -1;
            return whole(player);
        });
        commands(1, "blackspace @s reset", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
    }

    /** None beaten: they learn to run, one after another, sooner and sooner; one that runs beaten changes nothing, one that walks, all. */
    static void learning(Minecraft mc) {
        section("bs_11_learning");
        alone(mc, 15, 15, 0);
        java.util.List<Long> when = new java.util.ArrayList<>();
        long[] from = {0, 0, 0};
        int[] many = {0};
        serverCheck(1, "eight of them", player -> {
            for (int[] h : new int[][]{{7, 11}, {9, 11}, {11, 11}, {13, 11}, {15, 11}, {7, 17}, {9, 17}, {11, 17}}) {
                MeatRoom.come(player.serverLevel(), h, 1);
            }
            return MeatRoom.many() == 8;
        });
        serverUntil(60, "...one on its feet", player -> {
            from[0] = player.level().getGameTime();
            return MeatRoom.ones().stream().anyMatch(o -> o.state() == FacelessMob.State.WALK);
        });
        java.util.function.Predicate<ServerPlayer> look = player -> {
            whole(player);
            int run = (int) MeatRoom.ones().stream().filter(FacelessMob::runs).count();
            if (run > many[0]) {
                when.add(player.level().getGameTime());
            }
            many[0] = run;
            return false;
        };
        serverUntil(110, "...five seconds, one learns to run", player -> look.test(player) || when.size() == 1);
        serverUntil(100, "...another, sooner", player -> look.test(player) || when.size() == 2);
        serverCheck(1, "one that runs beaten", player -> {
            FacelessMob one = MeatRoom.ones().stream().filter(o -> o.runs()).findFirst().orElseThrow();
            beat(player, one);
            return one.isDeadOrDying();
        });
        serverUntil(90, "...the next learns as soon as it would have", player -> look.test(player) || when.size() == 3);
        serverCheck(1, "...sooner each time", player -> {
            LOGGER.info("[OMORITEST] learnt to run: {} ticks after the first was up, then {}, {}", when.get(0) - from[0], when.get(1) - when.get(0), when.get(2) - when.get(1));
            return Math.abs(when.get(0) - from[0] - 100) <= 4 && Math.abs(when.get(1) - when.get(0) - 85) <= 3 && Math.abs(when.get(2) - when.get(1) - 72) <= 3;
        });
        serverCheck(10, "one that walks beaten", player -> {
            FacelessMob one = MeatRoom.ones().stream().filter(o -> !o.runs() && o.state() == FacelessMob.State.WALK).findFirst().orElseThrow();
            beat(player, one);
            from[1] = player.level().getGameTime();
            return one.isDeadOrDying();
        });
        serverUntil(110, "...five seconds again from there", player -> look.test(player) || when.size() == 4);
        serverCheck(1, "...counted", player -> {
            LOGGER.info("[OMORITEST] ...the next {} ticks after it", when.get(3) - from[1]);
            return Math.abs(when.get(3) - from[1] - 100) <= 4;
        });
        serverUntil(400, "...in the end all of them run", player -> look.test(player) || MeatRoom.ones().stream().filter(o -> o.isAlive()).allMatch(FacelessMob::runs));
        // How fast one runs: against one that walks, both going a long way.
        serverCheck(1, "one that walks and one that runs", player -> {
            MeatRoom.plainForTests = MeatRoom.blindForTests = true;
            MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
            put(player, 15, 28, 180);
            MeatRoom.come(player.serverLevel(), new int[]{13, 11}, 1);
            MeatRoom.come(player.serverLevel(), new int[]{15, 11}, 1).learnForTests();
            return true;
        });
        serverUntil(60, "...on their feet", player -> MeatRoom.ones().stream().allMatch(o -> o.state() == FacelessMob.State.WALK));
        java.util.List<java.util.List<Double>> went = java.util.List.of(new java.util.ArrayList<>(), new java.util.ArrayList<>());
        Vec3[] last = {null, null};
        int[] t = {0};
        step(1, () -> cameraAt(tile(14, 15).add(9, 1.6, 0), tile(14, 15).add(0, 1, 0)));
        serverUntil(60, "...timed", player -> {
            for (FacelessMob one : MeatRoom.ones()) {
                int n = one.runs() ? 1 : 0;
                one.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.235 * Math.sqrt(FacelessMob.QUICKER * (n == 1 ? FacelessMob.RUNNING : 1)));
                if (last[n] != null && t[0] > 12) {
                    went.get(n).add(one.position().subtract(last[n]).horizontalDistance());
                }
                last[n] = one.position();
            }
            return ++t[0] >= 45;
        });
        serverCheck(1, "...40 % faster", player -> {
            went.forEach(w -> w.sort(null));
            double a = 20 * went.get(0).get(went.get(0).size() / 2), b = 20 * went.get(1).get(went.get(1).size() / 2);
            LOGGER.info("[OMORITEST] walking {} blocks a second, running {}: x{}", String.format(Locale.ROOT, "%.2f", a), String.format(Locale.ROOT, "%.2f", b), String.format(Locale.ROOT, "%.2f", b / a));
            return b / a > 1.33 && b / a < 1.47;
        });
        // Seen running past, from their side.
        serverCheck(1, "five running past", player -> {
            MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
            put(player, 27, 15, 90);
            for (int y : new int[]{11, 13, 15, 17, 19}) {
                MeatRoom.holes().stream().filter(h -> h[1] == y && h[0] < 13).max(java.util.Comparator.comparingInt(h -> h[0]))
                        .ifPresent(h -> MeatRoom.come(player.serverLevel(), h, 1).learnForTests());
            }
            return MeatRoom.many() >= 4;
        });
        step(1, () -> cameraAt(tile(17, 19.8).add(0, 1.4, 0), tile(17, 15).add(0, 0.6, 0)));
        for (int i = 0; i < 6; i++) {
            int n = i;
            step(i == 0 ? 52 : 3, () -> screenshot("omoritest_bs11_run_" + n + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        done();
    }

    private static final float[] LIFE = new float[2];

    /** OMORI's own blows, by its player's click, until it is let go. */
    private static void hitTillFree(Minecraft mc, String what, boolean lookAway) {
        int[] clicks = {0};
        if (lookAway) {
            step(1, () -> {
                mc.player.setYRot(mc.player.getYRot() + 150);
                mc.player.setXRot(-20);
            });
        }
        until(400, what, () -> {
            if (com.omori.omorimod.client.FollowUpClient.held() && clicks[0] % 14 == 0) {
                net.minecraft.client.KeyMapping.click(mc.options.keyAttack.getKey());
            }
            if (clicks[0] == 16 || clicks[0] == 20) {
                screenshot("omoritest_bs11_hitting_" + (lookAway ? "leg_" : "down_") + clicks[0] + ".png");
            }
            clicks[0]++;
            withServerPlayer(FacelessTests::whole);
            return !com.omori.omorimod.client.FollowUpClient.held();
        });
        step(1, () -> LOGGER.info("[OMORITEST] free after {} blows", (clicks[0] + 13) / 14));
    }

    /** How far its player's keys take it in so long. */
    private static void walks(Minecraft mc, int ticks, String what, java.util.function.DoublePredicate far) {
        Vec3[] was = {null};
        step(1, () -> {
            was[0] = mc.player.position();
            mc.options.keyUp.setDown(true);
            mc.options.keyJump.setDown(true);
        });
        step(ticks, () -> {
            double went = mc.player.position().subtract(was[0]).length();
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
            LOGGER.info("[OMORITEST] its keys to move held for {} ticks: {} blocks", ticks, String.format(Locale.ROOT, "%.2f", went));
            check(what, far.test(went));
        });
    }

    private static double off(Minecraft mc, FacelessMob one) {
        Vec3 to = one.position().add(0, one.state() == FacelessMob.State.PIN ? 0.6 : 0.45, 0).subtract(mc.gameRenderer.getMainCamera().getPosition()).normalize();
        return Math.toDegrees(Math.acos(Math.min(1, to.dot(mc.player.getLookAngle()))));
    }

    private static FacelessMob seen(Minecraft mc) {
        return mc.level.getEntitiesOfClass(FacelessMob.class, mc.player.getBoundingBox().inflate(12)).stream().findFirst().orElse(null);
    }

    /** A hole stepped on, one in it: OMORI's leg held. */
    static void grabbed(Minecraft mc) {
        section("bs_11_grab");
        int[] hole = MeatRoom.holes().stream().filter(h -> h[0] > 12 && h[0] < 18 && h[1] > 12 && h[1] < 18
                && MeatRoom.holes().stream().noneMatch(o -> o[0] == h[0] && (o[1] == h[1] + 1))).findFirst().orElseThrow();
        alone(mc, hole[0], hole[1] + 1, 180);
        step(10, () -> {
            mc.options.keyUp.setDown(true);
            withServerPlayer(player -> MeatRoom.grabsForTests = 1);
        });
        until(40, "stepped on a hole: its leg held", () -> com.omori.omorimod.client.FollowUpClient.held());
        for (int t : new int[]{1, 4, 8, 14}) {
            step(t == 1 ? 1 : t == 4 ? 2 : t == 8 ? 3 : 5, () -> screenshot("omoritest_bs11_leg_" + t + ".png"));
        }
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            FacelessMob one = seen(mc);
            double off = one == null ? 180 : off(mc, one);
            LOGGER.info("[OMORITEST] held by {}: OMORI looks {} degrees off it", one == null ? null : one.state(), String.format(Locale.ROOT, "%.1f", off));
            check("...looked at", one != null && one.state() == FacelessMob.State.GRAB && off < 12);
        });
        serverCheck(1, "...held on the server too, not hurt by it", player -> {
            MeatRoom.grabsForTests = 0;
            LIFE[0] = MeatRoom.ones().get(0).getHealth();
            return com.omori.omorimod.faceless.Grip.held(player) && player.getHealth() >= player.getMaxHealth() - 0.01F && MeatRoom.ones().size() == 1;
        });
        walks(mc, 30, "...it can't go anywhere", d -> d < 0.35);
        double[][] from = {{2.6, 1.3, 0.6}, {-0.6, 1.5, 2.8}, {0.5, 1.8, -2.8}};
        for (int i = 0; i < from.length; i++) {
            int n = i;
            look(hole[0], hole[1], from[i][0], from[i][2], from[i][1]);
            step(10, () -> screenshot("omoritest_bs11_leg_out_" + n + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        int[] id = {0};
        serverCheck(5, "...still held", player -> {
            id[0] = MeatRoom.ones().get(0).getId();
            return com.omori.omorimod.faceless.Grip.held(player);
        });
        hitTillFree(mc, "...hit until it is beaten: free", true);
        serverCheck(1, "...it falls down its hole", player -> player.level().getEntity(id[0]) instanceof FacelessMob one && one.state() == FacelessMob.State.FALL && !com.omori.omorimod.faceless.Grip.held(player));
        step(1, () -> screenshot("omoritest_bs11_leg_free.png"));
        walks(mc, 15, "...and OMORI walks", d -> d > 1);
        serverUntil(30, "...gone", player -> player.level().getEntity(id[0]) == null);
        done();
    }

    /** One that runs, there for ten seconds, dives: OMORI down on its back under it; missed, it lies there a moment. */
    static void dived(Minecraft mc) {
        section("bs_11_dive");
        alone(mc, 15, 16, 180);
        int[] id = {0};
        float[] heart = {0, 0};
        java.util.function.Consumer<ServerPlayer> comes = player -> {
            int[] h = MeatRoom.holes().stream().filter(o -> Math.abs(o[0] - 15) < 2).min(java.util.Comparator.comparingDouble(o -> Math.abs(o[1] - 11) + 0.1 * Math.abs(o[0] - 15))).orElseThrow();
            id[0] = MeatRoom.come(player.serverLevel(), h, 1).getId();
        };
        serverCheck(1, "one that runs", player -> {
            comes.accept(player);
            whole(player);
            return true;
        });
        step(1, () -> cameraAt(tile(15, 14).add(8, 1.5, 0), tile(15, 14.5).add(0, 0.8, 0)));
        serverUntil(60, "...on its feet", player -> {
            FacelessMob one = (FacelessMob) player.level().getEntity(id[0]);
            if (one.state() != FacelessMob.State.WALK) {
                return false;
            }
            one.learnForTests();
            return true;
        });
        FacelessMob.State[] was = {null};
        int[] n = {0};
        until(80, "...dives, and has OMORI down", () -> {
            FacelessMob one = (FacelessMob) mc.level.getEntity(id[0]);
            if (one.state() == FacelessMob.State.CROUCH || one.state() == FacelessMob.State.DIVE || one.state() == FacelessMob.State.PIN) {
                if (n[0] % 3 == 0) {
                    screenshot("omoritest_bs11_dive_" + String.format(Locale.ROOT, "%02d", n[0]) + "_" + one.state() + ".png");
                }
                n[0]++;
            }
            if (was[0] != one.state()) {
                LOGGER.info("[OMORITEST] {} after {} ticks", one.state(), n[0]);
            }
            was[0] = one.state();
            return one.state() == FacelessMob.State.PIN && one.stateAge() > 14;
        });
        double[][] from = {{2.6, 1.1, 0.4}, {-1.6, 1.6, 2.6}, {0.6, 2.6, -2.2}};
        for (int i = 0; i < from.length; i++) {
            int k = i;
            step(1, () -> cameraAt(mc.player.position().add(from[k][0], from[k][1], from[k][2]), mc.player.position().add(0, 0.5, -0.4)));
            step(8, () -> screenshot("omoritest_bs11_down_out_" + k + ".png"));
        }
        step(1, () -> cameraAt(null, null));
        step(4, () -> screenshot("omoritest_bs11_down_own.png"));
        serverCheck(1, "...hit by it", player -> {
            heart[0] = 100 * (player.getMaxHealth() - player.getHealth()) / player.getMaxHealth();
            whole(player);
            return heart[0] > 3;
        });
        serverUntil(40, "...and again, held", player -> player.getHealth() < player.getMaxHealth() - 0.01F && com.omori.omorimod.faceless.Grip.held(player));
        walks(mc, 30, "...it can't go anywhere", d -> d < 0.2);
        hitTillFree(mc, "...hit until it is beaten: free", false);
        step(1, () -> check("...getting up", com.omori.omorimod.client.FollowUpClient.actForTests(mc.player) == com.omori.omorimod.network.FollowUpActPayload.UP));
        step(1, () -> cameraAt(mc.player.position().add(3, 1.2, 0.4), mc.player.position().add(0, 0.7, 0)));
        for (int i = 0; i < 5; i++) {
            int k = i;
            step(i == 0 ? 1 : 3, () -> screenshot("omoritest_bs11_up_" + k + ".png"));
        }
        step(6, () -> cameraAt(null, null));
        walks(mc, 15, "...and OMORI walks", d -> d > 1);

        // Out of its way.
        serverCheck(60, "another", player -> {
            put(player, 15, 16, 180);
            comes.accept(player);
            return whole(player);
        });
        serverUntil(60, "...on its feet", player -> {
            FacelessMob one = (FacelessMob) player.level().getEntity(id[0]);
            if (one.state() != FacelessMob.State.WALK) {
                return false;
            }
            one.learnForTests();
            return true;
        });
        step(1, () -> cameraAt(tile(15, 14).add(8, 1.5, 0), tile(15, 14.5).add(0, 0.8, 0)));
        serverUntil(80, "...dives", player -> ((FacelessMob) player.level().getEntity(id[0])).state() == FacelessMob.State.DIVE);
        serverCheck(1, "...OMORI aside", player -> {
            put(player, 17, 16, 180);
            return whole(player);
        });
        serverUntil(30, "...misses", player -> ((FacelessMob) player.level().getEntity(id[0])).state() == FacelessMob.State.MISS && !com.omori.omorimod.faceless.Grip.held(player));
        step(3, () -> screenshot("omoritest_bs11_miss.png"));
        serverUntil(40, "...up again, after OMORI", player -> ((FacelessMob) player.level().getEntity(id[0])).state() == FacelessMob.State.WALK);
        step(1, () -> cameraAt(null, null));

        // Held down, taken away, and beaten there.
        java.util.function.Consumer<Boolean> pin = b -> {
            serverCheck(70, "one more", player -> {
                MeatRoom.ones().forEach(net.minecraft.world.entity.Entity::discard);
                put(player, 15, 16, 180);
                comes.accept(player);
                return whole(player);
            });
            serverUntil(200, "...has OMORI down", player -> {
                FacelessMob one = (FacelessMob) player.level().getEntity(id[0]);
                if (one.state() == FacelessMob.State.WALK && !one.runs()) {
                    one.learnForTests();
                }
                return com.omori.omorimod.faceless.Grip.held(player);
            });
        };
        pin.accept(true);
        for (int i = 0; i < 6; i++) {
            int k = i;
            step(i == 0 ? 1 : 2, () -> screenshot("omoritest_bs11_down_own_" + k + ".png"));
        }
        step(6, () -> {
            FacelessMob one = seen(mc);
            double off = one == null ? 180 : off(mc, one);
            LOGGER.info("[OMORITEST] down under it, OMORI looks {} degrees off it", String.format(Locale.ROOT, "%.1f", off));
            screenshot("omoritest_bs11_down_own_6.png");
            check("...looked at", off < 12);
        });
        serverCheck(20, "...its holder gone", player -> {
            player.level().getEntity(id[0]).discard();
            return true;
        });
        serverUntil(5, "...free", player -> !com.omori.omorimod.faceless.Grip.held(player));
        until(10, "...for its player too", () -> !com.omori.omorimod.client.FollowUpClient.held());
        pin.accept(true);
        commands(10, "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverUntil(5, "...taken away: free", player -> !com.omori.omorimod.faceless.Grip.held(player) && !MeatRoom.on());
        until(20, "...for its player too", () -> !com.omori.omorimod.client.FollowUpClient.held());

        // Beaten while held down: let go, its defeat as ever.
        commands(20, "blackspace @s sequence 11");
        step(60, BlackSpaceClient::hush);
        serverUntil(400, "back there, the survival on", player -> {
            whole(player);
            MeatRoom.noneForTests = true;
            return MeatRoom.surviving();
        });
        until(200, "...in OMORI's head", () -> !FacelessScene.playing() && mc.screen == null);
        pin.accept(true);
        serverUntil(200, "...beaten by its blows: free", player -> {
            if (com.omori.omorimod.faceless.Grip.held(player)) {
                player.setHealth(1);
            }
            return !com.omori.omorimod.faceless.Grip.held(player) && com.omori.omorimod.battle.OmoriDefeat.active(player);
        });
        until(20, "...for its player too", () -> !com.omori.omorimod.client.FollowUpClient.held());
        for (int k = 0; k < 4; k++) {
            int n2 = k;
            step(12, () -> screenshot("omoritest_bs11_defeat_" + n2 + ".png"));
        }
        serverUntil(20, "...nobody of them left", player -> !MeatRoom.on() && MeatRoom.ones().isEmpty());
        serverUntil(1200, "...its defeat over", player -> !com.omori.omorimod.battle.OmoriDefeat.active(player));
        done();
    }
}
