package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.MariJamPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * "Mari?"'s JAM PACKETS on the screen (MariJamPayload): a jam splat over the whole view, sliding down a little, gone
 * in 5 seconds (the last 2 fading).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class JamOverlay {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("mari_jam");
    private static final ResourceLocation JAM = OmoriSprites.rl("textures/effect/jam.png");
    private static final int W = 128, H = 72;
    private static final long LASTS = 5000, FADES = 2000;
    private static long hit = -LASTS;

    static {
        MariJamPayload.clientHandler = () -> {
            hit = Util.getMillis();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.playSound(SoundEvents.SLIME_SQUISH, 1, 1.2F);
            }
        };
    }

    private JamOverlay() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(VanillaGuiLayers.CHAT, LAYER_ID, JamOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        long since = Util.getMillis() - hit;
        if (since < 0 || since >= LASTS || Minecraft.getInstance().player == null) {
            return;
        }
        float alpha = since < LASTS - FADES ? 0.95F : 0.95F * (LASTS - since) / FADES;
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        int slide = (int) (h * 0.12F * since / LASTS);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        graphics.blit(JAM, 0, slide, w, h, 0, 0, W, H, W, H);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }
}
