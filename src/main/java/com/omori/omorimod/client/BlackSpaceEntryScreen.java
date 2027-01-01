package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The way into BLACK SPACE from WHITE SPACE's LAPTOP (map 87's event 3, page 6): SE_Laptop and black at once; 180
 * frames later sys_blackletter2 and fa_horror_2's first drawing (the keys spelling WELCOME TO BLACK SPACE) coming out
 * of the black over 60 frames; 200 frames; black again; 75 frames; then in (SceneActionPayload BLACK_SPACE_ENTER),
 * the screen black until BLACK SPACE is there.
 * <p>
 * From the second time on, WHITE SPACE's skip button over it: black, quiet and in at once (the user, 2027-01-01: "añade
 * tambien un boton para skipear la animacion de entrar al blackspace por el portatil despues de la primera vez").
 */
public class BlackSpaceEntryScreen extends Screen {

    private static final ResourceLocation WELCOME = OmoriSprites.rl("textures/blackspace/welcome.png");
    private static final int PICTURE_W = 640, PICTURE_H = 480;
    /** In OMORI's frames (60 a second). */
    private static final int LETTER = 180, UNCOVERED = 60, SHOWN = 200, COVERED = 20, AFTER = 75;
    private static final int IN = LETTER + UNCOVERED + SHOWN + COVERED + AFTER;
    /** Waiting for BLACK SPACE longer than this: given up. */
    private static final long GIVE_UP_MS = 8000;

    /** Its skip button (none the first time), and what has been heard of it, to be cut short with it. */
    @Nullable
    private final SkipButton skip;
    private final List<SoundInstance> heard = new ArrayList<>();
    /** When it began, and when it asked to go in (ms; -1: not yet). */
    private long start = -1, sentAt = -1;
    private boolean letter;

    public BlackSpaceEntryScreen(boolean skippable) {
        super(Component.empty());
        skip = skippable ? new SkipButton() : null;
    }

    @Override
    protected void init() {
        if (start < 0) {
            start = Util.getMillis();
            sound(ModSounds.WHITE_SPACE_LAPTOP.value(), 0.55F);
        }
    }

    private void sound(net.minecraft.sounds.SoundEvent sound, float volume) {
        SoundInstance playing = SimpleSoundInstance.forUI(sound, 1, volume);
        heard.add(playing);
        Minecraft.getInstance().getSoundManager().play(playing);
    }

    private float frames() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    @Override
    public void tick() {
        if (sentAt < 0) {
            float frames = frames();
            if (!letter && frames >= LETTER) {
                letter = true;
                sound(ModSounds.BLACK_SPACE_LETTER.value(), 0.9F);
            }
            if (frames >= IN) {
                in();
            }
        }
        if (sentAt >= 0 && (WhiteSpaceClient.inOmoriPlace() && BlackSpaceClient.inBlackSpace() || Util.getMillis() - sentAt >= GIVE_UP_MS)) {
            onClose();
        }
    }

    /** All of it shown, or enough of it: into BLACK SPACE (the screen black from here on, until it is there). */
    private void in() {
        sentAt = Util.getMillis();
        PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.BLACK_SPACE_ENTER));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (skip != null && sentAt < 0 && skip.clicked(mouseX, mouseY, width, height)) {
            skip();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** For tests too: as if its skip button were clicked. */
    public void skip() {
        if (skip != null && sentAt < 0) {
            heard.forEach(Minecraft.getInstance().getSoundManager()::stop);
            in();
        }
    }

    /** For tests: whether it has its skip button. */
    public boolean skippable() {
        return skip != null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF000000);
        if (sentAt >= 0) {
            return;
        }
        picture(graphics);
        if (skip != null) {
            skip.render(graphics, mouseX, mouseY, width, height);
        }
    }

    /** What it shows at this moment: the keys spelling WELCOME TO BLACK SPACE, coming out of the black and back into it. */
    private void picture(GuiGraphics graphics) {
        float frames = frames();
        float alpha = Math.min(Mth.clamp((frames - LETTER) / UNCOVERED, 0, 1),
                1 - Mth.clamp((frames - LETTER - UNCOVERED - SHOWN) / COVERED, 0, 1));
        if (alpha <= 0) {
            return;
        }
        // OMORI's 640 x 480 screen, as big as fits.
        float scale = Math.min(width / (float) PICTURE_W, height / (float) PICTURE_H);
        int w = Math.round(PICTURE_W * scale), h = Math.round(PICTURE_H * scale);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, alpha);
        graphics.blit(WELCOME, (width - w) / 2, (height - h) / 2, w, h, 0, 0, PICTURE_W, PICTURE_H, PICTURE_W, PICTURE_H);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
