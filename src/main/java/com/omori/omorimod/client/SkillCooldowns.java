package com.omori.omorimod.client;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SkillTimersPayload;
import com.omori.omorimod.skill.Skill;
import net.minecraft.Util;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.EnumMap;
import java.util.Map;

/** Client copy of the skill timers (the server's SkillTimers decide; this is for the wheel to show them). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class SkillCooldowns {

    private static final long MS_PER_TICK = 50;

    private static long busyUntil;
    private static final Map<Skill, Long> READY_AT = new EnumMap<>(Skill.class);

    static {
        SkillTimersPayload.clientHandler = payload -> {
            long now = Util.getMillis();
            busyUntil = now + payload.busyTicks() * MS_PER_TICK;
            Skill skill = Skill.byId(payload.skillId());
            if (skill != null) {
                READY_AT.put(skill, now + payload.cooldownTicks() * MS_PER_TICK);
            }
        };
    }

    /** Loads this class at startup, so the payload handler above is set before the first skill is cast. */
    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
    }

    private SkillCooldowns() {
    }

    /** Milliseconds until no skill is in use (0 = none). */
    public static long busyMs() {
        return Math.max(0, busyUntil - Util.getMillis());
    }

    /** Milliseconds until the skill can be used again (0 = ready). */
    public static long cooldownMs(Skill skill) {
        return Math.max(0, READY_AT.getOrDefault(skill, 0L) - Util.getMillis());
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        busyUntil = 0;
        READY_AT.clear();
    }
}
