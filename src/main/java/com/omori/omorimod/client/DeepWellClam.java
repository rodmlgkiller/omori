package com.omori.omorimod.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * The DEEP WELL's clams, in 3D (OMORI's clam is drawn from above, open, its pink inside and its pearl: standing up as a
 * picture it made no sense): a giant clam lying on the sand, its two ridged shells (OMORI's clam's lilacs and purples, its
 * dark outline round their rims), its pink inside, its pearl; its upper shell slowly opening and closing on its hinge at
 * the back. Built of little cubes (an eighth of a block), once; drawn with any colour on DeepWellDecor's white square.
 */
final class DeepWellClam {

    /** Its size: its shells' half widths (along x, along z) and how deep each is (cubes, an eighth of a block each). */
    private static final int RX = 10, RZ = 8, DEEP = 4;
    private static final float CUBE = 1 / 8F;
    /** OMORI's clam's colours: its shells (light, middle, dark ridge), their rims, its inside (light, middle, deep), its pearl. */
    private static final int SHELL_LIGHT = 0xB97BF8, SHELL = 0x8D5EF9, RIDGE = 0x6C41DB, RIM = 0x5B00AD, INSIDE_LIGHT = 0xFFC3CC,
            INSIDE = 0xFA9AB4, INSIDE_DEEP = 0xDD688D, PEARL = 0xFFF4FA, PEARL_SHADE = 0xF2C9DE;

    /** A face: its four corners (x, y, z: blocks, the clam's middle at its hinge's height... see below), its colour. */
    private record Face(float[] corners, int color) {
    }

    /** The lower shell (with the pearl), the upper one (shut: as the lower one turned over onto it; opened round its hinge). */
    private static List<Face> lower, upper;

    private DeepWellClam() {
    }

    /** How far out its rim is that way (0..1 of its half widths): scalloped by its ridges. */
    private static double rim(double angle) {
        return 1 - 0.09 * Math.abs(Math.cos(angle * 7));
    }

    /** Whether a cube (x, z: its column, from the middle; y: up from the bottom of the shell) is shell. */
    private static boolean shell(int x, int y, int z) {
        double dx = (x + 0.5) / RX, dz = (z + 0.5) / RZ, d = Math.sqrt(dx * dx + dz * dz);
        double r = rim(Math.atan2(dz, dx));
        if (d > r || y < 0) {
            return false;
        }
        // (A dish: its bottom curving up to its rim; one cube thick, two at its rim.)
        double bottom = DEEP * Math.pow(d / r, 2) - 0.2;
        return y >= Math.floor(bottom) - (d > 0.82 * r ? 1 : 0) && y <= Math.floor(bottom) + 1 && y < DEEP + 1;
    }

    private static boolean pearl(int x, int y, int z) {
        return x >= -1 && x <= 1 && z >= -1 && z <= 1 && y >= 1 && y <= 3;
    }

    /** One shell's faces (and the pearl's, in the lower one); {@code inside} is its pink top (the lower) or bottom (the upper). */
    private static List<Face> build(boolean withPearl, boolean flip) {
        List<Face> out = new ArrayList<>();
        for (int x = -RX; x < RX; x++) {
            for (int z = -RZ; z < RZ; z++) {
                for (int y = -1; y <= DEEP + 1; y++) {
                    boolean isShell = shell(x, y, z), isPearl = withPearl && pearl(x, y, z);
                    if (!isShell && !isPearl) {
                        continue;
                    }
                    int[][] dirs = {{0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}};
                    for (int[] d : dirs) {
                        int nx = x + d[0], ny = y + d[1], nz = z + d[2];
                        if (shell(nx, ny, nz) || withPearl && pearl(nx, ny, nz)) {
                            continue;
                        }
                        out.add(face(x, y, z, d, colour(x, y, z, d, isPearl), flip));
                    }
                }
            }
        }
        return out;
    }

