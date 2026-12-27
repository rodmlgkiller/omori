import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The CHURCH OF SOMETHING's inside (OMORI's map 456) in 3D, from its own tiles.
 *
 * How its flat picture is read: its floor lies where it is drawn (a tile is two blocks); what stands is drawn from its
 * front, standing on the line where its foot is drawn. The back wall is one elevation (16 px a block) over the platform it
 * stands on; that platform is as high as its drawn front (10 blocks), which stands where OMORI stops one walking (the
 * north edge of row 24), its top going on south over the rows where that front is drawn, the stair sunk between two
 * cheeks. The light is OMORI's own: its two dark layers and its glows are in the pictures, each where it is seen.
 */
final class Inside {
    static final String G1 = "GROUND - I", G2 = "GROUND - II", G3 = "GROUND- III", G5 = "GROUND - V", SC = "SAME AS CHARACTER - II",
            A1 = "ABOVE ALL - I", A2 = "ABOVE ALL - II", A3 = "ABOVE ALL - III", A5 = "ABOVE ALL - V", A4 = "ABOVE ALL - IV",
            T13 = "Tile Layer 13", T14 = "Tile Layer 14";
    static final double PX = Mesh.PX;
    /** What OMORI's two dark layers leave of a colour (black at 77 of 255, twice): for what is made up or moved. */
    static final float DARK = 0.487F;
    /** The platform's height; the back wall's plane (its middle, on the platform; its sides, on the floor); the low walls'. */
    static final double H = 10, ZW = 28, ZS = 30, LOW = 4;
    static final int WALL = 0, PIER = 1, FREE = 2;

    final Tmap m;
    final Mesh mesh;
    final int wide, tall;
    final List<String> notes = new ArrayList<>();
    /** The see-through layers that lie over everything, as one. */
    final Img veil;
    /** The layers, raw. */
    final Img r1, r2, r3, r5, ra1, ra5;
    /** Where what is solid beyond the tiles goes (the pots one walks up to): {x0, y0, z0, x1, y1, z1}. */
    final List<double[]> potBoxes = new ArrayList<>();
    /** The figures in the pews: {tile x, tile y, the tile's number in its tileset}. */
    final List<int[]> figures = new ArrayList<>();

    Inside(Tmap map) {
        m = map;
        mesh = new Mesh(m.w, m.h);
        wide = m.w * 32;
        tall = m.h * 32;
        r1 = m.layer(G1);
        r2 = m.layer(G2);
        r3 = m.layer(G3);
        r5 = m.layer(G5);
        ra1 = m.layer(A1);
        Img a5 = m.layer(A5), faint = a5.copy();
        ra5 = new Img(wide, tall);
        ra5.sx = 0;
        ra5.sy = 0;
        // (That layer's solid bits are the pews' ends drawn again over the dark; the rest of it is light.)
        for (int k = 0; k < a5.p.length; k++) {
            if ((a5.p[k] >>> 24) >= 128) {
                ra5.p[k] = a5.p[k];
                faint.p[k] = 0;
            }
        }
        veil = m.layer(A2, A3).blit(faint, 0, 0).blit(m.layer(A4, T13, T14), 0, 0);
    }

    // ---------------------------------------------------------------- pictures

    /** Layers one over another, raw. */
    static Img over(Img... layers) {
        Img o = new Img(layers[0].w, layers[0].h);
        o.sx = 0;
        o.sy = 0;
        for (Img l : layers) {
            o.blit(l, 0, 0);
        }
        return o;
    }

    /** A piece of a layer alone, where it is. */
    static Img only(Img layer, int x0, int y0, int x1, int y1) {
        Img o = new Img(layer.w, layer.h);
        o.sx = 0;
        o.sy = 0;
        for (int y = Math.max(0, y0); y < Math.min(layer.h, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(layer.w, x1); x++) {
                o.p[y * o.w + x] = layer.p[y * o.w + x];
            }
        }
        return o;
    }

    /** A layer less a piece of it. */
    static Img without(Img layer, int x0, int y0, int x1, int y1) {
        Img o = layer.copy();
        for (int y = Math.max(0, y0); y < Math.min(layer.h, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(layer.w, x1); x++) {
                o.p[y * o.w + x] = 0;
            }
        }
        return o;
    }

    /** A picture of the whole map as OMORI shows it: under its dark and its light. */
    Img lit(Img c) {
        if (c.w != wide || c.h != tall) {
            throw new IllegalArgumentException("not the whole map");
        }
        Img o = new Img(c.w, c.h);
        o.sx = 0;
        o.sy = 0;
        for (int k = 0; k < c.p.length; k++) {
            if ((c.p[k] >>> 24) >= 128) {
                o.p[k] = Img.over(c.p[k] | 0xFF000000, veil.p[k]) | 0xFF000000;
            }
        }
        return o;
    }

    /** A picture evenly dark, as most of the room is: for what is made up, moved or repeated. */
    static Img dim(Img c) {
        return c.hard().loose().dark(DARK);
    }

    /** Rows of a strip of a picture, in that order. */
    static Img strip(Img from, int x0, int w, int... rows) {
        Img o = new Img(w, rows.length);
        for (int j = 0; j < rows.length; j++) {
            for (int i = 0; i < w; i++) {
                o.p[j * w + i] = from.get(x0 + i, rows[j]);
            }
        }
        return o;
    }

    static int[] seq(int a, int b) {
        int[] o = new int[b - a + 1];
        for (int i = 0; i < o.length; i++) {
            o[i] = a + i;
        }
        return o;
    }

    static int[] rep(int v, int n) {
        int[] o = new int[n];
        Arrays.fill(o, v);
        return o;
    }

    static int[] cat(int[]... parts) {
        int n = 0;
        for (int[] p : parts) {
            n += p.length;
        }
        int[] o = new int[n];
        n = 0;
        for (int[] p : parts) {
            System.arraycopy(p, 0, o, n, p.length);
            n += p.length;
        }
        return o;
    }

