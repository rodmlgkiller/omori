package com.omori.omorimod.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.stats.OmoriArmor;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Omori players use {@link OmoriArmor} (uncapped armor, up to 95% reduction) instead of the vanilla armor formula. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {

    @WrapOperation(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
    private float omori$omoriArmor(LivingEntity entity, float damage, DamageSource source, float armor, float toughness,
                                   Operation<Float> original) {
        return OmoriArmor.applies(entity)
                ? OmoriArmor.damageAfterAbsorb(entity, damage, source)
                : original.call(entity, damage, source, armor, toughness);
    }
}
