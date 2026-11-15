import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The pictures of an ANGRY OMORI's follow-ups that are nobody's but the mod's own (followup/AngryFollowUps; their bubbles
 * are tools/FollowUpArt's):
 * <ul>
 * <li>BLEEDING's picture among the effects (textures/mob_effect/bleeding.png, 18 x 18, in the others' reds): a drop of
 * blood, and two small ones off it.</li>
 * <li>Blood's own particles (textures/particle/blood_0..2.png: white squares, the game colours them: client/BloodParticle):
 * a whole one, a smaller one, a flat one.</li>
 * <li>LACERATION's cut (textures/effect/laceration.png: six pictures of 80 x 40, one under the other; client/LacerationSlash):
 * a crescent, its front edge and its back edge toothed as a saw's (the user's: "un slash con bordes ligeramente
 * serrados"), white within, red along its edges; drawn from its left end to its right over its first two pictures, whole in
 * its third, then thinner, and broken up dot by dot as OMORI's own pictures fade.</li>
 * <li>BLEEDING's heart over those that bleed (textures/effect/bleeding_heart.png; client/BleedingMarkers): OMORI's own
 * heart cut open, blood falling from it, eight pictures of it; and that heart all white.</li>
 * <li>VULNERABLE's heart over those whose guard is down (textures/effect/vulnerable_heart.png; client/VulnerableMarkers):
 * that heart broken in two, each half its own picture; and both all white.</li>
 * </ul>
 * args: the mod's assets/omori directory
 */
public class AngryArt {

