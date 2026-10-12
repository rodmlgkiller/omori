package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * The fears' bars (SOMETHING IN THE DARK, IN THE WALLS, IN THE WATER) as OMORI shows an enemy (Omori Battle System's
 * Sprite_EnemyBattlerStatus): its box (system/enemy_box: a black field for the name over a grey panel), the name in
 * the middle of the field, under it OMORI's heart and the red bar over its dark one (system/enemy_box_gradients), as
 * full as its HEART. At the top of the screen, where the vanilla bar would be, one under another; a boss bar is one
 * of theirs by its colour and notches (SomethingMob#isFearBar).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearBossBars {

    private static final ResourceLocation BOX = OmoriSprites.rl("textures/gui/enemy/enemy_box.png");
    private static final ResourceLocation BAR = OmoriSprites.rl("textures/gui/enemy/enemy_box_gradients.png");
    private static final ResourceLocation HEART = OmoriSprites.rl("textures/gui/enemy/hp_icon.png");
    /** OMORI's box: 57 px high, its sides 7 px (the middle column stretched), as wide as the name + 20. */
    private static final int BOX_H = 57, SIDE = 7, NAME_H = 27;
    /** The bar (93 x 12: the full one over the empty one) and the heart before it (16 x 16). */
    private static final int BAR_W = 93, BAR_H = 12, HEART_SIZE = 16;
    /** A boss's box is at least this wide (OMORI's: 120), its bar as long as the box lets it be. */
    private static final int BOSS_MIN_W = 240;
    /** The name: OMORI's 24 px font. */
    private static final float TEXT_SCALE = 2F;
    /** When a fear's box was last drawn (Util.getMillis; the tests look). */
    public static long lastDrawn = Long.MIN_VALUE / 2;

    private FearBossBars() {
    }

    @SubscribeEvent
    public static void onBossBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        LerpingBossEvent boss = event.getBossEvent();
        if (!SomethingMob.isFearBar(boss.getColor(), boss.getOverlay())) {
            return;
        }
        event.setCanceled(true);
        GuiGraphics graphics = event.getGuiGraphics();
        float scale = scale();
        int height = draw(graphics, boss.getName(), boss.getProgress(), graphics.guiWidth() / 2F, event.getY() - 9, scale);
        event.setIncrement(height + 3);
        lastDrawn = net.minecraft.Util.getMillis();
    }

    /** GUI px per OMORI px: whole screen pixels, about half the GUI's (so it is about as big as OMORI's on its screen). */
    private static float scale() {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (Math.max(1, Math.floor(guiScale * 0.5 + 0.5)) / guiScale);
    }

    /** One box, its top at {@code top} and centred on {@code middle} (GUI px); how high it is (GUI px). */
    static int draw(GuiGraphics graphics, Component name, float progress, float middle, float top, float scale) {
        Font font = Minecraft.getInstance().font;
        Component shown = OmoriMenuScreen.text(name.copy());
        int nameW = Math.round(font.width(shown) * TEXT_SCALE);
        int w = Math.max(BOSS_MIN_W, nameW + 20);
        graphics.pose().pushPose();
        graphics.pose().translate(middle - w * scale / 2, top, 0);
        graphics.pose().scale(scale, scale, 1);
        RenderSystem.enableBlend();
        // The box: its left side, its middle column stretched, its right side.
        graphics.blit(BOX, 0, 0, 0, 0, SIDE, BOX_H, 15, BOX_H);
        graphics.blit(BOX, SIDE, 0, w - SIDE * 2, BOX_H, SIDE, 0, 1, BOX_H, 15, BOX_H);
        graphics.blit(BOX, w - SIDE, 0, SIDE + 1, 0, SIDE, BOX_H, 15, BOX_H);
        // The name, in the middle of the black field.
        graphics.pose().pushPose();
        graphics.pose().translate((w - nameW) / 2F, (NAME_H - 9 * TEXT_SCALE) / 2 + 2, 0);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1);
        graphics.drawString(font, shown, 0, 0, 0xFFFFFFFF, false);
        graphics.pose().popPose();
        // The heart and the bar under the name (as long as the box lets it be).
        int barW = Math.max(BAR_W, w - HEART_SIZE - 24);
        int x = (w - (barW + HEART_SIZE)) / 2;
        graphics.blit(HEART, x, BOX_H - (HEART_SIZE + 7), 0, 0, HEART_SIZE, HEART_SIZE, HEART_SIZE, HEART_SIZE);
        x += HEART_SIZE;
        int barY = BOX_H - (BAR_H + 9);
        graphics.pose().pushPose();
        graphics.pose().translate(x, barY, 0);
        graphics.pose().scale(barW / (float) BAR_W, 1, 1);
        graphics.blit(BAR, 0, 0, 0, BAR_H, BAR_W, BAR_H, BAR_W, BAR_H * 2);
        int full = Math.round(Mth.clamp(progress, 0, 1) * BAR_W);
        if (full > 0) {
            graphics.blit(BAR, 0, 0, 0, 0, full, BAR_H, BAR_W, BAR_H * 2);
        }
        graphics.pose().popPose();
        graphics.pose().popPose();
        return Mth.ceil(BOX_H * scale);
    }
}
