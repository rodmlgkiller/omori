import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;

/**
 * What holds up the decks of the ELEVATOR (map 460) and what joins them (the user, 2026-12-23: "las vigas de metal que sujetan
 * la structura [...] deben estar debajo de ellas conectandolas al suelo [...] extender tambien la textura de agua para que
 * cubra todos los cimientos [...] que las plataformas esten cubiertas por abajo [...] remplazar las escaleras de manos blancas
 * por la escalera del juego original pasada a sprite 3d").
 *
 * <p>How OMORI's picture is read: the scaffolding (FA_Church 190, over and over) that goes on down the screen from a deck's
 * south edge is a tower under that edge: here a square one of a tile, its four sides that picture, from under the deck down
 * into the water. OMORI sees only the front ones; the same stand under each deck's north side. The water (BS_BasilDeathTrap
 * 289), which OMORI lays only round the first platform, goes on under everything and further out. A deck's edge is OMORI's own
 * (the upper half of FA_Church 187), its underside its floor's boards in shade. The ladders are OMORI's (BS_BasilDeathTrap 9,
 * its top, and 41, over and over), standing up as things do.
 */
final class Tower {
    static final int T = 32, WATER = 289, OUT = 32;
    static final double PX = Mesh.PX;
    /** The tile over each of OMORI's scaffoldings. */
    static final int[][] FEET = {{15, 14}, {18, 15}, {20, 15}, {21, 15}, {26, 15}, {27, 15}, {31, 14}, {17, 28}, {18, 29}, {26, 29}, {27, 27},
            {10, 41}, {11, 41}, {15, 41}, {18, 41}, {26, 41}, {27, 40}, {20, 52}, {26, 52}, {27, 52}, {31, 52}, {38, 52}, {40, 52}};
    /** A tile of the ground's picture that is never seen as ground (the tree house's): where the decks' edge is kept. */
    static final int EDGE_X = 22, EDGE_Y = 10;

    private Tower() {
    }

    static int level(JsonObject json, int x, int y) {
        JsonArray rows = json.getAsJsonArray("levels");
        return y < 0 || y >= rows.size() || x < 0 || x >= rows.get(y).getAsString().length() ? 0 : rows.get(y).getAsString().charAt(x) - '0';
    }

    static char cell(JsonObject json, String rows, int x, int y) {
        return json.getAsJsonArray(rows).get(y).getAsString().charAt(x);
    }

    /** The ladder, tall px from its foot: OMORI's body over and over, its rounded top at its end. */
    static Img ladder(Tmap m, int tall) {
        Img top = m.tile(TreeHouse.TRAP, 9), body = m.tile(TreeHouse.TRAP, 41);
        int[] b = top.bounds(), c = body.bounds();
        Img out = new Img(Math.max(b[0] + b[2], c[0] + c[2]) - Math.min(b[0], c[0]), tall);
        int left = Math.min(b[0], c[0]);
        out.blit(top.sub(left, b[1], out.w, b[3]), 0, 0);
        for (int y = b[3]; y < tall; y += T) {
            out.blit(body.sub(left, 0, out.w, T), 0, y);
        }
        return out;
    }

    /** It standing, its foot's middle at (x, y, z): a tile's height at a time (the same pictures again). */
    static void ladder(Mesh mesh, Tmap m, double x, double y, double z, int tall) {
        Img all = ladder(m, tall);
        int top = m.tile(TreeHouse.TRAP, 9).bounds()[3];
        for (int r = 0; r < tall; ) {
            int h = Math.min(r == 0 ? top : T, tall - r);
            mesh.sprite(all.sub(0, r, all.w, h), x, y + (tall - r - h) * PX, z, 2 * PX, false);
            r += h;
        }
    }

    /** OMORI's edge of a deck: a block tall. */
    static Img edge(Tmap m) {
        return m.tile("FA_Church", 187).sub(0, 0, T, 16).onto(0).loose();
    }

