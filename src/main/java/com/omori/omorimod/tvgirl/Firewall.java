package com.omori.omorimod.tvgirl;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Firewall (the user's, 2026-12-17): a passive of TV GIRL'S REMOTE EXECUTOR, there as soon as she has talked its OMORI
 * through it, turned on and off in her menu of hacks (client/RemoteExecutorScreen) at no cost. On: no GLITCH RIFTS come
 * near that OMORI (rift/GlitchRifts.comeTo); those already there go when they would. Off again: its next one comes as its
 * first one did.
 */
public final class Firewall {

    private Firewall() {
    }

    /** Whether that OMORI's REMOTE EXECUTOR has it: any that works. */
    public static boolean has(Player player) {
        return RemoteExecutor.usable(player);
    }

    /** Whether it is on for that OMORI. */
    public static boolean on(Player player) {
        return has(player) && RemoteExecutor.data(player).firewall();
    }

    /** Turned on or off (her menu of hacks). */
    public static void set(ServerPlayer player, boolean on) {
        if (has(player) && RemoteExecutor.data(player).firewall() != on) {
            RemoteExecutor.set(player, RemoteExecutor.data(player).withFirewall(on));
        }
    }
}
