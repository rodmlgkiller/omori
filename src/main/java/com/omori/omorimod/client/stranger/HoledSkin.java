package com.omori.omorimod.client.stranger;

import com.mojang.blaze3d.platform.NativeImage;

import java.util.Random;

/**
 * A skin full of holes, for the shell that comes through the door after STRANGER's last stand (the user, 2026-12-31:
 * "estando agujereado en su avatar por muchas partes y dañado gravemente"): out of whatever skin it is given, pixels
 * taken away right through each part of it (the same ones on the side opposite, and on what it wears over it, so that
 * one sees through), chunks off its edges and corners, what is left round each hole burnt dark, and scuffed all over.
 * The same every time. Nothing is drawn onto it: its own pixels, some gone, some darkened.
 */
public final class HoledSkin {

    /** Each part's unfolded box (skin pixels: where it begins, its width, height, depth), and what is worn over it: the arms' width set by its kind. */
    private static final int HEAD = 0, BODY = 1, RIGHT_ARM = 2, LEFT_ARM = 3, RIGHT_LEG = 4, LEFT_LEG = 5;
    private static final int[][][] PARTS = {
            {{0, 0, 8, 8, 8}, {32, 0, 8, 8, 8}},
            {{16, 16, 8, 12, 4}, {16, 32, 8, 12, 4}},
            {{40, 16, 4, 12, 4}, {40, 32, 4, 12, 4}},
            {{32, 48, 4, 12, 4}, {48, 48, 4, 12, 4}},
            {{0, 16, 4, 12, 4}, {0, 32, 4, 12, 4}},
            {{16, 48, 4, 12, 4}, {0, 48, 4, 12, 4}}};
    /** A part's sides. */
    private static final int FRONT = 0, BACK = 1, RIGHT = 2, LEFT = 3, TOP = 4;

    private final NativeImage skin;
    /** Pixels of the picture to one of a skin (bigger skins: more). */
    private final int fine;
    private final boolean slim;
    /** What has been taken away, by skin pixel. */
    private final boolean[][] gone = new boolean[64][64];

    private HoledSkin(NativeImage skin, boolean slim) {
        this.skin = skin;
        this.slim = slim;
        this.fine = Math.max(1, skin.getWidth() / 64);
    }

    /** {@code skin} itself, holed (slim: its arms three pixels wide). */
    public static NativeImage of(NativeImage skin, boolean slim) {
        if (skin.getWidth() < 64 || skin.getHeight() < skin.getWidth()) {
            // (Not laid out as today's skins are: left as it is.)
            return skin;
        }
        HoledSkin holed = new HoledSkin(skin, slim);
        holed.holes();
        holed.burn();
        return skin;
    }

    private int width(int part) {
        return slim && (part == RIGHT_ARM || part == LEFT_ARM) ? 3 : PARTS[part][0][2];
    }

    /** A skin pixel of that part's side (as that side is seen from outside: across from its left, down from its top), in what is worn over it or under. */
    private int[] at(int part, int layer, int side, int x, int y) {
        int[] box = PARTS[part][layer];
        int w = width(part), d = box[4], u = box[0], v = box[1];
        return switch (side) {
            case FRONT -> new int[]{u + d + x, v + d + y};
            case BACK -> new int[]{u + d + w + d + x, v + d + y};
            case RIGHT -> new int[]{u + x, v + d + y};
            case LEFT -> new int[]{u + d + w + x, v + d + y};
            default -> new int[]{u + d + x, v + y};
        };
    }

    private void take(int part, int side, int x, int y) {
        int w = width(part), h = PARTS[part][0][3], d = PARTS[part][0][4];
        int across = side == FRONT || side == BACK || side == TOP ? w : d, down = side == TOP ? d : h;
        if (x < 0 || y < 0 || x >= across || y >= down) {
            return;
        }
        for (int layer = 0; layer < 2; layer++) {
            int[] p = at(part, layer, side, x, y);
            gone[p[0]][p[1]] = true;
        }
    }

    /** Right through it from its front: that pixel, and the one behind it on its back. */
    private void through(int part, int x, int y) {
        take(part, FRONT, x, y);
        take(part, BACK, width(part) - 1 - x, y);
    }

    /** Right through it from side to side. */
    private void across(int part, int x, int y) {
        take(part, RIGHT, x, y);
        take(part, LEFT, PARTS[part][0][4] - 1 - x, y);
    }

