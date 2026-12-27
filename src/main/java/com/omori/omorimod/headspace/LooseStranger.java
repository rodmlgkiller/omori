package com.omori.omorimod.headspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerArena;
import com.omori.omorimod.testplayer.TestPlayers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import javax.annotation.Nullable;

/**
 * STRANGER out of its spawn egg (StrangerEggItem; the user, 2026-12-27: "que stranger tenga un spawn egg"): anywhere, on
 * whatever ground is there (StrangerArena.Wild), and its fight as on the stage (stranger/StrangerFight). One at a time (it
 * is one player to the game, as the stage's, which comes first). Beaten, gone; nobody near for ALONE ticks, or the world
 * closed: gone (it is a player to the game: nothing of it is saved).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class LooseStranger {

    /** How near anyone must be for it to stay (blocks); how long alone before it goes (ticks). */
    private static final double NEAR = 128;
    private static final int ALONE = 1200;

    @Nullable
    private static StrangerPlayer standing;
    private static Vec3 home = Vec3.ZERO;
    private static float yaw;
    private static int alone;

    private LooseStranger() {
    }

    /** STRANGER there, turned that way; whether it could (none in the world already). */
    public static boolean put(ServerLevel level, Vec3 at, float turned) {
        if (standing() != null || ChurchStranger.standing() != null) {
            return false;
        }
        gone();
        standing = StrangerPlayer.stand(level, at, turned);
        home = at;
        yaw = turned;
        alone = 0;
        return true;
    }

    /** The one out of the egg, or null. */
    @Nullable
    public static StrangerPlayer standing() {
        return standing != null && !standing.isRemoved() ? standing : null;
    }

    public static boolean is(@Nullable StrangerPlayer stranger) {
        return stranger != null && stranger == standing;
    }

    /** Where it was put, and how turned. */
    public static Vec3 home() {
        return home;
    }

    public static float yaw() {
        return yaw;
    }

    public static StrangerArena arena() {
        return new StrangerArena.Wild(standing.serverLevel(), home);
    }

    public static void gone() {
        if (standing != null) {
            TestPlayers.leave(standing);
            standing = null;
        }
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (standing == null) {
            return;
        }
        if (standing.isRemoved()) {
            gone();
            return;
        }
        boolean someone = standing.serverLevel().players().stream()
                .anyMatch(p -> !p.isFakePlayer() && p.distanceToSqr(standing) < NEAR * NEAR);
        alone = someone ? 0 : alone + 1;
        if (alone > ALONE) {
            gone();
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onServerStopping(ServerStoppingEvent event) {
        gone();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        standing = null;
    }
}
