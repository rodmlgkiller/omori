package com.omori.omoritest;

import com.omori.omorimod.client.DrySky;
import com.omori.omorimod.client.ForestStoryClient;
import com.omori.omorimod.client.StrangerClient;
import com.omori.omorimod.hangman.Hangman;
import com.omori.omorimod.hangman.KeyData;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.Stranger;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod) of STRANGER in BASIL's house the first time in (headspace/Stranger; the user,
 * 2026-12-20) and of the sky greying smoothly on the way there (client/DrySky, client/SkyBox.face: "un pequeño salto").
 */
final class StrangerTests {

    private static final List<String> RIGHT = List.of("W", "E", "L", "C", "O", "M", "T", "B", "A", "K", "S", "P");
    private static final String STORY = "headspace.omori.story.stranger.", LINE = STORY + "0";
    /** His lines (the user's, 2026-12-20). */
    private static final int LINES = 19;

    private StrangerTests() {
    }

    private static void letters(int count, int stage) {
        serverCheck(1, count + " right letters of 12", player -> {
            Hangman.set(player, new KeyData(new ArrayList<>(RIGHT.subList(0, count)), false));
            return true;
        });
        until(40, "...stage " + stage, () -> BasilStage.kept() == stage && BasilStage.seen() == stage);
    }

    private static void walkInto(Minecraft mc, int map) {
        step(10, () -> mc.options.keyUp.setDown(true));
        until(200, "walking into map " + map, () -> Headspace.mapAt(mc.player.getX(), mc.player.getY(), mc.player.getZ()) == map);
        step(1, () -> mc.options.keyUp.setDown(false));
    }

