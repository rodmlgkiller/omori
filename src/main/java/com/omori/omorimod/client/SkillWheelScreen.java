package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.skill.Skill;
import com.omori.omorimod.skill.SkillData;
import com.omori.omorimod.skill.SkillUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/**
 * The skill wheel: the 4 equipped skills around the crosshair (slot 1 up, 2 right, 3 down, 4 left). Point at one
 * with the mouse (or arrows / WASD / 1-4) and click it, press Z / Enter, or let go of the skill key; then pick the
 * target (see {@link SkillTargeting}). Esc, X or right click close it.
 */
public class SkillWheelScreen extends Screen {

    private static final String KEY = "menu." + OmoriMod.MOD_ID + ".skills.";
    private static final int BOX_W = 100, BOX_H = 30;
    /** Distance from the center to the middle of each box: up, right, down, left. */
    private static final int[][] OFFSETS = {{0, -48}, {84, 0}, {0, 48}, {-84, 0}};
    /** Below this distance from the center the mouse doesn't point at any slot. */
    private static final double DEAD_ZONE = 18;
    private static final ResourceLocation HAND = OmoriSprites.rl("textures/menu/hand.png");
    private static final int HAND_W = 29, HAND_H = 14;
    private static final int WHITE = 0xFFFFFFFF, GREY = 0xFF6F6F6F, JUICE_COLOR = 0xFF7FE0D8, RED = 0xFFE03C3C;
    private static final long WARNING_MS = 1500;

    private int hovered = -1;
    /** Whether the skill key was released since the wheel opened: holding it, letting go selects. */
    private boolean keyReleased;
    private long warningUntil;
    /** Message key suffix of the last refusal (see {@link #unusable}). */
    private String warning = "no_juice";

    public SkillWheelScreen() {
        super(Component.translatable(KEY + "wheel"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The world stays visible: the wheel is a quick in-combat choice.
    }

    private SkillData slots() {
        return SkillUtil.get(Minecraft.getInstance().player);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        double dx = mouseX - width / 2.0, dy = mouseY - height / 2.0;
        int next = Math.hypot(dx, dy) < DEAD_ZONE ? -1
                : Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? 1 : 3) : (dy > 0 ? 2 : 0);
        if (next != hovered) {
            hovered = next;
            if (next >= 0) {
                play(ModSounds.MENU_CURSOR.value());
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            close();
        } else if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && hovered >= 0) {
            select(hovered);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_BACKSPACE -> close();
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> point(0);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> point(1);
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S -> point(2);
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> point(3);
            case GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4 -> select(key - GLFW.GLFW_KEY_1);
            case GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (hovered >= 0) {
                    select(hovered);
                }
            }
            default -> {
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }

    @Override
    public boolean keyReleased(int key, int scanCode, int modifiers) {
        if (OmoriKeys.SKILLS.matches(key, scanCode)) {
            // Hold the key, point, let go: selects. A quick tap just leaves the wheel open.
            if (!keyReleased && hovered >= 0) {
                select(hovered);
            }
            keyReleased = true;
            return true;
        }
        return super.keyReleased(key, scanCode, modifiers);
    }

    private void point(int slot) {
        if (hovered != slot) {
            hovered = slot;
            play(ModSounds.MENU_CURSOR.value());
        }
    }

    /**
     * A slot was chosen: on to picking the target, if the skill exists, no skill is in use, it isn't cooling down
     * and there's JUICE for it.
     */
    public void select(int slot) {
        Skill skill = slots().skill(slot);
        LocalPlayer player = Minecraft.getInstance().player;
        String problem = skill == null ? "" : unusable(skill, JuiceUtil.get(player));
        if (problem != null) {
            play(ModSounds.MENU_BUZZER.value());
            if (!problem.isEmpty()) {
                warning = problem;
                warningUntil = Util.getMillis() + WARNING_MS;
            }
            return;
        }
        play(ModSounds.MENU_SELECT.value());
        Minecraft.getInstance().setScreen(null);
        SkillTargeting.start(skill);
    }

    private void close() {
        play(ModSounds.MENU_CANCEL.value());
        onClose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        SkillData slots = slots();
        Juice juice = JuiceUtil.get(player);
        int cx = width / 2, cy = height / 2;

        for (int slot = 0; slot < SkillData.SLOTS; slot++) {
            int x = cx + OFFSETS[slot][0] - BOX_W / 2, y = cy + OFFSETS[slot][1] - BOX_H / 2;
            box(graphics, x, y, BOX_W, BOX_H);
            Skill skill = slots.skill(slot);
            if (skill == null) {
                centered(graphics, text(Component.literal("-----")), x + BOX_W / 2, y + 10, GREY);
            } else {
                long waitMs = Math.max(skill.ignoresBusy() ? 0 : SkillCooldowns.busyMs(), SkillCooldowns.cooldownMs(skill));
                boolean ready = waitMs == 0;
                centered(graphics, text(skill.displayName().copy()), x + BOX_W / 2, y + 3,
                        !ready ? GREY : slot == hovered ? WHITE : 0xFFCFCFCF);
                Component second = ready ? Component.translatable(KEY + "cost", cost(skill))
                        : Component.translatable(KEY + "wait", String.format(Locale.ROOT, "%.1f", waitMs / 1000.0));
                centered(graphics, text(second.copy()), x + BOX_W / 2, y + 16,
                        !ready ? GREY : juice.current() >= cost(skill) ? JUICE_COLOR : RED);
            }
            if (slot == hovered) {
                RenderSystem.enableBlend();
                graphics.blit(HAND, x - HAND_W + 4, y + (BOX_H - HAND_H) / 2, 0, 0, HAND_W, HAND_H, HAND_W, HAND_H);
            }
        }

        // Under the wheel: the JUICE there is to spend.
        Component juiceText = text(Component.translatable(KEY + "juice", juice.current(), juice.max()));
        centered(graphics, juiceText, cx, cy + 70, JUICE_COLOR);
        if (Util.getMillis() < warningUntil) {
            centered(graphics, text(Component.translatable("message." + OmoriMod.MOD_ID + ".skill." + warning)), cx, cy - 82, RED);
        }
    }

    /** Its JUICE cost for this player now (SALES TAG halves the first one of a combat). */
    static int cost(Skill skill) {
        return OmoriBattle.skillCost(Minecraft.getInstance().player, skill);
    }

    /** Why the skill can't be cast right now ("busy", "cooldown", "no_juice"), or null if it can. */
    @Nullable
    private static String unusable(Skill skill, Juice juice) {
        if (SkillCooldowns.busyMs() > 0 && !skill.ignoresBusy()) {
            return "busy";
        }
        if (SkillCooldowns.cooldownMs(skill) > 0) {
            return "cooldown";
        }
        return juice.current() < cost(skill) ? "no_juice" : null;
    }

    // ---------------------------------------------------------------- helpers shared with SkillTargeting

    static void box(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, WHITE);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF000000);
    }

    static MutableComponent text(MutableComponent component) {
        return component.withStyle(style -> style.withFont(OmoriFont.MENU_ID));
    }

    static void centered(GuiGraphics graphics, Component text, int x, int y, int color) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, text, x - font.width(text) / 2, y, color, false);
    }

    static void play(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1));
    }
}
