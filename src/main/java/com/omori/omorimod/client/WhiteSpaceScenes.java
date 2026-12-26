package com.omori.omorimod.client;

import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.whitespace.Scene;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

/**
 * WHITE SPACE's things' scenes (OmoriSource map 87; SceneScreen plays them): the WHITE DOOR (event 2: its picture out
 * of a white screen, OPEN THE DOOR with the knife, DO NOTHING), the LAPTOP (event 3: STARE AT THE SCREEN, OPEN YOUR
 * JOURNAL, LOG OFF), the SKETCHBOOK (event 28 and TDS' Scene_Sketchbook: its pages, which SceneScreen shows) and the
 * LIGHTBULB (event 24: "pitch black inside"). What counts (the LAPTOP logged off, the SKETCHBOOK opened, the door
 * opened) goes to the server.
 */
final class WhiteSpaceScenes extends SceneScreen {

    private static final Art DOOR = new Art("ws_door", 640, 480, WHITE);
    private static final Art LAPTOP = new Art("ws_laptop", 640, 480, BLACK);
    private static final Art JOURNAL = new Art("ws_laptop_journal", 640, 480, BLACK);
    private static final Art LIGHTBULBS = new Art("lightbulbs", 1920, 1440, WHITE);

    private WhiteSpaceScenes(Scene scene, boolean canOpen) {
        super(scene, canOpen);
    }

    /** The scene of one of WHITE SPACE's things. */
    static SceneScreen forScene(Scene scene, boolean canOpen) {
        WhiteSpaceScenes screen = new WhiteSpaceScenes(scene, canOpen);
        switch (scene) {
            case WHITE_DOOR -> screen.door();
            case LAPTOP -> screen.laptop();
            case SKETCHBOOK -> screen.sketchbook();
            case LIGHTBULB -> screen.lightbulb();
            default -> throw new IllegalArgumentException("not one of WHITE SPACE's: " + scene);
        }
        return screen;
    }

    /** The WHITE DOOR's scene skipped (gone out by it before): through at once, the door opened and closed behind. */
    void skippable() {
        skipWith(() -> {
            PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.OPEN_DOOR));
            PacketDistributor.sendToServer(new SceneActionPayload(SceneActionPayload.Action.WALK_IN));
            onClose();
        });
    }

    /** Event 2. */
    private void door() {
        // Tint white 30; the picture, wait 60, it shows over 60; tint back over 30; wait 20.
        then(f -> {
            white.to(1, 30);
            pictures.put(2, new Picture(DOOR, 0, 0));
            return true;
        });
        then(wait(60), opacity(2, 1, 60), tint(0, 30), wait(20));
        // Without the knife there is only DO NOTHING.
        List<Component> choices = canOpen ? List.of(line("white_door.open"), line("white_door.nothing"))
                : List.of(line("white_door.nothing"));
        then(message(line("white_door"), choices, choices.size() - 1, choice -> {
            if (canOpen && choice == 0) {
                // The picture goes; wait 50, the door opens (in the world, for everyone near), wait 120; OMORI walks in
                // (here: the screen goes white over 120, wait 100, and the player is through), and it closes behind.
                now(join(erasePicture(2), wait(50), send(SceneActionPayload.Action.OPEN_DOOR), wait(120), tint(1, 120),
                        wait(100), send(SceneActionPayload.Action.WALK_IN), wait(40)));
            } else {
                skipWith(null);
                now(join(new Step[]{wait(20), message(line("white_door.stared"))}, erasePicture(2)));
            }
        }));
    }

    /** Tint white 30, the picture fades over 30 and goes, tint back over 30. */
    private Step[] erasePicture(int id) {
        return new Step[]{f -> {
            white.to(1, 30);
            return true;
        }, opacity(id, 0, 30), erase(id), tint(0, 30)};
    }

    /** Event 3. */
    private void laptop() {
        then(sound(ModSounds.WHITE_SPACE_LAPTOP, 1), message(line("laptop.boot")), fadeOut(), wait(20),
                show(2, LAPTOP), wait(1), fadeIn(), call(this::laptopMenu));
    }

    /** START: STARE AT THE SCREEN, OPEN YOUR JOURNAL or LOG OFF (also on cancel). */
    private void laptopMenu() {
        List<Component> choices = List.of(line("laptop.stare"), line("laptop.journal"), line("laptop.log_off"));
        now(wait(20), message(line("laptop.ask"), choices, 2, choice -> {
            switch (choice) {
                case 0 -> now(wait(100), message(line("laptop.stared")), call(this::laptopMenu));
                // The journal (CommonEvent 1 opens OMORI's save menu there): it stays until a key.
                case 1 -> now(fadeOut(), wait(20), show(3, JOURNAL), wait(1), fadeIn(), wait(15), anyKey(), wait(15),
                        fadeOut(), wait(20), erase(3), wait(1), fadeIn(), wait(15), call(this::laptopMenu));
                default -> now(fadeOut(), erase(2), sound(ModSounds.STAT_DOWN, 1.5F), fadeIn(), wait(15),
                        message(line("laptop")), send(SceneActionPayload.Action.LOOKED));
            }
        }));
    }

    /** Event 28. */
    private void sketchbook() {
        then(message(line("sketchbook"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                now(wait(25), sound(ModSounds.WHITE_SPACE_MESS_PAPER, 1), send(SceneActionPayload.Action.LOOKED), f -> {
                    if (page < 0) {
                        page = 0;
                    }
                    return false;
                });
            }
        }));
    }

    /** Event 24. */
    private void lightbulb() {
        then(message(line("lightbulb"), List.of(line("yes"), line("no")), 1, choice -> {
            if (choice == 0) {
                // Its drawings [0, 1, 2], 18 frames between them, over and over.
                now(wait(10), fadeOut(), f -> {
                    pictures.put(2, new Picture(LIGHTBULBS, 0, 18, 0, 1, 2));
                    return true;
                }, opacity(2, 1, 30), wait(40), fadeIn(), wait(120), message(line("lightbulb.inside")), wait(45),
                        fadeOut(), erase(2), wait(30), fadeIn());
            }
        }));
    }
}
