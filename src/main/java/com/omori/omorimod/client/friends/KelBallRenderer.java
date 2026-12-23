package com.omori.omorimod.client.friends;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.friends.KelBall;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * KEL?'s balls, as OMORI draws them (dw_kel_throw), 2 px thick, turned to the camera, spinning in the air; the charged one
 * half as big again and flickering violet. Come to rest, still, on the ground; and shrunk to nothing at the end.
 */
class KelBallRenderer extends EntityRenderer<KelBall> {

    private static final ResourceLocation SHEET = FriendRenderer.sheet("dw_kel_throw");
    private static final int FRAME = 32, AROUND = 24;

    KelBallRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.25F;
    }

    @Override
    public ResourceLocation getTextureLocation(KelBall ball) {
        return SHEET;
    }

    @Override
    public void render(KelBall ball, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        KelBall.Look look = ball.look();
        float size = (ball.charged() ? 1.45F : 1) * ball.left(partialTick);
        if (size <= 0) {
            return;
        }
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        pose.scale(size / 16, size / 16, size / 16);
        // (About its middle: its drawing is in the middle of its frame, whose rows are cut down to what is round it.)
        pose.translate(0, look.height / 2F, 0);
        if (!ball.rests()) {
            pose.mulPose(Axis.ZP.rotationDegrees((ball.tickCount + partialTick) * (ball.charged() ? 50 : 28)));
        }
        pose.translate(0, -AROUND / 2F, 0);
        int colour = 0xFFFFFFFF;
        if (ball.charged()) {
            float p = 0.5F + 0.5F * Mth.sin((ball.tickCount + partialTick) * 1.8F);
            colour = 0xFF0000FF | 190 + (int) (65 * p) << 16 | 150 + (int) (105 * p) << 8;
        }
        CutOutSprites.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(SHEET)), pose, SHEET, 384, 256, look.column * FRAME,
                look.row * FRAME + look.middle - AROUND / 2, FRAME, AROUND, 2, colour);
        pose.popPose();
        super.render(ball, yaw, partialTick, pose, buffers, light);
    }
}
