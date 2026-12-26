package com.omori.omoritest;

import com.omori.omorimod.client.BasilStageClient;
import com.omori.omorimod.client.HeadspaceWater;
import com.omori.omorimod.client.NowPlaying;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HeadspaceBlocks;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's section (OmoriTestMod) of the way to BASIL's house, the OLD SHOE's cave and the house as they change with
 * the letters of WELCOME TO BLACK SPACE found (headspace/BasilStage; the user, 2026-12-16): nothing under 40% of them, the
 * first change from there, the whole of it with all twelve.
 */
final class BasilStageTests {

    private static final List<String> RIGHT = List.of("W", "E", "L", "C", "O", "M", "T", "B", "A", "K", "S", "P");

    private BasilStageTests() {
    }

    /** The first so many of the word's letters found, and some wrong ones (they don't count). */
    private static void letters(int count, int stage) {
        serverCheck(1, count + " right letters of 12 given, and three wrong ones", player -> {
            List<String> letters = new java.util.ArrayList<>(RIGHT.subList(0, count));
            letters.addAll(List.of("Z", "X", "Q"));
            Hangman.set(player, new KeyData(letters, false));
            return true;
        });
        until(40, "...stage " + stage + ", on the server and as the client is told", () -> BasilStage.kept() == stage && BasilStage.seen() == stage);
    }

    /** The same places at each stage. */
    private static void views(int stage, boolean far) {
        String s = "omoritest_basil_s" + stage + "_";
        commands(20, "gamemode spectator", forestTp(97, 11.5F, 19, 2, 180, 8));
        step(far ? OmoriTestMod.seenAfter(97, 11, 19) + 210 : 100, () -> screenshot(s + "cave_south.png"));
        commands(1, forestTp(97, 11.5F, 26, 1, 180, 0));
        step(30, () -> screenshot(s + "cave_way_in.png"));
        commands(1, forestTp(97, 14.5F, 14.5F, 2, 150, 15));
        step(30, () -> screenshot(s + "cave_pond.png"));
        commands(1, forestTp(97, 11.5F, 13.5F, 1, 180, 5));
        step(30, () -> screenshot(s + "cave_door.png"));
        commands(1, forestTp(97, 12, 21, 9, 180, 45));
        step(30, () -> screenshot(s + "cave_above.png"));
        commands(1, forestTp(98, 10.5F, 12.7F, 1, 180, 0));
        step(60, () -> screenshot(s + "house_from_the_mat.png"));
        commands(1, forestTp(98, 10.5F, 10.5F, 1, 180, 2));
        step(30, () -> screenshot(s + "house_north.png"));
        commands(1, forestTp(98, 11.75F, 11.25F, 1, -145, 12));
        step(30, () -> screenshot(s + "house_east.png"));
        commands(1, forestTp(98, 10.5F, 8.5F, 1, 0, 8));
        step(30, () -> screenshot(s + "house_south.png"));
        commands(20, forestTp(96, 11, 27.5F, 2, 180, 8));
        step(far ? OmoriTestMod.seenAfter(96, 11, 18) + 210 : 60, () -> screenshot(s + "path_picnic.png"));
        commands(1, forestTp(96, 12.5F, 37, 1, 0, 0));
        step(60, () -> screenshot(s + "path_middle.png"));
        commands(1, forestTp(96, 12.5F, 55, 1, 0, 0));
        step(60, () -> screenshot(s + "path_mound.png"));
        commands(1, forestTp(96, 11.5F, 28, 14, 0, 30));
        step(60, () -> screenshot(s + "path_above.png"));
    }

    static void sectionsBasilStages(Minecraft mc) {
        section("basil_stages");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);

        // Four of twelve, a third: as ever.
        letters(4, 0);
        until(5, "under 40%: the maps themselves", () -> BasilStage.seen(96) == Headspace.map(96) && BasilStage.seen(97) == Headspace.map(97)
                && BasilStage.seen(98) == Headspace.map(98));
        views(0, true);
        serverCheck(1, "the path's picnic there", player -> player.level().getBlockState(picnic()).is(HeadspaceBlocks.PICNIC.get()));

        // Five, 42%: the first change, standing in the house.
        commands(1, forestTp(98, 10.5F, 10.5F, 1, 180, 2));
        letters(5, 1);
        step(5, () -> screenshot("omoritest_basil_s1_changing.png"));
        until(5, "42%: the clearing and the house of OMORI's maps 357 and 431, the path's first bare trees", () -> BasilStage.seen(96).key.equals("96_s1")
                && BasilStage.seen(97).key.equals("97_s1") && BasilStage.seen(98).key.equals("98_s1"));
        views(1, false);
        step(1, () -> check("the stove's embers alive", HeadspaceWater.showingForTests("98_s1", 0) != null));
        step(1, () -> check("no black hands yet", !BasilStageClient.handsOut()));

