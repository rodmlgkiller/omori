package com.omori.omorimod.headspace;

import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * The station by the playground (HsMap.Thing.stop: map 95's, OMORI's DW_LastResort tiles) in 3D: its platform, its back
 * wall and what stands on it, each where OMORI draws it: two bollards, the timetable on its post, the yellow bench (sat
 * on). OMORI's picture is one; tools/headspace/StopCut cuts its pieces out of it and carries the platform and the wall on
 * where they were. The same boxes are drawn (client/HeadspaceAnchorRenderer.addStop) and stop players (Headspace lays
 * HeadspaceBlocks.FRAME where they are, shaped by them).
 * <p>
 * In blocks from the thing's middle at its feet (x east, y up, z south), 16 pixels a block: a column c of the picture is at
 * {@link #x}, a row r of the platform's floor at {@link #z}.
 */
public final class StopParts {

    /** Its picture, and the rows of it that are the wall (over them the floor, laid flat). */
    public static final int W = 123, H = 138, WALL_ROWS = 52;
    /** How high its platform is, and the row its wall stands on (its middle), how thick that is. */
    public static final float PLATFORM = 0.35F, WALL_ROW = 54.5F, WALL_DEPTH = 3 / 16F;
    /** Its pieces' row in the map's picture (StopCut). */
    public static final int PIECES = 1250;

    /**
     * The bench: its columns, its back's row (against the wall: where OMORI draws it its back would be in it), how deep,
     * how high (as the playground's benches), how thick its board.
     */
    public static final float BENCH_X = 60, BENCH_W = 55, BENCH_Z = 57, BENCH_D = 8, BENCH_H = 9, BENCH_BOARD = 3;
    /** The timetable: its columns, how high its board begins and ends; its post: its columns, its middle's row. */
    public static final float SIGN_X = 93, SIGN_W = 20, SIGN_Y = 10, SIGN_H = 37, SIGN_D = 2, POST_X = 101, POST_W = 5, POST_ROW = 104.5F;
    /** The bollards: their first columns, how wide (and deep), how high, the row of their feet's front. */
    public static final float[] BOLLARD_X = {18, 70};
    public static final float BOLLARD_W = 6, BOLLARD_H = 10, BOLLARD_ROW = 109;

    /**
     * How far over a seat its chair is (the playground's benches' too: Headspace.sit): who rides it is 0.6 under it, its
     * thighs 0.58 over its own feet.
     */
    public static final double OVER_SEAT = 0.06;

    private StopParts() {
    }

    public static float x(float column) {
        return (column - W / 2F) / 16;
    }

    public static float z(float row) {
        return (row - H) / 16;
    }

    private static float[] box(float x0, float y0, float z0, float x1, float y1, float z1) {
        return new float[]{x0, y0, z0, x1, y1, z1};
    }

    /** A box standing on the platform (columns, heights in pixels, rows). */
    private static float[] on(float c0, float h0, float r0, float c1, float h1, float r1) {
        return box(x(c0), PLATFORM + h0 / 16, z(r0), x(c1), PLATFORM + h1 / 16, z(r1));
    }

    private static float[] bench() {
        return on(BENCH_X, 0, BENCH_Z, BENCH_X + BENCH_W, BENCH_H, BENCH_Z + BENCH_D);
    }

    /** What players walk into (min x, y, z, max x, y, z). */
    public static List<float[]> boxes() {
        List<float[]> out = new ArrayList<>();
        // The platform: narrower at the back, its steps before it (as its picture's outline).
        out.add(box(x(2), 0, z(WALL_ROWS + 1), x(121), PLATFORM, z(69)));
        out.add(box(x(0), 0, z(69), x(123), PLATFORM, z(130)));
        out.add(box(x(25), 0, z(130), x(69), PLATFORM, z(138)));
        out.add(on(2, 0, WALL_ROW - 8 * WALL_DEPTH, 121, WALL_ROWS, WALL_ROW + 8 * WALL_DEPTH));
        out.add(bench());
        out.add(on(SIGN_X, SIGN_Y, POST_ROW - SIGN_D / 2, SIGN_X + SIGN_W, SIGN_Y + SIGN_H, POST_ROW + SIGN_D / 2));
        out.add(on(POST_X, 0, POST_ROW - POST_W / 2, POST_X + POST_W, SIGN_Y, POST_ROW + POST_W / 2));
        for (float c : BOLLARD_X) {
            out.add(on(c, 0, BOLLARD_ROW - BOLLARD_W, c + BOLLARD_W, BOLLARD_H, BOLLARD_ROW));
        }
        return out;
    }

    /** Where one sits on its bench, used at a point (both from the thing's middle at its feet); null if that isn't it. */
    @Nullable
    public static Vec3 seat(double x, double y, double z) {
        float[] b = bench();
        double near = 0.02;
        if (x < b[0] - near || x > b[3] + near || y < b[1] - near || y > b[4] + near || z < b[2] - near || z > b[5] + near) {
            return null;
        }
        // (Wholly on it, along it where it was used.)
        double half = 0.4;
        return new Vec3(Math.max(b[0] + half, Math.min(b[3] - half, x)), b[4] + OVER_SEAT, (b[2] + b[5]) / 2);
    }
}
