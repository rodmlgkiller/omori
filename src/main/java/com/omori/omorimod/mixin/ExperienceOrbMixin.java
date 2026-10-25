package com.omori.omorimod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.omori.omorimod.battle.OmoriDefeat;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** EXP doesn't fly to an OMORI being taken (OmoriDefeat): what it lost stays where it fell. */
@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    @Shadow
    private Player followingPlayer;

    /** (As if it were a spectator: the orb stops following it.) */
    @ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSpectator()Z"))
    private boolean omori$notToTheTaken(boolean spectator) {
        return spectator || OmoriDefeat.taken(this.followingPlayer);
    }
}
