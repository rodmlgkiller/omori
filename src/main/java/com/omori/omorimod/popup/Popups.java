package com.omori.omorimod.popup;

import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.PopupPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Server side: sends damage props to the players around. Who decides whether a prop exists is the caller: HP damage,
 * healing and MISS only when an omori player is involved (see OmoriCombat), JUICE changes always (see JuiceUtil);
 * omori players also see every other entity heal.
 * Everyone near sees them, omori or not; only omori players get health bars.
 */
public final class Popups {

    /** Farther than this (blocks), props aren't sent. */
    private static final double RANGE = 64;

    private Popups() {
    }

    /** Every player near {@code target}, and target itself if it is a player (an omori sees it over its portrait). */
    public static void showAround(Entity target, Popup popup, int amount) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        PopupPayload payload = new PopupPayload(target.getId(), popup, amount);
        for (ServerPlayer watcher : level.getChunkSource().chunkMap.getPlayers(target.chunkPosition(), false)) {
            if (watcher != target && watcher.distanceToSqr(target) < RANGE * RANGE) {
                PacketDistributor.sendToPlayer(watcher, payload);
            }
        }
        if (target instanceof ServerPlayer self) {
            PacketDistributor.sendToPlayer(self, payload);
        }
    }

    /** Only the omori players near {@code target} (e.g. any entity healing: omori players notice everything). */
    public static void showToOmoriAround(Entity target, Popup popup, int amount) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }
        PopupPayload payload = new PopupPayload(target.getId(), popup, amount);
        for (ServerPlayer watcher : level.getChunkSource().chunkMap.getPlayers(target.chunkPosition(), false)) {
            if (watcher != target && watcher.distanceToSqr(target) < RANGE * RANGE
                    && ClassUtil.hasClass(watcher, OmoriClassRules.OMORI)) {
                PacketDistributor.sendToPlayer(watcher, payload);
            }
        }
    }
}
