package com.omori.omorimod.client;

import com.omori.omorimod.network.RecyclePayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The RECYCLING MACHINE's list (recycle/RecycleMachine), in OMORI's windows like the MAILBOX's shop: its name, what it
 * asks for (OMORI's hand on one: how many it has of it, how many it wants; given all, greyed), the one chosen big, and
 * what is said in the message box below. X / ESC leaves.
 */
public class RecycleScreen extends Screen {

    private static final int W = 640, H = 480, ROW = 25, LIST_X = 10, LIST_Y = 67, LIST_W = 400;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF8C8C8C, YELLOW = 0xFFFFE65C;
    private static final float TEXT_SCALE = 1.4F;
    /** Rows shown at once (a long list scrolls with the hand). */
    private static final int VISIBLE = 8;

    private List<RecyclePayload.Entry> entries;
    private Component message;
    private int selected;
    private float scale = 1, originX, originY;
    private long messageStart;

    static {
        RecyclePayload.clientHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof RecycleScreen screen) {
                screen.update(payload);
            } else if (!payload.refresh()) {
                mc.setScreen(new RecycleScreen(payload));
                play(ModSounds.MENU_OPEN);
            }
        };
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    RecycleScreen(RecyclePayload payload) {
        super(Component.translatable("headspace.omori.recycle.name"));
        update(payload);
    }

    /** What it asks for, as it is now (kept up to date while open); what it says typed again only when it changes. */
    private void update(RecyclePayload payload) {
        entries = payload.entries();
        if (message == null || !payload.message().getString().equals(message.getString())) {
            message = payload.message();
            messageStart = net.minecraft.Util.getMillis();
        }
        selected = Math.max(0, Math.min(selected, entries.size() - 1));
        updates++;
    }

    /** For tests: how many times its list came (opened, then kept up to date). */
    public int updates;

    /** Closed: no more of it to be kept up to date. */
    @Override
    public void removed() {
        net.neoforged.neoforge.network.PacketDistributor.sendToServer(com.omori.omorimod.network.RecycleClosedPayload.INSTANCE);
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / W, height * guiScale / H);
        double pixels = fit >= 1 ? Math.floor(fit) : fit;
        scale = (float) (pixels / guiScale);
        originX = (width - W * scale) / 2;
        originY = (height - H * scale) / 2;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        // Its name.
        OmoriMenuScreen.box(graphics, 10, 11, 300, 54);
        text(graphics, title, 26, 30, WHITE);
        // What it asks for: VISIBLE rows of it, following the hand (arrows when there is more up or down).
        int top = Math.max(0, Math.min(selected - VISIBLE / 2, entries.size() - VISIBLE));
        OmoriMenuScreen.box(graphics, LIST_X, LIST_Y, LIST_W, VISIBLE * ROW + 20);
        if (top > 0) text(graphics, Component.literal("▲"), LIST_X + LIST_W / 2F, LIST_Y + 2, WHITE);
        if (top + VISIBLE < entries.size()) text(graphics, Component.literal("▼"), LIST_X + LIST_W / 2F, LIST_Y + VISIBLE * ROW + 7, WHITE);
        if (entries.isEmpty()) {
            text(graphics, Component.literal("-"), LIST_X + LIST_W / 2F, LIST_Y + 10 + (VISIBLE / 2) * ROW, GREY);
        }
        for (int i = top; i < Math.min(entries.size(), top + VISIBLE); i++) {
            RecyclePayload.Entry e = entries.get(i);
            int y = LIST_Y + 10 + (i - top) * ROW;
            boolean done = e.given() >= e.needed();
            graphics.pose().pushPose();
            graphics.pose().translate(LIST_X + 44, y + 2, 0);
            graphics.pose().scale(1.2F, 1.2F, 1);
            graphics.renderItem(e.item(), 0, 0);
            graphics.renderItemDecorations(font, e.item(), 0, 0, "");
            graphics.pose().popPose();
            text(graphics, e.name(), LIST_X + 72, y + 5, done ? GREY : WHITE);
            Component count = Component.literal(e.given() + "/" + e.needed());
            text(graphics, count, LIST_X + LIST_W - 16 - width(count), y + 5, done ? YELLOW : WHITE);
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LIST_X + 8, y + 6, true);
            }
        }
        // The one chosen, big.
        OmoriMenuScreen.box(graphics, 420, LIST_Y, 210, VISIBLE * ROW + 20);
        if (!entries.isEmpty()) {
            RecyclePayload.Entry e = entries.get(selected);
            graphics.pose().pushPose();
            graphics.pose().translate(525 - 36, LIST_Y + 30, 0);
            graphics.pose().scale(4.5F, 4.5F, 1);
            graphics.renderItem(e.item(), 0, 0);
            graphics.renderItemDecorations(font, e.item(), 0, 0, "");
            graphics.pose().popPose();
            Component name = e.name();
            text(graphics, name, 525 - width(name) / 2F, LIST_Y + 120, WHITE);
            Component count = Component.translatable("headspace.omori.recycle.count", e.given(), e.needed());
            text(graphics, count, 525 - width(count) / 2F, LIST_Y + 150, e.given() >= e.needed() ? YELLOW : WHITE);
        }
        graphics.pose().popPose();
        // What is said, in OMORI's message box.
        graphics.pose().pushPose();
        OmoriMessageBox.toBox(graphics);
        int typed = (int) ((net.minecraft.Util.getMillis() - messageStart) / 17);
        OmoriMessageBox.draw(graphics, null, message, typed, 1);
        graphics.pose().popPose();
    }

    private void text(GuiGraphics graphics, Component text, float x, float y, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1);
        graphics.drawString(font, OmoriMenuScreen.text(text.copy()), 0, 0, color, false);
        graphics.pose().popPose();
    }

    private int width(Component text) {
        return Math.round(font.width(OmoriMenuScreen.text(text.copy())) * TEXT_SCALE);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(1);
            case GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_ESCAPE -> {
                play(ModSounds.MENU_CANCEL);
                onClose();
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = (mouseX - originX) / scale, y = (mouseY - originY) / scale;
        int top = Math.max(0, Math.min(selected - VISIBLE / 2, entries.size() - VISIBLE));
        int row = (int) Math.floor((y - LIST_Y - 10) / ROW);
        row = row >= 0 && row < VISIBLE ? row + top : -1;
        if (x >= LIST_X && x < LIST_X + LIST_W && row >= 0 && row < entries.size() && row != selected) {
            selected = row;
            play(ModSounds.MENU_CURSOR);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void move(int d) {
        if (entries.isEmpty()) {
            return;
        }
        selected = Math.floorMod(selected + d, entries.size());
        play(ModSounds.MENU_CURSOR);
    }

    /** For tests: what it shows. */
    public List<RecyclePayload.Entry> entries() {
        return entries;
    }

    public Component message() {
        return message;
    }

    private static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 1));
    }
}
