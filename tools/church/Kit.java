import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** A picture: ARGB pixels; and where it comes from in its map's own picture, if it is a piece of it as drawn. */
final class Img {
    static final int NOWHERE = Integer.MIN_VALUE;
    final int w, h;
    final int[] p;
    /** Its (0, 0) in the map's picture (map pixels), or NOWHERE. */
    int sx = NOWHERE, sy;

    Img(int w, int h) {
        this.w = w;
        this.h = h;
        p = new int[w * h];
    }

    static Img read(Path file) throws IOException {
        BufferedImage b = ImageIO.read(file.toFile());
        Img i = new Img(b.getWidth(), b.getHeight());
        b.getRGB(0, 0, i.w, i.h, i.p, 0, i.w);
        return i;
    }

    static Img flat(int w, int h, int argb) {
        Img i = new Img(w, h);
        Arrays.fill(i.p, argb);
        return i;
    }

    BufferedImage image() {
        BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        b.setRGB(0, 0, w, h, p, 0, w);
        return b;
    }

    void write(Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        ImageIO.write(image(), "png", file.toFile());
    }

    int get(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? 0 : p[y * w + x];
    }

    void set(int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < w && y < h) {
            p[y * w + x] = c;
        }
    }

    /** A piece of it (what lies outside it see-through). */
    Img sub(int x, int y, int ww, int hh) {
        Img o = new Img(Math.max(0, ww), Math.max(0, hh));
        for (int j = 0; j < o.h; j++) {
            for (int i = 0; i < o.w; i++) {
                o.p[j * o.w + i] = get(x + i, y + j);
            }
        }
        if (sx != NOWHERE) {
            o.sx = sx + x;
            o.sy = sy + y;
        }
        return o;
    }

    Img copy() {
        return sub(0, 0, w, h);
    }

    /** Itself, no longer a piece of the map's picture where it was drawn (moved, repeated, made up). */
    Img loose() {
        Img o = copy();
        o.sx = NOWHERE;
        return o;
    }

    static int over(int d, int s) {
        int sa = s >>> 24;
        if (sa == 255 || (d >>> 24) == 0) {
            return s;
        }
        if (sa == 0) {
            return d;
        }
        int da = d >>> 24, oa = sa + da * (255 - sa) / 255;
        int r = ((s >> 16 & 255) * sa + (d >> 16 & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        int g = ((s >> 8 & 255) * sa + (d >> 8 & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        int b = ((s & 255) * sa + (d & 255) * da * (255 - sa) / 255) / Math.max(1, oa);
        return oa << 24 | Math.min(255, r) << 16 | Math.min(255, g) << 8 | Math.min(255, b);
    }

    /** Another picture drawn over it at (dx, dy). */
    Img blit(Img src, int dx, int dy) {
        for (int j = 0; j < src.h; j++) {
            for (int i = 0; i < src.w; i++) {
                int x = dx + i, y = dy + j;
                if (x >= 0 && y >= 0 && x < w && y < h) {
                    p[y * w + x] = over(p[y * w + x], src.p[j * src.w + i]);
                }
            }
        }
        return this;
    }

    /** A copy with another picture (the same size) over it. */
    Img with(Img top) {
        return copy().blit(top, 0, 0);
    }

    Img flipX() {
        Img o = new Img(w, h);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                o.p[j * w + i] = p[j * w + w - 1 - i];
            }
        }
        return o;
    }

    Img flipY() {
        Img o = new Img(w, h);
        for (int j = 0; j < h; j++) {
            System.arraycopy(p, (h - 1 - j) * w, o.p, j * w, w);
        }
        return o;
    }

    /** Turned a quarter clockwise. */
    Img turn() {
        Img o = new Img(h, w);
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                o.p[i * h + (h - 1 - j)] = p[j * w + i];
            }
        }
        return o;
    }

    /** Itself over and over from its top left, ww x hh. */
    Img tile(int ww, int hh) {
        Img o = new Img(ww, hh);
        for (int j = 0; j < hh; j++) {
            for (int i = 0; i < ww; i++) {
                o.p[j * ww + i] = p[(j % h) * w + i % w];
            }
        }
        return o;
    }

    /** Darker (its colours times f). */
    Img dark(float f) {
        Img o = copy();
        for (int k = 0; k < o.p.length; k++) {
            int c = o.p[k];
            o.p[k] = c & 0xFF000000 | Math.round((c >> 16 & 255) * f) << 16 | Math.round((c >> 8 & 255) * f) << 8 | Math.round((c & 255) * f);
        }
        return o;
    }

    /** Over a colour: nothing of it see-through. */
    Img onto(int rgb) {
        Img o = copy();
        for (int k = 0; k < o.p.length; k++) {
            o.p[k] = over(0xFF000000 | rgb, o.p[k]) | 0xFF000000;
        }
        return o;
    }

    /** Only what shows well (alpha 128 on) kept, whole; the rest gone. */
    Img hard() {
        Img o = copy();
        for (int k = 0; k < o.p.length; k++) {
            o.p[k] = (o.p[k] >>> 24) >= 128 ? o.p[k] | 0xFF000000 : 0;
        }
        return o;
    }

    boolean blank() {
        for (int c : p) {
            if ((c >>> 24) != 0) {
                return false;
            }
        }
        return true;
    }

    boolean opaque(int x, int y) {
        return (get(x, y) >>> 24) >= 128;
    }

    /** The smallest box round what shows of it: {x, y, w, h}, or null if nothing does. */
    int[] bounds() {
        int x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int j = 0; j < h; j++) {
            for (int i = 0; i < w; i++) {
                if ((p[j * w + i] >>> 24) >= 128) {
                    x0 = Math.min(x0, i);
                    x1 = Math.max(x1, i);
                    y0 = Math.min(y0, j);
                    y1 = Math.max(y1, j);
                }
            }
        }
        return x1 < 0 ? null : new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
    }
}