    /** That piece of OMORI's picture is on the model (told by hand: it was moved, or made of its rows). */
    void mark(int x0, int y0, int x1, int y1) {
        for (int y = Math.max(0, y0); y < Math.min(tall, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(wide, x1); x++) {
                if (mesh.used[y * wide + x] == 0) {
                    mesh.used[y * wide + x] = 1;
                }
            }
        }
    }

    // ---------------------------------------------------------------- the room's plan

    /** The nave's floor (and the two aisles beside the platform): tiles one could stand on were nothing on them. */
    static boolean floor(int x, int r) {
        if (r >= 15 && r <= 23) {
            return x >= 3 && x <= 5 || x >= 15 && x <= 17;
        }
        if (r >= 24 && r <= 44) {
            boolean piers = r >= 28 && r <= 31 || r >= 35 && r <= 38 || r >= 40 && r <= 43;
            return piers ? x >= 5 && x <= 15 : x >= 3 && x <= 17;
        }
        return (r == 45 || r == 46) && x >= 9 && x <= 11;
    }

    /** The platform's body (its top, its cheeks, its stair). */
    static boolean platform(int x, int r) {
        return x >= 6 && x <= 14 && r >= 14 && r <= 23;
    }

    static boolean stair(int x, int r) {
        return x >= 9 && x <= 11 && r >= 19 && r <= 23;
    }

    /** The low walls round the floor and the piers that come out of them: 4 blocks of wall, black on top. */
    static boolean mass(int x, int r) {
        if (x < 0 || x > 20 || r < 15 || r > 47 || floor(x, r) || platform(x, r)) {
            return false;
        }
        if (x >= 3 && x <= 17 && r <= 44) {
            return true;
        }
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if (floor(x + dx, r + dy)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The floor's height where OMORI stands (tiles, with their fractions): the nave 0, the platform 10, its steps. */
    static double ground(double tx, double ty) {
        int x = (int) Math.floor(tx), r = (int) Math.floor(ty);
        if (stair(x, r)) {
            return Math.max(0.5, Math.min(H, 0.5 * Math.floor(97 - 4 * ty)));
        }
        return platform(x, r) ? H : 0;
    }

    boolean black1(int x, int r) {
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 32; i++) {
                int c = r1.get(x * 32 + i, r * 32 + j);
                if ((c >>> 24) >= 128 && (c & 0xFFFFFF) != 0) {
                    return false;
                }
            }
        }
        return true;
    }

    // ---------------------------------------------------------------- floor and low walls

    void floors() {
        Img g = lit(r1);
        for (int r = 0; r < m.h; r++) {
            for (int x = 0; x < m.w; x++) {
                if (!floor(x, r)) {
                    continue;
                }
                if (black1(x, r)) {
                    notes.add("floor tile " + x + "," + r + " has no floor drawn");
                }
                mesh.floorHere(g.sub(x * 32, r * 32, 32, 32), 0);
            }
        }
    }

    void masses() {
        Img black = Img.flat(32, 32, 0xFF000000), blackFace = Img.flat(32, 64, 0xFF000000);
        // (Made up: the piers' own wallpaper, with its skirting.)
        Img paper = dim(r1.sub(128, 960, 32, 64));
        Img g = lit(r1);
        int count = 0;
        for (int r = 0; r < m.h; r++) {
            for (int x = 0; x < m.w; x++) {
                if (!mass(x, r)) {
                    continue;
                }
                count++;
                double x0 = 2 * x, z0 = 2 * r;
                mesh.shade = 1;
                mesh.floor(black, x0, z0, LOW);
                for (int[] d : new int[][]{{0, 1}, {0, -1}, {-1, 0}, {1, 0}}) {
                    int nx = x + d[0], nr = r + d[1];
                    if (mass(nx, nr)) {
                        continue;
                    }
                    boolean seen = floor(nx, nr);
                    // A pier's front as drawn; the way out's dark; elsewhere the made-up wallpaper; towards nothing, black.
                    boolean drawn = seen && d[1] == 1 && (r == 31 || r == 38 || r == 43) && (x == 3 || x == 4 || x == 16 || x == 17);
                    Img pic = !seen || r == 47 ? blackFace : drawn ? g.sub(x * 32, (r - 1) * 32, 32, 64) : paper;
                    if (d[1] == 1) {
                        mesh.shade = 1;
                        mesh.south(pic, x0, z0 + 2, LOW);
                    } else if (d[1] == -1) {
                        mesh.shade = 0.7F;
                        mesh.north(pic, x0 + 2, z0, LOW);
                    } else if (d[0] == -1) {
                        mesh.shade = 0.82F;
                        mesh.west(pic, x0, z0, LOW);
                    } else {
                        mesh.shade = 0.82F;
                        mesh.east(pic, x0 + 2, z0 + 2, LOW);
                    }
                }
            }
        }
        mesh.shade = 1;
        System.out.println(count + " tiles of low wall");
    }

    // ---------------------------------------------------------------- the platform and its stair

    /** The rows of the platform's front that make its 10 blocks: its rail, then its wallpaper less its four first rows. */
    static final int[] FACE = cat(seq(622, 628), seq(633, 785));

