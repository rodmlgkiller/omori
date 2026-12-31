import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * The KEY taped to the back of OMORI's album picture (OmoriSource img/atlases/Faraway_AlbumPictureBack_key.png: "DON'T
 * FORGET IT'S IN THE TOY BOX"), cut out of it and without its tape (the user, 2026-12-31: "una llave como la de esta
 * imagen pero recortada y sin que tenga el celo tapando su diseño"): for what lies at the end of the RECITAL STAGE's hall.
 *
 * <p>The two strips cover its shaft only, and the shaft lies exactly along the picture's diagonal, the same all along it
 * but a little wider towards its collar. So what is under them is put back out of OMORI's own pixels, moved along that
 * diagonal and nothing else done to them: slabs of the clean shaft before the strips and of the clean shaft after them, one
 * giving way to the other on the way. All else is the drawing as it is; what is not the key (the paper, its scratches, the
 * strips) is see-through.
 *
 * java tools/PictureKey.java Faraway_AlbumPictureBack_key.png out.png
 */
public class PictureKey {

    /** The shaft: x - y from its lower edge to its upper one. */
    static final int LOW = 11, HIGH = 37;
    /** Along it (x + y): the bow's end; clean until; the strips; clean again from, as far as it is as wide. */
    static final int BOW = 231, CLEAN_A0 = 233, CLEAN_A1 = 259, CLEAN_B0 = 363, CLEAN_B1 = 377;
    /** A pixel of its bow. */
    static final int BOW_X = 115, BOW_Y = 80;
    /** Darker than this (0 to 255) is the paper's black. */
    static final int PAPER = 30;

    static BufferedImage from;

    static int light(int c) {
        return (299 * (c >> 16 & 255) + 587 * (c >> 8 & 255) + 114 * (c & 255)) / 1000;
    }

    /** The pixel of the shaft on the diagonal {@code across} (x - y), {@code along} it (x + y, or the one after if there is none). */
    static int shaft(int across, int along) {
        int sum = along + ((along ^ across) & 1);
        return from.getRGB((sum + across) / 2, (sum - across) / 2);
    }

    /** Which slab of a clean stretch each step along the covered one takes (its place along the stretch), a few steps at a time. */
    static int[] slabs(int steps, int first, int last, Random random) {
        int[] of = new int[steps];
        int length = (last - first) / 2;
        for (int i = 0; i < steps; ) {
            int run = Math.min(steps - i, 5 + random.nextInt(5));
            run = Math.min(run, length);
            int start = random.nextInt(length - run + 1);
            boolean turned = random.nextBoolean();
            for (int k = 0; k < run; k++) {
                of[i + k] = first + 2 * (start + (turned ? run - 1 - k : k));
            }
            i += run;
        }
        return of;
    }

    static int mix(int a, int b, double t) {
        int o = 0xFF000000;
        for (int s = 0; s <= 16; s += 8) {
            o |= (int) Math.round((a >> s & 255) * (1 - t) + (b >> s & 255) * t) << s;
        }
        return o;
    }

    public static void main(String[] args) throws IOException {
        from = ImageIO.read(new File(args[0]));
        int w = from.getWidth(), h = from.getHeight();
        int[] out = new int[w * h];
        int covered = (CLEAN_B0 - CLEAN_A1) / 2 + 1;
        Random random = new Random(20261231);
        int[] a = slabs(covered + 1, CLEAN_A0, CLEAN_A1, random), b = slabs(covered + 1, CLEAN_B0, CLEAN_B1, random);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int along = x + y, across = x - y;
                boolean shaft = across >= LOW && across <= HIGH;
                int c;
                if (along < BOW || along < CLEAN_A1 && shaft || along > CLEAN_B0 && across > 0) {
                    c = from.getRGB(x, y);
                } else if (shaft) {
                    int step = (along - CLEAN_A1) / 2;
                    double t = (along - CLEAN_A1) / (double) (CLEAN_B0 - CLEAN_A1);
                    c = mix(shaft(across, a[step]), shaft(across, b[step]), t * t * (3 - 2 * t));
                } else {
                    continue;
                }
                out[y * w + x] = light(c) >= PAPER ? c | 0xFF000000 : 0;
            }
        }
        keepKey(out, w, h);
        fillSpecks(out, w, h);
        int x0 = w, y0 = h, x1 = 0, y1 = 0, count = 0;
        for (int i = 0; i < out.length; i++) {
            if (out[i] != 0) {
                x0 = Math.min(x0, i % w);
                x1 = Math.max(x1, i % w);
                y0 = Math.min(y0, i / w);
                y1 = Math.max(y1, i / w);
                count++;
            }
        }
        BufferedImage cut = new BufferedImage(x1 - x0 + 1, y1 - y0 + 1, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                cut.setRGB(x - x0, y - y0, out[y * w + x]);
            }
        }
        Path to = Path.of(args[1]);
        Files.createDirectories(to.toAbsolutePath().getParent());
        ImageIO.write(cut, "png", to.toFile());
        System.out.println(cut.getWidth() + " x " + cut.getHeight() + ", " + count + " pixels, from " + x0 + ", " + y0);
    }

    /** Only the piece its bow is of (pixels side by side) is left: the key; the picture's frame and the paper's scratches go. */
    static void keepKey(int[] p, int w, int h) {
        int[] piece = new int[p.length];
        flood(p, piece, BOW_Y * w + BOW_X, 1, w, h, false);
        for (int i = 0; i < p.length; i++) {
            if (piece[i] == 0) {
                p[i] = 0;
            }
        }
    }

    /** Dark grains within the metal (a few pixels: not its hole, nor the gaps of its bit) are its own again. */
    static void fillSpecks(int[] p, int w, int h) {
        int[] piece = new int[p.length];
        int pieces = 0;
        for (int i = 0; i < p.length; i++) {
            if (p[i] == 0 && piece[i] == 0 && flood(p, piece, i, ++pieces, w, h, true) <= 8) {
                for (int k = 0; k < p.length; k++) {
                    if (piece[k] == pieces) {
                        p[k] = from.getRGB(k % w, k / w) | 0xFF000000;
                    }
                }
            }
        }
    }

    static int flood(int[] p, int[] piece, int start, int name, int w, int h, boolean empty) {
        ArrayDeque<Integer> next = new ArrayDeque<>();
        next.add(start);
        piece[start] = name;
        int size = 0;
        while (!next.isEmpty()) {
            int i = next.poll();
            size++;
            int x = i % w, y = i / w;
            for (int d = 0; d < 4; d++) {
                int nx = x + (d == 0 ? 1 : d == 1 ? -1 : 0), ny = y + (d == 2 ? 1 : d == 3 ? -1 : 0), n = ny * w + nx;
                if (nx >= 0 && ny >= 0 && nx < w && ny < h && piece[n] == 0 && (p[n] == 0) == empty) {
                    piece[n] = name;
                    next.add(n);
                }
            }
        }
        return size;
    }
}
