package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * HEART got back with its hand on its chest (a SAD OMORI's DEFENSIVE RECOVERY, client/SadClient), on this client's own
 * screen: a soft green breath in from its edges, and out again, each time (OMORI's own green of HEART got back). Under
 * everything else that is drawn there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HealPulse {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("heal_pulse");
    /** How long one lasts (ms), how far in from each edge it reaches (of the screen's height), in how many steps, and how much of it shows at its edge at most. */
    private static final long LASTS = 700;
    private static final float REACH = 0.16F;
    private static final int STEPS = 8, MOST = 0x58;
    private static final int GREEN = 0x4BE07A;
    private static long began = -LASTS;
    /** For tests: how many there have been. */
    private static int beats;

    private HealPulse() {
    }

    /** HEART got back just now. */
    static void beat() {
        began = Util.getMillis();
        beats++;
    }

    /** For tests: how many there have been so far. */
    public static int beatsForTests() {
        return beats;
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.HOTBAR, LAYER_ID, HealPulse::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        long since = Util.getMillis() - began;
        if (since < 0 || since >= LASTS || Minecraft.getInstance().options.hideGui) {
            return;
        }
        // In quickly, out slowly.
        float t = since / (float) LASTS, much = t < 0.2F ? t / 0.2F : 1 - (t - 0.2F) / 0.8F;
        int w = graphics.guiWidth(), h = graphics.guiHeight(), band = Math.max(1, Math.round(h * REACH / STEPS));
        for (int i = 0; i < STEPS; i++) {
            // (Each step in from an edge, fainter: squares, no round glow.)
            float fades = 1 - i / (float) STEPS;
            int colour = Math.round(MOST * much * fades * fades) << 24 | GREEN;
            int in = i * band;
            graphics.fill(in, in, w - in, in + band, colour);
            graphics.fill(in, h - in - band, w - in, h - in, colour);
            graphics.fill(in, in + band, in + band, h - in - band, colour);
            graphics.fill(w - in - band, in + band, w - in, h - in - band, colour);
        }
    }
}
