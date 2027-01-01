package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntBinaryOperator;

/**
 * STRANGER's body as it hangs in the CHURCH OF SOMETHING (the user, 2026-12-31: "con su avatar de jugador con muchos agujeros
 * cortes y daño goteando sangre"): its player's skin made of cubes, a pixel each, some of them gone: holes right through it,
 * chunks off its edges, its head as OMORI's STAB left it ({@link com.omori.omorimod.client.StrangerWounds}); black inside, pale
 * where it is torn, cuts all over it with black run down from them. In ten pieces, that its elbows and knees give.
 * <p>
 * Each piece in its own pixels: x to the right of whoever faces it (its left), y up, z towards them; its joint at (0, 0, 0).
 */
final class HungBody {

    static final int HEAD = 0, TORSO = 1, RIGHT_ARM = 2, RIGHT_FOREARM = 3, LEFT_ARM = 4, LEFT_FOREARM = 5, RIGHT_THIGH = 6, RIGHT_SHIN = 7,
            LEFT_THIGH = 8, LEFT_SHIN = 9, PIECES = 10;

    /** A part of a skin: where its unfolded box begins, that of what is worn over it, its size, and how far round it that is worn. */
    private record Part(int u, int v, int overU, int overV, int w, int h, int d, float over) {
    }

    private static final Part[] PARTS = {new Part(0, 0, 32, 0, 8, 8, 8, 0.5F), new Part(16, 16, 16, 32, 8, 12, 4, 0.25F),
            new Part(40, 16, 40, 32, 3, 12, 4, 0.25F), new Part(32, 48, 48, 48, 3, 12, 4, 0.25F),
            new Part(0, 16, 0, 32, 4, 12, 4, 0.25F), new Part(16, 48, 0, 48, 4, 12, 4, 0.25F)};
    private static final int P_HEAD = 0, P_BODY = 1, P_RIGHT_ARM = 2, P_LEFT_ARM = 3, P_RIGHT_LEG = 4, P_LEFT_LEG = 5;
    /** The ways a cube's sides look: towards who faces it, away, to its right, to its left, up, down. */
    private static final int FRONT = 0, BACK = 1, RIGHT = 2, LEFT = 3, UP = 4, DOWN = 5;
    private static final int[][] WAYS = {{0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}};

    /** Its torn flesh: at its edge, in two shades; black within, less so the nearer the outside; its blood, and the light on it. */
    static final int PALE = 0x857B9A, PALE_DARK = 0x4A4160, BLACK = 0x060509, WET = 0x7C748E;
    private static final int[] INSIDE = {0x1C1824, 0x0F0C14, 0x070509};

    /** How deep OMORI's STAB went into its head, row by row from its top, column by column (client/StrangerWounds, the same). */
    private static final int[][] STABBED = {
            {0, 0, 0, 0, 0, 0, 0, 0},
            {1, 0, 0, 0, 0, 0, 0, 0},
            {3, 2, 1, 0, 0, 0, 0, 0},
            {6, 5, 4, 1, 0, 0, 0, 0},
            {7, 6, 5, 2, 0, 0, 0, 0},
            {7, 6, 4, 2, 0, 0, 0, 0},
            {3, 4, 2, 1, 0, 0, 0, 0},
            {1, 2, 0, 0, 0, 0, 0, 0}};

    /** A flat piece: its four corners, the way it looks, its colour. */
    private record Side(float[] at, float nx, float ny, float nz, int rgb) {
    }

    private final List<List<Side>> pieces = new ArrayList<>();
    /** What is left of its eyes: the pixels of its face's front ({across, down}). */
    private final List<int[]> eyes = new ArrayList<>();
    /** Its skin's pixels (0xAARRGGBB). */
    private final IntBinaryOperator skin;

    HungBody(IntBinaryOperator skin) {
        this.skin = skin;
        for (int i = 0; i < PIECES; i++) {
            pieces.add(new ArrayList<>());
        }
        head();
        torso();
        limb(P_RIGHT_ARM, RIGHT_ARM, RIGHT_FOREARM);
        limb(P_LEFT_ARM, LEFT_ARM, LEFT_FOREARM);
        limb(P_RIGHT_LEG, RIGHT_THIGH, RIGHT_SHIN);
        limb(P_LEFT_LEG, LEFT_THIGH, LEFT_SHIN);
    }