/** One of OMORI's maps as Tiled has it: its layers of tiles, its tilesets' pictures, its collision. */
final class Tmap {
    record Ts(int first, String name, Img img, int cols) {
    }

    final int w, h;
    final LinkedHashMap<String, long[]> layers = new LinkedHashMap<>();
    final TreeMap<Integer, Ts> sets = new TreeMap<>();
    private final Map<String, Img> drawn = new HashMap<>();
    String collision;

    private Tmap(int w, int h) {
        this.w = w;
        this.h = h;
    }

    /** The same map with everything on it dx, dy tiles further over, wide by tall tiles (a room drawn elsewhere on another map). */
    Tmap moved(int dx, int dy, int wide, int tall) {
        Tmap o = new Tmap(wide, tall);
        o.sets.putAll(sets);
        o.collision = collision;
        for (String name : layers.keySet()) {
            long[] data = new long[wide * tall];
            for (int y = 0; y < tall; y++) {
                for (int x = 0; x < wide; x++) {
                    data[y * wide + x] = gid(name, x - dx, y - dy);
                }
            }
            o.layers.put(name, data);
        }
        return o;
    }

    static Path find(Path dir, String name) throws IOException {
        try (var list = Files.list(dir)) {
            for (Path p : (Iterable<Path>) list::iterator) {
                if (p.getFileName().toString().equalsIgnoreCase(name)) {
                    return p;
                }
            }
        }
        return null;
    }

    /** From the downloads (dl/maps/map<id>.json, its tilesets' descriptions there, their pictures in dl/img/tilesets). */
    static Tmap load(Path dl, String id) throws IOException {
        JsonObject map = JsonParser.parseString(Files.readString(dl.resolve("maps/map" + id + ".json"))).getAsJsonObject();
        Tmap m = new Tmap(map.get("width").getAsInt(), map.get("height").getAsInt());
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            JsonObject t = e.getAsJsonObject();
            String source = t.get("source").getAsString();
            Path file = find(dl.resolve("maps"), source);
            if (file == null) {
                continue;
            }
            JsonObject tj = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            String image = tj.get("image").getAsString();
            Path png = find(dl.resolve("img/tilesets"), image.substring(image.lastIndexOf('/') + 1));
            m.sets.put(t.get("firstgid").getAsInt(), new Ts(t.get("firstgid").getAsInt(), source.replace(".json", ""), png == null ? null : Img.read(png),
                    tj.get("columns").getAsInt()));
        }
        for (JsonElement e : map.getAsJsonArray("layers")) {
            JsonObject l = e.getAsJsonObject();
            if (!l.has("data")) {
                continue;
            }
            JsonArray d = l.getAsJsonArray("data");
            long[] data = new long[m.w * m.h];
            for (int i = 0; i < data.length; i++) {
                data[i] = d.get(i).getAsLong() & 0x1FFFFFFFL;
            }
            String name = l.get("name").getAsString();
            m.layers.put(name, data);
            if (name.startsWith("COLLISION")) {
                m.collision = name;
            }
        }
        return m;
    }

    long gid(String layer, int x, int y) {
        long[] d = layers.get(layer);
        if (d == null) {
            throw new IllegalArgumentException("no layer " + layer + " in " + layers.keySet());
        }
        return x < 0 || y < 0 || x >= w || y >= h ? 0 : d[y * w + x];
    }

    Ts set(long gid) {
        return sets.floorEntry((int) gid).getValue();
    }

    /** The tile laid there, as its number in its tileset; -1 none. */
    int local(String layer, int x, int y) {
        long g = gid(layer, x, y);
        return g == 0 ? -1 : (int) (g - set(g).first);
    }

    /** OMORI's collision tile there: -1 none, 0 blocked, 1-14 the ways out of it that are open. */
    int coll(int x, int y) {
        return x < 0 || y < 0 || x >= w || y >= h ? 0 : local(collision, x, y);
    }

    Img tile(long gid) {
        Ts ts = set(gid);
        int local = (int) (gid - ts.first);
        return ts.img == null ? new Img(32, 32) : ts.img.sub(local % ts.cols * 32, local / ts.cols * 32, 32, 32).loose();
    }

    /** A tileset's tile by its number (the tileset by a part of its name). */
    Img tile(String set, int local) {
        for (Ts ts : sets.values()) {
            if (ts.name.toLowerCase().contains(set.toLowerCase())) {
                return ts.img.sub(local % ts.cols * 32, local / ts.cols * 32, 32, 32).loose();
            }
        }
        throw new IllegalArgumentException("no tileset " + set);
    }

    /** Those layers as OMORI draws them, the first under the others: the map's own picture of them (a piece of it as drawn). */
    Img layer(String... names) {
        Img out = new Img(w * 32, h * 32);
        out.sx = 0;
        out.sy = 0;
        for (String name : names) {
            Img one = drawn.computeIfAbsent(name, n -> {
                Img o = new Img(w * 32, h * 32);
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        long g = gid(n, x, y);
                        if (g != 0) {
                            o.blit(tile(g), x * 32, y * 32);
                        }
                    }
                }
                return o;
            });
            out.blit(one, 0, 0);
        }
        return out;
    }
}

