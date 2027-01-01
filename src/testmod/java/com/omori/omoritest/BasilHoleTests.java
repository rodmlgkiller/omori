package com.omori.omoritest;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.BasilHoleScenes;
import com.omori.omorimod.client.BasilKeyCounter;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.client.SomethingStalkerClient;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.headspace.BasilHole;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.client.OmoriMessageBox;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.headspace.MariEntity;
import com.omori.omorimod.headspace.MariStory;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.Stranger;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.whitespace.WhiteSpace;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceProgress;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of the hole in BASIL's house once every KEY is found (headspace/BasilHole: its
 * edge's question, NO and YES, the fall, SOMETHING's fear near it) and of the skip button at WHITE SPACE's white door
 * (the user, 2026-12-26).
 */
final class BasilHoleTests {

    private static final List<String> ALL = List.of("W", "E", "L", "C", "O", "M", "T", "B", "A", "K", "S", "P");
    private static final String ASK = "headspace.omori.story.basil_hole.ask";

    private BasilHoleTests() {
    }

    private static BasilHoleScenes hole() {
        return Minecraft.getInstance().screen instanceof BasilHoleScenes screen ? screen : null;
    }

    /** South of the hole's south edge (map tile z 10, its middle of x), looking north and down a little. */
    private static String south(float tz) {
        return forestTp(98, 10.5F, tz, 1, 180, 25);
    }

