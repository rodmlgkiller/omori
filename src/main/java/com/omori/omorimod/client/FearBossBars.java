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
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * The fears' bars (SOMETHING IN THE DARK, IN THE WALLS, IN THE WATER), quiet, as OMORI's: the name in OMORI's font (white,
 * outlined in black) over OMORI's red HP bar, as full as its HEART. The bar is OMORI's enemy bar made longer as new
 * (textures/gui/enemy/fear_bar.png, by tools/FearBar), drawn pixel for pixel. At the top of the screen, where the
 * vanilla bar would be, one under another; a boss bar is one of theirs by its colour and notches
 * (SomethingMob#isFearBar).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class FearBossBars {

    private static final ResourceLocation BAR = OmoriSprites.rl("textures/gui/enemy/fear_bar.png");
    /** The bar: 240 x 12 (OMORI px), the full one over the empty one. */
    private static final int BAR_W = 240, BAR_H = 12;
    /** The name: OMORI's font, about as big as the vanilla bar's name; its gap to the bar. */
    private static final float TEXT_SCALE = 1.5F;
    private static final int NAME_GAP = 2;
    /** When a fear's bar was last drawn (Util.getMillis; the tests look). */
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
        int height = draw(graphics, boss.getName(), boss.getProgress(), graphics.guiWidth() / 2F, event.getY() - 9, scale());
        event.setIncrement(height + 4);
        lastDrawn = net.minecraft.Util.getMillis();
    }

    /** GUI px per OMORI px: whole screen pixels, about half the GUI's. */
    private static float scale() {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        return (float) (Math.max(1, Math.floor(guiScale * 0.5 + 0.5)) / guiScale);
    }

    /** One fear's name and bar, their top at {@code top} and centred on {@code middle} (GUI px); how high (GUI px). */
    static int draw(GuiGraphics graphics, Component name, float progress, float middle, float top, float scale) {
        Font font = Minecraft.getInstance().font;
        FormattedCharSequence shown = OmoriMenuScreen.text(name.copy()).getVisualOrderText();
        float nameW = font.width(shown) * TEXT_SCALE, nameH = 9 * TEXT_SCALE;
        graphics.pose().pushPose();
        graphics.pose().translate(middle, top, 0);
        graphics.pose().scale(scale, scale, 1);
        // The name: white, a black pixel round it (OMORI's text outline), over the bar's middle.
        graphics.pose().pushPose();
        graphics.pose().translate(-nameW / 2, 0, 0);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1);
        float px = 1 / TEXT_SCALE;
        for (int[] d : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
            graphics.pose().pushPose();
            graphics.pose().translate(d[0] * px, d[1] * px, 0);
            graphics.drawString(font, shown, 0, 0, 0xFF000000, false);
            graphics.pose().popPose();
        }
        graphics.pose().translate(0, 0, 1);
        graphics.drawString(font, shown, 0, 0, 0xFFFFFFFF, false);
        graphics.pose().popPose();
        // The bar: the empty one, then the full one as far as its HEART goes (OMORI's way: from the left, its outline too).
        int barY = Math.round(nameH) + NAME_GAP;
        RenderSystem.enableBlend();
        graphics.blit(BAR, -BAR_W / 2, barY, 0, BAR_H, BAR_W, BAR_H, BAR_W, BAR_H * 2);
        int full = Math.round(Mth.clamp(progress, 0, 1) * BAR_W);
        if (full > 0) {
            graphics.blit(BAR, -BAR_W / 2, barY, 0, 0, full, BAR_H, BAR_W, BAR_H * 2);
        }
        graphics.pose().popPose();
        return Mth.ceil((barY + BAR_H) * scale);
    }
}
