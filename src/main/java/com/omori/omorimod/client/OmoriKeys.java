package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.omori.omorimod.classes.OmoriUnmask;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** OMORI's keys (menu: O, skill wheel: R, HANGMAN: H; changeable in Controls; omori players only) and the menu's screen hooks. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class OmoriKeys {

    public static final KeyMapping MENU = new KeyMapping("key." + OmoriMod.MOD_ID + ".menu",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories." + OmoriMod.MOD_ID);
    /** Opens the skill wheel (hold it, point at a skill and let go, or click). */
    public static final KeyMapping SKILLS = new KeyMapping("key." + OmoriMod.MOD_ID + ".skills",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories." + OmoriMod.MOD_ID);
    /** Opens the HANGMAN (Q in OMORI, but Q drops items here), once the first KEY is found. */
    public static final KeyMapping HANGMAN = new KeyMapping("key." + OmoriMod.MOD_ID + ".hangman",
            KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_H, "key.categories." + OmoriMod.MOD_ID);

    private OmoriKeys() {
    }

    @SubscribeEvent
    public static void register(RegisterKeyMappingsEvent event) {
        event.register(MENU);
        event.register(SKILLS);
        event.register(HANGMAN);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // (Held still in a follow-up, FollowUpClient: none of its menus either.)
        boolean omori = mc.player != null && OmoriUnmask.looksOmori(mc.player) && !FollowUpClient.locked() && !HappyClient.busy() && !AngryClient.busy() && !SadClient.busy() && !MementoClient.busy();
        while (SKILLS.consumeClick()) {
            if (mc.screen == null && omori) {
                if (SkillTargeting.active()) {
                    SkillTargeting.back();
                } else {
                    mc.setScreen(new SkillWheelScreen());
                    SkillWheelScreen.play(ModSounds.MENU_OPEN.value());
                }
            }
        }
        while (MENU.consumeClick()) {
            if (mc.screen == null && omori) {
                OmoriMenuScreen.open();
            }
        }
        while (HANGMAN.consumeClick()) {
            if (mc.screen == null && omori) {
                HangmanScreen.open();
            }
        }
    }

    /**
     * Like in OMORI, nothing but the world is behind the menu: no HUD, no hand. (But what is shown over BLACK SPACE's
     * sequences, its pictures and weather, and the Vast Forest's fears, as OMORI's stay while something is said.)
     */
    @SubscribeEvent
    public static void onRenderLayer(RenderGuiLayerEvent.Pre event) {
        if (hidesHud() && !keptPortrait(event.getName()) && !event.getName().equals(BlackSpaceClient.FLASH_LAYER)
                && !event.getName().equals(HeadspaceClient.FEAR_LAYER) && !event.getName().equals(WorldFearClient.LAYER)
                // (A door's photo goes of itself as the door is used.)
                && !event.getName().equals(DoorPhotos.LAYER)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRenderHand(RenderHandEvent event) {
        if (hidesHud()) {
            event.setCanceled(true);
        }
    }

    /** Nor the outline of the block looked at (the WHITE DOOR opening in a scene). */
    @SubscribeEvent
    public static void onBlockHighlight(RenderHighlightEvent.Block event) {
        if (hidesHud()) {
            event.setCanceled(true);
        }
    }

    /** OMORI's own screens and scenes, and any scene played as a film (Cinematic): no crosshair, no hotbar, nothing. */
    /** OMORI's portrait, over a scene that keeps it (SceneScreen.keepsPortrait). */
    private static boolean keptPortrait(net.minecraft.resources.ResourceLocation layer) {
        return layer.equals(EmotionPortraitLayer.LAYER_ID) && Minecraft.getInstance().screen instanceof SceneScreen scene
                && scene.keepsPortrait();
    }

    private static boolean hidesHud() {
        Screen screen = Minecraft.getInstance().screen;
        return screen instanceof OmoriMenuScreen || screen instanceof EmotionChartScreen || screen instanceof HangmanScreen || screen instanceof KeyPickupScreen
                || screen instanceof WhiteSpaceIntroScreen || screen instanceof SceneScreen || Cinematic.playing();
    }
}
