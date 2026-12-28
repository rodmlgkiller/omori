package com.omori.omorimod.client.something;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.OmoriMod;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.CutOutSprites;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * BASIL's SOMETHING as a model (the user, 2026-12-28: "podrias hacer un modelo de esta criatura en minecraft", with
 * OMORI's drawing of it grown whole and its picture with BASIL; "el something que quiero que hagas es el de basil no el
 * de sunny"): the creature of OMORI's drawing ($BS_BASIL_SOMETHING_GROW) built whole, of cubes, as the mod's other
 * creatures of cubes are, its face OMORI's own drawing given thickness (tools/something/BasilSomethingArt):
 * <ul>
 * <li>a mass of lumps where the drawing's tendrils knot together, black-blue as in the picture with BASIL;</li>
 * <li>on its front, the mouth as drawn: a long wedge, open at its left, hinged at its right, its roof stepping down
 * towards the hinge, the upper teeth hanging from it, the lower jaw a slab with its teeth standing on it, which chews
 * slowly and snaps shut now and then; the big fang at its upper left;</li>
 * <li>the eyes as drawn, the slanted one past the mouth's left end, the other over the mouth, blinking now and then;</li>
 * <li>the tendrils: long bundles out of each side, fanning out as in the drawing but all round (before and behind it
 * too), some up and back as in the picture, some down to the ground, each forking towards its end, all writhing.</li>
 * </ul>
 * Laid out in the drawing's own pixels (x the drawing's, y down as the drawing's, z towards whoever looks at its face;
 * the drawing's row {@link #FOOT} at its feet), the pose given in those units: 1 = a pixel.
 */
final class BasilSomethingModel {

    static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(OmoriMod.MOD_ID, "textures/entity/basil_something.png");
    private static final int ATLAS_W = 128, ATLAS_H = 128;
    /** The drawing's column at its middle, and its row standing at its feet. */
    static final float MIDDLE = 240, FOOT = 176;

    static final int MASS = 0x161642, MASS_DARK = 0x0C0C26, KNOT = 0x10102F, GUM = 0x08081C, INSIDE = 0x030309;
    static final int LIMB = 0x14143E, LIMB_DARK = 0x0E0E2C, LIMB_TIP = 0x2C2C72;
    /** The teeth and the eyes stand this far before what they are on. */
    static final float PIECE = 2;

    /** Its mouth's hinge (the drawing's), where its rows of teeth meet. */
    private static final float HINGE_X = 288, HINGE_Y = 133;

    private final MultiBufferSource buffers;
    private final PoseStack pose;
    private final float time;
    private final int seed;
    /** How far its lower jaw hangs open now (radians about the hinge; less than 0 shut). */
    final float open;
    /** The ground's row (no tendril goes under it), and how much of each tendril is out (all of it: 1). */
    float ground = FOOT - 3, reach = 1;
    /** Its tendrils' colours (STRANGER's is blacker than the creature itself). */
    int limb = LIMB, limbDark = LIMB_DARK, limbTip = LIMB_TIP;
    /** What is being drawn: its cubes, then the pieces of the drawing (one buffer at a time: taking one ends the other). */
    VertexConsumer cubes, sprites;

    /** To draw at {@code time} (ticks); {@code seed} tells one from another. */
    BasilSomethingModel(MultiBufferSource buffers, PoseStack pose, float time, int seed) {
        this.buffers = buffers;
        this.pose = pose;
        this.time = time;
        this.seed = seed;
        // (Open as drawn, chewing slowly, shut now and then with a snap.)
        float open = 0.03F + 0.07F * sin(time * 0.075F + seed * 0.7F);
        float snapAt = (time + seed * 17) % 160;
        if (snapAt < 14) {
            open -= 0.26F * sin(snapAt / 14 * (float) Math.PI);
        }
        this.open = open;
    }

    /** The whole of it: first all of its cubes, then the pieces of OMORI's drawing. */
    void draw() {
        cubes = buffers.getBuffer(Cubes.type());
        tendrils();
        breathing(() -> {
            mass();
            mouthCubes();
        });
        sprites = buffers.getBuffer(RenderType.entityCutoutNoCull(ATLAS));
        breathing(() -> {
            mouthPieces();
            eyes();
        });
    }