    static void sectionsStranger(Minecraft mc) {
        section("stranger");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        letters(0, 0);
        serverCheck(1, "STRANGER not met yet", player -> {
            Stranger.reset(player);
            return true;
        });
        until(20, "...as the client is told", () -> StrangerClient.stateForTests() == Stranger.UNMET);

        // Seen from round about (a spectator: no scene): his back from the door, his sides, his front.
        int[][] sides = {{0, 3}, {1, 1}, {2, 2}, {3, 0}};
        float[][] where = {{10.5F, 11.2F, 180}, {7.6F, 8.5F, -90}, {13.4F, 8.5F, 90}, {10.5F, 6.6F, 0}};
        String[] names = {"south", "west", "east", "north"};
        commands(20, forestTp(98, 10.5F, 11.2F, 1, 180, 4));
        step(OmoriTestMod.seenAfter(98, 10, 11) + 40, () -> {
        });
        for (int[] s : sides) {
            float[] w = where[s[0]];
            commands(1, forestTp(98, w[0], w[1], 1, w[2], 6));
            step(30, () -> {
                check("STRANGER from the " + names[s[0]] + ": drawing " + StrangerClient.rowForTests() + " (" + s[1] + ")", StrangerClient.rowForTests() == s[1]);
                screenshot("omoritest_stranger_from_" + names[s[0]] + ".png");
            });
        }
        step(1, () -> check("no music in the house, the first time", StrangerClient.silent()));

        // Come in as a player does: his scene.
        commands(20, forestTp(97, 11.5F, 13.5F, 1, 180, 5), "gamemode survival");
        step(OmoriTestMod.seenAfter(97, 11, 13) + 40, () -> check("in the cave, music as ever", !StrangerClient.silent()));
        walkInto(mc, 98);
        until(120, "his scene begins", () -> StrangerClient.inSceneForTests() && scene() != null);
        step(1, () -> check("no music while it plays", StrangerClient.silent()));
        int[] order = new int[8];
        int[] seen = {0};
        long[] first = {0};
        int[] turn = {0}, had = {0};
        // (Looked at until its line begins, however long the pictures take: the line timed from its first letters on.)
        until(400, "his line", () -> {
            first[0] = System.currentTimeMillis();
            had[0] = sceneLineIs(LINE) ? scene().typedForTests() : 0;
            if (had[0] >= 1) return true;
            int row = StrangerClient.rowForTests();
            if (seen[0] == 0 || order[seen[0] - 1] != row) {
                if (seen[0] < order.length) order[seen[0]++] = row;
            }
            if (turn[0]++ % 9 == 0) screenshot("omoritest_stranger_scene_" + turn[0] / 9 + ".png");
            return false;
        });
        // "Why..." slower (6 frames a letter): letters for the time gone, OMORI's 60 frames a second.
        step(5, () -> {
            float frames = (System.currentTimeMillis() - first[0]) * 60 / 1000F;
            int typed = scene().typedForTests();
            check("line 0 said slowly: from " + had[0] + " to " + typed + " letters in " + Math.round(frames) + " frames",
                    typed > had[0] && typed - had[0] <= 1 + frames / 6);
        });
        step(15, () -> {
            check("he turned from his back to his left to his front: " + java.util.Arrays.toString(java.util.Arrays.copyOf(order, seen[0])),
                    seen[0] >= 3 && order[0] == 3 && java.util.Arrays.stream(order, 0, seen[0]).anyMatch(r -> r == 1) && StrangerClient.rowForTests() == 0);
            check("the camera his own", ForestStoryClient.cinematicForTests());
            screenshot("omoritest_stranger_speaks.png");
        });
        // His face, his font (OMORI_GAME), here and in BLACK SPACE.
        step(1, () -> check("his face and his font", com.omori.omorimod.client.MariFaces.other(scene().line()) != null
                && com.omori.omorimod.client.MariFaces.stranger(scene().line())
                && com.omori.omorimod.client.MariFaces.stranger(Component.translatable("blackspace.omori.bs_basils_shadow.message_0"))
                && !com.omori.omorimod.client.MariFaces.stranger(Component.translatable("headspace.omori.story.meet.0"))));
        commands(1, "emotion @s happy");
        for (int i = 0; i < LINES; i++) {
            String key = STORY + i;
            int n = i;
            long[] began = {0};
            until(200, "line " + i, () -> {
                began[0] = System.currentTimeMillis();
                return sceneLineIs(key) && scene().typedForTests() >= 1;
            });
            if (i == 13) {
                // "..." slower still (20 frames a letter, as HECTOR's).
                float pace = 20;
                step(10, () -> {
                    float frames = (System.currentTimeMillis() - began[0]) * 60 / 1000F;
                    int typed = scene().typedForTests();
                    check("line " + n + " said slowly: " + typed + " letters in " + Math.round(frames) + " frames", typed <= 2 + frames / pace
                            && typed < 1 + frames);
                });
            }
            if (i == 12) {
                // Slower and slower at its end: longer than at OMORI's speed (a letter a frame), half as long again at least.
                int[] letters = {0};
                until(600, "line 12 typed out", () -> {
                    letters[0] = scene().line().getString().length();
                    return scene().typedForTests() >= letters[0];
                });
                step(1, () -> {
                    float frames = (System.currentTimeMillis() - began[0]) * 60 / 1000F;
                    check("line 12 slower and slower: " + Math.round(frames) + " frames for " + letters[0] + " letters", frames > letters[0] * 1.5F);
                });
            }
            if (i == 14) {
                serverCheck(10, "OMORI FURIOUS as he says it", player -> com.omori.omorimod.emotion.EmotionUtil.get(player)
                        == com.omori.omorimod.emotion.Emotion.FURIOUS);
            }
            if (i == 0 || i == 6 || i == 12 || i == 14 || i == 18) {
                step(i == 12 ? 1 : 30, () -> screenshot("omoritest_stranger_line_" + n + ".png"));
            }
            advance(key);
        }
        for (int i = 0; i < 8; i++) {
            int n = i;
            step(10, () -> screenshot("omoritest_stranger_goes_" + n + ".png"));
        }
        until(400, "the dark, then the count of KEYS", () -> com.omori.omorimod.client.BasilKeyCounter.shownForTests() != null);
        for (int i = 0; i < 4; i++) {
            int n = i;
            step(i == 0 ? 1 : 3, () -> screenshot("omoritest_stranger_count_" + n + ".png"));
        }
        step(20, () -> {
            check("the count of KEYS: " + com.omori.omorimod.client.BasilKeyCounter.shownForTests(),
                    "0/12".equals(com.omori.omorimod.client.BasilKeyCounter.shownForTests()));
            screenshot("omoritest_stranger_count.png");
        });
        // Then her phone: TV GIRL calls; her sign over her TV from then on.
        String call = "headspace.omori.story.tv_girl.vuln_call.0";
        until(300, "the phone, and TV GIRL: \"Hey, come back here...\"", () -> sceneLineIs(call) && TvGirlTests.tvGirlSays());
        step(60, () -> screenshot("omoritest_stranger_call.png"));
        advance(call);
        until(300, "his scene over", () -> scene() == null && !StrangerClient.inSceneForTests());
        serverCheck(1, "TV GIRL waits for that player", Stranger::tvGirlWaits);
        until(20, "...her sign up", com.omori.omorimod.client.TvGirlQuest::shown);
        step(5, () -> {
            check("gone, the camera OMORI's again", StrangerClient.rowForTests() == -1 && !ForestStoryClient.cinematicForTests());
            check("still no music, still the first time in", StrangerClient.silent());
            screenshot("omoritest_stranger_after_scene.png");
        });
        serverCheck(5, "met (still in the house)", player -> Stranger.state(player) == Stranger.MET);
        commands(1, "emotion @s happy");

        // Out, and in again: the house as ever.
        commands(1, forestTp(98, 10.5F, 12.3F, 1, 0, 0));
        walkInto(mc, 97);
        until(40, "out: the house as ever from now on", () -> StrangerClient.stateForTests() == Stranger.AFTER);
        commands(20, forestTp(97, 11.5F, 13.5F, 1, 180, 5));
        walkInto(mc, 98);
        step(60, () -> {
            check("in again: no scene, nobody there, music", scene() == null && !StrangerClient.inSceneForTests()
                    && StrangerClient.rowForTests() == -1 && !StrangerClient.silent());
            screenshot("omoritest_stranger_in_again.png");
        });

        // One who is not OMORI: nobody there, the house's music.
        commands(5, "class @s none");
        serverCheck(1, "not met (a player not OMORI)", player -> {
            Stranger.reset(player);
            return true;
        });
        commands(20, forestTp(98, 10.5F, 12.2F, 1, 180, 0));
        step(40, () -> check("not OMORI: no scene, nobody there, music", scene() == null && !StrangerClient.inSceneForTests()
                && StrangerClient.rowForTests() == -1 && !StrangerClient.silent()));
        commands(1, "class @s omori");
        serverCheck(1, "(met again, for what comes after)", player -> {
            Stranger.setForTests(player, Stranger.AFTER);
            return true;
        });
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
    }

