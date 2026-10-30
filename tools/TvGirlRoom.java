import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * TV GIRL's room as her house's screen shows it (an original drawing for the mod): a wall of televisions of all sizes
 * stacked on a long shelf, each showing something of its own and moving (static, colour bars, a wave, stars, a heart, lines
 * of text, a test card, a smiley), an ON AIR sign over them, cables down to a neon grid floor, a round rug in the middle
 * where TV GIRL stands (her sprites are drawn over it apart: tv_house/tv_girl.json), tapes and a plant at the sides.
 * <p>
 * FRAMES pictures of W x H, one under the other (TvHouseRenderer: each TICKS ticks).
 * args: out.png
 */
public class TvGirlRoom {

    static final int W = 192, H = 128, FRAMES = 8;
    static final int OUTLINE = 0xFF20163F, SCREEN_DARK = 0xFF0A0A18;
    /** Casings: fill, light, shadow. */
    static final int[][] CASINGS = {
            {0xFFB9A6FF, 0xFFDCD2FF, 0xFF7E6BD6},
            {0xFFFF9EDB, 0xFFFFD0EE, 0xFFD06AAE},
            {0xFF8FF0D8, 0xFFCFFFF3, 0xFF4FB8A0},
            {0xFFFFE9B0, 0xFFFFF7DA, 0xFFD9B870}};
    static final int LILAC = 0, PINK = 1, MINT = 2, CREAM = 3;
    static final int STATIC = 0, BARS = 1, WAVE = 2, STARS = 3, HEART = 4, TEXT = 5, TEST_CARD = 6, SMILEY = 7;
    static final int[] BAR_COLOURS = {0xFFECECEC, 0xFF76E3FF, 0xFF00F5F4, 0xFF00FF2D, 0xFFFF45ED, 0xFFFF4545, 0xFF444AFF};
    static final int[] SPECKS = {0xFFF1FF37, 0xFFAD33CB, 0xFF00FF2D, 0xFFFF45ED, 0xFFECECEC, 0xFF76E3FF};

    /** The televisions: x, y, w, h, casing, what it shows, its phase; antenna (1) or not. */
    static final int[][] TVS = {
            // Top row (some with their antennas).
            {10, 18, 24, 19, LILAC, STATIC, 0, 1}, {36, 16, 28, 21, PINK, BARS, 2, 0}, {66, 17, 24, 20, MINT, WAVE, 0, 1},
            {102, 16, 28, 21, CREAM, STARS, 0, 0}, {132, 18, 24, 19, LILAC, HEART, 3, 1}, {158, 16, 26, 21, PINK, STATIC, 5, 0},
            {91, 21, 10, 14, MINT, STATIC, 7, 0},
            // Middle row: the big one in the middle.
            {6, 41, 30, 22, MINT, TEXT, 0, 0}, {38, 40, 34, 24, LILAC, STATIC, 2, 0}, {74, 39, 44, 28, PINK, TEST_CARD, 0, 0},
            {120, 40, 34, 24, CREAM, BARS, 5, 0}, {156, 41, 30, 22, LILAC, SMILEY, 0, 0},
            // On the shelf.
            {12, 66, 26, 20, CREAM, WAVE, 4, 0}, {40, 68, 22, 18, PINK, STATIC, 1, 0}, {64, 69, 20, 17, LILAC, HEART, 0, 0},
            {108, 69, 20, 17, MINT, STATIC, 3, 0}, {130, 68, 22, 18, LILAC, TEXT, 4, 0}, {154, 66, 26, 20, PINK, STARS, 3, 0}};

    static int[] px;
    static int frame;

