package com.omori.omorimod.whitespace;

import javax.annotation.Nullable;

/** OMORI's scenes played on the client (client/SceneScreen), started by the server (ScenePayload). */
public enum Scene {
    /** WHITE SPACE (map 87). */
    WHITE_DOOR, LAPTOP, SKETCHBOOK, LIGHTBULB,
    /**
     * NEIGHBOR'S ROOM (map 88): "Would you like to make toast?"; WHITE SPACE's door at the bottom (back to WHITE SPACE,
     * or, now and then, look into its keyhole); what is behind the keyhole.
     */
    TOASTER, EXIT_DOOR, KEYHOLE,
    /** BLACK SPACE, all of its doors there: one of them opening, to be skipped (blackspace/BlackSpace.enter). */
    BLACK_DOOR,
    /** The Vast Forest: FOREST PLAYGROUND's mirror (map 92, event 51 and CE 403). */
    MIRROR,
    /** "Mari?": a few words, then follow or not; following, stay or not; TOAST. */
    MARI_TALK, MARI_TALK_FOLLOWING, MARI_TOAST, MARI_SORRY,
    /** "Mari?" at her picnic (what she can do there); setting one up ("don't rush me"). */
    MARI_TALK_PICNIC, MARI_BUSY,
    /** Lines someone says (BLACK SPACE's sequences: DialoguePayload). */
    DIALOGUE,
    /** A picnic: "Would you like to eat some?" YES: the screen white, eating, everyone well again. */
    PICNIC,
    /** The Vast Forest's story (headspace/ForestStory): a beat's lines, its cinematic. */
    STORY;

    /** Whether it plays in any dimension ("Mari?" goes along with OMORI, her picnic with her); else only OMORI's places. */
    public boolean anywhere() {
        return switch (this) {
            case MARI_TALK, MARI_TALK_FOLLOWING, MARI_TOAST, MARI_SORRY, MARI_TALK_PICNIC, MARI_BUSY, PICNIC, STORY -> true;
            default -> false;
        };
    }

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