    void platform() {
        // Its top: the planks, the rug, the runner's end and its rims as drawn (not the columns standing on it).
        Img topRaw = over(r1, without(without(r3, 248, 448, 276, 480), 392, 448, 420, 480));
        Img top = lit(topRaw), topDim = dim(topRaw);
        mesh.shade = 1;
        mesh.floorHere(top.sub(192, 448, 288, 160), H);
        mark(288, 608, 384, 618);
        Img faceRaw = over(r1, r2, r3);
        Img face = lit(faceRaw), faceDim = dim(faceRaw);
        for (int x0 : new int[]{192, 384}) {
            // A cheek's top: as drawn to where OMORI draws the platform's edge, then the same planks on to its real one.
            mesh.floorHere(top.sub(x0, 608, 96, 11), H);
            int[] rows = new int[146];
            for (int j = 0; j < rows.length; j++) {
                rows[j] = 576 + Math.floorMod(619 + j - 576, 32);
            }
            mesh.floor(strip(topDim, x0, 96, rows), x0 * PX, 619 * PX, H);
            mesh.floor(strip(top, x0, 96, 619, 620, 621), x0 * PX, 48 - 3 * PX, H);
            // Its front.
            mesh.south(strip(face, x0, 96, FACE), x0 * PX, 48, H);
            mark(x0, 619, x0 + 96, 786);
        }
        // Its two sides, over the aisles: never drawn; the front's wallpaper.
        mesh.shade = 0.82F;
        mesh.west(Mesh.fit(strip(faceDim, 224, 32, FACE), 288, 160), 12, ZS, H);
        mesh.east(Mesh.fit(strip(faceDim, 416, 32, FACE), 288, 160), 30, 48, H);
        // The stair: twenty steps of half a block, each a drawn step's tread and riser.
        Img stairs = lit(over(r1, r2, r3, r5));
        Img tread = strip(stairs, 288, 96, 652, 651, 652, 653, 654, 655, 656, 657);
        Img riser = strip(stairs, 288, 96, 658, 659, 658, 659, 658, 659, 660, 661);
        Img wellWest = Mesh.fit(strip(faceDim, 192, 96, FACE), 160, 160), wellEast = Mesh.fit(strip(faceDim, 384, 96, FACE), 160, 160);
        for (int i = 1; i <= 20; i++) {
            mesh.shade = 1;
            mesh.floor(tread, 18, 48 - 0.5 * i, 0.5 * i);
            mesh.south(riser, 18, 48.5 - 0.5 * i, 0.5 * i);
            if (i < 20) {
                // (The well's two walls over this step.)
                mesh.shade = 0.82F;
                mesh.east(wellWest.sub(8 * (i - 1), 0, 8, 160 - 8 * i), 18, 48.5 - 0.5 * i, H);
                mesh.west(wellEast.sub(160 - 8 * i, 0, 8, 160 - 8 * i), 24, 48 - 0.5 * i, H);
            }
        }
        mesh.shade = 1;
        mark(288, 618, 384, 800);
    }

    // ---------------------------------------------------------------- the back wall

    /** The wall's own picture, raw: its paper, its windows, its gable's slopes, the runner that goes up it. */
    Img wallRaw() {
        Img g2 = new Img(wide, tall);
        g2.sx = 0;
        g2.sy = 0;
        for (int y = 0; y < 448; y++) {
            for (int x = 0; x < wide; x++) {
                int tx = x / 32, ty = y / 32;
                boolean slope = ty == 5 && (tx == 5 || tx == 15) || ty == 6 && (tx == 4 || tx == 16);
                if (x >= 192 && x < 480 || slope) {
                    g2.p[y * wide + x] = r2.p[y * wide + x];
                }
            }
        }
        return over(r1, g2, only(r3, 320, 288, 352, 448));
    }

    void backWall() {
        Img raw = wallRaw();
        Img wall = lit(raw), plain = dim(raw);
        // Where there is wall: a tile of paper, or a slope's own pixels.
        boolean[][] none = new boolean[m.w][15];
        for (int r = 0; r < 15; r++) {
            for (int x = 0; x < m.w; x++) {
                none[x][r] = black1(x, r);
            }
        }
        for (int y = 0; y < 480; y++) {
            for (int x = 0; x < wide; x++) {
                boolean in = !none[x / 32][y / 32] || (r2.get(x, y) >>> 24) >= 128 && y < 224;
                if (!in) {
                    wall.p[y * wide + x] = 0;
                }
            }
        }
        mesh.shade = 1;
        Img middle = wall.sub(192, 96, 288, 352);
        mesh.south(middle, 12, ZW, 32);
        mesh.south(shadow(middle), 12, ZW - PX, 32);
        for (int x0 : new int[]{96, 480}) {
            // A side: as drawn down to its skirting; then (made up) four more tiles of its paper, and its skirting on the floor.
            Img side = wall.sub(x0, 160, 96, 306);
            mesh.south(side, x0 * PX, ZS, 28);
            mesh.south(plain.sub(x0, 416, 96, 32).tile(96, 128), x0 * PX, ZS, 28 - 306 * PX);
            mesh.south(plain.sub(x0, 466, 96, 14), x0 * PX, ZS, 14 * PX);
            mark(x0, 466, x0 + 96, 480);
            mesh.south(shadow(side), x0 * PX, ZS - PX, 28);
            mesh.south(Img.flat(96, 142, 0xFF000000), x0 * PX, ZS - PX, 28 - 306 * PX);
        }
        // Where the middle stands back from the sides: two faces of the same paper.
        mesh.shade = 0.82F;
        mesh.east(plain.sub(192, 160, 32, 288), 12, ZS, 28);
        mesh.west(plain.sub(448, 160, 32, 288), 30, ZW, 28);
        mesh.shade = 1;
    }

    /** A picture's outline all black: what is behind a wall. */
    static Img shadow(Img pic) {
        Img o = new Img(pic.w, pic.h);
        for (int k = 0; k < o.p.length; k++) {
            o.p[k] = (pic.p[k] >>> 24) >= 128 ? 0xFF000000 : 0;
        }
        return o;
    }

    // ---------------------------------------------------------------- pilasters and pillars

    static int deep(int kind, int w) {
        return kind == FREE ? w : w >= 30 ? 13 : 10;
    }

