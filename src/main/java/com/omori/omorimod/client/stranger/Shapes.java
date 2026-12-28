package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Cubes and flat sprites for STRANGER's fight's pictures (client/stranger). */
final class Shapes {

    private Shapes() {
    }

    /** A four-cornered face: corners a, b, c, d in turn, with their texture's (u, v). */
    static void face(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] uv, int colour, int light) {
        Vec3 normal = b.subtract(a).cross(d.subtract(a)).normalize();
        corner(out, pose, a, uv[0], uv[1], colour, light, normal);
        corner(out, pose, b, uv[2], uv[3], colour, light, normal);
        corner(out, pose, c, uv[4], uv[5], colour, light, normal);
        corner(out, pose, d, uv[6], uv[7], colour, light, normal);
    }

    /**
     * The same for a flat sprite (petals, leaves, thorns, marks on the boards): lit as facing up, as flowers are, not
     * dark seen from some sides.
     */
    static void sprite(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] uv, int colour, int light) {
        sprite(out, pose, a, b, c, d, uv, colour, light, UP);
    }

    /** The same in a space whose up is {@code up} (an arm's, a player model's: its y down). */
    static void sprite(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float[] uv, int colour, int light,
                       Vec3 up) {
        corner(out, pose, a, uv[0], uv[1], colour, light, up);
        corner(out, pose, b, uv[2], uv[3], colour, light, up);
        corner(out, pose, c, uv[4], uv[5], colour, light, up);
        corner(out, pose, d, uv[6], uv[7], colour, light, up);
    }

    private static final Vec3 UP = new Vec3(0, 1, 0);

    /**
     * The red mark on the boards where something of STRANGER's is coming up (its cacti, its tulips): a square's rim and its
     * middle, {@code half} wide each way, just over {@code at}.
     */
    static void mark(VertexConsumer out, PoseStack.Pose pose, Vec3 at, double half, int colour) {
        float[] uv = {0, 0, 1, 0, 1, 1, 0, 1};
        double y = at.y + 0.012, in = half - 0.09;
        double[][] bars = {{-half, -half, half, -in}, {-half, in, half, half}, {-half, -in, -in, in}, {in, -in, half, in}, {-0.1, -0.1, 0.1, 0.1}};
        for (double[] b : bars) {
            face(out, pose, new Vec3(at.x + b[0], y, at.z + b[1]), new Vec3(at.x + b[0], y, at.z + b[3]),
                    new Vec3(at.x + b[2], y, at.z + b[3]), new Vec3(at.x + b[2], y, at.z + b[1]), uv, colour, LightTexture.FULL_BRIGHT);
        }
    }

    /** How red a mark beats at {@code age} (ticks). */
    static int beating(float age) {
        return FastColor.ARGB32.colorFromFloat(0.55F + 0.35F * Mth.sin(age * 0.9F), 0.9F, 0.04F, 0.08F);
    }

    private static void corner(VertexConsumer out, PoseStack.Pose pose, Vec3 at, float u, float v, int colour, int light, Vec3 normal) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }

    /**
     * A box with its ends at {@code from} and {@code to}, {@code half} wide each way across, turned {@code twist} radians
     * about its own length: its sides' texture a block a whole picture.
     */
    static void beam(VertexConsumer out, PoseStack.Pose pose, Vec3 from, Vec3 to, double half, double twist, int colour, int light) {
        Vec3 along = to.subtract(from);
        double length = along.length();
        if (length < 1e-4) {
            return;
        }
        Vec3 a = along.scale(1 / length);
        Vec3[] across = across(a, twist);
        Vec3 b = across[0].scale(half), c = across[1].scale(half);
        Vec3 f0 = from.add(b).add(c), f1 = from.subtract(b).add(c), f2 = from.subtract(b).subtract(c), f3 = from.add(b).subtract(c);
        Vec3 t0 = to.add(b).add(c), t1 = to.subtract(b).add(c), t2 = to.subtract(b).subtract(c), t3 = to.add(b).subtract(c);
        float u = (float) Math.min(1, half * 2), v = (float) Math.min(1, length);
        float[] side = {0, 0, u, 0, u, v, 0, v};
        face(out, pose, f0, f1, t1, t0, side, colour, light);
        face(out, pose, f1, f2, t2, t1, side, colour, light);
        face(out, pose, f2, f3, t3, t2, side, colour, light);
        face(out, pose, f3, f0, t0, t3, side, colour, light);
        float[] end = {0, 0, u, 0, u, u, 0, u};
        face(out, pose, f3, f2, f1, f0, end, colour, light);
        face(out, pose, t0, t1, t2, t3, end, colour, light);
    }

    /**
     * A stem: a box from {@code from} to {@code to}, {@code half} wide each way across, turned {@code twist} about itself,
     * its ends closed; each side the whole width of its picture (a quarter round further on than the last), the picture
     * over again every {@code tile} blocks along it ({@code along}: how far along the whole stem {@code from} is), cut
     * where it begins again so that it is never stretched. How far along {@code to} is.
     */
    static double stem(VertexConsumer out, PoseStack.Pose pose, Vec3 from, Vec3 to, double half, double twist, double tile,
                       double along, int colour, int light) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 1e-5) {
            return along;
        }
        Vec3 a = way.scale(1 / length);
        Vec3[] across = across(a, twist);
        Vec3 b = across[0].scale(half), c = across[1].scale(half);
        Vec3[] round = {b.add(c), c.subtract(b), b.add(c).scale(-1), b.subtract(c)};
        for (int side = 0; side < 4; side++) {
            Vec3 l = round[side], r = round[(side + 1) % 4];
            double shift = side * 0.27, at = 0;
            while (at < length - 1e-7) {
                double v = (along + at) / tile + shift, cell = Math.floor(v + 1e-6);
                double next = Math.min(length, at + (cell + 1 - v) * tile);
                float lo = (float) (v - cell), hi = (float) ((along + next) / tile + shift - cell);
                Vec3 p = from.add(a.scale(at)), q = from.add(a.scale(next));
                face(out, pose, p.add(l), p.add(r), q.add(r), q.add(l), new float[]{0, lo, 1, lo, 1, hi, 0, hi}, colour, light);
                at = next;
            }
        }
        float[] end = {0, 0, 1, 0, 1, 0.25F, 0, 0.25F};
        face(out, pose, from.add(round[3]), from.add(round[2]), from.add(round[1]), from.add(round[0]), end, colour, light);
        face(out, pose, to.add(round[0]), to.add(round[1]), to.add(round[2]), to.add(round[3]), end, colour, light);
        return along + length;
    }

    /** Two directions square to {@code a} and each other, turned {@code twist} about it. */
    static Vec3[] across(Vec3 a, double twist) {
        Vec3 up = Math.abs(a.y) > 0.99 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 b = a.cross(up).normalize(), c = a.cross(b).normalize();
        double cos = Math.cos(twist), sin = Math.sin(twist);
        return new Vec3[]{b.scale(cos).add(c.scale(sin)), c.scale(cos).subtract(b.scale(sin))};
    }

    /** An axis-aligned box, its sides cut into pieces no taller than a block so the picture is never stretched. */
    static void box(VertexConsumer out, PoseStack.Pose pose, double x0, double y0, double z0, double x1, double y1, double z1,
                    int colour, int light) {
        float w = (float) Math.min(1, x1 - x0), d = (float) Math.min(1, z1 - z0);
        for (double y = y0; y < y1 - 1e-6; y += 1) {
            double top = Math.min(y1, y + 1);
            float h = (float) (top - y);
            face(out, pose, new Vec3(x1, top, z0), new Vec3(x0, top, z0), new Vec3(x0, y, z0), new Vec3(x1, y, z0),
                    new float[]{0, 0, w, 0, w, h, 0, h}, colour, light);
            face(out, pose, new Vec3(x0, top, z1), new Vec3(x1, top, z1), new Vec3(x1, y, z1), new Vec3(x0, y, z1),
                    new float[]{0, 0, w, 0, w, h, 0, h}, colour, light);
            face(out, pose, new Vec3(x0, top, z0), new Vec3(x0, top, z1), new Vec3(x0, y, z1), new Vec3(x0, y, z0),
                    new float[]{0, 0, d, 0, d, h, 0, h}, colour, light);
            face(out, pose, new Vec3(x1, top, z1), new Vec3(x1, top, z0), new Vec3(x1, y, z0), new Vec3(x1, y, z1),
                    new float[]{0, 0, d, 0, d, h, 0, h}, colour, light);
        }
        float[] cap = {0, 0, w, 0, w, d, 0, d};
        face(out, pose, new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), cap, colour, light);
        face(out, pose, new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), new Vec3(x0, y0, z0), cap, colour, light);
    }
}
