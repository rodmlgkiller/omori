package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Arrays;

/**
 * An OMORI drawing made solid: each pixel a column through it, thicker the further in from its outline (rounded,
 * as if blown up, in a few steps), the drawing on its front and back, each pixel's colour on its sides. Its front
 * faces -z (where the glitch looks), its feet at y 0, in the picture's pixels (x 0 in its middle; the picture's left on
 * +x, as seen from the front).
 * <p>
 * Few quads: each step's front (and back) is one quad over all of the drawing, showing only the pixels at least that
 * deep (its own picture in {@link #atlas}: the drawing, then one picture a step, under each other); the steps' sides
 * are runs of pixels.
 */
public final class VoxelSprite {

    /** Floats a quad: 4 corners (x, y, z, u, v), then its normal. */
    private static final int QUAD = 23;
    public final int width, height;
    /** How far it reaches in front of (and behind) its middle, in pixels. */
    final float halfDepth;
    /** Its picture: the drawing, then each step's (its pixels at least that deep), under each other. */
    public final NativeImage atlas;
    private final float[] quads;
    private final int count;

    private VoxelSprite(int width, int height, float halfDepth, NativeImage atlas, float[] quads, int count) {
        this.width = width;
        this.height = height;
        this.halfDepth = halfDepth;
        this.atlas = atlas;
        this.quads = quads;
        this.count = count;
    }

