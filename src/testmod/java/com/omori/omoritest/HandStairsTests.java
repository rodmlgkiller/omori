package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.client.ByYourSideScenes;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.client.stairs.HandStairsClient;
import com.omori.omorimod.headspace.ByYourSide;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.stairs.HandStairsStory;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.whitespace.ReturnPoint;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.TreeMap;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section of what comes after STRANGER (the user, 2026-12-31): down off the stage once it is beaten and not
 * before, the KEY at the hall's far end broken by glitches, the RED HANDS making a staircase (2027-01-01: straight, two of
 * them a tread, a whole block up each: "rectas y [...] en forma de peldaños"), up through BLACK SPACE's layers with their
 * songs, to the playground's picnic in the same white (what comes there: ByYourSideTests).
 */
final class HandStairsTests {

    private static final String[] SONGS = {"", "music.bs_orchard", "music.bs_nawa", "music.bs_bloom", "music.bs_distance", "music.black_space", "music.bs_aquifer", "music.playing_forever"};
    /** While climbing: for each layer, the song heard; the least there of the hand stood on and of the next; the longest frame. */
    private static final Map<Integer, String> HEARD = new TreeMap<>();
    private static final Map<Integer, String> NAMED = new TreeMap<>();
    private static float leastUnder, leastNext, whitest;
    private static int slowest;
    /** ...how many treads went by on its feet, those not as high as they are seen, the highest gone up in a tick, and how far under them their eyes were at most. */
    private static int treads, wrong, lastTread;
    private static double jump;
    private static double eyes;

    private HandStairsTests() {
    }

    private static Vec3 tile(double tx, double ty, double up) {
        HsWorld.Placement at = HsWorld.placement(HandStairs.MAP);
        return new Vec3(at.blockX(0) + 2 * tx, HandStairs.floor() + up, at.blockZ(0) + 2 * ty);
    }

    private static void go(String what, double tx, double ty, double up, float yaw, float pitch) {
        serverCheck(1, what, player -> {
            Vec3 at = tile(tx, ty, up);
            player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
            return true;
        });
    }

    private static void onto(int step, float yaw, float pitch) {
        serverCheck(1, "(onto step " + step + ")", player -> {
            Vec3 at = HandStairs.on(step);
            player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
            return true;
        });
    }

    private static void look(String name, Vec3 from, Vec3 to) {
        step(1, () -> cameraAt(from, to));
        step(3, () -> screenshot("omoritest_stairs_" + name + ".png"));
        step(1, () -> cameraAt(null, null));
    }

    static void sectionsHandStairs(Minecraft mc) {
        section("hand_stairs.setup");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "emotion @s neutral");
        step(1, () -> StrangerFight.holdForTests = true);
        serverCheck(5, "/blackspace stairs: to the stage, STRANGER beaten, the KEY not had", player -> {
            long start = System.nanoTime();
            HandStairsStory.toHall(player);
            LOGGER.info("[OMORITEST] the stage and its hall laid in {} ms", (System.nanoTime() - start) / 1_000_000);
            return HandStairsStory.has(player).equals(new HandStairs.State(true, false)) && !HandStairsStory.climbed(player);
        });
        until(100, "...told to the client", () -> HandStairs.client.beaten() && !HandStairs.client.key() && HandStairsClient.shownForTests() == 0);

