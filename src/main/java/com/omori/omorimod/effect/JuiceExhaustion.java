package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.network.JuiceExhaustionPayload;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * JUICE EXHAUSTION ({@link ModEffects#JUICE_EXHAUSTION}; the last stab of a SAD OMORI's MEMENTO MORI, a minute:
 * followup/MementoMori; the user's: "la barra de juice de la entidad funcione como un almacen que absorbera toda la
 * curacion de la entidad y la convertira en una cantidad equivalente en juice a no ser que la entidad tenga su juice
 * completamente lleno que en ese caso la curacion funcionara como normalmente hasta que baje el juice de nuevo"): while it
 * lasts, whatever would give whoever has it HEART back gives it JUICE instead, a point for a point, as long as it has
 * room for JUICE; its JUICE full, it gets its HEART back as ever (and what is left over of something that fills its JUICE
 * is HEART too), until its JUICE goes down again.
 * <p>
 * JUICE is whole points and what gives HEART back often is not: what is less than a point is kept for that one
 * ({@link #PART}) and counted with what comes next. Everyone who sees it is told it has it, and each time something goes to
 * its JUICE (network/JuiceExhaustionPayload: omori players see its heart over it, beating then:
 * client/JuiceExhaustionMarkers).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class JuiceExhaustion {

    /** What of a point of JUICE each one has been given so far that is not a whole one yet. Server thread only. */
    private static final Map<LivingEntity, Float> PART = new WeakHashMap<>();
    /** When each one's heart was last told to beat (its level's time): not more often than every so many ticks. */
    private static final Map<LivingEntity, Long> BEAT = new WeakHashMap<>();
    private static final int BEATS_EVERY = 4;
    /** For tests: all that has gone to JUICE instead of HEART so far (points of HEART), and how many times. */
    private static float taken;
    private static int times;

    private JuiceExhaustion() {
    }

    public static boolean has(LivingEntity entity) {
        return entity.hasEffect(ModEffects.JUICE_EXHAUSTION);
    }

    /** That one has it for that long from now ({@code by}: who did it to it, if anyone): what it had of it left, if that was longer, it keeps. */
    public static void give(LivingEntity entity, int ticks, @Nullable Entity by) {
        MobEffectInstance had = entity.getEffect(ModEffects.JUICE_EXHAUSTION);
        if (had == null || had.getDuration() < ticks) {
            entity.addEffect(new MobEffectInstance(ModEffects.JUICE_EXHAUSTION, ticks, 0), by);
        }
    }

    /**
     * Something gives it HEART back: as much of it as its JUICE has room for goes to its JUICE instead, and is shown over
     * it as JUICE it gains (after whatever else has had its say on how much that is, and before what shows HEART given
     * back, stats/OmoriCombat, which is the last: {@link EventPriority#LOW}).
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getAmount() <= 0 || !has(entity)) {
            return;
        }
        Juice juice = JuiceUtil.get(entity);
        // (How much HEART a point of its JUICE is worth: one; of an OMORI's with other tables, as much of it as it was.)
        float each = (float) AsItComes.heartPerJuice(entity);
        float part = PART.getOrDefault(entity, 0F), room = juice.max() - juice.current() - part;
        if (room <= 0) {
            // (Its JUICE full: its HEART back as ever.)
            PART.remove(entity);
            return;
        }
        float goes = Math.min(event.getAmount(), room * each), all = part + goes / each;
        int whole = (int) Math.floor(all + 1e-4F);
        if (whole > 0) {
            JuiceUtil.setAndSync(entity, juice.withCurrent(Math.min(juice.max(), juice.current() + whole)));
        }
        float left = all - whole;
        if (left > 1e-4F) {
            PART.put(entity, left);
        } else {
            PART.remove(entity);
        }
        taken += goes;
        times++;
        if (goes >= event.getAmount() - 1e-5F) {
            event.setCanceled(true);
        } else {
            event.setAmount(event.getAmount() - goes);
        }
        long now = entity.level().getGameTime();
        Long beat = BEAT.get(entity);
        if (beat == null || now - beat >= BEATS_EVERY) {
            BEAT.put(entity, now);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new JuiceExhaustionPayload(entity.getId(), 0, true));
        }
    }

    // ---------------------------------------------------------------- told to those who see it

    private static boolean own(@Nullable MobEffectInstance instance) {
        return instance != null && instance.getEffect().is(ModEffects.JUICE_EXHAUSTION);
    }

    private static void send(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide()) {
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new JuiceExhaustionPayload(entity.getId(), ticks, false));
        }
    }

    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added event) {
        if (own(event.getEffectInstance())) {
            MobEffectInstance had = event.getOldEffectInstance();
            send(event.getEntity(), Math.max(event.getEffectInstance().getDuration(), had == null ? 0 : had.getDuration()));
        }
    }

    @SubscribeEvent
    public static void onRemoved(MobEffectEvent.Remove event) {
        if (own(event.getEffectInstance())) {
            PART.remove(event.getEntity());
            send(event.getEntity(), 0);
        }
    }

    @SubscribeEvent
    public static void onExpired(MobEffectEvent.Expired event) {
        if (own(event.getEffectInstance())) {
            PART.remove(event.getEntity());
            send(event.getEntity(), 0);
        }
    }

    /** Coming into view with it. */
    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer watcher && event.getTarget() instanceof LivingEntity target) {
            MobEffectInstance has = target.getEffect(ModEffects.JUICE_EXHAUSTION);
            if (has != null) {
                PacketDistributor.sendToPlayer(watcher, new JuiceExhaustionPayload(target.getId(), has.getDuration(), false));
            }
        }
    }

    /** For tests: {all that has gone to JUICE instead of HEART so far (points), how many times}. */
    public static float[] takenForTests() {
        return new float[]{taken, times};
    }

    /** For tests: what of a point of JUICE that one has been given that is not a whole one yet. */
    public static float partForTests(LivingEntity entity) {
        return PART.getOrDefault(entity, 0F);
    }
}
