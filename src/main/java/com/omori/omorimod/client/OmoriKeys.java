package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** OMORI's menu key (O by default, changeable in Controls; only omori players have the menu) and its screen hooks. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriKeys {

    public static final KeyMapping MENU = new KeyMapping("key." + OmoriMod.MOD_ID + ".menu",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories." + OmoriMod.MOD_ID);

    private OmoriKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MENU);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        while (MENU.consumeClick()) {
            if (mc.screen == null && mc.player != null && ClassUtil.hasClass(mc.player, OmoriClassRules.OMORI)) {
                OmoriMenuScreen.open();
            }
        }
    }

    /** Like in OMORI, nothing but the world is behind the menu: no HUD, no hand. */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (Minecraft.getInstance().screen instanceof OmoriMenuScreen) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (Minecraft.getInstance().screen instanceof OmoriMenuScreen) {
            event.setCanceled(true);
        }
    }
}
