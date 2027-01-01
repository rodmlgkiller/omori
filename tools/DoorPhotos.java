import java.awt.image.BufferedImage;
import java.awt.image.IndexColorModel;
import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import javax.imageio.ImageIO;

/**
 * The photos BLACK SPACE's doors show of the zones they lead to (client/DoorPhotos; the user, 2027-01-01: "una foto polaroid de la
 * zona a la que llevan").
 *
 * <p>The polaroid is OMORI's own, of FARAWAY's album: OmoriSource img/atlases/Faraway_AlbumPictureBack_key.png (its paper: the KEY
 * and what is written over it are on the photo's place, left black here), three quarters of its size.
 *
 * <p>The photos are the mod's own zones, taken by its test client without any HUD (testmod BlackDoorTests, section
 * "door_photos": one door_photo_&lt;map&gt;.png each): their middle, as wide as the polaroid's window is, made that small; the dark ones
 * as a camera would take them, open for longer (up to {@link #BRIGHTEST} times, next to nothing of them burnt); in 256 colours of their own.
 *
 * <pre>java tools/DoorPhotos.java &lt;Faraway_AlbumPictureBack_key.png&gt; &lt;folder with the shots&gt; &lt;src/main/resources/assets/omori/textures/blackspace/photos&gt;</pre>
 */
public final class DoorPhotos {

    /** OMORI's polaroid, and its window in it. */
    private static final int FROM_W = 352, FROM_H = 422, X0 = 12, Y0 = 26, X1 = 341, Y1 = 338;
    /** The mod's: its size, and its photos' (client/DoorPhotos has the same). */
    private static final int FRAME_W = 264, FRAME_H = 317, PHOTO_W = 245, PHOTO_H = 232;
    private static final double BRIGHTEST = 3;
    private static final String SHOT = "door_photo_";

    public static void main(String[] args) throws Exception {
        File to = new File(args[2]);
        Files.createDirectories(to.toPath());
        ImageIO.write(indexed(frame(ImageIO.read(new File(args[0]))), true), "png", new File(to, "polaroid.png"));
        blurred(new File(to, "polaroid.png"));
        File[] shots = new File(args[1]).listFiles((dir, name) -> name.contains(SHOT) && name.endsWith(".png"));
        Arrays.sort(shots);
        long size = 0;
        for (File shot : shots) {
            String map = shot.getName().substring(shot.getName().indexOf(SHOT) + SHOT.length());
            File out = new File(to, map);
            ImageIO.write(indexed(photo(ImageIO.read(shot), map), false), "png", out);
            blurred(out);
            size += out.length();
        }
        System.out.println(shots.length + " photos, " + size / 1024 + " KB; the polaroid " + new File(to, "polaroid.png").length() / 1024 + " KB");
    }

    /** Drawn smooth at any size (they are photos, not pixel art), nothing of one edge on the other. */
    private static void blurred(File picture) throws Exception {
        Files.writeString(new File(picture.getPath() + ".mcmeta").toPath(), "{\n  \"texture\": {\n    \"blur\": true,\n    \"clamp\": true\n  }\n}\n");
    }

    private static BufferedImage frame(BufferedImage from) {
        if (from.getWidth() != FROM_W || from.getHeight() != FROM_H) {
            throw new IllegalArgumentException("not OMORI's polaroid: " + from.getWidth() + "x" + from.getHeight());
        }
        BufferedImage cleared = new BufferedImage(FROM_W, FROM_H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < FROM_H; y++) {
            for (int x = 0; x < FROM_W; x++) {
                cleared.setRGB(x, y, x >= X0 && x < X1 && y >= Y0 && y < Y1 ? 0xFF000000 : from.getRGB(x, y));
            }
        }
        return scaled(cleared, 0, 0, FROM_W, FROM_H, FRAME_W, FRAME_H);
    }

    private static BufferedImage photo(BufferedImage shot, String name) {
        int h = shot.getHeight(), w = Math.min(shot.getWidth(), (int) Math.round(h * PHOTO_W / (double) PHOTO_H));
        BufferedImage small = scaled(shot, (shot.getWidth() - w) / 2.0, 0, w, h, PHOTO_W, PHOTO_H);
        // As bright as it can be with (almost) nothing of it burnt.
        int[] many = new int[256];
        for (int c : pixels(small)) {
            many[Math.max(c >> 16 & 255, Math.max(c >> 8 & 255, c & 255))]++;
        }
        int top = 255;
        for (int over = many[255]; top > 1 && over < PHOTO_W * PHOTO_H / 150; over += many[--top]) {
        }
        double gain = Math.max(1, Math.min(BRIGHTEST, 240.0 / top));
        System.out.printf("%s: brightest %d, x %.2f%n", name, top, gain);
        for (int y = 0; y < PHOTO_H; y++) {
            for (int x = 0; x < PHOTO_W; x++) {
                int c = small.getRGB(x, y);
                small.setRGB(x, y, 0xFF000000 | bright(c >> 16 & 255, gain) << 16 | bright(c >> 8 & 255, gain) << 8 | bright(c & 255, gain));
            }
        }
        return small;
    }

    private static int bright(int value, double gain) {
        return (int) Math.min(255, Math.round(value * gain));
    }

