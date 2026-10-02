package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
    /** Text baseline row inside the slot, so 7-pixel digits sit in the middle of the fill. */
    private static final int TEXT_Y = 3;

    enum Bar {
        HEART(926, 926, 12),
        JUICE(945, 944, 14);

        final int fillV;
        final int iconV;
        final int iconH;

        Bar(int fillV, int iconV, int iconH) {
            this.fillV = fillV;
            this.iconV = iconV;
            this.iconH = iconH;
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

    /** "current/max" in the OMORI font (no shadow, like in OMORI), centered on the slot at (x, y). */
    static void drawValue(GuiGraphics graphics, int x, int y, int current, int max) {
        Font font = Minecraft.getInstance().font;
        Component text = Component.literal(current + "/" + max).withStyle(style -> style.withFont(OmoriFont.ID));
        graphics.drawString(font, text, x + (SLOT_W - font.width(text)) / 2, y + TEXT_Y, 0xFFFFFFFF, false);
    }

    /** Slot + fill + value. */
    static void drawBar(GuiGraphics graphics, Bar bar, int x, int y, float ratio, int current, int max, boolean drawSlot) {
        if (drawSlot) {
            drawSlot(graphics, x, y);
        }
        drawFill(graphics, bar, x, y, ratio);
        drawValue(graphics, x, y, current, max);
    }
}