        section("hand_stairs.hall");
        serverCheck(60, "there, on its boards, no STRANGER", player -> Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == HandStairs.MAP
                && player.onGround() && ChurchStranger.standing() == null);
        // Not beaten: the stage's front shut as ever.
        serverCheck(1, "(STRANGER not beaten)", player -> {
            player.setData(ModAttachments.STRANGER_BEATEN, false);
            return true;
        });
        go("(before the stage's front)", 14.5, 11.5, 2, 0, 10);
        step(15, () -> mc.options.keyUp.setDown(true));
        step(30, () -> {
            mc.options.keyUp.setDown(false);
            LOGGER.info("[OMORITEST] walked to {}", mc.player.position());
            check("not beaten: nobody walks off the stage", mc.player.getZ() < tile(0, 13, 0).z + 0.13 && mc.player.getY() > tile(0, 0, 1.9).y);
        });
        serverCheck(1, "(STRANGER beaten)", player -> {
            player.setData(ModAttachments.STRANGER_BEATEN, true);
            return true;
        });
        step(10, () -> mc.options.keyUp.setDown(true));
        step(38, () -> {
            mc.options.keyUp.setDown(false);
            LOGGER.info("[OMORITEST] walked to {}", mc.player.position());
            check("beaten: down its steps into the hall", mc.player.getZ() > tile(0, 14.5, 0).z && Math.abs(mc.player.getY() - HandStairs.floor()) < 0.01);
        });
        // The curtain's drapes stay in the way.
        go("(before the curtain's drape)", 9.5, 11.5, 2, 0, 10);
        step(15, () -> mc.options.keyUp.setDown(true));
        step(25, () -> {
            mc.options.keyUp.setDown(false);
            check("...not through the curtain's drapes", mc.player.getZ() < tile(0, 13, 0).z + 0.13 && mc.player.getY() > tile(0, 0, 1.9).y);
        });
        go("(up its steps again)", 14.5, 16, 0, 180, 0);
        step(5, () -> mc.options.keyUp.setDown(true));
        step(40, () -> {
            mc.options.keyUp.setDown(false);
            check("...and back up them", mc.player.getZ() < tile(0, 12.5, 0).z && Math.abs(mc.player.getY() - HandStairs.floor() - 2) < 0.01);
        });
        // Its chairs in the way, jumped onto.
        go("(before a chair)", 17.5, 43.2, 0, 0, 10);
        step(5, () -> mc.options.keyUp.setDown(true));
        step(20, () -> {
            mc.options.keyUp.setDown(false);
            LOGGER.info("[OMORITEST] walked to {} against a chair", mc.player.position().subtract(tile(17.5, 43.2, 0)));
            check("its chairs are in the way", mc.player.getZ() < tile(0, 44.5, 0).z);
        });
        look("hall_1_from_stage", tile(14.5, 11.4, 3.6), tile(14.5, 30, 0));
        look("hall_2_steps", tile(18.4, 17.6, 1.9), tile(14.2, 13.2, 0.8));
        look("hall_3_stage", tile(14.5, 30, 1.62), tile(14.5, 12, 2.5));
        look("hall_4_far_key", tile(14.5, 40, 1.62), tile(14.5, 74, 1.3));
        look("hall_5_over", tile(3, 60, 14), tile(14.5, 76, 0));

        section("hand_stairs.key");
        go("(near the KEY)", 14.5, 69, 0, 0, 0);
        step(90, () -> check("the KEY not had yet", !HandStairs.client.key()));
        for (int i = 0; i < 12; i++) {
            String name = "omoritest_stairs_key_" + (char) ('a' + i) + ".png";
            step(1, () -> cameraAt(HandStairs.key().add(0.5, 0.25, -2.9), HandStairs.key()));
            step(6, () -> screenshot(name));
        }
        look("key_near", HandStairs.key().add(-1.6, 0.1, -1.5), HandStairs.key());
        look("key_hall", tile(14.5, 66, 1.62), HandStairs.key());
        serverCheck(1, "the way on shut without it", player -> {
            Vec3 at = new Vec3(HandStairs.middle(), HandStairs.floor(), HandStairs.foot() - 1.5);
            player.connection.teleport(at.x - 0.7, at.y, at.z, 0, 0);
            return true;
        });
        step(3, () -> mc.options.keyUp.setDown(true));
        step(14, () -> {
            mc.options.keyUp.setDown(false);
            LOGGER.info("[OMORITEST] stopped {} from the foot", HandStairs.foot() - mc.player.getZ());
            check("...stopped at the hall's end", mc.player.getZ() < HandStairs.foot());
        });
        step(1, () -> check("nothing of the staircase yet", HandStairsClient.handsForTests()[0] == 0 && HandStairsClient.lightForTests() == 0));

