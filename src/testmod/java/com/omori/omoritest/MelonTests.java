package com.omori.omoritest;

import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.blackspace.DroppedKeys;
import com.omori.omorimod.client.CinematicScreen;
import com.omori.omorimod.client.melon.MelonClient;
import com.omori.omorimod.melon.boss.MelonArm;
import com.omori.omorimod.melon.boss.MelonFight;
import com.omori.omorimod.melon.boss.MelonMimic;
import com.omori.omorimod.melon.boss.MelonShot;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/** WATERMELON's last melon, a mimic (the user's fourth point of 2026-12-24). */
final class MelonTests {

    private MelonTests() {
    }

    private static final int MAP = MelonFight.MAP;

    private static void look(double near, double side, double up, double at) {
        onServer(player -> {
            MelonMimic boss = MelonFight.boss();
            if (boss != null) {
                Vec3 way = Vec3.directionFromRotation(0, boss.getYRot()), left = new Vec3(way.z, 0, -way.x), p = boss.position();
                Minecraft.getInstance().execute(() -> cameraAt(p.add(way.scale(near)).add(left.scale(side)).add(0, up, 0), p.add(0, at, 0)));
            }
        });
    }

    private static void onServer(java.util.function.Consumer<ServerPlayer> does) {
        serverCheck(1, "(so)", player -> {
            does.accept(player);
            return true;
        });
    }

    /** It is made to do that, {@code far} before it, seen from its side at those ticks into it. */
    private static void act(MelonMimic.Act act, double far, double near, double side, double up, int... shots) {
        serverUntil(200, act + ": it waits", player -> {
            player.setHealth(player.getMaxHealth());
            return MelonFight.boss().act() == MelonMimic.Act.WAIT;
        });
        onServer(player -> {
            MelonMimic boss = MelonFight.boss();
            Vec3 at = boss.position().add(Vec3.directionFromRotation(0, boss.getYRot()).scale(far));
            player.setDeltaMovement(Vec3.ZERO);
            player.connection.teleport(at.x, at.y, at.z, boss.getYRot() + 180, 0);
            boss.forced = act;
        });
        look(near, side, up, 1.6);
        serverUntil(30, "...it does", player -> MelonFight.boss().act() == act);
        int now = 0;
        for (int tick : shots) {
            step(Math.max(1, tick - now), () -> screenshot("omoritest_melon_" + act.name().toLowerCase() + tick + ".png"));
            now = tick;
        }
    }