    /** Draws {@code what} with the mass swelling a little about its middle, breathing. */
    private void breathing(Runnable what) {
        pose.pushPose();
        float breath = 1 + 0.015F * sin(time * 0.045F + seed);
        pose.translate(0, FOOT - 122, -4);
        pose.scale(breath, breath, breath);
        pose.translate(0, -(FOOT - 122), 4);
        what.run();
        pose.popPose();
    }

    /** Draws {@code what} on the lower jaw, turned about the hinge as open as it is. */
    private void jaw(Runnable what) {
        pose.pushPose();
        pose.translate(HINGE_X - MIDDLE, FOOT - HINGE_Y, 0);
        pose.mulPose(Axis.ZP.rotation(open));
        pose.translate(MIDDLE - HINGE_X, HINGE_Y - FOOT, 0);
        what.run();
        pose.popPose();
    }

    // ---------------------------------------------------------------- the mass

    /** Each lump: the drawing's x, y, z of its near low left corner and its far high right one. */
    private static final float[][] LUMPS = {
            // The knot behind the mouth, up to its roof's steps; left and right of the mouth; under it.
            {196, 96, -22, 300, 150, -6}, {196, 96, -6, 214, 150, 16}, {289, 96, -6, 300, 150, 16}, {214, 139, -6, 289, 150, 16},
            {214, 96, -6, 239, 109, 16}, {239, 96, -6, 264, 115, 16}, {264, 96, -6, 289, 121, 16},
            // Over it, under it, behind it.
            {210, 84, -14, 292, 100, 8}, {206, 146, -14, 296, 160, 8}, {200, 100, -40, 282, 145, -20}};
    /**
     * The knots the tendrils come out of: the big eye's at the left, the right one; and the bumps that make it a knot of
     * them and not a box: stepped up over it, stepped back behind it, out of its sides, under it, and a few on its front
     * round the face.
     */
    private static final float[][] KNOTS = {{178, 104, -18, 214, 146, 14}, {292, 100, -16, 322, 140, 10}, {230, 88, -26, 262, 98, -10},
            {284, 146, -20, 310, 158, 0}, {186, 92, -12, 206, 106, 4}, {296, 86, -10, 316, 102, 2}, {212, 152, -24, 240, 164, -8},
            {218, 76, -12, 284, 84, 4}, {232, 70, -8, 270, 76, 0}, {206, 80, -2, 222, 88, 10}, {278, 78, -16, 296, 86, -4},
            {210, 96, -52, 270, 140, -40}, {226, 106, -60, 254, 130, -52}, {170, 112, -12, 178, 138, 6}, {322, 108, -10, 332, 132, 4},
            {220, 158, -10, 282, 166, 2}, {196, 150, 14, 220, 160, 22}, {284, 92, 14, 300, 104, 22}, {262, 146, 14, 290, 158, 20},
            {176, 96, -30, 200, 112, -16}, {300, 136, -28, 320, 150, -12}};

    private void mass() {
        for (int i = 0; i < LUMPS.length; i++) {
            float[] l = LUMPS[i];
            box(l[0], l[1], l[2], l[3], l[4], l[5], i >= 7 ? MASS_DARK : MASS);
        }
        for (float[] k : KNOTS) {
            box(k[0], k[1], k[2], k[3], k[4], k[5], KNOT);
        }
    }

    // ---------------------------------------------------------------- the mouth

    /** The mouth's roof, stepping down towards the hinge: each step's left, right, the roof's row there (the drawing's). */
    private static final float[][] ROOF = {{214, 239, 113}, {239, 264, 119}, {264, 289, 125}};

