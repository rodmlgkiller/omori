package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.EmotionChart;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The EMOTION CHART lying on the way to BASIL's crops (headspace/EmotionChart), for an OMORI that hasn't taken it: HERO's
 * sheet of squared paper flat on the ground, half a pixel thick, a little turned.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class EmotionChartClient {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/headspace/emotion_chart.png");
    /** Its paper, in blocks: as wide and long as the picture is (4 to 3); how thick; over the ground (its flat pictures). */
    private static final float WIDE = 1.2F, LONG = 0.9F, THICK = 0.5F / 16, OVER = 0.02F;
    /** When it was last drawn lying there (tests). */
    public static long drawnLying;

    private EmotionChartClient() {
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.player == null || mc.level == null
                || mc.level.dimension() != Headspace.levelOf(EmotionChart.MAP) || !EmotionChart.there(mc.player)
                || !ForestSegments.open(mc.level, EmotionChart.MAP)) {
            return;
        }
        BlockPos spot = EmotionChart.spot();
        Vec3 camera = event.getCamera().getPosition();
        if (camera.distanceToSqr(Vec3.atCenterOf(spot)) > 96 * 96) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(spot.getX() + 0.5 - camera.x, spot.getY() + OVER - camera.y, spot.getZ() + 0.5 - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(-12));
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(TEXTURE);
        VertexConsumer out = buffers.getBuffer(type);
        int light = LevelRenderer.getLightColor(mc.level, spot);
        float x = WIDE / 2, z = LONG / 2, y = THICK;
        // The drawing, read coming from the crossroads (from the north, going down to the crops): its top to the south.
        quad(out, pose, light, 0xFFFFFFFF, x, y, z, x, y, -z, -x, y, -z, -x, y, z, 0, 0, 1, 1);
        // Its edges: the paper's (the picture's corner), darker.
        int edge = 0xFFB4BCC4;
        float a = 0.3F / 128, b = 2.5F / 128;
        quad(out, pose, light, edge, -x, y, z, -x, 0, z, x, 0, z, x, y, z, a, a, b, b);
        quad(out, pose, light, edge, x, y, -z, x, 0, -z, -x, 0, -z, -x, y, -z, a, a, b, b);
        quad(out, pose, light, edge, x, y, z, x, 0, z, x, 0, -z, x, y, -z, a, a, b, b);
        quad(out, pose, light, edge, -x, y, -z, -x, 0, -z, -x, 0, z, -x, y, z, a, a, b, b);
        buffers.endBatch(type);
        pose.popPose();
        drawnLying = net.minecraft.Util.getMillis();
    }

    /** One face: its corners from its picture's top left, down, right, up. */
    private static void quad(VertexConsumer out, PoseStack pose, int light, int color, float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz, float u0, float v0, float u1, float v1) {
        vertex(out, pose, light, color, ax, ay, az, u0, v0);
        vertex(out, pose, light, color, bx, by, bz, u0, v1);
        vertex(out, pose, light, color, cx, cy, cz, u1, v1);
        vertex(out, pose, light, color, dx, dy, dz, u1, v0);
    }

    private static void vertex(VertexConsumer out, PoseStack pose, int light, int color, float x, float y, float z, float u, float v) {
        out.addVertex(pose.last(), x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
