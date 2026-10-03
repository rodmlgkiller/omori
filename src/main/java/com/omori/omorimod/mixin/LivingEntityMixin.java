package com.omori.omorimod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.stats.OmoriArmor;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.BiConsumer;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    /** Omori players use {@link OmoriArmor} (uncapped armor, up to 95% reduction) instead of the vanilla armor formula. */
    @WrapOperation(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
    private float omori$omoriArmor(LivingEntity entity, float damage, DamageSource source, float armor, float toughness,
                                   Operation<Float> original) {
        return OmoriArmor.applies(entity)
                ? OmoriArmor.damageAfterAbsorb(entity, damage, source)
                : original.call(entity, damage, source, armor, toughness);
    }

    /**
     * When the held item changes, an omori player's main hand modifiers (attack damage / speed) stay the knife's:
     * whatever is selected, the attack is made with the knife. Both the removal of the old item's modifiers and the
     * addition of the new one's go through here.
     */
    @WrapOperation(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"))
    private void omori$knifeModifiers(ItemStack stack, EquipmentSlot slot,
                                      BiConsumer<Holder<Attribute>, AttributeModifier> action, Operation<Void> original) {
        if (slot == EquipmentSlot.MAINHAND && (Object) this instanceof Player player && KnifeRules.isOmori(player)) {
            original.call(KnifeRules.knifeOf(player), slot, action);
        } else {
            original.call(stack, slot, action);
        }
    }
}