    static void all(Minecraft mc) {
        section("bs_07_mimic");
        serverCheck(1, "by itself", player -> {
            MelonMimic.holdForTests = false;
            return true;
        });
        ZoneTests.enter(7);
        commands(1, "gamemode survival");
        BlackSpaceSequence sequence = BlackSpaceSequence.onMap(MAP);
        List<BlackSpaceSequence.Event> melons = sequence.events().stream().filter(e -> e.name().equals(sequence.keyIn())).toList();
        for (BlackSpaceSequence.Event melon : melons) {
            // (None of those by the last one: that is 21,... in the middle of it all.)
            serverCheck(3, "a melon used at " + melon.x() + "," + melon.y(), player -> {
                Vec3 at = BlackSpace.tileCentre(MAP, new int[]{melon.x(), melon.y()});
                player.setDeltaMovement(Vec3.ZERO);
                player.connection.teleport(at.x, at.y, at.z + 2.6, 180, 20);
                BlackSpace.useForTests(player, MAP, melon.x(), melon.y());
                return true;
            });
            step(3, () -> {
                if (mc.screen != null && !(mc.screen instanceof CinematicScreen)) {
                    mc.setScreen(null);
                }
            });
        }
        serverCheck(1, "no key had, the mimic there, coming together", player -> !BlackSpace.progress(player).keyFound(sequence.index())
                && MelonFight.boss() != null && MelonFight.boss().act() == MelonMimic.Act.FORM && DroppedKeys.at(player, MAP) == null);
        until(20, "...watched", () -> MelonClient.playing() && mc.screen instanceof CinematicScreen);
        serverCheck(1, "...nothing hurts it yet", player -> !MelonFight.boss().hurt(player.damageSources().playerAttack(player), 50));
        // (Torn as it comes, most of all as it cuts to what it is: no gathering of them.)
        float[] worst = {0};
        for (int i = 0; i < 24; i++) {
            int n = i;
            step(8, () -> {
                worst[0] = Math.max(worst[0], com.omori.omorimod.client.melon.MelonRenderer.forceForTests);
                screenshot("omoritest_melon_form" + (n < 10 ? "0" : "") + n + ".png");
            });
        }
        step(1, () -> check("...torn hardest as it cuts", worst[0] > 1.5F));
        until(60, "...and over: OMORI's own eyes again", () -> !MelonClient.playing() && mc.screen == null);
        serverCheck(2, "...it fights: two arms", player -> {
            MelonMimic boss = MelonFight.boss();
            LOGGER.info("[OMORITEST] mimic HEART {}, arm {}, OMORI's {}", boss.getMaxHealth(), boss.arm(true).getMaxHealth(), player.getMaxHealth());
            MelonMimic.holdForTests = true;
            return boss.fights() && boss.arm(true) != null && boss.arm(false) != null;
        });
        step(4, () -> screenshot("omoritest_melon_eyes.png"));
        step(1, () -> {
            int[] drawn = com.omori.omorimod.client.melon.MelonRenderer.drawnForTests;
            LOGGER.info("[OMORITEST] mimic drawn (cube, cube charm, sprite, sprite charm, broken, broken charm, maw, maw charm): {}",
                    java.util.Arrays.toString(drawn));
            check("...of cubes and of OMORI's drawing, green and blue, with mouths of their own", java.util.Arrays.stream(drawn).allMatch(n -> n > 0));
        });
        for (int i = 0; i < 8; i++) {
            int n = i;
            double turn = i * Math.PI / 4;
            look(8.5 * Math.cos(turn), 8.5 * Math.sin(turn), 2.6, 1.8);
            step(4, () -> screenshot("omoritest_melon_round" + n + ".png"));
        }
        // (OMORI out of the way of the closer ones.)
        onServer(player -> {
            MelonMimic boss = MelonFight.boss();
            Vec3 way = Vec3.directionFromRotation(0, boss.getYRot()), to = boss.position().add(new Vec3(way.z, 0, -way.x).scale(-11));
            player.connection.teleport(to.x, to.y, to.z, boss.getYRot() + 180, 0);
        });
        look(6.2, 0.8, 1.7, 2.4);
        step(4, () -> screenshot("omoritest_melon_close1.png"));
        step(13, () -> screenshot("omoritest_melon_close2.png"));
        step(21, () -> screenshot("omoritest_melon_close3.png"));
        look(9, 5, 3, 1.8);
        step(3, () -> screenshot("omoritest_melon_side.png"));
        look(-9, 4, 4, 1.8);
        step(3, () -> screenshot("omoritest_melon_back.png"));
        act(MelonMimic.Act.SLAM, 6, 9, 7, 4, 12, 22, 27);
        act(MelonMimic.Act.BOTH, 5, 11, 7, 5, 20, 29, 38);
        act(MelonMimic.Act.SPIT, 11, 14, 9, 6, 22, 40, 66, 72);
        until(120, "a piece in the eyes (or not, by where they flew)", () -> true);
        step(1, MelonClient::splat);
        step(1, () -> cameraAt(null, null));
        step(6, () -> screenshot("omoritest_melon_blind.png"));
        act(MelonMimic.Act.SEEDS, 8, 10, 7, 4, 26, 34);
        act(MelonMimic.Act.DRAG, 12, 9, 8, 4, 8, 14);
        serverUntil(100, "it waits", player -> MelonFight.boss().act() == MelonMimic.Act.WAIT);
        float[] body = {0};
        serverCheck(1, "an arm half hurt", player -> {
            MelonArm arm = MelonFight.boss().arm(true);
            body[0] = MelonFight.boss().getHealth();
            arm.invulnerableTime = 0;
            arm.hurt(player.damageSources().generic(), arm.getMaxHealth() * 0.5F);
            return arm.getHealth() < arm.getMaxHealth() && MelonFight.boss().getHealth() == body[0];
        });
        serverCheck(12, "...broken, of its own HEART: it guards itself", player -> {
            MelonArm arm = MelonFight.boss().arm(true);
            arm.invulnerableTime = 0;
            arm.hurt(player.damageSources().genericKill(), arm.getMaxHealth() * 4);
            return MelonFight.boss().act() == MelonMimic.Act.GUARD && MelonFight.boss().arm(true) == null;
        });
        look(8, 5, 3, 1.8);
        step(24, () -> screenshot("omoritest_melon_guard1.png"));
        step(50, () -> screenshot("omoritest_melon_guard2.png"));
        serverCheck(1, "...still growing", player -> MelonFight.boss().arm(true) == null);
        serverUntil(80, "...grown again, whole", player -> MelonFight.boss().arm(true) != null
                && MelonFight.boss().arm(true).getHealth() == MelonFight.boss().arm(true).getMaxHealth());
        // The same arm broken each time it is back: sooner and sooner (the user: "para evitar que se stunee permanentemente").
        java.util.List<Long> times = new java.util.ArrayList<>();
        long[] broke = {-1};
        serverUntil(900, "...broken again and again, it grows sooner each time", player -> {
            MelonMimic mimic = MelonFight.boss();
            long now = player.level().getGameTime();
            if (mimic.arm(true) != null) {
                if (broke[0] >= 0) {
                    times.add(now - broke[0]);
                }
                if (times.size() == 8) {
                    LOGGER.info("[OMORITEST] grown again in {} ticks, x{}", times, mimic.growing());
                    return true;
                }
                broke[0] = now;
                mimic.arm(true).invulnerableTime = 0;
                mimic.arm(true).hurt(player.damageSources().genericKill(), 1e6F);
            }
            return false;
        });
        step(1, () -> check("...never later than the time before, about a second in the end", times.get(0) <= MelonMimic.GROWS + 3 && times.get(7) <= 24
                && java.util.stream.IntStream.range(1, 8).allMatch(i -> times.get(i) <= times.get(i - 1))));
        serverUntil(60, "...at it again", player -> MelonFight.boss().act() == MelonMimic.Act.WAIT);
        long[] took = {0};
        serverCheck(1, "left to fight a while", player -> {
            MelonMimic.holdForTests = false;
            took[0] = player.level().getGameTime();
            return true;
        });
        step(1, () -> cameraAt(null, null));
        int[] kinds = {0}, hits = {0};
        serverUntil(700, "...of all it does, and it hits", player -> {
            kinds[0] |= 1 << MelonFight.boss().act().ordinal();
            if (player.getHealth() < player.getMaxHealth() - 0.5F) {
                hits[0]++;
                LOGGER.info("[OMORITEST] {} took {} of {}", MelonFight.boss().act(), player.getMaxHealth() - player.getHealth(), player.getMaxHealth());
                player.setHealth(player.getMaxHealth());
            }
            return player.level().getGameTime() - took[0] > 600 && Integer.bitCount(kinds[0]) >= 4 && hits[0] >= 3;
        });
        serverCheck(1, "hurt badly", player -> {
            MelonMimic.holdForTests = true;
            MelonFight.boss().setHealth(MelonFight.boss().getMaxHealth() * 0.15F);
            return true;
        });
        look(9, 3, 3, 1.8);
        step(20, () -> screenshot("omoritest_melon_hurt.png"));
        serverCheck(1, "beaten", player -> {
            MelonFight.boss().hurt(player.damageSources().genericKill(), 1e6F);
            return MelonFight.boss().isDeadOrDying();
        });
        step(30, () -> screenshot("omoritest_melon_dies1.png"));
        step(27, () -> screenshot("omoritest_melon_dies2.png"));
        step(5, () -> screenshot("omoritest_melon_dies3.png"));
        serverUntil(60, "...burst: ten juices, the key on the ground", player -> {
            int juices = 0;
            for (ItemEntity item : ((ServerLevel) player.level()).getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(60))) {
                juices += item.getItem().getHoverName().getString().toUpperCase().contains("WATERMELON") || item.getItem().toString().contains("watermelon_juice") ? item.getItem().getCount() : 0;
            }
            return MelonFight.boss() == null && DroppedKeys.at(player, MAP) != null && juices + player.getInventory().countItem(
                    com.omori.omorimod.item.ModItems.snack("watermelon_juice")) == MelonFight.JUICES;
        });
        step(20, () -> screenshot("omoritest_melon_left.png"));
        step(1, () -> cameraAt(null, null));
        serverCheck(1, "to the key", player -> {
            Vec3 at = DroppedKeys.at(player, MAP);
            player.connection.teleport(at.x, at.y, at.z, 0, 0);
            return true;
        });
        serverUntil(60, "...had", player -> BlackSpace.progress(player).keyFound(sequence.index()));
        serverCheck(100, "...and no other mimic", player -> MelonFight.boss() == null && player.level().getEntitiesOfClass(MelonShot.class, player.getBoundingBox().inflate(80)).isEmpty());
        step(1, () -> mc.setScreen(null));
    }
}