        section("hand_stairs.climb");
        go("(on the carpet, before the KEY)", 14.5, 70.5, 0, 0, 0);
        step(70, () -> mc.options.keyUp.setDown(true));
        serverUntil(80, "walked up to: the KEY is had", player -> player.getData(ModAttachments.HALL_KEY));
        step(1, () -> mc.options.keyUp.setDown(false));
        step(4, () -> {
            check("...the screen broken by it as it goes", HandStairsClient.glitch() > 0.3F);
            screenshot("omoritest_stairs_had_1.png");
        });
        step(5, () -> screenshot("omoritest_stairs_had_2.png"));
        until(60, "\"You got a KEY.\"", () -> sceneLineIs("blackspace.omori.dw_map_of_truth.message_53"));
        step(5, () -> check("...the hands wait for it to be read", HandStairsClient.handsForTests()[0] + HandStairsClient.handsForTests()[1] == 0));
        advance("blackspace.omori.dw_map_of_truth.message_53");
        until(60, "...and where it is kept", () -> sceneLineIs("message.omori.hall_key.got"));
        advance("message.omori.hall_key.got");
        until(60, "the RED HANDS begin to come", () -> HandStairsClient.handsForTests()[1] > 0);
        go("(back a little, to see)", 14.5, 75.4, 0, 0, -8);
        for (int i = 1; i <= 7; i++) {
            String name = "omoritest_stairs_wave_" + i + ".png";
            step(9, () -> screenshot(name));
        }
        until(40, "sixteen of them there, two a tread", () -> HandStairsClient.handsForTests()[0] == 16 && HandStairsClient.lightForTests() == 1);
        step(1, () -> {
            // (The user, 2027-01-01: "que las manos que ahora hacen de escalera sean la mitad de gruesas": half a block till then.)
            float[] body = HandStairsClient.handBodyForTests();
            check("...a quarter of a block thick, all of it under what is stood on", Math.abs(body[0] - 0.25F) < 1e-4F && body[1] == 0);
            screenshot("omoritest_stairs_wave_foot.png");
        });
        serverCheck(1, "each tread two deep, a whole block up from the last, flat", player -> {
            boolean ok = true;
            for (int i = 0; i < 16; i++) {
                ok &= HandStairs.top(i) == HandStairs.floor() + i / 2 + 1;
                // (Walked on where it is seen: something to stand on right under its top, nothing over it.)
                var at = net.minecraft.core.BlockPos.containing(HandStairs.middle(), HandStairs.top(i) - 0.5, HandStairs.foot() + i + 0.5);
                var shape = player.level().getBlockState(at).getCollisionShape(player.level(), at, net.minecraft.world.phys.shapes.CollisionContext.of(player));
                ok &= !shape.isEmpty() && shape.max(net.minecraft.core.Direction.Axis.Y) == 1
                        && player.level().getBlockState(at.above()).getCollisionShape(player.level(), at.above(), net.minecraft.world.phys.shapes.CollisionContext.of(player)).isEmpty();
            }
            return ok;
        });
        Vec3[] foot = {null};
        step(1, () -> foot[0] = HandStairs.on(4));
        // From its side, near and far; from half way round; from over it; from under it; from its eyes at its foot.
        step(1, () -> cameraAt(foot[0].add(8.5, 1.6, 0.5), foot[0].add(0, 1.2, 0.5)));
        step(3, () -> screenshot("omoritest_stairs_wave_side.png"));
        step(1, () -> cameraAt(foot[0].add(7, 2.5, -4), foot[0].add(0, 1, 2)));
        step(3, () -> screenshot("omoritest_stairs_wave_three.png"));
        step(1, () -> cameraAt(foot[0].add(0.01, 9, 1), foot[0].add(0, 0, 1.5)));
        step(3, () -> screenshot("omoritest_stairs_wave_over.png"));
        step(1, () -> cameraAt(foot[0].add(-3.4, 0.7, -2.2), foot[0].add(0, 0.6, 1.2)));
        step(3, () -> screenshot("omoritest_stairs_wave_near.png"));
        step(1, () -> cameraAt(new Vec3(HandStairs.middle() + 3.4, HandStairs.floor() + 1, HandStairs.foot() + 11), foot[0].add(0, 1.5, 3)));
        step(3, () -> screenshot("omoritest_stairs_wave_under.png"));
        step(1, () -> cameraAt(null, null));
        go("(right before its foot)", 14.5, 77.2, 0, 0, 12);
        step(5, () -> screenshot("omoritest_stairs_wave_eyes.png"));
        serverCheck(1, "right before it one steps up a whole block", player -> Math.abs(player.getAttributeValue(Attributes.STEP_HEIGHT) - 1.1) < 1e-6);
        go("(back a little)", 14.5, 72, 0, 0, 0);
        serverCheck(3, "...further back, no more than anyone", player -> Math.abs(player.getAttributeValue(Attributes.STEP_HEIGHT) - 0.6) < 1e-6);
        go("(before it)", 14.5, 75.4, 0, 0, 0);
        step(3, () -> {
        });
        // Up it, sprinting all the way (the hands never late).
        serverCheck(1, "(back home by WHITE SPACE: not known)", player -> {
            player.setData(ModAttachments.WHITE_SPACE_RETURN, ReturnPoint.NONE);
            return true;
        });
        step(1, () -> {
            HEARD.clear();
            NAMED.clear();
            leastUnder = leastNext = 1;
            whitest = 0;
            slowest = 0;
            treads = wrong = 0;
            lastTread = -1;
            jump = eyes = 0;
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
            alongside = () -> {
                int at = HandStairs.step(mc.player.position());
                if (at >= 0 && at < HandStairs.TOP) {
                    leastUnder = Math.min(leastUnder, HandStairsClient.handForTests(at));
                    leastNext = Math.min(leastNext, HandStairsClient.handForTests(at + 2));
                    jump = Math.max(jump, mc.player.getY() - mc.player.yo);
                    eyes = Math.max(eyes, HandStairsClient.behindForTests(1));
                    if (at / HandStairs.TREAD != lastTread && mc.player.onGround()) {
                        lastTread = at / HandStairs.TREAD;
                        treads++;
                        // (Its foot still on the last one's edge as its middle is past it: on that one, or on this.)
                        double over = mc.player.getY() - HandStairs.top(at);
                        if (Math.abs(over) > 0.01 && Math.abs(over - HandStairs.RISE) > 0.01) {
                            wrong++;
                        }
                    }
                }
                String song = HandStairsClient.songForTests();
                if (song != null) {
                    HEARD.put(HandStairsClient.shownForTests(), song);
                }
                String named = NowPlaying.shownForTests();
                if (named != null && HandStairsClient.shownForTests() > 0) {
                    NAMED.put(HandStairsClient.shownForTests(), named);
                }
                whitest = Math.max(whitest, HandStairsClient.whiteForTests());
                slowest = slowest == 0 ? mc.getFps() : Math.min(slowest, mc.getFps());
            };
        });
        for (int layer = 0; layer < HandStairs.LAYERS; layer++) {
            int from = HandStairs.first(layer), l = layer;
            until(300, "up to the middle of layer " + layer, () -> HandStairs.step(mc.player.position()) >= from + (l == 0 ? 16 : 22));
            step(1, () -> {
                LOGGER.info("[OMORITEST] layer {}: shown {}, white {}, song {} at {}, hands {}, {} fps", l, HandStairsClient.shownForTests(), HandStairsClient.whiteForTests(),
                        HandStairsClient.songForTests(), HandStairsClient.loudForTests(), java.util.Arrays.toString(HandStairsClient.handsForTests()), mc.getFps());
                check("layer " + l + " seen there" + (l == 0 ? "" : ", its song heard"), HandStairsClient.shownForTests() == l && HandStairsClient.whiteForTests() < (l == 0 ? 0.5F : 0.01F)
                        && (l == 0 || SONGS[l].equals(HandStairsClient.songForTests())));
                screenshot("omoritest_stairs_up_" + l + ".png");
            });
        }
        until(300, "up it: the white comes", () -> HandStairsClient.arriving() && HandStairsClient.whiteForTests() > 0.4F);
        step(1, () -> screenshot("omoritest_stairs_top.png"));
        until(200, "...and the playground is there, \"Mari?\" to speak in the same white", () -> mc.level != null && mc.level.dimension() == Headspace.LEVEL
                && mc.screen instanceof ByYourSideScenes);
        step(1, () -> {
            check("(white as it comes)", HandStairsClient.whiteForTests() > 0.95F && ((ByYourSideScenes) mc.screen).whiteForTests() >= 1);
            screenshot("omoritest_stairs_there_white.png");
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            alongside = null;
            LOGGER.info("[OMORITEST] climbed: least of the hand under {}, of the next {}; least fps {}; songs {}; named {}", leastUnder, leastNext, slowest, HEARD, NAMED);
            LOGGER.info("[OMORITEST] {} treads gone up, {} not as they are seen; at most {} up in a tick, the eyes at most {} under", treads, wrong, jump, eyes);
            check("every hand was there before it was stood on", leastUnder >= 1 && leastNext >= 0.9F);
            check("up it tread by tread, a whole block each, none missed", treads >= HandStairs.TOP / HandStairs.TREAD - 1 && wrong == 0 && Math.abs(jump - HandStairs.RISE) < 0.01);
            check("...the eyes coming after, little by little", eyes > 0.5 && eyes <= 1.3);
            check("seven songs, one a layer", HEARD.size() >= 7 && java.util.stream.IntStream.rangeClosed(1, 7).allMatch(l -> SONGS[l].equals(HEARD.get(l))));
            check("...each named in the corner", NAMED.size() == 7);
        });
        serverCheck(1, "...the staircase climbed, they are by her, stepping up no more than anyone", player -> HandStairsStory.climbed(player) && ByYourSide.with(player)
                && ByYourSide.there(player) && Math.abs(player.getAttributeValue(Attributes.STEP_HEIGHT) - 0.6) < 1e-6);
        until(120, "the staircase's own white goes, under hers", () -> HandStairsClient.whiteForTests() <= 0);
        serverCheck(1, "the way home is WHITE SPACE's now", player -> !player.getData(ModAttachments.BLACK_SPACE_RETURN).known()
                && player.getData(ModAttachments.WHITE_SPACE_RETURN).known());
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(back on the church's landing)", player -> {
            var at = HsWorld.placement(ChurchStranger.MAP);
            var level = player.server.getLevel(Headspace.levelOf(ChurchStranger.MAP));
            Headspace.ensure(level, ChurchStranger.MAP);
            player.teleportTo(level, at.blockX(10) + 1, floorY(ChurchStranger.MAP, 10, 18), at.blockZ(18) + 1, 180, 0);
            return true;
        });
        serverCheck(60, "nothing takes them from there", player -> Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == ChurchStranger.MAP);

        section("hand_stairs.layers");
        serverCheck(1, "(with the KEY)", player -> {
            player.setData(ModAttachments.HALL_KEY, true);
            return true;
        });
        step(1, () -> mc.options.hideGui = true);
        for (int layer = 1; layer < HandStairs.LAYERS; layer++) {
            int in = HandStairs.first(layer) + 20, l = layer;
            onto(in, 0, -14);
            step(90, () -> screenshot("omoritest_stairs_layer_" + l + "_up.png"));
            if (layer == 1 || layer == 3 || layer == 6) {
                Vec3[] at = {null};
                step(1, () -> at[0] = HandStairs.on(in));
                step(1, () -> cameraAt(at[0].add(0, 3.6, 4.5), at[0].add(0, -4, -9)));
                step(3, () -> screenshot("omoritest_stairs_layer_" + l + "_back.png"));
                step(1, () -> cameraAt(at[0].add(6.5, 3, -4), at[0].add(0, 1, 2)));
                step(3, () -> screenshot("omoritest_stairs_layer_" + l + "_side.png"));
                step(1, () -> cameraAt(null, null));
            }
        }
        step(1, () -> mc.options.hideGui = false);
        // Down again into the layer below: white, and it is that one.
        onto(HandStairs.first(3) + 2, 180, 0);
        step(80, () -> mc.options.keyUp.setDown(true));
        until(200, "back down into the layer below", () -> HandStairsClient.shownForTests() == 2);
        step(1, () -> mc.options.keyUp.setDown(false));

        section("hand_stairs.again");
        serverCheck(1, "(with the KEY, to leave and come back)", player -> {
            player.setData(ModAttachments.HALL_KEY, true);
            return true;
        });
        onto(HandStairs.first(4) + 12, 0, 0);
        step(80, () -> check("(up in layer 4)", HandStairsClient.shownForTests() == 4));
        serverCheck(1, "(out of it, eight blocks under its step)", player -> {
            Vec3 at = player.position();
            player.connection.teleport(at.x, at.y - 8, at.z, 0, 0);
            return true;
        });
        serverCheck(10, "...back on it", player -> Math.abs(player.getY() - HandStairs.top(HandStairs.step(player.position()))) < 0.6);
        Vec3[] left = {null};
        step(1, () -> {
            left[0] = mc.player.position();
            rejoin();
        });
        until(1200, "left the game up there and come back: there, its step under them", () -> mc.player != null && mc.level != null && left[0] != null
                && mc.player.position().distanceTo(left[0]) < 0.6 && mc.player.onGround());
        step(30, () -> {
            LOGGER.info("[OMORITEST] come back: layer {}, hands {}, white {}, song {}", HandStairsClient.shownForTests(), java.util.Arrays.toString(HandStairsClient.handsForTests()),
                    HandStairsClient.whiteForTests(), HandStairsClient.songForTests());
            check("...its layer, its song and the hands before and behind them", HandStairsClient.shownForTests() == 4 && HandStairsClient.handsForTests()[0] > 40
                    && "music.bs_distance".equals(HandStairsClient.songForTests()));
            screenshot("omoritest_stairs_back_again.png");
        });
        // Up it, then turned back down: taken all the same.
        onto(HandStairs.TOP - 1, 0, 0);
        step(60, () -> mc.options.keyUp.setDown(true));
        until(60, "(up it, and back down)", HandStairsClient::arriving);
        step(1, () -> mc.options.keyUp.setDown(false));
        onto(HandStairs.TOP - 6, 180, 0);
        until(200, "...taken there all the same", () -> mc.level != null && mc.level.dimension() == Headspace.LEVEL && mc.screen instanceof ByYourSideScenes);
        step(1, () -> mc.setScreen(null));

        section("hand_stairs.end");
        step(1, () -> {
            alongside = null;
            StrangerFight.holdForTests = false;
        });
        commands(1, "blackspace @s reset", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "reset: all of it to come again", player -> HandStairsStory.has(player).equals(HandStairs.State.NOTHING) && !HandStairsStory.climbed(player));
        // (Taken from there the moment they came to it.)
        until(80, "the white they came in goes, wherever they are", () -> HandStairsClient.whiteForTests() == 0 && !HandStairsClient.arriving() && mc.screen == null);
    }
}