    /**
     * The sky on the way to BASIL's house, looked up at while going in step by step: its colour coming little by little,
     * never a jump (it came at once to a tenth of its grey: the shader threw away less).
     */
    static void sectionsDrySkySmooth(Minecraft mc) {
        section("dry_sky_smooth");
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode spectator", "vastforest unlock all", "execute in omori:neighbors_room run tp @s 10.0 8 -7.5 0 0");
        useNeighbors(WhiteSpaceObject.NR_TOP_DOOR);
        commands(20, forestTp(96, 11.5F, 6, 2, 0, -80));
        step(OmoriTestMod.seenAfter(96, 11, 6) + 210, () -> {
        });
        for (int stage : new int[]{1, 2}) {
            letters(stage == 1 ? 5 : 12, stage);
            commands(80, forestTp(96, 11.5F, 8, 2, 0, -80));
            float[] last = {-1, -1, -1, 0};
            float[] worst = {-1, 0, 0, 0};
            for (int k = 0; k <= 88; k++) {
                float row = 8 + k * 0.25F;
                commands(1, forestTp(96, 11.5F, row, 2, 0, -80));
                step(2, () -> {
                    float[] c = skyColour(mc);
                    // (Only the sky: where a treetop comes into the middle, the screen is greener; not counted.)
                    if (c[1] > 45) {
                        last[0] = -1;
                        return;
                    }
                    float grey = DrySky.shownForTests();
                    // (Round where it came at once to a tenth: the shader threw away whatever was under a tenth seen.)
                    if (last[0] >= 0 && last[3] < 0.1F && grey >= 0.1F) {
                        worst[0] = Math.abs(c[0] - last[0]) + Math.abs(c[1] - last[1]) + Math.abs(c[2] - last[2]);
                        worst[1] = row;
                        worst[2] = grey;
                    }
                    System.arraycopy(c, 0, last, 0, 3);
                    last[3] = grey;
                    worst[3]++;
                });
            }
            step(1, () -> {
                // (At stage 2 a treetop may be in the middle just then: nothing to tell; stage 1 always has the sky there.)
                check("stage " + stage + ": the sky's colour going past a tenth grey in one step: " + worst[0] + " of 765 (at row " + worst[1]
                        + ", grey " + worst[2] + "; " + (int) worst[3] + " looks at the sky alone)", stage == 2 && worst[0] < 0 || worst[0] >= 0 && worst[0] < 9);
                check("...and greyed by the end: " + DrySky.shownForTests(), DrySky.shownForTests() > (stage == 1 ? 0.2F : 0.4F));
                screenshot("omoritest_dry_smooth_s" + stage + ".png");
            });
        }
        letters(0, 0);
        commands(1, "gamemode creative", "gamerule sendCommandFeedback true");
    }

