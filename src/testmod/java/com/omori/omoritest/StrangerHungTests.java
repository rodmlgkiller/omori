package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.BasilSomethingWall;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.client.BlackSpaceEntryScreen;
import com.omori.omorimod.client.FaceStrangerScreen;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.client.HeadspaceAnchorRenderer;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.client.KeyPickupScreen;
import com.omori.omorimod.client.WhiteSpaceClient;
import com.omori.omorimod.client.stranger.HungStranger;
import com.omori.omorimod.client.stranger.HungTalk;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyEntity;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.StrangerHung;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.stairs.HandStairsStory;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section of what the user asked for after STRANGER's stairs (2026-12-31 and 2027-01-01): what is left of it
 * hung in the CHURCH OF SOMETHING; the KEY of the hall one of the POCKET's IMPORTANT things, an error still; BLACK SPACE's
 * room with every door there and one more to the stage; WHITE SPACE's LAPTOP asking whether to face STRANGER. And (2027-01-01)
 * it still, as big as a player, and talked to: all it has to say, the KEY it lets fall, "..." from then on.
 */
final class StrangerHungTests {

    private static final String LAPTOP_ASKS = "blackspace.omori.face_stranger", GOT_A_KEY = "blackspace.omori.dw_map_of_truth.message_53";
    private static final BlackSpaceProgress ALL_DONE = new BlackSpaceProgress(true, false, 18, (1 << 18) - 1, (1 << 19) - 1, false);

    private StrangerHungTests() {
    }

    /** A place in the church: blocks from its north-west corner, over its lowest floor. */
    private static Vec3 church(double x, double y, double z) {
        HsWorld.Placement at = HsWorld.placement(ChurchStranger.MAP);
        return new Vec3(at.blockX(0) + x, at.y() + 1 + y, at.blockZ(0) + z);
    }

    private static void inChurch(String what, double x, double y, double z, float yaw, float pitch) {
        serverCheck(1, what, player -> {
            Vec3 at = church(x, y, z);
            player.connection.teleport(at.x, at.y, at.z, yaw, pitch);
            return true;
        });
    }

    private static void look(String name, Vec3 from, Vec3 to) {
        step(1, () -> cameraAt(from, to));
        step(3, () -> screenshot("omoritest_hung_" + name + ".png"));
    }

    private static int map(ServerPlayer player) {
        return BlackSpace.inSequences(player.level()) ? Headspace.mapAt(player.getX(), player.getY(), player.getZ()) : -1;
    }

    private static void state(ServerPlayer player, boolean seen, boolean beaten, boolean key) {
        player.setData(ModAttachments.CHURCH_STRANGER, seen);
        player.setData(ModAttachments.STRANGER_BEATEN, beaten);
        if (key) {
            HandStairsStory.give(player);
        } else {
            HandStairsStory.reset(player);
        }
    }

    static void sectionsHung(Minecraft mc) {
        section("hung.setup");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "emotion @s neutral", "keys @s reset",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "blackspace @s reset");
        step(1, () -> {
            StrangerFight.holdForTests = true;
            SceneScreen.speed = 1;
        });
        serverCheck(20, "(nothing of STRANGER yet)", player -> HandStairsStory.has(player).equals(HandStairs.State.NOTHING) && !ChurchStranger.done(player));

        section("hung.church");
        sectionChurch(mc);
        section("hung.talk");
        sectionTalk(mc);
        section("hung.cut");
        sectionCut(mc);
        section("hung.film");
        sectionFilm(mc);
        section("hung.key");
        sectionKey(mc);
        section("hung.doors");
        sectionDoors(mc);
        section("hung.laptop");
        sectionLaptop(mc);

        section("hung.end");
        step(1, () -> {
            HungStranger.holdForTests(null);
            StrangerFight.holdForTests = false;
            SceneScreen.speed = 1;
            mc.setScreen(null);
            mc.options.hideGui = false;
        });
        commands(1, "blackspace @s reset", "keys @s reset", "gamemode survival", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(20, "reset: the KEY out of the POCKET again", player -> HandStairsStory.has(player).equals(HandStairs.State.NOTHING)
                && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 0);
    }

    // ---------------------------------------------------------------- the church

