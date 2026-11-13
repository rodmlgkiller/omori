package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.popup.Popup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/** Shared OMORI UI sprites (all from combat.png) and helpers, drawn in sprite pixels through a {@link SpriteSink}. */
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
    /** Icon, 2-pixel gap, slot: a full bar is this wide. */
    static final int ICON_SPACE = 16;
    static final int BAR_W = ICON_SPACE + SLOT_W;
    /** Text row inside the slot, so the 8-pixel digits sit in the middle of the fill. */
    private static final int TEXT_Y = 3;
    /** Gap between the end of the numbers and the right end of the slot, as in OMORI. */
    private static final int TEXT_RIGHT_PADDING = 5;

    // Damage props: 4 rows of digits 0-9 (red, green, purple, orange; same order as Popup) and the MISS... text.
    private static final int[] DIGIT_U = {978, 1012, 1042, 1073, 1104, 1137, 1169, 1202, 1232, 1265};
    private static final int[] DIGIT_W = {25, 20, 24, 27, 28, 28, 26, 26, 28, 27};
    private static final int[] DIGIT_ROW_V = {1157, 1205, 1247, 1295};
    static final int DIGIT_H = 38;
    private static final int MISS_U = 974, MISS_V = 1346, MISS_W = 62, MISS_H = 19;
    /** textures/crit_digits.png: the red digits row, more saturated, starting at combat.png u = 970. */
    static final ResourceLocation CRIT_DIGITS = rl("textures/crit_digits.png");
    private static final int CRIT_DIGITS_U0 = 970, CRIT_DIGITS_W = 325;
    /** textures/grey_digits.png: the same strip in grey (a mistimed cut's damage, Popup.HP_WEAK; tools/GreyDigits). */
    static final ResourceLocation GREY_DIGITS = rl("textures/grey_digits.png");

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
    static void drawIcon(SpriteSink sink, Bar bar, int x, int y) {
        sink.sprite(x, y + (SLOT_H - bar.iconH) / 2, ICON_U, bar.iconV, ICON_W, bar.iconH);
    }

    static void drawSlot(SpriteSink sink, int x, int y) {
        for (int row = 0; row < SLOT_H; row++) {
            int inset = SLOT_ROW_INSET[row];
            sink.fill(x + inset, y + row, x + SLOT_W - inset, y + row + 1, 0xFF000000);
        }
    }

    /** Fill of a slot at (x, y), shrinking from the right like in OMORI. */
    static void drawFill(SpriteSink sink, Bar bar, int x, int y, float ratio) {
        int width = Math.round(FILL_W * Mth.clamp(ratio, 0, 1));
        if (width > 0) {
            sink.sprite(x + FILL_X, y + FILL_Y, FILL_U, bar.fillV, width, FILL_H);
        }
    }

    /** "current/max" like OMORI draws it: white, OMORI font, dark 1-pixel outline, right-aligned in the slot at (x, y). */
    static void drawValue(SpriteSink sink, Bar bar, int x, int y, int current, int max) {
        Font font = Minecraft.getInstance().font;
        FormattedCharSequence text = Component.literal(current + "/" + max)
                .withStyle(style -> style.withFont(OmoriFont.BARS_ID)).getVisualOrderText();
        sink.outlinedText(text, x + SLOT_W - TEXT_RIGHT_PADDING - font.width(text), y + TEXT_Y, 0xFFFFFFFF, bar.textOutline);
    }

    /** Slot + fill + value. */
    static void drawBar(SpriteSink sink, Bar bar, int x, int y, float ratio, int current, int max, boolean drawSlot) {
        if (drawSlot) {
            drawSlot(sink, x, y);
        }
        drawFill(sink, bar, x, y, ratio);
        drawValue(sink, bar, x, y, current, max);
    }

    /** Icon + slot + fill + value, {@link #BAR_W} x {@link #SLOT_H}. */
    static void drawFullBar(SpriteSink sink, Bar bar, int x, int y, float ratio, int current, int max) {
        drawIcon(sink, bar, x, y);
        drawBar(sink, bar, x + ICON_SPACE, y, ratio, current, max, true);
    }

    /** A damage prop (number in its colour, or MISS...), horizontally centered on centerX, bottom edge at bottomY. */
    static void drawPopup(SpriteSink sink, Popup popup, int amount, int centerX, int bottomY) {
        if (popup == Popup.MISS) {
            sink.sprite(centerX - MISS_W / 2, bottomY - MISS_H, MISS_U, MISS_V, MISS_W, MISS_H);
            return;
        }
        String digits = String.valueOf(Math.max(0, amount));
        int width = 0;
        for (char c : digits.toCharArray()) {
            width += DIGIT_W[c - '0'];
        }
        int x = centerX - width / 2;
        // (A critical hit's and a mistimed cut's: strips of their own, the red row's digits where it has them.)
        ResourceLocation own = popup == Popup.HP_CRITICAL ? CRIT_DIGITS : popup == Popup.HP_WEAK ? GREY_DIGITS : null;
        int v = own != null ? 0 : DIGIT_ROW_V[popup.ordinal()];
        for (char c : digits.toCharArray()) {
            int digit = c - '0';
            if (own != null) {
                sink.sprite(own, CRIT_DIGITS_W, DIGIT_H, x, bottomY - DIGIT_H, DIGIT_U[digit] - CRIT_DIGITS_U0, v,
                        DIGIT_W[digit], DIGIT_H);
            } else {
                sink.sprite(x, bottomY - DIGIT_H, DIGIT_U[digit], v, DIGIT_W[digit], DIGIT_H);
            }
            x += DIGIT_W[digit];
        }
    }
}
