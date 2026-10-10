package com.omori.omorimod.client;

import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;

/**
 * The skip button of OMORI's WHITE SPACE scenes (its arrival, being taken back there): an OMORI window at the bottom
 * right with a white fast-forward arrow (yellow under the mouse), fading in once the scene has gone on a moment.
 */
public final class SkipButton {

    /** Its size and its gap to the screen's corner, in GUI units. */
    private static final int W = 30, H = 20, GAP = 8;
    /** It fades in over this long (ms), after this long. */
    private static final long SHOW_AFTER = 600, FADE_IN = 400;

    private final long shownAt = net.minecraft.Util.getMillis();

    private int x(int width) {
        return width - W - GAP;
    }

    private int y(int height) {
        return height - H - GAP;
    }

    private boolean over(double mouseX, double mouseY, int width, int height) {
        return mouseX >= x(width) && mouseX < x(width) + W && mouseY >= y(height) && mouseY < y(height) + H;
    }

    private float alpha() {
        return Mth.clamp((net.minecraft.Util.getMillis() - shownAt - SHOW_AFTER) / (float) FADE_IN, 0, 1);
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, int width, int height) {
        float alpha = alpha();
        if (alpha <= 0) {
            return;
        }
        int a = Math.round(alpha * 255) << 24;
        int x = x(width), y = y(height);
        graphics.fill(x, y, x + W, y + H, a | 0xFFFFFF);
        graphics.fill(x + 2, y + 2, x + W - 2, y + H - 2, a);
        int color = a | (over(mouseX, mouseY, width, height) ? OmoriMessageBox.YELLOW : 0xFFFFFF);
        // ▶▶: two triangles, 6 wide and 9 high, side by side.
        int top = y + (H - 9) / 2, left = x + (W - 14) / 2;
        for (int i = 0; i < 5; i++) {
            int rowTop = top + i, rowBottom = top + 9 - i;
            graphics.fill(left + i, rowTop, left + i + 1, rowBottom, color);
            graphics.fill(left + 7 + i, rowTop, left + 8 + i, rowBottom, color);
        }
    }

    /** A click on it (only once it shows). */
    public boolean clicked(double mouseX, double mouseY, int width, int height) {
        if (alpha() < 0.5F || !over(mouseX, mouseY, width, height)) {
            return false;
        }
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MENU_SELECT.value(), 1, 0.8F));
        return true;
    }
}
