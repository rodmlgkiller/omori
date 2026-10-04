package com.omori.omorimod.skill;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.SkillTimersPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Server side: while a skill is in use (its {@link Skill#durationTicks()}) no other skill can be cast, and after it
 * is over the same skill waits its {@link Skill#cooldownTicks()}. Counted in server ticks; not saved (a relog resets
 * them).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class SkillTimers {

    private static final class Timers {
        long busyUntil;
        final Map<Skill, Long> readyAt = new EnumMap<>(Skill.class);
    }

    private static final Map<UUID, Timers> TIMERS = new HashMap<>();

    private SkillTimers() {
    }

    private static long now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    /** Ticks until the player can cast anything again (0 = free). */
    public static int busyTicks(ServerPlayer player) {
        Timers timers = TIMERS.get(player.getUUID());
        return timers == null ? 0 : (int) Math.max(0, timers.busyUntil - now(player));
    }

    /** Ticks until this skill can be cast again (0 = ready). */
    public static int cooldownTicks(ServerPlayer player, Skill skill) {
        Timers timers = TIMERS.get(player.getUUID());
        return timers == null ? 0 : (int) Math.max(0, timers.readyAt.getOrDefault(skill, 0L) - now(player));
    }

    /** The skill was just cast: busy for its duration, then its cooldown. The caster's client is told. */
    static void started(ServerPlayer player, Skill skill) {
        Timers timers = TIMERS.computeIfAbsent(player.getUUID(), uuid -> new Timers());
        long now = now(player);
        // A skill cutting in (LUCKY SLICE) doesn't shorten the one already in use.
        timers.busyUntil = Math.max(timers.busyUntil, now + skill.durationTicks());
        timers.readyAt.put(skill, now + skill.durationTicks() + skill.cooldownTicks());
        PacketDistributor.sendToPlayer(player,
                new SkillTimersPayload(skill.id(), (int) (timers.busyUntil - now), skill.durationTicks() + skill.cooldownTicks()));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        TIMERS.clear();
    }
}
