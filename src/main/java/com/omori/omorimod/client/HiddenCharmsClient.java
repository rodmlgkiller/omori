package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.charm.CharmUtil;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.BasilStage;
import com.omori.omorimod.headspace.HiddenCharms;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The CHARMS hidden in the forest (headspace/HiddenCharms): where each is, while this player hasn't got it, a faint sparkle,
 * small and coming and going (an important thing's sparkle, OMORI's DW_IMPORTANTOBJ 7, but hardly there).
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class HiddenCharmsClient {

    private static final ResourceLocation SPARKLE = OmoriSprites.rl("textures/headspace/sparkle.png");

    private HiddenCharmsClient() {
    }

    /** For tests: whether that one's sparkle shows for this player. */
    public static boolean shownForTests(HiddenCharms.Spot spot) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && ForestSegments.clientOpen(spot.map()) && !CharmUtil.get(mc.player).has(spot.charm());
    }

    /** For tests: whether the BOOK's sparkle shows for this player (the bookshelf there, the BOOK not had). */
    public static boolean bookShownForTests() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && HiddenCharms.shelfAt(BasilStage.seen()) && !CharmUtil.get(mc.player).has(HiddenCharms.BOOK);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || mc.player == null
                || mc.level.dimension() != Headspace.LEVEL) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        long millis = net.minecraft.Util.getMillis();
        for (HiddenCharms.Spot spot : HiddenCharms.SPOTS) {
            Vec3 at = HiddenCharms.at(spot);
            if (shownForTests(spot) && at.distanceToSqr(camera) <= 48 * 48) {
                sparkle(pose, buffers, camera, at, millis);
            }
        }
        Vec3 book = HiddenCharms.bookAt();
        if (bookShownForTests() && book.distanceToSqr(camera) <= 48 * 48) {
            sparkle(pose, buffers, camera, book, millis);
        }
    }

    private static void sparkle(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 at, long millis) {
        // (Coming and going: brightest a moment every 2.4 s.)
        float glow = 0.35F + 0.45F * (float) Math.pow(Math.max(0, Math.sin(millis / 2400.0 * Math.PI * 2)), 3);
        int frame = new int[]{0, 1, 2, 1}[(int) (millis / 180 % 4)];
        pose.pushPose();
        pose.translate(at.x - camera.x, at.y - camera.y, at.z - camera.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(camera.x - at.x, camera.z - at.z)));
        pose.scale(0.55F, 0.55F, 0.55F);
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(SPARKLE));
        Matrix4f m = pose.last().pose();
        int colour = (int) (glow * 255) << 24 | 0xFFFFFF;
        float u0 = frame / 3F, u1 = (frame + 1) / 3F;
        vertex(c, pose, m, -1, 2.3F, u0, 0, colour);
        vertex(c, pose, m, -1, 0.3F, u0, 1, colour);
        vertex(c, pose, m, 1, 0.3F, u1, 1, colour);
        vertex(c, pose, m, 1, 2.3F, u1, 0, colour);
        pose.popPose();
        buffers.endBatch(RenderType.entityTranslucent(SPARKLE));
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float u, float v, int colour) {
        c.addVertex(m, x, y, 0).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose.last(), 0, 1, 0);
    }
}
