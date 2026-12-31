package com.omori.omorimod.stranger;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriDefeat;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.LooseStranger;
import com.omori.omorimod.headspace.StrangerPlayer;
import com.omori.omorimod.network.StrangerMusicPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * What STRANGER's fight has everyone there hear (the user, 2026-12-31: "ahora podrias poner estos 2 temas como musica del
 * boss, duelo para la fase 1 y dominium que empezara a soner justo cuando stranger diga im so tired en la fase 2"): the
 * user's own two songs. "Duelo" from the fight's start, through its clashes, until the black its STAB comes in; "Dominium"
 * from the very tick it says "I'm so tired", through its second phase and its last stand, until the ceiling breaks: its
 * last scene has none, as before. Whoever is there hears it, fighting or not; one taken or dead, nothing. Each is told as
 * it changes; played by client/stranger/StrangerMusicClient.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class StrangerMusic {

    /** What each was last told. */
    private static final Map<UUID, StrangerMusicPayload> TOLD = new HashMap<>();

    private StrangerMusic() {
    }

    /** What its fight has now (StrangerMusicPayload's). */
    public static int now() {
        if (StrangerFight.last().broken()) {
            return StrangerMusicPayload.QUIET;
        }
        StrangerPlayer one = StrangerFight.one();
        if (one == null || !one.fights()) {
            return StrangerMusicPayload.NONE;
        }
        StrangerDuel duel = StrangerFight.duel();
        return duel.saidTired() ? StrangerMusicPayload.DOMINIUM
                : duel.act() == StrangerDuel.Act.FINALE ? StrangerMusicPayload.QUIET : StrangerMusicPayload.DUELO;
    }

    /** Whether that one is where it is fought: on the stage; near the egg's; in what its last scene holds. */
    private static boolean there(ServerPlayer player) {
        if (StrangerFight.last().holds(player)) {
            return true;
        }
        StrangerPlayer one = StrangerFight.one();
        if (one == null || player.level() != one.level()) {
            return false;
        }
        return LooseStranger.is(one) ? player.distanceToSqr(one) < StrangerFight.SEES * StrangerFight.SEES
                : Headspace.mapAt(player.getX(), player.getY(), player.getZ()) == Headspace.RECITAL_STAGE;
    }

    /** (After its fight's own tick: what it says and what is heard with it, told together.) */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onServerTick(ServerTickEvent.Post event) {
        int now = now();
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            if (player.isFakePlayer()) {
                continue;
            }
            int song = now == StrangerMusicPayload.NONE || !there(player) ? StrangerMusicPayload.NONE
                    : !player.isAlive() || OmoriDefeat.active(player) ? StrangerMusicPayload.QUIET : now;
            StrangerMusicPayload told = new StrangerMusicPayload(song, StrangerFight.number());
            StrangerMusicPayload was = TOLD.put(player.getUUID(), told);
            if (was == null ? song != StrangerMusicPayload.NONE : was.song() != song || song != StrangerMusicPayload.NONE && was.fight() != told.fight()) {
                PacketDistributor.sendToPlayer(player, told);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        TOLD.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TOLD.clear();
    }
}
