import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.regex.*;

/**
 * OMORI's Vast Forest maps for the mod: per map, its pictures (floor, whole, canopy, standing things) and its data
 * (cells, edges, things, transfers). Usage: Hs <vfDir> <resDir> <debugDir> <mapIds...>
 * <p>
 * Cells: '.' walkable, '#' raised (forest), '~' solid but flat (water: animated tiles), 'o' solid (a standing thing or
 * nothing to show), ',' walkable with canopy over it.
 */
public class Hs {
    /**
     * Maps whose ground picture (textures/headspace/<id>.png) the user edited by hand (90: NORTH COAST's edges and pier, drawn
     * again by Repaint.java as the user asked; PYREFLY FOREST's, 154-163 and 349-354: their squares cleaned by Clearings.java
     * and their rails mended, as the user asked).
     */
    static final Set<Integer> USER_GROUND = Set.of(152, 153, 92, 95, 97, 99, 100, 101, 102, 103, 104, 105, 90,
            154, 155, 156, 157, 158, 159, 160, 161, 162, 163, 349, 350, 351, 352, 353, 354);
    /**
     * Grass and flowers of the forests' tilesets (tileset -> its tiles "x,y"): not drawn on the ground, they stand up on
     * their own (style 14).
     */
    static final Map<String, Set<String>> DECOR = Map.of(
            // Tufts (2..4, 0); flowers and bell flowers (0..4, 1..3); single flowers down column 4; three flowers (6, 20:
            // NORTH COAST's).
            "DW_VastForest.json", Set.of("2,0", "3,0", "4,0", "0,1", "1,1", "2,1", "3,1", "4,1", "0,2", "1,2", "2,2", "3,2", "4,2",
                    "0,3", "1,3", "2,3", "3,3", "4,3", "4,6", "4,7", "4,8", "6,20"),
            // Tufts and leafy sprouts; flowers, bell flowers, roses, lavender, glowing buds.
            "DW_Pyrefly.json", Set.of("4,0", "5,1", "14,4", "15,4", "14,5", "14,6", "12,2", "2,1", "3,1", "8,1", "9,1", "4,4", "5,5",
                    "2,6", "3,6", "4,6", "5,6", "2,7", "3,7", "4,7", "5,7", "2,8", "3,8", "4,8", "13,2", "14,2", "15,2", "13,3", "14,3",
                    "15,3", "15,5"));

    /**
     * BLACK SPACE's sequences' areas (map, tiles x0, y0, x1, y1 inclusive) whose drawings stay on the floor (puddles, rugs,
     * what lies there), and whose drawings float up in the sky, lying flat (clouds: style 15).
     */
    static final int[][] FLAT_AREAS = {
            // SUBCONSCIOUS SPILL: its rainbow puddles, the blue pond, the dog asleep; the glitch.
            {445, 39, 41, 67, 62}, {445, 44, 60, 79, 71}, {445, 44, 72, 72, 79},
            // RAFT STUMP: its river and banks.
            {304, 0, 23, 99, 34},
            // NEIGHBORHOOD: the hopscotch chalked on the road, the dark pile by BASIL.
            {505, 83, 31, 91, 36}, {505, 44, 85, 52, 89},
            // SAFE SPOT: its pale puddles.
            {507, 49, 37, 49, 37}, {507, 63, 40, 63, 40}, {507, 83, 49, 83, 49}, {507, 61, 60, 61, 60}, {507, 64, 48, 64, 48},
            {507, 58, 30, 58, 30}, {507, 62, 41, 62, 41}, {507, 53, 56, 53, 56},
            // ELEVATOR: the ladders between its decks (walked along).
            {460, 23, 15, 23, 24}, {460, 20, 29, 20, 35}, {460, 23, 41, 23, 46}, {460, 30, 52, 30, 77},
            {460, 22, 33, 22, 33}, {460, 22, 44, 22, 44}, {460, 29, 64, 29, 64},
            // RAFT: the leaves along its path's edges and the shore (not the stump in the middle, nor the rocks off it).
            {463, 3, 25, 9, 88}, {463, 11, 25, 17, 88}, {463, 18, 25, 20, 32}};
    static final int[][] SKY_AREAS = {
            // SUBCONSCIOUS SPILL: its clouds.
            {445, 52, 3, 64, 9}, {445, 58, 14, 70, 19}, {445, 53, 18, 69, 23}, {445, 68, 23, 79, 29}, {445, 17, 37, 26, 41},
            // NEIGHBORHOOD: the clouds over it (not the rope hanging down at column 14).
            {505, 0, 0, 12, 9}, {505, 16, 0, 95, 9}};

    /**
     * BLACK SPACE's areas whose drawings get a style of their own: map, tiles x0, y0, x1, y1, style (1: upright against
     * a wall; 16: a table, its top lying flat at its height, its front and legs standing; 17: SNOWY HILL's church, built
     * in 3D; 3, 4, 5: the playground's hanging bars, swings and slide, built as FOREST PLAYGROUND's).
     */
    static final int[][] STYLE_AREAS = {
            // CAT DISSECTION: the shelves along its back wall, MEWO's table.
            {451, 6, 9, 12, 11, 1}, {451, 7, 13, 11, 15, 16},
            // SNOWY HILL's church, built in 3D.
            {455, 19, 9, 19, 9, 17},
            // PLAYGROUND's hanging bars (the same picture as FOREST PLAYGROUND's): built as a frame, as there.
            {464, 10, 23, 10, 23, 3},
            // Its swings and slide too (FOREST PLAYGROUND's pictures, cut close): built as there.
            {464, 6, 20, 6, 20, 4}, {464, 13, 19, 13, 19, 5}};

    static int areaStyle(int id, int tx, int ty, int otherwise) {
        for (int[] a : STYLE_AREAS) if (a[0] == id && tx >= a[1] && tx <= a[3] && ty >= a[2] && ty <= a[4]) return a[5];
        return otherwise;
    }

    /**
     * Areas (map, tiles x0, y0, x1, y1 inclusive) walked on whatever OMORI's collision says: RAFT STUMP's river and its
     * banks, where its ride is watched from; the white drawing in the middle of the playground's ground.
     */
    static final int[][] OPEN = {{304, 0, 24, 99, 34}, {92, 18, 23, 18, 24}};

    static boolean inArea(int[][] areas, int id, int tx, int ty) {
        for (int[] a : areas) if (a[0] == id && tx >= a[1] && tx <= a[3] && ty >= a[2] && ty <= a[4]) return true;
        return false;
    }