    // ---------------------------------------------------------------- what of it is left

    /** A part's cubes: x from its right, y down from its top, z from its front. */
    private static final class Cubes {
        final int w, h, d;
        final boolean[][][] there;

        Cubes(Part part) {
            w = part.w;
            h = part.h;
            d = part.d;
            there = new boolean[w][h][d];
            for (boolean[][] column : there) {
                for (boolean[] row : column) {
                    java.util.Arrays.fill(row, true);
                }
            }
        }

        boolean at(int x, int y, int z) {
            return within(x, y, z) && there[x][y][z];
        }

        boolean within(int x, int y, int z) {
            return x >= 0 && y >= 0 && z >= 0 && x < w && y < h && z < d;
        }

        /** Gone from there: every cube whose middle is nearer that line than so much, raggedly. */
        void hole(float x0, float y0, float z0, float x1, float y1, float z1, float wide, int seed) {
            Vector3f from = new Vector3f(x0, y0, z0), along = new Vector3f(x1 - x0, y1 - y0, z1 - z0);
            float length = along.length();
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < h; y++) {
                    for (int z = 0; z < d; z++) {
                        Vector3f at = new Vector3f(x + 0.5F, y + 0.5F, z + 0.5F).sub(from);
                        float k = length < 1e-3F ? 0 : Math.max(0, Math.min(1, at.dot(along) / (length * length)));
                        float far = at.sub(new Vector3f(along).mul(k)).length();
                        if (far < wide * (0.82F + 0.36F * hash(x * 31 + y * 7 + z, seed))) {
                            there[x][y][z] = false;
                        }
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- its parts

    private void head() {
        Cubes c = new Cubes(PARTS[P_HEAD]);
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                for (int z = 0; z < STABBED[y][x]; z++) {
                    c.there[x][y][z] = false;
                }
            }
        }
        for (int x = 0; x < 8; x++) {
            for (int y = 0; y < 8; y++) {
                if (c.there[x][y][0] && red(skin.applyAsInt(8 + x, 8 + y))) {
                    eyes.add(new int[]{x, y});
                }
            }
        }
        // (And since: a corner off the back of it, a hole in at its left temple.)
        c.hole(7.6F, 0.4F, 6.4F, 7.6F, 0.4F, 6.4F, 1.9F, 3);
        c.hole(8, 3.2F, 5.2F, 5.4F, 3.6F, 5, 0.95F, 4);
        // Its middle over its neck: x -4 to 4, y 0 to 8, z -4 to 4.
        shell(P_HEAD, c, HEAD, 0, 8, 4, 8, 4, false);
        cut(HEAD, FRONT, 4.3F, 6.9F, 7.7F, 5.6F, 0.42F, 4, 4);
        cut(HEAD, FRONT, 5.2F, 0.4F, 6.1F, 3.0F, 0.36F, 4, 4);
        cut(HEAD, LEFT, 1.2F, 5.4F, 4.6F, 6.9F, 0.4F, 4, 4);
        run(HEAD, FRONT, 5.9F, 6.4F, 1.3F, 4, 4);
        run(HEAD, FRONT, 1.4F, 7.4F, 0.6F, 4, 4);
        // Splinters of its face at the edge of what is gone.
        splinter(HEAD, -0.4F, 4.9F, 3.7F, 0.7F, 0.9F, 1.0F, 11, 10);
        splinter(HEAD, -2.9F, 6.0F, 3.8F, 0.8F, 0.7F, 1.1F, 9, 9);
        splinter(HEAD, -0.5F, 0.7F, 3.8F, 0.6F, 1.2F, 0.8F, 11, 14);
        splinter(HEAD, -4.7F, 0.7F, 1.0F, 1.0F, 0.8F, 1.2F, 6, 15);
        // Black, standing where it is deepest.
        box(HEAD, -3.4F, 1.05F, 0.4F, -1.5F, 1.6F, 3.1F, 0x0A080E);
        box(HEAD, -2.9F, 1.55F, 2.6F, -2.5F, 1.8F, 3.0F, WET);
    }

