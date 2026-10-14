import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * OMORI's WATERMELONS (DW_IMPORTANTOBJ / DW_IMPORTANTOBJ_2, character 3: green, items; blue, CHARMS) in 3D, a block's
 * pixels: a round melon (14 across, 18 high, its stem over that) in voxels, its stripes top to bottom as OMORI's
 * (wavy, 8 of them round it), dark where it sits, its little stem leaning as drawn. Only the faces seen, merged into
 * as few as can be (one colour each), each a flat element of the block model sampling its colour from a palette
 * texture (4 x 4 texels per colour, so mipmaps keep it). Also the smashed melon's bits for its particles (rind and
 * flesh: red, or pink for the blue one).
 *
 * Usage: java tools/Watermelon.java src/main/resources
 */
public class Watermelon {

    /** Its colours (OMORI's): outline/bottom, stem light, stem dark, rind, stripes, flesh. */
    record Kind(String id, int outline, int stemLight, int stemDark, int rind, int stripe, int flesh) {
    }

    static final Kind[] KINDS = {
            new Kind("watermelon", 0x35541B, 0xFFE69A, 0xBEA044, 0xABFF8E, 0x92D457, 0xFF5E55),
            new Kind("charm_watermelon", 0x00256F, 0x9AFFF3, 0x03FFE1, 0x6CFDFF, 0x09B2FF, 0xFF55DD),
    };

    static final int N = 24;
    /** Colour indices into the palette. */
    static final int OUTLINE = 0, STEM_LIGHT = 1, STEM_DARK = 2, RIND = 3, STRIPE = 4;

    public static void main(String[] args) throws Exception {
        Path res = Path.of(args[0]).resolve("assets/omori");
        for (Kind kind : KINDS) {
            int[][][] voxels = voxels();
            palette(kind, res.resolve("textures/block/" + kind.id + ".png"));
            particles(kind, res.resolve("textures/block/" + kind.id + "_particle.png"));
            Files.writeString(res.resolve("models/block/" + kind.id + ".json"), model(kind, voxels));
            // (Taller than a block: smaller in a slot, in the hand, on the ground, to fit as a block does; then a fifth
            // bigger, as the user wanted them.)
            Files.writeString(res.resolve("models/item/" + kind.id + ".json"), "{\n  \"parent\": \"omori:block/" + kind.id + "\",\n"
                    + "  \"display\": {\n"
                    + "    \"gui\": {\"rotation\": [30, 225, 0], \"translation\": [0, -2, 0], \"scale\": [0.576, 0.576, 0.576]},\n"
                    + "    \"ground\": {\"rotation\": [0, 0, 0], \"translation\": [0, 3, 0], \"scale\": [0.24, 0.24, 0.24]},\n"
                    + "    \"fixed\": {\"rotation\": [0, 0, 0], \"translation\": [0, -2, 0], \"scale\": [0.48, 0.48, 0.48]},\n"
                    + "    \"thirdperson_righthand\": {\"rotation\": [75, 45, 0], \"translation\": [0, 2, 0], \"scale\": [0.336, 0.336, 0.336]},\n"
                    + "    \"firstperson_righthand\": {\"rotation\": [0, 45, 0], \"translation\": [0, -1, 0], \"scale\": [0.36, 0.36, 0.36]},\n"
                    + "    \"firstperson_lefthand\": {\"rotation\": [0, 225, 0], \"translation\": [0, -1, 0], \"scale\": [0.36, 0.36, 0.36]}\n"
                    + "  }\n}\n");
            // OMORI's four stages of it (the first its plain id): all alike.
            for (int stage = 1; stage <= 4; stage++) {
                String id = stage == 1 ? kind.id : kind.id + "_" + stage;
                Files.writeString(res.resolve("blockstates/" + id + ".json"),
                        "{\n  \"variants\": {\n    \"\": { \"model\": \"omori:block/" + kind.id + "\" }\n  }\n}\n");
                if (stage > 1) {
                    Files.writeString(res.resolve("models/item/" + id + ".json"), "{\n  \"parent\": \"omori:item/" + kind.id + "\"\n}\n");
                }
            }
            System.out.println(kind.id + ": written");
        }
    }

    /** The melon: -1 empty, else a colour index. */
    static int[][][] voxels() {
        int[][][] v = new int[N][N][N];
        double cx = 8, cy = 9, cz = 8, rx = 7, ry = 9, rz = 7;
        for (int x = 0; x < N; x++) for (int y = 0; y < N; y++) for (int z = 0; z < N; z++) {
            double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry, dz = (z + 0.5 - cz) / rz;
            if (dx * dx + dy * dy + dz * dz > 1) {
                v[x][y][z] = -1;
                continue;
            }
            // Stripes from top to bottom, 8 round it, their edges wavy.
            double turn = Math.atan2(z + 0.5 - cz, x + 0.5 - cx) / (2 * Math.PI) * 8;
            double wave = 0.09 * Math.sin((y + 0.5) / 18 * Math.PI * 2.4 + Math.floor(turn) * 1.7);
            double f = turn + wave - Math.floor(turn + wave);
            v[x][y][z] = y == 0 ? OUTLINE : f < 0.42 ? STRIPE : RIND;
        }
        // Its stem, leaning as drawn, dark where it goes in.
        v[8][17][7] = OUTLINE;
        v[8][18][7] = STEM_DARK;
        v[8][19][7] = STEM_LIGHT;
        v[7][20][7] = STEM_LIGHT;
        return v;
    }