/** The pictures a model is drawn with, packed into one (each with a pixel of its own edge round it: nothing bleeds in). */
final class Atlas {
    final List<Img> imgs = new ArrayList<>();
    private final Map<Integer, List<Integer>> byHash = new HashMap<>();
    int[] ax, ay;
    int width, height;

    int add(Img img) {
        int hash = Arrays.hashCode(img.p) * 31 + img.w;
        List<Integer> same = byHash.computeIfAbsent(hash, k -> new ArrayList<>());
        for (int id : same) {
            Img o = imgs.get(id);
            if (o.w == img.w && o.h == img.h && Arrays.equals(o.p, img.p)) {
                return id;
            }
        }
        imgs.add(img);
        same.add(imgs.size() - 1);
        return imgs.size() - 1;
    }

    void pack(int wide) {
        width = wide;
        ax = new int[imgs.size()];
        ay = new int[imgs.size()];
        Integer[] order = new Integer[imgs.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (a, b) -> imgs.get(b).h != imgs.get(a).h ? imgs.get(b).h - imgs.get(a).h : imgs.get(b).w - imgs.get(a).w);
        int x = 0, y = 0, shelf = 0;
        for (int id : order) {
            Img i = imgs.get(id);
            if (i.w + 2 > wide) {
                throw new IllegalStateException("a picture " + i.w + " wide in an atlas " + wide + " wide");
            }
            if (x + i.w + 2 > wide) {
                x = 0;
                y += shelf;
                shelf = 0;
            }
            ax[id] = x + 1;
            ay[id] = y + 1;
            x += i.w + 2;
            shelf = Math.max(shelf, i.h + 2);
        }
        height = 1;
        while (height < y + shelf) {
            height *= 2;
        }
    }

    Img image() {
        Img out = new Img(width, height);
        for (int id = 0; id < imgs.size(); id++) {
            Img i = imgs.get(id);
            for (int y = -1; y <= i.h; y++) {
                for (int x = -1; x <= i.w; x++) {
                    out.set(ax[id] + x, ay[id] + y, i.p[Math.max(0, Math.min(i.h - 1, y)) * i.w + Math.max(0, Math.min(i.w - 1, x))]);
                }
            }
        }
        return out;
    }
}

/** A quad: its corners (top left, bottom left, bottom right, top right of its picture), each with its place in its picture (px). */
final class Quad {
    final float[] v = new float[12];
    final float[] st = new float[8];
    int tex;
    float shade = 1;
    /** Drawn over the rest, see-through (light). */
    boolean glow;
    /**
     * Drawn with one of its map's moving tiles' pictures (that kind, 0 up: the fire in BASIL's stove), its u, v the
     * tile's own pixels; -1: drawn as the rest, from the model's pictures.
     */
    int moving = -1;
}

