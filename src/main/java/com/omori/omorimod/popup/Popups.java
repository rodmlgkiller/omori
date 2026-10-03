package com.omori.omorimod.popup;

import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.network.PopupPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server side: sends damage props to the omori players that should see them. */
public final class Popups {

    private Popups() {
    }

    /** One player sees a prop over {@code target} (over its own portrait if target is itself). */
    public static void show(ServerPlayer viewer, Entity target, Popup popup, int amount) {
        if (isOmori(viewer)) {
            PacketDistributor.sendToPlayer(viewer, new PopupPayload(target.getId(), popup, amount));
        }
    }

    /** Every omori player that can see {@code target} (and target itself, if it is an omori player). */
    public static void showToWatchers(Entity target, Popup popup, int amount) {
        if (target.level() instanceof ServerLevel level) {
            PopupPayload payload = new PopupPayload(target.getId(), popup, amount);
            for (ServerPlayer watcher : level.getChunkSource().chunkMap.getPlayers(target.chunkPosition(), false)) {
                if (watcher != target && isOmori(watcher) && watcher.distanceToSqr(target) < 64 * 64) {
                    PacketDistributor.sendToPlayer(watcher, payload);
                }
            }
            if (target instanceof ServerPlayer self && isOmori(self)) {
                PacketDistributor.sendToPlayer(self, payload);
            }
        }
    }

    private static boolean isOmori(ServerPlayer player) {
        return ClassUtil.hasClass(player, OmoriClassRules.OMORI);
    }
}
