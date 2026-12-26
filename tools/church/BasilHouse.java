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
 * (square slices in the body's proportion), its pipe up into the ceiling and its fire, the map's own moving tiles, alive;
 * the two shelves on the wall with their little pots (square slices) and plants (flat); the dresser with the lamp on it;
 * the bed, its headboard and its mattress; the desk, a top on four legs with its cloth and the candle that stands on it;
 * the chair facing the desk, a seat on legs with its back of two posts and two slats; the pot hanging from the ceiling
 * on its three strings. What is flat on the wall (the window, the garland of lights and photos) is drawn flat on it; the
 * lamp on the dresser is a flat picture with its pixels' thickness, facing south. The plants on the floor (the little
 * pots, the two big ones, the candles) are the map's things, each standing with its drawn foot on the floor and turning
 * to whoever looks, as the forest's ("no como las plantas"; the second round, 2026-12-13, is in each piece's own note:
 * the stove's hood and pipe, the lamp, the bed, the candle, the chair's back, the strings, and the things turning
 * again, HsMap.Thing.fixed). Everything a player bumps into is the model's own solids (the walls, each piece of furniture,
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
    /** Map 431's (DW_DeadForest2: the room rotting), map 434's (DW_DeadForest1: the room eaten by the dark): floor, paper, paper with the skirting. */
    static final int FLOOR_ROT = 904, PAPER_ROT = 902, SKIRT_ROT = 934, FLOOR_VOID = 973, PAPER_VOID = 903, SKIRT_VOID = 935;
    /** 431's stain in the middle of the floor and its grass coming up through the boards (DW_DeadForest2, rows 25 to 28 and 0). */
    static final java.util.Set<Integer> STAIN = java.util.Set.of(817, 818, 819, 849, 850, 851, 881, 882, 883, 913, 914);
    static final int[][] SPROUTS = {{12, 6}, {7, 7}, {8, 10}, {13, 10}};
    /** 434's room lies a tile further east and three further south on its map than 98's on its own. */
    static final int VOID_DX = -1, VOID_DY = -3;
    /** 434's things on its wall (the paper torn and stained), by tile: drawn flat on it. */
    static final int[][] ON_WALL = {{8, 4}, {12, 4}, {6, 5}, {8, 5}, {14, 6}};
    /** 434's shade over it all (general_use 224, black at this alpha); its shafts of light are where it thins. */
    static final int VOID_SHADE = 0x4D;
    /** How much of that thinning shows (whole, it washes the pale paper white). */
    static final float SHAFT = 0.45F;
    /** How deep the dark under the eaten floor is made (blocks), how thick its boards show (px). */
    static final double PIT = 3;
    static final int BOARD = 3;
    /** How lit the walls that face east or west are, the one that faces north (the south wall), the ceiling. */
    static final float SIDE = 0.88F, BACK = 0.78F, CEILING = 0.7F;
    /** The stove's two moving tiles (headspace/98_moving.json: kinds 0 and 1 at (8, 5) and (8, 6)): its fire, alive. */
    static final int FIRE_UPPER = 0, FIRE_LOWER = 1;
    /** The things' style: standing, turning to whoever looks, walked through (HsMap.Thing.decor). */
    static final int DECOR = 14;
    /** HsMap.Thing.thin: decor a pixel thick (the candle on the desk). */
    static final int THIN = 16;
    /** The desk's middle, north to south (blocks): its top lies z 18..20. The chair is centred on it. */
    static final double DESK_Z = 19;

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
    /** The map's "raised": tiles whose ground is raised for the things standing on them ([tx, ty, sixteenths]). */
    final List<int[]> raised = new ArrayList<>();
    final List<String> notes = new ArrayList<>();
    /** Pixels made of the map's own paper, floor and colours where OMORI draws nothing (walls, ceiling, the furniture's sides). */
    int madeUp;

    /**
     * Which of OMORI's drawings of the room this is (BasilStages): 0 map 98; 1 map 431, OLD SHOE INTERIOR ROT: the same
     * room and furniture, faded, a stain on its floor; 2 map 434, OLD SHOE INTERIOR VOID: most of the floor gone.
     */
    final int stage;
    /** The room's shape: the map whose tiles say where its floor is (98, or 431 for both later ones: 434's floor is eaten), its masks, its floor tile. */
    final Tmap plan;
    final Img planMasks;
    final int planFloor;
    /** 434's: its floor as drawn (see-through where it is gone), its black growths, its shade. */
    Img eaten, growths, shade;
    /** 434's: where the floor is gone, {x0, z0, x1, z1} in blocks (the json's "hole": headspace/BasilHole). */
    final List<double[]> hole = new ArrayList<>();
    /** Plants walked through (no pot: 431's grass between the boards). */
    final java.util.Set<Object[]> soft = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    BasilHouse(Tmap map) {
        this(map, map, 0);
    }

    /** Map 431's room, its layers under 98's names. */
    static Tmap rot(Tmap map) {
        map.layers.put(A1, map.layers.get("ABOVE ALL - III"));
        return map;
    }

    /** Map 434's, moved to where 98 has the room, its layers under 98's names: the furniture's and small things' in one. */
    static Tmap eaten(Tmap map) {
        Tmap o = map.moved(VOID_DX, VOID_DY, 20, 18);
        o.layers.put(A1, o.layers.get("ABOVE ALL - III"));
        long[] things = o.layers.get("Tile Layer 19").clone(), small = o.layers.get("Tile Layer 21");
        for (int i = 0; i < things.length; i++) {
            things[i] = small[i] != 0 ? small[i] : things[i];
        }
        o.layers.put(G2, things);
        o.layers.put(A2, new long[things.length]);
        return o;
    }

    /** Stage 1: rot(431), twice; stage 2: eaten(434) and rot(431), whose shape it has. */
    BasilHouse(Tmap map, Tmap shape, int stage) {
        this.stage = stage;
        plan = shape;
        planMasks = shape.layer(A1);
        planFloor = stage == 0 ? FLOOR : FLOOR_ROT;
        String set = stage == 0 ? "DW_Interior" : stage == 1 ? "DW_DeadForest2" : "DW_DeadForest1";
        int floorId = stage == 0 ? FLOOR : stage == 1 ? FLOOR_ROT : FLOOR_VOID, paperId = stage == 0 ? PAPER : stage == 1 ? PAPER_ROT : PAPER_VOID,
                skirtId = stage == 0 ? SKIRT : stage == 1 ? SKIRT_ROT : SKIRT_VOID;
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
        floorTile = m.tile(set, floorId);
        paper = new Img(64, 64);
        paper.blit(m.tile(set, paperId).tile(64, 32), 0, 0);
        paper.blit(m.tile(set, skirtId).tile(64, 32), 0, 32);
        if (stage == 2) {
            eaten = m.layer("Tile Layer 20");
            growths = m.layer("ABOVE ALL - IV", "Copy of ABOVE ALL - IV");
            shade = m.layer("ABOVE ALL - V");
            // (On the wall, in the wall's own picture: its stains and tears, the black growing over it, the shafts of light.)
            for (int[] t : ON_WALL) {
                g1.blit(g2.sub(t[0] * 32, t[1] * 32, 32, 32), t[0] * 32, t[1] * 32);
            }
            g1.blit(growths.sub(0, 4 * 32, wide, 64 + 32), 0, 4 * 32);
            lit(g1, 0, 4 * 32, wide, 7 * 32);
        }
        // The wall's own rows, with the garland (GROUND- III, (9..11, 4)) and the window (46 under 14 at (10, 4..5));
        // nothing of what stands before it.
        north = g1.sub(224, 128, 224, 64);
        north.blit(g3.sub(288, 128, 96, 32), 64, 0);
        north.blit(g2.sub(320, 128, 32, 64), 96, 0);
        if (stage == 2) {
            // (The growths over the window too.)
            north.blit(growths.sub(224, 128, 224, 64), 0, 0);
        }
    }

    /** A picture's pixels there as bright as 434's shafts of light make them against its shade (the map's tint is the shade: BasilStages). */
    void lit(Img img, int x0, int y0, int x1, int y1) {
        for (int y = y0; y < y1; y++) {
            for (int x = x0; x < x1; x++) {
                int c = img.get(x, y), a = shade.get(x, y) >>> 24;
                if ((c >>> 24) < 128 || a >= VOID_SHADE) {
                    continue;
                }
                float k = 1 + SHAFT * ((255 - a) / (float) (255 - VOID_SHADE) - 1);
                img.set(x, y, c & 0xFF000000 | Math.min(255, Math.round((c >> 16 & 255) * k)) << 16 | Math.min(255, Math.round((c >> 8 & 255) * k)) << 8
                        | Math.min(255, Math.round((c & 255) * k)));
            }
        }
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
        return plan.local(G1, px / 32, py / 32) == planFloor && (planMasks.get(px, py) >>> 24) < 128;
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
                if (stage == 1 && STAIN.contains(m.local(G2, tx, ty))) {
                    tile.blit(g2.sub(tx * 32, ty * 32, 32, 32), 0, 0);
                }
                if (stage == 2) {
                    tile = eaten.sub(tx * 32, ty * 32, 32, 32);
                    growOver(tile, tx, ty);
                }
                Img floor = cut(tile, tx, ty);
                if (floor == null) {
                    continue;
                }
                mesh.shade = 1;
                if (stage < 2 || !floor.blank()) {
                    mesh.floorHere(floor, 0);
                }
                if (stage == 2 && !floor.blank()) {
                    // (Its boards' thickness at the edge of what is gone: the same picture under it, darker and darker.)
                    for (int k = 1; k <= BOARD; k++) {
                        mesh.shade = 0.55F - 0.1F * k;
                        mesh.floor(floor.loose(), 2 * tx, 2 * ty, -k * PX);
                    }
                    madeUp += BOARD * 32 * 32;
                }
                // (The ceiling whole over the tile: over the corners' notches too, or they would be open to the sky.)
                mesh.shade = CEILING;
                ceiling(floorTile.loose(), 2 * tx, 2 * ty + 2, WALL);
                madeUp += 32 * 32;
            }
        }
        mesh.shade = 1;
        // Over the ceiling, a slab nothing goes through.
        mesh.solid(2 * X0, WALL, 2 * Y0, 2 * X1 + 2, WALL + 1, 2 * Y1 + 2);
        if (stage == 2) {
            pit();
        }
    }

    /** 434's black growths over a piece of its floor (only where there is floor: over the dark they are the dark). */
    void growOver(Img tile, int tx, int ty) {
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int c = growths.get(tx * 32 + x, ty * 32 + y);
                if ((tile.get(x, y) >>> 24) >= 128 && (c >>> 24) >= 128) {
                    tile.set(x, y, c);
                }
            }
        }
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 32; x++) {
                int c = tile.get(x, y), a = shade.get(tx * 32 + x, ty * 32 + y) >>> 24;
                if ((c >>> 24) >= 128 && a < VOID_SHADE) {
                    float k = 1 + SHAFT * ((255 - a) / (float) (255 - VOID_SHADE) - 1);
                    tile.set(x, y, 0xFF000000 | Math.min(255, Math.round((c >> 16 & 255) * k)) << 16 | Math.min(255, Math.round((c >> 8 & 255) * k)) << 8
                            | Math.min(255, Math.round((c & 255) * k)));
                }
            }
        }
    }

    /** Half-block cells of the room whose floor is gone (434: less than half of their pixels left), but the way in's. */
    boolean gone(int hz, int hx) {
        if (stage != 2 || !floor(hz, hx)) {
            return false;
        }
        int n = 0;
        for (int j = 0; j < 8; j++) {
            for (int i = 0; i < 8; i++) {
                n += (eaten.get(px(hx) + i, pz(hz) + j) >>> 24) >= 128 ? 1 : 0;
            }
        }
        return n < 32;
    }

    /**
     * Under the eaten floor, the dark: a black box PIT deep under the whole room. Nobody walks onto it (OMORI's collision
     * shuts the hole): over each cell that is gone, a solid as tall as the room, seen by nobody.
     */
    void pit() {
        int cellsGone = 0;
        hole.clear();
        double x0 = 2 * X0, x1 = 2 * X1 + 2, z0 = 2 * Y0, z1 = 2 * DOOR_Y;
        Img black = Img.flat(32, 32, 0xFF000000);
        mesh.shade = 1;
        for (int tx = X0; tx <= X1; tx++) {
            for (int ty = Y0; ty < DOOR_Y; ty++) {
                mesh.floor(black, 2 * tx, 2 * ty, -PIT);
            }
        }
        Img side = Img.flat((int) ((x1 - x0) * 16), (int) (PIT * 16), 0xFF000000), end = Img.flat((int) ((z1 - z0) * 16), (int) (PIT * 16), 0xFF000000);
        mesh.south(side, x0, z0, -PX * BOARD);
        mesh.north(side, x1, z1, -PX * BOARD);
        mesh.east(end, x0, z1, -PX * BOARD);
        mesh.west(end, x1, z0, -PX * BOARD);
        for (int hz = 0; hz < HZ; hz++) {
            for (int hx = 0; hx < HX; ) {
                if (!gone(hz, hx)) {
                    hx++;
                    continue;
                }
                int a = hx;
                while (hx < HX && gone(hz, hx)) {
                    hx++;
                }
                cellsGone += hx - a;
                mesh.solid(bx(a), 0, bz(hz), bx(hx), WALL, bz(hz + 1));
                hole.add(new double[]{bx(a), bz(hz), bx(hx), bz(hz + 1)});
            }
        }
        pitSides();
        notes.add(cellsGone + " half-block cells of the floor gone");
    }

    /** Down from the edge of what is gone, the floor's own boards on end, darker and darker into the dark: the hole's depth. */
    void pitSides() {
        mesh.shade = 1;
        for (int hz = 0; hz < HZ; hz++) {
            for (int hx = 0; hx < HX; hx++) {
                if (!gone(hz, hx)) {
                    continue;
                }
                if (!gone(hz - 1, hx)) {
                    mesh.south(down(px(hx)), bx(hx), bz(hz), -BOARD * PX);
                }
                if (!gone(hz + 1, hx)) {
                    mesh.north(down(px(hx) + 4), bx(hx + 1), bz(hz + 1), -BOARD * PX);
                }
                if (!gone(hz, hx - 1)) {
                    mesh.east(down(pz(hz) + 2), bx(hx), bz(hz + 1), -BOARD * PX);
                }
                if (!gone(hz, hx + 1)) {
                    mesh.west(down(pz(hz) + 6), bx(hx + 1), bz(hz), -BOARD * PX);
                }
            }
        }
    }

    /** Half a block's width of the pit's side: boards on end, a dark gap between them, gone into black by its foot. */
    Img down(int phase) {
        int h = (int) (PIT * 16) - BOARD;
        Img side = Img.flat(8, h, 0xFF000000);
        for (int x = 0; x < 8; x++) {
            int board = Math.floorDiv(phase + x, 8), at = Math.floorMod(phase + x, 8);
            // (Each board broken off at its own length.)
            int end = h - Math.floorMod(board * 37 + 11, 19);
            for (int y = 0; y < end; y++) {
                int c = floorTile.get(Math.floorMod(y, 32), Math.floorMod(phase + x, 32));
                double deep = Math.max(0, 1 - y / (double) end);
                double k = (at == 0 ? 0.2 : 0.5) * Math.pow(deep, 1.7);
                side.set(x, y, 0xFF000000 | (int) ((c >> 16 & 255) * k) << 16 | (int) ((c >> 8 & 255) * k) << 8 | (int) ((c & 255) * k));
            }
        }
        return side;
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

    /** 434's brambles down its sides and along its foot, as OMORI draws them from above: the west's, the east's, the south's. */
    static final int WEST_SIDE = 0, EAST_SIDE = 1, SOUTH_SIDE = 2;
    /** How often a piece of them comes again (px): a little under its own length, so that one runs into the next. */
    static final int EVERY = 92;

    /**
     * A wall OMORI does not draw from the front, overgrown (the user, 2026-12-26: "completa el patron de las zarzas en
     * las paredes que se corta en el plano 3d"): OMORI's own strip for that side of the room, seen there from above,
     * turned so that its outer edge is up (they hang from the ceiling as on the north wall), one piece after another
     * with no break. {@code along}: the map's px (south for the sides, east for the south) under the picture's first
     * column; {@code step}: +1 or -1 a column.
     */
    Img overgrown(Img wall, int side, int along, int step) {
        if (stage != 2) {
            return wall;
        }
        Img out = new Img(wall.w, wall.h);
        out.blit(wall, 0, 0);
        // The piece: where it begins along its side, and its own length there.
        int from = side == WEST_SIDE ? 160 : side == EAST_SIDE ? 256 : 384;
        for (int u = 0; u < wall.w; u++) {
            int at = Math.floorMod(along + step * u - from, EVERY);
            for (int depth = 0; depth < 32; depth++) {
                for (int k = at; k < 96; k += EVERY) {
                    int c = side == WEST_SIDE ? growths.get(192 + depth, from + k) : side == EAST_SIDE ? growths.get(479 - depth, from + k)
                            : growths.get(from + k, 383 - depth);
                    if ((c >>> 24) >= 128) {
                        out.set(u, depth, c);
                    }
                }
            }
        }
        return out;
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
        mesh.north(overgrown(paperAt(px(a), wpx), SOUTH_SIDE, px(a) + wpx - 1, -1), bx(b), z, WALL);
        mesh.solid(bx(a), 0, z, bx(b), WALL, z + 1);
    }

    /** A wall with the floor east of it (the west wall and its steps), seen from the east: at x, z from a to b. */
    void eastFace(int hx, int a, int b) {
        double x = bx(hx);
        mesh.shade = SIDE;
        mesh.east(overgrown(paperAt(pz(a), (b - a) * 8), WEST_SIDE, pz(a) + (b - a) * 8 - 1, -1), x, bz(b), WALL);
        mesh.solid(x - 1, 0, bz(a), x, WALL, bz(b));
    }

    /** A wall with the floor west of it (the east wall and its steps), seen from the west. */
    void westFace(int hx, int a, int b) {
        double x = bx(hx);
        mesh.shade = SIDE;
        mesh.west(overgrown(paperAt(pz(a), (b - a) * 8), EAST_SIDE, pz(a), 1), x, bz(a), WALL);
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
     * quarters of a block deep), its front the map's two moving tiles (the fire alive in them); its hood y 175..185, a
     * dome of square slices two rows each, every slice as wide as it is drawn and as deep in the body's own proportion
     * (12 px of depth to 28 of width: the lip 13 px, the shoulders 12 and 11, the neck 9 and 8, never thinner than the
     * pipe), all on the body's centre line, so that nothing of the hood stands out before or behind the body; the
     * pipe's collar y 173..175 (ten px wide) a ten px cube, and the pipe 8 px square from there up into the ceiling,
     * one size all the way, its drawn rows from its foot up (the user's "el tamaño del tubo debe ser consistente y el
     * cuerpo del horno debe tener sus proporciones igualadas entre esas partes", 2026-12-13: the first round's slices
     * were 0.6 of their width deep, the lip 18 px, before and behind the body, the neck 6, and the pipe began a px
     * inside the hood).
     */
    void stove() {
        double x0 = 258 * PX, x1 = 286 * PX, deep = 0.75, body = 1.25, cx = 272 * PX, cz = ZN + deep / 2;
        int colour = g2.get(259, 188);
        mesh.shade = 1;
        mesh.box(x0, 0, ZN, x1, body, ZN + deep, plain(28, 12, colour), null, null, plain(12, 20, colour), plain(12, 20, colour));
        if (stage == 1) {
            // (431's: only its lower tile moves, the embers.)
            mesh.south(g2.sub(258, 185, 28, 7), x0, ZN + deep, body);
            movingFace(0, g2.sub(256, 192, 32, 32), 2, 0, 30, 13, x0, ZN + deep, body - 7 * PX);
        } else {
            movingFace(FIRE_UPPER, g2.sub(256, 160, 32, 32), 2, 25, 30, 32, x0, ZN + deep, body);
            movingFace(FIRE_LOWER, g2.sub(256, 192, 32, 32), 2, 0, 30, 13, x0, ZN + deep, body - 7 * PX);
        }
        Img hood = g2.sub(257, 175, 30, 11);
        for (int r1 = hood.h; r1 > 0; r1 -= 2) {
            int r0 = Math.max(0, r1 - 2);
            Img band = hood.sub(0, r0, hood.w, r1 - r0);
            int[] b = band.bounds();
            int deepPx = Math.max(8, (int) Math.round(b[2] * 12 / 28.0));
            ChurchOut.lathe(mesh, band, cx, body + (hood.h - r1) * PX, cz, 2, deepPx / (double) b[2]);
        }
        mark(hood);
        double neck = body + hood.h * PX;
        Img collar = g2.sub(267, 173, 10, 2);
        ChurchOut.lathe(mesh, collar, cx, neck, cz, 2, 1);
        mark(collar);
        double pipeFoot = neck + 2 * PX;
        Img pipe = g2.sub(268, 128, 8, 45);
        int pipeRows = Mesh.px(WALL - pipeFoot);
        Img pipeFace = pipe.sub(0, pipe.h - pipeRows, 8, pipeRows);
        mesh.box(268 * PX, pipeFoot, cz - 4 * PX, 276 * PX, WALL, cz + 4 * PX, null, pipeFace, column(pipe, 2, 8, pipeRows), column(pipe, 2, 8, pipeRows), column(pipe, 2, 8, pipeRows));
        mark(pipe);
        // (Solid: the body with its hood over it, the pipe.)
        mesh.solid(257 * PX, 0, ZN, 287 * PX, neck, ZN + deep);
        mesh.solid(268 * PX, neck, cz - 4 * PX, 276 * PX, WALL, cz + 4 * PX);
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

    /**
     * The dresser (80 at (12, 6)): drawn x 387..413, its top y 180..190 (ten px deep) and its front 190..201; the lamp
     * on it (48, x 391..408, y 160..185: its shade and its foot), a flat picture standing up with its pixels' thickness
     * as the plants are (the mod's things, 4 px), facing south and not turning (the user's "la lampara de la mesa de
     * noche se deberia mejor representar como un modelo 2d con profundidad como las demas plantas aunque este no
     * seguiria la cabeza del jugador", 2026-12-13: the first round's lamp was a solid of square slices), standing where
     * its foot is drawn, 5 px into the top; the top's own pink where OMORI draws the foot over it.
     */
    void dresser() {
        double tall = 11 * PX, deep = 10 * PX;
        Img lid = g2.sub(387, 180, 26, 10), front = g2.sub(387, 190, 26, 11);
        int pink = lid.get(2, 5), edge = lid.get(0, 5), last = lid.get(2, 9);
        for (int y = 0; y < lid.h; y++) {
            for (int x = 0; x < lid.w; x++) {
                int c = lid.get(x, y);
                if (c != pink && c != edge && c != last) {
                    lid.set(x, y, pink);
                    madeUp++;
                }
            }
        }
        mesh.shade = 1;
        mesh.box(387 * PX, 0, ZN, 413 * PX, tall, ZN + deep, lid, front, null, column(front, 1, 10, 11), column(front, 1, 10, 11));
        mesh.solid(387 * PX, 0, ZN, 413 * PX, tall, ZN + deep);
        Img lamp = g2.sub(391, 160, 18, 26);
        // (Only the lamp: the dresser's top, drawn on under its foot, is not cut with it. The second round's was: the
        // user's "el sprite de la lampara ha recortado tambien parte de un rectangulo de la mesa por error", 2026-12-13.)
        for (int y = 0; y < lamp.h; y++) {
            for (int x = 0; x < lamp.w; x++) {
                int c = lamp.get(x, y);
                if (c == pink || c == edge || c == last) {
                    lamp.set(x, y, 0);
                }
            }
        }
        mesh.sprite(lamp, 400 * PX, tall, ZN + 5 * PX, 4 * PX, false);
        mesh.solid(391 * PX, tall, ZN + 3 * PX, 409 * PX, tall + 26 * PX, ZN + 7 * PX);
        mark(lamp);
    }

    /**
     * The bed (116 over 148, col 13), drawn x 418..446: its headboard y 170..181 (twelve rows, its top corners rounded)
     * over the mattress; the mattress with its pillow and blanket, its top y 182..214, its foot end 215..222 (half a
     * block high) with the bed's feet. The mattress as long as OMORI draws the bed on the floor, from the headboard's
     * foot line to the bed's feet (41 rows, 2.56 blocks: the blanket's plain rows 202..209 repeated to make the top's 33
     * up to it), so that the bed is the rectangle it is drawn (the user's "la cama se ha encogido bastante y ahora en
     * vez de ser rectangular es cuadrada", 2026-12-13: the first round laid it two blocks long, a block of the drawing
     * in the wall's row). The headboard a quarter of a block thick, standing on the mattress's top in slices of two rows
     * as wide as each is drawn, so that its rounded corners are steps of its own drawing and nothing is drawn round them
     * (the user's "los bordes iregulares del cabezero estan rodeados por una cuadricula irregular que no se ajusta a
     * ellos": the first round's box drew its top and sides whole), its own pink under the mattress's top.
     */
    void bed() {
        double x0 = 418 * PX, x1 = 446 * PX, headDeep = 0.25, high = 0.5;
        Img top = rows(g2, 418, 28, cat(seq(182, 210), seq(202, 210), seq(210, 215)));
        madeUp += 28 * 8;
        Img foot = g2.sub(418, 215, 28, 8);
        double z1 = ZN + headDeep + top.h * PX;
        mesh.shade = 1;
        mesh.box(x0, 0, ZN + headDeep, x1, high, z1, top, foot, null, column(foot, 1, 28, 8), column(foot, 1, 28, 8));
        mesh.solid(x0, 0, ZN + headDeep, x1, high, z1);
        Img head = g2.sub(418, 170, 28, 12);
        int wood = g2.get(430, 175);
        for (int r1 = head.h; r1 > 0; r1 -= 2) {
            int r0 = r1 - 2;
            Img band = head.sub(0, r0, head.w, 2);
            int[] b = band.bounds();
            Img face = band.sub(b[0], 0, b[2], 2);
            double bx0 = x0 + b[0] * PX, bx1 = bx0 + b[2] * PX, y0 = high + (head.h - r1) * PX;
            // (A step's top is the drawn rounding's own outline; the top band's, the wood.)
            mesh.box(bx0, y0, ZN, bx1, y0 + 2 * PX, ZN + headDeep, plain(b[2], 4, r0 == 0 ? wood : face.get(0, 0)), face, null, plain(4, 2, wood), plain(4, 2, wood));
        }
        madeUp += 28 * 12;
        mesh.box(x0, 0, ZN, x1, high, ZN + headDeep, plain(28, 4, wood), null, null, plain(4, 8, wood), plain(4, 8, wood));
        mesh.solid(x0, 0, ZN, x1, high + head.h * PX, ZN + headDeep);
        mark(418, 170, 446, 223);
    }

    /**
     * The desk (112 at (13, 9), its legs 144 in row 10): its cloth drawn y 289..320 over x 416..448, its legs y 320..327
     * (seven px: OMORI's low table): a top two px thick on four legs, the cloth's diamond on it, and the candle drawn on
     * the diamond (x 428..434, y 293..305: the same candle as the ones on the floor by the plants, lilac with its blue rim
     * and the white light of its flame) standing up on it, cut whole, by its colours against the cloth's (the user's "la
     * vela ... se ha recortado mal y se ha dejado el interior de su sprite en la mesa rompiendo el patron del pañuelo y
     * dejando la vela hueca", 2026-12-13: the first round cut its dark pixels only, as a sprout); the cloth made whole
     * under it: the diamond's inner pale pink where OMORI draws that inner diamond (|dx| + |dy| &lt;= 5 of its middle,
     * (431, 303): its lower half shows so), else what the cloth has nearest in that row.
     */
    void desk() {
        double top = 9 * PX, slab = 2 * PX, legTall = 7 * PX;
        Img cloth = rows(g2, 416, 32, cat(seq(289, 320), rep(319, 1)));
        int cx = 431, cy = 303, x0 = 428, y0 = 293, w = 7, h = 13;
        // (The cloth's colours: the table, the diamond's border and its fill, the inner diamond's two pinks.)
        java.util.Set<Integer> clothColours = new java.util.HashSet<>(java.util.List.of(g2.get(420, 300), g2.get(423, 303), g2.get(424, 303), g2.get(427, 303), g2.get(434, 304)));
        Img candle = new Img(w, h);
        boolean[][] isCandle = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int c = g2.get(x0 + x, y0 + y);
                if ((c >>> 24) >= 128 && !clothColours.contains(c)) {
                    candle.p[y * w + x] = c;
                    isCandle[y][x] = true;
                }
            }
        }
        // The cloth made whole under the candle, symmetric as OMORI draws it (about its middle column, x 431, and its
        // middle row, between 302 and 303: the user's "todavia se esta rompiendo el sprite del pañuelo que debe ser
        // simetrico y su borde rojo es cortado por una mancha blanca en el borde ya que la vela cubre esa parte en el
        // juego original", 2026-12-13; the second round took each row's nearest pixel, and the flame's white got into the
        // diamond's red border): each pixel under the candle from its mirror across the middle column, else across the
        // middle row, else from any pixel of the cloth as far from the middle (the diamond's rings run by |dx| + |dy|),
        // else the inner diamond's pale pink.
        int inner = g2.get(427, 303), repaired = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!isCandle[y][x]) {
                    continue;
                }
                int gx = x0 + x, gy = y0 + y;
                int fill = clothAt(2 * cx - gx, gy, isCandle, x0, y0, w, h);
                if (fill == 0) {
                    fill = clothAt(gx, 605 - gy, isCandle, x0, y0, w, h);
                }
                for (int yy = 289; yy < 321 && fill == 0; yy++) {
                    for (int xx = 416; xx < 448 && fill == 0; xx++) {
                        if (2 * Math.abs(xx - cx) + Math.abs(2 * yy - 605) == 2 * Math.abs(gx - cx) + Math.abs(2 * gy - 605)) {
                            fill = clothAt(xx, yy, isCandle, x0, y0, w, h);
                        }
                    }
                }
                cloth.set(gx - 416, gy - 289, fill == 0 ? inner : fill);
                repaired++;
            }
        }
        madeUp += repaired;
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
        // The candle a thing of the map, a pixel thick and turning to whoever looks (the user's "la vela [...] debe tener
        // solo una profundida de 1 pixel, seguir la camara del jugador"; HsMap.Thing.thin), standing on the desk's top:
        // its tile's ground raised the desk's 9 px for things (the map's "raised").
        // (Its picture one of the floor's candles, as the user asked: "la vela de la mesa de basil deberia ser
        // literalmente una de estas", 2026-12-13; OMORI's own drawing of it on the cloth, cut above, only tells where.)
        Img fc = floorCandle();
        // (A thing like the floor's candles in everything, their four px of thickness too: the user, 2026-12-14, "la de
        // la mesa tiene que tener el mismo diseño que las demas velas [...] que sean todas modelos 2d con profundidad".)
        plants.add(new Object[]{fc, cx - fc.w / 2, y0 + h - fc.h});
        raised.add(new int[]{cx / 32, (y0 + h - 1) / 32, 9});
        mark(416, 289, 448, 327);
    }

    /** A pixel of the desk's cloth, if not under the candle (its rect at (x0, y0), w by h, isCandle its pixels), else 0. */
    int clothAt(int gx, int gy, boolean[][] isCandle, int x0, int y0, int w, int h) {
        if (gx < 416 || gx >= 448 || gy < 289 || gy >= 321) {
            return 0;
        }
        if (gx >= x0 && gx < x0 + w && gy >= y0 && gy < y0 + h && isCandle[gy - y0][gx - x0]) {
            return 0;
        }
        return g2.get(gx, gy);
    }

    /**
     * The chair (113 at (14, 9)), facing the desk: its seat drawn x 456..468 (thirteen px: its top y 300..311 over its
     * front edge 311..313) on legs 313..318 (six px), its back the post x 467..471 on its east side (OMORI sees the near
     * post only). The seat a square board, eleven px a side (the user, 2026-12-14: "el asiento no debe ser rectangular
     * debe ser cuadrado haciendo mas pequeña la silla"), two px thick on four legs, its middle on the desk's (north to
     * south: "la silla debe estar centrada en comparacion a la posicion de la mesa"); over its east side the back, the
     * post's 4 px wide and the seat's depth, 14 px tall (a little taller than the seat is long), every face of it the
     * seat's own picture with its outermost pixels in the dark purple OMORI outlines the chair and the desk with
     * ("prueba a ponerle al respaldo la textura del asiento pero con los vertices coloreados con el morado
     * caracteristico de la silla o la mesa").
     */
    void chair() {
        double seatY = 0.5, seatThick = 2 * PX, side = 11 * PX, post = 4 * PX, backTall = 14 * PX;
        double x0 = 456 * PX, x1 = x0 + side, z0 = DESK_Z - side / 2, z1 = DESK_Z + side / 2;
        Img seat = g2.sub(456, 300, 13, 11), edge = g2.sub(456, 311, 13, 2);
        madeUp += 2 * 11 + 2 * 2;
        mesh.shade = 1;
        mesh.box(x0, seatY - seatThick, z0, x1, seatY, z1, Mesh.fit(seat.loose(), 11, 11), Mesh.fit(edge.loose(), 11, 2), column(edge, 6, 11, 2), column(edge, 6, 11, 2), column(edge, 6, 11, 2));
        Img leg = g2.sub(456, 313, 4, 5).loose();
        madeUp += 4 * 5 * 16;
        for (double x : new double[]{x0, x1 - post}) {
            for (double z : new double[]{z0, z1 - 0.25}) {
                mesh.box(x, 0, z, x + post, seatY - seatThick, z + 0.25, null, leg, leg, leg, leg);
            }
        }
        int purple = darkest(g2.sub(456, 300, 13, 18));
        Img back = seat.loose();
        mesh.box(x1 - post, seatY, z0, x1, seatY + backTall, z1, rim(Mesh.fit(back, 4, 11), purple), rim(Mesh.fit(back, 4, 14), purple), rim(Mesh.fit(back, 4, 14), purple),
                rim(Mesh.fit(back, 11, 14), purple), rim(Mesh.fit(back, 11, 14), purple));
        mesh.solid(x0, 0, z0, x1, seatY, z1);
        mesh.solid(x1 - post, seatY, z0, x1, seatY + backTall, z1);
        mark(456, 290, 471, 318);
    }

    /** The darkest colour drawn in a picture (OMORI's outline). */
    static int darkest(Img img) {
        int best = 0, least = Integer.MAX_VALUE;
        for (int c : img.p) {
            if ((c >>> 24) < 128) {
                continue;
            }
            int light = (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
            if (light < least) {
                least = light;
                best = c;
            }
        }
        return best;
    }

    /** A picture with its outermost pixels in one colour: a face's edges. */
    static Img rim(Img img, int argb) {
        Img o = img.copy();
        for (int x = 0; x < o.w; x++) {
            o.set(x, 0, argb);
            o.set(x, o.h - 1, argb);
        }
        for (int y = 0; y < o.h; y++) {
            o.set(0, y, argb);
            o.set(o.w - 1, y, argb);
        }
        return o;
    }

    void hangingPot() {
        double bottom = 2.5, cz = ZN + 0.5, cx = 432.5 * PX;
        Img pic = g2.sub(425, 136, 15, 16);
        pic.set(1, 4, 0);
        mesh.shade = 1;
        potted(pic, 11, cx, bottom, cz, 1);
        double rim = bottom + 11 * PX, strings = cz - 3 * PX;
        mesh.solid(425 * PX, bottom, cz - 7.5 * PX, 440 * PX, rim, cz + 7.5 * PX);
        Img thread = Img.flat(1, (int) Math.round((WALL - rim) * 16), g2.get(432, 50));
        madeUp += 3 * thread.h;
        for (int x : new int[]{428, 432, 436}) {
            mesh.sprite(thread, x * PX, rim, strings, PX, false);
            mesh.sprite(thread, x * PX, rim, strings, PX, true);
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
        // (Each thing drawn in those tiles its own: a pot, a candle, a jar; the user's "faltan por separar en modelos
        // individuales que esten pegados al suelo las plantas de la casa de basil", 2026-12-13.)
        for (Object[] piece : pieces(box.sub(b[0], b[1], b[2], b[3]))) {
            addPlant((Img) piece[0], tx * 32 + b[0] + (int) piece[1], ty * 32 + b[1] + (int) piece[2]);
        }
        mark(tx * 32, ty * 32, tx * 32 + 32, ty * 32 + 32 * rowsTall);
    }

    /**
     * A picture's objects: its eight-connected pieces, what hangs over a piece joined to it (a flame's spark, a sprout
     * over its pot), bits under 8 px left out (OMORI's sparkles drawn on the ground round the pots and candles: on a
     * thing that turns to whoever looks they would hang in the air beside it); each {its picture, dx, dy} in the picture.
     */
    static List<Object[]> pieces(Img pic) {
        int w = pic.w, h = pic.h;
        int[] part = new int[w * h];
        java.util.Arrays.fill(part, -1);
        List<List<Integer>> parts = new ArrayList<>();
        for (int p = 0; p < w * h; p++) {
            if (part[p] >= 0 || (pic.p[p] >>> 24) < 128) {
                continue;
            }
            List<Integer> o = new ArrayList<>();
            java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>(List.of(p));
            part[p] = parts.size();
            while (!q.isEmpty()) {
                int k = q.poll();
                o.add(k);
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}) {
                    int nx = k % w + d[0], ny = k / w + d[1];
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h || part[ny * w + nx] >= 0 || (pic.p[ny * w + nx] >>> 24) < 128) {
                        continue;
                    }
                    part[ny * w + nx] = parts.size();
                    q.add(ny * w + nx);
                }
            }
            parts.add(o);
        }
        // What hangs over a thing is part of it (a sprout over its pot, a flame over its candle: drawn a pixel or two
        // apart; four pixels at least), when within 3 px over it and inside its width but for 2 px; not what stands beside it.
        boolean joined = true;
        while (joined) {
            joined = false;
            for (int i = 0; i < parts.size() && !joined; i++) {
                for (int j = 0; j < parts.size() && !joined; j++) {
                    if (i == j || parts.get(i).size() < 4 || parts.get(j).isEmpty()) {
                        // (A sparkle of a pixel or two over a pot is not what hangs over it.)
                        continue;
                    }
                    int[] a = box(parts.get(i), w), b = box(parts.get(j), w);
                    if (a[3] < b[1] && b[1] - a[3] <= 4 && a[0] >= b[0] - 2 && a[2] <= b[2] + 2) {
                        parts.get(j).addAll(parts.get(i));
                        parts.get(i).clear();
                        joined = true;
                    }
                }
            }
        }
        for (int i = 0; i < parts.size(); i++) {
            if (parts.get(i).size() < 8) {
                parts.get(i).clear();
            }
        }
        List<Object[]> out = new ArrayList<>();
        for (List<Integer> o : parts) {
            if (o.isEmpty()) {
                continue;
            }
            int x0 = w, y0 = h, x1 = -1, y1 = -1;
            for (int p : o) {
                x0 = Math.min(x0, p % w);
                x1 = Math.max(x1, p % w);
                y0 = Math.min(y0, p / w);
                y1 = Math.max(y1, p / w);
            }
            Img piece = new Img(x1 - x0 + 1, y1 - y0 + 1);
            for (int p : o) {
                piece.p[(p / w - y0) * piece.w + p % w - x0] = pic.p[p];
            }
            out.add(new Object[]{piece, x0, y0});
        }
        return out;
    }

    /** A piece's bounds in its picture: {x0, y0, x1, y1}. */
    static int[] box(List<Integer> o, int w) {
        int[] b = {w, Integer.MAX_VALUE, -1, -1};
        for (int p : o) {
            b[0] = Math.min(b[0], p % w);
            b[2] = Math.max(b[2], p % w);
            b[1] = Math.min(b[1], p / w);
            b[3] = Math.max(b[3], p / w);
        }
        return b;
    }

    /**
     * A thing of the floor, standing where it is drawn unless its picture would turn into a wall: it turns to whoever
     * looks about its foot's middle, so every point w/2 + 1 px from that middle must be over the floor; the thing is
     * moved a pixel at a time away from the wall until so (the user's "ten en cuenta de colocar las plantas de manera
     * que no se metan dentro de las paredes", 2026-12-13).
     */
    void addPlant(Img pic, int left, int top) {
        double cx = left + pic.w / 2.0, cz = top + pic.h, r = pic.w / 2.0 + 1;
        int moved = 0;
        for (int n = 0; n < 48; n++) {
            boolean ok = true;
            for (int k = 0; k < 8 && ok; k++) {
                double a = k * Math.PI / 4, dx = Math.cos(a), dz = Math.sin(a);
                if (!floorPx(cx + r * dx, cz + r * dz)) {
                    cx -= dx;
                    cz -= dz;
                    moved++;
                    ok = false;
                }
            }
            if (ok) {
                break;
            }
        }
        if (moved > 0) {
            notes.add("the thing drawn at " + left + "," + top + " (" + pic.w + "x" + pic.h + ") moved " + moved + " px from a wall");
        }
        plants.add(new Object[]{pic, (int) Math.round(cx - pic.w / 2.0), (int) Math.round(cz - pic.h)});
    }

    /** Whether a point of the map (px) is over the room's floor. */
    boolean floorPx(double px, double pz) {
        int hx = (int) Math.floor(px / 8) - X0 * 4, hz = (int) Math.floor(pz / 8) - Y0 * 4;
        return hz >= 0 && hx >= 0 && hz < HZ && hx < HX && floorAt[hz][hx];
    }

    /** A candle of the floor (the first piece with a white flame at its top, no wider than 12 px), for the desk's. */
    Img floorCandle() {
        for (int[] t : new int[][]{{9, 6}, {13, 7}, {6, 10}, {13, 11}, {11, 6}, {6, 9}, {9, 11}, {12, 11}, {6, 8}, {14, 8}, {8, 11}, {11, 11}, {14, 10}}) {
            Img box = g2.sub(t[0] * 32, t[1] * 32, 32, 32);
            int[] b = box.bounds();
            if (b == null) {
                continue;
            }
            for (Object[] piece : pieces(box.sub(b[0], b[1], b[2], b[3]))) {
                Img p = (Img) piece[0];
                boolean flame = false;
                for (int x = 0; x < p.w; x++) {
                    int c = p.get(x, 0);
                    // (431's flames are a pale lilac.)
                    flame |= (c & 0xFFFFFF) == 0xFFFFFF || stage == 1 && (c >> 16 & 255) > 208 && (c >> 8 & 255) > 208 && (c & 255) > 208;
                }
                if (flame && p.w <= 12 && p.h >= 10) {
                    return p;
                }
            }
        }
        throw new IllegalStateException("no candle among the floor's things");
    }

    void plantsOnTheFloor() {
        if (stage == 2) {
            // (434's: two pots, the big plant fallen over in the corner, a small one by the way out.)
            plant(6, 9, 1, g2);
            plant(13, 10, 1, g2);
            plant(11, 11, 1, g2);
            Img box = g2.sub(6 * 32, 10 * 32, 64, 32);
            int[] b = box.bounds();
            addPlant(box.sub(b[0], b[1], b[2], b[3]), 6 * 32 + b[0], 10 * 32 + b[1]);
            mark(6 * 32, 10 * 32, 8 * 32, 11 * 32);
            return;
        }
        if (stage == 1) {
            for (int[] t : SPROUTS) {
                int before = plants.size();
                plant(t[0], t[1], 1, g3);
                soft.addAll(plants.subList(before, plants.size()));
            }
        }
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
            if (soft.contains(p)) {
                continue;
            }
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
        boolean furnished = stage < 2;
        if (furnished) {
            bookshelf();
            stove();
        }
        shelf(9);
        shelf(11);
        if (furnished) {
            dresser();
            bed();
            desk();
        }
        chair();
        if (furnished) {
            hangingPot();
        }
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
        if (stage == 2) {
            // (The mod keeps 98.json's cells there: what is gone is shut by the model, pit.)
            return;
        }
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
        data(assets, "98");
    }

    /** The same under another name (BasilStages: "98_s1", "98_s2"), from 98.json, which stays as it is. */
    JsonObject data(Path assets, String key) throws IOException {
        Path file = assets.resolve("headspace/" + key + ".json");
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/98.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Atlas atlas = new Atlas();
        List<int[]> things = new ArrayList<>();
        for (Object[] p : plants) {
            Img pic = (Img) p[0];
            things.add(new int[]{atlas.add(pic.hard().loose()), pic.w, pic.h, (int) p[1], (int) p[2], p.length > 3 ? (int) p[3] : DECOR});
        }
        atlas.pack(256);
        Img sheet = atlas.image();
        sheet.write(assets.resolve("textures/headspace/" + key + "_things.png"));
        JsonArray arr = new JsonArray();
        for (int[] t : things) {
            JsonArray a = new JsonArray();
            for (int v : new int[]{atlas.ax[t[0]], atlas.ay[t[0]], t[1], t[2], t[3], t[4], t[4] + t[2] - 1, t[1] / 2, t[5]}) {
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
        json.remove("hole");
        if (!hole.isEmpty()) {
            JsonArray gone = new JsonArray();
            for (double[] e : hole) {
                JsonArray a = new JsonArray();
                for (double v : e) {
                    a.add(v);
                }
                gone.add(a);
            }
            json.add("hole", gone);
        }
        json.remove("raised");
        if (!raised.isEmpty()) {
            JsonArray r = new JsonArray();
            for (int[] e : raised) {
                JsonArray a = new JsonArray();
                for (int v : e) {
                    a.add(v);
                }
                r.add(a);
            }
            json.add("raised", r);
        }
        JsonArray cells = json.getAsJsonArray("cells");
        StringBuilder row = new StringBuilder(cells.get(DOOR_Y).getAsString());
        row.setCharAt(DOOR_X, '.');
        cells.set(DOOR_Y, new com.google.gson.JsonPrimitive(row.toString()));
        Files.writeString(file, new Gson().toJson(json), StandardCharsets.UTF_8);
        System.out.println(file + ": " + things.size() + " things, atlas " + sheet.w + " x " + sheet.h + ", the door's tile (" + DOOR_X + "," + DOOR_Y + ") open");
        mesh.write(assets, key, 512);
        return json;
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
