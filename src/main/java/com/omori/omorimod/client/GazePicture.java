package com.omori.omorimod.client;

/**
 * SOMETHING's game drawn pixel by pixel on its own small canvas (ARGB, {@link #W} by {@link #H}): a window edged in
 * white, as OMORI's are, that is what OMORI sees, the corridor's own boards going by as the eyes turn; SOMETHING, its
 * own sheet as it walks, comes apart and takes shape, against a pale mist (black on black is not seen); corners in the
 * middle, where looking at it counts, red while it is; an eye at the window's edge when it is out of sight; the dark
 * closing in as it is looked at; under the window, how much it has been looked at, the time left, and the four keys.
 * Plain arithmetic (client/GazeScreen puts it on the screen; no words here).
 */
public final class GazePicture {

    public static final int W = 240, H = 135;
    /** The window: its left, top, right, bottom (beyond); its middle. */
    private static final int LEFT = 8, TOP = 16, RIGHT = 232, BOTTOM = 108;
    public static final int CX = 120, CY = 62;
    /** The keys' boxes (left, top), 11 pixels each way: up, left, down, right. */
    public static final int[][] KEYS = {{23, 111}, {11, 123}, {23, 123}, {35, 123}};
    private static final int FRAME_W = 32, FRAME_H = 64;
    /** Its walk, its columns of the sheet's first row. */
    private static final int[] WALK = {1, 0, 1, 2};
    private static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF, RED = 0xFFC8102E, DIM = 0xFF6E6E6E;
    private static final int[] DITHER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    /** A picture's pixels. */
    public record Image(int w, int h, int[] px) {
        int at(int x, int y) {
            return px[y * w + x];
        }
    }

    /** What it shows. */
    public static final class Now {
        /** Where the eyes are, and where SOMETHING is (GazeGame's plane). */
        public float x, y, sx, sy;
        /** How much it has been looked at (0 to 1), whether it is now; the time left (1 to 0). */
        public float look, left = 1;
        public boolean seen;
        /** It: walking (its step), drawing back (shaking, a mark over it), or a frame of its forming (under 0: none). */
        public int step, forming = -1;
        public boolean winds;
        /** Lost: how far it has rushed into the eyes (0 to 1; under 0: no). */
        public float rush = -1;
        /** The window up (0 to 1: opening). */
        public float open = 1;
        /** The keys held: up, left, down, right. */
        public final boolean[] keys = new boolean[4];
    }

    private final int[] px = new int[W * H];
    private final Image sheet, floor, wall;
    private final int[][] forming;

    /**
     * SOMETHING's {@code sheet} (32 by 64 frames) and the frames of its {@code forming} (column, row), the corridor's
     * {@code floor} and {@code wall} tiles (16 high, any number across).
     */
    public GazePicture(Image sheet, int[][] forming, Image floor, Image wall) {
        this.sheet = sheet;
        this.forming = forming;
        this.floor = floor;
        this.wall = wall;
    }

    public int[] draw(Now now) {
        java.util.Arrays.fill(px, 0);
        int half = Math.round((BOTTOM - TOP) / 2F * Math.min(1, now.open)), mid = (TOP + BOTTOM) / 2;
        if (half < 2) {
            return px;
        }
        fill(LEFT, mid - half, RIGHT, mid + half, BLACK);
        boolean seen = now.seen || now.rush >= 0;
        if (now.open >= 1) {
            room(now);
            closing(now.rush >= 0 ? 1 : now.look);
            something(now);
            if (now.rush < 0) {
                corners(seen ? RED : DIM);
                where(now);
            }
        }
        frame(LEFT, mid - half, RIGHT, mid + half, seen ? RED : WHITE);
        if (now.open >= 1) {
            bar(70, 112, 200, now.look, RED, now.look > 0.65F ? RED : WHITE);
            eyeMark(61, 115, now.look > 0);
            bar(70, 124, 200, now.left, WHITE, WHITE);
            for (int k = 0; k < 4; k++) {
                key(KEYS[k][0], KEYS[k][1], now.keys[k]);
            }
        }
        return px;
    }

    /** The corridor about OMORI: its boards on the wall, its floor under them, going by as the eyes turn. */
    private void room(Now now) {
        int ox = Math.round(now.x) - CX, oy = Math.round(now.y) - CY;
        for (int y = TOP + 1; y < BOTTOM - 1; y++) {
            for (int x = LEFT + 1; x < RIGHT - 1; x++) {
                int wx = x + ox, wy = y + oy;
                boolean down = wy >= 60, beam = wy < -96 || wy >= 58 && !down;
                Image tiles = down ? floor : wall;
                int column = Math.floorDiv(wx, 16), kinds = tiles.w() / 16;
                int kind = Math.floorMod(column * 7 + Math.floorDiv(wy, 16) * 3 + (column >> 2), kinds);
                int c = tiles.at(kind * 16 + Math.floorMod(wx, 16), Math.floorMod(wy, 16));
                boolean line = (c >> 16 & 255) > 40;
                int v = line ? 0xFF565656 : down ? 0xFF121212 : 0xFF1E1E1E;
                if (beam) {
                    v = wy == -97 || wy == 58 ? 0xFF7B7B7B : BLACK;
                }
                // Where the eyes turn no further: the corridor's corners.
                int side = Math.abs(wx) - 232;
                if (side >= 0) {
                    v = side < 2 ? 0xFF7B7B7B : BLACK;
                }
                set(x, y, v);
            }
        }
    }

