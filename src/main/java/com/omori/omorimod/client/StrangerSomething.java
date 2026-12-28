package com.omori.omorimod.client;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * BASIL's SOMETHING round STRANGER for the rest of the fight (the user, 2026-12-28: "el something de basil hazlo sprite
 * extruido usando de base puedes usar el something de la church y ponerle la cara y los dientes de los sprites del juego,
 * importante que tengas en cuenta que solo se esta viendo de esta forma por el estilo del juego pero esta colocado como
 * un flotador rodeando la cintura de stranger con sus dientes"). Its drawing is flat only because OMORI's is: here it is a
 * ring round STRANGER's waist, every part of it OMORI's own drawing given thickness (tools/stranger/FloatArt):
 * <ul>
 * <li>the church's SOMETHING, lying round it, its two poses in turn, its tendrils writhing, their tips curled up;</li>
 * <li>its mouth round the waist: the lower jaw before it (teeth up), the upper one behind (teeth down), meeting at its
 * sides, its lips the game's stippled black, the teeth and fangs the game's;</li>
 * <li>its eyes: the slanted one at its right corner, as in the game, the other on its upper lip.</li>
 * </ul>
 * It comes out of STRANGER's back, its jaws close round from behind and snap shut, its eyes open; then it chews slowly,
 * bites now and then, blinks and writhes.
 * <p>
 * Only geometry, in the pixels of STRANGER's body (x to its left, y down from its neck, z behind it): drawn in the game by
 * {@link StrangerWounds}, every face of its own light.
 */
final class StrangerSomething {

