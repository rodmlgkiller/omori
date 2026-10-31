package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.TvPlugEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Over TV GIRL's house's plug, lying unplugged, once it can be touched (headspace/TvPlugEntity: hinted): OMORI's red hand
 * pointing down at it (its ACSArrows, the one pointing down), floating, bobbing, upright, turned to the camera. (The plug
 * itself is the house's: TvHouseRenderer.)
 */
public class TvPlugRenderer extends EntityRenderer<TvPlugEntity> {

    /** OMORI's pointing hands (32 x 29 frames across: down, right, left, up). */
    private static final ResourceLocation ARROWS = OmoriSprites.rl("textures/whitespace/arrows.png");
    /** The hand's size (blocks across; as tall as its picture is), how far it bobs (blocks) and how fast. */
    private static final float WIDE = 0.75F, TALL = WIDE * 29 / 32, BOB = 0.12F, BOB_SPEED = 0.16F;

    public TvPlugRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(TvPlugEntity plug) {
        return ARROWS;
    }

    @Override
    public void render(TvPlugEntity plug, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!plug.hinted()) {
            return;
        }
        float age = plug.tickCount + partialTick;
        pose.pushPose();
        pose.translate(0, TvPlugEntity.HAND_UP + Mth.sin(age * BOB_SPEED) * BOB, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        PoseStack.Pose at = pose.last();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucent(ARROWS));
        // (Its picture's first frame: the hand pointing down, its tip at the bottom.)
        float u1 = 32 / 128F;
        float[][] corners = {{-WIDE / 2, TALL, 0, 0}, {-WIDE / 2, 0, 0, 1}, {WIDE / 2, 0, u1, 1}, {WIDE / 2, TALL, u1, 0}};
        for (float[] c : corners) {
            out.addVertex(at.pose(), c[0], c[1], 0).setColor(255, 255, 255, 255).setUv(c[2], c[3]).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
        pose.popPose();
    }

    @EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Registration {

        private Registration() {
        }

        @SubscribeEvent
        public static void register(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.TV_PLUG.get(), TvPlugRenderer::new);
        }
    }
}
