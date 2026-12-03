package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/**
 * Buffers that draw only what is on one side of a plane: every quad put in them is cut along it, and what of it is on
 * the other side is left out. For the OMORI going in at its WHITE DOOR (client/DefeatClient.throughDoor; dragged in
 * through its doorway by the red hand, or fallen into the one lying under it): all that is drawn of it (its model, its
 * limbs that bend, what it holds) is put in these while it goes in, so that nothing of it is seen past its doorway from
 * wherever one looks, and nothing else is touched. (Hiding what is behind the doorway by writing how far off it is, with
 * nothing drawn, hid as well whatever else is drawn later in a frame and happens to lie behind it: water, clouds, the
 * door itself seen from its back.)
 */
public final class CutBuffers implements MultiBufferSource {

    /** A vertex's parts, besides where it is. */
    private static final int COLOR = 1, UV = 2, OVERLAY = 4, LIGHT = 8, NORMAL = 16;

    private final MultiBufferSource into;
    /** Drawn: where {@code nx * x + ny * y + nz * z >= far} (as vertices are put in buffers: from the camera, the world's own way round). */
    private final float nx, ny, nz, far;

    /** {@code at}: a point of the plane, from the camera; {@code kept}: the way from it that is drawn. */
    public CutBuffers(MultiBufferSource into, Vec3 at, Vec3 kept) {
        this.into = into;
        Vec3 n = kept.normalize();
        nx = (float) n.x;
        ny = (float) n.y;
        nz = (float) n.z;
        far = (float) at.dot(n);
    }

    @Override
    public VertexConsumer getBuffer(RenderType type) {
        VertexConsumer to = into.getBuffer(type);
        return type.mode() == VertexFormat.Mode.QUADS ? new Cut(to, type.format()) : to;
    }

    /** What is put in a buffer, a quad at a time: cut, and passed on. */
    private final class Cut implements VertexConsumer {
        private final VertexConsumer to;
        /** Which parts a vertex of this buffer has: it is whole once it has been given them all. */
        private final int wanted;
        private final float[] x = new float[4], y = new float[4], z = new float[4], u = new float[4], v = new float[4];
        private final float[] normalX = new float[4], normalY = new float[4], normalZ = new float[4];
        private final int[] color = new int[4], overlay = new int[4], light = new int[4];
        /** How many of the quad's vertices have been begun, and which parts the last of them has been given. */
        private int count, given;
        /** The quad as it is left by the cut (a corner cut off a quad leaves five). */
        private final float[] ox = new float[8], oy = new float[8], oz = new float[8], ou = new float[8], ov = new float[8];
        private final int[] ocolor = new int[8], from = new int[8];

        Cut(VertexConsumer to, VertexFormat format) {
            this.to = to;
            wanted = (format.contains(VertexFormatElement.COLOR) ? COLOR : 0) | (format.contains(VertexFormatElement.UV0) ? UV : 0)
                    | (format.contains(VertexFormatElement.UV1) ? OVERLAY : 0) | (format.contains(VertexFormatElement.UV2) ? LIGHT : 0)
                    | (format.contains(VertexFormatElement.NORMAL) ? NORMAL : 0);
        }

        @Override
        public VertexConsumer addVertex(float vx, float vy, float vz) {
            if (count == 4) {
                // (The last one never got all its parts: as it is.)
                done();
            }
            int i = count++;
            x[i] = vx;
            y[i] = vy;
            z[i] = vz;
            u[i] = 0;
            v[i] = 0;
            color[i] = -1;
            overlay[i] = OverlayTexture.NO_OVERLAY;
            light[i] = LightTexture.FULL_BRIGHT;
            normalX[i] = 0;
            normalY[i] = 1;
            normalZ[i] = 0;
            given = 0;
            whole();
            return this;
        }

