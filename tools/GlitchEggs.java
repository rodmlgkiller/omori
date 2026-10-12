import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.Random;

/**
 * The glitches' spawn eggs: half its Minecraft mob's spawn egg (vanilla's egg in that mob's colours), half its OMORI
 * enemy (its drawing, made small), both glitching: an animated item texture (frames under each other, .mcmeta) where now
 * and then the cut jumps, the halves swap, rows slide, colours split, missing-texture squares and dead pixels flash.
 * args: spawn_egg.png spawn_egg_overlay.png spritesDir outTexturesDir outModelsDir, then per egg:
 * id:sprite:background:spots (colours in hex)
 */
public class GlitchEggs {
    static final int SIZE = 32, FRAMES = 24;

    public static void main(String[] a) throws Exception {
        BufferedImage egg = ImageIO.read(new File(a[0])), spots = ImageIO.read(new File(a[1]));
        Path sprites = Path.of(a[2]), textures = Path.of(a[3]), models = Path.of(a[4]);
        for (int k = 5; k < a.length; k++) {
            String[] p = a[k].split(":");
            String id = p[0];
            int back = Integer.parseInt(p[2], 16), dots = Integer.parseInt(p[3], 16);
            BufferedImage mob = mobEgg(egg, spots, back, dots);
            BufferedImage omori = fit(ImageIO.read(sprites.resolve(p[1] + ".png").toFile()));
            Random random = new Random(id.hashCode());
            BufferedImage strip = new BufferedImage(SIZE, SIZE * FRAMES, BufferedImage.TYPE_INT_ARGB);
            StringBuilder times = new StringBuilder();
            for (int f = 0; f < FRAMES; f++) {
                // Most frames calm (the halves as they are), some glitching, a few wild.
                float wild = f % 6 == 5 ? 1 : random.nextFloat() < 0.3F ? 0.5F : 0;
                BufferedImage frame = frame(mob, omori, random, wild);
                for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) strip.setRGB(x, f * SIZE + y, frame.getRGB(x, y));
                int time = wild >= 1 ? 1 : wild > 0 ? 2 : 4 + random.nextInt(6);
                times.append(f == 0 ? "" : ",").append("{\"index\":").append(f).append(",\"time\":").append(time).append("}");
            }
            ImageIO.write(strip, "png", textures.resolve(id + ".png").toFile());
            Files.writeString(textures.resolve(id + ".png.mcmeta"), "{\n  \"animation\": {\n    \"interpolate\": false,\n    \"frames\": [" + times + "]\n  }\n}\n");
            Files.writeString(models.resolve(id + ".json"), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"omori:item/" + id + "\"\n  }\n}\n");
            System.out.println(id + ": " + FRAMES + " frames");
        }
    }

    /** Vanilla's spawn egg in a mob's colours (its egg tinted, its spots tinted over it), at twice its size. */
    static BufferedImage mobEgg(BufferedImage egg, BufferedImage spots, int back, int dots) {
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            int c = tint(egg.getRGB(x / 2, y / 2), back), s = tint(spots.getRGB(x / 2, y / 2), dots);
            out.setRGB(x, y, (s >>> 24) >= 128 ? s : c);
        }
        return out;
    }

    static int tint(int argb, int colour) {
        int a = argb >>> 24;
        int r = (argb >> 16 & 255) * (colour >> 16 & 255) / 255, g = (argb >> 8 & 255) * (colour >> 8 & 255) / 255, b = (argb & 255) * (colour & 255) / 255;
        return a << 24 | r << 16 | g << 8 | b;
    }

    /** The drawing cut to what is drawn, made to fit 30 px (averaged down, solid or not), in the middle of the icon. */
    static BufferedImage fit(BufferedImage src) {
        int x0 = src.getWidth(), y0 = src.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < src.getHeight(); y++) for (int x = 0; x < src.getWidth(); x++) if ((src.getRGB(x, y) >>> 24) >= 128) {
            x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
        }
        int cw = x1 - x0 + 1, ch = y1 - y0 + 1;
        double scale = Math.min(30.0 / cw, 30.0 / ch);
        int w = Math.max(1, (int) Math.round(cw * scale)), h = Math.max(1, (int) Math.round(ch * scale));
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        int ox = (SIZE - w) / 2, oy = (SIZE - h) / 2;
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            int sx0 = x0 + (int) (x / scale), sx1 = Math.max(sx0 + 1, x0 + (int) ((x + 1) / scale));
            int sy0 = y0 + (int) (y / scale), sy1 = Math.max(sy0 + 1, y0 + (int) ((y + 1) / scale));
            long r = 0, g = 0, b = 0;
            int solid = 0, all = 0;
            for (int sy = sy0; sy < Math.min(sy1, src.getHeight()); sy++) for (int sx = sx0; sx < Math.min(sx1, src.getWidth()); sx++) {
                int c = src.getRGB(sx, sy);
                all++;
                if ((c >>> 24) >= 128) { solid++; r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255; }
            }
            if (solid > 0 && solid * 2 >= all) out.setRGB(ox + x, oy + y, 0xFF000000 | (int) (r / solid) << 16 | (int) (g / solid) << 8 | (int) (b / solid));
        }
        return out;
    }

    /** One frame: the mob's egg on one side of the cut, the OMORI enemy on the other, glitched as wild as {@code wild}. */
    static BufferedImage frame(BufferedImage mob, BufferedImage omori, Random random, float wild) {
        int cut = SIZE / 2 + (wild > 0 ? random.nextInt(7) - 3 : 0);
        boolean swapped = wild >= 1 && random.nextFloat() < 0.4F;
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            boolean left = x < cut;
            out.setRGB(x, y, (left != swapped ? mob : omori).getRGB(x, y));
        }
        if (wild <= 0) {
            return out;
        }
        // Rows slid sideways.
        for (int i = random.nextInt(wild >= 1 ? 4 : 2) + 1; i > 0; i--) {
            int y0 = random.nextInt(SIZE), rows = 1 + random.nextInt(3), by = (random.nextBoolean() ? 1 : -1) * (1 + random.nextInt(wild >= 1 ? 6 : 3));
            for (int y = y0; y < Math.min(SIZE, y0 + rows); y++) {
                int[] row = new int[SIZE];
                for (int x = 0; x < SIZE; x++) row[x] = out.getRGB(x, y);
                for (int x = 0; x < SIZE; x++) out.setRGB(Math.floorMod(x + by, SIZE), y, row[x]);
            }
        }
        // Colours split: the red a pixel or two off.
        if (random.nextFloat() < 0.6F) {
            int by = random.nextBoolean() ? 1 : 2;
            BufferedImage copy = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            copy.setData(out.getData());
            for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
                int c = copy.getRGB(x, y), from = copy.getRGB(Math.max(0, x - by), y);
                if ((c >>> 24) >= 128) out.setRGB(x, y, c & 0xFF00FFFF | from & 0x00FF0000);
            }
        }
        // Missing-texture squares, dead pixels.
        if (wild >= 1 && random.nextFloat() < 0.5F) {
            int px = random.nextInt(SIZE - 8), py = random.nextInt(SIZE - 8), w = 4 + random.nextInt(5), h = 4 + random.nextInt(5);
            for (int y = py; y < py + h; y++) for (int x = px; x < px + w; x++) {
                if ((out.getRGB(x, y) >>> 24) >= 128) out.setRGB(x, y, ((x / 2 + y / 2) & 1) == 0 ? 0xFFF800F8 : 0xFF000000);
            }
        }
        for (int i = random.nextInt(wild >= 1 ? 8 : 3); i > 0; i--) {
            int x = random.nextInt(SIZE), y = random.nextInt(SIZE);
            if ((out.getRGB(x, y) >>> 24) >= 128) out.setRGB(x, y, 0xFF000000 | java.awt.Color.HSBtoRGB(random.nextFloat(), 1, 1));
        }
        return out;
    }
}