    private static void sectionChurch(Minecraft mc) {
        int[] before = {0, 0};
        boolean[] alone = {false};
        long[] since = {0};
        step(1, () -> before[0] = HungStranger.drawnForTests());
        commands(1, "blackspace church");
        serverCheck(40, "/blackspace church: in the CHURCH OF SOMETHING, STRANGER beaten", player -> map(player) == ChurchStranger.MAP
                && HandStairsStory.has(player).equals(new HandStairs.State(true, false)));
        until(100, "...told to the client: it hangs there", HungStranger::there);
        // (The first time there since the game was started, the church is not built at once: not it alone, on black.)
        step(0, () -> since[0] = net.minecraft.Util.getMillis());
        until(400, "...the church there to be seen", () -> {
            boolean built = HeadspaceAnchorRenderer.built(ChurchStranger.MAP, HungStranger.at(), 10);
            alone[0] |= !built && HungStranger.drawnForTests() != before[0];
            return built;
        });
        step(1, () -> {
            LOGGER.info("[OMORITEST] the church built {} ms after coming", net.minecraft.Util.getMillis() - since[0]);
            check("...nothing of STRANGER seen before it", !alone[0]);
        });
        step(60, () -> {
            before[0] = HungStranger.drawnForTests();
            before[1] = BasilSomethingWall.drawnForTests();
            mc.options.hideGui = true;
        });
        step(20, () -> {
            LOGGER.info("[OMORITEST] STRANGER hung: drawn {} times in 20 ticks, {} ms each, {} fps", HungStranger.drawnForTests() - before[0], HungStranger.tookForTests(), mc.getFps());
            check("drawn, and not the wall's flat SOMETHING", HungStranger.drawnForTests() > before[0] && BasilSomethingWall.drawnForTests() == before[1]);
            screenshot("omoritest_hung_01_doors.png");
        });
        look("02_nave", church(21, 1.62, 70), church(21, 12, 29));
        look("03_stairs", church(21, 4, 50), church(21, 19, 29));
        look("04_landing", church(21, 11.62, 38), church(21, 21, 29));
        look("05_near", church(21, 11.62, 33.5), church(21, 21.5, 29.2));
        look("06_front", church(21, 22.4, 37.2), church(21, 22.6, 29));
        look("07_front_near", church(21.2, 23, 33.6), church(21, 22.8, 29));
        look("08_left", church(15.6, 23.6, 33.4), church(21, 22.6, 29));
        look("09_right", church(26.6, 23.2, 33.2), church(21, 22.6, 29));
        look("10_over", church(21.4, 28.6, 32.8), church(21, 22.6, 29.2));
        look("11_under", church(21.2, 14.6, 31.4), church(21, 22, 29.2));
        look("12_back", church(18.4, 23.9, 28.4), church(21.2, 22.9, 29.6));
        look("13_face", church(21.7, 22.7, 31.7), church(21.1, 23.6, 29.6));
        look("14_hand", church(18.2, 24.8, 32.1), church(19.2, 23.7, 29.4));
        look("15_column", church(19.6, 23.6, 33.2), church(16.5, 22.4, 29.2));
        look("16_column_right", church(22.4, 24.4, 33.2), church(25.5, 23.2, 29.2));
        look("17_floor", church(21, 13, 32.6), church(21, 10, 29.4));
        look("18_floor_near", church(20.2, 11.4, 31.2), church(21, 10, 29.4));
        // As big as a player; still: nothing of it moves a twentieth of its pixels in a tick, its arms pulled evenly.
        for (int i = 0; i < 4; i++) {
            double t = 3 + 4 * i;
            int n = i;
            step(1, () -> {
                HungStranger.holdForTests(t);
                cameraAt(church(21, 22.4, 33.2), church(21, 22.7, 29));
            });
            step(3, () -> screenshot("omoritest_hung_20_still_" + n + ".png"));
        }
        step(1, () -> {
            HungStranger.holdForTests(null);
            float most = 0, least = 1, hardest = 0;
            float[] was = HungStranger.poseForTests(0, 0);
            for (int i = 1; i < 20 * 120; i++) {
                float[] now = HungStranger.poseForTests(i * 0.05, 0);
                most = Math.max(most, (float) Math.sqrt(Math.pow(now[6] - was[6], 2) + Math.pow(now[7] - was[7], 2) + Math.pow(now[8] - was[8], 2)));
                least = Math.min(least, Math.min(now[0], now[1]));
                hardest = Math.max(hardest, Math.max(now[0], now[1]));
                was = now;
            }
            LOGGER.info("[OMORITEST] STRANGER hung, two minutes of it: its hips {} px a tick at most, its arms pulled {} to {}; {} times a player", most, least, hardest, HungStranger.sizeForTests());
            check("it does not struggle", most < 0.05 && hardest - least < 0.12);
            check("as big as a player", HungStranger.sizeForTests() == 1);
            float[] roots = HungStranger.rootsForTests();
            float out = Float.MAX_VALUE;
            for (float root : roots) out = Math.min(out, root);
            LOGGER.info("[OMORITEST] {} tendrils, the least deep of them {} px inside its SOMETHING", roots.length, out);
            check("every tendril comes out of its SOMETHING", roots.length >= 10 && out >= 4);
            check("roused, its eye is lit and its face up to whoever talks", HungStranger.poseForTests(5, 1)[2] > 0.5 && HungStranger.poseForTests(5, 0)[2] == 0
                    && HungStranger.poseForTests(5, 1)[5] > HungStranger.poseForTests(5, 0)[5]);
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        // The landing: nothing takes one who has beaten STRANGER from there, its stairs not climbed yet.
        inChurch("(onto the landing)", 21, 10, 37, 180, -48);
        step(110, () -> screenshot("omoritest_hung_30_landing.png"));
        serverCheck(60, "on the landing: left there, STRANGER beaten", player -> map(player) == ChurchStranger.MAP && !HandStairsStory.climbed(player));
        // Up the ladder under it, as far as one gets; there it is used.
        inChurch("(before the ladder)", 21, 10, 31, 180, 0);
        step(10, () -> mc.options.keyUp.setDown(true));
        serverUntil(240, "climbed: under its SOMETHING", player -> player.getY() > church(0, 18, 0).y && player.onClimbable());
        for (int[] way : new int[][]{{180, -75}, {0, -45}, {40, -60}}) {
            serverCheck(1, "(looking up, turned " + way[0] + ")", player -> {
                player.connection.teleport(player.getX(), player.getY(), player.getZ(), way[0], way[1]);
                return true;
            });
            step(6, () -> {
                mc.options.hideGui = true;
                mc.options.keyUp.setDown(way[0] == 180);
                mc.options.keyShift.setDown(way[0] != 180);
            });
            step(4, () -> {
                screenshot("omoritest_hung_31_ladder_" + way[0] + ".png");
                LOGGER.info("[OMORITEST] on the ladder at {} of the church", mc.player.getEyePosition().subtract(church(0, 0, 0)));
            });
        }
        step(1, () -> {
            mc.options.hideGui = false;
            SceneScreen.speed = 10;
        });
        serverCheck(1, "(it has said all it had to say)", player -> {
            player.setData(ModAttachments.STRANGER_TOLD, true);
            return StrangerHung.told(player);
        });
        serverCheck(1, "used from there", player -> {
            var inside = Headspace.map(ChurchStranger.MAP);
            BlockPos pos = BlockPos.containing(church(20.5, inside.wallBase(8) + 0.5, inside.wallZ() + 0.5));
            var state = player.level().getBlockState(pos);
            state.useWithoutItem(player.level(), player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.DOWN, pos, false));
            return state.is(HeadspaceBlocks.TALK_WALL.get());
        });
        until(40, "...STRANGER's, not BASIL's: \"...\"", () -> sceneLineIs("headspace.omori.story.stranger.duel.broken.hung"));
        step(8, () -> screenshot("omoritest_hung_32_says.png"));
        advance("headspace.omori.story.stranger.duel.broken.hung");
        until(60, "(over)", () -> scene() == null);
        step(1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keyShift.setDown(false);
            SceneScreen.speed = 1;
        });
        // Its back to it: nothing of it drawn.
        inChurch("(in the nave, its back to it)", 21, 0, 70, 0, 0);
        step(20, () -> before[0] = HungStranger.drawnForTests());
        step(10, () -> check("not looked at: not drawn", HungStranger.there() && HungStranger.drawnForTests() == before[0]));
        // To one who has not beaten it: the church as ever, BASIL's on the wall.
        inChurch("(in the nave)", 21, 0, 70, 180, 0);
        serverCheck(1, "(STRANGER not beaten)", player -> {
            player.setData(ModAttachments.STRANGER_BEATEN, false);
            return true;
        });
        until(60, "not beaten: not there", () -> !HungStranger.there());
        step(1, () -> {
            before[0] = HungStranger.drawnForTests();
            before[1] = BasilSomethingWall.drawnForTests();
        });
        step(10, () -> check("...the wall's own SOMETHING", HungStranger.drawnForTests() == before[0] && BasilSomethingWall.drawnForTests() > before[1]));
    }

