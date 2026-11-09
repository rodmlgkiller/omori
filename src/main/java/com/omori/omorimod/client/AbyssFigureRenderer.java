package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.abyss.AbyssEntities;
import com.omori.omorimod.abyss.AbyssFigure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * THE ABYSS's figures (abyss/AbyssFigure) in this mod's own drawings of them (tools/abyss/AbyssSprites:
 * textures/entity/abyss/figures.png), a little thick (client/CutOutSprites): the HITCHHIKER, his thumb going up and down,
 * turned to whoever looks; AUBREY? and the LITTLE ONES lying there, turned so too (a LITTLE ONE breathing; stepped on too
 * often, fading away); bones hanging flat against their wall.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class AbyssFigureRenderer extends EntityRenderer<AbyssFigure> {

    static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/abyss/figures.png");
    private static final int SHEET_W = 128, SHEET_H = 64;

    public AbyssFigureRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(AbyssEntities.FIGURE.get(), AbyssFigureRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(AbyssFigure figure) {
        return SHEET;
    }

    /** The lair's picnic: "Mari?"'s, gone dark grey (tools/abyss/AbyssSprites), as OMORI's dark one by ABBI's ladder. */
    private static final ResourceLocation BLANKET = OmoriSprites.rl("textures/entity/abyss/picnic_blanket_dark.png"),
            BASKET = OmoriSprites.rl("textures/entity/abyss/picnic_basket_dark.png");
    private static final int DARK_PICNIC = 0xFFFFFFFF;

    /** The dark picnic: its blanket on the floor, its basket standing on it, turned to whoever looks. */
    private static void picnic(AbyssFigure figure, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        pose.pushPose();
        pose.translate(0, 0.02, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        org.joml.Matrix4f m = pose.last().pose();
        com.mojang.blaze3d.vertex.VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(BLANKET));
        float hw = 1.6F, hl = 1.2F;
        flat(c, pose, m, -hw, -hl, 0, 1);
        flat(c, pose, m, hw, -hl, 1, 1);
        flat(c, pose, m, hw, hl, 1, 0);
        flat(c, pose, m, -hw, hl, 0, 0);
        pose.popPose();
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 at = figure.getPosition(partialTick);
        pose.pushPose();
        pose.translate(0.6, 0.03, 0.3);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        org.joml.Matrix4f b = pose.last().pose();
        com.mojang.blaze3d.vertex.VertexConsumer bc = buffers.getBuffer(RenderType.entityCutoutNoCull(BASKET));
        float h = 0.6F;
        upright(bc, pose, b, -h, 2 * h, 0, 0);
        upright(bc, pose, b, -h, 0, 0, 1);
        upright(bc, pose, b, h, 0, 1, 1);
        upright(bc, pose, b, h, 2 * h, 1, 0);
        pose.popPose();
    }

    private static void flat(com.mojang.blaze3d.vertex.VertexConsumer c, PoseStack pose, org.joml.Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(DARK_PICNIC).setUv(u, v).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 0, -1);
    }

    private static void upright(com.mojang.blaze3d.vertex.VertexConsumer c, PoseStack pose, org.joml.Matrix4f m, float x, float y, float u, float v) {
        c.addVertex(m, x, y, 0).setColor(DARK_PICNIC).setUv(u, v).setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                .setLight(net.minecraft.client.renderer.LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    @Override
    public void render(AbyssFigure figure, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        AbyssFigure.Who who = figure.who();
        if (who == AbyssFigure.Who.PICNIC) {
            picnic(figure, partialTick, pose, buffers);
            super.render(figure, yaw, partialTick, pose, buffers, light);
            return;
        }
        long ms = net.minecraft.Util.getMillis() + figure.getId() * 137L;
        int u, v, w, h;
        float pixel, lift = 0;
        boolean facing = true;
        switch (who) {
            case HITCHHIKER -> {
                u = (ms / 700) % 2 == 0 ? 0 : 32;
                v = 0;
                w = 32;
                h = 64;
                pixel = 1 / 32F;
            }
            case AUBREY -> {
                u = 64;
                v = 0;
                w = 40;
                h = 20;
                pixel = 1 / 24F;
            }
            case BONES -> {
                u = 64;
                v = 20;
                w = 28;
                h = 44;
                pixel = 1 / 24F;
                lift = 0.9F;
                facing = false;
            }
            default -> {
                u = 104;
                v = (ms / 900) % 2 == 0 ? 0 : 10;
                w = 20;
                h = 10;
                pixel = 1 / 20F;
            }
        }
        float fade = figure.fading(partialTick);
        pose.pushPose();
        pose.translate(0, lift, 0);
        if (facing) {
            Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            Vec3 at = figure.getPosition(partialTick);
            pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        } else {
            pose.mulPose(Axis.YP.rotationDegrees(-figure.getYRot()));
        }
        pose.scale(pixel, pixel, pixel);
        int alpha = (int) (255 * (1 - fade));
        RenderType type = fade > 0 ? RenderType.entityTranslucent(SHEET) : RenderType.entityCutoutNoCull(SHEET);
        CutOutSprites.draw(buffers.getBuffer(type), pose, SHEET, SHEET_W, SHEET_H, u, v, w, h, 2, alpha << 24 | 0xFFFFFF);
        pose.popPose();
        super.render(figure, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(AbyssFigure figure) {
        return false;
    }
}
