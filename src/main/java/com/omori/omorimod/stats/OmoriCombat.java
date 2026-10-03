package com.omori.omorimod.stats;

import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import com.omori.omorimod.exp.OmoriExp;
import com.omori.omorimod.popup.Popup;
import com.omori.omorimod.popup.Popups;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;

/**
 * OMORI combat rules, for damage dealt by an omori player (any damage whose source entity is one, projectiles included)
 * and damage taken by one:
 * <ul>
 *     <li>HIT: chance in % that an omori attack lands; otherwise it is cancelled and shows MISS...</li>
 *     <li>LUCK: chance in % of a critical hit: damage x 1.5 + 2.</li>
 *     <li>Every such damage varies randomly between -20% and +20%.</li>
 * </ul>
 * It also sends the damage / heal props the omori players see.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID)
public final class OmoriCombat {

    private static final float VARIANCE = 0.2F;
    private static final float CRIT_MULTIPLIER = 1.5F, CRIT_BONUS = 2;
    /** Vanilla ignores hits while the target is still flashing from the last one (unless they hit harder). */
    private static final int HURT_COOLDOWN_TICKS = 10;

    private OmoriCombat() {
    }

    // Lowest priority: other mods' changes to the base damage come first, then the OMORI rolls.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity target = event.getEntity();
        ServerPlayer attacker = omoriPlayer(event.getSource().getEntity());
        boolean targetIsOmori = omoriPlayer(target) != null;
        if (attacker == null && !targetIsOmori) {
            return;
        }
        RandomSource random = target.getRandom();
        float amount = event.getAmount();

        if (attacker != null && attacker != target && target.invulnerableTime <= HURT_COOLDOWN_TICKS) {
            OmoriStats stats = OmoriStats.forLevel(OmoriExp.getLevel(attacker));
            if (random.nextInt(100) >= stats.hit()) {
                event.setCanceled(true);
                Popups.show(attacker, target, Popup.MISS, 0);
                return;
            }
            if (random.nextInt(100) < stats.luck()) {
                amount = amount * CRIT_MULTIPLIER + CRIT_BONUS;
            }
        }
        amount *= 1 + (random.nextFloat() * 2 - 1) * VARIANCE;
        event.setAmount(amount);
    }

    /** Hitting something that can't be hurt (invulnerable mob, creative player...) is a MISS too. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        ServerPlayer attacker = omoriPlayer(event.getEntity());
        Entity target = event.getTarget();
        if (attacker != null && target instanceof LivingEntity
                && target.isInvulnerableTo(attacker.damageSources().playerAttack(attacker))) {
            Popups.show(attacker, target, Popup.MISS, 0);
        }
    }

    /** The damage actually taken: shown to an omori attacker over the target, and to an omori target over its portrait. */
    @SubscribeEvent
    public static void onDamageTaken(LivingDamageEvent.Post event) {
        int shown = Popup.displayAmount(event.getNewDamage());
        ServerPlayer attacker = omoriPlayer(event.getSource().getEntity());
        if (attacker != null && attacker != event.getEntity()) {
            Popups.show(attacker, event.getEntity(), Popup.HP_DAMAGE, shown);
        }
        if (event.getEntity() instanceof ServerPlayer target) {
            Popups.show(target, target, Popup.HP_DAMAGE, shown);
        }
    }

    /** Healing is shown in green, to omori players watching the healed entity (or over the portrait for themselves). */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        float healed = Math.min(event.getAmount(), entity.getMaxHealth() - entity.getHealth());
        if (!event.isCanceled() && healed > 0 && !entity.level().isClientSide()) {
            Popups.showToWatchers(entity, Popup.HP_HEAL, Popup.displayAmount(healed));
        }
    }

    private static ServerPlayer omoriPlayer(Entity entity) {
        return entity instanceof ServerPlayer player && ClassUtil.hasClass(player, OmoriClassRules.OMORI) ? player : null;
    }
}
