package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.whitespace.WhiteSpaceObject;
import com.omori.omorimod.whitespace.WhiteSpaceObjectBlockEntity;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * WHITE SPACE's things as OMORI draws them: their sprite (32 px a block) standing on the block's floor and turned
 * towards the camera, stepping through its frames; the LIGHTBULB's string goes on up out of sight. Always full bright.
 */
public class WhiteSpaceObjectRenderer implements BlockEntityRenderer<WhiteSpaceObjectBlockEntity> {

    private static final ResourceLocation STRING = OmoriSprites.rl("textures/whitespace/ws_string.png");
    /** [SF]WS_String: 1 x 434 px. */
    private static final float STRING_LENGTH = 434 / 32F, STRING_WIDTH = 1 / 32F;

    @Override
    public void render(WhiteSpaceObjectBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        WhiteSpaceObject object = entity.object();
        WhiteSpaceObject.Sheet sheet = object.sheet();
        int[] uv = object.frame(Util.getMillis());
        float u0 = uv[0] / (float) sheet.width, u1 = (uv[0] + sheet.frameWidth) / (float) sheet.width;
        float v0 = uv[1] / (float) sheet.height, v1 = (uv[1] + sheet.frameHeight) / (float) sheet.height;
        float width = sheet.frameWidth / 32F, height = sheet.frameHeight / 32F;

        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        Vec3 toCamera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .subtract(Vec3.atBottomCenterOf(entity.getBlockPos()));
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(toCamera.x, toCamera.z)));
        Matrix4f matrix = pose.last().pose();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(OmoriSprites.rl(sheet.texture)));
        quad(consumer, pose, matrix, -width / 2, width / 2, 0, height, u0, u1, v0, v1);
        if (object == WhiteSpaceObject.LIGHTBULB) {
            VertexConsumer string = buffers.getBuffer(RenderType.entityCutoutNoCull(STRING));
            quad(string, pose, matrix, -STRING_WIDTH / 2, STRING_WIDTH / 2, height, height + STRING_LENGTH, 0, 1, 0, 1);
        }
        pose.popPose();
    }

    private static void quad(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x0, float x1, float y0, float y1,
                             float u0, float u1, float v0, float v1) {
        vertex(consumer, pose, matrix, x0, y1, u0, v0);
        vertex(consumer, pose, matrix, x0, y0, u0, v1);
        vertex(consumer, pose, matrix, x1, y0, u1, v1);
        vertex(consumer, pose, matrix, x1, y1, u1, v0);
    }

    private static void vertex(VertexConsumer consumer, PoseStack pose, Matrix4f matrix, float x, float y, float u, float v) {
        consumer.addVertex(matrix, x, y, 0).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    /** The door is two blocks high and the LIGHTBULB's string much more: drawn while any of it is in view. */
    @Override
    public AABB getRenderBoundingBox(WhiteSpaceObjectBlockEntity entity) {
        return new AABB(entity.getBlockPos()).inflate(0.5, 0, 0.5).expandTowards(0, STRING_LENGTH + 2, 0);
    }
}
