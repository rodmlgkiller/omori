package com.omori.omorimod.event;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.network.SyncClassPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Re-sends the class to clients whenever their copy may be missing or stale. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ClassSyncEvents {

    private ClassSyncEvents() {
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassUtil.sync(player);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        // The attachment itself is copied by NeoForge (copyOnDeath); only the client copy needs refreshing.
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassUtil.sync(player);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassUtil.sync(player);
        }
    }

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClassUtil.sync(player);
        }
    }

    /** A player that comes into view of another also needs its class on that client. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
            PacketDistributor.sendToPlayer(watcher, SyncClassPayload.of(target));
        }
    }
}
