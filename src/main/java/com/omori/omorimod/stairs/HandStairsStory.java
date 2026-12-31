package com.omori.omorimod.stairs;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.blackspace.BlackSpace;
import com.omori.omorimod.headspace.ChurchStranger;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.neighbors.NeighborsRoom;
import com.omori.omorimod.network.HandStairsPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What the server does of what comes after STRANGER (stairs/HandStairs): tells each what they have (the way down to the
 * hall open once they have beaten it, the way up once they have its KEY), gives them the KEY as they come to it, lays the
 * staircase's steps as someone comes to them, and takes whoever is up it to NEIGHBOR'S ROOM.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class HandStairsStory {

    /** Up it, NEIGHBOR'S ROOM comes this many ticks later: the white coming (OMORI's 100 frames) and held (40). */
    public static final int ARRIVES = 47;
    /** The steps are laid so many at a time (a chunk of them), as someone comes this near them (steps). */
    private static final int PIECE = 16, AHEAD = 40;

    private static final Map<UUID, HandStairs.State> TOLD = new HashMap<>();
    /** Who is up it, and the game's time NEIGHBOR'S ROOM comes at. */
    private static final Map<UUID, Long> ARRIVING = new HashMap<>();
    private static final BitSet LAID = new BitSet();

    private HandStairsStory() {
    }

    /** What that player has. */
    public static HandStairs.State has(ServerPlayer player) {
        return new HandStairs.State(player.getData(ModAttachments.STRANGER_BEATEN), player.getData(ModAttachments.HALL_KEY));
    }

    /** Whether that player has been up it to NEIGHBOR'S ROOM. */
    public static boolean climbed(ServerPlayer player) {
        return player.getData(ModAttachments.STAIRS_CLIMBED);
    }

    /** All of it still to come again (STRANGER's fight from nothing: stranger/StrangerFight#reset). */
    public static void reset(ServerPlayer player) {
        player.setData(ModAttachments.HALL_KEY, false);
        player.setData(ModAttachments.STAIRS_CLIMBED, false);
        ARRIVING.remove(player.getUUID());
    }

    /** Straight to what comes after STRANGER, it beaten and the KEY still there (/blackspace stairs). */
    public static void toHall(ServerPlayer player) {
        BlackSpace.rememberWayBack(player);
        ChurchStranger.reset(player);
        player.setData(ModAttachments.CHURCH_STRANGER, true);
        player.setData(ModAttachments.STRANGER_BEATEN, true);
        ChurchStranger.back(player);
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !BlackSpace.inSequences(player.level())) {
            return;
        }
        HandStairs.State has = tell(player);
        if (!player.isAlive() || player.isSpectator()) {
            return;
        }
        Vec3 at = player.position();
        ServerLevel level = player.serverLevel();
        if (Headspace.mapAt(at.x, at.y, at.z) == HandStairs.MAP) {
            ARRIVING.remove(player.getUUID());
            if (has.beaten() && !has.key() && near(at)) {
                take(player);
            }
            if (has.key() && at.z > HandStairs.foot() - AHEAD) {
                lay(level, 0);
            }
            return;
        }
        int step = HandStairs.step(at);
        if (step < 0) {
            return;
        }
        lay(level, step);
        if (at.y < HandStairs.top(step) - 6) {
            // (Out of it, however that was: back on it.)
            Vec3 on = HandStairs.on(step);
            player.resetFallDistance();
            player.setDeltaMovement(Vec3.ZERO);
            player.teleportTo(level, on.x, on.y, on.z, player.getYRot(), player.getXRot());
            return;
        }
        // (Up it: NEIGHBOR'S ROOM comes, wherever on it they are by then.)
        Long comes = ARRIVING.get(player.getUUID());
        if (comes == null) {
            if (step >= HandStairs.TOP) {
                ARRIVING.put(player.getUUID(), level.getGameTime() + ARRIVES);
                PacketDistributor.sendToPlayer(player, new HandStairsPayload(has.beaten(), has.key(), true));
            }
        } else if (level.getGameTime() >= comes) {
            ARRIVING.remove(player.getUUID());
            player.setData(ModAttachments.STAIRS_CLIMBED, true);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            BlackSpace.wayBackByWhiteSpace(player);
            NeighborsRoom.arrive(player);
        }
    }

    /** What that player has, told to its client whenever it is not what it was told last. */
    private static HandStairs.State tell(ServerPlayer player) {
        HandStairs.State has = has(player);
        if (!has.equals(TOLD.put(player.getUUID(), has))) {
            PacketDistributor.sendToPlayer(player, new HandStairsPayload(has.beaten(), has.key(), false));
        }
        return has;
    }

    private static boolean near(Vec3 at) {
        Vec3 key = HandStairs.key();
        double dx = at.x - key.x, dz = at.z - key.z;
        return dx * dx + dz * dz < HandStairs.KEY_REACH * HandStairs.KEY_REACH && Math.abs(at.y - HandStairs.floor()) < 3;
    }

    /** The KEY is that player's: as BLACK SPACE's own are had. */
    private static void take(ServerPlayer player) {
        player.setData(ModAttachments.HALL_KEY, true);
        tell(player);
        BlackSpace.gotKey(player);
    }

    /** The steps about that one, laid if they have not been since the server started. */
    private static void lay(ServerLevel level, int step) {
        for (int piece = Math.max(0, (step - PIECE) / PIECE); piece <= Math.min(step + AHEAD, HandStairs.STEPS) / PIECE; piece++) {
            if (!LAID.get(piece)) {
                LAID.set(piece);
                HandStairs.lay(level, piece * PIECE, (piece + 1) * PIECE);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
        ARRIVING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
        ARRIVING.clear();
        LAID.clear();
    }
}
