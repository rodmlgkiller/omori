package com.omori.omorimod.client;

import com.omori.omorimod.network.SceneActionPayload;
import com.omori.omorimod.whitespace.Scene;

/**
 * One of BLACK SPACE's doors opening, all of them there (STRANGER beaten: blackspace/BlackSpace.enter): nothing over the room but the
 * WHITE DOOR's skip button, until OMORI is through (the user, 2027-01-01: "habra un boton para skipear su animacion como en la puerta
 * del white space"). Skipped, OMORI is through it at once.
 */
final class BlackDoorScene extends SceneScreen {

    /** Nothing come of the door after this long (frames): over all the same. It takes 210 (BlackSpace.THROUGH_AFTER). */
    private static final int AT_MOST = 480;

    BlackDoorScene() {
        super(Scene.BLACK_DOOR, true);
        then(f -> !BlackSpaceClient.inBlackSpace() || f > AT_MOST);
    }

    @Override
    void skippable() {
        skipTo(SceneActionPayload.Action.BLACK_DOOR_SKIP);
    }
}
