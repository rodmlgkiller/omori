package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.Charm;
import com.omori.omorimod.charm.Charms;
import com.omori.omorimod.headspace.DaddyLongLegs;
import com.omori.omorimod.network.DaddyMenuPayload;
import com.omori.omorimod.network.DaddyRequestPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

/**
 * What can be asked of DADDY LONGLEGS (headspace/DaddyLongLegs, DaddyMenuPayload), as BLACK SPACE would show it: all black,
 * OMORI's windows, its letters slipping into the glitch's now and then, its rows twitching, static over it. Each CHARM he
 * can find, and each lost thing (as many as there are), with how long he would take; the one the hand is on, its words
 * (a CHARM's), how many of it (← →; shift: ten at a time) and how long for them. Z asks for it (he says goodbye), X leaves.
 * What an OMORI's PASSIVE CLEANUP took (tvgirl/PassiveCleanup): "(cleanup)" by its name, in TV GIRL's pink; for one he is
 * quicker for (DaddyLongLegs.fast), its times (a quarter of them, as sent) in that pink, the "quicker" sign by the one asked.
 */
public class DaddyScreen extends Screen {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".daddy.menu.";
    private static final int W = 640, H = 480, ROW = 30, ROWS = 9, LIST_X = 20, LIST_Y = 62, LIST_W = 600;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF9A9A9A, RED = 0xFFFF2B4E, CYAN = 0xFF2BF6FF;
    /** TV GIRL's pink (her "(cleanup)" mark, the times she sped up), and it dimmed (a row the hand is not on). */
    private static final int PINK = 0xFFFF6EC7, PINK_DIM = 0xFFB23C8E;
    private static final String CLEANUP = "(cleanup)";
    private static final float TEXT = 1.35F;
    private static final String GLYPHS = "#$%&@!?/\\|<>*+=~^_0123456789";

    private final List<DaddyMenuPayload.Entry> entries;
    /** Whether he is quicker for this OMORI (its times as sent are a quarter already). */
    private final boolean fast;
    private int selected;
    private long how = 1;
    private float scale = 1, originX, originY;

    static {
        DaddyMenuPayload.clientHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            mc.setScreen(new DaddyScreen(payload.entries(), payload.fast()));
            play(ModSounds.MENU_OPEN);
        };
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    DaddyScreen(List<DaddyMenuPayload.Entry> entries, boolean fast) {
        super(Component.translatable(KEY + "title"));
        this.entries = entries;
        this.fast = fast;
    }

    /** How long (ticks) he takes for {@code how} of that one. */
    static long ticks(DaddyMenuPayload.Entry e, long how) {
        return e.kind() == DaddyLongLegs.CHARM ? e.oneTicks() : DaddyLongLegs.scaled(e.oneTicks(), how);
    }

