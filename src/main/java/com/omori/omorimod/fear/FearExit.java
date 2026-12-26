package com.omori.omorimod.fear;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.battle.BlackDoorSpit;
import com.omori.omorimod.battle.WhiteDoorEntity;
import com.omori.omorimod.headspace.Kite;
import com.omori.omorimod.network.FearExitPayload;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * An OMORI back from a fear it beat (drowning, the dark, spiders: the user, 2026-12-26): out of BLACK SPACE's black door,
 * lying over the spot it was taken from, as out of a portal, falling and breaking its fall on its hands
 * (client/FearExitClient plays it). The door is there empty a moment first, while the dark that brought it back lifts;
 * nothing of OMORI is seen till it comes out through it. Meanwhile nothing hurts it nor goes after it, and the fall does
 * it no harm.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class FearExit {

    /** Still inside the door (ticks), then out of it; safe from everything this long in all. */
    public static final int HOLD = 34, SAFE = 100;
    /** Out of the door, its feet this far under it: its eyes well clear of it. */
    private static final double UNDER = 2.25;
    /** The door stays open this long after it came (ticks). */
    private static final int OPEN_FOR = 70;

    private static final Map<UUID, Long> SAFE_UNTIL = new HashMap<>();

    private FearExit() {
    }

    /** Back where the fear took it from (FearArena.sendBack done): out of a black door over it. */
    static void comeOut(ServerPlayer player) {
        if (!JuiceUtil.isOmori(player) || player.isSpectator() || !player.isAlive()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Vec3 spot = player.position();
        // (In water: over its surface, to splash down into it.)
        Vec3 floor = spot;
        while (floor.y < level.getMaxBuildHeight() && !level.getFluidState(net.minecraft.core.BlockPos.containing(floor)).isEmpty()) {
            floor = floor.add(0, 1, 0);
        }
        if (floor != spot) {
            floor = new Vec3(floor.x, Math.floor(floor.y), floor.z);
        }
        double high = BlackDoorSpit.over(level, floor);
        float yaw = player.getYRot();
        WhiteDoorEntity door = BlackDoorSpit.lyingOver(level, floor, high, yaw);
        long now = level.getGameTime();
        if (door != null) {
            door.openNow(now, now + OPEN_FOR);
        }
        Kite.foldNow(player);
        player.stopRiding();
        player.closeContainer();
        player.teleportTo(level, floor.x, floor.y + Math.max(0.1, high - UNDER), floor.z, yaw, 60);
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
        SAFE_UNTIL.put(player.getUUID(), now + SAFE);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new FearExitPayload(player.getId(), HOLD, floor.y + high));
    }

    /** Whether that OMORI is coming out of its door (nothing holds it up, hurts it nor goes after it). */
    public static boolean falling(ServerPlayer player) {
        return SAFE_UNTIL.containsKey(player.getUUID());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (SAFE_UNTIL.isEmpty()) {
            return;
        }
        long now = event.getServer().overworld().getGameTime();
        SAFE_UNTIL.entrySet().removeIf(entry -> {
            ServerPlayer player = event.getServer().getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                return true;
            }
            player.fallDistance = 0;
            return now >= entry.getValue();
        });
    }

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && falling(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && falling(player) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player && falling(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SAFE_UNTIL.clear();
    }
}
