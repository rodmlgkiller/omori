package com.omori.omoritest;

import com.omori.omorimod.battle.DefeatConfig;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.client.SomethingChaseClient;
import com.omori.omorimod.client.SomethingStalkerClient;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.stalker.ChaseLayout;
import com.omori.omorimod.stalker.StalkConfig;
import com.omori.omorimod.stalker.SomethingChase;
import com.omori.omorimod.stalker.SomethingStalker;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
        chase(mc);
        looks(mc);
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
        serverUntil(80, "...and takes it to its corridor", player -> SomethingChase.active(player) && SomethingChase.isIn(player.level()));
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
        until(200, "in its corridor", () -> SomethingChaseClient.active() && SomethingChaseClient.ticks() >= ChaseLayout.RUNS + 2);
        serverCheck(2, "(by the wall)", player -> {
            player.teleportTo(SomethingChase.originX(player) + 0.8, ChaseLayout.FLOOR, 10.5);
            SomethingChase.setSomethingForTests(player, -20);
            return true;
        });
        // (Facing the other wall and going left: along the corridor, seen from its side.)
        step(4, () -> {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            mc.player.setYRot(90);
            mc.player.setXRot(8);
            mc.options.keyLeft.setDown(true);
        });
        for (int i = 0; i < 6; i++) {
            int n = i;
            step(i == 0 ? 8 : 2, () -> shot(mc, "omoritest_something_stride" + n + ".png"));
        }
        step(1, () -> {
            mc.options.keyLeft.setDown(false);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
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
                float[] eye = SomethingChaseClient.eyeForTests();
                LOGGER.info("[OMORITEST] ran eye: {} {}", eye[0], eye[1]);
                check("its eye turned to OMORI's side", side == 0 ? eye[0] < 0 : eye[0] > 0);
            });
        }
        serverCheck(2, "(over)", player -> {
            SomethingChase.endForTests(player);
            return true;
        });
        step(30, () -> {});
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
        for (int[] o : SomethingChaseClient.obstaclesForTests()) {
            double to = o[1] - z;
            jump |= (o[0] == ChaseLayout.BAR && to > 1.2 && to < 2.3) || (o[0] == ChaseLayout.PIT && to > 0.6 && to < 2.3);
        }
        if (SomethingChaseClient.endZ() > 0 && z > SomethingChaseClient.endZ() - 12) {
            lane = origin + 3;
            jump = false;
        }
        me.setYRot((float) Math.toDegrees(Math.atan2(me.getX() - lane, 2.2)));
        me.setXRot(6);
        float gap = (float) (z - SomethingChaseClient.something());
        if (t % 40 == 0 || me.horizontalCollision || SomethingChaseClient.stumbledForTests() == SomethingChaseClient.ticks() - 1
                || SomethingChaseClient.lungedForTests() == SomethingChaseClient.ticks() - 1) {
            StringBuilder near = new StringBuilder();
            for (int[] o : SomethingChaseClient.obstaclesForTests()) {
                if (o[1] > z - 6 && o[1] < z + 8) {
                    near.append(' ').append(o[0]).append('@').append(o[1]).append('/').append(o[2]);
                }
            }
            LOGGER.info("[OMORITEST] ran t {} x {} y {} z {} gap {} hit {} stumble {} surge {} near{}", t, (float) (me.getX() - origin),
                    (float) me.getY(), (float) z, gap, me.horizontalCollision, SomethingChaseClient.stumbledForTests() == SomethingChaseClient.ticks() - 1,
                    SomethingChaseClient.lungedForTests() == SomethingChaseClient.ticks() - 1, near);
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