    // ---------------------------------------------------------------- talked to

    private static final String HUNG = "headspace.omori.story.stranger.hung.", DOTS = "headspace.omori.story.stranger.duel.broken.hung";

    /** So many pictures, one each so many ticks. */
    private static void film(String name, int pictures, int each) {
        for (int i = 0; i < pictures; i++) {
            int n = i;
            step(each, () -> screenshot("omoritest_talk_" + name + String.format("_%02d.png", n)));
        }
    }

    private static void sectionTalk(Minecraft mc) {
        double[] was = {0, 0, 0};
        commands(1, "keys @s reset", "blackspace church");
        serverCheck(40, "/blackspace church: it has all to say", player -> {
            StrangerHung.keysForTests(player.serverLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            return map(player) == ChurchStranger.MAP && !StrangerHung.told(player);
        });
        until(100, "(it hangs there)", HungStranger::there);
        until(400, "(the church there)", () -> HeadspaceAnchorRenderer.built(ChurchStranger.MAP, HungStranger.at(), 10));
        // From the nave it cannot be talked to; from the platform, looked at, it can.
        inChurch("(in the nave, looking at it)", 21, 0, 70, 180, -28);
        step(20, () -> check("from the nave: too far", !HungTalk.aimed() && !HungTalk.signForTests()));
        inChurch("(on the landing, looking at it)", 21, 10, 41, 180, -44);
        step(20, () -> {
            check("from the landing: it can be talked to, and the sign says so", HungTalk.aimed() && HungTalk.signForTests());
            screenshot("omoritest_talk_00_sign.png");
        });
        inChurch("(looking elsewhere)", 21, 10, 41, 90, 0);
        step(20, () -> check("not looked at: no sign", !HungTalk.aimed() && !HungTalk.signForTests()));
        step(1, () -> KeyMapping.click(mc.options.keyUse.getKey()));
        step(20, () -> check("...a right click is as ever", mc.screen == null && mc.player.getInventory().selected == 0));
        inChurch("(looking at it from a side)", 23.5, 10, 39, 173, -49);
        step(20, () -> {
            check("from a side too", HungTalk.aimed());
            was[0] = mc.player.getYRot();
            was[1] = mc.player.getXRot();
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(30, "right click: it is talked to", () -> scene() != null);
        film("01_in", 8, 5);
        until(80, "\"Are you here to laugh at me?\"", () -> sceneLineIs(HUNG + 0));
        step(30, () -> {
            Vec3 eye = mc.gameRenderer.getMainCamera().getPosition(), face = HungTalk.face();
            LOGGER.info("[OMORITEST] the camera {} blocks from its face, at {} of it; roused {}", eye.distanceTo(face), eye.subtract(face), HungTalk.rousedForTests());
            check("the camera on it, its head up", ForestStoryClient.cinematicForTests() && eye.distanceTo(face) < 5 && HungTalk.rousedForTests() > 0.95);
            screenshot("omoritest_talk_02_first.png");
        });
        for (int i = 0; i < 15; i++) {
            int n = i;
            until(160, "its line " + i, () -> sceneLineIs(HUNG + n));
            if (i == 4 || i == 8 || i == 9 || i == 13) {
                step(i == 8 ? 25 : 45, () -> screenshot("omoritest_talk_03_line_" + n + ".png"));
            }
            serverCheck(1, "(no KEY yet)", player -> StrangerHung.keysForTests(player.serverLevel()).isEmpty() && !StrangerHung.told(player));
            advance(HUNG + i);
        }
        until(60, "the KEY comes out of its chest", () -> HungTalk.keyForTests() != null);
        film("04_falls", 26, 3);
        step(1, () -> {
            Vec3 at = HungTalk.keyForTests();
            check("...and lies before OMORI", HungTalk.still() && at != null && at.distanceTo(StrangerHung.key().add(0, 0.5, 0)) < 0.01);
        });
        serverUntil(20, "KEY Y there, that nothing else gives; it has nothing more to say", player -> StrangerHung.told(player)
                && StrangerHung.keysForTests(player.serverLevel()).size() == 1 && StrangerHung.keysForTests(player.serverLevel()).getFirst().letter() == 'Y');
        until(200, "\"Now take it and leave me alone\"", () -> sceneLineIs(HUNG + 15));
        step(45, () -> screenshot("omoritest_talk_05_last.png"));
        advance(HUNG + 15);
        film("06_back", 9, 5);
        until(100, "over: OMORI's own eyes", () -> scene() == null && !ForestStoryClient.cinematicForTests());
        step(2, () -> {
            check("told to the client: no sign any more", StrangerHung.client);
            screenshot("omoritest_talk_07_after.png");
        });
        step(40, () -> check("...its head hangs again", HungTalk.rousedForTests() == 0 && !HungTalk.signForTests()));
        // Someone else sees none of it there, nor can take it.
        serverCheck(1, "the KEY is this player's: another sees none, and cannot take it", player -> {
            var other = TestPlayers.put(player.serverLevel(), church(17, 10, 40), 180);
            KeyEntity key = StrangerHung.keysForTests(player.serverLevel()).getFirst();
            boolean so = other != null && StrangerHung.anothers(other, key) && !StrangerHung.anothers(player, key) && !key.takeableBy(other) && key.takeableBy(player);
            if (other != null) other.discard();
            return so;
        });
        // "..." and no more.
        inChurch("(on the landing, looking at it)", 21, 10, 41, 180, -44);
        step(20, () -> {
            check("it can be talked to still, with no sign", HungTalk.aimed() && !HungTalk.signForTests());
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(100, "from now on: \"...\"", () -> sceneLineIs(DOTS));
        step(60, () -> {
            check("...its head hanging", HungTalk.rousedForTests() == 0);
            screenshot("omoritest_talk_08_dots.png");
        });
        advance(DOTS);
        until(120, "...and that is all", () -> scene() == null);
        // The KEY, from near; picked up.
        step(1, () -> mc.options.hideGui = true);
        step(1, () -> cameraAt(church(22.2, 11.4, 35.6), church(21, 10.6, 33)));
        step(3, () -> screenshot("omoritest_talk_09_key.png"));
        step(1, () -> cameraAt(church(21.4, 11.2, 30.6), church(21, 10.6, 33)));
        step(3, () -> screenshot("omoritest_talk_09_key_behind.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        inChurch("(before the KEY)", 21, 10, 35, 180, 22);
        step(15, () -> {
            screenshot("omoritest_talk_10_before.png");
            check("the KEY in reach", mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof KeyEntity);
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        serverUntil(30, "picked up: KEY Y had", player -> Hangman.get(player).has('Y'));
        until(20, "...as every KEY is", () -> mc.screen instanceof KeyPickupScreen);
        step(1, () -> mc.setScreen(null));
        serverCheck(45, "...and no other laid there for that player", player -> !StrangerHung.keysForTests(player.serverLevel()).isEmpty()
                ? !StrangerHung.keysForTests(player.serverLevel()).getFirst().takeableBy(player) : Hangman.get(player).letters().size() == 1);
        inChurch("(on the landing, looking at it)", 21, 10, 41, 180, -44);
        step(20, () -> {
            SceneScreen.speed = 10;
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(60, "...\"...\" still", () -> sceneLineIs(DOTS));
        advance(DOTS);
        until(60, "(over)", () -> scene() == null);
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(20, "(out of there)", player -> {
            StrangerHung.keysForTests(player.serverLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            BlackSpace.leave(player);
            return true;
        });
        step(40, () -> check("(out)", mc.screen == null));
    }

    /** No checks: its talk filmed at half its speed, a picture each tenth of a second of it (the sheets in docs/stranger). */
    private static void sectionFilm(Minecraft mc) {
        commands(1, "class @s omori", "keys @s reset", "blackspace church");
        until(400, "(the church there)", () -> HungStranger.there() && HeadspaceAnchorRenderer.built(ChurchStranger.MAP, HungStranger.at(), 10));
        inChurch("(on the landing, looking at it)", 22.2, 10, 37.4, 176, -52);
        step(25, () -> {
            SceneScreen.speed = 0.5F;
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(60, "(talked to)", () -> scene() != null);
        film("film_a", 38, 4);
        for (int i = 0; i < 13; i++) {
            int n = i;
            until(400, "(" + i + ")", () -> sceneLineIs(HUNG + n));
            if (i == 8) film("film_b", 16, 4);
            advance(HUNG + i);
        }
        until(400, "(13)", () -> sceneLineIs(HUNG + 13));
        advance(HUNG + 13);
        until(400, "(14)", () -> sceneLineIs(HUNG + 14));
        film("film_c", 20, 4);
        advance(HUNG + 14);
        film("film_d", 46, 4);
        until(400, "(15)", () -> sceneLineIs(HUNG + 15));
        film("film_e", 20, 4);
        advance(HUNG + 15);
        film("film_f", 26, 4);
        until(400, "(over)", () -> scene() == null);
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(20, "(out of there)", player -> {
            StrangerHung.keysForTests(player.serverLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            BlackSpace.leave(player);
            return true;
        });
    }

    /** What is so, to be read when it cannot be talked to. */
    private static void why(Minecraft mc, String when) {
        LOGGER.info("[OMORITEST] {}: aimed {}, screen {}, hit {}, turned {} {}, at {} of the church, camera on {}, there {}, near {}", when, HungTalk.aimed(), mc.screen,
                mc.hitResult == null ? null : mc.hitResult.getType(), mc.player.getYRot(), mc.player.getXRot(), mc.player.getEyePosition().subtract(church(0, 0, 0)),
                mc.getCameraEntity(), HungStranger.there(), StrangerHung.near(mc.player));
    }

    /** By command all of it again, the KEY had already: it falls, and can be had again. Left at its first line, all of it is to be said still. */
    private static void sectionCut(Minecraft mc) {
        commands(1, "class @s omori", "keys @s reset", "keys @s give y", "blackspace church");
        step(1, () -> SceneScreen.speed = 10);
        serverCheck(40, "/blackspace church again: all to say, KEY Y had", player -> !StrangerHung.told(player) && Hangman.get(player).has('Y'));
        until(400, "(the church there)", () -> HungStranger.there() && HeadspaceAnchorRenderer.built(ChurchStranger.MAP, HungStranger.at(), 10));
        inChurch("(on the landing, looking at it)", 21, 10, 41, 180, -44);
        step(25, () -> {
            why(mc, "before the first click");
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(60, "said again", () -> sceneLineIs(HUNG + 0));
        step(1, () -> mc.setScreen(null));
        serverCheck(10, "left at its first line: not told, no KEY", player -> !StrangerHung.told(player) && !com.omori.omorimod.headspace.ForestStory.busy(player));
        step(5, () -> {
            why(mc, "before the second click");
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        step(2, () -> why(mc, "after it"));
        until(60, "from its first line", () -> sceneLineIs(HUNG + 0));
        for (int i = 0; i < 15; i++) {
            int n = i;
            until(60, "(" + i + ")", () -> sceneLineIs(HUNG + n));
            advance(HUNG + i);
        }
        until(100, "(its last)", () -> sceneLineIs(HUNG + 15));
        serverCheck(1, "KEY Y and no other, there to be had again", player -> StrangerHung.told(player) && !Hangman.get(player).has('Y')
                && StrangerHung.keysForTests(player.serverLevel()).size() == 1
                && StrangerHung.keysForTests(player.serverLevel()).stream().allMatch(key -> key.letter() == 'Y' && key.takeableBy(player)));
        advance(HUNG + 15);
        until(60, "(over)", () -> scene() == null);
        // Not OMORI: nothing to say to them.
        commands(1, "class @s none");
        step(25, () -> {
            why(mc, "not OMORI");
            KeyMapping.click(mc.options.keyUse.getKey());
        });
        until(60, "one who is not OMORI: \"...\"", () -> sceneLineIs(DOTS));
        advance(DOTS);
        until(60, "(over)", () -> scene() == null);
        commands(1, "class @s omori", "keys @s reset", "gamemode survival");
        step(1, () -> SceneScreen.speed = 1);
        serverCheck(20, "(out of there)", player -> {
            StrangerHung.keysForTests(player.serverLevel()).forEach(net.minecraft.world.entity.Entity::discard);
            BlackSpace.leave(player);
            return true;
        });
        step(40, () -> check("(out)", mc.screen == null));
    }

    // ---------------------------------------------------------------- the KEY

    private static void sectionKey(Minecraft mc) {
        // Come to in the hall: had, as BLACK SPACE's are; in the POCKET.
        serverCheck(1, "(before the KEY, STRANGER beaten)", player -> {
            state(player, true, true, false);
            ChurchStranger.back(player);
            Vec3 at = new Vec3(HandStairs.key().x, HandStairs.floor(), HandStairs.key().z - 3.4);
            player.connection.teleport(at.x, at.y, at.z, 0, 0);
            return PocketUtil.get(player).count(PocketItem.HALL_KEY) == 0;
        });
        step(70, () -> mc.options.keyUp.setDown(true));
        serverUntil(80, "come to: the KEY is one of the POCKET's IMPORTANT things", player -> HandStairsStory.has(player).key()
                && PocketUtil.get(player).items(PocketItem.Category.IMPORTANT).contains(PocketItem.HALL_KEY));
        step(1, () -> mc.options.keyUp.setDown(false));
        until(80, "...\"You got a KEY.\"", () -> sceneLineIs(GOT_A_KEY));
        advance(GOT_A_KEY);
        until(80, "...and where it is kept", () -> sceneLineIs("message.omori.hall_key.got"));
        step(25, () -> screenshot("omoritest_hung_40_got.png"));
        advance("message.omori.hall_key.got");
        until(40, "(read)", () -> mc.screen == null);
        serverCheck(1, "(out of there)", player -> {
            BlackSpace.leave(player);
            return true;
        });
        step(40, () -> check("the KEY the client's too, out of BLACK SPACE as well", PocketUtil.get(mc.player).count(PocketItem.HALL_KEY) == 1));
        // In the menu's POCKET.
        step(1, OmoriMenuScreen::open);
        step(5, () -> press(GLFW.GLFW_KEY_RIGHT));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(1, () -> press(GLFW.GLFW_KEY_DOWN));
        step(1, () -> press(GLFW.GLFW_KEY_DOWN));
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(3, () -> {
            int at = PocketUtil.get(mc.player).items(PocketItem.Category.IMPORTANT).indexOf(PocketItem.HALL_KEY);
            LOGGER.info("[OMORITEST] the KEY is number {} of IMPORTANT", at);
            for (int i = 0; i < at / 2; i++) press(GLFW.GLFW_KEY_DOWN);
            if (at % 2 == 1) press(GLFW.GLFW_KEY_RIGHT);
        });
        for (int i = 0; i < 6; i++) {
            int n = i;
            step(9, () -> screenshot("omoritest_hung_41_menu_" + n + ".png"));
        }
        step(1, () -> {
            check("(the menu)", mc.screen instanceof OmoriMenuScreen);
            String said = PocketItem.HALL_KEY.description().getString();
            check("the KEY's description, the user's: " + said, said.equals(net.minecraft.client.resources.language.I18n.get("pocket.omori.hall_key.description"))
                    && (said.startsWith("A materialized vulnerability, has the power to open anything") || said.startsWith("Una vulnerabilidad materializada, tiene el poder de abrir cualquier cosa")));
        });
        step(1, () -> press(GLFW.GLFW_KEY_Z));
        step(3, () -> check("chosen there: nothing to use it on", mc.screen instanceof OmoriMenuScreen && PocketUtil.get(mc.player).count(PocketItem.HALL_KEY) == 1));
        step(1, () -> mc.setScreen(null));
        // Its item: into the POCKET when it isn't there, and no second one.
        commands(1, "clear @s", "give @s omori:hall_key");
        step(20, () -> {
            for (int i = 0; i < 9; i++) {
                if (mc.player.getInventory().getItem(i).is(ModItems.HALL_KEY.get())) mc.player.getInventory().selected = i;
            }
        });
        for (int i = 0; i < 3; i++) {
            int n = i;
            step(8, () -> screenshot("omoritest_hung_42_held_" + n + ".png"));
        }
        step(1, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        serverCheck(10, "had already: the item stays, one in the POCKET", player -> player.getInventory().contains(new ItemStack(ModItems.HALL_KEY.get()))
                && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 1);
        serverCheck(1, "(not had)", player -> {
            HandStairsStory.reset(player);
            return PocketUtil.get(player).count(PocketItem.HALL_KEY) == 0;
        });
        step(25, () -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
        serverUntil(20, "used: the KEY had, the item gone", player -> HandStairsStory.has(player).key() && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 1
                && player.getMainHandItem().isEmpty());
        step(1, () -> mc.player.getInventory().selected = 0);
        // By /pocket: only when it is asked for by its name, and then with what it opens.
        commands(1, "pocket @s take all 99");
        serverCheck(5, "/pocket take all: not the KEY", player -> HandStairsStory.has(player).key() && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 1);
        commands(1, "pocket @s take hall_key");
        serverCheck(5, "/pocket take hall_key: neither there nor had", player -> !HandStairsStory.has(player).key() && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 0);
        commands(1, "pocket @s give all 2");
        serverCheck(5, "/pocket give all: all the others", player -> !HandStairsStory.has(player).key() && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 0
                && PocketUtil.get(player).count(PocketItem.KITE) == 2);
        commands(1, "pocket @s give hall_key 3");
        serverCheck(5, "/pocket give hall_key: had, one of it", player -> HandStairsStory.has(player).key() && PocketUtil.get(player).count(PocketItem.HALL_KEY) == 1);
        commands(1, "pocket @s take all 99");
    }

    // ---------------------------------------------------------------- BLACK SPACE's doors

    private static boolean shown(net.minecraft.world.entity.player.Player player, BlockPos door) {
        return !BlackSpace.hiddenFor(player, door, WhiteSpaceObject.WHITE_DOOR);
    }

    private static BlockPos door(int i) {
        return i == BlackSpace.STAGE_DOOR ? BlackSpace.STAGE : i == BlackSpace.SNOWY_HILL_DOOR ? BlackSpace.SNOWY_HILL : BlackSpace.DOORS.get(i);
    }

    private static boolean useDoor(ServerPlayer player, int i) {
        BlackSpace.use(player, WhiteSpaceObject.WHITE_DOOR, door(i), player.level().getBlockState(door(i)));
        return BlackSpace.entering(player);
    }

    private static void sectionDoors(Minecraft mc) {
        // As it is before STRANGER: the doors gone through gone, SNOWY HILL's alone, none to the stage.
        serverCheck(1, "(in BLACK SPACE, all gone through, STRANGER not beaten)", player -> {
            state(player, true, false, false);
            player.setData(ModAttachments.BLACK_SPACE_PROGRESS, ALL_DONE);
            BlackSpace.send(player);
            BlackSpace.sync(player);
            return true;
        });
        serverCheck(30, "STRANGER to beat still: SNOWY HILL's door alone, none to the stage", player -> BlackSpace.isIn(player.level())
                && java.util.stream.IntStream.range(0, 18).noneMatch(i -> shown(player, door(i))) && shown(player, door(BlackSpace.SNOWY_HILL_DOOR))
                && !shown(player, door(BlackSpace.STAGE_DOOR)));
        // Beaten: all of them, and the stage's; without the KEY only that one opens.
        serverCheck(1, "beaten: every door there again, and one to the stage", player -> {
            state(player, true, true, false);
            return java.util.stream.IntStream.rangeClosed(0, BlackSpace.STAGE_DOOR).allMatch(i -> shown(player, door(i)));
        });
        until(40, "...for the client too", () -> java.util.stream.IntStream.rangeClosed(0, BlackSpace.STAGE_DOOR).allMatch(i -> shown(mc.player, door(i))));
        serverCheck(1, "...the others locked without the KEY", player -> !useDoor(player, 4));
        serverCheck(30, "(with the KEY)", player -> {
            state(player, true, true, true);
            return true;
        });
        step(20, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
        });
        commands(1, "tp @s 0.5 1 9.5 180 14");
        step(20, () -> screenshot("omoritest_hung_50_room.png"));
        commands(1, "tp @s 0.5 1 -12.5 0 14");
        step(15, () -> screenshot("omoritest_hung_50_room_back.png"));
        step(1, () -> cameraAt(new Vec3(0.5, 16, 14.5), new Vec3(0.5, 1, -1.5)));
        step(5, () -> screenshot("omoritest_hung_51_room_over.png"));
        step(1, () -> {
            cameraAt(null, null);
            mc.options.hideGui = false;
        });
        for (int i = 0; i < BlackSpace.STAGE_DOOR; i++) {
            int n = i;
            BlackSpaceSequence sequence = BlackSpaceSequence.ALL.get(i);
            serverCheck(1, "door " + i + " opens with the KEY", player -> useDoor(player, n));
            serverUntil(110, "...into its own: " + sequence.name() + " (map " + sequence.map() + ")", player -> map(player) == sequence.map());
            serverCheck(5, "...nothing of the way through it changed", player -> BlackSpace.progress(player).equals(ALL_DONE) && HandStairsStory.has(player).key());
            if (i == 1) {
                // One of them left as they are: by the RED HANDS, there at once.
                step(60, () -> {
                    mc.setScreen(null);
                    BlackSpaceClient.hush();
                });
                serverCheck(1, "(a segment never found the key of, before its RED HANDS)", player -> {
                    player.setData(ModAttachments.BLACK_SPACE_PROGRESS, new BlackSpaceProgress(true, false, 1, 0, 0, false));
                    BlackSpace.sync(player);
                    Vec3 hand = BlackSpace.tileCentre(sequence.map(), sequence.hands().get(0));
                    player.connection.teleport(hand.x, hand.y, hand.z + 5, 180, 20);
                    return true;
                });
                step(25, () -> screenshot("omoritest_hung_52_hands.png"));
                serverCheck(1, "(onto them)", player -> {
                    Vec3 hand = BlackSpace.tileCentre(sequence.map(), sequence.hands().get(0));
                    player.connection.teleport(hand.x, hand.y, hand.z, 180, 20);
                    return true;
                });
                serverUntil(30, "the RED HANDS there with the KEY, its own not found: back to the room", player -> BlackSpace.isIn(player.level()));
                serverCheck(1, "(all gone through)", player -> {
                    player.setData(ModAttachments.BLACK_SPACE_PROGRESS, ALL_DONE);
                    BlackSpace.sync(player);
                    return true;
                });
            } else if (i == 2) {
                // Dead there: nothing undone.
                serverCheck(30, "killed there: nothing of it undone", player -> {
                    com.omori.omorimod.battle.DefeatConfig.setForTests(600, "0", "0", 8);
                    player.invulnerableTime = 0;
                    player.kill();
                    return BlackSpace.progress(player).equals(ALL_DONE) && HandStairsStory.has(player).key();
                });
                serverUntil(300, "(in WHITE SPACE)", player -> WhiteSpace.isIn(player.level()) && !com.omori.omorimod.battle.OmoriDefeat.active(player));
                step(30, () -> {
                    if (mc.screen instanceof com.omori.omorimod.client.WhiteSpaceIntroScreen intro) intro.skip();
                });
                step(30, () -> com.omori.omorimod.battle.DefeatConfig.setForTests(20, "10%", "25%", 20));
                serverCheck(1, "(back to the room)", player -> {
                    BlackSpace.send(player);
                    return true;
                });
            } else {
                serverCheck(1, "(back to the room)", player -> {
                    BlackSpace.send(player);
                    return true;
                });
            }
            serverUntil(60, "(there)", player -> BlackSpace.isIn(player.level()));
            step(8, () -> {
                mc.setScreen(null);
                BlackSpaceClient.hush();
            });
        }
        // The stage's: used as a player does, from before it.
        commands(1, "tp @s " + (BlackSpace.STAGE.getX() + 0.5) + " 1 " + (BlackSpace.STAGE.getZ() + 3.5) + " 180 0");
        step(20, () -> {
            screenshot("omoritest_hung_53_stage_door.png");
            BlockPos at = BlackSpace.STAGE;
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.SOUTH, at, false));
        });
        step(25, () -> screenshot("omoritest_hung_54_stage_door_open.png"));
        serverUntil(90, "the new door: onto the RECITAL STAGE", player -> map(player) == Headspace.RECITAL_STAGE);
        step(6, () -> check("...closing behind them", BlackSpaceClient.closingDoors() > 0));
        serverCheck(40, "...on its boards, nobody there, its hall open before them", player -> player.onGround() && ChurchStranger.standing() == null
                && Math.abs(player.getY() - ChurchStranger.onStage(14.5, 5).y) < 0.01 && Math.abs(player.getYRot()) < 1);
        step(30, () -> screenshot("omoritest_hung_55_stage.png"));
        step(1, () -> mc.player.setYRot(180));
        step(10, () -> screenshot("omoritest_hung_56_stage_behind.png"));
        serverCheck(1, "...and the ways it has go on from there: the hall's own stairs", player -> HandStairs.open(player, com.omori.omorimod.stairs.HallGateBlock.Way.STAIRS)
                && HandStairs.open(player, com.omori.omorimod.stairs.HallGateBlock.Way.STAGE));
        serverCheck(1, "(out)", player -> {
            BlackSpace.leave(player);
            return true;
        });
        step(20, () -> { });
    }

    // ---------------------------------------------------------------- the LAPTOP

    private static void laptop(String what) {
        serverCheck(1, what, player -> {
            WhiteSpaceStory.use(player, WhiteSpaceObject.LAPTOP, WhiteSpace.ROOM.get(WhiteSpaceObject.LAPTOP).pos());
            return true;
        });
    }

    private static void toWhiteSpace() {
        serverCheck(1, "(to WHITE SPACE)", player -> {
            WhiteSpace.skipNextArrival(player);
            WhiteSpace.send(player);
            return true;
        });
        serverUntil(80, "(there)", player -> WhiteSpace.isIn(player.level()));
        step(30, () -> {
            if (Minecraft.getInstance().screen instanceof com.omori.omorimod.client.WhiteSpaceIntroScreen intro) intro.skip();
        });
        step(20, () -> Minecraft.getInstance().setScreen(null));
    }

    private static BlackSpaceEntryScreen entry() {
        return (BlackSpaceEntryScreen) Minecraft.getInstance().screen;
    }

    /** A click where the skip button goes (client/SkipButton: 30 x 20, 8 from the corner). */
    private static void clickSkip(Minecraft mc) {
        mc.screen.mouseClicked(mc.screen.width - 8 - 15, mc.screen.height - 8 - 10, 0);
    }

    /**
     * In WHITE SPACE again, its LAPTOP used: the way in with its skip button, clicked (as soon as it is there; or {@code late},
     * the picture already shown): in BLACK SPACE at once, black till there.
     */
    private static void skipped(Minecraft mc, String when, boolean late, java.util.function.Consumer<ServerPlayer> before) {
        long[] clicked = {0};
        toWhiteSpace();
        serverCheck(1, "(" + when + ")", player -> {
            before.accept(player);
            return true;
        });
        laptop("the LAPTOP " + when);
        until(20, "...its way in, with a skip button", () -> mc.screen instanceof BlackSpaceEntryScreen && entry().skippable());
        step(3, () -> {
            clickSkip(mc);
            check("...not before it is seen", mc.screen instanceof BlackSpaceEntryScreen);
        });
        step(late ? 110 : 40, () -> screenshot("omoritest_hung_64_laptop_skip_" + (late ? "late" : "soon") + ".png"));
        step(1, () -> {
            clicked[0] = net.minecraft.Util.getMillis();
            clickSkip(mc);
        });
        step(2, () -> screenshot("omoritest_hung_65_laptop_skipped_" + (late ? "late" : "soon") + ".png"));
        until(60, "...clicked: in BLACK SPACE at once", () -> BlackSpaceClient.inBlackSpace() && !(mc.screen instanceof BlackSpaceEntryScreen));
        step(1, () -> {
            long took = net.minecraft.Util.getMillis() - clicked[0];
            LOGGER.info("[OMORITEST] the way in skipped: there {} ms after the click (all of it: 8900 ms and the way there)", took);
            check("...not the nine seconds of it", took < 4000);
        });
        serverCheck(1, "...on OMORI's spot, facing up as ever", player -> BlackSpace.isIn(player.level())
                && Math.abs(net.minecraft.util.Mth.wrapDegrees(player.getYRot() - 180)) < 1);
        step(10, () -> screenshot("omoritest_hung_66_laptop_in.png"));
    }

    private static void sectionLaptop(Minecraft mc) {
        commands(1, "keys @s give w", "keys @s give e", "keys @s give l", "keys @s give c", "keys @s give o", "keys @s give m",
                "keys @s give t", "keys @s give b", "keys @s give a", "keys @s give k", "keys @s give s", "keys @s give p");
        serverCheck(1, "(STRANGER's fight never entered, nor BLACK SPACE)", player -> {
            BlackSpace.reset(player);
            state(player, false, false, false);
            return true;
        });
        toWhiteSpace();
        laptop("the LAPTOP used, STRANGER not met");
        until(20, "...not asked: straight on to BLACK SPACE", () -> mc.screen instanceof BlackSpaceEntryScreen);
        step(1, () -> check("...the first time: no skip button", !entry().skippable()));
        step(30, () -> {
            screenshot("omoritest_hung_63_laptop_first.png");
            clickSkip(mc);
            entry().skip();
        });
        step(20, () -> check("...and none to be clicked: it goes on", mc.screen instanceof BlackSpaceEntryScreen && WhiteSpaceClient.inWhiteSpace()));
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(its fight entered, not finished)", player -> {
            state(player, true, false, false);
            return ChurchStranger.unfinished(player);
        });
        laptop("the LAPTOP used, the fight entered and not finished");
        until(40, "...\"Do you want to face STRANGER?\"", () -> sceneLineIs(LAPTOP_ASKS));
        until(60, "...YES and NO", () -> scene() != null && scene().choices().size() == 2);
        step(5, () -> screenshot("omoritest_hung_60_asks.png"));
        step(1, () -> scene().choose(1));
        until(40, "NO: the way into BLACK SPACE as ever", () -> mc.screen instanceof BlackSpaceEntryScreen);
        step(1, () -> check("...not seen to its end yet: no skip button", !entry().skippable()));
        serverUntil(400, "...in BLACK SPACE's room", player -> BlackSpace.isIn(player.level()));
        // Seen once, to its end: from now on a button to skip it.
        skipped(mc, "used again, STRANGER to beat or not", true, player -> state(player, false, false, false));
        // One who was in BLACK SPACE before that was kept: no first time for them either. Started over: the first time again.
        serverCheck(1, "(BLACK SPACE gone through before it was kept)", player -> {
            player.setData(ModAttachments.LAPTOP_WAY_SEEN, false);
            player.setData(ModAttachments.BLACK_SPACE_PROGRESS, new BlackSpaceProgress(true, true, 1, 1 << 3, 1, false));
            return true;
        });
        skipped(mc, "in a world already played", false, player -> player.setData(ModAttachments.LAPTOP_WAY_SEEN, false));
        commands(1, "blackspace @s reset");
        toWhiteSpace();
        laptop("(started over, used)");
        until(40, "started over (/blackspace reset): the first time again", () -> mc.screen instanceof BlackSpaceEntryScreen && !entry().skippable());
        step(1, () -> mc.setScreen(null));
        serverCheck(1, "(its fight entered, not finished)", player -> {
            state(player, true, false, false);
            return ChurchStranger.unfinished(player);
        });
        toWhiteSpace();
        laptop("(used again)");
        until(60, "(asked)", () -> scene() != null && sceneLineIs(LAPTOP_ASKS) && scene().choices().size() == 2);
        step(2, () -> scene().cancel());
        until(40, "left without choosing: as NO", () -> mc.screen instanceof BlackSpaceEntryScreen);
        step(1, () -> mc.setScreen(null));
        toWhiteSpace();
        laptop("(used again)");
        until(60, "(asked)", () -> scene() != null && sceneLineIs(LAPTOP_ASKS) && scene().choices().size() == 2);
        step(2, () -> scene().choose(0));
        until(40, "YES: the screen breaks up", () -> mc.screen instanceof FaceStrangerScreen);
        step(5, () -> screenshot("omoritest_hung_61_yes.png"));
        serverUntil(120, "...onto the stage, STRANGER face to face with OMORI", player -> map(player) == Headspace.RECITAL_STAGE && ChurchStranger.standing() != null
                && ChurchStranger.standing().distanceTo(player) < 14);
        until(100, "...the screen's black gone", () -> mc.screen == null);
        step(40, () -> screenshot("omoritest_hung_62_faced.png"));
        serverCheck(1, "...its fight from its beginning", player -> {
            var stranger = ChurchStranger.standing();
            LOGGER.info("[OMORITEST] STRANGER there: HEART {} of {}, OMORI at {}", stranger.getHealth(), stranger.getMaxHealth(), player.position().subtract(ChurchStranger.onStage(0, 0)));
            return stranger.getHealth() == stranger.getMaxHealth() && ChurchStranger.unfinished(player);
        });
        // Beaten: never asked again.
        serverCheck(1, "(beaten)", player -> {
            state(player, true, true, false);
            return !ChurchStranger.unfinished(player);
        });
        toWhiteSpace();
        laptop("the LAPTOP used, STRANGER beaten");
        until(20, "...not asked any more", () -> mc.screen instanceof BlackSpaceEntryScreen);
        step(1, () -> mc.setScreen(null));
    }
}