    /** The dark coming in from the edges, the more it has been looked at. */
    private void closing(float look) {
        if (look <= 0) {
            return;
        }
        float clear = 1.25F - look * 0.95F;
        for (int y = TOP + 1; y < BOTTOM - 1; y++) {
            for (int x = LEFT + 1; x < RIGHT - 1; x++) {
                float dx = (x - CX) / 112F, dy = (y - CY) / 46F, d = (float) Math.sqrt(dx * dx + dy * dy);
                if ((d - clear) * 2.6F * 16 > DITHER[(y & 3) * 4 + (x & 3)]) {
                    set(x, y, BLACK);
                }
            }
        }
    }

    private void something(Now now) {
        int column = now.forming >= 0 ? forming[now.forming][0] : WALK[Math.floorMod(now.step, WALK.length)];
        int row = now.forming >= 0 ? forming[now.forming][1] : 0;
        float cx, cy, scale = 1;
        if (now.rush >= 0) {
            float k = Math.min(1, now.rush), in = k * k;
            cx = CX + (now.sx - now.x) * (1 - in);
            cy = CY + (now.sy - now.y) * (1 - in) + 40 * in;
            scale = 1 + 4.5F * in;
        } else {
            cx = CX + now.sx - now.x;
            cy = CY + now.sy - now.y;
            if (now.winds) {
                cx += now.step % 2 == 0 ? 2 : -2;
            }
        }
        mist(cx, cy, 24 * scale, 40 * scale, now.forming >= 0 ? 0.6F : 1);
        int w = Math.round(FRAME_W * scale), h = Math.round(FRAME_H * scale);
        int x0 = Math.round(cx - w / 2F), y0 = Math.round(cy - h / 2F);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = sheet.at(column * FRAME_W + (int) (x / scale), row * FRAME_H + (int) (y / scale));
                if (c >>> 24 > 127) {
                    inside(x0 + x, y0 + y, 0xFF000000 | c);
                }
            }
        }
        if (now.winds && now.rush < 0 && now.step % 4 < 3) {
            fill2(Math.round(cx) - 1, y0 - 7, 3, 7, RED);
            fill2(Math.round(cx) - 1, y0 + 2, 3, 3, RED);
        }
    }

    /** A pale mist behind it, dot by dot. */
    private void mist(float cx, float cy, float rx, float ry, float much) {
        for (int y = (int) (cy - ry); y <= cy + ry; y++) {
            for (int x = (int) (cx - rx); x <= cx + rx; x++) {
                float dx = (x - cx) / rx, dy = (y - cy) / ry, d = dx * dx + dy * dy;
                if (d < 1 && (1 - d) * much * 22 > DITHER[(y & 3) * 4 + (x & 3)]) {
                    inside(x, y, d < 0.55F ? 0xFF9A9A9A : 0xFF6A6A6A);
                }
            }
        }
    }

    /** Where looking counts. */
    private void corners(int c) {
        int rx = 30, ry = 30, n = 7;
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                int x = CX + sx * rx, y = CY + sy * ry;
                for (int i = 0; i < n; i++) {
                    inside(x - sx * i, y, c);
                    inside(x, y - sy * i, c);
                }
            }
        }
        inside(CX, CY, c);
        inside(CX - 2, CY, c);
        inside(CX + 2, CY, c);
        inside(CX, CY - 2, c);
        inside(CX, CY + 2, c);
    }

    /** Out of the window: a small eye at its edge, that way. */
    private void where(Now now) {
        float dx = now.sx - now.x, dy = now.sy - now.y;
        float mx = (RIGHT - LEFT) / 2F - 8, my = (BOTTOM - TOP) / 2F - 8;
        if (Math.abs(dx) <= mx + 8 && Math.abs(dy) <= my + 8) {
            return;
        }
        eyeMark(CX + Math.round(Math.max(-mx, Math.min(mx, dx))), CY + Math.round(Math.max(-my, Math.min(my, dy))), true);
    }

    /** SOMETHING's eye, tiny: white, pointed, its pupil. */
    private void eyeMark(int x, int y, boolean open) {
        int[] wide = {0, 1, 2, 3, 3, 3, 2, 1, 0};
        for (int i = 0; i < wide.length; i++) {
            for (int k = -wide[i] - 1; k <= wide[i] + 1; k++) {
                set(x + k, y - 4 + i, Math.abs(k) > wide[i] ? BLACK : open ? WHITE : DIM);
            }
        }
        fill(x - 1, y - 1, x + 1, y + 2, BLACK);
    }

    private void bar(int x0, int y0, int x1, float full, int colour, int edge) {
        fill(x0, y0, x1, y0 + 7, BLACK);
        frame(x0, y0, x1, y0 + 7, edge);
        int n = Math.round((x1 - x0 - 4) * Math.max(0, Math.min(1, full)));
        fill(x0 + 2, y0 + 2, x0 + 2 + n, y0 + 5, colour);
    }

    /** A key's box (its letter is written over it): lit while held. */
    private void key(int x, int y, boolean held) {
        fill(x, y, x + 11, y + 11, held ? WHITE : BLACK);
        frame(x, y, x + 11, y + 11, WHITE);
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

    private void fill2(int x, int y, int w, int h, int c) {
        for (int j = y - 1; j <= y + h; j++) {
            for (int i = x - 1; i <= x + w; i++) {
                inside(i, j, i < x || j < y || i == x + w || j == y + h ? BLACK : c);
            }
        }
    }

    private void fill(int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                set(x, y, c);
            }
        }
    }

    /** A pixel of the view: kept inside the window. */
    private void inside(int x, int y, int c) {
        if (x > LEFT && y > TOP && x < RIGHT - 1 && y < BOTTOM - 1) {
            px[y * W + x] = c;
        }
    }

    private void set(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < W && y < H) {
            px[y * W + x] = c;
        }
    }
}
