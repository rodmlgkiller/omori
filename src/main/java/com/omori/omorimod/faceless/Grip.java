package com.omori.omorimod.faceless;

import com.omori.omorimod.OmoriMod;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import com.omori.omorimod.followup.FollowUps;
import com.omori.omorimod.network.FollowUpActPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * OMORI held by one of MEAT ROOM's faceless ones, or of those KING CRAWLER shakes off it (the user, 2026-12-23): by its leg, from a hole it stepped on, or down on
 * its back under one that dived at it. It can't leave where it is (its own client keeps it there: client/FollowUpClient, as
 * in the follow-ups done to a player), it can hit; until whoever holds it is beaten, or gone, or it is itself.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Grip {

    /** How long nobody can catch it again after it is let go (ticks); on its feet again, of them. */
    static final int SPARED = 60;
    /** Further than this from where it was caught (blocks): taken away by something else, so not held any more. */
    private static final double LOST = 5;

    private record Held(FacelessMob by, boolean down, Vec3 at) {
    }

    private static final Map<UUID, Held> HELD = new HashMap<>();
    private static final Map<UUID, Long> SPARES = new HashMap<>();

    private Grip() {
    }

    public static boolean held(Player player) {
        return HELD.containsKey(player.getUUID());
    }

    /** Whether one of them may catch it now: not held, nor just let go, nor in the middle of a follow-up. */
    static boolean open(ServerPlayer player) {
        return !held(player) && player.level().getGameTime() >= SPARES.getOrDefault(player.getUUID(), 0L) && !FollowUps.busy(player);
    }

    static void take(ServerPlayer player, FacelessMob by, boolean down) {
        HELD.put(player.getUUID(), new Held(by, down, player.position()));
        player.stopRiding();
        player.setSprinting(false);
        FollowUps.seen(player, by, down ? FollowUpActPayload.PINNED : FollowUpActPayload.GRABBED, FollowUpActPayload.UNTIL_TOLD);
    }

    /** (Wherever that is: by whoever holds it, MEAT ROOM's own going on or not.) */
    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        for (UUID id : List.copyOf(HELD.keySet())) {
            Held held = HELD.get(id);
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
            boolean there = player != null && player.level() == held.by.level() && held.by.there(player);
            if (!there || !held.by.isAlive() || held.by.isRemoved() || !held.by.holds() || player.position().distanceTo(held.at) > LOST) {
                letGo(event.getServer(), id, there);
            }
        }
    }

    private static void letGo(MinecraftServer server, UUID id, boolean stands) {
        Held held = HELD.remove(id);
        ServerPlayer player = server.getPlayerList().getPlayer(id);
        held.by.letGo();
        if (player == null) {
            return;
        }
        SPARES.put(id, player.level().getGameTime() + SPARED);
        // (Beaten, gone from there: straight out of it.)
        FollowUps.seen(player, held.by, held.down && stands ? FollowUpActPayload.UP : FollowUpActPayload.NONE, held.down && stands ? FollowUps.UP_TICKS : 0);
    }

    /** MEAT ROOM over: whoever is held by one of its. */
    static void over(ServerLevel level) {
        for (UUID id : List.copyOf(HELD.keySet())) {
            if (!HELD.get(id).by.isShaken()) {
                letGo(level.getServer(), id, false);
            }
        }
    }

    static void forget() {
        HELD.clear();
        SPARES.clear();
    }
}
