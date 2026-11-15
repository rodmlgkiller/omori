package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.BleedingPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells the clients around an entity when it begins to bleed and when it stops (network/BleedingPayload), as
 * {@link ObservedSync} does of those OBSERVED: for omori players to see its heart over those that bleed (the user's: "los
 * jugadores omori podran ver el corazon del effecto de laceration en las entidades que tengan el efecto";
 * client/BleedingMarkers).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class BleedingSync {

    private BleedingSync() {
    }

    private static boolean bleeding(MobEffectInstance instance) {
        return instance != null && instance.getEffect().is(ModEffects.BLEEDING);
    }

    private static void send(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new BleedingPayload(entity.getId(), ticks));
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (bleeding(event.getEffectInstance())) {
            // (Given again while it lasts: whichever is the longer is what it keeps.)
            MobEffectInstance had = event.getOldEffectInstance();
            send(event.getEntity(), Math.max(event.getEffectInstance().getDuration(), had == null ? 0 : had.getDuration()));
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (bleeding(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (bleeding(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    /** Coming into view while it bleeds. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof LivingEntity target) {
            MobEffectInstance bleeds = target.getEffect(ModEffects.BLEEDING);
            if (bleeds != null) {
                PacketDistributor.sendToPlayer(watcher, new BleedingPayload(target.getId(), bleeds.getDuration()));
            }
        }
    }
}
