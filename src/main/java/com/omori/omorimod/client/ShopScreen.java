package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.clams.ClamsUtil;
import com.omori.omorimod.network.ShopBuyPayload;
import com.omori.omorimod.network.ShopPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * The MAILBOX's shop, like OMORI's (Omori Item Shop): the shop's name, its things with their prices and how many are
 * left (OMORI's hand on the one chosen), the CLAMS, and what is said in the message box below ("... On a closer
 * look, there is no one inside.", or "Mari?" telling OMORI off). Z takes the one chosen, X / ESC leaves.
 */
public class ShopScreen extends Screen {

    private static final String KEY = "headspace." + OmoriMod.MOD_ID + ".mailbox.";
    private static final ResourceLocation CLAM_ICON = OmoriSprites.rl("textures/gui/clams.png");
    private static final int W = 640, H = 480, ROW = 25, LIST_X = 10, LIST_Y = 67, LIST_W = 400;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF8C8C8C, YELLOW = 0xFFFFE65C;
    private static final float TEXT_SCALE = 1.4F;
    /** Rows of things shown (the message box below covers more). */
    private static final int VISIBLE = 5;

    private String shop = ShopPayload.MAILBOX;
    private Component title = Component.literal("MAILBOX");
    private List<ShopPayload.Entry> entries;
    private Component message;
    private boolean mari;
    private int selected;
    private float scale = 1, originX, originY;
    private long messageStart;

    static {
        ShopPayload.clientHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof ShopScreen shop) {
                shop.update(payload);
            } else {
                mc.setScreen(new ShopScreen(payload));
                play(ModSounds.MENU_OPEN);
            }
        };
    }

    /** (Loads the class, so the payload's handler is set.) */
    public static void init0() {
    }

    ShopScreen(ShopPayload payload) {
        super(Component.literal("MAILBOX"));
        update(payload);
    }

    private void update(ShopPayload payload) {
        shop = payload.shop();
        title = payload.title();
        entries = payload.entries();
        message = payload.message();
        mari = payload.mari();
        messageStart = net.minecraft.Util.getMillis();
        selected = Math.min(selected, entries.size() - 1);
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
        // The shop's name.
        OmoriMenuScreen.box(graphics, 10, 11, 200, 54);
        text(graphics, title, 26, 30, WHITE);
        // Its things: VISIBLE rows of them, following the hand (arrows when there are more up or down).
        int top = Math.max(0, Math.min(selected - VISIBLE / 2, entries.size() - VISIBLE));
        OmoriMenuScreen.box(graphics, LIST_X, LIST_Y, LIST_W, VISIBLE * ROW + 20);
        if (top > 0) text(graphics, Component.literal("▲"), LIST_X + LIST_W / 2F, LIST_Y + 2, WHITE);
        if (top + VISIBLE < entries.size()) text(graphics, Component.literal("▼"), LIST_X + LIST_W / 2F, LIST_Y + VISIBLE * ROW + 7, WHITE);
        for (int i = top; i < Math.min(entries.size(), top + VISIBLE); i++) {
            ShopPayload.Entry e = entries.get(i);
            int y = LIST_Y + 10 + (i - top) * ROW;
            boolean none = e.stock() <= 0;
            graphics.pose().pushPose();
            graphics.pose().translate(LIST_X + 44, y + 2, 0);
            graphics.pose().scale(1.2F, 1.2F, 1);
            graphics.renderItem(e.item(), 0, 0);
            graphics.pose().popPose();
            text(graphics, e.item().getHoverName(), LIST_X + 72, y + 5, none ? GREY : WHITE);
            Component price = Component.literal(String.valueOf(e.price()));
            text(graphics, price, LIST_X + LIST_W - 120 - width(price), y + 5, none ? GREY : e.price() == 0 ? YELLOW : WHITE);
            RenderSystem.enableBlend();
            graphics.blit(CLAM_ICON, LIST_X + LIST_W - 112, y + 2, 0, 0, 20, 20, 20, 20);
            text(graphics, Component.literal("x" + e.stock()), LIST_X + LIST_W - 70, y + 5, none ? GREY : WHITE);
            if (i == selected) {
                OmoriMenuScreen.hand(graphics, LIST_X + 8, y + 6, true);
            }
        }
        // The CLAMS.
        OmoriMenuScreen.box(graphics, 420, 67, 210, 40);
        RenderSystem.enableBlend();
        graphics.blit(CLAM_ICON, 620 - 32, 71, 0, 0, 32, 32, 32, 32);
        Component clams = Component.literal(String.valueOf(ClamsUtil.get(Minecraft.getInstance().player)));
        text(graphics, clams, 620 - 36 - width(clams), 79, WHITE);
        // What it is, and does (POCKET's words for it): under the list, between the speaker's name and "Mari?"'s face.
        if (!entries.isEmpty()) {
            OmoriMenuScreen.box(graphics, 120, LIST_Y + VISIBLE * ROW + 24, 290, 34);
            com.omori.omorimod.pocket.PocketItem item = com.omori.omorimod.pocket.PocketItem.byItem(entries.get(selected).item().getItem());
            graphics.pose().pushPose();
            graphics.pose().translate(128, LIST_Y + VISIBLE * ROW + 29, 0);
            graphics.pose().scale(1.05F, 1.05F, 1);
            Component about = item == null ? entries.get(selected).item().getHoverName()
                    : item.description().copy().append(" ").append(item.effect());
            graphics.drawWordWrap(font, OmoriMenuScreen.text(about.copy()), 0, 0, 262, WHITE);
            graphics.pose().popPose();
        }
        graphics.pose().popPose();
        // What is said, in OMORI's message box.
        graphics.pose().pushPose();
        OmoriMessageBox.toBox(graphics);
        int typed = (int) ((net.minecraft.Util.getMillis() - messageStart) / 17);
        OmoriMessageBox.draw(graphics, mari ? Component.literal("MARI?") : null, message, typed, 1);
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
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_SPACE -> take();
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
        if (x >= LIST_X && x < LIST_X + LIST_W && row >= 0 && row < entries.size()) {
            if (row == selected) {
                take();
            } else {
                selected = row;
                play(ModSounds.MENU_CURSOR);
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void move(int d) {
        selected = Math.floorMod(selected + d, entries.size());
        play(ModSounds.MENU_CURSOR);
    }

    /** The one chosen taken (the server decides: it may cost something now). */
    public void take() {
        ShopPayload.Entry e = entries.get(selected);
        if (e.stock() <= 0) {
            play(ModSounds.MENU_BUZZER);
            return;
        }
        play(ModSounds.MENU_SELECT);
        PacketDistributor.sendToServer(new ShopBuyPayload(shop, selected, e.price()));
    }

    /** Closed: the server told (MARI's lemonade stand waits for it). */
    @Override
    public void removed() {
        super.removed();
        PacketDistributor.sendToServer(new ShopBuyPayload(shop, ShopBuyPayload.CLOSED, 0));
    }

    public String shop() {
        return shop;
    }

    /** For tests: choose a row. */
    public void choose(int row) {
        selected = row;
    }

    public List<ShopPayload.Entry> entries() {
        return entries;
    }

    public Component message() {
        return message;
    }

    private static void play(Holder<SoundEvent> sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), 1));
    }
}
