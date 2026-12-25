import java.awt.AlphaComposite;
import java.util.Set;
import java.util.HashSet;
import java.awt.Rectangle;
import java.awt.Polygon;
import java.awt.Point;
import java.util.List;
import java.util.ArrayList;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/**
 * SOMETHING's chase and stalking, from OMORI's own files (the barn of CATTAIL FIELD's picture frame, map 213 PHOTO
 * FRAME): the corridor's floor and wallpaper tiles (BS_BasilDeathTrap 673 and 705), the hanging cord (6 and 23), the
 * family portrait and the music stand under it, SOMETHING as OMORI walks and forms it (WS_Mari's first character and its
 * forming frames), and the pictures OMORI lays over the screen (something_border, something_engulf, something_attack,
 * hangman_something).
 *
 * <pre>java tools/SomethingChaseArt.java &lt;omoriFiles (project/)&gt; src/main/resources/assets/omori</pre>
 */
public class SomethingChaseArt {

    private static File from, to;

    public static void main(String[] args) throws Exception {
        from = new File(args[0]);
        to = new File(args[1]);
        BufferedImage trap = read("img/tilesets/BS_Blackspace.png");
        BufferedImage wall = tile(trap, 705), floor = tile(trap, 673);
        for (int i = 0; i < 4; i++) {
            write(quarter(wall, i), "textures/block/chase_wall_" + i + ".png");
            write(quarter(floor, i), "textures/block/chase_floor_" + i + ".png");
            // (OMORI draws no ceiling: the floor's boards, darker.)
            write(shade(quarter(floor, i), 0.45), "textures/block/chase_ceiling_" + i + ".png");
        }
        BufferedImage dark = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                dark.setRGB(x, y, 0xFF000000);
            }
        }
        write(dark, "textures/block/chase_dark.png");

        // The cord: its three lengths and its ring, one under the other.
        BufferedImage cord = new BufferedImage(32, 128, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = cord.createGraphics();
        int[] tiles = {6, 6, 6, 23};
        for (int i = 0; i < tiles.length; i++) {
            g.drawImage(tile(trap, tiles[i]), 0, 32 * i, null);
        }
        g.dispose();
        write(cord, "textures/chase/cord.png");

        write(read("img/characters/[SF]family_photo.png"), "textures/chase/portrait.png");
        // The music stand under the portrait (BS_Objects, its first character looking up: col 1, row 3).
        write(read("img/characters/BS_Objects.png").getSubimage(32, 96, 32, 32), "textures/chase/stand.png");

        // SOMETHING: its walk (cols 0..2) and its forming (cols 3..5), 32 x 64 a frame, rows facing down, left, right, up.
        write(read("img/characters/WS_Mari.png").getSubimage(0, 0, 192, 256), "textures/entity/something_stalker.png");

        write(read("img/pictures/something_border.png"), "textures/chase/border.png");
        write(read("img/pictures/something_engulf_1.png"), "textures/chase/eye.png");
        write(read("img/pictures/something_engulf_2.png"), "textures/chase/eyes.png");
        write(read("img/pictures/hangman_something.png"), "textures/chase/face.png");
        write(read("img/pictures/something_attack[5x2].png"), "textures/chase/tendrils.png");
        // (The many eyes without their black: only the eyes, for the walls behind a chased OMORI.)
        write(shut(read("img/pictures/something_engulf_2.png")), "textures/chase/wall_eyes.png");
        // (The closing eyes of something_border for the fear: its eyes and strokes alone, without the light in its middle.)
        write(ring(irises(read("img/pictures/something_border.png")), 150, 235), "textures/chase/border_eyes.png");
        // The hands out of its floor: SOMETHING IN THE DARK's arm, in the barn's greys (on black its blue was a stain).
        write(greys(ImageIO.read(new File(to, "textures/effect/dark_arm.png")), 2.2, 14), "textures/chase/arm.png");
        // The pale light at SOMETHING's back, for its black to be seen against the corridor's black (no picture: a light).
        write(halo(64), "textures/chase/halo.png");
        // The pale breath out of its holes: white, thinning upwards.
        BufferedImage mist = new BufferedImage(4, 32, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 32; y++) {
            for (int x = 0; x < 4; x++) {
                mist.setRGB(x, y, (int) Math.round(255 * Math.pow(y / 31.0, 1.6)) << 24 | 0xFFFFFF);
            }
        }
        write(mist, "textures/chase/mist.png");
        System.out.println("done");
    }

    private static BufferedImage greys(BufferedImage image, double times, int more) {
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                int c = image.getRGB(x, y);
                double luma = 0.3 * (c >> 16 & 255) + 0.59 * (c >> 8 & 255) + 0.11 * (c & 255);
                int v = (int) Math.min(255, luma * times + more);
                out.setRGB(x, y, c & 0xFF000000 | v << 16 | v << 8 | v);
            }
        }
        return out;
    }

    /** White, thinning from its middle out to nothing at its edge. */
    private static BufferedImage halo(int size) {
        BufferedImage out = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double dx = (x + 0.5) / size * 2 - 1, dy = (y + 0.5) / size * 2 - 1;
                double k = Math.max(0, 1 - (dx * dx + dy * dy));
                out.setRGB(x, y, (int) Math.round(255 * Math.pow(k, 0.8)) << 24 | 0xFFFFFF);
            }
        }
        return out;
    }

    private static BufferedImage read(String path) throws Exception {
        BufferedImage image = ImageIO.read(new File(from, path));
        BufferedImage argb = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = argb.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return argb;
    }

    private static void write(BufferedImage image, String path) throws Exception {
        File file = new File(to, path);
        file.getParentFile().mkdirs();
        ImageIO.write(image, "png", file);
        System.out.println(path + " " + image.getWidth() + "x" + image.getHeight());
    }

    /** Tile {@code id} of a tileset 32 tiles across, over black (OMORI draws them over black). */
    private static BufferedImage tile(BufferedImage set, int id) {
        return set.getSubimage(id % 32 * 32, id / 32 * 32, 32, 32);
    }

    /** A quarter of a 32 px tile (two blocks of the mod's), over black: 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
    private static BufferedImage quarter(BufferedImage tile, int i) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(java.awt.Color.BLACK);
        g.fillRect(0, 0, 16, 16);
        g.drawImage(tile.getSubimage(i % 2 * 16, i / 2 * 16, 16, 16), 0, 0, null);
        g.dispose();
        return out;
    }

    private static BufferedImage shade(BufferedImage in, double keep) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                int r = (int) ((c >> 16 & 255) * keep), gr = (int) ((c >> 8 & 255) * keep), b = (int) ((c & 255) * keep);
                out.setRGB(x, y, c & 0xFF000000 | r << 16 | gr << 8 | b);
            }
        }
        return out;
    }

    /** Nothing of it within {@code none} pixels of its middle, all of it from {@code full} out. */
    private static BufferedImage ring(BufferedImage in, double none, double full) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                double d = Math.hypot(x - in.getWidth() / 2.0, y - 240), k = Math.max(0, Math.min(1, (d - none) / (full - none)));
                int c = in.getRGB(x, y);
                out.setRGB(x, y, (int) ((c >>> 24) * k) << 24 | (c & 0xFFFFFF));
            }
        }
        return out;
    }

    /** Its brightness its alpha: the black of it gone (not the black of its eyes' irises: {@link #shut}, {@link #irises}). */
    static BufferedImage keyed(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y);
                int most = Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255));
                out.setRGB(x, y, most < 24 ? 0 : (Math.min(255, most * 2) << 24) | (c & 0xFFFFFF));
            }
        }
        return out;
    }

    /** {@link #keyed}, its eyes' irises kept: each shut in by its eye's white, so the black the picture's edge is not reached from. */
    static BufferedImage shut(BufferedImage in) {
        BufferedImage out = keyed(in);
        int w = in.getWidth(), h = in.getHeight();
        boolean[] black = new boolean[w * h], done = new boolean[w * h];
        for (int i = 0; i < w * h; i++) {
            int c = in.getRGB(i % w, i / w);
            black[i] = (c >>> 24) == 0 || Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) < 40;
        }
        for (int i = 0; i < w * h; i++) {
            if (black[i] && !done[i] && (i % w == 0 || i % w == w - 1 || i < w || i >= w * (h - 1))) {
                piece(black, done, i, w);
            }
        }
        for (int i = 0; i < w * h; i++) {
            if (!black[i] || done[i]) {
                continue;
            }
            List<Integer> hole = piece(black, done, i, w);
            // (Not the grain's tiny holes.)
            if (hole.size() < 24) {
                continue;
            }
            List<Integer> round = new ArrayList<>();
            for (int at : hole) {
                for (int by : disc(at, 3, w, h)) {
                    if (!black[by]) {
                        round.add(out.getRGB(by % w, by / w) >>> 24);
                    }
                }
            }
            round.sort(null);
            int solid = round.isEmpty() ? 255 : round.get(round.size() * 3 / 4);
            for (int at : hole) {
                out.setRGB(at % w, at / w, solid << 24);
            }
        }
        return out;
    }

    /**
     * The black of an eye's iris kept, as solid as the white round it (the user's, 2026-12-25: "los iris de los ojos [...]
     * se tranparentan mas que la esclera"): in each eye (a big enough piece of white), its iris is the widest black that
     * fits inside the eye's outline; the grain's tiny holes are left as they are.
     */
    static BufferedImage irises(BufferedImage in) {
        BufferedImage out = keyed(in);
        int w = in.getWidth(), h = in.getHeight();
        boolean[] white = new boolean[w * h], near = new boolean[w * h], done = new boolean[w * h];
        for (int i = 0; i < w * h; i++) {
            int c = in.getRGB(i % w, i / w);
            white[i] = (c >>> 24) != 0 && Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255)) >= 32;
        }
        for (int i = 0; i < w * h; i++) {
            if (white[i]) {
                for (int at : disc(i, 2, w, h)) {
                    near[at] = true;
                }
            }
        }
        for (int i = 0; i < w * h; i++) {
            if (!near[i] || done[i]) {
                continue;
            }
            List<Integer> eye = piece(near, done, i, w);
            List<Point> points = new ArrayList<>();
            for (int at : eye) {
                if (white[at]) {
                    points.add(new Point(at % w, at / w));
                }
            }
            if (points.size() < EYE_LEAST) {
                continue;
            }
            iris(out, white, hull(points), w, h);
        }
        return out;
    }

    /** How many pixels of white an eye has at the least (its strokes have fewer). */
    static final int EYE_LEAST = 160;

    private static void iris(BufferedImage out, boolean[] white, Polygon outline, int w, int h) {
        // (The black in its outline furthest from any white: the middle of its iris, and that far its half.)
        Rectangle box = outline.getBounds();
        int middle = -1;
        double widest = 0;
        for (int y = box.y; y < box.y + box.height; y++) {
            for (int x = box.x; x < box.x + box.width; x++) {
                if (!outline.contains(x, y) || white[y * w + x]) {
                    continue;
                }
                double far = clear(white, x, y, w, h, outline);
                if (far > widest) {
                    widest = far;
                    middle = y * w + x;
                }
            }
        }
        if (widest < 2) {
            return;
        }
        // (All of it: every black round that fits in it, wide enough not to slip through the grain.)
        int small = Math.max(2, (int) Math.round(widest * 0.55));
        Set<Integer> iris = new HashSet<>();
        for (int at : disc(middle, (int) Math.ceil(widest * 1.6), w, h)) {
            if (outline.contains(at % w, at / w) && clear(white, at % w, at / w, w, h, outline) >= small) {
                for (int in : disc(at, small, w, h)) {
                    if (!white[in]) {
                        iris.add(in);
                    }
                }
            }
        }
        // (...and out to its rim, a few pixels more, no further than a round iris that big goes.)
        double cx = iris.stream().mapToInt(at -> at % w).average().orElse(0), cy = iris.stream().mapToInt(at -> at / w).average().orElse(0);
        double far = Math.sqrt(iris.size() / Math.PI) * 1.4;
        for (int more = 0; more < 5; more++) {
            Set<Integer> next = new HashSet<>();
            for (int at : iris) {
                for (int by : disc(at, 1, w, h)) {
                    if (!white[by] && outline.contains(by % w, by / w) && Math.hypot(by % w - cx, by / w - cy) <= far) {
                        next.add(by);
                    }
                }
            }
            iris.addAll(next);
        }
        // (As solid as the white round it: the brighter of it.)
        List<Integer> round = new ArrayList<>();
        for (int at : disc(middle, (int) Math.ceil(widest) + 5, w, h)) {
            if (white[at]) {
                round.add(out.getRGB(at % w, at / w) >>> 24);
            }
        }
        round.sort(null);
        int solid = round.isEmpty() ? 255 : round.get(round.size() * 3 / 4);
        for (int at : iris) {
            out.setRGB(at % w, at / w, solid << 24);
        }
    }

    /** How far from (x, y) the nearest white, or the outline's edge, is. */
    private static double clear(boolean[] white, int x, int y, int w, int h, Polygon outline) {
        for (int r = 1; r < 80; r++) {
            for (int dy = -r; dy <= r; dy++) {
                for (int dx = -r; dx <= r; dx++) {
                    if (dx * dx + dy * dy > r * r || dx * dx + dy * dy <= (r - 1) * (r - 1)) {
                        continue;
                    }
                    int ax = x + dx, ay = y + dy;
                    if (ax < 0 || ay < 0 || ax >= w || ay >= h || white[ay * w + ax] || !outline.contains(ax, ay)) {
                        return r - 1;
                    }
                }
            }
        }
        return 80;
    }

    private static List<Integer> disc(int middle, int r, int w, int h) {
        List<Integer> found = new ArrayList<>();
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int x = middle % w + dx, y = middle / w + dy;
                if (dx * dx + dy * dy <= r * r && x >= 0 && y >= 0 && x < w && y < h) {
                    found.add(y * w + x);
                }
            }
        }
        return found;
    }

    /** The outline round those points (their convex hull). */
    private static Polygon hull(List<Point> points) {
        points.sort((a, b) -> a.x != b.x ? a.x - b.x : a.y - b.y);
        Point[] found = new Point[points.size() * 2];
        int n = 0;
        for (int pass = 0, floor = 0; pass < 2; pass++, floor = n - 1) {
            for (int k = 0; k < points.size(); k++) {
                Point p = points.get(pass == 0 ? k : points.size() - 1 - k);
                while (n >= floor + 2 && (long) (found[n - 1].x - found[n - 2].x) * (p.y - found[n - 2].y)
                        - (long) (found[n - 1].y - found[n - 2].y) * (p.x - found[n - 2].x) <= 0) {
                    n--;
                }
                found[n++] = p;
            }
            n--;
            found[n] = points.get(pass == 0 ? points.size() - 1 : 0);
            n++;
        }
        Polygon outline = new Polygon();
        for (int k = 0; k < n - 1; k++) {
            outline.addPoint(found[k].x, found[k].y);
        }
        return outline;
    }

    /** The pixels joined to {@code from} (side by side), marked done. */
    static List<Integer> piece(boolean[] set, boolean[] done, int from, int w) {
        List<Integer> found = new ArrayList<>(List.of(from));
        done[from] = true;
        for (int n = 0; n < found.size(); n++) {
            int at = found.get(n);
            for (int next : new int[] {at % w > 0 ? at - 1 : -1, at % w < w - 1 ? at + 1 : -1, at - w, at + w}) {
                if (next >= 0 && next < set.length && set[next] && !done[next]) {
                    done[next] = true;
                    found.add(next);
                }
            }
        }
        return found;
    }
}