    /** A cube's face's colour: the pearl's; the inside's pink (deeper the nearer the middle); the shell's ridges outside; its rim. */
    private static int colour(int x, int y, int z, int[] d, boolean pearl) {
        if (pearl) {
            return d[1] > 0 || d[2] > 0 ? PEARL : PEARL_SHADE;
        }
        double dx = (x + 0.5) / RX, dz = (z + 0.5) / RZ, dist = Math.sqrt(dx * dx + dz * dz), r = rim(Math.atan2(dz, dx));
        if (dist > 0.9 * r) {
            return RIM;
        }
        if (d[1] > 0) {
            // Its inside: pink, deeper down in it.
            return dist < 0.35 ? INSIDE_DEEP : dist < 0.7 ? INSIDE : INSIDE_LIGHT;
        }
        // Outside: its ridges (fanning out from the hinge at the back).
        double fan = Math.atan2(x + 0.5, z + 0.5 + RZ);
        int ridge = (int) Math.floor(fan * 9 / Math.PI + 9) % 3;
        return ridge == 0 ? RIDGE : ridge == 1 ? SHELL : SHELL_LIGHT;
    }

    private static Face face(int x, int y, int z, int[] d, int color, boolean flip) {
        float x0 = x * CUBE, y0 = y * CUBE, z0 = z * CUBE, x1 = x0 + CUBE, y1 = y0 + CUBE, z1 = z0 + CUBE;
        float[] c;
        if (d[1] > 0) c = new float[]{x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0};
        else if (d[1] < 0) c = new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1};
        else if (d[0] > 0) c = new float[]{x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1};
        else if (d[0] < 0) c = new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0};
        else if (d[2] > 0) c = new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1};
        else c = new float[]{x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0};
        // Its shading by which way it faces (up the lightest): the lit side.
        float shade = d[1] > 0 ? 1 : d[1] < 0 ? 0.55F : d[0] != 0 ? 0.72F : 0.84F;
        if (flip) {
            // (The upper shell: the lower turned over (y the other way), its inside now underneath, lit as its outside is.)
            for (int i = 1; i < c.length; i += 3) c[i] = -c[i];
            // (Its inside, open towards whoever looks, hardly darker than the lower one's.)
            shade = d[1] > 0 ? 0.88F : d[1] < 0 ? 1 : shade;
        }
        int r = (int) ((color >> 16 & 255) * shade), g = (int) ((color >> 8 & 255) * shade), b = (int) ((color & 255) * shade);
        return new Face(c, r << 16 | g << 8 | b);
    }

    /**
     * A clam at (x, y, z) (from the camera: its bottom's middle), turned {@code yaw} degrees, {@code scale} big, its upper
     * shell open {@code open} degrees; its colours on the white at (u, v).
     */
    static void draw(VertexConsumer out, Matrix4f pose, float x, float y, float z, float yaw, float scale, float open, float u, float v) {
        if (lower == null) {
            lower = build(true, false);
            upper = build(false, true);
        }
        float s = (float) Math.sin(Math.toRadians(yaw)), c = (float) Math.cos(Math.toRadians(yaw));
        // (The hinge: across the back of its rims, where both shells' rims meet.)
        float hingeY = (DEEP + 1) * CUBE, hingeZ = -RZ * CUBE;
        float os = (float) Math.sin(Math.toRadians(open)), oc = (float) Math.cos(Math.toRadians(open));
        for (int part = 0; part < 2; part++) {
            for (Face f : part == 0 ? lower : upper) {
                for (int k = 0; k < 4; k++) {
                    float px = f.corners[k * 3], py = f.corners[k * 3 + 1], pz = f.corners[k * 3 + 2];
                    if (part == 1) {
                        // Shut on the lower one (its rim on its rim), then opened round the hinge.
                        py += 2 * hingeY;
                        float ry = py - hingeY, rz = pz - hingeZ;
                        py = hingeY + ry * oc + rz * os;
                        pz = hingeZ - ry * os + rz * oc;
                    }
                    px *= scale;
                    py *= scale;
                    pz *= scale;
                    float wx = px * c + pz * s, wz = -px * s + pz * c;
                    out.addVertex(pose, x + wx, y + py, z + wz).setColor(f.color >> 16 & 255, f.color >> 8 & 255, f.color & 255, 255)
                            .setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(0, 1, 0);
                }
            }
        }
    }
}