    private void torso() {
        Cubes c = new Cubes(PARTS[P_BODY]);
        // Right through its belly (one of SOMETHING's tendrils in it), its chest and its side; its flank and a shoulder chewed.
        c.hole(3.1F, 7.1F, -1, 3.1F, 7.1F, 5, 1.95F, 11);
        c.hole(6.4F, 2.5F, -1, 5.9F, 2.3F, 5, 1.1F, 12);
        c.hole(8.2F, 6.6F, 1.4F, 8.2F, 8.2F, 1.8F, 1.55F, 15);
        c.hole(0, 0, 3.8F, 0.4F, 0, 3.6F, 1.25F, 16);
        // Its neck in the middle over it: x -4 to 4, y -12 to 0, z -2 to 2.
        shell(P_BODY, c, TORSO, 0, 12, 4, 0, 2, false);
        // A slash across all of its chest, others over its belly and its back.
        cut(TORSO, FRONT, 0.6F, 1.0F, 5.4F, 4.6F, 0.55F, 4, 2);
        cut(TORSO, FRONT, 5.2F, 7.6F, 7.6F, 6.4F, 0.42F, 4, 2);
        cut(TORSO, BACK, 1.0F, 2.0F, 6.4F, 4.6F, 0.55F, 4, 2);
        cut(TORSO, BACK, 2.2F, 9.8F, 6.9F, 8.4F, 0.45F, 4, 2);
        cut(TORSO, LEFT, 0.6F, 2.4F, 3.4F, 4.0F, 0.4F, 4, 2);
        cut(TORSO, RIGHT, 0.7F, 6.5F, 3.3F, 5.2F, 0.4F, 4, 2);
        run(TORSO, FRONT, 2.5F, 9.0F, 2.7F, 4, 2);
        run(TORSO, FRONT, 3.9F, 9.0F, 1.6F, 4, 2);
        run(TORSO, FRONT, 6.5F, 3.6F, 2.4F, 4, 2);
        run(TORSO, FRONT, 1.5F, 2.2F, 3.0F, 4, 2);
        run(TORSO, BACK, 4.4F, 8.6F, 2.6F, 4, 2);
    }

