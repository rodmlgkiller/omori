package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.List;

/**
 * THE ABYSS's own shapes drawn out of plain boxes coloured by hand (ABBI's head, her TENTACLES: client/AbbiRenderer,
 * AbbiTentacleRenderer), shaded by which way each face looks (the top the lightest), on a white picture.
 */
final class AbyssMesh {

    static final ResourceLocation WHITE = OmoriSprites.rl("textures/abyss/white.png");

    private AbyssMesh() {
    }

    /** A box from (x0, y0, z0) to (x1, y1, z1), its colour (RGB) shaded face by face, so see-through (alpha). */
    static void box(VertexConsumer out, Matrix4f m, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int alpha, int light) {
        face(out, m, rgb, alpha, light, 1.0F, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(out, m, rgb, alpha, light, 0.45F, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(out, m, rgb, alpha, light, 0.8F, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        face(out, m, rgb, alpha, light, 0.8F, x1, y0, z1, x1, y1, z1, x0, y1, z1, x0, y0, z1);
        face(out, m, rgb, alpha, light, 0.62F, x0, y0, z1, x0, y1, z1, x0, y1, z0, x0, y0, z0);
        face(out, m, rgb, alpha, light, 0.62F, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
    }

    static void face(VertexConsumer out, Matrix4f m, int rgb, int alpha, int light, float shade, float... c) {
        int r = (int) ((rgb >> 16 & 255) * shade), g = (int) ((rgb >> 8 & 255) * shade), b = (int) ((rgb & 255) * shade);
        for (int k = 0; k < 4; k++) {
            out.addVertex(m, c[k * 3], c[k * 3 + 1], c[k * 3 + 2]).setColor(r, g, b, alpha).setUv(0.5F, 0.5F)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(0, 1, 0);
        }
    }

    /**
     * A tentacle along {@code spine} (from its foot, relative to the pose), a box at each point as thick as it tapers
     * from {@code foot} to {@code tip}, its suckers (lighter, smaller boxes) down the {@code side} it faces; its clay's black,
     * {@code tint} over it (a hit's red, ANGRY's).
     */
    static void tentacle(VertexConsumer out, Matrix4f m, List<Vec3> spine, float foot, float tip, Vec3 side, int tint, int alpha, int light) {
        int n = spine.size();
        for (int i = 0; i < n; i++) {
            Vec3 p = spine.get(i);
            float t = n == 1 ? 0 : i / (float) (n - 1);
            float r = foot + (tip - foot) * t;
            int body = mix(i % 2 == 0 ? 0x121216 : 0x18181E, tint);
            box(out, m, (float) p.x - r, (float) p.y - r, (float) p.z - r, (float) p.x + r, (float) p.y + r, (float) p.z + r, body, alpha, light);
            if (i >= 2 && i < n - 2 && i % 2 == 0) {
                float s = r * 0.42F;
                Vec3 q = p.add(side.scale(r * 0.95));
                box(out, m, (float) q.x - s, (float) q.y - s, (float) q.z - s, (float) q.x + s, (float) q.y + s, (float) q.z + s,
                        mix(0x4A4A54, tint), alpha, light);
            }
        }
    }

    /** {@code rgb} with {@code tint} (ARGB: its alpha how much) over it. */
    static int mix(int rgb, int tint) {
        int a = tint >>> 24;
        if (a == 0) {
            return rgb;
        }
        int r = ((rgb >> 16 & 255) * (255 - a) + (tint >> 16 & 255) * a) / 255;
        int g = ((rgb >> 8 & 255) * (255 - a) + (tint >> 8 & 255) * a) / 255;
        int b = ((rgb & 255) * (255 - a) + (tint & 255) * a) / 255;
        return r << 16 | g << 8 | b;
    }

    /** Points along a quadratic curve from a through b (pulled towards) to c, n of them. */
    static void curve(List<Vec3> out, Vec3 a, Vec3 b, Vec3 c, int n) {
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1), u = 1 - t;
            out.add(a.scale(u * u).add(b.scale(2 * u * t)).add(c.scale(t * t)));
        }
    }
}
