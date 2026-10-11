package com.omori.omorimod.client;

import net.minecraft.client.Minecraft;

/** Whether a scene is being played as a film: OMORI's STAB and defeats (DefeatScreen), BLACK SPACE's scenes and rides. */
public final class Cinematic {

    private Cinematic() {
    }

    /** No HUD at all meanwhile (OmoriKeys): no crosshair, hotbar, portrait, chat. */
    public static boolean playing() {
        Minecraft mc = Minecraft.getInstance();
        return mc.screen instanceof DefeatScreen || mc.screen instanceof CinematicScreen || BlackSpaceScene.cinematic();
    }
}
