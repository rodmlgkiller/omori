package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * OMORI's arrival in WHITE SPACE (OmoriSource map 999, its second page), at OMORI's 60 frames a second: the
 * hand-drawn slides over AMB_SLIDE, "WELCOME TO WHITE SPACE." and "YOU HAVE BEEN LIVING HERE FOR AS LONG AS YOU CAN
 * REMEMBER." (each with SE_slide_change, every slide boiling through its 3 drawings), black, a slow white-out, the
 * ambience fading away, and WHITE SPACE fading in out of the white while its music starts. The player can't move
 * meanwhile (Esc doesn't close it).
 */
public class WhiteSpaceIntroScreen extends Screen {

    private static final ResourceLocation SLIDES = OmoriSprites.rl("textures/whitespace/00_intro.png");
    /** 00_Intro.png: 3 x 3 slides of 640 x 480: blank, WELCOME TO WHITE SPACE, YOU HAVE BEEN LIVING HERE... */
    private static final int SLIDE_W = 640, SLIDE_H = 480, SHEET_W = 1920, SHEET_H = 1440;
    /** setPictureAnimation(..., 25): each drawing 25 frames. */
    private static final int BOIL_FRAMES = 25;

    // The event's waits, in frames.
    private static final int WELCOME = 207, WELCOME_END = 307, REMEMBER = 407, SLIDES_END = 614;
    /** Black for 120, then a 120-frame tint to white. */
    private static final int WHITEN_START = 734, WHITEN_END = 854;
    /** Wait 60, fade the ambience out over 3 s, wait 220 more: to WHITE SPACE. */
    private static final int AMBIENCE_FADE_START = 914, AMBIENCE_FADE_END = 1094, ARRIVAL = 1134;
    /** Wait 10, then the 120-frame tint back to normal. */
    private static final int REVEAL_START = 1144, REVEAL_END = 1264;

    /** WHITE SPACE as Minecraft lights it (its lightmap never goes past 252), so the white-out matches the room. */
    private static final int WHITE = 252;

    private static long playingSince = -1;

    private final long start = Util.getMillis();
    private final Ambience ambience = new Ambience();
    private boolean welcomeSound, rememberSound;

    public WhiteSpaceIntroScreen() {
        super(Component.translatable("whitespace." + OmoriMod.MOD_ID + ".intro"));
    }

    /** Whether the intro hasn't reached WHITE SPACE yet (its music waits for it). */
    public static boolean beforeArrival() {
        return Minecraft.getInstance().screen instanceof WhiteSpaceIntroScreen intro && intro.frame() < ARRIVAL;
    }

    private float frame() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    @Override
    protected void init() {
        if (playingSince != start) {
            playingSince = start;
            Minecraft.getInstance().getSoundManager().play(ambience);
        }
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
        if (!welcomeSound && frame >= WELCOME) {
            welcomeSound = true;
            slideSound();
        }
        if (!rememberSound && frame >= REMEMBER) {
            rememberSound = true;
            slideSound();
        }
        if (frame >= REVEAL_END) {
            onClose();
        }
    }

    private static void slideSound() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.WHITE_SPACE_SLIDE.value(), 1, 0.5F));
    }

    @Override
    public void removed() {
        Minecraft.getInstance().getSoundManager().stop(ambience);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float frame = frame();
        if (frame < SLIDES_END) {
            graphics.fill(0, 0, width, height, 0xFF000000);
            drawSlide(graphics, slide(frame));
        } else if (frame < WHITEN_START) {
            graphics.fill(0, 0, width, height, 0xFF000000);
        } else if (frame < WHITEN_END) {
            int grey = Math.round((frame - WHITEN_START) / (WHITEN_END - WHITEN_START) * WHITE);
            graphics.fill(0, 0, width, height, 0xFF000000 | grey << 16 | grey << 8 | grey);
        } else if (frame < REVEAL_START) {
            graphics.fill(0, 0, width, height, 0xFF000000 | WHITE << 16 | WHITE << 8 | WHITE);
        } else {
            float alpha = 1 - Mth.clamp((frame - REVEAL_START) / (REVEAL_END - REVEAL_START), 0, 1);
            graphics.fill(0, 0, width, height, Math.round(alpha * 255) << 24 | WHITE << 16 | WHITE << 8 | WHITE);
        }
    }

    /** Which of the 9 drawings shows: the slide's row (blank, welcome, remember) and its boiling drawing. */
    private static int slide(float frame) {
        int row, since;
        if (frame < WELCOME) {
            row = 0;
            since = 0;
        } else if (frame < WELCOME_END) {
            row = 1;
            since = WELCOME;
        } else if (frame < REMEMBER) {
            row = 0;
            since = WELCOME_END;
        } else {
            row = 2;
            since = REMEMBER;
        }
        return row * 3 + (int) ((frame - since) / BOIL_FRAMES) % 3;
    }

    /** OMORI's 640 x 480 slide, as big as fits (the slides are black paper, like the bars beside them). */
    private void drawSlide(GuiGraphics graphics, int index) {
        float scale = Math.min(width / (float) SLIDE_W, height / (float) SLIDE_H);
        RenderSystem.enableBlend();
        graphics.pose().pushPose();
        graphics.pose().translate((width - SLIDE_W * scale) / 2, (height - SLIDE_H * scale) / 2, 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.blit(SLIDES, 0, 0, (index % 3) * SLIDE_W, (index / 3) * SLIDE_H, SLIDE_W, SLIDE_H, SHEET_W, SHEET_H);
        graphics.pose().popPose();
    }

    /**
     * AMB_SLIDE at 90% under the slides, fading out over 3 s once they are gone. OMORI loops only part of it (the
     * file's LOOPSTART / LOOPLENGTH tags), which Minecraft can't: amb_slide.ogg is that already played out, long
     * enough for the whole intro.
     */
    private class Ambience extends AbstractTickableSoundInstance {

        Ambience() {
            super(ModSounds.WHITE_SPACE_SLIDE_AMBIENCE.value(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
            looping = false;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.9F;
        }

        @Override
        public void tick() {
            float frame = frame();
            if (frame >= AMBIENCE_FADE_END) {
                stop();
            } else if (frame >= AMBIENCE_FADE_START) {
                volume = 0.9F * (1 - (frame - AMBIENCE_FADE_START) / (AMBIENCE_FADE_END - AMBIENCE_FADE_START));
            }
        }
    }
}
