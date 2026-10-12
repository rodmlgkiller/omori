import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.nio.file.*;

/**
 * OMORI's animations (Animations.json) rendered to vertical strips for the mod (SkillAnimations): each frame drawn round
 * the target's middle (cells of animation1 below pattern 100, animation2 from 100; additive cells added), cropped to
 * all frames' drawn box, at most 16384 px tall (scaled down). Writes outDir/(id).png and index.json: id, frame size,
 * frames, anchor (the target's middle in the frame), scale, its sounds by frame.
 * args: Animations.json cacheDir outDir id...
 */
public class SkillStrips {
    static final int W = 1200, H = 900;

    public static void main(String[] a) throws Exception {
        JsonArray anims = JsonParser.parseString(Files.readString(Path.of(a[0]))).getAsJsonArray();
        Path cache = Path.of(a[1]), out = Path.of(a[2]);
        Files.createDirectories(cache);
        Files.createDirectories(out);
        JsonArray index = new JsonArray();
        for (int k = 3; k < a.length; k++) {
            int id = Integer.parseInt(a[k]);
            JsonObject anim = anims.get(id).getAsJsonObject();
            BufferedImage s1 = sheet(cache, anim.get("animation1Name").getAsString()), s2 = sheet(cache, anim.get("animation2Name").getAsString());
            JsonArray frames = anim.getAsJsonArray("frames");
            BufferedImage[] rendered = new BufferedImage[frames.size()];
            int x0 = W, y0 = H, x1 = -1, y1 = -1;
            for (int f = 0; f < frames.size(); f++) {
                BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                for (JsonElement ce : frames.get(f).getAsJsonArray()) {
                    JsonArray c = ce.getAsJsonArray();
                    int pattern = c.get(0).getAsInt();
                    if (pattern < 0) continue;
                    BufferedImage sheet = pattern < 100 ? s1 : s2;
                    int p = pattern % 100;
                    if (sheet == null || (p / 5 + 1) * 192 > sheet.getHeight()) continue;
                    BufferedImage cell = sheet.getSubimage(p % 5 * 192, p / 5 * 192, 192, 192);
                    double x = c.get(1).getAsDouble(), y = c.get(2).getAsDouble(), scale = c.get(3).getAsDouble() / 100, rot = c.get(4).getAsDouble();
                    boolean mirror = c.get(5).getAsInt() != 0;
                    float opacity = (float) (c.get(6).getAsDouble() / 255);
                    int blend = c.size() > 7 ? c.get(7).getAsInt() : 0;
                    BufferedImage layer = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = layer.createGraphics();
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    AffineTransform t = new AffineTransform();
                    t.translate(W / 2.0 + x, H / 2.0 + y);
                    t.rotate(Math.toRadians(rot));
                    t.scale(mirror ? -scale : scale, scale);
                    t.translate(-96, -96);
                    g.drawImage(cell, t, null);
                    g.dispose();
                    composite(img, layer, opacity, blend == 1);
                }
                rendered[f] = img;
                for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if ((img.getRGB(x, y) >>> 24) > 8) {
                    x0 = Math.min(x0, x); y0 = Math.min(y0, y); x1 = Math.max(x1, x); y1 = Math.max(y1, y);
                }
            }
            if (x1 < 0) { System.out.println("{\"id\":" + id + ",\"empty\":true}"); continue; }
            int fw = x1 - x0 + 1, fh = y1 - y0 + 1, n = frames.size();
            double scale = Math.min(1, 16384.0 / (fh * n));
            int sw = Math.max(1, (int) Math.round(fw * scale)), sh = Math.max(1, (int) Math.round(fh * scale));
            BufferedImage strip = new BufferedImage(sw, sh * n, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = strip.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (int f = 0; f < n; f++) g.drawImage(rendered[f].getSubimage(x0, y0, fw, fh), 0, f * sh, sw, sh, null);
            g.dispose();
            ImageIO.write(strip, "png", out.resolve(id + ".png").toFile());
            JsonObject line = new JsonObject();
            line.addProperty("id", id);
            line.addProperty("name", anim.get("name").getAsString());
            line.addProperty("frameW", sw);
            line.addProperty("frameH", sh);
            line.addProperty("frames", n);
            line.addProperty("anchorX", (int) Math.round((W / 2.0 - x0) * scale));
            line.addProperty("anchorY", (int) Math.round((H / 2.0 - y0) * scale));
            line.addProperty("scale", scale);
            JsonArray sounds = new JsonArray();
            for (JsonElement te : anim.getAsJsonArray("timings")) {
                JsonObject tm = te.getAsJsonObject();
                if (tm.get("se").isJsonNull()) continue;
                String se = tm.getAsJsonObject("se").get("name").getAsString();
                if (se.startsWith("ft_")) continue;
                JsonObject s = new JsonObject();
                s.addProperty("frame", tm.get("frame").getAsInt());
                s.addProperty("se", se);
                sounds.add(s);
            }
            line.add("sounds", sounds);
            index.add(line);
            System.out.println(line);
        }
        Files.writeString(out.resolve("index.json"), new GsonBuilder().setPrettyPrinting().create().toJson(index));
    }

    static BufferedImage sheet(Path cache, String name) throws Exception {
        if (name == null || name.isEmpty()) return null;
        Path p = cache.resolve(name + ".png");
        if (!Files.exists(p)) {
            String url = "https://raw.githubusercontent.com/Escartem/OmoriSource/master/project/img/animations/"
                    + name.replace(" ", "%20").replace("[", "%5B").replace("]", "%5D") + ".png";
            try (InputStream in = URI.create(url).toURL().openStream()) {
                Files.copy(in, p);
            }
        }
        return ImageIO.read(p.toFile());
    }

    /** layer over img at opacity, additively or as usual. */
    static void composite(BufferedImage img, BufferedImage layer, float opacity, boolean add) {
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int s = layer.getRGB(x, y);
            float sa = (s >>> 24) / 255f * opacity;
            if (sa <= 0) continue;
            int d = img.getRGB(x, y);
            float da = (d >>> 24) / 255f;
            int[] sc = {s >> 16 & 255, s >> 8 & 255, s & 255}, dc = {d >> 16 & 255, d >> 8 & 255, d & 255};
            float oa;
            int[] oc = new int[3];
            if (add) {
                oa = Math.min(1, da + sa);
                for (int i = 0; i < 3; i++) {
                    float dv = dc[i] * da, sv = sc[i] * sa;
                    oc[i] = oa <= 0 ? 0 : Math.min(255, Math.round((dv + sv) / oa));
                }
            } else {
                oa = sa + da * (1 - sa);
                for (int i = 0; i < 3; i++) oc[i] = oa <= 0 ? 0 : Math.round((sc[i] * sa + dc[i] * da * (1 - sa)) / oa);
            }
            img.setRGB(x, y, Math.round(oa * 255) << 24 | Math.min(255, oc[0]) << 16 | Math.min(255, oc[1]) << 8 | Math.min(255, oc[2]));
        }
    }
}
