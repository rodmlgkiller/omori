package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.TvStreamPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * TV GIRL's TV, looked into (TvStreamClient): her house as the camera last saw it, gliding up to it, held still, and on
 * its screen her TV's menu, as her REMOTE EXECUTOR's: whoever is on its channel through their eyes (the camera on them,
 * their view drawn small into her screen), as an old television shows it (its scan lines, a brighter band rolling down it,
 * darker at its edges, its rows torn aside now and then; static as the channel changes and until they are there), and over
 * it LIVE, whose channel, where they are, their effects; the channels (everyone on the server, the player itself first:
 * CH 0); what to show of them: their hotbar, their status (an OMORI's portrait, HEART, JUICE and EXP; anyone else's
 * hearts, food, armor, air and EXP: TvStreamHud), their inventory as their own would look (what is in it described under
 * the mouse, as in one's own); the camera (first person, second: facing them, third: behind them); off. All of it laid out
 * in her screen's own pixels (W x H, as her screen, 3 by 2), fitted to where her screen is. Her lines over it all
 * (OmoriMessageBox).
 */
public class TvStreamScreen extends Screen {

    private static final String KEY = "tvstream." + OmoriMod.MOD_ID + ".";
    private static final ResourceLocation INVENTORY = ResourceLocation.withDefaultNamespace("textures/gui/container/inventory.png");
    /** Her screen's own pixels: everything on it is laid out in them. */
    static final int W = 480, H = 320;
    private static final int PANEL_W = 124, ROW_H = 14, MARGIN = 6, TOP = 36, INV_W = 176, INV_H = 166;
    /** The camera's modes, as its buttons have them. */
    private static final CameraType[] CAMERAS = {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_BACK};
    /** Its options' rows: the hotbar, the status, the inventory, the camera, off. */
    private static final int HOTBAR = 0, STATUS = 1, INVENTORY_ROW = 2, CAMERA = 3, OFF = 4, OPTIONS = 5;

    /** What it shows of them (kept while the game runs). */
    static boolean showHotbar = true, showStatus = true, showInventory = false;
    /** For tests: the thing last under the mouse (described). */
    private static ItemStack hoveredForTests = ItemStack.EMPTY;

    /** Where her screen's own pixels start (GUI), how big each is. */
    private float left, top, scale = 1;

    TvStreamScreen() {
        super(Component.translatable(KEY + "title"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** (Nothing behind it: her house is drawn over everything.) */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    private static MutableComponent mono(Component text) {
        return text.copy().withStyle(RemoteExecutorScreen.MONO);
    }

    private static Component line(String key, Object... args) {
        return Component.translatable(KEY + key, args);
    }

    private List<TvStreamPayload.Channel> channels() {
        TvStreamPayload data = TvStreamClient.data();
        return data == null ? List.of() : data.channels();
    }

    // ---------------------------------------------------------------- where things are

    /** Her screen's own pixels fitted to where her screen is now. */
    private void fit() {
        float[] s = TvStreamClient.screen(width, height);
        scale = Math.min((s[2] - s[0]) / W, (s[3] - s[1]) / H);
        left = s[0] + (s[2] - s[0] - W * scale) / 2;
        top = s[1] + (s[3] - s[1] - H * scale) / 2;
    }

    /** A point of the GUI in her screen's pixels. */
    private double inX(double x) {
        return (x - left) / scale;
    }

    private double inY(double y) {
        return (y - top) / scale;
    }

    /** How many channels its list shows at once (above where an OMORI's portrait is); the first of them. */
    private int rows() {
        return Math.max(3, (H - 112 - TOP - 20) / ROW_H);
    }

    private int firstRow() {
        int shown = Math.max(channelOf(TvStreamClient.showing().orElse(null)), 0), rows = rows();
        return Mth.clamp(shown - rows / 2, 0, Math.max(0, channels().size() - rows));
    }

    /** Where channel {@code i} is in the list (the first shown at its top). */
    private int channelY(int i) {
        return TOP + 18 + (i - firstRow()) * ROW_H;
    }

    private boolean listed(int i) {
        return i >= firstRow() && i < firstRow() + rows();
    }

    private int optionsX() {
        return W - MARGIN - PANEL_W;
    }

    private int optionY(int i) {
        return TOP + 18 + i * ROW_H;
    }

    private int inventoryX() {
        return W / 2 - INV_W / 2;
    }

    private int inventoryY() {
        return TOP;
    }

    /** Where a slot of theirs is in the inventory drawn (its index: 0-35 the inventory, 36-39 armor from the feet, 40 the off hand). */
    private int[] slotAt(int slot) {
        int x = inventoryX(), y = inventoryY();
        if (slot < 9) {
            return new int[]{x + 8 + slot * 18, y + 142};
        } else if (slot < 36) {
            return new int[]{x + 8 + (slot - 9) % 9 * 18, y + 84 + (slot - 9) / 9 * 18};
        } else if (slot < 40) {
            return new int[]{x + 8, y + 8 + (39 - slot) * 18};
        }
        return new int[]{x + 77, y + 62};
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // What the camera saw this frame (nothing drawn over it yet), for her screen; then her house over everything.
        TvStreamClient.copyFeed();
        fit();
        TvStreamClient.drawHouse(graphics, width, height);
        float[] s = TvStreamClient.screen(width, height);
        float noise = TvStreamClient.staticNow();
        graphics.flush();
        if (noise < 1) {
            TvStreamClient.drawFeed(graphics, s[0], s[1], s[2], s[3]);
        }
        oldTelevision(graphics, s);
        TvStreamClient.drawStatic(graphics, s[0], s[1], s[2], s[3], noise);
        // Her menu on her screen, in its own pixels.
        TvStreamPayload data = TvStreamClient.data();
        TvStreamPayload.Watched watched = data == null ? null : data.watched().orElse(null);
        double mx = inX(mouseX), my = inY(mouseY);
        ItemStack hovered = ItemStack.EMPTY;
        List<Component> about = null;
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(scale, scale, 1);
        if (noise >= 1) {
            graphics.drawCenteredString(font, mono(line("no_signal")), W / 2, H / 2 - 4, RemoteExecutorScreen.TEXT);
        }
        if (watched != null && noise < 1) {
            TvStreamHud.draw(graphics, font, watched, data.camera(), showHotbar, showStatus, W, H);
            if (showHotbar) {
                hovered = TvStreamHud.hotbarAt(watched, W, H, mx, my);
            }
        }
        if (watched != null) {
            about = top(graphics, watched, mx, my);
        }
        channels(graphics, mx, my);
        options(graphics, mx, my);
        if (watched != null && showInventory && watched.player()) {
            ItemStack under = inventory(graphics, watched, data.camera(), mx, my);
            if (!under.isEmpty()) {
                hovered = under;
            }
        }
        graphics.pose().popPose();
        // What is under the mouse described, as big as anywhere else.
        hoveredForTests = hovered;
        if (!hovered.isEmpty()) {
            graphics.renderTooltip(font, hovered, mouseX, mouseY);
        } else if (about != null) {
            graphics.renderComponentTooltip(font, about, mouseX, mouseY);
        }
        // Her lines over it all.
        OmoriMessageBox.drawOver(graphics);
    }

    /** Her screen as an old television's: scan lines, a brighter band rolling down it, darker at its edges. */
    private void oldTelevision(GuiGraphics graphics, float[] s) {
        int x0 = Math.round(s[0]), y0 = Math.round(s[1]), x1 = Math.round(s[2]), y1 = Math.round(s[3]), h = y1 - y0;
        RenderSystem.enableBlend();
        for (int y = y0; y < y1; y += 2) {
            graphics.fill(x0, y, x1, y + 1, 0x24000000);
        }
        int band = Math.max(8, h / 5), by = y0 - band + (int) ((h + band) * (Util.getMillis() % 4000 / 4000F));
        graphics.fillGradient(x0, Math.max(y0, by), x1, Mth.clamp(by + band / 2, y0, y1), 0x00FFFFFF, 0x12FFFFFF);
        graphics.fillGradient(x0, Mth.clamp(by + band / 2, y0, y1), x1, Mth.clamp(by + band, y0, y1), 0x12FFFFFF, 0x00FFFFFF);
        int e = Math.max(6, h / 7);
        graphics.fillGradient(x0, y0, x1, y0 + e, 0x80000000, 0x00000000);
        graphics.fillGradient(x0, y1 - e, x1, y1, 0x00000000, 0x80000000);
        for (int i = 0; i < e; i++) {
            int alpha = (int) (0x80 * (1 - i / (float) e));
            graphics.fill(x0 + i, y0, x0 + i + 1, y1, alpha << 24);
            graphics.fill(x1 - i - 1, y0, x1 - i, y1, alpha << 24);
        }
        RenderSystem.disableBlend();
    }

    /** LIVE, whose channel, where they are; their effects (described under the mouse: returned). */
    private List<Component> top(GuiGraphics graphics, TvStreamPayload.Watched watched, double mouseX, double mouseY) {
        int x = MARGIN + 2, y = MARGIN + 2;
        // (A dark band behind it: read over anything.)
        graphics.fill(0, 0, W, y + 11, 0xB0140820);
        boolean blink = Util.getMillis() / 500 % 2 == 0;
        graphics.fill(x, y + 1, x + 6, y + 7, blink ? RemoteExecutorScreen.RED : 0xFF5A1020);
        Component live = mono(line("live"));
        graphics.drawString(font, live, x + 10, y, RemoteExecutorScreen.RED, false);
        int channel = channelOf(TvStreamClient.showing().orElse(null));
        MutableComponent who = mono(line("channel", channel < 0 ? "-" : channel)).append("  ").append(mono(Component.literal(watched.name())));
        int whoX = x + 16 + font.width(live);
        graphics.drawString(font, who, whoX, y, RemoteExecutorScreen.TEXT, false);
        MutableComponent where = mono(RemoteExecutorScreen.dimension(ResourceKey.create(Registries.DIMENSION, watched.dimension())))
                .append(mono(Component.literal("  " + watched.pos().getX() + " " + watched.pos().getY() + " " + watched.pos().getZ())));
        if (watched.omori()) {
            where.append(mono(Component.literal("  "))).append(mono(line("omori", watched.omoriLevel(), watched.clams())));
        }
        graphics.drawString(font, where, whoX + font.width(who) + 12, y, RemoteExecutorScreen.GREY, false);
        // Her name, at the top right, as on her REMOTE EXECUTOR's windows.
        MutableComponent name = mono(Component.literal("TV GIRL"));
        graphics.drawString(font, name, W - MARGIN - 2 - font.width(name), y, RemoteExecutorScreen.PINK, false);
        // Their effects: icons in a row under it.
        List<Component> about = null;
        int ex = x, ey = y + 13;
        for (MobEffectInstance effect : watched.effects()) {
            TextureAtlasSprite icon = Minecraft.getInstance().getMobEffectTextures().get(effect.getEffect());
            graphics.fill(ex, ey, ex + 14, ey + 14, 0xB0140820);
            graphics.blit(ex + 1, ey + 1, 0, 12, 12, icon);
            if (mouseX >= ex && mouseX < ex + 14 && mouseY >= ey && mouseY < ey + 14) {
                MutableComponent effectName = Component.translatable(effect.getDescriptionId());
                if (effect.getAmplifier() > 0) {
                    effectName.append(" ").append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
                }
                float tickRate = Minecraft.getInstance().level == null ? 20 : Minecraft.getInstance().level.tickRateManager().tickrate();
                about = List.of(effectName, MobEffectUtil.formatDuration(effect, 1, tickRate).copy().withStyle(net.minecraft.ChatFormatting.GRAY));
            }
            ex += 16;
        }
        return about;
    }

    /** That channel's number (whose; null or not on: -1). */
    private int channelOf(UUID id) {
        List<TvStreamPayload.Channel> channels = channels();
        for (int i = 0; i < channels.size(); i++) {
            if (channels.get(i).id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    private void panel(GuiGraphics graphics, int x, int y, int w, int h, Component title) {
        graphics.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x80000000);
        graphics.fill(x, y, x + w, y + h, RemoteExecutorScreen.PANEL);
        graphics.renderOutline(x - 1, y - 1, w + 2, h + 2, 0xFF6C0EFF);
        graphics.renderOutline(x, y, w, h, RemoteExecutorScreen.PINK);
        // A strip of static along its top, as her windows have.
        Random r = new Random(Util.getMillis() / 120 + x);
        for (int sx = x + 1; sx < x + w - 1; sx += 2) {
            int grey = 90 + r.nextInt(150);
            graphics.fill(sx, y + 1, sx + 2, y + 3, 0xFF000000 | grey << 16 | grey << 8 | grey);
        }
        graphics.drawString(font, mono(title), x + 6, y + 6, RemoteExecutorScreen.HEADER, false);
    }

    /** Its channels: everyone on the server (the player itself first: CH 0), the one shown marked. */
    private void channels(GuiGraphics graphics, double mouseX, double mouseY) {
        List<TvStreamPayload.Channel> channels = channels();
        int x = MARGIN, h = 20 + Math.max(1, Math.min(channels.size(), rows())) * ROW_H;
        panel(graphics, x, TOP, PANEL_W, h, line("channels"));
        // (More than it shows: which way the rest are.)
        if (firstRow() > 0) {
            graphics.drawString(font, mono(Component.literal("▲")), x + PANEL_W - 12, TOP + 6, RemoteExecutorScreen.GREY, false);
        }
        if (firstRow() + rows() < channels.size()) {
            graphics.drawString(font, mono(Component.literal("▼")), x + PANEL_W - 12, TOP + h - 9, RemoteExecutorScreen.GREY, false);
        }
        UUID shown = TvStreamClient.showing().orElse(null);
        for (int i = 0; i < channels.size(); i++) {
            if (!listed(i)) {
                continue;
            }
            TvStreamPayload.Channel channel = channels.get(i);
            int y = channelY(i);
            boolean on = channel.id().equals(shown), hover = mouseX >= x && mouseX < x + PANEL_W && mouseY >= y - 2 && mouseY < y + ROW_H - 2;
            if (on || hover) {
                graphics.fill(x + 2, y - 2, x + PANEL_W - 2, y + ROW_H - 2, on ? RemoteExecutorScreen.ROW_ON : RemoteExecutorScreen.ROW_HOVER);
            }
            if (on) {
                graphics.drawString(font, mono(Component.literal("▶")), x + 4, y + 1, RemoteExecutorScreen.PINK, false);
            }
            graphics.drawString(font, mono(line("channel", i)), x + 13, y + 1, on ? RemoteExecutorScreen.PINK : RemoteExecutorScreen.LILAC, false);
            Component name = i == 0 ? line("you", channel.name()) : Component.literal(channel.name());
            String shownName = font.plainSubstrByWidth(name.getString(), PANEL_W - 46 - (channel.omori() ? 10 : 0));
            graphics.drawString(font, mono(Component.literal(shownName)), x + 40, y + 1, RemoteExecutorScreen.TEXT, false);
            if (channel.omori()) {
                // (An OMORI: a little heart by its name.)
                graphics.drawString(font, mono(Component.literal("♥")), x + PANEL_W - 11, y + 1, RemoteExecutorScreen.PINK, false);
            }
        }
    }

    /** Its options: what to show of them, the camera, off. */
    private void options(GuiGraphics graphics, double mouseX, double mouseY) {
        int x = optionsX();
        panel(graphics, x, TOP, PANEL_W, 20 + OPTIONS * ROW_H + 12, line("options"));
        for (int i = 0; i < OPTIONS; i++) {
            int y = optionY(i);
            boolean hover = mouseX >= x && mouseX < x + PANEL_W && mouseY >= y - 2 && mouseY < y + ROW_H - 2;
            if (hover && i != CAMERA) {
                graphics.fill(x + 2, y - 2, x + PANEL_W - 2, y + ROW_H - 2, RemoteExecutorScreen.ROW_HOVER);
            }
            switch (i) {
                case HOTBAR, STATUS, INVENTORY_ROW -> {
                    boolean shown = i == HOTBAR ? showHotbar : i == STATUS ? showStatus : showInventory;
                    graphics.drawString(font, mono(line(i == HOTBAR ? "hotbar" : i == STATUS ? "status" : "inventory")), x + 8, y + 1,
                            RemoteExecutorScreen.TEXT, false);
                    Component state = mono(line(shown ? "on" : "off"));
                    graphics.drawString(font, state, x + PANEL_W - 8 - font.width(state), y + 1, shown ? RemoteExecutorScreen.PINK : RemoteExecutorScreen.DIM,
                            false);
                }
                case CAMERA -> {
                    graphics.drawString(font, mono(line("camera")), x + 8, y + 1, RemoteExecutorScreen.TEXT, false);
                    CameraType now = Minecraft.getInstance().options.getCameraType();
                    for (int c = 0; c < CAMERAS.length; c++) {
                        int[] box = cameraBox(c);
                        boolean on = now == CAMERAS[c], over = mouseX >= box[0] && mouseX < box[0] + box[2] && mouseY >= box[1] && mouseY < box[1] + box[3];
                        graphics.fill(box[0], box[1], box[0] + box[2], box[1] + box[3], on ? RemoteExecutorScreen.ROW_ON : over ? RemoteExecutorScreen.ROW_HOVER
                                : RemoteExecutorScreen.ROW);
                        Component label = mono(line("camera." + (c + 1)));
                        graphics.drawString(font, label, box[0] + (box[2] - font.width(label)) / 2, box[1] + 2, on ? RemoteExecutorScreen.PINK
                                : RemoteExecutorScreen.LILAC, false);
                    }
                }
                default -> graphics.drawString(font, mono(line("turn_off")), x + 8, y + 1, RemoteExecutorScreen.RED, false);
            }
        }
        graphics.drawString(font, mono(line("hint")), x + 6, optionY(OPTIONS) + 1, RemoteExecutorScreen.GREY, false);
    }

    /** The camera's button {@code c}: x, y, width, height. */
    private int[] cameraBox(int c) {
        int w = 21, x = optionsX() + PANEL_W - 6 - (CAMERAS.length - c) * (w + 2) + 2;
        return new int[]{x, optionY(CAMERA) - 1, w, 11};
    }

    /**
     * Their inventory, as their own would look: its slots, their armor, their off hand, their figure; the thing under the
     * mouse returned (described then, as in one's own).
     */
    private ItemStack inventory(GuiGraphics graphics, TvStreamPayload.Watched watched, int camera, double mouseX, double mouseY) {
        Minecraft mc = Minecraft.getInstance();
        int x = inventoryX(), y = inventoryY();
        graphics.fill(x + 4, y + 4, x + INV_W + 4, y + INV_H + 4, 0x80000000);
        graphics.blit(INVENTORY, x, y, 0, 0, INV_W, INV_H);
        graphics.drawString(font, Component.literal(font.plainSubstrByWidth(watched.name(), 74)), x + 97, y + 8, 0xFF404040, false);
        Entity entity = mc.level == null ? null : mc.level.getEntity(camera);
        if (entity instanceof LivingEntity living) {
            figure(graphics, x + 26, y + 8, x + 75, y + 78, 30, mouseX, mouseY, living);
        }
        ResourceLocation[] empty = {InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS, InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,
                InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE, InventoryMenu.EMPTY_ARMOR_SLOT_HELMET, InventoryMenu.EMPTY_ARMOR_SLOT_SHIELD};
        ItemStack under = ItemStack.EMPTY;
        for (int slot = 0; slot < TvStreamPayload.SLOTS; slot++) {
            int[] at = slotAt(slot);
            ItemStack stack = watched.item(slot);
            if (stack.isEmpty() && slot >= 36) {
                TextureAtlasSprite icon = mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(empty[slot - 36]);
                graphics.blit(at[0], at[1], 0, 16, 16, icon);
            }
            if (!stack.isEmpty()) {
                graphics.renderItem(stack, at[0], at[1]);
                graphics.renderItemDecorations(font, stack, at[0], at[1]);
            }
            if (mouseX >= at[0] && mouseX < at[0] + 16 && mouseY >= at[1] && mouseY < at[1] + 16) {
                AbstractContainerScreen.renderSlotHighlight(graphics, at[0], at[1], 0);
                under = stack;
            }
        }
        return under;
    }

    /**
     * Their figure in its box, turned to the mouse, as an inventory's (InventoryScreen's, without its cut to the box: that
     * cut is the GUI's, not her screen's).
     */
    private static void figure(GuiGraphics graphics, int x0, int y0, int x1, int y1, int size, double mouseX, double mouseY, LivingEntity entity) {
        float cx = (x0 + x1) / 2F, cy = (y0 + y1) / 2F;
        float turn = (float) Math.atan((cx - mouseX) / 40F), tilt = (float) Math.atan((cy - mouseY) / 40F);
        Quaternionf pose = new Quaternionf().rotateZ((float) Math.PI), camera = new Quaternionf().rotateX(tilt * 20 * Mth.DEG_TO_RAD);
        pose.mul(camera);
        float bodyRot = entity.yBodyRot, yRot = entity.getYRot(), xRot = entity.getXRot(), headRotO = entity.yHeadRotO, headRot = entity.yHeadRot;
        entity.yBodyRot = 180 + turn * 20;
        entity.setYRot(180 + turn * 40);
        entity.setXRot(-tilt * 20);
        entity.yHeadRot = entity.getYRot();
        entity.yHeadRotO = entity.getYRot();
        float entityScale = entity.getScale();
        InventoryScreen.renderEntityInInventory(graphics, cx, cy, size / entityScale, new Vector3f(0, entity.getBbHeight() / 2 + 0.0625F * entityScale, 0),
                pose, camera, entity);
        entity.yBodyRot = bodyRot;
        entity.setYRot(yRot);
        entity.setXRot(xRot);
        entity.yHeadRotO = headRotO;
        entity.yHeadRot = headRot;
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        double mx = inX(mouseX), my = inY(mouseY);
        List<TvStreamPayload.Channel> channels = channels();
        for (int i = 0; i < channels.size(); i++) {
            int y = channelY(i);
            if (listed(i) && mx >= MARGIN && mx < MARGIN + PANEL_W && my >= y - 2 && my < y + ROW_H - 2) {
                choose(i);
                return true;
            }
        }
        for (int c = 0; c < CAMERAS.length; c++) {
            int[] box = cameraBox(c);
            if (mx >= box[0] && mx < box[0] + box[2] && my >= box[1] && my < box[1] + box[3]) {
                camera(c);
                return true;
            }
        }
        int x = optionsX();
        for (int i = 0; i < OPTIONS; i++) {
            int y = optionY(i);
            if (i != CAMERA && mx >= x && mx < x + PANEL_W && my >= y - 2 && my < y + ROW_H - 2) {
                option(i);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        Minecraft mc = Minecraft.getInstance();
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_BACKSPACE -> option(OFF);
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> zap(-1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> zap(1);
            case GLFW.GLFW_KEY_H -> option(HOTBAR);
            case GLFW.GLFW_KEY_T -> option(STATUS);
            case GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_I -> option(INVENTORY_ROW);
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3 -> camera(key - GLFW.GLFW_KEY_1);
            default -> {
                if (mc.options.keyTogglePerspective.matches(key, scan)) {
                    int now = List.of(CAMERAS).indexOf(mc.options.getCameraType());
                    camera((Math.max(now, 0) + 1) % CAMERAS.length);
                    return true;
                }
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            zap(scrollY > 0 ? -1 : 1);
            return true;
        }
        return false;
    }

    /** The channel before or after. */
    private void zap(int by) {
        List<TvStreamPayload.Channel> channels = channels();
        if (channels.size() > 1) {
            choose(Math.floorMod(Math.max(channelOf(TvStreamClient.showing().orElse(null)), 0) + by, channels.size()));
        }
    }

    /** Channel {@code i} (0: its own). */
    void choose(int i) {
        List<TvStreamPayload.Channel> channels = channels();
        if (i < 0 || i >= channels.size()) {
            return;
        }
        sound(ModSounds.MENU_SELECT.get());
        TvStreamClient.watch(i == 0 ? Optional.empty() : Optional.of(channels.get(i).id()));
    }

    private void camera(int c) {
        sound(ModSounds.MENU_CURSOR.get());
        TvStreamClient.camera(CAMERAS[Mth.clamp(c, 0, CAMERAS.length - 1)]);
    }

    private void option(int i) {
        switch (i) {
            case HOTBAR -> showHotbar = !showHotbar;
            case STATUS -> showStatus = !showStatus;
            case INVENTORY_ROW -> showInventory = !showInventory;
            case OFF -> {
                sound(ModSounds.MENU_CANCEL.get());
                TvStreamClient.turnOff();
                return;
            }
            default -> {
                return;
            }
        }
        sound(ModSounds.MENU_CURSOR.get());
    }

    private static void sound(net.minecraft.sounds.SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
    }

    @Override
    public void onClose() {
        option(OFF);
    }

    // ---------------------------------------------------------------- tests

    /** For tests: where slot {@code slot} of their inventory drawn is on the screen (GUI: its middle). */
    public static int[] slotForTests(int slot) {
        if (Minecraft.getInstance().screen instanceof TvStreamScreen screen) {
            screen.fit();
            int[] at = screen.slotAt(slot);
            return new int[]{Math.round(screen.left + (at[0] + 8) * screen.scale), Math.round(screen.top + (at[1] + 8) * screen.scale)};
        }
        return new int[]{-1, -1};
    }

    /** For tests: channel {@code i} chosen, as a click would. */
    public static void chooseForTests(int i) {
        if (Minecraft.getInstance().screen instanceof TvStreamScreen screen) {
            screen.choose(i);
        }
    }

    /** For tests: the camera's button {@code c} (0-2) clicked. */
    public static void cameraForTests(int c) {
        if (Minecraft.getInstance().screen instanceof TvStreamScreen screen) {
            screen.camera(c);
        }
    }

    /** For tests: an option's row clicked (0 hotbar, 1 status, 2 inventory, 4 off). */
    public static void optionForTests(int i) {
        if (Minecraft.getInstance().screen instanceof TvStreamScreen screen) {
            screen.option(i);
        }
    }

    /** For tests: what is described under the mouse now (empty: nothing). */
    public static ItemStack hoveredForTests() {
        return hoveredForTests;
    }

    /** For tests: the channels' names as shown. */
    public static List<String> channelsForTests() {
        List<String> names = new ArrayList<>();
        if (Minecraft.getInstance().screen instanceof TvStreamScreen screen) {
            screen.channels().forEach(c -> names.add(c.name()));
        }
        return names;
    }
}
