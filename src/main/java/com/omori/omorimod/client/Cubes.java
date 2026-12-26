package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/**
 * Cuboids of one colour each, for figures modelled out of them in code (the melon mimic's mouth, KING CRAWLER): lit as drawn,
 * their sides shaded as Minecraft's blocks are. In whatever units the pose is.
 */
public final class Cubes {

    /** A texture whose last third is white. */
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/kite_kid/marks.png");
    private static final float U0 = 2 / 3F + 0.01F, U1 = 1 - 0.01F;
    /** Down, up, north, south, west, east. */
    private static final float[] SHADES = {0.55F, 1, 0.82F, 0.82F, 0.68F, 0.68F};

    private Cubes() {
    }

    public static RenderType type() {
        return RenderType.entityCutoutNoCull(WHITE);
    }

    public static RenderType seeThrough() {
        return RenderType.entityTranslucent(WHITE);
    }

    public static void box(VertexConsumer out, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        box(out, pose, x0, y0, z0, x1, y1, z1, rgb, 1);
    }

    /** From (x0, y0, z0) to (x1, y1, z1), 0xRRGGBB. */
    public static void box(VertexConsumer out, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, float alpha) {
        face(out, pose, shade(rgb, SHADES[0], alpha), x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        face(out, pose, shade(rgb, SHADES[1], alpha), x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0);
        face(out, pose, shade(rgb, SHADES[2], alpha), x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0);
        face(out, pose, shade(rgb, SHADES[3], alpha), x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
        face(out, pose, shade(rgb, SHADES[4], alpha), x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        face(out, pose, shade(rgb, SHADES[5], alpha), x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1);
    }

    private static int shade(int rgb, float k, float alpha) {
        return (int) (alpha * 255) << 24 | (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k);
    }

    /** Two colours' mix, so much of the second. */
    public static int mix(int a, int b, float k) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= Math.round((a >> shift & 255) * (1 - k) + (b >> shift & 255) * k) << shift;
        }
        return out;
    }

    /** A flat piece looking that way (lit as a mob's skin is, not all as if from over it). */
    public static void face(VertexConsumer out, PoseStack pose, int argb, float nx, float ny, float nz, float[] xyz) {
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < 4; i++) {
            out.addVertex(m, xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2]).setColor(argb).setUv(i == 0 || i == 3 ? U0 : U1, i < 2 ? 0 : 1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), nx, ny, nz);
        }
    }

    /** A box lit as a mob's skin is: each side by the way it looks. */
    public static void lit(VertexConsumer out, PoseStack pose, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        int argb = 0xFF000000 | rgb;
        face(out, pose, argb, 0, -1, 0, new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1});
        face(out, pose, argb, 0, 1, 0, new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0});
        face(out, pose, argb, 0, 0, -1, new float[]{x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0});
        face(out, pose, argb, 0, 0, 1, new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1});
        face(out, pose, argb, -1, 0, 0, new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0});
        face(out, pose, argb, 1, 0, 0, new float[]{x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1});
    }

    /** A flat piece of anything: its four corners in turn. */
    public static void face(VertexConsumer out, PoseStack pose, int argb, float... xyz) {
        Matrix4f m = pose.last().pose();
        for (int i = 0; i < 4; i++) {
            out.addVertex(m, xyz[3 * i], xyz[3 * i + 1], xyz[3 * i + 2]).setColor(argb).setUv(i == 0 || i == 3 ? U0 : U1, i < 2 ? 0 : 1)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(), 0, 1, 0);
        }
    }

    /** A square of the ground (or any level thing), from (x0, z0) to (x1, z1). */
    public static void ground(VertexConsumer out, PoseStack pose, float x0, float z0, float x1, float z1, float y, int argb) {
        face(out, pose, argb, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
    }

    /** A square marked on the ground about (0, 0): faint, filling up from its middle as {@code full} goes to 1; its edge bright. */
    public static void mark(VertexConsumer out, PoseStack pose, float half, float full, boolean set) {
        ground(out, pose, -half, -half, half, half, 0, set ? 0x78FF1E32 : 0x46FF1E32);
        float in = half * Math.min(1, full);
        ground(out, pose, -in, -in, in, in, 0.004F, 0x64FF1428);
        float edge = 0.12F;
        int bright = set ? 0xF0FFC0C8 : 0x90FF8C98;
        ground(out, pose, -half, -half, half, -half + edge, 0.008F, bright);
        ground(out, pose, -half, half - edge, half, half, 0.008F, bright);
        ground(out, pose, -half, -half + edge, -half + edge, half - edge, 0.008F, bright);
        ground(out, pose, half - edge, -half + edge, half, half - edge, 0.008F, bright);
    }
}
