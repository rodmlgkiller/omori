package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.headspace.MariMailboxEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** The MAILBOX at "Mari?"'s picnics: the playground's, in 3D (HeadspaceAnchorRenderer), its front to her picnic. */
public class MariMailboxRenderer extends EntityRenderer<MariMailboxEntity> {

    private static final ResourceLocation MAILBOX = OmoriSprites.rl("textures/headspace/mailbox.png");

    public MariMailboxRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MariMailboxEntity entity) {
        return MAILBOX;
    }

    @Override
    public void render(MariMailboxEntity mailbox, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        // (Its drawing faces south: turned as the entity looks.)
        pose.mulPose(Axis.YP.rotationDegrees(-mailbox.getYRot()));
        HeadspaceAnchorRenderer.drawMailbox(buffers, pose, 0, 0, 0);
        pose.popPose();
        super.render(mailbox, yaw, partialTick, pose, buffers, light);
    }
}
