package com.omori.omorimod.client.crawler;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.omori.omorimod.client.Cubes;
import com.omori.omorimod.client.CutOutSprites;
import com.omori.omorimod.client.friends.FriendRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/**
 * KING CRAWLER as OMORI draws it (the user's picture of it, 2026-12-24), of cuboids: each piece of its body a SPROUT MOLE, pale
 * blue, an onion's shape with its point up, its two eyes and little mouth, a bent stalk of violet leaves out of its point, a
 * jointed spike of a leg on each side; its head another, dark, scribbled in blue and violet, four round red eyes and two great
 * pincers with teeth on their inside. And of the user's words: MEAT ROOM's faceless ones, caught between the moles: OMORI's own
 * pictures of them, as thick as they are in MEAT ROOM ({@link #caught}). The moles never two turned alike, their eyes still (the
 * user's: "no mover los ojos y estar rotados mas irregularmente"). In blocks; it looks towards +z.
 */
final class CrawlerModel {

    /** The moles' pale blue, its pencil's hatching, their outline. */
    private static final int[] PALE = {0xA2ACEE, 0xA2ACEE, 0xA8B4F2, 0x9CA2EC, 0x9A9CF0}, HATCHED = {0x8E8CEE, 0x9A9CF0, 0x7C74EA, 0x9490F0, 0x8480EC};
    private static final int LINE = 0x5A1ED2, LINE_PINK = 0xB43CDC, WHITE = 0xFAF4FF, MOUTH = 0xD078E8;
    private static final int LEAF = 0xC892FF, LEAF_LIGHT = 0xDDB4FF, LEAF_DARK = 0x9A54EE, STALK = 0x9A34D8;
    private static final int LEG = 0x2A12BE, LEG_LIGHT = 0x5A3CE4, LEG_TIP = 0xA08CFA;
    /** Its head's scribble. */
    private static final int[] SCRIBBLE = {0x1C0AD2, 0x2408E6, 0x1A0AB4, 0x4A16E8, 0x3A10F4, 0x6E22F2, 0x1408A0, 0x8C36FA};
    private static final int EYE = 0xC83244, EYE_DARK = 0x8E1C34, EYE_RIM = 0x240450, MAW = 0x0C0438, FANG = 0xC8B4FF;
    /** The faceless ones' sheet, as MEAT ROOM's (client/faceless): its size, a cell's, the empty rows under each side's feet. */
    private static final ResourceLocation FACELESS = FriendRenderer.sheet("bs_faceless");
    private static final int SHEET_W = 480, SHEET_H = 128, CELL = 32;
    private static final int[] UNDER = {7, 8, 8, 7};

    /** The onion: from how high, to how high, half as wide, half as long. */
    private static final float[][] ONION = {{0.16F, 0.4F, 0.68F, 0.5F}, {0.4F, 0.74F, 0.94F, 0.7F}, {0.74F, 1.26F, 1.06F, 0.8F}, {1.26F, 1.58F, 0.92F, 0.7F},
            {1.58F, 1.82F, 0.68F, 0.54F}, {1.82F, 2.0F, 0.42F, 0.36F}, {2.0F, 2.16F, 0.2F, 0.18F}};
    /** The head's: from how high, to how high, half as wide, from how far back, to how far ahead: its point up and back. */
    private static final float[][] HEAD = {{0.3F, 0.62F, 0.78F, -0.7F, 0.95F}, {0.62F, 1.06F, 1.18F, -1, 1.28F}, {1.06F, 1.8F, 1.38F, -1.15F, 1.4F},
            {1.8F, 2.16F, 1.2F, -1.2F, 1.16F}, {2.16F, 2.48F, 0.88F, -1.24F, 0.72F}, {2.48F, 2.76F, 0.56F, -1.3F, 0.2F}, {2.76F, 3.02F, 0.3F, -1.36F, -0.4F},
            {3.02F, 3.3F, 0.13F, -1.42F, -0.94F}};
    private static final float[] SHADES = {0.62F, 1, 0.86F, 0.94F, 0.78F, 0.78F};

    private final VertexConsumer out;
    private final PoseStack pose;
    private final float hurt, glitch;
    private final RandomSource random;

