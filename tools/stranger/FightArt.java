import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * The pictures of STRANGER's fight, drawn by us: the wilted vines' skin and their thorns, the cacti's skin and their
 * spines, and a white square (the red thread and marks, tinted); the GLADIUS's pink gladioli, the ROSE's blue roses
 * and their stems. Run from the repository's root:
 * java tools/stranger/FightArt.java
 * <p>
 * And the second phase's: all of it dried up.
 */
public class FightArt {

    static final String TEXTURES = "src/main/resources/assets/omori/textures/";

    public static void main(String[] args) throws Exception {
        write(vine(), "effect/wilted_vine.png");
        write(thorn(), "effect/wilted_thorn.png");
        write(cactus(), "entity/stranger_cactus.png");
        write(spine(), "entity/stranger_cactus_spine.png");
        BufferedImage white = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                white.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        write(white, "effect/white.png");
        write(gladiusStem(), "effect/gladius_stem.png");
        write(gladiusLeaf(), "effect/gladius_leaf.png");
        write(gladiusPetal(), "effect/gladius_petal.png");
        write(gladiusBud(), "effect/gladius_bud.png");
        write(roseStem(), "effect/rose_stem.png");
        write(roseLeaf(), "effect/rose_leaf.png");
        write(roseHead(), "effect/rose_head.png");
        write(rosePetal(), "effect/rose_petal.png");
        write(tulipStem(), "effect/tulip_stem.png");
        write(tulipLeaf(), "effect/tulip_leaf.png");
        write(tulipPetal(), "effect/tulip_petal.png");

        // STRANGER's second phase: the same, dried up.
        write(dryVine(), "effect/dry_vine.png");
        write(dryThorn(), "effect/dry_thorn.png");
        write(dryLeaf(), "effect/dry_leaf.png");
        write(dryCactus(), "entity/stranger_cactus_dry.png");
        write(drySpine(), "entity/stranger_cactus_spine_dry.png");
        write(dried(gladiusStem(), STRAW, 3, 0, 0), "effect/dry_gladius_stem.png");
        write(dried(gladiusLeaf(), BROWN, 4, 3, 0.3), "effect/dry_gladius_leaf.png");
        write(dried(gladiusPetal(), MAUVE, 5, 2, 0.45), "effect/dry_gladius_petal.png");
        write(dried(gladiusBud(), MAUVE, 6, 0, 0), "effect/dry_gladius_bud.png");
        write(dried(roseStem(), STRAW, 7, 0, 0), "effect/dry_rose_stem.png");

        write(dried(roseHead(), SLATE, 8, 5, 0.4), "effect/dry_rose_head.png");
        write(dried(rosePetal(), SLATE, 9, 2, 0.5), "effect/dry_rose_petal.png");
        write(dried(tulipStem(), STRAW, 10, 0, 0), "effect/dry_tulip_stem.png");
        write(dried(tulipLeaf(), BROWN, 11, 3, 0.2), "effect/dry_tulip_leaf.png");
        write(dried(tulipPetal(), IVORY, 12, 2, 0.35), "effect/dry_tulip_petal.png");

        // Its SUNFLOWERS, and the same dried: black.
        write(sunflowerStem(), "effect/sunflower_stem.png");
        write(sunflowerLeaf(), "effect/sunflower_leaf.png");
        write(sunflowerPetal(), "effect/sunflower_petal.png");
        write(sunflowerSeeds(), "effect/sunflower_seeds.png");
        write(dried(sunflowerStem(), BLACKSTEM, 13, 0, 0), "effect/dry_sunflower_stem.png");
        write(dried(sunflowerLeaf(), BLACKLEAF, 14, 4, 0.35), "effect/dry_sunflower_leaf.png");
        write(dried(sunflowerPetal(), BLACKPETAL, 15, 1, 0.4), "effect/dry_sunflower_petal.png");
        write(dried(sunflowerSeeds(), BLACKSEEDS, 16, 0, 0), "effect/dry_sunflower_seeds.png");
    }