    static final int W = 80, H = 40, FRAMES = 6;
    /** The crescent: what is within the one circle and without the other (their middles and how big, a picture's own pixels). */
    static final double AX = 40, AY = 44, AR = 40, BX = 40, BY = 58, BR = 44;
    /** Its teeth: how far they stand out of its front edge and into its back one, and how many there would be all the way round each. */
    static final double FRONT_TEETH = 2.3, BACK_TEETH = 1.5;
    static final int FRONT_COUNT = 40, BACK_COUNT = 34;
    static final int WHITE = 0xFFFFFFFF, LIGHT = 0xFFFFC8BC, RED = 0xFFE8302A, DARK = 0xD08A0A14;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        icon(new File(assets, "textures/mob_effect/bleeding.png"));
        File particles = new File(assets, "textures/particle");
        particles.mkdirs();
        square(new File(particles, "blood_0.png"), 0, 0, 8, 8);
        square(new File(particles, "blood_1.png"), 1, 1, 6, 6);
        square(new File(particles, "blood_2.png"), 0, 2, 8, 4);
        slash(new File(assets, "textures/effect/laceration.png"));
        heart(new File(assets, "textures/effect/bleeding_heart.png"));
        broken(new File(assets, "textures/effect/vulnerable_heart.png"));
    }

    /** Where that heart breaks in two: in each of its rows, the first pixel of its right half (a crack down it, from side to side as it goes). */
    static final int[] BREAKS = {4, 4, 5, 4, 5, 4, 5, 4};

    /**
     * VULNERABLE's heart over those whose guard is down (client/VulnerableMarkers; the user's: "otro que indique que la
     * entidad tiene el efecto vulnerable"): that same heart broken in two, as its effect's own picture is. Four pictures of
     * 9 x 8 side by side: its left half, its right half (each where it is in the whole heart, the pixels along its crack
     * its dark red: an edge of its own), and those two all white within their outline (what they go for a moment as the hit
     * it was waiting for lands).
     */
    static void broken(File file) throws Exception {
        int w = 9, h = HEART.length, outline = 0xFF000000, dark = 0xFF8E1414, red = 0xFFE0312E, glint = 0xFFFF9A8C;
        BufferedImage out = new BufferedImage(w * 4, h, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            boolean right = f % 2 == 1, white = f >= 2;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    char c = HEART[y].charAt(x);
                    if (c == '.' || x >= BREAKS[y] != right) {
                        continue;
                    }
                    // (Along its crack: the last pixel of its left half, the first of its right one.)
                    boolean crack = x == (right ? BREAKS[y] : BREAKS[y] - 1);
                    out.setRGB(f * w + x, y, c == 'O' ? outline : white ? 0xFFFFFFFF : crack || c == 'd' ? dark : c == 'L' ? glint : red);
                }
            }
        }
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + out.getWidth() + "x" + out.getHeight() + " (4 of " + w + "x" + h + ")");
    }

    /**
     * OMORI's own heart (the one beside its portrait: textures/gui/plot_armor.png's first, tools/DefeatAssets'), row by
     * row: its outline, its dark red, its red, its glint.
     */
    static final String[] HEART = {
            "..OO.OO..",
            ".OddOddO.",
            "OdLrdrrdO",
            "OdrrrrrdO",
            ".OdrrrdO.",
            "..OdrdO..",
            "...OdO...",
            "....O...."};
    /** ...and where it is cut open: across it, from high on its right to low on its left ({x, y}); the cut itself, and its lip under it. */
    static final int[][] CUT = {{6, 2}, {5, 3}, {4, 4}, {3, 5}}, LIP = {{7, 2}, {6, 3}, {5, 4}};
    static final int HEART_FRAMES = 8;

    /**
     * BLEEDING's heart over those that bleed (client/BleedingMarkers; the user's: "podran ver el corazon del effecto de
     * laceration en las entidades que tengan el efecto"): nine pictures of 9 x 16 side by side. Eight of that heart cut
     * open, blood falling from it: a drop gathered at its point, let go of, falling faster and faster down the eight
     * pixels under it; another, half that loop later, out of its cut's low end and down its left side. The ninth: the
     * heart alone, all white within its outline (what it goes for a moment as it loses HEART).
     */
    static void heart(File file) throws Exception {
        int w = 9, h = 16, outline = 0xFF000000, dark = 0xFF8E1414, red = 0xFFE0312E, glint = 0xFFFF9A8C, cut = 0xFF2A0006, lip = 0xFFFF6A5A,
                blood = 0xFFE0312E, trail = 0xFF8E1414;
        BufferedImage out = new BufferedImage(w * (HEART_FRAMES + 1), h, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f <= HEART_FRAMES; f++) {
            boolean white = f == HEART_FRAMES;
            for (int y = 0; y < HEART.length; y++) {
                for (int x = 0; x < w; x++) {
                    char c = HEART[y].charAt(x);
                    if (c != '.') {
                        out.setRGB(f * w + x, y, c == 'O' ? outline : white ? 0xFFFFFFFF : c == 'd' ? dark : c == 'L' ? glint : red);
                    }
                }
            }
            if (white) {
                continue;
            }
            for (int[] p : LIP) {
                out.setRGB(f * w + p[0], p[1], lip);
            }
            for (int[] p : CUT) {
                out.setRGB(f * w + p[0], p[1], cut);
            }
            // The drop from its point: gathered there for two pictures, then falling, a darker one after it once it is fast.
            double fell = Math.max(0, f - 1) / 6.0;
            int y = 8 + (int) Math.round(7 * fell * fell);
            out.setRGB(f * w + 4, y, blood);
            if (f >= 4) {
                out.setRGB(f * w + 4, y - 1, trail);
            }
            // The one out of its cut, half a loop later: down its left side from under its low end, and off it.
            int g = (f + HEART_FRAMES / 2) % HEART_FRAMES;
            double ran = g / 7.0;
            int gy = 6 + (int) Math.round(9 * ran * ran);
            out.setRGB(f * w + 2, gy, blood);
            if (g >= 4) {
                out.setRGB(f * w + 2, gy - 1, trail);
            }
        }
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + out.getWidth() + "x" + out.getHeight() + " (" + (HEART_FRAMES + 1) + " of " + w + "x" + h + ")");
    }

    static void square(File file, int x0, int y0, int w, int h) throws Exception {
        BufferedImage out = new BufferedImage(8, 8, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y < y0 + h; y++) {
            for (int x = x0; x < x0 + w; x++) {
                out.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + w + "x" + h + " of 8x8");
    }

    /** Whether that pixel is in the drop: a round foot, drawn up to a point. */
    static boolean drop(int x, int y) {
        double cx = 8.5, px = x + 0.5 - cx, py = y + 0.5;
        if (py >= 10.2) {
            return px * px + (py - 10.2) * (py - 10.2) <= 4.7 * 4.7;
        }
        return py >= 1.6 && Math.abs(px) <= 4.7 * Math.pow((py - 1.6) / 8.6, 0.8);
    }

    static void icon(File file) throws Exception {
        BufferedImage out = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 18; y++) {
            for (int x = 0; x < 18; x++) {
                if (!drop(x, y)) {
                    continue;
                }
                boolean edge = !drop(x - 1, y) || !drop(x + 1, y) || !drop(x, y - 1) || !drop(x, y + 1);
                // (Lit from its upper left, as the others are.)
                boolean shade = x + y * 0.5 > 13.6;
                out.setRGB(x, y, edge ? 0xFF9A2033 : shade ? 0xFFD4223F : 0xFFE22846);
            }
        }
        out.setRGB(6, 9, 0xFFFF9A8C);
        out.setRGB(6, 10, 0xFFFF9A8C);
        out.setRGB(7, 8, 0xFFFF9A8C);
        // Two small ones off it.
        for (int[] p : new int[][]{{14, 13}, {15, 13}, {14, 14}, {15, 14}}) {
            out.setRGB(p[0], p[1], 0xFFD4223F);
        }
        out.setRGB(15, 14, 0xFF9A2033);
        out.setRGB(2, 13, 0xFFD4223F);
        out.setRGB(2, 14, 0xFF9A2033);
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": 18x18");
    }

    static double saw(double turn, int count) {
        double u = (turn / (2 * Math.PI) + 1) * count;
        return u - Math.floor(u);
    }

    /** How far within the crescent that point is (pixels from its nearer edge; less than nothing: without it), its back edge {@code thinner} further forward. */
    static double within(double x, double y, double thinner) {
        double ax = x - AX, ay = y - AY, bx = x - BX, by = y - BY;
        double front = AR + FRONT_TEETH * (saw(Math.atan2(ay, ax), FRONT_COUNT) - 0.5) - Math.hypot(ax, ay);
        double back = Math.hypot(bx, by) - (BR + thinner - BACK_TEETH * (saw(Math.atan2(by, bx), BACK_COUNT) - 0.5));
        return Math.min(front, back);
    }

    static void slash(File file) throws Exception {
        BufferedImage out = new BufferedImage(W, H * FRAMES, BufferedImage.TYPE_INT_ARGB);
        // Each picture: how far to its right it is drawn so far, how much thinner it is, and how much of it is left (dots).
        double[] drawnTo = {30, 58, 999, 999, 999, 999}, thinner = {0, 0, 0, 2.5, 4.5, 6};
        int[] dots = {1, 1, 1, 1, 2, 4};
        for (int f = 0; f < FRAMES; f++) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    double in = within(x + 0.5, y + 0.5, thinner[f]);
                    if (x + 0.5 > drawnTo[f]) {
                        continue;
                    }
                    boolean kept = dots[f] == 1 || dots[f] == 2 && (x + y) % 2 == 0 || dots[f] == 4 && x % 2 == 0 && y % 2 == 0;
                    int colour = 0;
                    if (in >= 0) {
                        // (Its head, as it is drawn: all white. Fading: no white left, then red alone.)
                        boolean head = drawnTo[f] - (x + 0.5) < 7;
                        colour = head ? WHITE : in < 1.3 ? RED : in < 2.7 || f >= 4 ? (f >= 5 ? RED : LIGHT) : (f >= 3 ? LIGHT : WHITE);
                    } else if (in >= -1.1 && f <= 3) {
                        colour = DARK;
                    }
                    if (colour != 0 && kept) {
                        out.setRGB(x, f * H + y, colour);
                    }
                }
            }
        }
        ImageIO.write(out, "png", file);
        System.out.println(file.getName() + ": " + FRAMES + " pictures of " + W + "x" + H);
    }
}
