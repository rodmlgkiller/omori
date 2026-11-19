package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.JuiceLeakPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells the clients around an entity when its JUICE begins to leak, for how long, and when it stops
 * (network/JuiceLeakPayload), as {@link BleedingSync} does of those that bleed: for omori players to see a drop of JUICE
 * over it (the user's: "se representara con una gota de juice encima del jugador visible para los jugadores omori";
 * client/JuiceLeakMarkers).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceLeakSync {

    private JuiceLeakSync() {
    }

    private static boolean leak(MobEffectInstance instance) {
        return instance != null && instance.getEffect().is(ModEffects.JUICE_LEAK);
    }

    private static void send(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new JuiceLeakPayload(entity.getId(), ticks, false));
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (leak(event.getEffectInstance())) {
            // (Given again while it lasts: whichever is the longer is what it keeps.)
            MobEffectInstance had = event.getOldEffectInstance();
            send(event.getEntity(), Math.max(event.getEffectInstance().getDuration(), had == null ? 0 : had.getDuration()));
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (leak(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (leak(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    /** It has just lost JUICE to it (effect/JuiceLeak): told, with how long it leaks for still, for its drop to be seen to fall. */
    static void leaked(LivingEntity entity) {
        MobEffectInstance leaks = entity.getEffect(ModEffects.JUICE_LEAK);
        if (leaks != null && !entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new JuiceLeakPayload(entity.getId(), Math.max(1, leaks.getDuration()), true));
        }
    }

    /** Coming into view while it leaks. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof LivingEntity target) {
            MobEffectInstance leaks = target.getEffect(ModEffects.JUICE_LEAK);
            if (leaks != null) {
                PacketDistributor.sendToPlayer(watcher, new JuiceLeakPayload(target.getId(), leaks.getDuration(), false));
            }
        }
    }
}
