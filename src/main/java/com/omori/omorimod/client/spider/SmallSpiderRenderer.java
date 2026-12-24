package com.omori.omorimod.client.spider;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.foe.GlitchingFoe;
import com.omori.omorimod.spider.SmallSpider;
import com.omori.omorimod.spider.SpiderEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;

/**
 * SPIDER's small ones as OMORI draws its BABY SPIDER (textures/entity/something/baby_spider.png), turned to the camera: digging
 * itself out, only what is over the ground of it seen, shaking, in a square black hole; jumping, tipped back; off OMORI, on its
 * back with its legs going; over the eyes of whom it is on, not seen by that one (SpiderOnScreen draws it there).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class SmallSpiderRenderer extends MobRenderer<SmallSpider, EntityModel<SmallSpider>> {

    private static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/something/baby_spider.png");
    private static final ResourceLocation BLACK = ResourceLocation.withDefaultNamespace("textures/block/black_concrete.png");
    private static final int CELL_W = 82, CELL_H = 69, FRAMES = 3;
    private static final float HEIGHT = 0.95F, HOLE = 0.5F;

    public SmallSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(SmallSpider entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0.3F);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SpiderEntities.SMALL.get(), SmallSpiderRenderer::new);
    }

    @Override
    public ResourceLocation getTextureLocation(SmallSpider entity) {
        return SHEET;
    }

    @Override
    protected boolean shouldShowName(SmallSpider entity) {
        return false;
    }

    @Override
    protected float getShadowRadius(SmallSpider entity) {
        return entity.state() == SmallSpider.State.DIG || entity.state() == SmallSpider.State.ON ? 0 : super.getShadowRadius(entity);
    }

    @Override
    public void render(SmallSpider entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && entity.on() == mc.player.getId() && mc.options.getCameraType().isFirstPerson()
                || NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        draw(entity, partialTick, pose, buffers);
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }

    private static void draw(SmallSpider entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        SmallSpider.State state = entity.state();
        float age = entity.stateAge() + partialTick, ticks = entity.tickCount + partialTick;
        float out = 1, tip = 0, shake = 0, up = 0;
        int every = 4;
        switch (state) {
            case DIG -> {
                // (By fits and starts, as something that digs.)
                float k = Mth.clamp(age / SmallSpider.DIGS, 0, 1);
                out = Mth.clamp(k + 0.07F * Mth.sin(age * 1.1F), 0.02F, 1);
                shake = 0.05F * (1 - k * 0.5F);
                every = 2;
            }
            case LEAP -> tip = -18;
            case FALLEN -> {
                tip = 180;
                up = HEIGHT * 0.9F;
                every = 2;
                shake = 0.02F;
            }
            default -> {
                boolean goes = Math.hypot(entity.getX() - entity.xo, entity.getZ() - entity.zo) > 0.02;
                every = goes ? 2 : 6;
                up = goes ? 0.03F * Mth.abs(Mth.sin(ticks * 0.9F)) : 0;
            }
        }
        float alpha = 1, wide = 1;
        if (entity.deathTime > 0) {
            // (Beaten: gone in a glitch, torn wide and thin.)
            float k = Math.min(1, (entity.deathTime + partialTick) / GlitchingFoe.GOING_TICKS);
            wide = 1 + 1.6F * k * ((int) ticks % 2 == 0 ? 1 : 0.3F);
            alpha = 1 - k * k;
            shake = 0.12F;
        }
        int frame = (int) (ticks / every) % FRAMES;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), at = entity.getPosition(partialTick);
        pose.pushPose();
        if (state == SmallSpider.State.DIG || state == SmallSpider.State.RUN && age < 8) {
            // Its hole, square, closing once it is out.
            float half = HOLE * (state == SmallSpider.State.DIG ? Math.min(1, age / 5) : 1 - age / 8);
            VertexConsumer hole = buffers.getBuffer(RenderType.entityCutoutNoCull(BLACK));
            Matrix4f m = pose.last().pose();
            for (float[] c : new float[][]{{-1, -0.7F}, {-1, 0.7F}, {1, 0.7F}, {1, -0.7F}}) {
                hole.addVertex(m, c[0] * half, 0.012F, c[1] * half).setColor(0xFF000000).setUv(c[0] / 2 + 0.5F, c[1] / 2 + 0.5F)
                        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
            }
        }
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        pose.translate(shake * Mth.sin(ticks * 5.3F), up, 0);
        if (tip == 180) {
            pose.mulPose(Axis.ZP.rotationDegrees(180));
        } else if (tip != 0) {
            pose.mulPose(Axis.XP.rotationDegrees(tip));
        }
        float half = HEIGHT * CELL_W / CELL_H / 2 * wide, top = HEIGHT * out;
        float u0 = frame / (float) FRAMES, u1 = (frame + 1) / (float) FRAMES;
        int colour = (int) (Mth.clamp(alpha, 0, 1) * 255) << 24 | 0xFFFFFF, overlay = LivingEntityRenderer.getOverlayCoords(entity, 0);
        VertexConsumer consumer = buffers.getBuffer(alpha < 1 ? RenderType.entityTranslucent(SHEET) : RenderType.entityCutoutNoCull(SHEET));
        Matrix4f m = pose.last().pose();
        vertex(consumer, pose, m, -half, top, u0, 0, colour, overlay);
        vertex(consumer, pose, m, -half, 0, u0, out, colour, overlay);
        vertex(consumer, pose, m, half, 0, u1, out, colour, overlay);
        vertex(consumer, pose, m, half, top, u1, 0, colour, overlay);
        pose.popPose();
    }

    private static void vertex(VertexConsumer out, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int colour, int overlay) {
        out.addVertex(m, x, y, 0).setColor(colour).setUv(u, v).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