    /** That part of a picture made that size: each new pixel the mean of all it covers (what is see-through counting as little). */
    private static BufferedImage scaled(BufferedImage from, double left, double top, double width, double height, int w, int h) {
        BufferedImage to = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        double sx = width / w, sy = height / h;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                double x0 = left + x * sx, x1 = x0 + sx, y0 = top + y * sy, y1 = y0 + sy, a = 0, r = 0, g = 0, b = 0, all = 0;
                for (int v = (int) y0; v < Math.min(from.getHeight(), Math.ceil(y1)); v++) {
                    for (int u = (int) x0; u < Math.min(from.getWidth(), Math.ceil(x1)); u++) {
                        double part = (Math.min(u + 1, x1) - Math.max(u, x0)) * (Math.min(v + 1, y1) - Math.max(v, y0));
                        int c = from.getRGB(u, v);
                        double alpha = part * (c >>> 24);
                        all += part;
                        a += alpha;
                        r += alpha * (c >> 16 & 255);
                        g += alpha * (c >> 8 & 255);
                        b += alpha * (c & 255);
                    }
                }
                if (a > 0) {
                    to.setRGB(x, y, (int) Math.round(a / all) << 24 | (int) Math.round(r / a) << 16 | (int) Math.round(g / a) << 8 | (int) Math.round(b / a));
                }
            }
        }
        return to;
    }

    private static int[] pixels(BufferedImage image) {
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    /** The picture in 256 colours of its own (its colours halved over and over where they are most apart, the mean of each part). */
    private static BufferedImage indexed(BufferedImage image, boolean seeThrough) {
        int[] all = pixels(image);
        List<int[]> boxes = new ArrayList<>();
        int[] opaque = Arrays.stream(all).filter(c -> c >>> 24 >= 128).toArray();
        boxes.add(opaque);
        int most = seeThrough ? 255 : 256;
        while (boxes.size() < most) {
            int widest = -1, channel = 0;
            double far = 0;
            for (int i = 0; i < boxes.size(); i++) {
                for (int shift = 16; shift >= 0; shift -= 8) {
                    int low = 255, high = 0;
                    for (int c : boxes.get(i)) {
                        low = Math.min(low, c >> shift & 255);
                        high = Math.max(high, c >> shift & 255);
                    }
                    double apart = (high - low) * Math.sqrt(Math.sqrt(boxes.get(i).length));
                    if (high > low && apart > far) {
                        far = apart;
                        widest = i;
                        channel = shift;
                    }
                }
            }
            if (widest < 0) {
                break;
            }
            int shift = channel;
            int[] box = Arrays.stream(boxes.get(widest)).boxed().sorted(Comparator.comparingInt(c -> c >> shift & 255)).mapToInt(c -> c).toArray();
            int cut = box.length / 2;
            while (cut < box.length && (box[cut] >> shift & 255) == (box[cut - 1] >> shift & 255)) {
                cut++;
            }
            if (cut == box.length) {
                cut = box.length / 2;
                while ((box[cut] >> shift & 255) == (box[cut - 1] >> shift & 255)) {
                    cut--;
                }
            }
            boxes.set(widest, Arrays.copyOfRange(box, 0, cut));
            boxes.add(Arrays.copyOfRange(box, cut, box.length));
        }
        byte[][] of = new byte[4][boxes.size() + (seeThrough ? 1 : 0)];
        int[] colours = new int[boxes.size()];
        for (int i = 0; i < colours.length; i++) {
            long r = 0, g = 0, b = 0;
            for (int c : boxes.get(i)) {
                r += c >> 16 & 255;
                g += c >> 8 & 255;
                b += c & 255;
            }
            int n = boxes.get(i).length;
            colours[i] = (int) Math.round(r / (double) n) << 16 | (int) Math.round(g / (double) n) << 8 | (int) Math.round(b / (double) n);
            of[0][i] = (byte) (colours[i] >> 16);
            of[1][i] = (byte) (colours[i] >> 8);
            of[2][i] = (byte) colours[i];
            of[3][i] = (byte) 255;
        }
        IndexColorModel model = new IndexColorModel(8, of[0].length, of[0], of[1], of[2], of[3]);
        BufferedImage out = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_BYTE_INDEXED, model);
        java.util.Map<Integer, Integer> nearest = new java.util.HashMap<>();
        for (int i = 0; i < all.length; i++) {
            int index = all[i] >>> 24 < 128 ? colours.length : nearest.computeIfAbsent(all[i] & 0xFFFFFF, c -> {
                int best = 0, least = Integer.MAX_VALUE;
                for (int k = 0; k < colours.length; k++) {
                    int dr = (c >> 16 & 255) - (colours[k] >> 16 & 255), dg = (c >> 8 & 255) - (colours[k] >> 8 & 255), db = (c & 255) - (colours[k] & 255);
                    int off = 3 * dr * dr + 4 * dg * dg + 2 * db * db;
                    if (off < least) {
                        least = off;
                        best = k;
                    }
                }
                return best;
            });
            out.getRaster().setSample(i % image.getWidth(), i / image.getWidth(), 0, index);
        }
        return out;
    }
}
