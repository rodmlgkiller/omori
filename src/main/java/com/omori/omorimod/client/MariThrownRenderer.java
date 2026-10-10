package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.headspace.MariThrown;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

import java.util.EnumMap;
import java.util.Map;

/**
 * What "Mari?" throws: OMORI's icons of them in colour (textures/entity/thrown, made by tools/Colorize.java from the
 * white menu icons), facing the camera and tumbling; her cookies as Minecraft's cookie.
 */
public class MariThrownRenderer extends EntityRenderer<MariThrown> {

    private static final Map<MariThrown.Kind, ResourceLocation> TEXTURES = new EnumMap<>(MariThrown.Kind.class);
    /** Its 36 px icon this many blocks across. */
    private static final float SIZE = 0.6F;

    static {
        TEXTURES.put(MariThrown.Kind.CANDY, OmoriSprites.rl("textures/entity/thrown/candy.png"));
        TEXTURES.put(MariThrown.Kind.JAM, OmoriSprites.rl("textures/entity/thrown/jam.png"));
        TEXTURES.put(MariThrown.Kind.ROTTEN_MILK, OmoriSprites.rl("textures/entity/thrown/rotten_milk.png"));
        TEXTURES.put(MariThrown.Kind.TOFU, OmoriSprites.rl("textures/entity/thrown/tofu.png"));
        TEXTURES.put(MariThrown.Kind.POPCORN, OmoriSprites.rl("textures/entity/thrown/popcorn.png"));
        TEXTURES.put(MariThrown.Kind.CHERRY_SODA, OmoriSprites.rl("textures/entity/thrown/cherry_soda.png"));
    }

    private final ThrownItemRenderer<MariThrown> asItem;

    public MariThrownRenderer(EntityRendererProvider.Context context) {
        super(context);
        asItem = new ThrownItemRenderer<>(context, 0.9F, true);
    }

    @Override
    public ResourceLocation getTextureLocation(MariThrown entity) {
        return TEXTURES.getOrDefault(entity.kind(), TEXTURES.get(MariThrown.Kind.CANDY));
    }

    @Override
    public void render(MariThrown entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ResourceLocation texture = TEXTURES.get(entity.kind());
        if (texture == null) {
            asItem.render(entity, yaw, partialTick, pose, buffers, light);
            return;
        }
        if (entity.tickCount < 2 && entityRenderDispatcher.camera.getEntity().distanceToSqr(entity) < 12.25) {
            // (Not in the thrower's face the moment it leaves her hand.)
            return;
        }
        pose.pushPose();
        pose.translate(0, 0.15, 0);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTick) * 25));
        Matrix4f m = pose.last().pose();
        VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
        float h = SIZE / 2;
        vertex(c, pose, m, -h, -h, 0, 1);
        vertex(c, pose, m, h, -h, 1, 1);
        vertex(c, pose, m, h, h, 1, 0);
        vertex(c, pose, m, -h, h, 0, 0);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
