package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Rose stems and what grows on them, gathered and then drawn a picture at a time: stems (textured boxes), thorns and
 * leaves (flat sprites), blue blooms (a little block under a head of flat petals). The bushes on the boards, the coils
 * round someone held and the frame before their eyes (client/stranger) are all made of these.
 */
final class RoseSprigs {

    private record Stem(Vec3 from, Vec3 to, double half, double twist, double along) {
    }

    private record Flat(Vec3 a, Vec3 b, Vec3 c, Vec3 d, Vec3 up) {
    }

    private record Bloom(Vec3 at, Vec3 face, double size, double turn, Vec3 up) {
    }

    private final List<Stem> stems = new ArrayList<>();
    private final List<Flat> thorns = new ArrayList<>(), leaves = new ArrayList<>();
    private final List<Bloom> blooms = new ArrayList<>();
    /** Dry ones (its second phase's): their dead wood, leaves and withered roses. */
    private final boolean dry;

    RoseSprigs() {
        this(false);
    }

    RoseSprigs(boolean dry) {
        this.dry = dry;
    }

    /** One piece of stem, {@code half} wide each way; {@code along}: how far along its whole stem it starts. */
    void stem(Vec3 from, Vec3 to, double half, double twist, double along) {
        stems.add(new Stem(from, to, half, twist, along));
    }

    /** A run of stem through {@code points[first..last]}, its picture carried on along it. */
    void run(Vec3[] points, int first, int last, double half) {
        double along = 0;
        for (int i = 0; i < first; i++) {
            along += points[i].distanceTo(points[i + 1]);
        }
        for (int i = first; i < last; i++) {
            stem(points[i], points[i + 1], half, i * 0.6, along);
            along += points[i].distanceTo(points[i + 1]);
        }
    }

    /** A thorn: its foot {@code base} to each side of {@code on}, its point {@code tip} out from it. */
    void thorn(Vec3 on, Vec3 base, Vec3 tip, Vec3 up) {
        thorns.add(new Flat(on.subtract(base).add(tip), on.add(base).add(tip), on.add(base), on.subtract(base), up));
    }

    /** A leaf from {@code on}, its point {@code tip} out from it, {@code half} wide to each side. */
    void leaf(Vec3 on, Vec3 tip, Vec3 half, Vec3 up) {
        leaves.add(new Flat(on.add(tip).subtract(half), on.add(tip).add(half), on.add(half), on.subtract(half), up));
    }

    /** A blue rose at {@code at}, {@code size} across, looking along {@code face}. */
    void bloom(Vec3 at, Vec3 face, double size, double turn, Vec3 up) {
        blooms.add(new Bloom(at, face.normalize(), size, turn, up));
    }

    /** All of it, a picture at a time, at the pose's place, tinted {@code tint}. */
    void draw(MultiBufferSource buffers, PoseStack.Pose pose, int tint, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(dry ? RosesRenderer.DRY_STEM : RosesRenderer.STEM));
        for (Stem s : stems) {
            // (Its picture square: a face's whole width of 8 pixels, four times as long as that.)
            Shapes.stem(out, pose, s.from, s.to, s.half, s.twist, s.half * 8, s.along, tint, light);
        }
        for (Bloom b : blooms) {
            // The hip under it.
            Shapes.stem(out, pose, b.at.subtract(b.face.scale(b.size * 0.1)), b.at.add(b.face.scale(b.size * 0.14)), b.size * 0.2, b.turn,
                    b.size * 1.6, 0, tint, light);
        }
        flat(buffers, pose, dry ? RosesRenderer.DRY_THORN : RosesRenderer.THORN, thorns, tint, light);
        flat(buffers, pose, dry ? RosesRenderer.DRY_LEAF : RosesRenderer.LEAF, leaves, tint, light);
        out = buffers.getBuffer(RenderType.entityCutoutNoCull(dry ? RosesRenderer.DRY_ROSE : RosesRenderer.ROSE));
        for (Bloom b : blooms) {
            Vec3[] across = Shapes.across(b.face, b.turn);
            Vec3 a = across[0].scale(b.size / 2), c = across[1].scale(b.size / 2), mid = b.at.add(b.face.scale(b.size * 0.15));
            Shapes.sprite(out, pose, mid.subtract(a).subtract(c), mid.add(a).subtract(c), mid.add(a).add(c), mid.subtract(a).add(c),
                    RosesRenderer.WHOLE, tint, light, b.up);
        }
        out = buffers.getBuffer(RenderType.entityCutoutNoCull(dry ? RosesRenderer.DRY_PETAL : RosesRenderer.PETAL));

