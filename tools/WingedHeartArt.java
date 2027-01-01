import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The pieces of the heart with wings and a halo that is seen to break over a player whom the one-shot guard keeps alive
 * (textures/effect/winged_heart.png; how they move: client/WingedHeart; the user's: "saldra un corazon con alas y una aureola
 * rompiendose haz el sprite de manera similar a los demas de efectos que aparecen en el mod [...] por ejemplo el effecto de
 * vulnerable"). Drawn as those are (tools/AngryArt, tools/SadArt): OMORI's own heart, on its grid, black outlines, a darker rim,
 * a glint; its wings and its halo on the same grid.
 * <p>
 * Twenty pictures of 13 x 12 side by side, each with its own middle in its cell's (WingedHeart's order): the heart's left half
 * and its right one (broken where VULNERABLE's is, whole together), both all white within their outline; the crack down it, begun
 * and right through; its left wing raised, out, and lowered (its right one: the same the other way round); its halo's left half
 * and its right one, both all white; a feather; a bit of the heart; a bit of the halo; and the heart whole, all white, the halo
 * whole, all white.
 * <p>
 * args: the mod's assets/omori directory
 */
public class WingedHeartArt {

    static final int W = 13, H = 12, PICTURES = 20;
    static final int BLACK = 0xFF000000, WHITE = 0xFFFFFFFF;

    /** OMORI's own heart (tools/AngryArt's): its outline, its dark red, its red, its glint. */
    static final String[] HEART = {
            "..OO.OO..",
            ".OddOddO.",
            "OdLrdrrdO",
            "OdrrrrrdO",
            ".OdrrrdO.",
            "..OdrdO..",
            "...OdO...",
            "....O...."};
    /** Where it breaks: in each of its rows, the first pixel of its right half (as VULNERABLE's). */
    static final int[] BREAKS = {4, 4, 5, 4, 5, 4, 5, 4};
    /** The crack down it, pixel by pixel from its notch ({x, y}); so many of them as it begins; and its lit edge, beside it. */
    static final int[][] CRACK = {{4, 1}, {5, 2}, {4, 3}, {5, 4}, {4, 5}, {4, 6}}, LIT = {{3, 1}, {4, 2}, {3, 3}, {4, 4}, {3, 5}};
    static final int BEGUN = 3;

    /** Its left wing (its root to the right): its outline, its white, its shade. */
    static final String[] UP = {
            "OO.........",
            "OwOO.......",
            "OwwwOO.....",
            ".OwwwwOO...",
            "OOswwwwwO..",
            "OwwwwwwwwO.",
            ".OOsswwwwwO",
            "..OwwwwwwwO",
            "...OOssssO.",
            ".....OOOO.."};
    static final String[] OUT = {
            "...OOOOO...",
            "OOOwwwwwOO.",
            "OwwwwwwwwwO",
            ".OOsswwwwwO",
            ".OwwwwwwwwO",
            "..OOsswwwO.",
            "...OwwssO..",
            "....OOOO..."};
    static final String[] DOWN = {
            ".....OOOO..",
            "...OOwwwwO.",
            "..OwwwwwwwO",
            ".OwwwwwwwwO",
            "OwwwOwwwsO.",
            "OwsOwwwsO..",
            ".OOOwsOO...",
            "....OO....."};

    /** Its halo, seen from a little under it: what of it is behind, darker; what is before, with its glint. */
    static final String[] HALO = {
            "..OOOOOOO..",
            ".OddddddDO.",
            "Od.......dO",
            "OyO.....OyO",
            ".OyyLyyyyO.",
            "..OOOOOOO.."};
    /** Where it breaks: in each of its rows, the first pixel of its right half. */
    static final int[] HALO_BREAKS = {5, 6, 5, 5, 7, 6};

    /** A feather off them: no outline, as the drops that fall off BLEEDING's heart have none. */
    static final String[] FEATHER = {
            "..ww",
            ".wws",
            "ws.."};
    static final String[] RED_BIT = {"rr", "dr"};
    static final String[] GOLD_BIT = {"yL", "gy"};

    static int colour(char c) {
        return switch (c) {
            case 'O' -> BLACK;
            case 'd' -> 0xFF8E1414;
            case 'r' -> 0xFFE0312E;
            case 'L' -> 0xFFFF9A8C;
            case 'w' -> WHITE;
            case 's' -> 0xFFB4C2DA;
            case 'g' -> 0xFFC8871A;
            case 'y' -> 0xFFFFCF3A;
            default -> 0;
        };
    }

    static int gold(char c) {
        return c == 'd' || c == 'D' ? colour('g') : c == 'L' ? 0xFFFFF6BE : colour(c);
    }

    interface Inks {
        int of(char c, int x, int y);
    }

    /** That drawing in the middle of a picture ({@code which}). */
    static void put(BufferedImage out, int which, String[] art, Inks inks) {
        int x0 = which * W + (W - art[0].length()) / 2, y0 = (H - art.length) / 2;
        for (int y = 0; y < art.length; y++) {
            for (int x = 0; x < art[y].length(); x++) {
                char c = art[y].charAt(x);
                int colour = c == '.' ? 0 : inks.of(c, x, y);
                if (colour != 0) {
                    out.setRGB(x0 + x, y0 + y, colour);
                }
            }
        }
    }

    public static void main(String[] a) throws Exception {
        BufferedImage out = new BufferedImage(W * PICTURES, H, BufferedImage.TYPE_INT_ARGB);
        for (int half = 0; half < 2; half++) {
            boolean right = half == 1;
            put(out, half, HEART, (c, x, y) -> x >= BREAKS[y] == right ? colour(c) : 0);
            put(out, 2 + half, HEART, (c, x, y) -> x >= BREAKS[y] == right ? c == 'O' ? BLACK : WHITE : 0);
            put(out, 9 + half, HALO, (c, x, y) -> x >= HALO_BREAKS[y] == right ? gold(c) : 0);
            put(out, 11 + half, HALO, (c, x, y) -> x >= HALO_BREAKS[y] == right ? c == 'O' ? BLACK : WHITE : 0);
        }
        for (int through = 0; through < 2; through++) {
            int far = through == 1 ? CRACK.length : BEGUN;
            put(out, 4 + through, HEART, (c, x, y) -> {
                for (int i = 0; i < far; i++) {
                    if (CRACK[i][0] == x && CRACK[i][1] == y) {
                        return 0xFF1E0004;
                    }
                    if (i < LIT.length && LIT[i][0] == x && LIT[i][1] == y) {
                        return 0xFFFF8274;
                    }
                }
                return 0;
            });
        }
        String[][] wings = {UP, OUT, DOWN};
        for (int i = 0; i < wings.length; i++) {
            put(out, 6 + i, wings[i], (c, x, y) -> colour(c));
        }
        put(out, 13, FEATHER, (c, x, y) -> colour(c));
        put(out, 14, RED_BIT, (c, x, y) -> colour(c));
        put(out, 15, GOLD_BIT, (c, x, y) -> gold(c));
        put(out, 16, HEART, (c, x, y) -> colour(c));
        put(out, 17, HEART, (c, x, y) -> c == 'O' ? BLACK : WHITE);
        put(out, 18, HALO, (c, x, y) -> gold(c));
        put(out, 19, HALO, (c, x, y) -> c == 'O' ? BLACK : WHITE);
        File file = new File(a[0], "textures/effect/winged_heart.png");
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + out.getWidth() + "x" + out.getHeight() + " (" + PICTURES + " of " + W + "x" + H + ")");
    }
}
