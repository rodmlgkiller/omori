import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

/**
 * NEIGHBORHOOD's houses (BLACK SPACE's fourth sequence, map 505) as solid as they are drawn (the user, 2026-12-24: "en el
 * segmento 4 haz que las casas tengan colision igual a su modelo"), after Hs and Bs made it:
 * <ul>
 * <li>each house's shadow, scribbled on the ground before and beside it, stood up with it as one picture: it lies on the
 * ground, and the house stands on its walls' foot;</li>
 * <li>its door's step, which goes on down past the walls' foot in the picture, stands before the door, a thing of its own
 * (as one picture with the house it was all that touched the ground: "ahora solo estan conectadas al suelo por unas
 * escaleras pequeñas");</li>
 * <li>the two rows of shut tiles under each are none any more: the house is as solid as its picture (Headspace.house);</li>
 * <li>what comes out of the door used is drawn before it.</li>
 * </ul>
 * java -cp gson.jar tools/headspace/Houses.java src/main/resources/assets/omori   (once: a map done says "housed")
 */
public final class Houses {

    static final int W = 152, H = 158, LYING = 20;
    /** In a house's picture (px): its walls' foot, their sides; its door's step: its bottom, its sides. */
    static final int FOOT = 134, WEST = 16, EAST = 127, STEP = 140, STEP_WEST = 63, STEP_EAST = 95;
    /** The door used: its tile; how far before it (px) what comes out of it stands. */
    static final int[] DOOR = {24, 64};
    static final int BEFORE = 28;
    static BufferedImage atlas;
    static int nextU, nextV, rowH;

    /** What each dot of a house's picture is of. */
    static final int THE_HOUSE = 0, SHADOW = 1, THE_STEP = 2;
    /** How far before the house (px) its step stands: against its wall, both as thick as things are drawn (4 px). */
    static final int STEP_BEFORE = 4;

    static int part(int x, int y) {
        if (y > STEP) return SHADOW;
        if (y > FOOT) return x < STEP_WEST || x > STEP_EAST ? SHADOW : THE_STEP;
        return y > 120 && (x < WEST || x > EAST) ? SHADOW : THE_HOUSE;
    }