        for (Bloom b : blooms) {
            Vec3[] across = Shapes.across(b.face, b.turn);
            for (int p = 0; p < 4; p++) {
                Vec3 way = p % 2 == 0 ? across[0].scale(p == 0 ? 1 : -1) : across[1].scale(p == 1 ? 1 : -1);
                Vec3 wide = b.face.cross(way).normalize().scale(b.size * 0.34);
                Vec3 rim = b.at.add(way.scale(b.size * 0.55)).add(b.face.scale(b.size * 0.3));
                Shapes.sprite(out, pose, rim.subtract(wide), rim.add(wide), b.at.add(wide.scale(0.5)), b.at.subtract(wide.scale(0.5)),
                        RosesRenderer.WHOLE, tint, light, b.up);
            }
        }
    }

    private static void flat(MultiBufferSource buffers, PoseStack.Pose pose, ResourceLocation picture, List<Flat> faces, int tint, int light) {
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(picture));
        for (Flat f : faces) {
            Shapes.sprite(out, pose, f.a, f.b, f.c, f.d, RosesRenderer.WHOLE, tint, light, f.up);
        }
    }

    // ---------------------------------------------------------------- wound round someone held

    /**
     * Round a player model's body (its own space: blocks, y down, its feet at 1.5): a stem wound from the feet up to
     * the chest, thorns, leaves and roses along it ({@code grown}: how far up yet; {@code digs}: how hard in).
     */
    void body(float grown, float digs, long seed) {
        final int pieces = 44;
        int shown = Math.round(pieces * grown);
        Vec3[] points = new Vec3[pieces + 1];
        for (int i = 0; i <= pieces; i++) {
            double f = (double) i / pieces, angle = f * Math.PI * 2 * 3.3 + (seed & 7);
            double height = 0.08 + f * 1.3 + 0.03 * Math.sin(i * 2.3), wave = 0.02 * Math.sin(i * 1.7) - 0.045 * digs;
            double rx = (height < 0.75 ? 0.28 : 0.32) + wave, rz = (height < 0.75 ? 0.2 : 0.23) + wave;
            points[i] = new Vec3(Math.cos(angle) * rx, 1.5 - height, Math.sin(angle) * rz);
        }
        run(points, 0, shown, 0.034);
        Vec3 up = new Vec3(0, -1, 0);
        RandomSource random = RandomSource.create(seed);
        for (int i = 1; i < shown; i++) {
            Vec3 on = points[i], along = points[i + 1].subtract(points[i - 1]).normalize();
            Vec3 out = new Vec3(on.x, 0, on.z).normalize();
            if (i % 2 == 1) {
                Vec3 tip = out.add(0, i % 4 == 1 ? -0.6 : 0.6, 0).normalize().scale(0.12);
                thorn(on.add(out.scale(0.03)), along.scale(0.045), tip, up);
            }
            if (i % 6 == 3) {
                Vec3 half = new Vec3(-out.z, 0, out.x).scale(0.06);
                leaf(on, out.scale(0.1).add(0, -0.1, 0), half, up);
            }
            if (i % 8 == 5) {
                bloom(on.add(out.scale(0.06)), out.add(0, -0.25, 0), 0.19 + random.nextDouble() * 0.07, random.nextDouble() * Math.PI, up);
            }
        }
    }

    /**
     * Round an arm (its own space: blocks; x from {@code x0} to {@code x1} pixels, y from -2 at the shoulder to 10 at
     * the hand, z -2 to 2), from just below the shoulder to its hand; two roses on its inner side (-z), as its eyes and
     * those before it see it.
     */
    void arm(double x0, double x1, float grown, float digs, long seed, Vec3 up) {
        final int pieces = 42;
        int shown = Math.round(pieces * grown);
        double cx = (x0 + x1) / 2, hx = (x1 - x0) / 2 + 0.6 - 0.25 * digs, hz = 2.6 - 0.25 * digs;
        double phase = (seed >>> 3 & 63) / 10.0;
        Vec3[] points = new Vec3[pieces + 1];
        for (int i = 0; i <= pieces; i++) {
            double f = (double) i / pieces, angle = f * Math.PI * 2 * 3.1 + phase;
            double c = Math.cos(angle), s = Math.sin(angle);
            double x = cx + hx * Math.signum(c) * Math.pow(Math.abs(c), 0.6), z = hz * Math.signum(s) * Math.pow(Math.abs(s), 0.6);
            points[i] = new Vec3(x / 16, (1.0 + f * 9.2 + 0.25 * Math.sin(i * 1.9)) / 16, z / 16);
        }
        run(points, 0, shown, 0.38 / 16);
        RandomSource random = RandomSource.create(seed * 31 + 7);
        int flowers = 0;
        for (int i = 1; i < shown; i++) {
            Vec3 on = points[i], along = points[i + 1].subtract(points[i - 1]).normalize();
            Vec3 out = new Vec3(on.x - cx / 16, 0, on.z).normalize();
            if (i % 2 == 0) {
                Vec3 tip = out.scale(1.3 / 16).add(0, (i % 4 == 0 ? 0.6 : -0.6) / 16, 0);
                thorn(on.add(out.scale(0.3 / 16)), along.scale(0.4 / 16), tip, up);
            }
            if (i == 8 || i == 21 || i == 35) {
                Vec3 half = out.cross(new Vec3(0, 1, 0)).normalize().scale(0.75 / 16);
                leaf(on, out.scale(1.4 / 16).add(0, -1.1 / 16, 0), half, up);
            }
            if (on.z * 16 <= -hz * 0.8 && (flowers == 0 && i >= 17 || flowers == 1 && i >= 32)) {
                double size = (flowers++ == 0 ? 2.0 : 1.7) / 16;
                bloom(on.add(0, 0, -0.35 / 16), new Vec3((random.nextDouble() - 0.5) * 0.3, -0.1, -1), size, random.nextDouble() * Math.PI, up);
            }
        }
    }
}