    public static void main(String[] a) throws Exception {
        BufferedImage out = new BufferedImage(W, H * FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (frame = 0; frame < FRAMES; frame++) {
            px = new int[W * H];
            wall();
            sign();
            floor();
            shelf();
            for (int[] tv : TVS) {
                television(tv);
            }
            cables();
            rug();
            tapes(14, 106);
            plant(158, 98);
            out.setRGB(0, frame * H, W, H, px, 0, W);
        }
        ImageIO.write(out, "png", new File(a[0]));
    }

    // ---------------------------------------------------------------- the room

    /** The back wall: dark indigo getting lighter down to the floor, a faint pattern of small diamonds. */
    static void wall() {
        for (int y = 0; y < 94; y++) {
            int c = mix(0xFF0E0826, 0xFF241153, y / 93F);
            for (int x = 0; x < W; x++) {
                int dx = Math.floorMod(x + (y / 12 % 2) * 6, 12) - 6, dy = Math.floorMod(y, 12) - 6;
                boolean diamond = Math.abs(dx) + Math.abs(dy) == 2;
                set(x, y, diamond ? mix(c, 0xFF3A2380, 0.35F) : c);
            }
        }
    }

    /** ON AIR, lit most of the time. */
    static void sign() {
        boolean lit = frame < 6;
        int x0 = 78, y0 = 3, w = 36, h = 11;
        rect(x0, y0, w, h, OUTLINE);
        rect(x0 + 1, y0 + 1, w - 2, h - 2, lit ? 0xFFB0153A : 0xFF4A1026);
        if (lit) {
            for (int x = x0 - 2; x < x0 + w + 2; x++) {
                glow(x, y0 - 1, 0xFFFF3B5C, 0.25F);
                glow(x, y0 + h, 0xFFFF3B5C, 0.25F);
            }
        }
        text("ON AIR", x0 + 6, y0 + 3, lit ? 0xFFFFD6DF : 0xFF7A2A44);
    }

    /** The floor: a neon grid going off to the wall, lit a little by the screens near them. */
    static void floor() {
        for (int y = 94; y < H; y++) {
            float t = (y - 94) / (float) (H - 94);
            int base = mix(0xFF1A0E3D, 0xFF2E1766, t);
            for (int x = 0; x < W; x++) {
                set(x, y, base);
            }
        }
        // (Lines across, closer and closer together towards the wall; lines along, to a point over the middle.)
        int[] across = {95, 97, 100, 104, 109, 115, 122};
        for (int y : across) {
            for (int x = 0; x < W; x++) {
                set(x, y, mix(get(x, y), 0xFFC23AA8, 0.55F));
            }
        }
        for (int bx = -160; bx <= W + 160; bx += 32) {
            for (int y = 95; y < H; y++) {
                float t = (y - 70F) / (H - 70F);
                int x = Math.round(96 + (bx - 96) * t);
                if (x >= 0 && x < W) {
                    set(x, y, mix(get(x, y), 0xFFC23AA8, 0.55F));
                }
            }
        }
        // The screens' light on the floor.
        for (int y = 94; y < 104; y++) {
            for (int x = 0; x < W; x++) {
                set(x, y, mix(get(x, y), 0xFF8E7BFF, 0.18F * (1 - (y - 94) / 10F)));
            }
        }
    }

    /** The long shelf the televisions stand on. */
    static void shelf() {
        rect(4, 86, W - 8, 8, OUTLINE);
        rect(5, 87, W - 10, 2, 0xFF6E5BC4);
        rect(5, 89, W - 10, 4, 0xFF2B1F5E);
        for (int x : new int[]{8, W - 12}) {
            rect(x, 94, 4, 8, OUTLINE);
            rect(x + 1, 94, 2, 7, 0xFF3B2A7A);
        }
    }

    /** A television: outlined casing (light up and left, shadowed down and right), its screen with rounded corners, a light and two knobs under it. */
    static void television(int[] tv) {
        int x = tv[0], y = tv[1], w = tv[2], h = tv[3];
        int[] casing = CASINGS[tv[4]];
        if (tv[7] == 1) {
            // Its antenna: two thin rods leaning apart.
            for (int i = 0; i < 7; i++) {
                set(x + w / 2 - 1 - i / 2, y - 1 - i, OUTLINE);
                set(x + w / 2 + 1 + i, y - 1 - i / 2, OUTLINE);
            }
        }
        rect(x, y, w, h, OUTLINE);
        rect(x + 1, y + 1, w - 2, h - 2, casing[0]);
        for (int i = x + 1; i < x + w - 1; i++) {
            set(i, y + 1, casing[1]);
            set(i, y + h - 2, casing[2]);
        }
        for (int j = y + 1; j < y + h - 1; j++) {
            set(x + 1, j, casing[1]);
            set(x + w - 2, j, casing[2]);
        }
        int sx = x + 3, sy = y + 3, sw = w - 6, sh = h - 8;
        rect(sx - 1, sy - 1, sw + 2, sh + 2, OUTLINE);
        rect(sx, sy, sw, sh, SCREEN_DARK);
        content(tv[5], sx, sy, sw, sh, tv[6], tv);
        // (Rounded corners; a glare up at its top left.)
        set(sx, sy, OUTLINE);
        set(sx + sw - 1, sy, OUTLINE);
        set(sx, sy + sh - 1, OUTLINE);
        set(sx + sw - 1, sy + sh - 1, OUTLINE);
        glow(sx + 1, sy + 1, 0xFFFFFFFF, 0.45F);
        glow(sx + 2, sy + 1, 0xFFFFFFFF, 0.3F);
        glow(sx + 1, sy + 2, 0xFFFFFFFF, 0.3F);
        // Its light (blinking, each at its own time) and knobs.
        set(x + 3, y + h - 3, (frame + tv[6]) % 4 == 0 ? 0xFF3BFF7A : 0xFF1F7A3F);
        set(x + w - 7, y + h - 3, OUTLINE);
        set(x + w - 6, y + h - 3, OUTLINE);
        set(x + w - 4, y + h - 3, OUTLINE);
        set(x + w - 3, y + h - 3, OUTLINE);
    }

    /** What a screen shows now. */
    static void content(int kind, int sx, int sy, int sw, int sh, int phase, int[] tv) {
        int f = (frame + phase) % FRAMES;
        Random random = new Random(tv[0] * 7919L + tv[1] * 31L + frame * 104729L);
        switch (kind) {
            case STATIC -> {
                int band = f * sh / FRAMES;
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        int g = random.nextInt(200) + 20;
                        int c = 0xFF000000 | g << 16 | g << 8 | g;
                        if (random.nextInt(12) == 0) c = SPECKS[random.nextInt(SPECKS.length)];
                        if (Math.abs(j - band) <= 1) c = mix(c, 0xFFFFFFFF, 0.3F);
                        set(sx + i, sy + j, c);
                    }
                }
            }
            case BARS -> {
                int roll = f * sh / FRAMES;
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        int c = j < sh * 3 / 4 ? BAR_COLOURS[i * BAR_COLOURS.length / sw] : (i * 4 / sw % 2 == 0 ? 0xFF141414 : 0xFFECECEC);
                        if (Math.floorMod(j - roll, sh) < 2) c = mix(c, 0xFF000000, 0.35F);
                        set(sx + i, sy + j, c);
                    }
                }
            }
            case WAVE -> {
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        set(sx + i, sy + j, (i + j) % 4 == 0 ? 0xFF0B3A3A : 0xFF062A2A);
                    }
                }
                for (int i = 0; i < sw; i++) {
                    double v = Math.sin((i + f * 3.0) / sw * Math.PI * 3);
                    int j = (int) Math.round((sh - 1) / 2.0 - v * (sh / 2.0 - 2));
                    set(sx + i, sy + j, 0xFF6CFFD0);
                    if (j + 1 < sh) set(sx + i, sy + j + 1, 0xFF2FAF8C);
                }
            }
            case STARS -> {
                Random stars = new Random(tv[0] * 13L + tv[1]);
                for (int s = 0; s < sw * sh / 14; s++) {
                    int x0 = stars.nextInt(sw), j = stars.nextInt(sh), speed = 1 + stars.nextInt(3);
                    int i = Math.floorMod(x0 - f * speed, sw);
                    set(sx + i, sy + j, speed == 3 ? 0xFFFFFFFF : speed == 2 ? 0xFFB9C8FF : 0xFF6A6AB0);
                }
            }
            case HEART -> {
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        set(sx + i, sy + j, 0xFF2A0A22);
                    }
                }
                boolean big = f % 4 < 2;
                String[] heart = big ? new String[]{".##.##.", "#######", "#######", ".#####.", "..###..", "...#..."}
                        : new String[]{".#.#.", "#####", ".###.", "..#.."};
                int hx = sx + (sw - heart[0].length()) / 2, hy = sy + (sh - heart.length) / 2;
                for (int j = 0; j < heart.length; j++) {
                    for (int i = 0; i < heart[j].length(); i++) {
                        if (heart[j].charAt(i) == '#') set(hx + i, hy + j, big ? 0xFFFF5FA8 : 0xFFD8408A);
                    }
                }
            }
            case TEXT -> {
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        set(sx + i, sy + j, 0xFF0B1A0B);
                    }
                }
                Random lines = new Random(tv[0] * 101L);
                int[] lengths = new int[sh / 2 + FRAMES + 2];
                for (int k = 0; k < lengths.length; k++) {
                    lengths[k] = 2 + lines.nextInt(Math.max(3, sw - 4));
                }
                for (int row = 0; row * 2 + 1 < sh; row++) {
                    int line = row + f;
                    int len = Math.min(sw - 2, lengths[line % lengths.length]);
                    for (int i = 0; i < len; i++) {
                        if (i % 5 != 4) set(sx + 1 + i, sy + 1 + row * 2, 0xFF7CFF7C);
                    }
                }
                if (f % 2 == 0) set(sx + 1, sy + sh - 2, 0xFFCFFFCF);
            }
            case TEST_CARD -> {
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        set(sx + i, sy + j, (i / 4 + j / 4) % 2 == 0 ? 0xFF3A3A4A : 0xFF2A2A38);
                    }
                }
                int cx = sx + sw / 2, cy = sy + sh / 2;
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        double d = Math.hypot(sx + i - cx + 0.5, (sy + j - cy + 0.5) * 1.1);
                        if (Math.abs(d - sh * 0.42) < 0.6) set(sx + i, sy + j, 0xFFECECEC);
                        if (d < sh * 0.42 - 1 && sy + j < cy - 1) set(sx + i, sy + j, BAR_COLOURS[(i * BAR_COLOURS.length / sw) % BAR_COLOURS.length]);
                        if (d < sh * 0.42 - 1 && sy + j > cy + 1) set(sx + i, sy + j, (i / 3) % 2 == 0 ? 0xFF141414 : 0xFFECECEC);
                    }
                }
                for (int i = 0; i < sw; i++) set(sx + i, cy, 0xFFECECEC);
                for (int j = 0; j < sh; j++) set(cx, sy + j, 0xFFECECEC);
                if (f % 2 == 0) {
                    set(cx, cy, 0xFFFF4545);
                    set(cx - 1, cy, 0xFFFF4545);
                }
            }
            case SMILEY -> {
                for (int j = 0; j < sh; j++) {
                    for (int i = 0; i < sw; i++) {
                        set(sx + i, sy + j, 0xFF0A1A40);
                    }
                }
                int cx = sx + sw / 2, cy = sy + sh / 2, r = Math.min(sw, sh) / 2 - 1;
                for (int j = -r; j <= r; j++) {
                    for (int i = -r; i <= r; i++) {
                        double d = Math.hypot(i, j);
                        if (d <= r) set(cx + i, cy + j, d > r - 1 ? 0xFFC99A1A : 0xFFFFD84A);
                    }
                }
                boolean blink = f == 6;
                for (int e : new int[]{-3, 3}) {
                    set(cx + e, cy - 2, 0xFF3A2400);
                    if (!blink) set(cx + e, cy - 3, 0xFF3A2400);
                }
                for (int i = -3; i <= 3; i++) set(cx + i, cy + 2 + (Math.abs(i) == 3 ? -1 : 0), 0xFF3A2400);
            }
            default -> {
            }
        }
    }

    /** Cables from the televisions on the shelf down to the floor, hanging. */
    static void cables() {
        int[][] cables = {{26, 30}, {52, 60}, {140, 150}, {168, 176}};
        for (int[] c : cables) {
            for (int t = 0; t <= 40; t++) {
                float k = t / 40F;
                int x = Math.round(c[0] + (c[1] - c[0]) * k);
                int y = Math.round(93 + 12 * k + (float) Math.sin(k * Math.PI) * 3);
                set(x, y, 0xFF140C2E);
                set(x, y + 1, 0xFF2A1A55);
            }
        }
    }

    /** The round rug in the middle, where TV GIRL stands. */
    static void rug() {
        int cx = 96, cy = 119, rx = 40, ry = 7;
        for (int y = cy - ry - 1; y <= cy + ry + 1; y++) {
            for (int x = cx - rx - 1; x <= cx + rx + 1; x++) {
                double d = Math.pow((x - cx) / (double) rx, 2) + Math.pow((y - cy) / (double) ry, 2);
                double inner = Math.pow((x - cx) / (rx - 6.0), 2) + Math.pow((y - cy) / (ry - 2.0), 2);
                if (d <= 1) {
                    int c = d > 0.86 ? 0xFFB8459A : 0xFFFF8AD8;
                    if (Math.abs(inner - 1) < 0.12) c = 0xFFFFC2EC;
                    if (y < cy - ry + 2) c = mix(c, 0xFFFFFFFF, 0.15F);
                    set(x, y, c);
                }
            }
        }
    }

    /** Tapes stacked on the floor. */
    static void tapes(int x, int y) {
        int[] labels = {0xFFFFFFFF, 0xFFFF9EDB, 0xFF8FF0D8};
        for (int i = 0; i < 3; i++) {
            int ty = y + 10 - i * 5, tx = x + (i == 1 ? 2 : 0);
            rect(tx, ty, 20, 5, OUTLINE);
            rect(tx + 1, ty + 1, 18, 3, 0xFF2A2A34);
            rect(tx + 4, ty + 2, 10, 1, labels[i]);
        }
    }

    /** A plant in a pot: a round bush of leaves (three clumps, outlined, lit from up and left). */
    static void plant(int x, int y) {
        int[][] clumps = {{6, 6, 5}, {3, 9, 4}, {9, 9, 4}};
        for (int pass = 0; pass < 2; pass++) {
            for (int[] c : clumps) {
                for (int j = -c[2] - 1; j <= c[2] + 1; j++) {
                    for (int i = -c[2] - 1; i <= c[2] + 1; i++) {
                        double d = Math.hypot(i, j);
                        if (pass == 0 && d <= c[2] + 0.9) {
                            set(x + c[0] + i, y + c[1] + j, OUTLINE);
                        } else if (pass == 1 && d <= c[2]) {
                            set(x + c[0] + i, y + c[1] + j, i + j < -c[2] / 2 ? 0xFFCFFFF3 : i + j > c[2] / 2 ? 0xFF2F8F78 : 0xFF4FB8A0);
                        }
                    }
                }
            }
        }
        rect(x + 1, y + 13, 11, 2, OUTLINE);
        rect(x + 2, y + 15, 9, 7, OUTLINE);
        rect(x + 3, y + 15, 7, 6, 0xFFD06AAE);
        rect(x + 3, y + 15, 7, 1, 0xFFFF9EDB);
        rect(x + 2, y + 13, 9, 1, 0xFFFF9EDB);
    }

    // ---------------------------------------------------------------- drawing

    /** Letters 3 x 5 (only those needed). */
    static void text(String s, int x, int y, int c) {
        for (char ch : s.toCharArray()) {
            String[] g = switch (ch) {
                case 'O' -> new String[]{"###", "#.#", "#.#", "#.#", "###"};
                case 'N' -> new String[]{"#.#", "###", "###", "###", "#.#"};
                case 'A' -> new String[]{".#.", "#.#", "###", "#.#", "#.#"};
                case 'I' -> new String[]{"###", ".#.", ".#.", ".#.", "###"};
                case 'R' -> new String[]{"##.", "#.#", "##.", "#.#", "#.#"};
                default -> null;
            };
            if (g != null) {
                for (int j = 0; j < 5; j++) {
                    for (int i = 0; i < 3; i++) {
                        if (g[j].charAt(i) == '#') set(x + i, y + j, c);
                    }
                }
            }
            x += 4;
        }
    }

    static void rect(int x, int y, int w, int h, int c) {
        for (int j = y; j < y + h; j++) {
            for (int i = x; i < x + w; i++) {
                set(i, j, c);
            }
        }
    }

    static void glow(int x, int y, int c, float k) {
        if (x >= 0 && y >= 0 && x < W && y < H) set(x, y, mix(get(x, y), c, k));
    }

    static void set(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < W && y < H) px[y * W + x] = c;
    }

    static int get(int x, int y) {
        return px[y * W + x];
    }

    static int mix(int a, int b, float t) {
        int r = Math.round((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t);
        int g = Math.round((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t);
        int bl = Math.round((a & 255) + ((b & 255) - (a & 255)) * t);
        return 0xFF000000 | r << 16 | g << 8 | bl;
    }
}
