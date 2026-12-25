package com.omori.omoritest;

import com.omori.omorimod.battle.DefeatConfig;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.client.GazeScreen;
import com.omori.omorimod.network.SomethingPosePayload;
import com.omori.omorimod.client.WorldFearClient;
import com.omori.omorimod.client.SomethingPoseClient;
import com.omori.omorimod.client.ScreenColours;
import com.omori.omorimod.client.SomethingChaseClient;
import com.omori.omorimod.stalker.GazeGame;
import com.omori.omorimod.client.SomethingStalkerClient;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.stalker.ChaseLayout;
import com.omori.omorimod.stalker.StalkConfig;
import net.minecraft.util.Mth;
import com.omori.omorimod.stalker.SomethingChase;
import com.omori.omorimod.stalker.SomethingStalker;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.omori.omoritest.OmoriTestMod.*;

/** SOMETHING watching an OMORI out there, and its chase (the user, 2026-12-24). */
final class SomethingTests {

    private static final Vec3 SPOT = new Vec3(1000.5, -60, 990.5);
    private static double fromZ;

    static void all(Minecraft mc) {
        section("something.setup");
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon", "weather clear",
                "gamerule doMobSpawning false", "gamerule sendCommandFeedback false", "gamerule doDaylightCycle false",
                "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]", "something @s reset");
        serverCheck(20, "(OMORI level 30)", player -> {
            OmoriExp.setLevelAndSync(player, 30);
            player.setHealth(player.getMaxHealth());
            return true;
        });
        step(0, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        stalk(mc);
        gaze(mc);
        colours(mc);
        chase(mc);
        looks(mc);
        arms(mc);
        scares(mc);
        calms(mc);
        hard(mc);
        caught(mc);
        command(mc);
        section("something.end");
        serverCheck(1, "(as before)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = false;
            SomethingStalker.reset(player);
            DefeatConfig.setForTests(20, "10%", "25%", 20);
            return true;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "gamemode creative", "gamerule sendCommandFeedback true",
                "gamerule doMobSpawning true", "gamerule doDaylightCycle true", "time set noon", "kill @e[type=!player]", "clear @s");
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void shot(Minecraft mc, String name) {
        mc.gui.getChat().clearMessages(false);
        screenshot(name);
    }

    /** Turns the local player's eyes on {@code at}. */
    private static void look(Minecraft mc, Vec3 at) {
        Vec3 to = at.subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
    }

    /** /something to try it and its water's minigame by hand. */
    private static void command(Minecraft mc) {
        section("something.command");
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "gamemode survival", "something reset");
        serverCheck(20, "(quiet)", player -> {
            SomethingStalker.holdForTests = true;
            return player.level().dimension() == net.minecraft.world.level.Level.OVERWORLD;
        });
        commands(1, "something event");
        serverCheck(10, "/something event: it watches, the fear almost at its limit", player -> {
            LOGGER.info("[OMORITEST] ran event: stalking {} fear {}", SomethingStalker.stalking(player), SomethingStalker.fear(player));
            return SomethingStalker.stalking(player) && SomethingStalker.fear(player) > 0.84F && SomethingStalker.spot(player) != null;
        });
        commands(1, "something reset", "something water minigame");
        serverUntil(120, "/something water minigame: in the water, a black hand holds OMORI", player ->
                com.omori.omorimod.fear.FearArena.grabbedTo(player) != null);
        until(40, "...and its keys", () -> com.omori.omorimod.client.FearStruggleScreen.open() != null);
        step(2, () -> {
            var screen = com.omori.omorimod.client.FearStruggleScreen.open();
            if (screen != null) {
                for (int i = screen.done(); i < screen.keys().length(); i++) {
                    screen.charTyped(screen.keys().charAt(i), 0);
                }
            }
        });
        serverCheck(20, "(out of its water)", player -> {
            com.omori.omorimod.fear.FearArena.sendBack(player);
            return true;
        });
        step(40, () -> {});
    }

