package com.omori.omoritest;

import com.omori.omorimod.client.EntityOverlays;
import com.omori.omorimod.client.OmoriMessageBox;
import com.omori.omorimod.client.OverheadLines;
import com.omori.omorimod.client.WingedHeart;
import com.omori.omorimod.client.WingedHearts;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.followup.OneShotGuard;
import com.omori.omorimod.followup.UltisConfig;
import com.omori.omorimod.network.SparedPayload;
import com.omori.omorimod.testplayer.TestPlayer;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections "winged_heart" (OmoriTestMod): the heart with wings and a halo that breaks over a player whom the
 * one-shot guard keeps alive, and on their own screen (client/WingedHearts; the user's, 2027-01-01): that it is there, in place of
 * a line, for whoever sees them and for themselves; heard to break as it does; the numbers of what they lose over it; its
 * pictures, moment by moment.
 */
final class WingedHeartTests {

    private static final String ARENA = "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0";
    private static final int[] MOMENTS = {60, 130, 240, 400, 545, 700, 900, 1040, 1130, 1260, 1450, 1700};
    /** When each sound was last heard by this client (ms). */
    private static final Map<String, Long> HEARD = new ConcurrentHashMap<>();
    private static boolean listening;

    private WingedHeartTests() {
    }

    /** So many pixels of its heart's own red between there and there of the screen (shares of it), as last drawn. */
    static int reds(Minecraft mc, double x0, double y0, double x1, double y1) {
        try (com.mojang.blaze3d.platform.NativeImage image = net.minecraft.client.Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            int reds = 0;
            for (int y = (int) (image.getHeight() * y0); y < image.getHeight() * y1; y++) {
                for (int x = (int) (image.getWidth() * x0); x < image.getWidth() * x1; x++) {
                    int abgr = image.getPixelRGBA(x, y);
                    reds += Math.abs((abgr & 255) - 0xE0) < 8 && Math.abs((abgr >> 8 & 255) - 0x31) < 8 && Math.abs((abgr >> 16 & 255) - 0x2E) < 8 ? 1 : 0;
                }
            }
            return reds;
        }
    }

    private static long heard(String sound) {
        return HEARD.getOrDefault("omori:" + sound, -1L);
    }

    static void sectionsWingedHeart(Minecraft mc) {
        int[] id = {0}, drawn = {0};
        section("winged_heart.setup");
        commands(1, "class @s omori", "gamemode survival", "difficulty normal", "time set noon", "weather clear", "gamerule doDaylightCycle false", "gamerule doMobSpawning false",
                "effect clear @s", "emotion @s neutral", "charm @s equip none", "omoriexp @s level 50", "testplayer remove", ARENA, "kill @e[type=!player,distance=..64]",
                "execute in minecraft:overworld run fill 975 -61 990 1035 -61 1075 grass_block", "execute in minecraft:overworld run fill 975 -60 990 1035 -57 1030 air");
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
            if (!listening) {
                listening = true;
                NeoForge.EVENT_BUS.addListener((PlaySoundEvent event) -> HEARD.put(event.getOriginalSound().getLocation().toString(), Util.getMillis()));
            }
            cameraAt(null, null);
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = false;
            mc.gui.getChat().clearMessages(false);
            noChat = true;
            WingedHearts.heldForTests = -1;
        });
        serverCheck(1, "(the one-shot guard on, as it comes)", player -> {
            UltisConfig.setForTests(true, true);
            return true;
        });

        section("winged_heart.over");
        serverCheck(5, "(another player before this client's OMORI, kept alive by the guard)", player -> {
            TestPlayer other = TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.9), 180);
            id[0] = other.getId();
            return other.getHealth() == 20;
        });
        step(10, () -> {
            drawn[0] = WingedHearts.drawnForTests()[0];
            HEARD.clear();
        });
        serverCheck(1, "(an ulti that would have killed them)", player -> {
            TestPlayer other = (TestPlayer) player.serverLevel().getEntity(id[0]);
            OneShotGuard.ultiForTests(player, other, false, 9, 9, 9);
            return Math.abs(other.getHealth() - 2) < 1e-3;
        });
        until(20, "a heart with wings comes up over them", () -> WingedHearts.sinceForTests(id[0]) >= 0);
        step(2, () -> {
            check("...OMORI's heartbeat with it", heard("defeat.heartbeat") >= 0);
            check("...no line over them", OverheadLines.lineForTests(id[0]) == null);
        });
        until(60, "...gone two seconds after", () -> WingedHearts.sinceForTests(id[0]) < 0);
        step(1, () -> {
            long after = heard("vulnerable.break") - heard("defeat.heartbeat");
            LOGGER.info("[OMORITEST] WINGED;drawn {} times;heard to break {} ms after its heartbeat began", WingedHearts.drawnForTests()[0] - drawn[0], after);
            check("...drawn as it went, and heard to break as it breaks", WingedHearts.drawnForTests()[0] - drawn[0] >= 15 && after >= WingedHeart.BREAKS - 60 && after <= WingedHeart.BREAKS + 250);
        });
        step(1, () -> SparedPayload.clientHandler.accept(new SparedPayload(id[0])));
        for (int ms : MOMENTS) {
            step(1, () -> WingedHearts.heldForTests = ms);
            step(3, () -> screenshot("omoritest_winged_over_" + String.format("%04d", ms) + ".png"));
            if (ms == 400) {
                step(1, () -> {
                    int reds = reds(mc, 0.4, 0.1, 0.6, 0.5);
                    LOGGER.info("[OMORITEST] WINGED;{} pixels of its red over them", reds);
                    check("...seen over them", reds > 60);
                });
            }
        }
        // With marks of effects there too: over them; and the numbers of what they lose over it.
        serverCheck(1, "(VULNERABLE and BLEEDING too)", player -> {
            TestPlayer other = (TestPlayer) player.serverLevel().getEntity(id[0]);
            other.addEffect(new MobEffectInstance(ModEffects.VULNERABLE, 400, 0), player);
            other.addEffect(new MobEffectInstance(ModEffects.BLEEDING, 400, 0), player);
            return true;
        });
        step(1, () -> WingedHearts.heldForTests = 400);
        step(12, () -> screenshot("omoritest_winged_row.png"));
        serverCheck(1, "(hurt)", player -> {
            TestPlayer other = (TestPlayer) player.serverLevel().getEntity(id[0]);
            other.setHealth(20);
            other.invulnerableTime = 0;
            return other.hurt(player.damageSources().playerAttack(player), 5) | true;
        });
        step(3, () -> {
            float[] props = EntityOverlays.lastPropsForTests();
            LOGGER.info("[OMORITEST] WINGED;what they lose begins {} over where they stand;what is over their head reaches {}", props[1], props[2]);
            check("what they lose begins over the heart, which is over the marks of their effects", props[0] == id[0] && props[2] > 1.9 && props[1] > 1.8 + props[2]);
            screenshot("omoritest_winged_row_numbers.png");
        });
        // Right before them, as an ulti leaves its OMORI: over their head it would be out of view.
        commands(1, "testplayer remove", "execute in minecraft:overworld run tp @s 1000.5 -60 1000.5 0 0");
        serverCheck(8, "(another one, a block and a half before its eyes)", player -> {
            TestPlayer other = TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1002.1), 180);
            id[0] = other.getId();
            return true;
        });
        step(6, () -> {
            WingedHearts.heldForTests = 400;
            SparedPayload.clientHandler.accept(new SparedPayload(id[0]));
        });
        step(5, () -> screenshot("omoritest_winged_near.png"));
        step(1, () -> {
            int all = reds(mc, 0.3, 0, 0.7, 0.6), under = reds(mc, 0.3, 0.09, 0.7, 0.6);
            LOGGER.info("[OMORITEST] WINGED;from a block and a half: {} pixels of its red, {} of them under the ENERGY bar", all, under);
            check("from right before them it is in view, under the ENERGY bar", under > 400 && under == all);
        });
        step(1, () -> WingedHearts.heldForTests = -1);
        commands(1, "testplayer remove");

        section("winged_heart.own");
        commands(1, "class @s none", "gamemode survival", "effect clear @s", ARENA);
        until(200, "(nothing in the box of messages)", () -> OmoriMessageBox.currentText() == null);
        serverCheck(15, "(this client's own player, no OMORI, all their health: an ulti that would kill them)", player -> {
            player.setHealth(player.getMaxHealth());
            player.getFoodData().setFoodLevel(10);
            OneShotGuard.usedForTests(player, -1);
            drawn[0] = WingedHearts.drawnForTests()[1];
            TestPlayer by = TestPlayers.put(player.serverLevel(), new Vec3(1000.5, -60, 1003.9), 180);
            OneShotGuard.ultiForTests(by, player, false, 9, 9, 9);
            return player.getMaxHealth() == 20 && Math.abs(player.getHealth() - 2) < 1e-3;
        });
        until(20, "the heart in the middle of their own screen", () -> WingedHearts.sinceForTests(mc.player.getId()) >= 0 && WingedHearts.drawnForTests()[1] > drawn[0]);
        step(2, () -> check("...nothing said, in the box of messages nor over them", OmoriMessageBox.currentText() == null && OverheadLines.lineForTests(mc.player.getId()) == null));
        for (int ms : MOMENTS) {
            step(1, () -> WingedHearts.heldForTests = ms);
            step(3, () -> screenshot("omoritest_winged_own_" + String.format("%04d", ms) + ".png"));
            if (ms == 400) {
                step(1, () -> {
                    int reds = reds(mc, 0.35, 0.2, 0.65, 0.65);
                    LOGGER.info("[OMORITEST] WINGED;{} pixels of its red on their own screen", reds);
                    check("...seen on their own screen, big", reds > 1500);
                });
            }
        }
        step(1, () -> {
            WingedHearts.heldForTests = 400;
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        });
        step(6, () -> screenshot("omoritest_winged_own_from_before.png"));
        step(1, () -> {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.hideGui = true;
        });
        step(3, () -> drawn[0] = WingedHearts.drawnForTests()[1]);
        step(4, () -> {
            check("their HUD hidden (F1): not drawn on it", WingedHearts.drawnForTests()[1] == drawn[0] && reds(mc, 0.35, 0.2, 0.65, 0.65) == 0);
            mc.options.hideGui = false;
            WingedHearts.heldForTests = -1;
        });
        until(60, "...gone", () -> WingedHearts.sinceForTests(mc.player.getId()) < 0);

        section("winged_heart.end");
        serverCheck(1, "(as it was)", player -> {
            OneShotGuard.usedForTests(player, -1);
            player.getFoodData().setFoodLevel(20);
            player.setHealth(player.getMaxHealth());
            return true;
        });
        commands(1, "testplayer remove", "class @s omori", "omoriexp @s level 50", "gamemode creative");
        step(5, () -> {
            WingedHearts.heldForTests = -1;
            mc.options.hideGui = false;
            noChat = false;
        });
    }
}
