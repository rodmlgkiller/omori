package com.omori.omorimod.effect;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.OmoriFoe;
import com.omori.omorimod.juice.JuiceUtil;
import com.omori.omorimod.sound.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * VULNERABLE ({@link ModEffects#VULNERABLE}): its guard is down. The next hit that lands on whoever has it goes right in
 * the HEART (x {@link ModEffects#VULNERABLE_HIT}, a critical's sound), and it is over; not hit meanwhile, it wears off.
 * <p>
 * Whose hits: one of OMORI's enemies' on whom ABBI's TENTACLES' WEAKEN left so (abyss/AbbiTentacle, eight seconds), and an
 * OMORI's own (its knife, its skills) on whom its CRIPPLING STAB left so (followup/AngryFollowUps, a minute: the user's,
 * "ademas de aplicar el efecto vulnerable durante 60 segundos"). A hit that comes to nothing (a MISS, one blocked) does
 * not use it up: it is the hit that lands that counts, once all that stands in its way has had its say.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class Vulnerable {

    private Vulnerable() {
    }

    /** Whether a hit of that one's uses up VULNERABLE on whom it lands. */
    public static boolean counts(Entity by, LivingEntity hurt) {
        return by != hurt && (by instanceof OmoriFoe || by instanceof Player player && JuiceUtil.isOmori(player));
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingDamageEvent.Pre event) {
        LivingEntity hurt = event.getEntity();
        if (hurt.level().isClientSide || event.getNewDamage() <= 0 || !hurt.hasEffect(ModEffects.VULNERABLE)
                || !counts(event.getSource().getEntity(), hurt)) {
            return;
        }
        event.setNewDamage(event.getNewDamage() * ModEffects.VULNERABLE_HIT);
        // (Seen to break, by those that see its heart over it: client/VulnerableMarkers.)
        VulnerableSync.struck(hurt);
        hurt.removeEffect(ModEffects.VULNERABLE);
        hurt.level().playSound(null, hurt.getX(), hurt.getY(), hurt.getZ(), ModSounds.CRITICAL_HIT.get(),
                hurt instanceof Player ? SoundSource.HOSTILE : SoundSource.PLAYERS, 1, 1);
    }
}
