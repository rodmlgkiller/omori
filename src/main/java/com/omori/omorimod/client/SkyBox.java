package com.omori.omorimod.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
 * A picture all round the camera, behind everything: BLACK SPACE's sequences' parallaxes.
 * <p>
 * {@link #draw}: on a box's sides, over and over at the maps' scale of 16 pixels a block (as it first was; still
 * PLAYGROUND's).
 * <p>
 * {@link #wide}: as the Vast Forest's sky is: once across each side of a big box (the user's, 2026-12-10: "que el
 * parallax no se vea como una caja"), scrolling as OMORI's does.
 * <p>
 * {@link #horizon}: a picture that is a view (a sky over a far wood, black under it) once up and down, its black at the
 * eye's height, never scrolled: WATERMELON's (the user's: "el degradado a negro se reinicia en bucle").
 */
public final class SkyBox {

    /** Half the box's side (blocks). */
    private static final float SIZE = 60;
    /** Half the wide box's side (the Vast Forest's sky's). */
    private static final float WIDE = 100;
    /** A ball's faces: so many round, so many from straight down to straight up. */
    private static final int AROUND = 48, UP = 24;
    private static final Map<ResourceLocation, RenderType> TYPES = new HashMap<>(), BLENDED = new HashMap<>();
    private static final Map<ResourceLocation, int[]> SIZES = new HashMap<>();
    /** For tests: which way the last picture was drawn (0 none since asked, 1 box, 2 dome, 3 horizon). */
    public static int lastForTests;

    private SkyBox() {
    }

    /** The picture, pixelsPerBlock its scale, moved along by (du, dv) pictures. */
    public static void draw(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, float pixelsPerBlock,
                            float du, float dv) {
        lastForTests = 1;
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        RenderType type = TYPES.computeIfAbsent(texture, RedSpaceRenderTypes::sky);
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        float s = SIZE, ru = 2 * s * pixelsPerBlock / size[0], rv = 2 * s * pixelsPerBlock / size[1];
        float u0 = du % 1, v0 = dv % 1, u1 = u0 + ru, v1 = v0 + rv;
        // Each side: its corners from bottom left, going round (seen from inside).
        float[][][] sides = {
                {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}},
                {{s, -s, s}, {-s, -s, s}, {-s, s, s}, {s, s, s}},
                {{-s, -s, s}, {-s, -s, -s}, {-s, s, -s}, {-s, s, s}},
                {{s, -s, -s}, {s, -s, s}, {s, s, s}, {s, s, -s}},
                {{-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}},
                {{-s, -s, s}, {s, -s, s}, {s, -s, -s}, {-s, -s, -s}}};
        for (float[][] p : sides) {
            c.addVertex(m, p[0][0], p[0][1], p[0][2]).setUv(u0, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, p[1][0], p[1][1], p[1][2]).setUv(u1, v1).setColor(0xFFFFFFFF);
            c.addVertex(m, p[2][0], p[2][1], p[2][2]).setUv(u1, v0).setColor(0xFFFFFFFF);
            c.addVertex(m, p[3][0], p[3][1], p[3][2]).setUv(u0, v0).setColor(0xFFFFFFFF);
        }
        buffers.endBatch(type);
    }

    /**
     * The picture on a big box's sides as the Vast Forest's sky is (client/NeighborsRoomEffects; the user's, 2026-12-10:
     * "que el parallax no se vea como una caja si no que se vea como en el [cielo del vasto forest]"): once across each
     * side, on round the four of them, its own proportions kept up and down; so big and so far that its sides are not
     * told apart. Moved along by (du, dv) pictures.
     */
    public static void wide(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, float du, float dv) {
        lastForTests = 2;
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        RenderType type = TYPES.computeIfAbsent(texture, RedSpaceRenderTypes::sky);
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        // (A small picture more than once across a side, or its pixels would be seen as big as blocks:         // Forest's sky's 1023 px a side.)
        int reps = Math.max(1, Math.round(512F / size[0]));
        float s = WIDE, rv = reps * (float) size[0] / size[1], u = du * reps % 1, v = dv * reps % 1;
        // The four sides, going round (seen from inside, each from its bottom left), then the top and the bottom.
        float[][][] sides = {
                {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}},
                {{s, -s, -s}, {s, -s, s}, {s, s, s}, {s, s, -s}},
                {{s, -s, s}, {-s, -s, s}, {-s, s, s}, {s, s, s}},
                {{-s, -s, s}, {-s, -s, -s}, {-s, s, -s}, {-s, s, s}},
                {{-s, s, -s}, {s, s, -s}, {s, s, s}, {-s, s, s}},
                {{-s, -s, s}, {s, -s, s}, {s, -s, -s}, {-s, -s, -s}}};
        for (int k = 0; k < sides.length; k++) {
            float[][] p = sides[k];
            float u0 = u + (k < 4 ? k * reps : 0), u1 = u0 + reps;
            c.addVertex(m, p[0][0], p[0][1], p[0][2]).setUv(u0, v + rv).setColor(0xFFFFFFFF);
            c.addVertex(m, p[1][0], p[1][1], p[1][2]).setUv(u1, v + rv).setColor(0xFFFFFFFF);
            c.addVertex(m, p[2][0], p[2][1], p[2][2]).setUv(u1, v).setColor(0xFFFFFFFF);
            c.addVertex(m, p[3][0], p[3][1], p[3][2]).setUv(u0, v).setColor(0xFFFFFFFF);
        }
        buffers.endBatch(type);
    }

    /**
     * A view round the camera: the picture once up and down, so many times round; the row of it that is its skyline's
     * foot ({@code footRow}, pixels down it) at the eye's height; over its top its top's own colour, under its foot black.
     */
    public static void horizon(PoseStack pose, MultiBufferSource.BufferSource buffers, ResourceLocation texture, int round, int footRow) {
        lastForTests = 3;
        int[] size = SIZES.computeIfAbsent(texture, SkyBox::size);
        float tall = 360F / round * size[1] / size[0], top = tall * footRow / size[1], bottom = top - tall;
        flat(pose, buffers, top - 1, 90, size[3], size[3]);
        flat(pose, buffers, -90, bottom + 1, 0, 0);
        RenderType type = BLENDED.computeIfAbsent(texture, RedSpaceRenderTypes::skyBlended);
        VertexConsumer c = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        int rows = 12;
        for (int j = 0; j < rows; j++) {
            float p0 = bottom + tall * j / rows, p1 = bottom + tall * (j + 1) / rows;
            // (Half a pixel in from its edges: the picture is not gone round into its other edge.)
            float v0 = Mth.clamp(1 - (float) j / rows, 0.5F / size[1], 1 - 0.5F / size[1]), v1 = Mth.clamp(1 - (float) (j + 1) / rows, 0.5F / size[1], 1 - 0.5F / size[1]);
            for (int i = 0; i < AROUND; i++) {
                float u0 = (float) i / AROUND * round, u1 = (float) (i + 1) / AROUND * round;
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
