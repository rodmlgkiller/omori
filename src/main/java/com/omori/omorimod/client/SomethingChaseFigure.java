package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * SOMETHING as it comes after OMORI in its chase (SomethingChaseClient; the user, 2026-12-25): its own figure, as it
 * always is, shaking about, its pupil staying on OMORI.
 */
final class SomethingChaseFigure {

    private static final ResourceLocation SHEET = OmoriSprites.rl("textures/entity/something_chase.png"),
            WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /** Where its pupil is from where it rests (pixels of the sprite, right and up). */
    private static int lookX, lookY;

    private SomethingChaseFigure() {
    }

    /** Where its pupil is in its eye (pixels, right and up). */
    static float[] lookingForTests() {
        return new float[]{lookX, lookY};
    }

    /** How far to the side at {@code share} of its height (0: its foot). */
    private static float wave(float share, long now, float much) {
        return much * (share * share * (0.2F * Mth.sin(now / 95F + share * 5) + 0.1F * Mth.sin(now / 47F + share * 11))
                + (1 - share) * 0.12F * Mth.sin(now / 70F + share * 9));
    }

    /**
     * The whole of it, standing at {@code foot}. {@code wild}: how much it thrashes (0: taking shape, its sprite as it is);
     * its pupil after {@code prey}.
     */
    static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, Vec3 foot, int column, int row,
                     float tall, float alpha, float wild, Vec3 prey, long now) {
        pose.pushPose();
        SomethingArt.facing(pose, camera, foot);
        if (wild > 0) {
            pose.translate(0.05F * wild * Mth.sin(now / 23F), 0.05F * wild * Mth.sin(now / 31F), 0);
            pose.mulPose(Axis.ZP.rotationDegrees(wild * (7 * Mth.sin(now / 140F) + 3.5F * Mth.sin(now / 61F))));
        }
        SomethingArt.Sway sway = share -> wave(share, now, wild);
        int color = Mth.clamp((int) (255 * alpha), 0, 255) << 24 | 0xFFFFFF;
        RenderType type = RenderType.entityTranslucent(wild > 0 ? SHEET : SomethingArt.SHEET);
        SomethingArt.wavy(buffers.getBuffer(type), pose, column, row, tall, color, sway);
        buffers.endBatch(type);
        if (wild > 0) {
            // Its pupil, on its prey: a pixel or two about its eye. To the side its prey is of its body down the corridor
            // (not of the line to the eyes that see it, which would hold it in the middle), and the more down the nearer.
            Vec3 to = prey.subtract(foot.add(0, tall * 0.77, 0));
            lookX = Math.round(Mth.clamp((float) to.x / 0.6F, -1, 1));
            lookY = Math.round(Mth.clamp((float) Math.atan2(to.y, Math.hypot(to.x, to.z)) / 0.35F, -2, 2));
            RenderType dot = RenderType.entityTranslucent(WHITE);
            pose.translate(0, 0, 0.005F);
            int black = Mth.clamp((int) (255 * alpha), 0, 255) << 24;
            SomethingArt.patch(buffers.getBuffer(dot), pose, tall, 14 + lookX, 13 - lookY, 17 + lookX, 17 - lookY, black, sway);
            buffers.endBatch(dot);
        }
        pose.popPose();
    }
}
