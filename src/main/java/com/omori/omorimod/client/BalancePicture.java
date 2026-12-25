package com.omori.omorimod.client;

/**
 * SOMETHING's balance game drawn pixel by pixel on its own small canvas (ARGB, {@link #W} by {@link #H}), as OMORI's
 * black windows edged in white: SOMETHING's eye open in the dark behind, following the circle; the board of the chase
 * corridor's own floor, on its point; the circle, white, edged black, a line in it turning as it rolls; under them the
 * time left. Plain arithmetic (client/BalanceScreen puts it on the screen; no words here).
 */
public final class BalancePicture {

    public static final int W = 240, H = 135;
    /** The window: its left, top, right, bottom (beyond). */
    private static final int LEFT = 18, TOP = 26, RIGHT = 222, BOTTOM = 112;
    /** The board: half its length, its thickness; the point it turns on (the middle of its top, lowered by half). */
    public static final int HALF = 74;
    private static final int THICK = 12, PIVOT_X = 120, PIVOT_Y = 78;
    public static final int RADIUS = 8;

    private static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF, GREY = 0xFF7B7B7B, DARK = 0xFF2E2E2E, RED = 0xFFC8102E;

    /** A picture's pixels. */
    public record Image(int w, int h, int[] px) {
        int at(int x, int y) {
            return px[y * w + x];
        }
    }

    /** The eye in {@code big} (a drawing on black), cut to it and shrunk to {@code high} pixels. */
    public static Image eyeOf(Image big, int high) {
        int x0 = big.w(), y0 = big.h(), x1 = -1, y1 = -1;
        for (int y = 0; y < big.h(); y++) {
            for (int x = 0; x < big.w(); x++) {
                if ((big.at(x, y) >> 16 & 255) > 40) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 < 0) {
            return big;
        }
        float step = (y1 - y0 + 1) / (float) high;
        int wide = Math.max(1, Math.round((x1 - x0 + 1) / step));
        int[] out = new int[wide * high];
        for (int y = 0; y < high; y++) {
            for (int x = 0; x < wide; x++) {
                out[y * wide + x] = big.at(Math.min(x1, x0 + (int) ((x + 0.5F) * step)), Math.min(y1, y0 + (int) ((y + 0.5F) * step)));
            }
        }
        return new Image(wide, high, out);
    }

    /** What it shows. */
    public static final class Now {
        /** Where the circle is (-1 to 1 along the board; past it, falling), the board's tilt, the time left (1 to 0). */
        public float x, tilt, left = 1;
        /** Ticks since the circle went off an end (under 0: on). */
        public float falling = -1;
        /** How shaken (0 to 1), and the way the last knock sent it (0: none showing). */
        public float shake;
        public int knocked;
        /** The eye open (0 shut to 1). */
        public float eye = 1;
        /** The window up (0 to 1: opening). */
        public float open = 1;
        /** A and D held. */
        public boolean a, d;
    }

    private final int[] px = new int[W * H];
    private final Image floor, eye;

    /** Its board of {@code floor} (the corridor's floor tile), its watcher {@code eye} (SOMETHING's eye, on black). */
    public BalancePicture(Image floor, Image eye) {
        this.floor = floor;
        this.eye = eye;
    }

    public int[] draw(Now now) {
        java.util.Arrays.fill(px, 0);
        int half = Math.round((BOTTOM - TOP) / 2F * Math.min(1, now.open)), mid = (TOP + BOTTOM) / 2;
        if (half < 2) {
            return px;
        }
        int sx = Math.round(now.shake * 3 * (float) Math.sin(now.shake * 43)), sy = Math.round(now.shake * 2 * (float) Math.cos(now.shake * 37));
        fill(LEFT + sx, mid - half + sy, RIGHT + sx, mid + half + sy, BLACK);
        boolean danger = Math.abs(now.x) > 0.72F;
        if (now.open >= 1) {
            watcher(now, sx, sy);
            board(now, sx, sy);
            circle(now, sx, sy);
            if (now.knocked != 0) {
                mark(PIVOT_X - now.knocked * (HALF + 8) + sx, TOP + 14 + sy);
            }
        }
        frame(LEFT + sx, mid - half + sy, RIGHT + sx, mid + half + sy, danger ? RED : WHITE);
        if (now.open >= 1) {
            timer(now);
            key(LEFT + 4, BOTTOM + 8, now.a, false);
            key(RIGHT - 17, BOTTOM + 8, now.d, true);
        }
        return px;
    }

    /** SOMETHING's eye, small, high in the dark, its pupil after the circle. */
    private void watcher(Now now, int sx, int sy) {
        if (eye == null || now.eye <= 0) {
            return;
        }
        int w = eye.w(), h = eye.h(), x0 = PIVOT_X - w / 2 + sx + Math.round(Math.max(-1, Math.min(1, now.x)) * 5), y0 = TOP + 6 + sy;
        int open = Math.round(h * Math.min(1, now.eye) / 2F);
        for (int y = h / 2 - open; y < h / 2 + open; y++) {
            for (int x = 0; x < w; x++) {
                int c = eye.at(x, y);
                int light = (c >> 16 & 255);
                if (light > 40) {
                    // (Dim: behind the game, not of it.)
                    int v = light * 6 / 10;
                    set(x0 + x, y0 + y, 0xFF000000 | v << 16 | v << 8 | v);
                }
            }
        }
    }

    private void board(Now now, int sx, int sy) {
        float cos = (float) Math.cos(now.tilt), sin = (float) Math.sin(now.tilt);
        // Its point: a wedge of the same wood.
        for (int y = 0; y < 16; y++) {
            int wide = 2 + y * 3 / 4;
            for (int x = -wide; x <= wide; x++) {
                int c = Math.abs(x) == wide || y == 15 ? WHITE : floorAt(x + 64, y + 7);
                set(PIVOT_X + x + sx, PIVOT_Y + THICK / 2 + y + sy, c);
            }
        }
        for (int y = PIVOT_Y - 40; y < PIVOT_Y + 40; y++) {
            for (int x = PIVOT_X - HALF - 4; x <= PIVOT_X + HALF + 4; x++) {
                // Where it is on the board (along it, and down from its middle).
                float dx = x + 0.5F - PIVOT_X, dy = y + 0.5F - PIVOT_Y;
                float u = dx * cos + dy * sin, v = -dx * sin + dy * cos;
                if (u < -HALF || u >= HALF || v < -THICK / 2F || v >= THICK / 2F) {
                    continue;
                }
                boolean edge = u < -HALF + 1 || u >= HALF - 1 || v < -THICK / 2F + 1 || v >= THICK / 2F - 1;
                set(x + sx, y + sy, edge ? WHITE : floorAt((int) (u + HALF), (int) (v + THICK / 2F) + 3));
            }
        }
    }

    /** The corridor's floor, its grain lighter (to be seen on the black). */
    private int floorAt(int u, int v) {
        int c = floor == null ? BLACK : floor.at(Math.floorMod(u, floor.w()), Math.floorMod(v, floor.h()));
        return (c >> 16 & 255) > 40 ? GREY : DARK;
    }

    private void circle(Now now, int sx, int sy) {
        float cos = (float) Math.cos(now.tilt), sin = (float) Math.sin(now.tilt);
        float along = now.x * HALF, up = THICK / 2F + RADIUS;
        float cx = PIVOT_X + along * cos + up * sin, cy = PIVOT_Y + along * sin - up * cos;
        if (now.falling >= 0) {
            // Off its end: on outward, and down.
            cx += Math.signum(now.x) * now.falling * 2.2F;
            cy += 0.35F * now.falling * now.falling;
        }
        cx += sx;
        cy += sy;
        float turn = along / RADIUS;
        float lx = (float) Math.cos(turn), ly = (float) Math.sin(turn);
        for (int y = (int) cy - RADIUS - 1; y <= (int) cy + RADIUS + 1; y++) {
            for (int x = (int) cx - RADIUS - 1; x <= (int) cx + RADIUS + 1; x++) {
                float dx = x + 0.5F - cx, dy = y + 0.5F - cy, d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d > RADIUS + 0.5F || y >= BOTTOM - 1) {
                    continue;
                }
                int c = d > RADIUS - 1 ? BLACK : dx + dy > RADIUS * 0.55F ? 0xFFB9B9B9 : WHITE;
                // A line from its middle to its rim: it rolls.
                float on = dx * lx + dy * ly, off = Math.abs(dy * lx - dx * ly);
                if (on >= 0 && on < RADIUS - 1 && off < 1) {
                    c = BLACK;
                }
                set(x, y, c);
            }
        }
    }

