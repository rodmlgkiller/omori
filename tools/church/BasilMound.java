import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The mound before the OLD SHOE in the Vast Forest (OMORI's map 96, "Path to Basil I", tiles 8..13 x 63..67) in 3D,
 * from its own tiles: the user's "en la seccion llamada basil ajustar el diseño de la cueva para que parezca una
 * interpretacion 3d adecuada a la de esta imagen" (2026-12-12, with OMORI's picture of the clearing); then, on seeing
 * it in the game as a flat lilac box, "estamos construyendo las partes del terreno con unas formas cubicas con
 * texturas adaptadas a ellas, las puedes ver a los lados como referencia [...] puedes usar cubos mas pequeños con
 * tamaños variados para crear la estructura" (the same day); then, on the hill's first views, "has usado texturas de
 * bordes de la piedra que no debes usar ya que estas no encajan con la vista 3d, usa las que tienen el resto de
 * bloques de tierra del vast forest" (2026-12-13).
 *
 * How OMORI's flat picture is read: a terrace of TerrainTiles' grass (its lilac face one tile tall: two blocks),
 * shaped as a U round a way in two tiles wide; the pink steps (DW_VastForest 82/84 over 114/116, drawn two rows tall
 * as a one-tile rise is in OMORI's view) climb from the clearing's pink path up to the terrace's height in the row of
 * the face; up there, between the trunks of the two trees that stand on the terrace's arms, OMORI draws only dark
 * (DW_VastForest 78/79): the way in under the trees' tops, which the mod keeps as the first tile north of the steps,
 * where OMORI's own transfer to the OLD SHOE is.
 *
 * The mound itself is made of the blocks the mod makes the forest's own raised ground of, as the user asked: a hill
 * of blocks of varied sizes (HILL: each block column's height, in halves) rising from the terrace's two blocks at its
 * front and sides to six and a half behind the way in; every face the mod's cliff picture (textures/headspace/cliff.png,
 * what the forest's ledges show: a face two blocks tall is the whole of it, its grass lip over its lilac down to its
 * dark foot; a taller one has the lip once, the lilac going on, the foot at the bottom; a lower one the lilac and the
 * foot, as the mod's stairs' sides), every top the map's own plain grass tile. Nothing of OMORI's drawing of the
 * terrace's edges is on the model (its rim quarters lying on a top, its face tile on the front: a flat drawing's edges,
 * the user's "texturas de bordes de la piedra [...] no encajan con la vista 3d"); its steps and its dark are OMORI's.
 * The trees are left to the mod as things (they turn to whoever looks), standing up the hill where their feet are
 * ("raised" in headspace/96.json, by tile). The rest of the map stays the tile engine's: the model covers these tiles
 * only ("builtArea").
 */
final class BasilMound {
    static final String L1 = "GROUND - I", L2 = "GROUND - II", L3 = "GROUND - III", L4 = "GROUND - IV", L5 = "GROUND - V", L6 = "ABOVE ALL - I";
    // (The way in's west edge: "en la entrada desde dentro hay un arbol sobrepuesto en la pared", the user, 2026-12-13,
    // on the first hill: a flanking tree's picture, turned to whoever looks, reached into the room through its thin
    // wall. Now the hill's own blocks stand between the trees and the room.)
    /** The tiles the model covers. */
    static final int X0 = 8, X1 = 13, Y0 = 60, Y1 = 67;
    /** OMORI's terrace's first row: the rows before it (Y0..) are the hill's back slope, down to the clearing's ground. */
    static final int TERRACE_Y0 = 63;
    /** The way in: its columns, the row of its steps, the rows of the dark under the trees (the first is OMORI's transfer). */
    static final int WX0 = 10, WX1 = 11, STEPS = 67, IN0 = 65, IN1 = 66;
    /** The terrace's height (blocks), how high the way in is under its roof, how thick the roof is: the hill's slab over it. */
    static final double TOP = 2, ROOM = 2, ROOF = 1, ROOM_TOP = TOP + ROOM, ROOF_TOP = ROOM_TOP + ROOF;
    /** OMORI's dark between the trunks (DW_VastForest 78). */
    static final int DARK = 0xFF213B8A;
    /** The steps' own pink (DW_VastForest 114), under the scalloped top of their drawing. */
    static final int STEP_PINK = 0xFFFBCBFD;
    /** The roof over the way in's room, row by row from the back (z 130) to the mouth (z 133): stepping down to the opening. */
    static final double[] ROOF_TOPS = {6.5, 6, 5.5, 5};
    /** The hill's columns, half a block square: x from BX0, z from BZ0 (half blocks), COLS by ROWS. */
    static final int BX0 = 4 * X0, BZ0 = 4 * Y0, COLS = 4 * (X1 - X0 + 1), ROWS = 4 * (Y1 - Y0 + 1);
    /** In HILL: a column of the way in's room (its roof's top at ROOF_TOPS), a column of the steps. */
    static final double R = -1, S = -2;
    /** The hill's foot: an oval as wide and as long as the tiles it stands on (blocks: its middle, its half axes). */
    static final double MID_X = X0 + X1 + 1, MID_Z = Y0 + Y1 + 1, HALF_X = X1 - X0 + 1, HALF_Z = Y1 - Y0 + 1;
    /** Its lowest edge (nobody jumps up onto it) and its crest. */
    static final double EDGE = 1.5, CREST = 6.5;
    /**
     * The hill: each column's height in blocks. A dome of small steps on an oval foot: the user's "la estructura exterior
     * de la cueva es demasiado cuadrada podrias redondearla mas quitando" (2026-12-22), on a hill of whole blocks on a
     * rectangle, sheer at its sides. Before that the user had asked for it stepped ("escalonada y desescalonada no ser tan
     * cubica y con cortes tan bruscos de altura") and covered at the sides of its way in ("debe estar la entrada cubierta
     * por los lados como una cueva real", both 2026-12-13): beside the room it stands at least as high as the room's roof,
     * beside the steps half a block and more over them, falling away outwards from there.
     */
    static final double[][] HILL = dome();

    private static double[][] dome() {
        double[][] out = new double[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                double x = (BX0 + c + 0.5) / 2, z = (BZ0 + r + 0.5) / 2;
                boolean way = x > 2 * WX0 && x < 2 * (WX1 + 1);
                if (way && z > 2 * IN0) {
                    out[r][c] = z > 2 * STEPS ? S : R;
                    continue;
                }
                double dx = (x - MID_X) / HALF_X, dz = (z - MID_Z) / HALF_Z, d = 1 - Math.pow(Math.abs(dx), 2.4) - Math.pow(Math.abs(dz), 2.4);
                double y = d <= 0 ? 0 : EDGE + (CREST - EDGE) * Math.min(1, 1.12 * Math.pow(d, 0.7));
                if (z > 2 * IN0) {
                    // (How many columns out from the way in's side: the first two hold it up.)
                    int out2 = (int) Math.floor(2 * (x < MID_X ? 2 * WX0 - x : x - 2 * (WX1 + 1)));
                    double by = z > 2 * STEPS ? 3 - Math.floor(2 * (z - 2 * STEPS)) / 2 : roofTop(BZ0 + r);
                    y = Math.max(y, out2 < 2 ? by - 0.5 * out2 : by - 0.5 - (out2 - 1));
                    if (y < EDGE && d <= 0) {
                        y = 0;
                    }
                }
                out[r][c] = Math.round(2 * y) / 2.0;
            }
        }
        return out;
    }

    /** How deep the way in's lit mouth is (blocks): the dark begins that far inside the hill. */
    static final double MOUTH = 1;

    static double roofTop(int bz) {
        return ROOF_TOPS[Math.max(0, Math.min(ROOF_TOPS.length - 1, Math.floorDiv(bz, 2) - 2 * IN0))];
    }

    final Tmap m;
    final int w, h;
    final Mesh mesh;
    /** The map's own picture of its ground (its grass, the terrace, the steps, the path): layers I to III. */
    final Img ground;
    /** Where the model's picture is not OMORI's on purpose (map pixels): the whole terrace (the hill's tops and faces), the steps cut into risers and treads, the dark. */
    final boolean[] altered;
    /** OMORI's own: the dark. The mod's own: its cliff picture, the map's grass tile. */
    final Img dark, cliff, grass;
    final List<String> notes = new ArrayList<>();

    /**
     * @param assets the mod's assets/omori: its cliff picture (textures/headspace/cliff.png, the faces of the forest's raised
     *               ground) and the map's own grass tile (headspace/96.json "grass" in textures/headspace/96.png).
     */
    BasilMound(Tmap map, Path assets) throws IOException {
        m = map;
        w = m.w;
        h = m.h;
        mesh = new Mesh(w, h);
        ground = m.layer(L1, L2, L3);
        altered = new boolean[w * 32 * h * 32];
        dark = Img.flat(32, 32, DARK);
        cliff = Img.read(assets.resolve("textures/headspace/cliff.png"));
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/96.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray g = json.getAsJsonArray("grass");
        grass = Img.read(assets.resolve("textures/headspace/96.png")).sub(g.get(0).getAsInt() * 32, g.get(1).getAsInt() * 32, 32, 32).loose();
    }

    static boolean terrace(int x, int y) {
        if (x < X0 || x > X1 || y < Y0 || y > Y1) {
            return false;
        }
        return x < WX0 || x > WX1 || y < IN0;
    }

    /** HILL's entry for the block column (bx, bz), or 0 off the hill (the clearing's ground). */
    static double hill(int bx, int bz) {
        int c = bx - BX0, r = bz - BZ0;
        return c < 0 || r < 0 || c >= COLS || r >= ROWS ? 0 : HILL[r][c];
    }

    /** How high the hill's top is over the block column (bx, bz): the room's roof over the way in; 0 at the steps and off the hill. */
    static double top(int bx, int bz) {
        double v = hill(bx, bz);
        return v == R ? roofTop(bz) : v == S ? 0 : v;
    }

    /** The height of the ground a thing standing on the block column (bx, bz) has under its feet (the room's floor in the way in). */
    static double standing(int bx, int bz) {
        double v = hill(bx, bz);
        return v == R || v == S ? TOP : v;
    }

    /** The model: the hill, its faces, the steps, the way in. With figures, what the mod draws itself (the trees) and the ground round it, to look at. */
    void build(boolean figures) throws IOException {
        hill();
        steps();
        wayIn();
        path();
        if (figures) {
            around();
        }
    }

    /**
     * The path before the mound. OMORI's drawing of it (its "GROUND - II") stops straight at the row south of the model,
     * the mound's front covering what is beyond; this hill's front being round, that left it cut short on the grass at
     * either side of the steps. Its own row goes on north, again and again, till it is under the hill (the user,
     * 2026-12-26: "loopearlos hasta que se meta debajo del modelo de la cueva").
     */
    private void path() {
        Img drawn = m.layer(L2).sub(X0 * 32, (Y1 + 1) * 32, (X1 - X0 + 1) * 32, 32);
        double foot = 2 * (Y1 + 1);
        for (int c = 0; c < COLS; c++) {
            int bx = BX0 + c, tx = Math.floorDiv(bx, 4);
            if (tx >= WX0 && tx <= WX1) {
                continue;
            }
            int bz = BZ0 + ROWS - 1;
            while (bz >= BZ0 && hill(bx, bz) <= 0) {
                bz--;
            }
            double z = (bz + 1) / 2.0 - 0.5;
            int n = Mesh.px(foot - z);
            Img strip = drawn.sub(c * 8, 0, 8, 32).tile(8, n + 32).sub(0, Math.floorMod(-n, 32), 8, n).loose();
            if (!strip.blank()) {
                mesh.floor(strip, bx / 2.0, z, 1 / 256.0);
            }
        }
    }

    private void alter(int x, int y) {
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 32; i++) {
                int k = (y * 32 + j) * w * 32 + x * 32 + i;
                if ((ground.p[k] >>> 24) >= 128) {
                    altered[k] = true;
                }
            }
        }
    }

    /**
     * The cliff picture's rows for a face n px tall, as the mod shows it on the forest's raised ground: a face two
     * blocks tall (32 px) the whole picture; a lower one its lower rows (the lilac and its dark foot, as the mod's
     * stairs' sides); a taller one its lip (the top rows, grass turning down into the lilac) once, its lilac repeated
     * as far as needed, its dark foot as the last row.
     */
    static int[] cliffRows(int n) {
        int[] rows = new int[n];
        if (n <= 32) {
            for (int k = 0; k < n; k++) {
                rows[k] = 32 - n + k;
            }
            return rows;
        }
        for (int k = 0; k < n - 1; k++) {
            rows[k] = k < 31 ? k : 16 + (k - 31) % 15;
        }
        rows[n - 1] = 31;
        return rows;
    }

    /** A cliff face w px across and h px tall, its lilac's streaks going on across faces (cut from the picture repeated, from px phase). */
    Img cliffFace(int phase, int wPx, int hPx) {
        return Outside.rows(cliff, cliffRows(hPx)).tile(wPx + 32, hPx).sub(Math.floorMod(phase, 32), 0, wPx, hPx);
    }

    /** The grass top w px by d px, from phase (px) across and down. */
    Img grassTop(int phaseX, int phaseZ, int wPx, int dPx) {
        return grass.tile(wPx + 32, dPx + 32).sub(Math.floorMod(phaseX, 32), Math.floorMod(phaseZ, 32), wPx, dPx);
    }

    /**
     * The hill: each block column's top at its height, the faces where it stands over a lower neighbour (the clearing's
     * ground, the steps, the way in's opening), merged along runs of the same heights so that a step is one quad.
     */
    private void hill() {
        // The tops: the map's own plain grass tile over every column (as the mod tops the forest's raised ground; nothing
        // of OMORI's rim and corner tiles, a flat drawing's edges), in rectangles of one height, each solid up to its top.
        // The room's columns: their roof's slab only (the room is open under it), never in a rectangle with the hill's.
        for (int x = X0; x <= X1; x++) {
            for (int y = Y0; y <= Y1; y++) {
                if (terrace(x, y)) {
                    alter(x, y);
                }
            }
        }
        boolean[] done = new boolean[COLS * ROWS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                if (done[r * COLS + c] || hill(BX0 + c, BZ0 + r) == S) {
                    continue;
                }
                double t = top(BX0 + c, BZ0 + r);
                boolean room = hill(BX0 + c, BZ0 + r) == R;
                int c1 = c;
                while (c1 + 1 < COLS && !done[r * COLS + c1 + 1] && alike(BX0 + c1 + 1, BZ0 + r, t, room)) {
                    c1++;
                }
                int r1 = r;
                outer:
                while (r1 + 1 < ROWS) {
                    for (int k = c; k <= c1; k++) {
                        if (done[(r1 + 1) * COLS + k] || !alike(BX0 + k, BZ0 + r1 + 1, t, room)) {
                            break outer;
                        }
                    }
                    r1++;
                }
                for (int rr = r; rr <= r1; rr++) {
                    for (int k = c; k <= c1; k++) {
                        done[rr * COLS + k] = true;
                    }
                }
                int wPx = (c1 - c + 1) * 8, dPx = (r1 - r + 1) * 8;
                double bx = (BX0 + c) / 2.0, bz = (BZ0 + r) / 2.0, bx1 = (BX0 + c1 + 1) / 2.0, bz1 = (BZ0 + r1 + 1) / 2.0;
                mesh.floor(grassTop((BX0 + c) * 8, (BZ0 + r) * 8, wPx, dPx), bx, bz, t);
                if (room) {
                    mesh.solid(bx, ROOM_TOP, bz, bx1, t, bz1);
                } else if (t > 0) {
                    mesh.solid(bx, 0, bz, bx1, t, bz1);
                }
            }
        }
        // The faces along the lines between columns (x = bx, between bx - 1 and bx), north to south, and along the lines
        // between rows (z = bz), west to east: wherever one side stands higher, its face down to the other, merged along
        // runs of the same two heights. The way in's columns show only their roof's slab towards the steps.
        for (int bx = BX0; bx <= BX0 + COLS; bx++) {
            for (int bz = BZ0; bz < BZ0 + ROWS; ) {
                double[] f = faceBetween(bx - 1, bz, bx, bz);
                int end = bz;
                while (end + 1 < BZ0 + ROWS && same(f, faceBetween(bx - 1, end + 1, bx, end + 1))) {
                    end++;
                }
                if (f != null) {
                    int len = end - bz + 1, hPx = Mesh.px(f[1] - f[0]), wPx = 8 * len;
                    Img pic = cliffFace(bz * 8, wPx, hPx);
                    mesh.shade = 0.82F;
                    if (f[2] > 0) {
                        // (The west column is the higher: its east face, seen from the east.)
                        mesh.east(pic, bx / 2.0, (bz + len) / 2.0, f[1]);
                    } else {
                        mesh.west(pic, bx / 2.0, bz / 2.0, f[1]);
                    }
                    mesh.shade = 1;
                }
                bz = end + 1;
            }
        }
        for (int bz = BZ0; bz <= BZ0 + ROWS; bz++) {
            for (int bx = BX0; bx < BX0 + COLS; ) {
                double[] f = faceBetween(bx, bz - 1, bx, bz);
                int end = bx;
                while (end + 1 < BX0 + COLS && same(f, faceBetween(end + 1, bz - 1, end + 1, bz))) {
                    end++;
                }
                if (f != null) {
                    int len = end - bx + 1, hPx = Mesh.px(f[1] - f[0]), wPx = 8 * len;
                    Img pic = cliffFace(bx * 8, wPx, hPx);
                    if (f[2] > 0) {
                        // (The north column is the higher: its south face.)
                        mesh.south(pic, bx / 2.0, bz / 2.0, f[1]);
                    } else {
                        mesh.shade = 0.7F;
                        mesh.north(pic, (bx + len) / 2.0, bz / 2.0, f[1]);
                    }
                    mesh.shade = 1;
                }
                bx = end + 1;
            }
        }
    }

    /** Whether column (bx, bz) goes in a rectangle of top t: that height, of the room or not as the rectangle is, not the steps'. */
    static boolean alike(int bx, int bz, double t, boolean room) {
        double v = hill(bx, bz);
        return v != S && top(bx, bz) == t && (v == R) == room;
    }

    /**
     * The face between two block columns, the first west or north of the second: {its bottom, its top, +1 if the first
     * stands higher (its face, looking the second's way) or -1}, or null if neither does. The steps' columns count as
     * the ground beside them (their neighbours' cheeks go down to it; the risers stand in front). The room's columns
     * show their roof's slab only (from the room's ceiling up) on the side of the opening (south, over the steps):
     * elsewhere their faces are the hill's, from the neighbour's top up (the way in's walls are the hill's sides).
     */
    static double[] faceBetween(int ax, int az, int bx, int bz) {
        double a = top(ax, az), b = top(bx, bz);
        if (a == b) {
            return null;
        }
        boolean aHigher = a > b;
        int hx = aHigher ? ax : bx, hz = aHigher ? az : bz;
        double lo = Math.min(a, b), hi = Math.max(a, b);
        if (hill(hx, hz) == R && hill(aHigher ? bx : ax, aHigher ? bz : az) == S) {
            // (Its room is open from TOP to ROOM_TOP towards the steps: only the slab over it shows there.)
            lo = Math.max(lo, ROOM_TOP);
            if (lo >= hi) {
                return null;
            }
        }
        return new double[]{lo, hi, aHigher ? 1 : -1};
    }

    static boolean same(double[] f, double[] g) {
        return f == null ? g == null : g != null && f[0] == g[0] && f[1] == g[1] && f[2] == g[2];
    }

    /**
     * The steps: four of half a block, as the mod walks them (HsStepBlock), up the row where the face is drawn. OMORI
     * draws them 32 px tall over two rows (the scalloped top of 82/84, the striped pink of 114/116): a band of 8 px a
     * step, its upper rows the tread, its lower ones the riser, each made 8 px by repeating rows (never stretched).
     */
    private void steps() {
        Img drawn = ground.sub(WX0 * 32, (STEPS - 1) * 32, 64, 64);
        // (Their own tiles' extent: under them lies the path.)
        Img own = m.layer(L3).sub(WX0 * 32, (STEPS - 1) * 32, 64, 64);
        int top = 0;
        while (top < 64 && rowBlank(own, top)) {
            top++;
        }
        int bottom = 63;
        while (bottom > top && rowBlank(own, bottom)) {
            bottom--;
        }
        int tall = bottom - top + 1;
        notes.add("the steps are drawn " + tall + " px tall (rows " + top + ".." + bottom + " of their two tiles)");
        double x = 2 * WX0, zFoot = 2 * (STEPS + 1);
        for (int i = 0; i < 4; i++) {
            // Band i from the bottom (8 px each; a shorter drawing's last band is what is left of it).
            int b1 = bottom + 1 - 8 * i, b0 = Math.max(top, b1 - 8);
            Img band = drawn.sub(0, b0, 64, b1 - b0).loose().onto(STEP_PINK);
            int n = band.h;
            Img tread = Outside.rows(band, spread(n, 0, 4)), riser = Outside.rows(band, spread(n, 4, 8));
            double zf = zFoot - 0.5 * i, zb = zf - 0.5, y1 = 0.5 * (i + 1);
            mesh.south(riser, x, zf, y1);
            mesh.floor(tread, x, zb, y1);
        }
        alter(WX0, STEPS - 1);
        alter(WX1, STEPS - 1);
        alter(WX0, STEPS);
        alter(WX1, STEPS);
    }

    /** Eight row numbers of a band n rows tall: its rows from (n * from / 8) to (n * to / 8), each repeated to make eight. */
    private static int[] spread(int n, int from, int to) {
        int[] rows = new int[8];
        for (int k = 0; k < 8; k++) {
            rows[k] = Math.min(n - 1, n * from / 8 + (n * (to - from) / 8) * k / 8);
        }
        return rows;
    }

    private static boolean rowBlank(Img img, int y) {
        for (int x = 0; x < img.w; x++) {
            if (img.opaque(x, y)) {
                return false;
            }
        }
        return true;
    }

    /**
     * The way in: two tiles wide and two deep at the terrace's height, dark as OMORI draws it (its floor, its two
     * walls, its back, its ceiling two blocks up, flush with the slab's face over the opening), a hair inside the hill's
     * columns round it, whose faces are the hill's (hill); its walls solid, thin, in the hill's own blocks (nobody walks
     * from the way in onto the hill, nor past its back); its roof is the hill's slab (hill: solid from the ceiling up).
     */
    /**
     * The way in: a room ROOM tall over the terrace at the way's tiles, OMORI's dark on its floor, sides, back and
     * ceiling, but for its mouth (its first MOUTH block from the steps), which is lit: the hill's own lilac (the cliff
     * picture's plain rows) on its sides and over it and the terrace's grass under, so that the dark begins a little
     * inside the hill (the user's "la parte oscura de la entrada debe estar hundida un poco adentro de la cueva",
     * 2026-12-13).
     */
    private void wayIn() {
        // (Its walls right at the hill's faces beside the steps: a hair inside them, that hair was a slit at both sides of the
        // mouth, seen through; the user, 2026-12-22.)
        double in = 0;
        double x0 = 2 * WX0, x1 = 2 * (WX1 + 1), z0 = 2 * IN0, z1 = 2 * (IN1 + 1), zDark = z1 - MOUTH, y0 = TOP, y1 = ROOM_TOP;
        int wide = Mesh.px(x1 - x0), deep = Mesh.px(zDark - z0), tall = Mesh.px(y1 - y0), mouth = Mesh.px(MOUTH);
        mesh.floor(dark.tile(wide, deep), x0, z0, y0 + 0.001);
        mesh.east(dark.tile(deep, tall), x0 + in, zDark, y1);
        mesh.west(dark.tile(deep, tall), x1 - in, z0, y1);
        mesh.south(dark.tile(wide, tall), x0, z0 + in, y1);
        ceiling(dark.tile(wide, deep), x0, zDark, y1);
        mesh.floor(grassTop(Mesh.px(x0), Mesh.px(zDark), wide, mouth), x0, zDark, y0 + 0.001);
        mesh.shade = 0.82F;
        mesh.east(lilac(mouth, tall), x0 + in, z1, y1);
        mesh.west(lilac(mouth, tall), x1 - in, zDark, y1);
        mesh.shade = 0.7F;
        ceiling(lilac(wide, mouth), x0, z1, y1);
        mesh.shade = 1;
        for (int y = IN0; y <= IN1; y++) {
            for (int x = WX0; x <= WX1; x++) {
                alter(x, y);
            }
        }
        double thin = 0.1, zSteps = 2 * (STEPS + 1);
        mesh.wall(x0 - thin, y0, z0, x0, ROOF_TOP, zSteps);
        mesh.wall(x1, y0, z0, x1 + thin, ROOF_TOP, zSteps);
        mesh.wall(x0, y0, z0 - thin, x1, ROOF_TOP, z0);
    }

    /** The cliff picture's plain lilac rows (under its grass lip, over its dark foot), repeated to wPx x hPx. */
    Img lilac(int wPx, int hPx) {
        return cliff.sub(0, 16, 32, 15).tile(wPx, hPx);
    }

    /** A picture lying face down at height y (seen from under it): its top left at (x0, z1), its rows going north. */
    private void ceiling(Img img, double x0, double z1, double y) {
        mesh.surf(img, Mesh.v(x0, y, z1), Mesh.v(Mesh.PX, 0, 0), Mesh.v(0, 0, -Mesh.PX));
    }

    /** To look at: the clearing's ground round the mound as the engine draws it, and the mod's trees standing where its data has them. */
    private void around() {
        int ry0 = Math.max(0, Y0 - 5), ry1 = Math.min(h - 1, Y1 + 5);
        Img all = m.layer(L1, L2, L3);
        for (int y = ry0; y <= ry1; y++) {
            for (int x = 0; x < w; x++) {
                if (x >= X0 && x <= X1 && y >= Y0 && y <= Y1) {
                    continue;
                }
                mesh.floor(all.sub(x * 32, y * 32, 32, 32).loose(), 2 * x, 2 * y, 0);
            }
        }
    }

    /** The mod's data's things (headspace/96.json), each as {u, v, w, h, left, top, planeZ, trunk, style}. */
    static List<int[]> things(JsonObject json) {
        List<int[]> out = new ArrayList<>();
        for (JsonElement e : json.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            int[] v = new int[9];
            for (int k = 0; k < 9; k++) {
                v[k] = t.get(k).getAsInt();
            }
            out.add(v);
        }
        return out;
    }

    /**
     * The tree OMORI stands on the way in's west edge (its feet at 9,65, its trunk's middle on the line x = 20 where the
     * way in's west wall is): in OMORI's flat picture its trunk and the left of its crown lie over the dark; as the
     * mod's thing, a picture turned to whoever looks, standing there it would stand half inside the way in, its crown
     * and trunk seen in the dark. It is stood a tile west (MOVED_WEST px), on the terrace's west arm beside the way in,
     * where the two trees north and south of it stand (their trunks' middles on x = 18): from the front its crown still
     * reaches the opening's edge, as OMORI's does.
     */
    static final int MOVED_LEFT = 289, MOVED_PLANE = 2104, MOVED_WEST = 32;

    /** A thing's place in the mod's data as the model has it (the moved tree moved). */
    static int[] placed(int[] t) {
        if (t[4] == MOVED_LEFT && t[6] == MOVED_PLANE && t[8] == 0) {
            int[] m = t.clone();
            m[4] -= MOVED_WEST;
            return m;
        }
        return t;
    }

    /** The column (half blocks) a thing's feet are on (its feet's row planeZ, its middle). */
    static int[] feet(int[] t) {
        return new int[]{Math.floorDiv(t[4] + t[2] / 2, 8), Math.floorDiv(t[6], 8)};
    }

    /**
     * How much higher than the terrace each of the model's tiles stands, by what stands on it (sixteenths of a block, for
     * "raised" in headspace/96.json: the mod stands its things that much higher there): the hill's height under the
     * feet of the first tree on the tile; another thing on the same tile whose feet are on a column of another height
     * is noted (a tile has one value).
     */
    List<int[]> raised(JsonObject json) {
        List<int[]> out = new ArrayList<>();
        java.util.Map<Integer, int[]> byTile = new java.util.TreeMap<>();
        for (int[] t0 : things(json)) {
            int[] t = placed(t0);
            int[] f = feet(t);
            int tx = Math.floorDiv(f[0], 4), ty = Math.floorDiv(f[1], 4);
            if (tx < X0 || tx > X1 || ty < Y0 || ty > Y1 || hill(f[0], f[1]) == 0) {
                continue;
            }
            // (Over the tile's own level: the terrace's, or the clearing's ground under the back slope.)
            int up = (int) Math.round((standing(f[0], f[1]) - (terrace(tx, ty) ? 0 : TOP)) * 16);
            int[] had = byTile.get(ty * w + tx);
            String what = t[8] == 14 ? "a tuft or flower" : t[2] >= 60 ? "a tree" : "a thing " + t[2] + "x" + t[3];
            if (had == null) {
                byTile.put(ty * w + tx, new int[]{tx, ty, up});
                notes.add(String.format(Locale.ROOT, "%s stands at %d,%d (block %d,%d) %.1f blocks up: raised %d", what, tx, ty, f[0], f[1], standing(f[0], f[1]), up));
            } else if (had[2] != up) {
                notes.add(String.format(Locale.ROOT, "ANOTHER on %d,%d: %s at block %d,%d would be %d, the tile's is %d", tx, ty, what, f[0], f[1], up, had[2]));
            }
        }
        for (int[] r : byTile.values()) {
            if (r[2] != 0) {
                out.add(r);
            }
        }
        return out;
    }

    /** The trees and cones the mod's data has round the mound, stood in the model to look at (not in the mod's model: they are its things), up the hill where they stand on it. */
    void things(Path assets) throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/96.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Img sheet = Img.read(assets.resolve("textures/headspace/96_things.png"));
        int n = 0;
        for (int[] t0 : things(json)) {
            int[] t = placed(t0);
            int u = t[0], v = t[1], tw = t[2], th = t[3], left = t[4], top = t[5], planeZ = t[6], style = t[8];
            if (style != 0 || planeZ < (Y0 - 4) * 32 || planeZ > (Y1 + 5) * 32) {
                continue;
            }
            int[] f = feet(t);
            int tx = Math.floorDiv(f[0], 4), ty = Math.floorDiv(f[1], 4);
            double y = terrace(tx, ty) ? standing(f[0], f[1]) : 0;
            // (As the mod draws a thing: its feet's row planeZ, its picture's bottom 6 px below them.)
            mesh.stand(sheet.sub(u, v, tw, th), (left + tw / 2.0) / 16, y - (top + th - planeZ) / 16.0, planeZ / 16.0);
            n++;
        }
        notes.add(n + " trees stood to look at");
    }

    /** Views from where a player stands: before the steps, up them, from each side, from behind, from above, from the corners. */
    void views(Path file) throws IOException {
        double[][] eyes = {
                {22, 1.6, 146, 180, 5, 70}, {22, 1.6, 141, 180, 0, 70}, {22, 3.6, 135.5, 180, 10, 80}, {22, 3.6, 133, 180, 5, 90},
                {8, 1.6, 142, 230, 5, 70}, {36, 1.6, 142, 130, 5, 70}, {22, 1.6, 118, 0, 5, 70}, {22, 16, 134, 180, 70, 70},
                {13, 2.0, 139, 200, 0, 70}, {30, 2.0, 139, 160, 0, 70}, {22, 1.0, 137.5, 180, -10, 90}, {22, 1.6, 150, 180, 2, 50},
                {6, 6, 122, 225, 20, 70}, {40, 6, 122, 135, 20, 70}, {4, 1.6, 131, 270, 5, 70}, {40, 1.6, 131, 90, 5, 70},
        };
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (double[] v : eyes) {
            names.add(String.format(Locale.ROOT, "eye %.1f %.1f %.1f yaw %.0f pitch %.0f", v[0], v[1], v[2], v[3], v[4]));
            shots.add(View.look(mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], v[5], 640, 400));
        }
        View.sheet(file, 4, names, shots);
    }

    /** OMORI's picture of the model's tiles with what of it is on the model: green once, yellow more, red not at all, blue drawn otherwise on purpose; black: see-through. */
    void coverage(Path file) throws IOException {
        int pw = (X1 - X0 + 1) * 32, ph = (Y1 - Y0 + 1) * 32;
        Img o = new Img(pw * 3, ph * 3);
        int used = 0, missing = 0, redrawn = 0;
        for (int j = 0; j < ph; j++) {
            for (int i = 0; i < pw; i++) {
                int k = (Y0 * 32 + j) * w * 32 + X0 * 32 + i;
                int c = ground.p[k], colour;
                if ((c >>> 24) < 128) {
                    colour = 0xFF000000;
                } else {
                    int grey = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
                    int n = mesh.used[k];
                    if (altered[k] && n == 0) {
                        redrawn++;
                        colour = 0xFF000000 | grey / 3 << 16 | grey / 3 << 8 | Math.min(255, grey / 2 + 120);
                    } else if (n == 0) {
                        missing++;
                        colour = 0xFF000000 | Math.min(255, grey / 2 + 120) << 16 | grey / 3 << 8 | grey / 3;
                    } else {
                        used++;
                        colour = n == 1 ? 0xFF000000 | grey / 2 << 16 | Math.min(255, grey / 2 + 90) << 8 | grey / 2
                                : 0xFF000000 | Math.min(255, grey / 2 + 110) << 16 | Math.min(255, grey / 2 + 110) << 8 | grey / 3;
                    }
                }
                for (int b = 0; b < 3; b++) {
                    for (int a = 0; a < 3; a++) {
                        o.p[(j * 3 + b) * o.w + i * 3 + a] = colour;
                    }
                }
            }
        }
        System.out.println(used + " px of OMORI's picture of these tiles on the model where drawn; " + missing + " px not on it; " + redrawn
                + " px drawn otherwise on purpose (the terrace and the hill with the forest's own blocks' pictures, the user's; the steps as risers and treads; the dark of the way in)");
        o.write(file);
    }

    /**
     * The mod's data: headspace/96.json's cells, levels and kinds of the model's tiles (the terrace solid and two blocks up,
     * the steps 'r', the way in walked at the terrace's height), "builtArea", "raised" (the hill under the trees), the
     * moved tree, and the row south of them back at the ground; everything else as it is. Then the model (Mesh.write).
     */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/96.json");
        String text = Files.readString(file, StandardCharsets.UTF_8);
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        JsonArray cells = json.getAsJsonArray("cells"), levels = json.getAsJsonArray("levels"), kinds = json.getAsJsonArray("kinds");
        for (int y = Y0; y <= Y1 + 1; y++) {
            StringBuilder c = new StringBuilder(cells.get(y).getAsString()), l = new StringBuilder(levels.get(y).getAsString()), k = new StringBuilder(kinds.get(y).getAsString());
            for (int x = X0; x <= X1; x++) {
                if (y < TERRACE_Y0) {
                    // (The back slope, north of OMORI's terrace: not walked (shut, as the terrace), at the clearing's level.)
                    c.setCharAt(x, '#');
                    l.setCharAt(x, '0');
                    k.setCharAt(x, '.');
                } else if (y > Y1) {
                    l.setCharAt(x, '0');
                    k.setCharAt(x, '.');
                } else if (terrace(x, y)) {
                    // (At the clearing's level, as the user lowered some of them with the LEVEL WAND, 2026-12-22: the hill
                    // stands on it, what is walked into is the hill's own blocks.)
                    c.setCharAt(x, '#');
                    l.setCharAt(x, '0');
                    k.setCharAt(x, '.');
                } else {
                    c.setCharAt(x, '.');
                    l.setCharAt(x, '1');
                    k.setCharAt(x, y == STEPS ? 'r' : '.');
                }
            }
            cells.set(y, new JsonPrimitive(c.toString()));
            levels.set(y, new JsonPrimitive(l.toString()));
            kinds.set(y, new JsonPrimitive(k.toString()));
        }
        JsonArray area = new JsonArray();
        for (int v : new int[]{X0, Y0, X1, Y1}) {
            area.add(v);
        }
        json.add("builtArea", area);
        // (The moved tree: placed.)
        JsonArray things = new JsonArray();
        // (The tree cut in half by the cliff beside it, once the user had lowered the ground under it: "elimina el arbol de
        // [...] 4122.95 1.00 407.91 -89.72 30.70", 2026-12-22. Taken out of the list: BasilStages counts by it.)
        int moved = 0;
        for (int[] t0 : things(json)) {
            if (t0[2] == 61 && t0[4] == 385 && t0[5] == 1698) {
                continue;
            }
            int[] t = placed(t0);
            moved += t == t0 ? 0 : 1;
            JsonArray a = new JsonArray();
            for (int v : t) {
                a.add(v);
            }
            things.add(a);
        }
        json.add("things", things);
        notes.add(moved + " tree moved west out of the way in");
        // (The hill under the things on the model's tiles; any other map's tiles' values kept.)
        JsonArray raised = new JsonArray();
        if (json.has("raised")) {
            for (JsonElement e : json.getAsJsonArray("raised")) {
                JsonArray a = e.getAsJsonArray();
                int x = a.get(0).getAsInt(), y = a.get(1).getAsInt();
                if (x < X0 || x > X1 || y < Y0 || y > Y1) {
                    raised.add(a);
                }
            }
        }
        for (int[] r : raised(json)) {
            JsonArray a = new JsonArray();
            a.add(r[0]);
            a.add(r[1]);
            a.add(r[2]);
            raised.add(a);
        }
        json.remove("raised");
        if (!raised.isEmpty()) {
            json.add("raised", raised);
        }
        for (JsonElement e : json.getAsJsonArray("edges")) {
            JsonArray a = e.getAsJsonArray();
            int x = a.get(0).getAsInt(), y = a.get(1).getAsInt();
            if (x >= X0 && x <= X1 && y >= Y0 && y <= Y1 + 1) {
                notes.add("an edge kept inside the model's tiles: " + a);
            }
        }
        Files.writeString(file, new com.google.gson.Gson().toJson(json), StandardCharsets.UTF_8);
        for (int y = Y0; y <= Y1 + 1; y++) {
            System.out.println(y + " " + cells.get(y).getAsString().substring(X0, X1 + 1) + " " + levels.get(y).getAsString().substring(X0, X1 + 1) + " " + kinds.get(y).getAsString().substring(X0, X1 + 1));
        }
        System.out.println("raised " + raised);
        mesh.write(assets, 96, 256);
    }

    /** BasilMound <omoriFiles> <outDir> [assets] [write]: assets is the mod's assets/omori (src/main/resources/assets/omori if left out); with "write", its data is written there, else views and coverage into outDir. */
    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        Path assets = args.length > 2 && !args[2].isEmpty() ? Path.of(args[2]) : Path.of("src/main/resources/assets/omori");
        boolean write = args.length > 3 && args[3].equals("write");
        BasilMound b = new BasilMound(Tmap.load(dl, "96"), assets);
        b.build(!write);
        if (write) {
            b.data(assets);
        } else {
            b.things(assets);
            JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/96.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            b.raised(json);
            b.views(out.resolve("basil_views.png"));
            b.coverage(out.resolve("basil_coverage.png"));
            System.out.println(b.mesh.quads.size() + " quads, " + b.mesh.atlas.imgs.size() + " pictures, " + b.mesh.floors.size() + " floors, " + b.mesh.walls.size() + " walls");
        }
        b.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
