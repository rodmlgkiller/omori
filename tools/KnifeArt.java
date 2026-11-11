import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * OMORI's knives' pictures held (textures/item: knife_hand, dull_knife_hand, rusty_knife_hand, red_knife_hand), each
 * out of its picture for menus (knife, dull_knife, rusty_knife, red_knife: the user's own drawings of them, as the SHINY
 * KNIFE's is), the way the SHINY KNIFE's own held picture is its menu one (the user's: "es solo rotar y eliminar la
 * estrella de brillo"): turned half round, without its sparkle (what of the picture is not joined to the knife: only
 * the RED KNIFE's has one). Nothing else is touched: a pixel of the knife is the same pixel, turned.
 * <p>
 * It checks itself on the SHINY KNIFE (its held picture, made by hand, must come out the same pixel for pixel), and
 * says of each knife where its tip and its handle's middle fall once turned: the hand takes them all where it takes the
 * SHINY KNIFE (client/StabKnife is measured on that one's picture), so they should be where its are.
 * <p>
 * (The pictures for menus were made by this tool before, out of OMORI's line drawings in img/system/itemWeapons.png: the
 * user has drawn them since.)
 * <p>
 * And the sparkles themselves (textures/effect/knife_sparkle_shiny_knife.png, knife_sparkle_red_knife.png): the star of
 * the SHINY KNIFE's picture and of the RED KNIFE's, cut out, for what twinkles about their blade when they are held
 * (client/KnifeSparkles).
 * java KnifeArt.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class KnifeArt {

    static final String[] KNIVES = {"knife", "dull_knife", "rusty_knife", "red_knife"};

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/item");
        // The SHINY KNIFE: its held picture as made by hand, against what this makes of its menu one.
        BufferedImage shiny = held(ImageIO.read(new File(dir, "shiny_knife.png")), "shiny_knife"),
                byHand = ImageIO.read(new File(dir, "shiny_knife_hand.png"));
        int differ = 0;
        for (int y = 0; y < shiny.getHeight(); y++) {
            for (int x = 0; x < shiny.getWidth(); x++) {
                int made = shiny.getRGB(x, y), hand = byHand.getRGB(x, y);
                // (What is see-through is the same whatever colour is under it.)
                differ += (made >>> 24 == 0 && hand >>> 24 == 0) || made == hand ? 0 : 1;
            }
        }
        System.out.println("    the SHINY KNIFE's own held picture: " + (differ == 0 ? "the same, pixel for pixel" : differ + " PIXELS DIFFER"));
        if (differ != 0) {
            throw new IllegalStateException("the SHINY KNIFE's held picture is not its menu one turned half round without its sparkle");
        }
        for (String knife : KNIVES) {
            ImageIO.write(held(ImageIO.read(new File(dir, knife + ".png")), knife), "png", new File(dir, knife + "_hand.png"));
        }
        // The sparkle left out of the held pictures: what twinkles about the blade of the knives that have one, held
        // (client/KnifeSparkles: the SHINY KNIFE's white star, the RED KNIFE's red one).
        for (String knife : new String[] {"shiny_knife", "red_knife"}) {
            BufferedImage sparkle = sparkle(ImageIO.read(new File(dir, knife + ".png")));
            ImageIO.write(sparkle, "png", new File(a[0], "textures/effect/knife_sparkle_" + knife + ".png"));
            System.out.println(knife + "'s sparkle: " + sparkle.getWidth() + " x " + sparkle.getHeight() + " (a pixel of nothing round it)");
        }
    }

    /** A knife's picture's sparkle: all of it that is not its biggest piece (the knife), in its own box, a pixel of nothing round it. */
    static BufferedImage sparkle(BufferedImage picture) {
        BufferedImage knife = held(picture, "(its sparkle)");
        int w = picture.getWidth(), h = picture.getHeight(), x0 = w, x1 = -1, y0 = h, y1 = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                // (Of the picture, not of its knife: the knife as held is the picture's turned half round.)
                if (picture.getRGB(x, y) >>> 24 != 0 && knife.getRGB(w - 1 - x, h - 1 - y) >>> 24 == 0) {
                    x0 = Math.min(x0, x);
                    x1 = Math.max(x1, x);
                    y0 = Math.min(y0, y);
                    y1 = Math.max(y1, y);
                }
            }
        }
        if (x1 < 0) {
            throw new IllegalStateException("no sparkle in that picture");
        }
        BufferedImage out = new BufferedImage(x1 - x0 + 3, y1 - y0 + 3, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                if (picture.getRGB(x, y) >>> 24 != 0 && knife.getRGB(w - 1 - x, h - 1 - y) >>> 24 == 0) {
                    out.setRGB(x - x0 + 1, y - y0 + 1, picture.getRGB(x, y));
                }
            }
        }
        return out;
    }

    /** A knife's picture held: its biggest piece (the knife: not its sparkle), turned half round. */
    static BufferedImage held(BufferedImage picture, String name) {
        int w = picture.getWidth(), h = picture.getHeight();
        int[] piece = new int[w * h];
        int pieces = 0, knife = 0, knifeSize = 0, rest = 0;
        for (int start = 0; start < w * h; start++) {
            if (piece[start] != 0 || picture.getRGB(start % w, start / w) >>> 24 == 0) {
                continue;
            }
            int id = ++pieces, size = 0;
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            queue.add(start);
            piece[start] = id;
            while (!queue.isEmpty()) {
                int at = queue.poll();
                size++;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int x = at % w + dx, y = at / w + dy;
                        if (x >= 0 && y >= 0 && x < w && y < h && piece[y * w + x] == 0 && picture.getRGB(x, y) >>> 24 != 0) {
                            piece[y * w + x] = id;
                            queue.add(y * w + x);
                        }
                    }
                }
            }
            rest += size;
            if (size > knifeSize) {
                knifeSize = size;
                knife = id;
            }
        }
        BufferedImage held = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int tipX = -1, tipY = -1, dark = 0;
        double handleX = 0, handleY = 0;
        for (int i = 0; i < w * h; i++) {
            if (piece[i] != knife) {
                continue;
            }
            int argb = picture.getRGB(i % w, i / w), x = w - 1 - i % w, y = h - 1 - i / w;
            held.setRGB(x, y, argb);
            if (tipX < 0 || x - y > tipX - tipY) {
                tipX = x;
                tipY = y;
            }
            // (Its handle: what is dark of its lower left.)
            int light = (int) (0.299 * (argb >> 16 & 255) + 0.587 * (argb >> 8 & 255) + 0.114 * (argb & 255));
            if (light < 60 && x + (h - 1 - y) < 70) {
                handleX += x;
                handleY += y;
                dark++;
            }
        }
        System.out.printf(java.util.Locale.ROOT, "%s: %d x %d, the knife %d pixels%s; held, its tip at %d, %d and its handle's middle at %.1f, %.1f%n", name, w, h,
                knifeSize, rest > knifeSize ? ", its sparkle " + (rest - knifeSize) + " (left out)" : "", tipX, tipY, handleX / dark, handleY / dark);
        return held;
    }
}
