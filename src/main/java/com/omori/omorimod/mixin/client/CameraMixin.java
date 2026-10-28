package com.omori.omorimod.mixin.client;

import com.omori.omorimod.client.CameraFix;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A cinematic's camera (CameraFix.cinematic: its own, or OMORI's eyes turned for it) seen from where it is, the way it
 * looks, whatever the player's camera mode: in third person (F5) it would be 4 blocks behind it, or turned round.
 */
@Mixin(Camera.class)
public abstract class CameraMixin {

    @ModifyVariable(method = "setup", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private boolean omori$cinematicFromItsEyes(boolean detached) {
        return detached && !CameraFix.cinematic();
    }
}
