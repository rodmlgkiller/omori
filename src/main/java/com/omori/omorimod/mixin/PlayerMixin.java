package com.omori.omorimod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.effect.ModEffects;
import com.omori.omorimod.effect.StatDowns;
import com.omori.omorimod.item.KnifeRules;
import com.omori.omorimod.sound.ModSounds;
import com.omori.omorimod.stats.AsItComes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Omori players fight with the knife and sound like OMORI (see OmoriCombat for the battle sounds). */
@Mixin(Player.class)
public abstract class PlayerMixin {

    /** Its enchantments, sweep and on-hit effects apply, never those of the selected item (a sword, a mace...). */
    @Inject(method = "getWeaponItem", at = @At("HEAD"), cancellable = true)
    private void omori$knifeIsTheWeapon(CallbackInfoReturnable<ItemStack> cir) {
        Player player = (Player) (Object) this;
        if (KnifeRules.isOmori(player)) {
            cir.setReturnValue(KnifeRules.knifeOf(player));
        }
    }

    /**
     * An OMORI's knife hit on one of the mod's own: as hard as with its tables as they come (stats/AsItComes; as much harder
     * or softer as it swings slower or faster than it would with those, once past the armor: stats/OmoriCombat).
     */
    @ModifyExpressionValue(method = "attack", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/world/entity/player/Player;getAttributeValue(Lnet/minecraft/core/Holder;)D"))
    private double omori$asItComes(double attack, Entity target) {
        Player player = (Player) (Object) this;
        return AsItComes.evened(player, target) ? AsItComes.attack(player, target) : attack;
    }

    /** No vanilla sweep particle: the knife shows OMORI's slash instead (SlashEffects). */
    @Inject(method = "sweepAttack", at = @At("HEAD"), cancellable = true)
    private void omori$noSweepParticle(CallbackInfo ci) {
        if (KnifeRules.isOmori((Player) (Object) this)) {
            ci.cancel();
        }
    }

    /**
     * SPEED DOWN slows a player in the air too (vanilla's air speed is fixed: sprint-jumping went as fast as without
     * it). Not while flying.
     */
    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void omori$speedDownInTheAir(CallbackInfoReturnable<Float> cir) {
        Player player = (Player) (Object) this;
        if (!player.getAbilities().flying) {
            cir.setReturnValue(cir.getReturnValue() * (float) StatDowns.multiplier(player, ModEffects.SPEED_DOWN));
        }
    }

    /** OMORI's hit sound instead of the vanilla "oof" (any damage type). */
    @Inject(method = "getHurtSound", at = @At("HEAD"), cancellable = true)
    private void omori$hurtSound(DamageSource source, CallbackInfoReturnable<SoundEvent> cir) {
        if (KnifeRules.isOmori((Player) (Object) this)) {
            cir.setReturnValue(ModSounds.HURT.get());
        }
    }

    /** Silences the vanilla attack sounds (strong, weak, crit, sweep, knockback...) and vanilla level-up chime. */
    @WrapOperation(method = {"attack", "giveExperienceLevels"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void omori$quietVanilla(Level level, Player player, double x, double y, double z, SoundEvent sound,
                                    SoundSource source, float volume, float pitch, Operation<Void> original) {
        if (!KnifeRules.isOmori((Player) (Object) this)) {
            original.call(level, player, x, y, z, sound, source, volume, pitch);
        }
    }

    @WrapOperation(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/player/Player;DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;)V"))
    private void omori$quietNoDamage(Level level, Player player, double x, double y, double z, SoundEvent sound,
                                     SoundSource source, Operation<Void> original) {
        if (!KnifeRules.isOmori((Player) (Object) this)) {
            original.call(level, player, x, y, z, sound, source);
        }
    }
}
