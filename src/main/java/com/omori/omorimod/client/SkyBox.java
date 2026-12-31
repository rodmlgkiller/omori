package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * A picture behind everything: the Vast Forest's sky, BLACK SPACE's sequences' parallaxes.
 * <p>
 * {@link #face}: one face before the camera, as OMORI's own parallaxes are (the user's, 2026-12-10: "que el parallax no
 * se vea como una caja"; 2026-12-12, of a box with the picture across each side: "el cielo se sigue viendo como si fuera
 * una caja", "no puede ser simplemente una cara?"), scrolling as OMORI's does.
 * <p>
 * {@link #horizon}: a picture that is a view (a sky over a far wood, black under it) once up and down, its black at the
 * eye's height, never scrolled: WATERMELON's (the user's: "el degradado a negro se reinicia en bucle").
 */
public final class SkyBox {

    /** The ball's size, and how far before the camera the face is (blocks). */
    private static final float SIZE = 60;
    /** A ball's faces: so many round, so many from straight down to straight up. */
    private static final int AROUND = 48, UP = 24;
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>(), BLENDED = new HashMap<>();
    private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();
    /** For tests: which way the last picture was drawn (0 none since asked, 1 face, 3 horizon). */
    public static int lastForTests;

    private SkyBox() {
    }

    /**
     * The picture on one face before the camera, filling the screen, as OMORI's own parallaxes are: a pixel of it a
     * pixel of the screen, over and over till the screen is covered (the user's, 2026-12-12: "estan demasiado ampliadas
     * las imagenes puedes loopearlas para crear una imagen total mas grande"), gone by as OMORI's does ((dx, dy) of its pixels), and sliding with the camera's turning (as far
     * across as the camera turns: looked round, it is one picture all round, with no sides to tell apart).
     */
    public static void face(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, Camera camera,
                            Matrix4f projection, float dx, float dy) {
        face(pose, buffers, texture, camera, projection, dx, dy, 1);
    }

    /** The same, over what is there already: so much of it (1 all: nothing of that seen). */
    public static void face(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, Camera camera,
                            Matrix4f projection, float dx, float dy, float alpha) {
        lastForTests = 1;
        Shown s = shown(SIZES.computeIfAbsent(texture, SkyBox::size), camera, projection, dx, dy);
        RenderType type = alpha < 1 ? BLENDED.computeIfAbsent(texture, RedSpaceRenderTypes::skyBlended) : TYPES.computeIfAbsent(texture, RedSpaceRenderTypes::sky);
        // How much of it, by the shader's colour, not its points': the shader throws away whatever is under a tenth seen
        // before that colour is put on, so a picture coming in by its points' own was nothing, then at once a tenth of it
        // (the user, 2026-12-20, of the sky greying on the way to BASIL's: "un pequeño salto [...] de manera instantanea").
        float shown = Mth.clamp(alpha, 0, 1);
        int colour = 0xFFFFFFFF;
        VertexConsumer c = buffers.getBuffer(type);
        pose.pushPose();
        pose.mulPose(camera.rotation());
        Matrix4f m = pose.last().pose();
        c.addVertex(m, -s.x, -s.y, -SIZE).setUv(s.u0, s.v1).setColor(colour);
        c.addVertex(m, s.x, -s.y, -SIZE).setUv(s.u1, s.v1).setColor(colour);
        c.addVertex(m, s.x, s.y, -SIZE).setUv(s.u1, s.v0).setColor(colour);
        c.addVertex(m, -s.x, s.y, -SIZE).setUv(s.u0, s.v0).setColor(colour);
        pose.popPose();
        RenderSystem.setShaderColor(1, 1, 1, shown);
        buffers.endBatch(type);
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** What of a picture, laid over and over, the face before the camera shows (in pictures across and down), and half that face's size. */
    private record Shown(float u0, float v0, float u1, float v1, float x, float y) {
    }

    private static Shown shown(int[] size, Camera camera, Matrix4f projection, float dx, float dy) {
        Window window = Minecraft.getInstance().getWindow();
        float w = window.getWidth(), h = window.getHeight();
        // What the screen shows: so many degrees across and up (from the projection), so the camera's turn in pixels.
        float tanX = 1 / projection.m00(), tanY = 1 / projection.m11();
        float fovX = 2 * (float) Math.atan(tanX) * Mth.RAD_TO_DEG, fovY = 2 * (float) Math.atan(tanY) * Mth.RAD_TO_DEG;
        float ox = camera.getYRot() * w / fovX + dx, oy = camera.getXRot() * h / fovY + dy;
        // The face a little past the screen's edges; a pixel of the screen so wide at its distance.
        float pw = w / 2 * 1.02F, ph = h / 2 * 1.02F, perPixel = 2 * SIZE * tanY / h;
        return new Shown((ox - pw) / size[0], (oy - ph) / size[1], (ox + pw) / size[0], (oy + ph) / size[1], pw * perPixel, ph * perPixel);
    }

    /**
     * The same of a picture whose edges do not join: every other one of it across turned round, so that each goes on where
     * the one before leaves off; and where one is over another, gone to black: it begins at its row {@code from}, and comes
     * and goes over {@code soft} rows. ((dx, dy): the pixel of it that is straight before a camera looking south, level.)
     */
    public static void mirrored(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, Camera camera,
                                Matrix4f projection, float dx, float dy, int from, int soft) {
        lastForTests = 1;
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        Shown s = shown(size, camera, projection, dx, dy);
        RenderType type = TYPES.computeIfAbsent(texture, RedSpaceRenderTypes::sky);
        VertexConsumer c = buffers.getBuffer(type);
        pose.pushPose();
        pose.mulPose(camera.rotation());
        Matrix4f m = pose.last().pose();
        float[] rows = {0, (float) from / size[1], (float) (from + soft) / size[1], 1 - (float) soft / size[1], 1}, seen = {0, 0, 1, 1, 0};
        for (int j = Mth.floor(s.v0); j < s.v1; j++) {
            for (int k = 0; k + 1 < rows.length; k++) {
                float a = j + rows[k], b = j + rows[k + 1], v0 = Math.max(a, s.v0), v1 = Math.min(b, s.v1);
                if (v0 >= v1) {
                    continue;
                }
                int c0 = grey(Mth.lerp((v0 - a) / (b - a), seen[k], seen[k + 1])), c1 = grey(Mth.lerp((v1 - a) / (b - a), seen[k], seen[k + 1]));
                float y0 = s.y * (1 - 2 * (v0 - s.v0) / (s.v1 - s.v0)), y1 = s.y * (1 - 2 * (v1 - s.v0) / (s.v1 - s.v0));
                for (int i = Mth.floor(s.u0); i < s.u1; i++) {
                    float u0 = Math.max(i, s.u0), u1 = Math.min(i + 1, s.u1), t0 = within(u0 - i, i, size[0]), t1 = within(u1 - i, i, size[0]);
                    float x0 = s.x * (2 * (u0 - s.u0) / (s.u1 - s.u0) - 1), x1 = s.x * (2 * (u1 - s.u0) / (s.u1 - s.u0) - 1);
                    c.addVertex(m, x0, y1, -SIZE).setUv(t0, v1 - j).setColor(c1);
                    c.addVertex(m, x1, y1, -SIZE).setUv(t1, v1 - j).setColor(c1);
                    c.addVertex(m, x1, y0, -SIZE).setUv(t1, v0 - j).setColor(c0);
                    c.addVertex(m, x0, y0, -SIZE).setUv(t0, v0 - j).setColor(c0);
                }
            }
        }
        pose.popPose();
        buffers.endBatch(type);
    }

    /** How far across a picture is so far across the {@code i}th of it, every other one turned round; half a pixel in from its edges. */
    private static float within(float across, int i, int wide) {
        return Mth.clamp((i & 1) == 0 ? across : 1 - across, 0.5F / wide, 1 - 0.5F / wide);
    }

    private static int grey(float seen) {
        int v = Math.round(255 * seen);
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    /**
     * A view round the camera: the picture once up and down, so many times round; the row of it that is its skyline's
     * foot ({@code footRow}, pixels down it) at the eye's height; over its top its top's own colour, under its foot black.
     */
    public static void horizon(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, int round, int footRow) {
        horizon(pose, buffers, texture, round, footRow, Integer.MAX_VALUE);
    }

    /** The same, only down to a row of the picture (what is under it of the picture is not of the view), black under it. */
    public static void horizon(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, int round, int footRow, int lastRow) {
        horizon(pose, buffers, texture, round, footRow, lastRow, 0, Integer.MAX_VALUE, false);
    }

    /** The same of a picture whose edges do not join: {@code wide} columns of it from {@code from}, every other one of them turned round. */
    public static void horizonMirrored(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, int round, int footRow, int from, int wide) {
        horizon(pose, buffers, texture, round, footRow, Integer.MAX_VALUE, from, wide, true);
    }

    private static void horizon(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, int round, int footRow, int lastRow, int from,
                                int columns, boolean mirrored) {
        lastForTests = 3;
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        int wide = Math.min(columns, size[0]);
        float shown = Math.min(1, (float) lastRow / size[1]), left = (float) from / size[0], part = (float) wide / size[0];
        float tall = 360F / round * size[1] / wide * shown, top = 360F / round * footRow / wide, bottom = top - tall;
        flat(pose, buffers, top - 1, 90, size[3], size[3]);
        flat(pose, buffers, -90, bottom + 1, 0, 0);
        RenderType type = BLENDED.computeIfAbsent(texture, RedSpaceRenderTypes::skyBlended);
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        int rows = 12;
        for (int j = 0; j < rows; j++) {
            float p0 = bottom + tall * j / rows, p1 = bottom + tall * (j + 1) / rows;
            // (Half a pixel in from its edges: the picture is not gone round into its other edge.)
            float v0 = Mth.clamp(shown * (1 - (float) j / rows), 0.5F / size[1], 1 - 0.5F / size[1]), v1 = Mth.clamp(shown * (1 - (float) (j + 1) / rows), 0.5F / size[1], 1 - 0.5F / size[1]);
            for (int i = 0; i < AROUND; i++) {
                float u0 = (float) i / AROUND * round, u1 = (float) (i + 1) / AROUND * round;
                if (mirrored) {
                    int of = i * round / AROUND;
                    u0 = left + part * within(u0 - of, of, wide);
                    u1 = left + part * within(u1 - of, of, wide);
                }
                point(c, m, i, p0, u0, v0, 255);
                point(c, m, i + 1, p0, u1, v0, 255);
                point(c, m, i + 1, p1, u1, v1, 255);
                point(c, m, i, p1, u0, v1, 255);
            }
        }
        buffers.endBatch(type);
    }

    /** A point of the ball: so far round it (of AROUND), so far up (degrees). */
    private static void point(VertexConsumer c, Matrix4f m, int i, float pitch, float u, float v, int alpha) {
        float yaw = Mth.TWO_PI * i / AROUND, up = pitch * Mth.DEG_TO_RAD, flat = Mth.cos(up) * SIZE;
        c.addVertex(m, Mth.cos(yaw) * flat, Mth.sin(up) * SIZE, Mth.sin(yaw) * flat).setUv(u, v).setColor(255, 255, 255, alpha);
    }

    /** The ball between two heights (degrees) in one colour, from that at its lower edge to that at its upper. */
    private static void flat(PoseStack pose, MultiBufferSource.BufferSource buffers, float from, float to, int low, int high) {
        RenderType type = RedSpaceRenderTypes.skyFlat();
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        int rows = Math.max(1, Math.round((to - from) / 7.5F));
        for (int j = 0; j < rows; j++) {
            float p0 = from + (to - from) * j / rows, p1 = from + (to - from) * (j + 1) / rows;
            int c0 = mix(low, high, (float) j / rows), c1 = mix(low, high, (float) (j + 1) / rows);
            for (int i = 0; i < AROUND; i++) {
                for (int[] corner : new int[][]{{i, 0}, {i + 1, 0}, {i + 1, 1}, {i, 1}}) {
                    float yaw = Mth.TWO_PI * corner[0] / AROUND, up = (corner[1] == 0 ? p0 : p1) * Mth.DEG_TO_RAD, flat = Mth.cos(up) * SIZE;
                    c.addVertex(m, Mth.cos(yaw) * flat, Mth.sin(up) * SIZE, Mth.sin(yaw) * flat).setColor(0xFF000000 | (corner[1] == 0 ? c0 : c1));
                }
            }
        }
        buffers.endBatch(type);
    }

    private static int mix(int a, int b, float t) {
        return (int) Mth.lerp(t, a >> 16 & 255, b >> 16 & 255) << 16 | (int) Mth.lerp(t, a >> 8 & 255, b >> 8 & 255) << 8 | (int) Mth.lerp(t, a & 255, b & 255);
    }

    /** The picture's width and height (pixels), its mean colour and its top row's, read once from its file. */
    private static int[] size(ResourceLocation texture) {
        try (InputStream in = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(in)) {
            long[] all = new long[3], top = new long[3];
            int n = 0, step = Math.max(1, image.getWidth() / 64);
            for (int y = 0; y < image.getHeight(); y += step) {
                for (int x = 0; x < image.getWidth(); x += step) {
                    // (ABGR.)
                    int c = image.getPixelRGBA(x, y);
                    all[0] += c & 255;
                    all[1] += c >> 8 & 255;
                    all[2] += c >> 16 & 255;
                    n++;
                }
            }
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getPixelRGBA(x, 0);
                top[0] += c & 255;
                top[1] += c >> 8 & 255;
                top[2] += c >> 16 & 255;
            }
            int w = image.getWidth();
            return new int[]{w, image.getHeight(), (int) (all[0] / n) << 16 | (int) (all[1] / n) << 8 | (int) (all[2] / n),
                    (int) (top[0] / w) << 16 | (int) (top[1] / w) << 8 | (int) (top[2] / w)};
        } catch (Exception e) {
            return new int[]{512, 512, 0, 0};
        }
    }
}
