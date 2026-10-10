package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import net.minecraft.Util;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * OMORI not succumbing (its PLOT ARMOR, or on one knee in WHITE SPACE): as in OMORI, its skin blinks, its colours
 * inverted every other moment (AbstractClientPlayerMixin swaps in AvatarSkins' inverted copy), for as long as the server
 * said (OverheadTextPayload.blinkTicks).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SuccumbBlink {

    /** Each blink (inverted, then not), in milliseconds. */
    private static final long BLINK_MS = 100;

    /** Entity id -> until when (milliseconds). */
    private static final Map<Integer, Long> UNTIL = new HashMap<>();

    private SuccumbBlink() {
    }

    static void start(int entityId, int ticks) {
        if (ticks > 0) {
            UNTIL.put(entityId, Util.getMillis() + ticks * 50L);
        }
    }

    /** Whether {@code entity} blinks at all now. */
    public static boolean blinking(Entity entity) {
        Long until = UNTIL.get(entity.getId());
        if (until == null) {
            return false;
        }
        if (Util.getMillis() >= until) {
            UNTIL.remove(entity.getId());
            return false;
        }
        return true;
    }

    /** Whether {@code entity} is drawn with its colours inverted right now. */
    public static boolean inverted(Entity entity) {
        return blinking(entity) && Util.getMillis() / BLINK_MS % 2 == 0;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        UNTIL.clear();
    }
}
