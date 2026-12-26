package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * BASIL and his SOMETHING on the far wall of the CHURCH OF SOMETHING, moving (the user, 2026-12-26: "que basil y su
 * something esten animados dentro de la church"; asked how, "solo se mueven": nothing of him is swallowed). All of it is
 * OMORI's own drawing (bs_basil_something): its two poses of the tendrils take turns, the picture is bent on a grid so
 * that each tendril writhes on its own, more the farther from the body, and BASIL (cut out with the black round him,
 * laid over the empty body) rocks and breathes. Drawn in the sheet's pixels: x from the frame's middle, y up from its
 * foot, as CutOutSprites draws the still one.
 */
public final class BasilSomethingWall {

    public static final String SHEET = "bs_basil_something";

    private static final int FRAME_W = 160, FRAME_H = 200;
    /** The body's middle, and how far out from it nothing is bent (BASIL lies on that). */
    private static final float BODY_X = 80, BODY_Y = 106, STILL = 24;
    private static final int CELL = 8;
    /** Each pose of the tendrils. */
    private static final long POSE_MS = 460;
    /** BASIL's rectangle in the frame he is in (the second), with some of the black round him. */
    private static final int BX = 66, BY = 91, BW = 27, BH = 31;

    private static int drawn, pose;
    private static float bob;

    private BasilSomethingWall() {
    }

    /** How often it has been drawn, for tests. */
    public static int drawnForTests() {
        return drawn;
    }

    /** The tendrils' pose (the sheet's row) and BASIL's bob (px) as last drawn, for tests. */
    public static float[] movingForTests() {
        return new float[]{pose, bob};
    }

    static void draw(VertexConsumer consumer, PoseStack stack, int sheetW, int sheetH, int color, long now) {
        Matrix4f m = stack.last().pose();
        double t = (now % 3_600_000L) / 1000.0;
        pose = (int) (now / POSE_MS % 2);
        int v = pose * FRAME_H;
        // SOMETHING: the frame with nothing in it, bent.
        for (int y = 0; y < FRAME_H; y += CELL) {
            for (int x = 0; x < FRAME_W; x += CELL) {
                int x1 = Math.min(FRAME_W, x + CELL), y1 = Math.min(FRAME_H, y + CELL);
                corner(consumer, stack, m, x, y, t, 0, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x, y1, t, 0, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x1, y1, t, 0, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x1, y, t, 0, v, sheetW, sheetH, color);
            }
        }
        // BASIL over it: rocking to its sides, rising and sinking a little, breathing (his foot where it is).
        float side = (float) (1.2 * Math.sin(t * 1.15));
        bob = (float) (2.2 * Math.sin(t * 1.9));
        float tall = BH * (1 + 0.05F * (float) Math.sin(t * 2.7));
        float left = BX - FRAME_W / 2F + side, foot = FRAME_H - (BY + BH) + bob, tilt = (float) (1.1 * Math.sin(t * 1.15 + 1.4));
        float u0 = (FRAME_W + BX) / (float) sheetW, u1 = (FRAME_W + BX + BW) / (float) sheetW;
        float v0 = BY / (float) sheetH, v1 = (BY + BH) / (float) sheetH;
        vertex(consumer, stack, m, left + tilt, foot + tall, 1.1F, u0, v0, color);
        vertex(consumer, stack, m, left, foot, 1.1F, u0, v1, color);
        vertex(consumer, stack, m, left + BW, foot, 1.1F, u1, v1, color);
        vertex(consumer, stack, m, left + BW + tilt, foot + tall, 1.1F, u1, v0, color);
        drawn++;
    }

    /** A corner of the grid, at its pixel of the frame, moved as its tendril writhes. */
    private static void corner(VertexConsumer consumer, PoseStack stack, Matrix4f m, int x, int y, double t, int u, int v,
                               int sheetW, int sheetH, int color) {
        float dx = x - BODY_X, dy = y - BODY_Y, far = Mth.sqrt(dx * dx + dy * dy);
        float loose = Mth.clamp((far - STILL) / 70, 0, 1);
        double angle = Math.atan2(dy, dx);
        // Across the tendril (round the body), a wave running out along it; and a slow swelling in and out.
        double across = loose * (5.5 * Math.sin(t * 2.3 - far * 0.085 + angle * 3) + 2 * Math.sin(t * 3.7 + angle * 7));
        double out = loose * 2.5 * Math.sin(t * 1.4 + angle * 2);
        float px = (float) (x - Math.sin(angle) * across + Math.cos(angle) * out);
        float py = (float) (y + Math.cos(angle) * across + Math.sin(angle) * out);
        vertex(consumer, stack, m, px - FRAME_W / 2F, FRAME_H - py, 0.5F, (u + x) / (float) sheetW, (v + y) / (float) sheetH, color);
    }

    private static void vertex(VertexConsumer c, PoseStack stack, Matrix4f m, float x, float y, float z, float u, float v, int color) {
        c.addVertex(m, x, y, z).setColor(color).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(stack.last(), 0, 1, 0);
    }
}
