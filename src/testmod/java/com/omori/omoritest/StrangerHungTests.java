package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.blackspace.BlackSpaceProgress;
import com.omori.omorimod.blackspace.BlackSpaceSequence;
import com.omori.omorimod.client.BasilSomethingWall;
import com.omori.omorimod.client.BlackSpaceClient;
import com.omori.omorimod.client.BlackSpaceEntryScreen;
import com.omori.omorimod.client.FaceStrangerScreen;
import com.omori.omorimod.client.HeadspaceAnchorRenderer;
import com.omori.omorimod.client.OmoriMenuScreen;
import com.omori.omorimod.client.SceneScreen;
import com.omori.omorimod.client.stranger.HungStranger;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.ModItems;
import com.omori.omorimod.pocket.PocketItem;
import com.omori.omorimod.pocket.PocketUtil;
import com.omori.omorimod.stairs.HandStairs;
import com.omori.omorimod.stairs.HandStairsStory;
import com.omori.omorimod.stranger.StrangerFight;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceStory;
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
 * room with every door there and one more to the stage; WHITE SPACE's LAPTOP asking whether to face STRANGER.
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
        for (int i = 0; i < 6; i++) {
            double t = 1.35 + 0.22 * i;
            int n = i;
            step(1, () -> {
                HungStranger.holdForTests(t);
                cameraAt(church(21, 22.4, 34.6), church(21, 22.7, 29));
            });
            step(3, () -> screenshot("omoritest_hung_20_tug_" + n + ".png"));
        }
        step(1, () -> {
            HungStranger.holdForTests(null);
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
        step(1, () -> check("(the menu)", mc.screen instanceof OmoriMenuScreen));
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

    private static void sectionLaptop(Minecraft mc) {
        commands(1, "keys @s give w", "keys @s give e", "keys @s give l", "keys @s give c", "keys @s give o", "keys @s give m",
                "keys @s give t", "keys @s give b", "keys @s give a", "keys @s give k", "keys @s give s", "keys @s give p");
        serverCheck(1, "(STRANGER's fight never entered)", player -> {
            state(player, false, false, false);
            return true;
        });
        toWhiteSpace();
        laptop("the LAPTOP used, STRANGER not met");
        until(20, "...not asked: straight on to BLACK SPACE", () -> mc.screen instanceof BlackSpaceEntryScreen);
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
        serverUntil(400, "...in BLACK SPACE's room", player -> BlackSpace.isIn(player.level()));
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