    /**
     * A pilaster or a pillar from its front as drawn: each run of rows that are as wide is a box, as deep as its kind
     * makes it (on a wall: its capital and its foot 13 px, its shaft 10; free: square). Its front's top left at
     * (x0, yTop); its front face at zFront. Its top: the slab drawn over its capital.
     */
    void stack(Img front, Img slab, double x0, double yTop, double zFront, int kind) {
        int h = front.h;
        int[] a = new int[h], b = new int[h];
        for (int j = 0; j < h; j++) {
            a[j] = -1;
            for (int i = 0; i < front.w; i++) {
                if (front.opaque(i, j)) {
                    a[j] = a[j] < 0 ? i : a[j];
                    b[j] = i;
                }
            }
            if (a[j] < 0) {
                a[j] = j > 0 ? a[j - 1] : 0;
                b[j] = j > 0 ? b[j - 1] : front.w - 1;
            }
        }
        List<int[]> bands = new ArrayList<>();
        int most = 0;
        for (int j = 0; j < h; ) {
            int k = j;
            while (k + 1 < h && a[k + 1] == a[j] && b[k + 1] == b[j]) {
                k++;
            }
            bands.add(new int[]{j, k + 1, a[j], b[j]});
            most = Math.max(most, deep(kind, b[j] - a[j] + 1));
            j = k + 1;
        }
        float was = mesh.shade;
        for (int n = 0; n < bands.size(); n++) {
            int[] bd = bands.get(n);
            int w = bd[3] - bd[2] + 1, d = deep(kind, w), rows = bd[1] - bd[0];
            Img band = front.sub(bd[2], bd[0], w, rows);
            double xa = x0 + bd[2] * PX, xb = xa + w * PX, yT = yTop - bd[0] * PX, yB = yTop - bd[1] * PX;
            double zb = kind == FREE ? zFront - (most + d) / 2.0 * PX : zFront - most * PX, zf = zb + d * PX;
            mesh.shade = was;
            mesh.south(band, xa, zf, yT);
            mesh.shade = was * 0.82F;
            mesh.west(d == w ? band : band.sub(0, 0, d, rows).flipX(), xa, zb, yT);
            mesh.east(d == w ? band : band.sub(w - d, 0, d, rows).flipX(), xb, zf, yT);
            mesh.shade = was * 0.7F;
            if (kind == FREE) {
                mesh.north(band, xb, zb, yT);
            } else if (kind == PIER && yT > LOW) {
                // (Over its pier's top its back shows.)
                mesh.north(band.sub(0, 0, w, Math.min(rows, Mesh.px(yT - LOW))), xb, zb, yT);
            }
            mesh.shade = was;
            if (n == 0) {
                Img topPic = slab == null ? band.sub(0, 0, w, 1).tile(w, d)
                        : strip(slab, (slab.w - w) / 2, w, cat(seq(0, 3), rep(4, Math.max(0, d - 8)), seq(5, 8)));
                mesh.floor(Mesh.fit(topPic, w, d), xa, zb, yT);
            } else {
                int uw = bands.get(n - 1)[3] - bands.get(n - 1)[2] + 1;
                if (uw < w || deep(kind, uw) < d) {
                    mesh.floor(band.sub(0, 0, w, 1).tile(w, d), xa, zb, yT);
                }
            }
            if (n + 1 < bands.size()) {
                int dw = bands.get(n + 1)[3] - bands.get(n + 1)[2] + 1;
                if (dw < w || deep(kind, dw) < d) {
                    mesh.shade = was * 0.6F;
                    mesh.floor(band.sub(0, rows - 1, w, 1).tile(w, d), xa, zb, yB);
                }
            }
        }
        mesh.shade = was;
    }

    void pilasters() {
        // Their own layers (the pots drawn over some of their feet are another's); the capitals of the two inner ones.
        Img body = dim(over(r2, only(r3, 160, 183, 192, 224), only(r3, 480, 183, 512, 224), ra1));
        mesh.shade = 1;
        // On the back wall's sides: lengthened down to the floor by their shaft's plain rows.
        for (int x0 : new int[]{160, 480}) {
            Img front = strip(body, x0, 32, cat(seq(192, 339), rep(340, 115), seq(340, 492)));
            stack(front, body.sub(x0, 183, 32, 9), x0 * PX, 26, ZS + 13 * PX, WALL);
            mark(x0, 183, x0 + 32, 493);
        }
        for (int x0 : new int[]{96, 544}) {
            Img front = strip(body, x0, 32, cat(seq(256, 339), rep(340, 115), seq(340, 492)));
            stack(front, body.sub(x0, 247, 32, 9), x0 * PX, 22, ZS + 13 * PX, WALL);
            mark(x0, 247, x0 + 32, 493);
            // The two free ones beside the platform, and the three on the piers.
            for (int f : new int[]{576, 736, 960, 1184, 1344}) {
                Img art = strip(body, x0, 32, seq(f, f + 76));
                stack(art, body.sub(x0, f - 9, 32, 9), x0 * PX, 77 * PX, (f + 77) * PX, f < 900 ? FREE : PIER);
                mark(x0, f - 9, x0 + 32, f + 77);
            }
        }
    }

    // ---------------------------------------------------------------- the two great columns

