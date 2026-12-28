package com.omori.omorimod.stranger;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The crooked way one of STRANGER's vines grows (WiltedVines; the user: "deberian ser bastante mas irregulares ya que son
 * muy rectas ahora"), from its two ends and its seed, the same on the server and on each client (what is drawn is what
 * strikes): winding about its straight line and kinked from one joint to the next, thick here and thin there, knotted,
 * with short twigs out of it. Its last stretch is straight again, so it goes through what it is aimed at.
 */
public final class VineShape {

    /** Blocks of its end kept on its straight line (what it is aimed at is within them: WiltedVines#aimed's THROUGH). */
    private static final double STRAIGHT = 1.4;

    /** A short twig out of it, {@code at} blocks along it: from the joint to its end. */
    public record Twig(double at, Vec3 from, Vec3 to) {
    }

    /** Where it starts, its joints, where it ends. */
    public final List<Vec3> joints;
    /** How far along it each joint is (blocks). */
    private final double[] along;
    /** Half the width of each piece, between one joint and the next. */
    public final double[] half;
    /** Whether there is a knot at each joint. */
    public final boolean[] knot;
    public final List<Twig> twigs;
    public final double length;

    private VineShape(List<Vec3> joints, RandomSource random, double floor, boolean shortOne, boolean dry) {
        this.joints = List.copyOf(joints);
        this.along = new double[joints.size()];
        for (int i = 1; i < joints.size(); i++) {
            along[i] = along[i - 1] + joints.get(i).distanceTo(joints.get(i - 1));
        }
        this.length = along[along.length - 1];
        this.half = new double[joints.size() - 1];
        this.knot = new boolean[joints.size()];
        List<Twig> twigs = new ArrayList<>();
        for (int k = 0; k < half.length; k++) {
            double t = length < 1e-4 ? 0 : along[k] / length;
            // (A dry one shrivelled: thinner, more uneven.)
            half[k] = dry ? Mth.lerp(t, 0.11, 0.06) * (0.6 + random.nextDouble() * 0.85)
                    : Mth.lerp(t, 0.15, 0.085) * (0.78 + random.nextDouble() * 0.45);
        }
        for (int k = 1; k + 1 < joints.size(); k++) {
            knot[k] = random.nextFloat() < (dry ? 0.5F : 0.3F);
            if (shortOne || along[k] > length - STRAIGHT - 0.3 || random.nextFloat() >= (dry ? 0.55F : 0.36F)) {
                continue;
            }
            Vec3 way = joints.get(k + 1).subtract(joints.get(k - 1)).normalize();
            Vec3[] side = across(way);
            double angle = random.nextDouble() * Math.PI * 2;
            Vec3 out = side[0].scale(Math.cos(angle)).add(side[1].scale(Math.sin(angle)))
                    .add(way.scale(0.25 + random.nextDouble() * 0.6)).normalize();
            // (Its dead branches long: a wider thing to get past.)
            Vec3 from = joints.get(k), to = from.add(out.scale(dry ? 0.42 + random.nextDouble() * 0.5 : 0.28 + random.nextDouble() * 0.34));
            if (to.y < floor) {
                to = new Vec3(to.x, floor, to.z);
            }
            twigs.add(new Twig(along[k], from, to));
        }
        this.twigs = List.copyOf(twigs);
    }

    /**
     * The vine from {@code from} to {@code to} of that {@code seed}; a {@code dry} one (its second phase) kinked harder,
     * thinner, with longer dead branches.
     */
    public static VineShape of(Vec3 from, Vec3 to, int seed, boolean dry) {
        RandomSource random = RandomSource.create(seed);
        Vec3 line = to.subtract(from);
        double straight = Math.max(1e-4, line.length());
        Vec3 way = line.scale(1 / straight);
        Vec3[] side = across(way);
        // Out of the floor it is too short to wander much: it must still go through what it is aimed at.
        boolean shortOne = straight < 3.5;
        double wander = shortOne ? 0.2 : Math.min(0.62, straight * 0.075), jags = shortOne ? 0.07 : 0.2;
        if (dry) {
            wander *= 1.15;
            jags *= 1.9;
        }
        double phase = random.nextDouble() * Math.PI * 2, turn = (random.nextBoolean() ? 1 : -1) * (0.7 + random.nextDouble() * 0.9);
        // (Never lower than the lower of its ends: not into the boards.)
        double floor = Math.min(from.y, to.y);
        List<Vec3> joints = new ArrayList<>();
        joints.add(from);
        for (double at = 0; ; ) {
            at += dry ? 0.3 + random.nextDouble() * 0.45 : 0.42 + random.nextDouble() * 0.5;
            if (at >= straight - 0.25) {
                break;
            }
            // Nothing off its line at its mouth, nor over its last stretch.
            double fade = shortOne ? Math.min(1, at / 0.4) * Math.min(1, (straight - at) / 0.4)
                    : Math.min(1, at / 1.0) * Mth.clamp((straight - STRAIGHT - at) / 1.2, 0, 1);
            double angle = phase + turn * at + (random.nextDouble() - 0.5) * 1.2, wide = wander * (0.45 + random.nextDouble() * 0.85);
            double kink = random.nextDouble() * Math.PI * 2, jag = jags * (0.35 + random.nextDouble());
            Vec3 off = side[0].scale(Math.cos(angle) * wide + Math.cos(kink) * jag)
                    .add(side[1].scale(Math.sin(angle) * wide + Math.sin(kink) * jag));
            Vec3 joint = from.add(way.scale(at)).add(off.scale(fade));
            if (joint.y < floor) {
                joint = new Vec3(joint.x, floor, joint.z);
            }
            joints.add(joint);
        }
        joints.add(to);
        return new VineShape(joints, random, floor, shortOne, dry);
    }

    /** Two directions square to {@code way} and each other. */
    private static Vec3[] across(Vec3 way) {
        Vec3 up = Math.abs(way.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 a = way.cross(up).normalize();
        return new Vec3[]{a, way.cross(a).normalize()};
    }

    /** How far along it joint {@code i} is. */
    public double along(int i) {
        return along[i];
    }

    /** Half its width {@code far} blocks along it. */
    public double halfAt(double far) {
        for (int i = 1; i < joints.size(); i++) {
            if (far <= along[i]) {
                return half[i - 1];
            }
        }
        return half[half.length - 1];
    }

    /** The point {@code far} blocks along it. */
    public Vec3 at(double far) {
        for (int i = 1; i < joints.size(); i++) {
            if (far <= along[i]) {
                double piece = along[i] - along[i - 1];
                return joints.get(i - 1).lerp(joints.get(i), piece < 1e-6 ? 0 : Mth.clamp((far - along[i - 1]) / piece, 0, 1));
            }
        }
        return joints.get(joints.size() - 1);
    }

    /** Whether, grown {@code out} blocks, it goes through {@code box} (or starts inside): its twigs out too. */
    public boolean touches(AABB box, double out) {
        for (int k = 0; k + 1 < joints.size() && along[k] < out; k++) {
            Vec3 a = joints.get(k), b = along[k + 1] > out ? at(out) : joints.get(k + 1);
            if (box.contains(a) || box.clip(a, b).isPresent()) {
                return true;
            }
        }
        for (Twig twig : twigs) {
            if (twig.at + 0.3 < out && (box.contains(twig.from) || box.contains(twig.to) || box.clip(twig.from, twig.to).isPresent())) {
                return true;
            }
        }
        return false;
    }
}
