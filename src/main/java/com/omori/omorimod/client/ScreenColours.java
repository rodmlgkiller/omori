package com.omori.omorimod.client;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;

import javax.annotation.Nullable;

/**
 * The colours of the world drained, under the HUD: the more afraid OMORI is, the greyer (the user, 2026-12-25: "baja la
 * saturacion de color segun los miedos"; the Vast Forest's fears, those out in the worlds and SOMETHING's), and as MARI's
 * scene greys its screen (MariCinematic).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ScreenColours {

    /** How much of its colour the world has lost at the fullest fear. */
    private static final float FULL_FEAR_TAKES = 0.9F;
    private static final ResourceLocation CHAIN = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "shaders/post/mari_desaturate.json");

    @Nullable
    private static PostChain chain;
    private static int chainW, chainH;

    private ScreenColours() {
    }

    /** How much colour the world has now (1: all of it). */
    public static float saturation() {
        float fear = Math.max(HeadspaceClient.fear(), Math.max(WorldFearClient.fear(), SomethingStalkerClient.fear()));
        return Math.min(1 - FULL_FEAR_TAKES * Math.max(0, Math.min(1, fear)), MariCinematic.saturationNow());
    }

    @SubscribeEvent
    public static void onRenderGui(RenderGuiEvent.Pre event) {
        float s = saturation();
        Minecraft mc = Minecraft.getInstance();
        if (s >= 0.995F || mc.level == null) {
            return;
        }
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
            chain.setUniform("Saturation", s);
            chain.process(event.getPartialTick().getGameTimeDeltaTicks());
            mc.getMainRenderTarget().bindWrite(false);
        } catch (Exception e) {
            LogUtils.getLogger().warn("the world's colours", e);
            chain = null;
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        if (chain != null) {
            chain.close();
            chain = null;
        }
    }
}
