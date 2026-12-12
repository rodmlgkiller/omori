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

/**
 * The mound before the OLD SHOE in the Vast Forest (OMORI's map 96, "Path to Basil I", tiles 8..13 x 63..67) in 3D,
 * from its own tiles: the user's "en la seccion llamada basil ajustar el diseño de la cueva para que parezca una
 * interpretacion 3d adecuada a la de esta imagen" (2026-12-12, with OMORI's picture of the clearing).
 *
 * How OMORI's flat picture is read: a terrace of TerrainTiles' grass (its lilac face one tile tall: two blocks),
 * shaped as a U round a way in two tiles wide; the pink steps (DW_VastForest 82/84 over 114/116, drawn two rows tall
 * as a one-tile rise is in OMORI's view) climb from the clearing's pink path up to the terrace's height in the row of
 * the face; up there, between the trunks of the two trees that stand on the terrace's arms, OMORI draws only dark
 * (DW_VastForest 78/79): the way in under the trees' tops, which the mod keeps as the first tile north of the steps,
 * where OMORI's own transfer to the OLD SHOE is. The terrace's top goes on over the row where its face is drawn; its
 * sides and back, which OMORI never draws, are its own face tile; its top under the trees, plain grass. The trees are
 * left to the mod as things (they turn to whoever looks), standing on the terrace. The rest of the map stays the tile
 * engine's: the model covers these tiles only ("builtArea" in headspace/96.json).
 */
final class BasilMound {
    static final String L1 = "GROUND - I", L2 = "GROUND - II", L3 = "GROUND - III", L4 = "GROUND - IV", L5 = "GROUND - V", L6 = "ABOVE ALL - I";
    /** The tiles the model covers. */
    static final int X0 = 8, X1 = 13, Y0 = 63, Y1 = 67;
    /** The way in: its columns, the row of its steps, the rows of the dark under the trees (the first is OMORI's transfer). */
    static final int WX0 = 10, WX1 = 11, STEPS = 67, IN0 = 65, IN1 = 66;
    /** The terrace's height (blocks), and how high the way in is under its roof. */
    static final double TOP = 2, ROOM = 2, ROOF = 0.5;
    /** OMORI's dark between the trunks (DW_VastForest 78). */
    static final int DARK = 0xFF213B8A;
    /** The steps' own pink (DW_VastForest 114), under the scalloped top of their drawing. */
    static final int STEP_PINK = 0xFFFBCBFD;

    final Tmap m;
    final int w, h;
    final Mesh mesh;
    /** The map's own picture of its ground (its grass, the terrace, the steps, the path): layers I to III. */
    final Img ground;
    /** Where the model's picture is not OMORI's on purpose (map pixels): the top under the trees made plain, the steps cut into risers and treads, the dark. */
    final boolean[] altered;
    /** Map pixels on the model where drawn, over the face's own fill (counted by hand: composed pieces lose their place). */
    final boolean[] claimed;
    final Img plain, edge, face, dark;
    /** The map's picture without its third layer (for the one tile whose third layer draws a corner the top has not). */
    final Img under;
    final List<String> notes = new ArrayList<>();

    BasilMound(Tmap map) {
        m = map;
        w = m.w;
        h = m.h;
        mesh = new Mesh(w, h);
        ground = m.layer(L1, L2, L3);
        altered = new boolean[w * 32 * h * 32];
        claimed = new boolean[w * 32 * h * 32];
        under = m.layer(L1, L2);
        // The terrace's plain grass and its top's north edge (TerrainTiles' own pieces: the plain green is the forest floor's too).
        plain = m.tile("TerrainTiles", 784);
        edge = m.tile("TerrainTiles", 752);
        face = m.tile("TerrainTiles", 816);
        dark = Img.flat(32, 32, DARK);
    }

    static boolean terrace(int x, int y) {
        if (x < X0 || x > X1 || y < Y0 || y > Y1) {
            return false;
        }
        return x < WX0 || x > WX1 || y < IN0;
    }

    /** The model: the terrace, its faces, the steps, the way in. With figures, what the mod draws itself (the trees) and the ground round it, to look at. */
    void build(boolean figures) {
        terrace();
        steps();
        wayIn();
        if (figures) {
            around();
        }
    }

