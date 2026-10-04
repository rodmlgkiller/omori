package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.hangman.KeyEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * A HANGMAN KEY: OMORI's BLACKLETTERS sprite, standing upright and turned towards the camera, stepping through its 3
 * frames like the KEYS on OMORI's maps. Drawn only for omori players that haven't picked it up (KeyEntity.clientSees);
 * no shadow, no name.
 */
public class KeyRenderer extends EntityRenderer<KeyEntity> {

    /** One block wide: OMORI's 32 px KEY on its 32 px tile. */
    private static final float SIZE = 1;

    public KeyRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public void render(KeyEntity key, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!KeyEntity.clientSees.test(key)) {
            return;
        }
        int[] uv = KeySprites.mapFrame(key.letter(), KeySprites.steppingFrame(Util.getMillis()));
        float u0 = uv[0] / (float) KeySprites.MAP_W, u1 = (uv[0] + KeySprites.SIZE) / (float) KeySprites.MAP_W;
        float v0 = uv[1] / (float) KeySprites.MAP_H, v1 = (uv[1] + KeySprites.SIZE) / (float) KeySprites.MAP_H;
        pose.pushPose();
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(key.getPosition(partialTick));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        // A KEY already picked up (only seen in creative): half transparent.
        boolean owned = HangmanClient.owned(key);
        int color = owned ? 0x80FFFFFF : 0xFFFFFFFF;
        VertexConsumer consumer = buffers.getBuffer(owned ? RenderType.entityTranslucent(KeySprites.MAP)
                : RenderType.entityCutoutNoCull(KeySprites.MAP));
        float half = SIZE / 2;
        vertex(consumer, pose, matrix, -half, SIZE, u0, v0, light, color);
        vertex(consumer, pose, matrix, -half, 0, u0, v1, light, color);
        vertex(consumer, pose, matrix, half, 0, u1, v1, light, color);
        vertex(consumer, pose, matrix, half, SIZE, u1, v0, light, color);
        pose.popPose();
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float u, float v,
                               int light, int color) {
        consumer.addVertex(matrix, x, y, 0).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose.last(), 0, 1, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(KeyEntity key) {
        return KeySprites.MAP;
    }
}