    /** A hole through it from its front, round about that pixel: ragged, of about that many pixels. */
    private void hole(Random random, int part, int x, int y, int pixels) {
        through(part, x, y);
        int px = x, py = y;
        for (int i = 1; i < pixels; i++) {
            if (random.nextBoolean()) {
                px = x + random.nextInt(3) - 1;
            } else {
                py = y + random.nextInt(3) - 1;
            }
            through(part, px, py);
        }
    }

    /** A chunk off one of its upright edges: its front's and its back's outermost pixels and all of that side between, {@code tall} rows from {@code y}. */
    private void bite(int part, boolean right, int y, int tall) {
        int w = width(part), d = PARTS[part][0][4];
        for (int row = y; row < y + tall; row++) {
            take(part, FRONT, right ? 0 : w - 1, row);
            take(part, BACK, right ? w - 1 : 0, row);
            for (int s = 0; s < d; s++) {
                take(part, right ? RIGHT : LEFT, s, row);
            }
        }
    }

    private void holes() {
        Random random = new Random(0x5E11_0D0EL);
        // Its chest and belly: shot through, a chunk off its side.
        hole(random, BODY, 2, 2, 4);
        hole(random, BODY, 5, 4, 3);
        hole(random, BODY, 3, 7, 5);
        hole(random, BODY, 6, 9, 3);
        hole(random, BODY, 1, 10, 2);
        bite(BODY, false, 6, 2);
        // Its arms and legs: through each a few times, a chunk off an edge of each, a pixel gone here and there.
        for (int limb = RIGHT_ARM; limb <= LEFT_LEG; limb++) {
            int w = width(limb);
            boolean right = limb == RIGHT_ARM || limb == RIGHT_LEG;
            hole(random, limb, random.nextInt(w), 1 + random.nextInt(3), 2);
            hole(random, limb, random.nextInt(w), 5 + random.nextInt(2), 3);
            hole(random, limb, random.nextInt(w), 8 + random.nextInt(2), 2);
            bite(limb, right == (limb < RIGHT_LEG), 3 + random.nextInt(5), 1 + random.nextInt(2));
            across(limb, 1 + random.nextInt(2), 2 + random.nextInt(8));
            for (int i = 0; i < 3; i++) {
                through(limb, random.nextInt(w), random.nextInt(12));
            }
        }
        // Its head: a corner of it gone (its front, its top and its side there), a hole through behind its face's edge.
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                take(HEAD, FRONT, 6 + i, j);
                take(HEAD, TOP, 6 + i, 6 + j);
                take(HEAD, LEFT, i, j);
            }
        }
        take(HEAD, FRONT, 5, 0);
        take(HEAD, TOP, 5, 7);
        across(HEAD, 1, 5);
        across(HEAD, 2, 5);
        across(HEAD, 1, 6);
        through(HEAD, 0, 6);
        through(HEAD, 0, 7);
    }

    /** What is gone taken out of the picture; what is left beside it burnt dark; all of it scuffed. */
    private void burn() {
        Random random = new Random(0x5C0F_F5L);
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 64; x++) {
                if (gone[x][y]) {
                    shade(x, y, -1);
                    continue;
                }
                int beside = 0, corner = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if ((dx != 0 || dy != 0) && nx >= 0 && ny >= 0 && nx < 64 && ny < 64 && gone[nx][ny]) {
                            if (dx == 0 || dy == 0) {
                                beside++;
                            } else {
                                corner++;
                            }
                        }
                    }
                }
                float scuff = random.nextFloat();
                shade(x, y, beside > 0 ? 0.28F : corner > 0 ? 0.55F : scuff < 0.07F ? 0.6F : scuff < 0.2F ? 0.84F : 1);
            }
        }
    }

    /** That skin pixel's own colour, that much of it (1: as it is; under 0: gone). */
    private void shade(int x, int y, float much) {
        if (much == 1) {
            return;
        }
        for (int fy = y * fine; fy < (y + 1) * fine && fy < skin.getHeight(); fy++) {
            for (int fx = x * fine; fx < (x + 1) * fine && fx < skin.getWidth(); fx++) {
                int abgr = skin.getPixelRGBA(fx, fy);
                if (much < 0) {
                    skin.setPixelRGBA(fx, fy, 0);
                    continue;
                }
                int out = abgr & 0xFF000000;
                for (int shift = 0; shift <= 16; shift += 8) {
                    out |= Math.round((abgr >> shift & 0xFF) * much) << shift;
                }
                skin.setPixelRGBA(fx, fy, out);
            }
        }
    }
}
