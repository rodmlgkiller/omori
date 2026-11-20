package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * NEIGHBOR'S ROOM's scenes (OmoriSource map 88; SceneScreen plays them): its toaster ("Would you like to make
 * toast?"), WHITE SPACE's door at its bottom (back to WHITE SPACE, or a look into its keyhole), what is behind the
 * keyhole, and the door locked after.
 */
final class NeighborsScenes extends SceneScreen {

    private static final String NEIGHBORS = "neighbors." + OmoriMod.MOD_ID + ".";

    /** OMORI's whitespace_something.webm (what is behind the keyhole): its 34 frames at 30 a second, half size. */
    private static final Art KEYHOLE = new Art(OmoriSprites.rl("textures/neighbors/keyhole.png"), 1920, 1440, 320, 240, 6, BLACK);
    private static final int KEYHOLE_FRAMES = 34;

    private NeighborsScenes(Scene scene, boolean canOpen) {
        super(scene, canOpen);
    }

    /** The scene of one of NEIGHBOR'S ROOM's things. */
    static SceneScreen forScene(Scene scene, boolean canOpen) {
        NeighborsScenes screen = new NeighborsScenes(scene, canOpen);
        switch (scene) {
            case TOASTER -> screen.toaster();
            case EXIT_DOOR -> screen.exitDoor();
            case KEYHOLE -> screen.keyhole();
            case LOCKED -> screen.locked();
            default -> throw new IllegalArgumentException("not one of NEIGHBOR'S ROOM's: " + scene);
        }
        return screen;
    }

    /** Event 13: "Would you like to make toast?" YES / NO (the toaster's drawings are in the world). */
    private void toaster() {
        then(message(Component.translatable(NEIGHBORS + "toast"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(send(SceneActionPayload.Action.TOAST));
            }
        }));
    }

    /**
     * WHITE SPACE's door at the bottom of the room (event 6): "Do you want to go back to WHITE SPACE?" (YES: white over
     * 60 frames, then there), or "You feel the presence of SOMETHING behind the door. Look into the keyhole?".
     */
    private void exitDoor() {
        List<Component> choices = List.of(Component.translatable(NEIGHBORS + "exit.back"), Component.translatable(NEIGHBORS + "exit.keyhole"),
                line("white_door.nothing"));
        then(message(line("laptop.ask"), choices, 2, choice -> {
            if (!canOpen && choice < 2) {
                // Looked through the keyhole less than 5 minutes ago: the door is locked (the server says so).
                now(send(choice == 0 ? SceneActionPayload.Action.BACK_TO_WHITE_SPACE : SceneActionPayload.Action.KEYHOLE));
            } else if (choice == 0) {
                now(message(Component.translatable(NEIGHBORS + "back_to_white_space"), List.of(line("yes"), line("no")), 1, yes -> {
                    if (yes == 0) {
                        now(tint(1, 60), send(SceneActionPayload.Action.BACK_TO_WHITE_SPACE), wait(40));
                    }
                }));
            } else if (choice == 1) {
                // LOOK INTO THE KEYHOLE: straight to it, nothing more asked.
                now(send(SceneActionPayload.Action.KEYHOLE));
            }
        }));
    }

    /**
     * Through the keyhole (event 6, page 5): wait 20, SE_something_disappears and the video (its own sound), the screen
     * goes black, wait 60, SE_Door_Unlock, wait 60, the room again.
     */
    private void keyhole() {
        int[] frames = new int[KEYHOLE_FRAMES];
        for (int i = 0; i < KEYHOLE_FRAMES; i++) {
            frames[i] = i;
        }
        then(wait(20), sound(ModSounds.NEIGHBORS_SOMETHING_DISAPPEARS, 1), sound(ModSounds.NEIGHBORS_KEYHOLE, 1), call(() -> {
            Picture video = new Picture(KEYHOLE, 1, 1, frames);
            video.once = true;
            pictures.put(2, video);
        }), wait(KEYHOLE_FRAMES * 2), fadeOut(), erase(2), wait(60), sound(ModSounds.NEIGHBORS_DOOR_UNLOCK, 1), wait(60), fadeIn());
    }

    /** Looking again: SE_locked_door, "The door is locked.". */
    private void locked() {
        then(wait(20), sound(ModSounds.NEIGHBORS_LOCKED_DOOR, 1), wait(80), message(Component.translatable(NEIGHBORS + "locked")));
    }
}
