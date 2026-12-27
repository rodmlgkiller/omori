import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * STRANGER's HERBAL REMEDY strip (the user, 2026-12-27: the skill of THE DREAMER: PRELUDE's animation on itself, "sin
 * burbuja de dialogo oscurecido"): the Dreamer's animation 118 (the leaf eaten; 117, its speech bubble, left out) from
 * the mod installed on this machine, then OMORI's heal hearts (animation 212, as the mod's cookies.png has them), all of
 * it darkened.
 * <p>
 * java -cp gson.jar tools/stranger/HerbalStrip.java (thedreamer mod folder) (cookies.png) (out.png)
 */
public final class HerbalStrip {

    private static final int CELL = 192, CANVAS = 384;
    private static final float DARK = 0.7F;

    public static void main(String[] args) throws Exception {
        Path mod = Path.of(args[0]);
        BufferedImage sheet = ImageIO.read(mod.resolve("img/animations/b_snack_time.png").toFile());
        Map<Integer, JsonArray> frames = new TreeMap<>();
        for (JsonElement e : JsonParser.parseString(Files.readString(mod.resolve("data/Animations.jsond"), StandardCharsets.UTF_8)).getAsJsonArray()) {
            JsonObject op = e.getAsJsonObject();
            String path = op.get("path").getAsString();
            if (path.startsWith("/118/frames/")) {
                frames.put(Integer.parseInt(path.substring("/118/frames/".length())), op.get("value").getAsJsonArray());
            }
        }
        List<BufferedImage> drawn = new ArrayList<>();
        for (JsonArray cells : frames.values()) {
            BufferedImage frame = new BufferedImage(CANVAS, CANVAS, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = frame.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            for (JsonElement one : cells) {
                JsonArray c = one.getAsJsonArray();
                int pattern = c.get(0).getAsInt();
                if (pattern < 100) {
                    continue;
                }
                int cell = pattern - 100;
                float scale = c.get(3).getAsFloat() / 100F, opacity = c.get(6).getAsFloat() / 255F;
                float x = CANVAS / 2F + c.get(1).getAsFloat() - CELL * scale / 2, y = CANVAS / 2F + c.get(2).getAsFloat() - CELL * scale / 2;
                BufferedImage cut = sheet.getSubimage((cell % 5) * CELL, (cell / 5) * CELL, CELL, CELL);
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
                g.drawImage(cut, Math.round(x), Math.round(y), Math.round(CELL * scale), Math.round(CELL * scale), null);
            }
            g.dispose();
            drawn.add(frame);
        }
        // (The last of it is empty: left off, a short pause before the hearts instead.)
        while (!drawn.isEmpty() && box(drawn.get(drawn.size() - 1)) == null) {
            drawn.remove(drawn.size() - 1);
        }
        int leaf = drawn.size();
        drawn.add(new BufferedImage(CANVAS, CANVAS, BufferedImage.TYPE_INT_ARGB));
        // OMORI's heal hearts (the second part of cookies.png: its last run of frames, after the gap), middle of the canvas.
        BufferedImage cookies = ImageIO.read(new File(args[1]));
        int w = cookies.getWidth(), h = cookies.getHeight() / 24;
        int hearts = 0;
        int from = 23;
        while (from > 0 && box(cookies.getSubimage(0, (from - 1) * h, w, h)) != null) {
            from--;
        }
        for (int f = from; f < 24; f++) {
            BufferedImage one = cookies.getSubimage(0, f * h, w, h);
            if (box(one) == null) {
                continue;
            }
            BufferedImage frame = new BufferedImage(CANVAS, CANVAS, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = frame.createGraphics();
            g.drawImage(one, CANVAS / 2 - w / 2, CANVAS / 2 - h / 2 + 24, null);
            g.dispose();
            drawn.add(frame);
            hearts++;
        }
        int x0 = CANVAS, y0 = CANVAS, x1 = 0, y1 = 0;
        for (BufferedImage frame : drawn) {
            int[] b = box(frame);
            if (b != null) {
                x0 = Math.min(x0, b[0]);
                y0 = Math.min(y0, b[1]);
                x1 = Math.max(x1, b[2]);
                y1 = Math.max(y1, b[3]);
            }
        }
        int fw = x1 - x0 + 1, fh = y1 - y0 + 1;
        BufferedImage strip = new BufferedImage(fw, fh * drawn.size(), BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < drawn.size(); f++) {
            for (int y = 0; y < fh; y++) {
                for (int x = 0; x < fw; x++) {
                    int argb = drawn.get(f).getRGB(x0 + x, y0 + y);
                    int a = argb >>> 24, r = argb >> 16 & 255, green = argb >> 8 & 255, b = argb & 255;
                    strip.setRGB(x, f * fh + y, a << 24 | Math.round(r * DARK) << 16 | Math.round(green * DARK) << 8 | Math.round(b * DARK));
                }
            }
        }
        ImageIO.write(strip, "png", new File(args[2]));
        System.out.println("frames " + drawn.size() + " (leaf " + leaf + ", pause 1, hearts " + hearts + ") size " + fw + "x" + fh
                + " middle of the canvas at " + (CANVAS / 2 - x0) + "," + (CANVAS / 2 - y0));
    }

    private static int[] box(BufferedImage image) {
        int x0 = image.getWidth(), y0 = image.getHeight(), x1 = -1, y1 = -1;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) > 12) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        return x1 < 0 ? null : new int[]{x0, y0, x1, y1};
    }
}