    /**
     * From a picture (its pixels with alpha 128 and up are solid): {@code halfDepth} pixels deep each way at its
     * thickest, rounded over {@code radius} pixels from its outline, in {@code levels} steps.
     */
    public static VoxelSprite of(NativeImage image, float halfDepth, float radius, int levels) {
        int w = image.getWidth(), h = image.getHeight();
        int[] level = levels(image, radius, levels);
        float[] depths = new float[levels + 1];
        for (int l = 0; l <= levels; l++) {
            depths[l] = halfDepth * l / levels;
        }
        NativeImage atlas = new NativeImage(w, h * (levels + 1), true);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = image.getPixelRGBA(x, y);
                atlas.setPixelRGBA(x, y, pixel);
                for (int l = 1; l <= level[y * w + x]; l++) {
                    atlas.setPixelRGBA(x, l * h + y, pixel);
                }
            }
        }
        Builder b = new Builder(w, h, levels + 1);
        // Each step's front and back.
        for (int l = 1; l <= levels; l++) {
            b.face(l, -depths[l], -1);
            b.face(l, depths[l], 1);
        }
        // Sides: between rows (a pixel and the one over it), then between columns.
        for (int y = 0; y <= h; y++) {
            int x = 0;
            while (x < w) {
                int over = y > 0 ? level[(y - 1) * w + x] : 0, under = y < h ? level[y * w + x] : 0;
                if (over == under) {
                    x++;
                    continue;
                }
                int x1 = x + 1;
                while (x1 < w && (y > 0 ? level[(y - 1) * w + x1] : 0) == over && (y < h ? level[y * w + x1] : 0) == under) {
                    x1++;
                }
                // The side belongs to the deeper pixel: the one over's bottom (facing down) or the one under's top.
                int row = over > under ? y - 1 : y;
                b.rowSide(x, x1, y, row, depths[Math.min(over, under)], depths[Math.max(over, under)], over > under ? -1 : 1);
                x = x1;
            }
        }
        for (int x = 0; x <= w; x++) {
            int y = 0;
            while (y < h) {
                int left = x > 0 ? level[y * w + x - 1] : 0, right = x < w ? level[y * w + x] : 0;
                if (left == right) {
                    y++;
                    continue;
                }
                int y1 = y + 1;
                while (y1 < h && (x > 0 ? level[y1 * w + x - 1] : 0) == left && (x < w ? level[y1 * w + x] : 0) == right) {
                    y1++;
                }
                int column = left > right ? x - 1 : x;
                // (The picture's right is the glitch's -x: the left pixel's right side faces -x.)
                b.columnSide(y, y1, x, column, depths[Math.min(left, right)], depths[Math.max(left, right)], left > right ? -1 : 1);
                y = y1;
            }
        }
        return new VoxelSprite(w, h, halfDepth, atlas, b.quads, b.count);
    }

    /** Each pixel's depth step (0: not there): by its distance to the outline, on a quarter circle. */
    private static int[] levels(NativeImage image, float radius, int levels) {
        int w = image.getWidth(), h = image.getHeight();
        float[] d = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                d[y * w + x] = (image.getPixelRGBA(x, y) >>> 24) >= 128 ? Float.MAX_VALUE : 0;
            }
        }
        // Distance to the nearest empty pixel (or the picture's edge), two passes of neighbours (1 and 1.41 away).
        final float diag = 1.4142135F;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = y * w + x;
                if (d[i] == 0) {
                    continue;
                }
                float best = Math.min(x == 0 || y == 0 ? 1 : d[i - w - 1] + diag, y == 0 ? 1 : d[i - w] + 1);
                best = Math.min(best, Math.min(x == w - 1 || y == 0 ? 1 : d[i - w + 1] + diag, x == 0 ? 1 : d[i - 1] + 1));
                d[i] = Math.min(d[i], best);
            }
        }
        for (int y = h - 1; y >= 0; y--) {
            for (int x = w - 1; x >= 0; x--) {
                int i = y * w + x;
                if (d[i] == 0) {
                    continue;
                }
                float best = Math.min(x == w - 1 || y == h - 1 ? 1 : d[i + w + 1] + diag, y == h - 1 ? 1 : d[i + w] + 1);
                best = Math.min(best, Math.min(x == 0 || y == h - 1 ? 1 : d[i + w - 1] + diag, x == w - 1 ? 1 : d[i + 1] + 1));
                d[i] = Math.min(d[i], best);
            }
        }
        int[] level = new int[w * h];
        for (int i = 0; i < w * h; i++) {
            if (d[i] > 0) {
                float t = Math.min(d[i], radius) / radius;
                float round = (float) Math.sqrt(1 - (1 - t) * (1 - t));
                level[i] = Math.max(1, Math.min(levels, (int) Math.ceil(round * levels)));
            }
        }
        return level;
    }

    /** Drawn with the pose as it is (its pixels as they are: scale it before), its colour, light and overlay. */
    public void render(PoseStack pose, VertexConsumer out, int light, int overlay, int colour) {
        Matrix4f m = pose.last().pose();
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (int q = 0; q < count; q++) {
            int o = q * QUAD;
            pose.last().transformNormal(quads[o + 20], quads[o + 21], quads[o + 22], n);
            for (int k = 0; k < 4; k++) {
                int i = o + k * 5;
                m.transformPosition(quads[i], quads[i + 1], quads[i + 2], p);
                out.addVertex(p.x, p.y, p.z, colour, quads[i + 3], quads[i + 4], overlay, light, n.x, n.y, n.z);
            }
        }
    }

    int quads() {
        return count;
    }

    private static final class Builder {
        private final int w, h, tiles;
        float[] quads = new float[QUAD * 256];
        int count;

        Builder(int w, int h, int tiles) {
            this.w = w;
            this.h = h;
            this.tiles = tiles;
        }

        private float x(float picX) {
            return w / 2F - picX;
        }

        private float y(float picY) {
            return h - picY;
        }

        /** v of the picture's row {@code picY} (fractional) in the atlas's {@code tile}. */
        private float v(int tile, float picY) {
            return (tile * h + picY) / (h * (float) tiles);
        }

        private void next() {
            if ((count + 1) * QUAD > quads.length) {
                quads = Arrays.copyOf(quads, quads.length * 2);
            }
        }

        private void corner(int k, float x, float y, float z, float u, float v) {
            int i = count * QUAD + k * 5;
            quads[i] = x;
            quads[i + 1] = y;
            quads[i + 2] = z;
            quads[i + 3] = u;
            quads[i + 4] = v;
        }

        private void normal(float nx, float ny, float nz) {
            int i = count * QUAD + 20;
            quads[i] = nx;
            quads[i + 1] = ny;
            quads[i + 2] = nz;
            count++;
        }

        /** A step's front (or back): all of the picture at depth z, showing that step's pixels. */
        void face(int tile, float z, float nz) {
            next();
            corner(0, x(0), y(0), z, 0, v(tile, 0));
            corner(1, x(0), y(h), z, 0, v(tile, h));
            corner(2, x(w), y(h), z, 1, v(tile, h));
            corner(3, x(w), y(0), z, 1, v(tile, 0));
            normal(0, 0, nz);
        }

        /** The sides along the line between rows at picture height y, pixels x0..x1, of row {@code row}, from depth z0 to z1. */
        void rowSide(int x0, int x1, int y, int row, float z0, float z1, float up) {
            float v = v(0, row + 0.5F), u0 = x0 / (float) w, u1 = x1 / (float) w;
            if (z0 == 0) {
                rowBand(x0, x1, y, -z1, z1, u0, u1, v, up);
            } else {
                rowBand(x0, x1, y, -z1, -z0, u0, u1, v, up);
                rowBand(x0, x1, y, z0, z1, u0, u1, v, up);
            }
        }

        private void rowBand(int x0, int x1, int y, float za, float zb, float u0, float u1, float v, float up) {
            next();
            corner(0, x(x0), y(y), za, u0, v);
            corner(1, x(x1), y(y), za, u1, v);
            corner(2, x(x1), y(y), zb, u1, v);
            corner(3, x(x0), y(y), zb, u0, v);
            normal(0, up, 0);
        }

        /** The sides along the line between columns at picture x, pixels y0..y1, of column {@code column}. */
        void columnSide(int y0, int y1, int x, int column, float z0, float z1, float side) {
            float u = (column + 0.5F) / w, v0 = v(0, y0), v1 = v(0, y1);
            if (z0 == 0) {
                columnBand(y0, y1, x, -z1, z1, u, v0, v1, side);
            } else {
                columnBand(y0, y1, x, -z1, -z0, u, v0, v1, side);
                columnBand(y0, y1, x, z0, z1, u, v0, v1, side);
            }
        }

        private void columnBand(int y0, int y1, int x, float za, float zb, float u, float v0, float v1, float side) {
            next();
            corner(0, x(x), y(y0), za, u, v0);
            corner(1, x(x), y(y1), za, u, v1);
            corner(2, x(x), y(y1), zb, u, v1);
            corner(3, x(x), y(y0), zb, u, v0);
            normal(side, 0, 0);
        }
    }
}