    /** An arm or a leg, in two: {@code upper} to its sixth pixel, {@code lower} from there; each its wounds. */
    private void limb(int part, int upper, int lower) {
        Part p = PARTS[part];
        Cubes c = new Cubes(p);
        boolean arm = part == P_RIGHT_ARM || part == P_LEFT_ARM;
        float mx = p.w / 2F, mz = p.d / 2F;
        // (Its joint: an arm's two pixels under its top, a leg's at its top.)
        int top = arm ? 2 : 0;
        switch (part) {
            case P_RIGHT_ARM -> {
                c.hole(1.6F, 4.3F, -1, 1.4F, 4.5F, 5, 0.95F, 21);
                c.hole(-0.2F, 1.2F, 3.6F, -0.2F, 1.8F, 3.6F, 1.35F, 23);
                c.hole(3.1F, 7.2F, 0.4F, 3.1F, 7.8F, 0.6F, 1.1F, 24);
            }
            case P_LEFT_ARM -> {
                c.hole(-1, 6.9F, 2.2F, 4, 7.1F, 2.0F, 0.95F, 32);
                c.hole(3.2F, 3.4F, 0.2F, 3.2F, 4.0F, 0.2F, 1.3F, 33);
            }
            case P_RIGHT_LEG -> {
                c.hole(1.9F, 2.9F, -1, 2.2F, 3.1F, 5, 1.25F, 41);
                c.hole(-0.1F, 8.4F, 0.6F, -0.1F, 9.3F, 0.8F, 1.45F, 42);
                c.hole(4, 12, 3.6F, 4, 12, 3.8F, 1.3F, 44);
            }
            default -> {
                c.hole(1.6F, 8.6F, -1, 1.9F, 8.8F, 5, 1.2F, 51);
                c.hole(4.1F, 2.2F, 0.4F, 4.1F, 3.4F, 0.5F, 1.45F, 52);
                c.hole(0, 12, 3.8F, 0.4F, 12, 3.8F, 1.3F, 54);
            }
        }
        shell(part, c, upper, 0, 6, mx, top, mz, true);
        shell(part, c, lower, 6, 12, mx, 6, mz, true);
        // What of it is seen as it bends: black.
        box(lower, -mx + 0.35F, -0.8F, -mz + 0.35F, mx - 0.35F, 0.9F, mz - 0.35F, 0x0B090F);
        switch (part) {
            case P_RIGHT_ARM -> {
                cut(upper, FRONT, 0.2F, 1.4F, 2.9F, 2.4F, 0.42F, mx, mz, top);
                cut(lower, FRONT, 0.2F, 8.6F, 2.6F, 7.7F, 0.4F, mx, mz, 6);
                cut(upper, LEFT, 0.4F, 2.4F, 3.5F, 3.4F, 0.4F, mx, mz, top);
            }
            case P_LEFT_ARM -> {
                cut(upper, FRONT, 0.2F, 2.6F, 2.8F, 1.6F, 0.42F, mx, mz, top);
                cut(upper, RIGHT, 0.4F, 3.9F, 3.6F, 2.6F, 0.4F, mx, mz, top);
            }
            case P_RIGHT_LEG -> {
                cut(upper, FRONT, 0.3F, 5.4F, 3.7F, 4.7F, 0.45F, mx, mz, 0);
                cut(lower, FRONT, 1.2F, 7.4F, 3.8F, 8.5F, 0.42F, mx, mz, 6);
                cut(lower, LEFT, 0.4F, 10.6F, 3.5F, 9.8F, 0.38F, mx, mz, 6);
                run(upper, FRONT, 2.0F, 4.3F, 1.6F, mx, mz, 0);
                run(lower, FRONT, 2.7F, 8.3F, 2.9F, mx, mz, 6);
            }
            case P_LEFT_LEG -> {
                cut(upper, FRONT, 0.3F, 1.7F, 3.0F, 2.9F, 0.42F, mx, mz, 0);
                cut(lower, FRONT, 0.4F, 7.0F, 2.6F, 6.6F, 0.4F, mx, mz, 6);
                cut(lower, LEFT, 0.4F, 8.0F, 3.4F, 9.4F, 0.4F, mx, mz, 6);
                run(lower, FRONT, 1.9F, 9.8F, 1.9F, mx, mz, 6);
                run(upper, FRONT, 1.2F, 3.4F, 2.2F, mx, mz, 0);
            }
            default -> {
            }
        }
    }

    // ---------------------------------------------------------------- made of cubes

