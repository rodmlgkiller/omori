package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;

/**
 * The EMOTION CHART looked at (OMORI's common event "Emotions Guide"): a page turned, HERO's drawing (its picture
 * emotions_guide, OMORI's whole 640 x 480 screen) coming in over the world for half a second; any of the menu's keys or a
 * click, and it goes as it came, back to where it was looked at from (the POCKET, or the world).
 */
public class EmotionChartScreen extends Screen {

    private static final ResourceLocation PICTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/gui/emotion_chart.png");
    private static final int W = 640, H = 480;
    /** Coming and going: OMORI's 30 frames of its 60 a second. */
    private static final float FADE_MS = 500;

    @Nullable
    private final Screen from;
    private final long start = Util.getMillis();
    private long closing = -1;

    public EmotionChartScreen(@Nullable Screen from) {
        super(Component.translatable("item." + OmoriMod.MOD_ID + ".emotion_chart"));
        this.from = from;
    }

    /** Looked at, from that screen (none: the world). */
    public static void open(@Nullable Screen from) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new EmotionChartScreen(from));
        mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.EMOTION_CHART_PAGE.value(), 1, 0.9F));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** How much of it is seen now (0 to 1). */
    public float shown() {
        long now = Util.getMillis();
        float in = Mth.clamp((now - start) / FADE_MS, 0, 1);
        return closing < 0 ? in : Math.min(in, 1 - Mth.clamp((now - closing) / FADE_MS, 0, 1));
    }

    @Override
    public void tick() {
        if (closing >= 0 && Util.getMillis() - closing >= FADE_MS) {
            Minecraft.getInstance().setScreen(from);
        }
    }

    private boolean leave() {
        if (closing < 0) {
            closing = Util.getMillis();
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        return leave();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return leave();
    }

    @Override
    public void onClose() {
        leave();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Whole screen pixels per OMORI pixel when the window is big enough, else just fit it (as the menu).
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        float unit = (float) ((fit >= 1 ? Math.floor(fit) : fit) / guiScale);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, shown());
        graphics.pose().pushPose();
        graphics.pose().translate((width - W * unit) / 2, (height - H * unit) / 2, 0);
        graphics.pose().scale(unit, unit, 1);
        graphics.blit(PICTURE, 0, 0, 0, 0, W, H, W, H);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }
}
