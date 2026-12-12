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
import java.util.Set;

/**
 * The OLD SHOE's clearing (OMORI's map 97, "Path to Basil II": the ring pond, the pink island, BASIL's shoe house, the
 * path out south) as the inside of the mound before it (map 96, BasilMound): the user's "tambien debes hacer el
 * interior, se debe entender como una cueva asique dibujalo con una cupula de tierra con menos brillo y rayos de luz en
 * algunas partes con la salida de la cueva en oscuro desde dentro [...] y que el zapato ya no siga la camara del
 * jugador" (2026-12-12, with OMORI's picture of the map).
 *
 * What OMORI draws that says it is a dim place with light falling in: its layer "ABOVE ALL - II", a shade of black at
 * alpha 0x4D (general_use 224) over the whole map, with columns where the shade is thinner or gone (225, a column of
 * light; 227, its lower end fading) and patches of thinner shade on the ground (257, 484, 256: pools of light). The
 * map's tiles, trees and flowers stay the mod's own (drawn by its tile engine, dimmed by the json's "tint", OMORI's
 * 1 - 0x4D/255); this model adds, over and round them:
 * <ul>
 * <li>the dome: a ceiling of the mod's earth picture (textures/headspace/earth.png, OMORI's Terrain stripes, what the
 * mod shows under its maps), stepped a block at a time from CMIN blocks at the map's sides to CMAX over the clearing,
 * its shell a block thick, walled down to the ground all round the map's edge (the map's outermost blocks);</li>
 * <li>the beams: where OMORI's column of light ends (227), a square shaft of light two blocks wide standing on that
 * tile up to a hole in the dome, see-through (HsBuilt.glow: as bright as drawn whatever the tint), its picture the
 * column's own alpha turned into light (the thinner the shade, the brighter);</li>
 * <li>the pools: where OMORI thins the shade on the ground, the ground's own picture again, a hair over it, at the
 * brightness the shade lets through: at full brightness where OMORI's shade is gone;</li>
 * <li>the way out: the path's last tiles darkening to OMORI's dark (DW_VastForest 78, the same the way in is drawn
 * with outside) into a dark opening in the south wall where OMORI's transfer is;</li>
 * <li>the shoe: no longer a picture turned to whoever looks, a body as deep as a shoe is long is wide (SHOE_DEPTH),
 * in slices two rows of its picture tall, each as wide as the picture is there (ChurchOut.lathe's way): its picture
 * on its south side, its other sides each row's own pink with nothing of what is drawn on it, as the church's statues
 * (the user's rule for figures); its door, the way into BASIL's house, in a niche a block deep where OMORI's transfer
 * tile is, so that one walks in to it.</li>
 * </ul>
 */