    /**
     * The sides of what is left of a part between rows {@code from} and {@code to}, into that piece, its joint (mx, my, mz) in
     * the part's own pixels (from its right, its top, its middle's depth); {@code halved}: cut from the rest of it.
     */
    private void shell(int part, Cubes c, int piece, int from, int to, float mx, float my, float mz, boolean halved) {
        Part p = PARTS[part];
        List<Side> out = pieces.get(piece);
        for (int x = 0; x < c.w; x++) {
            for (int y = from; y < to; y++) {
                for (int z = 0; z < c.d; z++) {
                    if (!c.there[x][y][z]) {
                        continue;
                    }
                    for (int way = 0; way < 6; way++) {
                        int nx = x + WAYS[way][0], ny = y + WAYS[way][1], nz = z + WAYS[way][2];
                        float x0 = x - mx, x1 = x0 + 1, y1 = my - y, y0 = y1 - 1, z1 = mz - z, z0 = z1 - 1;
                        if (c.within(nx, ny, nz)) {
                            boolean parted = halved && (way == UP && ny < from || way == DOWN && ny >= to);
                            if (parted || !c.there[nx][ny][nz]) {
                                // Torn open: the darker the deeper in it.
                                int deep = Math.min(Math.min(x, c.w - 1 - x), Math.min(z, c.d - 1 - z));
                                int rgb = parted ? INSIDE[2] : hash(x * 73 + y * 151 + z * 283, way) < 0.04F ? 0x393347 : INSIDE[Math.min(2, deep)];
                                out.add(side(way, x0, y0, z0, x1, y1, z1, rgb));
                            }
                            continue;
                        }
                        out.add(side(way, x0, y0, z0, x1, y1, z1, worn(texel(p, p.u, p.v, way, x, y, z), x, y, z, way)));
                        int over = texel(p, p.overU, p.overV, way, x, y, z);
                        if (over >>> 24 >= 128) {
                            // What it wears over that, a little out from it.
                            float ex = 1 + 2 * p.over / c.w, ey = 1 + 2 * p.over / c.h, ez = 1 + 2 * p.over / c.d;
                            float cx = c.w / 2F - mx, cy = my - c.h / 2F, cz = mz - c.d / 2F;
                            out.add(side(way, cx + (x0 - cx) * ex, cy + (y0 - cy) * ey, cz + (z0 - cz) * ez,
                                    cx + (x1 - cx) * ex, cy + (y1 - cy) * ey, cz + (z1 - cz) * ez, worn(over, x, y, z, way + 6)));
                        }
                        rims(out, c, x, y, z, way, x0, y0, z0, x1, y1, z1, over >>> 24 >= 128 ? p.over : 0);
                    }
                }
            }
        }
    }

    /** Pale, where the outside of it is torn: along each edge of that side beyond which it is gone. */
    private static void rims(List<Side> out, Cubes c, int x, int y, int z, int way, float x0, float y0, float z0, float x1, float y1, float z1, float over) {
        for (int k = 0; k < 6; k++) {
            if (k / 2 == way / 2) {
                continue;
            }
            int ax = x + WAYS[k][0], ay = y + WAYS[k][1], az = z + WAYS[k][2];
            if (!c.within(ax, ay, az) || c.there[ax][ay][az]) {
                continue;
            }
            float torn = hash(x * 131 + y * 37 + z * 59, k + way * 7);
            if (torn < 0.3F) {
                continue;
            }
            float thick = torn < 0.75F ? 0.15F : 0.24F, up = 0.05F + over, past = 0.05F;
            float[] b = {x0, y0, z0, x1, y1, z1};
            // (A strip of it at that edge, standing a little out, and a little past it.)
            switch (k) {
                case FRONT -> {
                    b[2] = z1 - thick;
                    b[5] = z1 + past;
                }
                case BACK -> {
                    b[5] = z0 + thick;
                    b[2] = z0 - past;
                }
                case RIGHT -> {
                    b[3] = x0 + thick;
                    b[0] = x0 - past;
                }
                case LEFT -> {
                    b[0] = x1 - thick;
                    b[3] = x1 + past;
                }
                case UP -> {
                    b[1] = y1 - thick;
                    b[4] = y1 + past;
                }
                default -> {
                    b[4] = y0 + thick;
                    b[1] = y0 - past;
                }
            }
            switch (way) {
                case FRONT -> b[5] = z1 + up;
                case BACK -> b[2] = z0 - up;
                case RIGHT -> b[0] = x0 - up;
                case LEFT -> b[3] = x1 + up;
                case UP -> b[4] = y1 + up;
                default -> b[1] = y0 - up;
            }
            int rgb = torn > 0.82F ? PALE : PALE_DARK;
            for (int side = 0; side < 6; side++) {
                out.add(side(side, b[0], b[1], b[2], b[3], b[4], b[5], rgb));
            }
        }
    }

    /** The skin's pixel on that side of that cube. */
    private int texel(Part p, int u, int v, int way, int x, int y, int z) {
        return switch (way) {
            case FRONT -> skin.applyAsInt(u + p.d + x, v + p.d + y);
            case BACK -> skin.applyAsInt(u + 2 * p.d + p.w + p.w - 1 - x, v + p.d + y);
            case RIGHT -> skin.applyAsInt(u + p.d - 1 - z, v + p.d + y);
            case LEFT -> skin.applyAsInt(u + p.d + p.w + z, v + p.d + y);
            case UP -> skin.applyAsInt(u + p.d + x, v + p.d - 1 - z);
            default -> skin.applyAsInt(u + p.d + p.w + x, v + p.d - 1 - z);
        };
    }

