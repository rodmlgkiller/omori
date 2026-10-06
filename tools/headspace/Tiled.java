import com.google.gson.*;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;

/**
 * OmoriSource Tiled maps: downloads a map's tilesets (and their images), and renders its layers.
 * Usage: Tiled <dir> <mapId> [render|layers|grid]
 */
public class Tiled {
    static final String BASE = "https://raw.githubusercontent.com/Escartem/OmoriSource/master/project/";
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static Path dir;

    record Ts(int first, String name, BufferedImage img, int tw, int th, int cols, int count, Map<Integer, BufferedImage> images) {}

    public static void main(String[] a) throws Exception {
        dir = Path.of(a[0]);
        int id = Integer.parseInt(a[1]);
        String mode = a.length > 2 ? a[2] : "render";
        JsonObject map = json(dir.resolve("map" + id + ".json"));
        int w = map.get("width").getAsInt(), h = map.get("height").getAsInt();
        List<Ts> tss = tilesets(map);
        List<JsonObject> layers = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("layers")) collect(e.getAsJsonObject(), layers);
        if (mode.equals("layers")) {
            for (JsonObject l : layers) {
                String name = l.get("name").getAsString();
                Set<String> used = new TreeSet<>();
                if (l.has("data")) {
                    JsonArray d = l.getAsJsonArray("data");
                    for (JsonElement t : d) { long gid = t.getAsLong() & 0x1FFFFFFFL; if (gid != 0) { Ts ts = find(tss, gid); used.add(ts == null ? "?" + gid : ts.name); } }
                }
                System.out.println(l.get("type").getAsString() + " '" + name + "' visible=" + l.get("visible") + " " + used + (l.has("properties") ? " props=" + l.get("properties") : ""));
            }
            return;
        }
        BufferedImage out = new BufferedImage(w * 32, h * 32, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(30, 30, 30)); g.fillRect(0, 0, w * 32, h * 32);
        for (JsonObject l : layers) {
            String name = l.get("name").getAsString();
            if (name.startsWith("COLLISION") || name.startsWith("REGION")) continue;
            if (l.has("data")) draw(g, l, tss, w, h);
            else if (l.has("objects")) drawObjects(g, l, tss);
        }
        if (mode.equals("grid")) {
            g.setColor(Color.RED); g.setFont(new Font("SansSerif", Font.BOLD, 10));
            for (int x = 0; x < w; x++) g.drawString("" + x, x * 32 + 2, 10);
            for (int y = 0; y < h; y++) g.drawString("" + y, 2, y * 32 + 20);
        }
        ImageIO.write(out, "png", dir.resolve("render" + id + (mode.equals("grid") ? "_grid" : "") + ".png").toFile());
    }

    static void collect(JsonObject l, List<JsonObject> out) {
        if (l.has("layers")) for (JsonElement e : l.getAsJsonArray("layers")) collect(e.getAsJsonObject(), out);
        else out.add(l);
    }

    static void draw(Graphics2D g, JsonObject l, List<Ts> tss, int w, int h) {
        JsonArray d = l.getAsJsonArray("data");
        for (int i = 0; i < w * h; i++) {
            long raw = d.get(i).getAsLong();
            long gid = raw & 0x1FFFFFFFL;
            if (gid == 0) continue;
            Ts ts = find(tss, gid);
            if (ts == null) continue;
            int local = (int) (gid - ts.first);
            int x = (i % w) * 32, y = (i / w) * 32;
            if (ts.img != null) {
                int sx = (local % ts.cols) * ts.tw, sy = (local / ts.cols) * ts.th;
                g.drawImage(ts.img, x, y + 32 - ts.th, x + ts.tw, y + 32, sx, sy, sx + ts.tw, sy + ts.th, null);
            } else if (ts.images.containsKey(local)) {
                BufferedImage im = ts.images.get(local);
                g.drawImage(im, x, y + 32 - im.getHeight(), null);
            }
        }
    }

    /** Tile objects: drawn with their bottom-left at (x, y), at their own size. */
    static void drawObjects(Graphics2D g, JsonObject l, List<Ts> tss) {
        for (JsonElement e : l.getAsJsonArray("objects")) {
            JsonObject o = e.getAsJsonObject();
            if (!o.has("gid")) continue;
            long gid = o.get("gid").getAsLong() & 0x1FFFFFFFL;
            Ts ts = find(tss, gid);
            if (ts == null) continue;
            int local = (int) (gid - ts.first);
            int x = Math.round(o.get("x").getAsFloat()), y = Math.round(o.get("y").getAsFloat());
            int ow = Math.round(o.get("width").getAsFloat()), oh = Math.round(o.get("height").getAsFloat());
            if (ts.img != null) {
                int sx = (local % ts.cols) * ts.tw, sy = (local / ts.cols) * ts.th;
                g.drawImage(ts.img, x, y - oh, x + ow, y, sx, sy, sx + ts.tw, sy + ts.th, null);
            } else if (ts.images.containsKey(local)) {
                g.drawImage(ts.images.get(local), x, y - oh, ow, oh, null);
            }
        }
    }

    static Ts find(List<Ts> tss, long gid) {
        Ts found = null;
        for (Ts t : tss) if (gid >= t.first) found = t;
        return found;
    }

    static List<Ts> tilesets(JsonObject map) throws Exception {
        List<Ts> list = new ArrayList<>();
        for (JsonElement e : map.getAsJsonArray("tilesets")) {
            JsonObject t = e.getAsJsonObject();
            int first = t.get("firstgid").getAsInt();
            JsonObject tj = t.has("source") ? json(fetch("maps/" + t.get("source").getAsString(), "ts_" + t.get("source").getAsString())) : t;
            String name = t.has("source") ? t.get("source").getAsString() : tj.get("name").getAsString();
            BufferedImage img = null;
            Map<Integer, BufferedImage> images = new HashMap<>();
            if (tj.has("image")) {
                img = image(tj.get("image").getAsString());
            } else if (tj.has("tiles")) {
                for (JsonElement te : tj.getAsJsonArray("tiles")) {
                    JsonObject tile = te.getAsJsonObject();
                    if (tile.has("image")) images.put(tile.get("id").getAsInt(), image(tile.get("image").getAsString()));
                }
            }
            int tw = tj.has("tilewidth") ? tj.get("tilewidth").getAsInt() : 32, th = tj.has("tileheight") ? tj.get("tileheight").getAsInt() : 32;
            int cols = tj.has("columns") ? Math.max(1, tj.get("columns").getAsInt()) : 1;
            list.add(new Ts(first, name, img, tw, th, cols, tj.has("tilecount") ? tj.get("tilecount").getAsInt() : 0, images));
        }
        list.sort(Comparator.comparingInt(Ts::first));
        return list;
    }

    static BufferedImage image(String rel) throws Exception {
        // "../img/tilesets/X.png" relative to maps/
        String path = rel.replace("\\/", "/");
        while (path.startsWith("../")) path = path.substring(3);
        Path local = fetch(path, "img_" + path.replace('/', '_'));
        try {
            return ImageIO.read(local.toFile());
        } catch (Exception ex) {
            System.err.println("can't read " + path);
            return null;
        }
    }

    static Path fetch(String rel, String localName) throws Exception {
        Path p = dir.resolve(localName);
        if (Files.exists(p) && Files.size(p) > 20) return p;
        String url = BASE + rel.replace(" ", "%20").replace("[", "%5B").replace("]", "%5D").replace("$", "%24");
        HttpResponse<byte[]> r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
        if (r.statusCode() == 404) {
            // OMORI ran on case-insensitive file systems: find the file's real name.
            String tree = Files.readString(dir.resolve("../tree.json"));
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"path\": \"project/([^\"]+)\"").matcher(tree);
            while (m.find()) {
                if (m.group(1).equalsIgnoreCase(rel)) {
                    url = BASE + m.group(1).replace(" ", "%20").replace("[", "%5B").replace("]", "%5D").replace("$", "%24");
                    r = HTTP.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
                    break;
                }
            }
        }
        if (r.statusCode() != 200) System.err.println("HTTP " + r.statusCode() + " " + url);
        Files.write(p, r.body());
        return p;
    }

    static JsonObject json(Path p) throws Exception {
        return JsonParser.parseString(Files.readString(p)).getAsJsonObject();
    }
}
