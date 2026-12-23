import com.google.gson.Gson;
import com.google.gson.JsonArray;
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
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * The tree house on the ELEVATOR's highest deck (map 460) and its inside (map 462, "BS TREEHOUSE INTERIOR"), in 3D (the
 * user, 2026-12-22: "la casa del arbol no debe seguir la camara del jugador y se debe poder entrar a ella asique haz el
 * interior de la casa del arbol").
 *
 * <p>Outside, how OMORI's 64 x 122 px are read (16 px a block): its front wall under the roof's edge, standing at the south
 * side of its row of tiles; its roof, two slopes that OMORI draws going back 24 px up the screen (its depth), as steps;
 * the boards it stands on; under them the tree's leaves and its trunk, square slices as wide as each is drawn; the ladder
 * before it all, down to the deck. What OMORI never draws (its sides, its back) is its front's own boards.
 *
 * <p>Inside: the floor (rows 8 to 13) lies where it is drawn; the back wall (rows 1 to 7, a gable) stands sheer at the
 * foot of those rows, its door, its two windows (nothing behind them: the map's own backdrop), its clock and its cat flat
 * on it; the side walls, the front one and the slopes of the roof, which OMORI never draws, are that wall's own boards; the
 * workbench along the wall, the television, the low table are boxes with their drawn tops and fronts; what lies about
 * stands as it is drawn. Everything in OMORI's own static, its light and shade (its upper layers) baked in.
 *
 * <pre>TreeHouse &lt;omoriFiles&gt; &lt;outDir&gt; [assets write]</pre>
 */
final class TreeHouse {
    static final double PX = Mesh.PX;
    static final String TRAP = "BS_BasilDeathTrap";
    /** The room: its floor's tiles, its back wall's rows. */
    static final int X0 = 6, X1 = 13, Y0 = 8, Y1 = 13, WALL_Y0 = 1;
    /** Outside: the deck's height (blocks), the ladder's foot (z), the picture's left (map px), how deep the house is (px). */
    static final double DECK = 98, FRONT = 22;
    static final int LEFT = 704, DEEP = 26;

    // ---------------------------------------------------------------- outside

    /** The house alone, as the mod's flat thing had it (460's thing 64 x 122 at 704, 262): out of the map's tiles. */
    static Img house(Tmap m) {
        Img out = new Img(64, 128);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 2; x++) {
                for (String layer : m.layers.keySet()) {
                    long g = m.gid(layer, 22 + x, 8 + y);
                    if (g == 0 || layer.equals(m.collision) || !m.set(g).name().equals(TRAP)) {
                        continue;
                    }
                    int local = (int) (g - m.set(g).first());
                    int col = local % 32, row = local / 32;
                    if (col >= 20 && col <= 21 && row >= 21 && row <= 24) {
                        out.blit(m.tile(g), x * 32, y * 32);
                    }
                }
            }
        }
        return out;
    }

    static Mesh outside(Tmap m, Img pic, Img ground) {
        Mesh mesh = new Mesh(m.w, m.h);
        double x0 = LEFT * PX, z1 = FRONT - 5 * PX, z0 = z1 - DEEP * PX, y = DECK;
        int bottom = 128;
        // Rows of the picture (its top left at 704, 256): the platform's boards 80 to 87, the wall's foot over them.
        int boards = 79, boardsEnd = 88;
        // The deck's own ground under it, and its north side.
        // (Its boards as the renderer lays them on every raised tile: the map's plain one, "grass".)
        Img deck = ground.sub(16 * 32, 36 * 32, 32, 32).loose().tile(64, 32), rim = Tower.edge(m).tile(64, 16);
        mesh.floor(deck, 44, 20, DECK);
        mesh.shade = 0.7F;
        mesh.north(rim, 48, 20, DECK);
        mesh.shade = 0.5F;
        mesh.surf(deck, new double[]{44, DECK - 1, 22}, new double[]{PX, 0, 0}, new double[]{0, 0, -PX});
        mesh.shade = 1;
        mesh.solid(44, DECK - 1, 20, 48, DECK, 22);
        // The front wall: every row from the roof's front edge down, what is drawn see-through (the window, the door) dark.
        Img front = new Img(64, boards);
        int[] edge = new int[64];
        for (int x = 0; x < 64; x++) {
            // The roof's front edge: the lowest dark line of it, going down 1 px a column from (31, 30).
            edge[x] = Math.min(61, 31 + Math.abs(2 * x - 62) / 2);
        }
        for (int x = 4; x <= 59; x++) {
            for (int r = edge[x]; r < boards; r++) {
                int c = pic.get(x, r);
                front.set(x, r, (c >>> 24) < 128 ? 0xFF000000 : c);
            }
        }
        mesh.south(front.loose(), x0, z1, y + (bottom - 0) * PX);
        // Its boards for the sides and the back: a plain piece of the front, from its left of the window.
        Img plank = pic.sub(12, 66, 24, 12).loose();
        double wallTop = y + (bottom - 61) * PX, wallFoot = y + (bottom - boards) * PX;
        double wx0 = x0 + 4 * PX, wx1 = x0 + 60 * PX;
        mesh.shade = 0.82F;
        mesh.west(plank.tile(DEEP, boards - 61), wx0, z0, wallTop);
        mesh.east(plank.tile(DEEP, boards - 61), wx1, z1, wallTop);
        mesh.shade = 0.7F;
        Img back = new Img(64, boards);
        Img boardsAll = plank.tile(64, boards);
        for (int x = 4; x <= 59; x++) {
            for (int r = edge[63 - x]; r < boards; r++) {
                back.set(x, r, boardsAll.get(x, r));
            }
        }
        mesh.north(back.loose(), x0 + 64 * PX, z0, y + bottom * PX);
        // The roof: a step every two columns, as deep as the house and a little over its front and back; each slope's
        // picture is what OMORI draws of it, up the screen from its front edge.
        double rz0 = z0 - 2 * PX, rz1 = z1 + 2 * PX;
        int deep = DEEP + 4;
        for (int x = 0; x < 64; x += 2) {
            int row = Math.min(edge[Math.min(63, x)], edge[Math.min(63, x + 1)]);
            double top = y + (bottom - row + 4) * PX, low = top - 6 * PX;
            Img strip = new Img(2, deep);
            for (int j = 0; j < deep; j++) {
                for (int i = 0; i < 2; i++) {
                    // (From its front edge, row by row back: 24 rows drawn, then again.)
                    int c = pic.get(x + i, row - 5 - j % 18);
                    strip.set(i, deep - 1 - j, (c >>> 24) < 128 ? pic.get(20, 24) | 0xFF000000 : c);
                }
            }
            Img lip = new Img(2, 6);
            for (int j = 0; j < 6; j++) {
                for (int i = 0; i < 2; i++) {
                    int c = pic.get(x + i, row - 4 + j);
                    lip.set(i, j, (c >>> 24) < 128 ? 0xFF1E1E1E : c);
                }
            }
            Img side = strip.turn();
            mesh.shade = 1;
            mesh.box(x0 + x * PX, low, rz0, x0 + (x + 2) * PX, top, rz1, strip, lip, lip, fitted(side, deep, 6), fitted(side, deep, 6));
        }
        // The boards it stands on.
        Img board = pic.sub(1, boards, 61, boardsEnd - boards).loose();
        Img plain = board.sub(4, 0, 30, boardsEnd - boards).loose();
        mesh.shade = 1;
        mesh.box(x0 + PX, y + (bottom - boardsEnd) * PX, z0 - 2 * PX, x0 + 62 * PX, wallFoot, z1 + 2 * PX, plank.tile(61, DEEP + 4),
                board, plain.tile(61, boardsEnd - boards), plain.tile(DEEP + 4, boardsEnd - boards), plain.tile(DEEP + 4, boardsEnd - boards));
        // The leaves and the trunk under them: slices two rows high, as wide as they are drawn left of the ladder, and as much
        // to its right; as deep as wide, no more than the boards.
        int mid = 27;
        double cz = (z0 + z1) / 2;
        // (Its foot is drawn 10 px over the ladder's, being further back: here its narrowest slice comes five times more, so
        // that it stands on the deck.)
        int narrow = 0, least = 64;
        for (int r = boardsEnd; r < 118; r += 2) {
            int w = 0;
            for (int x = 0; x < 40; x++) {
                w += pic.opaque(x, r) || pic.opaque(x, r + 1) ? 1 : 0;
            }
            if (w <= least) {
                least = w;
                narrow = r;
            }
        }
        for (int at = boardsEnd; at < 128; at += 2) {
            int r = at <= narrow ? at : Math.max(narrow, at - 10);
            int a = 64;
            for (int x = 0; x < 40; x++) {
                if (pic.opaque(x, r) || pic.opaque(x, r + 1)) {
                    a = Math.min(a, x);
                }
            }
            if (a >= mid) {
                continue;
            }
            int half = mid - a, wide = 2 * half;
            Img face = new Img(wide, 2);
            for (int j = 0; j < 2; j++) {
                for (int i = 0; i < wide; i++) {
                    int c = pic.get(i < half ? a + i : a + wide - 1 - i, r + j);
                    face.set(i, j, (c >>> 24) < 128 ? 0xFF000000 : c);
                }
            }
            int d = Math.min(wide, DEEP);
            double sx0 = x0 + a * PX, top = y + (bottom - at) * PX;
            mesh.box(sx0, top - 2 * PX, cz - d * PX / 2, sx0 + wide * PX, top, cz + d * PX / 2, face.tile(wide, d), face, face, face.tile(d, 2), face.tile(d, 2));
        }
        // The ladder, from the door's sill down to the deck: OMORI's own, all its rungs (the user, 2026-12-23: "a la escalera de
        // manos de la casa del arbol le faltan escalones": cut out of the house's picture, those the tree darkens were lost).
        mesh.shade = 1;
        Tower.ladder(mesh, m, x0 + 48.5 * PX, y, FRONT - 2 * PX, 48);
        // In the way: the tree and its ladder, the house over them.
        mesh.solid(x0 + 0.75, y, z0, x0 + 3.5, y + (bottom - boardsEnd) * PX, FRONT);
        mesh.solid(x0, y + (bottom - boardsEnd) * PX, z0, x0 + 4, wallTop, FRONT);
        mesh.solid(x0 + 0.75, wallTop, z0, x0 + 3.25, y + (bottom - 34) * PX, z1);
        return mesh;
    }

    private static Img fitted(Img img, int w, int h) {
        return Mesh.fit(img.loose(), w, h);
    }

    // ---------------------------------------------------------------- inside

    final Tmap m;
    final Mesh mesh;
    /** All of it as OMORI draws it (without its collision layer, which this map calls otherwise). */
    final Img all;
    /** Each tileset tile's own pictures only: what a thing's shape is cut by. */
    final Img floor, wall, board;
    static final Set<Integer> BENCH = Set.of(24, 25, 27, 56, 57, 59, 244), TABLE = Set.of(239, 240, 271, 272), CARDS = Set.of(273, 274, 306),
            WALLS = Set.of(110, 111, 140, 141, 142, 143, 172, 173, 175, 28, 29, 30, 60, 61, 62, 86, 90, 122, 174, 206, 238), SCRAPS = Set.of(120, 156);

    interface Which {
        boolean of(String set, int local, int y);
    }

    TreeHouse(Tmap m) {
        this.m = m;
        mesh = new Mesh(m.w, m.h);
        all = only((set, n, y) -> true, true);
        floor = only((set, n, y) -> y >= Y0 && (Set.of(14, 15, 16, 46, 47, 48, 78, 79, 80).contains(n) || SCRAPS.contains(n)), true);
        wall = only((set, n, y) -> y < Y0 && WALLS.contains(n), true);
        board = only((set, n, y) -> n == 110, true).sub(6 * 32, 5 * 32, 32, 32).loose();
    }

    /** The map's picture of those tiles alone; with its shade over them, or only their shape. */
    Img only(Which which, boolean shaded) {
        Img out = new Img(m.w * 32, m.h * 32);
        out.sx = out.sy = 0;
        for (String layer : m.layers.keySet()) {
            if (layer.toLowerCase().contains("coll")) {
                continue;
            }
            for (int y = 0; y < m.h; y++) {
                for (int x = 0; x < m.w; x++) {
                    long g = m.gid(layer, x, y);
                    if (g == 0 || m.set(g).name().equals("FA_CHURCH")) {
                        continue;
                    }
                    int local = (int) (g - m.set(g).first());
                    boolean shade = layer.startsWith("Upper");
                    if (!shade && !which.of(m.set(g).name(), local, y) || shade && !shaded) {
                        continue;
                    }
                    Img tile = m.tile(g);
                    for (int p = 0; p < 32 * 32; p++) {
                        int px = x * 32 + p % 32, py = y * 32 + p / 32;
                        // (The shade only on what is there: not in its windows.)
                        if (!shade || out.opaque(px, py)) {
                            out.set(px, py, Img.over(out.get(px, py), tile.p[p]));
                        }
                    }
                }
            }
        }
        return out;
    }

    /** A thing cut out of the map: those tiles' pixels, and where they are (map px). */
    Img cut(Set<Integer> tiles, int tx0, int ty0, int tx1, int ty1) {
        Img it = only((set, n, y) -> tiles.contains(n), true);
        Img box = new Img(m.w * 32, m.h * 32);
        box.sx = box.sy = 0;
        for (int y = ty0 * 32; y < ty1 * 32 + 32; y++) {
            for (int x = tx0 * 32; x < tx1 * 32 + 32; x++) {
                box.set(x, y, it.get(x, y));
            }
        }
        int[] b = box.bounds();
        return box.sub(b[0], b[1], b[2], b[3]);
    }

    /** A box of it: its first rows its top (over and over to its depth), the others its front, standing where they are drawn. */
    void block(Img pic, int topRows, int deep, double lift) {
        int tall = pic.h - topRows;
        double x0 = pic.sx * PX, z1 = (pic.sy + pic.h) * PX + lift, y0 = lift, y1 = y0 + tall * PX, z0 = z1 - deep * PX;
        Img front = pic.sub(0, topRows, pic.w, tall), top = pic.sub(0, 0, pic.w, topRows).loose();
        Img lid = new Img(pic.w, deep);
        for (int j = 0; j < deep; j++) {
            for (int i = 0; i < pic.w; i++) {
                lid.set(i, deep - 1 - j, top.get(i, topRows - 1 - j % topRows));
            }
        }
        Img solid = front.onto(0);
        mesh.shade = 1;
        mesh.box(x0, y0, z0, x0 + pic.w * PX, y1, z1, lid.onto(0), front.onto(0), solid.loose(), solid.loose().tile(deep, tall), solid.loose().tile(deep, tall));
        mesh.solid(x0, y0, z0, x0 + pic.w * PX, y1, z1);
    }

    /** It standing as drawn, a little thick, its feet at a height over the floor. */
    void prop(Img pic, double y0, double z) {
        mesh.shade = 1;
        mesh.sprite(pic, (pic.sx + pic.w / 2.0) * PX, y0, z, 3 * PX, false);
    }

    /** So many half blocks in from a side wall, how high the roof is there (blocks). */
    static double roof(int k) {
        return Math.min(14, 8 + (k + 1) * 0.5);
    }

    void inside() {
        double zn = 2 * Y0, zs = 2 * Y1 + 2, xw = 2 * X0, xe = 2 * X1 + 2;
        mesh.floorHere(floor.sub(X0 * 32, Y0 * 32, (X1 - X0 + 1) * 32, (Y1 - Y0 + 1) * 32), 0);
        mesh.solid(xw, -1, zn, xe, 0, zs);
        // The back wall, and its boards out to the roof's steps past its slopes.
        int wide = (X1 - X0 + 1) * 32, tall = (Y0 - WALL_Y0) * 32;
        Img back = wall.sub(X0 * 32, WALL_Y0 * 32, wide, tall), boards = board.tile(wide, tall), far = new Img(wide, tall);
        for (int x = 0; x < wide; x++) {
            int k = Math.min(x, wide - 1 - x) / 8, from = tall - (int) Math.round(roof(k) * 16);
            for (int y = Math.max(0, from); y < tall; y++) {
                far.set(x, y, boards.get(x, y));
                boolean slope = y < 96 && Math.min(x, wide - 1 - x) < 96 - y;
                if (slope && !back.opaque(x, y)) {
                    back.set(x, y, boards.get(x, y));
                }
            }
        }
        for (int k = 0; k < back.p.length; k++) {
            // (Thinly drawn, the little window's frame and its leaves: there all the same.)
            back.p[k] = (back.p[k] >>> 24) < 24 ? 0 : Img.over(0xFF000000, back.p[k]);
        }
        mesh.south(back, xw, zn, 14);
        // The front one, never drawn.
        mesh.shade = 0.7F;
        mesh.north(far.flipX().loose(), xe, zs, 14);
        mesh.shade = 0.82F;
        mesh.east(board.tile((int) (zs - zn) * 16, 8 * 16 + 8), xw, zs, 8.5);
        mesh.west(board.tile((int) (zs - zn) * 16, 8 * 16 + 8), xe, zn, 8.5);
        int steps = (int) (xe - xw) * 2, dz = (int) (zs - zn) * 16;
        for (int k = 0; k < steps; k++) {
            int in = Math.min(k, steps - 1 - k);
            double x = xw + k * 0.5, top = roof(in);
            mesh.shade = 0.6F;
            // (Facing down.)
            mesh.surf(board.tile(8, dz), Mesh.v(x, top, zs), Mesh.v(PX, 0, 0), Mesh.v(0, 0, -PX));
            mesh.solid(x, top, zn, x + 0.5, top + 0.5, zs);
            if (in > 0 && roof(in) > roof(in - 1)) {
                mesh.shade = 0.7F;
                if (k < steps / 2) {
                    mesh.east(board.tile(dz, 8), x, zs, top);
                } else {
                    mesh.west(board.tile(dz, 8), x + 0.5, zn, top);
                }
            }
        }
        // Its walls stop whoever is in it; the door's a doorway a tile deep, dark on its sides.
        mesh.solid(xw - 1, 0, zn, xw, 14, zs);
        mesh.solid(xe, 0, zn, xe + 1, 14, zs);
        mesh.solid(xw, 0, zs, xe, 14, zs + 1);
        mesh.solid(xw, 0, zn - 1, 14, 14, zn);
        mesh.solid(16, 0, zn - 1, xe, 14, zn);
        mesh.solid(14, 2, zn - 1, 16, 14, zn);
        furniture(zn);
    }

    void furniture(double zn) {
        // The workbench along the wall: its first ten rows its top.
        Img bench = cut(BENCH, 9, 7, 13, 8);
        block(bench, 10, (bench.sy + bench.h) - Y0 * 32, 0);
        double high = (bench.h - 10) * PX, benchFront = (bench.sy + bench.h) * PX;
        // On it: the toaster (its rows from the front of the bench's top back), the one-eyed toy with its legs over its edge.
        Img toaster = cut(Set.of(22), 9, 7, 9, 7);
        double tz = benchFront - 3 * PX;
        Img lid = toaster.sub(0, 0, toaster.w, 4).loose(), body = toaster.sub(0, 4, toaster.w, toaster.h - 4);
        mesh.shade = 1;
        mesh.box(toaster.sx * PX, high, tz - 9 * PX, (toaster.sx + toaster.w) * PX, high + body.h * PX, tz, lid.onto(0).tile(toaster.w, 9), body.onto(0),
                body.onto(0).loose(), body.onto(0).loose(), body.onto(0).loose());
        Img toy = cut(Set.of(23, 55), 11, 7, 11, 8);
        prop(toy, (bench.sy + bench.h - toy.sy - toy.h) * PX, benchFront + 2 * PX);
        // The television before it: its aerial over it.
        Img tv = cut(Set.of(116), 12, 8, 12, 8);
        int aerial = 6;
        Img ears = tv.sub(0, 0, tv.w, aerial);
        Img box = tv.sub(0, aerial, tv.w, tv.h - aerial);
        block(box, 6, 14, 0);
        prop(ears, (box.h - 6) * PX, (tv.sy + tv.h - 7) * PX);
        // What leans on the bench: a bat, its ball by it.
        Img bat = cut(Set.of(117, 149), 13, 7, 13, 8);
        prop(bat, 0, (bat.sy + bat.h) * PX);
        // The low table, on its four legs; the cards on it, flat.
        Img table = m.layers.isEmpty() ? null : cut(union(TABLE, CARDS), 9, 10, 10, 11);
        Img shape = cut(TABLE, 9, 10, 10, 11);
        int legs = 7, front = 6, top = shape.h - legs - front;
        double x0 = shape.sx * PX, x1 = x0 + shape.w * PX, z1 = (shape.sy + shape.h) * PX, z0 = z1 - top * PX, y1 = (legs + front) * PX, y0 = legs * PX;
        Img apron = table.sub(0, top, shape.w, front).onto(0);
        mesh.shade = 1;
        mesh.box(x0, y0, z0, x1, y1, z1, table.sub(0, 0, shape.w, top).onto(0), apron, apron.loose(), apron.loose().tile(top, front), apron.loose().tile(top, front));
        Img leg = shape.sub(1, top + front, 3, legs).onto(0).loose();
        for (double lx : new double[]{x0 + PX, x1 - 4 * PX}) {
            for (double lz : new double[]{z0 + PX, z1 - 4 * PX}) {
                mesh.box(lx, 0, lz, lx + 3 * PX, y0, lz + 3 * PX, null, leg, leg, leg, leg);
            }
        }
        mesh.solid(x0, 0, z0, x1, y1, z1);
        // What lies about, each standing where it is drawn.
        for (int[] t : new int[][]{{157, 6, 9}, {92, 13, 10}, {84, 12, 11}, {88, 6, 13}, {180, 12, 13}}) {
            Img it = cut(Set.of(t[0]), t[1], t[2], t[1], t[2]);
            for (Object[] piece : t[0] == 157 ? BasilHouse.pieces(it) : List.<Object[]>of(new Object[]{it, 0, 0})) {
                Img p = (Img) piece[0];
                int px = it.sx + (int) piece[1], py = it.sy + (int) piece[2];
                Img placed = p.loose();
                mesh.shade = 1;
                mesh.sprite(placed, (px + p.w / 2.0) * PX, 0, (py + p.h) * PX - PX, 3 * PX, false);
            }
            mesh.solid(it.sx * PX, 0, (it.sy + it.h) * PX - 0.25, (it.sx + it.w) * PX, 1, (it.sy + it.h) * PX);
        }
    }

    static Set<Integer> union(Set<Integer> a, Set<Integer> b) {
        Set<Integer> out = new java.util.HashSet<>(a);
        out.addAll(b);
        return out;
    }

    // ---------------------------------------------------------------- the mod's data

    /** OMORI's own words, one after the other each time a thing is used (basils_deathtrap): first, second, from then on. */
    static final int[][] SAYS = {
            {8, 7, 160, 172, 166}, {9, 7, 161, 173, 167}, {11, 7, 162, 174, 168}, {12, 11, 162, 174, 168}, {13, 10, 162, 174, 168},
            {12, 13, 162, 174, 168}, {13, 12, 162, 174, 168}, {9, 10, 163, 169, 175}, {6, 13, 165, 177, 171}, {6, 9, 162, 174, 168},
            {13, 8, 163, 175, 169}, {12, 8, 164, 176, 170}};

    static void data(Path assets, Tmap m, Img things, Mesh out, TreeHouse in) throws IOException {
        Seams.count(out, "460", 12);
        Seams.count(in.mesh, "462", 12);
        out.write(assets, "460", 512);
        in.mesh.write(assets, "462", 512);
        // 460: the house a model, no longer one of its things; its way in, at its ladder, opened to be used.
        Path file = assets.resolve("headspace/460.json");
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray kept = new JsonArray();
        json.getAsJsonArray("things").forEach(t -> {
            JsonArray a = t.getAsJsonArray();
            if (a.get(4).getAsInt() != LEFT || a.get(5).getAsInt() != 262) {
                kept.add(a);
            }
        });
        json.add("things", kept);
        json.add("builtArea", array(22, 10, 23, 10));
        Path floors = assets.resolve("textures/headspace/460.png");
        Img ground = Img.read(floors);
        Tower.data(json, m, ground);
        ground.write(floors);
        JsonArray doors = new JsonArray();
        doors.add(array(22, 10, 8));
        doors.add(array(23, 10, 8));
        json.add("doors", doors);
        JsonArray cells = json.getAsJsonArray("cells");
        StringBuilder row = new StringBuilder(cells.get(10).getAsString());
        row.setCharAt(23, '.');
        cells.set(10, new JsonPrimitive(row.toString()));
        for (var t : json.getAsJsonArray("transfers")) {
            if (t.getAsJsonObject().get("map").getAsInt() == 462) {
                t.getAsJsonObject().addProperty("x0", 22);
            }
        }
        Files.writeString(file, new Gson().toJson(json), StandardCharsets.UTF_8);
        // 462.
        JsonObject room = new JsonObject();
        room.addProperty("id", 462);
        room.addProperty("width", in.m.w);
        room.addProperty("height", in.m.h);
        room.addProperty("atlasWidth", 16);
        room.addProperty("atlasHeight", 16);
        room.addProperty("built", true);
        JsonArray walked = new JsonArray(), levels = new JsonArray(), kinds = new JsonArray();
        for (int y = 0; y < in.m.h; y++) {
            StringBuilder c = new StringBuilder();
            for (int x = 0; x < in.m.w; x++) {
                c.append(x < X0 || x > X1 || y < Y0 - 1 || y > Y1 ? ' ' : y < Y0 ? 'o' : '.');
            }
            walked.add(c.toString());
            levels.add("0".repeat(in.m.w));
            kinds.add(".".repeat(in.m.w));
        }
        room.add("cells", walked);
        room.add("levels", levels);
        room.add("kinds", kinds);
        room.add("edges", new JsonArray());
        room.add("things", new JsonArray());
        room.add("transfers", JsonParser.parseString("[{\"x0\":7,\"x1\":7,\"y0\":7,\"y1\":7,\"map\":460,\"tx\":23,\"ty\":12,\"dir\":2,\"face\":8,\"name\":\"Lake\"}]"));
        room.addProperty("bgm", "bs_loop4");
        Files.writeString(assets.resolve("headspace/462.json"), new Gson().toJson(room), StandardCharsets.UTF_8);
        new Img(16, 16).write(assets.resolve("textures/headspace/462_things.png"));
        // Its events, a place inside the ELEVATOR's.
        Path insides = assets.resolve("blackspace/insides.json");
        JsonArray places = JsonParser.parseString(Files.readString(insides, StandardCharsets.UTF_8)).getAsJsonArray(), now = new JsonArray();
        places.forEach(p -> {
            if (p.getAsJsonObject().get("map").getAsInt() != 462) {
                now.add(p);
            }
        });
        JsonObject place = JsonParser.parseString("{\"map\":462,\"parent\":460,\"x\":7,\"y\":8,\"dir\":2,\"name\":\"Tree House\","
                + "\"parallax\":{\"name\":\"parallax_reflect\",\"sx\":1,\"sy\":0},\"hands\":[]}").getAsJsonObject();
        JsonArray events = new JsonArray();
        for (int[] s : SAYS) {
            // (One each time in turn, the last again after that: BlackSpaceSequence's counter, one of its own each.)
            JsonObject e = says(s[2], s[3], s[4]);
            e.addProperty("counter", 4620 + events.size());
            e.addProperty("x", s[0]);
            e.addProperty("y", s[1]);
            e.addProperty("name", "Tree House " + s[2] + " " + s[0] + "," + s[1]);
            e.addProperty("trigger", 0);
            e.addProperty("solid", true);
            if (s[0] == 9 && s[1] == 10) {
                e.add("hitbox", array(0, 0, 1, 1));
            }
            events.add(e);
        }
        place.add("events", events);
        now.add(place);
        Files.writeString(insides, new com.google.gson.GsonBuilder().disableHtmlEscaping().create().toJson(now), StandardCharsets.UTF_8);
    }

    private static JsonObject says(int... messages) {
        JsonObject o = new JsonObject();
        JsonArray lines = new JsonArray();
        for (int message : messages) {
            JsonArray line = new JsonArray();
            line.add("");
            line.add("blackspace.omori.basils_deathtrap.message_" + message);
            lines.add(line);
        }
        o.add("lines", lines);
        return o;
    }

    private static JsonArray array(int... v) {
        JsonArray a = new JsonArray();
        for (int i : v) {
            a.add(i);
        }
        return a;
    }

    static void views(Mesh mesh, Path file, double[][] eyes) throws IOException {
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (double[] v : eyes) {
            names.add(java.util.Arrays.toString(v));
            shots.add(View.look(mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], v[5], 640, 400));
        }
        View.sheet(file, 3, names, shots);
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), dir = Path.of(args[1]);
        Path assets = Path.of(args.length > 2 ? args[2] : "src/main/resources/assets/omori");
        Tmap deck = Tmap.load(dl, "460");
        Img pic = house(deck), ground = Img.read(assets.resolve("textures/headspace/460.png"));
        Mesh out = outside(deck, pic, ground);
        Tower.build(out, deck, JsonParser.parseString(Files.readString(assets.resolve("headspace/460.json"))).getAsJsonObject(), ground);
        TreeHouse in = new TreeHouse(Tmap.load(dl, "462"));
        in.inside();
        if (args.length > 3 && args[3].equals("write")) {
            data(assets, deck, pic, out, in);
            return;
        }
        Files.createDirectories(dir);
        pic.write(dir.resolve("house.png"));
        views(out, dir.resolve("outside.png"), new double[][]{{46, 101, 31, 180, 0, 60}, {53, 102, 28, 130, 5, 60}, {39, 100, 27, 230, -5, 60},
                {46, 99.6, 26, 180, -25, 70}, {46, 105, 14, 0, 10, 60}, {52, 108, 26, 125, 35, 50}});
        // (The decks' tops, which the renderer draws, laid here only to look at the whole.)
        JsonObject plan = JsonParser.parseString(Files.readString(assets.resolve("headspace/460.json"))).getAsJsonObject();
        for (int y = 0; y < deck.h; y++) {
            for (int x = 0; x < deck.w; x++) {
                int level = Tower.level(plan, x, y);
                if (level > 0) {
                    out.shade = 1;
                    out.floor(ground.sub(16 * 32, 36 * 32, 32, 32).loose(), 2 * x, 2 * y, 2 * level);
                    out.south(Tower.edge(deck), 2 * x, 2 * y + 2, 2 * level);
                }
            }
        }
        views(out, dir.resolve("tower.png"), new double[][]{{60, 3, 158, 180, -12, 80}, {61, 3, 112, 180, -35, 80}, {110, 60, 150, 140, 15, 70}, {47, 38, 98, 180, -10, 80},
                {47, 38, 82.6, 180, 0, 80}, {42, 60, 74, 180, 10, 70}, {-40, 30, 60, 270, 0, 80}, {60, 1.6, 106, 180, 5, 70}, {40, 60, -40, 0, 10, 80}});
        views(in.mesh, dir.resolve("inside.png"), new double[][]{{20, 1.62, 27, 180, -10, 80}, {20, 1.62, 23, 180, 5, 70}, {14, 1.62, 26, 220, 8, 70},
                {26, 1.62, 26, 140, 8, 70}, {20, 1.62, 17.6, 0, 0, 80}, {15, 1.62, 19, 180, 0, 70}, {20, 5, 27, 180, 25, 80}, {20, 1.62, 22, 180, -60, 80}, {24, 1.62, 20, 200, 25, 60}});
        System.out.println(out.quads.size() + " + " + in.mesh.quads.size() + " quads");
    }
}
