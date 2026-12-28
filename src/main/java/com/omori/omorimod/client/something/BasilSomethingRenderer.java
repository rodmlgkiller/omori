package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.something.BasilSomething;
import com.omori.omorimod.something.SomethingEntities;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * BASIL's SOMETHING as a model (BasilSomethingModel), turned the way it faces, bobbing a little in the air, as big as its
 * size says (a pixel of the drawing a sixteenth of a block at size 1); of its own light, as the mod's other SOMETHINGS.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class BasilSomethingRenderer extends MobRenderer<BasilSomething, EntityModel<BasilSomething>> {

    /** A pixel of the drawing in blocks at size 1. */
    public static final float PIXEL = 1 / 16F;
    private static int drawn;

    public BasilSomethingRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(BasilSomething entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SomethingEntities.BASIL.get(), BasilSomethingRenderer::new);
    }

    /** How often one has been drawn, for tests. */
    public static int drawnForTests() {
        return drawn;
    }

    @Override
    public ResourceLocation getTextureLocation(BasilSomething entity) {
        return BasilSomethingModel.ATLAS;
    }

    @Override
    protected boolean shouldShowName(BasilSomething entity) {
        return false;
    }

    @Override
    public void render(BasilSomething entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        float time = entity.tickCount + partialTick, scale = PIXEL * entity.size();
        pose.pushPose();
        pose.translate(0, 0.12F * entity.size() * Mth.sin(time * 0.04F + entity.getId()), 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
        pose.scale(scale, scale, scale);
        new BasilSomethingModel(buffers, pose, time, entity.getId()).draw();
        pose.popPose();
        drawn++;
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }
}