    /**
     * A face: its corners, its way, the place of the atlas on it ({@code a} at (u0, v0), {@code b} at (u0, v1),
     * {@code c} at (u1, v1), {@code d} at (u1, v0), in texels), its colour.
     */
    interface Out {
        void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f normal, float u0, float v0, float u1, float v1, int colour);
    }

    /** Which of the atlas's texels are there. */
    interface Pixels {
        boolean at(int x, int y);
    }

    static final int ATLAS_W = 320, ATLAS_H = 240;

    private StrangerSomething() {
    }

    /** The whole of it, {@code grown} (0 to 1) out of it, at {@code time} (ticks). */
    static void draw(Out out, Pixels pixels, float time, float grown) {
        mass(out, pixels, time, grown);
        mouth(out, pixels, time, grown);
        eyes(out, pixels, time, grown);
    }

    // ---------------------------------------------------------------- a sprite given thickness

    /** Where a point (x, y texels from its left top) of a sprite goes, on its front ({@code face} -1) or its back (1). */
    private interface Shape {
        Vector3f at(float x, float y, int face);
    }

    /** Which of a sprite's parts are there now (at a texel of it). */
    private interface Kept {
        boolean at(float x, float y);
    }

    /**
     * A sprite of the atlas cut up: its cells with something in them (x, y, w, h), its outward edges (x, y, side, texels
     * along: up to 3 in a row as one).
     */
    private record Cut(int[] cells, int[] edges) {
    }

    private static final Map<String, Cut> CUTS = new HashMap<>();

    private static Cut cut(Pixels pixels, int u, int v, int w, int h, int cell) {
        return CUTS.computeIfAbsent(u + "," + v + "," + w + "x" + h + "/" + cell, key -> {
            List<Integer> cells = new ArrayList<>(), edges = new ArrayList<>();
            for (int cy = 0; cy < h; cy += cell) {
                for (int cx = 0; cx < w; cx += cell) {
                    int cw = Math.min(cell, w - cx), ch = Math.min(cell, h - cy);
                    boolean any = false;
                    for (int y = cy; y < cy + ch; y++) {
                        for (int x = cx; x < cx + cw; x++) {
                            any |= pixels.at(u + x, v + y);
                        }
                    }
                    if (any) {
                        cells.addAll(List.of(cx, cy, cw, ch));
                    }
                }
            }
            int[][] out = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
            for (int side = 0; side < 4; side++) {
                // (Left and right edges run down the sprite, top and bottom ones across it.)
                boolean down = side < 2;
                for (int line = 0; line < (down ? w : h); line++) {
                    int run = 0;
                    for (int at = 0; at <= (down ? h : w); at++) {
                        int x = down ? line : at, y = down ? at : line;
                        boolean edge = at < (down ? h : w) && pixels.at(u + x, v + y) && !(x + out[side][0] >= 0 && y + out[side][1] >= 0
                                && x + out[side][0] < w && y + out[side][1] < h && pixels.at(u + x + out[side][0], v + y + out[side][1]));
                        if (edge) {
                            run++;
                        }
                        if (run > 0 && (!edge || run == 3)) {
                            int from = at - run + (edge ? 1 : 0);
                            edges.addAll(List.of(down ? line : from, down ? from : line, side, run));
                            run = 0;
                        }
                    }
                }
            }
            return new Cut(cells.stream().mapToInt(Integer::intValue).toArray(), edges.stream().mapToInt(Integer::intValue).toArray());
        });
    }

    /** The w x h sprite at (u, v), its faces in cells of {@code cell} texels, its edges texel by texel, shaped. */
    private static void sprite(Out out, Pixels pixels, int u, int v, int w, int h, int cell, Shape shape, Kept kept, int face, int edge) {
        Cut cut = cut(pixels, u, v, w, h, cell);
        Vector3f[][] made = new Vector3f[2][(w + 1) * (h + 1)];
        BiFunction<Integer, Integer, Vector3f> front = (x, y) -> corner(shape, made, w, x, y, -1),
                back = (x, y) -> corner(shape, made, w, x, y, 1);
        int[] c = cut.cells;
        for (int i = 0; i < c.length; i += 4) {
            int x0 = c[i], y0 = c[i + 1], x1 = x0 + c[i + 2], y1 = y0 + c[i + 3];
            if (!kept.at((x0 + x1) / 2F, (y0 + y1) / 2F)) {
                continue;
            }
            Vector3f normal = new Vector3f(front.apply(x0, y0)).sub(back.apply(x0, y0));
            if (normal.lengthSquared() < 1e-8F) {
                continue;
            }
            normal.normalize();
            out.quad(front.apply(x0, y0), front.apply(x0, y1), front.apply(x1, y1), front.apply(x1, y0), normal, u + x0, v + y0, u + x1,
                    v + y1, face);
            out.quad(back.apply(x0, y0), back.apply(x0, y1), back.apply(x1, y1), back.apply(x1, y0), new Vector3f(normal).negate(), u + x0,
                    v + y0, u + x1, v + y1, face);
        }
        int[] e = cut.edges;
        for (int i = 0; i < e.length; i += 4) {
            int x = e[i], y = e[i + 1], side = e[i + 2], run = e[i + 3];
            if (!kept.at(side < 2 ? x + 0.5F : x + run / 2F, side < 2 ? y + run / 2F : y + 0.5F)) {
                continue;
            }
            // (The edge's two ends; its way out, from the texel's other side.)
            int ax = side == 1 ? x + 1 : x, ay = side == 3 ? y + 1 : y, bx = side >= 2 ? x + run : ax, by = side >= 2 ? ay : y + run;

            int ix = side == 0 ? ax + 1 : side == 1 ? ax - 1 : ax, iy = side == 2 ? ay + 1 : side == 3 ? ay - 1 : ay;
            Vector3f normal = new Vector3f(front.apply(ax, ay)).sub(front.apply(ix, iy));
            if (normal.lengthSquared() < 1e-8F) {
                continue;
            }
            normal.normalize();
            out.quad(front.apply(ax, ay), back.apply(ax, ay), back.apply(bx, by), front.apply(bx, by), normal, u + x + 0.25F, v + y + 0.25F,
                    u + x + 0.75F, v + y + 0.75F, edge);
        }
    }

    private static Vector3f corner(Shape shape, Vector3f[][] made, int w, int x, int y, int face) {
        Vector3f[] of = made[face < 0 ? 0 : 1];
        int at = y * (w + 1) + x;
        if (of[at] == null) {
            of[at] = shape.at(x, y, face);
        }
        return of[at];
    }

    // ---------------------------------------------------------------- the church's SOMETHING round it

    /** Its frame: the body's middle, unbent out to {@code STILL} of it; a model pixel a texel times {@code SCALE}. */
    private static final float BODY_X = 80, BODY_Y = 106, STILL = 24, SCALE = 0.27F;
    /** Its height round the hips, and how much higher it is behind than before (a pixel up a pixel back). */
    private static final float WAIST = 11.8F, TILT = 0.14F;


    private static void mass(Out out, Pixels pixels, float time, float grown) {
        float t = time / 20, come = ease(grown * 2), reach = grown * 1.6F * 125;
        if (come <= 0) {
            return;
        }
        int pose = (int) (time / 9.2F) % 2;
        // (The sprite at half the picture's size: its points, twice over, the picture's.)
        Shape shape = (sx, sy, face) -> {
            float x = sx * 2, y = sy * 2;
            float dx = x - BODY_X, dy = y - BODY_Y, far = (float) Math.sqrt(dx * dx + dy * dy);
            float loose = clamp01((far - STILL) / 70);
            float angle = (float) Math.atan2(dy, dx);
            float across = loose * (5.5F * sin(t * 2.3F - far * 0.085F + angle * 3) + 2 * sin(t * 3.7F + angle * 7));
            float away = loose * 2.5F * sin(t * 1.4F + angle * 2);
            float px = x - sin(angle) * across + cos(angle) * away, py = y + cos(angle) * across + sin(angle) * away;
            float mx = (px - BODY_X) * SCALE, mz = -(py - BODY_Y) * SCALE + (1 - come) * 4;
            // (Thick round the waist, thin at its tips.)
            float half = (1.3F - 0.9F * ease((far - 14) / 40)) * come;
            // (Before it, dipped under its lower jaw: its teeth seen; behind, rising.)
            float my = WAIST - mz * TILT + Math.max(0, -mz) * 0.35F - loose * loose * 4 + loose * 1.6F * sin(t * 1.7F - far * 0.07F + angle * 5);
            return new Vector3f(mx, my + face * half, mz);
        };
        // (Out of it as far as it has grown; none of it inside its mouth, STRANGER's hips through it, nor before its
        // lower jaw, its teeth to be seen: the church picture's lower half lies before.)
        Kept kept = (sx, sy) -> {
            float dx = sx * 2 - BODY_X, dy = sy * 2 - BODY_Y, mx = dx * SCALE, mz = -dy * SCALE, m = middling(mx);
            boolean within = Math.abs(mx) < corner(mx) && mz > -(BEFORE + 2.6F) * m - 0.3F && mz < (BEHIND - 0.8F) * m + 0.3F;
            return dx * dx + dy * dy <= reach * reach && !within;
        };
        sprite(out, pixels, pose * 80, 0, 80, 100, 4, shape, kept, 0xFFC4C4D4, 0xFFFFFFFF);

    }

    // ---------------------------------------------------------------- its mouth round the hips

    /**
     * Its mouth, not a round ring (the user: "no lo hagas completamente redondo"): as in the game's drawing, a long mouth
     * with pointed corners, the eye's (STRANGER's right) longer and higher, its lips uneven, round STRANGER's hips. How far
     * its corners are to its right and left, and how far before and behind it goes at its middle.
     */
    private static final float RIGHT = 13.6F, LEFT = 12, BEFORE = 5.6F, BEHIND = 5;
    /** Its height round the hips; how far down its lower jaw dips before it, how far up its upper one rises behind. */
    private static final float HIP = 11.4F, LOWER = 2.6F, UPPER = 3.2F;
    private static final float GUM = 0.45F, TEETH = 0.95F, FANG = 0.85F;

    private static float corner(float x) {
        return x < 0 ? RIGHT : LEFT;
    }

    /** 1 at its middle, 0 at its corners. */
    private static float middling(float x) {
        return Math.max(0, 1 - (float) Math.pow(Math.min(1, Math.abs(x) / corner(x)), 2.2));
    }

    /** Its jaws' way out at {@code x}: {@code jaw} 1 the lower one (before), -1 the upper one (behind). */
    private static Vector3f outward(int jaw, float x) {
        float c = corner(x), slope = (jaw > 0 ? BEFORE : -BEHIND) * 2.2F * (float) Math.pow(Math.min(1, Math.abs(x) / c), 1.2) / c
                * Math.signum(x);
        return new Vector3f(jaw * slope, 0, -jaw).normalize();
    }

    /** Where on a jaw, {@code x} along it, at height {@code y}, {@code out} further out. */
    private static Vector3f on(int jaw, float x, float y, float out) {
        float z = (jaw > 0 ? -BEFORE : BEHIND) * middling(x) + jaw * 0.3F * sin(x * 1.9F + jaw);
        Vector3f way = outward(jaw, x);
        return new Vector3f(x + way.x * out, y - z * TILT, z + way.z * out);
    }

    /** Its teeth's roots along a jaw: the lower one dipping, the upper one rising, meeting at its corners, uneven. */
    private static float lip(int jaw, float x, float open) {
        float m = middling(x), side = Math.abs(x) / corner(x);
        float corners = HIP + (x < 0 ? -1.8F : -0.3F) * side * side;
        float uneven = 0.35F * sin(x * 1.3F + jaw * 1.7F) + 0.22F * sin(x * 2.9F + jaw);
        return corners + jaw * (jaw > 0 ? LOWER + open * 2.6F : UPPER + open * 2.2F) * m + uneven * m;
    }

    /** How wide its mouth is: 0 shut as it goes, more opening. */
    private static float opening(float time, float grown) {
        float shut = clamp01((grown - 0.74F) / 0.1F);
        float open = 1 - shut * shut;
        if (grown >= 0.84F && grown < 0.94F) {
            open = -0.3F * sin((grown - 0.84F) / 0.1F * (float) Math.PI);
        }
        if (grown >= 1) {
            // (Chewing slowly; now and then a bite: open, then shut hard.)
            float bite = (time % 83) < 14 ? sin((time % 83) / 14 * TAU) * 0.45F : 0;
            open += 0.07F * sin(time * 0.11F) + bite;
        }
        return open;
    }

    private static void mouth(Out out, Pixels pixels, float time, float grown) {
        // (Its jaws out of its back, round both sides to before it.)
        float swept = ease((grown - 0.3F) / 0.4F);
        if (swept <= 0) {
            return;
        }
        float open = opening(time, grown);
        for (int of = -1; of <= 1; of += 2) {
            int jaw = of;
            // Its lips and gums, the game's black round its mouth, thinning to its corners.
            sprite(out, pixels, 64, 212, 96, 8, 8, (x, y, face) -> {
                float along = along(x / 96, 1), thin = 0.45F + 0.55F * middling(along);
                return on(jaw, along, lip(jaw, along, open) + jaw * ((8 - y) * GUM * thin - 0.3F), -face * 0.95F * thin);
            }, (x, y) -> shown(jaw, along(x / 96, 1), swept), 0xFF9C9CB0, 0xFFD8D8E8);
            // Behind its teeth, the black inside its mouth.
            sprite(out, pixels, 64, 217, 96, 3, 8, (x, y, face) -> {
                float along = along(x / 96, 0.97F), size = 0.3F + 0.7F * middling(along);
                return on(jaw, along, lip(jaw, along, open) - jaw * (y * 1.35F * size - 0.2F), -0.55F - face * 0.15F);
            }, (x, y) -> shown(jaw, along(x / 96, 0.97F), swept), 0xFF2A2A38, 0xFF2A2A38);
            // Its teeth, the game's row of them, smaller toward its corners.
            sprite(out, pixels, 0, 200, 60, 4, 1, (x, y, face) -> {
                float along = along(x / 60, 0.9F), size = 0.55F + 0.45F * middling(along);
                return on(jaw, along, lip(jaw, along, open) - jaw * (y * TEETH * size + 0.2F), 0.25F - face * 0.3F);
            }, (x, y) -> shown(jaw, along(x / 60, 0.9F), swept), 0xFFFFFFFF, 0xFFC8C8D6);
            // Its big fangs, two on each jaw.
            for (int side = -1; side <= 1; side += 2) {
                float at = along(side < 0 ? 0.19F : 0.81F, 1);
                if (!shown(jaw, at, swept)) {
                    continue;
                }
                int mirror = side;
                sprite(out, pixels, 64, 200, 6, 6, 1, (x, y, face) -> {
                    float along = at + mirror * (x - 3) * FANG;
                    return on(jaw, along, lip(jaw, along, open) - jaw * (y * FANG - 0.5F), 0.45F - face * 0.45F);
                }, (x, y) -> true, 0xFFFFFFFF, 0xFFD0D0DC);
            }
        }
    }

    /** {@code part} (0 to 1) of its mouth from its right corner to its left, {@code of} of its length. */
    private static float along(float part, float of) {
        return (-RIGHT + part * (RIGHT + LEFT)) * of;
    }

    /** Come round by now: from behind, round its corners to before. */
    private static boolean shown(int jaw, float x, float swept) {
        float side = Math.min(1, Math.abs(x) / corner(x));
        return (jaw < 0 ? side * 0.5F : 1 - side * 0.5F) <= swept + 1e-3F;
    }

    // ---------------------------------------------------------------- its eyes

    private static void eyes(Out out, Pixels pixels, float time, float grown) {
        float come = ease((grown - 0.82F) / 0.18F);
        if (come <= 0) {
            return;
        }
        float open = opening(time, grown);
        // The slanted one, past its mouth's right corner (the left to whoever faces it), as in the game.
        float corner = -RIGHT * 0.93F;
        Vector3f way = new Vector3f(-0.55F, 0, -0.83F).normalize();
        eye(out, pixels, 32, 212, 16, 26, on(1, corner, lip(1, corner, open) - 1.2F, 0).add(way.x * 1.2F, 0, way.z * 1.2F), way, 0.36F,
                come * blink(time, 97, 0));


        // The other on its upper lip, to its right behind.
        float at = -RIGHT * 0.5F;
        Vector3f back = outward(-1, at);
        eye(out, pixels, 0, 212, 25, 11, on(-1, at, lip(-1, at, open) - 2.6F, 1.3F), back, 0.27F, come * blink(time, 131, 40));
    }

    /** An eye at {@code at}, facing {@code way}, {@code open} (0 to 1) of it. */
    private static void eye(Out out, Pixels pixels, int u, int v, int w, int h, Vector3f at, Vector3f way, float scale, float open) {
        if (open <= 0.02F) {
            return;
        }
        // (The viewer's right, looking against its way.)
        Vector3f across = new Vector3f(-way.z, 0, way.x).normalize();
        sprite(out, pixels, u, v, w, h, 1, (x, e, face) -> {
            float along = (x - w / 2F) * scale, down = (e - h / 2F) * scale * open;
            return new Vector3f(at).add(across.x * along, down, across.z * along).add(way.x * -face * 0.45F, 0, way.z * -face * 0.45F);
        }, (x, e) -> true, 0xFFFFFFFF, 0xFFB0B0C0);
    }

    /** 1 open, 0 shut: a blink of 5 ticks every {@code every}. */
    private static float blink(float time, int every, int at) {
        float in = (time + at) % every;
        return in < 5 ? Math.abs(in - 2.5F) / 2.5F : 1;
    }

    // ----------------------------------------------------------------

    private static final float TAU = (float) (Math.PI * 2);

    private static float sin(float a) {
        return (float) Math.sin(a);
    }

    private static float cos(float a) {
        return (float) Math.cos(a);
    }

    private static float clamp01(float x) {
        return Math.max(0, Math.min(1, x));
    }

    private static float ease(float x) {
        x = clamp01(x);
        return x * x * (3 - 2 * x);
    }
}