    /** TV GIRL's talk after it at her TV, with "Mari?" and without her (LadderStory, beats "tv_girl_vulnerability(_mari)"). */
    static void sectionsTvVulnerability(Minecraft mc) {
        section("tv_vulnerability");
        String story = "headspace.omori.story.tv_girl.";
        net.minecraft.world.phys.Vec3[] tvAt = {null};
        step(1, () -> com.omori.omorimod.client.SceneScreen.speed = 1);
        commands(1, "gamerule sendCommandFeedback false", "class @s omori", "gamemode survival", "difficulty peaceful", "effect clear @s",
                "emotion @s neutral", "vastforest unlock all", "mari reset", "followup stage unlocked");
        serverCheck(5, "(her house there, its cord plugged in, her monitors' scene been; STRANGER met, her word not heard)", player -> {
            com.omori.omorimod.headspace.LadderStory.readyForExecutorForTests(player);
            tvAt[0] = com.omori.omorimod.headspace.LadderStory.tvSpot();
            Stranger.setForTests(player, Stranger.AFTER);
            Stranger.vulnerabilityHeard(player, false);
            return Stranger.tvGirlWaits(player);
        });
        step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -20", tvAt[0].x, tvAt[0].y, tvAt[0].z - 9)));
        step(1, () -> {
            mc.options.hideGui = true;
            mc.gui.getChat().clearMessages(false);
            mc.player.getInventory().selected = 1;
        });
        until(200, "her sign over her house (drawn)", () -> com.omori.omorimod.client.TvGirlQuest.shown()
                && com.omori.omorimod.client.TvGirlQuest.drawnForTests());
        step(10, () -> screenshot("omoritest_vuln_sign.png"));
        for (boolean mari : new boolean[]{true, false}) {
            if (!mari) {
                serverCheck(5, "(to be heard again)", player -> {
                    Stranger.vulnerabilityHeard(player, false);
                    return true;
                });
            }
            step(1, () -> command(String.format(java.util.Locale.ROOT, "execute in omori:vast_forest run tp @s %.2f %.2f %.2f 0 -8", tvAt[0].x, tvAt[0].y, tvAt[0].z - 2.6)));
            if (mari) {
                commands(20, "mari summon");
            }
            serverUntil(100, mari ? "(\"Mari?\" following OMORI, by it)" : "(\"Mari?\" not with it)", player -> {
                var her = com.omori.omorimod.headspace.MariStory.find(player.server);
                if (her == null || her.level() != player.level()) {
                    return !mari;
                }
                her.setOwner(mari ? player.getUUID() : null);
                her.setWaitingFor(null);
                her.getNavigation().stop();
                if (mari) {
                    her.moveTo(player.getX() + 1.2, player.getY(), player.getZ() - 1.2, 0, 0);
                } else {
                    var picnic = com.omori.omorimod.headspace.MariStory.picnic();
                    her.moveTo(picnic.x, picnic.y, picnic.z, 0, 0);
                }
                return true;
            });
            step(20, () -> net.minecraft.client.KeyMapping.click(mc.options.keyUse.getKey()));
            String beat = mari ? "tv_girl_vulnerability_mari" : "tv_girl_vulnerability";
            serverUntil(20, "her house touched: beat " + beat, player -> beat.equals(com.omori.omorimod.headspace.ForestStory.playing(player)));
            until(200, "(her own word first, if any: on from it)", () -> {
                if (sceneLineIs(story + "daddy")) {
                    scene().confirm();
                    return false;
                }
                return sceneLineIs(story + "vulnerability.0");
            });
            String[] bubbles = {"exclamation", "question", "pleased", "exclamation", "sweat"};
            int lines = mari ? 8 : 5;
            for (int i = 0; i < lines; i++) {
                int n = i;
                boolean hers = i == 5 || i == 7;
                until(300, "line " + i + (hers ? " (\"Mari?\")" : " (TV GIRL)"), () -> sceneLineIs(story + "vulnerability." + n)
                        && TvGirlTests.tvGirlSays() != hers);
                if (i < 5) {
                    until(160, "...her moves for it (" + bubbles[i] + ")", () -> TvGirlTests.girlDoes("tv_girl.vulnerability." + n, bubbles[n]));
                }
                if (hers) {
                    String face = i == 5 ? "laugh" : "stern";
                    step(1, () -> check("...\"Mari?\"'s face: " + face, String.valueOf(com.omori.omorimod.client.MariFaces.of(scene().line()))
                            .endsWith(face + ".png")));
                }
                if (mari) {
                    step(20, () -> screenshot("omoritest_vuln_line_" + n + ".png"));
                }
                advance(story + "vulnerability." + n);
            }
            until(100, "...over", () -> scene() == null);
            serverCheck(5, "heard: she waits no more", player -> !Stranger.tvGirlWaits(player));
            step(10, () -> check("...her sign gone", !com.omori.omorimod.client.TvGirlQuest.shown()));
            serverUntil(60, "(its colour bars again)", player -> player.serverLevel().getEntitiesOfClass(com.omori.omorimod.headspace.TvHouseEntity.class,
                    player.getBoundingBox().inflate(8)).stream().allMatch(tv -> tv.screen() == com.omori.omorimod.headspace.TvHouseEntity.BARS));
        }
        step(1, () -> mc.options.hideGui = false);
        commands(1, "gamemode creative", "followup stage none", "gamerule sendCommandFeedback true");
    }

    /** The mean colour of the screen's upper middle (the sky, looked up at): red, green, blue of 255. */
    private static float[] skyColour(Minecraft mc) {
        try (com.mojang.blaze3d.platform.NativeImage image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int w = image.getWidth(), h = image.getHeight();
            float r = 0, g = 0, b = 0;
            int n = 0;
            for (int y = h / 8; y < h / 2; y += 4) {
                for (int x = w / 4; x < w * 3 / 4; x += 4) {
                    int abgr = image.getPixelRGBA(x, y);
                    r += abgr & 255;
                    g += abgr >> 8 & 255;
                    b += abgr >> 16 & 255;
                    n++;
                }
            }
            return new float[]{r / n, g / n, b / n};
        }
    }
}
