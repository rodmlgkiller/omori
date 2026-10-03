package com.omori.omorimod.stats;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.OmoriMod;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;

/**
 * Guards against NaN health. A NaN damage poisons the absorption amount (vanilla computes it with Math.max/min, which
 * keep NaN), then every later hit turns health into NaN: the player is never "dead or dying", so no death screen,
 * no respawn and no damage. Damage our rules compute is checked here, and players already stuck are repaired.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class DamageSanity {

    private static final Logger LOGGER = LogUtils.getLogger();

    private DamageSanity() {
    }

    /**
     * Returns {@code computed} if it is a usable damage amount, otherwise {@code fallback} (and logs where it happened).
     * Infinity becomes {@link Float#MAX_VALUE}: /kill deals MAX_VALUE, and multiplying it (emotion, crit, variance)
     * overflows; vanilla then sets the absorption to {@code 0 - (inf - inf)} = NaN.
     */
    public static float check(float computed, float fallback, String where, LivingEntity target, DamageSource source) {
        if (computed == Float.POSITIVE_INFINITY) {
            return Float.MAX_VALUE;
        }
        if (!Float.isNaN(computed) && computed >= 0) {
            return computed;
        }
        LOGGER.warn("Invalid damage {} in {} (target {}, source {}, fallback {})", computed, where, target, source.getMsgId(), fallback);
        return Float.isNaN(fallback) || fallback < 0 ? 0 : fallback;
    }

    /** Repairs players whose health or absorption already became NaN (e.g. worlds saved while stuck). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }
        if (Float.isNaN(player.getAbsorptionAmount())) {
            LOGGER.warn("Repairing NaN absorption of {}", player.getName().getString());
            player.setAbsorptionAmount(0);
        }
        if (Float.isNaN(player.getHealth())) {
            LOGGER.warn("Repairing NaN health of {}", player.getName().getString());
            player.setHealth(player.getMaxHealth());
        }
    }
}
