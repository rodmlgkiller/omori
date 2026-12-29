package com.omori.omorimod.stats;

import com.omori.omorimod.classes.ClassUtil;
import com.omori.omorimod.classes.OmoriClassRules;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * Armor for omori players (and SOMETHING, see {@link #applies}; LivingEntityMixin): the armor value is not capped at 30,
 * and the vanilla formula tops out at {@link OmoriStatsConfig#MAX_ARMOR_REDUCTION} (95%) instead of 80%. Everyone else
 * keeps vanilla armor.
 */
public final class OmoriArmor {

    /** Vanilla: every effective armor point is 4%. */
    private static final float REDUCTION_PER_POINT = 1 / 25F;

    private OmoriArmor() {
    }

    /** OMORI players, and OMORI's enemies that are armored as OMORI is (SOMETHING: OmoriFoe#omoriArmor; STRANGER). */
    public static boolean applies(LivingEntity entity) {
        return entity instanceof Player player && ClassUtil.hasClass(player, OmoriClassRules.OMORI)
                || entity instanceof com.omori.omorimod.foe.OmoriFoe foe && foe.omoriArmor()
                || entity instanceof com.omori.omorimod.headspace.StrangerPlayer;
    }

    /**
     * One of OMORI's enemies (OmoriFoe: glitches, SOMETHINGS; STRANGER) hitting an OMORI: its hit already is what OMORI's formula
     * takes after DEFENSE (OmoriFoe#damageTo), so the armor curve leaves it alone.
     */
    public static boolean formulaHit(LivingEntity entity, DamageSource source) {
        return entity instanceof Player && (source.getEntity() instanceof com.omori.omorimod.foe.OmoriFoe
                // (STRANGER's too: stranger/StrangerFight#hitOn.)
                || source.getEntity() instanceof com.omori.omorimod.headspace.StrangerPlayer);
    }

    /** Vanilla's CombatRules#getDamageAfterAbsorb with the omori cap and the uncapped armor value. */
    public static float damageAfterAbsorb(LivingEntity entity, float damage, DamageSource source) {
        if (formulaHit(entity, source)) {
            return damage;
        }
        // (An OMORI's basic hit on STRANGER: its DEFENSE not counted, only its share of it gets through.)
        if (entity instanceof com.omori.omorimod.headspace.StrangerPlayer
                && com.omori.omorimod.item.KnifeRules.knifeHit(source, entity) != null) {
            return damage * com.omori.omorimod.stranger.StrangerFight.basicShare();
        }
        float armor = (float) uncapped(entity.getAttribute(Attributes.ARMOR));
        float toughness = (float) entity.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
        float reduction = reduction(armor, toughness, damage);
        ItemStack weapon = source.getWeaponItem();
        if (weapon != null && entity.level() instanceof ServerLevel level) {
            // Breach and the like lower armor effectiveness, as in vanilla.
            reduction = Mth.clamp(EnchantmentHelper.modifyArmorEffectiveness(level, weapon, entity, source, reduction), 0, 1);
        }
        return DamageSanity.check(damage * (1 - reduction), damage, "omori armor", entity, source);
    }

    /** The share of a hit of {@code damage} that omori's armor takes away (no enchantments). */
    private static float reduction(float armor, float toughness, float damage) {
        float maxPoints = (float) (OmoriStatsConfig.maxArmorReduction() / REDUCTION_PER_POINT);
        // (Its least, a fifth of the armor, never over its most: a lot of armor never takes more than the whole hit.)
        float points = Mth.clamp(armor - damage / (2 + toughness / 4), Math.min(armor * 0.2F, maxPoints), maxPoints);
        return points * REDUCTION_PER_POINT;
    }

    /**
     * How hard a hit must be for an omori with {@code armor} (no toughness) to take {@code taken} of it, after its armor
     * (what it takes only grows with the hit, so: halving).
     */
    public static float hitFor(float armor, float taken) {
        float lo = 0, hi = Math.max(1, taken) * 40;
        for (int i = 0; i < 40; i++) {
            float mid = (lo + hi) / 2;
            if (mid * (1 - reduction(armor, 0, mid)) < taken) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return (lo + hi) / 2;
    }

    /** What an omori with {@code armor} (no toughness) takes of a hit of {@code damage}, after its armor. */
    public static float takenAfter(float armor, float damage) {
        return damage * (1 - reduction(armor, 0, damage));
    }

    /** Omori's armor value: AttributeInstance#getValue without the attribute's 0..30 clamp. */
    public static double uncappedArmor(LivingEntity entity) {
        return uncapped(entity.getAttribute(Attributes.ARMOR));
    }

    private static double uncapped(AttributeInstance instance) {
        if (instance == null) {
            return 0;
        }
        double value = instance.getBaseValue();
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_VALUE) {
                value += modifier.amount();
            }
        }
        double total = value;
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_BASE) {
                total += value * modifier.amount();
            }
        }
        for (AttributeModifier modifier : instance.getModifiers()) {
            if (modifier.operation() == AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL) {
                total *= 1 + modifier.amount();
            }
        }
        return Math.max(0, total);
    }
}
