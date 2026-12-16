import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The station by the playground (map 95's style 6 thing: a platform with its back wall, OMORI's DW_LastResort tiles)
 * taken apart: OMORI draws it as one picture, its two bollards, its timetable and its yellow bench painted over the
 * platform. Each of them cut out into its own pieces (headspace/StopParts stands them up, HeadspaceAnchorRenderer.addStop
 * draws them), and the platform and the back wall carried on where they were, out of their own pattern: the floor's two
 * inset lines whole and straight, the two rails and the third post behind the bench.
 * <p>
 * java StopCut.java &lt;95_things.png&gt; [out.png]: the picture written again (in its place, or to out.png). Done already:
 * nothing. (After Hs.java, which cuts the whole picture from the map.)
 */
public class StopCut {
    /** Where the stop's picture is in the atlas, and where its pieces go (free room under everything). */
    static final int U = 0, V = 325, W = 123, H = 138, PIECES = 1250;
    static BufferedImage a;

    public static void main(String[] args) throws Exception {
        BufferedImage in = ImageIO.read(new File(args[0]));
        a = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        a.setRGB(0, 0, in.getWidth(), in.getHeight(), in.getRGB(0, 0, in.getWidth(), in.getHeight(), null, 0, in.getWidth()), 0, in.getWidth());
        if (a.getRGB(0, PIECES) >>> 24 != 0) {
            System.out.println("cut already");
            return;
        }
        for (int y = PIECES; y < PIECES + 40; y++) for (int x = 0; x < 160; x++) if (a.getRGB(x, y) >>> 24 != 0) throw new IllegalStateException("no room at " + x + "," + y);
        int dark = at(70, 43), floor = at(50, 70), line = at(50, 56);
        if (dark == floor || floor == line || line != at(8, 80)) throw new IllegalStateException("not the stop's picture");

        // --- The pieces.
        // The bench (x 60..114): its top (rows 43..50: an outline, two planks, their lit edge), its front's board (rows
        // 51..53: two orange, the outline under), an end's board (its front's two ends), a leg (its left one, rows 54..56
        // and as many again: as high as the playground's benches) with its foot's outline.
        copy(60, 43, 55, 8, 0, PIECES);
        solid(0, PIECES, 55, 8, dark);
        for (int x = 0; x < 55; x++) {
            boolean end = x == 0 || x == 54;
            put(x, PIECES + 10, end ? dark : at(70, 51));
            put(x, PIECES + 11, end ? dark : at(70, 52));
            put(x, PIECES + 12, dark);
        }
        for (int y = 0; y < 3; y++) for (int x = 0; x < 8; x++) put(60 + x, PIECES + 10 + y, get(x < 4 ? x : 47 + x, PIECES + 10 + y));
        for (int y = 0; y < 6; y++) for (int x = 0; x < 4; x++) put(72 + x, PIECES + 10 + y, y == 5 || x == 0 || x == 3 ? dark : at(61, 55));
        // The timetable (x 93..112, rows 60..96), its back (the same board with nothing on it), its post (x 101..105).
        copy(93, 60, 20, 37, 80, PIECES);
        // (Its rounded corners nothing, its lower edge whole: the post is a piece of its own.)
        for (int x = 0; x < 20; x++) put(80 + x, PIECES + 36, dark);
        for (int x : new int[]{80, 99}) for (int y : new int[]{0, 36}) put(x, PIECES + y, 0);
        for (int y = 0; y < 37; y++) for (int x = 0; x < 20; x++) {
            int c = get(80 + x, PIECES + y);
            put(104 + x, PIECES + y, c >>> 24 == 0 || c == dark || y < 5 ? c : at(94, 70));
        }
        for (int y = 0; y < 10; y++) for (int x = 0; x < 5; x++) put(128 + x, PIECES + y, y == 0 ? at(101 + x, 98) : at(101 + x, 100));
        // A bollard (x 18..23, rows 99..108), and its white cap from above.
        copy(18, 99, 6, 10, 136, PIECES);
        for (int x : new int[]{136, 141}) put(x, PIECES, dark);
        for (int y = 0; y < 6; y++) for (int x = 0; x < 6; x++) {
            put(144 + x, PIECES + y, x == 0 || y == 0 || x == 5 || y == 5 ? dark : y == 1 ? at(20, 100) : at(20, 101));
        }

        // --- The picture without them, its pattern carried on.
        // Behind the bench: nothing over the rails but the third post, the lower rail (as beside it), the floor, its outer line.
        for (int y = 43; y <= 57; y++) for (int x = 60; x <= 114; x++) {
            boolean post = x >= 79 && x <= 83;
            int c = y < 46 ? (post ? at(x, 42) : 0) : y <= 51 ? (post ? at(x - 40, y) : at(50, y)) : floor;
            set(x, y, c);
        }
        // (The columns beside its feet, its rounded corners' own: the rail's as everywhere.)
        // The posts' feet drawn down over the floor: the floor there (the wall stands on its back edge: rows 0..51).
        for (int y = 52; y <= 55; y++) {
            for (int x = 2; x <= 6; x++) set(x, y, at(x, 57));
            for (int x = 116; x <= 120; x++) set(x, y, at(x, 57));
            for (int x = 7; x <= 115; x++) set(x, y, floor);
        }
        for (int y = 60; y <= 107; y++) for (int x = 93; x <= 112; x++) if (y <= 97 || x >= 101 && x <= 105) set(x, y, floor);
        for (int y = 99; y <= 109; y++) for (int x : new int[]{18, 70}) for (int k = 0; k < 6; k++) set(x + k, y, floor);
        // The outer line's back side and its corners, its front side; the inner line's back side, its corner and its east
        // side under the timetable, its front side (a row lower between the bollards as OMORI draws it: one straight line).
        for (int x = 10; x <= 112; x++) { set(x, 56, line); set(x, 107, line); }
        set(9, 57, line);
        set(113, 57, line);
        for (int x = 15; x <= 106; x++) { set(x, 61, line); set(x, 102, line); set(x, 103, floor); }
        set(107, 62, line);
        for (int y = 63; y <= 100; y++) set(108, y, line);

        // Checked: the floor inside its lines is the floor's colour and nothing else; both lines whole.
        for (int y = 64; y <= 100; y++) for (int x = 14; x <= 107; x++) if (at(x, y) != floor) throw new IllegalStateException("left on the floor at " + x + "," + y);
        for (int y = 58; y <= 105; y++) if (at(8, y) != line || at(114, y) != line) throw new IllegalStateException("outer line broken at row " + y);
        for (int y = 52; y <= 111; y++) for (int x = 7; x <= 115; x++) if (at(x, y) != floor && at(x, y) != line) throw new IllegalStateException("not floor at " + x + "," + y);
        ImageIO.write(a, "png", new File(args.length > 1 ? args[1] : args[0]));
        System.out.println("the stop cut: bench, timetable, bollard; its platform and wall whole");
    }

    static int get(int x, int y) { return a.getRGB(x, y); }
    static void put(int x, int y, int c) { a.setRGB(x, y, c); }
    /** A pixel of the stop's picture. */
    static int at(int x, int y) { return a.getRGB(U + x, V + y); }
    static void set(int x, int y, int c) { a.setRGB(U + x, V + y, c); }
    static void copy(int x, int y, int w, int h, int u, int v) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) put(u + i, v + j, at(x + i, y + j)); }
    /** A piece with its rounded corners filled (a box's face). */
    static void solid(int u, int v, int w, int h, int c) { for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) if (get(u + i, v + j) >>> 24 == 0) put(u + i, v + j, c); }
}