/**
 * A model: quads with their pictures; what stands turned to whoever looks (trees); what is solid (floors: walked on; walls:
 * nobody through; ladders); and, tile by tile, how high its floor is and where what OMORI puts on that tile stands.
 * Blocks: x east, z south (2 a tile, the map's tile (0, 0)'s corner at 0, 0), y up, the map's lowest ground at 0.
 */
final class Mesh {
    final Atlas atlas = new Atlas();
    final List<Quad> quads = new ArrayList<>();
    /** {picture, x, y, z}: its feet's middle. */
    final List<double[]> standing = new ArrayList<>();
    final List<double[]> floors = new ArrayList<>(), walls = new ArrayList<>(), ladders = new ArrayList<>();
    final int tw, th;
    /** How often each pixel of the map's own picture is on the model where it is drawn. */
    final int[] used;
    float shade = 1;
    boolean glow;

    Mesh(int tilesWide, int tilesHigh) {
        tw = tilesWide;
        th = tilesHigh;
        used = new int[tw * 32 * th * 32];
    }

    static double[] v(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    Quad quad(Img img, double[] a, double[] b, double[] c, double[] d, float s0, float t0, float s1, float t1) {
        Quad q = new Quad();
        double[][] vs = {a, b, c, d};
        for (int k = 0; k < 4; k++) {
            q.v[k * 3] = (float) vs[k][0];
            q.v[k * 3 + 1] = (float) vs[k][1];
            q.v[k * 3 + 2] = (float) vs[k][2];
        }
        q.st[0] = s0;
        q.st[1] = t0;
        q.st[2] = s0;
        q.st[3] = t1;
        q.st[4] = s1;
        q.st[5] = t1;
        q.st[6] = s1;
        q.st[7] = t0;
        q.tex = atlas.add(img);
        q.shade = shade;
        q.glow = glow;
        quads.add(q);
        return q;
    }

    /**
     * A picture laid on a parallelogram: its top left at o, a pixel across du, a pixel down dv. Cut along its 32 px grid
     * (the map's tiles' own, if it is a piece of the map's picture), so that tiles laid many times are kept once.
     */
    void surf(Img img, double[] o, double[] du, double[] dv) {
        boolean placed = img.sx != Img.NOWHERE;
        int phaseX = placed ? Math.floorMod(-img.sx, 32) : 0, phaseY = placed ? Math.floorMod(-img.sy, 32) : 0;
        for (int y0 = 0; y0 < img.h; ) {
            int y1 = Math.min(img.h, y0 < phaseY ? phaseY : y0 + 32 - Math.floorMod(y0 - phaseY, 32));
            for (int x0 = 0; x0 < img.w; ) {
                int x1 = Math.min(img.w, x0 < phaseX ? phaseX : x0 + 32 - Math.floorMod(x0 - phaseX, 32));
                Img cell = img.sub(x0, y0, x1 - x0, y1 - y0);
                if (!cell.blank()) {
                    if (placed) {
                        for (int j = 0; j < cell.h; j++) {
                            for (int i = 0; i < cell.w; i++) {
                                int mx = cell.sx + i, my = cell.sy + j;
                                if ((cell.p[j * cell.w + i] >>> 24) >= 128 && mx >= 0 && my >= 0 && mx < tw * 32 && my < th * 32) {
                                    used[my * tw * 32 + mx]++;
                                }
                            }
                        }
                    }
                    cell.sx = Img.NOWHERE;
                    quad(cell, at(o, du, dv, x0, y0), at(o, du, dv, x0, y1), at(o, du, dv, x1, y1), at(o, du, dv, x1, y0), 0, 0, cell.w, cell.h);
                }
                x0 = x1;
            }
            y0 = y1;
        }
    }

    private static double[] at(double[] o, double[] du, double[] dv, double s, double t) {
        return new double[]{o[0] + du[0] * s + dv[0] * t, o[1] + du[1] * s + dv[1] * t, o[2] + du[2] * s + dv[2] * t};
    }

    static final double PX = 1 / 16.0;

    /** Lying flat at height y, as seen from above: its top left at (x0, z0), 16 px a block. */
    void floor(Img img, double x0, double z0, double y) {
        surf(img, v(x0, y, z0), v(PX, 0, 0), v(0, 0, PX));
    }

    /** A piece of the map's picture lying where it is drawn, at height y. */
    void floorHere(Img piece, double y) {
        floor(piece, piece.sx * PX, piece.sy * PX, y);
    }

    /** Standing, facing south: its top left at (x0, yTop), at z. */
    void south(Img img, double x0, double z, double yTop) {
        surf(img, v(x0, yTop, z), v(PX, 0, 0), v(0, -PX, 0));
    }

    /** Facing north (seen from the north: its left is east): its top left at (x1, yTop). */
    void north(Img img, double x1, double z, double yTop) {
        surf(img, v(x1, yTop, z), v(-PX, 0, 0), v(0, -PX, 0));
    }

    /** Facing west (seen from the west: its left is north): its top left at (z0, yTop), at x. */
    void west(Img img, double x, double z0, double yTop) {
        surf(img, v(x, yTop, z0), v(0, 0, PX), v(0, -PX, 0));
    }

    /** Facing east (seen from the east: its left is south): its top left at (z1, yTop), at x. */
    void east(Img img, double x, double z1, double yTop) {
        surf(img, v(x, yTop, z1), v(0, 0, -PX), v(0, -PX, 0));
    }

    /** A box's faces, each with its picture (null: not drawn), cut or repeated to the face's size. */
    void box(double x0, double y0, double z0, double x1, double y1, double z1, Img top, Img south, Img north, Img west, Img east) {
        int wx = px(x1 - x0), wy = px(y1 - y0), wz = px(z1 - z0);
        if (top != null) {
            floor(fit(top, wx, wz), x0, z0, y1);
        }
        float was = shade;
        if (south != null) {
            south(fit(south, wx, wy), x0, z1, y1);
        }
        if (north != null) {
            shade = was * 0.7F;
            north(fit(north, wx, wy), x1, z0, y1);
        }
        shade = was * 0.82F;
        if (west != null) {
            west(fit(west, wz, wy), x0, z0, y1);
        }
        if (east != null) {
            east(fit(east, wz, wy), x1, z1, y1);
        }
        shade = was;
    }

    static int px(double blocks) {
        return (int) Math.round(blocks * 16);
    }

    /** A picture cut or repeated to w x h (never stretched). */
    static Img fit(Img img, int w, int h) {
        return img.w == w && img.h == h ? img : img.w >= w && img.h >= h ? img.sub(0, 0, w, h) : img.loose().tile(w, h);
    }

    /**
     * A picture standing up with its own thickness (its pixels' edges between its front and its back), as the mod's
     * standing things: its feet's middle at (cx, y0, cz); across (east-west) or along (north-south).
     */
    void sprite(Img img, double cx, double y0, double cz, double thick, boolean along) {
        img = img.hard().loose();
        double half = thick / 2;
        // (Local: s across the picture, d through it; onto the world by 'along'.)
        java.util.function.BiFunction<double[], Double, double[]> to = (sy, d) -> along
                ? v(cx + d, y0 + sy[1], cz + sy[0]) : v(cx + sy[0], y0 + sy[1], cz + d);
        double left = -img.w * PX / 2, top = img.h * PX;
        int tex = atlas.add(img);
        for (double d : new double[]{half, -half}) {
            Quad q = new Quad();
            put(q, 0, to.apply(new double[]{left, top}, d));
            put(q, 1, to.apply(new double[]{left, 0}, d));
            put(q, 2, to.apply(new double[]{left + img.w * PX, 0}, d));
            put(q, 3, to.apply(new double[]{left + img.w * PX, top}, d));
            st(q, 0, 0, img.w, img.h);
            q.tex = tex;
            q.shade = shade;
            quads.add(q);
        }
        for (int y = 0; y < img.h; y++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                for (int x = 0; x < img.w; ) {
                    if (!edge(img, x, y, 0, dir)) {
                        x++;
                        continue;
                    }
                    int end = x;
                    while (end + 1 < img.w && edge(img, end + 1, y, 0, dir)) {
                        end++;
                    }
                    double py = (img.h - y - (dir < 0 ? 0 : 1)) * PX;
                    Quad q = new Quad();
                    put(q, 0, to.apply(new double[]{left + x * PX, py}, -half));
                    put(q, 1, to.apply(new double[]{left + x * PX, py}, half));
                    put(q, 2, to.apply(new double[]{left + (end + 1) * PX, py}, half));
                    put(q, 3, to.apply(new double[]{left + (end + 1) * PX, py}, -half));
                    st(q, x, y + 0.25F, end + 1, y + 0.75F);
                    q.tex = tex;
                    q.shade = shade * (dir < 0 ? 1 : 0.7F);
                    quads.add(q);
                    x = end + 1;
                }
            }
        }
        for (int x = 0; x < img.w; x++) {
            for (int dir = -1; dir <= 1; dir += 2) {
                for (int y = 0; y < img.h; ) {
                    if (!edge(img, x, y, dir, 0)) {
                        y++;
                        continue;
                    }
                    int end = y;
                    while (end + 1 < img.h && edge(img, x, end + 1, dir, 0)) {
                        end++;
                    }
                    double sx = left + (x + (dir < 0 ? 0 : 1)) * PX;
                    Quad q = new Quad();
                    put(q, 0, to.apply(new double[]{sx, (img.h - y) * PX}, -half));
                    put(q, 1, to.apply(new double[]{sx, (img.h - end - 1) * PX}, -half));
                    put(q, 2, to.apply(new double[]{sx, (img.h - end - 1) * PX}, half));
                    put(q, 3, to.apply(new double[]{sx, (img.h - y) * PX}, half));
                    st(q, x + 0.25F, y, x + 0.75F, end + 1);
                    q.tex = tex;
                    q.shade = shade * 0.82F;
                    quads.add(q);
                    y = end + 1;
                }
            }
        }
    }

