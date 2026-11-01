import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * TV GIRL'S REMOTE EXECUTOR's icon (textures/item/tv_girls_remote_executor.png, 32 x 32 a frame, 4 frames down, animated:
 * its .mcmeta): a television remote in her colours (TV GIRL's own sprite's: its purple outline, her television's light
 * blue casing, lit on its left, shaded on its right), her polka dot bow on top, a little screen near its top with a
 * command prompt on it (its cursor blinking), a big pink button, buttons under it; a sparkle going round it, extra fancy.
 * args: out.png
 */
public class RemoteExecutor {

    static final int OUTLINE = 0xFF6C0EFF, BLUE = 0xFFA6C0FD, LIGHT = 0xFFD3E0FF, SHADE = 0xFF7F98E8, PINK = 0xFFFF75D6, DARK_PINK = 0xFFC94BB0,
            YELLOW = 0xFFFFEF99, WHITE = 0xFFFFFFFF, SCREEN = 0xFF1C0F35, PROMPT = 0xFF8CFFB4, GREY = 0xFFEFE7F8;

    public static void main(String[] a) throws Exception {
        int frames = 4;
        BufferedImage out = new BufferedImage(32, 32 * frames, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < frames; f++) {
            int[][] art = new int[32][32];
            remote(art, f % 2 == 0);
            sparkle(art, f);
            for (int y = 0; y < 32; y++) {
                for (int x = 0; x < 32; x++) {
                    out.setRGB(x, f * 32 + y, art[y][x]);
                }
            }
        }
        ImageIO.write(out, "png", new File(a[0]));
    }

    /** The remote (its cursor shown or not). */
    static void remote(int[][] art, boolean cursor) {
        // Its body: x 10..21, y 7..29, its corners rounded; lit down its left, shaded down its right.
        for (int y = 7; y <= 29; y++) {
            for (int x = 10; x <= 21; x++) {
                boolean corner = (y == 7 || y == 29) && (x == 10 || x == 21);
                if (corner) {
                    continue;
                }
                boolean edge = y == 7 || y == 29 || x == 10 || x == 21 || (y == 8 || y == 28) && (x == 10 || x == 21);
                art[y][x] = edge ? OUTLINE : x == 11 ? LIGHT : x == 20 ? SHADE : BLUE;
            }
        }
        art[8][11] = OUTLINE;
        art[8][20] = OUTLINE;
        art[28][11] = OUTLINE;
        art[28][20] = OUTLINE;
        // Her bow on top: two lobes (pink, yellow dots), the knot between them.
        String[] bow = {
                ".OO......OO.",
                "OPPO....OPPO",
                "OYPPOOOOPPYO",
                "OPPYOPPOYPPO",
                ".OOOOOOOOOO."};
        stamp(art, bow, 10, 2);
        // Its screen: a prompt, its cursor.
        for (int y = 10; y <= 14; y++) {
            for (int x = 12; x <= 19; x++) {
                art[y][x] = y == 10 || y == 14 || x == 12 || x == 19 ? OUTLINE : SCREEN;
            }
        }
        art[12][13] = PROMPT;
        art[11][14] = PROMPT;
        art[13][14] = PROMPT;
        if (cursor) {
            art[13][16] = PROMPT;
            art[13][17] = PROMPT;
        }
        // The big pink button.
        String[] power = {
                ".OOO.",
                "OPPPO",
                "OPKPO",
                "OPPPO",
                ".OOO."};
        stamp(art, power, 13, 16);
        // Buttons: three rows of three.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int x = 12 + col * 3, y = 22 + row * 2;
                art[y][x] = row == 0 && col == 1 ? PINK : WHITE;
                art[y][x + 1] = row == 0 && col == 1 ? DARK_PINK : GREY;
            }
        }
    }

    /** A sparkle (white, yellow at its heart) at one of its four places, going round. */
    static void sparkle(int[][] art, int f) {
        int[][] at = {{5, 9}, {25, 13}, {26, 25}, {6, 23}};
        int x = at[f][0], y = at[f][1];
        art[y][x] = YELLOW;
        art[y - 1][x] = WHITE;
        art[y + 1][x] = WHITE;
        art[y][x - 1] = WHITE;
        art[y][x + 1] = WHITE;
        if (f % 2 == 0) {
            art[y - 2][x] = WHITE;
            art[y + 2][x] = WHITE;
            art[y][x - 2] = WHITE;
            art[y][x + 2] = WHITE;
        }
    }

    /** Letters onto the art from (x0, y0): O outline, P pink, Y yellow, K white; '.' left as it is. */
    static void stamp(int[][] art, String[] rows, int x0, int y0) {
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                int colour = switch (rows[r].charAt(c)) {
                    case 'O' -> OUTLINE;
                    case 'P' -> PINK;
                    case 'Y' -> YELLOW;
                    case 'K' -> WHITE;
                    default -> 0;
                };
                if (colour != 0) {
                    art[y0 + r][x0 + c] = colour;
                }
            }
        }
    }
}