    public static void main(String[] args) throws Exception {
        Path root = Path.of(args[0]), file = root.resolve("headspace/505.json"), tex = root.resolve("textures/headspace/505_things.png");
        JsonObject map = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        if (map.has("housed")) {
            System.out.println("done already");
            return;
        }
        BufferedImage in = ImageIO.read(tex.toFile());
        atlas = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) for (int x = 0; x < in.getWidth(); x++) atlas.setRGB(x, y, in.getRGB(x, y));
        JsonArray things = map.getAsJsonArray("things"), out = new JsonArray(), cells = map.getAsJsonArray("cells");
        for (JsonElement e : things) nextV = Math.max(nextV, e.getAsJsonArray().get(1).getAsInt() + e.getAsJsonArray().get(3).getAsInt() + 1);
        char[][] rows = new char[cells.size()][];
        for (int i = 0; i < rows.length; i++) rows[i] = cells.get(i).getAsString().toCharArray();
        Map<Integer, Object[][]> cuts = new HashMap<>();
        int houses = 0, opened = 0;
        for (JsonElement e : things) {
            JsonArray t = e.getAsJsonArray();
            if (t.get(2).getAsInt() != W || t.get(3).getAsInt() != H || t.get(8).getAsInt() != 1) {
                out.add(t);
                continue;
            }
            int u = t.get(0).getAsInt(), v = t.get(1).getAsInt(), left = t.get(4).getAsInt(), top = t.get(5).getAsInt();
            Object[][] cut = cuts.computeIfAbsent(u, k -> new Object[][]{cut(u, v, THE_HOUSE), cut(u, v, SHADOW), cut(u, v, THE_STEP)});
            out.add(thing(cut[0], left, top, top + FOOT, 24, 1));
            out.add(thing(cut[2], left, top, top + FOOT + STEP_BEFORE, 0, 1));
            out.add(thing(cut[1], left, top, top + (Integer) cut[1][2] + ((BufferedImage) cut[1][0]).getHeight() - 1, 0, LYING));
            houses++;
            for (int ty = (top + 96) / 32; ty <= (top + H) / 32; ty++) for (int tx = Math.max(0, left / 32 - 1); tx <= Math.min(rows[0].length - 1, (left + W) / 32); tx++) {
                if (ty >= 15 && (ty - 15) % 12 < 2 && rows[ty][tx] != '.') {
                    rows[ty][tx] = '.';
                    opened++;
                }
            }
        }
        for (int i = 0; i < rows.length; i++) cells.set(i, new JsonPrimitive(new String(rows[i])));
        map.add("things", out);
        JsonArray shifts = new JsonArray(), shift = new JsonArray();
        for (int n : new int[]{DOOR[0], DOOR[1], 0, BEFORE}) shift.add(n);
        shifts.add(shift);
        map.add("shifts", shifts);
        atlas = atlas.getSubimage(0, 0, atlas.getWidth(), (nextV + rowH + 63) / 64 * 64);
        map.addProperty("atlasWidth", atlas.getWidth());
        map.addProperty("atlasHeight", atlas.getHeight());
        map.addProperty("housed", true);
        Files.writeString(file, map.toString());
        ImageIO.write(atlas, "png", tex.toFile());
        System.out.println(houses + " houses, " + opened + " tiles opened under them; atlas to row " + (nextV + rowH));
    }

    /** That part of a house's picture: placed in the atlas; its picture, where in the whole it begins, where in the atlas. */
    static Object[] cut(int u, int v, int part) {
        int x0 = W, y0 = H, x1 = -1, y1 = -1;
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) if (atlas.getRGB(u + x, v + y) >>> 24 >= 128 && part(x, y) == part) {
            x0 = Math.min(x0, x);
            x1 = Math.max(x1, x);
            y0 = Math.min(y0, y);
            y1 = Math.max(y1, y);
        }
        BufferedImage img = new BufferedImage(x1 - x0 + 1, y1 - y0 + 1, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (part(x, y) == part) img.setRGB(x - x0, y - y0, atlas.getRGB(u + x, v + y));
        if (part == SHADOW) {
            // (Under the house's foot and its step it goes on: seen past them from the side.)
            for (int y = FOOT - y0 + 1; y < img.getHeight(); y++) for (int x = WEST - x0; x <= EAST - x0; x++) {
                if (img.getRGB(x, y) >>> 24 < 128 && y + y0 <= STEP) img.setRGB(x, y, img.getRGB(x, STEP + 3 - y0 + (x + y) % 5));
            }
        }
        return new Object[]{img, x0, y0, place(img)};
    }

    static JsonArray thing(Object[] cut, int left, int top, int plane, int trunk, int style) {
        BufferedImage img = (BufferedImage) cut[0];
        int[] at = (int[]) cut[3];
        JsonArray a = new JsonArray();
        for (int n : new int[]{at[0], at[1], img.getWidth(), img.getHeight(), left + (Integer) cut[1], top + (Integer) cut[2], plane, trunk, style}) a.add(n);
        return a;
    }

    /** A picture put in the atlas, under all there is. */
    static int[] place(BufferedImage img) {
        if (nextU + img.getWidth() > atlas.getWidth()) {
            nextU = 0;
            nextV += rowH + 1;
            rowH = 0;
        }
        while (nextV + img.getHeight() > atlas.getHeight()) {
            BufferedImage taller = new BufferedImage(atlas.getWidth(), atlas.getHeight() * 2, BufferedImage.TYPE_INT_ARGB);
            taller.createGraphics().drawImage(atlas, 0, 0, null);
            atlas = taller;
        }
        int[] at = {nextU, nextV};
        for (int y = 0; y < img.getHeight(); y++) for (int x = 0; x < img.getWidth(); x++) atlas.setRGB(at[0] + x, at[1] + y, img.getRGB(x, y));
        nextU += img.getWidth() + 1;
        rowH = Math.max(rowH, img.getHeight());
        return at;
    }
}
