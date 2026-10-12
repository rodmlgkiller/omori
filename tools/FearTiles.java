import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The fear arenas' blocks' textures (textures/block/fear_*.png), cut from OMORI's FEAR OF HEIGHTS hallucination (map
 * 322, its tiles drawn whole by tools/headspace/Hs: the debug "flat322.png", 32 px a tile): the deep blue wallpaper with
 * its leaves, the stairs' steps, the house's floor; the black cords hanging over the wallpaper, alone (their black
 * pixels, put in the middle of the tile); and the black of the dark.
 * args: flat322.png outDir
 */
public class FearTiles {
    static final int T = 32;
    /** The wall's blue in the map (about the house's things). */
    static final int WALL_BLUE = 0x00176D;

    public static void main(String[] a) throws Exception {
        BufferedImage map = ImageIO.read(new File(a[0]));
        File out = new File(a[1]);
        write(tile(map, 128, 1600), out, "fear_wallpaper");
        write(tile(map, 320, 1600), out, "fear_stairs");
        write(tile(map, 288, 256), out, "fear_floor");
        write(cord(tile(map, 160, 1600)), out, "fear_cord");
        // The cords' black hand at their end: the one drawn (reaching up, at the top of its cord), turned upside down
        // (reaching down from the bottom of a hanging one).
        write(handDown(tile(map, 448, 1984)), out, "fear_cord_end");
        // The same hand as drawn, reaching up (from the bottom of the fear of drowning's water, as weed).
        write(handUp(tile(map, 448, 1984)), out, "fear_hand_up");
        // Under water, the cords and the hands on them sway (animated: WAVE_FRAMES frames, textures/block/*.mcmeta).
        write(wave(cord(tile(map, 160, 1600))), out, "fear_cord_wave");
        write(wave(handUp(tile(map, 448, 1984))), out, "fear_hand_up_wave");
        BufferedImage dark = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) dark.setRGB(x, y, 0xFF000000 | ((x * 7 + y * 13) % 29 == 0 ? 0x020410 : 0));
        write(dark, out, "fear_dark");
        // The house's things (the room at the top of map 322), drawn on as many blocks as they are tall.
        // The door itself (its black outline all round, 30 x 35, without its feet), on the wallpaper the wall round it has
        // (its top corners are the wall's).
        BufferedImage wallpaper = tile(map, 128, 1600);
        BufferedImage doorDrawn = scaled(crop(map, 161, 190, 30, 35), 30, 64);
        BufferedImage door = new BufferedImage(T, 2 * T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 2 * T; y++) for (int x = 0; x < T; x++) {
            int drawn = x >= 1 && x <= 30 ? doorDrawn.getRGB(x - 1, y) : 0;
            door.setRGB(x, y, drawn == 0 || (drawn & 0xFFFFFF) == WALL_BLUE ? wallpaper.getRGB(x, y % T) : drawn);
        }
        write(crop(door, 0, 32, 32, 32), out, "fear_door_lower");
        write(crop(door, 0, 0, 32, 32), out, "fear_door_upper");
        BufferedImage clock = scaled(crop(map, 128, 184, 32, 52), 32, 64);
        write(crop(clock, 0, 32, 32, 32), out, "fear_clock_lower");
        write(crop(clock, 0, 0, 32, 32), out, "fear_clock_upper");
        BufferedImage box = scaled(crop(map, 260, 225, 24, 29), 32, 32);
        write(box, out, "fear_box");
        write(boxTop(box), out, "fear_box_top");
        // The grandfather clock's wood (its sides, top, back: the 3D clock's, models/block/fear_clock_*): its drawing's
        // dark navy, grained.
        BufferedImage wood = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            boolean grain = x % 6 == 0 || (x * 5 + y / 7) % 13 == 0;
            wood.setRGB(x, y, x == 0 || x == T - 1 ? 0xFF000000 : grain ? 0xFF000412 : (y + x * 3) % 17 == 0 ? 0xFF00071F : 0xFF00082C);
        }
        write(wood, out, "fear_clock_side");
        BufferedImage window = scaled(crop(map, 316, 164, 40, 28), 64, 32);
        write(crop(window, 0, 0, 32, 32), out, "fear_window_left");
        write(crop(window, 32, 0, 32, 32), out, "fear_window_right");
    }

    static BufferedImage crop(BufferedImage img, int x0, int y0, int w, int h) {
        BufferedImage t = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) t.setRGB(x, y, img.getRGB(x0 + x, y0 + y) | 0xFF000000);
        return t;
    }

    /** Resized pixel for pixel (nearest). */
    static BufferedImage scaled(BufferedImage img, int w, int h) {
        BufferedImage t = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) t.setRGB(x, y, img.getRGB(x * img.getWidth() / w, y * img.getHeight() / h));
        return t;
    }

    /** A box's top: its body's colour all over, the tape's band across its middle. */
    static BufferedImage boxTop(BufferedImage box) {
        BufferedImage t = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        int body = box.getRGB(4, T - 6), tape = box.getRGB(T / 2, T / 2);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            boolean edge = x == 0 || y == 0 || x == T - 1 || y == T - 1;
            t.setRGB(x, y, edge ? 0xFF000000 : Math.abs(x - T / 2) < 4 ? tape : body);
        }
        return t;
    }

    /** The hand: the tile's near-black pixels upside down, its wrist (now its top rows) in the middle like the cords. */
    static BufferedImage handDown(BufferedImage t) {
        BufferedImage flipped = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) flipped.setRGB(x, T - 1 - y, t.getRGB(x, y));
        int sum = 0, n = 0;
        for (int y = 0; y < 6; y++) for (int x = 0; x < T; x++) if (dark(flipped.getRGB(x, y))) { sum += x; n++; }
        int shift = n == 0 ? 0 : T / 2 - Math.round(sum / (float) n);
        BufferedImage c = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if (dark(flipped.getRGB(x, y)) && x + shift >= 0 && x + shift < T) c.setRGB(x + shift, y, 0xFF000000);
        }
        return c;
    }

    /** Under water's sway: frames, how far each way (px). */
    static final int WAVE_FRAMES = 8, WAVE_PX = 2;

    /**
     * {@code t} swaying, its frames one under the other: each row moved sideways along a wave going up it, once round a
     * tile's height (so a cord of them goes on from block to block, and a hand on top of one).
     */
    static BufferedImage wave(BufferedImage t) {
        BufferedImage strip = new BufferedImage(T, T * WAVE_FRAMES, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < WAVE_FRAMES; f++) for (int y = 0; y < T; y++) {
            int shift = (int) Math.round(WAVE_PX * Math.sin(2 * Math.PI * (f / (double) WAVE_FRAMES + y / (double) T)));
            for (int x = 0; x < T; x++) {
                int from = x - shift;
                strip.setRGB(x, f * T + y, from >= 0 && from < T ? t.getRGB(from, y) : 0);
            }
        }
        return strip;
    }

    /** The hand as drawn (reaching up): the tile's near-black pixels, its wrist (its bottom rows) in the middle like the cords. */
    static BufferedImage handUp(BufferedImage t) {
        int sum = 0, n = 0;
        for (int y = T - 6; y < T; y++) for (int x = 0; x < T; x++) if (dark(t.getRGB(x, y))) { sum += x; n++; }
        int shift = n == 0 ? 0 : T / 2 - Math.round(sum / (float) n);
        BufferedImage c = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if (dark(t.getRGB(x, y)) && x + shift >= 0 && x + shift < T) c.setRGB(x + shift, y, 0xFF000000);
        }
        return c;
    }

    static BufferedImage tile(BufferedImage map, int x0, int y0) {
        BufferedImage t = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) t.setRGB(x, y, map.getRGB(x0 + x, y0 + y) | 0xFF000000);
        return t;
    }

    /** The cord: the tile's near-black pixels only, moved to the middle. */
    static BufferedImage cord(BufferedImage t) {
        int sum = 0, n = 0;
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) if (dark(t.getRGB(x, y))) { sum += x; n++; }
        int shift = n == 0 ? 0 : T / 2 - Math.round(sum / (float) n);
        BufferedImage c = new BufferedImage(T, T, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < T; y++) for (int x = 0; x < T; x++) {
            if (dark(t.getRGB(x, y)) && x + shift >= 0 && x + shift < T) c.setRGB(x + shift, y, 0xFF000000);
        }
        return c;
    }

    static boolean dark(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) < 30;
    }

    static void write(BufferedImage img, File dir, String name) throws Exception {
        ImageIO.write(img, "png", new File(dir, name + ".png"));
        System.out.println(name);
    }
}
