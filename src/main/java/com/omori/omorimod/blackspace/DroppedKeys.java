package com.omori.omorimod.blackspace;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.network.BlackSpaceEffectPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The BLACK KEYS left on the ground by who was beaten there (PLAYGROUND's: friends/FriendsFight; MEAT ROOM's:
 * faceless/MeatRoom), each player's its own: where it lies, by its sequence's map, until its player comes to it. Gone from
 * the world with one still lying there, it is its own already (where it lies isn't kept, and all of it was won).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DroppedKeys {

    private static final double REACH = 1.6;
    private static final Map<UUID, Map<Integer, Vec3>> DROPPED = new HashMap<>();

    private DroppedKeys() {
    }

    /** How long it lies there before it can be taken (ticks): whoever stands on it sees it too. And from when, for each. */
    private static final int LIES = 24;
    private static final Map<UUID, Long> SEEN_FROM = new HashMap<>();

    public static void drop(ServerPlayer player, int map, Vec3 at) {
        DROPPED.computeIfAbsent(player.getUUID(), u -> new HashMap<>()).put(map, at);
        SEEN_FROM.put(player.getUUID(), player.level().getGameTime() + LIES);
        tell(player, map);
    }

    /** Where that player's key lies on that map, or null. */
    @Nullable
    public static Vec3 at(ServerPlayer player, int map) {
        return DROPPED.getOrDefault(player.getUUID(), Map.of()).get(map);
    }

    /** Come into the sequence (or back): its key still lying there, if it was left. */
    static void tell(ServerPlayer player, int map) {
        Vec3 at = at(player, map);
        if (at != null) {
            PacketDistributor.sendToPlayer(player, new BlackSpaceEffectPayload(BlackSpaceEffectPayload.Effect.KEY_DROPPED, at));
        }
    }

    /** All of them forgotten for {@code player} (/blackspace reset). */
    static void forget(ServerPlayer player) {
        DROPPED.remove(player.getUUID());
        SEEN_FROM.remove(player.getUUID());
    }

    /** The one lying on that map forgotten: {@code player} died there. */
    static void forget(ServerPlayer player, int map) {
        DROPPED.getOrDefault(player.getUUID(), new HashMap<>()).remove(map);
    }

    /** Whether {@code player} comes to its key there now: taken (BlackSpace has it then). */
    static boolean takes(ServerPlayer player, int map) {
        Vec3 at = at(player, map);
        if (at == null || player.level().getGameTime() < SEEN_FROM.getOrDefault(player.getUUID(), 0L) || player.position().distanceToSqr(at) > REACH * REACH) {
            return false;
        }
        DROPPED.get(player.getUUID()).remove(map);
        return true;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Map<Integer, Vec3> left = DROPPED.remove(event.getEntity().getUUID());
        if (left != null && event.getEntity() instanceof ServerPlayer player) {
            left.keySet().forEach(map -> BlackSpace.keyHad(player, BlackSpaceSequence.onMap(map)));
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        DROPPED.clear();
    }

    /** The map a key told to a client lies on. */
    public static int mapOf(Vec3 at) {
        return Headspace.mapAt(at.x, at.y, at.z);
    }
}
