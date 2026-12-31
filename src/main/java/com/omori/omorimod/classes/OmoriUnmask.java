package com.omori.omorimod.classes;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.OmoriUnmaskPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * An OMORI player seen, and seeing, as one of no OMORI class (its own map of them the server's; the clients' is
 * network/OmoriUnmaskPayload's) (the user, 2026-12-30, STRANGER's last stand: "el jugador
 * vera y se vera como si no fuera un jugador con la classe omori"): its HUD the game's own, its name its own in the list,
 * the chat and over its head, its skin its own. Only how it looks: it goes on being OMORI in everything else. Begun by
 * stranger/StrangerLastStand, flickering first ({@link #plainAt}); over when its fight begins again, when they die or
 * leave.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriUnmask {

    /**
     * Ticks from its start at which what is seen changes, from OMORI's to their own and back, in bursts: an even number
     * of them, so that it ends their own. OMORI for the last of it, a third of a second: what the RED HAND behind them
     * touches (stranger/LastScene#TOUCH; the user, 2026-12-31: "toque por la espalda al jugador cuando este justo cambiado
     * a omori haciendo que deje completamente de alternar con omori").
     */
    private static final int[] CHANGES = {3, 9, 11, 17, 20, 22, 29, 31, 36, 37, 42, 44, 46, 48, 49, 51, 53, 60};
    /** Ticks from its start after which nothing changes any more. */
    public static final int SETTLED = 60;

    /** The server's: whom, since which tick. */
    private static final Map<UUID, Long> SINCE = new HashMap<>();

    private OmoriUnmask() {
    }

    /** Whether, so many ticks after its start, what is seen is their own (no OMORI's). */
    public static boolean plainAt(long age) {
        if (age < 0) {
            return false;
        }
        int changes = 0;
        for (int at : CHANGES) {
            if (age >= at) {
                changes++;
            }
        }
        return changes % 2 == 0;
    }

    /** How many times what is seen has changed, so many ticks after its start (for sounds and tests). */
    public static int changes(long age) {
        int changes = age < 0 ? 0 : 1;
        for (int at : CHANGES) {
            if (age >= at) {
                changes++;
            }
        }
        return changes;
    }

    /**
     * Whether {@code player} is seen now as of no OMORI class: on a client, as the flicker has it; on the server (names
     * it writes), once it is over.
     */
    public static boolean plain(Player player) {
        if (player.level().isClientSide) {
            Long since = OmoriUnmaskPayload.client(player.getUUID());
            return since != null && plainAt(player.level().getGameTime() - since);
        }
        Long since = SINCE.get(player.getUUID());
        return since != null && player.level().getGameTime() - since >= SETTLED;
    }

    /** Whether it looks as an OMORI now: one, and not seen as of no OMORI class. */
    public static boolean looksOmori(Player player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI) && !plain(player);
    }

    /** It begins to flicker to its own at that tick of the world. */
    public static void put(ServerPlayer player, long since) {
        SINCE.put(player.getUUID(), since);
        tell(player.server);
    }

    /** Over and done: their names as they now are (in the list and in what the server writes). */
    public static void settle(MinecraftServer server) {
        for (UUID id : SINCE.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                refresh(player);
            }
        }
    }

    /** OMORI again, all of them. */
    public static void clear(MinecraftServer server) {
        if (SINCE.isEmpty()) {
            return;
        }
        Map<UUID, Long> were = new HashMap<>(SINCE);
        SINCE.clear();
        tell(server);
        for (UUID id : were.keySet()) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) {
                refresh(player);
            }
        }
    }

    /** OMORI again, that one. */
    public static void remove(ServerPlayer player) {
        if (SINCE.remove(player.getUUID()) != null) {
            tell(player.server);
            refresh(player);
        }
    }

    /** For tests: whether the server holds it so. */
    public static boolean heldForTests(UUID id) {
        return SINCE.containsKey(id);
    }

    private static void refresh(ServerPlayer player) {
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    private static void tell(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(new OmoriUnmaskPayload(new HashMap<>(SINCE)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PacketDistributor.sendToPlayer(player, new OmoriUnmaskPayload(new HashMap<>(SINCE)));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && SINCE.remove(player.getUUID()) != null) {
            tell(player.server);
        }
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.HIGHEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            remove(player);
        }
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        SINCE.clear();
    }
}
