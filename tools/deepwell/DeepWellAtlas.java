import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The DEEP WELL's things (client/DeepWellDecor) cut out of OMORI's own pictures of its DEEP WELL (OmoriSource
 * img/tilesets/DW_DeepWell.png, DW_DeepWellShip.png, DW_Seaweed.png, img/characters/DW_DeepReef1.png: downloaded with the
 * user's leave), each trimmed to its drawing, packed into one atlas (textures/deepwell/decor.png) with its table
 * (deepwell/decor.json: each thing's frames, u v w h in the atlas's pixels). Two more sheets are the mod's own, copied
 * next to those: BLACK SPACE's RAFT's things (textures/headspace/463_things.png as BS_463_things.png: its black reeds, the
 * sea plants standing where OMORI's BRANCH CORAL and its apple tree were, which aren't here) and OMORI's BS_Objects
 * (textures/blackspace/characters/bs_objects.png as BS_Objects.png: the biggest of the holes a KEY leaves behind). And a
 * white square of its own (the 3D clams' colours are drawn on it).
 * <p>
 * java DeepWellAtlas.java SHEETS_DIR ASSETS_DIR(assets/omori)
 */
public class DeepWellAtlas {

    /** A thing: its sheet, its first frame's box (loose: trimmed to its drawing), how many frames, each this far on. */
    record Def(String name, String sheet, int x, int y, int w, int h, int frames, int stepX, int stepY) {
        Def(String name, String sheet, int x, int y, int w, int h) {
            this(name, sheet, x, y, w, h, 1, 0, 0);
        }
    }

    static final String WELL = "DW_DeepWell.png", SHIP = "DW_DeepWellShip.png", WEED = "DW_Seaweed.png", REEF = "DW_DeepReef1.png",
            RAFT = "BS_463_things.png", BS_OBJECTS = "BS_Objects.png", WHITE = "#white";

    static final List<Def> DEFS = List.of(
            // Coral bushes (the ship sheet's big round ones, each on its own 64 x 64 of the sheet: no edge of the next
            // one's; the well's two at its top: the third one there, a tower of rock with shelves, is the wall it is part
            // of, not cut out).
            new Def("bush_blue", SHIP, 576, 224, 64, 64), new Def("bush_teal", SHIP, 640, 224, 64, 64),
            new Def("bush_indigo", SHIP, 576, 288, 64, 64), new Def("bush_peach", SHIP, 640, 288, 64, 64),
            new Def("bush_pink", SHIP, 576, 352, 64, 64), new Def("bush_lilac", SHIP, 640, 352, 64, 64),
            new Def("bush_cyan", WELL, 480, 0, 64, 64), new Def("dome_blue", WELL, 544, 0, 64, 64),
            // Small corals and rocks.
            new Def("coral_purple", WELL, 995, 4, 29, 58), new Def("fan_pink", WELL, 866, 8, 61, 52), new Def("tubes_teal", WELL, 931, 11, 57, 51),
            new Def("rocks_blue", WELL, 741, 12, 56, 47), new Def("fingers_pink", WELL, 804, 15, 56, 45), new Def("coral_violet", WELL, 972, 69, 44, 53),
            new Def("coral_orange", WELL, 611, 74, 28, 52), new Def("kelp_green", WELL, 834, 74, 28, 54), new Def("coral_white", WELL, 868, 130, 57, 61),
            new Def("tube_cyan", WELL, 996, 131, 24, 85), new Def("grass_blue", WELL, 772, 144, 54, 39), new Def("rock_small", WELL, 769, 64, 31, 30),
            new Def("rock_round", WELL, 642, 65, 30, 31), new Def("rocks_pair", WELL, 679, 67, 48, 28),
            new Def("anemone", WELL, 768, 192, 66, 60), new Def("weeds_green", SHIP, 262, 596, 86, 43),
            new Def("beads", SHIP, 896, 424, 32, 89), new Def("kelp_tall", SHIP, 932, 129, 92, 62),
            // Tall, dark things for the trenches.
            new Def("spire_big", WELL, 34, 864, 61, 159), new Def("spire", WELL, 129, 879, 30, 142), new Def("spire_small", WELL, 177, 903, 30, 103),
            new Def("cone", SHIP, 480, 512, 30, 64),
            // BLACK SPACE's sea plants (its RAFT's black reeds, curling like fingers).
            new Def("bs_weed_a", RAFT, 124, 185, 54, 43), new Def("bs_weed_b", RAFT, 297, 185, 53, 43), new Def("bs_weed_c", RAFT, 416, 185, 54, 43),
            new Def("bs_weed_d", RAFT, 125, 346, 54, 43), new Def("bs_weed_e", RAFT, 179, 432, 52, 41),
            // The biggest hole a KEY leaves (BS_Objects' 5th object, its second row's second frame), and a white square.
            new Def("key_hole", BS_OBJECTS, 32, 160, 32, 32), new Def("white", WHITE, 0, 0, 4, 4),
            // Landmarks.
            new Def("ship", SHIP, 63, 13, 465, 369),
            new Def("last_resort", SHIP, 4, 451, 118, 80, 3, 128, 0),
            new Def("submarine", WELL, 499, 739, 224, 157), new Def("angler", WELL, 4, 482, 216, 189), new Def("barn", WELL, 848, 328, 128, 184),
            new Def("board_seacow", WELL, 511, 305, 97, 92), new Def("board_jawsum", WELL, 607, 329, 98, 174), new Def("board_wanted", WELL, 705, 334, 100, 80),
            new Def("board_gator", WELL, 704, 435, 96, 77), new Def("taxi", WELL, 69, 804, 86, 58), new Def("lamp", WELL, 774, 261, 21, 56),
            new Def("stop", WELL, 803, 271, 26, 46), new Def("fin_hut", WELL, 386, 681, 60, 64), new Def("parasol", WELL, 288, 727, 64, 71),
            // Animated: OMORI's seaweed (3 frames), its jellyfish (2 each), its sea cow walking (3 frames, facing us; then left, right).
            new Def("seaweed", WEED, 0, 0, 32, 64, 3, 32, 0),
            new Def("jelly", WELL, 484, 640, 22, 32, 2, 0, 65), new Def("jelly_long", WELL, 515, 640, 24, 54, 2, 0, 65),
            new Def("seacow", REEF, 96, 0, 32, 32, 3, 32, 0), new Def("seacow_left", REEF, 96, 32, 32, 32, 3, 32, 0),
            new Def("seacow_right", REEF, 96, 64, 32, 32, 3, 32, 0));

    /** The paintings (standing still as drawn, walled: deepwell/DeepWellSites): their drawn pixels kept in the table. */
    static final List<String> WALLED = List.of("ship", "submarine", "angler", "barn", "fin_hut");

    /** What isn't part of the things it is beside (a sheet's box cleared first): the radio by JAWSUM LOANS' post. */
    static final List<Object[]> ERASE = List.<Object[]>of(new Object[]{WELL, 666, 440, 40, 46});

    public static void main(String[] a) throws Exception {
        File sheets = new File(a[0]), assets = new File(a[1]);
        Map<String, BufferedImage> loaded = new LinkedHashMap<>();
        for (Object[] e : ERASE) {
            BufferedImage sheet = loaded.computeIfAbsent((String) e[0], s -> read(new File(sheets, s)));
            for (int y = 0; y < (int) e[4]; y++) {
                for (int x = 0; x < (int) e[3]; x++) {
                    sheet.setRGB((int) e[1] + x, (int) e[2] + y, 0);
                }
            }
        }
        // Every frame cut out and cleaned of its neighbours' bits (cleaned), then trimmed (the frames of one thing all
        // trimmed alike: their union's box).
        List<String> names = new ArrayList<>();
        List<BufferedImage[]> frames = new ArrayList<>();
        for (Def d : DEFS) {
            BufferedImage sheet = loaded.computeIfAbsent(d.sheet, s -> read(new File(sheets, s)));
            BufferedImage[] cut = new BufferedImage[d.frames];
            int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, x1 = -1, y1 = -1;
            for (int f = 0; f < d.frames; f++) {
                int fx = d.x + f * d.stepX, fy = d.y + f * d.stepY;
                cut[f] = new BufferedImage(d.w, d.h, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < d.h; y++) {
                    for (int x = 0; x < d.w; x++) {
                        if (fx + x < sheet.getWidth() && fy + y < sheet.getHeight()) {
                            cut[f].setRGB(x, y, sheet.getRGB(fx + x, fy + y));
                        }
                    }
                }
                cleaned(cut[f], d.name + "#" + f);
                for (int y = 0; y < d.h; y++) {
                    for (int x = 0; x < d.w; x++) {
                        if ((cut[f].getRGB(x, y) >>> 24) > 16) {
                            x0 = Math.min(x0, x);
                            y0 = Math.min(y0, y);
                            x1 = Math.max(x1, x);
                            y1 = Math.max(y1, y);
                        }
                    }
                }
            }
            if (x1 < 0) {
                throw new IllegalStateException("nothing drawn for " + d.name);
            }
            BufferedImage[] out = new BufferedImage[d.frames];
            for (int f = 0; f < d.frames; f++) {
                out[f] = cut[f].getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
            }
            names.add(d.name);
            frames.add(out);
        }
        // Shelves, tallest first, 1 px apart (no bleeding: drawn nearest).
        int width = 2048, pad = 2;
        List<int[]> placed = new ArrayList<>();
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < frames.size(); i++) order.add(i);
        order.sort((p, q) -> frames.get(q)[0].getHeight() - frames.get(p)[0].getHeight());
        int[][][] at = new int[frames.size()][][];
        int x = 0, y = 0, shelf = 0;
        for (int i : order) {
            at[i] = new int[frames.get(i).length][];
            for (int f = 0; f < frames.get(i).length; f++) {
                BufferedImage img = frames.get(i)[f];
                if (x + img.getWidth() > width) {
                    x = 0;
                    y += shelf + pad;
                    shelf = 0;
                }
                at[i][f] = new int[]{x, y, img.getWidth(), img.getHeight()};
                x += img.getWidth() + pad;
                shelf = Math.max(shelf, img.getHeight());
            }
        }
        int height = Integer.highestOneBit(y + shelf) << 1;
        BufferedImage atlas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < frames.size(); i++) {
            for (int f = 0; f < frames.get(i).length; f++) {
                atlas.getGraphics().drawImage(frames.get(i)[f], at[i][f][0], at[i][f][1], null);
            }
        }
        new File(assets, "textures/deepwell").mkdirs();
        new File(assets, "deepwell").mkdirs();
        ImageIO.write(atlas, "png", new File(assets, "textures/deepwell/decor.png"));
        StringBuilder json = new StringBuilder("{\n  \"width\": " + width + ", \"height\": " + height + ",\n  \"sprites\": {\n");
        for (int i = 0; i < names.size(); i++) {
            json.append("    \"").append(names.get(i)).append("\": [");
            for (int f = 0; f < at[i].length; f++) {
                int[] r = at[i][f];
                json.append(f > 0 ? ", " : "").append("[").append(r[0]).append(", ").append(r[1]).append(", ").append(r[2]).append(", ").append(r[3]).append("]");
            }
            json.append("]").append(i + 1 < names.size() ? "," : "").append("\n");
        }
        json.append("  },\n");
        // The paintings' drawn pixels (their first frame's, '#' drawn), row by row: their walls follow them
        // (deepwell/DeepWellDrawings, DeepWellSites).
        json.append("  \"walls\": {\n");
        for (int k = 0; k < WALLED.size(); k++) {
            BufferedImage img = frames.get(names.indexOf(WALLED.get(k)))[0];
            json.append("    \"").append(WALLED.get(k)).append("\": [\n");
            for (int py = 0; py < img.getHeight(); py++) {
                StringBuilder row = new StringBuilder();
                for (int px = 0; px < img.getWidth(); px++) {
                    row.append((img.getRGB(px, py) >>> 24) >= 128 ? '#' : '.');
                }
                json.append("      \"").append(row).append("\"").append(py + 1 < img.getHeight() ? "," : "").append("\n");
            }
            json.append("    ]").append(k + 1 < WALLED.size() ? "," : "").append("\n");
        }
        json.append("  }\n}\n");
        try (FileWriter w = new FileWriter(new File(assets, "deepwell/decor.json"))) {
            w.write(json.toString());
        }
        System.out.println(names.size() + " things, atlas " + width + "x" + height);
    }

    /**
     * A frame without what its rectangle caught of the drawings next to it on OMORI's sheet: of its pieces (8-connected
     * drawn pixels), the biggest and any not touching the rectangle's edge are kept; one touching its edge only if it is a
     * big part of the drawing (a third of the biggest at least, two fifths of the frame high, not a sliver). The rest
     * (another drawing's corner, its edge's line, a strip down the side) is wiped.
     */
    static void cleaned(BufferedImage img, String name) {
        int w = img.getWidth(), h = img.getHeight();
        int[] label = new int[w * h];
        java.util.Arrays.fill(label, -1);
        List<int[]> pieces = new ArrayList<>();
        int[] stack = new int[w * h];
        for (int start = 0; start < w * h; start++) {
            if (label[start] >= 0 || (img.getRGB(start % w, start / w) >>> 24) <= 16) {
                continue;
            }
            // {size, x0, y0, x1, y1, touches the edge}
            int[] p = {0, w, h, -1, -1, 0};
            int id = pieces.size(), top = 0;
            stack[top++] = start;
            label[start] = id;
            while (top > 0) {
                int i = stack[--top], x = i % w, y = i / w;
                p[0]++;
                p[1] = Math.min(p[1], x);
                p[2] = Math.min(p[2], y);
                p[3] = Math.max(p[3], x);
                p[4] = Math.max(p[4], y);
                if (x == 0 || y == 0 || x == w - 1 || y == h - 1) {
                    p[5] = 1;
                }
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int nx = x + dx, ny = y + dy;
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
                        int j = ny * w + nx;
                        if (label[j] < 0 && (img.getRGB(nx, ny) >>> 24) > 16) {
                            label[j] = id;
                            stack[top++] = j;
                        }
                    }
                }
            }
            pieces.add(p);
        }
        int biggest = 0;
        for (int i = 1; i < pieces.size(); i++) {
            if (pieces.get(i)[0] > pieces.get(biggest)[0]) biggest = i;
        }
        boolean[] keep = new boolean[pieces.size()];
        for (int i = 0; i < pieces.size(); i++) {
            int[] p = pieces.get(i);
            int pw = p[3] - p[1] + 1, ph = p[4] - p[2] + 1;
            keep[i] = i == biggest || p[5] == 0
                    || p[0] * 3 >= pieces.get(biggest)[0] && ph * 5 >= h * 2 && pw >= Math.max(6, w * 0.15);
            if (!keep[i]) {
                System.out.printf("  %s: wiped a piece of %d px at %d,%d %dx%d%n", name, p[0], p[1], p[2], pw, ph);
            }
        }
        for (int i = 0; i < w * h; i++) {
            if (label[i] >= 0 && !keep[label[i]]) {
                img.setRGB(i % w, i / w, 0);
            }
        }
    }

    private static BufferedImage read(File f) {
        if (f.getName().equals(WHITE)) {
            // (Ours: plain white, to be coloured.)
            BufferedImage white = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < 4; y++) {
                for (int x = 0; x < 4; x++) {
                    white.setRGB(x, y, 0xFFFFFFFF);
                }
            }
            return white;
        }
        try {
            return ImageIO.read(f);
        } catch (Exception e) {
            throw new RuntimeException(f.toString(), e);
        }
    }
}
