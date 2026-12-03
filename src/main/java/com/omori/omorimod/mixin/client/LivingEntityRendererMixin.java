package com.omori.omorimod.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.omori.omorimod.client.DefeatClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A defeated OMORI being taken (DefeatClient): its opacity (DefeatClient.alpha), lit while falling into the void. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin<T extends LivingEntity> {

    /** The body's opacity for the entity being drawn (1: as always). */
    @org.spongepowered.asm.mixin.Unique
    private static float omori$alpha = 1;

    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"))
    private void omori$alphaOf(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        omori$alpha = DefeatClient.alpha(entity, partialTick);
    }

    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int omori$light(int light, T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int same) {
        return DefeatClient.light(entity, light);
    }

    /** Going in at its door: all that is drawn of it cut at its doorway (DefeatClient.throughDoor). */
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private MultiBufferSource omori$throughDoor(MultiBufferSource buffers, T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource same,
                                                int light) {
        return DefeatClient.throughDoor(entity, partialTick, buffers);
    }

    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/world/entity/LivingEntity;ZZZ)Lnet/minecraft/client/renderer/RenderType;"))
    private RenderType omori$seeThrough(LivingEntityRenderer<T, ?> renderer, T entity, boolean bodyVisible, boolean translucent,
                                        boolean glowing, Operation<RenderType> original) {
        return original.call(renderer, entity, bodyVisible, translucent || omori$alpha < 1, glowing);
    }

    @ModifyArg(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;renderToBuffer(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;III)V"),
            index = 4)
    private int omori$bodyColor(int color) {
        return omori$alpha < 1 ? Math.round(omori$alpha * 255) << 24 | 0xFFFFFF : color;
    }
}