    private static boolean edge(Img img, int x, int y, int dx, int dy) {
        return img.opaque(x, y) && !img.opaque(x + dx, y + dy);
    }

    private static void put(Quad q, int k, double[] p) {
        q.v[k * 3] = (float) p[0];
        q.v[k * 3 + 1] = (float) p[1];
        q.v[k * 3 + 2] = (float) p[2];
    }

    private static void st(Quad q, float s0, float t0, float s1, float t1) {
        q.st[0] = s0;
        q.st[1] = t0;
        q.st[2] = s0;
        q.st[3] = t1;
        q.st[4] = s1;
        q.st[5] = t1;
        q.st[6] = s1;
        q.st[7] = t0;
    }

    /** Turned to whoever looks at it (a tree): its feet's middle at (x, y, z). */
    void stand(Img img, double x, double y, double z) {
        standing.add(new double[]{atlas.add(img.hard().loose()), x, y, z});
    }

    void solid(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (x1 > x0 && y1 > y0 && z1 > z0) {
            floors.add(new double[]{x0, y0, z0, x1, y1, z1});
        }
    }

    void wall(double x0, double y0, double z0, double x1, double y1, double z1) {
        if (x1 > x0 && y1 > y0 && z1 > z0) {
            walls.add(new double[]{x0, y0, z0, x1, y1, z1});
        }
    }

