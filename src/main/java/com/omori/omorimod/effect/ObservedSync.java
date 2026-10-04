package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.ObservedPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tells the clients around an entity when it becomes OBSERVED and when it stops being (see ObservedPayload). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class ObservedSync {

    private ObservedSync() {
    }

    private static boolean isObserved(MobEffectInstance instance) {
        return instance != null && instance.getEffect().is(ModEffects.OBSERVED);
    }

    private static void send(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new ObservedPayload(entity.getId(), ticks));
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (isObserved(event.getEffectInstance())) {
            send(event.getEntity(), event.getEffectInstance().getDuration());
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (isObserved(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (isObserved(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    /** Coming into view while observed. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof LivingEntity target) {
            MobEffectInstance observed = target.getEffect(ModEffects.OBSERVED);
            if (observed != null) {
                PacketDistributor.sendToPlayer(watcher, new ObservedPayload(target.getId(), observed.getDuration()));
            }
        }
    }
}
