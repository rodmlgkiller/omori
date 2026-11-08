package com.omori.omorimod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.deepwell.DeepWellSites;
import com.omori.omorimod.deepwell.DeepWellTerrain;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The holes the KEYS leave, down in the DEEP WELL (deepwell/DeepWellSites: rare, mostly in the trenches): the biggest of
 * OMORI's (BS_Objects') lying on the floor over three blocks by three, and black smoke going up out of each all the way to
 * the sea's top (textures/deepwell/smoke.png, tools/deepwell/DeepWellFx), drawn as far as this client has the world loaded
 * round it: through the sea's fog (none on it), to be seen from afar.
 */
final class DeepWellHoles {

    static final ResourceLocation SMOKE = OmoriSprites.rl("textures/deepwell/smoke.png");
    /** How wide a hole is drawn (blocks), how wide its smoke is at its foot and at the top. */
    private static final float HOLE = 3, FOOT = 3.2F, SPREAD = 10;
    /** Its smoke drawn in pieces this tall (blocks), its picture this many blocks a repeat. */
    private static final float PIECE = 6, REPEAT = 26;

    /** Each square's hole (its middle's x, z), or none (an empty array), as worked out once. */
    private static final Map<Long, int[]> HOLES = new HashMap<>();
    private static final int[] NONE = new int[0];
    private static int drawnForTests;

    private DeepWellHoles() {
    }

    /** For tests: how many holes' smoke was drawn last frame. */
    static int drawnForTests() {
        return drawnForTests;
    }

    private static int[] hole(int ci, int cj) {
        return HOLES.computeIfAbsent(((long) ci << 32) ^ (cj & 0xFFFFFFFFL), k -> {
            int[] at = DeepWellSites.hole(ci, cj);
            return at == null ? NONE : at;
        });
    }

