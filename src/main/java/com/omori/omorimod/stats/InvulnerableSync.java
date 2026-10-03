package com.omori.omorimod.stats;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.InvulnerablePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Keeps each omori player's client told which nearby living entities are invulnerable (see InvulnerablePayload). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class InvulnerableSync {

    /** Health bars are drawn up to this distance, so that's as far as we need to look. */
    public static final double RANGE = 32;
    private static final int INTERVAL_TICKS = 20;

    /** Per omori player: the ids we told its client are invulnerable. */
    private static final Map<UUID, Set<Integer>> SENT = new ConcurrentHashMap<>();

    private InvulnerableSync() {
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % INTERVAL_TICKS != 0) {
            return;
        }
        if (!ClassUtil.hasClass(player, OmoriClassRules.OMORI)) {
            SENT.remove(player.getUUID());
            return;
        }
        Set<Integer> now = new HashSet<>();
        for (LivingEntity entity : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(RANGE), entity -> entity != player && entity.isInvulnerable())) {
            now.add(entity.getId());
        }
        Set<Integer> sent = SENT.computeIfAbsent(player.getUUID(), uuid -> new HashSet<>());
        for (int id : now) {
            if (!sent.contains(id)) {
                PacketDistributor.sendToPlayer(player, new InvulnerablePayload(id, true));
            }
        }
        for (int id : sent) {
            if (!now.contains(id)) {
                PacketDistributor.sendToPlayer(player, new InvulnerablePayload(id, false));
            }
        }
        sent.clear();
        sent.addAll(now);
    }

    /** A new dimension / respawn / login means a fresh client entity list: send everything again. */
    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        SENT.remove(event.getEntity().getUUID());
    }
}