    /** That colour of its skin as it is seen here: lighter (it hangs before what is black), and scuffed. */
    private static int worn(int argb, int x, int y, int z, int way) {
        int r = argb >> 16 & 255, g = argb >> 8 & 255, b = argb & 255;
        if (red(argb)) {
            // (Its eye: what is lit of it is drawn over it.)
            return EYE;
        }
        float k = hash(x * 31 + y * 17 + z * 7, 60 + way) < 0.06F ? 0.74F : 1;
        return light(r, k) << 16 | light(g, k) << 8 | Math.min(255, light(b, k) + 2);
    }

    /** Its eye all but gone out, and as it was. */
    private static final int EYE = 0x8E161B, EYE_LIT = 0xFF2E36;

    private static boolean red(int argb) {
        return (argb >> 16 & 255) > 150 && (argb >> 8 & 255) < 90;
    }

    /** Its eye, so lit (0 to 1), its head's place seen. */
    void eye(VertexConsumer out, Matrix4f to, float lit) {
        int rgb = 0;
        for (int shift = 0; shift <= 16; shift += 8) {
            rgb |= Math.round((EYE >> shift & 255) * (1 - lit) + (EYE_LIT >> shift & 255) * lit) << shift;
        }
        Vector3f p = new Vector3f();
        for (int[] eye : eyes) {
            float x0 = eye[0] - 4 - 0.04F, x1 = x0 + 1.08F, y1 = 8 - eye[1] + 0.04F, y0 = y1 - 1.08F;
            for (float[] c : new float[][]{{x0, y0}, {x1, y0}, {x1, y1}, {x0, y1}}) {
                to.transformPosition(c[0], c[1], 4.07F, p);
                out.addVertex(p.x, p.y, p.z).setColor(0xFF000000 | rgb);
            }
        }
    }

    private static int light(int c, float k) {
        return Math.min(255, Math.round((c * 1.6F + 14) * k));
    }

    // ---------------------------------------------------------------- cuts, and what runs from them

    private void cut(int piece, int way, float x0, float y0, float x1, float y1, float wide, float mx, float mz) {
        cut(piece, way, x0, y0, x1, y1, wide, mx, mz, piece == HEAD ? 8 : 0);
    }

    /**
     * A cut on that side of a piece, from (x0, y0) to (x1, y1) of it as it is seen from there (across from its left, down from
     * its part's top): black, gaping most in its middle, one lip of it pale; in steps of half a pixel.
     */
    private void cut(int piece, int way, float x0, float y0, float x1, float y1, float wide, float mx, float mz, float my) {
        float length = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        int n = Math.max(2, Math.round(length / 0.5F));
        for (int i = 0; i < n; i++) {
            float k = (i + 0.5F) / n, gape = wide * (0.45F + 0.55F * (float) Math.sin(Math.PI * k));
            float x = x0 + (x1 - x0) * k, y = y0 + (y1 - y0) * k, half = length / n / 2 + 0.06F;
            slab(piece, way, x - half, y - gape, x + half, y + gape * 0.5F, 0.34F, BLACK, mx, mz, my);
            if (k > 0.16F && k < 0.86F) {
                slab(piece, way, x - half, y - gape - 0.16F, x + half, y - gape, 0.37F, hash(i, piece * 7 + way) < 0.7F ? PALE_DARK : PALE, mx, mz, my);
            }
        }
    }

    private void run(int piece, int way, float x, float y, float length, float mx, float mz) {
        run(piece, way, x, y, length, mx, mz, piece == HEAD ? 8 : 0);
    }

