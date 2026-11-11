import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.Arrays;

/**
 * OMORI's other knives' pictures (textures/item: knife, dull_knife, rusty_knife, red_knife, and each one's _hand), in
 * the pattern of the SHINY KNIFE's (shiny_knife.png: the user's own picture of it, drawn over OMORI's: the same knife
 * filled in, its blade white, its handle black, on nothing; shiny_knife_hand.png: that one turned half round, without
 * its sparkle).
 * <p>
 * OMORI draws each of its weapons in white lines on black (img/system/itemWeapons.png, 108 x 108 a cell, 9 across; which
 * cell is each weapon's: its note in data/Weapons.json, "IconIndex"): its four knives are one knife drawn four times
 * over, with what tells them apart:
 * <ul>
 * <li>SHINY KNIFE (cell 0): a sparkle beside it, lines of light in its blade;</li>
 * <li>KNIFE (cell 29, "It's been used a few times."): neither;</li>
 * <li>DULL KNIFE (cell 7, "Worn and harder to use."): its cutting edge chipped;</li>
 * <li>RUSTY KNIFE (cell 33, "Turning a bit brown."): chipped too, scribbled over with rust, blade and handle;</li>
 * <li>RED KNIFE: the SHINY KNIFE's own cell (0).</li>
 * </ul>
 * So each is the SHINY KNIFE's picture here with what OMORI's drawing of it has, taken out of that drawing:
 * <ul>
 * <li>knife: its sparkle gone;</li>
 * <li>dull_knife: that, its cutting edge chipped where OMORI's is (how far in OMORI's edge is from the KNIFE's, all
 * along the blade from its tip), its blade greyer ("You can no longer see your reflection.");</li>
 * <li>rusty_knife: chipped where OMORI's is, and rust where OMORI's scribbles are (the lines its drawing has that the
 * KNIFE's has not), its blade a little brown;</li>
 * <li>red_knife: the SHINY KNIFE as it is, sparkle and all (OMORI gives it the same picture), its blade red: here both
 * are seen side by side (a creative tab, a hotbar), and must be told apart.</li>
 * </ul>
 * java KnifeArt.java ASSETS_DIR(src/main/resources/assets/omori) ITEM_WEAPONS(OMORI's img/system/itemWeapons.png)
 */
public class KnifeArt {