        @Override
        public void addVertex(float vx, float vy, float vz, int argb, float tu, float tv, int packedOverlay, int packedLight, float nX, float nY,
                              float nZ) {
            if (count == 4) {
                done();
            }
            int i = count++;
            x[i] = vx;
            y[i] = vy;
            z[i] = vz;
            u[i] = tu;
            v[i] = tv;
            color[i] = argb;
            overlay[i] = packedOverlay;
            light[i] = packedLight;
            normalX[i] = nX;
            normalY[i] = nY;
            normalZ[i] = nZ;
            given = wanted;
            whole();
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            if (count > 0) {
                color[count - 1] = (alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255;
                given |= COLOR;
                whole();
            }
            return this;
        }

        @Override
        public VertexConsumer setUv(float tu, float tv) {
            if (count > 0) {
                u[count - 1] = tu;
                v[count - 1] = tv;
                given |= UV;
                whole();
            }
            return this;
        }

        @Override
        public VertexConsumer setUv1(int tu, int tv) {
            if (count > 0) {
                overlay[count - 1] = tu & 0xFFFF | (tv & 0xFFFF) << 16;
                given |= OVERLAY;
                whole();
            }
            return this;
        }

        @Override
        public VertexConsumer setUv2(int tu, int tv) {
            if (count > 0) {
                light[count - 1] = tu & 0xFFFF | (tv & 0xFFFF) << 16;
                given |= LIGHT;
                whole();
            }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float nX, float nY, float nZ) {
            if (count > 0) {
                normalX[count - 1] = nX;
                normalY[count - 1] = nY;
                normalZ[count - 1] = nZ;
                given |= NORMAL;
                whole();
            }
            return this;
        }

        /** The quad's fourth vertex has all its parts: the quad is done. */
        private void whole() {
            if (count == 4 && (given & wanted) == wanted) {
                done();
            }
        }

        /** The quad that has been put in: what of it is on the side that is drawn, passed on. */
        private void done() {
            count = 0;
            float s0 = side(0), s1 = side(1), s2 = side(2), s3 = side(3);
            if (s0 < 0 && s1 < 0 && s2 < 0 && s3 < 0) {
                return;
            }
            if (s0 >= 0 && s1 >= 0 && s2 >= 0 && s3 >= 0) {
                for (int i = 0; i < 4; i++) {
                    to.addVertex(x[i], y[i], z[i], color[i], u[i], v[i], overlay[i], light[i], normalX[i], normalY[i], normalZ[i]);
                }
                return;
            }
            // Round it: each corner on the side that is drawn stays, and where an edge goes through the plane there is a
            // new one.
            float[] s = {s0, s1, s2, s3};
            int n = 0;
            for (int i = 0; i < 4 && n < 7; i++) {
                int j = i + 1 & 3;
                if (s[i] >= 0) {
                    ox[n] = x[i];
                    oy[n] = y[i];
                    oz[n] = z[i];
                    ou[n] = u[i];
                    ov[n] = v[i];
                    ocolor[n] = color[i];
                    from[n++] = i;
                }
                if (s[i] >= 0 != s[j] >= 0) {
                    float f = s[i] / (s[i] - s[j]);
                    ox[n] = x[i] + (x[j] - x[i]) * f;
                    oy[n] = y[i] + (y[j] - y[i]) * f;
                    oz[n] = z[i] + (z[j] - z[i]) * f;
                    ou[n] = u[i] + (u[j] - u[i]) * f;
                    ov[n] = v[i] + (v[j] - v[i]) * f;
                    ocolor[n] = between(color[i], color[j], f);
                    from[n++] = s[i] >= 0 ? i : j;
                }
            }
            // What is left, as quads again (three corners: the last one twice).
            for (int k = 1; k + 1 < n; k += 2) {
                put(0);
                put(k);
                put(k + 1);
                put(Math.min(k + 2, n - 1));
            }
        }

        /** How far on the side that is drawn a vertex of the quad is (negative: on the other). */
        private float side(int i) {
            return nx * x[i] + ny * y[i] + nz * z[i] - far;
        }

        private void put(int k) {
            int i = from[k];
            to.addVertex(ox[k], oy[k], oz[k], ocolor[k], ou[k], ov[k], overlay[i], light[i], normalX[i], normalY[i], normalZ[i]);
        }
    }

    /** A colour between two (ARGB), {@code f} of the way from the first to the second. */
    private static int between(int a, int b, float f) {
        if (a == b) {
            return a;
        }
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int from = a >>> shift & 255, to = b >>> shift & 255;
            out |= (Math.round(from + (to - from) * f) & 255) << shift;
        }
        return out;
    }
}
