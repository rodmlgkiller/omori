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
        letter(burst, Font.createFont(Font.TRUETYPE_FONT, new File(assets, "font/omori_game.ttf")));
        ImageIO.write(canvas(burst), "png", new File(out, "final_strike.png"));
        System.out.println("bubbles: attack_again, trip, final_strike (" + W + "x" + H + ")");
        if (a.length > 1) {
            BufferedImage quest = ImageIO.read(new File(a[1]));
            File sign = new File(assets, "textures/entity/tv_house/quest.png");
            ImageIO.write(quest.getSubimage(0, 24, 128, 24), "png", sign);
            System.out.println("sign: " + sign.getName() + " (4 frames of 32x24)");
        }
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
        for (int y = LETTERS_Y0; y <= LETTERS_Y1; y++) {
            List<int[]> clear = new ArrayList<>();
            for (int x = 0; x < w; x++) {
                int p = burst.getRGB(x, y), r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                if (!edge[y][x] && (x < LETTERS_X0 || x > LETTERS_X1) && Math.min(r, Math.min(g, b)) >= 150) {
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
        for (int y = LETTERS_Y0; y <= LETTERS_Y1; y++) {
            for (int far = 1; row[y] == null && far < h; far++) {
                row[y] = y - far >= LETTERS_Y0 && row[y - far] != null ? row[y - far] : y + far <= LETTERS_Y1 ? row[y + far] : null;
            }
        }
        for (int y = LETTERS_Y0; y <= LETTERS_Y1; y++) {
            double[] sum = new double[3];
            int n = 0;
            for (int dy = -2; dy <= 2; dy++) {
                int ny = Math.max(LETTERS_Y0, Math.min(LETTERS_Y1, y + dy));
                for (int c = 0; c < 3; c++) {
                    sum[c] += row[ny][c];
                }
                n++;
            }
            int colour = 0xFF000000 | (int) Math.round(sum[0] / n) << 16 | (int) Math.round(sum[1] / n) << 8 | (int) Math.round(sum[2] / n);
            for (int x = LETTERS_X0; x <= LETTERS_X1; x++) {
                if (!edge[y][x]) {
                    burst.setRGB(x, y, colour);
                }
            }
        }
    }

    /** FINAL STRIKE! written on it, as RELEASE ENERGY! was. */
    static void letter(BufferedImage burst, Font font) {
        int w = burst.getWidth() * FINE, h = burst.getHeight() * FINE;
        BufferedImage fine = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = fine.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(FINE, FINE);
        FontRenderContext context = new FontRenderContext(null, true, true);
        Random random = new Random(37);
        // (The font's size for letters TALL high: by its own E.)
        Font unit = font.deriveFont(100F);
        double capital = unit.createGlyphVector(context, "E").getOutline().getBounds2D().getHeight();
        Font sized = font.deriveFont((float) (100 * (TALL - FAT) / capital));
        // (Squeezed sideways, all alike, until the longest line fits.)
        double squeeze = 1;
        for (String text : LINES) {
            double glyphs = 0, rest = 0;
            for (int i = 0; i < text.length(); i++) {
                glyphs += sized.createGlyphVector(context, text.substring(i, i + 1)).getOutline().getBounds2D().getWidth();
                rest += FAT + OUTLINE + (i > 0 ? GAP : 0);
            }
            squeeze = Math.min(squeeze, (FIT - rest) / glyphs);
        }
        for (int line = 0; line < LINES.length; line++) {
            String text = LINES[line];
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
            double x = LINE_X - total / 2;
            List<Area> placed = new ArrayList<>(), inked = new ArrayList<>();
            for (int i = 0; i < text.length(); i++) {
                AffineTransform at = AffineTransform.getTranslateInstance(x + wide[i] / 2, LINE_Y[line] + (random.nextDouble() - 0.5) * 1.6);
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
                g.setColor(new Color(LETTER));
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
