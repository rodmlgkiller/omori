package com.omori.omorimod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;

/**
 * A screen of the mod's own drawn as OMORI's menu is (OmoriMenuScreen): on OMORI's 640 x 480, as big as whole pixels let it
 * be and in the middle, with its windows and its letters, over the world as it is (with no world, over the title's view).
 * How strong an OMORI is (BalanceScreen) and what that opens.
 */
abstract class CanvasScreen extends Screen {

    static final int W = 640, H = 480, WHITE = 0xFFFFFFFF, GREY = 0xFF8C8C8C, YELLOW = 0xFFFFE65C;
    static final float TEXT = 1.25F;
    /** From one line of a longer text to the next. */
    static final int LEADING = 12;

    protected final Screen parent;
    private float scale = 1, originX, originY;

    CanvasScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    @Override
    protected void init() {
        double guiScale = minecraft.getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        scale = (float) (pixels / guiScale);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null) {
            renderPanorama(graphics, partialTick);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        draw(graphics);
        graphics.pose().popPose();
    }

    /** All of it, on the 640 x 480. */
    protected abstract void draw(GuiGraphics graphics);

    /** Where on it the mouse is. */
    protected final double canvasX(double mouseX) {
        return (mouseX - originX) / scale;
    }

    protected final double canvasY(double mouseY) {
        return (mouseY - originY) / scale;
    }

    /** For tests: that place of it, on the screen. */
    public final double[] place(double x, double y) {
        return new double[]{originX + x * scale, originY + y * scale};
    }

    /** Back to what it was opened from. */
    @Override
    public void onClose() {
        play(com.omori.omorimod.sound.ModSounds.MENU_CANCEL);
        minecraft.setScreen(parent);
    }

    // ---------------------------------------------------------------- words

    protected final void text(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(size, size, 1);
        graphics.drawString(font, OmoriMenuScreen.text(text.copy()), 0, 0, color, false);
        graphics.pose().popPose();
    }

    /** In as many lines as it needs for that room (or as there is room for), with air between them (OMORI's letters are tall). */
    protected final void wrapped(GuiGraphics graphics, Component text, float x, float y, int room, int color, float size) {
        for (FormattedCharSequence line : font.split(OmoriMenuScreen.text(text.copy()), (int) (room / size))) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(size, size, 1);
            graphics.drawString(font, line, 0, 0, color, false);
            graphics.pose().popPose();
            y += LEADING * size;
        }
    }

    /** ...a little smaller if it would be more lines than that. */
    protected final void wrapped(GuiGraphics graphics, Component text, float x, float y, int room, int color, float size, int lines) {
        while (size > 0.8F && font.split(OmoriMenuScreen.text(text.copy()), (int) (room / size)).size() > lines) {
            size -= 0.05F;
        }
        wrapped(graphics, text, x, y, room, color, size);
    }

    protected final void centred(GuiGraphics graphics, Component text, float x, float y, int color) {
        centred(graphics, text, x, y, color, TEXT);
    }

    protected final void centred(GuiGraphics graphics, Component text, float x, float y, int color, float size) {
        text(graphics, text, x - width(text, size) / 2F, y, color, size);
    }

    /** As big as the others, or as it fits. */
    protected final void fitted(GuiGraphics graphics, Component text, float x, float y, int room, int color) {
        fitted(graphics, text, x, y, room, color, TEXT);
    }

    protected final void fitted(GuiGraphics graphics, Component text, float x, float y, int room, int color, float most) {
        float size = Math.min(most, room / (float) Math.max(1, font.width(OmoriMenuScreen.text(text.copy()))));
        text(graphics, text, x, y + (most - size) * 4, color, size);
    }

    protected final int width(Component text, float size) {
        return Math.round(font.width(OmoriMenuScreen.text(text.copy())) * size);
    }

    /** A button's window and its name; the hand at it if it is pointed at. */
    protected final void button(GuiGraphics graphics, Component name, int x, int y, int w, int h, int color, boolean pointed) {
        OmoriMenuScreen.box(graphics, x, y, w, h);
        fitted(graphics, name, x + 37, y + h / 2F - 5, w - 46, color);
        if (pointed) {
            OmoriMenuScreen.hand(graphics, x + 4, y + h / 2F - 7, true);
        }
    }

    protected static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 1));
    }
}
