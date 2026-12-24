package com.omori.omorimod.client.crawler;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.crawler.CrawlerEntities;
import com.omori.omorimod.crawler.CrawlerSegment;
import com.omori.omorimod.crawler.KingCrawler;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;

/** KING CRAWLER's head and each piece of its body (CrawlerModel), turned the way each goes. */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class CrawlerRenderer<T extends Mob> extends MobRenderer<T, EntityModel<T>> {

    public CrawlerRenderer(EntityRendererProvider.Context context) {
        super(context, new EntityModel<>() {
            @Override
            public void setupAnim(T entity, float a, float b, float c, float d, float e) {
            }

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
            }
        }, 0);
    }

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(CrawlerEntities.KING.get(), CrawlerRenderer<KingCrawler>::new);
        event.registerEntityRenderer(CrawlerEntities.SEGMENT.get(), CrawlerRenderer<CrawlerSegment>::new);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    protected boolean shouldShowName(T entity) {
        return false;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        if (NeoForge.EVENT_BUS.post(new RenderLivingEvent.Pre<>(entity, this, partialTick, pose, buffers, light)).isCanceled()) {
            return;
        }
        KingCrawler king = entity instanceof KingCrawler k ? k : ((CrawlerSegment) entity).king();
        float time = entity.tickCount + partialTick, middle = king == entity ? 1.3F : 1;
        float hurt = entity.hurtTime > 0 ? 0.55F * entity.hurtTime / Math.max(1, entity.hurtDuration) : 0;
        float angry = king == null ? 0 : 1 - king.getHealth() / king.getMaxHealth();
        float glitch = king == null ? 0 : king.isDeadOrDying() ? 0.16F : king.act() == KingCrawler.Act.SHAKE ? 0.1F : 0.02F * angry * angry;
        pose.pushPose();
        pose.translate(0, middle, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.xRotO, entity.getXRot())));
        pose.translate(0, -middle, 0);
        CrawlerModel model = new CrawlerModel(buffers.getBuffer(Cubes.type()), pose, hurt, glitch, entity.tickCount * 31L + entity.getId());
        if (king == entity) {
            model.head(time, king.mouth());
        } else {
            double x = entity.getX() - entity.xo, z = entity.getZ() - entity.zo;
            model.piece(((CrawlerSegment) entity).index(), KingCrawler.SEGMENTS, time, Mth.clamp((float) Math.sqrt(x * x + z * z) * 5, 0, 1));
            model.caught(buffers);
        }
        pose.popPose();
        NeoForge.EVENT_BUS.post(new RenderLivingEvent.Post<>(entity, this, partialTick, pose, buffers, light));
    }
}