final class BasilCave {
    static final String E = "e", L2 = "GROUND - II", L3 = "GROUND- III", L4 = "GROUND- IV", L6 = "ABOVE ALL - I", SHADE = "ABOVE ALL - II";
    /** OMORI's shade over the whole map (general_use 224): black at this alpha. The map is drawn that much darker ("tint"). */
    static final int SHADE_ALPHA = 0x4D;
    static final double TINT = Math.round((1 - SHADE_ALPHA / 255.0) * 100) / 100.0;
    /** general_use: a column of light, its lower end; the pools of light. */
    static final int BEAM = 225, BEAM_END = 227;
    static final Set<Integer> POOLS = Set.of(257, 484, 256);
    /** The dome's ceiling: blocks over the ground at the map's sides and at its crest; the crest's place and the half-widths of the slope (blocks). */
    static final double CMIN = 5, CMAX = 17, CX = 24, CZ = 26, RX = 24, RZ = 28;
    /**
     * The shoe: its picture in the map (px); its door's top row in that picture (its arch: rows 63 down, the door itself
     * columns 36..57), and the columns of the niche it is set in (DOOR_A..DOOR_B): the tile's whole width (OMORI's
     * transfer tile, 11,11: one steps into the niche and is taken in, as OMORI takes whoever steps onto that tile).
     */
    static final int SHOE_LEFT = 320, SHOE_TOP = 289, SHOE_W = 128, SHOE_H = 94, DOOR_A = 32, DOOR_B = 63, DOOR_TOP = 62;
    /** The shoe's tiles in the map (its hitbox in OMORI: x0, y0, x1, y1). */
    static final int SHOE_TX0 = 10, SHOE_TY0 = 10, SHOE_TX1 = 13, SHOE_TY1 = 11;
    /** Its front (where its picture stands: the south edge of its tiles), how deep its body is, how deep its door's niche. */
    static final double SHOE_FRONT = 24, SHOE_DEPTH = 3, NICHE = 1;
    /** The way out: the blocks across the path at the south wall (tiles 9..13), how tall its dark opening is, where its dark on the ground begins (z). */
    static final int OUT_X0 = 18, OUT_X1 = 28, OUT_Z0 = 60;
    static final double OUT_TALL = 4;
    /** OMORI's dark between the trunks (DW_VastForest 78). */
    static final int DARK = 0xFF213B8A;
    /** How bright a beam is where OMORI's shade is gone (alpha), and the least alpha the mod's shader shows (it drops under a tenth). */
    static final float K_BEAM = 0.32F;
    static final int MIN_ALPHA = 28;
    /** The beams' boxes stand this much inside their tiles (their sides clear of the dome's hole's sides). */
    static final double IN = 0.05;
    /** Hs.DECOR's tiles of DW_VastForest (x, y): grass and flowers, which stand up on their own in the mod (not in the pools' pictures). */
    static final Set<String> DECOR = Set.of("2,0", "3,0", "4,0", "0,1", "1,1", "2,1", "3,1", "4,1", "0,2", "1,2", "2,2", "3,2", "4,2",
            "0,3", "1,3", "2,3", "3,3", "4,3", "4,6", "4,7", "4,8", "6,20");

    final Tmap m;
    /** Tiles, and blocks. */
    final int w, h, W, H;
    final Mesh mesh;
    final Img earth;
    /** The dome's ceiling over each block column (blocks); the map's outermost columns are its walls (down to the ground). */
    final int[] ceiling;
    /** Columns under a beam's hole in the dome. */
    final boolean[] hole;
    /** The beams: {tile x, tile y of the foot}. */
    final List<int[]> beams = new ArrayList<>();
    final List<String> notes = new ArrayList<>();
    /** The shoe's picture: how many of its pixels are on the model's front. */
    int shoePx, shoeOn;

