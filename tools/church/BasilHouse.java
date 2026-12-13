import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * BASIL's house, the OLD SHOE's inside (OMORI's map 98: its one room, DW_Interior's tiles), as a 3D room, the church's
 * way (the user's "el interior de el zapato sera solo esa habitacion debes entenderlo como una habitacion en 3d con sus
 * paredes y su techo que sera como el suelo, debes interpretar los patrones y hacer modelos 3d de los objetos segun su
 * complegidad por ejemplo la mesa y la silla seran mas elavorados ya que tendran profundida no como las plantas",
 * 2026-12-13).
 *
 * <p>How OMORI's flat picture is read (two blocks a tile, 16 px a block): the floor (tile 235, pink boards) lies where it
 * is drawn, rows 6 to 11 and the mat's tongue at (10, 12), its two lower corners rounded as its black masks ("ABOVE ALL
 * - I", quarter circles of 16 px) round them, at half blocks: a notch of half a block; the north wall is drawn as two
 * rows of its paper (233 over 265, the skirting the last six rows of the second): a face four blocks tall standing at the
 * foot of those rows (z 12, the floor's first row's north edge), and at the room's two upper corners a tile further south
 * (z 14: 234 over 266 and 232 over 264, drawn rows 5 and 6), so the room is a tile narrower at its head; the other
 * walls, which OMORI never draws, are the same paper with its skirting wherever the floor ends, following its outline at
 * half blocks; the ceiling, which OMORI never draws either, is the floor's own boards at the walls' top (the user's "su
 * techo que sera como el suelo"). The furniture stands against the north wall as deep as its drawn feet say (a thing's
 * front is drawn down to where it meets the floor: the bookshelf's foot a block south of the wall's, the stove's three
 * quarters, the dresser's five eighths, the bed's two blocks), each a box or boxes with its drawn front and top and its
 * own colours on the sides OMORI never draws (the user's "segun su complegidad"): the bookshelf; the stove with its hood
 * (square slices), its pipe up into the ceiling and its fire, the map's own moving tiles, alive; the two shelves on the
 * wall with their little pots (square slices) and plants (flat); the dresser with the globe lamp on it (square slices);
 * the bed, its headboard and its mattress; the desk, a top on four legs with its cloth and the little sprout that stands
 * on it; the chair facing the desk, a seat on legs with its back; the pot hanging from the ceiling on its three strings.
 * What is flat on the wall (the window, the garland of lights and photos) is drawn flat on it. The plants on the floor
 * (the little pots, the two big ones) are the map's things, standing up and turning to whoever looks, as the forest's
 * ("no como las plantas"). Everything a player bumps into is the model's own solids (the walls, each piece of furniture,
 * each plant's pot): inside a built area the engine lays no wall over a shut tile beside walkable ground
 * (Headspace.trunksOnly), so OMORI's cells alone would stop nobody. The way out: OMORI's transfer tile south of the
 * mat (10, 13), its cell opened so that one walks onto it (a way fires only standing on its tile), a doorway three blocks tall in
 * the south wall with a dark passage behind it (OMORI draws black there).
 *
 * <p>Not drawn: OMORI's layer "GROUND - V" (a black door-shape in the middle of the floor, hidden in OMORI: its layer is
 * not visible; the mod's flat picture showed it), the black masks that round the wall band's top corners in the flat
 * picture (a silhouette's rounding: the walls' top is the ceiling's level), the event pictures OMORI hangs or stands
 * here in its story (the PHOTO, the friends, BASIL: the mod's story has none of it yet).
 */
final class BasilHouse {
    static final String G1 = "GROUND - I", G2 = "GROUND - II", G3 = "GROUND- III", A1 = "ABOVE ALL - I", A2 = "ABOVE ALL - II";
    static final double PX = Mesh.PX;
    /** The tiles the model covers: the room, its walls and the way out ("builtArea"). */
    static final int X0 = 5, X1 = 15, Y0 = 3, Y1 = 13;
    /** The model's tiles in half blocks. */
    static final int HX = 4 * (X1 - X0 + 1), HZ = 4 * (Y1 - Y0 + 1);
    /** The walls' height (blocks): the two drawn rows of the north wall. The doorway's. */
    static final double WALL = 4, DOOR_TALL = 3;
    /** The north wall's foot line (blocks south of the map's north side) and the two upper corners' (a tile further). */
    static final int ZN = 12, ZS = 14;
    /** The way out: OMORI's transfer tile, south of the mat's tongue (10, 12); its cell opened in the json (one walks onto it). */
    /** How tall a plant's pot is solid (blocks): over a jump, so that nobody stands in a plant's picture. */
    static final double POT_SOLID = 1.5;
    static final int DOOR_X = 10, DOOR_Y = 13;
    /** DW_Interior: the floor, the paper, the paper with the skirting. */
    static final int FLOOR = 235, PAPER = 233, SKIRT = 265;
    /** How lit the walls that face east or west are, the one that faces north (the south wall), the ceiling. */
    static final float SIDE = 0.88F, BACK = 0.78F, CEILING = 0.7F;
    /** The stove's two moving tiles (headspace/98_moving.json: kinds 0 and 1 at (8, 5) and (8, 6)): its fire, alive. */
    static final int FIRE_UPPER = 0, FIRE_LOWER = 1;
    /** The things' style: standing, turning to whoever looks, walked through (HsMap.Thing.decor). */
    static final int DECOR = 14;

    final Tmap m;
    final Mesh mesh;
    final int w, h, wide, tall;
    /** The layers, raw: the floor and paper; the furniture and plants; the garland; the corners' masks; a big plant's top. */
    final Img g1, g2, g3, a1, a2;
    /** What OMORI shows of the map (the masks apart, which are black). */
    final Img shown;
    /** The floor at half blocks over the model's tiles: [hz][hx]. */
    final boolean[][] floorAt = new boolean[HZ][HX];
    /** The north wall's picture as drawn (x 224..448, y 128..192) with what is flat on it. */
    final Img north;
    /** The paper with its skirting, two tiles wide, the walls' height: for the walls OMORI does not draw. */
    final Img paper;
    final Img floorTile;
    /** The plants that are the map's things: {picture (placed), left, top}. */
    final List<Object[]> plants = new ArrayList<>();
    final List<String> notes = new ArrayList<>();
    /** Pixels made of the map's own paper, floor and colours where OMORI draws nothing (walls, ceiling, the furniture's sides). */
    int madeUp;

    BasilHouse(Tmap map) {
        m = map;
        w = m.w;
        h = m.h;
        wide = w * 32;
        tall = h * 32;
        mesh = new Mesh(w, h);
        g1 = m.layer(G1);
        g2 = m.layer(G2);
        g3 = m.layer(G3);
        a1 = m.layer(A1);
        a2 = m.layer(A2);
        shown = m.layer(G1, G2, G3, A2);
        floorTile = m.tile("DW_Interior", FLOOR);
        paper = new Img(64, 64);
        paper.blit(m.tile("DW_Interior", PAPER).tile(64, 32), 0, 0);
        paper.blit(m.tile("DW_Interior", SKIRT).tile(64, 32), 0, 32);
        // The wall's own rows, with the garland (GROUND- III, (9..11, 4)) and the window (46 under 14 at (10, 4..5));
        // nothing of what stands before it.
        north = g1.sub(224, 128, 224, 64);
        north.blit(g3.sub(288, 128, 96, 32), 64, 0);
        north.blit(g2.sub(320, 128, 32, 64), 96, 0);
    }

    // ---------------------------------------------------------------- helpers

    /** Rows of a picture, in that order, x0 on for w: loose. */
    static Img rows(Img from, int x0, int w, int... ys) {
        Img o = new Img(w, ys.length);
        for (int j = 0; j < ys.length; j++) {
            for (int i = 0; i < w; i++) {
                o.p[j * w + i] = from.get(x0 + i, ys[j]);
            }
        }
        return o;
    }

    static int[] seq(int a, int b) {
        int[] o = new int[Math.max(0, b - a)];
        for (int i = 0; i < o.length; i++) {
            o[i] = a + i;
        }
        return o;
    }

    static int[] rep(int v, int n) {
        int[] o = new int[n];
        java.util.Arrays.fill(o, v);
        return o;
    }

    static int[] cat(int[]... parts) {
        int n = 0;
        for (int[] p : parts) {
            n += p.length;
        }
        int[] o = new int[n];
        int k = 0;
        for (int[] p : parts) {
            System.arraycopy(p, 0, o, k, p.length);
            k += p.length;
        }
        return o;
    }

    /** A column of a picture repeated into w x h (a face OMORI never draws, in the thing's own colours). */
    Img column(Img from, int x, int w, int h) {
        madeUp += w * h;
        return from.sub(x, 0, 1, from.h).loose().tile(w, h);
    }

    /** A plain face in one of the thing's colours. */
    Img plain(int w, int h, int argb) {
        madeUp += w * h;
        return Img.flat(w, h, argb | 0xFF000000);
    }

    /** The paper with its skirting, wpx wide, from that phase (px along the wall: its stripes go on from face to face). */
    Img paperAt(int phase, int wpx) {
        int p = Math.floorMod(phase, 32);
        madeUp += wpx * 64;
        return paper.tile(p + wpx, 64).sub(p, 0, wpx, 64);
    }

    /** Lying at height y facing down (seen from under it): its top left at (x0, z1). */
    void ceiling(Img img, double x0, double z1, double y) {
        mesh.surf(img, Mesh.v(x0, y, z1), Mesh.v(PX, 0, 0), Mesh.v(0, 0, -PX));
    }

    /** Pixels of OMORI's picture the model shows otherwise than as laid (composed pieces, square slices, things): counted once. */
    void mark(int x0, int y0, int x1, int y1) {
        for (int y = Math.max(0, y0); y < Math.min(tall, y1); y++) {
            for (int x = Math.max(0, x0); x < Math.min(wide, x1); x++) {
                if (mesh.used[y * wide + x] == 0) {
                    mesh.used[y * wide + x] = 1;
                }
            }
        }
    }

    void mark(Img placed) {
        mark(placed.sx, placed.sy, placed.sx + placed.w, placed.sy + placed.h);
    }

    /**
     * A pot with a plant in it: the picture's last potRows rows the pot, a solid of square slices; the rows over them the
     * plant, a flat picture standing on the pot (the user's "no como las plantas"). The pot's feet's middle at (cx, y0, cz).
     */
    void potted(Img pic, int potRows, double cx, double y0, double cz, double deep) {
        ChurchOut.lathe(mesh, pic.sub(0, pic.h - potRows, pic.w, potRows), cx, y0, cz, 2, deep);
        Img plant = pic.sub(0, 0, pic.w, pic.h - potRows);
        if (!plant.blank()) {
            mesh.sprite(plant, cx, y0 + potRows * PX, cz, PX, false);
        }
        mark(pic);
    }

    /**
     * A face of one of the map's moving tiles (its fire): facing south, its top left at (x0, yTop) at z, showing the
     * cell's pixels u0..u1, v0..v1; alive in the game (HsBuilt.moving), the tile's still picture here.
     */
    void movingFace(int kind, Img cell, int u0, int v0, int u1, int v1, double x0, double z, double yTop) {
        double x1 = x0 + (u1 - u0) * PX, y0 = yTop - (v1 - v0) * PX;
        Quad q = mesh.quad(cell, Mesh.v(x0, yTop, z), Mesh.v(x0, y0, z), Mesh.v(x1, y0, z), Mesh.v(x1, yTop, z), u0, v0, u1, v1);
        q.moving = kind;
        mark(cell.sx + u0, cell.sy + v0, cell.sx + u1, cell.sy + v1);
    }

    // ---------------------------------------------------------------- the plan

    /** Whether OMORI's picture has floor at that pixel: a floor tile, not masked. */
    boolean floorPixel(int px, int py) {
        return m.local(G1, px / 32, py / 32) == FLOOR && (a1.get(px, py) >>> 24) < 128;
    }

    boolean floor(int hz, int hx) {
        return hz >= 0 && hx >= 0 && hz < HZ && hx < HX && floorAt[hz][hx];
    }

    static double bx(int hx) {
        return 2 * X0 + hx / 2.0;
    }

    static double bz(int hz) {
        return 2 * Y0 + hz / 2.0;
    }

    static int px(int hx) {
        return X0 * 32 + hx * 8;
    }

    static int pz(int hz) {
        return Y0 * 32 + hz * 8;
    }

    /** The floor at half blocks: a cell is floor where at least half its 64 px are; the mat's tongue whole (its tiny rounding apart). */
    void plan() {
        int cells = 0;
        for (int hz = 0; hz < HZ; hz++) {
            for (int hx = 0; hx < HX; hx++) {
                int n = 0;
                for (int j = 0; j < 8; j++) {
                    for (int i = 0; i < 8; i++) {
                        n += floorPixel(px(hx) + i, pz(hz) + j) ? 1 : 0;
                    }
                }
                boolean tongue = px(hx) / 32 == DOOR_X && pz(hz) / 32 == DOOR_Y - 1;
                floorAt[hz][hx] = n >= 32 || tongue;
                cells += floorAt[hz][hx] ? 1 : 0;
            }
        }
        System.out.println(cells + " half-block cells of floor");
    }

    /** A tile's picture with what is not floor in it cleared (the rounded corners' notches); null if none of it is floor. */
    Img cut(Img tile, int tx, int ty) {
        Img o = tile.copy();
        boolean any = false;
        for (int cy = 0; cy < 4; cy++) {
            for (int cx = 0; cx < 4; cx++) {
                if (floorAt[(ty - Y0) * 4 + cy][(tx - X0) * 4 + cx]) {
                    any = true;
                } else {
                    for (int j = 0; j < 8; j++) {
                        for (int i = 0; i < 8; i++) {
                            o.set(cx * 8 + i, cy * 8 + j, 0);
                        }
                    }
                }
            }
        }
        return any ? o : null;
    }

    // ---------------------------------------------------------------- floor, walls, ceiling, the way out

    void floors() {
        for (int ty = Y0; ty <= Y1; ty++) {
            for (int tx = X0; tx <= X1; tx++) {
                Img tile = g1.sub(tx * 32, ty * 32, 32, 32);
                if (tx == DOOR_X && ty == DOOR_Y - 1) {
                    // (The mat, lying on the tongue.)
                    tile.blit(g2.sub(tx * 32, ty * 32, 32, 32), 0, 0);
                }
                Img floor = cut(tile, tx, ty);
                if (floor == null) {
                    continue;
                }
                mesh.shade = 1;
                mesh.floorHere(floor, 0);
                // (The ceiling whole over the tile: over the corners' notches too, or they would be open to the sky.)
                mesh.shade = CEILING;
                ceiling(floorTile.loose(), 2 * tx, 2 * ty + 2, WALL);
                madeUp += 32 * 32;
            }
        }
        mesh.shade = 1;
        // Over the ceiling, a slab nothing goes through.
        mesh.solid(2 * X0, WALL, 2 * Y0, 2 * X1 + 2, WALL + 1, 2 * Y1 + 2);
    }

    /** The walls wherever the floor ends, following its outline at half blocks; the doorway at the tongue's end. */
    void walls() {
        for (int hz = 0; hz < HZ; hz++) {
            for (int hx = 0; hx < HX; ) {
                if (floor(hz, hx) && !floor(hz - 1, hx)) {
                    int a = hx;
                    while (hx < HX && floor(hz, hx) && !floor(hz - 1, hx)) {
                        hx++;
                    }
                    southFace(a, hx, hz);
                } else {
                    hx++;
                }
            }
            for (int hx = 0; hx < HX; ) {
                if (floor(hz, hx) && !floor(hz + 1, hx)) {
                    int a = hx;
                    while (hx < HX && floor(hz, hx) && !floor(hz + 1, hx)) {
                        hx++;
                    }
                    northFace(a, hx, hz);
                } else {
                    hx++;
                }
            }
        }
        for (int hx = 0; hx < HX; hx++) {
            for (int hz = 0; hz < HZ; ) {
                if (floor(hz, hx) && !floor(hz, hx - 1)) {
                    int a = hz;
                    while (hz < HZ && floor(hz, hx) && !floor(hz, hx - 1)) {
                        hz++;
                    }
                    eastFace(hx, a, hz);
                } else {
                    hz++;
                }
            }
            for (int hz = 0; hz < HZ; ) {
                if (floor(hz, hx) && !floor(hz, hx + 1)) {
                    int a = hz;
                    while (hz < HZ && floor(hz, hx) && !floor(hz, hx + 1)) {
                        hz++;
                    }
                    westFace(hx + 1, a, hz);
                } else {
                    hz++;
                }
            }
        }
    }

    /** A wall with the floor south of it (the north wall, the upper corners' faces, the bottom corners' steps): at z, x from a to b. */
    void southFace(int a, int b, int hz) {
        int x0 = px(a), wpx = (b - a) * 8, zpx = pz(hz);
        Img pic;
        if (zpx == ZN * 16 && x0 >= 224 && x0 + wpx <= 448) {
            pic = north.sub(x0 - 224, 0, wpx, 64);
        } else if (zpx == ZS * 16 && (x0 + wpx <= 224 || x0 >= 448)) {
            // (The upper corners: paper over paper with the skirting, drawn rows 5 and 6.)
            pic = g1.sub(x0, zpx - 64, wpx, 64);
        } else {
            pic = paperAt(x0, wpx);
        }
        mesh.shade = 1;
        mesh.south(pic, bx(a), bz(hz), WALL);
        mesh.solid(bx(a), 0, bz(hz) - 1, bx(b), WALL, bz(hz));
    }

    /** A wall with the floor north of it (the south wall and the steps at its sides; the tongue's end: the doorway's lintel). */
    void northFace(int a, int b, int hz) {
        double z = bz(hz + 1);
        int wpx = (b - a) * 8;
        mesh.shade = BACK;
        if (z == 2 * DOOR_Y && bx(a) >= 2 * DOOR_X && bx(b) <= 2 * DOOR_X + 2) {
            int lintel = (int) Math.round((WALL - DOOR_TALL) * 16);
            mesh.north(paperAt(px(a), wpx).sub(0, 0, wpx, lintel), bx(b), z, WALL);
            mesh.solid(bx(a), DOOR_TALL, z, bx(b), WALL, z + 1);
            return;
        }
        mesh.north(paperAt(px(a), wpx), bx(b), z, WALL);
        mesh.solid(bx(a), 0, z, bx(b), WALL, z + 1);
    }

    /** A wall with the floor east of it (the west wall and its steps), seen from the east: at x, z from a to b. */
    void eastFace(int hx, int a, int b) {
        double x = bx(hx);
        mesh.shade = SIDE;
        mesh.east(paperAt(pz(a), (b - a) * 8), x, bz(b), WALL);
        mesh.solid(x - 1, 0, bz(a), x, WALL, bz(b));
    }

    /** A wall with the floor west of it (the east wall and its steps), seen from the west. */
    void westFace(int hx, int a, int b) {
        double x = bx(hx);
        mesh.shade = SIDE;
        mesh.west(paperAt(pz(a), (b - a) * 8), x, bz(a), WALL);
        mesh.solid(x, 0, bz(a), x + 1, WALL, bz(b));
    }

    /** Behind the doorway, OMORI's transfer tile: a dark passage (OMORI draws black past the mat). */
    void passage() {
        double x0 = 2 * DOOR_X, x1 = x0 + 2, z0 = 2 * DOOR_Y, z1 = z0 + 2;
        Img black = Img.flat(32, 48, 0xFF000000), flat = Img.flat(32, 32, 0xFF000000);
        mesh.shade = 1;
        mesh.floor(flat, x0, z0, 0);
        mesh.east(black, x0, z1, DOOR_TALL);
        mesh.west(black, x1, z0, DOOR_TALL);
        mesh.north(black, x1, z1, DOOR_TALL);
        ceiling(flat, x0, z1, DOOR_TALL);
        mesh.solid(x0 - 1, 0, z0, x0, WALL, z1);
        mesh.solid(x1, 0, z0, x1 + 1, WALL, z1);
        mesh.solid(x0, DOOR_TALL, z0, x1, WALL + 1, z1);
        mesh.solid(x0, 0, z1, x1, WALL, z1 + 1);
    }

    // ---------------------------------------------------------------- the furniture (px: the map's; blocks: px / 16)

    /** The bookshelf (47 over 79, col 7): drawn x 226..254, y 160..208: three blocks tall, a block deep (its foot a block south of the wall's). */
    void bookshelf() {
        Img front = g2.sub(226, 160, 28, 48);
        mesh.shade = 1;
        mesh.box(226 * PX, 0, ZN, 254 * PX, 3, ZN + 1, plain(28, 16, front.get(5, 1)), front, null, column(front, 1, 16, 48), column(front, 1, 16, 48));
        mesh.solid(226 * PX, 0, ZN, 254 * PX, 3, ZN + 1);
    }

    /**
     * The stove (207 over 239, col 8, its pipe 175 in row 4): its body x 258..286, y 185..205 (its feet at 204: three
     * quarters of a block deep), its front the map's two moving tiles (the fire alive in them); its hood y 173..185, a
     * stepped dome of square slices; its pipe 8 px square from the hood up into the ceiling.
     */
    void stove() {
        double x0 = 258 * PX, x1 = 286 * PX, deep = 0.75, body = 1.25;
        int colour = g2.get(259, 188);
        mesh.shade = 1;
        mesh.box(x0, 0, ZN, x1, body, ZN + deep, plain(28, 12, colour), null, null, plain(12, 20, colour), plain(12, 20, colour));
        // (Solid: the body with its hood over it, the pipe.)
        mesh.solid(257 * PX, 0, ZN, 287 * PX, body + 12 * PX, ZN + deep);
        mesh.solid(268 * PX, 2, ZN + 0.125, 276 * PX, WALL, ZN + 0.625);
        movingFace(FIRE_UPPER, g2.sub(256, 160, 32, 32), 2, 25, 30, 32, x0, ZN + deep, body);
        movingFace(FIRE_LOWER, g2.sub(256, 192, 32, 32), 2, 0, 30, 13, x0, ZN + deep, body - 7 * PX);
        Img hood = g2.sub(257, 173, 30, 12);
        ChurchOut.lathe(mesh, hood, 272 * PX, body, ZN + deep / 2, 2, 0.6);
        mark(hood);
        Img pipe = g2.sub(268, 128, 8, 45);
        mesh.box(268 * PX, 2, ZN + 0.125, 276 * PX, WALL, ZN + 0.625, null, pipe, column(pipe, 2, 8, 32), column(pipe, 2, 8, 32), column(pipe, 2, 8, 32));
        mark(pipe);
    }

    /**
     * A shelf on the wall (146 over 178 at (tx, 4..5)): its board drawn x tx*32+5..+27, its top y 160..165 and its front
     * 165..170: a board five px thick and deep, its underside at 1.75 blocks (as high as its drawn foot says for a board
     * that sticks out that far); on it two little pots with plants, square slices and a flat plant each.
     */
    void shelf(int tx) {
        int x0 = tx * 32;
        double top = 2.0625, deep = 5 * PX;
        Img lid = g2.sub(x0 + 5, 160, 22, 5), front = g2.sub(x0 + 5, 165, 22, 5);
        mesh.shade = 1;
        mesh.box((x0 + 5) * PX, top - deep, ZN, (x0 + 27) * PX, top, ZN + deep, lid, front, null, column(front, 1, 5, 5), column(front, 1, 5, 5));
        mesh.solid((x0 + 5) * PX, top - deep, ZN, (x0 + 27) * PX, top, ZN + deep);
        potted(g2.sub(x0 + 8, 153, 7, 7), 2, (x0 + 11.5) * PX, top, ZN + deep / 2, 0.7);
        potted(g2.sub(x0 + 17, 152, 7, 8), 2, (x0 + 20.5) * PX, top, ZN + deep / 2, 0.7);
    }

    /** The dresser (80 at (12, 6)): drawn x 387..413, its top y 180..190 (ten px deep) and its front 190..201; the globe lamp (48) on it, square slices. */
    void dresser() {
        double tall = 11 * PX, deep = 10 * PX;
        Img lid = g2.sub(387, 180, 26, 10), front = g2.sub(387, 190, 26, 11);
        mesh.shade = 1;
        mesh.box(387 * PX, 0, ZN, 413 * PX, tall, ZN + deep, lid, front, null, column(front, 1, 10, 11), column(front, 1, 10, 11));
        mesh.solid(387 * PX, 0, ZN, 413 * PX, tall, ZN + deep);
        Img globe = g2.sub(391, 160, 18, 26);
        ChurchOut.lathe(mesh, globe, 400 * PX, tall, ZN + deep / 2, 2, 1);
        mesh.solid(391 * PX, tall, ZN, 409 * PX, tall + 26 * PX, ZN + 14 * PX);
        mark(globe);
    }

    /**
     * The bed (116 over 148, col 13), drawn x 418..446: its headboard y 170..182 over the mattress (1.375 blocks tall from
     * the floor, a quarter of a block thick), the mattress with its pillow and blanket two blocks long (its foot drawn at
     * 222) and half a block high, its foot end y 215..223 with the bed's feet.
     */
    void bed() {
        double x0 = 418 * PX, x1 = 446 * PX, headTall = 22 * PX, headDeep = 0.25, high = 0.5;
        Img headFace = rows(g2, 418, 28, cat(seq(170, 181), rep(178, 2), rep(181, 9)));
        madeUp += 28 * 10;
        mesh.shade = 1;
        mesh.box(x0, 0, ZN, x1, headTall, ZN + headDeep, plain(28, 4, g2.get(430, 172)), headFace, null, plain(4, 22, g2.get(430, 175)), plain(4, 22, g2.get(430, 175)));
        Img top = rows(g2, 418, 28, cat(seq(182, 200), seq(204, 214)));
        Img foot = g2.sub(418, 215, 28, 8);
        mesh.box(x0, 0, ZN + headDeep, x1, high, ZN + 2, top, foot, null, column(foot, 1, 28, 8), column(foot, 1, 28, 8));
        mesh.solid(x0, 0, ZN, x1, headTall, ZN + headDeep);
        mesh.solid(x0, 0, ZN + headDeep, x1, high, ZN + 2);
        mark(418, 170, 446, 223);
    }

    /**
     * The desk (112 at (13, 9), its legs 144 in row 10): its cloth drawn y 289..320 over x 416..448, its legs y 320..327
     * (seven px: OMORI's low table): a top two px thick on four legs, the cloth's diamond on it and the little sprout
     * drawn on the diamond standing up on it.
     */
    void desk() {
        double top = 9 * PX, slab = 2 * PX, legTall = 7 * PX;
        Img cloth = rows(g2, 416, 32, cat(seq(289, 320), rep(319, 1)));
        int white = g2.get(431, 294);
        Img sprout = new Img(7, 9);
        for (int y = 297; y <= 305; y++) {
            for (int x = 428; x <= 434; x++) {
                int c = g2.get(x, y);
                int lum = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
                if ((c >>> 24) >= 128 && lum < 150 && (y >= 300 || x >= 429 && x <= 433)) {
                    sprout.p[(y - 297) * 7 + x - 428] = c;
                    cloth.set(x - 416, y - 289, white);
                }
            }
        }
        Img apron = cloth.sub(0, 30, 32, 2);
        madeUp += 32 * 2 * 4;
        mesh.shade = 1;
        mesh.box(26, top - slab, 18, 28, top, 20, cloth, apron, apron, apron, apron);
        // (Solid as a whole, legs and all: OMORI's low table is too low to go under.)
        mesh.solid(26, 0, 18, 28, top, 20);
        Img leg = g2.sub(418, 320, 4, 7).loose();
        madeUp += 4 * 7 * 16;
        for (double x : new double[]{418 * PX, 442 * PX}) {
            for (double z : new double[]{18.125, 19.625}) {
                mesh.box(x, 0, z, x + 4 * PX, legTall, z + 0.25, null, leg, leg, leg, leg);
            }
        }
        mesh.sprite(sprout, 431.5 * PX, top, 19, PX, false);
        mark(416, 289, 448, 327);
    }

    /**
     * The chair (113 at (14, 9)), facing the desk: its seat drawn x 456..469, y 300..311 (its top) over its front edge
     * 311..313 and legs 313..318 (six px high), its back a post x 467..471 from the floor to y 290 on its east side: a
     * seat on four legs, its back a panel as deep as the seat, as thick as its drawn post.
     */
    void chair() {
        double seatY = 0.5, seatThick = 2 * PX, z0 = 19.125, z1 = 19.8125, backTall = 28 * PX;
        Img seat = g2.sub(456, 300, 13, 11), edge = g2.sub(456, 311, 13, 2);
        mesh.shade = 1;
        mesh.box(456 * PX, seatY - seatThick, z0, 469 * PX, seatY, z1, seat, edge, column(edge, 6, 13, 2), column(edge, 6, 11, 2), column(edge, 6, 11, 2));
        Img leg = g2.sub(456, 313, 4, 5).loose();
        madeUp += 4 * 5 * 8;
        for (double z : new double[]{z0, z1 - 0.25}) {
            mesh.box(456 * PX, 0, z, 460 * PX, seatY - seatThick, z + 0.25, null, leg, leg, leg, leg);
        }
        Img post = g2.sub(467, 290, 4, 28);
        mesh.box(467 * PX, 0, z0, 471 * PX, backTall, z1, plain(4, 11, g2.get(468, 295)), post, column(post, 1, 4, 28), column(post, 1, 11, 28), column(post, 1, 11, 28));
        mesh.solid(456 * PX, 0, z0, 469 * PX, seatY, z1);
        mesh.solid(467 * PX, 0, z0, 471 * PX, backTall, z1);
        mark(456, 290, 471, 318);
    }

    /**
     * The pot hanging from the ceiling (171 at (13, 4), its strings up col 13 to the top of the picture): the pot, square
     * slices, its bottom 2.5 blocks up (where its drawn foot says, at the wall) and half a block south of the wall, its
     * leaves flat on it, three strings up from its rim into the ceiling.
     */
    void hangingPot() {
        double bottom = 2.5, cz = ZN + 0.5, cx = 432.5 * PX;
        Img pic = g2.sub(425, 136, 15, 16);
        mesh.shade = 1;
        potted(pic, 11, cx, bottom, cz, 1);
        double rim = bottom + 11 * PX;
        mesh.solid(425 * PX, bottom, cz - 7.5 * PX, 440 * PX, rim, cz + 7.5 * PX);
        Img thread = Img.flat(1, (int) Math.round((WALL - rim) * 16), g2.get(432, 50));
        madeUp += 3 * thread.h;
        for (int x : new int[]{428, 432, 436}) {
            mesh.sprite(thread, x * PX, rim, cz, PX, false);
            mesh.sprite(thread, x * PX, rim, cz, PX, true);
        }
        mark(416, 0, 448, 160);
    }

    // ---------------------------------------------------------------- the plants: the map's things

    /** A plant drawn in those tiles (x, y .. y + rowsTall - 1 of the map, 32 px wide): a thing standing where its feet are drawn. */
    void plant(int tx, int ty, int rowsTall, Img layer) {
        Img box = layer.sub(tx * 32, ty * 32, 32, 32 * rowsTall);
        int[] b = box.bounds();
        if (b == null) {
            notes.add("no plant drawn at " + tx + "," + ty);
            return;
        }
        plants.add(new Object[]{box.sub(b[0], b[1], b[2], b[3]), tx * 32 + b[0], ty * 32 + b[1]});
        mark(tx * 32, ty * 32, tx * 32 + 32, ty * 32 + 32 * rowsTall);
    }

    void plantsOnTheFloor() {
        for (int[] t : new int[][]{{9, 6}, {13, 7}, {6, 10}, {13, 11}, {11, 6}, {6, 9}, {9, 11}, {12, 11}, {6, 8}, {14, 8}, {8, 11}, {11, 11}, {14, 10}}) {
            plant(t[0], t[1], 1, g2);
        }
        plant(14, 6, 2, g2);
        plant(7, 10, 2, m.layer(G2, A2));
    }

    /**
     * Each plant's pot solid: a square box as wide as the picture's lowest rows (the pot), centred where the thing
     * stands (its foot's middle), POT_SOLID tall. The engine would stop nobody there (the plants are things of style
     * 14, walked through; and inside a built area it walls no shut tile beside walkable ground).
     */
    void potSolids() {
        for (Object[] p : plants) {
            Img pic = (Img) p[0];
            int left = (int) p[1], top = (int) p[2];
            int rows = Math.min(pic.h, 6);
            int[] b = pic.sub(0, pic.h - rows, pic.w, rows).bounds();
            if (b == null) {
                continue;
            }
            double cx = (left + b[0] + b[2] / 2.0) * PX, half = b[2] / 2.0 * PX, foot = (top + pic.h) * PX;
            mesh.solid(cx - half, 0, foot - half, cx + half, POT_SOLID, foot + half);
        }
    }

    /** To look at: the plants standing where the mod will stand them (its things turn to whoever looks). */
    void standPlants() {
        for (Object[] p : plants) {
            Img pic = (Img) p[0];
            int left = (int) p[1], top = (int) p[2];
            mesh.stand(pic, (left + pic.w / 2.0) * PX, 0, (top + pic.h) * PX);
        }
    }

    // ---------------------------------------------------------------- all of it

    void build(boolean figures) {
        plan();
        floors();
        walls();
        passage();
        bookshelf();
        stove();
        shelf(9);
        shelf(11);
        dresser();
        bed();
        desk();
        chair();
        hangingPot();
        plantsOnTheFloor();
        potSolids();
        if (figures) {
            standPlants();
        }
        mesh.shade = 1;
        check();
    }

    /** Every tile OMORI walks on is floor here, whole. */
    void check() {
        int walk = 0;
        for (int ty = Y0; ty <= Y1; ty++) {
            for (int tx = X0; tx <= X1; tx++) {
                if (m.coll(tx, ty) == 0) {
                    continue;
                }
                walk++;
                int cells = 0;
                for (int cy = 0; cy < 4; cy++) {
                    for (int cx = 0; cx < 4; cx++) {
                        cells += floorAt[(ty - Y0) * 4 + cy][(tx - X0) * 4 + cx] ? 1 : 0;
                    }
                }
                if (cells < 16) {
                    notes.add("OMORI walks on " + tx + "," + ty + ": only " + cells + " of its 16 cells are floor");
                }
            }
        }
        System.out.println(walk + " tiles OMORI walks on");
        // The engine walls a shut tile only where no walkable tile touches it (Headspace.trunksOnly; the door's tile is
        // opened in the json): a floor tile so placed would hold an invisible wall, three blocks tall.
        for (int ty = Y0; ty <= Y1; ty++) {
            for (int tx = X0; tx <= X1; tx++) {
                boolean floor = false;
                for (int cy = 0; cy < 4; cy++) {
                    for (int cx = 0; cx < 4; cx++) {
                        floor |= floorAt[(ty - Y0) * 4 + cy][(tx - X0) * 4 + cx];
                    }
                }
                if (!floor || m.coll(tx, ty) != 0) {
                    continue;
                }
                boolean beside = false;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        beside |= m.coll(tx + dx, ty + dy) != 0 || tx + dx == DOOR_X && ty + dy == DOOR_Y;
                    }
                }
                if (!beside) {
                    notes.add("the engine would wall " + tx + "," + ty + ": floor, shut, no walkable tile beside it");
                }
            }
        }
    }

    // ---------------------------------------------------------------- for the mod

    /**
     * The mod's data: headspace/98.json keeps its cells (OMORI's collision, but the door's tile (10, 13) opened: one walks
     * onto OMORI's transfer tile, as into the shoe's door in map 97), levels, kinds and transfers; it gets the model's
     * tiles ("builtArea") and the plants as things (style 14) with their atlas (textures/headspace/98_things.png); the
     * model: headspace/98_built.bin and textures/headspace/98_built.png.
     */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/98.json");
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        Atlas atlas = new Atlas();
        List<int[]> things = new ArrayList<>();
        for (Object[] p : plants) {
            Img pic = (Img) p[0];
            things.add(new int[]{atlas.add(pic.hard().loose()), pic.w, pic.h, (int) p[1], (int) p[2]});
        }
        atlas.pack(256);
        Img sheet = atlas.image();
        sheet.write(assets.resolve("textures/headspace/98_things.png"));
        JsonArray arr = new JsonArray();
        for (int[] t : things) {
            JsonArray a = new JsonArray();
            for (int v : new int[]{atlas.ax[t[0]], atlas.ay[t[0]], t[1], t[2], t[3], t[4], t[4] + t[2] - 1, t[1] / 2, DECOR}) {
                a.add(v);
            }
            arr.add(a);
        }
        json.remove("things");
        json.add("things", arr);
        json.remove("atlasWidth");
        json.remove("atlasHeight");
        json.addProperty("atlasWidth", sheet.w);
        json.addProperty("atlasHeight", sheet.h);
        JsonArray area = new JsonArray();
        for (int v : new int[]{X0, Y0, X1, Y1}) {
            area.add(v);
        }
        json.remove("builtArea");
        json.add("builtArea", area);
        JsonArray cells = json.getAsJsonArray("cells");
        StringBuilder row = new StringBuilder(cells.get(DOOR_Y).getAsString());
        row.setCharAt(DOOR_X, '.');
        cells.set(DOOR_Y, new com.google.gson.JsonPrimitive(row.toString()));
        Files.writeString(file, new Gson().toJson(json), StandardCharsets.UTF_8);
        System.out.println(file + ": " + things.size() + " things, atlas " + sheet.w + " x " + sheet.h + ", the door's tile (" + DOOR_X + "," + DOOR_Y + ") open");
        mesh.write(assets, 98, 512);
    }

    // ---------------------------------------------------------------- looking at it

    /** Views from where a player stands (blocks: x east, y up, z south; yaw 180 north, 90 west, 270 east; pitch over 0 down). */
    void views(Path file) throws IOException {
        double[][] eyes = {
                {21, 1.62, 25.4, 180, 0, 80}, {21, 1.62, 21, 180, 2, 70}, {18.5, 1.62, 19, 150, 2, 70}, {24, 1.62, 19, 210, 2, 70},
                {19, 1.62, 15.5, 180, -8, 70}, {15, 1.62, 16, 180, 0, 60}, {23.5, 1.62, 22.5, 215, 12, 70}, {27, 1.62, 17, 180, -30, 70},
                {16, 1.62, 18, 45, 3, 70}, {26, 1.62, 18, 315, 3, 70}, {21, 1.62, 17.5, 0, 3, 80}, {21, 3.6, 24.5, 180, 25, 90},
                {13.5, 1.62, 15.5, 200, 2, 70}, {28.5, 1.62, 15.5, 160, 2, 70}, {25, 1.0, 20.5, 250, 0, 60}, {19.5, 1.0, 13.5, 90, 0, 70},
        };
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (double[] v : eyes) {
            names.add(String.format(Locale.ROOT, "eye %.1f %.1f %.1f yaw %.0f pitch %.0f", v[0], v[1], v[2], v[3], v[4]));
            shots.add(View.look(mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], v[5], 640, 400));
        }
        View.sheet(file, 4, names, shots);
    }

    /** OMORI's picture of the model's tiles with what of it is on the model: green once, yellow more, red not at all; black: see-through or masked. */
    void coverage(Path file) throws IOException {
        int pw = (X1 - X0 + 1) * 32, ph = (Y1 - Y0 + 1) * 32;
        Img o = new Img(pw * 3, ph * 3);
        int used = 0, missing = 0;
        for (int j = 0; j < ph; j++) {
            for (int i = 0; i < pw; i++) {
                int x = X0 * 32 + i, y = Y0 * 32 + j, k = y * wide + x;
                int c = shown.p[k], colour;
                boolean masked = (a1.p[k] >>> 24) >= 128;
                if ((c >>> 24) < 128 || (c & 0xFFFFFF) == 0 || masked) {
                    colour = 0xFF000000;
                } else {
                    int grey = ((c >> 16 & 255) + (c >> 8 & 255) + (c & 255)) / 3;
                    int n = mesh.used[k];
                    if (n == 0) {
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
        System.out.println(used + " px of OMORI's picture of these tiles on the model; " + missing + " px not on it; " + madeUp
                + " px made of the map's own paper, floor and colours where OMORI draws nothing (walls, ceiling, the furniture's sides)");
        o.write(file);
    }

    /** BasilHouse <omoriFiles> <outDir> [assets] [write]: with "write", the mod's data; else views and coverage into outDir. */
    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        Path assets = args.length > 2 && !args[2].isEmpty() ? Path.of(args[2]) : Path.of("src/main/resources/assets/omori");
        boolean write = args.length > 3 && args[3].equals("write");
        BasilHouse b = new BasilHouse(Tmap.load(dl, "98"));
        b.build(!write);
        if (write) {
            b.data(assets);
        } else {
            Files.createDirectories(out);
            b.views(out.resolve("house_views.png"));
            b.coverage(out.resolve("house_coverage.png"));
            System.out.println(b.mesh.quads.size() + " quads, " + b.mesh.atlas.imgs.size() + " pictures, " + b.mesh.floors.size() + " solids, "
                    + b.plants.size() + " plants");
        }
        b.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
