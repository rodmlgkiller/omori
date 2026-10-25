package com.omori.omorimod.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;

/**
 * Everything held still a while (WhiteSpaceSceneScreen's held lines: the way out's "...", faceless): every sound the
 * player hears paused (going on where it was after: the music too), and the client's own effects that run by the clock
 * (the camera's shake and turns, the screen's errors, the scenes) held, their clock ({@link #now()}) standing still
 * meanwhile. The game itself is paused by the screen (single player: its server, the world).
 */
public final class Freeze {

    /** Since when everything is held (-1: it isn't); how long it was held before, all told. */
    private static long since = -1, held;

    private Freeze() {
    }

    /** Whether everything is held now. */
    public static boolean on() {
        return since >= 0;
    }

    /** The clock the held effects run by: the game's milliseconds, but standing still while everything is held. */
    public static long now() {
        long real = Util.getMillis();
        return real - held - (since >= 0 ? real - since : 0);
    }

    /** How long everything has been held now (0 if it isn't). */
    public static long heldFor() {
        return since >= 0 ? Util.getMillis() - since : 0;
    }

    /** Everything held: its sounds paused. */
    public static void start() {
        if (since >= 0) {
            return;
        }
        since = Util.getMillis();
        Minecraft.getInstance().getSoundManager().pause();
    }

    /** Everything going on again where it was. */
    public static void stop() {
        if (since < 0) {
            return;
        }
        held += Util.getMillis() - since;
        since = -1;
        Minecraft.getInstance().getSoundManager().resume();
    }
}
