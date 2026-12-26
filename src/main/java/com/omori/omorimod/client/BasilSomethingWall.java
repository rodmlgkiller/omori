package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import javax.annotation.Nullable;

/**
 * BASIL's SOMETHING on the far wall of the CHURCH OF SOMETHING, moving (the user, 2026-12-26: "que basil y su something
 * esten animados dentro de la church"; asked how, "solo se mueven"), BASIL sunk in it out of sight (the user,
 * 2026-12-27: "que basil este hundido del todo dentro de something"). All of it is OMORI's own drawing
 * (bs_basil_something): the two poses of the tendrils take turns and the picture is bent on a grid so that each tendril
 * writhes on its own, more the farther from the body. As BASIL comes back up (ChurchScenes), OMORI's own drawings of him
 * going under are shown backwards. Drawn in the sheet's pixels: x from the frame's middle, y up from its foot, as
 * CutOutSprites draws the still one.
 */
public final class BasilSomethingWall {

    public static final String SHEET = "bs_basil_something";

    private static final int FRAME_W = 160, FRAME_H = 200;
    /** The body's middle, and how far out from it nothing is bent (BASIL lies on that). */
    private static final float BODY_X = 80, BODY_Y = 106, STILL = 24;
    private static final int CELL = 8;
    /** Each pose of the tendrils. */
    private static final long POSE_MS = 460;

    /** The sheet's cell shown: its column and the first of its two rows (0, 0: BASIL sunk out of sight). */
    private static int column, first;
    private static int drawn, pose;
    /** Where its frame's foot was drawn last (the world; its middle across). */
    @Nullable
    private static Vec3 at;

    private BasilSomethingWall() {
    }

    /** OMORI's cell of the sheet with its two poses: {@code column}, rows {@code first} and the one under it. */
    static void show(int column, int first) {
        BasilSomethingWall.column = column;
        BasilSomethingWall.first = first;
    }

    /** Where its frame's foot's middle is (the world), or null: not drawn yet. */
    @Nullable
    static Vec3 at() {
        return at;
    }

    /** How often it has been drawn, for tests. */
    public static int drawnForTests() {
        return drawn;
    }

    /** As last drawn, for tests: the tendrils' pose (the sheet's row of its two), the cell's column and first row. */
    public static int[] movingForTests() {
        return new int[]{pose, column, first};
    }

    static void draw(VertexConsumer consumer, PoseStack stack, Vec3 foot, int sheetW, int sheetH, int color, long now) {
        Matrix4f m = stack.last().pose();
        double t = (now % 3_600_000L) / 1000.0;
        at = foot;
        pose = (int) (now / POSE_MS % 2);
        int u = column * FRAME_W, v = (first + pose) * FRAME_H;
        for (int y = 0; y < FRAME_H; y += CELL) {
            for (int x = 0; x < FRAME_W; x += CELL) {
                int x1 = Math.min(FRAME_W, x + CELL), y1 = Math.min(FRAME_H, y + CELL);
                corner(consumer, stack, m, x, y, t, u, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x, y1, t, u, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x1, y1, t, u, v, sheetW, sheetH, color);
                corner(consumer, stack, m, x1, y, t, u, v, sheetW, sheetH, color);
            }
        }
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
