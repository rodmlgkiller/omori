package com.omori.omorimod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Over a scene played as a film (BlackSpaceScene.cinematic): nothing of the player's to do meanwhile (no moving, no
 * looking round, no items, no hotbar), nothing over it, not even the cursor. The scene closes it when it is over.
 */
public class CinematicScreen extends Screen {

    public CinematicScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        hideCursor();
    }

    /** (A screen frees the cursor: hidden over a film.) */
    static void hideCursor() {
        GLFW.glfwSetInputMode(Minecraft.getInstance().getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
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
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }
}