    void columns() {
        for (int x0 : new int[]{248, 392}) {
            Img art = lit(only(r3, x0, 133, x0 + 28, 479));
            // Its shaft's core: the columns every row of it has.
            int c0 = 0, c1 = 27;
            for (int y = 154; y <= 452; y++) {
                while (c0 < 27 && !art.opaque(x0 + c0, y)) {
                    c0++;
                }
                while (c1 > 0 && !art.opaque(x0 + c1, y)) {
                    c1--;
                }
            }
            int[] foot = art.sub(x0, 460, 28, 14).bounds();
            double axis = (x0 + (c0 + c1 + 1) / 2.0) * PX, half = (c1 - c0 + 1) / 2.0 * PX;
            // (Its foot's front where it is drawn: on the platform, before the wall.)
            double cz = 479 * PX - foot[2] / 2.0 * PX;
            System.out.println("column at " + x0 + ": core " + c0 + ".." + c1 + ", foot " + foot[0] + "+" + foot[2] + ", axis " + axis + ", z " + cz);
            mesh.shade = 1;
            ChurchOut.lathe(mesh, art.sub(x0, 453, 28, 26), (x0 + 14) * PX, H, cz, 2, 1);
            double shaftTop = H + (479 - 154) * PX;
            Img shaft = art.sub(x0, 154, 28, 299).loose();
            mesh.south(shaft, x0 * PX, cz + half, shaftTop);
            mesh.west(shaft, axis - half, cz - half - c0 * PX, shaftTop);
            mesh.shade = 0.8F;
            mesh.east(shaft, axis + half, cz + half + c0 * PX, shaftTop);
            mesh.shade = 0.7F;
            mesh.north(shaft, axis + half + c0 * PX, cz - half, shaftTop);
            mesh.shade = 1;
            ChurchOut.lathe(mesh, art.sub(x0, 148, 28, 6), (x0 + 14) * PX, shaftTop, cz, 2, 1);
            // Its hollow top: its lip as drawn, its dark from above made square.
            int[] lip = art.sub(x0, 143, 28, 5).bounds();
            Img rim = art.sub(x0 + lip[0], 143, lip[2], 5).loose();
            for (int j = 0; j < rim.h; j++) {
                for (int i = 0; i < rim.w; i++) {
                    if (!rim.opaque(i, j)) {
                        rim.set(i, j, rim.get(Math.max(2, Math.min(rim.w - 3, i)), j));
                    }
                }
            }
            Img dark = new Img(lip[2], lip[2]);
            int edge = art.get(x0 + lip[0] + lip[2] / 2, 143), fill = art.get(x0 + lip[0] + lip[2] / 2, 138);
            for (int j = 0; j < dark.h; j++) {
                for (int i = 0; i < dark.w; i++) {
                    dark.set(i, j, i < 2 || j < 2 || i >= dark.w - 2 || j >= dark.h - 2 ? edge : fill);
                }
            }
            double lx = (x0 + lip[0]) * PX, lhalf = lip[2] / 2.0 * PX, capTop = shaftTop + 6 * PX;
            mesh.box(lx, capTop, cz - lhalf, lx + lip[2] * PX, capTop + 5 * PX, cz + lhalf, dark, rim, rim, rim, rim);
            mark(x0, 133, x0 + 28, 479);
        }
    }

    // ---------------------------------------------------------------- the runner up the wall

    /** The runner is drawn as steps going up the wall: its picture is on the wall; each step's edge stands out of it. */
    void runner() {
        Img wall = lit(wallRaw());
        int[] noses = {6, 17, 27};
        for (int y0 = 320; y0 < 448; y0 += 32) {
            for (int nose : noses) {
                int y = y0 + nose;
                double top = H + (448 - y) * PX, bottom = top - 4 * PX, out = ZW + 3 * PX;
                mesh.shade = 1;
                mesh.floor(wall.sub(320, y - 3, 32, 3).loose(), 20, ZW, top);
                mesh.south(wall.sub(320, y, 32, 4).loose(), 20, out, top);
                mesh.shade = 0.82F;
                mesh.west(wall.sub(320, y, 1, 4).loose().tile(3, 4), 20, ZW, top);
                mesh.east(wall.sub(351, y, 1, 4).loose().tile(3, 4), 22, out, top);
                mesh.shade = 0.6F;
                mesh.floor(wall.sub(320, y + 4, 32, 1).loose().tile(32, 3), 20, ZW, bottom);
            }
        }
        mesh.shade = 1;
        // Climbed as a ladder, from the platform to where SOMETHING hangs.
        mesh.ladders.add(new double[]{20, H, ZW, 22, 20, ZW + 1});
    }

    // ---------------------------------------------------------------- the pews

    void pews() {
        Img raw = over(r2, ra1, ra5);
        Img art = dim(raw);
        // One whole pew (the east one of the second row) for all twelve.
        int rx = 386, rt = 948;
        Img postTop = art.sub(rx, rt, 5, 16), postFront = art.sub(rx, rt + 16, 5, 16);
        Img postTop2 = art.sub(rx + 119, rt, 5, 16), postFront2 = art.sub(rx + 119, rt + 16, 5, 16);
        Img postSide = postFront.sub(2, 0, 1, 16).tile(16, 16);
        Img seatTop = strip(art, rx + 5, 114, rt + 7, rt + 8, rt + 9, rt + 10, rt + 11, rt + 8, rt + 9, rt + 10, rt + 11, rt + 8, rt + 9, rt + 10);
        Img seatNorth = strip(art, rx + 5, 114, rt + 9).tile(114, 8);
        Img backTop = art.sub(rx + 5, rt + 12, 114, 5), backFront = art.sub(rx + 5, rt + 17, 114, 15);
        Img backNorth = strip(art, rx + 5, 114, rt + 17).tile(114, 15);
        mesh.shade = 1;
        for (int k = 0; k < 6; k++) {
            for (int px0 : new int[]{162, 386}) {
                int top = 884 + 64 * k;
                int differ = 0;
                for (int j = 0; j < 32; j++) {
                    for (int i = 0; i < 124; i++) {
                        int c = raw.get(px0 + i, top + j), d = raw.get(rx + i, rt + j);
                        if (((c >>> 24) >= 128) != ((d >>> 24) >= 128) || (c >>> 24) >= 128 && (c & 0xFFFFFF) != (d & 0xFFFFFF)) {
                            differ++;
                        }
                    }
                }
                if (differ > 0) {
                    notes.add("the pew at " + px0 + "," + top + " differs from the one it is drawn from in " + differ + " px");
                }
                double zb = (top + 27) * PX, xa = px0 * PX, xs = (px0 + 5) * PX, xe = (px0 + 119) * PX, xb = (px0 + 124) * PX;
                mesh.box(xa, 0, zb - 11 * PX, xs, 1, zb + 5 * PX, postTop, postFront, postFront, postSide, postSide);
                mesh.box(xe, 0, zb - 11 * PX, xb, 1, zb + 5 * PX, postTop2, postFront2, postFront2, postSide, postSide);
                mesh.box(xs, 0, zb - 12 * PX, xe, 0.5, zb, seatTop, null, seatNorth, null, null);
                mesh.box(xs, 0, zb, xe, 15 * PX, zb + 5 * PX, backTop, backFront, backNorth, null, null);
                mark(px0, top, px0 + 124, top + 32);
            }
        }
    }

