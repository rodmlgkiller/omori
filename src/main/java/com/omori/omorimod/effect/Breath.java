package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;

/**
 * OMORI under water: no breath lost, as in OMORI's HEADSPACE (unlike other players); none comes back there either (only
 * out of the water). DROWNING (SOMETHING IN THE WATER) takes that away: it loses breath like anyone and, out of it, drowns
 * for real, each time a share of its HEART ({@link #DROWN_SHARE}) as Minecraft's 2 points are a share of a player's 20.
 * Under water in the fear of drowning's fight (fear/FearArena.holdsBreath) breath is the fight's: it goes only as the
 * fight takes it (more each stage, FearArena), none comes back, and out of it anyone drowns.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Breath {

    /** What drowning takes from an omori player each time (of its most HEART): Minecraft's 2 of 20. */
    public static final float DROWN_SHARE = 0.1F;

    private Breath() {
    }

    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        LivingEntity entity = event.getEntity();
        // (Nothing to breathe where its eyes are: under water.)
        boolean underWater = !event.canBreathe();
        if (underWater && com.omori.omorimod.fear.FearArena.holdsBreath(entity)) {
            // The fear of drowning's fight: breath only goes as the fight takes it, none comes back; out of it, drowning.
            boolean left = entity.getAirSupply() > 0;
            event.setCanBreathe(left);
            event.setRefillAirAmount(0);
            event.setConsumeAirAmount(left ? 0 : 1);
        } else if (underWater && JuiceUtil.isOmori(entity) && !entity.hasEffect(ModEffects.DROWNING)) {
            // OMORI loses none, but gets none back under water either.
            event.setCanBreathe(true);
            event.setRefillAirAmount(0);
        }
    }

    @SubscribeEvent
    public static void onDrown(LivingDrownEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.isDrowning() && JuiceUtil.isOmori(entity)) {
            event.setDamageAmount(Math.max(event.getDamageAmount(), entity.getMaxHealth() * DROWN_SHARE));
        }
    }
}
