package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.network.VulnerablePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tells the clients around an entity when it becomes VULNERABLE and when it stops being (network/VulnerablePayload), as
 * {@link BleedingSync} does of those that bleed: for omori players to see its broken heart over those whose guard is
 * down (the user's: "a demas del corazon que has puesto para el sangrado otro que indique que la entidad tiene el efecto
 * vulnerable como el que aplica crippling stab"; client/VulnerableMarkers). That the hit it was waiting for has landed:
 * {@link Vulnerable} says so itself.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class VulnerableSync {

    private VulnerableSync() {
    }

    private static boolean vulnerable(MobEffectInstance instance) {
        return instance != null && instance.getEffect().is(ModEffects.VULNERABLE);
    }

    private static void send(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new VulnerablePayload(entity.getId(), ticks, false));
        }
    }

    /** The hit it was waiting for has landed on it (its effect is about to be taken off it): seen to break. */
    static void struck(LivingEntity entity) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new VulnerablePayload(entity.getId(), 0, true));
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (vulnerable(event.getEffectInstance())) {
            // (Given again while it lasts: whichever is the longer is what it keeps.)
            MobEffectInstance had = event.getOldEffectInstance();
            send(event.getEntity(), Math.max(event.getEffectInstance().getDuration(), had == null ? 0 : had.getDuration()));
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (vulnerable(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (vulnerable(event.getEffectInstance())) {
            send(event.getEntity(), 0);
        }
    }

    /** Coming into view while its guard is down. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof LivingEntity target) {
            MobEffectInstance has = target.getEffect(ModEffects.VULNERABLE);
            if (has != null) {
                PacketDistributor.sendToPlayer(watcher, new VulnerablePayload(target.getId(), has.getDuration(), false));
            }
        }
    }
}
