import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The OLD SHOE's clearing (map 97): the plants OMORI lays in its ground's layers that the mod's hand-painted ground
 * (textures/headspace/97.png, one of tools/headspace Hs.USER_GROUND) still shows lying flat, taken out of that picture
 * and made things of the map, standing up where they are drawn, as the clearing's other flowers and tufts already are
 * (style 14, HsMap.Thing.decor: turning to whoever looks, as the trees): the two plant pots and the jars at the shoe's
 * foot (DW_INTERIOR's tiles) and the flowers and tufts of the layer "GROUND- III" (so spelt: the flat generator read
 * none of that layer's plants, 47 of them over the map) (the user's "cojer las plantas que estaban en la textura 2d en el suelo de la casa de basil eliminarlas de la
 * textura y en su lugar hacerlas en un modelo 3d en ese mismo lugar como las demas plantas fuera de esa zona",
 * 2026-12-13). Their pictures are OMORI's own tiles, cut to what shows, added to the map's things atlas
 * (textures/headspace/97_things.png, in a band under what it holds; grown if it has no room, "atlasHeight"); the pots'
 * and jars' tiles keep OMORI's collision (the json's cells: shut). Then every standing plant is painted out of the
 * ground picture, as the mod does when it loads it (client/HeadspaceGrounds.erase: a pixel exactly as the thing's
 * picture has it), but each pixel taken out is given the colour of the nearest that stays, along its row first, so
 * that the ground goes on under the plant as beside it (grass, the pink, water), and the file holds no plant that
 * stands.
 *
 * <p>BasilPlants &lt;omoriFiles&gt; &lt;assets&gt;: rewrites 97.png, 97_things.png and 97.json ("things",
 * "atlasHeight"). Run once on the committed files: a plant already among the things is not added again.
 */
final class BasilPlants {
    static final int DECOR = 14, TILE = 32;
    /** Hs.DECOR's tiles of DW_VastForest ("x,y"): the grass and flowers the flat generator stands. */
    static final Set<String> FOREST_PLANTS = Set.of("2,0", "3,0", "4,0", "0,1", "1,1", "2,1", "3,1", "4,1", "0,2", "1,2", "2,2", "3,2", "4,2",
            "0,3", "1,3", "2,3", "3,3", "4,3", "4,6", "4,7", "4,8", "6,20");
    /** The layers that are not drawings of the ground: OMORI's shade, its collision and regions. */
    static final Set<String> NOT_GROUND = Set.of("ABOVE ALL - II", "COLLISION", "REGION");

    private BasilPlants() {
    }

    /** Whether that tile of that tileset is a plant to stand. */
    static boolean plant(Tmap.Ts ts, int local) {
        String name = ts.name().toLowerCase(Locale.ROOT);
        if (name.contains("interior")) {
            return true;
        }
        return name.contains("vastforest") && FOREST_PLANTS.contains(local % ts.cols() + "," + local / ts.cols());
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), assets = Path.of(args[1]);
        Tmap m = Tmap.load(dl, "97");
        Path jsonFile = assets.resolve("headspace/97.json"), atlasFile = assets.resolve("textures/headspace/97_things.png"),
                groundFile = assets.resolve("textures/headspace/97.png");
        JsonObject json = JsonParser.parseString(Files.readString(jsonFile, StandardCharsets.UTF_8)).getAsJsonObject();
        Img atlas = Img.read(atlasFile), ground = Img.read(groundFile);
        JsonArray things = json.getAsJsonArray("things");
        // The plants OMORI lays in its ground's layers that are not things yet, each as its tile's picture cut to what shows.
        List<int[]> found = new ArrayList<>();
        List<Img> pics = new ArrayList<>();
        List<Long> tiles = new ArrayList<>();
        for (var layer : m.layers.entrySet()) {
            if (NOT_GROUND.stream().anyMatch(n -> layer.getKey().toUpperCase(Locale.ROOT).contains(n))) {
                continue;
            }
            long[] gids = layer.getValue();
            for (int ty = 0; ty < m.h; ty++) {
                for (int tx = 0; tx < m.w; tx++) {
                    long gid = gids[ty * m.w + tx];
                    if (gid == 0) {
                        continue;
                    }
                    Tmap.Ts ts = m.set(gid);
                    int local = (int) (gid - ts.first());
                    if (!plant(ts, local)) {
                        continue;
                    }
                    Img tile = m.tile(gid);
                    int[] b = tile.bounds();
                    if (b == null) {
                        continue;
                    }
                    int left = tx * TILE + b[0], top = ty * TILE + b[1];
                    if (has(things, left, top, b[2], b[3]) || hasIn(found, left, top, b[2], b[3])) {
                        continue;
                    }
                    found.add(new int[]{tx, ty, left, top, b[2], b[3]});
                    pics.add(tile.sub(b[0], b[1], b[2], b[3]).hard());
                    tiles.add(gid);
                    System.out.println("NOTE a plant not yet standing at tile " + tx + "," + ty + " (" + layer.getKey() + ": " + ts.name() + " " + local + "): " + b[2] + " x " + b[3] + " px at " + left + "," + top);
                }
            }
        }
        // Room for their pictures (one a tile: the same clump of flowers stands in many places): a band at the atlas's foot,
        // under the lowest row that shows anything; grown if there is none.
        if (!found.isEmpty()) {
            int lowest = -1;
            for (int y = atlas.h - 1; y >= 0 && lowest < 0; y--) {
                for (int x = 0; x < atlas.w; x++) {
                    if ((atlas.p[y * atlas.w + x] >>> 24) != 0) {
                        lowest = y;
                        break;
                    }
                }
            }
            int band = lowest + 1, need = 0, wide = 0;
            java.util.Map<Long, int[]> placed = new java.util.HashMap<>();
            for (int i = 0; i < pics.size(); i++) {
                if (placed.putIfAbsent(tiles.get(i), new int[0]) == null) {
                    need = Math.max(need, pics.get(i).h);
                    wide += pics.get(i).w + 1;
                }
            }
            placed.clear();
            if (wide > atlas.w) {
                throw new IllegalStateException("the new pictures are wider than the atlas: " + wide);
            }
            if (band + need > atlas.h) {
                int grown = (band + need + 31) / 32 * 32;
                Img bigger = new Img(atlas.w, grown);
                bigger.blit(atlas, 0, 0);
                atlas = bigger;
                System.out.println("NOTE the things atlas grown to " + atlas.w + " x " + atlas.h);
            }
            int u = 0;
            for (int i = 0; i < found.size(); i++) {
                int[] f = found.get(i);
                Img pic = pics.get(i);
                int[] uv = placed.get(tiles.get(i));
                if (uv == null) {
                    atlas.blit(pic, u, band);
                    uv = new int[]{u, band};
                    placed.put(tiles.get(i), uv);
                    u += pic.w + 1;
                }
                JsonArray t = new JsonArray();
                for (int v : new int[]{uv[0], uv[1], pic.w, pic.h, f[2], f[3], f[3] + pic.h - 1, pic.w / 2, DECOR}) {
                    t.add(v);
                }
                things.add(t);
            }
            json.remove("atlasWidth");
            json.remove("atlasHeight");
            json.addProperty("atlasWidth", atlas.w);
            json.addProperty("atlasHeight", atlas.h);
        }
        // The ground without what stands: each thing's pixels where the ground has them exactly as its picture does.
        boolean[] erase = new boolean[ground.w * ground.h];
        int erased = 0, kept = 0;
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(8).getAsInt() != DECOR) {
                continue;
            }
            int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), w = t.get(2).getAsInt(), h = t.get(3).getAsInt(), left = t.get(4).getAsInt(), top = t.get(5).getAsInt();
            int missed = 0;
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    int gx = left + px, gy = top + py;
                    if (gx < 0 || gy < 0 || gx >= ground.w || gy >= ground.h) {
                        continue;
                    }
                    int c = atlas.p[(v + py) * atlas.w + u + px];
                    if ((c >>> 24) < 128) {
                        continue;
                    }
                    if (ground.p[gy * ground.w + gx] == c) {
                        if (!erase[gy * ground.w + gx]) {
                            erase[gy * ground.w + gx] = true;
                            erased++;
                        }
                    } else {
                        missed++;
                    }
                }
            }
            if (missed > 0) {
                kept++;
                System.out.println("NOTE a standing plant's picture is not in the ground pixel for pixel at " + left + "," + top + " (" + w + " x " + h + "): " + missed + " px differ (left as painted)");
            }
        }
        int[] filled = ground.p.clone();
        for (int y = 0; y < ground.h; y++) {
            for (int x = 0; x < ground.w; x++) {
                if (!erase[y * ground.w + x]) {
                    continue;
                }
                boolean got = false;
                for (int d = 1; d <= 2 * TILE && !got; d++) {
                    for (int[] s : new int[][]{{x - d, y}, {x + d, y}, {x, y - d}, {x, y + d}}) {
                        if (s[0] >= 0 && s[1] >= 0 && s[0] < ground.w && s[1] < ground.h && !erase[s[1] * ground.w + s[0]]) {
                            filled[y * ground.w + x] = ground.p[s[1] * ground.w + s[0]];
                            got = true;
                            break;
                        }
                    }
                }
            }
        }
        System.arraycopy(filled, 0, ground.p, 0, filled.length);
        System.out.println("NOTE " + found.size() + " plants made things; " + erased + " px of standing plants painted out of the ground; " + kept + " things not wholly in the ground as drawn");
        ground.write(groundFile);
        atlas.write(atlasFile);
        Files.writeString(jsonFile, new com.google.gson.Gson().toJson(json), StandardCharsets.UTF_8);
    }

    /** Whether a thing of that place and size is among the things already. */
    static boolean has(JsonArray things, int left, int top, int w, int h) {
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(4).getAsInt() == left && t.get(5).getAsInt() == top && t.get(2).getAsInt() == w && t.get(3).getAsInt() == h) {
                return true;
            }
        }
        return false;
    }

    static boolean hasIn(List<int[]> found, int left, int top, int w, int h) {
        for (int[] f : found) {
            if (f[2] == left && f[3] == top && f[4] == w && f[5] == h) {
                return true;
            }
        }
        return false;
    }
}
