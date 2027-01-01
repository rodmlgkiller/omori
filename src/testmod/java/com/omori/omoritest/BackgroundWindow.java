package com.omori.omoritest;

import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.User32;

/**
 * The test client out of the way (Windows): once its window is up, it gives the focus back (minimized without being
 * activated: Windows activates the window that was in use) and comes back behind every other window, still drawing
 * (the screenshots need it). The game doesn't pause without the focus (run-test/options.txt: pauseOnLostFocus:false).
 * -Pbackground=false keeps it in front.
 */
@EventBusSubscriber(modid = "omoritest", value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BackgroundWindow {

    private BackgroundWindow() {
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (!Boolean.parseBoolean(System.getProperty("omoritest.background", "true")) || Platform.get() != Platform.WINDOWS) {
            return;
        }
        event.enqueueWork(() -> {
            long hwnd = GLFWNativeWin32.glfwGetWin32Window(Minecraft.getInstance().getWindow().getWindow());
            User32.ShowWindow(hwnd, User32.SW_SHOWMINNOACTIVE);
            User32.ShowWindow(hwnd, User32.SW_SHOWNOACTIVATE);
            User32.SetWindowPos(hwnd, User32.HWND_BOTTOM, 0, 0, 0, 0, User32.SWP_NOMOVE | User32.SWP_NOSIZE | User32.SWP_NOACTIVATE);
            LogUtils.getLogger().info("[OMORITEST] window sent to the background");
        });
        // Said when somebody brings it to the front: from then on their own mouse and keys reach it (OMORI walks, turns, jumps
        // and digs by itself, and what these check of it fails).
        boolean[] front = {false};
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
            boolean now = Minecraft.getInstance().isWindowActive();
            if (now != front[0]) {
                front[0] = now;
                LogUtils.getLogger().info("[OMORITEST] WINDOW;" + (now ? "in front: whoever is at the computer plays in it" : "behind again"));
            }
        });
    }
}
