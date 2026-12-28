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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pictures cut out with a little thickness, as the Vast Forest's trees and WHITE SPACE's things are (both faces, and
 * the edge of every pixel in its colour): any frame of any texture, its pixels read once from its file. One unit is one
 * pixel; the frame's bottom middle at the origin, its front towards +z, all lit alike (no shading).
 */
public final class CutOutSprites {

    private static final Logger LOGGER = LogUtils.getLogger();

    private record Mask(int width, int height, boolean[] opaque) {
        boolean at(int x, int y) {
            return x >= 0 && y >= 0 && x < width && y < height && opaque[y * width + x];
        }
    }

    private static final Map<ResourceLocation, Mask> MASKS = new HashMap<>();
    /** The outward pixel edges of each frame: x, y, side (0 left, 1 right, 2 top, 3 bottom). */
    private static final Map<String, int[]> EDGES = new HashMap<>();

    private CutOutSprites() {
    }

    /** The w x h frame at (u, v) of a texture tw x th, depth pixels thick, its colour multiplied by color (ARGB). */
    public static void draw(VertexConsumer consumer, PoseStack pose, ResourceLocation texture, int tw, int th, int u, int v,
                            int w, int h, float depth, int color) {
        Matrix4f m = pose.last().pose();
        float front = depth / 2, back = -front, x0 = -w / 2F;
        quad(consumer, pose, m, x0, 0, front, x0 + w, h, front, u / (float) tw, (v + h) / (float) th, (u + w) / (float) tw, v / (float) th, color);
        quad(consumer, pose, m, x0, 0, back, x0 + w, h, back, u / (float) tw, (v + h) / (float) th, (u + w) / (float) tw, v / (float) th, color);
        int[] edges = edges(texture, u, v, w, h);
        for (int e = 0; e < edges.length; e += 3) {
            int x = edges[e], y = edges[e + 1], side = edges[e + 2];
            float u0 = (u + x + 0.25F) / tw, u1 = (u + x + 0.75F) / tw, v0 = (v + y + 0.25F) / th, v1 = (v + y + 0.75F) / th;
            float top = h - y, bottom = h - y - 1, px = x0 + x;
            switch (side) {
                case 0 -> upright(consumer, pose, m, px, bottom, top, back, front, u0, v0, u1, v1, color);
                case 1 -> upright(consumer, pose, m, px + 1, bottom, top, back, front, u0, v0, u1, v1, color);
                case 2 -> flat(consumer, pose, m, px, px + 1, top, back, front, u0, v0, u1, v1, color);
                default -> flat(consumer, pose, m, px, px + 1, bottom, back, front, u0, v0, u1, v1, color);
            }
        }
    }

    private static int[] edges(ResourceLocation texture, int u, int v, int w, int h) {
        return EDGES.computeIfAbsent(texture + "@" + u + "," + v + "," + w + "x" + h, key -> {
            Mask mask = MASKS.computeIfAbsent(texture, CutOutSprites::read);
            List<Integer> list = new ArrayList<>();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (!mask.at(u + x, v + y)) {
                        continue;
                    }
                    int[][] around = {{x - 1, y}, {x + 1, y}, {x, y - 1}, {x, y + 1}};
                    for (int side = 0; side < 4; side++) {
                        int nx = around[side][0], ny = around[side][1];
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h || !mask.at(u + nx, v + ny)) {
                            list.add(x);
                            list.add(y);
                            list.add(side);
                        }
                    }
                }
            }
            return list.stream().mapToInt(Integer::intValue).toArray();
        });
    }

    /** Whether that pixel of a texture is there (half opaque or more). */
    public static boolean opaque(ResourceLocation texture, int x, int y) {
        return MASKS.computeIfAbsent(texture, CutOutSprites::read).at(x, y);
    }

    private static Mask read(ResourceLocation texture) {

        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(in)) {
            boolean[] opaque = new boolean[image.getWidth() * image.getHeight()];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    opaque[y * image.getWidth() + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128;
                }
            }
            return new Mask(image.getWidth(), image.getHeight(), opaque);
        } catch (Exception e) {
            LOGGER.warn("Couldn't read {} for its edges", texture, e);
            return new Mask(0, 0, new boolean[0]);
        }
    }

    /** A face in an x-y plane at z. */
    private static void quad(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float y0, float z, float x1, float y1, float z1,
                             float u0, float v0, float u1, float v1, int color) {
        vertex(c, pose, m, x0, y1, z, u0, v1, color);
        vertex(c, pose, m, x0, y0, z, u0, v0, color);
        vertex(c, pose, m, x1, y0, z, u1, v0, color);
        vertex(c, pose, m, x1, y1, z, u1, v1, color);
    }

    /** A pixel's left or right edge at x, from z0 to z1. */
    private static void upright(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y0, float y1, float z0, float z1,
                                float u0, float v0, float u1, float v1, int color) {
        vertex(c, pose, m, x, y1, z0, u0, v0, color);
        vertex(c, pose, m, x, y0, z0, u0, v1, color);
        vertex(c, pose, m, x, y0, z1, u1, v1, color);
        vertex(c, pose, m, x, y1, z1, u1, v0, color);
    }

    /** A pixel's top or bottom edge at y, from z0 to z1. */
    private static void flat(VertexConsumer c, PoseStack pose, Matrix4f m, float x0, float x1, float y, float z0, float z1,
                             float u0, float v0, float u1, float v1, int color) {
        vertex(c, pose, m, x0, y, z0, u0, v0, color);
        vertex(c, pose, m, x0, y, z1, u0, v1, color);
        vertex(c, pose, m, x1, y, z1, u1, v1, color);
        vertex(c, pose, m, x1, y, z0, u1, v0, color);
    }

    private static void vertex(VertexConsumer c, PoseStack pose, Matrix4f m, float x, float y, float z, float u, float v, int color) {
        c.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
    }
}
