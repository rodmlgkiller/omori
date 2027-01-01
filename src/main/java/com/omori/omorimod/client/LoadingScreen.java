package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * An OMORI's loading screen between places ("Loading terrain..."): black, not Minecraft's picture behind it (the user,
 * 2026-12-26).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LoadingScreen {

    /**
     * Whether the player is an OMORI, as last seen playing: while a place loads, the player is made anew and its class
     * may not have come yet.
     */
    private static boolean omori;

    private LoadingScreen() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && !(mc.screen instanceof ReceivingLevelScreen)) {
            omori = JuiceUtil.isOmori(mc.player);
        }
    }

    @SubscribeEvent
    public static void onLogOut(ClientPlayerNetworkEvent.LoggingOut event) {
        omori = false;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (!(event.getScreen() instanceof ReceivingLevelScreen screen)) {
            return;
        }
        boolean white = com.omori.omorimod.client.stairs.HandStairsClient.arriving();
        if (!omori && !white) {
            return;
        }
        event.setCanceled(true);
        GuiGraphics graphics = event.getGuiGraphics();
        if (white) {
            // (Up the RED HANDS' staircase: one white from its top to "Mari?"'s words in it.)
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 500);
            graphics.fill(0, 0, screen.width, screen.height, 0xFFFFFFFF);
            graphics.pose().popPose();
            return;
        }
        // (Over everything already drawn.)
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 500);
        graphics.fill(0, 0, screen.width, screen.height, 0xFF000000);
        graphics.drawCenteredString(Minecraft.getInstance().font, Component.translatable("multiplayer.downloadingTerrain"),
                screen.width / 2, screen.height / 2 - 50, 0xFFFFFF);
        graphics.pose().popPose();
    }
}
