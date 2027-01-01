package com.omori.omorimod.charm;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.juice.Juice;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The CHARM effects that work on their own (see {@link CharmEffect}): LUCKY TOKEN, ABBI'S EYE and CHEF'S HAT. The others
 * live where they act: the battle-start emotions and SALES TAG in OmoriBattle, CLAM COIN in ClamsUtil, BREADPHONES in
 * PocketUtil, PAPER BAG in EmotionUtil.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class CharmEffects {

    /** ABBI'S EYE reaches this far, in blocks. */
    public static final double OBSERVE_RANGE = 16;
    private static final int OBSERVE_EVERY_TICKS = 20;
    /** Lasts a bit longer than the refresh, so an entity in range never stops being OBSERVED. */
    private static final int OBSERVE_TICKS = 30;
    /** CHEF'S HAT: 5% of max JUICE every 3 seconds (OMORI: every turn). */
    private static final int JUICE_REGEN_EVERY_TICKS = 60;
    private static final double JUICE_REGEN_SHARE = 0.05;

    private CharmEffects() {
    }

    @Nullable
    private static Charm worn(LivingEntity entity) {
        return entity instanceof ServerPlayer player ? CharmUtil.worn(player) : null;
    }

    private static boolean wears(LivingEntity entity, CharmEffect effect) {
        Charm charm = worn(entity);
        return charm != null && charm.has(effect);
    }

    /**
     * LUCKY TOKEN (OMORI's SECOND CHANCE): a blow that would kill leaves the wearer at 1 HEART, if it had more than 1.
     * At 1 HEART it doesn't help. /kill and the void still kill.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity entity = event.getEntity();
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !wears(entity, CharmEffect.SECOND_CHANCE)
                || com.omori.omorimod.followup.OneShotGuard.holds(entity)) {
            return;
        }
        float health = entity.getHealth(), last = com.omori.omorimod.stats.AsItComes.last(entity);
        if (health > last && event.getNewDamage() >= health) {
            event.setNewDamage(health - last);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        Charm charm = CharmUtil.worn(player);
        if (charm == null) {
            return;
        }
        long time = player.level().getGameTime();
        // ABBI'S EYE: everything around stays OBSERVED (misses omori players 75% of the time), but "Mari?".
        if (charm.has(CharmEffect.OBSERVE_AROUND) && time % OBSERVE_EVERY_TICKS == 0) {
            for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(OBSERVE_RANGE),
                    entity -> entity != player && !(entity instanceof com.omori.omorimod.headspace.MariEntity) && entity.isAlive()
                            && entity.distanceTo(player) <= OBSERVE_RANGE)) {
                entity.addEffect(new MobEffectInstance(ModEffects.OBSERVED, OBSERVE_TICKS, 0, false, false, true), player);
            }
        }
        // CHEF'S HAT: JUICE comes back little by little.
        if (charm.has(CharmEffect.JUICE_REGEN) && time % JUICE_REGEN_EVERY_TICKS == 0 && player.isAlive()) {
            Juice juice = JuiceUtil.get(player);
            if (juice.current() < juice.max()) {
                // Quietly (no prop, no sound): it would go off every 3 seconds.
                JuiceUtil.setAndSync(player, juice.withCurrent(Math.min(juice.max(),
                        juice.current() + Mth.ceil(juice.max() * JUICE_REGEN_SHARE))), false);
            }
        }
    }
}
