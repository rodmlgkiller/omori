package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.slf4j.Logger;

import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

/**
 * BLACK SPACE's RED HANDS in 3D: OMORI's drawing of them (DW_OBJECTS_WSNB character 3) made solid, each pixel a column
 * as thick as the arm is wide there (its distance from the drawing's edge), so the arm and its fingers are round
 * rather than flat; lit from its sides (real normals). One unit is one pixel; the frame's bottom middle at the origin,
 * its front towards +z.
 */
public final class RedHandsModel {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/whitespace/dw_objects_wsnb.png");
    private static final int SHEET_W = 384, SHEET_H = 256, FRAME = 32;
    /** No thicker than this (pixels), however wide. */
    private static final int MAX_HALF = 5;

    /** Each frame's half thickness per pixel (0: none), by its top-left "u,v". */
    private static final Map<String, int[]> HALVES = new HashMap<>();
    private static NativeImage sheet;

    private RedHandsModel() {
    }

    public static ResourceLocation texture() {
        return SHEET;
    }

    /** Frame (column, row) of the sheet. */
    public static void draw(VertexConsumer c, PoseStack pose, int column, int row) {
        int u = column * FRAME, v = row * FRAME;
        int[] half = HALVES.computeIfAbsent(u + "," + v, key -> halves(u, v));
        Matrix4f m = pose.last().pose();
        for (int y = 0; y < FRAME; y++) {
            for (int x = 0; x < FRAME; x++) {
                int h = half[y * FRAME + x];
                if (h == 0) {
                    continue;
                }
                float px = x - FRAME / 2F, top = FRAME - y, bottom = top - 1;
                float tu0 = (u + x + 0.25F) / SHEET_W, tu1 = (u + x + 0.75F) / SHEET_W;
                float tv0 = (v + y + 0.25F) / SHEET_H, tv1 = (v + y + 0.75F) / SHEET_H;
                // Front and back.
                face(c, pose, m, px, bottom, h, px + 1, bottom, h, px + 1, top, h, px, top, h, tu0, tv0, tu1, tv1, 0, 0, 1);
                face(c, pose, m, px + 1, bottom, -h, px, bottom, -h, px, top, -h, px + 1, top, -h, tu0, tv0, tu1, tv1, 0, 0, -1);
                // Its sides, where the next pixel is thinner (or none).
                int left = x > 0 ? half[y * FRAME + x - 1] : 0, right = x < FRAME - 1 ? half[y * FRAME + x + 1] : 0;
                int above = y > 0 ? half[(y - 1) * FRAME + x] : 0, below = y < FRAME - 1 ? half[(y + 1) * FRAME + x] : 0;
                if (left < h) {
                    side(h, left, (z0, z1) -> face(c, pose, m, px, bottom, z0, px, bottom, z1, px, top, z1, px, top, z0,
                            tu0, tv0, tu1, tv1, -1, 0, 0));
                }
                if (right < h) {
                    side(h, right, (z0, z1) -> face(c, pose, m, px + 1, bottom, z1, px + 1, bottom, z0, px + 1, top, z0,
                            px + 1, top, z1, tu0, tv0, tu1, tv1, 1, 0, 0));
                }
                if (above < h) {
                    side(h, above, (z0, z1) -> face(c, pose, m, px, top, z1, px + 1, top, z1, px + 1, top, z0, px, top, z0,
                            tu0, tv0, tu1, tv1, 0, 1, 0));
                }
                if (below < h) {
                    side(h, below, (z0, z1) -> face(c, pose, m, px, bottom, z0, px + 1, bottom, z0, px + 1, bottom, z1,
                            px, bottom, z1, tu0, tv0, tu1, tv1, 0, -1, 0));
                }
            }
        }
    }

    @FunctionalInterface
    private interface Strip {
        void between(float z0, float z1);
    }

    /** The side's two strips, front and back: from the neighbour's thickness out to this pixel's. */
    private static void side(int h, int next, Strip strip) {
        strip.between(next, h);
        strip.between(-h, -next);
    }

    private static void face(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3, float u0, float v0, float u1, float v1,
                             float nx, float ny, float nz) {
        vertex(c, pose, m, x0, y0, z0, u0, v1, nx, ny, nz);
        vertex(c, pose, m, x1, y1, z1, u1, v1, nx, ny, nz);
        vertex(c, pose, m, x2, y2, z2, u1, v0, nx, ny, nz);
        vertex(c, pose, m, x3, y3, z3, u0, v0, nx, ny, nz);
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float z, float u, float v,
                               float nx, float ny, float nz) {
        c.addVertex(m, x, y, z).setColor(0xFFFFFFFF).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), nx, ny, nz);
    }

    /** How thick each pixel is: its distance (steps) to the drawing's edge, capped. */
    private static int[] halves(int u, int v) {
        int[] half = new int[FRAME * FRAME];
        NativeImage image = sheet();
        if (image == null) {
            return half;
        }
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int y = 0; y < FRAME; y++) {
            for (int x = 0; x < FRAME; x++) {
                boolean opaque = (image.getPixelRGBA(u + x, v + y) >>> 24) >= 128;
                half[y * FRAME + x] = opaque ? Integer.MAX_VALUE : 0;
            }
        }
        // Distance from the outside: the opaque pixels next to it are 1, theirs 2...
        for (int i = 0; i < half.length; i++) {
            if (half[i] != 0) {
                int x = i % FRAME, y = i / FRAME;
                boolean edge = x == 0 || y == 0 || x == FRAME - 1 || y == FRAME - 1
                        || half[i - 1] == 0 || half[i + 1] == 0 || half[i - FRAME] == 0 || half[i + FRAME] == 0;
                if (edge) {
                    half[i] = 1;
                    queue.add(i);
                }
            }
        }
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % FRAME, y = i / FRAME;
            int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
            for (int[] p : around) {
                if (p[0] < 0 || p[1] < 0 || p[0] >= FRAME || p[1] >= FRAME) continue;
                int j = p[1] * FRAME + p[0];
                if (half[j] == Integer.MAX_VALUE) {
                    half[j] = half[i] + 1;
                    queue.add(j);
                }
            }
        }
        for (int i = 0; i < half.length; i++) {
            half[i] = Math.min(half[i], MAX_HALF);
        }
        return half;
    }

    private static NativeImage sheet() {
        if (sheet == null) {
            try (InputStream in = Minecraft.getInstance().getResourceManager().open(SHEET)) {
                sheet = NativeImage.read(in);
            } catch (Exception e) {
                LOGGER.warn("Couldn't read {}", SHEET, e);
            }
        }
        return sheet;
    }
}