    static void sectionsBasilHole(Minecraft mc) {
        section("basil_hole");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        serverCheck(1, "every KEY, STRANGER gone", player -> {
            Hangman.set(player, new KeyData(new ArrayList<>(ALL), false));
            Stranger.setForTests(player, Stranger.AFTER);
            return true;
        });
        until(40, "...the house at its last stage", () -> BasilStage.kept() == 2 && BasilStage.seen() == 2);
        commands(1, south(11.9F));
        step(OmoriTestMod.seenAfter(98, 10, 11) + 60, () -> {
            float fear = SomethingStalkerClient.fearForTests();
            double d = BasilHole.distance(mc.player.getX(), mc.player.getZ());
            check("some way off the hole (" + d + " blocks): a little fear, " + fear, fear > 0.05F && fear < 0.6F);
            check("the count of KEYS floating: " + BasilKeyCounter.shownForTests(), "12/12".equals(BasilKeyCounter.shownForTests()));
            screenshot("omoritest_hole_from_the_mat.png");
        });
        commands(1, "gamemode survival", south(10.9F));
        step(60, () -> {
            check("nearer, more: " + SomethingStalkerClient.fearForTests(), SomethingStalkerClient.fearForTests() > 0.3F);
            check("...and no question yet", scene() == null);
            screenshot("omoritest_hole_near.png");
        });
        // Walking to the edge.
        step(1, () -> mc.options.keyUp.setDown(true));
        until(100, "at the edge: the hole's scene", () -> hole() != null);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(16, () -> {
            check("the camera OMORI's eyes going over the edge", ForestStoryClient.cinematicForTests());
            screenshot("omoritest_hole_looking_0.png");
        });
        until(200, "\"It's a long way down...\"", () -> sceneLineIs(ASK));
        step(30, () -> screenshot("omoritest_hole_asking_pause.png"));
        until(200, "...Do you want to jump? YES / NO", () -> sceneLineIs(ASK) && scene().choices().size() == 2
                && scene().typedForTests() >= scene().line().getString().length());
        step(5, () -> {
            check("near the edge, very afraid: " + SomethingStalkerClient.fearForTests(), SomethingStalkerClient.fearForTests() > 0.6F);
            screenshot("omoritest_hole_asked.png");
        });
        Vec3[] edge = {Vec3.ZERO};
        step(1, () -> {
            edge[0] = mc.player.position();
            scene().choose(1);
        });
        until(200, "NO: the scene over", () -> scene() == null);
        step(30, () -> {
            double back = mc.player.position().distanceTo(edge[0]);
            check("NO: a step back, " + back + " blocks, from the hole " + BasilHole.distance(mc.player.getX(), mc.player.getZ()),
                    back > 0.8 && BasilHole.distance(mc.player.getX(), mc.player.getZ()) > BasilHole.distance(edge[0].x, edge[0].z) + 0.8
                            && !ForestStoryClient.cinematicForTests());
            screenshot("omoritest_hole_stepped_back.png");
        });
        step(60, () -> check("...and it is not asked again where it stands", scene() == null));
        // Away, and back.
        commands(30, south(11.9F));
        commands(10, south(10.9F));
        step(1, () -> mc.options.keyUp.setDown(true));
        until(100, "back to the edge: asked again", () -> hole() != null);
        step(1, () -> mc.options.keyUp.setDown(false));
        until(300, "the question typed", () -> sceneLineIs(ASK) && scene().choices().size() == 2
                && scene().typedForTests() >= scene().line().getString().length());
        // At OMORI's speed, to see the fall.
        step(1, () -> {
            com.omori.omorimod.client.SceneScreen.speed = 1;
            scene().choose(0);
        });
        step(20, () -> screenshot("omoritest_hole_going_dark.png"));
        until(200, "YES: falling", () -> hole() != null && hole().fallingForTests() >= 0);
        // The fall at OMORI's own times: the dark, OMORI showing, its four sides, going down, the splash.
        for (int at : new int[]{200, 388, 414, 438, 462, 486, 900, 1150}) {
            until(700, "frame " + at + " of the fall", () -> hole() != null && hole().fallingForTests() >= at);
            step(1, () -> screenshot("omoritest_hole_falling_" + at + ".png"));
        }
        step(1, () -> check("the hum and the tune, no splash yet: " + hole().heardForTests(), hole().heardForTests().equals(java.util.List.of("hum", "tune"))));
        step(1, () -> check("no music under the fall", ((com.omori.omorimod.mixin.client.MusicManagerAccessor) mc.getMusicManager()).omori$currentMusic() == null));
        until(200, "the splash", () -> hole() != null && hole().heardForTests().contains("splash"));
        serverCheck(1, "still in the house as it falls", player -> Headspace.isIn(player.level()));
        until(700, "fallen: BLACK SPACE", () -> mc.level != null && BlackSpace.isIn(mc.level));
        step(5, () -> com.omori.omorimod.client.SceneScreen.speed = 10);
        step(100, () -> {
            check("...and nothing left of the scene", mc.screen == null && !ForestStoryClient.cinematicForTests());
            check("no more fear of the hole: " + SomethingStalkerClient.fearForTests(), SomethingStalkerClient.fearForTests() < 0.05F);
            screenshot("omoritest_hole_black_space.png");
        });
        serverCheck(1, "(the KEYS put away)", player -> {
            Hangman.set(player, new KeyData(new ArrayList<>(), false));
            return true;
        });

        // "Mari?" does not go into BASIL's house: back to the picnic to wait, without a word.
        section("mari_house");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        serverCheck(1, "STRANGER gone", player -> {
            Stranger.setForTests(player, Stranger.AFTER);
            return true;
        });
        for (boolean walking : new boolean[]{true, false}) {
            String how = walking ? "walking in by the door" : "taken there all at once";
            commands(20, "gamemode survival", forestTp(97, 11.5F, 13.5F, 1, 180, 5));
            step(OmoriTestMod.seenAfter(97, 11, 13) + 20, () -> OmoriMessageBox.show(Component.literal("-")));
            serverCheck(1, "\"Mari?\" following it in the cave", player -> MariStory.summonFor(player) != null);
            step(20, () -> {
            });
            if (walking) {
                step(1, () -> mc.options.keyUp.setDown(true));
                until(200, "into the house", () -> Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == 98);
                step(1, () -> mc.options.keyUp.setDown(false));
            } else {
                commands(1, forestTp(98, 10.5F, 11.9F, 1, 180, 5));
            }
            step(60, () -> {
                Component said = OmoriMessageBox.currentText();
                check(how + ": not a word of it (" + (said == null ? "nothing" : said.getString()) + ")", !lineIs("headspace.omori.mari.waits"));
                screenshot("omoritest_mari_house_" + (walking ? "walked" : "taken") + ".png");
            });
            serverCheck(1, how + ": no \"Mari?\" in the house", player -> player.level().getEntitiesOfClass(MariEntity.class,
                    player.getBoundingBox().inflate(24), m -> true).isEmpty());
            Vec3 picnic = MariStory.picnic();
            commands(1, "gamemode spectator", String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 30",
                    picnic.x, picnic.y + 3, picnic.z - 3));
            step(160, () -> screenshot("omoritest_mari_house_picnic_" + (walking ? "walked" : "taken") + ".png"));
            serverCheck(1, how + ": at her picnic, waiting for it", player -> {
                MariEntity mari = MariStory.find(player.server);
                return mari != null && mari.owner() == null && player.getUUID().equals(mari.waitingFor())
                        && mari.position().distanceTo(picnic) < 6;
            });
        }
        serverCheck(1, "(\"Mari?\" put away)", player -> {
            MariStory.reset(player);
            return true;
        });
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");