    static int color(Kind k, int index) {
        return switch (index) {
            case OUTLINE -> k.outline;
            case STEM_LIGHT -> k.stemLight;
            case STEM_DARK -> k.stemDark;
            case RIND -> k.rind;
            default -> k.stripe;
        };
    }

    /** Each colour in its own 4 x 4 texels. */
    static void palette(Kind k, Path out) throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int c = 0; c < 5; c++) {
            for (int y = 0; y < 4; y++) for (int x = 0; x < 4; x++) {
                img.setRGB(4 * (c % 4) + x, 4 * (c / 4) + y, 0xFF000000 | color(k, c));
            }
        }
        Files.createDirectories(out.getParent());
        ImageIO.write(img, "png", out.toFile());
    }

    /** Smashed bits: flesh, rind and its stripes, the dark of its outline. */
    static void particles(Kind k, Path out) throws Exception {
        BufferedImage img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        java.util.Random r = new java.util.Random(k.id.hashCode());
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            double roll = r.nextDouble();
            // (Rind round the edges, flesh in the middle.)
            boolean edge = x < 3 || y < 3 || x > 12 || y > 12;
            int c = edge ? (roll < 0.55 ? k.rind : roll < 0.85 ? k.stripe : k.outline) : (roll < 0.85 ? k.flesh : roll < 0.95 ? darker(k.flesh) : k.outline);
            img.setRGB(x, y, 0xFF000000 | c);
        }
        ImageIO.write(img, "png", out.toFile());
    }

    static int darker(int c) {
        return ((c >> 16 & 255) * 4 / 5) << 16 | ((c >> 8 & 255) * 4 / 5) << 8 | (c & 255) * 4 / 5;
    }

    /** The faces seen, merged greedily per side and colour: one flat element each. */
    static String model(Kind k, int[][][] v) {
        List<String> elements = new ArrayList<>();
        // Sides: axis (0 x, 1 y, 2 z), sign, face name.
        Object[][] sides = {{0, 1, "east"}, {0, -1, "west"}, {1, 1, "up"}, {1, -1, "down"}, {2, 1, "south"}, {2, -1, "north"}};
        for (Object[] side : sides) {
            int axis = (int) side[0], sign = (int) side[1];
            String face = (String) side[2];
            int ua = (axis + 1) % 3, va = (axis + 2) % 3;
            for (int s = 0; s < N; s++) {
                // The colours of the faces seen on this slice (-1: none).
                int[][] mask = new int[N][N];
                for (int u = 0; u < N; u++) for (int w = 0; w < N; w++) {
                    int[] p = new int[3];
                    p[axis] = s;
                    p[ua] = u;
                    p[va] = w;
                    int c = v[p[0]][p[1]][p[2]];
                    int[] q = p.clone();
                    q[axis] += sign;
                    boolean open = q[axis] < 0 || q[axis] >= N || v[q[0]][q[1]][q[2]] < 0;
                    mask[u][w] = c >= 0 && open ? c : -1;
                }
                boolean[][] used = new boolean[N][N];
                for (int u = 0; u < N; u++) for (int w = 0; w < N; w++) {
                    int c = mask[u][w];
                    if (c < 0 || used[u][w]) continue;
                    int du = 1;
                    while (u + du < N && mask[u + du][w] == c && !used[u + du][w]) du++;
                    int dw = 1;
                    grow:
                    while (w + dw < N) {
                        for (int i = 0; i < du; i++) if (mask[u + i][w + dw] != c || used[u + i][w + dw]) break grow;
                        dw++;
                    }
                    for (int i = 0; i < du; i++) for (int j = 0; j < dw; j++) used[u + i][w + j] = true;
                    double[] from = new double[3], to = new double[3];
                    from[axis] = to[axis] = sign > 0 ? s + 1 : s;
                    from[ua] = u;
                    to[ua] = u + du;
                    from[va] = w;
                    to[va] = w + dw;
                    double pu = 4 * (c % 4) + 1.5, pv = 4 * (c / 4) + 1.5;
                    String cull = axis == 1 && sign < 0 && s == 0 ? ", \"cullface\": \"down\"" : "";
                    elements.add(String.format(java.util.Locale.ROOT,
                            "    {\"from\": [%s, %s, %s], \"to\": [%s, %s, %s], \"faces\": {\"%s\": {\"uv\": [%s, %s, %s, %s], \"texture\": \"#palette\"%s}}}",
                            n(from[0]), n(from[1]), n(from[2]), n(to[0]), n(to[1]), n(to[2]), face, n(pu), n(pv), n(pu + 1), n(pv + 1), cull));
                }
            }
        }
        System.out.println(k.id + ": " + elements.size() + " faces");
        return "{\n  \"parent\": \"block/block\",\n  \"textures\": {\n    \"palette\": \"omori:block/" + k.id + "\",\n    \"particle\": \"omori:block/"
                + k.id + "_particle\"\n  },\n  \"elements\": [\n" + String.join(",\n", elements) + "\n  ]\n}\n";
    }

    static String n(double d) {
        return d == Math.rint(d) ? String.valueOf((long) d) : String.valueOf(d);
    }
}