    /** Black run down that side from (x, y), so long, a drop at its end, a little light on it. */
    private void run(int piece, int way, float x, float y, float length, float mx, float mz, float my) {
        slab(piece, way, x - 0.22F, y, x + 0.22F, y + length, 0.36F, BLACK, mx, mz, my);
        slab(piece, way, x - 0.36F, y + length - 0.6F, x + 0.36F, y + length + 0.15F, 0.46F, BLACK, mx, mz, my);
        slab(piece, way, x - 0.12F, y + length - 0.42F, x + 0.12F, y + length - 0.16F, 0.52F, WET, mx, mz, my);
    }

    /** A little slab lying on that side of a piece, so thick: across from x0 to x1, down from y0 to y1, as one looks at that side. */
    private void slab(int piece, int way, float x0, float y0, float x1, float y1, float out, int rgb, float mx, float mz, float my) {
        float top = my - y0, foot = my - y1;
        switch (way) {
            case FRONT -> box(piece, x0 - mx, foot, mz, x1 - mx, top, mz + out, rgb);
            case BACK -> box(piece, mx - x1, foot, -mz - out, mx - x0, top, -mz, rgb);
            case RIGHT -> box(piece, -mx - out, foot, x0 - mz, -mx, top, x1 - mz, rgb);
            case LEFT -> box(piece, mx, foot, mz - x1, mx + out, top, mz - x0, rgb);
            default -> {
            }
        }
    }

    /** A splinter of its skin, that pixel of it all over. */
    private void splinter(int piece, float x, float y, float z, float w, float h, float d, int u, int v) {
        box(piece, x, y, z, x + w, y + h, z + d, worn(skin.applyAsInt(u, v), u, v, 0, 0));
    }

    private void box(int piece, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        for (int way = 0; way < 6; way++) {
            pieces.get(piece).add(side(way, x0, y0, z0, x1, y1, z1, rgb));
        }
    }

    private static Side side(int way, float x0, float y0, float z0, float x1, float y1, float z1, int rgb) {
        return switch (way) {
            case FRONT -> new Side(new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, 0, 0, 1, rgb);
            case BACK -> new Side(new float[]{x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, 0, 0, -1, rgb);
            case RIGHT -> new Side(new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, -1, 0, 0, rgb);
            case LEFT -> new Side(new float[]{x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, 1, 0, 0, rgb);
            case UP -> new Side(new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, 0, 1, 0, rgb);
            default -> new Side(new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, 0, -1, 0, rgb);
        };
    }

    // ---------------------------------------------------------------- drawn

    /**
     * That piece of it, {@code to} its place seen: its sides lit by the way they look ({@code turned}: its turn alone); only
     * those that look towards {@code eye} (its own pixels; null: all of them).
     */
    void draw(VertexConsumer out, Matrix4f to, Matrix4f turned, int piece, @javax.annotation.Nullable Vector3f eye) {
        Vector3f p = new Vector3f(), n = new Vector3f();
        for (Side side : pieces.get(piece)) {
            if (eye != null && (eye.x - side.at[0]) * side.nx + (eye.y - side.at[1]) * side.ny + (eye.z - side.at[2]) * side.nz <= 0) {
                continue;
            }
            turned.transformDirection(side.nx, side.ny, side.nz, n);
            int argb = shade(side.rgb, n.x, n.y, n.z);
            for (int i = 0; i < 12; i += 3) {
                to.transformPosition(side.at[i], side.at[i + 1], side.at[i + 2], p);
                out.addVertex(p.x, p.y, p.z).setColor(argb);
            }
        }
    }

    /** As much of a colour as is seen of a side looking that way: most of what looks out of the wall, least of what looks at it. */
    static int shade(int rgb, float nx, float ny, float nz) {
        float k = (nz > 0 ? 1 : 0.6F) * nz * nz + 0.76F * nx * nx + (ny > 0 ? 0.95F : 0.7F) * ny * ny;
        return 0xFF000000 | Math.min(255, Math.round((rgb >> 16 & 255) * k)) << 16 | Math.min(255, Math.round((rgb >> 8 & 255) * k)) << 8
                | Math.min(255, Math.round((rgb & 255) * k));
    }

    /** Steady, 0 to 1, of two numbers. */
    static float hash(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ h >>> 13) * 1274126177;
        return ((h ^ h >>> 16) & 0xFFFF) / 65535F;
    }
}
