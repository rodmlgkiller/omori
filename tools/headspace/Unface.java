import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.*;

/**
 * The cliff faces OMORI draws flat on the Vast Forest's grounds painted out: the purple sides of its drops (water's
 * banks, raised ground drawn where the mod has no height for it) that, lying flat on the ground in 3D, show a drop that
 * isn't there. Where a face meets water, the water's own pattern (its tile, repeated as everywhere else) goes on up to
 * the grass's edge (its blades), the dark line along the water's edge with it; elsewhere the ground below it (the map's
 * plain grass tile), the blades along its top with it.
 * <p>
 * Also, raised ground's rounded corner as OMORI draws it, on a tile on the ground now (a raised one lowered by the
 * LEVEL WAND): see-through beyond its dark line, where in 3D the ground goes on square to the raised tiles round it (or
 * to where nothing is drawn): painted with the map's grass, the corner's dark line and blades with it.
 * <p>
 * Left as they are: the tiles the mod stands up or draws from (raised cliffs, 'f' tiles with a height; stairs, the tile
 * over them, ladders, rocks; the map's own grass tile, and its wall tile where its sheer cliffs are drawn from it), and
 * the tiles it draws as plain grass anyway (raised ground's tops).
 * <p>
 * Usage: java -cp gson.jar Unface.java &lt;resources&gt; [--out dir] [--debug dir] ids...
 * (resources: src/main/resources/assets/omori; without --out the grounds are written over.)
 */
public class Unface {

    /** Faces' colours (OMORI's DW_VastForest), and how far off a pixel may be (hand-painted grounds). */
    static final int[] FACE = {0xD2A6EA, 0xC08BDD, 0xBB95D0, 0xC598DE, 0xAF60C2};
    static final int FACE_NEAR = 6;
    /** Water's two colours; the dark line where a face (or a bank) meets it. */
    static final int[] WATER = {0x505FFF, 0x858FFF};
    static final int[] SHORE = {0x213B8A, 0x2F3A94};
    /** Grass's edge: its blades' outline and tips. */
    static final int[] BLADES = {0x257DBC, 0x37CFD2};
    /** Smaller bits of those colours are something else (a flower's petals). */
    static final int SMALLEST = 10;
    /** How far round a face its neighbours are looked at; how much of them must be water for it to be a bank. */
    static final int RING = 4;
    static final double BANK = 0.25;
    /** How far over a face painted with grass its blades are taken out too. */
    static final int BLADES_OVER = 7;
    /**
     * How far from a face along water the water is drawn again as its tile (its light line along its old edge, where
     * the face was, is in the middle of it now).
     */
    static final int WATER_EDGE = 8;

    static boolean near(int c, int[] set, int d) {
        for (int s : set) {
            if (Math.abs((c >> 16 & 255) - (s >> 16 & 255)) <= d && Math.abs((c >> 8 & 255) - (s >> 8 & 255)) <= d
                    && Math.abs((c & 255) - (s & 255)) <= d) return true;
        }
        return false;
    }

    static boolean opaque(int c) {
        return (c >>> 24) == 255;
    }

    /** Nothing drawn there (or next to nothing). */
    static boolean clear(int c) {
        return (c >>> 24) < 128;
    }

