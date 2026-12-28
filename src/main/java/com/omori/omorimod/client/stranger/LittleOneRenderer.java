package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.stranger.StrangerLittleOne;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * A LITTLE ONE (stranger/StrangerLittleOne): OMORI's own picture of it (tools/stranger/LittleOneArt), extruded into a
 * blocky mound (each inner layer of it thicker than the last), turned to whoever looks, its eye leading the way it goes;
 * it steps through its three frames, squashing as it crawls, and melts flat as it dies.
 */
public final class LittleOneRenderer extends EntityRenderer<StrangerLittleOne> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
            "textures/entity/stranger_little_one.png");
    /** Its three layers' thickness (pixels); the empty pixels under it in its frame; blocks a pixel of it (the user's: small). */
    private static final float[] THICK = {3, 7, 11};
    private static final float UNDER = 4, PIXEL = 1 / 32F;

    /** For tests: how many times one has been drawn. */
    private static int drawn;

    public static int drawnForTests() {
        return drawn;
    }

    public LittleOneRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.2F;
    }

    @Override
    public ResourceLocation getTextureLocation(StrangerLittleOne one) {
        return TEXTURE;
    }

    @Override
    public void render(StrangerLittleOne one, float yaw, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = one.getPosition(partial);
        float turned = (float) Math.atan2(camera.x - at.x, camera.z - at.z);
        Vec3 heading = Vec3.directionFromRotation(0, Mth.rotLerp(partial, one.yBodyRotO, one.yBodyRot));
        // (The way the viewer's right is: going that way, it is drawn the other way round, its eye first.)
        boolean rightward = heading.x * Math.cos(turned) - heading.z * Math.sin(turned) > 0;
        float age = one.tickCount + partial;
        float dying = one.deathTime > 0 ? Math.min(1, (one.deathTime + partial) / 20F) : 0;
        float crawl = Mth.sin(age * 0.6F);
        float wide = 1 - 0.09F * crawl + 0.7F * dying, tall = (1 + 0.12F * crawl) * (1 - 0.92F * dying);
        int colour = (int) (255 * (1 - 0.8F * dying)) << 24 | 0xFFFFFF;
        int[] cycle = {0, 1, 2, 1};
        int frame = cycle[(int) (age / 5) % cycle.length];

        drawn++;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotation(turned));
        poseStack.scale((rightward ? -1 : 1) * wide * PIXEL, tall * PIXEL, PIXEL);
        poseStack.translate(0, -UNDER, 0);
        VertexConsumer out = buffers.getBuffer(dying > 0 ? RenderType.entityTranslucent(TEXTURE) : RenderType.entityCutoutNoCull(TEXTURE));
        for (int layer = 0; layer < THICK.length; layer++) {
            CutOutSprites.draw(out, poseStack, TEXTURE, 96, 96, frame * 32, layer * 32, 32, 32, THICK[layer], colour);
        }
        poseStack.popPose();
        super.render(one, yaw, partial, poseStack, buffers, light);
    }
}