    /** Ticks as hours, minutes, seconds. */
    static String clock(long ticks) {
        long s = (ticks + 19) / 20;
        return String.format(java.util.Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
    }

    /** Its name: a CHARM's, or the thing's. */
    static Component name(DaddyMenuPayload.Entry e) {
        if (e.kind() == DaddyLongLegs.CHARM) {
            Charm charm = Charms.get(e.charm());
            return Component.literal(charm == null ? e.charm() : charm.name());
        }
        return e.item().getHoverName();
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
        long now = Util.getMillis();
        graphics.fill(0, 0, width, height, 0xF2000000);
        graphics.pose().pushPose();
        graphics.pose().translate(originX, originY, 0);
        graphics.pose().scale(scale, scale, 1);
        Random r = new Random(now / 60);
        // The title.
        OmoriMenuScreen.box(graphics, 20, 14, 600, 40);
        Component title = glitchy(Component.translatable(KEY + "title").getString(), now, 1);
        text(graphics, title, 320 - width(title) / 2F + twitch(r), 26, WHITE);
        // What can be asked: ROWS of it, following the hand.
        int top = Math.max(0, Math.min(selected - ROWS / 2, entries.size() - ROWS));
        OmoriMenuScreen.box(graphics, LIST_X, LIST_Y, LIST_W, ROWS * ROW + 16);
        if (top > 0) text(graphics, Component.literal("▲"), LIST_X + LIST_W / 2F, LIST_Y + 1, WHITE);
        if (top + ROWS < entries.size()) text(graphics, Component.literal("▼"), LIST_X + LIST_W / 2F, LIST_Y + ROWS * ROW + 5, WHITE);
        for (int i = top; i < Math.min(entries.size(), top + ROWS); i++) {
            DaddyMenuPayload.Entry e = entries.get(i);
            int y = LIST_Y + 9 + (i - top) * ROW;
            float dx = r.nextFloat() < 0.05F ? twitch(r) * 3 : 0;
            if (e.kind() == DaddyLongLegs.CHARM) {
                // (A CHARM: a little diamond for it.)
                int cx = (int) (LIST_X + 52 + dx), cy = y + 11;
                for (int k = 0; k < 6; k++) graphics.fill(cx - k, cy - 6 + k, cx + k + 1, cy - 5 + k, WHITE);
                for (int k = 0; k < 6; k++) graphics.fill(cx - 5 + k, cy + k, cx + 6 - k, cy + k + 1, WHITE);
            } else {
                graphics.pose().pushPose();
                graphics.pose().translate(LIST_X + 42 + dx, y + 1, 0);
                graphics.pose().scale(1.25F, 1.25F, 1);
                graphics.renderItem(e.item(), 0, 0);
                graphics.pose().popPose();
            }
            Component name = glitchy(name(e).getString(), now, i + 7);
            text(graphics, name, LIST_X + 74 + dx, y + 5, WHITE);
            if (e.cleanup()) {
                text(graphics, Component.literal(CLEANUP), LIST_X + 74 + dx + width(name) + 8, y + 5, PINK);
            }
            if (e.kind() == DaddyLongLegs.ITEM) {
                Component count = Component.literal("x" + e.count());
                text(graphics, count, LIST_X + 440 - width(count) + dx, y + 5, GREY);
            }
            Component time = Component.literal(clock(ticks(e, i == selected ? how : 1)));
            text(graphics, time, LIST_X + LIST_W - 14 - width(time) + dx, y + 5, fast ? i == selected ? PINK : PINK_DIM : i == selected ? WHITE : GREY);
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LIST_X + 8, y + 6, true);
            }
        }
        // The one the hand is on: what it is, how many of it, how long.
        OmoriMenuScreen.box(graphics, 20, 356, 600, 110);
        if (!entries.isEmpty()) {
            DaddyMenuPayload.Entry e = entries.get(selected);
            Component named = glitchy(name(e).getString(), now, 3);
            text(graphics, named, 34, 366, WHITE);
            if (e.cleanup()) {
                text(graphics, Component.literal(CLEANUP), 34 + width(named) + 8, 366, PINK);
            }
            if (e.kind() == DaddyLongLegs.CHARM) {
                Charm charm = Charms.get(e.charm());
                if (charm != null) {
                    text(graphics, glitchy(com.omori.omorimod.stats.StatWords.gives(charm.effect(), net.minecraft.client.Minecraft.getInstance().player), now, 4), 34, 392, GREY);
                }
            } else {
                Component many = Component.literal("◀ " + how + " / " + e.count() + " ▶");
                text(graphics, many, 34, 392, how > 1 ? WHITE : GREY);
            }
            Component time = glitchy(Component.translatable(KEY + "time", clock(ticks(e, how))).getString(), now, 5);
            text(graphics, time, 606 - width(time), 392, fast ? PINK : WHITE);
            if (fast) {
                // (The "quicker" sign before it, twice its size: two plain arrows.)
                com.mojang.blaze3d.systems.RenderSystem.enableBlend();
                graphics.setColor(1, 0x6E / 255F, 0xC7 / 255F, 1);
                graphics.blit(DaddyLongLegsRenderer.FAST, 606 - width(time) - 30, 389, 22, 18, 0, 0, DaddyLongLegsRenderer.FAST_W, DaddyLongLegsRenderer.FAST_H,
                        DaddyLongLegsRenderer.FAST_W, DaddyLongLegsRenderer.FAST_H);
                graphics.setColor(1, 1, 1, 1);
            }
            text(graphics, Component.translatable(KEY + "keys"), 34, 432, GREY);
        }
        graphics.pose().popPose();
        staticOver(graphics, r);
    }

    /** Its static: specks of the glitch's colours, now and then a band torn across. */
    private void staticOver(GuiGraphics graphics, Random r) {
        for (int i = 0; i < 160; i++) {
            int x = r.nextInt(Math.max(1, width)), y = r.nextInt(Math.max(1, height)), s = 1 + r.nextInt(2);
            int c = switch (r.nextInt(5)) {
                case 0 -> 0x60FF2B4E;
                case 1 -> 0x602BF6FF;
                default -> 0x40FFFFFF;
            };
            graphics.fill(x, y, x + s, y + s, c);
        }
        if (r.nextFloat() < 0.12F) {
            int y = r.nextInt(Math.max(1, height)), h = 1 + r.nextInt(4);
            graphics.fill(0, y, width, y + h, r.nextBoolean() ? 0x50FF2B4E : 0x502BF6FF);
        }
    }

    private static float twitch(Random r) {
        return r.nextFloat() < 0.15F ? r.nextInt(3) - 1 : 0;
    }

    /** {@code plain}, a letter of it slipping into the glitch's now and then (a new way every 120 ms). */
    private static Component glitchy(String plain, long millis, int salt) {
        Random r = new Random(millis / 120 * 31 + salt * 7919L + plain.hashCode());
        boolean burst = r.nextFloat() < 0.06F;
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < plain.length(); i++) {
            char c = plain.charAt(i);
            out.append(c != ' ' && r.nextFloat() < (burst ? 0.3F : 0.03F) ? GLYPHS.charAt(r.nextInt(GLYPHS.length())) : c);
        }
        return Component.literal(out.toString());
    }

    private void text(GuiGraphics graphics, Component text, float x, float y, int color) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(TEXT, TEXT, 1);
        graphics.drawString(font, OmoriMenuScreen.text(text.copy()), 0, 0, color, false);
        graphics.pose().popPose();
    }

    private int width(Component text) {
        return Math.round(font.width(OmoriMenuScreen.text(text.copy())) * TEXT);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> move(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> move(1);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> many(shift ? -10 : -1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> many(shift ? 10 : 1);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> ask();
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
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        move(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = (mouseX - originX) / scale, y = (mouseY - originY) / scale;
        int top = Math.max(0, Math.min(selected - ROWS / 2, entries.size() - ROWS));
        int row = (int) Math.floor((y - LIST_Y - 9) / ROW);
        row = row >= 0 && row < ROWS ? row + top : -1;
        if (x >= LIST_X && x < LIST_X + LIST_W && row >= 0 && row < entries.size()) {
            if (row == selected) {
                ask();
            } else {
                choose(row);
                play(ModSounds.MENU_CURSOR);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void move(int d) {
        if (entries.isEmpty()) return;
        choose(Math.floorMod(selected + d, entries.size()));
        play(ModSounds.MENU_CURSOR);
    }

    /** For tests too: the hand on that one (how many: one). */
    public void choose(int row) {
        selected = row;
        how = 1;
    }

    /** For tests too: as many of it as {@code d} more (or fewer), at least one, at most all of it. */
    public void many(long d) {
        if (entries.isEmpty()) return;
        DaddyMenuPayload.Entry e = entries.get(selected);
        long was = how;
        how = Math.max(1, Math.min(e.count(), how + d));
        if (how != was) play(ModSounds.MENU_CURSOR);
    }

    /** For tests too: it asked for (he says goodbye). */
    public void ask() {
        if (entries.isEmpty()) return;
        DaddyMenuPayload.Entry e = entries.get(selected);
        play(ModSounds.MENU_SELECT);
        PacketDistributor.sendToServer(new DaddyRequestPayload(e.kind(), e.charm(), e.item(), how));
        onClose();
    }

    public boolean fast() {
        return fast;
    }

    public List<DaddyMenuPayload.Entry> entries() {
        return entries;
    }

    private static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 1));
    }
}