    private static void stalk(Minecraft mc) {
        section("something.stalk");
        commands(5, "kill @e[type=!player]");
        // (Looking at the floor, so it is not looked at the moment it comes.)
        step(5, () -> mc.player.setXRot(90));
        serverCheck(20, "/something appear: it watches from far off, where it is seen", player -> {
            SomethingStalker.holdForTests = true;
            boolean came = SomethingStalker.appearNow(player);
            Vec3 spot = SomethingStalker.spot(player);
            LOGGER.info("[OMORITEST] it watches from {} ({} blocks)", spot, spot == null ? -1 : spot.distanceTo(player.position()));
            return came && spot != null && spot.distanceTo(player.position()) > 10;
        });
        until(40, "its figure there on the client", () -> SomethingStalkerClient.figure(mc.player.getId()) != null);
        // Till OMORI looks at it, not a sound of it.
        step(1, () -> {
            look(mc, SomethingStalkerClient.figure(mc.player.getId()));
            mc.player.setYRot(mc.player.getYRot() + 180);
        });
        serverCheck(5, "(half afraid of it, not looked at yet)", player -> {
            SomethingStalker.setFear(player, 0.55F);
            return !SomethingStalker.met(player);
        });
        step(30, () -> check("not looked at yet: neither heart nor hum, no scream", !SomethingStalkerClient.metForTests()
                && !SomethingStalkerClient.soundingForTests() && SomethingStalkerClient.screamedForTests() == 0));
        step(1, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        until(20, "looked at: it screams and holds OMORI's eyes", SomethingStalkerClient::focusing);
        step(3, () -> screenshot("omoritest_something_first_look_scare.png"));
        step(16, () -> shot(mc, "omoritest_something_first_look_focus.png"));
        step(1, () -> {
            var at = SomethingStalkerClient.figure(mc.player.getId());
            Vec3 to = at == null ? null : at.add(0, 2.5, 0).subtract(mc.player.getEyePosition()).normalize();
            double on = to == null ? 0 : mc.player.getViewVector(1).dot(to);
            check("...its face over the screen, and its eyes turned to it: " + SomethingStalkerClient.screamedForTests() + " frames, "
                    + on, SomethingStalkerClient.screamedForTests() > 0 && on > 0.97);
        });
        until(60, "...then let go", () -> !SomethingStalkerClient.focusing());
        step(20, () -> check("...and from then on it is heard", SomethingStalkerClient.metForTests() && SomethingStalkerClient.soundingForTests()));
        serverCheck(1, "(not afraid again)", player -> {
            SomethingStalker.setFear(player, 0);
            return SomethingStalker.appearNow(player);
        });
        step(15, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        step(29, () -> mc.gui.getChat().clearMessages(false));
        step(2, () -> shot(mc, "omoritest_something_watching.png"));
        // Watched and looked at, the fear grows of itself (nothing else moving it on).
        serverCheck(1, "(its fear from 0, left to grow)", player -> {
            SomethingStalker.holdForTests = false;
            SomethingStalker.appearNow(player);
            SomethingStalker.setFear(player, 0);
            return true;
        });
        step(10, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        serverCheck(100, "looked at five seconds: afraid, and more than if it were not looked at", player -> {
            float fear = SomethingStalker.fear(player);
            LOGGER.info("[OMORITEST] afraid after 5 s of looking at it: {}", fear);
            return fear > 0.05F && fear < 0.25F;
        });
        serverCheck(1, "(half afraid)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingStalker.setFear(player, 0.55F);
            return SomethingStalker.appearNow(player);
        });
        step(15, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        step(25, () -> shot(mc, "omoritest_something_fear_half.png"));
        serverCheck(1, "(nearly all afraid)", player -> {
            SomethingStalker.setFear(player, 0.92F);
            return SomethingStalker.appearNow(player);
        });
        step(15, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        step(25, () -> shot(mc, "omoritest_something_fear_full.png"));
        commands(1, "something @s status");
        serverCheck(1, "(at its fullest, left to take it)", player -> {
            SomethingStalker.holdForTests = false;
            SomethingStalker.setFear(player, 1);
            return true;
        });
        serverUntil(20, "at its fullest: it comes for it", SomethingStalker::taking);
        step(14, () -> shot(mc, "omoritest_something_taking.png"));
        // Taken as it stands, it is covered in the dark as by the other fears: as others see it.
        step(16, () -> cameraAt(sideOf(mc.player, 2.4, 1.3, 1.4), mc.player.position().add(0, 1, 0)));
        step(2, () -> {
            check("...covered in the dark as it is taken: " + WorldFearClient.covered(mc.player), WorldFearClient.covered(mc.player) > 0.5F
                    && SomethingPoseClient.posedForTests(mc.player)[0] == SomethingPosePayload.TAKEN);
            shot(mc, "omoritest_something_taken_dark.png");
            cameraAt(null, null);
        });
        serverUntil(80, "...and takes it to its corridor", player -> SomethingChase.active(player) && SomethingChase.isIn(player.level()));
    }

    /** The world's colours drain as OMORI grows afraid (the user, 2026-12-25). */
    private static void colours(Minecraft mc) {
        section("something.colours");
        commands(5, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 10", "kill @e[type=!player]",
                "something @s reset");
        step(30, () -> {
            check("not afraid: all its colour", ScreenColours.saturation() > 0.99F);
            shot(mc, "omoritest_colours_0.png");
        });
        for (int part : new int[] {50, 90}) {
            serverCheck(1, "(" + part + "% afraid of SOMETHING)", player -> {
                SomethingStalker.holdForTests = true;
                SomethingStalker.setFear(player, part / 100F);
                return true;
            });
            step(60, () -> {
                float left = ScreenColours.saturation(), want = 1 - 0.9F * part / 100F;
                check(part + "% afraid: " + left + " of its colour left", Math.abs(left - want) < 0.06F);
                shot(mc, "omoritest_colours_" + part + ".png");
            });
        }
        commands(5, "something @s reset");
        step(60, () -> check("...and back with the fear gone", ScreenColours.saturation() > 0.97F));
    }

    private static float fearAtGame;

    /** The way to turn the eyes that keeps SOMETHING furthest from their middle (across, down). */
    private static int[] away(GazeGame g) {
        int[] best = {0, 0};
        double most = -1e9;
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                float px = Mth.clamp(g.x + a * 54, -GazeGame.RANGE_X, GazeGame.RANGE_X);
                float py = Mth.clamp(g.y + b * 54, -GazeGame.RANGE_Y, GazeGame.RANGE_Y);
                double near = 1e9;
                for (int k = 1; k <= 4; k++) {
                    near = Math.min(near, off(g, g.x + (px - g.x) * k / 4, g.y + (py - g.y) * k / 4));
                }
                double score = Math.min(near, 3) * 1.5 + Math.min(off(g, px, py), 3)
                        - (Math.abs(px) / GazeGame.RANGE_X + Math.abs(py) / GazeGame.RANGE_Y) * 0.7;
                if (score > most) {
                    most = score;
                    best = new int[] {a, b};
                }
            }
        }
        return best;
    }

    private static double off(GazeGame g, float x, float y) {
        return Math.max(Math.abs(g.sx - x) / GazeGame.LOOK_X, Math.abs(g.sy - y) / GazeGame.LOOK_Y);
    }

    /** OMORI seen from outside: {@code right} blocks to its right, {@code ahead} more before it, {@code up} over its feet. */
    private static void seenFrom(Minecraft mc, double right, double ahead, double up) {
        GazeScreen.hiddenForTests(true);
        cameraAt(sideOf(mc.player, right, up, ahead), mc.player.position().add(0, 0.7, 0));
    }

    private static void seenOwn(Minecraft mc) {
        cameraAt(null, null);
        GazeScreen.hiddenForTests(false);
    }

    private static void gaze(Minecraft mc) {
        section("something.gaze");
        // Looked at and then kept out of sight five seconds: its game (the user, 2026-12-25). OMORI shut in a box
        // of stone, so that it cannot be seen from where it watches.
        commands(5, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]",
                "something @s reset");
        step(5, () -> mc.player.setXRot(90));
        serverCheck(20, "(it watches)", player -> {
            SomethingStalker.holdForTests = true;
            return SomethingStalker.appearNow(player);
        });
        step(5, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        step(70, () -> {});
        commands(1, "execute in minecraft:overworld run fill 998 -61 988 1002 -55 992 minecraft:stone hollow",
                "execute in minecraft:overworld run setblock 1000 -60 991 minecraft:torch");
        step(1, () -> {
            GazeScreen.seedForTests(1L);
            GazeScreen.playerForTests(g -> {
                int[] way = away(g);
                return new float[] {way[0] * 6, way[1] * 6};
            });
        });
        serverCheck(2, "(looked at, now walled off)", player -> {
            SomethingStalker.holdForTests = false;
            SomethingStalker.setFear(player, 0.1F);
            return SomethingStalker.met(player);
        });
        step(60, () -> check("three seconds out of its sight: no game yet", !GazeScreen.activeForTests()));
        until(80, "five seconds out of its sight: the dark, and its game", GazeScreen::activeForTests);
        serverCheck(1, "...OMORI held still, safe, the fear kept", player -> {
            fearAtGame = SomethingStalker.fear(player);
            return SomethingStalker.playing(player) && SomethingStalker.spot(player) == null && fearAtGame > 0.1F;
        });
        // First it sits down on the floor and its arms come over its eyes: as it sees that.
        step(12, () -> shot(mc, "omoritest_gaze_covers_1.png"));
        step(5, () -> shot(mc, "omoritest_gaze_covers_2.png"));
        step(6, () -> shot(mc, "omoritest_gaze_covers_3.png"));
        step(7, () -> {
            check("...down on the floor, its arms over its eyes, before the game (" + GazeScreen.phaseForTests() + ")",
                    SomethingPoseClient.posedForTests(mc.player)[0] == SomethingPosePayload.COVERS && "COVERS".equals(GazeScreen.phaseForTests()));
            check("...its own arms drawn before its eyes", SomethingPoseClient.ownArmsForTests() > 0);
            shot(mc, "omoritest_gaze_covers_4.png");
        });
        until(60, "ready", () -> "READY".equals(GazeScreen.phaseForTests()));
        step(15, () -> shot(mc, "omoritest_gaze_ready.png"));
        until(60, "playing", () -> "PLAYS".equals(GazeScreen.phaseForTests()));
        // Played as it should be (seen at once: it is that hard), the eyes turned wherever keeps SOMETHING furthest from
        // their middle: the first game is one that way of playing is known to hold (seed 1).
        int[] shots = {0};
        commands(1, "execute in minecraft:overworld run fill 998 -60 988 1002 -55 992 minecraft:air");
        step(2, () -> seenFrom(mc, 1.9, 0.3, 1.0));
        step(3, () -> shot(mc, "omoritest_gaze_sat_side.png"));
        step(1, () -> seenFrom(mc, 1.0, 1.3, 1.25));
        step(3, () -> shot(mc, "omoritest_gaze_sat_front.png"));
        step(1, () -> seenFrom(mc, -1.2, 1.4, 1.1));
        step(3, () -> shot(mc, "omoritest_gaze_sat_behind.png"));
        step(1, () -> seenOwn(mc));
        until(420, "not looked at for fifteen seconds", () -> {
            GazeGame g = GazeScreen.gameForTests();
            if (g == null || "WON".equals(GazeScreen.phaseForTests()) || g.lost) {
                GazeScreen.playerForTests(null);
                GazeScreen.seedForTests(null);
                return true;
            }
            if (g.t > 30 && shots[0] == 0 || g.t > 170 && shots[0] == 1) {
                shot(mc, "omoritest_gaze_playing_" + shots[0]++ + ".png");
            }
            return false;
        });
        step(5, () -> check("...held: " + GazeScreen.phaseForTests(), "WON".equals(GazeScreen.phaseForTests())));
        step(8, () -> shot(mc, "omoritest_gaze_won.png"));
        until(60, "...the game gone", () -> !GazeScreen.activeForTests() && mc.screen == null);
        step(1, () -> check("...and it gets up", SomethingPoseClient.posedForTests(mc.player)[0] == SomethingPosePayload.UP));
        step(1, () -> seenFrom(mc, 2.6, 0.4, 1.3));
        step(7, () -> shot(mc, "omoritest_gaze_up.png"));
        step(1, () -> seenOwn(mc));
        step(30, () -> check("...stood again", SomethingPoseClient.posedForTests(mc.player)[0] == -1));
        serverCheck(2, "...SOMETHING gone, the fear too, and its quiet starting again", player -> !SomethingStalker.stalking(player)
                && SomethingStalker.fear(player) == 0 && SomethingStalker.spot(player) == null && SomethingStalker.outThere(player) < 100);
        // Lost (/something minigame): no key touched, it comes into the middle; its face, and the chase.
        commands(1, "execute in minecraft:overworld run fill 998 -60 988 1002 -55 992 minecraft:air");
        commands(5, "something @s minigame");
        until(160, "(its game again)", () -> "PLAYS".equals(GazeScreen.phaseForTests()));
        // The mouse (its place said by the test: Windows lets no program move it in a window that is not in front): moved
        // to the right, the eyes turn that way; still, no farther.
        float[] eyes = new float[1];
        step(1, () -> GazeScreen.cursorForTests(new double[] {400, 300}));
        step(2, () -> {
            eyes[0] = GazeScreen.gameForTests().x;
            GazeScreen.cursorForTests(new double[] {900, 300});
        });
        step(2, () -> check("the mouse moved right: the eyes turned right, from " + eyes[0] + " to " + GazeScreen.gameForTests().x,
                GazeScreen.gameForTests().x > eyes[0] + 3));
        step(1, () -> eyes[0] = GazeScreen.gameForTests().x);
        step(4, () -> check("...and stay while it is still", Math.abs(GazeScreen.gameForTests().x - eyes[0]) < 0.01F));
        step(1, () -> GazeScreen.cursorForTests(null));
        boolean[] looked = {false};
        until(300, "eyes left still: looked at too long", () -> {
            GazeScreen.mouseForTests(new float[] {0, 0});
            GazeGame g = GazeScreen.gameForTests();
            if (g != null && g.look > 0.55F && !looked[0]) {
                looked[0] = true;
                shot(mc, "omoritest_gaze_looked.png");
            }
            return !"PLAYS".equals(GazeScreen.phaseForTests());
        });
        step(1, () -> {
            GazeScreen.mouseForTests(null);
            check("...lost: " + GazeScreen.phaseForTests(), "FELL".equals(GazeScreen.phaseForTests()));
        });
        step(5, () -> shot(mc, "omoritest_gaze_fell.png"));
        // Lost, as others see it: torn out of its hiding by SOMETHING behind it, and hauled into the dark.
        step(1, () -> {
            GazeScreen.hiddenForTests(true);
            seenFrom(mc, 2.9, 0.3, 1.3);
        });
        step(1, () -> shot(mc, "omoritest_gaze_broken_1.png"));
        step(6, () -> {
            check("...broken out of it", SomethingPoseClient.posedForTests(mc.player)[0] == SomethingPosePayload.BROKEN);
            shot(mc, "omoritest_gaze_broken_2.png");
        });
        step(7, () -> shot(mc, "omoritest_gaze_broken_3.png"));
        step(8, () -> shot(mc, "omoritest_gaze_broken_4.png"));
        step(8, () -> shot(mc, "omoritest_gaze_broken_5.png"));
        step(6, () -> {
            check("...covered in the dark: " + WorldFearClient.covered(mc.player), WorldFearClient.covered(mc.player) > 0.8F);
            shot(mc, "omoritest_gaze_broken_6.png");
            GazeScreen.hiddenForTests(false);
            seenOwn(mc);
        });
        step(1, () -> shot(mc, "omoritest_gaze_screamer.png"));
        serverUntil(60, "...and the chase begins", player -> SomethingChase.active(player) && SomethingChase.isIn(player.level()));
        until(120, "(its intro on the client; the game gone)", () -> SomethingChaseClient.active() && !GazeScreen.activeForTests()
                && SomethingChaseClient.ticks() >= ChaseLayout.FORMS + 14);
        step(1, () -> shot(mc, "omoritest_gaze_chase.png"));
        serverCheck(1, "(over)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingStalker.reset(player);
            SomethingChase.endForTests(player);
            return true;
        });
        commands(20, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0",
                "execute in minecraft:overworld run fill 998 -61 988 1002 -61 992 minecraft:grass_block");
    }

    private static void chase(Minecraft mc) {
        section("something.chase");
        serverCheck(1, "(in its chase)", player -> {
            SomethingChase.holdForTests = false;
            if (!SomethingChase.active(player)) {
                SomethingStalker.takeNow(player);
            }
            return true;
        });
        until(120, "the intro on the client", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= 4);
        step(1, () -> shot(mc, "omoritest_something_intro_start.png"));
        step(1, () -> check("its loading screen on the way there black: " + SomethingChaseClient.blackedForTests() + " frames",
                SomethingChaseClient.blackedForTests() > 0));
        until(60, "turned back to the portrait", () -> SomethingChaseClient.ticks() >= ChaseLayout.TURNS_BACK + ChaseLayout.TURN_TICKS);
        step(1, () -> shot(mc, "omoritest_something_intro_portrait.png"));
        until(60, "it takes shape", () -> SomethingChaseClient.ticks() >= ChaseLayout.FORMS + 14);
        step(1, () -> shot(mc, "omoritest_something_intro_forming.png"));
        until(60, "RUN!", () -> SomethingChaseClient.ticks() >= ChaseLayout.SAYS_RUN + 6);
        step(1, () -> shot(mc, "omoritest_something_intro_run.png"));
        step(10, () -> check("its music is Acrophobia, its name in the corner: " + NowPlaying.shownForTests(), "Acrophobia".equals(NowPlaying.shownForTests())));
        until(60, "the chase begins", () -> SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 1);
        serverCheck(1, "(where it starts; SOMETHING held)", player -> {
            fromZ = player.getZ();
            SomethingChase.holdForTests = true;
            SomethingChase.setSomethingForTests(player, player.getZ() - 6);
            return true;
        });
        step(1, () -> mc.options.keyUp.setDown(true));
        step(20, () -> shot(mc, "omoritest_something_run_eyes.png"));
        step(3, () -> shot(mc, "omoritest_something_run_eyes_2.png"));
        // Its music really sounding (not only its box asked up), seconds on, and in the pause menu.
        step(60, () -> {
            check("its music still sounding, seconds into the chase",
                    mc.getMusicManager().isPlayingMusic(SomethingChaseClient.MUSIC));
            mc.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true));
        });
        step(10, () -> {
            check("paused: its name in the corner: " + NowPlaying.shownForTests(), "Acrophobia".equals(NowPlaying.shownForTests()));
            shot(mc, "omoritest_something_chase_paused.png");
        });
        step(2, () -> mc.setScreen(null));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        step(8, () -> shot(mc, "omoritest_something_run_third.png"));
        step(1, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(8, () -> shot(mc, "omoritest_something_run_front.png"));
        serverCheck(1, "it runs: much faster than it walks", player -> {
            double done = player.getZ() - fromZ;
            LOGGER.info("[OMORITEST] ran {} blocks", done);
            return done > 12;
        });
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        });
        // Looking back at it, running back to the camera: held a while for the picture.
        serverCheck(2, "(it held, a few blocks behind)", player -> {
            SomethingChase.holdForTests = true;
            SomethingChase.setSomethingForTests(player, player.getZ() - 8);
            return true;
        });
        step(2, () -> look(mc, new Vec3(mc.player.getX(), ChaseLayout.FLOOR + 3, mc.player.getZ() - 8)));
        step(10, () -> shot(mc, "omoritest_something_behind.png"));
        serverCheck(1, "(where it is, looking on)", player -> {
            fromZ = player.getZ();
            return true;
        });
        step(1, () -> {
            look(mc, mc.player.getEyePosition().add(0, 0, 10));
            mc.options.keyDown.setDown(true);
        });
        step(8, () -> mc.options.keyDown.setDown(false));
        serverCheck(2, "any way it moves it runs: back too", player -> player.getZ() < fromZ - 1.8);
        // A hanging cord and its bulb: cut out with its thickness, turned to whoever looks (from two sides).
        for (int side = 0; side < 2; side++) {
            int which = side;
            serverCheck(2, "(by a hanging bulb)", player -> {
                double x = ChaseLayout.middle(SomethingChase.originX(player));
                player.teleportTo(x + (which == 0 ? 1.5 : -2.6), ChaseLayout.FLOOR, which == 0 ? 18 : 22.4);
                SomethingChase.setSomethingForTests(player, -20);
                return true;
            });
            step(3, () -> look(mc, new Vec3(mc.player.getX() + (which == 0 ? -3.2 : 0.9),
                    ChaseLayout.FLOOR + 4.4, 22.5)));
            step(8, () -> shot(mc, "omoritest_something_bulb" + which + ".png"));
        }
        // Each kind of thing in its way.
        for (int kind = 0; kind < 4; kind++) {
            int which = kind;
            String name = new String[]{"bar", "pit", "walls", "hands"}[kind];
            serverCheck(2, "(before the first " + name + ")", player -> {
                SomethingChase.Obstacle o = SomethingChase.obstacles(player).stream().filter(e -> e.kind() == which).findFirst().orElse(null);
                if (o == null) {
                    LOGGER.info("[OMORITEST] no {} in this corridor", name);
                    return true;
                }
                double x = ChaseLayout.middle(SomethingChase.originX(player));
                player.teleportTo(x, ChaseLayout.FLOOR, o.z() - 6.5);
                SomethingChase.setSomethingForTests(player, o.z() - 30);
                return true;
            });
            step(3, () -> look(mc, mc.player.getEyePosition().add(0, -1.6, 7)));
            step(12, () -> shot(mc, "omoritest_something_" + name + ".png"));
        }
        // The hands trip it.
        serverCheck(2, "(into the hands)", player -> {
            SomethingChase.Obstacle o = SomethingChase.obstacles(player).stream().filter(e -> e.kind() == ChaseLayout.HANDS).findFirst().orElse(null);
            if (o == null) {
                return false;
            }
            int lane = (o.free() + 1) % ChaseLayout.LANES;
            player.teleportTo(SomethingChase.originX(player) + lane * ChaseLayout.LANE + 1, ChaseLayout.FLOOR, o.z() + 0.5);
            SomethingChase.setSomethingForTests(player, o.z() - 30);
            return true;
        });
        serverUntil(60, "a hand catches its ankle: it stumbles", player -> SomethingChase.stumbledAt(player) > 0);
        // Its end.
        serverCheck(2, "(near the end of its run, at the start of the corridor)", player -> {
            player.teleportTo(ChaseLayout.middle(SomethingChase.originX(player)), ChaseLayout.FLOOR, 100.5);
            SomethingChase.setSomethingForTests(player, 80);
            SomethingChase.setTicksForTests(player, ChaseLayout.RUNS + StalkConfig.chaseTicks() - 100);
            return true;
        });
        serverUntil(20, "40 s in: the black door's wall, 40 blocks on", player -> SomethingChase.endZ(player) == 140);
        serverCheck(1, "(nearer it)", player -> {
            player.teleportTo(ChaseLayout.middle(SomethingChase.originX(player)), ChaseLayout.FLOOR, 128.5);
            SomethingChase.setSomethingForTests(player, 110);
            return true;
        });
        step(3, () -> look(mc, mc.player.getEyePosition().add(0, 0, 12)));
        step(20, () -> shot(mc, "omoritest_something_end_door.png"));
        step(1, () -> mc.options.keyUp.setDown(true));
        serverUntil(80, "into the door: out", player -> !SomethingChase.active(player));
        step(1, () -> mc.options.keyUp.setDown(false));
        serverUntil(20, "back where it was taken from", player -> {
            LOGGER.info("[OMORITEST] back at {} in {}", player.position(), player.level().dimension().location());
            return player.level().dimension() == Level.OVERWORLD && player.position().distanceTo(SPOT) < 1.5;
        });
        serverCheck(1, "...and the quiet starts again", player -> SomethingStalker.outThere(player) < 100 && !SomethingStalker.stalking(player));
        step(2, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        step(8, () -> shot(mc, "omoritest_something_came_out.png"));
        step(14, () -> shot(mc, "omoritest_something_came_out_2.png"));
        step(1, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
    }

    /** The run seen from its side, stride by stride; SOMETHING's eye after OMORI. */
    private static void looks(Minecraft mc) {
        section("something.looks");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]");
        serverCheck(10, "(chased)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = true;
            return SomethingStalker.takeNow(player);
        });
        // (Once RUN! is off the screen.)
        until(200, "in its corridor", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 70);
        serverCheck(2, "(by the wall)", player -> {
            player.teleportTo(SomethingChase.originX(player) + 4.6, ChaseLayout.FLOOR, 8.5);
            SomethingChase.setSomethingForTests(player, -20);
            return true;
        });
        // (Up the corridor, the camera at its right going along with it: in profile.)
        Runnable beside = () -> OmoriTestMod.cameraAt(OmoriTestMod.sideOf(mc.player, 3.2, 1.0, 0.4), mc.player.position().add(0, 0.95, 0.4));
        step(4, () -> {
            mc.options.hideGui = true;
            mc.player.setYRot(0);
            mc.player.setXRot(0);
            mc.options.keyUp.setDown(true);
        });
        for (int i = 0; i < 8; i++) {
            step(1, beside);
        }
        for (int i = 0; i < 10; i++) {
            int n = i;
            step(1, () -> {
                beside.run();
                shot(mc, "omoritest_something_stride" + n + ".png");
            });
        }
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.hideGui = false;
            OmoriTestMod.cameraAt(null, null);
        });
        for (int i = 0; i < 2; i++) {
            int side = i;
            serverCheck(2, "(at one side, it behind)", player -> {
                player.teleportTo(SomethingChase.originX(player) + (side == 0 ? 0.8 : 5.2), ChaseLayout.FLOOR, 22.5);
                SomethingChase.setSomethingForTests(player, 16);
                return true;
            });
            step(2, () -> look(mc, new Vec3(SomethingChaseClient.originForTests() + 3, ChaseLayout.FLOOR + 3, 16)));
            step(12, () -> shot(mc, "omoritest_something_eye" + side + ".png"));
            step(1, () -> {
                double[] at = SomethingChaseClient.swingForTests();
                double off = at[0] - SomethingChaseClient.originForTests() - 3;
                LOGGER.info("[OMORITEST] ran swing: {} lean {}", off, at[3]);
                check("it drifts after OMORI, swinging", side == 0 ? off < 0.6 : off > -0.6);
            });
        }
        serverCheck(2, "(over)", player -> {
            SomethingChase.endForTests(player);
            return true;
        });
        step(30, () -> {});
    }

    /** Each way an arm bursts out: warned, then through, and it trips who runs into it. */
    private static void arms(Minecraft mc) {
        String[] names = {"left", "right", "floor", "ceiling", "sweep"};
        section("something.arms");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]");
        serverCheck(10, "(chased)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = true;
            return SomethingStalker.takeNow(player);
        });
        until(200, "in its corridor", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 12);
        int[] z = {0};
        int[] tripped = {0};
        for (int i = 0; i < names.length; i++) {
            int source = i;
            serverCheck(2, "(short of an arm)", player -> {
                var next = SomethingChase.obstacles(player).stream().filter(o -> o.kind() == ChaseLayout.ARM && o.z() > z[0] + 12).findFirst();
                if (next.isEmpty()) {
                    return false;
                }
                z[0] = next.get().z();
                SomethingChase.armForTests = source;
                int lane = source == 0 ? 0 : source == 1 ? 2 : 1;
                // (Past whatever stands before it: nothing is nearer to it than seven blocks.)
                player.teleportTo(SomethingChase.originX(player) + lane * ChaseLayout.LANE + 1, ChaseLayout.FLOOR, z[0] - 5.5);
                SomethingChase.setSomethingForTests(player, z[0] - 40);
                return true;
            });
            step(2, () -> {
                mc.player.setYRot(0);
                mc.player.setXRot(4);
            });
            until(20, "the " + names[i] + " arm gives", () -> SomethingChaseClient.armsForTests().stream()
                    .anyMatch(a -> a[0] == z[0] && a[1] == source));
            step(3, () -> shot(mc, "omoritest_something_arm_" + names[source] + "_cracks.png"));
            step(6, () -> {
                shot(mc, "omoritest_something_arm_" + names[source] + "_bursts.png");
                check("...the " + names[source] + " arm's wood flies", SomethingChaseClient.boardsForTests() >= 7);
            });
            step(14, () -> shot(mc, "omoritest_something_arm_" + names[source] + ".png"));
            // (The hole head on: from across the corridor, or from over or under it.)
            step(1, () -> {
                double origin = SomethingChaseClient.originForTests(), near = z[0] + 0.5;
                boolean left = source == 0 || source == 4 && Math.floorMod(z[0], 2) == 0;
                Vec3 hole = new Vec3(origin + (source == 2 || source == 3 ? 3 : left ? 0 : ChaseLayout.WIDTH), ChaseLayout.FLOOR
                        + (source == 2 ? 0 : source == 3 ? ChaseLayout.HEIGHT : source == 4 ? 0.6 : 1.7), near);
                mc.options.hideGui = true;
                OmoriTestMod.cameraAt(source == 2 ? hole.add(0, 3.2, -2.2) : source == 3 ? hole.add(0, -3.6, -2.2)
                        : hole.add(left ? 5.6 : -5.6, 0, -0.6), hole);
            });
            step(3, () -> shot(mc, "omoritest_something_arm_" + names[source] + "_hole.png"));
            step(1, () -> {
                mc.options.hideGui = false;
                OmoriTestMod.cameraAt(null, null);
                mc.player.setYRot(0);
                mc.player.setXRot(4);
                tripped[0] = SomethingChaseClient.stumbledForTests();
                mc.options.keyUp.setDown(true);
            });
            step(30, () -> {
                mc.options.keyUp.setDown(false);
                check("run into, the " + names[source] + " arm trips OMORI", SomethingChaseClient.stumbledForTests() > tripped[0]);
            });
        }
        serverCheck(2, "(over)", player -> {
            SomethingChase.armForTests = -1;
            SomethingChase.endForTests(player);
            return true;
        });
        step(30, () -> {});
    }

    private static List<String> laid;

    private static List<String> laid(ServerPlayer player) {
        return SomethingChase.obstacles(player).stream().map(o -> o.kind() + "@" + o.z() + "/" + o.free()).toList();
    }

    /** Each scare; and what is ahead moved under one, what is near left as it was. */
    private static void scares(Minecraft mc) {
        String[] names = {"blink", "face", "flip", "invert", "warp", "phantom"};
        section("something.scares");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]");
        serverCheck(10, "(chased)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = true;
            return SomethingStalker.takeNow(player);
        });
        until(200, "in its corridor", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 12);
        serverCheck(5, "(down the corridor)", player -> {
            player.teleportTo(SomethingChase.originX(player) + 3, ChaseLayout.FLOOR, 20);
            SomethingChase.setSomethingForTests(player, -20);
            return true;
        });
        for (int i = 0; i < names.length; i++) {
            int which = i;
            serverCheck(1, "(" + names[i] + ")", player -> {
                laid = laid(player);
                SomethingChase.scareForTests(player, which, which == ChaseLayout.BLINK);
                return true;
            });
            step(which == ChaseLayout.FLIP ? 14 : 3, () -> shot(mc, "omoritest_something_scare_" + names[which] + ".png"));
            if (which == ChaseLayout.BLINK) {
                serverCheck(10, "...and what was ahead is elsewhere, what was near as it was", player -> {
                    List<String> now = laid(player);
                    boolean near = laid.stream().filter(o -> Integer.parseInt(o.substring(o.indexOf('@') + 1, o.indexOf('/'))) < 34)
                            .allMatch(now::contains);
                    LOGGER.info("[OMORITEST] ran moved: {} -> {}", laid.subList(0, 8), now.subList(0, 8));
                    return near && !now.equals(laid);
                });
                step(1, () -> {
                    int[] scare = SomethingChaseClient.scareForTests();
                    check("...the client told of it", scare[0] == ChaseLayout.BLINK && scare[2] == 1);
                });
            } else if (which == ChaseLayout.PHANTOM) {
                step(1, () -> check("...arms that are not there", SomethingChaseClient.phantomsForTests() == 3));
            }
            step(55, () -> {});
        }
        serverCheck(2, "(over)", player -> {
            SomethingChase.endForTests(player);
            return true;
        });
        step(30, () -> {});
    }

    private static float had, rose;

    /** Its fear lost 0.75 times as fast as it was gained. */
    private static void calms(Minecraft mc) {
        section("something.calms");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]", "something @s reset");
        serverCheck(20, "(watching)", player -> {
            SomethingStalker.holdForTests = true;
            return SomethingStalker.appearNow(player);
        });
        step(15, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        // (Past its first scream, its eyes drawn to it.)
        step(50, () -> look(mc, SomethingStalkerClient.figure(mc.player.getId()).add(0, 2, 0)));
        serverCheck(1, "(looked at)", player -> {
            SomethingStalker.holdForTests = false;
            SomethingStalker.setFear(player, 0.3F);
            had = SomethingStalker.fear(player);
            return true;
        });
        serverCheck(20, "looked at: afraid more", player -> {
            rose = SomethingStalker.fear(player) - had;
            had = SomethingStalker.fear(player);
            return rose > 0.01F;
        });
        // (It sees OMORI's back as well: out of its sight altogether, farther than it watches from, it goes.)
        serverCheck(4, "(far away)", player -> {
            player.teleportTo(player.getX() + 400, player.getY(), player.getZ());
            return true;
        });
        serverCheck(1, "(gone)", player -> {
            had = SomethingStalker.fear(player);
            return SomethingStalker.spot(player) == null;
        });
        // (Once looked at, not seeing it is no rest: it goes on as if watched from far, not looked at.)
        serverCheck(20, "gone from sight, once seen: the fear goes on growing", player -> {
            float more = SomethingStalker.fear(player) - had;
            float far = 20 / (SomethingStalker.WATCHED_SECONDS * 20);
            LOGGER.info("[OMORITEST] ran fear: rose {} a second looked at, {} unseen ({} expected)", rose, more, far);
            SomethingStalker.holdForTests = true;
            return Math.abs(more - far) < far * 0.2F && more < rose;
        });
        // (Never looked at, it grows just the same. It comes and, before OMORI has seen it, is left far behind: gone.)
        serverCheck(2, "(a new one, not looked at)", player -> {
            SomethingStalker.reset(player);
            double x = player.getX();
            boolean came = SomethingStalker.appearNow(player);
            // (Its back to where it came.)
            player.connection.teleport(x + 400, player.getY(), player.getZ(), -90, 0);
            SomethingStalker.setFear(player, 0.3F);
            SomethingStalker.holdForTests = false;
            return came;
        });
        serverCheck(20, "never looked at, nothing to see: the fear grows all the same", player -> {
            boolean never = !SomethingStalker.met(player);
            float less = 0.3F - SomethingStalker.fear(player);
            SomethingStalker.holdForTests = true;
            LOGGER.info("[OMORITEST] ran fear: never looked at, gained {} in a second, met {}", -less, !never);
            return never && less < 0;
        });
        serverCheck(2, "(over)", player -> {
            SomethingStalker.reset(player);
            return true;
        });
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0");
        step(20, () -> {});
    }

    private static float nearest;
    private static int ran;

    /**
     * The whole run, played: dodging everything as it should be, OMORI gets away (it can be done); only running ahead, it
     * does not.
     */
    private static void hard(Minecraft mc) {
        section("something.hard");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]");
        serverCheck(10, "(chased, dodging all)", player -> {
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = false;
            nearest = 1000;
            ran = 0;
            return SomethingStalker.takeNow(player);
        });
        until(200, "chased", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS);
        until(2600, "dodging everything as it comes, to the door", () -> dodge(mc));
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyJump.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            LOGGER.info("[OMORITEST] ran bot: {} arms, last scare {}", SomethingChaseClient.armsForTests().size(),
                    SomethingChaseClient.scareForTests()[1]);
            LOGGER.info("[OMORITEST] ran bot: {} ticks of run, nearest {} blocks, {} bulbs burst, last surge at {}", ran, nearest,
                    SomethingChaseClient.burstForTests(), SomethingChaseClient.lungedForTests());
            check("...a minute and a half of it, its bulbs burst and it surged", ran >= 1700 && ran < 2200
                    && SomethingChaseClient.burstForTests() > 10 && SomethingChaseClient.lungedForTests() > 0);
        });
        serverUntil(100, "...out: back where it was", player -> !SomethingChase.active(player) && !WhiteSpace.isIn(player.level())
                && player.level().dimension() == Level.OVERWORLD);
        step(60, () -> {});
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0");
        serverCheck(10, "(chased, only running ahead)", player -> {
            DefeatConfig.setForTests(600, "0", "100%", 8);
            return SomethingStalker.takeNow(player);
        });
        until(200, "chased", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS);
        step(1, () -> mc.options.keyUp.setDown(true));
        until(600, "only running ahead: caught", SomethingChaseClient::screaming);
        step(1, () -> mc.options.keyUp.setDown(false));
        serverUntil(100, "...WHITE SPACE", player -> WhiteSpace.isIn(player.level()));
        commands(1, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "gamemode survival");
    }

    /** One tick of a runner that does all it should; whether its run is over. */
    private static boolean dodge(Minecraft mc) {
        if (!SomethingChaseClient.active() || mc.player == null || SomethingChaseClient.screaming()) {
            return true;
        }
        var me = mc.player;
        int t = SomethingChaseClient.ticks() - ChaseLayout.RUNS;
        if (t < 0) {
            return false;
        }
        double z = me.getZ(), origin = SomethingChaseClient.originForTests();
        double lane = me.getX();
        for (int[] o : SomethingChaseClient.obstaclesForTests()) {
            boolean aside = o[0] == ChaseLayout.WALLS || o[0] == ChaseLayout.HANDS;
            if (aside && o[1] + (o[0] == ChaseLayout.HANDS ? ChaseLayout.HANDS_DEEP : 1) + 0.35 > z) {
                lane = origin + o[2] * ChaseLayout.LANE + 1;
                break;
            }
        }
        boolean jump = false;
        // Arms out ahead: the low one jumped, the others' lanes left (with what walls and hands stand by them).
        for (int[] arm : SomethingChaseClient.armsForTests().stream().sorted(java.util.Comparator.comparingInt(a -> a[0])).toList()) {
            double to = arm[0] - z;
            if (to < -1.5 || to > 9.5) {
                continue;
            }
            if (arm[1] == ChaseLayout.SWEEP) {
                jump |= to > 0.9 && to < 2.3;
                continue;
            }
            // (Not before what stands on the way to it is passed.)
            if (SomethingChaseClient.obstaclesForTests().stream().anyMatch(o -> (o[0] == ChaseLayout.WALLS || o[0] == ChaseLayout.HANDS)
                    && o[1] < arm[0] && o[1] + (o[0] == ChaseLayout.HANDS ? ChaseLayout.HANDS_DEEP : 1) + 0.35 > z)) {
                continue;
            }
            int allowed = 7 & ~arm[2];
            for (int[] o : SomethingChaseClient.obstaclesForTests()) {
                if ((o[0] == ChaseLayout.WALLS || o[0] == ChaseLayout.HANDS) && o[1] + 2 > z && Math.abs(o[1] - arm[0]) < 6
                        && (allowed & 1 << o[2]) != 0 && o[1] < arm[0]) {
                    allowed = 1 << o[2];
                }
            }
            int at = Mth.clamp((int) (me.getX() - origin) / ChaseLayout.LANE, 0, 2);
            if ((allowed & 1 << at) == 0) {
                int to0 = (allowed & 1 << 1) != 0 ? 1 : (allowed & 1) != 0 ? 0 : 2;
                lane = origin + to0 * ChaseLayout.LANE + 1;
            } else {
                // (Not across it for what comes after.)
                lane = origin + at * ChaseLayout.LANE + 1;
            }
            break;
        }
        for (int[] o : SomethingChaseClient.obstaclesForTests()) {
            double to = o[1] - z;
            jump |= (o[0] == ChaseLayout.BAR && to > 1.2 && to < 2.3) || (o[0] == ChaseLayout.PIT && to > 0.6 && to < 1.7);
        }
        if (SomethingChaseClient.endZ() > 0 && z > SomethingChaseClient.endZ() - 12) {
            lane = origin + 3;
            jump = false;
        }
        me.setYRot((float) Math.toDegrees(Math.atan2(me.getX() - lane, 2.2)));
        me.setXRot(6);
        float gap = (float) (z - SomethingChaseClient.something());
        for (int[] o : SomethingChaseClient.obstaclesForTests()) {
            if (o[0] == ChaseLayout.PIT && o[1] - z < 3 && o[1] - z > -3) {
                LOGGER.info("[OMORITEST] ran pit {}: t {} z {} y {} ground {} jump {}", o[1], t, (float) z, (float) me.getY(), me.onGround(), jump);
            }
        }
        if (t % 40 == 0 || me.horizontalCollision || SomethingChaseClient.stumbledForTests() == SomethingChaseClient.ticks() - 1
                || SomethingChaseClient.lungedForTests() == SomethingChaseClient.ticks() - 1) {
            StringBuilder near = new StringBuilder();
            for (int[] o : SomethingChaseClient.obstaclesForTests()) {
                if (o[1] > z - 6 && o[1] < z + 8) {
                    near.append(' ').append(o[0]).append('@').append(o[1]).append('/').append(o[2]);
                }
            }
            for (int[] arm : SomethingChaseClient.armsForTests()) {
                if (arm[0] > z - 6) {
                    near.append(" arm@").append(arm[0]).append(" from ").append(arm[1]).append(" lanes ").append(arm[2]);
                }
            }
            near.append(" steering ").append((float) (lane - origin));
            LOGGER.info("[OMORITEST] ran t {} x {} y {} z {} gap {} hit {} stumble {} surge {} near{}", t, (float) (me.getX() - origin),
                    (float) me.getY(), (float) z, gap, me.horizontalCollision, SomethingChaseClient.stumbledForTests() == SomethingChaseClient.ticks() - 1,
                    SomethingChaseClient.lungedForTests() == SomethingChaseClient.ticks() - 1, near);
        }
        for (int[] arm : SomethingChaseClient.armsForTests()) {
            if (arm[1] == ChaseLayout.SWEEP && arm[0] - z < 5 && arm[0] - z > -2) {
                LOGGER.info("[OMORITEST] ran sweep {}: t {} z {} y {} ground {} jump {}", arm[0], t, (float) z, (float) me.getY(), me.onGround(), jump);
            }
        }
        mc.options.keyUp.setDown(true);
        mc.options.keyJump.setDown(jump && me.onGround());
        if (SomethingChaseClient.endZ() == 0 || z < SomethingChaseClient.endZ() - 4) {
            ran = t;
            if (t > 20) {
                nearest = Math.min(nearest, (float) (z - SomethingChaseClient.something()));
            }
        }
        // (Pictures of it on the way.)
        if (t == 260 || t == 720) {
            screenshot("omoritest_something_hard" + t + ".png");
        } else if (t == 480 || t == 1100) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (t == 492 || t == 1112) {
            screenshot("omoritest_something_hard" + t + ".png");
        } else if (t == 494 || t == 1114) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (t > 300 && SomethingChaseClient.lungedForTests() == SomethingChaseClient.ticks() - 6 && t < 1400) {
            screenshot("omoritest_something_surge.png");
        }
        return false;
    }

    private static void caught(Minecraft mc) {
        section("something.caught");
        commands(5, "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]", "clear @s", "give @s minecraft:diamond 10",
                "xp set @s 0 levels");
        serverCheck(20, "(carrying 10 diamonds, all of them lost on defeat)", player -> {
            DefeatConfig.setForTests(600, "50%", "100%", 8);
            SomethingStalker.holdForTests = true;
            SomethingChase.holdForTests = false;
            return SomethingStalker.takeNow(player);
        });
        until(200, "chased", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 2);
        serverCheck(1, "(it at its heels)", player -> {
            SomethingChase.setSomethingForTests(player, player.getZ() - 1);
            return true;
        });
        until(40, "caught", SomethingChaseClient::screaming);
        step(5, () -> shot(mc, "omoritest_something_screamer_1.png"));
        step(14, () -> shot(mc, "omoritest_something_screamer_2.png"));
        serverUntil(80, "in WHITE SPACE, its diamonds gone", player -> WhiteSpace.isIn(player.level())
                && player.getInventory().countItem(Items.DIAMOND) == 0);
        commands(1, "gamemode spectator", "execute in minecraft:overworld run tp @s 1000.5 -58.5 996.5 180 15");
        serverUntil(100, "a black door where it was taken from", player -> player.serverLevel().getEntitiesOfClass(WhiteDoorEntity.class,
                new AABB(SPOT, SPOT).inflate(3)).stream().anyMatch(WhiteDoorEntity::black));
        step(50, () -> shot(mc, "omoritest_something_spit_opens.png"));
        step(14, () -> shot(mc, "omoritest_something_spit.png"));
        serverUntil(100, "...spitting out its 10 diamonds", player -> {
            ServerLevel level = player.serverLevel();
            int diamonds = level.getEntitiesOfClass(ItemEntity.class, new AABB(SPOT, SPOT).inflate(12),
                    e -> e.getItem().is(Items.DIAMOND)).stream().mapToInt(e -> e.getItem().getCount()).sum();
            return diamonds == 10;
        });
        serverUntil(200, "...then the door is gone", player -> player.serverLevel().getEntitiesOfClass(WhiteDoorEntity.class,
                new AABB(SPOT, SPOT).inflate(3)).isEmpty());
        // Carrying nothing, no door.
        commands(5, "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 990.5 0 0", "kill @e[type=!player]", "clear @s",
                "xp set @s 0 levels");
        serverCheck(20, "(carrying nothing, no EXP to lose)", player -> {
            DefeatConfig.setForTests(600, "0", "100%", 8);
            return SomethingStalker.takeNow(player);
        });
        until(200, "chased again", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 2);
        serverCheck(1, "(it at its heels)", player -> {
            SomethingChase.setSomethingForTests(player, player.getZ() - 1);
            return true;
        });
        serverUntil(100, "caught: WHITE SPACE", player -> WhiteSpace.isIn(player.level()));
        commands(1, "gamemode spectator", "execute in minecraft:overworld run tp @s 1000.5 -58.5 996.5 180 15");
        serverCheck(50, "...and no door: nothing to spit out", player -> player.serverLevel().getEntitiesOfClass(WhiteDoorEntity.class,
                new AABB(SPOT, SPOT).inflate(6)).isEmpty());
        commands(1, "gamemode survival");
    }

    private SomethingTests() {
    }
}