    /**
     * The model for the mod: assets/omori/headspace/&lt;id&gt;_built.bin (its quads, what stands turned, what is solid) and
     * its pictures, assets/omori/textures/headspace/&lt;id&gt;_built.png. Heights there: the map's lowest ground's top at 1
     * (as the mod's maps: its floor's block under it).
     */
    void write(Path assets, int id, int atlasWide) throws IOException {
        write(assets, String.valueOf(id), atlasWide);
    }

    /** The same under another name (a map's look at a story stage, BasilStages: "97_s2"). */
    void write(Path assets, String key, int atlasWide) throws IOException {
        atlas.pack(atlasWide);
        atlas.image().write(assets.resolve("textures/headspace/" + key + "_built.png"));
        Path file = assets.resolve("headspace/" + key + "_built.bin");
        Files.createDirectories(file.getParent());
        try (DataOutputStream out = new DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(file)))) {
            out.writeInt(0x4F424D31);
            out.writeInt(atlas.width);
            out.writeInt(atlas.height);
            out.writeInt(quads.size());
            for (Quad q : quads) {
                for (int k = 0; k < 4; k++) {
                    out.writeFloat(q.v[k * 3]);
                    out.writeFloat(q.v[k * 3 + 1] + 1);
                    out.writeFloat(q.v[k * 3 + 2]);
                    out.writeFloat(q.moving >= 0 ? q.st[k * 2] : atlas.ax[q.tex] + q.st[k * 2]);
                    out.writeFloat(q.moving >= 0 ? q.st[k * 2 + 1] : atlas.ay[q.tex] + q.st[k * 2 + 1]);
                }
                out.writeFloat(q.shade);
                // (0 drawn as it is, 1 a light, 2 and up drawn with the map's moving tiles' kind 0 and up.)
                out.writeByte(q.glow ? 1 : q.moving >= 0 ? 2 + q.moving : 0);
            }
            out.writeInt(standing.size());
            for (double[] s : standing) {
                Img img = atlas.imgs.get((int) s[0]);
                out.writeInt(atlas.ax[(int) s[0]]);
                out.writeInt(atlas.ay[(int) s[0]]);
                out.writeInt(img.w);
                out.writeInt(img.h);
                out.writeFloat((float) s[1]);
                out.writeFloat((float) s[2] + 1);
                out.writeFloat((float) s[3]);
            }
            for (List<double[]> boxes : List.of(floors, walls, ladders)) {
                out.writeInt(boxes.size());
                for (double[] b : boxes) {
                    out.writeFloat((float) b[0]);
                    out.writeFloat((float) b[1] + 1);
                    out.writeFloat((float) b[2]);
                    out.writeFloat((float) b[3]);
                    out.writeFloat((float) b[4] + 1);
                    out.writeFloat((float) b[5]);
                }
            }
        }
        System.out.println("map " + key + ": " + quads.size() + " quads, " + atlas.imgs.size() + " pictures in " + atlas.width + " x " + atlas.height
                + ", " + standing.size() + " standing, " + floors.size() + " floors, " + walls.size() + " walls, " + ladders.size() + " ladders -> " + file);
    }
}

