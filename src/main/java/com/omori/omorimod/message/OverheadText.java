package com.omori.omorimod.message;

import com.omori.omorimod.network.OverheadTextPayload;
import net.minecraft.network.chat.Component;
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
        say(entity, key, 0);
    }

    public static void say(Entity entity, Component text) {
        say(entity, text, 0);
    }

    /** And meanwhile, for {@code blinkTicks}, its skin blinks with its colours inverted (OMORI not succumbing). */
    public static void say(Entity entity, String key, int blinkTicks) {
        say(entity, Component.translatable(key), blinkTicks);
    }

    private static void say(Entity entity, Component text, int blinkTicks) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new OverheadTextPayload(entity.getId(), text, blinkTicks));
    }
}