    // ---------------------------------------------------------------- pots, vases, statues, lights

    /**
     * A pot of flowers on its stand, as a solid of square slices where it is drawn (or with its foot's front at footZ).
     * Returns its box.
     */
    double[] pot(Img art, int x, int y, int w, int h, double y0, double footZ, double deep) {
        return pot(art, x, y, w, h, y0, footZ, deep, false);
    }

    /** The same; `faced`: a statue, its face on its front only. */
    double[] pot(Img art, int x, int y, int w, int h, double y0, double footZ, double deep, boolean faced) {
        Img box = art.sub(x, y, w, h);
        int[] bx = box.bounds();
        if (bx == null) {
            notes.add("nothing drawn at " + x + "," + y);
            return null;
        }
        Img piece = box.sub(bx[0], bx[1], bx[2], bx[3]);
        int a = -1, b = -1, most = 0;
        for (int i = 0; i < piece.w; i++) {
            if (piece.opaque(i, piece.h - 1)) {
                a = a < 0 ? i : a;
                b = i;
            }
        }
        for (int j = 0; j < piece.h; j++) {
            int n = 0;
            for (int i = 0; i < piece.w; i++) {
                n += piece.opaque(i, j) ? 1 : 0;
            }
            most = Math.max(most, n);
        }
        double foot = Double.isNaN(footZ) ? (y + bx[1] + bx[3]) * PX : footZ;
        double cz = foot - (b - a + 1) * deep / 2 * PX, cx = (x + bx[0] + bx[2] / 2.0) * PX;
        ChurchOut.lathe(mesh, piece, cx, y0, cz, 2, deep, faced);
        mark(x, y, x + w, y + h);
        double halfX = bx[2] / 2.0 * PX, halfZ = most * deep / 2 * PX;
        return new double[]{cx - halfX, y0, cz - halfZ, cx + halfX, y0 + bx[3] * PX, cz + halfZ};
    }

    void pots() {
        Img g3 = lit(r3), g5 = lit(over(r5, ra1));
        mesh.shade = 1;
        // Before the back wall's outer pilasters, before the two free pillars: in tiles OMORI does not walk on.
        for (int x : new int[]{101, 549}) {
            for (int y : new int[]{471, 631, 791}) {
                pot(g3, x, y, 24, 38, 0, Double.NaN, 0.75);
            }
        }
        // Before the first piers, and the six by the aisle: in tiles OMORI walks on (it cannot go on north of them).
        for (int x : new int[]{133, 517}) {
            potBoxes.add(pot(g3, x, 1004, 24, 38, 0, Double.NaN, 0.75));
        }
        for (int x : new int[]{261, 389}) {
            for (int y : new int[]{1260, 1324, 1388}) {
                potBoxes.add(pot(g3, x, y, 24, 38, 0, Double.NaN, 0.75));
            }
        }
        mark(261, 1260, 413, 1426);
        // On the platform: two at its back; two at its front's corners (drawn at the edge OMORI draws, moved to the real one).
        pot(g5, 197, 439, 24, 38, H, Double.NaN, 0.75);
        pot(g5, 453, 439, 24, 38, H, Double.NaN, 0.75);
        pot(g5, 196, 579, 24, 38, H, 48 - 5 * PX, 0.75);
        pot(g5, 452, 579, 24, 38, H, 48 - 5 * PX, 0.75);
    }

    void vasesAndStatues() {
        Img g5 = lit(r5);
        mesh.shade = 1;
        for (int x : new int[]{230, 422}) {
            // A vase: its urn a solid of slices, its flowers two pictures crossed.
            double[] urn = pot(g5, x, 456, 19, 24, H, Double.NaN, 1);
            Img flowers = g5.sub(x, 428, 19, 28).loose();
            double cx = (urn[0] + urn[3]) / 2, cz = (urn[2] + urn[5]) / 2, top = urn[4] + 28 * PX;
            mesh.south(flowers, x * PX, cz, top);
            mesh.shade = 0.82F;
            mesh.west(flowers, cx, cz - (cx - x * PX), top);
            mesh.shade = 1;
            mark(x, 428, x + 19, 480);
        }
        for (int x : new int[]{261, 389}) {
            pot(g5, x, 769, 20, 26, 0, Double.NaN, 0.6, true);
        }
    }

    void chandeliers() {
        Img art = lit(ra1);
        // {x, y, w, h, z}: hanging before the wall, as high as drawn on it.
        double[][] all = {{322, 64, 29, 73, ZW + 2.5}, {162, 160, 29, 105, ZS + 2.5}, {482, 160, 29, 105, ZS + 2.5}};
        int more = 96;
        for (double[] c : all) {
            int x = (int) c[0], y = (int) c[1], w = (int) c[2], h = (int) c[3];
            Img pic = new Img(w, more + h);
            for (int j = 0; j < pic.h; j++) {
                // (Its chain goes on up into the dark: its links over and over, fading.)
                int src = j >= more ? y + j - more : y + Math.floorMod(j - more, 4);
                float f = j >= more ? 1 : (j + 1) / (float) more;
                for (int i = 0; i < w; i++) {
                    int col = art.get(x + i, src);
                    pic.set(i, j, (col >>> 24) < 128 ? 0 : 0xFF000000 | Math.round((col >> 16 & 255) * f) << 16 | Math.round((col >> 8 & 255) * f) << 8
                            | Math.round((col & 255) * f));
                }
            }
            double bottom = H + (448 - (y + h)) * PX, top = bottom + pic.h * PX, cx = (x + w / 2.0) * PX;
            mesh.shade = 1;
            mesh.south(pic, cx - w / 2.0 * PX, c[4], top);
            mesh.west(pic, cx, c[4] - w / 2.0 * PX, top);
            mark(x, y, x + w, y + h);
        }
    }

