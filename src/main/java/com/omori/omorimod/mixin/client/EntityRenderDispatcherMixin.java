package com.omori.omorimod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.omori.omorimod.client.DefeatClient;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A defeated OMORI gone into its door (client/DefeatClient: not drawn): no shadow left of it on the ground either; nor
 * once the middle of it is in at its doorway (DefeatClient.shadowless).
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {

    @Inject(method = "renderShadow", at = @At("HEAD"), cancellable = true)
    private static void omori$goneIn(PoseStack pose, MultiBufferSource buffers, Entity entity, float weight, float partialTick, LevelReader level,
                                     float size, CallbackInfo ci) {
        if (DefeatClient.shadowless(entity, partialTick)) {
            ci.cancel();
        }
    }
}
