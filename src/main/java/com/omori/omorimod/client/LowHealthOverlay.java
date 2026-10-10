package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

import javax.annotation.Nullable;

/**
 * OMORI's low HEART (Omori Battle System's Sprite_BattleLowHpOverlay), for an omori player at 20% of its HEART or
 * less: battle_lowhealth's dark edges pulsing over the screen (faster the lower it is), boss_something_heartbeat
 * looping at 40%, its pitch up to 150% as it goes down, and below 10% [sfx]battle_ekg_beep every 80-100 frames.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class LowHealthOverlay {

    private static final ResourceLocation LAYER_ID = OmoriSprites.rl("low_health");
    private static final ResourceLocation VIGNETTE = OmoriSprites.rl("textures/effect/low_health.png");
    private static final float LOW = 0.2F, VERY_LOW = 0.1F;

    // OMORI's opacities (0-255) and their steps, at its 60 frames a second.
    private static final float ACTIVE_MIN = -60, ACTIVE_MAX = 80, SWING = 60;
    private static float active = ACTIVE_MIN, change, side = 1;
    private static long lastMillis = Util.getMillis();
    /** The danger: 1 at 20% of the HEART, 0 at none. */
    private static float danger = 1;
    private static boolean shown;
    private static float beep;
    @Nullable
    private static Heartbeat heartbeat;

    private LowHealthOverlay() {
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        // Over the world, under the HUD.
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, LAYER_ID, LowHealthOverlay::render);
    }

    private static boolean omori(@Nullable LocalPlayer player) {
        return player != null && player.isAlive() && ClassUtil.hasClass(player, OmoriClassRules.OMORI) && !player.isCreative()
                && !player.isSpectator();
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        float rate = omori(player) ? player.getHealth() / player.getMaxHealth() : 1;
        shown = rate <= LOW;
        danger = Mth.clamp(rate / LOW, 0, 1);
        if (shown && (heartbeat == null || heartbeat.isStopped())) {
            heartbeat = new Heartbeat();
            mc.getSoundManager().play(heartbeat);
        }
        // The EKG's beep: every 100 - (20 - 20 x danger) of OMORI's frames (3 a tick here).
        if (shown && rate <= VERY_LOW && rate > 0) {
            beep -= 3;
            if (beep <= 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.LOW_HEALTH_BEEP.value(), 1, 0.5F));
                beep = 100 - (20 - 20 * danger);
            }
        } else {
            beep = 0;
        }
    }

    /** OMORI's frames, played as many as the time since the last draw. */
    private static void step() {
        long now = Util.getMillis();
        int frames = (int) Math.min(30, (now - lastMillis) * 60 / 1000);
        if (frames <= 0) {
            return;
        }
        lastMillis += frames * 1000L / 60;
        float speed = shown ? 4 + (5 - 5 * danger) : 0;
        for (int i = 0; i < frames; i++) {
            active = shown ? Math.min(active + 5, ACTIVE_MAX) : Math.max(active - 5, ACTIVE_MIN);
            change += side * speed;
            if (change >= SWING) {
                change = SWING;
                side = -1;
            } else if (change <= -SWING) {
                change = -SWING;
                side = 1;
            }
        }
    }

    private static void render(GuiGraphics graphics, DeltaTracker delta) {
        step();
        float opacity = (active + change) / 255F;
        if (opacity <= 0 || Minecraft.getInstance().options.hideGui) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, Mth.clamp(opacity, 0, 1));
        graphics.blit(VIGNETTE, 0, 0, graphics.guiWidth(), graphics.guiHeight(), 0, 0, 640, 480, 640, 480);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    /** boss_something_heartbeat, looping while the HEART is low, faster as it gets lower. */
    private static final class Heartbeat extends AbstractTickableSoundInstance {

        Heartbeat() {
            super(ModSounds.LOW_HEALTH_HEARTBEAT.value(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
            looping = true;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.4F;
            pitch = 1;
        }

        @Override
        public void tick() {
            if (!shown) {
                volume -= 0.05F;
                if (volume <= 0) {
                    stop();
                }
                return;
            }
            volume = 0.4F;
            pitch = 1 + 0.5F * (1 - danger);
        }
    }
}
