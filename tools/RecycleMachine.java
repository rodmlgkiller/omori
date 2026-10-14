import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The RECYCLING MACHINE in 3D (OMORI's objects_jy_recyclebin.png, 64 x 64 frames): boxes following its drawing, in its
 * pixels (1 px = 1/16 block; x as drawn, y up from the ground, z towards whoever looks at its front, its back at z < 0).
 * Their fronts are the drawing's own pixels (the frame playing: textures/block/recycle_machine.png keeps OMORI's 3 x 6
 * frames as they are, top left); the faces the drawing never shows (sides, tops, backs, the handle on top and the hose
 * on the side as 3D arches) are drawn here in its colours, outlined as it is. Writes the texture and
 * recycle/machine.json (its boxes, each face's pixels in the texture; "anim": the frame playing's).
 * args: objects_jy_recyclebin.png outTexture.png outModel.json
 */
public class RecycleMachine {

    static final int OUTLINE = 0xFF372662, BODY = 0xFF7E9AFF, TOP = 0xFF90CAFF, PANEL = 0xFF546ECB,
            HIGHLIGHT = 0xFFD0E9FF, PINK = 0xFFED77AC, PINK_DARK = 0xFFD84E8C, PINK_LIGHT = 0xFFF6A8CB;
    static final int ATLAS = 512, SHEET_W = 192, SHEET_H = 384;

    static BufferedImage atlas, sheet;
    /** Where the next face drawn here goes (rows of them right of OMORI's frames). */
    static int packX = SHEET_W + 2, packY = 2, rowH = 0;
    static final List<String> boxes = new ArrayList<>();

    public static void main(String[] a) throws Exception {
        sheet = ImageIO.read(new File(a[0]));
        atlas = new BufferedImage(ATLAS, ATLAS, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SHEET_H; y++) for (int x = 0; x < SHEET_W; x++) atlas.setRGB(x, y, sheet.getRGB(x, y));

        // The left part: its front the drawing's (rows 29..63), its top (the light blue drawn over it) 24 deep,
        // OMORI's "88" on it by the front.
        int[] digits = drawn(20, 23, 9, 6);
        box(1, 0, -24, 30, 35, 0,
                front(1, 29, 29, 35),
                top(29, 24, img -> stamp(img, digits, 9, 6, 19, 24 - 7)),
                west(24, 35, BODY), null, back(29, 35, BODY));
        // The right part, taller and deeper: its front rows 26..63.
        box(30, 0, -28, 54, 38, 0,
                front(30, 26, 24, 38),
                top(24, 28, null),
                west(28, 38, BODY), east(28, 38, BODY), back(24, 38, BODY));
        // The monitor standing on it (its grid lit or not with the frame), and the little box in front of it: as drawn
        // (columns 33..46, rows 3..18; 43..51, rows 16..23), sunk a pixel into the top.
        box(33, 37, -16, 47, 53, -7,
                front(33, 3, 14, 16),
                plain(14, 9, 0xFF7D99FE, OUTLINE),
                plain(9, 16, PANEL, OUTLINE), plain(9, 16, PANEL, OUTLINE), plain(14, 16, PANEL, OUTLINE));
        box(43, 37, -5, 52, 45, -1,
                front(43, 16, 9, 8),
                plain(9, 4, TOP, OUTLINE),
                plain(4, 8, PANEL, OUTLINE), plain(4, 8, PANEL, OUTLINE), plain(9, 8, PANEL, OUTLINE));
        // On the front, standing out as drawn, pixel by pixel (how far each stands out): the three buttons up top,
        // the screen's frame (its glass sunk in it), the chute (where things go in, its hole sunk), the pink buttons,
        // the door (where things come out) and its knob.
        int[][] out = new int[64][64];
        for (int x : new int[]{33, 39, 45}) plus(out, x, 28, 2);
        rounded(out, 5, 32, 26, 44, 2);
        fill(out, 7, 34, 24, 42, 1);
        fill(out, 11, 48, 21, 58, 3);
        fill(out, 12, 47, 20, 47, 3);
        fill(out, 12, 59, 20, 59, 3);
        fill(out, 13, 46, 19, 46, 3);
        fill(out, 13, 60, 19, 60, 3);
        fill(out, 15, 54, 17, 56, 0);
        plus(out, 5, 50, 2);
        fill(out, 35, 51, 38, 54, 2);
        fill(out, 42, 48, 52, 61, 1);
        plus(out, 46, 56, 2);
        relief(out);
        // The handle on top (a pink arch over the left part, its legs halfway back) and the hose on the right side.
        arch(16, 38, 35, 11.5, 6.5, -14, -10, false);
        arch(54, 18, 8, 10, 5.5, -16, -11, true);

        ImageIO.write(atlas, "png", new File(a[1]));
        StringBuilder json = new StringBuilder("{\n  \"texture\": \"omori:textures/block/recycle_machine.png\",\n  \"size\": " + ATLAS
                + ",\n  \"frame\": 64,\n  \"boxes\": [\n");
        for (int i = 0; i < boxes.size(); i++) json.append("    ").append(boxes.get(i)).append(i + 1 < boxes.size() ? ",\n" : "\n");
        json.append("  ]\n}\n");
        Files.writeString(Path.of(a[2]), json);
        System.out.println(boxes.size() + " boxes, faces packed to y " + (packY + rowH));
    }