    private Img piece(int x, int y) {
        return ground.sub(x * 32, y * 32, 32, 32);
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

    private void claim(int x, int y) {
        for (int j = 0; j < 32; j++) {
            for (int i = 0; i < 32; i++) {
                int k = (y * 32 + j) * w * 32 + x * 32 + i;
                if ((ground.p[k] >>> 24) >= 128) {
                    claimed[k] = true;
                }
            }
        }
    }

    /** The terrace: its top two blocks up, its faces standing where it ends. */
    private void terrace() {
        // The top. Its outer columns and its northmost row as drawn (the rim's lips along its real edges); the rest plain:
        // under the trees OMORI draws no ground, and the lips it draws along the way in and at its south row are a flat
        // drawing's (the top goes on level to its face's row, and the way in's walls go up from it).
        for (int y = Y0; y <= Y1; y++) {
            for (int x = X0; x <= X1; x++) {
                if (!terrace(x, y)) {
                    continue;
                }
                boolean drawn = (x == X0 || x == X1) && y < Y1;
                if (drawn) {
                    // (Over its own plain grass: the rim's rounded corners and the edge of its lips are see-through in the drawing.
                    // At 8,65 the third layer draws the U's inner corner, a flat drawing's: the side's lip alone, as under it.)
                    Img top = x == X0 && y == 65 ? under.sub(x * 32, y * 32, 32, 32) : piece(x, y);
                    mesh.floor(plain.with(top), 2 * x, 2 * y, TOP);
                    claim(x, y);
                } else if (y == Y0) {
                    // (The back row under the trees: the rim's edge between its two drawn corners, gone straight on; OMORI
                    // draws a second corner at 9,63 where its trees hide the rest.)
                    mesh.floor(edge, 2 * x, 2 * y, TOP);
                    alter(x, y);
                } else {
                    mesh.floor(plain, 2 * x, 2 * y, TOP);
                    alter(x, y);
                }
            }
        }
        // Its south face, as drawn (the lilac corners and the steps' cheeks, TerrainTiles 815/817 and DW_VastForest 113/117),
        // over its own plain face where the drawing lets the path show at a rounded corner.
        for (int x : new int[]{X0, X0 + 1, X1 - 1, X1}) {
            mesh.south(face.with(piece(x, Y1)), 2 * x, 2 * (Y1 + 1), TOP);
            claim(x, Y1);
        }
        // Its west and east sides and its back, which OMORI never draws: its face tile all along.
        int rows = Y1 - Y0 + 1;
        mesh.west(face.tile(32 * rows, 32), 2 * X0, 2 * Y0, TOP);
        mesh.east(face.tile(32 * rows, 32), 2 * (X1 + 1), 2 * (Y1 + 1), TOP);
        mesh.north(face.tile(32 * (X1 - X0 + 1), 32), 2 * (X1 + 1), 2 * Y0, TOP);
        // The steps' cheeks: the terrace's face beside them (seen from the steps).
        mesh.east(face, 2 * WX0, 2 * (STEPS + 1), TOP);
        mesh.west(face, 2 * (WX1 + 1), 2 * STEPS, TOP);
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
     * walls, its back, its roof two blocks up, the roof's edges), the terrace's grass over its roof; the walls and
     * roof solid (the mod's hs_built blocks), the terrace's own tiles being the rest.
     */
    private void wayIn() {
        double x0 = 2 * WX0, x1 = 2 * (WX1 + 1), z0 = 2 * IN0, z1 = 2 * (IN1 + 1), y0 = TOP, y1 = TOP + ROOM, y2 = y1 + ROOF;
        int wide = Mesh.px(x1 - x0), deep = Mesh.px(z1 - z0), tall = Mesh.px(y1 - y0), lip = Mesh.px(ROOF);
        mesh.floor(dark.tile(wide, deep), x0, z0, y0 + 0.001);
        mesh.east(dark.tile(deep, tall), x0, z1, y1);
        mesh.west(dark.tile(deep, tall), x1, z0, y1);
        mesh.south(dark.tile(wide, tall), x0, z0, y1);
        ceiling(dark.tile(wide, deep), x0, z1, y1);
        // Over the terrace the way in is a higher tier of it: its outer sides the terrace's face (its lip at the top, its
        // lilac down to the terrace), the way in's edge over the steps that lip, the terrace's grass over its roof.
        double thin = 0.1;
        Img tier = Outside.rows(face, tierRows(Mesh.px(y2 - y0)));
        mesh.south(face.sub(0, 0, 32, lip).loose().tile(wide, lip), x0, z1, y2);
        mesh.north(tier.tile(wide + 2 * Mesh.px(thin), tier.h), x1 + thin, z0 - thin, y2);
        mesh.west(tier.tile(deep + Mesh.px(thin), tier.h), x0 - thin, z0 - thin, y2);
        mesh.east(tier.tile(deep + Mesh.px(thin), tier.h), x1 + thin, z1, y2);
        mesh.floor(plain.tile(wide + 2 * Mesh.px(thin), deep + Mesh.px(thin)), x0 - thin, z0 - thin, y2);
        for (int y = IN0; y <= IN1; y++) {
            for (int x = WX0; x <= WX1; x++) {
                alter(x, y);
            }
        }
        // Solid: the roof; the walls either side, from the top of the steps to the back, and the back itself (thin, in the
        // terrace's own blocks, over the tiles' ground: nobody walks from the way in onto the terrace, nor past its back).
        mesh.solid(x0, y1, z0, x1, y2, z1);
        double zSteps = 2 * (STEPS + 1);
        mesh.wall(x0 - thin, y0, z0, x0, y2, zSteps);
        mesh.wall(x1, y0, z0, x1 + thin, y2, zSteps);
        mesh.wall(x0, y0, z0 - thin, x1, y2, z0);
    }

    /** The rows of the face tile for a face n px tall: its lip (the top eight rows) then its lilac, repeated down. */
    private static int[] tierRows(int n) {
        int[] rows = new int[n];
        for (int k = 0; k < n; k++) {
            rows[k] = k < 8 ? k : 8 + (k - 8) % 24;
        }
        return rows;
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

    /** The trees and cones the mod's data has round the mound, stood in the model to look at (not in the mod's model: they are its things). */
    void things(Path assets) throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/96.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Img sheet = Img.read(assets.resolve("textures/headspace/96_things.png"));
        int n = 0;
        for (JsonElement e : json.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), tw = t.get(2).getAsInt(), th = t.get(3).getAsInt();
            int left = t.get(4).getAsInt(), top = t.get(5).getAsInt(), planeZ = t.get(6).getAsInt(), style = t.get(8).getAsInt();
            if (style != 0 || planeZ < (Y0 - 4) * 32 || planeZ > (Y1 + 5) * 32) {
                continue;
            }
            int tx = Math.floorDiv(left + tw / 2, 32), ty = Math.floorDiv(planeZ, 32);
            double y = terrace(tx, ty) ? TOP : 0;
            // (As the mod draws a thing: its feet's row planeZ, its picture's bottom 6 px below them.)
            mesh.stand(sheet.sub(u, v, tw, th), (left + tw / 2.0) / 16, y - (top + th - planeZ) / 16.0, planeZ / 16.0);
            n++;
        }
        notes.add(n + " trees stood to look at");
    }

    /** Views from where a player stands: before the steps, up them, from each side, from behind, from above. */
    void views(Path file) throws IOException {
        double[][] eyes = {
                {22, 1.6, 146, 180, 5, 70}, {22, 1.6, 141, 180, 0, 70}, {22, 3.6, 135.5, 180, 10, 80}, {22, 3.6, 133, 180, 5, 90},
                {8, 1.6, 142, 230, 5, 70}, {36, 1.6, 142, 130, 5, 70}, {22, 1.6, 118, 0, 5, 70}, {22, 14, 134, 180, 70, 70},
                {13, 2.0, 139, 200, 0, 70}, {30, 2.0, 139, 160, 0, 70}, {22, 1.0, 137.5, 180, -10, 90}, {22, 1.6, 150, 180, 2, 50},
        };
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (double[] v : eyes) {
            names.add(String.format("eye %.1f %.1f %.1f yaw %.0f pitch %.0f", v[0], v[1], v[2], v[3], v[4]));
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
                    int n = mesh.used[k] + (claimed[k] ? 1 : 0);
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
                + " px drawn otherwise on purpose (the top under the trees, the steps as risers and treads, the dark of the way in)");
        o.write(file);
    }

    /**
     * The mod's data: headspace/96.json's cells, levels and kinds of the model's tiles (the terrace solid and two blocks up,
     * the steps 'r', the way in walked at the terrace's height), "builtArea", and the row south of them back at the
     * ground; everything else as it is. Then the model (Mesh.write).
     */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/96.json");
        String text = Files.readString(file, StandardCharsets.UTF_8);
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        JsonArray cells = json.getAsJsonArray("cells"), levels = json.getAsJsonArray("levels"), kinds = json.getAsJsonArray("kinds");
        for (int y = Y0; y <= Y1 + 1; y++) {
            StringBuilder c = new StringBuilder(cells.get(y).getAsString()), l = new StringBuilder(levels.get(y).getAsString()), k = new StringBuilder(kinds.get(y).getAsString());
            for (int x = X0; x <= X1; x++) {
                if (y > Y1) {
                    l.setCharAt(x, '0');
                    k.setCharAt(x, '.');
                } else if (terrace(x, y)) {
                    c.setCharAt(x, '#');
                    l.setCharAt(x, '1');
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
        mesh.write(assets, 96, 256);
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        // (With a third argument, the mod's assets/omori: its data written there, the trees left to the mod.)
        Path assets = args.length > 2 && !args[2].isEmpty() ? Path.of(args[2]) : null;
        BasilMound b = new BasilMound(Tmap.load(dl, "96"));
        b.build(assets == null);
        if (assets != null) {
            b.data(assets);
        } else {
            if (args.length > 3) {
                b.things(Path.of(args[3]));
            }
            b.views(out.resolve("basil_views.png"));
            b.coverage(out.resolve("basil_coverage.png"));
            System.out.println(b.mesh.quads.size() + " quads, " + b.mesh.atlas.imgs.size() + " pictures, " + b.mesh.floors.size() + " floors, " + b.mesh.walls.size() + " walls");
        }
        b.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
