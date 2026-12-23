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
 * again when it is back. OMORI only running, in circles: some of them wait for it on its way.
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

    private static boolean whole(ServerPlayer player) {
        player.setHealth(player.getMaxHealth());
        player.invulnerableTime = 0;
        return true;
    }

    private static void enter() {
        commands(1, "class @s omori", "gamemode survival", "blackspace @s reset", "clear @s", "charm @s equip none", "omoriexp @s level 35", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(1, "nothing held", player -> {
            MeatRoom.holdForTests = MeatRoom.noneForTests = MeatRoom.blindForTests = false;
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
            MeatRoom.noneForTests = true;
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
        int[] n0 = {0};
        serverUntil(60, "...timed", player -> {
            FacelessMob mob = (FacelessMob) player.level().getEntity(one[0]);
            int t = n0[0]++;
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.235 * (t < 24 ? 1 : Math.sqrt(FacelessMob.QUICKER)));
            if (last[0] != null && t % 24 > 10) {
                (t < 24 ? before : now).add(mob.position().subtract(last[0]).horizontalDistance());
            }
            last[0] = mob.position();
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
        serverCheck(1, "...for about 7 % of its HEART", player -> {
            LOGGER.info("[OMORITEST] its hit: {} % of OMORI's HEART", String.format(Locale.ROOT, "%.1f", was[1]));
            return was[1] > 4 && was[1] < 11 && whole(player);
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
            mob.invulnerableTime = 0;
            mob.hurt(player.damageSources().playerAttack(player), 1000);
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
            mob.invulnerableTime = 0;
            mob.hurt(player.damageSources().playerAttack(player), 1000);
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
                    o.invulnerableTime = 0;
                    o.hurt(player.damageSources().playerAttack(player), 1000);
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
                    o.invulnerableTime = 0;
                    o.hurt(player.damageSources().playerAttack(player), 1000);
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
                    MeatRoom.noneForTests = true;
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
}