    // ---------------------------------------------------------------- DRY (the second phase: all of it withered)

    /** Colours of dead things, darkest first. */
    static final int[] STRAW = {0xFF2E2416, 0xFF5A482A, 0xFF84693C, 0xFFA8905C, 0xFFC8B47E},
            BROWN = {0xFF241A12, 0xFF452E1C, 0xFF65452A, 0xFF86603A, 0xFFA8835A},
            MAUVE = {0xFF1C1010, 0xFF33201E, 0xFF52332F, 0xFF6C473B, 0xFF8A6448},
            BARK = {0xFF1E1812, 0xFF3A2E22, 0xFF55432F, 0xFF6B5540, 0xFF94816A},
            SLATE = {0xFF161821, 0xFF2B3045, 0xFF4A5270, 0xFF6B6F80, 0xFF8F7F66},
            IVORY = {0xFF2C2418, 0xFF5C4C30, 0xFF8D7A52, 0xFFB9A77F, 0xFFD8CCA8},
            // (Its sunflowers', black (the user's "seran negros"), a grey left in their lights so they read on the stage.)
            BLACKSTEM = {0xFF030303, 0xFF0B0B0C, 0xFF141416, 0xFF202023, 0xFF2F2F33},
            BLACKLEAF = {0xFF030303, 0xFF09090A, 0xFF111113, 0xFF1B1B1E, 0xFF29292D},
            BLACKPETAL = {0xFF040404, 0xFF0C0C0D, 0xFF161618, 0xFF242427, 0xFF38383E},
            BLACKSEEDS = {0xFF000000, 0xFF060606, 0xFF0C0C0D, 0xFF151517, 0xFF232326};