    /** A knock coming: a red mark on that side. */
    private void mark(int x, int y) {
        fill(x - 1, y - 6, x + 2, y + 2, RED);
        fill(x - 1, y + 4, x + 2, y + 7, RED);
    }

    private void timer(Now now) {
        int x0 = 50, x1 = 190, y0 = BOTTOM + 10, y1 = BOTTOM + 17;
        fill(x0, y0, x1, y1, BLACK);
        frame(x0, y0, x1, y1, WHITE);
        int full = Math.round((x1 - x0 - 4) * Math.max(0, Math.min(1, now.left)));
        fill(x0 + 2, y0 + 2, x0 + 2 + full, y1 - 2, now.left < 0.2F ? RED : WHITE);
    }

    /** A key's box (its letter is written over it): lit while held, an arrow's head beside it. */
    private void key(int x, int y, boolean held, boolean right) {
        fill(x, y, x + 13, y + 13, held ? WHITE : BLACK);
        frame(x, y, x + 13, y + 13, WHITE);
        for (int i = 0; i < 4; i++) {
            int ax = right ? x + 19 - i : x - 7 + i;
            fill(ax, y + 6 - i, ax + 1, y + 7 + i, WHITE);
        }
    }

    private void frame(int x0, int y0, int x1, int y1, int c) {
        fill(x0, y0, x1, y0 + 1, c);
        fill(x0, y1 - 1, x1, y1, c);
        fill(x0, y0, x0 + 1, y1, c);
        fill(x1 - 1, y0, x1, y1, c);
        // (OMORI's windows: a second line just inside.)
        if (x1 - x0 > 40 && y1 - y0 > 20) {
            fill(x0 + 2, y0 + 2, x1 - 2, y0 + 3, c);
            fill(x0 + 2, y1 - 3, x1 - 2, y1 - 2, c);
            fill(x0 + 2, y0 + 2, x0 + 3, y1 - 2, c);
            fill(x1 - 3, y0 + 2, x1 - 2, y1 - 2, c);
        }
    }

    private void fill(int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                set(x, y, c);
            }
        }
    }

    private void set(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < W && y < H) {
            px[y * W + x] = c;
        }
    }
}
