package com.omori.omorimod.glitch;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * What a glitch hurts from afar (its arrows, bolts, bullets) hurts as its own hits do (GlitchMob#damageTo: to an OMORI
 * as its level says); and never "Mari?" nor another glitch.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class GlitchProjectiles {

    private GlitchProjectiles() {
    }

    // Before OMORI's rules (variance, emotions...), which act on this.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        Entity owner = event.getSource().getEntity(), direct = event.getSource().getDirectEntity();
        if (!(owner instanceof com.omori.omorimod.foe.OmoriFoe glitch) || direct == owner || direct == null) {
            return;
        }
        LivingEntity hit = event.getEntity();
        if (hit instanceof com.omori.omorimod.foe.OmoriFoe || hit instanceof MariEntity) {
            event.setCanceled(true);
            return;
        }
        // (MELON MIMIC's and KEL?'s are reckoned one by one: what each takes is set by itself.)
        if (!(direct instanceof com.omori.omorimod.melon.boss.MelonShot || direct instanceof com.omori.omorimod.friends.KelBall)) {
            event.setAmount(glitch.damageTo(hit));
        }
    }
}
