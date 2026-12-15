package com.omori.omoritest;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.client.RedSpaceClient;
import com.omori.omorimod.client.WhiteSpaceClient;
import com.omori.omorimod.whitespace.WhiteSpace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;

import java.lang.reflect.Field;
import java.util.Locale;

import static com.omori.omoritest.OmoriTestMod.*;

/**
 * The test mod's sections (OmoriTestMod): the fog that is the background of the places that draw no sky (WHITE SPACE's
 * white, RED SPACE's dark red) in a world that isn't superflat. The game darkens its fog near the bottom of the world
 * (FogRenderer.setupColor: by the square of the eye's height over the bottom times ClientLevelData.getClearColorScale(),
 * 1 in a superflat MAIN world, 1/32 in any other, whatever the dimension's own generator): those places have their floor
 * at the bottom, so in a normal world their background came out black (the user's report of 2026-12-15, playing on
 * another computer; the test's world and the user's own here are superflat, which is why it was never seen). The kind of
 * world is a flag the server tells the client once: the test flips it to try both without another world.
 */
final class FogTests {

    private FogTests() {
    }

    /** The world's kind as the client was told it (ClientLevelData.isFlat): set, to try the other kind in this world. */
    static void worldFlat(boolean flat) {
        try {
            Field field = ClientLevel.ClientLevelData.class.getDeclaredField("isFlat");
            field.setAccessible(true);
            field.setBoolean(Minecraft.getInstance().level.getLevelData(), flat);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Whether the fog the world is being drawn with is this colour (within tolerance a channel). */
    static boolean fogIs(int rgb, float tolerance) {
        float[] c = RenderSystem.getShaderFogColor();
        return Math.abs(c[0] - (rgb >> 16 & 255) / 255F) <= tolerance && Math.abs(c[1] - (rgb >> 8 & 255) / 255F) <= tolerance
                && Math.abs(c[2] - (rgb & 255) / 255F) <= tolerance;
    }

    static String fog() {
        float[] c = RenderSystem.getShaderFogColor();
        return String.format(Locale.ROOT, "(fog %.3f %.3f %.3f)", c[0], c[1], c[2]);
    }

    /** In the place it is in now: its fog as the world is (superflat), then as a normal world would have it, then back. */
    static void bothWorlds(Minecraft mc, String place, int rgb, float tolerance) {
        step(40, () -> {
            check(place + " in the test's superflat world: its fog " + Integer.toHexString(rgb) + " " + fog(),
                    mc.level.getLevelData().getClearColorScale() == 1 && fogIs(rgb, tolerance));
            screenshot("omoritest_void_fog_" + place.toLowerCase(Locale.ROOT).replace(' ', '_') + "_flat.png");
        });
        step(1, () -> worldFlat(false));
        step(10, () -> {
            check("...in a normal world (as the client is told): the same fog, not darkened at the bottom " + fog(),
                    mc.level.getLevelData().getClearColorScale() < 1 && fogIs(rgb, tolerance));
            screenshot("omoritest_void_fog_" + place.toLowerCase(Locale.ROOT).replace(' ', '_') + "_normal.png");
        });
        step(1, () -> worldFlat(true));
    }

    static void sectionsVoidFog(Minecraft mc) {
        section("void_fog");
        // WHITE SPACE: its sky none, its background its biome's white fog (0xFCFCFC); RED SPACE: its own sky box, its fog
        // dark red (0x120000, the sky's 0x190000 mixed in a little by distance); BLACK SPACE: black either way, untouched.
        commands(1, "class @s omori", "gamemode survival", "effect clear @s", "emotion @s neutral", "time set noon", "weather clear",
                "mari reset");
        serverCheck(1, "(to WHITE SPACE, no arrival)", player -> {
            WhiteSpace.skipNextArrival(player);
            return true;
        });
        commands(1, "whitespace @s");
        until(100, "(in WHITE SPACE)", WhiteSpaceClient::inWhiteSpace);
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        bothWorlds(mc, "WHITE SPACE", 0xFCFCFC, 0.01F);
        commands(1, "whitespace @s leave");
        until(100, "(out of WHITE SPACE)", () -> !WhiteSpaceClient.inWhiteSpace());

        commands(20, "redspace");
        until(100, "(in RED SPACE)", RedSpaceClient::inRedSpace);
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        bothWorlds(mc, "RED SPACE", 0x120000, 0.03F);
        commands(1, "redspace @s leave");
        until(100, "(out of RED SPACE)", () -> !RedSpaceClient.inRedSpace());

        commands(20, "blackspace @s");
        until(200, "(in BLACK SPACE)", () -> mc.level != null && BlackSpace.anywhere(mc.level));
        step(20, () -> {
            if (mc.screen != null) {
                mc.setScreen(null);
            }
        });
        bothWorlds(mc, "BLACK SPACE", 0x000000, 0.01F);
        commands(1, "blackspace @s leave");
        until(200, "(out of BLACK SPACE)", () -> mc.level != null && !BlackSpace.anywhere(mc.level));
    }
}
