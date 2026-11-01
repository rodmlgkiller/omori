package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.EntranceChoicePayload;
import com.omori.omorimod.network.EntranceOfferPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.tvgirl.EntranceFlag;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Random;

/**
 * Into the playground's way out with world entrances set down (TV GIRL'S REMOTE EXECUTOR): its loading screen held
 * still where it was (a picture of it, nothing moving, every sound paused: Freeze), tinted as a line that holds
 * everything still is (WhiteSpaceSceneScreen.held), and TV GIRL's choice over it, as channels: each flag (its name, its
 * world, its block), or the world's spawn. Chosen (keys or the mouse), the way out goes on to there
 * (EntranceChoicePayload); Esc doesn't close it.
 */
public class EntranceChoiceScreen extends Screen {

    private static final ResourceLocation FROZEN = OmoriSprites.rl("dynamic/entrance_frozen");
    private static final String KEY = "executor." + OmoriMod.MOD_ID + ".";
    /** As a held line's: a fifth red. */
    private static final int HELD_TINT = 0x33FF0000;
    private static final int W = 300, ROW_H = 26, TOP = 42;

    private final List<EntranceFlag> flags;
    /** The one the cursor is on: a flag's index, or flags.size(): the world's spawn. */
    private int selected;
    @Nullable
    private DynamicTexture frozen;
    private int frozenW = 1, frozenH = 1;
    private boolean chosen;

    private EntranceChoiceScreen(List<EntranceFlag> flags) {
        super(Component.translatable(KEY + "choose.title"));
        this.flags = flags;
    }

    static void offer(EntranceOfferPayload payload) {
        if (payload.flags().isEmpty()) {
            return;
        }
        Minecraft.getInstance().setScreen(new EntranceChoiceScreen(payload.flags()));
    }

    /** For tests: whether it is up, and choosing (its index, or -1: the world's spawn). */
    public static boolean upForTests() {
        return Minecraft.getInstance().screen instanceof EntranceChoiceScreen;
    }

    public static void chooseForTests(int index) {
        if (Minecraft.getInstance().screen instanceof EntranceChoiceScreen screen) {
            screen.choose(index < 0 ? screen.flags.size() : index);
        }
    }

