package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * SOMETHING as it comes after OMORI in its chase (SomethingChaseClient; the user, 2026-12-25): its sprite as it always is,
 * not bent nor redrawn, moved with weight: it swings after where it means to be, overshoots it, leans with its own speed.
 */
final class SomethingChaseFigure {

    private static double x, y, z, vx, vy, vz;
    private static float lean;
    /** When it was last moved (0: not yet, it starts where it is meant to be). */
    private static long last;

    private SomethingChaseFigure() {
    }

    static void reset() {
        last = 0;
    }

    /** Where it is drawn (x, y, z) and how far it leans (degrees). */
    static double[] swingForTests() {
        return new double[]{x, y, z, lean};
    }

    /**
     * The whole of it, on its way to {@code to} (its foot), going {@code speed} blocks a second down the corridor.
     * {@code free}: it moves with its weight (not: taking shape, set where it is); {@code surge} (0 to 1): it throws
     * itself forward.
     */
    static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 to, double speed, boolean free,
                     int column, int row, float tall, float alpha, float surge) {
        long now = System.nanoTime();
        double dt = last == 0 ? 0 : Math.min(0.1, (now - last) / 1e9);
        last = now;
        if (!free || dt == 0 || Math.abs(z - to.z) > 6) {
            x = to.x;
            y = to.y;
            z = to.z;
            vx = vy = 0;
            vz = speed;
            lean = 0;
        } else {
            for (double left = dt; left > 1e-6; left -= 0.008) {
                double h = Math.min(0.008, left);
                // (Springs: loose to the side and up, so it swings past; stiffer down the corridor, at SOMETHING's own pace.)
                vx += (14 * (to.x - x) - 3.6 * vx) * h;
                vy += (24 * (to.y - y) - 4.5 * vy) * h;
                vz += (45 * (to.z - z) - 10 * (vz - speed)) * h;
                x += vx * h;
                y += vy * h;
                z += vz * h;
            }
            lean += (float) ((Mth.clamp(vx * 7, -20, 20) - lean) * Math.min(1, 7 * dt));
        }
        pose.pushPose();
        SomethingArt.facing(pose, camera, new Vec3(x, y, z));
        // (Turned about its middle: its head trails behind its feet's going; surging, it throws itself at the eyes.)
        pose.translate(0, tall / 2, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(lean));
        pose.mulPose(Axis.XP.rotationDegrees(14 * surge));
        pose.translate(0, -tall / 2, 0);
        RenderType type = RenderType.entityTranslucent(SomethingArt.SHEET);
        SomethingArt.figure(buffers.getBuffer(type), pose, column, row, tall, alpha);
        buffers.endBatch(type);
        pose.popPose();
    }
}
