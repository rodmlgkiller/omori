package com.omori.omorimod.client.glitch;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * What a glitch's halves are drawn through: the quads that come in (a Minecraft model's, OMORI's drawing's) cut by
 * planes into the bands of the glitch's that belong to that half, each band torn and moved as the glitch is now,
 * then sent on. Cut and moved in the glitch's own space (its feet at 0, turned with its body: {@link #begin}), whatever
 * the model's own moves inside it.
 * <ul>
 *     <li>Bands: along {@code axis}, split at {@code cuts}; band i belongs to half (first + i) % 2; {@code keep} is the
 *     half drawn (-1: all of it).</li>
 *     <li>Tears: slices of height (its y) moved sideways (at most one tear at any height).</li>
 *     <li>Spread: each band moved along the axis by its place (coming apart).</li>
 *     <li>Drop: that share of quads left out (falling to bits, or coming together).</li>
 * </ul>
 */
final class CutConsumer implements VertexConsumer {

    private static final int X = 0, Y = 1, Z = 2, LX = 3, LY = 4, LZ = 5, U = 6, V = 7, A = 8, R = 9, G = 10, B = 11, NX = 12, NY = 13, NZ = 14, SIZE = 15;
    private static final int MAX_TEARS = 8;

    private VertexConsumer out;
    private final Matrix4f toLocal = new Matrix4f(), toView = new Matrix4f();
    private final Vector3f axis = new Vector3f(1, 0, 0), offset = new Vector3f();
    private float[] cuts = new float[0];
    private int keep = -1, first;
    private float spread;
    private int tears;
    private final float[] tearLo = new float[MAX_TEARS], tearHi = new float[MAX_TEARS], tearDx = new float[MAX_TEARS], tearDz = new float[MAX_TEARS];
    private float drop;
    private int dropSalt, quadIndex;
    private float tintR = 1, tintG = 1, tintB = 1, tintA = 1;
    private int light = -1;
    private float shiftX, shiftY, shiftZ;

    private final float[][] in = new float[4][SIZE];
    private final int[] inOverlay = new int[4], inLight = new int[4];
    private int count;
    private final float[][] polyA = poly(), polyB = poly(), polyC = poly(), polyD = poly();

    private static float[][] poly() {
        return new float[16][SIZE];
    }

    /** The glitch's own space: where things are drawn from now on are cut and moved in it. */
    void begin(Matrix4f localToView) {
        toView.set(localToView);
        toLocal.set(localToView).invert();
        quadIndex = 0;
    }

    void bands(Vector3f axis, float[] cuts, int first, int keep) {
        this.axis.set(axis);
        this.cuts = cuts;
        this.first = first;
        this.keep = keep;
    }

    void spread(float spread) {
        this.spread = spread;
    }

    /** Tears: {lo, hi, dx, dz} each, by height, not overlapping. */
    void tears(float[][] tears) {
        this.tears = Math.min(tears.length, MAX_TEARS);
        for (int i = 0; i < this.tears; i++) {
            tearLo[i] = tears[i][0];
            tearHi[i] = tears[i][1];
            tearDx[i] = tears[i][2];
            tearDz[i] = tears[i][3];
        }
    }

    void drop(float share, int salt) {
        drop = share;
        dropSalt = salt;
    }

    void tint(float r, float g, float b, float a) {
        tintR = r;
        tintG = g;
        tintB = b;
        tintA = a;
    }

    /** Light for all of it (-1: as it comes). */
    void light(int light) {
        this.light = light;
    }

    /** All of it moved by that much (the glitch's space), after it is cut. */
    void shift(float x, float y, float z) {
        shiftX = x;
        shiftY = y;
        shiftZ = z;
    }

    /** From now on, sends what is drawn to {@code out}. */
    CutConsumer to(VertexConsumer out) {
        this.out = out;
        count = 0;
        return this;
    }

    /** The last quad sent on (to call when done drawing into it). */
    void finish() {
        if (count == 4) {
            flushQuad();
        }
        count = 0;
    }

