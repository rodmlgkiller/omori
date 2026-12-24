import java.awt.AlphaComposite;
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
        write(keyed(read("img/pictures/something_engulf_2.png")), "textures/chase/wall_eyes.png");
        // (The closing eyes of something_border for the fear: its eyes and strokes alone, without the light in its middle.)
        write(ring(keyed(read("img/pictures/something_border.png")), 150, 235), "textures/chase/border_eyes.png");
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

    /** Its brightness its alpha: the black of it gone. */
    private static BufferedImage keyed(BufferedImage in) {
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
}
