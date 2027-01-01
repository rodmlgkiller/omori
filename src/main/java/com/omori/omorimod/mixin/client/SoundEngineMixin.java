package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.ByYourSideMusic;
import com.omori.omorimod.client.GlitchFoci;
import com.omori.omorimod.client.SoundMuffle;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The music and the world's sounds muffled while OMORI is being taken back to WHITE SPACE (client/SoundMuffle); the
 * music quieter a moment while a glitch focus makes it skip (client/GlitchFoci). "By Your Side." slower than Minecraft lets a
 * sound be, down to a stop, in the white after the RED HANDS' staircase (client/ByYourSideMusic).
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {

    @Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void omori$muffled(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(GlitchFoci.volume(sound, SoundMuffle.volume(sound, cir.getReturnValue())));
    }

    @Inject(method = "calculatePitch(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
    private void omori$slowed(SoundInstance sound, CallbackInfoReturnable<Float> cir) {
        cir.setReturnValue(ByYourSideMusic.pitch(sound, cir.getReturnValue()));
    }
}