    /**
     * BLACK SPACE's sequences: their drawings (on nothing: black where nothing is drawn) stand up, as the forests'
     * trees do: each drawing (its bits within 2 px of each other together) of at least 24 x 24 px, turning to the camera
     * or, wider than 3 tiles, upright facing south; but what fills its box in one colour (glitch squares) and what is
     * in FLAT_AREAS stay on the floor, and what is in SKY_AREAS floats up, lying (style 15).
     */
    static void standUp(int id, BufferedImage flat, BufferedImage floorTiles, int pw, int ph, List<Sprite> sprites) {
        // (Some are drawn on a black floor of their own (EMPTY FIELD): that black, and what is all but it, is nothing;
        // and so is what the floor's tiles draw (NEIGHBORHOOD's lots and streets).)
        Map<Integer, Integer> all = new HashMap<>();
        for (int y = 0; y < ph; y++) for (int x = 0; x < pw; x++) all.merge(flat.getRGB(x, y), 1, Integer::sum);
        int floor = Collections.max(all.entrySet(), Map.Entry.comparingByValue()).getKey();
        boolean drawnFloor = (floor >>> 24) == 0xFF && all.get(floor) > pw * ph / 2;
        // (Where no floor tile is laid, the floor's own colours are floor too: NEIGHBORHOOD's street round its holes.)
        Map<Integer, Integer> floorColours = new HashMap<>();
        int laid = 0;
        for (int y = 0; y < ph; y++) for (int x = 0; x < pw; x++) {
            int c = floorTiles.getRGB(x, y);
            if ((c >>> 24) == 0xFF) { floorColours.merge(c, 1, Integer::sum); laid++; }
        }
        // (A floor laid with tiles over most of the map: what is cut out leaves it behind.)
        boolean tiledFloor = laid >= pw * ph / 2;
        Set<Integer> floorish = new HashSet<>();
        for (var e : floorColours.entrySet()) if (e.getValue() >= 0.05 * laid) floorish.add(e.getKey());
        java.util.function.IntPredicate empty = p -> {
            int c = flat.getRGB(p % pw, p / pw), under = floorTiles.getRGB(p % pw, p / pw);
            // (A small room in the black: both its black and its floor's tiles.)
            if (WATER_FLOOR.contains(id) && drawnFloor && (water(c) || near(c, floor, 12))) return true;
            if (WHOLE_DRAWINGS.contains(id) && drawnFloor) return (c >>> 24) == 0 || under == c || (under >>> 24) == 0 && near(c, floor, 8);
            return (c >>> 24) == 0 || (drawnFloor ? near(c, floor, 8) : under == c || (under >>> 24) == 0 && floorish.contains(c));
        };
        boolean[] seen = new boolean[pw * ph];
        int stood = 0;
        for (int i = 0; i < pw * ph; i++) {
            if (seen[i] || empty.test(i)) continue;
            List<Integer> part = new ArrayList<>();
            Deque<Integer> q = new ArrayDeque<>(List.of(i));
            seen[i] = true;
            while (!q.isEmpty()) {
                int c = q.poll();
                part.add(c);
                int cx = c % pw, cy = c / pw;
                for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                    int nx = cx + dx, ny = cy + dy;
                    if (nx < 0 || ny < 0 || nx >= pw || ny >= ph) continue;
                    int n = ny * pw + nx;
                    if (!seen[n] && !empty.test(n)) { seen[n] = true; q.add(n); }
                }
            }
            int x0 = pw, y0 = ph, x1 = -1, y1 = -1;
            Map<Integer, Integer> colours = new HashMap<>();
            for (int c : part) {
                x0 = Math.min(x0, c % pw); x1 = Math.max(x1, c % pw); y0 = Math.min(y0, c / pw); y1 = Math.max(y1, c / pw);
                colours.merge(flat.getRGB(c % pw, c / pw), 1, Integer::sum);
            }
            int w = x1 - x0 + 1, h = y1 - y0 + 1;
            // (Or thin and tall: NEIGHBORHOOD's street lamps.)
            // (On the later maps, small upright things too: SCRIBBLES' balloons; still not what lies low and wide.)
            boolean small = WHOLE_DRAWINGS.contains(id) && !EARLY_WHOLE.contains(id) && h >= 24 && w >= 6;
            if ((w < 24 || h < 24) && (w < 12 || h < 64) && !small) continue;
            int top = Collections.max(colours.values());
            if (part.size() >= 0.8 * w * h && top >= 0.85 * part.size()) continue;
            int tx = (x0 + x1) / 2 / T, ty = (y0 + y1) / 2 / T;
            if (inArea(FLAT_AREAS, id, tx, ty)) continue;
            // (In the sky: all of it, its foot too; a fence's posts reach up among the clouds.)
            int style = areaStyle(id, tx, ty, inArea(SKY_AREAS, id, tx, ty) && inArea(SKY_AREAS, id, tx, y1 / T) ? 15 : w > 3 * T ? 1 : 0);
            BufferedImage pic = img(w, h);
            for (int c : part) {
                pic.setRGB(c % pw - x0, c / pw - y0, flat.getRGB(c % pw, c / pw));
                // (Not the drawing itself again, laid as often as the floor.)
                int under = floorTiles.getRGB(c % pw, c / pw), was = pic.getRGB(c % pw - x0, c / pw - y0);
                boolean floorUnder = WHOLE_DRAWINGS.contains(id) ? (under >>> 24) == 0xFF : floorish.contains(under);
                boolean tileUnder = WHOLE_DRAWINGS.contains(id) && (under >>> 24) == 0xFF && under != was;
                flat.setRGB(c % pw, c / pw, tileUnder ? under : drawnFloor ? floor : tiledFloor && floorUnder && under != was ? under : 0);
            }
            STYLE.put(pic, style);
            sprites.add(new Sprite(pic, x0, y0, y1, y1 + 1));
            stood++;
        }
        System.out.println(id + ": " + stood + " drawings stand up");
    }

    /** Whether a tile covers (almost) all of its square: ground, not something drawn on it (a stump laid 70 times). */
    static boolean fullTile(List<Tiled.Ts> tss, long gid) {
        Tiled.Ts ts = Tiled.find(tss, gid);
        if (ts == null || ts.img() == null) return false;
        int local = (int) (gid - ts.first()), sx = local % ts.cols() * ts.tw(), sy = local / ts.cols() * ts.th(), opaque = 0;
        for (int y = 0; y < ts.th(); y++) for (int x = 0; x < ts.tw(); x++) if ((ts.img().getRGB(sx + x, sy + y) >>> 24) >= 128) opaque++;
        return opaque >= 0.9 * ts.tw() * ts.th();
    }

    /** Whether a tile is dark rock: whole, and dark on the whole (SNOWY HILL's cliffs). */
    static boolean darkTile(List<Tiled.Ts> tss, long gid) {
        Tiled.Ts ts = Tiled.find(tss, gid);
        if (ts == null || ts.img() == null || !fullTile(tss, gid)) return false;
        int local = (int) (gid - ts.first()), sx = local % ts.cols() * ts.tw(), sy = local / ts.cols() * ts.th();
        long sum = 0;
        for (int y = 0; y < ts.th(); y++) for (int x = 0; x < ts.tw(); x++) {
            int c = ts.img().getRGB(sx + x, sy + y);
            sum += (c >> 16 & 0xFF) + (c >> 8 & 0xFF) + (c & 0xFF);
        }
        return sum / (3L * ts.tw() * ts.th()) < 90;
    }

    /** Whether a tile is shade laid over things: what it draws mostly see-through. */
    static boolean shadeTile(List<Tiled.Ts> tss, long gid) {
        Tiled.Ts ts = Tiled.find(tss, gid);
        if (ts == null || ts.img() == null) return false;
        int local = (int) (gid - ts.first()), sx = local % ts.cols() * ts.tw(), sy = local / ts.cols() * ts.th(), drawn = 0, through = 0;
        for (int y = 0; y < ts.th(); y++) for (int x = 0; x < ts.tw(); x++) {
            int a = ts.img().getRGB(sx + x, sy + y) >>> 24;
            if (a > 0) drawn++;
            if (a > 0 && a < 200) through++;
        }
        return drawn > 0 && through >= 0.8 * drawn;
    }

    /** Whether two colours are within d of each other in every channel. */
    static boolean near(int a, int b, int d) {
        for (int s = 0; s < 24; s += 8) if (Math.abs((a >> s & 0xFF) - (b >> s & 0xFF)) > d) return false;
        return true;
    }

    static boolean decor(Tiled.Ts ts, int local) {
        Set<String> tiles = DECOR.get(ts.name());
        return tiles != null && ts.img() != null && tiles.contains(local % ts.cols() + "," + local / ts.cols());
    }

    /**
     * BLACK SPACE's big drawings that stand up instead of lying on the ground: map, the rectangle round them (pixels: x0,
     * y0, x1, y1) and their style (1: upright, facing south as drawn; 0: turning to the camera like the trees).
     */
    /** The widest picture standing up in one piece (the things' atlas is 512 wide). */
    static final int SLICE = 480;
    static final int[][] STAND = {
            // SUSPENSE: the window, its curtains and the moon in it.
            {448, 288, 192, 512, 384, 1},
            // INCUBATION CHAMBER: its wall of flesh behind the tanks, down to the floor.
            {506, 0, 0, 2560, 516, 1},
            // PLAYGROUND: the static over it, the hedge and the big cat looking over it.
            {464, 0, 0, 672, 512, 1},
            // RAFT STUMP: its sky, mountains and forest behind the river; the stump at each end, down to the water.
            {304, 86, 0, 3114, 736, 1}, {304, 0, 0, 86, 832, 1}, {304, 3114, 0, 3200, 832, 1},
            // CHURCH OF SOMETHING: its back wall either side of the aisle up to the altar, the high windows and the tall
            // pillars with their vines.
            {456, 64, 0, 288, 416, 1}, {456, 384, 0, 608, 416, 1},
            // (Not over the aisle up to the altar between them, BASIL's SOMETHING on it: only its far end, the high window.)
            {456, 288, 0, 384, 112, 1},
    };

    /**
     * BLACK SPACE's maps whose drawings only stand up whole (standUp), not cut out round OMORI's solid tiles (their
     * arms are taller than the search there). (The first sequences' maps were made before: they stay as they are.)
     */
    static final Set<Integer> WHOLE_DRAWINGS = Set.of(265, 454, 451, 458, 508, 459, 507, 509, 460, 510, 463, 512, 511, 506, 464, 455);
    /** The first of those, made before small upright things stood up too (they stay as they are). */
    static final Set<Integer> EARLY_WHOLE = Set.of(265, 454, 451, 458);
    /** BLACK SPACE's maps whose drawings cut by the map's side stand upright (NEIGHBORHOOD's houses half there). */
    static final Set<Integer> EDGE_UPRIGHT = Set.of(505);
    /** BLACK SPACE's maps whose ponds lie on the floor (their water, its rim): only the trees in them and the lamp stand. */
    static final Set<Integer> WATER_FLOOR = Set.of(507);
    /**
     * Maps whose boulders in the water (DW_NorthLake's, 0..3 x 7..9, drawn tile by tile: NORTH COAST's rock walls) stand
     * up as the other rocks do, each pile (2 x 2 tiles) a picture of its own on its bottom edge, the water under them.
     */
    static final Set<Integer> BOULDERS_STAND = Set.of(90);

    /** One of DW_NorthLake's boulder tiles (its three piles at 0..5 x 7..8, their band at 0..3 x 9..10). */
    static boolean boulder(Tiled.Ts ts, int local) {
        if (!ts.name().equals("DW_NorthLake.json")) return false;
        int lx = local % ts.cols(), ly = local / ts.cols();
        return ly >= 7 && ly <= 8 && lx <= 5 || ly >= 9 && ly <= 10 && lx <= 3;
    }

    /**
     * The map's boulders standing up (BOULDERS_STAND): each whole pile (its four tiles where they go) one picture, the
     * rest a tile each, their pictures the tileset's own (nothing over or under them), cut to what is drawn, each on its
     * bottom edge.
     */
    static List<Sprite> boulders(List<Layer> layers, List<Tiled.Ts> tss, int w, int h) {
        // Every boulder tile drawn (whichever layer: a pile's top may be drawn over another's bottom), as x, y, lx, ly.
        Tiled.Ts ts = null;
        Set<List<Integer>> tiles = new LinkedHashSet<>();
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts t = gid == 0 ? null : Tiled.find(tss, gid);
                if (t == null || t.img() == null || !boulder(t, (int) (gid - t.first()))) continue;
                ts = t;
                int local = (int) (gid - t.first());
                tiles.add(List.of(i % w, i / w, local % t.cols(), local / t.cols()));
            }
        }
        List<Sprite> out = new ArrayList<>();
        if (ts == null) return out;
        Set<List<Integer>> used = new HashSet<>();
        // Whole piles first (their four tiles where they go), then the band's top over its bottom, then what is left.
        for (int pass = 0; pass < 3; pass++) {
            for (List<Integer> t : tiles) {
                if (used.contains(t)) continue;
                int x = t.get(0), y = t.get(1), lx = t.get(2), ly = t.get(3), tw = 1, th = 1;
                if (pass == 0) {
                    if (ly != 7 || lx % 2 != 0) continue;
                    List<List<Integer>> pile = List.of(t, List.of(x + 1, y, lx + 1, 7), List.of(x, y + 1, lx, 8), List.of(x + 1, y + 1, lx + 1, 8));
                    if (!tiles.containsAll(pile) || pile.stream().anyMatch(used::contains)) continue;
                    used.addAll(pile);
                    tw = 2;
                    th = 2;
                } else if (pass == 1) {
                    List<Integer> under = List.of(x, y + 1, lx, 10);
                    if (ly != 9 || !tiles.contains(under) || used.contains(under)) continue;
                    used.add(t);
                    used.add(under);
                    th = 2;
                } else {
                    used.add(t);
                }
                BufferedImage pic = ts.img().getSubimage(lx * T, ly * T, tw * T, th * T);
                int x0 = tw * T, x1 = -1, y0 = th * T, y1 = -1;
                for (int py = 0; py < th * T; py++) for (int px = 0; px < tw * T; px++) {
                    if ((pic.getRGB(px, py) >>> 24) < 128) continue;
                    x0 = Math.min(x0, px); x1 = Math.max(x1, px); y0 = Math.min(y0, py); y1 = Math.max(y1, py);
                }
                if (x1 < 0) continue;
                BufferedImage cut = img(x1 - x0 + 1, y1 - y0 + 1);
                cut.getGraphics().drawImage(pic.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1), 0, 0, null);
                int bottom = y * T + y1 + 1;
                // (Each its own: never merged with those it overlaps.)
                STYLE.put(cut, 0);
                out.add(new Sprite(cut, x * T + x0, y * T + y0, bottom - 6, bottom));
            }
        }
        return out;
    }

    /** Whether this map's boulders are left out of its ground, to stand up (BOULDERS_STAND). */
    static boolean standing(Tiled.Ts ts, int local) {
        return BOULDERS_STAND.contains(MAP_ID) && boulder(ts, local);
    }

    /** A pond's water (or the grass in it): deep blue. */
    static boolean water(int c) {
        return (c >>> 24) == 0xFF && (c >> 16 & 0xFF) < 20 && (c >> 8 & 0xFF) > 80 && (c & 0xFF) > 140;
    }

    /**
     * BLACK SPACE's layers whose drawings stand up each on its own: map, layer (or layers, "a|b"), style (0 turning, 1
     * upright), and optionally the least height (px; then only what shows, not what other layers cover) and how far in
     * front of its foot (px).
     */
    static final Object[][] LAYER_STAND = {
            // CAT DISSECTION: the BUTLER, by the shelves. WATERMELON: its clouds (that layer has nothing else), up in the sky.
            {451, "Tile Layer 4", 0}, {458, "ABOVE ALL - V", 15},
            // RAFT: the reeds along its path, each clump.
            {463, "Tile Layer 13", 0},
            // INCUBATION CHAMBER: its tanks with the faces in them (at least that tall, half a block in front of its wall),
            // and the vines and the plant at the wall's foot.
            {506, "Copy of GROUND - I|GROUND- IV|GROUND - V", 1, 64, 8}, {506, "GROUND - V|ABOVE ALL - I", 0, 24}};

    /** When set, the only tiles {@link #draw} draws. */
    static Set<Long> ONLY_GIDS;
    /** Tiles laid at least this often on a BLACK SPACE map are its floor (lots, streets and their lines), not drawings. */
    static final int FLOOR_REPEATS = 30;

    /** BLACK SPACE's sequences (the mod's blackspace/BlackSpaceSequence): black ground wherever nothing is drawn. */
    static final Set<Integer> BLACK_SPACE = Set.of(448, 445, 265, 505, 454, 451, 458, 508, 459, 507, 509, 460, 510, 463, 512,
            511, 506, 464, 455,
            // (And the CHURCH OF SOMETHING, inside SNOWY HILL's church.)
            456,
            // (And RAFT STUMP, where RAFT's raft takes OMORI.)
            304);

    /** The maps made (their ways stay open). */
    static final Set<Integer> ALL = new HashSet<>();
    static final int T = 32, OBJ_MAX_CELLS = 6, OBJ_MAX_SIDE = 3, MIN_SPRITE_PIXELS = 40;

    record Layer(JsonObject json, int z, int order) {}
    /**
     * BLACK SPACE's layers whose tiles that aren't whole stand up a column at a time (map, layer), or each on its own
     * (map, layer, true: turning, walked through, as grass does).
     */
    static final Object[][] COLUMN_STAND = {
            // ELEVATOR: BASIL's tower, the scaffolding under its decks.
            {460, "Copy of GROUND - II"},
            // RAFT: the reeds and leaves along its path and its shore.
            {463, "GROUND - II", true}};
    /** Tiles those leave where they are (map, tiles x0, y0, x1, y1): RAFT's stump, standing up whole. */
    static final int[][] COLUMN_KEEP = {{463, 9, 49, 11, 50}};

    record Sprite(BufferedImage img, int left, int top, int planeZ, int baseY) {}

    public static void main(String[] a) throws Exception {
        Path vf = Path.of(a[0]), res = Path.of(a[1]), dbg = Path.of(a[2]);
        Tiled.dir = vf;
        Files.createDirectories(res.resolve("assets/omori/headspace"));
        Files.createDirectories(res.resolve("assets/omori/textures/headspace"));
        Files.createDirectories(dbg);
        for (int i = 3; i < a.length; i++) ALL.add(Integer.parseInt(a[i]));
        ALL.addAll(Set.of(88, 89, 90, 92, 117, 152, 153, 154, 155, 156, 157, 158, 159, 160, 161, 162, 163, 349, 350, 351, 352, 353, 354,
                95, 96, 97, 98, 99, 100, 101, 102, 103, 104, 105, 326));
        for (int i = 3; i < a.length; i++) map(Integer.parseInt(a[i]), vf, res, dbg);
    }

    /** The map being made. */
    static int MAP_ID;

    static void map(int id, Path vf, Path res, Path dbg) throws Exception {
        MAP_ID = id;
        JsonObject map = Tiled.json(vf.resolve("map" + id + ".json"));
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt(), pw = w * T, ph = h * T;
        List<Tiled.Ts> tss = Tiled.tilesets(map);
        Set<Long> animated = animatedGids(map, tss);
        List<JsonObject> raw = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) Tiled.collect(e.getAsJsonObject(), raw);
        List<Layer> layers = new ArrayList<>();
        JsonObject collision = null;
        for (int i = 0; i < raw.size(); i++) {
            JsonObject l = raw.get(i);
            String name = l.get("name").getAsString();
            if (name.startsWith("COLLISION")) { collision = l; continue; }
            if (name.startsWith("REGION")) continue;
            // (Over everything, zIndex 6: light and shade laid over the map, not things.)
            if (zIndex(l) < 6) layers.add(new Layer(l, zIndex(l), i));
        }
        layers.sort(Comparator.comparingInt(Layer::z).thenComparingInt(Layer::order));

        // The pictures: everything, the floor (all but ABOVE ALL), the canopy (ABOVE ALL), the first ground layer
        // (what's under things), and what isn't ground (no first layer, no terrain tiles).
        BufferedImage full = img(pw, ph), low = img(pw, ph), canopy = img(pw, ph), base = img(pw, ph), things = img(pw, ph);
        // The ground alone: the first ground layer and the terrain tiles (patches, ledges) of the others.
        BufferedImage groundOnly = img(pw, ph);
        boolean firstGround = true;
        for (Layer l : layers) {
            draw(full, l.json, tss, w, h, null);
            if (l.z < 5) draw(low, l.json, tss, w, h, null); else draw(canopy, l.json, tss, w, h, null);
            if (l.z == 1) {
                // The first ground layer; the others' tiles are added once the things are found (see groundUnder).
                if (firstGround) drawOnly(groundOnly, l.json, tss, w, h, null);
            }
            if (l.z == 1 && firstGround) { draw(base, l.json, tss, w, h, null); firstGround = false; }
            else draw(things, l.json, tss, w, h, "TerrainTiles.json");
        }

        // Collision: full, or the sides that can't be crossed.
        int[] coll = new int[w * h];
        Arrays.fill(coll, -1);
        if (collision != null) {
            JsonArray d = collision.getAsJsonArray("data");
            Tiled.Ts cts = null;
            for (Tiled.Ts t : tss) if (t.name().startsWith("Tile_Collisions")) cts = t;
            JsonObject props = Tiled.json(vf.resolve("ts_Tile_Collisions_32x32.json")).getAsJsonObject("tileproperties");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0 || cts == null) continue;
                int local = (int) (gid - cts.first());
                JsonObject p = props.has("" + local) ? props.getAsJsonObject("" + local) : null;
                if (p == null) continue;
                if (p.has("collision")) coll[i] = 0;
                else if (p.has("arrowImpassable")) {
                    int mask = 0;
                    for (String s : p.get("arrowImpassable").getAsString().split("&")) {
                        mask |= switch (s) { case "up" -> 1; case "right" -> 2; case "down" -> 4; default -> 8; };
                    }
                    coll[i] = mask;
                }
            }
        }
        boolean[] water = new boolean[w * h];
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) if (animated.contains(d.get(i).getAsLong() & 0x1FFFFFFFL)) water[i] = true;
        }

        char[] cells = new char[w * h];
        Arrays.fill(cells, '.');
        // The trees (and lamps, rocks...) of OMORI's tilesets, found where their pixels are in the picture: each stands
        // up whole, as a sprite of its own (instance of a stamp).
        boolean[] claimed = new boolean[pw * ph];
        List<Stamp> stamps = stamps(tss);
        TILE_SPOTS.clear();
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = gid == 0 ? null : Tiled.find(tss, gid);
                if (ts == null) continue;
                int local = (int) (gid - ts.first());
                String name = ts.name() + "@" + local % ts.cols() + "," + local / ts.cols();
                if (UPRIGHT.contains(name)) TILE_SPOTS.computeIfAbsent(name, k -> new ArrayList<>()).add(new int[]{i % w, i / w});
            }
        }
        List<int[]> instances = findStamps(full, stamps, claimed, pw, ph);
        int groundColor = commonColor(base);
        groundFringes(stamps, instances, base, claimed, pw);
        cleanOutlines(stamps, instances, full, base, claimed, pw, ph);
        // Tiles drawn with a stamped thing that aren't the stamp's own (a lamp's foot in the water, general_use 10, 7):
        // off the picture with it (the water under them shows).
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = gid == 0 ? null : Tiled.find(tss, gid);
                if (ts == null || ts.img() == null) continue;
                int local = (int) (gid - ts.first()), lx = local % ts.cols(), ly = local / ts.cols();
                if (!WITH_STAMPS.contains(ts.name() + "@" + lx + "," + ly)) continue;
                for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
                    int c = ts.img().getRGB(lx * T + x, ly * T + y), mx = i % w * T + x, my = i / w * T + y;
                    if ((c >>> 24) >= 128 && full.getRGB(mx, my) == c) claimed[my * pw + mx] = true;
                }
            }
        }
        // Picket fences drawn tile by tile (DW_VastForest's pieces): a fence piece (style 8) on each, off the ground.
        // Its picture is two pixels: the fence's colour and its outline's.
        List<Sprite> pickets = new ArrayList<>();
        Tiled.Ts fenceTs = null;
        for (Tiled.Ts ts : tss) if (ts.name().equals("DW_VastForest.json")) fenceTs = ts;
        if (fenceTs != null) {
            Set<Integer> done = new HashSet<>();
            BufferedImage colours = img(2, 1);
            colours.setRGB(0, 0, fenceTs.img().getRGB(6 * T + 8, 14 * T + 16) | 0xFF000000);
            colours.setRGB(1, 0, fenceTs.img().getRGB(6 * T + 2, 14 * T + 16) | 0xFF000000);
            for (Layer l : layers) {
                if (!l.json.has("data")) continue;
                JsonArray d = l.json.getAsJsonArray("data");
                for (int i = 0; i < w * h; i++) {
                    long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                    if (gid < fenceTs.first() || gid >= fenceTs.first() + 1024) continue;
                    int local = (int) (gid - fenceTs.first()), fx = local % fenceTs.cols(), fy = local / fenceTs.cols();
                    if (!PICKETS.contains(fx + "," + fy)) continue;
                    for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
                        int c = fenceTs.img().getRGB(fx * T + x, fy * T + y);
                        int mx = i % w * T + x, my = i / w * T + y;
                        if ((c >>> 24) >= 128 && full.getRGB(mx, my) == c) claimed[my * pw + mx] = true;
                    }
                    if (done.add(i)) {
                        Sprite s = new Sprite(colours, i % w * T + 15, i / w * T, i / w * T + 16, i / w * T + T);
                        STYLE.put(colours, 8);
                        pickets.add(s);
                    }
                }
            }
        }
        // Stages (DW_VastForest's pink planks, 19..21 x 10..12), however many tiles wide: one stage each (style 9).
        if (fenceTs != null) {
            boolean[] stageTile = new boolean[w * h];
            BufferedImage stageLayer = img(pw, ph);
            for (Layer l : layers) {
                if (!l.json.has("data")) continue;
                JsonArray d = l.json.getAsJsonArray("data");
                for (int i = 0; i < w * h; i++) {
                    long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                    if (gid < fenceTs.first() || gid >= fenceTs.first() + 1024) continue;
                    int local = (int) (gid - fenceTs.first()), sx = local % fenceTs.cols(), sy = local / fenceTs.cols();
                    if (sx < 19 || sx > 21 || sy < 10 || sy > 12) continue;
                    stageTile[i] = true;
                    for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
                        int c = fenceTs.img().getRGB(sx * T + x, sy * T + y);
                        if ((c >>> 24) >= 128) stageLayer.setRGB(i % w * T + x, i / w * T + y, c);
                    }
                }
            }
            boolean[] seenStage = new boolean[w * h];
            for (int i = 0; i < w * h; i++) {
                if (!stageTile[i] || seenStage[i]) continue;
                int x0 = w, y0 = h, x1 = 0, y1 = 0;
                Deque<Integer> q = new ArrayDeque<>(List.of(i));
                seenStage[i] = true;
                while (!q.isEmpty()) {
                    int c = q.poll(), cx = c % w, cy = c / w;
                    x0 = Math.min(x0, cx); x1 = Math.max(x1, cx); y0 = Math.min(y0, cy); y1 = Math.max(y1, cy);
                    int[][] n = {{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}};
                    for (int[] p : n) {
                        if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h) continue;
                        int j = p[1] * w + p[0];
                        if (stageTile[j] && !seenStage[j]) { seenStage[j] = true; q.add(j); }
                    }
                }
                BufferedImage pic = img((x1 - x0 + 1) * T, (y1 - y0 + 1) * T);
                for (int y = 0; y < pic.getHeight(); y++) for (int x = 0; x < pic.getWidth(); x++) {
                    int mx = x0 * T + x, my = y0 * T + y, c = stageLayer.getRGB(mx, my);
                    if ((c >>> 24) < 128) continue;
                    pic.setRGB(x, y, c);
                    claimed[my * pw + mx] = true;
                }
                STYLE.put(pic, 9);
                pickets.add(new Sprite(pic, x0 * T, y0 * T, (y1 + 1) * T - 6, (y1 + 1) * T));
            }
        }
        // Tile objects (the stump, the pinwheels): each stands up whole, as drawn (its first drawing).
        List<Sprite> objectSprites = new ArrayList<>();
        for (JsonObject l : raw) {
            if (!l.has("objects")) continue;
            for (JsonElement e : l.getAsJsonArray("objects")) {
                JsonObject o = e.getAsJsonObject();
                if (!o.has("gid")) continue;
                long gid = o.get("gid").getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null) continue;
                int local = (int) (gid - ts.first());
                int ox = Math.round(o.get("x").getAsFloat()), oy = Math.round(o.get("y").getAsFloat());
                int ow = Math.round(o.get("width").getAsFloat()), oh = Math.round(o.get("height").getAsFloat());
                BufferedImage pic = img(ow, oh);
                Graphics2D pg = pic.createGraphics();
                if (ts.img() != null) {
                    int sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
                    pg.drawImage(ts.img(), 0, 0, ow, oh, sx, sy, sx + ts.tw(), sy + ts.th(), null);
                } else if (ts.images().containsKey(local)) {
                    pg.drawImage(ts.images().get(local), 0, 0, ow, oh, null);
                }
                pg.dispose();
                for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) {
                    int px = ox + x, py = oy - oh + y;
                    if (px < 0 || py < 0 || px >= pw || py >= ph || (pic.getRGB(x, y) >>> 24) < 128) continue;
                    if (full.getRGB(px, py) == pic.getRGB(x, y)) claimed[py * pw + px] = true;
                }
                // What the tiles draw of it round it (a pinwheel's pole drawn over it and going on below): with it.
                // Searched a tile further each side, and two below.
                // (Sideways only for the stump's roots; a pinwheel only goes on down its pole.)
                int side = ts.name().contains("Stump") ? T : 0, top0 = oy - oh, ext = 2 * T, rh = oh + ext, rw = ow + 2 * side;
                Set<Integer> picColours = new HashSet<>();
                // Its pole's columns: what shows on its lowest row.
                int poleL = ow, poleR = -1;
                for (int x = 0; x < ow; x++) if ((pic.getRGB(x, oh - 1) >>> 24) >= 128) { poleL = Math.min(poleL, x); poleR = Math.max(poleR, x); }
                for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) if ((pic.getRGB(x, y) >>> 24) >= 128) picColours.add(pic.getRGB(x, y) | 0xFF000000);
                boolean[] took = new boolean[rw * rh];
                Deque<int[]> fq = new ArrayDeque<>();
                for (int y = 0; y < oh; y++) for (int x = 0; x < ow; x++) {
                    if ((pic.getRGB(x, y) >>> 24) >= 128) { took[y * rw + x + side] = true; fq.add(new int[]{x + side, y}); }
                }
                List<int[]> added = new ArrayList<>();
                // (A pinwheel gets its pole whole and clean below: nothing of what touches it.)
                if (ts.name().contains("PINWHEEL")) fq.clear();
                while (!fq.isEmpty()) {
                    int[] p = fq.poll();
                    int[][] n = {{p[0] - 1, p[1]}, {p[0] + 1, p[1]}, {p[0], p[1] - 1}, {p[0], p[1] + 1}};
                    for (int[] q2 : n) {
                        int px = ox - side + q2[0], py = top0 + q2[1];
                        if (q2[0] < 0 || q2[0] >= rw || q2[1] < 0 || q2[1] >= rh || px < 0 || py < 0 || px >= pw || py >= ph) continue;
                        if (took[q2[1] * rw + q2[0]] || stampTaken[py * pw + px] || (things.getRGB(px, py) >>> 24) < 128) continue;
                        // Only its own colours, or its pole going straight down from its middle.
                        boolean pole = q2[1] >= oh - 2 && q2[0] - side >= poleL - 1 && q2[0] - side <= poleR + 1;
                        // Under it, only its pole (nothing else of the same colours, like a ledge).
                        if (q2[1] >= oh ? !pole : !picColours.contains(things.getRGB(px, py) | 0xFF000000)) continue;
                        took[q2[1] * rw + q2[0]] = true;
                        added.add(q2);
                        fq.add(q2);
                    }
                }
                int extra = 0, minX = side, maxX = side + ow - 1;
                for (int[] p : added) { extra = Math.max(extra, p[1] + 1 - oh); minX = Math.min(minX, p[0]); maxX = Math.max(maxX, p[0]); }
                BufferedImage longer = img(maxX - minX + 1, oh + Math.max(0, extra));
                longer.getGraphics().drawImage(pic, side - minX, 0, null);
                for (int[] p : added) {
                    int px = ox - side + p[0], py = top0 + p[1];
                    longer.setRGB(p[0] - minX, p[1], full.getRGB(px, py));
                    claimed[py * pw + px] = true;
                }
                pic = longer;
                ox += minX - side;
                oh += Math.max(0, extra);
                oy += Math.max(0, extra);
                List<BufferedImage> turns = new ArrayList<>();
                int turnMs = 0;
                if (ts.name().contains("PINWHEEL") && fenceTs != null) {
                    // Its whole pole (DW_VastForest's pole tiles under it, however long), down to its foot (its grass
                    // only on grass); its head turning as in OMORI (the tile's animation: each drawing on the same pole).
                    Pole pole = pinwheelPole(pic, ox, oy - oh, fenceTs, full, claimed, stampTaken, pw, ph);
                    if (pole != null) {
                        List<int[]> anim = animation(ts, local);
                        for (int k = 1; k < anim.size(); k++) {
                            BufferedImage head = img(ow, oh);
                            int sx = (anim.get(k)[0] % ts.cols()) * ts.tw(), sy = (anim.get(k)[0] / ts.cols()) * ts.th();
                            head.getGraphics().drawImage(ts.img(), 0, 0, ow, oh, sx, sy, sx + ts.tw(), sy + ts.th(), null);
                            BufferedImage turn = pinwheel(head, ox, oy - oh, pole, fenceTs).img();
                            outlineStrays(turn);
                            turns.add(turn);
                            turnMs = anim.get(0)[1];
                        }
                        Placed grown = pinwheel(pic, ox, oy - oh, pole, fenceTs);
                        pic = grown.img();
                        ox = grown.left();
                        oh = pic.getHeight();
                        oy = grown.top() + oh;
                    }
                }
                outlineStrays(pic);
                if (!turns.isEmpty()) {
                    // (Never one with what's beside it: its drawings are its own.)
                    STYLE.put(pic, 0);
                    FRAMES.put(pic, new Frames(turnMs, turns));
                }
                objectSprites.add(new Sprite(pic, ox, oy - oh, oy - 6, oy));
            }
        }
        BufferedImage flat = img(pw, ph);
        flat.getGraphics().drawImage(full, 0, 0, null);
        // Solid groups: small ones not found as stamps are cut out of the picture and stand up too; the rest (the
        // forest, water) stays flat and solid.
        boolean[] seen = new boolean[w * h];
        List<Sprite> sprites = new ArrayList<>();
        sprites.addAll(objectSprites);
        sprites.addAll(pickets);
        if (BOULDERS_STAND.contains(id)) {
            sprites.addAll(boulders(layers, tss, w, h));
        }
        List<List<Integer>> groups = new ArrayList<>();
        for (int i = 0; i < w * h; i++) {
            if (coll[i] != 0 || seen[i]) continue;
            List<Integer> g = new ArrayList<>();
            Deque<Integer> q = new ArrayDeque<>(List.of(i));
            seen[i] = true;
            while (!q.isEmpty()) {
                int c = q.poll(); g.add(c);
                int cx = c % w, cy = c / w;
                int[][] n = {{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}};
                for (int[] p : n) {
                    if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h) continue;
                    int j = p[1] * w + p[0];
                    if (!seen[j] && coll[j] == 0) { seen[j] = true; q.add(j); }
                }
            }
            groups.add(g);
        }
        for (List<Integer> g : groups) {
            int x0 = w, x1 = 0, y0 = h, y1 = 0;
            for (int c : g) { x0 = Math.min(x0, c % w); x1 = Math.max(x1, c % w); y0 = Math.min(y0, c / w); y1 = Math.max(y1, c / w); }
            boolean small = g.size() <= OBJ_MAX_CELLS && x1 - x0 < OBJ_MAX_SIDE && y1 - y0 < OBJ_MAX_SIDE;
            if (small) {
                for (int c : g) cells[c] = 'o';
                // (Those BLACK SPACE maps stand their drawings up whole instead: see standUp.)
                Sprite s = WHOLE_DRAWINGS.contains(id) ? null : extract(g, w, h, x0, x1, y0, y1, things, base, full, flat, claimed, groundColor);
                if (s != null) sprites.add(s);
            } else {
                // Water mostly under trees (the lake's edge drawn with the forest over it): forest, its ground grass.
                for (int c : g) cells[c] = water[c] && covered(claimed, c, w, pw) <= T * T / 2 ? '~' : '#';
            }
        }
        // Long things lying over the map's picture that stand up in 3D: map, tile column, first and last row. (The
        // ladder up to OTHERWORLD, map 117.)
        for (int[] tall : TALL) {
            if (tall[0] != id) continue;
            // Only the ladder's own colours (general_use's ladder tiles), not the grass round it.
            Set<Integer> lad = new HashSet<>();
            for (Tiled.Ts ts : tss) if (ts.name().equals("general_use.json") && ts.img() != null)
                for (int ly = 2 * T; ly < 4 * T; ly++) for (int lx = 5 * T; lx < 6 * T; lx++) { int c = ts.img().getRGB(lx, ly); if ((c >>> 24) >= 128) lad.add(c | 0xFF000000); }
            int lx0 = tall[1] * T, lx1 = lx0 + T, ly0 = tall[2] * T, ly1 = (tall[3] + 1) * T;
            int sx0 = lx1, sx1 = lx0, sy0 = ly1, sy1 = ly0;
            for (int py = ly0; py < ly1; py++) for (int px = lx0; px < lx1; px++) {
                if ((things.getRGB(px, py) >>> 24) >= 128 && lad.contains(things.getRGB(px, py) | 0xFF000000) && !claimed[py * pw + px]) { sx0 = Math.min(sx0, px); sx1 = Math.max(sx1, px); sy0 = Math.min(sy0, py); sy1 = Math.max(sy1, py); }
            }
            if (sx1 < sx0) continue;
            BufferedImage s = img(sx1 - sx0 + 1, sy1 - sy0 + 1);
            for (int py = sy0; py <= sy1; py++) for (int px = sx0; px <= sx1; px++) {
                if ((things.getRGB(px, py) >>> 24) < 128 || !lad.contains(things.getRGB(px, py) | 0xFF000000) || claimed[py * pw + px]) continue;
                s.setRGB(px - sx0, py - sy0, full.getRGB(px, py));
                claimed[py * pw + px] = true;
                int under = (base.getRGB(px, py) >>> 24) >= 128 ? base.getRGB(px, py) : 0;
                flat.setRGB(px, py, under);
            }
            // Facing south (it is climbed from there), on the climbable blocks at its foot tile's north side.
            // (The one up to OTHERWORLD, map 117: style 13, drawn as the others.)
            STYLE.put(s, tall[0] == 117 ? 13 : 1);
            sprites.add(new Sprite(s, sx0, sy0, tall[3] * T + 2, sy1 + 1));
        }
        // Where things were taken off the picture: the ground round them, carried in.
        groundUnder(groundOnly, layers, tss, w, h, claimed, full, cells);
        for (int p = 0; p < pw * ph; p++) {
            if (!claimed[p]) continue;
            int c = groundOnly.getRGB(p % pw, p / pw);
            // Over nothing (the ladder to OTHERWORLD over the void): nothing.
            int cell = p / pw / T * w + p % pw / T;
            if (water[cell] && cells[cell] == '#') c = groundColor;
            // (BLACK SPACE's houses are drawn on ground layers too: only the first is under them.)
            if (BLACK_SPACE.contains(id) && stampTaken != null && stampTaken[p]) c = base.getRGB(p % pw, p / pw);
            flat.setRGB(p % pw, p / pw, (c >>> 24) >= 128 ? c : base.getRGB(p % pw, p / pw));
        }
        // OMORI's events' sprites kept (the tether ball).
        for (Object[] e : EVENT_THINGS) {
            if ((int) e[0] != id) continue;
            BufferedImage sheet = ImageIO.read(vf.resolve((String) e[1]).toFile());
            BufferedImage pic = sheet.getSubimage((int) e[2], (int) e[3], (int) e[4], (int) e[5]);
            BufferedImage copy = img(pic.getWidth(), pic.getHeight());
            copy.getGraphics().drawImage(pic, 0, 0, null);
            if ((int) e[8] == 12) {
                // Its arm pointing south (drawn slanting down over the post) off: the post goes on behind it.
                for (int y = 25; y <= 39; y++) for (int x = 14; x < copy.getWidth(); x++) {
                    // (Left of column 15 above row 32: the west arm's end, kept.)
                    if (x == 14 && y < 32) continue;
                    copy.setRGB(x, y, x <= 16 ? copy.getRGB(x, 44) : 0);
                }
            }
            int baseY = (int) e[7];
            Sprite es = new Sprite(copy, (int) e[6] - pic.getWidth() / 2, baseY - pic.getHeight(), baseY - 4, baseY);
            STYLE.put(copy, (int) e[8]);
            sprites.add(es);
        }
        // BASIL's plants in his plots (OMORI's events named for them, their first page's DW_OBJECTS_2 drawing; a
        // character's 32 x 32 frames, 3 across and 4 down for each of the sheet's 4 x 2; drawn 6 px up from their tile's
        // foot, like RPG Maker's characters).
        Path events = vf.resolve(String.format("D%03d.json", id));
        if (Files.exists(events)) {
            BufferedImage sheet = null;
            for (JsonElement e : Tiled.json(events).getAsJsonArray("events")) {
                if (e.isJsonNull()) continue;
                JsonObject ev = e.getAsJsonObject();
                if (!PLANTS.contains(ev.get("name").getAsString())) continue;
                JsonObject im = ev.getAsJsonArray("pages").get(0).getAsJsonObject().getAsJsonObject("image");
                if (!im.get("characterName").getAsString().equals("DW_OBJECTS_2")) continue;
                if (sheet == null) sheet = ImageIO.read(vf.resolve("../hs/DW_OBJECTS_2.png").toFile());
                int ci = im.get("characterIndex").getAsInt(), fx = (ci % 4 * 3 + im.get("pattern").getAsInt()) * T;
                int fy = (ci / 4 * 4 + im.get("direction").getAsInt() / 2 - 1) * T;
                int ex = ev.get("x").getAsInt(), ey = ev.get("y").getAsInt();
                int x0 = T, y0 = T, x1 = -1, y1 = -1;
                for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if ((sheet.getRGB(fx + x, fy + y) >>> 24) >= 128) {
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
                if (x1 < 0) continue;
                BufferedImage plant = img(x1 - x0 + 1, y1 - y0 + 1);
                plant.getGraphics().drawImage(sheet.getSubimage(fx + x0, fy + y0, x1 - x0 + 1, y1 - y0 + 1), 0, 0, null);
                int top = (ey + 1) * T - 6 - T + y0, bottom = top + plant.getHeight();
                // (Its own sprite each: not merged with the plants round it.)
                STYLE.put(plant, 0);
                sprites.add(new Sprite(plant, ex * T + x0, top, bottom - 2, bottom));
            }
        }
        // The fenced crop plots (DW_VastForest's 7 x 6 tiles from 25, 23): their fence stands in 3D (style 7), off
        // the ground's picture.
        Tiled.Ts vfTs = null;
        for (Tiled.Ts ts : tss) if (ts.name().equals("DW_VastForest.json")) vfTs = ts;
        if (vfTs != null) {
            BufferedImage plot = vfTs.img().getSubimage(25 * T, 23 * T, 7 * T, 6 * T);
            Set<Integer> soil = new HashSet<>();
            for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) soil.add(vfTs.img().getRGB(28 * T + x, 25 * T + y) | 0xFF000000);
            // Found by their second row (some draw their top row with other tiles).
            long first = vfTs.first() + 24L * vfTs.cols() + 25, last = vfTs.first() + 28L * vfTs.cols() + 31;
            for (Layer l : layers) {
                if (!l.json.has("data")) continue;
                JsonArray d = l.json.getAsJsonArray("data");
                for (int i = 0; i < w * h; i++) {
                    if ((d.get(i).getAsLong() & 0x1FFFFFFFL) != first) continue;
                    int px0 = i % w, py0 = i / w - 1;
                    if (py0 < 0 || px0 + 6 >= w || py0 + 5 >= h) continue;
                    // Turned round (its gate at the top): tile rows 29, 24, 25, 26, 30, 31.
                    boolean turned = false;
                    for (Layer l2 : layers) if (l2.json.has("data") && (l2.json.getAsJsonArray("data").get(py0 * w + px0).getAsLong() & 0x1FFFFFFFL) == vfTs.first() + 29L * vfTs.cols() + 25) turned = true;
                    BufferedImage shape = plot;
                    if (turned) {
                        shape = img(7 * T, 6 * T);
                        int[] rows = {29, 24, 25, 26, 30, 31};
                        for (int r = 0; r < 6; r++) shape.getGraphics().drawImage(vfTs.img().getSubimage(25 * T, rows[r] * T, 7 * T, T), 0, r * T, null);
                    }
                    BufferedImage fence = img(7 * T, 6 * T);
                    for (int y = 0; y < 6 * T; y++) for (int x = 0; x < 7 * T; x++) {
                        int c = shape.getRGB(x, y);
                        if ((c >>> 24) < 128 || soil.contains(c | 0xFF000000)) continue;
                        boolean edge = y < 44 || x < 16 || x >= 7 * T - 16 || y >= 5 * T - 4;
                        if (!edge) continue;
                        fence.setRGB(x, y, c);
                        int mx = px0 * T + x, my = py0 * T + y;
                        if (full.getRGB(mx, my) == c) {
                            claimed[my * pw + mx] = true;
                            int g = groundOnly.getRGB(mx, my);
                            flat.setRGB(mx, my, (g >>> 24) >= 128 ? g : groundColor);
                        }
                    }
                    STYLE.put(fence, turned ? 11 : 7);
                    sprites.add(new Sprite(fence, px0 * T, py0 * T, py0 * T + 3 * T, py0 * T + 6 * T));
                }
            }
        }
        // Pieces of one thing (a tile object and what the tiles draw of it, the pinwheel's pole): one sprite.
        boolean merged = true;
        while (merged) {
            merged = false;
            outer:
            for (int i = 0; i < sprites.size(); i++) for (int j = i + 1; j < sprites.size(); j++) {
                Sprite a = sprites.get(i), b = sprites.get(j);
                Rectangle ra = new Rectangle(a.left - 2, a.top - 10, a.img.getWidth() + 4, a.img.getHeight() + 20);
                Rectangle rb = new Rectangle(b.left, b.top, b.img.getWidth(), b.img.getHeight());
                if (!ra.intersects(rb) || a.img.getHeight() > 400 || b.img.getHeight() > 400 || STYLE.containsKey(a.img) || STYLE.containsKey(b.img)) continue;
                Rectangle u = new Rectangle(a.left, a.top, a.img.getWidth(), a.img.getHeight()).union(rb);
                BufferedImage both = img(u.width, u.height);
                Graphics2D bg = both.createGraphics();
                bg.drawImage(a.img, a.left - u.x, a.top - u.y, null);
                bg.drawImage(b.img, b.left - u.x, b.top - u.y, null);
                bg.dispose();
                sprites.set(i, new Sprite(both, u.x, u.y, Math.max(a.planeZ, b.planeZ), Math.max(a.baseY, b.baseY)));
                sprites.remove(j);
                merged = true;
                break outer;
            }
        }
        // Rubbed out: the ground just under it.
        for (int[] e : ERASE) {
            if (e[0] != id) continue;
            for (int y = e[2] * T; y < (e[4] + 1) * T; y++) {
                int fill = flat.getRGB(e[1] * T + T, Math.min(ph - 1, (e[4] + 1) * T + T / 2));
                for (int x = e[1] * T; x < (e[3] + 1) * T; x++) flat.setRGB(x, y, fill);
            }
        }
        // Ladders hanging over the void from a map in the sky (map 100's, column 12 from row 48): gone, the island
        // ends at its edge (the way down is from there, see HsWorld.SKY).
        for (int[] d : DROP) {
            if (d[0] != id) continue;
            for (int ty = d[2]; ty <= d[3] && ty < h; ty++) cells[ty * w + d[1]] = ' ';
        }
        // Under the ladders standing up (TALL): nobody walks there (they are climbed, not crossed).
        for (int[] tall : TALL) {
            if (tall[0] != id) continue;
            for (int ty = tall[2]; ty < tall[3]; ty++) if (cells[ty * w + tall[1]] == '.') cells[ty * w + tall[1]] = '#';
        }
        // Floor walked on whatever OMORI's collision says (OPEN).
        for (int[] o : OPEN) {
            if (o[0] != id) continue;
            for (int ty = o[2]; ty <= o[4]; ty++) for (int tx = o[1]; tx <= o[3]; tx++) cells[ty * w + tx] = '.';
        }
        // Nothing at all there (outside the map's picture). (BLACK SPACE's sequences are black where nothing is drawn,
        // and walked on.)
        for (int i = 0; i < w * h && !BLACK_SPACE.contains(id); i++) {
            int cx = i % w, cy = i / w;
            boolean any = false;
            for (int y = cy * T; y < cy * T + T && !any; y++) for (int x = cx * T; x < cx * T + T; x++) if ((flat.getRGB(x, y) >>> 24) > 0) { any = true; break; }
            if (!any) cells[i] = ' ';
        }

        if (BLACK_SPACE.contains(id)) {
            // What is laid over and over (a lot's ground, the streets and their lines): what those tiles draw is floor.
            Map<Long, Integer> uses = new HashMap<>();
            for (Layer l : layers) {
                if (!l.json.has("data")) continue;
                for (JsonElement e : l.json.getAsJsonArray("data")) {
                    long gid = e.getAsLong() & 0x1FFFFFFFL;
                    if (gid != 0) uses.merge(gid, 1, Integer::sum);
                }
            }
            ONLY_GIDS = new HashSet<>();
            // (On the later maps: full tiles laid a few times (a small room's floor), and shade laid over it.)
            uses.forEach((gid, n) -> {
                boolean floorTile = WHOLE_DRAWINGS.contains(id)
                        ? n >= 8 && fullTile(tss, gid) || n >= FLOOR_REPEATS && shadeTile(tss, gid) : n >= FLOOR_REPEATS;
                if (floorTile) ONLY_GIDS.add(gid);
            });
            // (And the bands along its edges, a layer's row laid nearly all across: FOREST OF STUMPS' trees and bushes,
            // out of which its arms reach.)
            for (Layer l : layers) {
                if (!WHOLE_DRAWINGS.contains(id) || !l.json.has("data")) continue;
                JsonArray d = l.json.getAsJsonArray("data");
                for (int ty = 0; ty < h; ty++) {
                    int laid = 0;
                    for (int tx = 0; tx < w; tx++) if ((d.get(ty * w + tx).getAsLong() & 0x1FFFFFFFL) != 0) laid++;
                    if (laid < 0.8 * w) continue;
                    for (int tx = 0; tx < w; tx++) {
                        long gid = d.get(ty * w + tx).getAsLong() & 0x1FFFFFFFL;
                        if (gid != 0) ONLY_GIDS.add(gid);
                    }
                }
            }
            // (Not the standing stamps' tiles: the houses are laid over and over too.)
            for (Object[] st : STAMPS) {
                if (!UPRIGHT.contains(st[0] + "@" + st[1] + "," + st[2])) continue;
                for (Tiled.Ts ts : tss) {
                    if (!ts.name().equals(st[0])) continue;
                    for (int y = 0; y < (int) st[4]; y++) for (int x = 0; x < (int) st[3]; x++) {
                        ONLY_GIDS.remove(ts.first() + ((int) st[2] + y) * (long) ts.cols() + (int) st[1] + x);
                    }
                }
            }
            BufferedImage floorTiles = img(pw, ph);
            for (Layer l : layers) draw(floorTiles, l.json, tss, w, h, null);
            ONLY_GIDS = null;
            // Layers whose drawings stand up on their own, whatever touches them (the BUTLER by his shelves).
            for (Object[] ls : LAYER_STAND) {
                if ((int) ls[0] != id) continue;
                // (Several layers together, "a|b": INCUBATION CHAMBER's tanks and the faces in them.)
                Set<String> names = Set.of(((String) ls[1]).split("\\|"));
                List<Layer> standing = layers.stream().filter(l -> names.contains(l.json.get("name").getAsString())).toList();
                if (!standing.isEmpty()) {
                    BufferedImage only = img(pw, ph);
                    for (Layer l : standing) draw(only, l.json, tss, w, h, null);
                    // (What the other layers draw where it was, left there: the shelves behind the BUTLER's head.)
                    BufferedImage others = img(pw, ph);
                    for (Layer o : layers) if (!standing.contains(o) && o.json.has("data")) draw(others, o.json, tss, w, h, null);
                    boolean[] seenL = new boolean[pw * ph];
                    for (int i = 0; i < pw * ph; i++) {
                        if (seenL[i] || (only.getRGB(i % pw, i / pw) >>> 24) < 128) continue;
                        List<Integer> part = new ArrayList<>();
                        Deque<Integer> q = new ArrayDeque<>(List.of(i));
                        seenL[i] = true;
                        while (!q.isEmpty()) {
                            int c = q.poll();
                            part.add(c);
                            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                                int nx = c % pw + dx, ny = c / pw + dy, n = ny * pw + nx;
                                if (nx < 0 || ny < 0 || nx >= pw || ny >= ph || seenL[n] || (only.getRGB(nx, ny) >>> 24) < 128) continue;
                                seenL[n] = true;
                                q.add(n);
                            }
                        }
                        // (With a least height: not where another layer is laid over it, the tanks' feet under INCUBATION
                        // CHAMBER's floor.)
                        if (ls.length > 3) part.removeIf(c -> (only.getRGB(c % pw, c / pw) >>> 24) == 0xFF && flat.getRGB(c % pw, c / pw) != only.getRGB(c % pw, c / pw));
                        if (part.isEmpty()) continue;
                        int x0 = pw, y0 = ph, x1 = -1, y1 = -1;
                        for (int c : part) { x0 = Math.min(x0, c % pw); x1 = Math.max(x1, c % pw); y0 = Math.min(y0, c / pw); y1 = Math.max(y1, c / pw); }
                        // (Only what is at least that tall: not the low strips of floor's edge between the tanks.)
                        if (ls.length > 3 && y1 - y0 + 1 < (int) ls[3]) continue;
                        BufferedImage pic = img(x1 - x0 + 1, y1 - y0 + 1);
                        for (int c : part) {
                            pic.setRGB(c % pw - x0, c / pw - y0, flat.getRGB(c % pw, c / pw));
                            int under = floorTiles.getRGB(c % pw, c / pw), behind = others.getRGB(c % pw, c / pw);
                            // (With a least height, only what the others draw: not the tanks' own tiles left on the wall.)
                            flat.setRGB(c % pw, c / pw, (behind >>> 24) == 0xFF ? behind : ls.length > 3 ? 0 : (under >>> 24) == 0xFF ? under : base.getRGB(c % pw, c / pw));
                        }
                        STYLE.put(pic, (int) ls[2]);
                        // (And that far in front of where its foot is: the tanks before the wall they stand against.)
                        int ahead = ls.length > 4 ? (int) ls[4] : 0;
                        sprites.add(new Sprite(pic, x0, y0, y1 + ahead, y1 + 1));
                    }
                }
            }
            // Layers whose tiles that aren't whole (not floor) stand up a column at a time, each run of them down a column
            // one upright picture standing at its foot (BASIL's tower: the scaffolding under its decks).
            for (Object[] cs : COLUMN_STAND) {
                if ((int) cs[0] != id) continue;
                for (Layer l : layers) {
                    if (!l.json.get("name").getAsString().equals(cs[1])) continue;
                    BufferedImage only = img(pw, ph);
                    draw(only, l.json, tss, w, h, null);
                    JsonArray d = l.json.getAsJsonArray("data");
                    for (int tx = 0; tx < w; tx++) {
                        for (int ty = 0; ty < h; ty++) {
                            long gid = d.get(ty * w + tx).getAsLong() & 0x1FFFFFFFL;
                            boolean dark = cs.length > 2 && "dark".equals(cs[2]), single = cs.length > 2 && !dark;
                            if (gid == 0 || (dark ? !darkTile(tss, gid) : fullTile(tss, gid)) || inArea(COLUMN_KEEP, id, tx, ty)) continue;
                            int r0 = ty;
                            while (!single && ty + 1 < h) {
                                long next = d.get((ty + 1) * w + tx).getAsLong() & 0x1FFFFFFFL;
                                if (next == 0 || (dark ? !darkTile(tss, next) : fullTile(tss, next))) break;
                                ty++;
                            }
                            if (!single && ty - r0 + 1 < 2 || dark && ty - r0 + 1 > (int) cs[3]) continue;
                            BufferedImage pic = img(T, (ty - r0 + 1) * T);
                            boolean any = false;
                            for (int py = r0 * T; py < (ty + 1) * T; py++) for (int px = tx * T; px < (tx + 1) * T; px++) {
                                if ((only.getRGB(px, py) >>> 24) < 128) continue;
                                pic.setRGB(px - tx * T, py - r0 * T, flat.getRGB(px, py));
                                int under = floorTiles.getRGB(px, py);
                                flat.setRGB(px, py, !dark && (under >>> 24) == 0xFF ? under : base.getRGB(px, py));
                                any = true;
                            }
                            if (!any) continue;
                            STYLE.put(pic, single ? 14 : 1);
                            sprites.add(new Sprite(pic, tx * T, r0 * T, (ty + 1) * T - 1, (ty + 1) * T));
                            if (DECKS.contains(id)) STILTS.put(pic, new int[]{tx, r0});
                        }
                    }
                }
            }
            // BLACK SPACE's big drawings that stand up (STAND): cut out of the ground, upright where their foot is (after
            // the layers standing on their own: INCUBATION CHAMBER's tanks in front of its wall).
            for (int[] r : STAND) {
                if (r[0] != id) continue;
                int x0 = r[1], y0 = r[2], x1 = Math.min(pw, r[3]), y1 = Math.min(ph, r[4]);
                int bx0 = x1, by0 = y1, bx1 = -1, by1 = -1;
                for (int py = y0; py < y1; py++) for (int px = x0; px < x1; px++) if ((flat.getRGB(px, py) >>> 24) > 0) {
                    bx0 = Math.min(bx0, px); by0 = Math.min(by0, py); bx1 = Math.max(bx1, px); by1 = Math.max(by1, py);
                }
                if (bx1 < 0) continue;
                // (In slices side by side as wide as the things' atlas takes: INCUBATION CHAMBER's wall.)
                for (int sx = bx0; sx <= bx1; sx += SLICE) {
                    int ex = Math.min(bx1, sx + SLICE - 1);
                    BufferedImage pic = img(ex - sx + 1, by1 - by0 + 1);
                    boolean any = false;
                    for (int py = by0; py <= by1; py++) for (int px = sx; px <= ex; px++) {
                        int c = flat.getRGB(px, py);
                        if ((c >>> 24) == 0) continue;
                        pic.setRGB(px - sx, py - by0, c);
                        flat.setRGB(px, py, 0);
                        any = true;
                    }
                    if (!any) continue;
                    STYLE.put(pic, r[5]);
                    sprites.add(new Sprite(pic, sx, by0, by1, by1 + 1));
                }
            }
            ImageIO.write(flat, "png", dbg.resolve("pre" + id + ".png").toFile());
            standUp(id, flat, floorTiles, pw, ph, sprites);
        }

        // Grass and flowers (DECOR): left out of the pictures (see draw); each tuft or flower stands up on its own
        // (style 14: turning like the trees, walked through), its bits within 2 px of each other together.
        int decorCount = 0;
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = gid == 0 ? null : Tiled.find(tss, gid);
                if (ts == null || ts.img() == null) continue;
                int local = (int) (gid - ts.first());
                if (!decor(ts, local)) continue;
                int sx = local % ts.cols() * ts.tw(), sy = local / ts.cols() * ts.th(), tw = ts.tw(), th = ts.th();
                int ox = i % w * T, oy = i / w * T + T - th;
                boolean[] taken = new boolean[tw * th];
                for (int p = 0; p < tw * th; p++) {
                    if (taken[p] || (ts.img().getRGB(sx + p % tw, sy + p / tw) >>> 24) < 128) continue;
                    List<Integer> part = new ArrayList<>();
                    Deque<Integer> q = new ArrayDeque<>(List.of(p));
                    taken[p] = true;
                    while (!q.isEmpty()) {
                        int c = q.poll();
                        part.add(c);
                        for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                            int nx = c % tw + dx, ny = c / tw + dy;
                            if (nx < 0 || ny < 0 || nx >= tw || ny >= th) continue;
                            int n = ny * tw + nx;
                            if (!taken[n] && (ts.img().getRGB(sx + nx, sy + ny) >>> 24) >= 128) { taken[n] = true; q.add(n); }
                        }
                    }
                    // (Specks left alone.)
                    if (part.size() < 4) continue;
                    int x0 = tw, y0 = th, x1 = -1, y1 = -1;
                    for (int c : part) {
                        x0 = Math.min(x0, c % tw); x1 = Math.max(x1, c % tw); y0 = Math.min(y0, c / tw); y1 = Math.max(y1, c / tw);
                    }
                    BufferedImage pic = img(x1 - x0 + 1, y1 - y0 + 1);
                    for (int c : part) pic.setRGB(c % tw - x0, c / tw - y0, ts.img().getRGB(sx + c % tw, sy + c / tw));
                    STYLE.put(pic, 14);
                    sprites.add(new Sprite(pic, ox + x0, oy + y0, oy + y1, oy + y1 + 1));
                    decorCount++;
                }
            }
        }
        if (decorCount > 0) System.out.println(id + ": " + decorCount + " tufts and flowers");

        if (DECKS.contains(id)) {
            // (Decks' scaffolding: under their south edge, up to them; the decks' heights as climb makes them.)
            int[] decks = new int[w * h];
            climb(layers, tss, w, h, decks, new char[w * h], true, null, null);
            stilts(sprites, decks, w);
        }
        // The atlas: each stamp once, then the cut-out things.
        int atlasW = 512, x = 0, y = 0, rowH = 0;
        List<BufferedImage> pics = new ArrayList<>();
        for (Stamp s : stamps) pics.add(s.img);
        for (Sprite s : sprites) pics.add(s.img);
        // (Then the other drawings of the things that move, the pinwheels': after everything, nothing else moved.)
        Map<BufferedImage, Integer> turnAt = new IdentityHashMap<>();
        for (Sprite s : sprites) {
            if (!FRAMES.containsKey(s.img)) continue;
            turnAt.put(s.img, pics.size());
            pics.addAll(FRAMES.get(s.img).more());
        }
        List<int[]> uv = new ArrayList<>();
        for (BufferedImage pic : pics) {
            int sw = pic.getWidth(), sh = pic.getHeight();
            if (x + sw > atlasW) { x = 0; y += rowH + 1; rowH = 0; }
            uv.add(new int[]{x, y});
            x += sw + 1; rowH = Math.max(rowH, sh);
        }
        int atlasH = Math.max(1, Integer.highestOneBit(Math.max(1, y + rowH)) * 2);
        BufferedImage atlas = img(atlasW, atlasH);
        Graphics2D ag = atlas.createGraphics();
        for (int i = 0; i < pics.size(); i++) ag.drawImage(pics.get(i), uv.get(i)[0], uv.get(i)[1], null);

        Path tex = res.resolve("assets/omori/textures/headspace");
        for (String old : new String[]{"_full", "_low", "_canopy"}) Files.deleteIfExists(tex.resolve(id + old + ".png"));
        // Grounds the user painted by hand (USER_GROUND) are theirs: never written over.
        if (!USER_GROUND.contains(id)) ImageIO.write(flat, "png", tex.resolve(id + ".png").toFile());
        ImageIO.write(atlas, "png", tex.resolve(id + "_things.png").toFile());

        JsonObject out = new JsonObject();
        out.addProperty("id", id);
        out.addProperty("width", w);
        out.addProperty("height", h);
        out.addProperty("atlasWidth", atlasW);
        out.addProperty("atlasHeight", atlasH);
        JsonArray rows = new JsonArray();
        for (int r = 0; r < h; r++) rows.add(new String(cells, r * w, w));
        out.add("cells", rows);
        JsonArray edges = new JsonArray();
        for (int i = 0; i < w * h; i++) if (coll[i] > 0) { JsonArray e = new JsonArray(); e.add(i % w); e.add(i / w); e.add(coll[i]); edges.add(e); }
        out.add("edges", edges);
        // Heights: cliffs and stairs (see heights()).
        char[] kinds = new char[w * h];
        int[] levels = heights(layers, tss, w, h, kinds);
        flattenPassages(levels, kinds, cells, w, h, transfers(vf, id, w));
        // Maps whose forest is all on the ledges' higher ground (FOREST PLAYGROUND, a clearing down among it): what
        // is solid behind the raised tiles is raised too.
        // Every map: the forest behind raised ground (north of it, and along it) is up there too; OMORI draws it
        // above the ledges. (Never spreading south: what lies in front of a ledge is lower.)
        {
            Deque<Integer> q = new ArrayDeque<>();
            for (int i = 0; i < w * h; i++) if (levels[i] > 0) q.add(i);
            while (!q.isEmpty()) {
                int c = q.poll(), cx = c % w, cy = c / w;
                int[][] n = RAISE_BEHIND.contains(id) ? new int[][]{{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}}
                        : new int[][]{{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}};
                for (int[] p : n) {
                    if (p[0] < 0 || p[1] < 0 || p[0] >= w || p[1] >= h) continue;
                    int j = p[1] * w + p[0];
                    char cj = cells[j];
                    if (levels[j] != 0 || !(cj == '#' || cj == ' ')) continue;
                    levels[j] = levels[c];
                    q.add(j);
                }
            }
        }
        if (RAISE_BEHIND.contains(id)) {
            // All its forest, even where OMORI draws no ledge before it.
            for (int i = 0; i < w * h; i++) if (levels[i] == 0 && (cells[i] == '#' || cells[i] == ' ')) levels[i] = 1;
            // And the trees at its edge (with the raised forest on two sides).
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < w * h; i++) {
                    int ex = i % w, ey = i / w, n = 0;
                    if (levels[i] != 0 || cells[i] != 'o') continue;
                    if (ex > 0 && levels[i - 1] > 0) n++;
                    if (ex < w - 1 && levels[i + 1] > 0) n++;
                    if (ey > 0 && levels[i - w] > 0) n++;
                    if (ey < h - 1 && levels[i + w] > 0) n++;
                    if (n >= 2) levels[i] = 1;
                }
            }
            // Not round the ways in and out (the entrance from the stump's path stays at the path's height).
            for (JsonElement e : transfers(vf, id, w)) {
                JsonObject t = e.getAsJsonObject();
                // (Only ways to maps here: elsewhere the forest closes the way.)
                if (!Set.of(89, 90, 92, 95, 117, 152).contains(t.get("map").getAsInt())) continue;
                for (int ty = t.get("y0").getAsInt() - 3; ty <= t.get("y1").getAsInt() + 3; ty++) {
                    for (int tx = t.get("x0").getAsInt() - 3; tx <= t.get("x1").getAsInt() + 3; tx++) {
                        if (tx >= 0 && ty >= 0 && tx < w && ty < h && kinds[ty * w + tx] == '.' && (cells[ty * w + tx] == '.' || cells[ty * w + tx] == ',')) levels[ty * w + tx] = 0;
                    }
                }
            }
        }
        // Every map: the paths round its ways to the maps here stay at the ground's height (as walked in OMORI).
        for (JsonElement e : transfers(vf, id, w)) {
            JsonObject t = e.getAsJsonObject();
            if (!ALL.contains(t.get("map").getAsInt())) continue;
            for (int ty = t.get("y0").getAsInt() - 3; ty <= t.get("y1").getAsInt() + 3; ty++) {
                for (int tx = t.get("x0").getAsInt() - 3; tx <= t.get("x1").getAsInt() + 3; tx++) {
                    if (tx >= 0 && ty >= 0 && tx < w && ty < h && kinds[ty * w + tx] == '.' && (cells[ty * w + tx] == '.' || cells[ty * w + tx] == ',')) levels[ty * w + tx] = 0;
                }
            }
        }
        // Fences stand on the low ground (no ledges under them).
        for (Sprite s : pickets) {
            if (STYLE.getOrDefault(s.img, 0) != 8) continue;
            int i = s.top / T * w + (s.left + 1) / T;
            if (i >= 0 && i < w * h) { levels[i] = 0; kinds[i] = '.'; }
        }
        // Where a ladder from below comes up (DROP's first row): the island's edge there stays at its ground.
        for (int[] d : DROP) {
            if (d[0] != id) continue;
            for (int ty = d[2] - 3; ty < d[2]; ty++) if (ty >= 0 && (cells[ty * w + d[1]] == '.' || cells[ty * w + d[1]] == ',')) levels[ty * w + d[1]] = 0;
        }
        // Benches and baskets stand in front of the ledges, on the low ground: their tiles stay low.
        for (int[] in : instances) {
            Stamp s = stamps.get(in[0]);
            if (!FIXED.contains(s.name)) continue;
            // From their upright part's foot (their picture's middle) to their front: the bus stop's back wall stands
            // against the raised ground behind it.
            int by = (in[2] + s.img.getHeight() - 6) / T;
            for (int fy = Math.max(0, (in[2] + s.img.getHeight() / 2) / T); fy <= Math.min(h - 1, by); fy++) {
                for (int bx = Math.max(0, in[1] / T); bx <= Math.min(w - 1, (in[1] + s.img.getWidth() - 1) / T); bx++) {
                    if (kinds[fy * w + bx] == '.' || kinds[fy * w + bx] == 'f') { levels[fy * w + bx] = 0; kinds[fy * w + bx] = 'b'; }
                }
            }
        }
        // Mounds (map 96's, round the way into the OLD SHOE): like an igloo, its rim one level up, its middle two.
        for (int[] m : MOUND) {
            if (m[0] != id) continue;
            for (int my = m[2]; my <= m[4]; my++) for (int mx = m[1]; mx <= m[3]; mx++) {
                int i = my * w + mx;
                if (cells[i] != '#') continue;
                boolean rim = mx == m[1] || mx == m[3] || my == m[4];
                levels[i] = rim ? 1 : 2;
                kinds[i] = '.';
            }
            // The way in under it (to the OLD SHOE): a cave, its top going on over it ('c': low floor, roofed).
            for (int my = m[2]; my < m[4]; my++) for (int mx = m[1] + 1; mx < m[3]; mx++) {
                int i = my * w + mx;
                if (cells[i] == '.' || cells[i] == ',') kinds[i] = 'c';
            }
        }
        // NORTH COAST's rock walls in the water (DW_NorthLake's boulders, 0..3 x 7..9, drawn tile by tile): rocks
        // standing up, a level high, their own picture on top and round them ('k').
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = gid == 0 ? null : Tiled.find(tss, gid);
                if (ts == null || !ts.name().equals("DW_NorthLake.json")) continue;
                int local = (int) (gid - ts.first()), lx = local % ts.cols(), ly = local / ts.cols();
                if (lx > 3 || ly < 7 || ly > 9 || cells[i] == '.' || cells[i] == ',' || cells[i] == 'o') continue;
                if (BOULDERS_STAND.contains(id)) {
                    // (Standing up as pictures instead, BOULDERS_STAND: the water under them, not walked.)
                    cells[i] = '~';
                    continue;
                }
                levels[i] = 1;
                kinds[i] = 'k';
                cells[i] = '#';
            }
        }
        // A ledge's one-tile notch (lower, with the same raised ground on three sides, not walkable): filled.
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < w * h; i++) {
                int nx = i % w, ny = i / w;
                if (levels[i] != 0 || cells[i] != '#' && cells[i] != ' ' || nx == 0 || ny == 0 || nx == w - 1 || kinds[i] != '.') continue;
                int up = levels[i - w], left = levels[i - 1], right = levels[i + 1];
                if (up > 0 && up == left && up == right) levels[i] = up;
            }
        }
        // A one-tile pit in raised ground (lower than its sides and what is in front, higher ground behind; beside
        // the ladder to OTHERWORLD): raised with them.
        for (int i = w; i < w * h - w; i++) {
            int nx = i % w;
            if (nx == 0 || nx == w - 1 || kinds[i] != '.') continue;
            int l = levels[i], side = levels[i - 1];
            if (side > l && levels[i + 1] == side && levels[i + w] == side && levels[i - w] > l
                    && kinds[i - 1] != 'r' && kinds[i + 1] != 'r' && kinds[i + w] != 'r') levels[i] = side;
        }
        if (CLIMBED.contains(id)) climb(layers, tss, w, h, levels, kinds, DECKS.contains(id), cells, flat);
        // The tile over stairs (their top, drawn with them): 't'.
        for (int i = w; i < w * h; i++) {
            if (kinds[i] == 'r' && levels[i - w] == levels[i] && kinds[i - w] == '.') kinds[i - w] = 't';
        }
        // A plain grass tile, for the tops of raised ground drawn with an edge.
        int ground = commonColor(groundOnly);
        for (int i = 0; i < w * h; i++) {
            if (cells[i] != '.' || levels[i] != 0) continue;
            int same = 0;
            for (int gy = 0; gy < T; gy += 2) for (int gx = 0; gx < T; gx += 2) if (flat.getRGB(i % w * T + gx, i / w * T + gy) == ground) same++;
            if (same == (T / 2) * (T / 2)) {
                JsonArray grass = new JsonArray();
                grass.add(i % w); grass.add(i / w);
                out.add("grass", grass);
                break;
            }
        }
        // A cliff face's picture for the sides of raised ground (a face with faces on both sides).
        for (int i = 0; i < w * h; i++) {
            int wx = i % w;
            if (kinds[i] == 'f' && wx > 0 && wx < w - 1 && kinds[i - 1] == 'f' && kinds[i + 1] == 'f') {
                JsonArray wall = new JsonArray();
                wall.add(wx); wall.add(i / w);
                out.add("wall", wall);
                break;
            }
        }
        if (BLACK_SPACE.contains(id) && !CLIMBED.contains(id)) {
            // BLACK SPACE's sequences are flat: what can't be walked is just not walked (no raised forest, no cliffs).
            Arrays.fill(levels, 0);
            Arrays.fill(kinds, '.');
            out.remove("wall");
            out.remove("grass");
        }
        if (GRASS_AT.containsKey(id)) {
            JsonArray grass = new JsonArray();
            grass.add(GRASS_AT.get(id)[0]);
            grass.add(GRASS_AT.get(id)[1]);
            out.add("grass", grass);
        }
        if (CLIMBED.contains(id)) {
            // (Its cliffs sheer, the picture of their faces on them: see climb.)
            out.addProperty("sheer", true);
            JsonArray wall = new JsonArray();
            wall.add(WALL_AT.get(id)[0]);
            wall.add(WALL_AT.get(id)[1]);
            out.add("wall", wall);
            // (Or decks: slabs, open under them.)
            if (DECKS.contains(id)) out.addProperty("hollow", true);
            // Their ladders' colour (the brightest of their pictures' pixels: OMORI's white rungs), built of it.
            int best = -1, bx = -1, by = -1;
            for (int i = 0; i < w * h; i++) {
                if (kinds[i] != 'l') continue;
                for (int py = 0; py < T; py++) for (int px = 0; px < T; px++) {
                    int c = flat.getRGB(i % w * T + px, i / w * T + py), luma = (c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255);
                    if ((c >>> 24) >= 128 && luma > best) { best = luma; bx = i % w * T + px; by = i / w * T + py; }
                }
            }
            if (bx >= 0) {
                JsonArray ladder = new JsonArray();
                ladder.add(bx); ladder.add(by);
                out.add("ladder", ladder);
            }
        }
        JsonArray levelRows = new JsonArray(), kindRows = new JsonArray();
        for (int r = 0; r < h; r++) {
            StringBuilder l = new StringBuilder();
            // (Up to 9 tiles high; the climbed ones higher, as far as 'z'.)
            for (int c = 0; c < w; c++) l.append((char) ('0' + Math.min(CLIMBED.contains(id) ? 'z' - '0' : 9, levels[r * w + c])));
            levelRows.add(l.toString());
            kindRows.add(new String(kinds, r * w, w));
        }
        out.add("levels", levelRows);
        out.add("kinds", kindRows);
        BufferedImage lv = img(pw, ph);
        Graphics2D lg = lv.createGraphics();
        lg.drawImage(full, 0, 0, null);
        lg.setFont(new Font("SansSerif", Font.BOLD, 16));
        for (int i = 0; i < w * h; i++) {
            if (levels[i] == 0 && kinds[i] == '.') continue;
            lg.setColor(new Color(255, 0, 0, 40 + 50 * Math.min(4, levels[i])));
            lg.fillRect(i % w * T, i / w * T, T, T);
            lg.setColor(Color.WHITE);
            lg.drawString(levels[i] + (kinds[i] == '.' ? "" : "" + kinds[i]), i % w * T + 6, i / w * T + 20);
        }
        ImageIO.write(lv, "png", dbg.resolve("lv" + id + ".png").toFile());
        // Things: u, v, w, h in the atlas; left and top in the map's pixels; the z (pixels) of the plane it stands on;
        // its trunk, its style; if it moves, how long each drawing shows (ms) and its other drawings' u, v.
        JsonArray things2 = new JsonArray();
        for (int[] in : instances) {
            Stamp s = stamps.get(in[0]);
            // Nothing stands in a cave (under its roof; the trees drawn there are on the mound).
            if (inCave(kinds, w, h, in[1] + s.img.getWidth() / 2, in[2] + s.img.getHeight() - 6)) continue;
            if (dropped(id, in[1] + s.img.getWidth() / 2, in[2] + s.img.getHeight() - 6)) continue;
            int[] p = uv.get(in[0]);
            JsonArray t = new JsonArray();
            t.add(p[0]); t.add(p[1]); t.add(s.img.getWidth()); t.add(s.img.getHeight());
            t.add(in[1]); t.add(in[2]); t.add(in[2] + s.img.getHeight() - 6); t.add(trunk(s.img)); t.add(s.name.equals("DW_VastForest.json@19,10") ? 9 : s.name.equals("DW_VastForest.json@0,6") ? 10 : s.name.endsWith(".json@13,21") && !s.name.startsWith("DW_VastForest") ? 6 : s.name.equals("DW_VastForest.json@0,4") ? 3 : s.name.equals("general_use.json@6,0") || s.name.equals("general_use.json@8,0") ? 2 : FIXED.contains(s.name) || UPRIGHT.contains(s.name) ? 1 : 0);
            things2.add(t);
        }
        for (int i = 0; i < sprites.size(); i++) {
            Sprite s = sprites.get(i);
            if (inCave(kinds, w, h, s.left + s.img.getWidth() / 2, s.planeZ)) continue;
            if (dropped(id, s.left + s.img.getWidth() / 2, s.planeZ)) continue;
            int[] p = uv.get(stamps.size() + i);
            JsonArray t = new JsonArray();
            t.add(p[0]); t.add(p[1]); t.add(s.img.getWidth()); t.add(s.img.getHeight());
            // (Cut by the map's side: upright, as the rest of it would be: NEIGHBORHOOD's houses there.)
            boolean cut = EDGE_UPRIGHT.contains(id) && STYLE.getOrDefault(s.img, 0) != 15 && (s.left <= 0 || s.left + s.img.getWidth() >= w * T);
            t.add(s.left); t.add(s.top); t.add(s.planeZ); t.add(trunk(s.img)); t.add(cut ? 1 : STYLE.getOrDefault(s.img, 0));
            // A thing that moves: how long each drawing shows (ms), then where its other drawings are.
            Frames frames = FRAMES.get(s.img);
            if (frames != null) {
                t.add(frames.ms());
                for (int k = 0; k < frames.more().size(); k++) {
                    int[] q = uv.get(turnAt.get(s.img) + k);
                    t.add(q[0]); t.add(q[1]);
                }
            }
            things2.add(t);
        }
        out.add("things", things2);
        JsonArray ways = transfers(vf, id, w);
        for (JsonElement e : ways) {
            JsonObject t = e.getAsJsonObject();
            for (int[] d : DROP) {
                if (d[0] == id && t.get("y0").getAsInt() >= d[2]) { t.addProperty("y0", d[2] - 1); t.addProperty("y1", d[2] - 1); }
            }
            // The foot of a standing ladder (TALL) is where it is climbed.
            for (int[] tall : TALL) {
                if (tall[0] == id && t.get("x0").getAsInt() <= tall[1] && t.get("x1").getAsInt() >= tall[1] && t.get("y1").getAsInt() < tall[3]) {
                    t.addProperty("y0", tall[3]); t.addProperty("y1", tall[3]);
                }
            }
        }
        out.add("transfers", ways);
        // Its music (OMORI's: autoplayed, or "" for none; not autoplayed keeps what plays).
        Path dataFile = vf.resolve(String.format("D%03d.json", id));
        if (Files.exists(dataFile)) {
            JsonObject data = Tiled.json(dataFile);
            boolean auto = data.has("autoplayBgm") && data.get("autoplayBgm").getAsBoolean();
            String bgm = data.has("bgm") ? data.getAsJsonObject("bgm").get("name").getAsString() : "";
            out.addProperty("bgm", auto ? bgm : bgm.isEmpty() ? "-" : bgm);
            // OMORI alone, nobody else there (the playground after the fear of drowning: its INITIALIZE event plays it).
            if (BGM.containsKey(id)) out.addProperty("bgm", BGM.get(id));
        }
        Files.writeString(res.resolve("assets/omori/headspace/" + id + ".json"), new GsonBuilder().create().toJson(out));

        // Debug: the flat picture, the cells, and the things standing (boxes).
        BufferedImage dimg = img(pw, ph);
        Graphics2D g = dimg.createGraphics();
        g.drawImage(flat, 0, 0, null);
        for (int i = 0; i < w * h; i++) {
            Color c = switch (cells[i]) { case '#' -> new Color(0, 0, 0, 60); case '~' -> new Color(0, 0, 255, 90); case 'o' -> new Color(255, 0, 0, 90); default -> null; };
            if (c != null) { g.setColor(c); g.fillRect(i % w * T, i / w * T, T, T); }
        }
        List<int[]> boxes = new ArrayList<>();
        for (int[] in : instances) {
            Stamp s = stamps.get(in[0]);
            g.drawImage(s.img, in[1], in[2], null);
            boxes.add(new int[]{in[1], in[2], s.img.getWidth(), s.img.getHeight()});
        }
        for (Sprite s : sprites) { g.drawImage(s.img, s.left, s.top, null); boxes.add(new int[]{s.left, s.top, s.img.getWidth(), s.img.getHeight()}); }
        g.setColor(Color.YELLOW);
        for (int[] b : boxes) g.drawRect(b[0], b[1], b[2] - 1, b[3] - 1);
        ImageIO.write(dimg, "png", dbg.resolve("hs" + id + ".png").toFile());
        ImageIO.write(flat, "png", dbg.resolve("flat" + id + ".png").toFile());
        System.out.println(id + ": " + w + "x" + h + ", " + instances.size() + " stamped, " + sprites.size() + " cut out, atlas " + atlasW + "x" + atlasH);
    }

    /** Things that keep facing the way OMORI draws them (they don't turn to the camera): benches, baskets. */
    static final Set<String> FIXED = Set.of("DW_VastForest.json@11,15", "DW_VastForest.json@19,10", "DW_VastForest.json@0,6", "DW_Junkyard.json@13,21", "DW_Otherworld.json@13,21", "DW_OTHERWORLD.json@13,21", "DW_VastForest.json@0,4", "general_use.json@6,0", "general_use.json@8,0");

    /** Characters' sprites of OMORI's events kept as things: map, sheet, x, y, w, h (in it), centre x, base y (map). */
    /** BASIL's plants: the events drawn as plants in his plots (map 95). */
    static final Set<String> PLANTS = Set.of("Sunflower", "Lily", "Rose", "Gladiolus", "Cactus", "Tulip");

    static final Object[][] EVENT_THINGS = {
            // FOREST PLAYGROUND's tether ball (event 14 at 23, 20; DW_Playground_NPCs, its pole and ball alone).
            {92, "../hs/DW_Playground_NPCs.png", 301, 0, 31, 96, 753, 659, 0},
            // Its swings (event 9 at 24, 15, <Sprite Offset X: +32>; DW_Playground_NPCs character 5, empty).
            {92, "../hs/DW_Playground_NPCs.png", 512, 384, 128, 96, 24 * 32 + 16 + 32, 16 * 32, 4},
            // Its slide (event 21 at 29, 23; the tileset's own picture of it, nobody on it).
            {92, "img_img_tilesets_DW_VastForest.png", 64, 192, 64, 96, 29 * 32 + 16, 24 * 32, 5},
            // The signpost out of the playground (map 95's "Basil Sign", event 31 at 25, 8, <Sprite Offset: +0, +6>;
            // [SF]Basil_Sign): its arm toward the camera is built in 3D (style 12).
            {95, "../hs/basil_sign.png", 0, 0, 32, 60, 25 * 32 + 16, 9 * 32 + 2, 12},
    };

    /** See map(): maps whose forest stands on the ledges' higher ground. */
    static final Set<Integer> RAISE_BEHIND = Set.of(92);

    /** Event things' styles (see HsMap.Thing), by their picture. */
    static final Map<BufferedImage, Integer> STYLE = new IdentityHashMap<>();

    /** A thing's other drawings (a pinwheel turning), each shown so long (ms), its own picture first. */
    record Frames(int ms, List<BufferedImage> more) {}

    static final Map<BufferedImage, Frames> FRAMES = new IdentityHashMap<>();

    /**
     * A tileset's tile's animation (Tiled's: each frame's tile and how long it shows, ms); the tile alone if it has
     * none.
     */
    static List<int[]> animation(Tiled.Ts ts, int local) throws Exception {
        List<int[]> out = new ArrayList<>();
        Path file = Tiled.dir.resolve("ts_" + ts.name());
        JsonObject tj = Files.exists(file) ? Tiled.json(file) : new JsonObject();
        JsonObject tile = null;
        if (tj.has("tiles") && tj.get("tiles").isJsonObject() && tj.getAsJsonObject("tiles").has("" + local)) {
            tile = tj.getAsJsonObject("tiles").getAsJsonObject("" + local);
        } else if (tj.has("tiles") && tj.get("tiles").isJsonArray()) {
            for (JsonElement e : tj.getAsJsonArray("tiles")) if (e.getAsJsonObject().get("id").getAsInt() == local) tile = e.getAsJsonObject();
        }
        if (tile != null && tile.has("animation")) {
            for (JsonElement e : tile.getAsJsonArray("animation")) {
                out.add(new int[]{e.getAsJsonObject().get("tileid").getAsInt(), e.getAsJsonObject().get("duration").getAsInt()});
            }
        }
        if (out.isEmpty()) out.add(new int[]{local, 0});
        return out;
    }

    /** Things not stood up (map, tiles x0, y0, x1, y1 of their foot): the tree and the bush right at the
     *  playground's way in from the stump. */
    /** Music other than the map's own: the playground's as OMORI hears it alone ("Temporarily Remove NPCs"). */
    /** Tiles drawn with a stamped thing, not part of its stamp: a lamp's foot in the water. */
    static final Set<String> WITH_STAMPS = Set.of("general_use.json@10,7");

    static final Map<Integer, String> BGM = Map.of(92, "vf_stump");

    static final int[][] NO_THINGS = {{92, 19, 10, 20, 11}, {92, 18, 9, 18, 9}, {92, 24, 9, 24, 9}, {92, 22, 7, 22, 7}, {92, 20, 7, 20, 7}, {103, 18, 12, 18, 12}};

    /** Pictures of the map to rub out (tiles x0, y0, x1, y1): the playground's hole by its entrance. */
    static final int[][] ERASE = {{92, 21, 6, 22, 7}, {90, 2, 13, 2, 13}};

    /** A tree (or other standing thing) of a tileset: its tiles' picture, trimmed to what shows. */
    record Stamp(String name, BufferedImage img, int[] rgb, int[] opaque, int[] soft, int trimX, int trimY) {}

    /** Ladders hanging from a map in the sky over the void: map, column, first and last row. */
    /** Mounds: map, x0, y0, x1, y1 (tiles). */
    /** (Map 96's mound is now a model of its own, tools/church/BasilMound, which rewrites these tiles' data: run it after this for 96.) */
    static final int[][] MOUND = {{96, 8, 63, 13, 68}};
    /** DW_VastForest's picket fence pieces (column,row). */
    static final Set<String> PICKETS = Set.of("5,13", "6,13", "7,13", "8,13", "5,14", "6,14", "7,14", "9,15", "10,15",
            "9,16", "10,16", "10,11", "11,11");

    static final int[][] DROP = {{100, 12, 48, 79}};
    static final int[][] TALL = {{117, 32, 0, 29}, {99, 77, 0, 10}};

    /** Tileset, x, y, width, height (tiles). */
    static final Object[][] STAMPS = {
            {"DW_VastForest.json", 19, 0, 2, 2}, {"DW_VastForest.json", 21, 0, 1, 2}, {"DW_VastForest.json", 16, 0, 1, 1},
            {"DW_VastForest.json", 14, 22, 2, 2}, {"DW_VastForest.json", 8, 24, 1, 2}, {"DW_VastForest.json", 1, 22, 3, 3},
            {"DW_VastForest.json", 0, 20, 1, 1}, {"DW_VastForest.json", 1, 20, 1, 1}, {"DW_VastForest.json", 1, 21, 1, 1},
            {"DW_VastForest.json", 8, 20, 2, 1},
            {"DW_Pyrefly.json", 6, 0, 2, 2}, {"DW_Pyrefly.json", 2, 0, 1, 1}, {"DW_Pyrefly.json", 4, 1, 1, 1},
            {"DW_Pyrefly.json", 6, 2, 2, 2}, {"DW_Pyrefly.json", 6, 4, 1, 2}, {"DW_Pyrefly.json", 7, 4, 1, 2},
            {"DW_Pyrefly.json", 0, 6, 1, 2}, {"DW_Pyrefly.json", 7, 6, 1, 2}, {"DW_Pyrefly.json", 0, 8, 2, 2},
            {"DW_Pyrefly.json", 12, 4, 2, 2}, {"DW_Pyrefly.json", 10, 6, 2, 2}, {"DW_Pyrefly.json", 12, 6, 2, 2},
            {"DW_Pyrefly.json", 13, 1, 1, 1}, {"DW_Pyrefly.json", 14, 1, 1, 1}, {"DW_Pyrefly.json", 4, 5, 1, 1},
            {"DW_Pyrefly.json", 15, 6, 1, 1}, {"DW_Pyrefly.json", 14, 7, 1, 1},
            {"DW_Pyrefly.json", 15, 22, 2, 2}, {"DW_Pyrefly.json", 9, 24, 1, 2}, {"DW_Pyrefly.json", 29, 3, 2, 3},
            {"DW_VastForest.json", 0, 4, 3, 2},
            // The OLD SHOE, the well, the signpost, the cattails.
            {"DW_VastForest.json", 4, 8, 4, 3}, {"DW_VastForest.json", 11, 9, 1, 2}, {"DW_VastForest.json", 9, 10, 1, 2},
            {"DW_VastForest.json", 8, 11, 1, 1},
            // NORTH COAST's: the bucket and spade on the sand, the pier's two posts at the shore (UPRIGHT: where they lie).
            {"DW_VastForest.json", 6, 11, 1, 1}, {"DW_VastForest.json", 30, 22, 1, 1}, {"DW_VastForest.json", 31, 22, 1, 1},
            {"general_use.json", 6, 0, 2, 1}, {"general_use.json", 8, 0, 2, 1}, {"general_use.json", 4, 0, 1, 1},
            {"general_use.json", 10, 0, 1, 1}, {"general_use.json", 10, 1, 1, 1}, {"general_use.json", 1, 3, 1, 1},
            {"general_use.json", 0, 3, 1, 2},
            // The lemonade stand, the bus stop.
            // The TRAIN STATION sign on its two posts.
            {"DW_VastForest.json", 11, 15, 5, 3},
            {"DW_VastForest.json", 0, 6, 2, 3}, {"DW_Junkyard.json", 13, 21, 4, 5}, {"DW_Otherworld.json", 13, 21, 4, 5}, {"DW_OTHERWORLD.json", 13, 21, 4, 5},
            // BLACK SPACE's NEIGHBORHOOD: its house (walls and roof on two layers), its fence (a piece of four posts),
            // and the fence's tops along its north edge.
            {"BS_Blackspace.json", 0, 19, 5, 6}, {"BS_BasilDeathTrap.json", 28, 21, 4, 6}, {"BS_BasilDeathTrap.json", 28, 21, 4, 2},
    };
    /**
     * Stamps that stand upright facing south as drawn (style 1) but are no benches (see FIXED); found only where their
     * tiles lie (the pier's posts would match its sides anywhere).
     */
    static final Set<String> UPRIGHT = Set.of("BS_Blackspace.json@0,19", "BS_BasilDeathTrap.json@28,21", "DW_VastForest.json@6,11",
            "DW_VastForest.json@30,22", "DW_VastForest.json@31,22");

    static List<Stamp> stamps(List<Tiled.Ts> tss) {
        List<Stamp> out = new ArrayList<>();
        for (Object[] s : STAMPS) {
            Tiled.Ts ts = null;
            for (Tiled.Ts t : tss) if (t.name().equals(s[0])) ts = t;
            if (ts == null || ts.img() == null) continue;
            int x = (int) s[1] * T, y = (int) s[2] * T, sw = (int) s[3] * T, sh = (int) s[4] * T;
            int minX = sw, minY = sh, maxX = -1, maxY = -1;
            for (int py = 0; py < sh; py++) for (int px = 0; px < sw; px++) {
                if ((ts.img().getRGB(x + px, y + py) >>> 24) >= 128) { minX = Math.min(minX, px); maxX = Math.max(maxX, px); minY = Math.min(minY, py); maxY = Math.max(maxY, py); }
            }
            if (maxX < 0) continue;
            BufferedImage img = img(maxX - minX + 1, maxY - minY + 1);
            List<Integer> opaque = new ArrayList<>(), soft = new ArrayList<>();
            int[] rgb = new int[img.getWidth() * img.getHeight()];
            for (int py = 0; py < img.getHeight(); py++) for (int px = 0; px < img.getWidth(); px++) {
                int c = ts.img().getRGB(x + minX + px, y + minY + py);
                if ((c >>> 24) >= 128) { c |= 0xFF000000; img.setRGB(px, py, c); opaque.add(py * img.getWidth() + px); }
                else if ((c >>> 24) > 0) soft.add(py * img.getWidth() + px);
                rgb[py * img.getWidth() + px] = c;
            }
            out.add(new Stamp(s[0] + "@" + s[1] + "," + s[2], img, rgb, opaque.stream().mapToInt(Integer::intValue).toArray(),
                    soft.stream().mapToInt(Integer::intValue).toArray(), minX, minY));
        }
        return out;
    }

    /** The picture's pixel under a stamp's pixel k at (px, py), or -1 off the picture. */
    static int at(int px, int py, int k, int sw, int pw, int ph) {
        int x = px + k % sw, y = py + k / sw;
        return x < 0 || y < 0 || x >= pw || y >= ph ? -1 : y * pw + x;
    }

    /**
     * Where the stamps are in the picture (every 2 pixels, also cut off by its sides; pixel for pixel the same colour):
     * the best ones first, each kept while enough of its pixels aren't another's. Returns {stamp, left, top}; claims
     * their pixels.
     */
    /** The pixels the stamps took (a tile object's parts may still be taken by it, not the trees'). */
    static boolean[] stampTaken;
    /** Where the UPRIGHT stamps' first tile is laid in the map being made (stamp name -> tiles x, y). */
    static final Map<String, List<int[]>> TILE_SPOTS = new HashMap<>();

    static List<int[]> findStamps(BufferedImage full, List<Stamp> stamps, boolean[] claimed, int pw, int ph) {
        int[] f = full.getRGB(0, 0, pw, ph, null, 0, pw);
        for (int i = 0; i < f.length; i++) f[i] = (f[i] >>> 24) >= 128 ? f[i] | 0xFF000000 : 0;
        List<int[]> found = new ArrayList<>();
        for (int si = 0; si < stamps.size(); si++) {
            Stamp s = stamps.get(si);
            int sw = s.img.getWidth(), sh = s.img.getHeight(), n = s.opaque.length;
            if (n < 40) continue;
            int[] samples = new int[16];
            for (int k = 0; k < 16; k++) samples[k] = s.opaque[k * n / 16];
            // Every 2 pixels (trees in forests drawn anywhere), and exactly on the tiles' grid (where tiles lie). (BLACK
            // SPACE's: only where their first tile is laid, their black matching any black floor.)
            List<int[]> spots = new ArrayList<>();
            // (The forests' stamps don't belong there: they'd only match by chance.)
            if (WHOLE_DRAWINGS.contains(MAP_ID) && !UPRIGHT.contains(s.name)) continue;
            if (UPRIGHT.contains(s.name)) {
                for (int[] t : TILE_SPOTS.getOrDefault(s.name, List.of())) spots.add(new int[]{t[0] * T + s.trimX, t[1] * T + s.trimY});
            } else for (int py = -sh / 2; py + sh / 2 <= ph; py += 2) for (int px = -sw / 2; px + sw / 2 <= pw; px += 2) spots.add(new int[]{px, py});
            if (!UPRIGHT.contains(s.name) && (s.trimX % 2 != 0 || s.trimY % 2 != 0)) {
                for (int ty = -1; ty * T < ph; ty++) for (int tx = -1; tx * T < pw; tx++) spots.add(new int[]{tx * T + s.trimX, ty * T + s.trimY});
            }
            for (int[] spot : spots) {
                {
                    int px = spot[0], py = spot[1];
                    int hit = 0;
                    for (int k : samples) {
                        int p = at(px, py, k, sw, pw, ph);
                        if (p >= 0 && f[p] == s.rgb[k]) hit++;
                    }
                    if (hit < 4) continue;
                    int match = 0, inside = 0;
                    for (int k : s.opaque) {
                        int p = at(px, py, k, sw, pw, ph);
                        if (p < 0) continue;
                        inside++;
                        if (f[p] == s.rgb[k]) match++;
                    }
                    // (The tree in water shares its top with the others: all of it must be there.)
                    // (BLACK SPACE's are drawn whole, and much of them is black like the floor round them.)
                    // (The fence's pieces leave a few of its tiles out.)
                    double need = s.name.startsWith("BS_BasilDeathTrap") ? 0.6 : UPRIGHT.contains(s.name) ? 0.9 : s.name.endsWith("@1,22") ? 0.75 : 0.3;
                    if (inside >= n / 2 && match >= need * inside) found.add(new int[]{si, px, py, match, inside});
                }
            }
        }
        found.sort((a, b) -> b[3] - a[3]);
        List<int[]> out = new ArrayList<>();
        for (int[] c : found) {
            Stamp s = stamps.get(c[0]);
            int sw = s.img.getWidth(), free = 0;
            for (int k : s.opaque) {
                int p = at(c[1], c[2], k, sw, pw, ph);
                if (p >= 0 && !claimed[p] && f[p] == s.rgb[k]) free++;
            }
            if (free < 0.3 * c[4]) continue;
            for (int k : s.opaque) {
                int p = at(c[1], c[2], k, sw, pw, ph);
                if (p >= 0 && f[p] == s.rgb[k]) claimed[p] = true;
            }
            // Its soft edges (blended with what is under) go with it.
            for (int k : s.soft) {
                int p = at(c[1], c[2], k, sw, pw, ph);
                if (p >= 0) claimed[p] = true;
            }
            out.add(new int[]{c[0], c[1], c[2]});
        }
        // What they cover goes from the picture (some forests draw them a little differently), but only in their own
        // colours: what lies under or over them (a pinwheel, a bench) stays.
        for (int[] c : out) {
            Stamp s = stamps.get(c[0]);
            int sw = s.img.getWidth();
            Set<Integer> own = new HashSet<>();
            for (int k : s.opaque) own.add(s.rgb[k]);
            for (int k : s.opaque) {
                int p = at(c[1], c[2], k, sw, pw, ph);
                if (p >= 0 && own.contains(f[p])) claimed[p] = true;
            }
        }
        stampTaken = claimed.clone();
        return out;
    }

    /** Cliffs' tops ('s'), faces ('f') and stairs ('r'): tileset, x0, y0, x1, y1. */
    static final Object[][] TERRAIN = {
            {"TerrainTiles.json", 15, 23, 17, 24, 's'}, {"TerrainTiles.json", 15, 21, 17, 21, 's'},
            {"TerrainTiles.json", 15, 25, 17, 25, 'f'}, {"TerrainTiles.json", 15, 22, 17, 22, 'f'},
            {"DW_VastForest.json", 17, 2, 21, 2, 's'}, {"DW_VastForest.json", 17, 3, 17, 3, 'f'},
            {"DW_VastForest.json", 21, 3, 21, 3, 'f'}, {"DW_VastForest.json", 18, 3, 20, 3, 'r'},
            // SNOWY HILL's: the snow on its terraces, their dark rock faces, its stairs.
            {"DW_SnowForest.json", 29, 26, 31, 27, 's'}, {"DW_SnowForest.json", 28, 21, 29, 22, 's'},
            {"DW_SnowForest.json", 26, 28, 28, 30, 'f'}, {"DW_SnowForest.json", 29, 29, 31, 31, 'f'},
            {"DW_SnowForest.json", 26, 18, 26, 18, 'r'},
            // ELEVATOR's: BASIL's tower's decks and the ground under it, the scaffolding under the decks, its ladders.
            {"FA_Church.json", 20, 8, 20, 8, 's'}, {"BS_BasilDeathTrap.json", 1, 9, 1, 9, 's'},
            {"BS_BasilDeathTrap.json", 29, 21, 32, 26, 's'}, {"FA_Church.json", 30, 5, 30, 5, 'f'},
            {"BS_BasilDeathTrap.json", 9, 0, 9, 2, 'r'},
    };

    /**
     * BLACK SPACE's sequences climbed as OMORI's maps are (not flat): SNOWY HILL's terraces, each over the one before
     * by its faces (TERRAIN), its stairs up to them; their tops all the plain snow on that tile (GRASS_AT).
     */
    static final Set<Integer> CLIMBED = Set.of(455, 460);
    static final Map<Integer, int[]> GRASS_AT = Map.of(455, new int[]{16, 45}, 460, new int[]{16, 36});
    /** Their raised ground's sides (a tile of its faces), where no face of its own shows. */
    static final Map<Integer, int[]> WALL_AT = Map.of(455, new int[]{14, 50}, 460, new int[]{16, 36});
    /**
     * Of those, the ones whose raised ground is decks on stilts (ELEVATOR's: BASIL's tower): a deck a slab, open under
     * it ("hollow"), its scaffolding (COLUMN_STAND) standing under its south edge from the ground up to it; their faces
     * the ground's, not the deck's.
     */
    static final Set<Integer> DECKS = Set.of(460);
    /** The scaffolding stood up on decks maps (COLUMN_STAND): its column and first row, by its picture. */
    static final Map<BufferedImage, int[]> STILTS = new IdentityHashMap<>();

    /**
     * Each deck's scaffolding standing under its south edge (where its first row is), from the ground up to the deck
     * (as tall as the deck is high: its picture over and over from the top), not where OMORI draws it below.
     */
    static void stilts(List<Sprite> sprites, int[] levels, int w) {
        for (int i = 0; i < sprites.size(); i++) {
            Sprite s = sprites.get(i);
            int[] at = STILTS.get(s.img);
            if (at == null || at[1] == 0) continue;
            int deck = levels[(at[1] - 1) * w + at[0]];
            if (deck <= 0) continue;
            BufferedImage pic = img(s.img.getWidth(), deck * T);
            for (int y = 0; y < pic.getHeight(); y++) for (int x = 0; x < pic.getWidth(); x++) {
                pic.setRGB(x, y, s.img.getRGB(x, y % s.img.getHeight()));
            }
            STYLE.put(pic, STYLE.getOrDefault(s.img, 1));
            sprites.set(i, new Sprite(pic, s.left, at[1] * T - pic.getHeight(), at[1] * T, at[1] * T + 1));
        }
    }

    /**
     * A climbed map's heights (CLIMBED): each terrace (its tops, TERRAIN's 's', joined) one height, so far over the one
     * under it as the faces or stairs between them in a column are long (the most of its columns say so; the lowest
     * terrace, at the map's foot, on the ground); its faces part of the terrace over them (its edge a cliff, standing
     * where the face ends: see HeadspaceAnchorRenderer, "sheer"), its stairs going up a tile each row from the one to
     * the other, the rock either side of them up to the terrace over them; what of a face is walked on (snow at its foot)
     * the ground under it; nothing else raised.
     */
    static void climb(List<Layer> layers, List<Tiled.Ts> tss, int w, int h, int[] levels, char[] kinds, boolean decks, char[] cells,
                      BufferedImage picture) {
        char[] kind = new char[w * h];
        Arrays.fill(kind, ' ');
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                Tiled.Ts ts = gid == 0 ? null : Tiled.find(tss, gid);
                if (ts == null) continue;
                int local = (int) (gid - ts.first()), tx = local % ts.cols(), ty = local / ts.cols();
                for (Object[] t : TERRAIN) {
                    if (!t[0].equals(ts.name()) || tx < (int) t[1] || tx > (int) t[3] || ty < (int) t[2] || ty > (int) t[4]) continue;
                    // (A face or stairs over a top in the same tile wins.)
                    if (kind[i] == ' ' || kind[i] == 's') kind[i] = (char) t[5];
                }
            }
        }
        // The terraces: their tops, joined.
        int[] terrace = new int[w * h];
        Arrays.fill(terrace, -1);
        int terraces = 0;
        for (int i = 0; i < w * h; i++) {
            if (kind[i] != 's' || terrace[i] >= 0) continue;
            Deque<Integer> q = new ArrayDeque<>(List.of(i));
            terrace[i] = terraces;
            while (!q.isEmpty()) {
                int c = q.poll(), cx = c % w, cy = c / w;
                for (int[] n : new int[][]{{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}}) {
                    if (n[0] < 0 || n[1] < 0 || n[0] >= w || n[1] >= h) continue;
                    int j = n[1] * w + n[0];
                    if (kind[j] == 's' && terrace[j] < 0) {
                        terrace[j] = terraces;
                        q.add(j);
                    }
                }
            }
            terraces++;
        }
        // How far one is over another: in each column, a run of faces or stairs from a terrace down to the next.
        Map<Long, Map<Integer, Integer>> rises = new HashMap<>();
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int i = y * w + x;
                if (terrace[i] < 0 || y + 1 >= h || kind[i + w] == 's' || kind[i + w] == ' ') continue;
                int k = 0;
                while (y + 1 + k < h && (kind[(y + 1 + k) * w + x] == 'f' || kind[(y + 1 + k) * w + x] == 'r')) k++;
                int below = y + 1 + k < h ? terrace[(y + 1 + k) * w + x] : -1;
                if (below >= 0 && below != terrace[i]) rises.computeIfAbsent((long) terrace[i] << 32 | below, p -> new HashMap<>()).merge(k, 1, Integer::sum);
            }
        }
        int[] height = new int[terraces];
        Arrays.fill(height, Integer.MIN_VALUE);
        // (From the lowest one, at the map's foot.)
        int root = -1;
        for (int i = w * h - 1; i >= 0 && root < 0; i--) if (terrace[i] >= 0) root = terrace[i];
        Deque<Integer> q = new ArrayDeque<>();
        if (root >= 0) {
            height[root] = 0;
            q.add(root);
        }
        while (!q.isEmpty()) {
            int t = q.poll();
            for (var e : rises.entrySet()) {
                int up = (int) (e.getKey() >> 32), down = (int) (long) e.getKey().intValue();
                int k = Collections.max(e.getValue().entrySet(), Map.Entry.comparingByValue()).getKey();
                if (up == t && height[down] == Integer.MIN_VALUE) { height[down] = height[t] - k; q.add(down); }
                if (down == t && height[up] == Integer.MIN_VALUE) { height[up] = height[t] + k; q.add(up); }
            }
        }
        int lowest = 0;
        for (int t = 0; t < terraces; t++) if (height[t] == Integer.MIN_VALUE) height[t] = 0; else lowest = Math.min(lowest, height[t]);
        for (int t = 0; t < terraces; t++) height[t] -= lowest;
        Arrays.fill(levels, 0);
        Arrays.fill(kinds, '.');
        for (int i = 0; i < w * h; i++) if (terrace[i] >= 0) levels[i] = height[terrace[i]];
        // Faces and stairs: by the terraces over and under them, in their column.
        int[] underOf = new int[w * h];
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                int i = y * w + x;
                if (kind[i] != 'f' && kind[i] != 'r') continue;
                int top = y, bottom = y;
                while (top > 0 && (kind[(top - 1) * w + x] == 'f' || kind[(top - 1) * w + x] == 'r')) top--;
                while (bottom + 1 < h && (kind[(bottom + 1) * w + x] == 'f' || kind[(bottom + 1) * w + x] == 'r')) bottom++;
                int over = top > 0 && terrace[(top - 1) * w + x] >= 0 ? height[terrace[(top - 1) * w + x]] : -1;
                int under = bottom + 1 < h && terrace[(bottom + 1) * w + x] >= 0 ? height[terrace[(bottom + 1) * w + x]] : 0;
                if (kind[i] == 'r' && decks) {
                    // A deck's ladder (ELEVATOR's): not stairs. Straight up, standing on its top row's north side, from
                    // the floor it starts from to the deck over it ('l', the rows drawn of it that floor, walked to it;
                    // the deck over it as it is, none of it made part of the ladder).
                    levels[i] = under;
                    kinds[i] = 'l';
                    continue;
                }
                if (kind[i] == 'r') {
                    // (Up a tile each row, from the terrace under them: flat on at the top, if longer than its rise.)
                    int up = under + bottom - y + 1;
                    levels[i] = over < 0 ? up : Math.min(over, up);
                    kinds[i] = over >= 0 && up > over ? '.' : 'r';
                    // (Shorter than its rise: on up into the terrace over them, a tile each.)
                    if (y == top && over > under + bottom - top + 1) {
                        for (int k = 1; k <= over - (under + bottom - top + 1) && top - k >= 0; k++) {
                            levels[(top - k) * w + x] = under + bottom - top + 1 + k;
                            kinds[(top - k) * w + x] = 'r';
                            kind[(top - k) * w + x] = 'x';
                        }
                    }
                } else {
                    // (On decks: the scaffolding under them stands on the ground.) Beside stairs too: the rock either
                    // side of them standing up to the terrace over them, the whole of its picture on its face, as
                    // OMORI draws it (a column as tall as the stairs climb).
                    levels[i] = decks ? 0 : Math.max(over, under);
                    underOf[i] = under;
                }
            }
        }
        if (decks || cells == null) return;
        // What of a face is walked on from the ground under it, or drawn as snow beside that (its snow piled against
        // its foot): that ground. (Not what is walkable but reached from nowhere: rock, as drawn.)
        Deque<Integer> walked = new ArrayDeque<>();
        boolean[] done = new boolean[w * h];
        for (int i = 0; i < w * h; i++) {
            if (kind[i] != 'f' && kind[i] != 'r' && walkable(cells[i])) {
                walked.add(i);
                done[i] = true;
            }
        }
        while (!walked.isEmpty()) {
            int c = walked.poll(), cx = c % w, cy = c / w;
            for (int[] n : new int[][]{{cx - 1, cy}, {cx + 1, cy}, {cx, cy - 1}, {cx, cy + 1}}) {
                if (n[0] < 0 || n[1] < 0 || n[0] >= w || n[1] >= h) continue;
                int j = n[1] * w + n[0];
                if (done[j] || kind[j] != 'f' || !snowy(picture, j % w, j / w) || underOf[j] != levels[c]) continue;
                levels[j] = underOf[j];
                done[j] = true;
                walked.add(j);
            }
        }
    }

    private static boolean walkable(char cell) {
        return cell == '.' || cell == ',';
    }

    /** Whether tile (tx, ty) of the map's picture is mostly snow (light: snow ~ 160 to 235, shrubs on it ~ 100), not rock (~ 30 to 55). */
    private static boolean snowy(BufferedImage picture, int tx, int ty) {
        if (picture == null) return false;
        long sum = 0;
        int n = 0;
        for (int y = ty * T; y < (ty + 1) * T; y += 2) {
            for (int x = tx * T; x < (tx + 1) * T; x += 2) {
                int c = picture.getRGB(x, y);
                if ((c >>> 24) < 128) continue;
                sum += ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
                n++;
            }
        }
        return n > 0 && sum / n >= 100;
    }

    /**
     * Each tile's height (in tiles): how many cliff faces or stairs lie under it, going down the map through cliffs'
     * tops, faces and stairs (OMORI draws a raised ground's face under its top). kinds: 'f' face, 'r' stairs, '.' else.
     */
    static int[] heights(List<Layer> layers, List<Tiled.Ts> tss, int w, int h, char[] kinds) {
        char[] kind = new char[w * h];
        Arrays.fill(kind, ' ');
        for (Layer l : layers) {
            if (!l.json.has("data")) continue;
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null) continue;
                int local = (int) (gid - ts.first()), tx = local % ts.cols(), ty = local / ts.cols();
                for (Object[] t : TERRAIN) {
                    if (!t[0].equals(ts.name()) || tx < (int) t[1] || tx > (int) t[3] || ty < (int) t[2] || ty > (int) t[4]) continue;
                    char k = (char) t[5];
                    // A face or stairs wins over a top in the same tile.
                    if (kind[i] == ' ' || kind[i] == 's') kind[i] = k;
                }
            }
        }
        int[] level = new int[w * h];
        for (int i = 0; i < w * h; i++) {
            kinds[i] = kind[i] == 'f' || kind[i] == 'r' ? kind[i] : '.';
            if (kind[i] == ' ') continue;
            int n = 0;
            for (int y = i / w; y < h && kind[y * w + i % w] != ' '; y++) if (kind[y * w + i % w] != 's') n++;
            level[i] = n;
        }
        // Tiles of a raised ground drawn without its top tile (something else over it): as the raised tiles round them.
        for (int pass = 0; pass < 3; pass++) {
            for (int i = 0; i < w * h; i++) {
                if (kind[i] != ' ') continue;
                int x = i % w, y = i / w;
                int l = side(level, kind, w, h, x, y, -1, 0), r = side(level, kind, w, h, x, y, 1, 0);
                int u = side(level, kind, w, h, x, y, 0, -1), d = side(level, kind, w, h, x, y, 0, 1);
                int fill = l > 0 && l == r ? l : u > 0 && u == d ? u : 0;
                if (fill > 0) { level[i] = fill; kind[i] = 's'; }
            }
        }
        return level;
    }

    /** The level of the nearest raised tile (top) within 3 tiles that way, or 0. */
    static int side(int[] level, char[] kind, int w, int h, int x, int y, int dx, int dy) {
        for (int k = 1; k <= 3; k++) {
            int nx = x + dx * k, ny = y + dy * k;
            if (nx < 0 || ny < 0 || nx >= w || ny >= h) return 0;
            int j = ny * w + nx;
            if (kind[j] == 's') return level[j];
            if (kind[j] != ' ') return 0;
        }
        return 0;
    }

    /**
     * The grass round a thing's foot (its last quarter's pixels in the ground's colours) stays on the ground, not
     * standing up with it.
     */
    static void groundFringes(List<Stamp> stamps, List<int[]> instances, BufferedImage base, boolean[] claimed, int pw) {
        Set<Integer> ground = new HashSet<>();
        for (int y = 0; y < base.getHeight(); y += 1) for (int x = 0; x < base.getWidth(); x += 1) {
            int c = base.getRGB(x, y);
            if ((c >>> 24) >= 128) ground.add(c | 0xFF000000);
        }
        boolean[] done = new boolean[stamps.size()];
        for (int[] in : instances) {
            Stamp s = stamps.get(in[0]);
            int sw = s.img.getWidth(), sh = s.img.getHeight();
            for (int k : s.opaque) {
                int c = s.rgb[k], luma = ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
                // Light grass only (not the outline), in the last fifth.
                if (k / sw < sh * 4 / 5 || luma < 150 || !ground.contains(c)) continue;
                int p = at(in[1], in[2], k, sw, pw, base.getHeight());
                if (p >= 0) claimed[p] = false;
                if (!done[in[0]]) s.img.setRGB(k % sw, k / sw, 0);
            }
            done[in[0]] = true;
        }
    }

    /** What is left round the things (their outlines drawn a little differently): gone too, if in their colours. */
    static void cleanOutlines(List<Stamp> stamps, List<int[]> instances, BufferedImage full, BufferedImage base, boolean[] claimed, int pw, int ph) {
        Set<Integer> colours = new HashSet<>();
        for (int[] in : instances) for (int k : stamps.get(in[0]).opaque) colours.add(stamps.get(in[0]).rgb[k]);
        boolean[] near = new boolean[pw * ph];
        for (int p = 0; p < pw * ph; p++) {
            if (!claimed[p]) continue;
            int x = p % pw, y = p / pw;
            for (int dy = -2; dy <= 2; dy++) for (int dx = -2; dx <= 2; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx >= 0 && ny >= 0 && nx < pw && ny < ph) near[ny * pw + nx] = true;
            }
        }
        for (int p = 0; p < pw * ph; p++) {
            if (claimed[p] || !near[p]) continue;
            int c = full.getRGB(p % pw, p / pw);
            if ((c >>> 24) >= 128 && colours.contains(c | 0xFF000000) && c != base.getRGB(p % pw, p / pw)) claimed[p] = true;
        }
    }

    /** Holes in a picture filled from their edges inwards, each pixel with the commonest colour round it. */
    static void fillHoles(BufferedImage img, boolean[] hole, int w, int h) {
        int[] px = img.getRGB(0, 0, w, h, null, 0, w);
        boolean[] todo = hole.clone();
        List<Integer> left = new ArrayList<>();
        for (int p = 0; p < w * h; p++) if (todo[p]) left.add(p);
        int[] vals = new int[8];
        while (!left.isEmpty()) {
            List<int[]> done = new ArrayList<>();
            List<Integer> still = new ArrayList<>();
            for (int p : left) {
                int x = p % w, y = p / w, n = 0;
                for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                    if (dx == 0 && dy == 0) continue;
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= w || ny >= h || todo[ny * w + nx]) continue;
                    vals[n++] = px[ny * w + nx];
                }
                if (n == 0) { still.add(p); continue; }
                int best = vals[0], bestCount = 0;
                for (int i = 0; i < n; i++) {
                    int count = 0;
                    for (int j = 0; j < n; j++) if (vals[j] == vals[i]) count++;
                    if (count > bestCount) { bestCount = count; best = vals[i]; }
                }
                done.add(new int[]{p, best});
            }
            if (done.isEmpty()) break;
            for (int[] d : done) { px[d[0]] = d[1]; todo[d[0]] = false; }
            left = still;
        }
        img.setRGB(0, 0, w, h, px, 0, w);
    }

    /**
     * Stairs that only lead to a way out of the map (the playground's entrance, from the path): flat, with the raised
     * ground's tiles in their columns, so nothing stands in the way between maps.
     */
    static void flattenPassages(int[] level, char[] kinds, char[] cells, int w, int h, JsonArray transfers) {
        for (int i = 0; i < w * h; i++) {
            if (kinds[i] != 'r') continue;
            int x = i % w, y = i / w;
            while (y > 0 && level[(y - 1) * w + x] > 0) y--;
            boolean exit = false;
            for (JsonElement e : transfers) {
                JsonObject t = e.getAsJsonObject();
                if (x >= t.get("x0").getAsInt() - 1 && x <= t.get("x1").getAsInt() + 1
                        && y - 1 >= t.get("y0").getAsInt() - 2 && y - 1 <= t.get("y1").getAsInt() + 2) exit = true;
            }
            if (!exit) continue;
            int end = y;
            while (end < h && level[end * w + x] > 0) end++;
            // The stairs and the raised ground round them (its stage), within 3 tiles.
            for (int yy = y; yy < end; yy++) {
                for (int xx = Math.max(0, x - 3); xx <= Math.min(w - 1, x + 3); xx++) {
                    level[yy * w + xx] = 0;
                    kinds[yy * w + xx] = '.';
                }
            }
        }
    }

    /**
     * Half the width (pixels) of what a thing stands on (a tree's trunk): the narrowest run of its pixels round its
     * middle among its lowest rows (not the very last, its grass).
     */
    static int trunk(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight(), best = w;
        for (int y = h * 7 / 10; y < h * 9 / 10; y++) {
            int mid = w / 2, l = mid, r = mid;
            if ((img.getRGB(mid, y) >>> 24) < 128) continue;
            while (l > 0 && (img.getRGB(l - 1, y) >>> 24) >= 128) l--;
            while (r < w - 1 && (img.getRGB(r + 1, y) >>> 24) >= 128) r++;
            best = Math.min(best, r - l + 1);
        }
        return Math.max(4, Math.min(24, best / 2));
    }

    static boolean dropped(int id, int px, int pz) {
        for (int[] d : NO_THINGS) {
            int x = Math.floorDiv(px, T), y = Math.floorDiv(pz, T);
            if (d[0] == id && x >= d[1] && x <= d[3] && y >= d[2] && y <= d[4]) return true;
        }
        return false;
    }

    static boolean inCave(char[] kinds, int w, int h, int px, int pz) {
        int x = Math.max(0, Math.min(w - 1, Math.floorDiv(px, T))), y = Math.max(0, Math.min(h - 1, Math.floorDiv(pz, T)));
        return kinds[y * w + x] == 'c';
    }

    /** How many of a tile's pixels were taken off the picture. */
    static int covered(boolean[] claimed, int cell, int w, int pw) {
        int n = 0, x0 = cell % w * T, y0 = cell / w * T;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (claimed[(y0 + y) * pw + x0 + x]) n++;
        return n;
    }

    record Placed(BufferedImage img, int left, int top) {}

    /**
     * A pinwheel's pole found under its head: its body's left (map pixels), its top and its foot's row; whether it stands
     * on grass (its grass foot drawn; in water, on a path, the pole alone down to it).
     */
    record Pole(int body, int top, int bottom, boolean grass) {}

    /** Each map's pinwheels' poles, as found (for Pinwheels, on grounds painted by hand). */
    static final Map<Integer, List<Pole>> POLES = new HashMap<>();

    /**
     * A pinwheel drawn: DW_VastForest's pole (10, 17..20: its body, 5 px of a row of tile 18; its foot, the grass its
     * last 4 rows draw, where it stands on grass) down from under its head to its foot, the head over it.
     */
    static Placed pinwheel(BufferedImage head, int left, int top, Pole pole, Tiled.Ts vf) {
        int bodyX = 10 * T + 14, bodyY = 18 * T, footX = 10 * T + 11, footY = 20 * T + 27;
        int x0 = Math.min(left, pole.body() - 3), y0 = top, x1 = Math.max(left + head.getWidth() - 1, pole.body() + 8);
        int y1 = Math.max(top + head.getHeight() - 1, pole.bottom());
        BufferedImage out = img(x1 - x0 + 1, y1 - y0 + 1);
        for (int y = pole.top(); y <= pole.bottom() - (pole.grass() ? 4 : 0); y++) {
            for (int x = 0; x < 5; x++) out.setRGB(pole.body() + x - x0, y - y0, vf.img().getRGB(bodyX + x, bodyY));
        }
        if (pole.grass()) {
            for (int y = 0; y < 4; y++) for (int x = 0; x < 12; x++) {
                int c = vf.img().getRGB(footX + x, footY + y);
                if ((c >>> 24) >= 128) out.setRGB(pole.body() - 3 + x - x0, pole.bottom() - 3 + y - y0, c);
            }
        }
        out.getGraphics().drawImage(head, left - x0, top - y0, null);
        return new Placed(out, x0, y0);
    }

    /**
     * Grass where a pinwheel stands (the picture's where its foot is, a little either side and under it; not its foot's
     * own pixels): mostly green. (By a cliff, on the shore: what's at its foot, not what's beside.)
     */
    static boolean grassAround(BufferedImage full, int body, int bottom, Tiled.Ts vf, int pw, int ph) {
        int footX = 10 * T + 11, footY = 20 * T + 27, green = 0, other = 0;
        for (int y = bottom - 3; y <= bottom + 3; y++) for (int x = body - 5; x <= body + 10; x++) {
            if (x < 0 || y < 0 || x >= pw || y >= ph) continue;
            int fx = x - body + 3, fy = y - bottom + 3;
            if (fx >= 0 && fx < 12 && fy < 4 && (vf.img().getRGB(footX + fx, footY + fy) >>> 24) >= 128) continue;
            int c = full.getRGB(x, y);
            if ((c >>> 24) < 128) continue;
            int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
            if (g > r + 10 && g > b + 10) green++;
            else other++;
        }
        return green >= other;
    }

    /**
     * A pinwheel's pole: DW_VastForest's pole tiles (9, 17..19 and 10, 17..20) drawn under its head, found in the
     * map's picture going straight down from under the head's middle (a few pixels wide, with its grass foot), taken
     * off the picture (for pinwheel() to draw the head on). Null if there is none.
     */
    static Pole pinwheelPole(BufferedImage pic, int left, int top, Tiled.Ts vf, BufferedImage full, boolean[] claimed,
                             boolean[] stampTaken, int pw, int ph) {
        Set<Integer> pole = new HashSet<>();
        int[][] tiles = {{9, 17}, {9, 18}, {9, 19}, {10, 17}, {10, 18}, {10, 19}, {10, 20}};
        for (int[] t : tiles) for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            int c = vf.img().getRGB(t[0] * T + x, t[1] * T + y);
            if ((c >>> 24) >= 128) pole.add(c | 0xFF000000);
        }
        int cx = left + pic.getWidth() / 2, pl = 0, pr = -1, gap = 0;
        List<int[]> got = new ArrayList<>();
        for (int y = top + pic.getHeight() / 3; y < Math.min(ph, top + pic.getHeight() + 10 * T); y++) {
            boolean started = pr >= pl;
            int from = started ? pl - 1 : cx - 8, to = started ? pr + 1 : cx + 8;
            int runL = -1, runR = -2;
            boolean hidden = false;
            for (int x = Math.max(0, from); x <= Math.min(pw - 1, to); x++) {
                int px = x - left, py = y - top;
                if (px >= 0 && py >= 0 && px < pic.getWidth() && py < pic.getHeight() && (pic.getRGB(px, py) >>> 24) >= 128) { hidden = true; continue; }
                int c = full.getRGB(x, y);
                if ((c >>> 24) < 128 || !pole.contains(c | 0xFF000000) || stampTaken[y * pw + x]) continue;
                if (runL < 0) runL = x;
                runR = x;
            }
            if (runL < 0) {
                if (started && !hidden && ++gap > 1) break;
                continue;
            }
            gap = 0;
            if (!started) {
                if (runR - runL < 2 || runR - runL > 7) continue;
                pl = runL;
                pr = runR;
            }
            // Its foot's grass, a little wider.
            int l = runL, r = runR;
            while (l - 1 >= Math.max(0, pl - 7) && pole.contains(full.getRGB(l - 1, y) | 0xFF000000) && !stampTaken[y * pw + l - 1]) l--;
            while (r + 1 <= Math.min(pw - 1, pr + 7) && pole.contains(full.getRGB(r + 1, y) | 0xFF000000) && !stampTaken[y * pw + r + 1]) r++;
            for (int x = l; x <= r; x++) {
                int c = full.getRGB(x, y);
                if ((c >>> 24) >= 128 && pole.contains(c | 0xFF000000)) got.add(new int[]{x, y});
            }
        }
        if (got.isEmpty()) return null;
        // Taken off the picture; the sprite gets a clean pole (the tileset's, as long as the one found: what covered
        // it, trees, or what lay beside it, doesn't come along).
        int bottom = top;
        for (int[] p : got) {
            claimed[p[1] * pw + p[0]] = true;
            if (p[0] >= pl - 1 && p[0] <= pr + 1) bottom = Math.max(bottom, p[1]);
        }
        // Its body's left: where the tileset's pole (5 px, a row of tile 10, 18) is found on most of its rows (the
        // first row found may be narrower or wider: covered, or with its foot).
        int body = (pl + pr) / 2 - 2, most = 0;
        Map<Integer, Integer> rows = new HashMap<>();
        for (int y = top + pic.getHeight() / 3; y <= bottom; y++) for (int x = Math.max(0, pl - 3); x + 4 < Math.min(pw, pr + 4); x++) {
            boolean same = true;
            for (int k = 0; k < 5 && same; k++) same = full.getRGB(x + k, y) == vf.img().getRGB(10 * T + 14 + k, 18 * T);
            if (same) rows.merge(x, 1, Integer::sum);
        }
        for (Map.Entry<Integer, Integer> e : rows.entrySet()) if (e.getValue() > most) { most = e.getValue(); body = e.getKey(); }
        Pole found = new Pole(body, top + pic.getHeight() / 2, bottom, grassAround(full, body, bottom, vf, pw, ph));
        // Its foot's blades apart from the rest (with the ground between): off the picture too.
        for (int[] p : footLeft(found, vf, full)) claimed[p[1] * pw + p[0]] = true;
        POLES.computeIfAbsent(MAP_ID, k -> new ArrayList<>()).add(found);
        return found;
    }

    /**
     * Where a pinwheel's foot is still drawn (its pixels, DW_VastForest's pole's last 4 rows, 12 px from 3 left of its
     * body), in a picture: those of its drawing found there.
     */
    static List<int[]> footLeft(Pole pole, Tiled.Ts vf, BufferedImage picture) {
        List<int[]> out = new ArrayList<>();
        int footX = 10 * T + 11, footY = 20 * T + 27;
        for (int y = 0; y < 4; y++) for (int x = 0; x < 12; x++) {
            int c = vf.img().getRGB(footX + x, footY + y), px = pole.body() - 3 + x, py = pole.bottom() - 3 + y;
            if ((c >>> 24) < 128 || px < 0 || py < 0 || px >= picture.getWidth() || py >= picture.getHeight()) continue;
            if (picture.getRGB(px, py) == c) out.add(new int[]{px, py});
        }
        return out;
    }

    /** A dark colour found only once in a picture (a stray pixel in its outline): the outline's own colour. */
    static void outlineStrays(BufferedImage pic) {
        Map<Integer, Integer> n = new HashMap<>();
        for (int y = 0; y < pic.getHeight(); y++) for (int x = 0; x < pic.getWidth(); x++) {
            int c = pic.getRGB(x, y);
            if ((c >>> 24) >= 128) n.merge(c, 1, Integer::sum);
        }
        int outline = 0, best = 0;
        for (Map.Entry<Integer, Integer> e : n.entrySet()) if (luma(e.getKey()) < 90 && e.getValue() > best) { best = e.getValue(); outline = e.getKey(); }
        if (best == 0) return;
        for (int y = 0; y < pic.getHeight(); y++) for (int x = 0; x < pic.getWidth(); x++) {
            int c = pic.getRGB(x, y);
            if ((c >>> 24) >= 128 && n.get(c) == 1 && luma(c) < 90) pic.setRGB(x, y, outline);
        }
    }

    static int luma(int c) {
        return ((c >> 16 & 255) * 3 + (c >> 8 & 255) * 6 + (c & 255)) / 10;
    }

    /** The commonest opaque colour of a picture (the ground's). */
    static int commonColor(BufferedImage img) {
        Map<Integer, Integer> count = new HashMap<>();
        for (int y = 0; y < img.getHeight(); y += 2) for (int x = 0; x < img.getWidth(); x += 2) {
            int c = img.getRGB(x, y);
            if ((c >>> 24) >= 128) count.merge(c, 1, Integer::sum);
        }
        return count.entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse(0xFF000000);
    }

    /** What is under a thing: the first ground layer, or the ground's colour. */
    static int under(BufferedImage base, int x, int y, int ground) {
        int c = base.getRGB(x, y);
        return (c >>> 24) >= 128 ? c : ground;
    }

    /** A small solid group's art (what isn't ground, connected to it) standing on its bottom row. */
    static Sprite extract(List<Integer> g, int w, int h, int x0, int x1, int y0, int y1, BufferedImage things, BufferedImage base,
                          BufferedImage full, BufferedImage flat, boolean[] claimed, int ground) {
        int pw = w * T;
        int rx0 = Math.max(0, (x0 - 1) * T), rx1 = Math.min(w * T, (x1 + 2) * T), ry0 = Math.max(0, (y0 - 3) * T), ry1 = (y1 + 1) * T;
        Deque<Integer> q = new ArrayDeque<>();
        boolean[] in = new boolean[pw * h * T];
        for (int c : g) {
            int cx = c % w, cy = c / w;
            for (int y = cy * T; y < cy * T + T; y++) for (int x = cx * T; x < cx * T + T; x++) {
                int p = y * pw + x;
                if (!claimed[p] && (things.getRGB(x, y) >>> 24) > 0) { in[p] = true; q.add(p); }
            }
        }
        List<Integer> pix = new ArrayList<>();
        while (!q.isEmpty()) {
            int p = q.poll(); pix.add(p);
            int px = p % pw, py = p / pw;
            int[][] n = {{px - 1, py}, {px + 1, py}, {px, py - 1}, {px, py + 1}};
            for (int[] o : n) {
                if (o[0] < rx0 || o[0] >= rx1 || o[1] < ry0 || o[1] >= ry1) continue;
                int r = o[1] * pw + o[0];
                if (!in[r] && !claimed[r] && (things.getRGB(o[0], o[1]) >>> 24) > 0) { in[r] = true; q.add(r); }
            }
        }
        if (pix.size() < MIN_SPRITE_PIXELS) return null;
        int sx0 = Integer.MAX_VALUE, sx1 = 0, sy0 = Integer.MAX_VALUE, sy1 = 0;
        for (int p : pix) { sx0 = Math.min(sx0, p % pw); sx1 = Math.max(sx1, p % pw); sy0 = Math.min(sy0, p / pw); sy1 = Math.max(sy1, p / pw); }
        // Part of something bigger (it reaches the search's sides or top), or lying flat (nothing over its cells).
        if ((sx0 == rx0 && rx0 > 0) || (sx1 == rx1 - 1 && rx1 < w * T) || (sy0 == ry0 && ry0 > 0)) return null;
        // Lying flat: nothing over its tiles, and taller than one tile or much wider than high (chalk marks).
        if (sy0 > y0 * T - 8 && (y1 > y0 || sy1 - sy0 + 1 <= 0.6 * (sx1 - sx0 + 1))) return null;
        BufferedImage s = img(sx1 - sx0 + 1, sy1 - sy0 + 1);
        for (int p : pix) {
            int px = p % pw, py = p / pw;
            claimed[p] = true;
            s.setRGB(px - sx0, py - sy0, full.getRGB(px, py));
            flat.setRGB(px, py, under(base, px, py, ground));
        }
        return new Sprite(s, sx0, sy0, (y1 * T + T / 2), (y1 + 1) * T);
    }

    static JsonArray transfers(Path vf, int id, int w) throws Exception {
        JsonArray out = new JsonArray();
        Path p = vf.resolve(String.format("D%03d.json", id));
        if (!Files.exists(p)) return out;
        JsonObject data = Tiled.json(p);
        Pattern set = Pattern.compile("setValue\\((9|10|11|12), *(\\d+)\\)");
        Pattern hit = Pattern.compile("Hitbox (Right|Left|Up|Down): *(\\d+)");
        Pattern row = Pattern.compile("Activation Row: *(\\d+)");
        for (JsonElement e : data.getAsJsonArray("events")) {
            if (e.isJsonNull()) continue;
            JsonObject ev = e.getAsJsonObject();
            for (JsonElement pe : ev.getAsJsonArray("pages")) {
                JsonObject page = pe.getAsJsonObject();
                // Only a page one walks into (OMORI's triggers: 1 player touch, 2 event touch). A page run by talking (0:
                // DADDY LONGLEGS's, MARI's at her picnic, "BASIL_SOMETHING" in BASIL's house) or as the map starts (3, 4: a
                // map's INITIALIZE) is no way anyone walks into; taken for one, its tile was sealed where the mod lacks its
                // map (96's "Mari" to map 87: an unseen block on the blanket; 98's "BASIL_SOMETHING" to 148, 2026-12-13).
                int trigger = page.has("trigger") ? page.get("trigger").getAsInt() : 1;
                if (trigger != 1 && trigger != 2) continue;
                StringBuilder notes = new StringBuilder(ev.get("note").getAsString());
                int[] vals = {-1, -1, -1, -1};
                int face = 0;
                for (JsonElement ce : page.getAsJsonArray("list")) {
                    JsonObject c = ce.getAsJsonObject();
                    int code = c.get("code").getAsInt();
                    JsonArray params = c.getAsJsonArray("parameters");
                    if (code == 108 || code == 408) notes.append(params.get(0).getAsString());
                    if (code == 111 && params.get(0).getAsInt() == 6 && params.get(1).getAsInt() == -1) face = params.get(2).getAsInt();
                    if ((code == 355 || code == 655) && params.get(0).isJsonPrimitive()) {
                        Matcher m = set.matcher(params.get(0).getAsString());
                        if (m.find()) vals[Integer.parseInt(m.group(1)) - 9] = Integer.parseInt(m.group(2));
                    }
                }
                if (vals[0] < 0) continue;
                int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt(), l = 0, r = 0, u = 0, d = 0;
                Matcher m = hit.matcher(notes);
                while (m.find()) {
                    int n = Integer.parseInt(m.group(2));
                    switch (m.group(1)) { case "Right" -> r = n; case "Left" -> l = n; case "Up" -> u = n; default -> d = n; }
                }
                Matcher rm = row.matcher(notes);
                JsonObject t = new JsonObject();
                if (rm.find()) { t.addProperty("x0", 0); t.addProperty("x1", w - 1); y = Integer.parseInt(rm.group(1)); t.addProperty("y0", y); t.addProperty("y1", y); }
                else { t.addProperty("x0", x - l); t.addProperty("x1", x + r); t.addProperty("y0", y - u); t.addProperty("y1", y + d); }
                t.addProperty("map", vals[0]); t.addProperty("tx", vals[1]); t.addProperty("ty", vals[2]); t.addProperty("dir", vals[3]);
                t.addProperty("face", face);
                t.addProperty("name", ev.get("name").getAsString());
                out.add(t);
                break;
            }
        }
        return out;
    }

    static int zIndex(JsonObject l) {
        if (l.has("properties")) {
            JsonElement p = l.get("properties");
            if (p.isJsonObject() && p.getAsJsonObject().has("zIndex")) return Integer.parseInt(p.getAsJsonObject().get("zIndex").getAsString());
            if (p.isJsonArray()) for (JsonElement e : p.getAsJsonArray()) {
                JsonObject o = e.getAsJsonObject();
                if (o.get("name").getAsString().equals("zIndex")) return Integer.parseInt(o.get("value").getAsString());
            }
        }
        return 3;
    }

    static Set<Long> animatedGids(JsonObject map, List<Tiled.Ts> tss) throws Exception {
        Set<Long> out = new HashSet<>();
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            JsonObject t = e.getAsJsonObject();
            if (!t.has("source")) continue;
            JsonObject tj = Tiled.json(Tiled.dir.resolve("ts_" + t.get("source").getAsString()));
            if (!tj.has("tiles") || !tj.get("tiles").isJsonObject()) continue;
            for (Map.Entry<String, JsonElement> te : tj.getAsJsonObject("tiles").entrySet()) {
                if (te.getValue().getAsJsonObject().has("animation")) out.add(t.get("firstgid").getAsLong() + Long.parseLong(te.getKey()));
            }
        }
        return out;
    }

    /** Whether a tileset's tile (x, y) is part of a stamp (something standing). */
    static boolean inStamp(String tileset, int x, int y) {
        for (Object[] s : STAMPS) {
            if (s[0].equals(tileset) && x >= (int) s[1] && x < (int) s[1] + (int) s[3] && y >= (int) s[2] && y < (int) s[2] + (int) s[4]) return true;
        }
        return false;
    }

    /**
     * Under what was taken off the picture: the ground layers' other tiles (ledges, paths, grass edges...), but not
     * those mostly taken themselves (trees drawn as tiles, fences, stages).
     */
    static void groundUnder(BufferedImage out, List<Layer> layers, List<Tiled.Ts> tss, int w, int h, boolean[] claimed, BufferedImage full, char[] cells) {
        int pw = w * T;
        boolean first = true;
        Graphics2D g = out.createGraphics();
        for (Layer l : layers) {
            if (l.z != 1 || !l.json.has("data")) continue;
            if (first) { first = false; continue; }
            JsonArray d = l.json.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null || ts.img() == null || ts.name().startsWith("Tile_")) continue;
                int local = (int) (gid - ts.first()), sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
                // (Not a stamped thing's own tiles: a lamp's foot drawn with the water round it.)
                if (inStamp(ts.name(), local % ts.cols(), local / ts.cols()) || WITH_STAMPS.contains(ts.name() + "@" + local % ts.cols() + "," + local / ts.cols())
                        || standing(ts, local)) continue;
                int x0 = (i % w) * T, y0 = (i / w) * T, opaque = 0, taken = 0;
                for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
                    int c = ts.img().getRGB(sx + x, sy + y);
                    if ((c >>> 24) < 128) continue;
                    opaque++;
                    if (claimed[(y0 + y) * pw + x0 + x]) taken++;
                }
                // (The picnic blankets, general_use 1..3 x 0..2, stay under their baskets.)
                boolean blanket = ts.name().equals("general_use.json") && sx / T >= 1 && sx / T <= 3 && sy / T <= 2;
                if (opaque == 0 || taken > opaque * 7 / 10 && !blanket) continue;
                g.drawImage(ts.img(), x0, y0, x0 + T, y0 + T, sx, sy, sx + T, sy + T, null);
            }
        }
        g.dispose();
    }

    /** A layer's tiles of one tileset only (all of them with null). */
    static void drawOnly(BufferedImage out, JsonObject l, List<Tiled.Ts> tss, int w, int h, String onlyTileset) {
        if (!l.has("data")) return;
        Graphics2D g = out.createGraphics();
        JsonArray d = l.getAsJsonArray("data");
        for (int i = 0; i < w * h; i++) {
            long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
            if (gid == 0) continue;
            Tiled.Ts ts = Tiled.find(tss, gid);
            if (ts == null || ts.img() == null || ts.name().startsWith("Tile_") || onlyTileset != null && !ts.name().equals(onlyTileset)) continue;
            int local = (int) (gid - ts.first()), x = (i % w) * T, y = (i / w) * T;
            // (Grass and flowers stand up on their own: DECOR.)
            if (decor(ts, local) || standing(ts, local)) continue;
            int lx = local % ts.cols(), ly = local / ts.cols();
            if (inStamp(ts.name(), lx, ly)) continue;
            if (ts.name().equals("DW_VastForest.json") && (PICKETS.contains(lx + "," + ly) || lx >= 19 && lx <= 21 && ly >= 10 && ly <= 12
                    || lx >= 25 && ly >= 23 && ly <= 29)) continue;
            // The ladder to OTHERWORLD (standing up on its own).
            if (ts.name().equals("general_use.json") && local % ts.cols() == 5 && local / ts.cols() >= 2) continue;
            int sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
            g.drawImage(ts.img(), x, y + T - ts.th(), x + ts.tw(), y + T, sx, sy, sx + ts.tw(), sy + ts.th(), null);
        }
        g.dispose();
    }

    static BufferedImage img(int w, int h) { return new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB); }

    /** A layer (tiles or tile objects), leaving out the tiles of {@code skipTileset}. */
    static final Map<String, Boolean> GLOW = new HashMap<>();

    /** Whether a tile is all see-through (no pixel half opaque) but not empty: a light or a shade. */
    static boolean glow(BufferedImage img, int sx, int sy, int tw, int th) {
        return GLOW.computeIfAbsent(System.identityHashCode(img) + ":" + sx + "," + sy, k -> {
            boolean any = false;
            for (int y = 0; y < th; y++) for (int x = 0; x < tw; x++) {
                int a = img.getRGB(sx + x, sy + y) >>> 24;
                if (a >= 128) return false;
                if (a > 0) any = true;
            }
            return any;
        });
    }

    static void draw(BufferedImage out, JsonObject l, List<Tiled.Ts> tss, int w, int h, String skipTileset) {
        Graphics2D g = out.createGraphics();
        if (l.has("data")) {
            JsonArray d = l.getAsJsonArray("data");
            for (int i = 0; i < w * h; i++) {
                long gid = d.get(i).getAsLong() & 0x1FFFFFFFL;
                if (gid == 0) continue;
                if (ONLY_GIDS != null && !ONLY_GIDS.contains(gid)) continue;
                Tiled.Ts ts = Tiled.find(tss, gid);
                if (ts == null || ts.name().equals(skipTileset) || ts.name().startsWith("Tile_")) continue;
                int local = (int) (gid - ts.first());
                // (Grass and flowers stand up on their own: DECOR.)
                if (decor(ts, local) || standing(ts, local)) continue;
                int x = (i % w) * T, y = (i / w) * T;
                if (ts.img() != null) {
                    int sx = (local % ts.cols()) * ts.tw(), sy = (local / ts.cols()) * ts.th();
                    // Lights and shades (all see-through: a lamp's glow) aren't drawn: what is under them is found as it is.
                    if (glow(ts.img(), sx, sy, ts.tw(), ts.th())) continue;
                    g.drawImage(ts.img(), x, y + T - ts.th(), x + ts.tw(), y + T, sx, sy, sx + ts.tw(), sy + ts.th(), null);
                } else if (ts.images().containsKey(local)) {
                    BufferedImage im = ts.images().get(local);
                    g.drawImage(im, x, y + T - im.getHeight(), null);
                }
            }
        } else if (l.has("objects")) {
            Tiled.drawObjects(g, l, tss);
        } else if (l.has("image") && ONLY_GIDS == null) {
            // (A picture laid as a layer: RAFT STUMP's sky, mountains and trees.)
            BufferedImage im = layerImage(l.get("image").getAsString());
            if (im != null) g.drawImage(im, l.has("offsetx") ? l.get("offsetx").getAsInt() : 0, l.has("offsety") ? l.get("offsety").getAsInt() : 0, null);
        }
        g.dispose();
    }

    private static final Map<String, BufferedImage> LAYER_IMAGES = new HashMap<>();

    /** An image layer's picture: OMORI's of that name ("!" off) in the maps' sibling "pictures" (as img/pictures has them). */
    static BufferedImage layerImage(String path) {
        String name = Path.of(path.replace('\\', '/')).getFileName().toString().replace("!", "");
        return LAYER_IMAGES.computeIfAbsent(name, n -> {
            try {
                Path p = Tiled.dir.resolveSibling("pictures").resolve(n);
                return Files.exists(p) ? ImageIO.read(p.toFile()) : null;
            } catch (Exception e) {
                return null;
            }
        });
    }
}