        // "Mari?" left behind where nothing is loaded, then OMORI to BLACK SPACE: she is not there (the user saw her).
        section("mari_black_space");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(96, 11, 71, 4, 180, 32));
        serverCheck(20, "\"Mari?\" following it on the path", player -> MariStory.summonFor(player) != null);
        commands(1, "tp @s ~20000 ~ ~20000");
        step(200, () -> {
        });
        serverCheck(1, "(left behind: not to be found)", player -> MariStory.find(player.server) == null);
        serverCheck(1, "(to BLACK SPACE, a player again)", player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            BlackSpace.send(player);
            return true;
        });
        until(400, "in BLACK SPACE", () -> mc.level != null && BlackSpace.isIn(mc.level));
        step(100, () -> screenshot("omoritest_mari_not_in_black_space.png"));
        serverCheck(1, "no \"Mari?\" in BLACK SPACE", player -> player.serverLevel().getEntities(ModEntities.MARI.get(), m -> true).isEmpty());
        serverCheck(1, "...not even summoned there", player -> MariStory.summonFor(player) == null
                && player.serverLevel().getEntities(ModEntities.MARI.get(), m -> true).isEmpty());
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");

        // The path before the mound going on under its hill, at each of the path's looks (screenshots only).
        section("basil_path");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all",
                "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        for (int count : new int[]{0, 5, 12}) {
            int stage = count == 0 ? 0 : count == 5 ? 1 : 2;
            serverCheck(1, count + " KEYS", player -> {
                Hangman.set(player, new KeyData(new ArrayList<>(ALL.subList(0, count)), false));
                return true;
            });
            until(40, "...stage " + stage, () -> BasilStage.seen() == stage);
            commands(1, forestTp(96, 15.6F, 67.4F, 2, 90, 38));
            step(OmoriTestMod.seenAfter(96, 15, 67) + 30, () -> screenshot("omoritest_path_east_" + stage + ".png"));
            commands(1, forestTp(96, 6.4F, 67.4F, 2, -90, 38));
            step(30, () -> screenshot("omoritest_path_west_" + stage + ".png"));
            commands(1, forestTp(96, 11, 71, 4, 180, 32));
            step(30, () -> screenshot("omoritest_path_south_" + stage + ".png"));
        }
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");

        section("white_door_skip");
        // (Come in as one does, so that the way home is known; its scenes quick: whatever sections ran before.)
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode creative",
                "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0", "whitespace @s");
        step(20, () -> com.omori.omorimod.client.SceneScreen.speed = 10);
        commands(20, "execute in omori:white_space run tp @s -3.5 1 -3.5 180 15");
        WhiteSpaceProgress[] was = {null};
        serverCheck(1, "with the knife, never out by the door (nothing from beyond it)", player -> {
            WhiteSpaceProgress p = player.getData(ModAttachments.WHITE_SPACE_PROGRESS);
            was[0] = p;
            player.setData(ModAttachments.WHITE_SPACE_PROGRESS, new WhiteSpaceProgress(true, p.looked(), true, true, p.meows(), false));
            player.setData(ModAttachments.KEYHOLE_SEEN, false);
            Stranger.reset(player);
            Hangman.set(player, new KeyData(new ArrayList<>(), false));
            return WhiteSpace.isIn(player.level());
        });
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        step(30, () -> check("first time out: no skip button", scene() != null && !scene().skippableNow()));
        step(1, () -> scene().cancel());
        step(10, () -> scene().confirm());
        until(100, "...the door left alone", () -> mc.screen == null);
        serverCheck(1, "gone out by the door once", player -> {
            player.setData(ModAttachments.WHITE_SPACE_PROGRESS, player.getData(ModAttachments.WHITE_SPACE_PROGRESS).withLeftByDoor());
            return true;
        });
        useInWhiteSpace(WhiteSpaceObject.WHITE_DOOR);
        step(60, () -> {
            check("from then on: a skip button", scene() != null && scene().skippableNow());
            screenshot("omoritest_white_door_skip.png");
        });
        step(1, () -> scene().skip());
        serverCheck(10, "skipped: in NEIGHBOR'S ROOM at once, the way home kept", player -> NeighborsRoom.isIn(player.level())
                && player.position().distanceTo(NeighborsRoom.ARRIVAL) < 0.1 && player.getData(ModAttachments.WHITE_SPACE_RETURN).known()
                && player.getData(ModAttachments.WHITE_SPACE_PROGRESS).leftByDoor());
        step(10, () -> check("...and the scene gone", mc.screen == null));
        serverCheck(1, "(as it was)", player -> {
            player.setData(ModAttachments.WHITE_SPACE_PROGRESS, was[0]);
            return true;
        });
        step(1, () -> com.omori.omorimod.client.SceneScreen.speed = 1);
        commands(1, "gamerule sendCommandFeedback true");
    }
}
