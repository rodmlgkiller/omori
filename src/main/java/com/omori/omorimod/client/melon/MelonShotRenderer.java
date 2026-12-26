package com.omori.omorimod.client.melon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.client.friends.FriendRenderer;
import com.omori.omorimod.melon.boss.MelonShot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What the mimic spits (MelonShot): one of its melons turning over as it flies; broken, OMORI's own drawing of one broken; a wedge; a seed. */
class MelonShotRenderer extends EntityRenderer<MelonShot> {

    private static final ResourceLocation SHEET = FriendRenderer.sheet("dw_puzzleobjects6");

    MelonShotRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MelonShot entity) {
        return SHEET;
    }

    @Override
    public void render(MelonShot shot, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float ticks = shot.tickCount + partialTick;
        pose.pushPose();
        switch (shot.kind()) {
            case WHOLE -> {
                if (shot.broken()) {
                    Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), at = shot.getPosition(partialTick);
                    pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
                    pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
                    int alpha = Math.round(255 * shot.left(partialTick));
                    VertexConsumer out = buffers.getBuffer(alpha < 255 ? RenderType.entityTranslucent(SHEET) : RenderType.entityCutoutNoCull(SHEET));
                    CutOutSprites.draw(out, pose, SHEET, 384, 256, 224, 224, 32, 32, 2, alpha << 24 | 0xFFFFFF);
                } else {
                    pose.translate(0, 0.4, 0);
                    pose.mulPose(Axis.YP.rotationDegrees(shot.getId() * 57));
                    pose.mulPose(Axis.XP.rotationDegrees(ticks * 17));
                    pose.scale(0.95F, 0.95F, 0.95F);
                    // (Of its melons: of either kind, either way.)
                    boolean charm = (shot.getId() & 1) != 0;
                    if ((shot.getId() & 2) != 0) {
                        MelonSprite.draw(pose, buffers, charm, false, 1, ticks * 17, 0xFF9999A3);
                    } else {
                        MelonMesh.begin();
                        MelonMesh.draw(pose, charm, 0.6F, 0.6F, 0.64F);
                        MelonMesh.end();
                    }
                }
            }
            case PIECE -> {
                pose.translate(0, 0.15, 0);
                pose.mulPose(Axis.YP.rotationDegrees(shot.getId() * 83 + ticks * 13));
                pose.mulPose(Axis.XP.rotationDegrees(ticks * 31));
                pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
                VertexConsumer out = buffers.getBuffer(Cubes.type());
                Cubes.box(out, pose, -4, -3, -2, 4, -1.6F, 2, 0x5A9A35);
                Cubes.box(out, pose, -3.4F, -1.6F, -1.7F, 3.4F, -0.8F, 1.7F, 0xE8FFD0);
                Cubes.box(out, pose, -3, -0.8F, -1.6F, 3, 1.4F, 1.6F, 0xFF5C50);
                Cubes.box(out, pose, -1.6F, 1.4F, -1.4F, 1.6F, 3.2F, 1.4F, 0xFF5C50);
                Cubes.box(out, pose, -0.5F, 0, -1.9F, 0.5F, 1.2F, 1.9F, 0x1C1014);
            }
            case SEED -> {
                Vec3 way = shot.getDeltaMovement();
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(way.x, way.z)));
                pose.scale(1 / 16F, 1 / 16F, 1 / 16F);
                VertexConsumer out = buffers.getBuffer(Cubes.type());
                float beat = 0.3F * Mth.sin(ticks * 2);
                Cubes.box(out, pose, -1.6F, -1, -3, 1.6F, 1, 2, 0xFFF3D6);
                Cubes.box(out, pose, -0.9F, -0.8F, 2, 0.9F, 0.8F, 3.8F + beat, 0xFFF3D6);
                Cubes.box(out, pose, -0.6F, -0.5F, -8, 0.6F, 0.5F, -3, 0xFF5C50);
            }
        }
        pose.popPose();
    }
}