    /**
     * A drawing of ours dried: its lights and darks in {@code ramp}'s colours, flecked, {@code holes} eaten out of it and
     * its edges ragged ({@code torn}: how much). Its black lines stay.
     */
    static BufferedImage dried(BufferedImage source, int[] ramp, long seed, int holes, double torn) {
        int w = source.getWidth(), h = source.getHeight();
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(seed);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int colour = source.getRGB(x, y);
                if (colour >>> 24 == 0) {
                    continue;
                }
                int light = ((colour >> 16 & 255) * 3 + (colour >> 8 & 255) * 6 + (colour & 255)) / 10;
                if (light < 16) {
                    picture.setRGB(x, y, colour);
                    continue;
                }
                int step = Math.min(ramp.length - 1, light * ramp.length / 210);
                int roll = random.nextInt(14);
                if (roll == 0) {
                    step = Math.max(0, step - 1);
                } else if (roll == 1) {
                    step = Math.min(ramp.length - 1, step + 1);
                } else if (roll == 2) {
                    step = 1;
                }
                picture.setRGB(x, y, ramp[step]);
            }
        }
        // Ragged at its edges.
        boolean[][] edge = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                edge[y][x] = picture.getRGB(x, y) >>> 24 != 0 && (x > 0 && picture.getRGB(x - 1, y) >>> 24 == 0
                        || x < w - 1 && picture.getRGB(x + 1, y) >>> 24 == 0 || y > 0 && picture.getRGB(x, y - 1) >>> 24 == 0);
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (edge[y][x] && random.nextDouble() < torn) {
                    picture.setRGB(x, y, 0);
                }
            }
        }
        // Holes eaten out of it, ringed darker.
        for (int i = 0; i < holes; i++) {
            int cx = 3 + random.nextInt(Math.max(1, w - 6)), cy = 3 + random.nextInt(Math.max(1, h - 6));
            double r = 0.8 + random.nextDouble();
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    double far = Math.hypot(x - cx, y - cy);
                    if (far <= r) {
                        picture.setRGB(x, y, 0);
                    } else if (far <= r + 1 && picture.getRGB(x, y) >>> 24 != 0) {
                        picture.setRGB(x, y, ramp[0]);
                    }
                }
            }
        }
        return picture;
    }

    /** A vine dried: pale fibres split by dark cracks, a strip peeling here and there. */
    static BufferedImage dryVine() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(41);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 5 == 0 ? rgb(92, 74, 56) : x % 5 == 2 ? rgb(168, 148, 112) : rgb(132, 112, 84);
                int roll = random.nextInt(16);
                if (roll == 0) {
                    colour = rgb(196, 180, 146);
                } else if (roll < 3) {
                    colour = rgb(112, 90, 66);
                }
                picture.setRGB(x, y, colour);
            }
        }
        // Cracks going along it, zigzag.
        for (int c = 0; c < 4; c++) {
            int x = 1 + c * 4;
            for (int y = 0; y < 16; y++) {
                picture.setRGB(Math.floorMod(x, 16), y, rgb(44, 32, 24));
                if (random.nextInt(3) == 0) {
                    x += random.nextBoolean() ? 1 : -1;
                }
            }
        }
        return picture;
    }

    /** A thorn dried: longer and thinner, bone all but its foot. */
    static BufferedImage dryThorn() {
        String[] shape = {
                "...#....",
                "...#....",
                "...#o...",
                "..#oo#..",
                "..#oo#..",
                "..#o+#..",
                ".#o++m#.",
                "#mmmmmm#"};
        return drawn(shape, new char[]{'#', 'o', '+', 'm'}, new int[]{rgb(58, 46, 34), rgb(244, 238, 220), rgb(206, 194, 164),
                rgb(128, 108, 82)});
    }

    /** A leaf dried: curled and torn, holed, its veins pale. */
    static BufferedImage dryLeaf() {
        String[] shape = {
                ".......##.......",
                "......#oo#......",
                ".....#ooo#......",
                "....#oo|oo#.#...",
                "...#o..|oooo#...",
                "..#oo\\.|o/o#....",
                "...#oo\\|/..#....",
                "..#oooo|o..o#...",
                "...#o.\\|o/ooo#..",
                "....#o\\|/oo##...",
                "..##ooo|oooo#...",
                "...#ooo|o.##....",
                "....#oo|oo#.....",
                ".....#.|##......",
                ".......|........",
                "......|........."};
        return drawn(shape, new char[]{'#', 'o', '|', '\\', '/'}, new int[]{rgb(52, 34, 20), rgb(134, 96, 54), rgb(190, 160, 104),
                rgb(166, 132, 82), rgb(166, 132, 82)});
    }

    /** A cactus dried: its husk tan and split, ribs sunken dark, grey tufts, rot here and there. */
    static BufferedImage dryCactus() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(52);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int k = x % 4;
                int colour = k == 0 ? rgb(68, 50, 32) : k == 1 ? rgb(170, 144, 96) : k == 2 ? rgb(142, 116, 76) : rgb(108, 86, 56);
                if (random.nextInt(7) == 0) {
                    colour = shade(colour, 0.72);
                }
                if (k == 1 && (y + x / 4 * 2) % 5 == 1) {
                    colour = rgb(214, 208, 190);
                }
                picture.setRGB(x, y, colour);
            }
        }
        // Splits across it.
        for (int c = 0; c < 3; c++) {
            int y = 2 + c * 5 + random.nextInt(2);
            for (int x = random.nextInt(6), end = x + 5 + random.nextInt(6); x < end && x < 16; x++) {
                picture.setRGB(x, y, rgb(40, 28, 18));
                if (random.nextInt(3) == 0) {
                    y = Math.max(0, Math.min(15, y + (random.nextBoolean() ? 1 : -1)));
                }
            }
        }
        return picture;
    }

    /** Its needles dried: long, bone white, brittle. */
    static BufferedImage drySpine() {
        String[] shape = {
                "#...#..#",
                "#..#...#",
                ".#.#..#.",
                ".#.#.#..",
                "..##.#..",
                "...o#...",
                "...oo...",
                "..mmmm.."};
        return drawn(shape, new char[]{'#', 'o', 'm'}, new int[]{rgb(246, 242, 228), rgb(214, 200, 168), rgb(116, 96, 68)});
    }


    // ---------------------------------------------------------------- SUNFLOWER

    /** A sunflower's stem: a rough green, darker at its edges, flecked with its hairs. */
    static BufferedImage sunflowerStem() {
        BufferedImage picture = new BufferedImage(8, 16, BufferedImage.TYPE_INT_ARGB);
        int[] column = {rgb(20, 44, 16), rgb(56, 104, 36), rgb(86, 142, 48), rgb(112, 166, 62), rgb(92, 148, 52), rgb(74, 126, 42),
                rgb(54, 100, 34), rgb(20, 44, 16)};
        Random random = new Random(61);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 8; x++) {
                int colour = column[x];
                if (x > 0 && x < 7 && random.nextInt(8) == 0) {
                    colour = random.nextBoolean() ? rgb(150, 190, 110) : shade(colour, 0.7);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A broad heart of a leaf, its point up: its midrib and side veins pale, lined. */
    static BufferedImage sunflowerLeaf() {
        int w = 20, h = 24;
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            double up = 1 - (y + 0.5) / h;
            // (Two lobes at its foot, broad a third up, drawn out to its point.)
            double half = up < 0.3 ? 6.0 + 3.6 * Math.sin(up / 0.3 * Math.PI / 2) : 9.6 * (1 - Math.pow((up - 0.3) / 0.7, 1.7));
            for (int x = 0; x < w; x++) {
                double off = Math.abs(x + 0.5 - 10);
                in[y][x] = off <= half && !(up < 0.1 && off < 1.6);
            }
        }
        return lined(in, (x, y) -> {
            double up = 1 - (y + 0.5) / h, off = x + 0.5 - 10;
            if (Math.abs(off) < 0.7 && up > 0.08 && up < 0.86) {
                return rgb(150, 190, 96);
            }
            // (Side veins going up and out from the midrib.)
            double vein = up * 24 - Math.abs(off) * 0.8;
            if (Math.abs(off) < 7 && up < 0.72 && Math.floorMod((int) Math.floor(vein), 5) == 0) {
                return rgb(120, 164, 70);
            }
            return off < 0 ? rgb(78, 136, 44) : rgb(62, 114, 36);
        });
    }

    /** One of its long petals, its point up: yellow, deeper gold at its foot, a crease down it, lined. */
    static BufferedImage sunflowerPetal() {
        int w = 10, h = 24;
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            double up = 1 - (y + 0.5) / h;
            double half = up < 0.5 ? 2.2 + 2.6 * Math.sin(up / 0.5 * Math.PI / 2) : 4.8 * (1 - Math.pow((up - 0.5) / 0.5, 1.4));
            for (int x = 0; x < w; x++) {
                in[y][x] = Math.abs(x + 0.5 - 5) <= half + 0.01;
            }
        }
        return lined(in, (x, y) -> {
            double up = 1 - (y + 0.5) / h, off = x + 0.5 - 5;
            if (Math.abs(off - 0.5) < 0.6 && up < 0.7) {
                return rgb(214, 148, 24);
            }
            return up < 0.2 ? rgb(206, 128, 18) : up < 0.45 ? rgb(240, 180, 28) : off < 0 ? rgb(252, 214, 50) : rgb(244, 196, 36);
        });
    }

    /**
     * Its round head of seeds: brown, darkest at its middle, each seed a fleck along a spiral, small gold florets round
     * it, lined; nothing outside the round.
     */
    static BufferedImage sunflowerSeeds() {
        int n = 32;
        BufferedImage picture = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
        double c = n / 2.0;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                double r = Math.hypot(x + 0.5 - c, y + 0.5 - c);
                if (r > c) {
                    continue;
                }
                int colour = r > c - 1.2 ? rgb(14, 10, 8) : r > c - 3.6 ? ((x + y * 3) % 4 < 2 ? rgb(214, 144, 20) : rgb(170, 100, 14))
                        : r > 5.5 ? rgb(92, 56, 26) : rgb(58, 34, 18);
                picture.setRGB(x, y, colour);
            }
        }
        for (int i = 1; i < 120; i++) {
            double a = i * 2.39996323, r = 1.05 * Math.sqrt(i);
            int x = (int) Math.floor(c + Math.cos(a) * r), y = (int) Math.floor(c + Math.sin(a) * r);
            if (r < c - 4 && x >= 0 && y >= 0 && x < n && y < n) {
                picture.setRGB(x, y, r < 5.5 ? rgb(108, 70, 34) : rgb(150, 100, 46));
                if (x + 1 < n) {
                    picture.setRGB(x + 1, y, rgb(34, 20, 10));
                }
            }
        }
        return picture;
    }


    // ---------------------------------------------------------------- TULIP (the white tulips)

    // Drawn as OMORI draws: white heads and dark leaves inside black lines (as STRANGER's TULIP in the Dreamer's mod,
    // white on black lines, its leaves dark grey), a thread of red and cyan along their edges.

    /** A tulip's stem: smooth grey, darker at its edges. */
    static BufferedImage tulipStem() {
        BufferedImage picture = new BufferedImage(8, 16, BufferedImage.TYPE_INT_ARGB);
        int[] column = {rgb(18, 18, 22), rgb(72, 72, 80), rgb(104, 104, 112), rgb(120, 120, 128), rgb(96, 96, 104), rgb(80, 80, 88),
                rgb(62, 62, 70), rgb(18, 18, 22)};
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 8; x++) {
                picture.setRGB(x, y, column[x]);
            }
        }
        return picture;
    }

    /** A long leaf, its point up, broad in its middle and curving to one side: grey, a pale midrib, lined. */
    static BufferedImage tulipLeaf() {
        int w = 16, h = 32;
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            double up = 1 - (y + 0.5) / h;
            double half = up < 0.45 ? 2.2 + 4.4 * Math.sin(up / 0.45 * Math.PI / 2) : 6.6 * (1 - Math.pow((up - 0.45) / 0.55, 1.6));
            double middle = 8 + 3.0 * up * up - 1.2;
            for (int x = 0; x < w; x++) {
                in[y][x] = Math.abs(x + 0.5 - middle) <= half;
            }
        }
        return lined(in, (x, y) -> {
            double up = 1 - (y + 0.5) / h, middle = 8 + 3.0 * up * up - 1.2;
            double off = x + 0.5 - middle;
            return Math.abs(off) < 0.6 && up < 0.8 ? rgb(138, 138, 148) : off < 0 ? rgb(94, 94, 104) : rgb(74, 74, 82);
        });
    }

    /** A petal of a tulip's cup, its pointed tip up: white, a little grey toward its foot, lined. */
    static BufferedImage tulipPetal() {
        int w = 16, h = 24;
        boolean[][] in = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            double up = 1 - (y + 0.5) / h;
            double half = up < 0.55 ? 3.6 + 4.2 * Math.sin(up / 0.55 * Math.PI / 2) : 7.8 * (1 - Math.pow((up - 0.55) / 0.45, 1.5));
            for (int x = 0; x < w; x++) {
                in[y][x] = Math.abs(x + 0.5 - 8) <= half;
            }
        }
        return lined(in, (x, y) -> {
            double up = 1 - (y + 0.5) / h, off = Math.abs(x + 0.5 - 8);
            if (up < 0.5 && off < 0.6) {
                return rgb(196, 194, 196);
            }
            return up < 0.18 ? rgb(176, 174, 178) : up < 0.34 ? rgb(214, 212, 214) : off > 4.6 ? rgb(226, 224, 226) : rgb(246, 244, 242);
        });
    }

    /** A colour for a pixel of the inside of a lined drawing. */
    interface Inside {
        int colour(int x, int y);
    }

    /** What is {@code in} coloured inside a black line, red at its left side and cyan at its right, a thread of each. */
    static BufferedImage lined(boolean[][] in, Inside inside) {
        int h = in.length, w = in[0].length;
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!in[y][x]) {
                    continue;
                }
                boolean left = x == 0 || !in[y][x - 1], right = x == w - 1 || !in[y][x + 1];
                boolean edge = left || right || y == 0 || !in[y - 1][x] || y == h - 1 || !in[y + 1][x];
                picture.setRGB(x, y, !edge ? inside.colour(x, y) : left ? rgb(52, 12, 18) : right ? rgb(8, 36, 44) : rgb(12, 12, 14));
            }
        }
        return picture;
    }


    // ---------------------------------------------------------------- GLADIUS (the pink gladioli)

    /** A gladiolus' stem: smooth green, a node's paler band every few rows (the boxes take its left columns). */
    static BufferedImage gladiusStem() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 3 == 0 ? rgb(52, 104, 52) : x % 3 == 1 ? rgb(84, 148, 70) : rgb(68, 126, 62);
                if (y % 6 == 5) {
                    colour = rgb(126, 170, 92);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A long sword of a leaf, its point up: a pale midrib, darker edges. */
    static BufferedImage gladiusLeaf() {
        int w = 16, h = 32;
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            double down = y / (double) (h - 1);
            double half = down < 0.65 ? 0.6 + 3.9 * Math.sin(down / 0.65 * Math.PI / 2) : 4.5 - (down - 0.65) * 4;
            for (int x = 0; x < w; x++) {
                double off = x - 7.5 - (down - 0.5) * 1.2;
                if (Math.abs(off) > half) {
                    continue;
                }
                int colour = Math.abs(off) > half - 1 ? rgb(40, 86, 44) : off < 0 ? rgb(74, 138, 66) : rgb(62, 120, 58);
                if (Math.abs(off) < 0.6) {
                    colour = rgb(130, 176, 96);
                }
                if (down < 0.12) {
                    colour = rgb(150, 160, 96);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A petal, its rim ruffled at the top, narrow at the bottom (its throat): pale pink rim, deeper toward the throat. */
    static BufferedImage gladiusPetal() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            double up = 1 - y / 15.0;
            double half = up > 0.8 ? 7.2 * Math.sqrt(Math.max(0, 1 - Math.pow((up - 0.8) / 0.22, 2))) : 2.2 + 5.0 * Math.pow(up / 0.8, 0.7);
            for (int x = 0; x < 16; x++) {
                double off = x - 7.5;
                boolean ruffle = up > 0.86 && (x % 4 == 1);
                if (Math.abs(off) > half || ruffle && up > 0.93) {
                    continue;
                }
                int colour = up > 0.75 || Math.abs(off) > half - 1.2 ? rgb(255, 184, 214) : up > 0.4 ? rgb(246, 128, 180) : rgb(214, 72, 140);
                if (Math.abs(off) < 0.6 && up < 0.7) {
                    colour = rgb(255, 214, 228);
                }
                if (up < 0.35 && (x == 6 || x == 9)) {
                    colour = rgb(150, 30, 92);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A gladiolus' bud and throat: folded pink, darker streaks (the boxes take its left columns). */
    static BufferedImage gladiusBud() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = x % 4 == 1 ? rgb(198, 66, 128) : y < 5 ? rgb(250, 164, 204) : y < 11 ? rgb(232, 110, 166) : rgb(166, 118, 96);
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    // ---------------------------------------------------------------- ROSE (the blue roses)

    /**
     * A rose's stem, its picture's width round a side of its blocks and over again along it: dark edges and a pale ridge,
     * ringed where a shoot grew, little prickles (pale points, rusty feet) and scars.
     */
    static BufferedImage roseStem() {
        int w = 8, h = 32;
        BufferedImage picture = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] column = {rgb(22, 48, 30), rgb(40, 80, 46), rgb(56, 104, 58), rgb(96, 148, 78), rgb(70, 122, 64), rgb(48, 92, 52),
                rgb(36, 72, 42), rgb(20, 42, 28)};
        Random random = new Random(12);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int colour = column[x];
                int roll = random.nextInt(9);
                if (roll == 0) {
                    colour = shade(colour, 0.7);
                } else if (roll == 1) {
                    colour = shade(colour, 1.22);
                }
                // A knuckle where a shoot grew, a dark line under it.
                if (y == 9 || y == 25) {
                    colour = shade(column[x], 1.45);
                } else if (y == 10 || y == 26) {
                    colour = shade(column[x], 0.55);
                }
                picture.setRGB(x, y, colour);
            }
        }
        // Prickles: a pale point over a rusty foot.
        int[][] prickles = {{1, 3}, {5, 15}, {2, 20}, {6, 30}};
        for (int[] p : prickles) {
            picture.setRGB(p[0], p[1], rgb(226, 206, 160));
            picture.setRGB(p[0], p[1] + 1, rgb(140, 74, 48));
            picture.setRGB(p[0] + 1, p[1] + 1, rgb(96, 50, 38));
        }
        // Old scars.
        int[][] scars = {{4, 5, 3}, {1, 13, 2}, {6, 21, 3}};
        for (int[] scar : scars) {
            for (int y = scar[1]; y < scar[1] + scar[2]; y++) {
                picture.setRGB(scar[0], y, rgb(104, 58, 46));
            }
        }
        return picture;
    }

    static int shade(int colour, double k) {
        return rgb(Math.min(255, (int) ((colour >> 16 & 255) * k)), Math.min(255, (int) ((colour >> 8 & 255) * k)),
                Math.min(255, (int) ((colour & 255) * k)));
    }

    /** A rose's leaf, its point up: toothed, veined. */
    static BufferedImage roseLeaf() {
        String[] shape = {
                ".......##.......",
                "......#oo#......",
                ".....#oooo#.....",
                "....#oo|ooo#....",
                "...#ooo|oooo#...",
                "..#oo\\o|o/oo#...",
                "...#oo\\|/ooo#...",
                "..#oooo|ooooo#..",
                "..#oo\\o|o/ooo#..",
                "...#oo\\|/ooo#...",
                "..#ooooo|oooo#..",
                "...#ooo|oooo#...",
                "....#oo|ooo#....",
                ".....##|##......",
                ".......|........",
                ".......|........"};
        return drawn(shape, new char[]{'#', 'o', '|', '\\', '/'}, new int[]{rgb(24, 56, 34), rgb(52, 104, 62), rgb(110, 150, 92),
                rgb(96, 136, 84), rgb(96, 136, 84)});
    }

    /** A blue rose from above: scalloped petals one within another, a swirl at its heart. */
    static BufferedImage roseHead() {
        int size = 32;
        BufferedImage picture = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        double[] radius = {15.6, 12.4, 9.2, 6.2};
        int[] petals = {5, 5, 4, 3};
        double[] turned = {0, 0.65, 1.3, 2.2};
        int[] light = {rgb(96, 148, 240), rgb(82, 130, 232), rgb(68, 108, 218), rgb(56, 88, 196)};
        int[] shade = {rgb(52, 96, 196), rgb(44, 80, 184), rgb(36, 64, 164), rgb(30, 50, 140)};
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = x - (size - 1) / 2.0, dy = y - (size - 1) / 2.0;
                double r = Math.hypot(dx, dy), angle = Math.atan2(dy, dx);
                for (int k = 0; k < radius.length; k++) {
                    double wave = Math.abs(Math.cos(petals[k] * (angle + turned[k]) / 2));
                    double rim = radius[k] * (0.86 + 0.14 * Math.sqrt(wave));
                    if (r > rim) {
                        break;
                    }
                    int colour = r > rim - 1.1 ? rgb(176, 208, 255) : r > rim - 2.6 ? light[k] : shade[k];
                    if (wave < 0.16 && r > radius[k] * 0.45) {
                        colour = rgb(24, 38, 112);
                    }
                    picture.setRGB(x, y, colour);
                }
                if (r < 4.2) {
                    // The swirl: an arm of light going in.
                    double swirl = ((angle + r * 1.5) % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
                    picture.setRGB(x, y, swirl < 2.0 ? rgb(120, 166, 250) : swirl < 2.8 ? rgb(176, 208, 255) : rgb(22, 34, 104));
                }
            }
        }
        return picture;
    }

    /** One of its petals, its wide rim up: pale at the rim, deep at the foot. */
    static BufferedImage rosePetal() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            double up = 1 - y / 15.0;
            double half = up > 0.6 ? 7.6 * Math.sqrt(Math.max(0, 1 - Math.pow((up - 0.6) / 0.42, 2))) : 3.0 + 4.6 * (up / 0.6);
            for (int x = 0; x < 16; x++) {
                double off = x - 7.5;
                if (Math.abs(off) > half || up > 0.93 && Math.abs(off) < 0.8) {
                    continue;
                }
                int colour = up > 0.8 || Math.abs(off) > half - 1.1 ? rgb(160, 196, 255) : up > 0.45 ? rgb(84, 132, 234)
                        : up > 0.2 ? rgb(56, 92, 204) : rgb(34, 56, 150);
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    static void write(BufferedImage picture, String path) throws Exception {
        File file = new File(TEXTURES + path);
        file.getParentFile().mkdirs();
        ImageIO.write(picture, "png", file);
        System.out.println("wrote " + file);
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** Dry, dark bark: long fibres, pale here and there, a few reddish scars. */
    static BufferedImage vine() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(27);
        int[] fibres = new int[16];
        for (int x = 0; x < 16; x++) {
            fibres[x] = x % 4 == 0 ? rgb(38, 30, 28) : x % 4 == 2 ? rgb(92, 76, 64) : rgb(62, 50, 44);
        }
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int colour = fibres[x];
                int roll = random.nextInt(20);
                if (roll == 0) {
                    colour = rgb(112, 94, 80);
                } else if (roll == 1) {
                    colour = rgb(96, 36, 34);
                } else if (roll < 5) {
                    colour = rgb(48, 38, 34);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A thorn pointing up: broad and dark at its foot, bone at its tip. */
    static BufferedImage thorn() {
        String[] shape = {
                "...##...",
                "...##...",
                "..#oo#..",
                "..#oo#..",
                "..#++#..",
                ".#++++#.",
                ".#mmmm#.",
                "#mmmmmm#"};
        return drawn(shape, new char[]{'#', 'o', '+', 'm'}, new int[]{rgb(42, 30, 28), rgb(232, 224, 204), rgb(178, 160, 140), rgb(108, 84, 72)});
    }

    /** Green, ribbed, the ribs set with pale tufts (areoles). */
    static BufferedImage cactus() {
        BufferedImage picture = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(20);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int k = x % 4;
                int colour = k == 0 ? rgb(34, 66, 44) : k == 1 ? rgb(70, 118, 74) : k == 2 ? rgb(56, 100, 62) : rgb(46, 84, 52);
                if (random.nextInt(9) == 0) {
                    colour = rgb(42, 80, 50);
                }
                if (k == 1 && (y + x / 4 * 2) % 5 == 1) {
                    colour = rgb(206, 208, 170);
                }
                picture.setRGB(x, y, colour);
            }
        }
        return picture;
    }

    /** A tuft of needles fanning out from the foot. */
    static BufferedImage spine() {
        String[] shape = {
                "#..#...#",
                ".#.#..#.",
                ".#.#..#.",
                "..#o.#..",
                "..#o#...",
                "...oo...",
                "...oo...",
                "..mmmm.."};
        return drawn(shape, new char[]{'#', 'o', 'm'}, new int[]{rgb(232, 228, 196), rgb(206, 198, 160), rgb(150, 138, 108)});
    }

    static BufferedImage drawn(String[] shape, char[] keys, int[] colours) {
        BufferedImage picture = new BufferedImage(shape[0].length(), shape.length, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < shape.length; y++) {
            for (int x = 0; x < shape[y].length(); x++) {
                for (int i = 0; i < keys.length; i++) {
                    if (shape[y].charAt(x) == keys[i]) {
                        picture.setRGB(x, y, colours[i]);
                    }
                }
            }
        }
        return picture;
    }
}
