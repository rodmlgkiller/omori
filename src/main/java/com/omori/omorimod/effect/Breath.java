package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.juice.JuiceUtil;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;
import net.neoforged.neoforge.event.entity.living.LivingDrownEvent;

/**
 * OMORI under water: no breath lost, as in OMORI's HEADSPACE (unlike other players), its breath coming back even there.
 * DROWNING (SOMETHING IN THE WATER) takes that away: it loses breath like anyone and, out of it, drowns for real,
 * each time a share of its HEART ({@link #DROWN_SHARE}) as Minecraft's 2 points are a share of a player's 20. In the fear
 * of drowning's fight (fear/FearArena.holdsBreath) breath is the fight's: it goes only as SOMETHING IN THE WATER's turns
 * take it, none comes back, and out of it anyone drowns.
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
        if (com.omori.omorimod.fear.FearArena.holdsBreath(entity)) {
            // The fear of drowning's fight: breath only goes as its turns take it, none comes back; out of it, drowning.
            boolean left = entity.getAirSupply() > 0;
            event.setCanBreathe(left);
            event.setRefillAirAmount(0);
            event.setConsumeAirAmount(left ? 0 : 1);
        } else if (!event.canBreathe() && JuiceUtil.isOmori(entity) && !entity.hasEffect(ModEffects.DROWNING)) {
            event.setCanBreathe(true);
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