        // Eleven: still the first change.
        letters(11, 1);

        // All twelve, standing in the middle of the house: the whole change, the floor gone under it.
        commands(1, "gamemode survival", forestTp(98, 10.5F, 8.5F, 1, 180, 0));
        step(40, () -> {
        });
        letters(12, 2);
        until(40, "all twelve: taken from where the floor is gone to the house's door", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 98
                && mc.player.getZ() > HsWorld.placement(98).blockZ(0) + 23);
        step(40, () -> screenshot("omoritest_basil_s2_at_the_door.png"));
        until(60, "BASIL's theme slowed, its name in the corner (By Your Side.)", () -> "music.theme_basil_slow".equals(AbyssTests.musicNow(mc)));
        // Walked north over the edge: stopped at it (an unseen wall), never down it.
        step(1, () -> mc.options.keyUp.setDown(true));
        step(60, () -> {
            mc.options.keyUp.setDown(false);
            HsWorld.Placement at = HsWorld.placement(98);
            LOGGER.info("[OMORITEST] basil: walked north to tile {}, {}, y {}", (mc.player.getX() - at.blockX(0)) / 2, (mc.player.getZ() - at.blockZ(0)) / 2, mc.player.getY());
            check("walking north: stopped where the floor ends, on it", mc.player.getZ() > at.blockZ(0) + 18 && Math.abs(mc.player.getY() - at.y() - 1) < 0.01);
            screenshot("omoritest_basil_s2_at_the_edge.png");
        });
        // At the edge it asks whether to jump (headspace/BasilHole; its own section: BasilHoleTests): no.
        until(300, "...and asked whether to jump", () -> sceneLineIs("headspace.omori.story.basil_hole.ask") && scene().choices().size() == 2);
        step(1, () -> scene().choose(1));
        until(200, "NO: back from the edge", () -> mc.screen == null);
        views(2, false);
        serverCheck(1, "the path's picnic gone, nothing where its basket and its food stood", player -> !player.level().getBlockState(picnic()).is(HeadspaceBlocks.PICNIC.get())
                && player.level().getBlockState(picnic()).isAir() && player.level().getBlockState(picnic().offset(-5, 0, -4)).isAir());
        until(5, "...no picnic to eat there for anyone", () -> !Headspace.picnicOpen(mc.getSingleplayerServer().getPlayerList().getPlayers().get(0), 96));
        until(60, "the path's music (OMORI's map 497)", () -> "music.fat_cemetary".equals(AbyssTests.musicNow(mc)));
        commands(1, forestTp(97, 9.5F, 16.6F, 1, -170, 0));
        until(100, "the black hands out of the cave's water; BASIL's theme there", () -> BasilStageClient.handsOut() && "music.theme_basil".equals(AbyssTests.musicNow(mc)));
        until(60, "...its name in the corner", () -> "By Your Side.".equals(NowPlaying.shownForTests()));
        step(60, () -> screenshot("omoritest_basil_s2_hands_near.png"));
        step(8, () -> screenshot("omoritest_basil_s2_hands_near_later.png"));
        commands(1, forestTp(97, 12.5F, 16, 1, -135, 5));
        step(30, () -> screenshot("omoritest_basil_s2_hands_east.png"));
        commands(1, forestTp(97, 10, 8, 2, 60, 15));
        step(30, () -> screenshot("omoritest_basil_s2_hands_west.png"));
        step(1, () -> check("the red water moving", HeadspaceWater.showingForTests("97_s2", 0) != null));

        // Walked: in by the mound's way, round to the shoe's door and into the house, as ever.
        commands(1, "gamemode survival", forestTp(97, 12.5F, 17.5F, 1, 180, 5));
        step(30, () -> mc.options.keyUp.setDown(true));
        until(200, "walking over the bridge", () -> mc.player.getZ() < HsWorld.placement(97).blockZ(0) + 28);
        step(1, () -> mc.options.keyUp.setDown(false));
        commands(1, forestTp(97, 11.5F, 13.5F, 1, 180, 5));
        step(20, () -> mc.options.keyUp.setDown(true));
        until(200, "...and into the shoe's door: BASIL's house", () -> Headspace.mapAt(mc.player.getX(), mc.player.getZ()) == 98);
        step(1, () -> mc.options.keyUp.setDown(false));
        step(60, () -> screenshot("omoritest_basil_s2_arrival.png"));