    // ---------------------------------------------------------------- VertexConsumer

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (count == 4) {
            flushQuad();
        }
        float[] v = in[count];
        v[X] = x;
        v[Y] = y;
        v[Z] = z;
        v[LX] = toLocal.m00() * x + toLocal.m10() * y + toLocal.m20() * z + toLocal.m30();
        v[LY] = toLocal.m01() * x + toLocal.m11() * y + toLocal.m21() * z + toLocal.m31();
        v[LZ] = toLocal.m02() * x + toLocal.m12() * y + toLocal.m22() * z + toLocal.m32();
        v[A] = v[R] = v[G] = v[B] = 255;
        inOverlay[count] = 0;
        inLight[count] = 0xF000F0;
        count++;
        return this;
    }

    @Override
    public VertexConsumer setColor(int r, int g, int b, int a) {
        float[] v = in[count - 1];
        v[R] = r;
        v[G] = g;
        v[B] = b;
        v[A] = a;
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        in[count - 1][U] = u;
        in[count - 1][V] = v;
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        inOverlay[count - 1] = u & 0xFFFF | v << 16;
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        inLight[count - 1] = u & 0xFFFF | v << 16;
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        float[] v = in[count - 1];
        v[NX] = x;
        v[NY] = y;
        v[NZ] = z;
        return this;
    }

    // ---------------------------------------------------------------- cutting

    private void flushQuad() {
        count = 0;
        int index = quadIndex++;
        if (drop > 0 && hash(index, dropSalt) < drop) {
            return;
        }
        int n = cuts.length;
        if (keep < 0 || n == 0) {
            if (keep < 0 || keep == first) {
                tear(in, 4, 0);
            }
            return;
        }
        for (int band = 0; band <= n; band++) {
            if ((first + band) % 2 != keep) {
                continue;
            }
            float[][] src = in;
            int m = 4;
            if (band > 0) {
                m = clip(src, m, polyA, axis.x, axis.y, axis.z, cuts[band - 1], 1);
                src = polyA;
            }
            if (band < n && m >= 3) {
                m = clip(src, m, polyB, axis.x, axis.y, axis.z, cuts[band], -1);
                src = polyB;
            }
            if (m >= 3) {
                tear(src, m, spread * (band - n / 2F));
            }
        }
    }

    /** The polygon cut at the tears' heights, each piece moved as its tear (and its band's spread). */
    private void tear(float[][] poly, int m, float shift) {
        if (tears == 0) {
            emit(poly, m, axis.x * shift, axis.y * shift, axis.z * shift);
            return;
        }
        float below = Float.NEGATIVE_INFINITY;
        for (int t = 0; t <= tears; t++) {
            float above = t < tears ? tearLo[t] : Float.POSITIVE_INFINITY;
            piece(poly, m, below, above, axis.x * shift, axis.y * shift, axis.z * shift);
            if (t < tears) {
                piece(poly, m, tearLo[t], tearHi[t], tearDx[t] + axis.x * shift, axis.y * shift, tearDz[t] + axis.z * shift);
                below = tearHi[t];
            }
        }
    }

    private void piece(float[][] poly, int m, float lo, float hi, float dx, float dy, float dz) {
        float[][] src = poly;
        if (lo != Float.NEGATIVE_INFINITY) {
            m = clip(src, m, polyC, 0, 1, 0, lo, 1);
            src = polyC;
        }
        if (hi != Float.POSITIVE_INFINITY && m >= 3) {
            m = clip(src, m, polyD, 0, 1, 0, hi, -1);
            src = polyD;
        }
        if (m >= 3) {
            emit(src, m, dx, dy, dz);
        }
    }

    /** Keeps the part of src where sign * (axis . local - c) >= 0, into dst; its number of corners. */
    private static int clip(float[][] src, int n, float[][] dst, float ax, float ay, float az, float c, float sign) {
        int m = 0;
        for (int i = 0; i < n && m < 15; i++) {
            float[] p = src[i], q = src[(i + 1) % n];
            float dp = sign * (ax * p[LX] + ay * p[LY] + az * p[LZ] - c);
            float dq = sign * (ax * q[LX] + ay * q[LY] + az * q[LZ] - c);
            if (dp >= 0) {
                System.arraycopy(p, 0, dst[m++], 0, SIZE);
            }
            if ((dp >= 0) != (dq >= 0)) {
                float t = dp / (dp - dq);
                float[] o = dst[m++];
                for (int k = 0; k < SIZE; k++) {
                    o[k] = p[k] + (q[k] - p[k]) * t;
                }
            }
        }
        return m;
    }

    /** The polygon sent on as quads (a fan), moved by (dx, dy, dz) of the glitch's space. */
    private void emit(float[][] poly, int m, float dx, float dy, float dz) {
        toView.transformDirection(dx + shiftX, dy + shiftY, dz + shiftZ, offset);
        int overlay = inOverlay[0], lit = light >= 0 ? light : inLight[0];
        for (int i = 1; i + 1 < m; i += 2) {
            put(poly[0], overlay, lit);
            put(poly[i], overlay, lit);
            put(poly[i + 1], overlay, lit);
            put(poly[i + 2 < m ? i + 2 : i + 1], overlay, lit);
        }
    }

    private void put(float[] v, int overlay, int lit) {
        int colour = (int) (v[A] * tintA) << 24 | (int) (v[R] * tintR) << 16 | (int) (v[G] * tintG) << 8 | (int) (v[B] * tintB);
        out.addVertex(v[X] + offset.x, v[Y] + offset.y, v[Z] + offset.z, colour, v[U], v[V], overlay, lit, v[NX], v[NY], v[NZ]);
    }

    /** 0 to 1, the same for the same numbers. */
    static float hash(int a, int b) {
        int h = a * 0x9E3779B1 ^ b * 0x85EBCA77;
        h ^= h >>> 15;
        h *= 0x2C1B3C6D;
        h ^= h >>> 12;
        h *= 0x297A2D39;
        h ^= h >>> 15;
        return (h >>> 8) / (float) (1 << 24);
    }
}