    /** The mouth's roof and its black inside, stepping down to the hinge; the lower jaw, a slab, turned as open as it is. */
    private void mouthCubes() {
        for (float[] s : ROOF) {
            box(s[0], s[2] - 4, -2, s[1], s[2], 16, GUM);
            box(s[0], s[2], -6, s[1], 139, 14, INSIDE);
        }
        jaw(() -> {
            box(212, 133, -4, 290, 147, 18, MASS);
            box(214, 131, -2, 288, 134, 17, GUM);
            box(222, 147, -8, 280, 158, 12, MASS_DARK);
        });
    }

    /** Its teeth as drawn: the upper ones (the atlas's 76 x 28 at (0, 32): the mouth's box) hanging from the roof, the fang; the lower ones (76 x 16 at (0, 64)) standing on the jaw. */
    private void mouthPieces() {
        piece(0, 32, 76, 28, 251, 140, 16 + PIECE + 1, 1);
        piece(64, 0, 8, 8, 210, 118, 16 + PIECE + 1, 1);
        jaw(() -> piece(0, 64, 76, 16, 251, 140, 18 + PIECE + 1, 1));
    }

    // ---------------------------------------------------------------- the eyes

    private void eyes() {
        // Over the mouth, lying: the atlas's 25 x 11 at (0, 0); past the mouth's left end, slanted: 16 x 26 at (32, 0).
        piece(0, 0, 25, 11, 223.5F, 111, 16 + PIECE / 2, blink(97, 0));
        piece(32, 0, 16, 26, 197, 141, 14 + PIECE / 2, blink(113, 40));
    }

    /** 1 open, 0 shut: a blink of 6 ticks every {@code every}, from {@code at}. */
    float blink(int every, int at) {
        float in = (time + at + seed * 13) % every;
        return in < 6 ? Math.max(0.08F, Math.abs(in - 3) / 3) : 1;
    }

    /**
     * A piece of the atlas ({@code w} x {@code h} at ({@code u}, {@code v})) given thickness, its bottom's middle at the
     * drawing's ({@code x}, {@code y}), standing at {@code z}, facing whoever looks; {@code lid} of its height (about its
     * middle: an eye's blink).
     */
    private void piece(int u, int v, int w, int h, float x, float y, float z, float lid) {
        pose.pushPose();
        pose.translate(x - MIDDLE, FOOT - y + h / 2F, z);
        pose.scale(1, lid, 1);
        pose.translate(0, -h / 2F, 0);
        CutOutSprites.draw(sprites, pose, ATLAS, ATLAS_W, ATLAS_H, u, v, w, h, PIECE, 0xFFFFFFFF);
        pose.popPose();
    }

    // ---------------------------------------------------------------- the tendrils

    /**
     * Each tendril's way, the drawing's (x, y, z) of its root in a knot, of a point on its way and of its end; then how
     * thick at its root. Out of the left knot (the big eye's), fanning out as the drawing's bundle does, before and
     * behind it as well; out of the right one the same, turned round; up out of its top as in the picture with BASIL,
     * back out of its back, down to the ground and along it.
     */
    private static final float[][] WAYS = {
            {184, 108, -10, 110, 60, -24, 6, 14, -36, 14}, {186, 116, 4, 100, 84, 22, 2, 48, 42, 15}, {184, 124, -14, 96, 104, -46, 10, 78, -80, 13},
            {182, 130, 8, 90, 124, 14, 0, 112, 18, 16}, {184, 138, -4, 104, 148, 30, 8, 152, 62, 14}, {186, 142, 10, 110, 170, -10, 14, 186, -36, 13},
            {184, 120, -2, 92, 160, 18, 4, 212, 30, 12}, {188, 112, 12, 120, 70, 50, 20, 34, 86, 11}, {182, 134, -16, 96, 120, -62, 12, 104, -108, 12},
            {296, 108, -10, 370, 60, -24, 474, 16, -40, 14}, {294, 116, 4, 380, 86, 22, 478, 50, 46, 15}, {296, 124, -14, 384, 102, -46, 470, 76, -84, 13},
            {298, 130, 8, 390, 126, 14, 480, 110, 14, 16}, {296, 138, -4, 376, 146, 30, 472, 154, 66, 14}, {294, 142, 10, 370, 172, -10, 466, 184, -32, 13},
            {296, 120, -2, 388, 162, 18, 476, 214, 26, 12}, {292, 112, 12, 360, 72, 50, 460, 32, 90, 11}, {298, 134, -16, 384, 122, -62, 468, 106, -104, 12},
            {222, 86, -6, 206, 40, -22, 188, -8, -40, 13}, {248, 84, 2, 256, 36, 10, 264, -16, 14, 14}, {270, 88, -8, 286, 44, -26, 302, -2, -46, 12},
            {236, 86, -14, 232, 46, 6, 226, 2, 34, 11},
            {230, 110, -38, 214, 92, -76, 200, 70, -118, 13}, {258, 126, -40, 274, 112, -82, 290, 96, -126, 13}, {244, 140, -36, 246, 152, -70, 246, 160, -106, 11},
            {224, 158, -4, 208, 172, 12, 192, 175, 40, 12}, {256, 160, 2, 262, 173, -20, 268, 175, -56, 12}, {280, 156, -6, 300, 171, 6, 322, 175, 30, 11}};
    private static final int PARTS = 12;

