package com.omori.omorimod.client;

import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * WHITE SPACE's LAPTOP told YES, to face STRANGER (blackspace/BlackSpace.enterFromWhiteSpace): the screen glitches and goes
 * black as it did from the CHURCH OF SOMETHING (ChurchScenes), all black by the time OMORI is taken to the RECITAL STAGE
 * (SceneActionPayload FACE_STRANGER); there, that map's own coming out of the black.
 */
public class FaceStrangerScreen extends Screen {

    /** In OMORI's frames (60 a second): the glitch seen first, then black, then taken there. */
    private static final int GLITCH = 14, COVERED = 25;
    private static final int ERRORS_MS = 1600;
    /** Waiting for the stage longer than this: given up. */
    private static final long GIVE_UP_MS = 8000;

    private long start = -1;
    private boolean sent;

    public FaceStrangerScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        if (start < 0) {
            start = Util.getMillis();
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.MARI_GLITCH.get(), 0.8F, 1));
            ForestStoryClient.screenErrors(ERRORS_MS);
        }
    }

    private float frames() {
        return (Util.getMillis() - start) * 60 / 1000F;
    }

    @Override
    public void tick() {
        float frames = frames();
        if (!sent && frames >= GLITCH + COVERED + 2) {
            sent = true;
            PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.FACE_STRANGER));
        }
        if (sent && (onStage() || frames >= GIVE_UP_MS * 60 / 1000F)) {
            onClose();
        }
    }

    private static boolean onStage() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == Headspace.RECITAL_STAGE
                && com.omori.omorimod.blackspace.BlackSpace.inSequences(player.level());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int alpha = Math.round(255 * Mth.clamp((frames() - GLITCH) / COVERED, 0, 1));
        if (alpha > 0) {
            graphics.fill(0, 0, width, height, alpha << 24);
        }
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