    static final int N = 108, ACROSS = 9;
    /** Each knife's cell of OMORI's sheet (Weapons.json: IconIndex). */
    static final int PLAIN = 29, DULL = 7, RUSTY = 33;
    /** How far in (pixels) OMORI's edge must be from the KNIFE's to be a chip, and how much deeper it is cut here (the picture's blade is wider, its edge a band). */
    static final float CHIP_FROM = 1.2F, CHIP_DEEPER = 1.7F;
    /** Along the blade from its tip: where chips are looked for (not at its very tip, nor at its heel, where the drawings differ anyway). */
    static final int CHIPS_FROM = 8, CHIPS_TO = 66;

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/item");
        BufferedImage shiny = ImageIO.read(new File(dir, "shiny_knife.png")), sheet = ImageIO.read(new File(a[1]));
        boolean[] opaque = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            opaque[i] = shiny.getRGB(i % N, i / N) >>> 24 >= 128;
        }
        boolean[] knife = biggest(opaque), blade = blade(shiny, knife);
        float[] plainEdge = edge(silhouette(sheet, PLAIN), null);
        int[] tip = new int[2];
        float[] ownEdge = edge(knife, tip);

        write(dir, "knife", picture(shiny, knife, blade, "knife", null, null, ownEdge, tip, sheet));
        write(dir, "dull_knife", picture(shiny, knife, blade, "dull_knife", chips(sheet, DULL, plainEdge, "DULL KNIFE"), null, ownEdge, tip, sheet));
        write(dir, "rusty_knife", picture(shiny, knife, blade, "rusty_knife", chips(sheet, RUSTY, plainEdge, "RUSTY KNIFE"), rust(sheet), ownEdge, tip, sheet));
        write(dir, "red_knife", picture(shiny, opaque, blade, "red_knife", null, null, ownEdge, tip, sheet));
    }

    /** A knife's two pictures: the one for menus, and the one held (that one turned half round, without its sparkle). */
    static void write(File dir, String name, BufferedImage picture) throws Exception {
        ImageIO.write(picture, "png", new File(dir, name + ".png"));
        boolean[] opaque = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            opaque[i] = picture.getRGB(i % N, i / N) >>> 24 >= 128;
        }
        boolean[] knife = biggest(opaque);
        BufferedImage held = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < N * N; i++) {
            if (knife[i]) {
                held.setRGB(N - 1 - i % N, N - 1 - i / N, picture.getRGB(i % N, i / N));
            }
        }
        ImageIO.write(held, "png", new File(dir, name + "_hand.png"));
    }

    /**
     * The SHINY KNIFE's picture ({@code keep}: what of it is kept: the knife, or its sparkle too) as another knife: its
     * blade's colours, its edge chipped ({@code chips}: how deep, along the blade from its tip), rust on it ({@code rust}:
     * where, as OMORI's cell has it).
     */
    static BufferedImage picture(BufferedImage shiny, boolean[] keep, boolean[] blade, String kind, float[] chips, boolean[] rust,
                                 float[] ownEdge, int[] tip, BufferedImage sheet) {
        BufferedImage out = new BufferedImage(N, N, BufferedImage.TYPE_INT_ARGB);
        boolean[] there = new boolean[N * N], cut = new boolean[N * N];
        float[] axis = axis(keepKnife(shiny), tip);
        for (int i = 0; i < N * N; i++) {
            int x = i % N, y = i / N, argb = shiny.getRGB(x, y);
            if (!keep[i]) {
                continue;
            }
            if (chips != null && blade[i]) {
                float dx = x - tip[0], dy = y - tip[1], t = dx * axis[0] + dy * axis[1], s = dx * axis[2] + dy * axis[3];
                int along = Math.round(t);
                if (along >= 0 && along < chips.length && chips[along] > 0 && s > ownEdge[along] - chips[along]) {
                    cut[i] = true;
                    continue;
                }
            }
            there[i] = true;
            out.setRGB(x, y, blade[i] ? tint(kind, argb) : argb);
        }
        // Where it was chipped: its edge again (what is left next to what was cut away, black as its outline).
        for (int i = 0; i < N * N; i++) {
            if (!there[i] || !blade[i]) {
                continue;
            }
            boolean edge = false;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int x = i % N + d[0], y = i / N + d[1];
                edge |= x >= 0 && y >= 0 && x < N && y < N && cut[y * N + x];
            }
            if (edge) {
                out.setRGB(i % N, i / N, 0xFF000000);
            }
        }
        if (chips != null) {
            // (What a chip cut loose from the knife is gone with it.)
            boolean[] whole = biggest(there);
            for (int i = 0; i < N * N; i++) {
                if (there[i] && !whole[i]) {
                    there[i] = false;
                    out.setRGB(i % N, i / N, 0);
                }
            }
        }
        if (rust != null) {
            // OMORI's scribbles, a pixel wider (its lines are a pixel's): rust, darker on its handle.
            for (int i = 0; i < N * N; i++) {
                if (!there[i]) {
                    continue;
                }
                int x = i % N, y = i / N, near = 0;
                boolean on = false;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        // (OMORI's knife's tip is two pixels right of this one's.)
                        int rx = x + dx + 2, ry = y + dy;
                        if (rx >= 0 && ry >= 0 && rx < N && ry < N && rust[ry * N + rx]) {
                            near++;
                            on |= dx == 0 && dy == 0;
                        }
                    }
                }
                int was = out.getRGB(x, y);
                boolean outline = light(was) < 0.12F && blade[i];
                if (near == 0 || outline) {
                    continue;
                }
                out.setRGB(x, y, blade[i] ? (on ? rgb(0.55F, 0.25F, 0.08F) : rgb(0.70F, 0.38F, 0.15F)) : (on ? rgb(0.50F, 0.24F, 0.09F) : was));
            }
        }
        return out;
    }

    static boolean[] keepKnife(BufferedImage shiny) {
        boolean[] opaque = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            opaque[i] = shiny.getRGB(i % N, i / N) >>> 24 >= 128;
        }
        return biggest(opaque);
    }

    static float light(int argb) {
        return (0.299F * (argb >> 16 & 255) + 0.587F * (argb >> 8 & 255) + 0.114F * (argb & 255)) / 255;
    }

    static int rgb(float r, float g, float b) {
        return 0xFF000000 | Math.round(255 * Math.min(1, Math.max(0, r))) << 16 | Math.round(255 * Math.min(1, Math.max(0, g))) << 8
                | Math.round(255 * Math.min(1, Math.max(0, b)));
    }

    /** A pixel of the blade as that knife's. */
    static int tint(String kind, int argb) {
        float l = light(argb);
        switch (kind) {
            case "dull_knife": {
                float d = Math.min(l * 0.8F, 0.66F);
                return rgb(d, d, d * 1.03F);
            }
            case "rusty_knife":
                return rgb(l * 0.80F, l * 0.69F, l * 0.56F);
            case "red_knife":
                return l > 0.93F ? rgb(1, 0.42F, 0.40F) : rgb(l * 1.04F, l * 0.17F, l * 0.17F);
            default:
                return argb;
        }
    }

    // ---------------------------------------------------------------- OMORI's drawings

    /** One of OMORI's knives as drawn in its cell: all that its outline holds (its lines, and what is inside them). */
    static boolean[] silhouette(BufferedImage sheet, int cell) {
        boolean[] line = lines(sheet, cell), wall = new boolean[N * N];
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
        return biggest(held);
    }

    static boolean[] lines(BufferedImage sheet, int cell) {
        boolean[] line = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            line[i] = (sheet.getRGB(cell % ACROSS * N + i % N, cell / ACROSS * N + i / N) & 255) > 60;
        }
        return line;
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

    /** A knife's axis from its tip (its lowest, leftmost point; kept in {@code tip}) to its handle's end: along it (x, y), and across it towards its cutting edge (x, y). */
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
        float ux = dx / length, uy = dy / length, nx = -uy, ny = ux;
        if (nx + ny < 0) {
            nx = -nx;
            ny = -ny;
        }
        return new float[]{ux, uy, nx, ny};
    }

    /** How far from its axis a knife's cutting edge is, a pixel along it at a time from its tip. */
    static float[] edge(boolean[] knife, int[] keepTip) {
        int[] tip = new int[2];
        float[] axis = axis(knife, tip);
        if (keepTip != null) {
            keepTip[0] = tip[0];
            keepTip[1] = tip[1];
        }
        float[] edge = new float[N * 2];
        Arrays.fill(edge, Float.NaN);
        for (int i = 0; i < N * N; i++) {
            if (!knife[i]) {
                continue;
            }
            float dx = i % N - tip[0], dy = i / N - tip[1], s = dx * axis[2] + dy * axis[3];
            int along = Math.round(dx * axis[0] + dy * axis[1]);
            if (along >= 0 && along < edge.length && (Float.isNaN(edge[along]) || s > edge[along])) {
                edge[along] = s;
            }
        }
        return edge;
    }

    /**
     * Where one of OMORI's knives is chipped, and how deep it is cut here: along its blade from its tip, how far in its
     * cutting edge is from the KNIFE's (the same knife, not chipped), where that is more than the two drawings differ by
     * anyway; a chip a pixel wider each way, shallower there.
     */
    static float[] chips(BufferedImage sheet, int cell, float[] plainEdge, String name) {
        float[] edge = edge(silhouette(sheet, cell), null), deep = new float[edge.length];
        StringBuilder found = new StringBuilder();
        for (int along = CHIPS_FROM; along <= CHIPS_TO; along++) {
            float in = plainEdge[along] - edge[along];
            if (in >= CHIP_FROM) {
                float cut = Math.min(6, Math.max(2, Math.round(in * CHIP_DEEPER)));
                deep[along] = Math.max(deep[along], cut);
                deep[along - 1] = Math.max(deep[along - 1], cut - 1);
                deep[along + 1] = Math.max(deep[along + 1], cut - 1);
                found.append(' ').append(along).append(':').append(String.format(java.util.Locale.ROOT, "%.1f", in));
            }
        }
        System.out.println(name + " chipped at (pixels from its tip: pixels in)" + found);
        return deep;
    }

    /** OMORI's RUSTY KNIFE's scribbles: the lines its drawing has, inside it, where the KNIFE's has none near. */
    static boolean[] rust(BufferedImage sheet) {
        boolean[] line = lines(sheet, RUSTY), plain = lines(sheet, PLAIN), inside = silhouette(sheet, RUSTY), rust = new boolean[N * N];
        int count = 0;
        for (int i = 0; i < N * N; i++) {
            if (!line[i]) {
                continue;
            }
            boolean deep = true, plainNear = false;
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -2; dx <= 2; dx++) {
                    int x = i % N + dx, y = i / N + dy;
                    boolean in = x >= 0 && y >= 0 && x < N && y < N;
                    // (Two pixels in from its outline; the KNIFE's own lines, wherever they are within a pixel.)
                    deep &= in && inside[y * N + x];
                    plainNear |= in && Math.abs(dx) <= 1 && Math.abs(dy) <= 1 && plain[y * N + x];
                }
            }
            if (deep && !plainNear) {
                rust[i] = true;
                count++;
            }
        }
        System.out.println("RUSTY KNIFE: " + count + " pixels of rust scribbled on it");
        return rust;
    }

    /** How far along the knife from its tip its blade goes (its heel: where its cutting edge turns in to its handle). */
    static final float HEEL = 72.5F;

    /** The picture's blade: the knife from its tip to its heel, its outline with it. */
    static boolean[] blade(BufferedImage image, boolean[] knife) {
        int[] tip = new int[2];
        float[] axis = axis(knife, tip);
        boolean[] blade = new boolean[N * N];
        for (int i = 0; i < N * N; i++) {
            blade[i] = knife[i] && (i % N - tip[0]) * axis[0] + (i / N - tip[1]) * axis[1] < HEEL;
        }
        return blade;
    }
}