    private void tendrils() {
        for (int l = 0; l < WAYS.length; l++) {
            float[] w = WAYS[l];
            float[][] way = {{w[0], w[1], w[2]}, {w[3], w[4], w[5]}, {w[6], w[7], w[8]}};
            tendril(way, w[9], l * 7 + seed, true);
        }
    }

    /** A tendril along {@code way} (the drawing's), {@code thick} at its root, tapering, writhing; forking towards its end. */
    void tendril(float[][] way, float thick, int seed, boolean forks) {
        Vector3f last = null, lastDir = null;
        for (int i = 0; i <= PARTS; i++) {
            float u = i / (float) PARTS;
            if (u > reach) {
                break;
            }
            Vector3f at = along(way, u);
            at.add(writhe(u, seed, 0), writhe(u, seed, 1), writhe(u, seed, 2));
            // (Never under the ground it stands on: a tip that dived through it would show as a loose piece.)
            at.y = Math.min(at.y, ground);
            if (last != null) {
                float t0 = thick * (1 - 0.78F * (i - 1F) / PARTS), t1 = thick * (1 - 0.78F * u);
                stick(last, at, t0, t1, u > 0.72F ? limbTip : i % 4 == 2 ? limbDark : limb);
                lastDir = new Vector3f(at).sub(last);
                if (forks && (i == 7 || i == 10)) {
                    fork(at, lastDir, way, t1, seed * 31 + i, i == 7 ? 0.3F : 0.2F);
                }
            }
            last = at;
        }
    }

    /** A short branch off {@code at}, going on the way {@code dir} but turned aside, {@code share} as long as the way. */
    private void fork(Vector3f at, Vector3f dir, float[][] way, float thick, int seed, float share) {
        Vector3f root = along(way, 0), end = along(way, 1);
        float length = end.distance(root) * share;
        Vector3f d = new Vector3f(dir).normalize();
        Vector3f side = Math.abs(d.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(-d.z, 0, d.x).normalize();
        Vector3f up = new Vector3f(d).cross(side).normalize();
        float turn = (hash(seed, 1) - 0.5F) * 1.6F, lift = (hash(seed, 2) - 0.5F) * 1.2F;
        Vector3f to = new Vector3f(d).add(side.mul(turn)).add(up.mul(lift)).normalize().mul(length);
        float[][] branch = {{at.x, at.y, at.z}, {at.x + to.x * 0.5F + side.x * 0.1F * length, at.y + to.y * 0.5F, at.z + to.z * 0.5F}, {at.x + to.x, at.y + to.y, at.z + to.z}};
        tendril(branch, thick * 0.8F, seed, false);
    }

    /** How far a point {@code u} of the way along a tendril is moved now, on each axis: more the farther out. */
    private float writhe(float u, int seed, int axis) {
        float amount = 2 + 9 * u * u;
        float slow = sin(time * 0.05F + seed * 1.7F + axis * 2.1F + u * 4.5F), quick = sin(time * 0.11F + seed * 0.9F + axis * 1.3F - u * 7);
        return amount * (0.7F * slow + 0.3F * quick) + (hash(seed, axis * 7 + Math.round(u * PARTS)) - 0.5F) * 3 * u;
    }

    // ---------------------------------------------------------------- how it is drawn

    /** A cuboid of the drawing's: from its near low left corner to its far high right one, 0xRRGGBB. */
    void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        Cubes.box(cubes, pose, x0 - MIDDLE, FOOT - y1, z0, x1 - MIDDLE, FOOT - y0, z1, rgb);
    }

