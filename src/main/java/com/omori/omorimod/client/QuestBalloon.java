package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * OMORI's own quest balloon (img/system/quest.png, its white one with the black bulb, four frames: tools/FollowUpArt):
 * there is something new for this client's player where it is. Over TV GIRL's house (client/TvGirlQuest) and over one of
 * BLACK SPACE's doors (client/DoorBulb).
 */
final class QuestBalloon {

    private static final ResourceLocation PICTURE = OmoriSprites.rl("textures/entity/tv_house/quest.png");
    /** Its frames, each this big (pixels) and this long (ticks). */
    private static final int FRAMES = 4, W = 32, H = 24;
    private static final float FRAME_TICKS = 6;

    private QuestBalloon() {
    }

    private static int frame(float age) {
        return (int) (age / FRAME_TICKS) % FRAMES;
    }

    /**
     * In the world: its tail's tip where {@code pose} is (not turned), {@code wide} blocks wide, facing the camera,
     * bobbing a little; {@code alpha} of it there.
     */
    static void draw(PoseStack pose, MultiBufferSource buffers, Quaternionf camera, float age, float wide, float alpha) {
        pose.pushPose();
        pose.translate(0, Mth.sin(age * 0.12F) * 0.08F, 0);
        pose.mulPose(camera);
        Matrix4f at = pose.last().pose();
        float u0 = frame(age) / (float) FRAMES, u1 = u0 + 1F / FRAMES, half = wide / 2, tall = wide * H / W;
        VertexConsumer out = buffers.getBuffer(RenderType.text(PICTURE));
        int a = Math.round(Mth.clamp(alpha, 0, 1) * 255);
        // (Either way round: seen whichever way its face counts as turned.)
        point(out, at, -half, tall, u0, 0, a);
        point(out, at, -half, 0, u0, 1, a);
        point(out, at, half, 0, u1, 1, a);
        point(out, at, half, tall, u1, 0, a);
        point(out, at, half, tall, u1, 0, a);
        point(out, at, half, 0, u1, 1, a);
        point(out, at, -half, 0, u0, 1, a);
        point(out, at, -half, tall, u0, 0, a);
        pose.popPose();
    }

    private static void point(VertexConsumer out, Matrix4f at, float x, float y, float u, float v, int alpha) {
        out.addVertex(at, x, y, 0).setColor(255, 255, 255, alpha).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }

    /** On the screen: from {@code left} and {@code top}, {@code wide} across (the pose's units); in the colour the graphics have. */
    static void draw(GuiGraphics graphics, float age, float left, float top, float wide) {
        graphics.pose().pushPose();
        graphics.pose().translate(left, top, 0);
        graphics.pose().scale(wide / W, wide / W, 1);
        graphics.blit(PICTURE, 0, 0, frame(age) * W, 0, W, H, W * FRAMES, H);
        graphics.pose().popPose();
    }

    /** How tall it is, that wide. */
    static float tall(float wide) {
        return wide * H / W;
    }
}