/** The model drawn offline, as the game will draw it: to look it over before it is in the game. */
final class View {
    private View() {
    }

    /**
     * From eye, looking yaw degrees (Minecraft's: 0 south, 90 west, 180 north, -90 east) and pitch degrees (down positive),
     * fov degrees up to down.
     */
    static BufferedImage look(Mesh mesh, double[] eye, double yaw, double pitch, double fov, int width, int height) {
        Img atlasImg = packed(mesh);
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        // Minecraft: looking along (-sin yaw cos pitch, -sin pitch, cos yaw cos pitch).
        double[] f = {-Math.sin(ry) * Math.cos(rp), -Math.sin(rp), Math.cos(ry) * Math.cos(rp)};
        double[] r = {-Math.cos(ry), 0, -Math.sin(ry)};
        double[] u = {r[1] * f[2] - r[2] * f[1], r[2] * f[0] - r[0] * f[2], r[0] * f[1] - r[1] * f[0]};
        // (r x f gives down or up by handedness: keep the one whose y is positive.)
        if (u[1] < 0) {
            u = new double[]{-u[0], -u[1], -u[2]};
        }
        double focal = height / 2.0 / Math.tan(Math.toRadians(fov) / 2);
        int[] out = new int[width * height];
        Arrays.fill(out, 0xFF000000);
        double[] depth = new double[width * height];
        Arrays.fill(depth, Double.MAX_VALUE);
        final double[] ff = f, rr = r, uu = u;
        List<Quad> all = new ArrayList<>(mesh.quads);
        List<Quad> turned = new ArrayList<>();
        for (double[] s : mesh.standing) {
            Img img = mesh.atlas.imgs.get((int) s[0]);
            double dx = eye[0] - s[1], dz = eye[2] - s[3], len = Math.max(1e-6, Math.hypot(dx, dz));
            // (Across the line to the eye.)
            double ax = dz / len * img.w / 32.0, az = -dx / len * img.w / 32.0, top = img.h / 16.0;
            Quad q = new Quad();
            float[] vs = {(float) (s[1] - ax), (float) (s[2] + top), (float) (s[3] - az), (float) (s[1] - ax), (float) s[2], (float) (s[3] - az),
                    (float) (s[1] + ax), (float) s[2], (float) (s[3] + az), (float) (s[1] + ax), (float) (s[2] + top), (float) (s[3] + az)};
            System.arraycopy(vs, 0, q.v, 0, 12);
            float[] st = {0, 0, 0, img.h, img.w, img.h, img.w, 0};
            System.arraycopy(st, 0, q.st, 0, 8);
            q.tex = (int) s[0];
            turned.add(q);
        }
        all.addAll(turned);
        all.sort((a, b) -> Boolean.compare(a.glow, b.glow));
        for (Quad q : all) {
            // Its corners in the camera's space (x right, y up, z forward), each with its place in the atlas.
            double[][] poly = new double[4][];
            for (int k = 0; k < 4; k++) {
                double x = q.v[k * 3] - eye[0], y = q.v[k * 3 + 1] - eye[1], z = q.v[k * 3 + 2] - eye[2];
                poly[k] = new double[]{x * rr[0] + y * rr[1] + z * rr[2], x * uu[0] + y * uu[1] + z * uu[2], x * ff[0] + y * ff[1] + z * ff[2],
                        mesh.atlas.ax[q.tex] + q.st[k * 2], mesh.atlas.ay[q.tex] + q.st[k * 2 + 1]};
            }
            poly = clipNear(poly, 0.05);
            for (int k = 1; k + 1 < poly.length; k++) {
                triangle(out, depth, width, height, focal, poly[0], poly[k], poly[k + 1], atlasImg, q.shade, q.glow);
            }
        }
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        image.setRGB(0, 0, width, height, out, 0, width);
        return image;
    }

    private static final Map<Mesh, Img> PACKED = new HashMap<>();

