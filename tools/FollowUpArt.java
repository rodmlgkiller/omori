import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.geom.AffineTransform;
import java.awt.geom.Area;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * The pictures of OMORI's follow-ups (followup/FollowUp: their bubbles on its skill wheel, client/SkillWheelScreen) and
 * of TV GIRL's sign (client/TvGirlQuest), out of OMORI's own:
 * <ul>
 * <li>ATTACK AGAIN's and TRIP's bubbles: as they are in the mod's textures/combat.png ("BUBBLES AND NUMBERS").</li>
 * <li>FINAL STRIKE's: RELEASE ENERGY!'s burst there (it has that one's place: the follow-up for all ten ENERGY), its
 * letters taken off (each row filled with the burst's own colour there), the whole of it turned black and white (the
 * user's: "que el color de la skill follow up final strike este en color blanco y negro": its inside the clouds' own
 * white, its outline black, as the other two are; so an emotion colours all three alike) and FINAL STRIKE! written in
 * RELEASE ENERGY!'s letters' place in the clouds' letters' manner: fat letters of OMORI's own font, light grey, outlined
 * in black, a black shadow under them, each a little askew.</li>
 * <li>TV GIRL's sign: the second row of OMORI's img/system/quest.png (the white balloon with the black bulb, four
 * frames), as it is.</li>
 * </ul>
 * Each bubble in the middle of a 128 x 96 picture (textures/gui/followup/(id).png).
 * args: the mod's assets/omori directory, OMORI's quest.png
 */
public class FollowUpArt {

    static final int W = 128, H = 96;
    /** RELEASE ENERGY!'s burst in combat.png, and its letters in it (the burst's own pixels). */
    static final int BURST_X = 743, BURST_Y = 935, BURST_W = 124, BURST_H = 94;
    static final int LETTERS_X0 = 19, LETTERS_Y0 = 22, LETTERS_X1 = 110, LETTERS_Y1 = 75;
    /** The lines written in their place: where each one's middle is (the burst's pixels), and its letters' grey (the clouds' letters'). */
    static final String[] LINES = {"FINAL", "STRIKE!"};
    static final double[] LINE_Y = {36.5, 60.5};
    static final double LINE_X = 64.5;
    static final int LETTER = 0xD4D4D4;
    /** How tall a letter is (the burst's pixels), how much fatter than the font's, its black outline, its shadow's way. */
    static final double TALL = 15, FAT = 2.5, OUTLINE = 2.4, SHADOW = 1.3, GAP = -0.4;
    /** How wide its longest line may be (RELEASE ENERGY!'s were): the font's letters squeezed to that (all alike). */
    static final double FIT = 85;
    static final int INK = 0x000000, SHADE = 0x000000;
    /**
     * Black and white: how light a pixel of the burst has to be to be all its inside's white (the clouds' own), and how
     * dark to be all black (its outline); between the two, between them.
     */
    static final int WHITE = 0xF4;
    static final double DARK = 0.34, LIGHT = 0.74;
    /** Drawn this many times as big, then brought down: soft edges, as the others' are. */
    static final int FINE = 8;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        BufferedImage combat = ImageIO.read(new File(assets, "textures/combat.png"));
        File out = new File(assets, "textures/gui/followup");
        out.mkdirs();
        ImageIO.write(canvas(combat.getSubimage(486, 944, 124, 86)), "png", new File(out, "attack_again.png"));
        ImageIO.write(canvas(combat.getSubimage(613, 938, 125, 91)), "png", new File(out, "trip.png"));
        BufferedImage burst = new BufferedImage(BURST_W, BURST_H, BufferedImage.TYPE_INT_ARGB);
        burst.getGraphics().drawImage(combat.getSubimage(BURST_X, BURST_Y, BURST_W, BURST_H), 0, 0, null);
        unletter(burst);
        monochrome(burst);
        Font font = Font.createFont(Font.TRUETYPE_FONT, new File(assets, "font/omori_game.ttf"));
        letter(burst, font);
        ImageIO.write(canvas(burst), "png", new File(out, "final_strike.png"));
        System.out.println("bubbles: attack_again, trip, final_strike (" + W + "x" + H + ")");
        // A HAPPY OMORI's three (the user's own skills: OMORI has no bubbles for them): the same three shapes, each in its
        // place on the wheel, their own letters taken off and these written there in the same manner. Once in black and
        // white, as the others; and, as they are on its wheel, in each of its emotions' own colours (the user's: "los
        // iconos como en este caso son de la emocion happy ecstatic y manic deben ser de esos colores"): their inside that
        // emotion's own background (textures/emotions.png: its yellow at the top going to its pink at the foot, dot by
        // dot), their letters white.
        BufferedImage emotions = ImageIO.read(new File(assets, "textures/emotions.png"));
        String[] feels = {null, "happy", "ecstatic", "manic"};
        int[] grounds = {0, 93, 217, 341};
        for (int e = 0; e < feels.length; e++) {
            BufferedImage ground = feels[e] == null ? null : emotions.getSubimage(GROUND_X, grounds[e], GROUND, GROUND);
            String ending = feels[e] == null ? ".png" : "_" + feels[e] + ".png";
            int ink = feels[e] == null ? LETTER : 0xFFFFFF;
            BufferedImage first = cloud(combat.getSubimage(486, 944, 124, 86)), second = cloud(combat.getSubimage(613, 938, 125, 91));
            int[] box = letters(first);
            first = ground == null ? first : coloured(first, ground);
            letter(first, font, new String[]{"SPRINT"}, new double[]{(box[1] + box[3]) / 2.0 + 0.5}, (box[0] + box[2]) / 2.0 + 0.5, 17, 80, 11, ink);
            ImageIO.write(canvas(first), "png", new File(out, "sprint" + ending));
            box = letters(second);
            second = ground == null ? second : coloured(second, ground);
            double middle = (box[1] + box[3]) / 2.0 + 0.5;
            letter(second, font, new String[]{"TRICK", "SHOT"}, new double[]{middle - 10.5, middle + 10.5}, (box[0] + box[2]) / 2.0 + 0.5, 15, 72, 23, ink);
            ImageIO.write(canvas(second), "png", new File(out, "trickshot" + ending));
            BufferedImage third = new BufferedImage(BURST_W, BURST_H, BufferedImage.TYPE_INT_ARGB);
            third.getGraphics().drawImage(combat.getSubimage(BURST_X, BURST_Y, BURST_W, BURST_H), 0, 0, null);
            unletter(third);
            despeck(third);
            monochrome(third);
            third = ground == null ? third : coloured(third, ground);
            letter(third, font, new String[]{"FRENZY!"}, new double[]{(LETTERS_Y0 + LETTERS_Y1) / 2.0 + 0.5}, LINE_X, 18, 88, 5, ink);
            ImageIO.write(canvas(third), "png", new File(out, "frenzy" + ending));
            System.out.println("bubbles: sprint, trickshot, frenzy" + (feels[e] == null ? "" : " in " + feels[e].toUpperCase() + "'s colours") + " (" + W + "x" + H + ")");
        }
        // An ANGRY OMORI's three (the user's own skills too: CRIPPLING STAB, LACERATION, TERMINATE), made the same way: once in
        // black and white, and in each of its emotions' own colours, ANGRY's, ENRAGED's and FURIOUS's (their column of
        // textures/emotions.png: ANGRY_X).
        String[] rages = {null, "angry", "enraged", "furious"};
        for (int e = 0; e < rages.length; e++) {
            BufferedImage ground = rages[e] == null ? null : emotions.getSubimage(ANGRY_X, grounds[e], GROUND, GROUND);
            String ending = rages[e] == null ? ".png" : "_" + rages[e] + ".png";
            int ink = rages[e] == null ? LETTER : 0xFFFFFF;
            BufferedImage first = cloud(combat.getSubimage(486, 944, 124, 86)), second = cloud(combat.getSubimage(613, 938, 125, 91));
            int[] box = letters(first);
            first = ground == null ? first : coloured(first, ground);
            double middle = (box[1] + box[3]) / 2.0 + 0.5;
            letter(first, font, new String[]{"CRIPPLING", "STAB"}, new double[]{middle - 9.5, middle + 9.5}, (box[0] + box[2]) / 2.0 + 0.5, 13.5, 84, 41, ink);
            ImageIO.write(canvas(first), "png", new File(out, "crippling_stab" + ending));
            box = letters(second);
            second = ground == null ? second : coloured(second, ground);
            middle = (box[1] + box[3]) / 2.0 + 0.5;
            letter(second, font, new String[]{"LACE", "RATION"}, new double[]{middle - 10.5, middle + 10.5}, (box[0] + box[2]) / 2.0 + 0.5, 15, 74, 29, ink);
            ImageIO.write(canvas(second), "png", new File(out, "laceration" + ending));
            BufferedImage third = new BufferedImage(BURST_W, BURST_H, BufferedImage.TYPE_INT_ARGB);
            third.getGraphics().drawImage(combat.getSubimage(BURST_X, BURST_Y, BURST_W, BURST_H), 0, 0, null);
            unletter(third);
            despeck(third);
            monochrome(third);
            third = ground == null ? third : coloured(third, ground);
            letter(third, font, new String[]{"TERMI", "NATE!"}, new double[]{LINE_Y[0], LINE_Y[1]}, LINE_X, 15, 80, 13, ink);
            ImageIO.write(canvas(third), "png", new File(out, "terminate" + ending));
            System.out.println("bubbles: crippling_stab, laceration, terminate" + (rages[e] == null ? "" : " in " + rages[e].toUpperCase() + "'s colours") + " (" + W + "x" + H + ")");
        }
        // A SAD OMORI's three (the user's own skills too: DEFENSIVE RECOVERY, STABBING STANCE, MEMENTO MORI), made the same
        // way: once in black and white, and in each of its emotions' own colours, SAD's, DEPRESSED's and MISERABLE's (their
        // column of textures/emotions.png: SAD_X).
        String[] sorrows = {null, "sad", "depressed", "miserable"};
        for (int e = 0; e < sorrows.length; e++) {
            BufferedImage ground = sorrows[e] == null ? null : emotions.getSubimage(SAD_X, grounds[e], GROUND, GROUND);
            String ending = sorrows[e] == null ? ".png" : "_" + sorrows[e] + ".png";
            int ink = sorrows[e] == null ? LETTER : 0xFFFFFF;
            BufferedImage first = cloud(combat.getSubimage(486, 944, 124, 86)), second = cloud(combat.getSubimage(613, 938, 125, 91));
            int[] box = letters(first);
            first = ground == null ? first : coloured(first, ground);
            double middle = (box[1] + box[3]) / 2.0 + 0.5;
            letter(first, font, new String[]{"DEFENSIVE", "RECOVERY"}, new double[]{middle - 9.5, middle + 9.5}, (box[0] + box[2]) / 2.0 + 0.5, 13, 84, 53, ink);
            ImageIO.write(canvas(first), "png", new File(out, "defensive_recovery" + ending));
            box = letters(second);
            second = ground == null ? second : coloured(second, ground);
            middle = (box[1] + box[3]) / 2.0 + 0.5;
            letter(second, font, new String[]{"STABBING", "STANCE"}, new double[]{middle - 10, middle + 10}, (box[0] + box[2]) / 2.0 + 0.5, 14, 76, 61, ink);
            ImageIO.write(canvas(second), "png", new File(out, "stabbing_stance" + ending));
            BufferedImage third = new BufferedImage(BURST_W, BURST_H, BufferedImage.TYPE_INT_ARGB);
            third.getGraphics().drawImage(combat.getSubimage(BURST_X, BURST_Y, BURST_W, BURST_H), 0, 0, null);
            unletter(third);
            despeck(third);
            monochrome(third);
            third = ground == null ? third : coloured(third, ground);
            letter(third, font, new String[]{"MEMENTO", "MORI"}, new double[]{LINE_Y[0], LINE_Y[1]}, LINE_X, 14, 84, 67, ink);
            ImageIO.write(canvas(third), "png", new File(out, "memento_mori" + ending));
            System.out.println("bubbles: defensive_recovery, stabbing_stance, memento_mori" + (sorrows[e] == null ? "" : " in " + sorrows[e].toUpperCase() + "'s colours") + " (" + W + "x" + H + ")");
        }
        if (a.length > 1) {
            BufferedImage quest = ImageIO.read(new File(a[1]));
            File sign = new File(assets, "textures/entity/tv_house/quest.png");
            ImageIO.write(quest.getSubimage(0, 24, 128, 24), "png", sign);
            System.out.println("sign: " + sign.getName() + " (4 frames of 32x24)");
        }
    }

    /** An emotion's background in textures/emotions.png: how big, and where the HAPPY ones' column is. */
    static final int GROUND = 100, GROUND_X = 122;
    /** ...and where the ANGRY ones' is. */
    static final int ANGRY_X = 328;
    /** ...and the SAD ones'. */
    static final int SAD_X = 225;

    /**
     * A bubble (black and white, no letters) in an emotion's colours: what of it is light, that emotion's background there
     * (dot for dot, its middle rows over the bubble; side by side for one wider than it, the second the other way round:
     * no seam); what is dark stays dark (its outline), and what is between the two, between them.
     */
    static BufferedImage coloured(BufferedImage bubble, BufferedImage ground) {
        int w = bubble.getWidth(), h = bubble.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = bubble.getRGB(x, y);
                double light = (0.299 * (p >> 16 & 255) + 0.587 * (p >> 8 & 255) + 0.114 * (p & 255)) / 255;
                double t = Math.max(0, Math.min(1, (light - DARK) / (LIGHT - DARK)));
                t = t * t * (3 - 2 * t);
                int gx = x % (2 * GROUND), gy = Math.max(0, Math.min(GROUND - 1, y + (GROUND - h) / 2));
                int g = ground.getRGB(gx < GROUND ? gx : 2 * GROUND - 1 - gx, gy);
                int red = (int) Math.round((g >> 16 & 255) * t), green = (int) Math.round((g >> 8 & 255) * t), blue = (int) Math.round((g & 255) * t);
                out.setRGB(x, y, p & 0xFF000000 | red << 16 | green << 8 | blue);
            }
        }
        return out;
    }

    /**
     * The burst in black and white: each pixel by how light it is, its pale inside all the clouds' white, its dark outline
     * all black (the coloured fringe between them: greys), as see-through as it was.
     */
    static void monochrome(BufferedImage burst) {
        for (int y = 0; y < burst.getHeight(); y++) {
            for (int x = 0; x < burst.getWidth(); x++) {
                int p = burst.getRGB(x, y);
                double light = (0.299 * (p >> 16 & 255) + 0.587 * (p >> 8 & 255) + 0.114 * (p & 255)) / 255;
                double t = Math.max(0, Math.min(1, (light - DARK) / (LIGHT - DARK)));
                int grey = (int) Math.round(WHITE * t * t * (3 - 2 * t));
                burst.setRGB(x, y, p & 0xFF000000 | grey << 16 | grey << 8 | grey);
            }
        }
    }

    /** One of the clouds, its own letters taken off (see {@link #unletter}). */
    static BufferedImage cloud(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        out.getGraphics().drawImage(in, 0, 0, null);
        int[] box = letters(out);
        unletter(out, box[0], box[1], box[2], box[3]);
        return out;
    }

    /**
     * Where a cloud's letters are (x0, y0, x1, y1, its own pixels, a little to spare): what is dark well inside it (its
     * outline is by its edge, its letters are not). A cloud with none (taken off already): where they were, its middle.
     */
    static int[] letters(BufferedImage cloud) {
        int w = cloud.getWidth(), h = cloud.getHeight(), x0 = w, y0 = h, x1 = -1, y1 = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int p = cloud.getRGB(x, y);
                if (Math.min(p >> 16 & 255, Math.min(p >> 8 & 255, p & 255)) >= 150 || !inside(cloud, x, y, 6)) {
                    continue;
                }
                x0 = Math.min(x0, x);
                y0 = Math.min(y0, y);
                x1 = Math.max(x1, x);
                y1 = Math.max(y1, y);
            }
        }
        if (x1 < 0) {
            Integer[] was = WAS.get(w * 1000 + h);
            return was == null ? new int[]{w / 2, h / 2, w / 2, h / 2} : new int[]{was[0], was[1], was[2], was[3]};
        }
        int[] box = {Math.max(0, x0 - 2), Math.max(0, y0 - 2), Math.min(w - 1, x1 + 2), Math.min(h - 1, y1 + 2)};
        WAS.put(w * 1000 + h, new Integer[]{box[0], box[1], box[2], box[3]});
        return box;
    }

    /** Where each cloud's letters were, by its size (asked again once they are off). */
    static final java.util.Map<Integer, Integer[]> WAS = new java.util.HashMap<>();

    /** Whether that pixel is well inside the picture: nothing see-through within {@code far} of it. */
    static boolean inside(BufferedImage picture, int x, int y, int far) {
        for (int dy = -far; dy <= far; dy++) {
            for (int dx = -far; dx <= far; dx++) {
                int nx = x + dx, ny = y + dy;
                if (nx < 0 || ny < 0 || nx >= picture.getWidth() || ny >= picture.getHeight() || (picture.getRGB(nx, ny) >>> 24) < 0xF0) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * What is left of the burst's own letters by its edge taken off too (a stroke of them that near its outline that
     * {@link #unletter} took it for outline: under FINAL STRIKE!'s last letter it does not show; under a shorter word it
     * does): whatever is dark in it and not joined to its outline, each pixel as the nearest light one in its row.
     */
    static void despeck(BufferedImage burst) {
        int w = burst.getWidth(), h = burst.getHeight();
        boolean[][] seen = new boolean[h][w];
        for (int y0 = 0; y0 < h; y0++) {
            for (int x0 = 0; x0 < w; x0++) {
                if (seen[y0][x0] || !dark(burst, x0, y0)) {
                    continue;
                }
                List<int[]> part = new ArrayList<>();
                java.util.ArrayDeque<int[]> open = new java.util.ArrayDeque<>();
                open.add(new int[]{x0, y0});
                seen[y0][x0] = true;
                boolean outline = false;
                while (!open.isEmpty()) {
                    int[] p = open.poll();
                    part.add(p);
                    outline |= !inside(burst, p[0], p[1], 2);
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = p[0] + dx, ny = p[1] + dy;
                            if (nx >= 0 && ny >= 0 && nx < w && ny < h && !seen[ny][nx] && dark(burst, nx, ny)) {
                                seen[ny][nx] = true;
                                open.add(new int[]{nx, ny});
                            }
                        }
                    }
                }
                if (outline) {
                    continue;
                }
                for (int[] p : part) {
                    for (int far = 1; far < w; far++) {
                        int left = p[0] - far, right = p[0] + far;
                        if (left >= 0 && !dark(burst, left, p[1]) && inside(burst, left, p[1], 2)) {
                            burst.setRGB(p[0], p[1], burst.getRGB(left, p[1]));
                            break;
                        }
                        if (right < w && !dark(burst, right, p[1]) && inside(burst, right, p[1], 2)) {
                            burst.setRGB(p[0], p[1], burst.getRGB(right, p[1]));
                            break;
                        }
                    }
                }
            }
        }
    }

    /** Whether that pixel is there and dark (a line's, a letter's: not the burst's pale inside). */
    static boolean dark(BufferedImage picture, int x, int y) {
        int p = picture.getRGB(x, y);
        return (p >>> 24) >= 0xF0 && Math.min(p >> 16 & 255, Math.min(p >> 8 & 255, p & 255)) < 190;
    }

    /** That picture in the middle of an empty W x H one. */
    static BufferedImage canvas(BufferedImage in) {
        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.drawImage(in, (W - in.getWidth()) / 2, (H - in.getHeight()) / 2, null);
        g.dispose();
        return out;
    }

    /**
     * The burst's letters gone: each row of their box filled with the burst's own colour in that row (the middle one of
     * what of it is clear of them there, smoothed from row to row), but for what is by its edge (its outline stays).
     */
    static void unletter(BufferedImage burst) {
        unletter(burst, LETTERS_X0, LETTERS_Y0, LETTERS_X1, LETTERS_Y1);
    }

    /** ...its letters being within that box of it (its own pixels). */
    static void unletter(BufferedImage burst, int x0, int y0, int x1, int y1) {
        int w = burst.getWidth(), h = burst.getHeight();
        boolean[][] edge = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                near:
                for (int dy = -4; dy <= 4; dy++) {
                    for (int dx = -4; dx <= 4; dx++) {
                        int nx = x + dx, ny = y + dy;
                        // (Its letters' shadows are a little short of solid themselves: not its edge.)
                        if (nx < 0 || ny < 0 || nx >= w || ny >= h || (burst.getRGB(nx, ny) >>> 24) < 0xF0) {
                            edge[y][x] = true;
                            break near;
                        }
                    }
                }
            }
        }
        double[][] row = new double[h][];
        for (int y = y0; y <= y1; y++) {
            List<int[]> clear = new ArrayList<>();
            for (int x = 0; x < w; x++) {
                int p = burst.getRGB(x, y), r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                if (!edge[y][x] && (x < x0 || x > x1) && Math.min(r, Math.min(g, b)) >= 150) {
                    clear.add(new int[]{r, g, b});
                }
            }
            if (clear.size() >= 3) {
                row[y] = new double[3];
                for (int c = 0; c < 3; c++) {
                    int channel = c;
                    int[] values = clear.stream().mapToInt(v -> v[channel]).sorted().toArray();
                    row[y][c] = values[values.length / 2];
                }
            }
        }
        // (A row with nothing clear of them: as the nearest that has.)
        for (int y = y0; y <= y1; y++) {
            for (int far = 1; row[y] == null && far < h; far++) {
                row[y] = y - far >= y0 && row[y - far] != null ? row[y - far] : y + far <= y1 ? row[y + far] : null;
            }
        }
        for (int y = y0; y <= y1; y++) {
            double[] sum = new double[3];
            int n = 0;
            for (int dy = -2; dy <= 2; dy++) {
                int ny = Math.max(y0, Math.min(y1, y + dy));
                for (int c = 0; c < 3; c++) {
                    sum[c] += row[ny][c];
                }
                n++;
            }
            int colour = 0xFF000000 | (int) Math.round(sum[0] / n) << 16 | (int) Math.round(sum[1] / n) << 8 | (int) Math.round(sum[2] / n);
            for (int x = x0; x <= x1; x++) {
                if (!edge[y][x]) {
                    burst.setRGB(x, y, colour);
                }
            }
        }
    }

    /** FINAL STRIKE! written on it, as RELEASE ENERGY! was. */
    static void letter(BufferedImage burst, Font font) {
        letter(burst, font, LINES, LINE_Y, LINE_X, TALL, FIT, 37, LETTER);
    }

    /**
     * Those lines written on it in the clouds' letters' manner: each one's middle at {@code lineX}, {@code lineY}; its
     * letters {@code tall} high, squeezed until the longest line is no wider than {@code fit}; each a little askew, by
     * {@code seed}; themselves that colour ({@code fill}: the clouds' letters' grey, on a white bubble).
     */
    static void letter(BufferedImage burst, Font font, String[] lines, double[] lineY, double lineX, double tall, double fit, long seed, int fill) {
        int w = burst.getWidth() * FINE, h = burst.getHeight() * FINE;
        BufferedImage fine = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = fine.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(FINE, FINE);
        FontRenderContext context = new FontRenderContext(null, true, true);
        Random random = new Random(seed);
        // (The font's size for letters TALL high: by its own E.)
        Font unit = font.deriveFont(100F);
        double capital = unit.createGlyphVector(context, "E").getOutline().getBounds2D().getHeight();
        Font sized = font.deriveFont((float) (100 * (tall - FAT) / capital));
        // (Squeezed sideways, all alike, until the longest line fits.)
        double squeeze = 1;
        for (String text : lines) {
            double glyphs = 0, rest = 0;
            for (int i = 0; i < text.length(); i++) {
                glyphs += sized.createGlyphVector(context, text.substring(i, i + 1)).getOutline().getBounds2D().getWidth();
                rest += FAT + OUTLINE + (i > 0 ? GAP : 0);
            }
            squeeze = Math.min(squeeze, (fit - rest) / glyphs);
        }
        for (int line = 0; line < lines.length; line++) {
            String text = lines[line];
            Area[] fat = new Area[text.length()];
            double[] wide = new double[text.length()];
            double total = 0;
            for (int i = 0; i < text.length(); i++) {
                Shape glyph = AffineTransform.getScaleInstance(squeeze, 1)
                        .createTransformedShape(sized.createGlyphVector(context, text.substring(i, i + 1)).getOutline());
                Rectangle2D box = glyph.getBounds2D();
                // (Its box's middle at nothing.)
                glyph = AffineTransform.getTranslateInstance(-box.getCenterX(), -box.getCenterY()).createTransformedShape(glyph);
                Area area = new Area(glyph);
                area.add(new Area(new BasicStroke((float) FAT, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(glyph)));
                fat[i] = area;
                wide[i] = area.getBounds2D().getWidth() + OUTLINE;
                total += wide[i] + (i > 0 ? GAP : 0);
            }
            double x = lineX - total / 2;
            List<Area> placed = new ArrayList<>(), inked = new ArrayList<>();
            for (int i = 0; i < text.length(); i++) {
                AffineTransform at = AffineTransform.getTranslateInstance(x + wide[i] / 2, lineY[line] + (random.nextDouble() - 0.5) * 1.6);
                at.rotate(Math.toRadians((random.nextDouble() - 0.5) * 9));
                Area letter = fat[i].createTransformedArea(at);
                Area ink = new Area(letter);
                ink.add(new Area(new BasicStroke((float) OUTLINE, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(letter)));
                placed.add(letter);
                inked.add(ink);
                x += wide[i] + GAP;
            }
            // Their shadows under all of them, then their outlines, then themselves.
            g.setColor(new Color(SHADE));
            for (Area ink : inked) {
                g.fill(ink.createTransformedArea(AffineTransform.getTranslateInstance(SHADOW, SHADOW)));
            }
            g.setColor(new Color(INK));
            for (Area ink : inked) {
                g.fill(ink);
            }
            for (int i = 0; i < placed.size(); i++) {
                g.setColor(new Color(fill));
                g.fill(placed.get(i));
            }
        }
        g.dispose();
        // Brought down to the burst's pixels (each the mean of its FINE x FINE, by how much of each is there), over it.
        for (int y = 0; y < burst.getHeight(); y++) {
            for (int x = 0; x < burst.getWidth(); x++) {
                double alpha = 0, red = 0, green = 0, blue = 0;
                for (int dy = 0; dy < FINE; dy++) {
                    for (int dx = 0; dx < FINE; dx++) {
                        int p = fine.getRGB(x * FINE + dx, y * FINE + dy);
                        double al = (p >>> 24) / 255.0;
                        alpha += al;
                        red += (p >> 16 & 255) * al;
                        green += (p >> 8 & 255) * al;
                        blue += (p & 255) * al;
                    }
                }
                if (alpha <= 0) {
                    continue;
                }
                double cover = alpha / (FINE * FINE);
                int under = burst.getRGB(x, y);
                double underAlpha = (under >>> 24) / 255.0, outAlpha = cover + underAlpha * (1 - cover);
                int[] over = {(int) Math.round(red / alpha), (int) Math.round(green / alpha), (int) Math.round(blue / alpha)};
                int[] was = {under >> 16 & 255, under >> 8 & 255, under & 255};
                int result = (int) Math.round(outAlpha * 255) << 24;
                for (int c = 0; c < 3; c++) {
                    int value = (int) Math.round((over[c] * cover + was[c] * underAlpha * (1 - cover)) / outAlpha);
                    result |= Math.max(0, Math.min(255, value)) << (16 - 8 * c);
                }
                burst.setRGB(x, y, result);
            }
        }
    }
}