    // ---------------------------------------------------------------- the figures in the pews

    /** Where they are and which each is (they move: the mod draws them itself, from its list of things). */
    void findFigures() {
        for (int r = 0; r < m.h; r++) {
            for (int x = 0; x < m.w; x++) {
                long g = m.gid(G5, x, r);
                if (g != 0 && m.set(g).name().toLowerCase().contains("church")) {
                    int local = (int) (g - m.set(g).first());
                    if (local >= 801 && local <= 805) {
                        figures.add(new int[]{x, r, local});
                        mark(x * 32, r * 32, x * 32 + 32, r * 32 + 32);
                    }
                }
            }
        }
        System.out.println(figures.size() + " figures");
    }

    /** A figure's three pictures (a tenth of a second each). */
    static int[] frames(int local) {
        return switch (local) {
            case 801 -> new int[]{801, 865, 961};
            case 802 -> new int[]{802, 866, 962};
            case 803 -> new int[]{803, 867, 963};
            case 804 -> new int[]{804, 868, 964};
            default -> new int[]{805, 960, 965};
        };
    }

    Img figure(int local) {
        return dim(m.tile("Church", local));
    }

    /** Where a figure sits: on the seat of the pew drawn under its tile (the plane it is drawn on, px from the map's top). */
    static int seatZ(int r) {
        return 32 * r + 41;
    }

    /** Sitting in their pews (only to look the model over: the mod draws them). */
    void previewFigures() {
        mesh.shade = 1;
        for (int[] f : figures) {
            mesh.south(figure(f[2]), 2 * f[0], seatZ(f[1]) * PX, 2.5);
        }
    }

    // ---------------------------------------------------------------- what is solid beyond the tiles

    void solids() {
        for (double[] b : potBoxes) {
            if (b != null) {
                mesh.solid(b[0], b[1], b[2], b[3], b[4], b[5]);
            }
        }
        // Round the ladder: nobody off its sides, nor off its back once two blocks up.
        mesh.wall(20 - PX, H, ZW, 20, 22, ZW + 1);
        mesh.wall(22, H, ZW, 22 + PX, 22, ZW + 1);
        mesh.wall(20, H + 2, ZW + 1, 22, 22, ZW + 1 + PX);
    }

    /** Every tile OMORI walks on has its ground here. */
    void check() {
        int walk = 0, shut = 0;
        StringBuilder blocked = new StringBuilder();
        for (int r = 0; r < m.h; r++) {
            for (int x = 0; x < m.w; x++) {
                boolean open = m.coll(x, r) != 0;
                boolean top = x >= 6 && x <= 14 && r >= 15 && r <= 18 || x >= 9 && x <= 11 && r == 14;
                boolean here = floor(x, r) || top || stair(x, r) || x == 10 && r <= 13;
                if (open) {
                    walk++;
                    if (!here) {
                        notes.add("OMORI walks on " + x + "," + r + ": no ground there");
                    }
                } else if (floor(x, r) || top || stair(x, r)) {
                    shut++;
                    blocked.append(' ').append(x).append(',').append(r);
                }
            }
        }
        System.out.println(walk + " tiles OMORI walks on; " + shut + " tiles of ground it does not (something stands there):" + blocked);
    }

    void build(boolean withFigures) {
        floors();
        masses();
        platform();
        backWall();
        pilasters();
        columns();
        runner();
        pews();
        pots();
        vasesAndStatues();
        chandeliers();
        findFigures();
        if (withFigures) {
            previewFigures();
        }
        solids();
        check();
    }

    // ---------------------------------------------------------------- for the mod

    /**
     * The map as the mod's tiles: OMORI's own collision on the ground as it is here; the platform's top beside its stair
     * (in OMORI its front's picture: nobody walks on a picture; here ground like the rest of its top) walked on too, its
     * edges shut; what is not ground left out (behind the wall: nothing); the tiles up the wall (what OMORI "walks" north
     * of the platform: the runner's steps, SOMETHING) said to be on it; the figures in the pews its own things (they move).
     */
    void data(Path assets, Path omori) throws IOException {
        Data d = new Data(456, m.w, m.h);
        for (int r = 0; r < m.h; r++) {
            for (int x = 0; x < m.w; x++) {
                boolean cheek = (x >= 6 && x <= 8 || x >= 12 && x <= 14) && r >= 19 && r <= 23;
                if (floor(x, r) || platform(x, r)) {
                    d.level[x][r] = stair(x, r) ? 24 - r : platform(x, r) ? (int) H / 2 : 0;
                    d.kind[x][r] = stair(x, r) ? 'r' : '.';
                    d.cell[x][r] = m.coll(x, r) != 0 || cheek ? '.' : 'o';
                } else if (mass(x, r)) {
                    d.cell[x][r] = 'o';
                }
            }
        }
        d.onWall = new int[]{6, 0, 14, 13, (int) ZW, (int) H};
        // (Who stands in the middle of the stairs' second row stands on the step there, half a block under that row's top.)
        d.raised.add(new int[]{10, 20, -8});
        for (int[] f : figures) {
            int[] drawings = frames(f[2]);
            int[] pics = new int[drawings.length];
            for (int k = 0; k < pics.length; k++) {
                // (Half a block of nothing under it: it sits on its pew's seat, and a thing stands on its tile's ground.)
                pics[k] = d.picture(new Img(32, 40).blit(figure(drawings[k]), 0, 0));
            }
            int plane = seatZ(f[1]);
            if (d.cell[f[0]][plane / 32] == ' ') {
                notes.add("the figure at " + f[0] + "," + f[1] + " sits on nothing");
            }
            d.things.add(new int[]{pics[0], 0, 32, 40, 32 * f[0], plane - 40, plane, 4, 1, 100, pics[1], pics[2]});
        }
        d.sides(m);
        d.events(omori);
        // (The red light over SOMETHING is not drawn: the wall behind it as it is. The user's.)
        d.later.add(new int[]{10, 5});
        System.out.print(d.grid());
        d.write(assets, 256);
        mesh.write(assets, 456, 2048);
        notes.addAll(d.notes);
    }