    // ---------------------------------------------------------------- faces

    /** A face's pixels: u0 v0 u1 v1 in the texture, the frame playing's or not. */
    record Face(int u0, int v0, int u1, int v1, boolean anim) {
        String json() {
            return String.format(Locale.ROOT, "[%d, %d, %d, %d, %d]", u0, v0, u1, v1, anim ? 1 : 0);
        }
    }

    /** The drawing's own pixels (frame (0, 0)'s place; the frame playing's, offset). */
    static Face front(int x, int y, int w, int h) {
        return new Face(x, y, x + w, y + h, true);
    }

    static Face put(BufferedImage img) {
        if (packX + img.getWidth() + 2 > ATLAS) {
            packX = SHEET_W + 2;
            packY += rowH + 2;
            rowH = 0;
        }
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) atlas.setRGB(packX + x, packY + y, img.getRGB(x, y));
        Face f = new Face(packX, packY, packX + img.getWidth(), packY + img.getHeight(), false);
        packX += img.getWidth() + 2;
        rowH = Math.max(rowH, img.getHeight());
        return f;
    }

    /** Filled, outlined all round. */
    static BufferedImage outlined(int w, int h, int fill, int outline) {
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            boolean edge = x == 0 || y == 0 || x == w - 1 || y == h - 1;
            img.setRGB(x, y, edge && w > 2 && h > 2 ? outline : fill);
        }
        return img;
    }

    static Face plain(int w, int h, int fill, int outline) {
        return put(outlined(w, h, fill, outline));
    }

    /** A top, its back row (the image's top) outlined, its front row the drawing's highlight. */
    static Face top(int w, int d, java.util.function.Consumer<BufferedImage> extra) {
        BufferedImage img = outlined(w, d, TOP, OUTLINE);
        for (int x = 1; x < w - 1; x++) img.setRGB(x, d - 1, HIGHLIGHT);
        if (extra != null) extra.accept(img);
        return put(img);
    }

    /** A side: the body's blue, outlined, a panel's line and a vent near its bottom, its top edge lit. */
    static BufferedImage side(int d, int h) {
        BufferedImage img = outlined(d, h, BODY, OUTLINE);
        for (int x = 1; x < d - 1; x++) img.setRGB(x, 1, HIGHLIGHT);
        int line = Math.min(h - 3, 10);
        for (int x = 2; x < d - 2; x++) img.setRGB(x, line, PANEL);
        for (int x = 4; x < d - 4; x += 3) for (int y = h - 8; y < h - 3; y++) img.setRGB(x, y, PANEL);
        return img;
    }

    /** The left side, seen from the left: its back on the image's left. */
    static Face west(int d, int h, int fill) {
        return put(side(d, h));
    }

    /** The right side, seen from the right: its front on the image's left. */
    static Face east(int d, int h, int fill) {
        return put(mirror(side(d, h)));
    }

    static Face back(int w, int h, int fill) {
        BufferedImage img = outlined(w, h, BODY, OUTLINE);
        for (int x = 1; x < w - 1; x++) img.setRGB(x, 1, HIGHLIGHT);
        for (int y = 4; y < h - 4; y += 6) for (int x = 3; x < w - 3; x++) img.setRGB(x, y, PANEL);
        return put(img);
    }

    static BufferedImage mirror(BufferedImage img) {
        BufferedImage out = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) out.setRGB(img.getWidth() - 1 - x, y, img.getRGB(x, y));
        return out;
    }

    /** The drawing's pixels there (frame (0, 0)), row by row. */
    static int[] drawn(int x, int y, int w, int h) {
        int[] px = new int[w * h];
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px[j * w + i] = sheet.getRGB(x + i, y + j);
        return px;
    }

    /** Those pixels on the image at (x, y), but its top's own light blue (only what is drawn on it). */
    static void stamp(BufferedImage img, int[] px, int w, int h, int x, int y) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            int p = px[j * w + i];
            if ((p >>> 24) != 0 && (p & 0xFFFFFF) != (TOP & 0xFFFFFF) && (p & 0xFFFFFF) != 0x91C9FF && (p & 0xFFFFFF) != 0x8FC9FF) {
                img.setRGB(x + i, y + j, p);
            }
        }
    }

    // ---------------------------------------------------------------- boxes

    /** A box (x0..x1, y0..y1, z0..z1 in px), its faces: front (south), top, left (west), right (east), back (north). */
    static void box(double x0, double y0, double z0, double x1, double y1, double z1, Face front, Face top, Face west, Face east, Face back) {
        StringBuilder f = new StringBuilder();
        add(f, "south", front);
        add(f, "up", top);
        add(f, "west", west);
        add(f, "east", east);
        add(f, "north", back);
        boxes.add(String.format(Locale.ROOT, "{\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {%s}}",
                n(x0), n(y0), n(z0), n(x1), n(y1), n(z1), f));
    }

    static void add(StringBuilder f, String name, Face face) {
        if (face == null) return;
        if (f.length() > 0) f.append(", ");
        f.append('"').append(name).append("\": ").append(face.json());
    }

    static String n(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    // ---------------------------------------------------------------- the front's relief

    /** A button drawn as a cross, 4 x 4 from (x, row): its pixels but its corners. */
    static void plus(int[][] out, int x, int row, int d) {
        for (int j = 0; j < 4; j++) for (int i = 0; i < 4; i++) {
            if ((i == 0 || i == 3) && (j == 0 || j == 3)) continue;
            out[row + j][x + i] = d;
        }
    }

    /** Columns x0..x1, rows r0..r1 (inclusive). */
    static void fill(int[][] out, int x0, int r0, int x1, int r1, int d) {
        for (int r = r0; r <= r1; r++) for (int x = x0; x <= x1; x++) out[r][x] = d;
    }

    /** The same, its four corner pixels left out (as drawn: rounded). */
    static void rounded(int[][] out, int x0, int r0, int x1, int r1, int d) {
        fill(out, x0, r0, x1, r1, d);
        out[r0][x0] = out[r0][x1] = out[r1][x0] = out[r1][x1] = 0;
    }

    /**
     * The front standing out by {@code out[row][x]} px at each of the drawing's pixels (0: flush): each row's runs
     * stand out with their pixels in front; where a neighbour stands out less, its edge shows (the edge's own pixels,
     * stretched back). Faces only, as degenerate boxes (one face each).
     */
    static void relief(int[][] out) {
        for (int r = 0; r < 64; r++) {
            int y0 = 63 - r, y1 = 64 - r;
            int x = 0;
            while (x < 64) {
                int d = out[r][x];
                if (d == 0) { x++; continue; }
                int s = x;
                while (x < 64 && out[r][x] == d) x++;
                // Its front.
                quad("south", s, y0, d, x, y1, d, front(s, r, x - s, 1));
                // Its ends, where the pixel beside stands out less.
                int left = s > 0 ? out[r][s - 1] : 0, right = x < 64 ? out[r][x] : 0;
                if (left < d) quad("west", s, y0, left, s, y1, d, front(s, r, 1, 1));
                if (right < d) quad("east", x, y0, right, x, y1, d, front(x - 1, r, 1, 1));
                // Its top and underside where the row over and under stand out less (in stretches alike).
                for (int dir = -1; dir <= 1; dir += 2) {
                    int nr = r + dir;
                    int c = s;
                    while (c < x) {
                        int nd = nr >= 0 && nr < 64 ? out[nr][c] : 0;
                        if (nd >= d) { c++; continue; }
                        int cs = c;
                        while (c < x && (nr >= 0 && nr < 64 ? out[nr][c] : 0) == nd) c++;
                        if (dir < 0) quad("up", cs, y1, nd, c, y1, d, front(cs, r, c - cs, 1));
                        else quad("down", cs, y0, nd, c, y0, d, front(cs, r, c - cs, 1));
                    }
                }
            }
        }
    }

    /** A single face (the box between those corners, flat). */
    static void quad(String face, double x0, double y0, double z0, double x1, double y1, double z1, Face f) {
        boxes.add(String.format(Locale.ROOT, "{\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {\"%s\": %s}}",
                n(x0), n(y0), n(z0), n(x1), n(y1), n(z1), face, f.json()));
    }

    /**
     * An arch standing up, drawn as pixels (outlined, pink, darker inside): round over (cx, cy), radius ro outside, ri
     * inside, straight down to the ground (y0) under its middle; between z0 and z1. {@code half}: only its right half
     * (the hose on the right side, coming out of it). Built row by row of pixels, each row's front and back those
     * pixels, its top and underside the same row's.
     */
    static void arch(double cx, double cy, int y0, double ro, double ri, int z0, int z1, boolean half) {
        int xMin = (int) Math.floor(cx - ro), xMax = (int) Math.ceil(cx + ro), yMax = (int) Math.ceil(cy + ro);
        int yMin = half ? (int) Math.floor(cy - ro) : y0;
        int w = xMax - xMin, h = yMax - yMin;
        boolean[][] in = new boolean[h][w];
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            double px = xMin + i + 0.5, py = yMin + j + 0.5;
            double d = !half && py < cy ? Math.abs(px - cx) : Math.hypot(px - cx, py - cy);
            in[j][i] = d >= ri && d <= ro && (!half || px >= cx);
        }
        // Its picture: image row 0 is its top.
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
            if (!in[j][i]) continue;
            boolean edge = i == 0 || j == 0 || i == w - 1 || j == h - 1 || !in[j][i - 1] || !in[j][i + 1] || !in[j - 1][i] || !in[j + 1][i];
            // (Attached to the body: no outline on the hose's own left end.)
            if (half && xMin + i == (int) cx) edge = j == 0 || j == h - 1 || !in[j - 1][i] || !in[j + 1][i];
            double px = xMin + i + 0.5, py = yMin + j + 0.5;
            double d = !half && py < cy ? Math.abs(px - cx) : Math.hypot(px - cx, py - cy);
            int color = edge ? OUTLINE : d < ri + 1.6 ? PINK_DARK : d > ro - 1.6 && py > cy ? PINK_LIGHT : PINK;
            img.setRGB(i, h - 1 - j, color);
        }
        Face picture = put(img);
        Face end = put(outlined(z1 - z0, 1, OUTLINE, OUTLINE));
        for (int j = 0; j < h; j++) {
            int i = 0;
            while (i < w) {
                if (!in[j][i]) { i++; continue; }
                int s = i;
                while (i < w && in[j][i]) i++;
                int row = picture.v0() + h - 1 - j;
                Face pixels = new Face(picture.u0() + s, row, picture.u0() + i, row + 1, false);
                Face back = new Face(picture.u0() + i, row, picture.u0() + s, row + 1, false);
                // (Its top only where nothing is over it, its underside only where nothing is under it: drawn anyway, hidden.)
                box(xMin + s, yMin + j, z0, xMin + i, yMin + j + 1, z1, pixels, pixels, end, end, back);
                boxes.set(boxes.size() - 1, boxes.get(boxes.size() - 1).replace("}}", ", \"down\": " + pixels.json() + "}}"));
            }
        }
    }
}
