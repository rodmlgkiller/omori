package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.headspace.ForestPortalBlockEntity;
import com.omori.omorimod.headspace.ForestStory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Random;

/**
 * The way out of the playground (headspace/ForestStory): a dirt block twice as big, as a tesseract turning (the
 * Wikipedia's "Rotating Tesseract": turning in the plane of x and w, seen in perspective from the fourth dimension),
 * floating over the ground, glitching a little; glitching into being when it comes.
 */
public class ForestPortalRenderer implements BlockEntityRenderer<ForestPortalBlockEntity> {

    /** How long (ticks) it takes to come, glitching. */
    public static final int APPEAR_TICKS = 60;
    /** Its size: the 4D cube's half side (blocks, before perspective); the eye's distance in w; how fast it turns. */
    private static final float HALF = 1, EYE = 3, TURN = 0.035F;
    /** Its 16 corners (each coordinate -1 or 1: bit i of the index, axis i). */
    private static final float[][] CORNERS = new float[16][4];
    /** Its 24 square faces: corners' indices round each. */
    private static final int[][] FACES = new int[24][];
    /** Its 32 edges. */
    private static final int[][] EDGES = new int[32][];

    static {
        for (int i = 0; i < 16; i++) {
            for (int a = 0; a < 4; a++) {
                CORNERS[i][a] = (i >> a & 1) == 0 ? -1 : 1;
            }
        }
        int f = 0;
        for (int a = 0; a < 4; a++) {
            for (int b = a + 1; b < 4; b++) {
                // The two other axes, fixed at each of their 4 corners.
                int[] others = new int[2];
                int o = 0;
                for (int c = 0; c < 4; c++) if (c != a && c != b) others[o++] = c;
                for (int fixed = 0; fixed < 4; fixed++) {
                    int base = (fixed & 1) << others[0] | (fixed >> 1 & 1) << others[1];
                    FACES[f++] = new int[]{base, base | 1 << a, base | 1 << a | 1 << b, base | 1 << b};
                }
            }
        }
        int e = 0;
        for (int i = 0; i < 16; i++) {
            for (int a = 0; a < 4; a++) {
                if ((i >> a & 1) == 0) EDGES[e++] = new int[]{i, i | 1 << a};
            }
        }
    }

    /** Seen this frame: drawn once everything else is (see-through, it shows what is behind it: ForestStoryClient). */
    private static final java.util.List<ForestPortalBlockEntity> SEEN = new java.util.ArrayList<>();