        // Back to none: as ever again (its furniture solid again, its floor walked on).
        letters(0, 0);
        serverCheck(5, "the picnic back", player -> player.level().getBlockState(picnic()).is(HeadspaceBlocks.PICNIC.get()));
        commands(1, forestTp(98, 10.5F, 12.3F, 1, 180, 0));
        step(30, () -> mc.options.keyUp.setDown(true));
        until(100, "walking north over the floor that was gone", () -> mc.player.getZ() < HsWorld.placement(98).blockZ(0) + 17);
        step(1, () -> mc.options.keyUp.setDown(false));
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
    }

    /** How grey the sky is drawn for the player at places of the path and the cave (DrySky). */
    private static void sky(int stage, String name, int map, float tx, float ty, float yaw, float from, float to) {
        commands(1, forestTp(map, tx, ty, map == 97 ? 2 : 3, yaw, -25));
        step(60, () -> {
            float a = com.omori.omorimod.client.DrySky.shownForTests();
            check("the sky's grey at stage " + stage + ", " + name + ": " + a + " (" + from + " to " + to + ")", a >= from && a <= to);
            screenshot("omoritest_basil_sky_s" + stage + "_" + name + ".png");
        });
    }

    /** The sky greyer the further in and the later the stage, for OMORI only (the user, 2026-12-16). */
    static void sectionsDrySky(Minecraft mc) {
        section("dry_sky");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(96, 11, 20, 2, 0, 0));
        step(OmoriTestMod.seenAfter(96, 11, 20) + 210, () -> {
        });
        float[] most = {0, 0.5F, 1};
        for (int stage = 0; stage < 3; stage++) {
            letters(new int[]{4, 5, 12}[stage], stage);
            float m = most[stage];
            sky(stage, "1_before", 96, 11, 4, 0, 0, 0);
            sky(stage, "2_begins", 96, 11, 18, 0, m * 0.19F, m * 0.23F);
            sky(stage, "3_middle", 96, 11.5F, 34, 0, m * 0.52F, m * 0.57F);
            sky(stage, "4_mound", 96, 12, 55, 0, m * 0.91F, m * 0.93F);
            sky(stage, "5_cave", 97, 11.5F, 18, 180, m * 0.96F, m * 0.99F);
        }
        // Seen by one who is not OMORI (the class taken off).
        commands(1, "class @s none");
        step(60, () -> check("not OMORI: the sky as ever", com.omori.omorimod.client.DrySky.shownForTests() < 0.01F));
        commands(1, "class @s omori");
        letters(0, 0);
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
    }

    /** The path at the first change: a very few trees bare on the way and round the mound, the rest as ever (the user, 2026-12-16). */
    static void sectionsPathFirst(Minecraft mc) {
        section("path_first");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        letters(5, 1);
        until(5, "the path's look at the first change, its song the forest's", () -> BasilStage.seen(96).key.equals("96_s1")
                && BasilStage.seen(96).bgm.equals(Headspace.map(96).bgm));
        step(1, () -> {
            int bare = 0, all = BasilStage.seen(96).things.size();
            for (int i = 0; i < all; i++) {
                bare += BasilStage.seen(96).things.get(i).h() != Headspace.map(96).things.get(i).h() || BasilStage.seen(96).things.get(i).w() != Headspace.map(96).things.get(i).w() ? 1 : 0;
            }
            check("a very few of its things other than ever: " + bare + " of " + all, all == Headspace.map(96).things.size() && bare >= 30 && bare <= 60);
        });
        String s = "omoritest_basil_first_";
        commands(20, forestTp(96, 11, 5, 1, 0, 0));
        step(OmoriTestMod.seenAfter(96, 11, 5) + 210, () -> screenshot(s + "1_start.png"));
        float[][] at = {{11, 27.5F, 1, 180, 5}, {11.5F, 33, 1, 0, 0}, {12.5F, 39, 1, 0, 0}, {12, 47, 1, 0, 0}, {12.5F, 55, 1, 0, 0}, {11.5F, 59.5F, 2, 120, 0}, {12, 59.5F, 2, -120, 0},
                {10.5F, 70, 2, 180, 0}, {10.5F, 68.5F, 2, 45, 0}, {10.5F, 68.5F, 2, -45, 0}, {12, 48, 16, 0, 35}, {11, 78, 18, 180, 35}};
        for (int i = 0; i < at.length; i++) {
            float[] p = at[i];
            int n = i + 2;
            commands(1, forestTp(96, p[0], p[1], (int) p[2], (int) p[3], (int) p[4]));
            step(60, () -> screenshot(s + n + ".png"));
        }
        serverCheck(1, "the picnic there", player -> player.level().getBlockState(picnic()).is(HeadspaceBlocks.PICNIC.get()));
        letters(0, 0);
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
    }

    /** Where the path's picnic's food is used (Headspace.PICNICS: map 96, tile 12, 25). */
    private static BlockPos picnic() {
        HsWorld.Placement at = HsWorld.placement(96);
        return new BlockPos(at.blockX(12) + 1, at.y() + 1 + 2 * Headspace.map(96).level(12, 25), at.blockZ(25) + 1);
    }
}