    // ---------------------------------------------------------------- looking at it

    void views(Path out) throws IOException {
        List<String> names = new ArrayList<>();
        List<java.awt.image.BufferedImage> shots = new ArrayList<>();
        // {name, tile x, tile y, yaw, pitch}: as OMORI standing there.
        Object[][] eyes = {
                {"in at the door 10.5,46.5", 10.5, 46.5, 180.0, -5.0}, {"the nave from 10.5,41", 10.5, 41.0, 180.0, -10.0},
                {"from 10.5,33 north", 10.5, 33.0, 180.0, -12.0}, {"before the stair 10.5,26", 10.5, 26.0, 180.0, -25.0},
                {"up the stair 10.5,22", 10.5, 22.0, 180.0, -25.0}, {"on the platform 10.5,18.5", 10.5, 18.5, 180.0, -30.0},
                {"at the runner 10.5,15.2", 10.5, 15.2, 180.0, -50.0}, {"the platform from its west 6.5,17", 6.5, 17.0, -110.0, -15.0},
                {"back down the nave from 10.5,18.8", 10.5, 18.8, 0.0, 25.0}, {"west aisle 4.5,22 north", 4.5, 22.0, 180.0, -20.0},
                {"west aisle 4.5,16.5 south", 4.5, 16.5, 0.0, 5.0}, {"platform's front from 6.5,26", 6.5, 26.0, 160.0, -20.0},
                {"pews from the aisle 10.5,30", 10.5, 30.0, 110.0, 12.0}, {"between pews 5.2,29.5 east", 5.2, 29.5, -90.0, 8.0},
                {"a pier from 5.5,33", 5.5, 33.0, 120.0, -5.0}, {"aisle pots from 10.5,43", 10.5, 43.0, 130.0, 20.0},
                {"the room from 4,44 north-east", 4.0, 44.0, -155.0, -12.0}, {"back to the door from 10.5,38", 10.5, 38.0, 0.0, 5.0},
                {"statue and stair foot 7.5,25.5", 7.5, 25.5, -150.0, -5.0}, {"east aisle 16.5,24 north", 16.5, 24.0, 180.0, -25.0},
        };
        for (Object[] e : eyes) {
            double tx = (double) e[1], ty = (double) e[2];
            names.add((String) e[0]);
            shots.add(View.look(mesh, new double[]{tx * 2, ground(tx, ty) + 1.62, ty * 2}, (double) e[3], (double) e[4], 70, 560, 350));
        }
        // {name, x, y, z, yaw, pitch, fov}: from the air.
        Object[][] air = {
                {"air: from the south, high", 21.0, 40.0, 110.0, 180.0, 25.0, 60.0}, {"air: OMORI's own angle", 21.0, 75.0, 95.0, 180.0, 45.0, 50.0},
                {"air: from above", 21.0, 105.0, 55.0, 180.0, 89.0, 60.0}, {"air: the wall, level", 21.0, 21.0, 70.0, 180.0, 0.0, 50.0},
                {"air: from the south-west", -14.0, 30.0, 84.0, -140.0, 22.0, 60.0}, {"air: from the east over the platform", 52.0, 26.0, 40.0, 90.0, 22.0, 60.0},
                {"air: behind the wall", 21.0, 30.0, 0.0, 0.0, 15.0, 60.0}, {"air: pews from above", 21.0, 22.0, 78.0, 180.0, 55.0, 60.0},
        };
        for (Object[] e : air) {
            names.add((String) e[0]);
            shots.add(View.look(mesh, new double[]{(double) e[1], (double) e[2], (double) e[3]}, (double) e[4], (double) e[5], (double) e[6], 560, 350));
        }
        View.sheet(out, 4, names, shots);
    }

    /** OMORI's own picture of the map with what of it is on the model: green once, yellow more than once, red not at all. */
    void coverage(Path out) throws IOException {
        Img all = over(r1, r2, r3, r5, m.layer(SC), ra1);
        Img o = new Img(all.w, all.h);
        int missing = 0;
        for (int k = 0; k < o.p.length; k++) {
            int c = all.p[k];
            if ((c >>> 24) < 128 || (c & 0xFFFFFF) == 0 && (r2.p[k] >>> 24) < 128 && (r3.p[k] >>> 24) < 128 && (r5.p[k] >>> 24) < 128 && (ra1.p[k] >>> 24) < 128) {
                o.p[k] = 0xFF000000;
                continue;
            }
            int grey = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
            int n = mesh.used[k];
            missing += n == 0 ? 1 : 0;
            o.p[k] = n == 0 ? 0xFF000000 | Math.min(255, grey / 2 + 120) << 16 | grey / 3 << 8 | grey / 3
                    : n == 1 ? 0xFF000000 | grey / 2 << 16 | Math.min(255, grey / 2 + 90) << 8 | grey / 2
                    : 0xFF000000 | Math.min(255, grey / 2 + 110) << 16 | Math.min(255, grey / 2 + 110) << 8 | grey / 3;
        }
        o.write(out);
        System.out.println(missing + " px of OMORI's picture not on the model");
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        // (With a third argument, the mod's assets/omori: its data written there, the figures left to the mod.)
        Path assets = args.length > 2 ? Path.of(args[2]) : null;
        Inside in = new Inside(Tmap.load(dl, "456"));
        in.build(assets == null);
        System.out.println(in.mesh.quads.size() + " quads, " + in.mesh.atlas.imgs.size() + " pictures, " + in.mesh.floors.size() + " solids, "
                + in.mesh.walls.size() + " walls, " + in.mesh.ladders.size() + " ladders");
        if (assets != null) {
            in.data(assets, dl);
        } else {
            in.views(out.resolve("inside_views.png"));
            in.coverage(out.resolve("inside_coverage.png"));
        }
        in.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
