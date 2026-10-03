package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Shared OMORI UI sprites (all from combat.png) and helpers, drawn in sprite pixels. */
final class OmoriSprites {

    static final ResourceLocation COMBAT = rl("textures/combat.png");
    static final int COMBAT_W = 1472, COMBAT_H = 1389;

    /** Black rounded slot of a bar (same shape as the ones in the portrait frame). */
    static final int SLOT_W = 84, SLOT_H = 14;
    private static final int[] SLOT_ROW_INSET = {4, 2, 1, 1, 0, 0, 0, 0, 0, 0, 1, 1, 2, 4};
    /** The 81x12 fill sits 1 pixel inside the slot. */
    static final int FILL_X = 1, FILL_Y = 1;
    private static final int FILL_U = 50, FILL_W = 81, FILL_H = 12;
    private static final int ICON_U = 30, ICON_W = 14;
    /** Text row inside the slot, so the 8-pixel digits sit in the middle of the fill. */
    private static final int TEXT_Y = 3;
    /** Gap between the end of the numbers and the right end of the slot, as in OMORI. */
    private static final int TEXT_RIGHT_PADDING = 5;
    private static final int FULL_BRIGHT = 0xF000F0;
    /** Text baseline inside a line (Minecraft puts it 7 units below the top). */
    private static final float BASELINE = 7;
    /** omori_game.ttf: "/" is 55 units tall against 43 for the digits. */
    private static final float SLASH_SCALE = 43f / 55;

    enum Bar {
        // Outline = the fill's average colour at half brightness: what OMORI's 50% black text outline looks like on it.
        HEART(926, 926, 12, 0xFF7B050B),
        JUICE(945, 944, 14, 0xFF0D5853);

        final int fillV;
        final int iconV;
        final int iconH;
        final int textOutline;

        Bar(int fillV, int iconV, int iconH, int textOutline) {
            this.fillV = fillV;
            this.iconV = iconV;
            this.iconH = iconH;
            this.textOutline = textOutline;
        }
    }

    private OmoriSprites() {
    }

    static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, path);
    }

    /** Heart / drop icon, vertically centered in a {@link #SLOT_H}-tall row starting at y. */
    static void drawIcon(GuiGraphics graphics, Bar bar, int x, int y) {
        graphics.blit(COMBAT, x, y + (SLOT_H - bar.iconH) / 2, ICON_U, bar.iconV, ICON_W, bar.iconH, COMBAT_W, COMBAT_H);
    }

    static void drawSlot(GuiGraphics graphics, int x, int y) {
        for (int row = 0; row < SLOT_H; row++) {
            int inset = SLOT_ROW_INSET[row];
            graphics.fill(x + inset, y + row, x + SLOT_W - inset, y + row + 1, 0xFF000000);
        }
    }

    /** Fill of a slot at (x, y), shrinking from the right like in OMORI. */
    static void drawFill(GuiGraphics graphics, Bar bar, int x, int y, float ratio) {
        int width = Math.round(FILL_W * Mth.clamp(ratio, 0, 1));
        if (width > 0) {
            graphics.blit(COMBAT, x + FILL_X, y + FILL_Y, FILL_U, bar.fillV, width, FILL_H, COMBAT_W, COMBAT_H);
        }
    }

    /** "current/max" like OMORI draws it: white, OMORI font, dark 1-pixel outline, right-aligned in the slot at (x, y). */
    static void drawValue(GuiGraphics graphics, Bar bar, int x, int y, int current, int max) {
        Font font = Minecraft.getInstance().font;
        FormattedCharSequence currentText = omoriText(String.valueOf(current));
        FormattedCharSequence slash = omoriText("/");
        FormattedCharSequence maxText = omoriText(String.valueOf(max));

        float textY = y + TEXT_Y;
        float maxX = x + SLOT_W - TEXT_RIGHT_PADDING - font.width(maxText);
        float slashX = maxX - font.width(slash) * SLASH_SCALE;
        float currentX = slashX - font.width(currentText);
        drawOutlined(graphics, font, currentText, currentX, textY, bar);
        drawOutlined(graphics, font, maxText, maxX, textY, bar);

        // The font's "/" sticks out above the digits; OMORI's is as tall as them, so shrink it around the baseline.
        PoseStack pose = graphics.pose();
        pose.pushPose();
        pose.translate(slashX, textY + BASELINE, 0);
        pose.scale(SLASH_SCALE, SLASH_SCALE, 1);
        drawOutlined(graphics, font, slash, 0, -BASELINE, bar);
        pose.popPose();
        graphics.flush();
    }

    private static FormattedCharSequence omoriText(String text) {
        return Component.literal(text).withStyle(style -> style.withFont(OmoriFont.ID)).getVisualOrderText();
    }

    private static void drawOutlined(GuiGraphics graphics, Font font, FormattedCharSequence text, float x, float y, Bar bar) {
        font.drawInBatch8xOutline(text, x, y, 0xFFFFFFFF, bar.textOutline,
                graphics.pose().last().pose(), graphics.bufferSource(), FULL_BRIGHT);
    }

    /** Slot + fill + value. */
    static void drawBar(GuiGraphics graphics, Bar bar, int x, int y, float ratio, int current, int max, boolean drawSlot) {
        if (drawSlot) {
            drawSlot(graphics, x, y);
        }
        drawFill(graphics, bar, x, y, ratio);
        drawValue(graphics, bar, x, y, current, max);
    }
}
