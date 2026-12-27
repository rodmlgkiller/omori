package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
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
        corner(out, pose, a, uv[0], uv[1], colour, light, UP);
        corner(out, pose, b, uv[2], uv[3], colour, light, UP);
        corner(out, pose, c, uv[4], uv[5], colour, light, UP);
        corner(out, pose, d, uv[6], uv[7], colour, light, UP);
    }

    private static final Vec3 UP = new Vec3(0, 1, 0);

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