    BasilCave(Tmap map, Path assets) throws IOException {
        m = map;
        w = m.w;
        h = m.h;
        W = 2 * w;
        H = 2 * h;
        mesh = new Mesh(w, h);
        earth = Img.read(assets.resolve("textures/headspace/earth.png"));
        ceiling = new int[W * H];
        hole = new boolean[W * H];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                double dx = (x + 0.5 - CX) / RX, dz = (z + 0.5 - CZ) / RZ;
                ceiling[z * W + x] = (int) (CMIN + Math.floor((CMAX - CMIN) * Math.max(0, 1 - dx * dx - dz * dz) + 0.5));
            }
        }
        // The beams: where OMORI's columns of light end. One ending inside the shoe's body (the column over its door)
        // falls before it, where OMORI's pool at its foot is.
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                if (m.local(SHADE, tx, ty) == BEAM_END) {
                    int foot = ty;
                    while (tx >= SHOE_TX0 && tx <= SHOE_TX1 && foot >= SHOE_TY0 && foot <= SHOE_TY1) {
                        foot++;
                    }
                    if (foot != ty) {
                        notes.add("the beam over the shoe's door (" + tx + "," + ty + ") falls before the shoe, at row " + foot);
                    }
                    beams.add(new int[]{tx, foot});
                    for (int z = 2 * foot; z < 2 * foot + 2; z++) {
                        for (int x = 2 * tx; x < 2 * tx + 2; x++) {
                            hole[z * W + x] = true;
                        }
                    }
                }
            }
        }
        notes.add(beams.size() + " beams");
    }

    int c(int x, int z) {
        return ceiling[z * W + x];
    }

    boolean wall(int x, int z) {
        return x == 0 || z == 0 || x == W - 1 || z == H - 1;
    }

    /** The model. With figures, the map's ground and trees as the mod draws them, to look at. */
    void build(boolean figures) throws IOException {
        dome();
        wayOut();
        for (int[] b : beams) {
            beam(b[0], b[1]);
        }
        pools();
        shoe();
        if (figures) {
            around();
        }
    }

    /** A piece of the earth picture w x h px, its stripes going on from one piece to the next (from px phase across and down). */
    Img earth(int phaseX, int phaseY, int wPx, int hPx) {
        return earth.tile(wPx + 32, hPx + 32).sub(Math.floorMod(phaseX, 32), Math.floorMod(phaseY, 32), wPx, hPx);
    }

    /** A picture lying face down at height y (seen from under it): its top left at (x0, z1), its rows going north. */
    private void ceilingQuad(Img img, double x0, double z1, double y) {
        mesh.surf(img, Mesh.v(x0, y, z1), Mesh.v(Mesh.PX, 0, 0), Mesh.v(0, 0, -Mesh.PX));
    }

    /**
     * The dome: each block column's ceiling at its height (none under a beam's hole, none at the walls), the risers
     * between columns of different heights, its shell's top a block over the ceiling, the walls at the map's edge from the
     * ground up; all solid. Flat faces and risers merged along runs of the same heights.
     */
    private void dome() {
        // The undersides: rectangles of one height (holes and walls left out).
        boolean[] done = new boolean[W * H];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                if (done[z * W + x] || hole[z * W + x] || wall(x, z)) {
                    continue;
                }
                int v = c(x, z), x1 = x, z1 = z;
                while (x1 + 1 < W && !done[z * W + x1 + 1] && !hole[z * W + x1 + 1] && !wall(x1 + 1, z) && c(x1 + 1, z) == v) {
                    x1++;
                }
                outer:
                while (z1 + 1 < H) {
                    for (int k = x; k <= x1; k++) {
                        if (done[(z1 + 1) * W + k] || hole[(z1 + 1) * W + k] || wall(k, z1 + 1) || c(k, z1 + 1) != v) {
                            break outer;
                        }
                    }
                    z1++;
                }
                for (int zz = z; zz <= z1; zz++) {
                    for (int k = x; k <= x1; k++) {
                        done[zz * W + k] = true;
                    }
                }
                mesh.shade = 0.8F;
                ceilingQuad(earth(x * 16, -(z1 + 1) * 16, (x1 - x + 1) * 16, (z1 - z + 1) * 16), x, z1 + 1, v);
                mesh.shade = 1;
            }
        }
        // The shell's top and the solid: rectangles of one height, walls apart (solid from the ground), holes left out.
        java.util.Arrays.fill(done, false);
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                if (done[z * W + x] || hole[z * W + x]) {
                    continue;
                }
                int v = c(x, z);
                boolean wl = wall(x, z);
                int x1 = x, z1 = z;
                while (x1 + 1 < W && !done[z * W + x1 + 1] && !hole[z * W + x1 + 1] && wall(x1 + 1, z) == wl && c(x1 + 1, z) == v) {
                    x1++;
                }
                outer:
                while (z1 + 1 < H) {
                    for (int k = x; k <= x1; k++) {
                        if (done[(z1 + 1) * W + k] || hole[(z1 + 1) * W + k] || wall(k, z1 + 1) != wl || c(k, z1 + 1) != v) {
                            break outer;
                        }
                    }
                    z1++;
                }
                for (int zz = z; zz <= z1; zz++) {
                    for (int k = x; k <= x1; k++) {
                        done[zz * W + k] = true;
                    }
                }
                mesh.floor(earth(x * 16, z * 16, (x1 - x + 1) * 16, (z1 - z + 1) * 16), x, z, v + 1);
                mesh.solid(x, wl ? 0 : v, z, x1 + 1, v + 1, z1 + 1);
            }
        }
        // The risers. Inside: between two columns whose ceilings differ, the lower one's shell's side up to the higher's
        // ceiling, seen from under the higher (a hole: its sides up to the shell's top; a wall: from the ground). Outside,
        // on the shell's top: between two columns whose tops differ, the higher's side down to the lower's top.
        for (int x = 1; x < W; x++) {
            for (int z = 0; z < H; ) {
                int[] f = riser(x - 1, z, x, z);
                int end = z;
                while (end + 1 < H && sameRiser(f, riser(x - 1, end + 1, x, end + 1))) {
                    end++;
                }
                if (f != null) {
                    int len = end - z + 1, hPx = 16 * (f[1] - f[0]);
                    Img pic = earth(z * 16, -f[1] * 16, 16 * len, hPx);
                    mesh.shade = f[3] == 0 ? 0.9F : 0.82F;
                    if (f[2] > 0) {
                        // (The west column stands lower inside, or higher outside: the face looks east.)
                        mesh.east(pic, x, end + 1, f[1]);
                    } else {
                        mesh.west(pic, x, z, f[1]);
                    }
                    mesh.shade = 1;
                }
                z = end + 1;
            }
        }
        for (int z = 1; z < H; z++) {
            for (int x = 0; x < W; ) {
                int[] f = riser(x, z - 1, x, z);
                int end = x;
                while (end + 1 < W && sameRiser(f, riser(end + 1, z - 1, end + 1, z))) {
                    end++;
                }
                if (f != null) {
                    int len = end - x + 1, hPx = 16 * (f[1] - f[0]);
                    Img pic = earth(x * 16, -f[1] * 16, 16 * len, hPx);
                    mesh.shade = f[3] == 0 ? 0.9F : 0.82F;
                    if (f[2] > 0) {
                        mesh.south(pic, x, z, f[1]);
                    } else {
                        mesh.north(pic, end + 1, z, f[1]);
                    }
                    mesh.shade = 1;
                }
                x = end + 1;
            }
        }
    }

    /** A column's ceiling as the risers see it inside: a wall's is the ground; a hole's is its shell's top. */
    int inner(int x, int z) {
        return wall(x, z) ? 0 : hole[z * W + x] ? c(x, z) + 1 : c(x, z);
    }

    /**
     * The riser between two columns, the first west or north of the second: {bottom, top, +1 if it looks east or south
     * (towards the second), else -1, 0 inside or 1 outside}; null if none. Inside: towards the one with the higher ceiling.
     * Outside (on the shell's top): towards the one with the lower top.
     */
    int[] riser(int ax, int az, int bx, int bz) {
        int a = inner(ax, az), b = inner(bx, bz);
        if (a != b) {
            int lo = Math.min(a, b);
            if (bz == H - 1 && az == H - 2 && bx >= OUT_X0 && bx < OUT_X1) {
                // (The south wall over the way out: its opening is below.)
                lo = Math.max(lo, (int) OUT_TALL);
            }
            return lo < Math.max(a, b) ? new int[]{lo, Math.max(a, b), b > a ? 1 : -1, 0} : null;
        }
        int ta = c(ax, az) + 1, tb = c(bx, bz) + 1;
        if (ta != tb) {
            return new int[]{Math.min(ta, tb), Math.max(ta, tb), tb < ta ? 1 : -1, 1};
        }
        return null;
    }

    static boolean sameRiser(int[] f, int[] g) {
        return f == null ? g == null : g != null && f[0] == g[0] && f[1] == g[1] && f[2] == g[2] && f[3] == g[3];
    }

    /**
     * The way out, where OMORI's transfer south is (the path's last tiles): an opening in the south wall as wide as the
     * path's tiles and OUT_TALL high, dark inside (its back, sides and ceiling OMORI's dark; a thin solid at its back:
     * the transfer takes whoever steps onto its tile before it), and the path darkening into it from OUT_Z0 (a shade
     * over the ground, see-through, deeper towards the opening).
     */
    private void wayOut() {
        double x0 = OUT_X0, x1 = OUT_X1, z0 = H - 1, z1 = H, in = 0.02;
        Img dark = Img.flat(32, 32, DARK);
        int wide = Mesh.px(x1 - x0), tall = Mesh.px(OUT_TALL), deep = Mesh.px(z1 - z0);
        mesh.north(dark.tile(wide, tall), x1, z1 - in, OUT_TALL);
        mesh.east(dark.tile(deep, tall), x0 + in, z1, OUT_TALL);
        mesh.west(dark.tile(deep, tall), x1 - in, z0, OUT_TALL);
        ceilingQuad(dark.tile(wide, deep), x0, z1, OUT_TALL - in);
        mesh.wall(x0, 0, z1 - 0.1, x1, OUT_TALL + 1, z1);
        // (The wall's own solid is whole round the opening: dome() made the wall columns solid from the ground; the
        // opening's columns are taken out of it here.)
        List<double[]> keep = new ArrayList<>();
        for (double[] b : mesh.floors) {
            if (b[2] >= z0 && b[1] < OUT_TALL && b[0] < x1 && b[3] > x0) {
                // (A wall run across the opening: its parts either side, and over it.)
                if (b[0] < x0) {
                    keep.add(new double[]{b[0], b[1], b[2], x0, b[4], b[5]});
                }
                if (b[3] > x1) {
                    keep.add(new double[]{x1, b[1], b[2], b[3], b[4], b[5]});
                }
                keep.add(new double[]{Math.max(b[0], x0), OUT_TALL, b[2], Math.min(b[3], x1), b[4], b[5]});
            } else {
                keep.add(b);
            }
        }
        mesh.floors.clear();
        mesh.floors.addAll(keep);
        // The ground darkening towards it.
        int rows = (H - OUT_Z0) * 16;
        Img shade = new Img(wide, rows);
        for (int j = 0; j < rows; j++) {
            int alpha = Math.round(255 * (0.12F + 0.78F * j / (rows - 1)));
            for (int i = 0; i < wide; i++) {
                shade.p[j * wide + i] = alpha << 24 | DARK & 0xFFFFFF;
            }
        }
        mesh.glow = true;
        mesh.floor(shade, x0, OUT_Z0, 0.03);
        mesh.glow = false;
    }

    /** OMORI's shade turned into light: where its black is thinner than the whole map's, that much of colour, at k; nothing where it is not. */
    static Img light(Img tile, int rgb, float k) {
        Img o = new Img(tile.w, tile.h);
        for (int i = 0; i < o.p.length; i++) {
            int a = tile.p[i] >>> 24;
            if (a >= SHADE_ALPHA) {
                continue;
            }
            int alpha = Math.max(MIN_ALPHA, Math.round(255 * k * (SHADE_ALPHA - a) / (float) SHADE_ALPHA));
            o.p[i] = alpha << 24 | (rgb == -1 ? 0xFFFFFF : rgb & 0xFFFFFF);
        }
        return o;
    }

    /**
     * A beam: a shaft of light over the tile (tx, ty), two blocks square less IN each side, from the ground to the shell's
     * top through the hole, its four sides OMORI's column of light (its end at the bottom, its length repeated above),
     * see-through, as bright as drawn.
     */
    private void beam(int tx, int ty) {
        double x0 = 2 * tx + IN, x1 = 2 * tx + 2 - IN, z0 = 2 * ty + IN, z1 = 2 * ty + 2 - IN, y0 = 0.02, y1 = c(2 * tx, 2 * ty) + 1;
        int wide = Mesh.px(x1 - x0), tall = Mesh.px(y1 - y0);
        Img length = light(m.tile("general_use", BEAM), -1, K_BEAM), end = light(m.tile("general_use", BEAM_END), -1, K_BEAM);
        Img pic = new Img(wide, tall);
        for (int j = 0; j < tall; j++) {
            int from = tall - j;
            Img src = from <= 32 ? end : length;
            int row = from <= 32 ? 32 - from : Math.floorMod(-from, 32);
            for (int i = 0; i < wide; i++) {
                pic.p[j * wide + i] = src.p[row * 32 + i + (32 - wide) / 2];
            }
        }
        mesh.glow = true;
        mesh.south(pic, x0, z1, y1);
        mesh.north(pic, x1, z0, y1);
        mesh.west(pic, x0, z0, y1);
        mesh.east(pic, x1, z1, y1);
        mesh.glow = false;
    }

    /** OMORI's own ground on a tile as the mod draws it: its layers' tiles there, but the grass and flowers that stand up. */
    Img groundAt(int tx, int ty) {
        Img o = new Img(32, 32);
        for (String layer : new String[]{E, L2, L3, L4}) {
            long g = m.gid(layer, tx, ty);
            if (g == 0) {
                continue;
            }
            Tmap.Ts ts = m.set(g);
            int local = (int) (g - ts.first());
            if (ts.name().contains("VastForest") && DECOR.contains(local % ts.cols() + "," + local / ts.cols())) {
                continue;
            }
            o.blit(m.tile(g), 0, 0);
        }
        return o;
    }

    /** The pools: where OMORI thins its shade on the ground, the ground's own picture again a hair over it, as bright as the shade lets through. */
    private void pools() {
        int n = 0;
        for (int ty = 0; ty < h; ty++) {
            for (int tx = 0; tx < w; tx++) {
                int local = m.local(SHADE, tx, ty);
                if (!POOLS.contains(local)) {
                    continue;
                }
                Img ground = groundAt(tx, ty), shade = m.tile("general_use", local), pool = new Img(32, 32);
                for (int i = 0; i < 1024; i++) {
                    int a = shade.p[i] >>> 24;
                    if (a >= SHADE_ALPHA || (ground.p[i] >>> 24) < 128) {
                        continue;
                    }
                    int alpha = Math.max(MIN_ALPHA, Math.round(255 * (SHADE_ALPHA - a) / (float) SHADE_ALPHA));
                    pool.p[i] = alpha << 24 | ground.p[i] & 0xFFFFFF;
                }
                mesh.glow = true;
                mesh.floor(pool, 2 * tx, 2 * ty, 0.02);
                mesh.glow = false;
                n++;
            }
        }
        notes.add(n + " pools of light");
    }

    /**
     * The shoe, as ChurchOut.lathe makes a statue but as deep as SHOE_DEPTH whatever its width: slices two rows of its
     * picture tall from the ground up, each as wide as the picture is in those rows, its picture on the south side (the
     * rows' ends going on to the slice's sides), each row's own pink with nothing drawn on it on the other three and on
     * top; its door in a niche NICHE deep (its back the door's picture, its sides and ceiling the rows' pink). Solid, but
     * the niche.
     */
    private void shoe() {
        Img pic = m.layer(L4, L6).sub(SHOE_LEFT, SHOE_TOP, SHOE_W, SHOE_H).hard();
        for (int c : pic.p) {
            shoePx += (c >>> 24) >= 128 ? 1 : 0;
        }
        double x0 = SHOE_LEFT * Mesh.PX, zFront = SHOE_FRONT, zBack = zFront - SHOE_DEPTH;
        int deepPx = Mesh.px(SHOE_DEPTH), nichePx = Mesh.px(NICHE);
        float was = mesh.shade;
        for (int r1 = SHOE_H; r1 > 0; r1 -= 2) {
            int r0 = Math.max(0, r1 - 2), a = SHOE_W, b = -1;
            for (int j = r0; j < r1; j++) {
                for (int i = 0; i < SHOE_W; i++) {
                    if (pic.opaque(i, j)) {
                        a = Math.min(a, i);
                        b = Math.max(b, i);
                    }
                }
            }
            if (b < 0) {
                continue;
            }
            int wide = b - a + 1;
            Img side = whole(pic.sub(a, r0, wide, r1 - r0));
            for (int j = 0; j < side.h; j++) {
                for (int i = 0; i < wide; i++) {
                    shoeOn += pic.opaque(a + i, r0 + j) ? 1 : 0;
                }
            }
            int[][] stone = ChurchOut.stone(side);
            double sx0 = x0 + a * Mesh.PX, sx1 = sx0 + wide * Mesh.PX, top = (SHOE_H - r0) * Mesh.PX, bottom = (SHOE_H - r1) * Mesh.PX;
            // (The door's columns, where the band has them: the sole's curve under the door is narrower.)
            int doorA = Math.max(DOOR_A, a), doorB = Math.min(DOOR_B, b);
            boolean door = r0 >= DOOR_TOP && doorB >= doorA;
            mesh.shade = was;
            if (!door) {
                mesh.south(side, sx0, zFront, top);
                mesh.solid(sx0, bottom, zBack, sx1, top, zFront);
            } else {
                // The door's rows: the front either side of the niche, the door at its back, the niche's sides.
                int da = doorA - a, db = doorB - a;
                double dx0 = x0 + doorA * Mesh.PX, dx1 = x0 + (doorB + 1) * Mesh.PX;
                if (da > 0) {
                    mesh.south(side.sub(0, 0, da, side.h), sx0, zFront, top);
                }
                if (db + 1 < wide) {
                    mesh.south(side.sub(db + 1, 0, wide - db - 1, side.h), dx1, zFront, top);
                }
                mesh.south(side.sub(da, 0, db - da + 1, side.h), dx0, zFront - NICHE, top);
                mesh.shade = was * 0.82F;
                Img cheek = ChurchOut.plain(stone, nichePx);
                mesh.east(cheek, dx0, zFront, top);
                mesh.west(cheek, dx1, zFront - NICHE, top);
                mesh.shade = was;
                if (da > 0) {
                    mesh.solid(sx0, bottom, zBack, dx0, top, zFront);
                }
                mesh.solid(dx0, bottom, zBack, dx1, top, zFront - NICHE);
                if (db + 1 < wide) {
                    mesh.solid(dx1, bottom, zBack, sx1, top, zFront);
                }
            }
            if (r1 == DOOR_TOP) {
                // (The slice over the door: the niche's ceiling, its own pink.)
                ceilingQuad(ChurchOut.lid(stone, DOOR_B - DOOR_A + 1, nichePx), x0 + DOOR_A * Mesh.PX, zFront, bottom - 0.001);
            }
            mesh.west(ChurchOut.plain(stone, deepPx), sx0, zBack, top);
            mesh.shade = was * 0.8F;
            mesh.east(ChurchOut.plain(stone, deepPx), sx1, zFront, top);
            mesh.shade = was * 0.7F;
            mesh.north(ChurchOut.plain(stone, wide), sx1, zBack, top);
            mesh.shade = was;
            if (!door) {
                mesh.floor(ChurchOut.lid(stone, wide, deepPx), sx0, zBack, top);
            } else {
                // (The slice's top but the niche: behind it, and either side of it.)
                int da = doorA - a, db = doorB - a;
                mesh.floor(ChurchOut.lid(stone, wide, deepPx - nichePx), sx0, zBack, top);
                if (da > 0) {
                    mesh.floor(ChurchOut.lid(stone, da, nichePx), sx0, zFront - NICHE, top);
                }
                if (db + 1 < wide) {
                    mesh.floor(ChurchOut.lid(stone, wide - db - 1, nichePx), x0 + (doorB + 1) * Mesh.PX, zFront - NICHE, top);
                }
            }
        }
        mesh.shade = was;
        notes.add("the shoe: " + shoeOn + " of its " + shoePx + " px on the model's front");
    }

    /** A band of a picture with each row's ends gone on to the band's sides, and a row with nothing drawn as the one under it (ChurchOut.lathe's). */
    static Img whole(Img band) {
        Img side = band.copy();
        int wide = side.w;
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
        return side;
    }

    /** To look at: the map's ground as OMORI draws it (its first layers, without the trees' layer: they stand), lying at the ground. */
    private void around() {
        Img all = m.layer(E, L2, L4);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                Img t = all.sub(x * 32, y * 32, 32, 32).loose();
                if (!t.blank()) {
                    mesh.floor(t, 2 * x, 2 * y, 0);
                }
            }
        }
    }

    /** The map's trees as the mod's data has them (headspace/97.json, textures/headspace/97_things.png), stood to look at; not the shoe (the model's). */
    void things(Path assets) throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(assets.resolve("headspace/97.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        Img sheet = Img.read(assets.resolve("textures/headspace/97_things.png"));
        int n = 0;
        for (int[] t : BasilMound.things(json)) {
            int u = t[0], v = t[1], tw = t[2], th = t[3], left = t[4], top = t[5], planeZ = t[6], style = t[8];
            if (style != 0 || tw == SHOE_W && th == SHOE_H) {
                continue;
            }
            mesh.stand(sheet.sub(u, v, tw, th), (left + tw / 2.0) / 16, -(top + th - planeZ) / 16.0, planeZ / 16.0);
            n++;
        }
        notes.add(n + " trees stood to look at");
    }

    /** Views: in at the way in looking at the clearing, the shoe from all round, the dome from under, a beam, the way out, the whole from above. */
    void views(Path file) throws IOException {
        double[][] eyes = {
                {23, 1.6, 62, 180, 0, 70}, {24, 1.6, 36, 180, 0, 70}, {12, 1.6, 22, -90, 0, 70}, {38, 1.6, 22, 90, 0, 70},
                {24, 1.6, 10, 0, 0, 70}, {24, 1.6, 31, 180, -45, 90}, {22, 1.6, 36, 160, -10, 80}, {23, 1.6, 52, 0, 0, 70},
                {4, 1.6, 4, -45, 0, 80}, {24, 2.5, 46, 180, 25, 70}, {24, 40, 33, 180, 90, 80}, {30, 1.6, 20, 135, 5, 70},
        };
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (double[] v : eyes) {
            names.add(String.format(Locale.ROOT, "eye %.1f %.1f %.1f yaw %.0f pitch %.0f", v[0], v[1], v[2], v[3], v[4]));
            shots.add(View.look(mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], v[5], 640, 400));
        }
        View.sheet(file, 4, names, shots);
    }

    /**
     * The mod's data: headspace/97.json without the shoe among its things (the model's now), its tiles walkable (the
     * model's solids are the shoe; one walks into the door's niche, onto OMORI's transfer tile), "tint", "doors" (the
     * door used by right-click too); everything else as it is. Then the model (Mesh.write).
     */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/97.json");
        JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        JsonArray things = new JsonArray();
        int shoes = 0;
        for (JsonElement e : json.getAsJsonArray("things")) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(2).getAsInt() == SHOE_W && t.get(3).getAsInt() == SHOE_H && t.get(4).getAsInt() == SHOE_LEFT) {
                shoes++;
                continue;
            }
            things.add(t);
        }
        notes.add(shoes + " shoe taken out of the things");
        json.add("things", things);
        JsonArray cells = json.getAsJsonArray("cells");
        for (int y = SHOE_TY0; y <= SHOE_TY1; y++) {
            StringBuilder c = new StringBuilder(cells.get(y).getAsString());
            for (int x = SHOE_TX0; x <= SHOE_TX1; x++) {
                c.setCharAt(x, '.');
            }
            cells.set(y, new JsonPrimitive(c.toString()));
        }
        json.remove("tint");
        json.addProperty("tint", TINT);
        // (The door is used too, by right-click: the way in at its tile, two blocks tall.)
        JsonArray doors = new JsonArray(), door = new JsonArray();
        door.add(11);
        door.add(11);
        door.add(2);
        doors.add(door);
        json.remove("doors");
        json.add("doors", doors);
        Files.writeString(file, new com.google.gson.Gson().toJson(json), StandardCharsets.UTF_8);
        mesh.write(assets, 97, 512);
    }

    /** BasilCave <omoriFiles> <outDir> [assets] [write]: as BasilMound. */
    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), out = Path.of(args[1]);
        Path assets = args.length > 2 && !args[2].isEmpty() ? Path.of(args[2]) : Path.of("src/main/resources/assets/omori");
        boolean write = args.length > 3 && args[3].equals("write");
        BasilCave c = new BasilCave(Tmap.load(dl, "97"), assets);
        c.build(!write);
        if (write) {
            c.data(assets);
        } else {
            c.things(assets);
            c.views(out.resolve("cave_views.png"));
            System.out.println(c.mesh.quads.size() + " quads, " + c.mesh.atlas.imgs.size() + " pictures, " + c.mesh.floors.size() + " floors, " + c.mesh.walls.size() + " walls");
        }
        c.notes.forEach(n -> System.out.println("NOTE " + n));
    }
}
