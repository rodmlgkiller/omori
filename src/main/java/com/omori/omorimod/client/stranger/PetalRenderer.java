package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.stranger.StrangerPetal;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** A petal in flight (stranger/StrangerPetal): the sunflower's petal crossed twice, wheeling about its way. */
public final class PetalRenderer extends EntityRenderer<StrangerPetal> {

    private static final ResourceLocation PETAL = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/sunflower_petal.png");
    /** For tests: how many times a petal has been drawn. */
    private static int drawn;

    public static int drawnForTests() {
        return drawn;
    }

    public PetalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(StrangerPetal petal) {
        return PETAL;
    }

    @Override
    public void render(StrangerPetal petal, float yaw, float partial, PoseStack poseStack, MultiBufferSource buffers, int light) {
        Vec3 v = petal.velocity();
        Vec3 way = v.lengthSqr() < 1e-6 ? new Vec3(0, 0, 1) : v.normalize();
        drawn++;
        float spin = (petal.tickCount + partial) * 0.9F + petal.getId();
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(PETAL));
        Vec3 middle = new Vec3(0, 0.125, 0);
        // (Its length wheeling round the way it flies, so it is seen even coming straight on.)
        Vec3 axis = way.scale(0.74).add(Shapes.across(way, spin)[0].scale(0.68)).normalize();
        Vec3 tip = middle.add(axis.scale(0.36)), foot = middle.subtract(axis.scale(0.32));
        for (Vec3 side : Shapes.across(axis, spin * 1.7)) {
            Vec3 wide = side.scale(0.17);
            Shapes.sprite(out, poseStack.last(), foot.subtract(wide), foot.add(wide), tip.add(wide), tip.subtract(wide),
                    new float[]{0, 1, 1, 1, 1, 0, 0, 0}, 0xFFFFFFFF, light);
        }
        super.render(petal, yaw, partial, poseStack, buffers, light);
    }
}