    /** A square stick from {@code a} to {@code b} (the drawing's), {@code ta} across at {@code a}, {@code tb} at {@code b}. */
    void stick(Vector3f a, Vector3f b, float ta, float tb, int rgb) {

        Vector3f from = new Vector3f(a.x - MIDDLE, FOOT - a.y, a.z), to = new Vector3f(b.x - MIDDLE, FOOT - b.y, b.z);
        Vector3f d = new Vector3f(to).sub(from);
        if (d.lengthSquared() < 1e-6F) {
            return;
        }
        d.normalize();
        Vector3f s = Math.abs(d.y) > 0.9F ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0);
        s.cross(d).normalize();
        Vector3f u = new Vector3f(d).cross(s).normalize();
        // (Its ends a little past each other: no gaps where it bends.)
        from.sub(d.x * ta * 0.3F, d.y * ta * 0.3F, d.z * ta * 0.3F);
        to.add(d.x * tb * 0.3F, d.y * tb * 0.3F, d.z * tb * 0.3F);
        Vector3f[] p = ring(from, s, u, ta / 2), q = ring(to, s, u, tb / 2);
        for (int i = 0; i < 4; i++) {
            int j = (i + 1) % 4;
            Vector3f normal = new Vector3f(p[i]).add(p[j]).mul(0.5F).sub(from).normalize();
            quad(rgb, normal, p[i], p[j], q[j], q[i]);
        }
        quad(rgb, new Vector3f(d).negate(), p[3], p[2], p[1], p[0]);
        quad(rgb, d, q[0], q[1], q[2], q[3]);
    }

    private static Vector3f[] ring(Vector3f at, Vector3f s, Vector3f u, float r) {
        return new Vector3f[]{new Vector3f(at).add(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).add(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).sub(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r),
                new Vector3f(at).add(s.x * r, s.y * r, s.z * r).sub(u.x * r, u.y * r, u.z * r)};
    }

    /** A face of a stick, shaded by the way it looks as Minecraft's blocks are (its top whole, its underside darkest). */
    private void quad(int rgb, Vector3f normal, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        float up = Math.max(0, normal.y), down = Math.max(0, -normal.y);
        float k = up * up + 0.55F * down * down + 0.82F * normal.z * normal.z + 0.68F * normal.x * normal.x;
        int argb = 0xFF000000;
        for (int shift = 0; shift <= 16; shift += 8) {
            argb |= Math.min(255, Math.round((rgb >> shift & 255) * k)) << shift;
        }
        Cubes.face(cubes, pose, argb, a.x, a.y, a.z, b.x, b.y, b.z, c.x, c.y, c.z, d.x, d.y, d.z);
    }

    /** A point {@code u} (0 to 1) of the way along the points {@code way}, smoothly (Catmull-Rom). */
    static Vector3f along(float[][] way, float u) {

        int n = way.length - 1;
        float f = Math.min(n - 1e-4F, Math.max(0, u * n));
        int i = (int) f;
        float t = f - i;
        float[] a = way[Math.max(0, i - 1)], b = way[i], c = way[i + 1], d = way[Math.min(n, i + 2)];
        Vector3f out = new Vector3f();
        for (int k = 0; k < 3; k++) {
            float v = 0.5F * (2 * b[k] + (-a[k] + c[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (-a[k] + 3 * b[k] - 3 * c[k] + d[k]) * t * t * t);
            out.setComponent(k, v);
        }
        return out;
    }

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    /** Steady, 0 to 1, of two numbers. */
    private static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }
}
