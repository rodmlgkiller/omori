import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * TV GIRL walking, as OMORI and its friends walk (RPG Maker's character sheet, as OMORI's img/characters: AUBREY's in
 * DW_AUBREY.png the model for the steps): a row for each way she faces (down, left, right, up), three frames across (a
 * step, standing, the other step), played 0 1 2 1. Made from the user's sprite of her standing
 * (textures/entity/tv_house/tv_girl/idle.png: 64 x 64, its art 32 x 32 drawn twice as big):
 * <ul>
 * <li>down: standing as drawn; stepping, her body a pixel lower (her dress whole), a foot up, the arm on the other side
 * (its puffed sleeve at the side of her dress, the white arm and hand under it) swung out, forward, as OMORI's own walks
 * swing theirs, the other hanging. Her pigtails (the thin dark ones from under her television's corners, curling out:
 * not arms) go with her head;</li>
 * <li>up: her back: her bow as from the front, the back of her television (its casing, vents across it), the back of her
 * dress, her pigtails; stepping as down;</li>
 * <li>left: side on, her television as OMORI draws her side on (DW_OT_tvgirl_sit.png: dark, its screen's light edge in
 * front, its back lighter), her bow from the side, her pigtail hanging behind; her dress, the arm nearer (as hers from
 * the front: its puffed sleeve, the white arm and hand) hanging, swung back, swung forward; her legs together or
 * apart;</li>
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
     * Her arms seen from the front (x, y of her art), the left one as seen (the right one its mirror): its puffed sleeve at
     * the side of her dress and its outline, its pink trim, the white arm and hand under it and its outline. (Her pigtails,
     * from under her television's corners, are not in it: they go with her head.)
     */
    static final int[][] ARM = {{9, 21}, {10, 21}, {11, 21}, {9, 22}, {10, 22}, {8, 23}, {9, 23}, {10, 23}, {8, 24}, {9, 24}, {10, 24}};
    /**
     * The left arm swung out, forward (letters from x 5, y 21: O outline, G its sleeve, P its trim, W the arm, each her
     * art's own colour; '.' clear): its sleeve where it is, the arm out and down from it, a pixel apart from her dress.
     */
    static final String[] ARM_OUT = {
            "....OGG",
            "...OOPO",
            "..OWWOO",
            ".OWWO.O",
            "..OO..."};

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
     * A step (front or back): one foot up (the left one seen: {@code leftUp}); the arm on the other side swung out, forward,
     * the other hanging; all over her legs a pixel lower (her head and pigtails, her dress whole, its hem on her shorts).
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
        // Her head (her pigtails with it), arms and dress a pixel lower over them; an arm swung.
        for (int y = 0; y < 25; y++) {
            for (int x = 0; x < ART; x++) {
                if (art[y][x] != 0) {
                    out[y + 1][x] = art[y][x];
                }
            }
        }
        swing(out, art, !leftUp, 1);
        return out;
    }

    /**
     * Her left arm as seen ({@code left}), or her right one, swung out, forward (ARM_OUT, mirrored for the right one), she
     * being drawn {@code dip} pixels lower; in her art's own colours (its outline's, sleeve's, trim's and arm's).
     */
    static void swing(int[][] out, int[][] art, boolean left, int dip) {
        int line = art[23][8], sleeve = art[21][10], trim = art[22][10], skin = art[23][9];
        for (int[] p : ARM) {
            out[p[1] + dip][left ? p[0] : ART - 1 - p[0]] = 0;
        }
        for (int r = 0; r < ARM_OUT.length; r++) {
            for (int c = 0; c < ARM_OUT[r].length(); c++) {
                int colour = switch (ARM_OUT[r].charAt(c)) {
                    case 'O' -> line;
                    case 'G' -> sleeve;
                    case 'P' -> trim;
                    case 'W' -> skin;
                    default -> 0;
                };
                if (colour != 0) {
                    out[21 + r + dip][left ? 5 + c : ART - 1 - (5 + c)] = colour;
                }
            }
        }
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
     * its back lighter, two light lines low on it), her bow from the side over its front; her pigtail nearer, out from
     * under her television's back, hanging behind her (as from the front: down, its tip curling away); her dress (its
     * collar's pink in front); the arm nearer, as hers from the front (its puffed sleeve at her shoulder, its pink trim, the
     * white arm and hand, outlined): swung back, hanging, swung forward; her legs apart, together, apart. Stepping, all over
     * her legs a pixel lower (as OMORI's).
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
        // Her pigtail nearer (x, y), two pixels thick: the front ones' shape, going back (behind her dress where they meet).
        int[][] pigtail = {{18, 19}, {19, 19}, {19, 20}, {20, 20}, {19, 21}, {20, 21}, {20, 22}, {21, 22}, {22, 22}, {21, 23}, {22, 23}};
        // The arm nearer (letters from x 12, y 20): its sleeve at her shoulder, its trim, the arm and hand: swung back,
        // hanging, swung forward (before her dress).
        String[][] arms = {
                {"..OOOO..",
                        "..OGGO..",
                        "..OPPO..",
                        "...OWWO.",
                        "....OWWO",
                        ".....OO."},
                {"..OOOO..",
                        "..OGGO..",
                        "..OPPO..",
                        "..OWWO..",
                        "..OWWO..",
                        "...OO..."},
                {"..OOOO..",
                        "..OGGO..",
                        "..OPPO..",
                        ".OWWO...",
                        "OWWO....",
                        ".OO....."}};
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
            for (int[] p : pigtail) {
                art[p[1] + dip][p[0]] = OUTLINE;
            }
            stamp(art, dress, 0, 19 + dip, false);
            stamp(art, arms[f], 12, 20 + dip, false);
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
