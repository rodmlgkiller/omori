package com.omori.omorimod.whitespace;

import javax.annotation.Nullable;

/** OMORI's scenes played on the client (client/WhiteSpaceSceneScreen), started by the server (WhiteSpaceScenePayload). */
public enum Scene {
    /** WHITE SPACE (map 87). */
    WHITE_DOOR, LAPTOP, SKETCHBOOK, LIGHTBULB,
    /** NEIGHBOR'S ROOM (map 88): "Would you like to make toast?", and "Do you want to go back to WHITE SPACE?". */
    TOASTER, BACK_TO_WHITE_SPACE;

    /** The scene a thing plays when used, if any. */
    @Nullable
    public static Scene of(WhiteSpaceObject object) {
        return switch (object) {
            case WHITE_DOOR -> WHITE_DOOR;
            case LAPTOP -> LAPTOP;
            case SKETCHBOOK -> SKETCHBOOK;
            case LIGHTBULB -> LIGHTBULB;
            default -> null;
        };
    }
}
