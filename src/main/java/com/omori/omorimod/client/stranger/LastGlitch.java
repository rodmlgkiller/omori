package com.omori.omorimod.client.stranger;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.LastStandClient;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import javax.annotation.Nullable;

/**
 * What one held by STRANGER's last stand sees breaking up while it unmasks them (the user, 2026-12-31: "añeda efectos de
 * glitch en la pantalla y sonidos mientras ocurra"; how much, by the tick: stranger/LastScene#glitch): all that has been
 * drawn, their HUD too, gone through shaders/program/last_glitch (rows torn sideways, blocks out of place, colours apart,
 * lines and noise), at the very end of the HUD. Should that not be had on a machine, bars across the screen instead.
 * And by the KEY at the far end of the stage's hall, so broken that what is near it breaks too (client/stairs).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LastGlitch {

    private static final ResourceLocation CHAIN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shaders/post/last_glitch.json");

    @Nullable
    private static PostChain chain;
    private static int chainW, chainH;
    /** The shader would not load here: bars from then on. */
    private static boolean failed;
    /** For tests: frames broken up so far, by the shader and by bars. */
    private static int shaded, barred;

    private LastGlitch() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onGuiDrawn(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        float amount = LastStandClient.ownEyes() ? LastStandClient.glitch(event.getPartialTick().getGameTimeDeltaPartialTick(false)) : 0;
        amount = Math.max(amount, com.omori.omorimod.client.stairs.HandStairsClient.glitch());
        if (amount <= 0.004F || mc.level == null) {
            return;
        }
        GuiGraphics graphics = event.getGuiGraphics();
        // (All of the HUD drawn so far onto the screen first: it is what is broken up.)
        graphics.flush();
        if (!failed) {
            try {
                if (chain == null) {
                    chain = new PostChain(mc.getTextureManager(), mc.getResourceManager(), mc.getMainRenderTarget(), CHAIN);
                    chainW = chainH = -1;
                }
                int w = mc.getWindow().getWidth(), h = mc.getWindow().getHeight();
                if (w != chainW || h != chainH) {
                    chain.resize(w, h);
                    chainW = w;
                    chainH = h;
                }
                chain.setUniform("Amount", amount);
                chain.setUniform("Beat", Util.getMillis() % 600000 / 1000F);
                chain.process(event.getPartialTick().getGameTimeDeltaTicks());
                mc.getMainRenderTarget().bindWrite(false);
                shaded++;
                return;
            } catch (Exception e) {
                LogUtils.getLogger().warn("STRANGER's last stand: what is seen breaking up", e);
                failed = true;
                if (chain != null) {
                    chain.close();
                    chain = null;
                }
                mc.getMainRenderTarget().bindWrite(false);
            }
        }
        bars(graphics, amount);
        barred++;
    }

    /** Without the shader: bars across the screen, white, red and cyan, elsewhere every twentieth of a second. */
    private static void bars(GuiGraphics graphics, float amount) {
        long beat = Util.getMillis() / 50;
        int w = graphics.guiWidth(), h = graphics.guiHeight();
        int count = 2 + Math.round(9 * amount);
        for (int i = 0; i < count; i++) {
            long r = (beat * 31 + i) * 0x9E3779B97F4A7C15L;
            r ^= r >>> 29;
            int y = (int) Math.floorMod(r, h), tall = 1 + (int) Math.floorMod(r >>> 12, Math.max(1, Math.round(9 * amount)));
            int x = (int) Math.floorMod(r >>> 20, w), wide = w / 5 + (int) Math.floorMod(r >>> 32, Math.max(1, w * 2 / 3));
            int colour = switch ((int) Math.floorMod(r >>> 44, 3)) {
                case 0 -> 0xFFFFFF;
                case 1 -> 0xFF2030;
                default -> 0x20E0FF;
            };
            graphics.fill(x - wide / 2, y, x + wide / 2, y + tall, Math.round(70 + 110 * amount) << 24 | colour);
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }

    /** For tests: frames broken up so far by the shader, and by bars (the shader not had). */
    public static int[] framesForTests() {
        return new int[]{shaded, barred};
    }
}
