package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.OmoriBattle;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * How long the local player has been out of combat (OmoriBattle's state, synced to it), for the OMORI menu's STAB (the
 * server checks it again). Never in combat since joining: as long as it likes.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class CombatClock {

    private static long lastInCombat = Long.MIN_VALUE;

    private CombatClock() {
    }

    public static long ticksOutOfCombat() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || lastInCombat == Long.MIN_VALUE) {
            return Long.MAX_VALUE;
        }
        return mc.level.getGameTime() - lastInCombat;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null && OmoriBattle.get(mc.player).inCombat()) {
            lastInCombat = mc.level.getGameTime();
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        lastInCombat = Long.MIN_VALUE;
    }
}
