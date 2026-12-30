package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.BrightTypes;
import com.omori.omorimod.client.something.BasilSomethingRound;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How what STRANGER's last stand shows is drawn (LastStandRenderer, LastStandWhips, LastStandFracture): its SOMETHING's
 * tendrils, of the SOMETHING's own colours, and flat pieces with a light of their own, see-through or added over what is
 * behind them.
 */
final class LastStandDraw {

    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/effect/white.png");
    /** Blocks a pixel of the SOMETHING's drawing is, as round STRANGER. */
    static final float PIXEL = BasilSomethingRound.SCALE * 0.9375F / 16;
    /** The camera as the frame is drawn: taken off each point before it is a float (the stage is far from the world's middle). */
    static Vec3 eye = Vec3.ZERO;

    private LastStandDraw() {
    }

    /** Flat pieces with their own light, see-through as their colour says. */
    static RenderType sheer() {
        return RenderType.entityTranslucentEmissive(WHITE);
    }

    /** The same added over what is behind them: a glow. */
    static RenderType glow() {
        return BrightTypes.glow(WHITE);
    }

    // ---------------------------------------------------------------- its tendrils

    /**
     * One of the SOMETHING's tendrils from {@code root} along {@code way} (blocks from it), {@code thick} at its root,
     * {@code reach} of it out; never under {@code floor} nor over {@code roof} (the world's heights).
     */
    static void tendril(MultiBufferSource buffers, PoseStack pose, Vec3 camera, Vec3 root, float time, Vec3[] way, float thick, float reach,
                        double floor, double roof, int parts, int seed) {
        float[][] pixels = new float[way.length][];
        for (int i = 0; i < way.length; i++) {
            pixels[i] = new float[]{(float) (way[i].x / PIXEL), (float) (way[i].y / PIXEL), (float) (way[i].z / PIXEL)};
        }
        pose.pushPose();
        pose.translate(root.x - camera.x, root.y - camera.y, root.z - camera.z);
        pose.scale(PIXEL, PIXEL, PIXEL);
        BasilSomethingRound.whip(buffers, pose, time, pixels, thick / PIXEL, reach, (float) ((root.y - floor) / PIXEL),
                (float) ((roof - root.y) / PIXEL), parts, seed);
        pose.popPose();
    }

    /** A point {@code u} (0 to 1) of the way through those points, smoothly (as the tendrils themselves go through them). */
    static Vec3 spline(Vec3[] way, float u) {
        int n = way.length - 1;
        float f = Math.min(n - 1e-4F, Math.max(0, u * n));
        int i = (int) f;
        double t = f - i;
        Vec3 a = way[Math.max(0, i - 1)], b = way[i], c = way[i + 1], d = way[Math.min(n, i + 2)];
        return new Vec3(catmull(a.x, b.x, c.x, d.x, t), catmull(a.y, b.y, c.y, d.y, t), catmull(a.z, b.z, c.z, d.z, t));
    }

    private static double catmull(double a, double b, double c, double d, double t) {
        return 0.5 * (2 * b + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (-a + 3 * b - 3 * c + d) * t * t * t);
    }

    // ---------------------------------------------------------------- flat pieces

    static int argb(float alpha, int rgb) {
        return Mth.clamp((int) (alpha * 255), 0, 255) << 24 | rgb & 0xFFFFFF;
    }

    /** Two colours' mix (0xRRGGBB), so much of the second. */
    static int mix(int a, int b, float k) {
        int out = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            out |= Math.round((a >> shift & 255) * (1 - k) + (b >> shift & 255) * k) << shift;
        }
        return out;
    }

    static void quad(VertexConsumer out, PoseStack.Pose pose, Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc, Vec3 d, int cd) {
        vertex(out, pose, a, ca, 0, 0);
        vertex(out, pose, b, cb, 1, 0);
        vertex(out, pose, c, cc, 1, 1);
        vertex(out, pose, d, cd, 0, 1);
    }

    static void triangle(VertexConsumer out, PoseStack.Pose pose, Vec3 a, int ca, Vec3 b, int cb, Vec3 c, int cc) {
        quad(out, pose, a, ca, b, cb, c, cc, c, cc);
    }

    /** A piece of a picture between three corners: where of the picture each is (0 to 1 across and down). */
    static void textured(VertexConsumer out, PoseStack.Pose pose, Vec3 a, float ua, float va, Vec3 b, float ub, float vb, Vec3 c, float uc,
                         float vc, int colour) {
        vertex(out, pose, a, colour, ua, va);
        vertex(out, pose, b, colour, ub, vb);
        vertex(out, pose, c, colour, uc, vc);
        vertex(out, pose, c, colour, uc, vc);
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vec3 at, int colour, float u, float v) {
        out.addVertex(pose, (float) (at.x - eye.x), (float) (at.y - eye.y), (float) (at.z - eye.z)).setColor(colour).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    /** A thin strip from {@code a} to {@code b} on the face looking {@code n}, narrower at {@code b}. */
    static void line(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 n, double half, int colour) {
        Vec3 side = b.subtract(a).cross(n);
        if (side.lengthSqr() < 1e-8) {
            return;
        }
        side = side.normalize().scale(half);
        quad(out, pose, a.add(side), colour, b.add(side.scale(0.4)), colour, b.subtract(side.scale(0.4)), colour, a.subtract(side), colour);
    }

    /** A strip from {@code a} to {@code b} turned to the camera, that wide (each side) and that colour at each end. */
    static void ribbon(VertexConsumer out, PoseStack.Pose pose, Vec3 a, double halfA, int ca, Vec3 b, double halfB, int cb) {
        Vec3 side = b.subtract(a).cross(a.add(b).scale(0.5).subtract(eye));
        if (side.lengthSqr() < 1e-10) {
            return;
        }
        side = side.normalize();
        quad(out, pose, a.add(side.scale(halfA)), ca, b.add(side.scale(halfB)), cb, b.subtract(side.scale(halfB)), cb, a.subtract(side.scale(halfA)), ca);
    }

    static Vec3 around(Vec3 center, double r, double angle, double y) {
        return new Vec3(center.x + Math.cos(angle) * r, y, center.z + Math.sin(angle) * r);
    }

    // ---------------------------------------------------------------- numbers

    static float ease(float k) {
        float t = Mth.clamp(k, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** Steady, 0 to 1, of a seed and two numbers. */
    static float hash(long seed, int a, int b) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1 << 24);
    }
}
