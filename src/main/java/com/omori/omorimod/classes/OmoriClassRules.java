package com.omori.omorimod.classes;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.emotion.Emotion;
import com.omori.omorimod.emotion.EmotionUtil;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.stats.OmoriStatsApplier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Rules of the omori class:
 * <ul>
 *     <li>Hunger doesn't exist: it never heals, never starves and never stops sprinting (the HUD hides it).</li>
 *     <li>Immune to AFRAID / STRESSED OUT (see {@link EmotionUtil#canFeel}).</li>
 *     <li>It never sleeps, and no bed is its spawn point (the one from before kept aside: {@link OmoriBeds}).</li>
 * </ul>
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriClassRules {

    public static final String OMORI = "omori";

    /**
     * Food level kept for omori players: above 6 so sprinting is always allowed, below 18 so natural regeneration
     * never kicks in, above 0 so there is no starving. Saturation and exhaustion stay at 0.
     */
    private static final int NEUTRAL_FOOD_LEVEL = 17;

    private OmoriClassRules() {
    }

    /** Pinned before {@link FoodData#tick} runs (both sides, so the client never blocks sprinting either). */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (ClassUtil.hasClass(player, OMORI)) {
            FoodData food = player.getFoodData();
            food.setFoodLevel(NEUTRAL_FOOD_LEVEL);
            food.setSaturation(0);
            food.setExhaustion(0);
        }
    }

    static void onClassChanged(ServerPlayer player, String previousIdentifier, String newIdentifier) {
        boolean wasOmori = OMORI.equals(previousIdentifier);
        boolean isOmori = OMORI.equals(newIdentifier);

        if (isOmori && !EmotionUtil.canFeel(player, EmotionUtil.get(player))) {
            EmotionUtil.setAndSync(player, Emotion.NEUTRAL);
        }
        if (wasOmori && !isOmori) {
            // Hunger comes back full rather than stuck at the pinned value.
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(5);
            // Its bed from before is its spawn point again.
            OmoriBeds.leftOmori(player);
        }
        if (isOmori && !wasOmori) {
            // No bed for OMORI: the one it had kept aside.
            OmoriBeds.becameOmori(player);
        }
        // Becoming omori starts with full HEART / JUICE; leaving it removes the stat modifiers.
        OmoriStatsApplier.apply(player, isOmori && !wasOmori);
        // The knife replaces whatever is held for attacks (or stops doing so).
        KnifeRules.refreshMainHandModifiers(player);
    }
}
