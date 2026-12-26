/**
 * The church on SNOWY HILL's top terrace, as a building, from OMORI's own drawing of it (the map's layer "GROUND- III").
 *
 * How the drawing is read: its front is an elevation (what faces south, drawn upright: a pixel is 1/16 block, heights
 * counted from the ground line under its door's stoop), so its walls, windows, door and trims are that drawing itself;
 * its roofs are drawn from above with the same slope (half a block up a block across), built here as rows of slabs
 * (Minecraft's way) with the drawing's own seams on them; its belfry stands on the ridge behind the gable as drawn and
 * its spire is a square pyramid stepped a pixel at a time, in the drawing's colours. What the drawing does not show (its sides, its back, how
 * deep it is) is made up from the same boards and trims. It is moved north (23 px of the drawing) so that its door
 * stands at the edge of the tile OMORI walks on in front of it.
 */
final class ChurchOut {
    /** The drawing's ground line (px of the map's picture, the row under the door's stoop: 16 px high). */
    static final int Y0 = 447;
    /** The rows of the drawing where its doors' frame begins and where the stoop's top does (the doors stand on it). */
    static final int DOOR_TOP = 381, STOOP_TOP = 431;
    /** Where it stands (blocks): its porch's front, its own front wall, its back wall. */
    static final double ZP = 26, ZM = 23, ZB = 16;
    static final double PX = Mesh.PX;

    final Outside o;
    final Mesh mesh;
    final Img pic;
    /** The top terrace's height. */
    final double ground;

    ChurchOut(Outside outside) {
        o = outside;
        mesh = o.mesh;
        pic = o.m.layer(Outside.L3);
        ground = o.top[20][12];
    }

    int red(int x, int y) {
        int c = pic.get(x, y);
        return (c >>> 24) < 128 ? -1 : c >> 16 & 255;
    }

    /** A row of the drawing as a height. */
    double hy(double y) {
        return ground + (Y0 - y) / 16.0;
    }

    /** The first row of its front wall under the big roof's edge, down a column of the drawing. */
    int wallTop(int x) {
        if (x >= 640) {
            x = 1279 - x;
        }
        for (int y = 253; y < 345; y++) {
            int r = red(x, y);
            if (r == 0x97 || x >= 638 && r == 0x45) {
                return y + 11;
            }
        }
        throw new IllegalStateException("no roof edge down column " + x);
    }

    /** The same for the porch's wall under its own roof's edge. */
    int porchTop(int x) {
        if (x >= 640) {
            x = 1279 - x;
        }
        boolean roof = false;
        for (int y = wallTop(x) + 5; y < 365; y++) {
            int r = red(x, y);
            if (r == 0x4B || r == 0x26 || x >= 638 && (r == 0x2C || r == 0x17 || r == 0x16)) {
                roof = true;
            } else if (roof && (r == 0x97 || x >= 638 && r == 0x45)) {
                return y + 8;
            }
        }
        throw new IllegalStateException("no porch roof edge down column " + x);
    }

    /** The big roof's slab over a place (blocks from the west), counted from its eaves: 0-7. */
    static int row(double bx) {
        return Math.max(0, Math.min(7, (int) Math.floor(bx < 40 ? bx - 32 : 48 - bx)));
    }

    /** That slab's top over the ground. */
    static double slabTop(int row) {
        return 7.75 + 0.5 * row;
    }

    /** The porch roof's slab top over the ground, over a place. */
    static double porchSlabTop(double bx) {
        double from = Math.abs(bx - 40);
        return from < 2.0 / 3 ? 7.25 : from < 5.0 / 3 ? 6.75 : 6.25;
    }

    /** A board wall's colour at a row of the drawing: lit or in shadow; its boards' lines every 7 rows. */
    static int board(int y, int phase, boolean shadow) {
        boolean line = Math.floorMod(y - phase, 7) == 0;
        return 0xFF000000 | (shadow ? line ? 0x454545 : 0x727272 : line ? 0x9C9C9C : 0xE7E7E7);
    }