    static final int[][] SIDES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    public static void main(String[] args) throws Exception {
        Path res = Path.of(args[0]);
        Path out = null, debug = null;
        List<Integer> ids = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            if (args[i].equals("--out")) out = Path.of(args[++i]);
            else if (args[i].equals("--debug")) debug = Path.of(args[++i]);
            else ids.add(Integer.parseInt(args[i]));
        }
        Map<Integer, BufferedImage> grounds = new LinkedHashMap<>();
        for (int id : ids) grounds.put(id, ImageIO.read(res.resolve("textures/headspace/" + id + ".png").toFile()));
        int[] water = waterTile(grounds.values());
        System.out.println("water tile: " + (water == null ? "none" : "found"));
        for (int id : ids) {
            JsonObject map = JsonParser.parseString(Files.readString(res.resolve("headspace/" + id + ".json"))).getAsJsonObject();
            BufferedImage ground = grounds.get(id);
            BufferedImage marks = debug == null ? null : new BufferedImage(ground.getWidth(), ground.getHeight(), BufferedImage.TYPE_INT_ARGB);
            int[] done = unface(map, ground, water, marks);
            System.out.printf("map %d: %d faces painted out (%d with water, %d with grass, %d left), %d holes filled, %d pixels%n", id,
                    done[0], done[1], done[2], done[3], done[5], done[4]);
            if (done[4] > 0) {
                Path to = (out == null ? res.resolve("textures/headspace") : out).resolve(id + ".png");
                Files.createDirectories(to.getParent());
                ImageIO.write(ground, "png", to.toFile());
            }
            if (marks != null) {
                Files.createDirectories(debug);
                ImageIO.write(marks, "png", debug.resolve(id + "_faces.png").toFile());
            }
        }
    }

    /** The water's tile: the picture most of its whole tiles have (it repeats every tile, aligned with them). */
    static int[] waterTile(Collection<BufferedImage> grounds) {
        Map<String, int[]> pictures = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        for (BufferedImage g : grounds) {
            for (int ty = 0; ty < g.getHeight() / 32; ty++) {
                for (int tx = 0; tx < g.getWidth() / 32; tx++) {
                    int[] p = new int[32 * 32];
                    boolean all = true;
                    for (int y = 0; y < 32 && all; y++) {
                        for (int x = 0; x < 32; x++) {
                            int c = g.getRGB(tx * 32 + x, ty * 32 + y);
                            if (c != (0xFF000000 | WATER[0]) && c != (0xFF000000 | WATER[1])) {
                                all = false;
                                break;
                            }
                            p[y * 32 + x] = c;
                        }
                    }
                    if (!all) continue;
                    String key = Arrays.toString(p);
                    pictures.putIfAbsent(key, p);
                    counts.merge(key, 1, Integer::sum);
                }
            }
        }
        return counts.isEmpty() ? null : pictures.get(Collections.max(counts.entrySet(), Map.Entry.comparingByValue()).getKey());
    }

    /**
     * The map's flat faces painted out of its ground (marks, if given: each face's pixels, blue for water, green for
     * grass, red for neither; holes filled, magenta); how many faces (all, water, grass, neither), pixels, and holes.
     */
    static int[] unface(JsonObject map, BufferedImage g, int[] water, BufferedImage marks) {
        int tw = map.get("width").getAsInt(), th = map.get("height").getAsInt();
        int w = g.getWidth(), h = g.getHeight();
        JsonArray levels = map.getAsJsonArray("levels"), kinds = map.getAsJsonArray("kinds");
        int[] grassAt = map.has("grass") ? new int[]{map.getAsJsonArray("grass").get(0).getAsInt(), map.getAsJsonArray("grass").get(1).getAsInt()} : null;
        int[] wallAt = map.has("wall") ? new int[]{map.getAsJsonArray("wall").get(0).getAsInt(), map.getAsJsonArray("wall").get(1).getAsInt()} : null;
        // (Its wall tile is drawn from only for its sheer cliffs.)
        boolean sheer = map.has("sheer") && map.get("sheer").getAsBoolean();
        // The grass tile (to paint with), before anything is painted.
        int[] grass = null;
        if (grassAt != null) {
            grass = new int[32 * 32];
            for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) grass[y * 32 + x] = g.getRGB(grassAt[0] * 32 + x, grassAt[1] * 32 + y);
        }
        // Which tiles are drawn flat as they are (and may be painted).
        boolean[] flat = new boolean[tw * th];
        int[] heights = new int[tw * th];
        for (int ty = 0; ty < th; ty++) {
            String kr = kinds.get(ty).getAsString(), lr = levels.get(ty).getAsString();
            for (int tx = 0; tx < tw; tx++) {
                char kind = tx < kr.length() ? kr.charAt(tx) : '.';
                int level = tx < lr.length() ? lr.charAt(tx) - '0' : 0;
                boolean used = kind == 'r' || kind == 't' || kind == 'l' || kind == 'k' || kind == 'f' && level > 0
                        || grassAt != null && tx == grassAt[0] && ty == grassAt[1] || sheer && wallAt != null && tx == wallAt[0] && ty == wallAt[1];
                // (Raised ground's tops are drawn as plain grass, not as they are.)
                boolean plain = level > 0 && grassAt != null;
                flat[ty * tw + tx] = !used && !plain;
                heights[ty * tw + tx] = level;
            }
        }
        java.util.function.IntPredicate editable = p -> {
            int x = p % w, y = p / w;
            return x / 32 < tw && y / 32 < th && flat[y / 32 * tw + x / 32];
        };
        int painted = 0, holes = 0;
        BitSet paintedAt = new BitSet(w * h);
        int[] stack = new int[w * h];
        // Those corners: see-through pixels of the flat ground (in pieces, 4 ways round) against raised tiles, and
        // elsewhere against the ground's edge (its dark line, blades, face): not out to the map's edge, nor to ground
        // level with nothing drawn on it; not against other things drawn (a ladder's rungs; the ground itself, drawn so).
        if (grass != null) {
            boolean[] seen = new boolean[w * h];
            for (int start = 0; start < w * h; start++) {
                if (seen[start] || !editable.test(start) || !clear(g.getRGB(start % w, start / w))) continue;
                List<Integer> px = new ArrayList<>();
                boolean walled = true, raised = false;
                int edge = 0, other = 0;
                int sp = 0;
                stack[sp++] = start;
                seen[start] = true;
                while (sp > 0) {
                    int p = stack[--sp];
                    px.add(p);
                    int x = p % w, y = p / w;
                    for (int[] s : SIDES) {
                        int nx = x + s[0], ny = y + s[1];
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h || nx / 32 >= tw || ny / 32 >= th) {
                            walled = false;
                            continue;
                        }
                        int q = ny * w + nx, c = g.getRGB(nx, ny);
                        boolean see = clear(c);
                        if (editable.test(q)) {
                            if (see && !seen[q]) {
                                seen[q] = true;
                                stack[sp++] = q;
                            } else if (!see) {
                                if (near(c, SHORE, 16) || near(c, BLADES, 8) || near(c, FACE, FACE_NEAR)) edge++;
                                else other++;
                            }
                        } else if (heights[ny / 32 * tw + nx / 32] > 0) {
                            raised = true;
                        } else if (see) {
                            walled = false;
                        } else {
                            other++;
                        }
                    }
                }
                if (!walled || !raised || other > edge / 10) continue;
                holes++;
                int x0 = w, y0 = h, x1 = 0, y1 = 0;
                for (int p : px) {
                    x0 = Math.min(x0, p % w / 32);
                    x1 = Math.max(x1, p % w / 32);
                    y0 = Math.min(y0, p / w / 32);
                    y1 = Math.max(y1, p / w / 32);
                }
                System.out.printf("  hole of %d pixels on tiles %d..%d, %d..%d%n", px.size(), x0, x1, y0, y1);
                // Its pixels, and round it the edge's blades and (right by it) its dark line.
                Set<Integer> paint = new HashSet<>(px);
                for (int p : px) {
                    int x = p % w, y = p / w;
                    for (int dy = -BLADES_OVER; dy <= BLADES_OVER; dy++) {
                        for (int dx = -BLADES_OVER; dx <= BLADES_OVER; dx++) {
                            int nx = x + dx, ny = y + dy;
                            if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                            int q = ny * w + nx;
                            if (!editable.test(q)) continue;
                            int c = g.getRGB(nx, ny);
                            boolean close = Math.abs(dx) <= 2 && Math.abs(dy) <= 2;
                            if (near(c, BLADES, 8) || near(c, SHORE, 16) && close) paint.add(q);
                        }
                    }
                }
                for (int p : paint) {
                    int x = p % w, y = p / w;
                    g.setRGB(x, y, grass[(y & 31) * 32 + (x & 31)]);
                    if (marks != null) marks.setRGB(x, y, 0xC0FF33FF);
                    paintedAt.set(p);
                    painted++;
                }
            }
        }
        // Faces' pixels, in pieces (8 ways round).
        boolean[] face = new boolean[w * h];
        for (int p = 0; p < w * h; p++) {
            int c = g.getRGB(p % w, p / w);
            face[p] = opaque(c) && near(c, FACE, FACE_NEAR) && editable.test(p);
        }
        int[] piece = new int[w * h];
        Arrays.fill(piece, -1);
        int pieces = 0, waterFaces = 0, grassFaces = 0, left = 0;
        for (int start = 0; start < w * h; start++) {
            if (!face[start] || piece[start] >= 0) continue;
            // One face: its pixels.
            List<Integer> px = new ArrayList<>();
            int sp = 0;
            stack[sp++] = start;
            piece[start] = pieces;
            while (sp > 0) {
                int p = stack[--sp];
                px.add(p);
                int x = p % w, y = p / w;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                        int q = ny * w + nx;
                        if (face[q] && piece[q] < 0) {
                            piece[q] = pieces;
                            stack[sp++] = q;
                        }
                    }
                }
            }
            int id = pieces++;
            // (A bit of a face's colours too small to be one is something else: a flower's petals; but not by water.)
            if (px.size() < SMALLEST && !byWater(g, px, w, h)) continue;
            // What is round it: water, grass, or something else.
            int waterN = 0, grassN = 0, otherN = 0;
            Map<Integer, Integer> others = new HashMap<>();
            Set<Integer> ring = new HashSet<>();
            for (int p : px) {
                int x = p % w, y = p / w;
                for (int dy = -RING; dy <= RING; dy++) {
                    for (int dx = -RING; dx <= RING; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                        int q = ny * w + nx;
                        if (piece[q] == id || !ring.add(q)) continue;
                        int c = g.getRGB(nx, ny);
                        if (!opaque(c) || near(c, SHORE, 16) || near(c, BLADES, 8) || near(c, FACE, FACE_NEAR)) continue;
                        if (near(c, WATER, 6)) waterN++;
                        else if (grass != null && isGrass(c, grass)) grassN++;
                        else {
                            otherN++;
                            others.merge(c, 1, Integer::sum);
                        }
                    }
                }
            }
            int all = waterN + grassN + otherN;
            boolean bank = water != null && all > 0 && waterN >= BANK * all;
            boolean onGrass = !bank && grass != null && grassN >= otherN;
            int colour = bank ? 0x3355FF : onGrass ? 0x33CC33 : 0xFF3333;
            if (bank) waterFaces++;
            else if (onGrass) grassFaces++;
            else left++;
            if (!bank && !onGrass) {
                // (Neither: shown, not painted.)
                if (marks != null) for (int p : px) marks.setRGB(p % w, p / w, 0xC0000000 | colour);
                continue;
            }
            // Its pixels, and with them: along water, the dark line at its foot; on grass, the blades over it.
            Set<Integer> paint = new HashSet<>(px);
            for (int p : px) {
                int x = p % w, y = p / w;
                int reach = bank ? WATER_EDGE : BLADES_OVER;
                for (int dy = -reach; dy <= reach; dy++) {
                    for (int dx = -reach; dx <= reach; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                        int q = ny * w + nx;
                        if (!editable.test(q)) continue;
                        int c = g.getRGB(nx, ny);
                        boolean close = Math.abs(dx) <= 2 && Math.abs(dy) <= 2;
                        if (bank ? near(c, SHORE, 16) || near(c, WATER, 6) : near(c, BLADES, 8) || near(c, SHORE, 16) && close) {
                            paint.add(q);
                        }
                    }
                }
            }
            for (int p : paint) {
                int x = p % w, y = p / w;
                int c = bank ? water[(y & 31) * 32 + (x & 31)] : grass[(y & 31) * 32 + (x & 31)];
                g.setRGB(x, y, c);
                if (marks != null) marks.setRGB(x, y, 0xC0000000 | colour);
                paintedAt.set(p);
                painted++;
            }
        }
        // Round what was painted, what is left of the old edges' lines (a pixel thick) where they are in the middle of
        // something now: a dark line with water on both sides of it, water; one of the water's (or a dark one) with
        // grass on both sides, grass.
        if (painted > 0) {
            boolean[] round = new boolean[tw * th];
            for (int p = 0; p < w * h; p++) {
                if (!paintedAt.get(p)) continue;
                int tx = p % w / 32, ty = p / w / 32;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    int nx = tx + dx, ny = ty + dy;
                    if (nx >= 0 && ny >= 0 && nx < tw && ny < th) round[ny * tw + nx] = true;
                }
            }
            for (int pass = 0; pass < 2; pass++) {
                Map<Integer, Integer> lines = new HashMap<>();
                for (int y = 1; y < h - 1; y++) {
                    for (int x = 1; x < w - 1; x++) {
                        int p = y * w + x;
                        if (x / 32 >= tw || y / 32 >= th || !round[y / 32 * tw + x / 32] || !editable.test(p)) continue;
                        int c = g.getRGB(x, y);
                        boolean shore = near(c, SHORE, 16), wet = near(c, WATER, 6);
                        if (!shore && !wet) continue;
                        int up = g.getRGB(x, y - 1), down = g.getRGB(x, y + 1), l = g.getRGB(x - 1, y), r = g.getRGB(x + 1, y);
                        if (shore && water != null && (near(up, WATER, 6) && near(down, WATER, 6) || near(l, WATER, 6) && near(r, WATER, 6))) {
                            lines.put(p, water[(y & 31) * 32 + (x & 31)]);
                        } else if (grass != null && (isGrass(up, grass) && isGrass(down, grass) || isGrass(l, grass) && isGrass(r, grass))) {
                            lines.put(p, grass[(y & 31) * 32 + (x & 31)]);
                        }
                    }
                }
                for (var e : lines.entrySet()) {
                    int x = e.getKey() % w, y = e.getKey() / w;
                    g.setRGB(x, y, e.getValue());
                    if (marks != null) marks.setRGB(x, y, 0xC0FFFF33);
                    painted++;
                }
            }
        }
        return new int[]{waterFaces + grassFaces + left, waterFaces, grassFaces, left, painted, holes};
    }

    /** Whether water is right by those pixels (within 2). */
    static boolean byWater(BufferedImage g, List<Integer> px, int w, int h) {
        for (int p : px) {
            int x = p % w, y = p / w;
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -2; dx <= 2; dx++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx >= 0 && ny >= 0 && nx < w && ny < h && near(g.getRGB(nx, ny), WATER, 6)) return true;
                }
            }
        }
        return false;
    }

    /** Whether a colour is the grass's (one of its tile's colours, but its blades). */
    static boolean isGrass(int c, int[] grass) {
        for (int s : grass) if ((s & 0xFFFFFF) == (c & 0xFFFFFF)) return true;
        return near(c, new int[]{0xD2FFDD}, 8);
    }
}
