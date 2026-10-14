package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.headspace.ForestSegments;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import com.omori.omorimod.item.LostDataItem;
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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Where the Vast Forest goes on into a part that isn't there yet (headspace/ForestSegments): glitches along the edge,
 * a curtain of them (textures/headspace/glitch_trace.png, tools/GlitchTrace) on each tile's side, two deep, flickering
 * through their frames, specks coming off them near whoever is there.
 */
@EventBusSubscriber(modid = OmoriMod.MOD_ID, value = Dist.CLIENT)
public final class ForestGlitchTraces {

    private static final ResourceLocation TEXTURE = OmoriSprites.rl("textures/headspace/glitch_trace.png");
    private static final int FRAMES = 16;
    /** How high the curtain is (blocks), how far round the camera it is drawn, how near specks come off it. */
    private static final float HIGH = 4;
    private static final double DRAWN = 112, SPECKS = 24;

    /** An edge: a tile's side (2 blocks along x or z), the ground's height, which way the missing part is. */
    record Edge(double x0, double z0, double x1, double z1, double y, double outX, double outZ) {
    }

    private static List<Edge> edges = List.of();
    private static Set<ForestSegments.Segment> edgesFor;

    private ForestGlitchTraces() {
    }

    /** The edges between the forest that is there and what isn't yet (worked out again when that changes). */
    public static List<Edge> edges() {
        Set<ForestSegments.Segment> open = ForestSegments.clientUnlocked();
        if (open != edgesFor) {
            edgesFor = open;
            List<Edge> list = new ArrayList<>();
            int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int id : Headspace.MAPS) {
                if (Headspace.levelOf(id) != Headspace.LEVEL || !ForestSegments.clientOpen(id)) continue;
                HsMap map = Headspace.map(id);
                HsWorld.Placement at = HsWorld.placement(id);
                for (int ty = 0; ty < map.height; ty++) {
                    for (int tx = 0; tx < map.width; tx++) {
                        if (!HsWorld.owns(id, tx, ty)) continue;
                        for (int[] d : dirs) {
                            int owner = HsWorld.owner(id, tx + d[0], ty + d[1]);
                            if (owner < 0 || owner == id || ForestSegments.clientOpen(owner)) continue;
                            double x = at.blockX(tx), z = at.blockZ(ty), y = at.y() + 1 + 2 * map.level(tx, ty);
                            list.add(d[0] != 0
                                    ? new Edge(x + (d[0] > 0 ? 2 : 0), z, x + (d[0] > 0 ? 2 : 0), z + 2, y, d[0], 0)
                                    : new Edge(x, z + (d[1] > 0 ? 2 : 0), x + 2, z + (d[1] > 0 ? 2 : 0), y, 0, d[1]));
                        }
                    }
                }
            }
            edges = list;
        }
        return edges;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null
                || mc.level.dimension() != Headspace.LEVEL) {
            return;
        }
        List<Edge> list = edges();
        if (list.isEmpty()) {
            return;
        }
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TEXTURE));
        Matrix4f m = pose.last().pose();
        long now = net.minecraft.Util.getMillis();
        for (int i = 0; i < list.size(); i++) {
            Edge e = list.get(i);
            double mx = (e.x0 + e.x1) / 2 - camera.x, mz = (e.z0 + e.z1) / 2 - camera.z;
            if (mx * mx + mz * mz > DRAWN * DRAWN) continue;
            // Two curtains, the second a little into what is missing, each at its own frame (some frames skipped).
            for (int layer = 0; layer < 2; layer++) {
                long seed = (long) (e.x0 * 31 + e.z0 * 17) + layer * 7919L;
                long tick = now / (layer == 0 ? 70 : 110) + seed;
                if (Math.floorMod(tick * 2654435761L, 9) == 0) continue;
                int frame = (int) Math.floorMod(tick, FRAMES);
                float v0 = frame / (float) FRAMES, v1 = (frame + 1) / (float) FRAMES;
                double off = 0.02 + layer * 0.35;
                float x0 = (float) (e.x0 + e.outX * off), x1 = (float) (e.x1 + e.outX * off);
                float z0 = (float) (e.z0 + e.outZ * off), z1 = (float) (e.z1 + e.outZ * off);
                float y0 = (float) e.y - 0.02F, y1 = (float) e.y + HIGH * (layer == 0 ? 1 : 0.8F);
                int alpha = layer == 0 ? 255 : 170;
                quad(c, pose, m, x0, z0, x1, z1, y0, y1, v0, v1, alpha);
                quad(c, pose, m, x1, z1, x0, z0, y0, y1, v0, v1, alpha);
            }
        }
        buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
        pose.popPose();
    }

    private static void quad(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y0, float y1,
                             float v0, float v1, int alpha) {
        int color = alpha << 24 | 0xFFFFFF;
        c.addVertex(m, x0, y1, z0).setColor(color).setUv(0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x0, y0, z0).setColor(color).setUv(0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y0, z1).setColor(color).setUv(1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y1, z1).setColor(color).setUv(1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused() || mc.level.dimension() != Headspace.LEVEL) {
            return;
        }
        Vec3 p = mc.player.position();
        for (Edge e : edges()) {
            double mx = (e.x0 + e.x1) / 2 - p.x, mz = (e.z0 + e.z1) / 2 - p.z;
            if (mx * mx + mz * mz > SPECKS * SPECKS || mc.level.random.nextFloat() > 0.06F) continue;
            float t = mc.level.random.nextFloat();
            LostDataItem.specks(mc.level, new Vec3(e.x0 + (e.x1 - e.x0) * t, e.y + mc.level.random.nextFloat() * 2.5, e.z0 + (e.z1 - e.z0) * t), 0.15, 1);
        }
    }
}
