package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.PlotArmorPayload;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.joml.Vector3f;

/**
 * The player's own PLOT ARMOR (battle/PlotArmor), as the portrait shows it (EmotionPortraitLayer): a small heart beside
 * its frame, OMORI's red HEART while it is there (a faint glint now and then, a flash as it comes back); used, the
 * heart pops off and falls down the screen as if it had weight, spinning, and an empty grey one is left, filling up
 * from the bottom as it comes back. Right after it saved OMORI, the portrait shows its "did not succumb" face.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class PlotArmorClient {

    private static final ResourceLocation HEART = OmoriSprites.rl("textures/gui/plot_armor.png");
    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("plot_armor_fall");
    /** One heart in plot_armor.png (with its outline), 4 side by side: ready, empty, its fill, white. */
    public static final int W = 9, H = 8;
    private static final int TEX_W = W * 4;
    /** Drawn this many times the portrait's pixels; its heart's rows (inside the outline): from 1, 6 of them. */
    public static final int SCALE = 2;
    private static final int HEART_TOP = 1, HEART_ROWS = 6;
    private static final long FLASH_MS = 900, GLINT_EVERY_MS = 4000, GLINT_MS = 700;
    /** The fall, in GUI units and seconds: popped up and aside, then down under gravity, spinning. */
    private static final float POP_UP = 260, GRAVITY = 1400, FALL_SECONDS = 1.6F;

    private static boolean ready = true;
    private static float recharge = 1;
    private static long savedUntil, readySince;
    /** Where the heart was last drawn on screen (GUI units, its top left) and its size there. */
    private static float shownX, shownY, shownScale = 1;
    private static long fallStart = -1;
    private static float fallX, fallY, fallScale, fallSide, fallSpin;

    static {
        PlotArmorPayload.clientHandler = payload -> {
            long now = Util.getMillis();
            if (payload.ready() && !ready) {
                readySince = now;
            }
            if (!payload.ready() && ready && payload.savedTicks() > 0) {
                // Used: the heart drops off from where it is.
                fallStart = now;
                fallX = shownX;
                fallY = shownY;
                fallScale = shownScale;
                java.util.Random random = new java.util.Random(now);
                fallSide = 40 + random.nextFloat() * 70;
                fallSpin = (random.nextBoolean() ? 1 : -1) * (200 + random.nextFloat() * 260);
            }
            ready = payload.ready();
            recharge = payload.recharge();
            if (payload.savedTicks() > 0) {
                savedUntil = now + payload.savedTicks() * 50L;
            }
        };
    }

    private PlotArmorClient() {
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    public static boolean ready() {
        return ready;
    }

    /** "OMORI did not succumb.": its face in the portrait, for a moment. */
    public static boolean justSaved() {
        return Util.getMillis() < savedUntil;
    }

    /** For tests: whether its heart is falling right now. */
    public static boolean falling() {
        return fallStart >= 0 && (Util.getMillis() - fallStart) / 1000F < FALL_SECONDS;
    }

    /** The heart, its top left at (x, y) in the portrait's pixels. */
    static void drawBadge(GuiGraphics graphics, int x, int y) {
        long now = Util.getMillis();
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(SCALE, SCALE, 1);
        // Where that is on screen, for its fall.
        Vector3f at = graphics.pose().last().pose().transformPosition(new Vector3f());
        shownX = at.x;
        shownY = at.y;
        shownScale = graphics.pose().last().pose().m00();
        RenderSystem.enableBlend();
        if (ready) {
            float flash = 1 - Mth.clamp((now - readySince) / (float) FLASH_MS, 0, 1);
            // Back: it grows into place.
            float pop = 1 + 0.35F * flash * flash;
            graphics.pose().translate(W / 2F, H / 2F, 0);
            graphics.pose().scale(pop, pop, 1);
            graphics.pose().translate(-W / 2F, -H / 2F, 0);
            graphics.blit(HEART, 0, 0, 0, 0, W, H, TEX_W, H);
            // A faint glint every few seconds, a white flash as it comes back.
            float glint = (now % GLINT_EVERY_MS) < GLINT_MS ? Mth.sin((now % GLINT_EVERY_MS) / (float) GLINT_MS * Mth.PI) * 0.35F : 0;
            float white = Math.max(glint, flash);
            if (white > 0) {
                RenderSystem.setShaderColor(1, 1, 1, white);
                graphics.blit(HEART, 0, 0, W * 3, 0, W, H, TEX_W, H);
                RenderSystem.setShaderColor(1, 1, 1, 1);
            }
        } else {
            graphics.blit(HEART, 0, 0, W, 0, W, H, TEX_W, H);
            int rows = Math.round(HEART_ROWS * Mth.clamp(recharge, 0, 1));
            if (rows > 0) {
                int top = HEART_TOP + HEART_ROWS - rows;
                graphics.blit(HEART, 0, top, W * 2, top, W, rows, TEX_W, H);
            }
        }
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, PlotArmorClient::drawFall);
    }

    /** The used heart falling down the screen: a hop up and aside, then gravity, turning as it goes, fading at the end. */
    private static void drawFall(GuiGraphics graphics, DeltaTracker delta) {
        if (fallStart < 0) {
            return;
        }
        float t = (Util.getMillis() - fallStart) / 1000F;
        if (t >= FALL_SECONDS) {
            fallStart = -1;
            return;
        }
        float size = W * fallScale;
        float x = fallX + fallSide * t, y = fallY - POP_UP * t + GRAVITY / 2 * t * t;
        float alpha = 1 - Mth.clamp((t - (FALL_SECONDS - 0.4F)) / 0.4F, 0, 1);
        graphics.pose().pushPose();
        graphics.pose().translate(x + size / 2, y + H * fallScale / 2, 400);
        graphics.pose().mulPose(Axis.ZP.rotationDegrees(fallSpin * t));
        graphics.pose().scale(fallScale, fallScale, 1);
        graphics.pose().translate(-W / 2F, -H / 2F, 0);
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, alpha);
        graphics.blit(HEART, 0, 0, 0, 0, W, H, TEX_W, H);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        ready = true;
        recharge = 1;
        savedUntil = 0;
        fallStart = -1;
    }
}