    /** The holes round the camera (as far as the world is loaded), their smoke. */
    static void draw(Matrix4f pose, MultiBufferSource.BufferSource buffers, Vec3 cam, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        int range = mc.options.getEffectiveRenderDistance() * 16, cell = DeepWellSites.HOLE_CELL;
        List<int[]> holes = new ArrayList<>();
        for (int ci = Math.floorDiv(Mth.floor(cam.x) - range, cell); ci <= Math.floorDiv(Mth.floor(cam.x) + range, cell); ci++) {
            for (int cj = Math.floorDiv(Mth.floor(cam.z) - range, cell); cj <= Math.floorDiv(Mth.floor(cam.z) + range, cell); cj++) {
                int[] at = hole(ci, cj);
                if (at.length > 0 && (at[0] - cam.x) * (at[0] - cam.x) + (at[1] - cam.z) * (at[1] - cam.z) <= (double) range * range) {
                    holes.add(at);
                }
            }
        }
        drawnForTests = holes.size();
        if (holes.isEmpty()) {
            return;
        }
        // The holes themselves, lying on the floor (their rays' see-through edges as drawn).
        DeepWellDecor.Sprite hole = DeepWellDecor.sprite("key_hole");
        if (hole != null) {
            RenderType see = RenderType.entityTranslucent(DeepWellDecor.ATLAS);
            VertexConsumer out = buffers.getBuffer(see);
            float[] f = hole.frames()[0];
            for (int[] at : holes) {
                float x = (float) (at[0] + 0.5 - cam.x), y = (float) (DeepWellTerrain.top(at[0], at[1]) + 1.02 - cam.y), z = (float) (at[1] + 0.5 - cam.z);
                float r = HOLE / 2;
                vertex(out, pose, x - r, y, z - r, f[0], f[1], 255);
                vertex(out, pose, x - r, y, z + r, f[0], f[3], 255);
                vertex(out, pose, x + r, y, z + r, f[2], f[3], 255);
                vertex(out, pose, x + r, y, z - r, f[2], f[1], 255);
            }
            buffers.endBatch(see);
        }
        // Their smoke, up to the sea's top, turned to the camera (round its upright), rising; no fog on it.
        float time = (mc.level.getGameTime() % 24000L + partial) / 20F;
        RenderType smoke = RenderType.entityTranslucent(SMOKE);
        VertexConsumer out = buffers.getBuffer(smoke);
        for (int[] at : holes) {
            double foot = DeepWellTerrain.top(at[0], at[1]) + 1, cx = at[0] + 0.5 - cam.x, cz = at[1] + 0.5 - cam.z;
            double far = Math.sqrt(cx * cx + cz * cz);
            float ax = far < 1e-3 ? 1 : (float) (-cz / far), az = far < 1e-3 ? 0 : (float) (cx / far);
            // (Fainter far off, never gone.)
            float fade = 1 - 0.35F * (float) Math.min(1, far / range);
            for (int layer = 0; layer < 2; layer++) {
                float speed = layer == 0 ? 0.35F : 0.55F, lean = layer == 0 ? 0 : 0.6F;
                for (double y0 = foot; y0 < DeepWellTerrain.SURFACE; y0 += PIECE) {
                    double y1 = Math.min(DeepWellTerrain.SURFACE, y0 + PIECE);
                    float t0 = (float) ((y0 - foot) / (DeepWellTerrain.SURFACE - foot)), t1 = (float) ((y1 - foot) / (DeepWellTerrain.SURFACE - foot));
                    float w0 = FOOT + (SPREAD - FOOT) * t0, w1 = FOOT + (SPREAD - FOOT) * t1;
                    float s0 = Mth.sin(time * 0.3F + (float) y0 * 0.05F + layer) * 1.4F * t0 + lean, s1 = Mth.sin(time * 0.3F + (float) y1 * 0.05F + layer) * 1.4F * t1 + lean;
                    // (Fading out near the top; a little less at its very foot, as it comes out.)
                    int a0 = (int) (255 * fade * alpha(t0) * (layer == 0 ? 1 : 0.6F)), a1 = (int) (255 * fade * alpha(t1) * (layer == 0 ? 1 : 0.6F));
                    float v0 = (float) (y0 / REPEAT) - time * speed, v1 = (float) (y1 / REPEAT) - time * speed;
                    float yy0 = (float) (y0 - cam.y), yy1 = (float) (y1 - cam.y);
                    float bx0 = (float) cx + ax * s0, bz0 = (float) cz + az * s0, bx1 = (float) cx + ax * s1, bz1 = (float) cz + az * s1;
                    vertex(out, pose, bx1 - ax * w1 / 2, yy1, bz1 - az * w1 / 2, 0, v1, a1);
                    vertex(out, pose, bx0 - ax * w0 / 2, yy0, bz0 - az * w0 / 2, 0, v0, a0);
                    vertex(out, pose, bx0 + ax * w0 / 2, yy0, bz0 + az * w0 / 2, 1, v0, a0);
                    vertex(out, pose, bx1 + ax * w1 / 2, yy1, bz1 + az * w1 / 2, 1, v1, a1);
                }
            }
        }
        float fogStart = RenderSystem.getShaderFogStart(), fogEnd = RenderSystem.getShaderFogEnd();
        RenderSystem.setShaderFogStart(Float.MAX_VALUE);
        RenderSystem.setShaderFogEnd(Float.MAX_VALUE);
        buffers.endBatch(smoke);
        RenderSystem.setShaderFogStart(fogStart);
        RenderSystem.setShaderFogEnd(fogEnd);
    }

    private static float alpha(float t) {
        return t < 0.04F ? 0.6F + 10 * t : t > 0.8F ? Math.max(0, (1 - t) / 0.2F) : 1;
    }

    private static void vertex(VertexConsumer out, Matrix4f pose, float x, float y, float z, float u, float v, int alpha) {
        out.addVertex(pose, x, y, z).setColor(255, 255, 255, Mth.clamp(alpha, 0, 255)).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
    }

    /** The world left: nothing kept. */
    static void forget() {
        HOLES.clear();
    }
}
