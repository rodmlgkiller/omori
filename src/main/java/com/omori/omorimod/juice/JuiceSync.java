package com.omori.omorimod.juice;

import com.omori.omorimod.ModAttachments;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.EntityJuicePayload;
import com.omori.omorimod.stats.InvulnerableSync;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Whose JUICE each player sees over its head, under its HEART (the user, 2026-12-24): an omori player sees that of anyone
 * near that hasn't all of its JUICE; and everyone, omori or not, that of the omori players near, at all times. Each
 * player's client is told of them as they change (client/EntityOverlays draws them).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceSync {

    private static final int INTERVAL_TICKS = 4;
    /** Per player: what its client was told, by entity id. */
    private static final Map<UUID, Map<Integer, Juice>> SENT = new ConcurrentHashMap<>();

    private JuiceSync() {
    }

    /** Whether {@code viewer} sees {@code entity}'s JUICE. */
    public static boolean seen(Player viewer, LivingEntity entity) {
        if (entity == viewer) {
            return false;
        }
        if (JuiceUtil.isOmori(entity)) {
            return true;
        }
        if (!JuiceUtil.isOmori(viewer) || !entity.hasData(ModAttachments.JUICE)) {
            return false;
        }
        Juice juice = JuiceUtil.get(entity);
        return juice.current() < juice.max();
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % INTERVAL_TICKS != 0 || player.isFakePlayer()) {
            return;
        }
        Map<Integer, Juice> now = new HashMap<>();
        for (LivingEntity entity : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(InvulnerableSync.RANGE), entity -> entity.isAlive() && seen(player, entity))) {
            now.put(entity.getId(), JuiceUtil.get(entity));
        }
        Map<Integer, Juice> sent = SENT.computeIfAbsent(player.getUUID(), id -> new HashMap<>());
        now.forEach((id, juice) -> {
            if (!juice.equals(sent.get(id))) {
                PacketDistributor.sendToPlayer(player, new EntityJuicePayload(id, true, juice));
            }
        });
        for (int id : sent.keySet()) {
            if (!now.containsKey(id)) {
                PacketDistributor.sendToPlayer(player, new EntityJuicePayload(id, false, Juice.DEFAULT));
            }
        }
        sent.clear();
        sent.putAll(now);
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    /** (A client that forgets who was there: told again.) */
    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