    /** What of a picture taken from the drawing at (sx, sy) is the drawing's own (the rest made up): counted as used. */
    void mark(Img img, int sx, int sy) {
        for (int j = 0; j < img.h; j++) {
            for (int i = 0; i < img.w; i++) {
                int c = img.p[j * img.w + i], mx = sx + i, my = sy + j;
                if ((c >>> 24) >= 128 && c == pic.get(mx, my) && mx >= 0 && my >= 0 && mx < o.w * 32 && my < o.h * 32) {
                    mesh.used[my * o.w * 32 + mx]++;
                }
            }
        }
    }

    void markAll(int x0, int y0, int x1, int y1) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                if (red(x, y) >= 0 && mesh.used[y * o.w * 32 + x] == 0) {
                    mesh.used[y * o.w * 32 + x]++;
                }
            }
        }
    }

    void build() {
        frontWall();
        porch();
        sidesAndBack();
        roofs();
        belfry();
        stoop();
        beds();
        solids();
    }

    // ---------------------------------------------------------------- walls

    private static final int WX0 = 521, WX1 = 759, WTOP = 258;

    /** Its front wall: the drawing's, whole; what the porch, its roof and the bushes hide of it, boards as the rest. */
    private void frontWall() {
        Img wall = new Img(WX1 - WX0, Y0 - WTOP);
        for (int x = WX0; x < WX1; x++) {
            int top = wallTop(x);
            double limit = Y0 - (slabTop(row(x / 16.0)) - 0.25) * 16;
            boolean post = x < WX0 + 5 || x >= WX1 - 5;
            for (int y = WTOP; y < Y0; y++) {
                int c;
                if (y < limit) {
                    c = 0;
                } else if (y < top) {
                    c = 0xFF727272;
                } else if (x >= 597 && x <= 685 || y >= 406 || red(x, y) < 0) {
                    // (The porch roof's outline and the shadow beside it, drawn where the 2D roof lies over this wall:
                    // boards too; that shadow, 3 px east of the porch, kept where the 3D porch's side meets this wall.)
                    boolean beside = x >= 679 && x <= 681 && y >= 351;
                    c = post ? pic.get(x, 400) : board(y, 338, y < top + 12 || beside);
                } else {
                    c = pic.get(x, y);
                }
                wall.set(x - WX0, y - WTOP, c);
            }
        }
        mark(wall, WX0, WTOP);
        mesh.shade = 1;
        mesh.south(wall, WX0 * PX, ZM, hy(WTOP));
    }

    private static final int PX0 = 601, PX1 = 679, PTOP = 322;

    /** The porch: its front the drawing's (door and all), its two sides boards. */
    private void porch() {
        Img front = new Img(PX1 - PX0, Y0 - PTOP);
        for (int x = PX0; x < PX1; x++) {
            int top = porchTop(Math.max(602, Math.min(677, x)));
            double limit = Y0 - (porchSlabTop(x / 16.0) - 0.25) * 16;
            boolean post = x < 606 || x >= 674;
            for (int y = PTOP; y < Y0; y++) {
                int c;
                if (y < limit || y > 430 && !post) {
                    c = 0;
                } else if (y < top) {
                    c = 0xFF727272;
                } else if (red(x, y) < 0 || y > 436) {
                    c = pic.get(x, 434);
                } else {
                    c = pic.get(x, y);
                }
                front.set(x - PX0, y - PTOP, c);
            }
        }
        mark(front, PX0, PTOP);
        mesh.shade = 1;
        mesh.south(front, PX0 * PX, ZP, hy(PTOP));
        int tall = Mesh.px(6.0), deep = Mesh.px(ZP - ZM);
        mesh.west(boards(deep, tall, 12, false, 363, false, true), PX0 * PX, ZM, ground + 6.0);
        mesh.east(boards(deep, tall, 12, true, 363, true, false), PX1 * PX, ZP, ground + 6.0);
    }

    /**
     * A wall of boards, wide x tall px, standing on the ground: its top rows in the eaves' shadow (all of it, if dark);
     * a corner post at its left and / or right end.
     */
    Img boards(int wide, int tall, int shadowRows, boolean dark, int phase, boolean postLeft, boolean postRight) {
        Img out = new Img(wide, tall);
        for (int j = 0; j < tall; j++) {
            int y = Y0 - tall + j;
            boolean shadow = dark || j < shadowRows;
            for (int i = 0; i < wide; i++) {
                int fromEnd = postLeft && i < 5 ? i : postRight && i >= wide - 5 ? wide - 1 - i : -1;
                out.set(i, j, fromEnd == 0 ? 0xFF000000 : fromEnd > 0 && fromEnd < 4 ? shadow ? 0xFF737373 : 0xFFEDEDED : fromEnd == 4 ? 0xFF2C2C2C : board(y, phase, shadow));
            }
        }
        return out;
    }

    /**
     * The drawing's front window made shorter (a row of its panes left out), to go under the lower side eaves: the
     * window alone (its glass, the light gap and the thin frame line round it, its sill), nothing of the front wall
     * drawn in the corners of its rectangle (those boards and the eaves' shadow across them broke the side wall's own
     * lines; the user's, 2026-12-10: "no estan recortados adecuadamente y rompen el patron de las lineas de la pared").
     */
    private Img sideWindow() {
        Img win = new Img(38, 62);
        win.blit(pic.sub(546, 317, 38, 33).loose(), 0, 0);
        win.blit(pic.sub(546, 377, 38, 29).loose(), 0, 33);
        int sill = 55, line = pic.get(546, 385);
        // (Its glass: the dark that hangs together from its middle; not the boards' lines, as dark in the eaves' shadow.)
        boolean[][] glass = new boolean[win.w][win.h];
        java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
        open.add(new int[]{win.w / 2, 30});
        while (!open.isEmpty()) {
            int[] p = open.poll();
            if (p[0] < 0 || p[0] >= win.w || p[1] < 0 || p[1] >= sill || glass[p[0]][p[1]] || (win.get(p[0], p[1]) >> 16 & 255) >= 0x40) {
                continue;
            }
            glass[p[0]][p[1]] = true;
            for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                open.add(new int[]{p[0] + d[0], p[1] + d[1]});
            }
        }
        for (int j = 0; j < sill; j++) {
            for (int i = 0; i < win.w; i++) {
                if (glass[i][j]) {
                    continue;
                }
                double near = 99;
                for (int dj = -4; dj <= 4; dj++) {
                    for (int di = -4; di <= 4; di++) {
                        int a = i + di, b = Math.min(j + dj, sill - 1);
                        if (a >= 0 && a < win.w && b >= 0 && glass[a][b]) {
                            near = Math.min(near, Math.hypot(di, dj));
                        }
                    }
                }
                // (Its frame line three px out from the glass; the wall's light between them; beyond it nothing.)
                win.set(i, j, near > 3.5 ? 0 : near >= 2.9 ? line : 0xFFEDEDED);
            }
        }
        return win;
    }

    /** Its two sides and its back: never drawn; boards, corner posts, a window on each side, the gable at the back. */
    private void sidesAndBack() {
        int deep = Mesh.px(ZM - ZB), tall = Mesh.px(slabTop(0) - 0.25);
        Img win = sideWindow();
        // (The window's foot as high as the front's: row 405 of the drawing.)
        int winRow = tall - (Y0 - 406) - win.h, winCol = (deep - win.w) / 2;
        mesh.shade = 1;
        mesh.west(boards(deep, tall, 12, false, 338, true, true).blit(win, winCol, winRow), WX0 * PX, ZB, ground + tall * PX);
        mesh.east(boards(deep, tall, 12, true, 338, true, true).blit(win.dark(0.7F), winCol, winRow), WX1 * PX, ZM, ground + tall * PX);
        Img back = new Img(WX1 - WX0, Y0 - WTOP);
        for (int x = WX0; x < WX1; x++) {
            double limit = Y0 - (slabTop(row(x / 16.0)) - 0.25) * 16;
            int fromEnd = Math.min(x - WX0, WX1 - 1 - x);
            for (int y = WTOP; y < Y0; y++) {
                back.set(WX1 - 1 - x, y - WTOP, y < limit ? 0 : fromEnd == 0 ? 0xFF000000 : fromEnd < 4 ? 0xFF737373 : fromEnd == 4 ? 0xFF2C2C2C : board(y, 338, true));
            }
        }
        mesh.north(back, WX1 * PX, ZB, hy(WTOP));
    }

    // ---------------------------------------------------------------- roofs

    /** A roof's seams as they follow one another along it (16 px and again), from the drawing: lit (its west slope) or not. */
    private Img seams(boolean lit, int wide, int tall, boolean across) {
        int[] line = new int[16];
        for (int k = 0; k < 16; k++) {
            int r = red(524, 253 + k);
            line[k] = 0xFF000000 | (lit ? r == 0x26 ? 0x262626 : 0x4B4B4B : r == 0x26 ? 0x080808 : 0x1C1C1C);
        }
        Img out = new Img(wide, tall);
        for (int j = 0; j < tall; j++) {
            for (int i = 0; i < wide; i++) {
                out.set(i, j, line[(across ? i : j) % 16]);
            }
        }
        return out;
    }

    private static Img band(int wide, int... colours) {
        Img out = new Img(wide, colours.length);
        for (int j = 0; j < colours.length; j++) {
            for (int i = 0; i < wide; i++) {
                out.set(i, j, 0xFF000000 | colours[j] * 0x010101);
            }
        }
        return out;
    }

    /**
     * A row of roof slabs along north-south: x0..x1, its top at y, z0..z1; lit (west slope) or not; its edge board on
     * its south and north ends as the drawing's (edge: the big roof's or the porch's); `outer`: its outer side is the
     * eaves' end.
     */
    private void slab(double x0, double x1, double y, double z0, double z1, boolean lit, boolean west, int[] edge, boolean north) {
        int wide = Mesh.px(x1 - x0), deep = Mesh.px(z1 - z0);
        mesh.shade = 1;
        mesh.floor(seams(lit, wide, deep, false), x0, z0, y);
        mesh.south(band(wide, edge), x0, z1, y);
        if (north) {
            mesh.shade = 0.7F;
            mesh.north(band(wide, edge), x1, z0, y);
        }
        mesh.shade = 1;
        Img side = seams(lit, deep, 8, true);
        if (west) {
            mesh.west(side, x0, z0, y);
            mesh.shade = 0.6F;
            mesh.east(side.flipX(), x1, z1, y);
        } else {
            mesh.east(side.flipX(), x1, z1, y);
            mesh.shade = 0.6F;
            mesh.west(side, x0, z0, y);
        }
        // (From under it: dark.)
        mesh.shade = 1;
        mesh.floor(band(wide, 0x15).tile(wide, deep), x0, z0, y - 0.5);
    }

    private void roofs() {
        int[] litEdge = {0x97, 0x15, 0x15, 0x15, 0x0E, 0xE7, 0xE7, 0xE7}, darkEdge = {0x45, 0x0E, 0x0E, 0x0E, 0x07, 0xE7, 0xE7, 0xE7};
        for (int k = 0; k < 8; k++) {
            slab(32 + k, 33 + k, ground + slabTop(k), ZB - 0.5, ZM + 0.5, true, true, litEdge, true);
            slab(47 - k, 48 - k, ground + slabTop(k), ZB - 0.5, ZM + 0.5, false, false, darkEdge, true);
        }
        int[] litPorch = {0x97, 0x15, 0x15, 0x15, 0x00, 0xE7, 0xE7, 0x16}, darkPorch = {0x45, 0x0E, 0x0E, 0x0E, 0x00, 0xE7, 0xE7, 0x16};
        double[] cuts = {40 - 8.0 / 3, 40 - 5.0 / 3, 40 - 2.0 / 3, 40};
        for (int k = 0; k < 3; k++) {
            slab(cuts[k], cuts[k + 1], ground + 6.25 + 0.5 * k, ZM, ZP + 0.25, true, true, litPorch, false);
            slab(80 - cuts[k + 1], 80 - cuts[k], ground + 6.25 + 0.5 * k, ZM, ZP + 0.25, false, false, darkPorch, false);
        }
        // (The drawing's roofs: all of them on the model, as these slabs.)
        for (int x = 512; x < 768; x++) {
            int top = wallTop(Math.max(WX0, Math.min(WX1 - 1, x)));
            markAll(x, 200, x + 1, top);
            // (The porch's roof, its outline, and the shadow the drawing gives it on the wall, 3 px east of it.)
            if (x >= 597 && x <= 685) {
                markAll(x, top, x + 1, porchTop(Math.max(602, Math.min(677, x))));
            }
        }
    }

    // ---------------------------------------------------------------- the belfry and its spire

    private void belfry() {
        double x0 = 612 * PX, x1 = 668 * PX, front = ZM + 0.5 - 2, back = front - (x1 - x0);
        double ridge = ground + slabTop(7), top = ridge + (239 - 189) * PX;
        // Its shaft: the drawing's down to where it meets the ridge; under that (in the roof), its boards go on.
        Img face = new Img(56, 50 + 28);
        for (int i = 0; i < 56; i++) {
            for (int j = 0; j < face.h; j++) {
                int y = 189 + j;
                int c = y < 239 ? pic.get(612 + i, y) : pic.get(612 + i, 235);
                if (y >= 239 && i > 4 && i < 51 && Math.floorMod(y - 233, 7) == 0) {
                    c = 0xFF9C9C9C;
                }
                face.set(i, j, c);
            }
        }
        mark(face, 612, 189);
        markAll(612, 189, 668, 253);
        mesh.shade = 1;
        mesh.south(face, x0, front, top);
        mesh.west(face, x0, back, top);
        mesh.shade = 0.8F;
        mesh.east(face, x1, front, top);
        mesh.shade = 0.7F;
        mesh.north(face, x1, back, top);
        // Its ledge and, over it, the spire.
        markAll(596, 105, 684, 189);
        spire(640 * PX, top, (front + back) / 2);
    }

    /**
     * The spire's middle column of the drawing; its rows from the tip's to under its ledge; where its straight slope
     * starts and where the eave ends it; half its width there, at the tip and at the eave (px).
     */
    private static final int SX = 640, STOP = 111, SEND = 189, TIP = 113, EAVE = 184, TIP_HALF = 4, EAVE_HALF = 34;

    /**
     * The spire: a square pyramid, stepped a pixel at a time (the user's "debe ser una piramide con un escalonado
     * suave"). Its height and its two widths are the drawing's. Each row of its faces is that row of the drawing's front
     * side (its seams and the eave's lines with it), the two edges toward the west lit as the drawing's lit edge and the
     * two toward the east dark as its shaded one; its tip and the ledge under the eave are the drawing's own widths.
     */
    private void spire(double cx, double base, double cz) {
        int rows = SEND - STOP;
        int[] r = new int[rows];
        for (int j = 0; j < rows; j++) {
            int y = STOP + j;
            if (y >= TIP && y <= EAVE) {
                r[j] = TIP_HALF + Math.round((EAVE_HALF - TIP_HALF) * (y - TIP) / (float) (EAVE - TIP));
            } else {
                int x = SX - 48;
                while (x < SX && red(x, y) < 0) {
                    x++;
                }
                r[j] = SX - x;
            }
        }
        float was = mesh.shade;
        for (int j0 = 0, j1; j0 < rows; j0 = j1) {
            for (j1 = j0 + 1; j1 < rows && r[j1] == r[j0]; j1++) {
            }
            int n = r[j0], h = j1 - j0, y = STOP + j0;
            if (n <= 0) {
                continue;
            }
            double top = base + (SEND - y) * PX, half = n * PX;
            mesh.shade = 1;
            mesh.south(face(y, h, n, true, false), cx - half, cz + half, top);
            mesh.west(face(y, h, n, true, true), cx - half, cz - half, top);
            mesh.shade = 0.8F;
            mesh.east(face(y, h, n, false, false), cx + half, cz + half, top);
            mesh.shade = 0.7F;
            mesh.north(face(y, h, n, false, true), cx + half, cz - half, top);
        }
        // What each step leaves bare: its top where the one over it is narrower, its underside where the one under is.
        mesh.shade = 1;
        for (int j = 0; j < rows; j++) {
            int over = j == 0 ? 0 : r[j - 1], under = j == rows - 1 ? 0 : r[j + 1];
            if (r[j] > over) {
                mesh.floor(ring(STOP + j, r[j], over), cx - r[j] * PX, cz - r[j] * PX, base + (SEND - STOP - j) * PX);
            }
            if (j < rows - 1 && r[j] > under) {
                // Facing down: laid from its south edge northward.
                mesh.surf(ring(STOP + j, r[j], under), Mesh.v(cx - r[j] * PX, base + (SEND - STOP - j - 1) * PX, cz + r[j] * PX),
                        Mesh.v(PX, 0, 0), Mesh.v(0, 0, -PX));
            }
        }
        mesh.shade = was;
    }

    /** A row's colour on a face: the drawing's middle column. */
    private int slate(int y) {
        return pic.get(SX, y) | 0xFF000000;
    }

    /** A row's lit edge (the brightest of the drawing's left half of its spire), or its shaded one (the right's). */
    private int edge(int y, boolean lit) {
        int best = -1, c = slate(y);
        for (int x = lit ? SX - 34 : SX + 8; x < (lit ? SX - 2 : SX + 34); x++) {
            int v = red(x, y);
            if (v > 0x10 && (best < 0 || (lit ? v > best : v < best))) {
                best = v;
                c = pic.get(x, y) | 0xFF000000;
            }
        }
        return c;
    }

    /** A band of a face, 2n px wide: its left and right edges lit or shaded as said (lit: toward the west). */
    private Img face(int y, int h, int n, boolean leftLit, boolean rightLit) {
        Img img = new Img(2 * n, h);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < 2 * n; i++) {
                img.set(i, j, i < 2 && n > 2 ? edge(y + j, leftLit) : i >= 2 * n - 2 && n > 2 ? edge(y + j, rightLit) : slate(y + j));
            }
        }
        return img;
    }

    /** The square ring of a step, n px to a side, round a hole m: in the row's colours, its corners as the edges. */
    private Img ring(int y, int n, int m) {
        Img img = new Img(2 * n, 2 * n);
        for (int j = 0; j < 2 * n; j++) {
            for (int i = 0; i < 2 * n; i++) {
                int ax = i < n ? n - i : i - n + 1, az = j < n ? n - j : j - n + 1;
                if (ax > m || az > m) {
                    img.set(i, j, ax > n - 2 && az > n - 2 ? edge(y, i < n) : slate(y));
                }
            }
        }
        return img;
    }

    /**
     * A picture as a solid of square slices, one over another: each band of its rows as wide as the picture is there and
     * as deep (times `deep`), with that band of the picture on its four sides. Its feet's middle at (cx, y0, cz).
     */
    static void lathe(Mesh mesh, Img picture, double cx, double y0, double cz, int band, double deep) {
        lathe(mesh, picture, cx, y0, cz, band, deep, false);
    }

    /**
     * The same; `faced`: a figure with a face (a statue): the picture on its south side only, its other three sides each
     * row's own stone between that row's two ends, with nothing of what is drawn on it (or it would have four faces).
     */
    static void lathe(Mesh mesh, Img picture, double cx, double y0, double cz, int band, double deep, boolean faced) {
        Img img = picture.hard().loose();
        float was = mesh.shade;
        for (int r1 = img.h, next = 0; r1 > 0; r1 = next) {
            int r0 = Math.max(0, r1 - band), a = img.w, b = -1;
            // (A figure's last rows, too few for a slice of their own: with the slice under them.)
            if (faced && r0 * 2 <= band) {
                r0 = 0;
            }
            next = r0;
            for (int j = r0; j < r1; j++) {
                for (int i = 0; i < img.w; i++) {
                    if (img.opaque(i, j)) {
                        a = Math.min(a, i);
                        b = Math.max(b, i);
                    }
                }
            }
            if (b < 0) {
                continue;
            }
            int wide = b - a + 1;
            Img side = img.sub(a, r0, wide, r1 - r0);
            int[][] stone = faced ? stone(side) : null;
            // (Whole: each row's ends go on to the slice's sides.)
            for (int j = 0; j < side.h; j++) {
                int first = -1, last = -1;
                for (int i = 0; i < wide; i++) {
                    if (side.opaque(i, j)) {
                        first = first < 0 ? i : first;
                        last = i;
                    }
                }
                for (int i = 0; i < wide; i++) {
                    if (first < 0) {
                        side.set(i, j, j > 0 ? side.get(i, j - 1) : 0);
                    } else if (i < first) {
                        side.set(i, j, side.get(first, j));
                    } else if (i > last) {
                        side.set(i, j, side.get(last, j));
                    }
                }
            }
            for (int j = side.h - 2; j >= 0; j--) {
                for (int i = 0; i < wide; i++) {
                    if (!side.opaque(i, j)) {
                        side.set(i, j, side.get(i, j + 1));
                    }
                }
            }
            double x0 = cx + (a - img.w / 2.0) * PX, x1 = x0 + wide * PX, half = wide * PX * deep / 2;
            double top = y0 + (img.h - r0) * PX;
            int deepPx = Math.max(1, (int) Math.round(wide * deep));
            Img flank = deep == 1 ? side : Mesh.fit(side.sub((wide - Math.min(wide, deepPx)) / 2, 0, Math.min(wide, deepPx), side.h), deepPx, side.h);
            Img back = side;
            if (faced) {
                flank = plain(stone, deepPx);
                back = plain(stone, wide);
            }
            mesh.shade = was;
            mesh.south(side, x0, cz + half, top);
            mesh.west(flank, x0, cz - half, top);
            mesh.shade = was * 0.8F;
            mesh.east(flank, x1, cz + half, top);
            mesh.shade = was * 0.7F;
            mesh.north(back, x1, cz - half, top);
            mesh.shade = was;
            mesh.floor(faced ? lid(stone, wide, deepPx) : side.sub(0, 0, wide, 1).tile(wide, deepPx), x0, cz - half, top);
        }
        mesh.shade = was;
    }

    /**
     * A band of a figure's picture, row by row: {its west end's colour, the colour most of the row between its ends has
     * (the lighter, of two as often), its east end's}; a row with nothing drawn, as the one under it (over it, the last).
     */
    static int[][] stone(Img side) {
        int[][] rows = new int[side.h][];
        for (int j = side.h - 1; j >= 0; j--) {
            int first = -1, last = -1;
            for (int i = 0; i < side.w; i++) {
                if (side.opaque(i, j)) {
                    first = first < 0 ? i : first;
                    last = i;
                }
            }
            if (first < 0) {
                continue;
            }
            int best = side.get(first, j), most = 0;
            for (int i = first + 1; i < last; i++) {
                int c = side.get(i, j), n = 0;
                if (!side.opaque(i, j)) {
                    continue;
                }
                for (int k = first + 1; k < last; k++) {
                    n += side.get(k, j) == c ? 1 : 0;
                }
                if (n > most || n == most && (c & 255) > (best & 255)) {
                    most = n;
                    best = c;
                }
            }
            rows[j] = new int[]{side.get(first, j), best, side.get(last, j)};
        }
        for (int j = side.h - 2; j >= 0; j--) {
            rows[j] = rows[j] == null ? rows[j + 1] : rows[j];
        }
        for (int j = 1; j < side.h; j++) {
            rows[j] = rows[j] == null ? rows[j - 1] : rows[j];
        }
        return rows;
    }

    /** Those rows as a side `wide` px across. */
    static Img plain(int[][] stone, int wide) {
        Img out = new Img(wide, stone.length);
        for (int j = 0; j < stone.length; j++) {
            for (int i = 0; i < wide; i++) {
                out.set(i, j, stone[j] == null ? 0 : i == 0 ? stone[j][0] : i == wide - 1 ? stone[j][2] : stone[j][1]);
            }
        }
        return out;
    }

    /** Such a band's top: the stone of its first row that has any, its ends' colour all round it. */
    static Img lid(int[][] stone, int wide, int deep) {
        int rim = stone[0] == null ? 0 : stone[0][0], in = rim;
        for (int[] row : stone) {
            if (row != null && row[1] != row[0]) {
                in = row[1];
                break;
            }
        }
        Img out = new Img(wide, deep);
        for (int j = 0; j < deep; j++) {
            for (int i = 0; i < wide; i++) {
                out.set(i, j, i == 0 || j == 0 || i == wide - 1 || j == deep - 1 ? rim : in);
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- at its feet

    /** The stoop before its door (as deep as the tile OMORI stands on) and its four steps, as drawn. */
    private void stoop() {
        double x0 = 605 * PX, x1 = 675 * PX;
        mesh.shade = 1;
        Img slab = new Img(70, 32);
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 70; i++) {
                slab.set(i, j, pic.get(605 + i, j < 21 ? 431 : 431 + j - 20));
            }
        }
        markAll(605, 431, 675, 443);
        mesh.floor(slab, x0, ZP, ground + 1);
        for (int k = 0; k < 4; k++) {
            mesh.south(pic.sub(605, 443 + 8 * k, 70, 4), x0, ZP + 2 + 0.25 * k, ground + 1 - 0.25 * k);
            if (k < 3) {
                mesh.floor(pic.sub(605, 447 + 8 * k, 70, 4), x0, ZP + 2 + 0.25 * k, ground + 0.75 - 0.25 * k);
            }
        }
        // (Its two sides: never drawn; the risers' dark.)
        for (int side = 0; side < 2; side++) {
            double x = side == 0 ? x0 : x1;
            mesh.shade = 0.82F;
            Img dark = band(32, 0x2C).tile(32, 16);
            if (side == 0) {
                mesh.west(dark, x, ZP, ground + 1);
            } else {
                mesh.east(dark, x, ZP + 2, ground + 1);
            }
            for (int k = 0; k < 3; k++) {
                Img step = band(4, 0x2C).tile(4, 12 - 4 * k);
                if (side == 0) {
                    mesh.west(step, x, ZP + 2 + 0.25 * k, ground + 0.75 - 0.25 * k);
                } else {
                    mesh.east(step, x, ZP + 2.25 + 0.25 * k, ground + 0.75 - 0.25 * k);
                }
            }
        }
        mesh.shade = 1;
    }

    /** The two beds of bushes before its front wall, either side of the porch: their earth, their three bushes each. */
    private void beds() {
        // The west bed's earth as drawn at its free end; the rest of it (under the bushes, behind the wall) the same earth.
        int bx0 = 506, bx1 = 601, by0 = 389, by1 = 438;
        Img earth = new Img(bx1 - bx0, by1 - by0);
        for (int j = 0; j < earth.h; j++) {
            for (int i = 0; i < earth.w; i++) {
                int c = pic.get(bx0 + i, by0 + j);
                boolean own = i < 15;
                // (Its rim along its back and its front: as at its free end; its middle: plain earth.)
                earth.set(i, j, own ? c : j == 0 || j >= earth.h - 2 ? 0xFF0F0F0F : 0xFF313131);
            }
        }
        // (The specks drawn on its earth, where they show.)
        for (int j = 2; j < earth.h - 3; j++) {
            for (int i = 15; i < earth.w - 1; i++) {
                int r = red(bx0 + i, by0 + j);
                if (j > 40 && r == 0x0F) {
                    earth.set(i, j, 0xFF000000 | r * 0x010101);
                }
            }
        }
        mark(earth, bx0, by0);
        markAll(bx0, by0, bx1, by1);
        markAll(1279 - bx1 + 1, by0, 1279 - bx0 + 1, by1);
        mesh.shade = 1;
        double high = ground + 1.0 / 16;
        mesh.box(bx0 * PX, ground, ZM, bx1 * PX, high, ZP, earth, band(32, 0x0F), null, band(32, 0x0F), null);
        mesh.box(679 * PX, ground, ZM, 774 * PX, high, ZP, earth.flipX(), band(32, 0x0F), null, null, band(32, 0x0F));
        // Its bushes: three a bed, round as drawn, in square slices.
        int[][] spans = {{514, 541}, {540, 567}, {566, 594}};
        for (int[] span : spans) {
            Img bush = new Img(span[1] - span[0], 24);
            for (int j = 0; j < bush.h; j++) {
                for (int i = 0; i < bush.w; i++) {
                    int r = red(span[0] + i, 406 + j);
                    if (r == 0x00 || r == 0x09 || r == 0x13 || r == 0x23) {
                        bush.set(i, j, pic.get(span[0] + i, 406 + j));
                    }
                }
            }
            int[] box = bush.bounds();
            Img cut = bush.sub(box[0], box[1], box[2], box[3]);
            double cx = (span[0] + box[0] + box[2] / 2.0) * PX;
            lathe(mesh, cut, cx, high, ZM + 1.6, 4, 1);
            lathe(mesh, cut.flipX(), 1280 * PX - cx, high, ZM + 1.6, 4, 1);
        }
    }

    /** What is solid of it beyond the tiles OMORI cannot walk on: its stoop and its steps. */
    private void solids() {
        double x0 = 605 * PX, x1 = 675 * PX;
        mesh.solid(x0, ground, ZP, x1, ground + 1, ZP + 2);
        for (int k = 0; k < 3; k++) {
            mesh.solid(x0, ground, ZP + 2 + 0.25 * k, x1, ground + 0.75 - 0.25 * k, ZP + 2.25 + 0.25 * k);
        }
    }
}
