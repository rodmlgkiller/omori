import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * TV GIRL walking, as OMORI and its friends walk (RPG Maker's character sheet, as OMORI's img/characters: AUBREY's in
 * DW_AUBREY.png the model for the steps): a row for each way she faces (down, left, right, up), three frames across (a
 * step, standing, the other step), played 0 1 2 1. Made from the user's sprite of her standing
 * (textures/entity/tv_house/tv_girl/idle.png: 64 x 64, its art 32 x 32 drawn twice as big):
 * <ul>
 * <li>down: standing as drawn; stepping, her body a pixel lower (her dress whole), a foot up, her arms (the thin dark
 * ones from her television's corners down to her hands, apart from her dress) swinging: one hand up and out, the other
 * down;</li>
 * <li>up: her back: her bow as from the front, the back of her television (its casing, vents across it), the back of her
 * dress; stepping as down;</li>
 * <li>left: side on, her television as OMORI draws her side on (DW_OT_tvgirl_sit.png: dark, its screen's light edge in
 * front, its back lighter), her bow from the side; her dress, the arm nearer (as thick as hers, its hand) hanging, swung
 * back, swung forward; her legs together or apart;</li>
 * <li>right: left, mirrored.</li>
 * </ul>
 * Writes the sheet (192 x 256): its frame for down standing is her sprite as it is.
 * args: idle.png walk.png
 */
public class TvGirlWalk {

    static final int ART = 32;
    /** Her colours (as drawn: the sprite's own, a little noisy, settled on these); her side's (OMORI's). */
    static final int OUTLINE = 0xFF6C0EFF, PINK = 0xFFFF75D6, YELLOW = 0xFFFFEF99, BLUE = 0xFFA6C0FD, WHITE = 0xFFFFFFFF,
            LIGHT_PINK = 0xFFFFD7FF, GREY = 0xFFEFE7F8, SIDE_BACK = 0xFF5E81D5, SIDE_SHADE = 0xFF6732F2;
    /**
     * Her arms seen from the front (x, y of her art): the left one (as seen) from her television's corner down to her hand;
     * the right one, its mirror. Swung up (its hand up a pixel, out a pixel) or down (its hand down a pixel).
     */
    static final int[][] ARM = {{7, 19}, {8, 19}, {6, 20}, {7, 20}, {6, 21}, {7, 21}, {4, 22}, {5, 22}, {6, 22}, {4, 23}, {5, 23}};
    static final int[][] ARM_UP = {{7, 19}, {8, 19}, {6, 20}, {7, 20}, {6, 21}, {7, 21}, {3, 21}, {4, 21}, {5, 21}, {3, 22}, {4, 22}};
    static final int[][] ARM_DOWN = {{7, 19}, {8, 19}, {6, 20}, {7, 20}, {6, 21}, {7, 21}, {5, 22}, {6, 22}, {4, 23}, {5, 23}, {6, 23},
            {4, 24}, {5, 24}};

    public static void main(String[] a) throws Exception {
        BufferedImage idle = ImageIO.read(new File(a[0]));
        int[][] stand = new int[ART][ART];
        for (int y = 0; y < ART; y++) {
            for (int x = 0; x < ART; x++) {
                stand[y][x] = idle.getRGB(2 * x, 2 * y);
            }
        }
        int[][] back = back(stand);
        int[][][] left = side();
        int[][][][] rows = {
                {step(stand, true), stand, step(stand, false)},
                left,
                {mirror(left[0]), mirror(left[1]), mirror(left[2])},
                {step(back, false), back, step(back, true)}};
        BufferedImage out = new BufferedImage(3 * 2 * ART, 4 * 2 * ART, BufferedImage.TYPE_INT_ARGB);
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 3; c++) {
                for (int y = 0; y < 2 * ART; y++) {
                    for (int x = 0; x < 2 * ART; x++) {
                        // (Down standing: her sprite itself, pixel for pixel.)
                        int colour = r == 0 && c == 1 ? idle.getRGB(x, y) : rows[r][c][y / 2][x / 2];
                        out.setRGB(c * 2 * ART + x, r * 2 * ART + y, colour);
                    }
                }
            }
        }
        ImageIO.write(out, "png", new File(a[1]));
    }

    /**
     * A step (front or back): one foot up (the left one seen: {@code leftUp}); her arms swinging (the left one up and the
     * right one down then, else the other way); all over her legs a pixel lower (her dress whole, its hem on her shorts).
     */
    static int[][] step(int[][] art, boolean leftUp) {
        // Her arms as they swing (her colour for them: her art's own at its shoulder).
        int[][] upper = copy(art);
        int arm = art[ARM[0][1]][ARM[0][0]];
        for (int[] p : ARM) {
            upper[p[1]][p[0]] = 0;
            upper[p[1]][ART - 1 - p[0]] = 0;
        }
        for (int[] p : leftUp ? ARM_UP : ARM_DOWN) {
            upper[p[1]][p[0]] = arm;
        }
        for (int[] p : leftUp ? ARM_DOWN : ARM_UP) {
            upper[p[1]][ART - 1 - p[0]] = arm;
        }
        int[][] out = new int[ART][ART];
        // Her shorts and legs where they stand (the foot up, a pixel up).
        for (int y = 25; y < ART; y++) {
            for (int x = 0; x < ART; x++) {
                if (art[y][x] != 0) {
                    out[y >= 28 && x < ART / 2 == leftUp ? y - 1 : y][x] = art[y][x];
                }
            }
        }
        // Her head, arms and dress a pixel lower over them.
        for (int y = 0; y < 25; y++) {
            for (int x = 0; x < ART; x++) {
                if (upper[y][x] != 0) {
                    out[y + 1][x] = upper[y][x];
                }
            }
        }
        return out;
    }

    /** Her back: her bow as it is; her television's back (its casing, vents across it); the back of her dress. */
    static int[][] back(int[][] front) {
        int[][] out = copy(front);
        // The television: outlined, its casing all over, three vents across, a plate low on it.
        for (int y = 7; y <= 17; y++) {
            for (int x = 7; x <= 24; x++) {
                out[y][x] = BLUE;
            }
        }
        for (int y : new int[]{9, 11, 13}) {
            for (int x = 10; x <= 21; x++) {
                out[y][x] = OUTLINE;
            }
        }
        for (int x = 13; x <= 18; x++) {
            out[15][x] = OUTLINE;
        }
        // Her dress from behind, made as from the front (between her arms, untouched): her sleeves at its sides (their
        // grey puffs, their pink trim) apart from it as they are there; the back of its collar; its back plain, a little
        // bow at her waist; its light pink hem.
        String[] dress = {
                "O..OWWWWWWWWO..O",
                "..OWKWWWWWWKWO..",
                ".OGGOWWWWWWOGGO.",
                ".OPOWWWPPWWWOPO.",
                "OWWOWWPPPPWWOWWO",
                "OWWOKKKKKKKKOWWO"};
        stamp(out, dress, 8, 19, true);
        return out;
    }

    /**
     * Her side, facing left: her television as OMORI draws it side on (its screen's light edge in front, its side dark,
     * its back lighter, two light lines low on it), her bow from the side over its front; her dress (its collar's pink in
     * front); the arm nearer, as thick as hers, down from under her television to her hand: swung back, hanging, swung
     * forward; her legs apart, together, apart. Stepping, all over her legs a pixel lower (as OMORI's).
     */
    static int[][][] side() {
        // (Her middle where it is from the front, so she doesn't turn aside; S/V her television's back, lighter.)
        String[] head = {
                "................................",
                "...............OO...............",
                "..............OPPO..............",
                "............OOYPYO..............",
                ".........OO.OPPPPO..............",
                ".........OPOPYPYPO..............",
                ".........OOOOOOOOOO.............",
                ".........OBBOOOOOOOOO...........",
                ".........OBBOOOOOOOSVO..........",
                ".........OBBOOOOOOOSVSO.........",
                ".........OBBOOOOOOOSVVO.........",
                ".........OBBOOOOOOOSVSO.........",
                ".........OBBOOOOOOOSVVO.........",
                ".........OBBOOOOOOOSVSO.........",
                ".........OBBOOOOOOOSVVO.........",
                ".........OBBOBBBBBOSVSO.........",
                ".........OBBOOOOOOOSVOO.........",
                ".........OBBOBBBBBOOOO..........",
                ".........OOOOOOOOOO............."};
        // Below her head: her dress, its collar's pink in front (the same for every frame).
        String[] dress = {
                "............OPWWWO..............",
                "...........OPPWWWWO.............",
                "...........OWPWWWWO.............",
                "..........OWWWWWWWWO............",
                "..........OWWWWWWWWO............",
                "..........OKKKKKKKKO............",
                "...........OOOOOOOO............."};
        // The arm nearer (x, y from her shoulder under her television), two pixels thick, its hand: swung back (behind her
        // dress), hanging, swung forward (before it).
        int[][][] arms = {
                {{15, 19}, {16, 19}, {16, 20}, {17, 20}, {17, 21}, {18, 21}, {18, 22}, {19, 22}, {19, 23}, {20, 23}, {19, 24}, {20, 24}},
                {{15, 19}, {16, 19}, {15, 20}, {16, 20}, {15, 21}, {16, 21}, {15, 22}, {16, 22}, {14, 23}, {15, 23}, {16, 23}, {15, 24}},
                {{15, 19}, {16, 19}, {14, 20}, {15, 20}, {13, 21}, {14, 21}, {12, 22}, {13, 22}, {10, 23}, {11, 23}, {12, 23}, {10, 24},
                        {11, 24}}};
        // Her shorts and legs: apart (the front one forward), together, apart (the back one's heel up).
        String[][] legs = {
                {"............OOOOOO..............",
                        "...........OOO..OOO.............",
                        "..........OWWO..OWWO............",
                        "..........OOOO..OOOO............",
                        ".........OPOOO...OOPO...........",
                        "..........OOO.....OO............"},
                {"............OOOOOO..............",
                        ".............OOOO...............",
                        ".............OWWO...............",
                        ".............OOOO...............",
                        "............OPOOO...............",
                        ".............OOO................"},
                {"............OOOOOO..............",
                        "...........OOO..OOO.............",
                        "..........OWWO..OWWO............",
                        "..........OOOO..OOOO............",
                        ".........OPOOO..OOOPO...........",
                        "..........OOO...OOO............."}};
        int[][][] frames = new int[3][][];
        for (int f = 0; f < 3; f++) {
            int[][] art = new int[ART][ART];
            int dip = f == 1 ? 0 : 1;
            stamp(art, legs[f], 0, 26, false);
            stamp(art, head, 0, dip, false);
            stamp(art, dress, 0, 19 + dip, false);
            for (int[] p : arms[f]) {
                art[p[1] + dip][p[0]] = OUTLINE;
            }
            frames[f] = art;
        }
        return frames;
    }

    /**
     * Letters onto the art from (x0, y0): O P Y B W K G her colours, S V her television's back side on, '.' clear (left as
     * it is, unless {@code clear}).
     */
    static void stamp(int[][] art, String[] rows, int x0, int y0, boolean clear) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                int y = y0 + r, x = x0 + c;
                if (y < 0 || y >= ART || x < 0 || x >= ART) {
                    continue;
                }
                int colour = switch (rows[r].charAt(c)) {
                    case 'O' -> OUTLINE;
                    case 'P' -> PINK;
                    case 'Y' -> YELLOW;
                    case 'B' -> BLUE;
                    case 'W' -> WHITE;
                    case 'K' -> LIGHT_PINK;
                    case 'G' -> GREY;
                    case 'S' -> SIDE_BACK;
                    case 'V' -> SIDE_SHADE;
                    default -> 0;
                };
                if (colour != 0 || clear) {
                    art[y][x] = colour;
                }
            }
        }
    }

    static int[][] mirror(int[][] art) {
        int[][] out = new int[ART][ART];
        for (int y = 0; y < ART; y++) {
            for (int x = 0; x < ART; x++) {
                out[y][ART - 1 - x] = art[y][x];
            }
        }
        return out;
    }

    static int[][] copy(int[][] art) {
        int[][] out = new int[ART][];
        for (int y = 0; y < ART; y++) {
            out[y] = art[y].clone();
        }
        return out;
    }
}