    static void build(Mesh mesh, Tmap m, JsonObject json, Img ground) {
        JsonArray grass = json.getAsJsonArray("grass");
        Img boards = ground.sub(grass.get(0).getAsInt() * T, grass.get(1).getAsInt() * T, T, T).loose(), beam = m.tile("FA_Church", 190).hard(),
                water = m.tile(TreeHouse.TRAP, WATER);
        int under = 0, wet = 0, ladders = 0;
        for (int y = -OUT; y < m.h + OUT; y++) {
            for (int x = -OUT; x < m.w + OUT; x++) {
                boolean in = x >= 0 && y >= 0 && x < m.w && y < m.h;
                int level = in ? level(json, x, y) : 0;
                if (level > 0 && !(y == EDGE_Y && x >= EDGE_X && x <= EDGE_X + 1)) {
                    // Under the deck.
                    mesh.shade = 0.5F;
                    mesh.surf(boards, Mesh.v(2 * x, 2 * level - 1, 2 * y + 2), Mesh.v(PX, 0, 0), Mesh.v(0, 0, -PX));
                    under++;
                }
                if (!in || level > 0 || y < 68 && cell(json, "cells", x, y) == '#') {
                    // The water, wherever the map has none of its own nor anything lying on it.
                    mesh.shade = 1;
                    Quad q = mesh.quad(water, Mesh.v(2 * x, 0, 2 * y), Mesh.v(2 * x, 0, 2 * y + 2), Mesh.v(2 * x + 2, 0, 2 * y + 2), Mesh.v(2 * x + 2, 0, 2 * y), 0, 0, T, T);
                    q.moving = 0;
                    wet++;
                }
                if (in && y > 0 && cell(json, "kinds", x, y) == 'l' && level(json, x, y - 1) > level) {
                    mesh.shade = 1;
                    ladder(mesh, m, 2 * x + 15.5 * PX, 2 * level, 2 * y + 1.5 * PX, (level(json, x, y - 1) - level) * T + 14);
                    ladders++;
                }
            }
        }
        List<int[]> feet = new ArrayList<>();
        for (int[] f : FEET) {
            int level = level(json, f[0], f[1]);
            if (level == 0) {
                throw new IllegalStateException("no deck over a scaffolding at " + f[0] + ", " + f[1]);
            }
            feet.add(f);
            int back = f[1];
            while (level(json, f[0], back - 1) == level && cell(json, "kinds", f[0], back - 1) != 'l') {
                back--;
            }
            if (f[1] - back > 1) {
                feet.add(new int[]{f[0], back});
            }
        }
        for (int[] f : feet) {
            int tall = (2 * level(json, f[0], f[1]) - 1) * 16;
            Img side = beam.tile(T, tall);
            double x = 2 * f[0], z = 2 * f[1], y = tall * PX;
            mesh.shade = 1;
            mesh.south(side, x, z + 2, y);
            mesh.shade = 0.7F;
            mesh.north(side, x + 2, z, y);
            mesh.shade = 0.82F;
            mesh.west(side, x, z, y);
            mesh.east(side, x + 2, z + 2, y);
        }
        mesh.shade = 1;
        System.out.println("460: " + feet.size() + " scaffoldings (" + FEET.length + " OMORI's), " + under + " tiles under the decks, " + wet + " of water, " + ladders + " ladders");
    }

    /** The map's data: what is the model's now out of its things; its decks' edge in its ground's picture. */
    static void data(JsonObject json, Tmap m, Img ground) {
        JsonArray kept = new JsonArray();
        int gone = 0;
        for (var t : json.getAsJsonArray("things")) {
            JsonArray a = t.getAsJsonArray();
            if (a.get(2).getAsInt() == T && a.get(3).getAsInt() > 500) {
                gone++;
            } else {
                kept.add(a);
            }
        }
        if (gone != FEET.length) {
            throw new IllegalStateException(gone + " scaffoldings among the things");
        }
        json.add("things", kept);
        json.remove("ladder");
        JsonArray wall = new JsonArray();
        wall.add(EDGE_X);
        wall.add(EDGE_Y);
        json.add("wall", wall);
        // (A deck's side is a tile's picture on a block's height: each of its rows twice.)
        Img edge = edge(m);
        for (int y = 0; y < T; y++) {
            for (int x = 0; x < T; x++) {
                ground.set(EDGE_X * T + x, EDGE_Y * T + y, edge.get(x, y / 2));
            }
        }
    }
}
