package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.PicnicEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/**
 * "Mari?"'s picnic: her basket (general_use's picnic basket) standing alone; made, OMORI's blanket (general_use's, 4 x 3
 * tiles) laid over the place's middle, the basket on it, the food (its fruit) with the picnics' sparkles over it. The
 * standing things turn to the camera, like the Vast Forest's.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class PicnicRenderer extends EntityRenderer<PicnicEntity> {

    private static final ResourceLocation BLANKET = OmoriSprites.rl("textures/entity/picnic_blanket.png");
    private static final ResourceLocation BASKET = OmoriSprites.rl("textures/entity/picnic_basket.png");
    private static final ResourceLocation FOOD = OmoriSprites.rl("textures/entity/picnic_food.png");
    private static final ResourceLocation SPARKLE = OmoriSprites.rl("textures/headspace/sparkle.png");

    public PicnicRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.PICNIC.get(), PicnicRenderer::new);
        event.registerEntityRenderer(ModEntities.MARI_THROWN.get(), context -> new ThrownItemRenderer<>(context, 0.9F, true));
    }

    @Override
    public ResourceLocation getTextureLocation(PicnicEntity entity) {
        return BASKET;
    }

    @Override
    public boolean shouldRender(PicnicEntity entity, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(entity.area());
    }

    @Override
    public void render(PicnicEntity picnic, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = picnic.getPosition(partialTick);
        Vec3 basket = picnic.basket().subtract(picnic.position());
        if (picnic.complete()) {
            // The blanket: its 4 tiles along the place's 7 blocks (6.7 x 5), just over the ground.
            pose.pushPose();
            pose.translate(0, 0.02, 0);
            if (picnic.alongX()) {
                pose.mulPose(Axis.YP.rotationDegrees(90));
            }
            pose.mulPose(Axis.XP.rotationDegrees(90));
            Matrix4f m = pose.last().pose();
            VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(BLANKET));
            // (Its 128 px along the 7 blocks: the picture turned a quarter, its long side down the place.)
            float hw = 2.5F, hl = 3.33F;
            flatVertex(c, pose, m, -hw, -hl, 0, 1);
            flatVertex(c, pose, m, hw, -hl, 0, 0);
            flatVertex(c, pose, m, hw, hl, 1, 0);
            flatVertex(c, pose, m, -hw, hl, 1, 1);
            pose.popPose();
            standing(buffers, pose, FOOD, Vec3.ZERO, at, camera, 1.1F, 0, 1, LightTexture.FULL_BRIGHT);
            // The sparkles over the food (3 drawings, stepping 0 1 2 1).
            int frame = new int[]{0, 1, 2, 1}[(int) (Util.getMillis() / 180 % 4)];
            standing(buffers, pose, SPARKLE, new Vec3(0, 0.55, 0), at, camera, 1.6F, frame / 3F, (frame + 1) / 3F, 0xF000F0);
        }
        standing(buffers, pose, BASKET, basket, at, camera, 1.4F, 0, 1, LightTexture.FULL_BRIGHT);
        super.render(picnic, yaw, partialTick, pose, buffers, light);
    }

    /** A square picture standing at {@code offset} (its bottom middle), {@code size} blocks, turned to the camera. */
    private static void standing(MultiBufferSource buffers, PoseStack pose, ResourceLocation texture, Vec3 offset, Vec3 at, Vec3 camera,
                                 float size, float u0, float u1, int light) {
        pose.pushPose();
        pose.translate(offset.x, offset.y + 0.01, offset.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - (at.x + offset.x), camera.z - (at.z + offset.z))));
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(texture));
        float h = size / 2;
        vertex(c, pose, m, -h, size, u0, 0, light);
        vertex(c, pose, m, -h, 0, u0, 1, light);
        vertex(c, pose, m, h, 0, u1, 1, light);
        vertex(c, pose, m, h, size, u1, 0, light);
        pose.popPose();
    }

    /**
     * The blanket, lit as the Vast Forest's own pictures are (full light, facing up: its colours as drawn). Its picture
     * is turned a quarter onto the ground, so up is its -z.
     */
    private static void flatVertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, -1);
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int light) {
        c.addVertex(m, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 1, 0);
    }
}
