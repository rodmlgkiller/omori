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
import net.minecraft.util.Mth;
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
    public record Edge(int id, double x0, double z0, double x1, double z1, double y, double outX, double outZ) {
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
            edges = compute(open);
            near = spread(edges);
        }
        return edges;
    }

    /** The edges there would be with those segments there. */
    public static List<Edge> compute(Set<ForestSegments.Segment> open) {
        List<Edge> list = new ArrayList<>();
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int id : Headspace.MAPS) {
            if (Headspace.levelOf(id) != Headspace.LEVEL || !there(open, id)) continue;
            HsMap map = Headspace.map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            for (int ty = 0; ty < map.height; ty++) {
                for (int tx = 0; tx < map.width; tx++) {
                    if (!HsWorld.owns(id, tx, ty)) continue;
                    for (int[] d : dirs) {
                        int owner = HsWorld.owner(id, tx + d[0], ty + d[1]);
                        if (owner < 0 || owner == id || there(open, owner)) continue;
                        double x = at.blockX(tx), z = at.blockZ(ty), y = at.y() + 1 + 2 * map.level(tx, ty);
                        list.add(d[0] != 0
                                ? new Edge(id, x + (d[0] > 0 ? 2 : 0), z, x + (d[0] > 0 ? 2 : 0), z + 2, y, d[0], 0)
                                : new Edge(id, x, z + (d[1] > 0 ? 2 : 0), x + 2, z + (d[1] > 0 ? 2 : 0), y, 0, d[1]));
                    }
                }
            }
            lostWays(id, map, at, list);
        }
        return list;
    }

    /**
     * The LOST FOREST's ways out where its maps end (its puzzle's, its end's, and the way in from PYREFLY FOREST and back): each
     * goes on into a place that lies elsewhere, nothing beyond it but the void, so they are curtains of the same.
     */
    private static void lostWays(int id, HsMap map, HsWorld.Placement at, List<Edge> list) {
        for (HsMap.Transfer t : map.transfers) {
            if (!(HsWorld.inPuzzle(id) || id == 163 || id == 161 && t.map() == 160 || id == 160 && t.map() == 161) || !Headspace.known(t.map()) || HsWorld.seam(id, t.map())) {
                continue;
            }
            double y = at.y() + 1;
            if (t.x0() == 0 && t.x1() == 0 || t.x0() == map.width - 1 && t.x1() == map.width - 1) {
                boolean west = t.x0() == 0;
                double x = at.blockX(west ? 0 : map.width);
                for (int ty = Math.max(0, t.y0()); ty <= Math.min(map.height - 1, t.y1()); ty++) {
                    list.add(new Edge(id, x, at.blockZ(ty), x, at.blockZ(ty) + 2, y, west ? -1 : 1, 0));
                }
            } else if (t.y0() == 0 && t.y1() == 0 || t.y0() == map.height - 1 && t.y1() == map.height - 1) {
                boolean north = t.y0() == 0;
                double z = at.blockZ(north ? 0 : map.height);
                for (int tx = Math.max(0, t.x0()); tx <= Math.min(map.width - 1, t.x1()); tx++) {
                    list.add(new Edge(id, at.blockX(tx), z, at.blockX(tx) + 2, z, y, 0, north ? -1 : 1));
                }
            }
        }
    }

    private static boolean there(Set<ForestSegments.Segment> open, int map) {
        ForestSegments.Segment s = ForestSegments.of(map);
        return s == null || open.contains(s);
    }

    /**
     * A segment coming back (ForestStoryClient): the edges it had with the forest that was there, still glitching
     * while it does, fewer and fewer ({@code fading}: 0 all, 1 none).
     */
    public static List<Edge> fadingEdges = List.of();
    public static float fading = 1;

    // ---------------------------------------------------------------- spreading (once "Mari?" has appeared)

    /** How far (blocks) the glitches spread into the forest that is there. */
    private static final double SPREAD = 10;
    /** How glitched each block round the edges is (0 to 1; its x, z packed). */
    private static java.util.Map<Long, Float> near = java.util.Map.of();

    private static java.util.Map<Long, Float> spread(List<Edge> list) {
        java.util.Map<Long, Float> out = new java.util.HashMap<>();
        int reach = (int) Math.ceil(SPREAD);
        for (Edge e : list) {
            for (int x = (int) Math.floor(Math.min(e.x0, e.x1)) - reach; x <= Math.max(e.x0, e.x1) + reach; x++) {
                for (int z = (int) Math.floor(Math.min(e.z0, e.z1)) - reach; z <= Math.max(e.z0, e.z1) + reach; z++) {
                    // (The block's middle from the edge, on the side that is there.)
                    double cx = x + 0.5, cz = z + 0.5;
                    if ((cx - e.x0) * e.outX + (cz - e.z0) * e.outZ > 0) continue;
                    double px = Mth.clamp(cx, Math.min(e.x0, e.x1), Math.max(e.x0, e.x1)), pz = Mth.clamp(cz, Math.min(e.z0, e.z1), Math.max(e.z0, e.z1));
                    double d = Math.hypot(cx - px, cz - pz);
                    if (d >= SPREAD) continue;
                    float w = (float) (1 - d / SPREAD);
                    out.merge(net.minecraft.world.level.ChunkPos.asLong(x, z), w, Math::max);
                }
            }
        }
        return out;
    }

    /**
     * How glitched what stands at (x, z) of the Vast Forest is (0 to 1): near where it goes on into what isn't there,
     * or near a glitch focus (GlitchFoci), once "Mari?" has appeared (its pictures jump, flicker, ghost red and cyan:
     * HeadspaceAnchorRenderer).
     */
    public static float near(double x, double z) {
        if (!ForestStoryClient.mariAppeared()) {
            return 0;
        }
        edges();
        Float w = near.get(net.minecraft.world.level.ChunkPos.asLong(Mth.floor(x), Mth.floor(z)));
        return Math.max(w == null ? 0 : w, GlitchFoci.weight(x, z));
    }

    /** A number from 0 to 1 for that seed (the same each time). */
    static float roll(long seed) {
        long h = seed * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    /** Where the edges glitch the ground beside them: torn patches of it, shifted, some red or cyan. */
    private static void tears(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, List<Edge> list, long now) {
        if (!ForestStoryClient.mariAppeared()) {
            return;
        }
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < list.size(); i++) {
            Edge e = list.get(i);
            double mx = (e.x0 + e.x1) / 2 - camera.x, mz = (e.z0 + e.z1) / 2 - camera.z;
            if (mx * mx + mz * mz > TEARS * TEARS) continue;
            HsMap map = Headspace.map(e.id);
            HsWorld.Placement at = HsWorld.placement(e.id);
            float tw = map.width * 32F, th = map.height * 32F;
            VertexConsumer c = buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID,
                    "textures/headspace/" + e.id + ".png")));
            long base = (long) (e.x0 * 73856093) ^ (long) (e.z0 * 19349663) ^ (long) (e.y * 83492791);
            for (int k = 0; k < 4; k++) {
                long seed = base * 31 + k * 7919L + now / (60 + k * 25);
                if (roll(seed) > 0.55F) continue;
                // Along the edge, a little into the forest that is there (the edge's own tile).
                float along = roll(seed + 1) * 2, into = roll(seed + 2) * 1.6F;
                float w = 0.25F + roll(seed + 3) * 1.3F, h = 0.12F + roll(seed + 4) * 0.5F;
                float shift = (roll(seed + 5) - 0.5F) * 20;
                boolean alongX = e.outX == 0;
                double ax = alongX ? Math.min(e.x0, e.x1) + along : e.x0 - e.outX * into;
                double az = alongX ? e.z0 - e.outZ * into : Math.min(e.z0, e.z1) + along;
                float x0 = (float) ax, z0 = (float) az, x1 = x0 + (alongX ? w : h), z1 = z0 + (alongX ? h : w);
                float y = (float) e.y + 0.015F + k * 0.002F;
                // The ground's picture there, torn sideways.
                float u0 = (float) ((x0 - at.blockX(0)) * 16 + (alongX ? shift : 0)) / tw, u1 = u0 + (x1 - x0) * 16 / tw;
                float v0 = (float) ((z0 - at.blockZ(0)) * 16 + (alongX ? 0 : shift)) / th, v1 = v0 + (z1 - z0) * 16 / th;
                float tint = roll(seed + 6);
                int color = tint < 0.2F ? 0xFFFF6A80 : tint < 0.4F ? 0xFF6AF8FF : tint < 0.5F ? 0xFF404040 : 0xFFFFFFFF;
                flat(c, pose, m, x0, z0, x1, z1, y, u0, v0, u1, v1, color);
            }
        }
    }

    /** How far from the camera (blocks) the ground is torn. */
    private static final double TEARS = 48;

    private static void flat(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float z0, float x1, float z1, float y,
                             float u0, float v0, float u1, float v1, int color) {
        c.addVertex(m, x0, y, z0).setColor(color).setUv(u0, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x0, y, z1).setColor(color).setUv(u0, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y, z1).setColor(color).setUv(u1, v1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        c.addVertex(m, x1, y, z0).setColor(color).setUv(u1, v0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level == null
                || mc.level.dimension() != Headspace.LEVEL) {
            return;
        }
        List<Edge> list = edges();
        // (A segment coming back: its old edges too, going.)
        List<Edge> going = fading < 1 ? fadingEdges : List.of();
        if (list.isEmpty() && going.isEmpty()) {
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
        for (int i = 0; i < list.size() + going.size(); i++) {
            boolean old = i >= list.size();
            Edge e = old ? going.get(i - list.size()) : list.get(i);
            double mx = (e.x0 + e.x1) / 2 - camera.x, mz = (e.z0 + e.z1) / 2 - camera.z;
            if (mx * mx + mz * mz > DRAWN * DRAWN) continue;
            if (old && roll((long) (e.x0 * 31 + e.z0 * 17) + now / 50) < fading) continue;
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
                float y0 = (float) e.y - 0.02F, y1 = (float) e.y + HIGH * (layer == 0 ? 1 : 0.8F) * (old ? 1 - 0.6F * fading : 1);
                int alpha = layer == 0 ? 255 : 170;
                quad(c, pose, m, x0, z0, x1, z1, y0, y1, v0, v1, alpha);
                quad(c, pose, m, x1, z1, x0, z0, y0, y1, v0, v1, alpha);
            }
        }
        buffers.endBatch(RenderType.entityTranslucent(TEXTURE));
        tears(pose, buffers, camera, list, now);
        buffers.endBatch();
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
