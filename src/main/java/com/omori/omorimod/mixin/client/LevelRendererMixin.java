package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.TvFeed;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The level drawn for TV GIRL's monitors (client/TvFeed): none of the game's debug drawing in it (its frustum kept, as the
 * game keeps one captured to be looked at, isn't one: nothing of it to draw).
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {

    @Inject(method = "renderDebug", at = @At("HEAD"), cancellable = true)
    private void omori$notOnMonitors(PoseStack pose, MultiBufferSource buffers, Camera camera, CallbackInfo ci) {
        if (TvFeed.drawing()) {
            ci.cancel();
        }
    }
}