    private static Img packed(Mesh mesh) {
        return PACKED.computeIfAbsent(mesh, m -> {
            if (m.atlas.ax == null || m.atlas.ax.length != m.atlas.imgs.size()) {
                m.atlas.pack(2048);
            }
            return m.atlas.image();
        });
    }

    private static double[][] clipNear(double[][] poly, double near) {
        List<double[]> out = new ArrayList<>();
        for (int k = 0; k < poly.length; k++) {
            double[] a = poly[k], b = poly[(k + 1) % poly.length];
            boolean ain = a[2] >= near, bin = b[2] >= near;
            if (ain) {
                out.add(a);
            }
            if (ain != bin) {
                double t = (near - a[2]) / (b[2] - a[2]);
                double[] c = new double[5];
                for (int i = 0; i < 5; i++) {
                    c[i] = a[i] + (b[i] - a[i]) * t;
                }
                out.add(c);
            }
        }
        return out.toArray(new double[0][]);
    }

    private static void triangle(int[] out, double[] depth, int width, int height, double focal, double[] a, double[] b, double[] c, Img atlas,
                                 float shade, boolean glow) {
        double ax = width / 2.0 + a[0] / a[2] * focal, ay = height / 2.0 - a[1] / a[2] * focal;
        double bx = width / 2.0 + b[0] / b[2] * focal, by = height / 2.0 - b[1] / b[2] * focal;
        double cx = width / 2.0 + c[0] / c[2] * focal, cy = height / 2.0 - c[1] / c[2] * focal;
        double area = (bx - ax) * (cy - ay) - (cx - ax) * (by - ay);
        if (Math.abs(area) < 1e-9) {
            return;
        }
        int x0 = (int) Math.max(0, Math.floor(Math.min(ax, Math.min(bx, cx)))), x1 = (int) Math.min(width - 1, Math.ceil(Math.max(ax, Math.max(bx, cx))));
        int y0 = (int) Math.max(0, Math.floor(Math.min(ay, Math.min(by, cy)))), y1 = (int) Math.min(height - 1, Math.ceil(Math.max(ay, Math.max(by, cy))));
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                double px = x + 0.5, py = y + 0.5;
                double w0 = ((bx - px) * (cy - py) - (cx - px) * (by - py)) / area;
                double w1 = ((cx - px) * (ay - py) - (ax - px) * (cy - py)) / area;
                double w2 = 1 - w0 - w1;
                if (w0 < -1e-9 || w1 < -1e-9 || w2 < -1e-9) {
                    continue;
                }
                double iz = w0 / a[2] + w1 / b[2] + w2 / c[2], z = 1 / iz;
                if (z >= depth[y * width + x] - (glow ? 0 : 1e-7)) {
                    continue;
                }
                double s = (w0 * a[3] / a[2] + w1 * b[3] / b[2] + w2 * c[3] / c[2]) * z, t = (w0 * a[4] / a[2] + w1 * b[4] / b[2] + w2 * c[4] / c[2]) * z;
                int texel = atlas.get((int) Math.floor(s), (int) Math.floor(t));
                int alpha = texel >>> 24;
                if (glow) {
                    if (alpha == 0) {
                        continue;
                    }
                    out[y * width + x] = Img.over(out[y * width + x], texel) | 0xFF000000;
                    continue;
                }
                if (alpha < 128) {
                    continue;
                }
                depth[y * width + x] = z;
                out[y * width + x] = 0xFF000000 | Math.round((texel >> 16 & 255) * shade) << 16 | Math.round((texel >> 8 & 255) * shade) << 8
                        | Math.round((texel & 255) * shade);
            }
        }
    }

    /** Pictures side by side, each with its name over it. */
    static void sheet(Path file, int columns, List<String> names, List<BufferedImage> pictures) throws IOException {
        int w = pictures.get(0).getWidth(), h = pictures.get(0).getHeight(), rows = (pictures.size() + columns - 1) / columns;
        BufferedImage out = new BufferedImage(columns * (w + 6) + 6, rows * (h + 24) + 6, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = out.createGraphics();
        g.setColor(new java.awt.Color(30, 32, 40));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 13));
        for (int i = 0; i < pictures.size(); i++) {
            int x = 6 + i % columns * (w + 6), y = 6 + i / columns * (h + 24);
            g.setColor(java.awt.Color.WHITE);
            g.drawString(names.get(i), x + 2, y + 14);
            g.drawImage(pictures.get(i), x, y + 18, null);
        }
        g.dispose();
        Files.createDirectories(file.toAbsolutePath().getParent());
        ImageIO.write(out, "png", file.toFile());
    }
}
