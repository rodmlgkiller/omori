import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * OMORI's other knives' pictures (textures/item: knife, dull_knife, rusty_knife, red_knife, and each one's _hand), each
 * out of OMORI's own drawing of it (the user's: "cada cuchillo tiene su textura unica"; the SHINY KNIFE's picture, the
 * user's own, is the example of what is done to them: the black every item of OMORI's has taken off it, and a knife's
 * colours put on it).
 * <p>
 * OMORI draws each of its weapons in white lines on black (img/system/itemWeapons.png, 108 x 108 a cell, 9 across; which
 * cell is each weapon's: its note in data/Weapons.json, "IconIndex"): the KNIFE's is cell 29, the DULL KNIFE's 7 (its
 * edge chipped), the RUSTY KNIFE's 33 (chipped, scribbled over with rust); the RED KNIFE has the SHINY KNIFE's own, 0
 * (its sparkle, lines of light in its blade). Each drawing as it is, line for line, becomes a knife on nothing:
 * <ul>
 * <li>what its outline holds is the knife (the black round it gone); its rim, black, as the SHINY KNIFE's;</li>
 * <li>its blade and its bolster (up to the second of the two lines that cross it, measured along it from its tip) are
 * filled with that knife's steel, OMORI's lines in them dark on it (the fainter, the lighter): white for the KNIFE, grey
 * for the DULL KNIFE ("You can no longer see your reflection."), brownish for the RUSTY KNIFE with its lines rust
 * ("Turning a bit brown."), red for the RED KNIFE;</li>
 * <li>its handle is black, what OMORI draws on it (the RUSTY KNIFE's rust) left on it;</li>
 * <li>the RED KNIFE's sparkle: white, a black rim round it, as the SHINY KNIFE's.</li>
 * </ul>
 * Held (the _hand one): the same turned half round, without its sparkle, moved so that its handle's middle is where the
 * SHINY KNIFE's is in its own (where the hand takes it: client/StabKnife's HANDLE).
 * java KnifeArt.java ASSETS_DIR(src/main/resources/assets/omori) ITEM_WEAPONS(OMORI's img/system/itemWeapons.png)
 */
public class KnifeArt {

    static final int N = 108, ACROSS = 9;
    /** How light one of OMORI's pixels is for it to be one of its lines (they are chalk: fainter in places). */
    static final int LINE = 60;
    /** How light (of 255) for none of a line to show, and for all of it. */
    static final float INK_FROM = 34, INK_ALL = 170;
    /** Where the SHINY KNIFE's handle's middle is in its held picture (client/StabKnife). */
    static final float HANDLE_X = 22.13F, HANDLE_Y = 86.61F;

    /** A knife: its name, OMORI's cell, its steel, what its lines are on it, what is drawn on its handle. */
    record Knife(String name, int cell, int steel, int ink, int onHandle, boolean sparkle) {
    }

    static final Knife[] KNIVES = {
            new Knife("knife", 29, 0xECECF0, 0x000000, 0x5A5A60, false),
            new Knife("dull_knife", 7, 0xA9A9AF, 0x000000, 0x5A5A60, false),
            new Knife("rusty_knife", 33, 0xC9B79C, 0x6E2F0C, 0x9A4A18, false),
            new Knife("red_knife", 0, 0xE0262B, 0x1E0000, 0x5A5A60, true)};
    static final int HANDLE = 0x141416, RIM = 0x000000;

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/item");
        BufferedImage sheet = ImageIO.read(new File(a[1]));
        for (Knife knife : KNIVES) {
            float[] handle = new float[2];
            ImageIO.write(picture(sheet, knife, handle, true), "png", new File(dir, knife.name + ".png"));
            ImageIO.write(held(picture(sheet, knife, handle, false), handle), "png", new File(dir, knife.name + "_hand.png"));
        }
    }

    /** The knife itself out of all that a drawing's lines hold: its sparkle, which only just touches it, left out. */
    static boolean[] body(boolean[] all) {
        boolean[] core = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            core[i] = all[i] && deep(all, i, 1);
        }
        // (What is more than a pixel in: the knife's and the sparkle's do not touch. The knife's, and what is round it.)
        boolean[] big = biggest(core), body = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            if (!all[i]) {
                continue;
            }
            for (int dy = -2; dy <= 2 && !body[i]; dy++) {
                for (int dx = -2; dx <= 2 && !body[i]; dx++) {
                    int x = i % N + dx, y = i / N + dy;
                    body[i] = x >= 0 && y >= 0 && x < N && y < N && big[y * N + x];
                }
            }
        }
        return biggest(body);
    }

    /**
     * One of OMORI's knives out of its cell, as a knife on nothing (with its sparkle, if it has one and it is asked for);
     * where its handle's middle is, kept in {@code handle}.
     */
    static BufferedImage picture(BufferedImage sheet, Knife knife, float[] handle, boolean withSparkle) {
        int[] light = new int[N * N];
        for (int i = 0; i < N * N; i++) {
            light[i] = sheet.getRGB(knife.cell % ACROSS * N + i % N, knife.cell / ACROSS * N + i / N) & 255;
        }
        boolean[] line = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            line[i] = light[i] > LINE;
        }
        boolean[] all = held(line), body = body(all);
        // Along it from its tip: where its bolster's two lines cross it.
        int[] tip = new int[2];
        float[] axis = axis(body, tip);
        float[] crossed = new float[N * 2];
        for (int i = 0; i < N * N; i++) {
            if (body[i] && deep(body, i, 2)) {
                int along = Math.round((i % N - tip[0]) * axis[0] + (i / N - tip[1]) * axis[1]);
                crossed[along] += light[i];
            }
        }
        int first = most(crossed, 58, 70), second = most(crossed, first + 4, first + 12);
        System.out.println(knife.name + ": cell " + knife.cell + ", " + count(body) + " pixels, tip " + tip[0] + "," + tip[1] + ", bolster " + first + " to "
                + second + " along it" + (knife.sparkle ? ", its sparkle " + (count(all) - count(body)) + " pixels" : ""));
        BufferedImage out = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        double handleX = 0, handleY = 0;
        int handlePixels = 0;
        for (int i = 0; i < N * N; i++) {
            int x = i % N, y = i / N;
            if (!body[i]) {
                continue;
            }
            float ink = Math.min(1, Math.max(0, (light[i] - INK_FROM) / (INK_ALL - INK_FROM)));
            float along = (x - tip[0]) * axis[0] + (y - tip[1]) * axis[1];
            boolean onHandle = along > second + 0.5F;
            if (onHandle) {
                handleX += x;
                handleY += y;
                handlePixels++;
            }
            int colour;
            if (!deep(body, i, 1)) {
                colour = RIM;
            } else if (onHandle) {
                colour = mix(HANDLE, knife.onHandle, deep(body, i, 2) ? ink : 0);
            } else {
                colour = mix(knife.steel, knife.ink, ink);
            }
            out.setRGB(x, y, 0xFF000000 | colour);
        }
        handle[0] = (float) (handleX / handlePixels);
        handle[1] = (float) (handleY / handlePixels);
        if (knife.sparkle && withSparkle) {
            // What of the drawing is not the knife (its lines themselves: a star as thin as OMORI draws it): white, and a
            // black rim round it.
            boolean[] star = new boolean[N * N];
            for (int i = 0; i < N * N; i++) {
                star[i] = all[i] && !body[i] && line[i];
                if (star[i]) {
                    out.setRGB(i % N, i / N, 0xFFFFFFFF);
                }
            }
            for (int i = 0; i < N * N; i++) {
                if (star[i] || out.getRGB(i % N, i / N) >>> 24 != 0) {
                    continue;
                }
                boolean beside = false;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int x = i % N + d[0], y = i / N + d[1];
                    beside |= x >= 0 && y >= 0 && x < N && y < N && star[y * N + x];
                }
                if (beside) {
                    out.setRGB(i % N, i / N, 0xFF000000);
                }
            }
        }
        return out;
    }

    /** The picture held: turned half round, its sparkle gone, its handle's middle ({@code handle}: in the picture) where the SHINY KNIFE's is. */
    static BufferedImage held(BufferedImage picture, float[] handle) {
        boolean[] opaque = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            opaque[i] = picture.getRGB(i % N, i / N) >>> 24 >= 128;
        }
        boolean[] knife = biggest(opaque);
        int dx = Math.round(HANDLE_X - (N - 1 - handle[0])), dy = Math.round(HANDLE_Y - (N - 1 - handle[1]));
        BufferedImage held = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        int lost = 0;
        for (int i = 0; i < N * N; i++) {
            if (!knife[i]) {
                continue;
            }
            int x = N - 1 - i % N + dx, y = N - 1 - i / N + dy;
            if (x < 0 || y < 0 || x >= N || y >= N) {
                lost++;
                continue;
            }
            held.setRGB(x, y, picture.getRGB(i % N, i / N));
        }
        System.out.println("    held: moved " + dx + ", " + dy + " (" + lost + " pixels off its picture)");
        return held;
    }

    static int mix(int from, int to, float t) {
        int r = Math.round((from >> 16 & 255) * (1 - t) + (to >> 16 & 255) * t), g = Math.round((from >> 8 & 255) * (1 - t) + (to >> 8 & 255) * t),
                b = Math.round((from & 255) * (1 - t) + (to & 255) * t);
        return r << 16 | g << 8 | b;
    }

    static int count(boolean[] of) {
        int n = 0;
        for (boolean b : of) {
            n += b ? 1 : 0;
        }
        return n;
    }

    /** Where between {@code from} and {@code to} a row of numbers is most. */
    static int most(float[] of, int from, int to) {
        int best = from;
        for (int i = from; i <= to; i++) {
            if (of[i] > of[best]) {
                best = i;
            }
        }
        return best;
    }

    /** Whether a pixel of a shape has nothing but the shape within {@code by} pixels of it. */
    static boolean deep(boolean[] shape, int i, int by) {
        for (int dy = -by; dy <= by; dy++) {
            for (int dx = -by; dx <= by; dx++) {
                if (Math.abs(dx) + Math.abs(dy) > by) {
                    continue;
                }
                int x = i % N + dx, y = i / N + dy;
                if (x < 0 || y < 0 || x >= N || y >= N || !shape[y * N + x]) {
                    return false;
                }
            }
        }
        return true;
    }

    /** All that a drawing's lines hold: the lines, and what is inside them (what the black round it does not reach). */
    static boolean[] held(boolean[] line) {
        boolean[] wall = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            for (int dy = -1; dy <= 1 && !wall[i]; dy++) {
                for (int dx = -1; dx <= 1 && !wall[i]; dx++) {
                    int x = i % N + dx, y = i / N + dy;
                    wall[i] = x >= 0 && y >= 0 && x < N && y < N && line[y * N + x];
                }
            }
        }
        // (Its lines a pixel wider, so that nothing gets in through a gap in them: what the outside reaches round that.)
        boolean[] outside = new boolean[N * N];
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        for (int i = 0; i < N; i++) {
            for (int p : new int[]{i, (N - 1) * N + i, i * N, i * N + N - 1}) {
                if (!wall[p] && !outside[p]) {
                    outside[p] = true;
                    queue.add(p);
                }
            }
        }
        while (!queue.isEmpty()) {
            int at = queue.poll();
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = at % N + d[0], y = at / N + d[1];
                if (x >= 0 && y >= 0 && x < N && y < N && !wall[y * N + x] && !outside[y * N + x]) {
                    outside[y * N + x] = true;
                    queue.add(y * N + x);
                }
            }
        }
        boolean[] held = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            boolean touches = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = i % N + d[0], y = i / N + d[1];
                touches |= x >= 0 && y >= 0 && x < N && y < N && outside[y * N + x];
            }
            held[i] = !outside[i] && (line[i] || !wall[i] || !touches);
        }
        return held;
    }

    /** The biggest piece of a picture (the knife: not its sparkle). */
    static boolean[] biggest(boolean[] in) {
        int[] piece = new int[N * N];
        int pieces = 0, best = 0, bestSize = 0;
        for (int start = 0; start < N * N; start++) {
            if (!in[start] || piece[start] != 0) {
                continue;
            }
            int id = ++pieces, size = 0;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            piece[start] = id;
            while (!queue.isEmpty()) {
                int at = queue.poll();
                size++;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int x = at % N + dx, y = at / N + dy;
                        if (x >= 0 && y >= 0 && x < N && y < N && in[y * N + x] && piece[y * N + x] == 0) {
                            piece[y * N + x] = id;
                            queue.add(y * N + x);
                        }
                    }
                }
            }
            if (size > bestSize) {
                bestSize = size;
                best = id;
            }
        }
        boolean[] out = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            out[i] = piece[i] == best;
        }
        return out;
    }

    /** A knife's axis from its tip (its lowest, leftmost point; kept in {@code tip}) to its handle's end: along it (x, y). */
    static float[] axis(boolean[] knife, int[] tip) {
        int from = -1, to = -1;
        for (int i = 0; i < N * N; i++) {
            if (!knife[i]) {
                continue;
            }
            if (from < 0 || i / N - i % N > from / N - from % N) {
                from = i;
            }
            if (to < 0 || i % N - i / N > to % N - to / N) {
                to = i;
            }
        }
        float dx = to % N - from % N, dy = to / N - from / N, length = (float) Math.hypot(dx, dy);
        tip[0] = from % N;
        tip[1] = from / N;
        return new float[]{dx / length, dy / length};
    }
}
