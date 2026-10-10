package com.omori.omorimod.message;

import com.omori.omorimod.network.OverheadTextPayload;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * A line over an entity, for everyone who sees it (client/OverheadLines): typed out letter by letter with OMORI's
 * letter sound, over its name tag and its heart bar, then gone.
 */
public final class OverheadText {

    private OverheadText() {
    }

    /** {@code key} (a translation key) typed out over {@code entity}. */
    public static void say(Entity entity, String key) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new OverheadTextPayload(entity.getId(), key));
    }
}
