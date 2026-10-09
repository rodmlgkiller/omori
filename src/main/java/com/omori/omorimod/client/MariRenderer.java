package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.hangman.ModEntities;
import com.omori.omorimod.headspace.MariEntity;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.joml.Matrix4f;

/** "Mari?": a slim player's model in her skin; TOAST, a slice of toast on the ground (OMORI's BREAD, browned). */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class MariRenderer extends MobRenderer<MariEntity, PlayerModel<MariEntity>> {

    private static final ResourceLocation SKIN = OmoriSprites.rl("textures/entity/mari.png");
    private static final ResourceLocation TOAST = OmoriSprites.rl("textures/item/bread.png");

    public MariRenderer(EntityRendererProvider.Context context) {
        super(context, new PlayerModel<>(context.bakeLayer(ModelLayers.PLAYER_SLIM), true), 0.5F);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.MARI.get(), MariRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(MariEntity entity) {
        return SKIN;
    }

    @Override
    public void render(MariEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!entity.isToast()) {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        // TOAST: the slice lying flat where she was, browned; her name still over it.
        pose.pushPose();
        pose.translate(0, 0.02, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(90));
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(TOAST));
        float s = 0.55F;
        int color = 0xFFB07040;
        c.addVertex(m, -s, -s, 0).setColor(color).setUv(0, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 0, 1);
        c.addVertex(m, s, -s, 0).setColor(color).setUv(1, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 0, 1);
        c.addVertex(m, s, s, 0).setColor(color).setUv(1, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 0, 1);
        c.addVertex(m, -s, s, 0).setColor(color).setUv(0, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose.last(), 0, 0, 1);
        pose.popPose();
        if (shouldShowName(entity)) {
            renderNameTag(entity, entity.getDisplayName(), pose, buffers, light, partialTick);
        }
    }
}