    @Override
    protected void init() {
        if (frozen == null && !chosen) {
            // The loading screen as it last was: a picture, held still.
            NativeImage picture = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget());
            frozenW = picture.getWidth();
            frozenH = picture.getHeight();
            frozen = new DynamicTexture(picture);
            Minecraft.getInstance().getTextureManager().register(FROZEN, frozen);
            Freeze.start();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HEADSPACE_TV_BLIP.get(), 0.8F, 0.8F));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    private int x0() {
        return width / 2 - W / 2;
    }

    private int rowY(int i) {
        return height / 2 - (TOP + (flags.size() + 1) * ROW_H) / 2 + TOP + i * ROW_H;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (frozen != null) {
            RenderSystem.disableBlend();
            graphics.blit(FROZEN, 0, 0, width, height, 0, 0, frozenW, frozenH, frozenW, frozenH);
        } else {
            graphics.fill(0, 0, width, height, 0xFF000000);
        }
        graphics.fill(0, 0, width, height, HELD_TINT);
        drawChoice(graphics);
    }

    /** Her window: TV GIRL's name over it, the question, the channels. */
    private void drawChoice(GuiGraphics graphics) {
        int x0 = x0(), x1 = x0 + W, top = rowY(0) - TOP, bottom = rowY(flags.size() + 1) + 6;
        graphics.fill(x0 + 4, top + 4, x1 + 4, bottom + 4, 0x80000000);
        graphics.fill(x0, top, x1, bottom, 0xF0140820);
        graphics.renderOutline(x0 - 2, top - 2, W + 4, bottom - top + 4, 0xFF6C0EFF);
        graphics.renderOutline(x0, top, W, bottom - top, RemoteExecutorScreen.PINK);
        // A strip of static along its top.
        Random r = new Random(Util.getMillis() / 120);
        for (int x = x0 + 1; x < x1 - 1; x += 2) {
            int grey = 90 + r.nextInt(150);
            graphics.fill(x, top + 1, x + 2, top + 4, 0xFF000000 | grey << 16 | grey << 8 | grey);
        }
        // Her name, as OMORI's name boxes are.
        MutableComponent name = Component.literal("TV GIRL").withStyle(RemoteExecutorScreen.MONO);
        int nw = font.width(name) + 12;
        graphics.fill(x0 + 8, top - 12, x0 + 8 + nw, top + 2, 0xF0140820);
        graphics.renderOutline(x0 + 8, top - 12, nw, 14, RemoteExecutorScreen.PINK);
        graphics.drawString(font, name, x0 + 14, top - 9, RemoteExecutorScreen.PINK, false);
        graphics.drawCenteredString(font, Component.translatable(KEY + "choose.title").withStyle(RemoteExecutorScreen.MONO), width / 2, top + 14,
                RemoteExecutorScreen.TEXT);
        for (int i = 0; i <= flags.size(); i++) {
            boolean spawn = i == flags.size(), on = i == selected;
            int y = rowY(i);
            if (on) {
                graphics.fill(x0 + 6, y - 3, x1 - 6, y + ROW_H - 5, 0x60FF6EC7);
                graphics.drawString(font, Component.literal("▶").withStyle(RemoteExecutorScreen.MONO), x0 + 10, y + 4, RemoteExecutorScreen.PINK, false);
            }
            Component channel = Component.translatable(KEY + "choose.channel", spawn ? 0 : i + 1).withStyle(RemoteExecutorScreen.MONO);
            graphics.drawString(font, channel, x0 + 24, y, on ? RemoteExecutorScreen.PINK : RemoteExecutorScreen.LILAC, false);
            Component what = spawn ? Component.translatable(KEY + "choose.spawn") : Component.literal(flags.get(i).name());
            graphics.drawString(font, what.copy().withStyle(RemoteExecutorScreen.MONO), x0 + 24 + 44, y, RemoteExecutorScreen.TEXT, false);
            Component where = spawn ? Component.translatable(KEY + "choose.spawn_where")
                    : RemoteExecutorScreen.dimension(flags.get(i).dimension()).copy().append("  " + flags.get(i).pos().getX() + " "
                    + flags.get(i).pos().getY() + " " + flags.get(i).pos().getZ());
            graphics.drawString(font, where.copy().withStyle(RemoteExecutorScreen.MONO), x0 + 24 + 44, y + 10, RemoteExecutorScreen.GREY, false);
        }
        graphics.drawCenteredString(font, Component.translatable(KEY + "choose.hint").withStyle(RemoteExecutorScreen.MONO), width / 2, bottom - 9,
                RemoteExecutorScreen.GREY);
    }

    private int rowAt(double mx, double my) {
        for (int i = 0; i <= flags.size(); i++) {
            int y = rowY(i);
            if (mx >= x0() && mx < x0() + W && my >= y - 3 && my < y + ROW_H - 5) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void mouseMoved(double mx, double my) {
        int at = rowAt(mx, my);
        if (at >= 0 && at != selected) {
            selected = at;
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MENU_CURSOR.get(), 1));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int at = rowAt(mx, my);
        if (button == 0 && at >= 0) {
            choose(at);
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int rows = flags.size() + 1;
        if (key == GLFW.GLFW_KEY_UP || key == GLFW.GLFW_KEY_W) {
            selected = Math.floorMod(selected - 1, rows);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MENU_CURSOR.get(), 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_DOWN || key == GLFW.GLFW_KEY_S) {
            selected = Math.floorMod(selected + 1, rows);
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MENU_CURSOR.get(), 1));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_Z) {
            choose(selected);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Chosen: everything going on, the way out to there (its loading screen again until the world is there). */
    private void choose(int row) {
        if (chosen) {
            return;
        }
        chosen = true;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MENU_SELECT.get(), 1));
        PacketDistributor.sendToServer(new EntranceChoicePayload(row >= flags.size() ? -1 : row));
        Freeze.stop();
        ForestStoryClient.loadingAgain();
    }

    @Override
    public void removed() {
        if (frozen != null) {
            Minecraft.getInstance().getTextureManager().release(FROZEN);
            frozen = null;
        }
        if (!chosen) {
            Freeze.stop();
        }
    }
}
