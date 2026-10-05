package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.KeyPickupPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;

/**
 * OMORI's KEY pickup (CommonEvent 37), at its 60 frames per second: sys_blackletter1 and the screen goes black; in BLACK
 * SPACE the KEY shows up out of the dark, sys_blackletter2, 3 s later everything goes black again and the world comes
 * back. Then, in OMORI's message box, "N KEYS left..." (right KEYS only) and, for the first KEY, "You now have
 * access to the HANGMAN MENU.".
 * The player can't move meanwhile (a screen that Esc doesn't close).
 */
public class KeyPickupScreen extends Screen {

    private static final String KEY = "hangman." + OmoriMod.MOD_ID + ".";

    // Frames (1/60 s), from the common event's waits and picture moves.
    /** Screen fade out (24). */
    private static final int BLACK_AT = 24;
    /** Fade in under the black picture (24 + 1), then the picture fades away over 60. */
    private static final int REVEAL_START = 49, REVEAL_END = 109;
    /** sys_blackletter2, then 180 frames. */
    private static final int HIDE_START = 289, HIDE_END = 349;
    /** Fade out, back to the map, fade in under the picture (24 + 24 + 1), then the picture fades away over 60. */
    private static final int RETURN_START = 398, RETURN_END = 458;
    /** 20 frames later, the message. */
    private static final int MESSAGE_AT = 478;

    private final KeyPickupPayload pickup;
    private final long start = Util.getMillis();
    private boolean secondSound;

    public KeyPickupScreen(KeyPickupPayload pickup) {
        super(Component.translatable("entity." + OmoriMod.MOD_ID + ".key"));
        this.pickup = pickup;
    }

    static void play(KeyPickupPayload pickup) {
        Minecraft mc = Minecraft.getInstance();
        mc.setScreen(new KeyPickupScreen(pickup));
        sound(ModSounds.HANGMAN_KEY_1.value());
    }

    private static void sound(SoundEvent sound) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, 1, 0.9F));
    }

    private float frame() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public void tick() {
        float frame = frame();
        if (!secondSound && frame >= REVEAL_END) {
            secondSound = true;
            sound(ModSounds.HANGMAN_KEY_2.value());
        }
        if (frame >= MESSAGE_AT) {
            onClose();
            messages(pickup);
        }
    }

    private static void messages(KeyPickupPayload pickup) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        // One box (a new line would replace the last): the KEYS left, then the HANGMAN MENU on the next line.
        MutableComponent text = Component.empty();
        if (pickup.correctLeft() >= 0) {
            text.append(pickup.correctLeft() == 1 ? Component.translatable(KEY + "left_one")
                    : Component.translatable(KEY + "left", pickup.correctLeft()));
        }
        if (pickup.first()) {
            // OMORI's \c[4]HANGMAN MENU\c[0].
            Component menu = Component.translatable(KEY + "access.menu").withColor(OmoriMessageBox.YELLOW);
            text.append(text.getSiblings().isEmpty() ? "" : "\n").append(Component.translatable(KEY + "access", menu));
        }
        if (!text.getSiblings().isEmpty()) {
            OmoriMessageBox.show(text);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float frame = frame();
        int black = 0xFF000000;
        if (frame < BLACK_AT) {
            graphics.fill(0, 0, width, height, alpha(frame / BLACK_AT));
        } else if (frame >= RETURN_START) {
            graphics.fill(0, 0, width, height, alpha(1 - (frame - RETURN_START) / (RETURN_END - RETURN_START)));
        } else {
            // BLACK SPACE: nothing but the KEY, OMORI's 32 px tile on its 640 x 480 screen.
            graphics.fill(0, 0, width, height, black);
            float shown;
            if (frame < REVEAL_START || frame >= HIDE_END) {
                shown = 0;
            } else if (frame < REVEAL_END) {
                shown = (frame - REVEAL_START) / (REVEAL_END - REVEAL_START);
            } else if (frame < HIDE_START) {
                shown = 1;
            } else {
                shown = 1 - (frame - HIDE_START) / (HIDE_END - HIDE_START);
            }
            if (shown > 0) {
                drawKey(graphics, shown);
            }
        }
    }

    private void drawKey(GuiGraphics graphics, float alpha) {
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        double fit = Math.min(width * guiScale / 640, height * guiScale / 480);
        float unit = (float) ((fit >= 1 ? Math.floor(fit) : fit) / guiScale);
        char letter = pickup.letter().isEmpty() ? 'A' : pickup.letter().charAt(0);
        int[] uv = KeySprites.mapFrame(letter, KeySprites.steppingFrame(Util.getMillis()));
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.pose().pushPose();
        graphics.pose().translate(width / 2F - 16 * unit, height / 2F - 16 * unit, 0);
        graphics.pose().scale(unit, unit, 1);
        graphics.blit(KeySprites.MAP, 0, 0, uv[0], uv[1], KeySprites.SIZE, KeySprites.SIZE, KeySprites.MAP_W, KeySprites.MAP_H);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }

    private static int alpha(float amount) {
        return Math.round(Mth.clamp(amount, 0, 1) * 255) << 24;
    }
}
