import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Locale;

/**
 * STAB's animation with each of OMORI's other knives (the user's: "haz que cambie el cuchillo de la animacion segun el
 * que tenga el jugador"): textures/effect/stab_knife.png, stab_dull_knife.png, stab_rusty_knife.png, stab_red_knife.png,
 * out of STAB's own strip (textures/effect/stab.png: OMORI's knife thrust, the SHINY KNIFE's, 7 frames of 257 x 96) and
 * each knife's picture held (textures/item/(id)_hand.png: the user's own drawing of it, without its sparkle).
 * <p>
 * The strip's knife is one drawing: moved about (frames 0 to 3), then turned a little and thrust in (4 and 5: its blade
 * cut off where it goes in, a black burst behind it), then gone (6). Where it is in each is found by laying the SHINY
 * KNIFE's held picture over it (turned, scaled and moved until it covers it best: its dark handle on its dark handle, its
 * blade on its blade); each other knife's picture is then drawn the same way in its place, and in the thrust frames cut
 * off at the same line, over the burst (what of the frame is not its knife).
 * <p>
 * It says how well the SHINY KNIFE's picture covers the strip's knife in each frame (the share of the strip's knife under
 * it, and of it over the strip's knife): if the strip or the pictures change and that falls, look at what comes out.
 * java StabKnives.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class StabKnives {

    static final String[] KNIVES = {"knife", "dull_knife", "rusty_knife", "red_knife"};
    static final int FRAME_W = 257, FRAME_H = 96, FRAMES = 7;
    /** The held picture's handle's middle and tip (as client/StabKnife has them): the way its blade goes. */
    static final double HANDLE_X = 22.13, HANDLE_Y = 86.61, TIP_X = 90.5, TIP_Y = 14.5;

    /** Sprite to frame: turned by {@code angle} (radians, clockwise on screen), scaled, its handle's middle put at (x, y). */
    record Fit(boolean flipped, double angle, double scale, double x, double y) {
        double[] toFrame(double sx, double sy) {
            double dx = (sx - HANDLE_X) * scale, dy = (sy - HANDLE_Y) * scale * (flipped ? -1 : 1), c = Math.cos(angle), s = Math.sin(angle);
            return new double[] {x + dx * c - dy * s, y + dx * s + dy * c};
        }

        double[] toSprite(double fx, double fy) {
            double dx = fx - x, dy = fy - y, c = Math.cos(angle), s = Math.sin(angle);
            return new double[] {HANDLE_X + (dx * c + dy * s) / scale, HANDLE_Y + (-dx * s + dy * c) / scale * (flipped ? -1 : 1)};
        }

        Fit moved(double dx, double dy) {
            return new Fit(flipped, angle, scale, x + dx, y + dy);
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "%sturned %.1f deg, x %.3f, handle at %.1f, %.1f", flipped ? "its other face, " : "",
                    Math.toDegrees(angle), scale, x, y);
        }
    }

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        BufferedImage strip = ImageIO.read(new File(assets, "textures/effect/stab.png"));
        if (strip.getWidth() != FRAME_W || strip.getHeight() != FRAME_H * FRAMES) {
            throw new IllegalStateException("stab.png is not " + FRAMES + " frames of " + FRAME_W + " x " + FRAME_H);
        }
        int[][][] frames = new int[FRAMES][FRAME_H][FRAME_W];
        for (int k = 0; k < FRAMES; k++) {
            for (int y = 0; y < FRAME_H; y++) {
                for (int x = 0; x < FRAME_W; x++) {
                    frames[k][y][x] = strip.getRGB(x, k * FRAME_H + y);
                }
            }
        }
        BufferedImage shiny = ImageIO.read(new File(assets, "textures/item/shiny_knife_hand.png"));
        double[] along = along(shiny);

        // Frames 0 to 3: the same drawing, moved (how far: found here, checked to be the very same pixels).
        int[] moved = new int[4];
        for (int k = 1; k < 4; k++) {
            moved[k] = shiftOf(frames[0], frames[k]);
        }
        System.out.printf("frames 1 to 3 are frame 0 moved by %d, %d and %d%n", moved[1], moved[2], moved[3]);
        Fit whole = fit(shiny, along, frames[0], 1, null);
        System.out.println("frame 0: " + whole + "; " + cover(shiny, frames[0], whole, along, 1));
        // The thrust: turned a little more, its front cut off and a burst behind it: by its handle and the back of its blade.
        Fit[] thrust = new Fit[2];
        for (int k = 0; k < 2; k++) {
            thrust[k] = fit(shiny, along, frames[4 + k], PART, k == 0 ? whole.moved(79, 18) : thrust[0]);
            System.out.println("frame " + (4 + k) + ": " + thrust[k] + "; " + cover(shiny, frames[4 + k], thrust[k], along, PART));
        }

        for (String knife : KNIVES) {
            BufferedImage picture = ImageIO.read(new File(assets, "textures/item/" + knife + "_hand.png"));
            BufferedImage out = new BufferedImage(FRAME_W, FRAME_H * FRAMES, BufferedImage.TYPE_INT_ARGB);
            for (int k = 0; k < 4; k++) {
                int[][] drawn = draw(picture, whole.moved(moved[k], 0), FRAME_W);
                put(out, k, drawn);
            }
            for (int k = 0; k < 2; k++) {
                put(out, 4 + k, thrustFrame(frames[4 + k], shiny, picture, thrust[k]));
            }
            ImageIO.write(out, "png", new File(assets, "textures/effect/stab_" + knife + ".png"));
            System.out.println("stab_" + knife + ".png");
        }
    }

    /** How much of the knife (from its handle's end, of its length) the thrust frames are fitted by: the rest is cut off or behind the burst. */
    static final double PART = 0.6;

    // ---------------------------------------------------------------- the picture

    /** The picture's knife along its blade: {least, most} of its pixels' places along the way from its handle to its tip. */
    static double[] along(BufferedImage picture) {
        double least = Double.MAX_VALUE, most = -Double.MAX_VALUE;
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                if (picture.getRGB(x, y) >>> 24 != 0) {
                    double t = alongAt(x, y);
                    least = Math.min(least, t);
                    most = Math.max(most, t);
                }
            }
        }
        return new double[] {least, most};
    }

    static double alongAt(double x, double y) {
        double dx = TIP_X - HANDLE_X, dy = TIP_Y - HANDLE_Y, length = Math.hypot(dx, dy);
        return ((x - HANDLE_X) * dx + (y - HANDLE_Y) * dy) / length;
    }

    static int lum(int argb) {
        return (299 * (argb >> 16 & 255) + 587 * (argb >> 8 & 255) + 114 * (argb & 255)) / 1000;
    }

    static boolean solid(int argb) {
        return argb >>> 24 >= 128;
    }

    // ---------------------------------------------------------------- finding the strip's knife

    /** How far right frame {@code b} is frame {@code a} moved (the same pixels: anything else is an error). */
    static int shiftOf(int[][] a, int[][] b) {
        for (int dx = -FRAME_W; dx < FRAME_W; dx++) {
            boolean same = true;
            for (int y = 0; y < FRAME_H && same; y++) {
                for (int x = 0; x < FRAME_W && same; x++) {
                    int from = x - dx, was = from >= 0 && from < FRAME_W ? a[y][from] : 0;
                    same = solid(was) == solid(b[y][x]) && (!solid(was) || was == b[y][x]);
                }
            }
            if (same) {
                return dx;
            }
        }
        throw new IllegalStateException("a frame of the first four is not the first one moved");
    }

    /**
     * How well the picture, put by {@code fit}, lies on the frame's knife (more is better): each of its pixels (of the
     * first {@code part} of its length) on a pixel of the frame as dark or as light as itself, and nothing of the frame
     * just outside it.
     */
    static double score(BufferedImage picture, double[] along, int[][] frame, Fit fit, double part, int step) {
        double score = 0;
        int w = picture.getWidth(), h = picture.getHeight();
        for (int y = 0; y < FRAME_H; y += step) {
            for (int x = 0; x < FRAME_W; x += step) {
                double[] at = fit.toSprite(x + 0.5, y + 0.5);
                if ((alongAt(at[0], at[1]) - along[0]) / (along[1] - along[0]) > part) {
                    continue;
                }
                int px = (int) Math.floor(at[0]), py = (int) Math.floor(at[1]);
                int argb = px >= 0 && py >= 0 && px < w && py < h ? picture.getRGB(px, py) : 0;
                boolean in = argb >>> 24 != 0, there = solid(frame[y][x]);
                if (in && there) {
                    // (As dark or as light as each other: 1; black on white: -1, as bad as nothing there. That is what
                    // tells its handle's end from its tip's.)
                    score += 1 - 2 * Math.abs(lum(argb) - lum(frame[y][x])) / 255.0;
                } else if (in != there) {
                    // (The picture's knife where the frame has none, or the frame's knife where the picture has none.)
                    score -= 1;
                }
            }
        }
        return score;
    }

    /**
     * Where the frame's knife is: the turn, scale and place of the picture that lies on it best. From nothing ({@code from}
     * null: any turn, by where the frame's pixels are), or from near a first guess.
     */
    static Fit fit(BufferedImage picture, double[] along, int[][] frame, double part, Fit from) {
        Fit best = from;
        double bestScore = from == null ? -Double.MAX_VALUE : score(picture, along, frame, from, part, 2);
        if (from == null) {
            // The frame's knife's middle and the picture's: put one on the other for every turn and scale, then look about.
            double fx = 0, fy = 0, px = 0, py = 0;
            int fn = 0, pn = 0;
            for (int y = 0; y < FRAME_H; y++) {
                for (int x = 0; x < FRAME_W; x++) {
                    if (solid(frame[y][x])) {
                        fx += x + 0.5;
                        fy += y + 0.5;
                        fn++;
                    }
                }
            }
            for (int y = 0; y < picture.getHeight(); y++) {
                for (int x = 0; x < picture.getWidth(); x++) {
                    if (picture.getRGB(x, y) >>> 24 != 0) {
                        px += x + 0.5;
                        py += y + 0.5;
                        pn++;
                    }
                }
            }
            fx /= fn;
            fy /= fn;
            px /= pn;
            py /= pn;
            // (Either face of it: the strip's knife shows the other one than OMORI's picture of it does.)
            for (int face = 0; face < 2; face++) {
                for (double angle = 0; angle < 360; angle += 3) {
                    for (double scale = 0.8; scale <= 2.001; scale += 0.05) {
                        Fit turned = new Fit(face == 1, Math.toRadians(angle), scale, 0, 0);
                        double[] middle = turned.toFrame(px, py);
                        Fit placed = turned.moved(fx - middle[0], fy - middle[1]);
                        double s = score(picture, along, frame, placed, part, 3);
                        if (s > bestScore) {
                            bestScore = s;
                            best = placed;
                        }
                    }
                }
            }
        }
        // Closer and closer about the best so far.
        double[][] rounds = from == null ? new double[][] {{2, 0.03, 3}, {1, 0.02, 1.5}, {0.5, 0.01, 0.75}, {0.25, 0.005, 0.4}, {0.1, 0.002, 0.2}}
                : new double[][] {{4, 0.04, 4}, {2, 0.03, 2}, {1, 0.02, 1}, {0.5, 0.01, 0.5}, {0.25, 0.005, 0.25}, {0.1, 0.002, 0.12}};
        for (double[] round : rounds) {
            boolean better = true;
            int turns = 0;
            while (better && turns++ < 60) {
                better = false;
                for (int da = -1; da <= 1; da++) {
                    for (int ds = -1; ds <= 1; ds++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            for (int dy = -1; dy <= 1; dy++) {
                                Fit tried = new Fit(best.flipped, best.angle + Math.toRadians(da * round[0]), best.scale + ds * round[1],
                                        best.x + dx * round[2], best.y + dy * round[2]);
                                // (From a first guess: the same drawing, a little turned: no other size, no other way round.)
                                if (from != null && (Math.abs(tried.scale / from.scale - 1) > 0.12 || Math.abs(tried.angle - from.angle) > Math.toRadians(30))) {
                                    continue;
                                }
                                double s = score(picture, along, frame, tried, part, 1);
                                if (s > bestScore + 1e-9) {
                                    bestScore = s;
                                    best = tried;
                                    better = true;
                                }
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /** What to say of a fit: how much of the picture's knife has the frame's under it, and how much of the frame's is under it. */
    static String cover(BufferedImage picture, int[][] frame, Fit fit, double[] along, double part) {
        int in = 0, onFrame = 0, ofFrame = 0, under = 0;
        for (int y = 0; y < picture.getHeight(); y++) {
            for (int x = 0; x < picture.getWidth(); x++) {
                if (picture.getRGB(x, y) >>> 24 == 0 || (alongAt(x, y) - along[0]) / (along[1] - along[0]) > part) {
                    continue;
                }
                in++;
                double[] at = fit.toFrame(x + 0.5, y + 0.5);
                int fx = (int) Math.floor(at[0]), fy = (int) Math.floor(at[1]);
                onFrame += fx >= 0 && fy >= 0 && fx < FRAME_W && fy < FRAME_H && solid(frame[fy][fx]) ? 1 : 0;
            }
        }
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                if (!solid(frame[y][x])) {
                    continue;
                }
                double[] at = fit.toSprite(x + 0.5, y + 0.5);
                if ((alongAt(at[0], at[1]) - along[0]) / (along[1] - along[0]) > part) {
                    continue;
                }
                ofFrame++;
                under += opaqueAt(picture, at[0], at[1]) ? 1 : 0;
            }
        }
        return String.format(Locale.ROOT, "%.1f%% of the SHINY KNIFE's picture on the strip's knife, %.1f%% of the strip's knife under it%s",
                100.0 * onFrame / in, 100.0 * under / Math.max(1, ofFrame), part < 1 ? " (its first " + Math.round(part * 100) + "%)" : "");
    }

    static boolean opaqueAt(BufferedImage picture, double x, double y) {
        int px = (int) Math.floor(x), py = (int) Math.floor(y);
        return px >= 0 && py >= 0 && px < picture.getWidth() && py < picture.getHeight() && picture.getRGB(px, py) >>> 24 != 0;
    }

    // ---------------------------------------------------------------- drawing a knife in a frame

    /**
     * A knife's picture as {@code fit} puts it in a frame, no further right than {@code upTo}: each pixel of the frame the
     * colour of what of the picture falls on it (sixteen points of it looked up), there if half of them or more are.
     */
    static int[][] draw(BufferedImage picture, Fit fit, int upTo) {
        int[][] out = new int[FRAME_H][FRAME_W];
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < Math.min(FRAME_W, upTo); x++) {
                int n = 0;
                long r = 0, g = 0, b = 0;
                for (int sy = 0; sy < 4; sy++) {
                    for (int sx = 0; sx < 4; sx++) {
                        double[] at = fit.toSprite(x + (sx + 0.5) / 4, y + (sy + 0.5) / 4);
                        int px = (int) Math.floor(at[0]), py = (int) Math.floor(at[1]);
                        if (px < 0 || py < 0 || px >= picture.getWidth() || py >= picture.getHeight()) {
                            continue;
                        }
                        int argb = picture.getRGB(px, py);
                        if (argb >>> 24 != 0) {
                            n++;
                            r += argb >> 16 & 255;
                            g += argb >> 8 & 255;
                            b += argb & 255;
                        }
                    }
                }
                if (n >= 8) {
                    out[y][x] = 0xFF000000 | (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
                }
            }
        }
        return out;
    }

    static void put(BufferedImage out, int frame, int[][] pixels) {
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                out.setRGB(x, frame * FRAME_H + y, pixels[y][x]);
            }
        }
    }

    /**
     * A thrust frame with another knife: the frame's burst (what of it is not its knife: not under the SHINY KNIFE's
     * picture nor within two pixels of it; and everything from where its blade is cut off on), and that knife's picture
     * over it, cut off at the same line. Where the frame's knife was and the other knife is not (a chip of its edge), next
     * to the burst: the burst goes on under it.
     */
    static int[][] thrustFrame(int[][] frame, BufferedImage shiny, BufferedImage picture, Fit fit) {
        boolean[][] knife = new boolean[FRAME_H][FRAME_W];
        int[][] own = draw(shiny, fit, FRAME_W);
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                for (int dy = -2; dy <= 2 && !knife[y][x]; dy++) {
                    for (int dx = -2; dx <= 2 && !knife[y][x]; dx++) {
                        int px = x + dx, py = y + dy;
                        knife[y][x] = px >= 0 && py >= 0 && px < FRAME_W && py < FRAME_H && own[py][px] != 0;
                    }
                }
            }
        }
        // Where its blade is cut off: past the last light pixel of the frame's knife.
        int cut = 0;
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                if (knife[y][x] && solid(frame[y][x]) && lum(frame[y][x]) >= 128) {
                    cut = Math.max(cut, x + 1);
                }
            }
        }
        int[][] out = new int[FRAME_H][FRAME_W];
        boolean[][] burst = new boolean[FRAME_H][FRAME_W];
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                if (solid(frame[y][x]) && (!knife[y][x] || x >= cut)) {
                    out[y][x] = frame[y][x];
                    burst[y][x] = lum(frame[y][x]) < 96;
                }
            }
        }
        // The burst on under where the frame's knife was, three pixels in from its own dark pixels.
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < cut; x++) {
                if (!knife[y][x] || out[y][x] != 0) {
                    continue;
                }
                boolean by = false;
                for (int dy = -3; dy <= 3 && !by; dy++) {
                    for (int dx = -3; dx <= 3 && !by; dx++) {
                        int px = x + dx, py = y + dy;
                        by = px >= 0 && py >= 0 && px < FRAME_W && py < FRAME_H && burst[py][px];
                    }
                }
                if (by) {
                    out[y][x] = 0xFF000000;
                }
            }
        }
        int[][] drawn = draw(picture, fit, cut);
        for (int y = 0; y < FRAME_H; y++) {
            for (int x = 0; x < FRAME_W; x++) {
                if (drawn[y][x] != 0) {
                    out[y][x] = drawn[y][x];
                }
            }
        }
        return out;
    }
}
