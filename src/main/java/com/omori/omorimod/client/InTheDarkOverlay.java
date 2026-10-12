package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.omori.omorimod.something.SomethingKind;
import com.omori.omorimod.something.SomethingMob;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.joml.Vector4f;

import javax.annotation.Nullable;
import java.util.Comparator;

/**
 * SOMETHING IN THE DARK's dark, closing round the player from where it is: everything gone dark but a way of floor from
 * the bottom of the screen narrowing up to its feet (as its battle shows it, only it and the dark); it behind, nothing
 * at all. Drawn over the world, under it (it is the dark: SomethingRenderer draws it after, FearArenaClient).
 */
public final class InTheDarkOverlay {

    /** Near enough to bring its dark; how dark the dark is; how soft its edge is (of the screen's height). */
    private static final double NEAR = 40;
    private static final float DARKEST = 0.95F, EDGE_IN = 0.04F, EDGE_OUT = 0.3F;
    /** The way's foot, a little wider than the screen, below its bottom (the screen from -1 to 1 each way). */
    private static final float FOOT_X = 1.2F, FOOT_Y = -1.15F;
    /** How far off the screen its feet are put when it is beside or behind the camera. */
    private static final float FAR = 6;
    /** The grid the dark is drawn on (its corners' darkness, eased between). */
    private static final int COLUMNS = 64, ROWS = 36;

    /** How much of its dark there is now (eased in and out), and when it was last drawn. */
    private static float strength;
    private static long lastMs;

    private InTheDarkOverlay() {
    }

    /** For tests: how much of its dark is over the screen now. */
    public static float strength() {
        return strength;
    }

    @Nullable
    private static SomethingMob nearest(Minecraft mc) {
        return mc.level.getEntitiesOfClass(SomethingMob.class, mc.player.getBoundingBox().inflate(NEAR),
                        m -> m.kind() == SomethingKind.SOMETHING_IN_THE_DARK && m.isAlive())
                .stream().min(Comparator.comparingDouble(m -> m.distanceToSqr(mc.player))).orElse(null);
    }

    /** Its dark this frame (the camera at {@code cam}; the level's matrices). */
    static void draw(Vec3 cam, Matrix4f modelView, Matrix4f projection, float partial) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            strength = 0;
            return;
        }
        SomethingMob dark = nearest(mc);
        long now = Util.getMillis();
        float dt = Mth.clamp((now - lastMs) / 1000F, 0, 0.1F);
        lastMs = now;
        strength = Mth.clamp(strength + (dark != null ? dt * 1.5F : -dt * 1.5F), 0, 1);
        if (strength <= 0.005F || dark == null) {
            return;
        }
        // Its feet on the screen.
        Vec3 feet = dark.getPosition(partial).subtract(cam);
        Vector4f clip = new Vector4f((float) feet.x, (float) feet.y, (float) feet.z, 1);
        modelView.transform(clip);
        projection.transform(clip);
        float ax, ay;
        if (clip.w > 0.05F) {
            ax = clip.x / clip.w;
            ay = clip.y / clip.w;
        } else {
            // (Beside or behind: off the screen its way.)
            float length = (float) Math.sqrt(clip.x * clip.x + clip.y * clip.y);
            ax = length < 1e-4F ? 0 : clip.x / length * FAR;
            ay = length < 1e-4F ? FAR : clip.y / length * FAR;
        }
        float length = (float) Math.sqrt(ax * ax + ay * ay);
        if (length > FAR) {
            ax *= FAR / length;
            ay *= FAR / length;
        }
        // Behind the camera, the way closes: nothing but the dark.
        Vec3 look = Vec3.directionFromRotation(mc.gameRenderer.getMainCamera().getXRot(), mc.gameRenderer.getMainCamera().getYRot());
        float facing = (float) look.dot(feet.normalize()), closed = Mth.clamp(-facing * 2, 0, 1) * 1.5F;
        Window window = mc.getWindow();
        float aspect = window.getWidth() / (float) Math.max(1, window.getHeight());
        float[][] alpha = new float[COLUMNS + 1][ROWS + 1];
        for (int i = 0; i <= COLUMNS; i++) for (int j = 0; j <= ROWS; j++) {
            float x = -1 + 2F * i / COLUMNS, y = -1 + 2F * j / ROWS;
            float d = outside(x * aspect, y, ax * aspect, ay, -FOOT_X * aspect, FOOT_Y, FOOT_X * aspect, FOOT_Y) + closed;
            alpha[i][j] = strength * DARKEST * smooth((d + EDGE_IN) / (EDGE_IN + EDGE_OUT));
        }
        fill(alpha);
    }

    /** How far (x, y) is outside the triangle a, b, c (less than 0 inside): its farthest side's. */
    private static float outside(float x, float y, float ax, float ay, float bx, float by, float cx, float cy) {
        // (Its corners going round one way, whichever way they were given.)
        float turn = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax), sign = turn < 0 ? -1 : 1;
        return Math.max(side(x, y, ax, ay, bx, by, sign), Math.max(side(x, y, bx, by, cx, cy, sign), side(x, y, cx, cy, ax, ay, sign)));
    }

    /** How far (x, y) is outside the side from p to q. */
    private static float side(float x, float y, float px, float py, float qx, float qy, float sign) {
        float ex = qx - px, ey = qy - py, length = (float) Math.sqrt(ex * ex + ey * ey);
        if (length < 1e-5F) {
            return -1;
        }
        // (Outward: to the right of the side, its corners going round to the left.)
        return sign * (ey * (x - px) - ex * (y - py)) / length;
    }

    private static float smooth(float k) {
        k = Mth.clamp(k, 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** The grid over the whole screen, each corner as dark as given. */
    private static void fill(float[][] alpha) {
        Matrix4f projectionBefore = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sortingBefore = RenderSystem.getVertexSorting();
        Matrix4fStack modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f(), VertexSorting.ORTHOGRAPHIC_Z);
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = 0x01 / 255F, g = 0x01 / 255F, b = 0x08 / 255F;
        for (int i = 0; i < COLUMNS; i++) for (int j = 0; j < ROWS; j++) {
            float x0 = -1 + 2F * i / COLUMNS, x1 = -1 + 2F * (i + 1) / COLUMNS, y0 = -1 + 2F * j / ROWS, y1 = -1 + 2F * (j + 1) / ROWS;
            out.addVertex(x0, y0, 0).setColor(r, g, b, alpha[i][j]);
            out.addVertex(x1, y0, 0).setColor(r, g, b, alpha[i + 1][j]);
            out.addVertex(x1, y1, 0).setColor(r, g, b, alpha[i + 1][j + 1]);
            out.addVertex(x0, y1, 0).setColor(r, g, b, alpha[i][j + 1]);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.setProjectionMatrix(projectionBefore, sortingBefore);
        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }
}
