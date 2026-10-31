import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * TV GIRL walking, as OMORI and its friends walk (RPG Maker's character sheet, as OMORI's img/characters): a row for each
 * way she faces (down, left, right, up), three frames across (a step, standing, the other step), played 0 1 2 1. Made
 * from the user's sprite of her standing (textures/entity/tv_house/tv_girl/idle.png: 64 x 64, its art 32 x 32 drawn
 * twice as big):
 * <ul>
 * <li>down: standing as drawn; stepping, her body a pixel lower, a foot up, her arms swinging (one hand up, the other
 * down);</li>
 * <li>up: her back: her bow as from the front, the back of her television (its casing, vents across it), the back of her
 * dress; stepping as down;</li>
 * <li>left: side on (drawn here in her colours): her television's side (its screen's edge in front, vents), her bow seen
 * from the side, her dress, the arm nearer swinging, her legs apart or together;</li>
 * <li>right: left, mirrored.</li>
 * </ul>
 * Writes the sheet (192 x 256): its frame for down standing is her sprite as it is.
 * args: idle.png walk.png
 */
public class TvGirlWalk {

    static final int ART = 32;
    /** Her colours (as drawn: the sprite's own, a little noisy, settled on these). */
    static final int OUTLINE = 0xFF6C0EFF, PINK = 0xFFFF75D6, YELLOW = 0xFFFFEF99, BLUE = 0xFFA6C0FD, WHITE = 0xFFFFFFFF,
            LIGHT_PINK = 0xFFFFD7FF, GREY = 0xFFEFE7F8;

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
     * A step (front or back): her body and head a pixel lower; one foot up (the left one seen: {@code leftUp}); her arms
     * swinging (the hand on the side of the foot up, up a pixel; the other down).
     */
    static int[][] step(int[][] art, boolean leftUp) {
        int[][] out = new int[ART][ART];
        // Her shorts and legs where they stand (the foot up, a pixel up).
        for (int y = 25; y < ART; y++) {
            for (int x = 0; x < ART; x++) {
                if (art[y][x] != 0) {
                    out[y >= 28 && x < ART / 2 == leftUp ? y - 1 : y][x] = art[y][x];
                }
            }
        }
        // Her head and dress a pixel lower over them (its hem on her shorts), her arms apart: swinging.
        for (int y = 0; y < 25; y++) {
            for (int x = 0; x < ART; x++) {
                if (art[y][x] == 0) {
                    continue;
                }
                boolean arm = y >= 19 && (x <= 8 || x >= 23);
                int to = y + 1 + (arm ? (x <= 8 == leftUp ? -1 : 1) : 0);
                if (to < ART) {
                    out[to][x] = art[y][x];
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
        // Her dress from behind: its collar, white down to its light pink hem, a little bow at her waist.
        String[] dress = {
                "O..OWWWWWWWWO..O",
                "..OWWWWWWWWWWO..",
                ".OGWWWWWWWWWWGO.",
                ".OWWWWWPPWWWWWO.",
                "OWWWWWPPPPWWWWWO",
                "OKKKKKKKKKKKKKKO"};
        stamp(out, dress, 8, 19, true);
        return out;
    }

    /**
     * Her side, facing left: her television side on (its screen's edge in front, outlined, its casing, vents), her bow seen
     * from the side; her dress; the arm nearer hanging or swinging; her legs together or apart. A step, standing, the other
     * step.
     */
    static int[][][] side() {
        // (Her middle where it is from the front, so she doesn't jump turning.)
        String[] head = {
                "................................",
                "...........OO....OO.............",
                "..........OPPO..OPPO............",
                "..........OYPPOOPPYO............",
                "..........OPPOPPOPPO............",
                "...........OOOPPOOO.............",
                ".........OOOOOOOOOOOOO..........",
                ".........OWOBBBBBBBBBO..........",
                ".........OWOBBBBBBBBBBO.........",
                ".........OWOBBOOOOOBBBO.........",
                ".........OKOBBBBBBBBBBO.........",
                ".........OWOBBOOOOOBBBO.........",
                ".........OWOBBBBBBBBBBO.........",
                ".........OKOBBOOOOOBBBO.........",
                ".........OWOBBBBBBBBBBO.........",
                ".........OWOBBBBBBBBBBO.........",
                ".........OWOBBBBBBBBBO..........",
                ".........OOOBBBBBBBBBO..........",
                "..........OOOOOOOOOOO..........."};
        // Below her head (from row 19): a step (her arm swung back, legs apart; all a pixel lower, as OMORI's, down to
        // its hem on her shorts), standing (her arm hanging, legs together), the other step (her arm swung forward).
        String[][] below = {
                {"................................",
                        "............OWWWO...............",
                        "...........OKWWWWO..............",
                        "...........OPPWWOWO.............",
                        "..........OWPWWWWOO.............",
                        "..........OWWWWWWWOO............",
                        ".........OKKKKKKKKO.............",
                        "...........OOOOOOO..............",
                        "..........OOO..OOO..............",
                        ".........OWWO..OWWO.............",
                        ".........OOOO..OOOO.............",
                        "........OPOOO...OOPO............",
                        ".........OOO.....OO............."},
                {"............OWWWO...............",
                        "...........OKWWWWO..............",
                        "...........OPPWOWWO.............",
                        "..........OWPWWOWWO.............",
                        "..........OWWWWOWWWO............",
                        ".........OKKKKOOKKKO............",
                        "..........OOOOOOOOO.............",
                        "...........OOOOOOO..............",
                        "............OOOOO...............",
                        "............OWWO................",
                        "............OOOO................",
                        "...........OPOOO................",
                        "............OOO................."},
                {"................................",
                        "............OWWWO...............",
                        "...........OKWWWWO..............",
                        "...........OPOWWWWO.............",
                        "..........OWOWWWWWO.............",
                        ".........OOWWWWWWWWO............",
                        ".........OKKKKKKKKO.............",
                        "...........OOOOOOO..............",
                        "..........OOO..OOO..............",
                        ".........OWWO..OWWO.............",
                        ".........OOOO..OOOO.............",
                        "........OPOOO..OOOPO............",
                        ".........OOO...OOO.............."}};
        int[][][] frames = new int[3][][];
        for (int f = 0; f < 3; f++) {
            int[][] art = new int[ART][ART];
            stamp(art, head, 0, f == 1 ? 0 : 1, false);
            stamp(art, below[f], 0, 19, false);
            frames[f] = art;
        }
        return frames;
    }

    /** Letters onto the art from (x0, y0): O P Y B W K G her colours, '.' clear (left as it is, unless {@code clear}). */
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