    @Override
    public void render(ForestPortalBlockEntity portal, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!SEEN.contains(portal)) {
            SEEN.add(portal);
        }
    }

    /** The ones seen this frame, drawn now (after the world: its edges first, then its faces over them). */
    static void drawSeen(PoseStack pose, Vec3 camera, float partialTick) {
        if (SEEN.isEmpty()) {
            return;
        }
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        // Their edges first, all of them, then their faces (blended over them).
        for (boolean edges : new boolean[]{true, false}) {
            for (ForestPortalBlockEntity portal : SEEN) {
                BlockPos pos = portal.getBlockPos();
                pose.pushPose();
                pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
                draw(portal, partialTick, pose, buffers, edges);
                pose.popPose();
            }
            buffers.endBatch(edges ? RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS) : RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        }
        SEEN.clear();
    }

    private static void draw(ForestPortalBlockEntity portal, float partialTick, PoseStack pose, MultiBufferSource buffers, boolean edges) {
        if (portal.getLevel() == null || portal.isRemoved()) {
            return;
        }
        float now = portal.getLevel().getGameTime() + partialTick;
        BlockPos pos = portal.getBlockPos();
        Vec3 middle = ForestStory.portal();
        long slot = (long) (now / 1.4F);
        Random r = new Random(slot * 0x9E3779B97F4A7C15L);
        // Coming: glitching in and out, jumping round, growing.
        float come = 1;
        float jitter = r.nextInt(9) == 0 ? 0.12F : 0;
        if (portal.appeared() >= 0 && now - portal.appeared() < APPEAR_TICKS) {
            come = Mth.clamp((now - portal.appeared()) / APPEAR_TICKS, 0, 1);
            if (r.nextFloat() > 0.3F + 0.7F * come) {
                return;
            }
            jitter = 0.6F * (1 - come);
        } else if (r.nextInt(40) == 0) {
            // (Now and then gone a moment.)
            return;
        }
        float size = come >= 1 ? 1 : (float) Math.sqrt(come) * (0.7F + 0.6F * r.nextFloat());
        float dx = (r.nextFloat() - 0.5F) * 2 * jitter, dy = (r.nextFloat() - 0.5F) * jitter, dz = (r.nextFloat() - 0.5F) * 2 * jitter;
        pose.pushPose();
        pose.translate(middle.x - pos.getX() + dx, middle.y - pos.getY() + Mth.sin(now * 0.05F) * 0.15F + dy, middle.z - pos.getZ() + dz);
        pose.mulPose(Axis.YP.rotation(now * 0.008F));
        pose.mulPose(Axis.XP.rotation(0.35F));
        pose.scale(size, size, size);
        Vector3f[] at = project(now * TURN);
        TextureAtlasSprite dirt = Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(Blocks.DIRT.defaultBlockState());
        Matrix4f m = pose.last().pose();
        if (edges) {
            // Its edges solid dirt, darker (first: seen through its faces).
            VertexConsumer solid = buffers.getBuffer(RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS));
            float u = (dirt.getU0() + dirt.getU1()) / 2, v = (dirt.getV0() + dirt.getV1()) / 2;
            for (int[] e : EDGES) {
                beam(solid, pose, m, at[e[0]], at[e[1]], u, v);
            }
            pose.popPose();
            return;
        }
        // Its faces see-through (the cubes inside it seen).
        VertexConsumer c = buffers.getBuffer(RenderType.entityTranslucent(TextureAtlas.LOCATION_BLOCKS));
        faces(c, pose, m, at, dirt, 0xFFFFFF, 55);
        // A ghost of it beside it, red or cyan, now and then.
        if (r.nextInt(6) == 0 || come < 1 && r.nextInt(2) == 0) {
            pose.pushPose();
            pose.translate((r.nextFloat() - 0.5F) * 0.3F, 0, (r.nextFloat() - 0.5F) * 0.3F);
            faces(c, pose, pose.last().pose(), at, dirt, r.nextBoolean() ? 0xFF2B4E : 0x2BF6FF, 35);
            pose.popPose();
        }
        pose.popPose();
    }

    /** An edge: a thin bar from a to b (two crossed strips), dirt's brown, dark. */
    private static void beam(VertexConsumer c, PoseStack pose, Matrix4f m, Vector3f a, Vector3f b, float u, float v) {
        Vector3f d = new Vector3f(b).sub(a);
        if (d.lengthSquared() < 1e-6F) {
            return;
        }
        d.normalize();
        Vector3f side = new Vector3f(d).cross(Math.abs(d.y) < 0.9F ? new Vector3f(0, 1, 0) : new Vector3f(1, 0, 0)).normalize().mul(EDGE);
        Vector3f other = new Vector3f(d).cross(side).normalize().mul(EDGE);
        for (Vector3f s : new Vector3f[]{side, other}) {
            Vector3f[] q = {new Vector3f(a).add(s), new Vector3f(a).sub(s), new Vector3f(b).sub(s), new Vector3f(b).add(s)};
            for (Vector3f p : q) {
                c.addVertex(m, p.x, p.y, p.z).setColor(0x9A, 0x6E, 0x48, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
            }
        }
    }

    /** Its edges' half thickness (blocks). */
    private static final float EDGE = 0.045F;

    /** Its corners turned {@code angle} in the x-w plane, seen from w = EYE: their places (blocks). */
    static Vector3f[] project(float angle) {
        float cos = Mth.cos(angle), sin = Mth.sin(angle);
        Vector3f[] out = new Vector3f[16];
        for (int i = 0; i < 16; i++) {
            float[] p = CORNERS[i];
            float x = p[0] * cos - p[3] * sin, w = p[0] * sin + p[3] * cos;
            float k = HALF * (EYE - 1) / (EYE - w);
            out[i] = new Vector3f(x * k, p[1] * k, p[2] * k);
        }
        return out;
    }

    private static void faces(VertexConsumer c, PoseStack pose, Matrix4f m, Vector3f[] at, TextureAtlasSprite dirt, int tint, int alpha) {
        float[][] uv = {{dirt.getU0(), dirt.getV0()}, {dirt.getU1(), dirt.getV0()}, {dirt.getU1(), dirt.getV1()}, {dirt.getU0(), dirt.getV1()}};
        for (int[] face : FACES) {
            Vector3f a = at[face[0]], b = at[face[1]], d = at[face[3]];
            Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(d).sub(a));
            float len = n.length();
            // (Lit from above and the front, like the forest's things.)
            float shade = len < 1e-5F ? 0.8F : 0.62F + 0.38F * Math.abs(n.y / len) * 0.8F + 0.2F * Math.abs(n.z / len);
            int red = (int) ((tint >> 16 & 255) * Math.min(1, shade)), green = (int) ((tint >> 8 & 255) * Math.min(1, shade)),
                    blue = (int) ((tint & 255) * Math.min(1, shade));
            for (int i = 0; i < 4; i++) {
                Vector3f p = at[face[i]];
                c.addVertex(m, p.x, p.y, p.z).setColor(red, green, blue, alpha).setUv(uv[i][0], uv[i][1]).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
            }
        }
    }

    @Override
    public boolean shouldRenderOffScreen(ForestPortalBlockEntity portal) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    @Override
    public AABB getRenderBoundingBox(ForestPortalBlockEntity portal) {
        return new AABB(ForestStory.portal(), ForestStory.portal()).inflate(3);
    }
}
