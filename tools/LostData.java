import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * LOST DATA's item texture: a scrap of black (the shape of the user's drawing, its ragged steps), glitching all the
 * time: an animated texture (frames under each other, .mcmeta, uneven times) where rows slide, its edges split red and
 * cyan, static and dead pixels flash, lines go missing, missing-texture squares and inverted bands burst in, and
 * hardly a frame is still.
 * args: drawing.png outTexture.png
 */
public class LostData {
    static final int SIZE = 32, FRAMES = 40;
    static final int RED = 0xFFFF2B4E, CYAN = 0xFF2BF6FF, WHITE = 0xFFF4F4F4, MAGENTA = 0xFFF800F8, BLACK = 0xFF000000;

    public static void main(String[] a) throws Exception {
        BufferedImage drawing = ImageIO.read(new File(a[0]));
        boolean[][] shape = shape(drawing);
        Random random = new Random(0x105DA7AL);
        BufferedImage strip = new BufferedImage(SIZE, SIZE * FRAMES, BufferedImage.TYPE_INT_ARGB);
        StringBuilder times = new StringBuilder();
        for (int f = 0; f < FRAMES; f++) {
            // A few frames nearly still, most glitching, every few a wild one.
            float wild = f % 5 == 4 ? 1 : random.nextFloat() < 0.65F ? 0.5F : 0.1F;
            BufferedImage frame = frame(shape, random, wild);
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) strip.setRGB(x, f * SIZE + y, frame.getRGB(x, y));
            int time = wild >= 1 ? 1 : wild > 0.3F ? 1 + random.nextInt(2) : 2 + random.nextInt(4);
            times.append(f == 0 ? "" : ",").append("{\"index\":").append(f).append(",\"time\":").append(time).append("}");
        }
        ImageIO.write(strip, "png", new File(a[1]));
        Files.writeString(Path.of(a[1] + ".mcmeta"), "{\n  \"animation\": {\n    \"interpolate\": false,\n    \"frames\": [" + times + "]\n  }\n}\n");
        System.out.println("lost_data: " + FRAMES + " frames");
    }

    /** The drawing's black, made 22 x 28 in the middle of 32 x 32. */
    static boolean[][] shape(BufferedImage d) {
        boolean[][] s = new boolean[SIZE][SIZE];
        int w = 22, h = 28, x0 = (SIZE - w) / 2, y0 = (SIZE - h) / 2;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int sx = (int) ((x + 0.5) * d.getWidth() / w), sy = (int) ((y + 0.5) * d.getHeight() / h);
            s[y0 + y][x0 + x] = (d.getRGB(sx, sy) >>> 24) > 127;
        }
        return s;
    }

    static int dark(Random r) {
        int v = 3 + r.nextInt(16);
        return 0xFF000000 | v << 16 | v << 8 | v;
    }

    static BufferedImage frame(boolean[][] shape, Random r, float wild) {
        BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        // Its black, never quite the same black.
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) if (shape[y][x]) img.setRGB(x, y, dark(r));
        // Its edges split: red on its left, cyan on its right (now and then the other way round).
        boolean swap = r.nextFloat() < 0.3F;
        int split = wild >= 1 ? 2 : 1;
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            if (!shape[y][x]) continue;
            for (int k = 1; k <= split; k++) {
                if (x - k >= 0 && !shape[y][x - k] && r.nextFloat() < 0.75F) img.setRGB(x - k, y, swap ? CYAN : RED);
                if (x + k < SIZE && !shape[y][x + k] && r.nextFloat() < 0.75F) img.setRGB(x + k, y, swap ? RED : CYAN);
            }
        }
        // Rows sliding sideways (a few, or many).
        int slides = wild >= 1 ? 4 + r.nextInt(4) : wild > 0.3F ? 1 + r.nextInt(3) : r.nextInt(2);
        for (int i = 0; i < slides; i++) {
            int y = r.nextInt(SIZE), rows = 1 + r.nextInt(wild >= 1 ? 6 : 3), by = (r.nextBoolean() ? 1 : -1) * (1 + r.nextInt(wild >= 1 ? 6 : 3));
            for (int yy = y; yy < Math.min(SIZE, y + rows); yy++) slide(img, yy, by);
        }
        // Static: white and coloured dead pixels, in it and round it.
        int dots = wild >= 1 ? 40 : wild > 0.3F ? 14 : 4;
        for (int i = 0; i < dots; i++) {
            int x = r.nextInt(SIZE), y = r.nextInt(SIZE);
            if ((img.getRGB(x, y) >>> 24) == 0 && r.nextFloat() < 0.6F) continue;
            img.setRGB(x, y, switch (r.nextInt(4)) { case 0 -> RED; case 1 -> CYAN; default -> WHITE; });
        }
        // Lines gone missing.
        int gaps = wild >= 1 ? 3 : wild > 0.3F ? r.nextInt(2) : 0;
        for (int i = 0; i < gaps; i++) {
            int y = r.nextInt(SIZE);
            for (int x = 0; x < SIZE; x++) img.setRGB(x, y, 0);
        }
        if (wild >= 1 || wild > 0.3F && r.nextFloat() < 0.35F) {
            // A missing-texture square, or a band of it inverted (white, its black specks).
            int bx = r.nextInt(SIZE - 8), by = r.nextInt(SIZE - 6), bw = 4 + r.nextInt(8), bh = 2 + r.nextInt(5);
            boolean missing = r.nextBoolean();
            for (int y = by; y < Math.min(SIZE, by + bh); y++) for (int x = bx; x < Math.min(SIZE, bx + bw); x++) {
                if ((img.getRGB(x, y) >>> 24) == 0 && !missing) continue;
                img.setRGB(x, y, missing ? ((x / 2 + y / 2) % 2 == 0 ? MAGENTA : BLACK) : r.nextFloat() < 0.15F ? dark(r) : WHITE);
            }
        }
        return img;
    }

    /** A row moved sideways, wrapping round. */
    static void slide(BufferedImage img, int y, int by) {
        int[] row = new int[SIZE];
        for (int x = 0; x < SIZE; x++) row[x] = img.getRGB(x, y);
        for (int x = 0; x < SIZE; x++) img.setRGB(Math.floorMod(x + by, SIZE), y, row[x]);
    }
}