    CrawlerModel(VertexConsumer out, PoseStack pose, float hurt, float glitch, long seed) {
        this.out = out;
        this.pose = pose;
        this.hurt = hurt;
        this.glitch = glitch;
        this.random = RandomSource.create(seed * 341873128712L);
        random.nextInt();
    }

    private int ink(int rgb) {
        return hurt > 0 ? Cubes.mix(rgb, 0xFF3040, hurt) : rgb;
    }

    /** One of the glitch's colours now and then, or the one it is. */
    private int torn(int rgb) {
        return glitch > 0 && random.nextFloat() < glitch ? random.nextBoolean() ? 0xFF6EC7 : 0x4DF5FF : rgb;
    }

    private void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb) {
        Cubes.box(out, pose, (float) x0, (float) y0, (float) z0, (float) x1, (float) y1, (float) z1, ink(torn(rgb)));
    }

    // ---------------------------------------------------------------- drawn over as with a pencil

    /** A cuboid with its faces in squares of {@code cell}, each of one of those colours: always the same ones. */
    private void drawn(float x0, float y0, float z0, float x1, float y1, float z1, float cell, int[] inks) {
        int all = torn(-1);
        side(0, y0, x0, z0, x1, z1, cell, inks, all);
        side(1, y1, x0, z0, x1, z1, cell, inks, all);
        side(2, z0, x0, y0, x1, y1, cell, inks, all);
        side(3, z1, x0, y0, x1, y1, cell, inks, all);
        side(4, x0, z0, y0, z1, y1, cell, inks, all);
        side(5, x1, z0, y0, z1, y1, cell, inks, all);
    }

    private void side(int side, float at, float a0, float b0, float a1, float b1, float cell, int[] inks, int all) {
        int across = Math.max(1, Math.round((a1 - a0) / cell)), down = Math.max(1, Math.round((b1 - b0) / cell));
        for (int i = 0; i < across; i++) {
            for (int j = 0; j < down; j++) {
                int hash = (i * 73856093 ^ j * 19349663 ^ side * 83492791 ^ Float.floatToIntBits(at) * 31) * 0x9E3779B1;
                int rgb = ink(all != -1 ? all : inks[(hash >>> 16) % inks.length]), argb = 0xFF000000;
                for (int shift = 0; shift <= 16; shift += 8) {
                    argb |= (int) ((rgb >> shift & 255) * SHADES[side]) << shift;
                }
                float p0 = Mth.lerp(i / (float) across, a0, a1), p1 = Mth.lerp((i + 1F) / across, a0, a1);
                float q0 = Mth.lerp(j / (float) down, b0, b1), q1 = Mth.lerp((j + 1F) / down, b0, b1);
                switch (side) {
                    case 0, 1 -> Cubes.face(out, pose, argb, p0, at, q0, p1, at, q0, p1, at, q1, p0, at, q1);
                    case 2, 3 -> Cubes.face(out, pose, argb, p0, q0, at, p1, q0, at, p1, q1, at, p0, q1, at);
                    default -> Cubes.face(out, pose, argb, at, q0, p0, at, q0, p1, at, q1, p1, at, q1, p0);
                }
            }
        }
    }

    // ---------------------------------------------------------------- what it is made of

    /** A stalk out of (0, 0, 0), bent over to a side, three leaves at its end. */
    private void stalk(int side, float sway, float size) {
        pose.pushPose();
        pose.scale(size, size, size);
        pose.mulPose(Axis.ZP.rotationDegrees(side * -14 + sway));
        float[] bends = {-16, -24, -30};
        for (float bend : bends) {
            box(-0.035, 0, -0.035, 0.035, 0.36, 0.035, STALK);
            pose.translate(0, 0.34F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(side * bend + sway * 0.7F));
        }
        leaf(0, 0, sway);
        leaf(68, 24, sway);
        leaf(-68, -24, -sway);
        pose.popPose();
    }

    /** A leaf along +y, turned so much: pointed, a line down its middle. */
    private void leaf(float turn, float lean, float sway) {
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(turn + sway));
        pose.mulPose(Axis.XP.rotationDegrees(lean));
        box(-0.08, 0.02, -0.025, 0.08, 0.14, 0.025, LEAF_DARK);
        box(-0.16, 0.12, -0.03, 0.16, 0.5, 0.03, LEAF);
        box(-0.11, 0.48, -0.025, 0.11, 0.66, 0.025, LEAF_LIGHT);
        box(-0.05, 0.64, -0.02, 0.05, 0.78, 0.02, LEAF_DARK);
        box(-0.018, 0.1, -0.04, 0.018, 0.62, 0.04, LINE_PINK);
        pose.popPose();
    }

    /** Two eyes and a mouth on the side of it that looks to x ({@code side}). */
    private void face(int side) {
        double x = side * 1.06, o = side * 0.03;
        for (int e = -1; e <= 1; e += 2) {
            double z = e * 0.34, high = 0.15;
            slab(x, x + o, 1.1 - high - 0.05, 1.1 + high + 0.05, z - 0.13, z + 0.13, LINE);
            slab(x, x + o * 1.6, 1.1 - high, 1.1 + high, z - 0.085, z + 0.085, WHITE);
        }
        slab(x, x + o, 0.8, 0.94, -0.12, 0.12, LINE);
        slab(x, x + o * 1.6, 0.835, 0.905, -0.085, 0.085, MOUTH);
    }

    /** Its face again on its underside, seen as it rears. */
    private void belly() {
        for (int e = -1; e <= 1; e += 2) {
            double x = e * 0.34, high = 0.15;
            box(x - 0.13, 0.12, -high - 0.05, x + 0.13, 0.17, high + 0.05, LINE);
            box(x - 0.085, 0.1, -high, x + 0.085, 0.17, high, WHITE);
        }
        box(-0.12, 0.12, -0.34, 0.12, 0.17, -0.22, LINE);
        box(-0.085, 0.1, -0.31, 0.085, 0.17, -0.25, MOUTH);
        // (And before it, where the one ahead hides it but for when it stands.)
        for (int e = -1; e <= 1; e += 2) {
            double x = e * 0.36, high = 0.15;
            box(x - 0.13, 1.02 - high - 0.05, 0.78, x + 0.13, 1.02 + high + 0.05, 0.83, LINE);
            box(x - 0.085, 1.02 - high, 0.78, x + 0.085, 1.02 + high, 0.85, WHITE);
        }
        box(-0.12, 0.7, 0.68, 0.12, 0.84, 0.83, LINE);
        box(-0.085, 0.735, 0.68, 0.085, 0.805, 0.85, MOUTH);
    }

    private void slab(double x0, double x1, double y0, double y1, double z0, double z1, int rgb) {
        box(Math.min(x0, x1), y0, z0, Math.max(x0, x1), y1, z1, rgb);
    }

    /** One of its legs: out of its side and up to a knee, and a long thin spike down to the ground. */
    private void leg(int side, float step, float lift) {
        pose.pushPose();
        pose.translate(side * 0.86F, 0.72F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(side * -step));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (30 + lift * 22)));
        box(side > 0 ? 0 : -0.44, -0.1, -0.1, side > 0 ? 0.44 : 0, 0.1, 0.1, LEG);
        box(side > 0 ? 0.4 : -0.86, -0.075, -0.075, side > 0 ? 0.86 : -0.4, 0.075, 0.075, LEG_LIGHT);
        pose.translate(side * 0.82F, 0, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(side * (-12 - lift * 30)));
        box(-0.1, -0.1, -0.1, 0.1, 0.12, 0.1, LEG);
        box(-0.075, -0.55, -0.075, 0.075, -0.08, 0.075, LEG);
        box(-0.055, -0.95, -0.055, 0.055, -0.55, 0.055, LEG_LIGHT);
        box(-0.03, -1.26, -0.03, 0.03, -0.95, 0.03, LEG_TIP);
        pose.popPose();
    }

    /** Where the one caught behind this piece is (null: none), which, its step. */
    @Nullable
    private Matrix4f caughtAt;
    private int caughtWho, caughtStep;

    /**
     * That one: its picture, extruded, out from its hips between the two moles, turned about its own length to whoever looks,
     * showing the side of it that is seen. (After all the rest of the piece: it is another texture's.)
     */
    void caught(MultiBufferSource buffers) {
        if (caughtAt == null) {
            return;
        }
        Vector3f eye = new Matrix4f(caughtAt).invert().transformPosition(new Vector3f());
        float turn = (float) Math.toDegrees(Math.atan2(eye.x, eye.z));
        int side = Math.abs(turn) <= 45 ? 0 : Math.abs(turn) >= 135 ? 3 : turn > 0 ? 1 : 2;
        PoseStack at = new PoseStack();
        at.mulPose(caughtAt);
        at.mulPose(Axis.YP.rotationDegrees(turn));
        at.scale(1 / 16F, 1 / 16F, 1 / 16F);
        at.translate(0, -7, 0);
        CutOutSprites.draw(buffers.getBuffer(RenderType.entityCutoutNoCull(FACELESS)), at, FACELESS, SHEET_W, SHEET_H, (caughtWho * 3 + caughtStep) * CELL, side * CELL,
                CELL, CELL - UNDER[side], 2, 0xFF000000 | ink(0xFFFFFF));
    }

    /** So far from 0, one way or the other, always the same for that piece. */
    private static float odd(int index, int of, float most) {
        int hash = (index * 73856093 ^ of * 83492791) * 0x9E3779B1;
        hash ^= hash >>> 15;
        return ((hash >>> 8 & 0xFFFF) / 65535F * 2 - 1) * most;
    }

    // ---------------------------------------------------------------- its body

    /** A piece of it. {@code going}: how fast it goes (0 to 1). */
    void piece(int index, int of, float time, float going) {
        float size = index < of - 5 ? 1 : Mth.lerp((index - (of - 6)) / 5F, 1, 0.6F), breath = 1 + 0.025F * Mth.sin(time * 0.13F + index);
        pose.pushPose();
        pose.scale(size, size, size);
        pose.pushPose();
        pose.scale(breath, breath, 1);
        // (Each its own way, about its middle.)
        pose.translate(odd(index, 5, 0.12F), 1.1F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(odd(index, 1, 62)));
        pose.mulPose(Axis.ZP.rotationDegrees(odd(index, 2, 34)));
        pose.mulPose(Axis.XP.rotationDegrees(odd(index, 3, 26)));
        pose.translate(0, -1.1F, 0);
        for (int i = 0; i < ONION.length; i++) {
            float[] l = ONION[i];
            drawn(-l[2], l[0], -l[3], l[2], l[1], l[3], 0.17F, i < 2 ? HATCHED : PALE);
            // (Its outline, as it lies over the next: before it and behind it.)
            float w = l[2] + 0.02F;
            box(-w, l[0], l[3] - 0.045, w, l[1] + 0.012, l[3] - 0.005, i % 2 == 0 ? LINE : LINE_PINK);
            box(-w, l[0], -l[3] + 0.005, w, l[1] + 0.012, -l[3] + 0.045, LINE);
        }
        face(1);
        face(-1);
        belly();
        pose.pushPose();
        pose.translate(0, 2.12F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(index * 47 % 60 - 30));
        stalk(index % 2 == 0 ? 1 : -1, 6 * Mth.sin(time * 0.12F + index * 1.4F), 1.05F);
        pose.popPose();
        pose.popPose();
        // Between it and the next, one of the faceless, out to a side, up or down.
        if (index % 2 == 0 && index < of - 2) {
            int side = index % 4 == 0 ? 1 : -1;
            float wave = Mth.sin(time * 0.17F + index * 1.7F);
            pose.pushPose();
            pose.translate(side * 0.42F, 1.12F, -0.74F);
            pose.mulPose(Axis.ZP.rotationDegrees(side * -(52 + index * 13 % 34) + wave * 4));
            pose.mulPose(Axis.YP.rotationDegrees(side * (20 + index * 29 % 50)));
            caughtAt = new Matrix4f(pose.last().pose());
            caughtWho = index / 2 % 5;
            caughtStep = new int[]{0, 1, 2, 1}[(int) ((time + index * 5) / 4) & 3];
            pose.popPose();
        }
        for (int side = -1; side <= 1; side += 2) {
            float phase = time * 0.75F + index * 1.3F + (side > 0 ? Mth.PI : 0);
            // (Out from between it and the next: its face is seen.)
            pose.pushPose();
            pose.translate(0, -0.1F, -0.66F);
            leg(side, Mth.sin(phase) * (6 + 26 * going) + 6, Math.max(0, Mth.cos(phase)) * going);
            pose.popPose();
        }
        pose.popPose();
    }

    // ---------------------------------------------------------------- its head

    /** {@code open}: its pincers, 0 to 1. */
    void head(float time, float open) {
        for (float[] l : HEAD) {
            drawn(-l[2], l[0], l[3], l[2], l[1], l[4], 0.125F, SCRIBBLE);
        }
        // Its eyes, two and two, round, red.
        for (int side = -1; side <= 1; side += 2) {
            eye(side * 0.4, 1.36, 1.39, 0.25);
            eye(side * 0.93, 1.52, 1.39, 0.29);
        }
        // (Between its pincers, as they open.)
        double maw = 0.1 + 0.42 * open;
        box(-0.5, 0.86 - maw, 1.2, 0.5, 0.86, 1.31, MAW);
        if (open > 0.15) {
            for (int i = -2; i <= 2; i++) {
                box(i * 0.2 - 0.05, 0.86 - 0.3 * open, 1.3, i * 0.2 + 0.05, 0.88, 1.36, FANG);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            pincer(side, open + 0.04F * Mth.sin(time * 0.35F));
        }
        // One leg on each side of it, small, forward.
        for (int side = -1; side <= 1; side += 2) {
            pose.pushPose();
            pose.translate(side * 0.25F, 0.1F, -0.55F);
            leg(side, 20 + 8 * Mth.sin(time * 0.4F + side), 0.1F);
            pose.popPose();
        }
    }

    private void eye(double x, double y, double z, double r) {
        double in = r * 0.62, rim = 0.05;
        box(x - r - rim, y - in, z - 0.05, x + r + rim, y + in, z + 0.05, EYE_RIM);
        box(x - in, y - r - rim, z - 0.05, x + in, y + r + rim, z + 0.05, EYE_RIM);
        box(x - in - rim * 2, y - in - rim * 2, z - 0.05, x + in + rim * 2, y + in + rim * 2, z + 0.045, EYE_RIM);
        box(x - r, y - in, z, x + r, y + in, z + 0.13, EYE);
        box(x - in, y - r, z, x + in, y + r, z + 0.135, EYE);
        box(x - in, y - in, z + 0.1, x + in, y + in, z + 0.19, EYE);
        box(x - in, y - r, z + 0.02, x + in, y - in, z + 0.15, EYE_DARK);
    }

    /** One of its pincers: out of its cheek, forward and down, curving in to its point, teeth along its inside. */
    private void pincer(int side, float open) {
        float[][] parts = {{0.5F, 0.3F}, {0.5F, 0.29F}, {0.46F, 0.26F}, {0.42F, 0.21F}, {0.38F, 0.15F}, {0.32F, 0.09F}};
        pose.pushPose();
        pose.translate(side * 1.0F, 0.78F, 0.95F);
        pose.mulPose(Axis.XP.rotationDegrees(14));
        pose.mulPose(Axis.YP.rotationDegrees(side * (30 + 34 * open)));
        for (int i = 0; i < parts.length; i++) {
            float half = parts[i][1], far = parts[i][0];
            drawn(-half, -half * 0.85F, -0.06F, half, half * 0.85F, far, 0.125F, SCRIBBLE);
            if (i > 0) {
                for (int t = 0; t < 2; t++) {
                    double z = far * (0.25 + 0.45 * t), tooth = 0.11 + (i + t) % 2 * 0.09;
                    box(side > 0 ? -half - tooth : half - 0.02, -0.05, z - 0.045, side > 0 ? -half + 0.02 : half + tooth, 0.05, z + 0.045, FANG);
                }
            }
            pose.translate(0, 0, far - 0.03F);
            pose.mulPose(Axis.YP.rotationDegrees(side * -(i == 0 ? 14 : 27)));
        }
        pose.popPose();
    }
}
