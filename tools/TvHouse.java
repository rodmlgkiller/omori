import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * TV GIRL's house in 3D (OMORI's DW_Otherworld.png, its giant television: tools/tv_house_sprite.png, 94 x 135, seen from
 * its front and its right): boxes in its pixels (x across its front, y up from the ground, z towards whoever looks at
 * its front; its back at z < 0). Its front is the drawing's own, straightened (drawn slanting down to the right, 0.36 px
 * a column); its right side too (slanting up, 0.45 px a column); the faces the drawing never shows (its left side, its
 * back, under it) in its colours, outlined as it is; its top as drawn (light purple, its front edge lighter). On top, the
 * box its antenna stands on, and the antenna's two rods leaning apart (as drawn: the left 27 degrees, the right 42).
 * Writes the texture and tv_house/model.json: its boxes, each face's pixels in the texture, the rods turned about z.
 * args: tv_house_sprite.png outTexture.png outModel.json
 */
public class TvHouse {

    static final int OUTLINE = 0xFF372763, SIDE = 0xFF822ADC, TOP = 0xFF7F5AFF, TOP_EDGE = 0xFFA68CFF;
    /** The front (screen and frame) and right side as drawn: columns, how many rows each, where they start. */
    static final int FRONT_W = 62, FRONT_TOP = 41, H = 72, SIDE_X = 62, SIDE_W = 32, SIDE_TOP = 61, DEPTH = 32;
    static final double FRONT_SLANT = 0.36, SIDE_SLANT = -0.45;
    static final int ATLAS_W = 256, ATLAS_H = 256;

    static BufferedImage atlas, sprite;
    /** Where the next face goes in the atlas (rows of them). */
    static int packX = 0, packY = 0, rowH = 0;
    static final List<String> boxes = new ArrayList<>();

    public static void main(String[] a) throws Exception {
        sprite = ImageIO.read(new File(a[0]));
        atlas = new BufferedImage(ATLAS_W, ATLAS_H, BufferedImage.TYPE_INT_ARGB);

        // Its body: the front and right side straightened from the drawing; the rest in its colours.
        int[] front = place(drawn(0, FRONT_TOP, FRONT_W, FRONT_SLANT), FRONT_W, H);
        int[] right = place(drawn(SIDE_X, SIDE_TOP, SIDE_W, SIDE_SLANT), SIDE_W, H);
        int[] left = place(flat(SIDE_W, H, SIDE, 2), SIDE_W, H);
        int[] back = place(flat(FRONT_W, H, SIDE, 2), FRONT_W, H);
        int[] top = place(top(FRONT_W, DEPTH), FRONT_W, DEPTH);
        int[] under = place(flat(FRONT_W, DEPTH, OUTLINE, 0), FRONT_W, DEPTH);
        box(-FRONT_W / 2, 0, -DEPTH / 2, FRONT_W / 2, H, DEPTH / 2, front, back, left, right, top, under, null);

        // The box its antenna stands on (as drawn: light on top, its faces the body's purple), back from the front.
        int cw = 34, ch = 8, cd = 16;
        int[] capSide = place(flat(cw, ch, SIDE, 1), cw, ch), capEnd = place(flat(cd, ch, SIDE, 1), cd, ch);
        int[] capTop = place(top(cw, cd), cw, cd), capUnder = place(flat(cw, cd, OUTLINE, 0), cw, cd);
        box(-cw / 2, H, -10, cw / 2, H + ch, -10 + cd, capSide, capSide, capEnd, capEnd, capTop, capUnder, null);

        // Its antenna: two dark rods from the middle of its box's top, leaning apart.
        int[] rod = place(flat(2, 30, OUTLINE, 0), 2, 30), rodEnd = place(flat(2, 2, OUTLINE, 0), 2, 2);
        box(-3, H + ch, -3, -1, H + ch + 30, -1, rod, rod, rod, rod, rodEnd, rodEnd, "\"rotate\": {\"angle\": 27, \"origin\": [-2, " + (H + ch) + ", -2]}");
        box(1, H + ch, -3, 3, H + ch + 30, -1, rod, rod, rod, rod, rodEnd, rodEnd, "\"rotate\": {\"angle\": -42, \"origin\": [2, " + (H + ch) + ", -2]}");

        ImageIO.write(atlas, "png", new File(a[1]));
        String json = "{\n  \"texture\": \"omori:textures/entity/tv_house.png\",\n  \"size\": [" + ATLAS_W + ", " + ATLAS_H + "],\n  \"boxes\": [\n    "
                + String.join(",\n    ", boxes) + "\n  ]\n}\n";
        Files.writeString(Path.of(a[2]), json);
        System.out.println("boxes " + boxes.size() + ", atlas used to row " + (packY + rowH));
    }

    /** The drawing's face from column x0, w columns, each its h rows from y0 slanting by {@code slant} a column. */
    static BufferedImage drawn(int x0, int y0, int w, double slant) {
        BufferedImage out = new BufferedImage(w, H, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < w; x++) {
            int top = (int) Math.round(y0 + slant * x);
            for (int y = 0; y < H; y++) {
                int sy = top + y, sx = x0 + x;
                int c = sx < sprite.getWidth() && sy >= 0 && sy < sprite.getHeight() ? sprite.getRGB(sx, sy) : 0;
                // (Past the drawing's edge: its outline.)
                out.setRGB(x, y, (c >>> 24) < 128 ? OUTLINE : c | 0xFF000000);
            }
        }
        return out;
    }

    /** A face of one colour, outlined {@code border} px. */
    static BufferedImage flat(int w, int h, int colour, int border) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean edge = x < border || y < border || x >= w - border || y >= h - border;
                out.setRGB(x, y, edge ? OUTLINE : colour);
            }
        }
        return out;
    }

    /** A top as drawn: light purple, its front edge lighter, outlined. */
    static BufferedImage top(int w, int d) {
        BufferedImage out = flat(w, d, TOP, 1);
        for (int x = 1; x < w - 1; x++) {
            out.setRGB(x, d - 2, TOP_EDGE);
            out.setRGB(x, d - 3, TOP_EDGE);
        }
        return out;
    }

    /** A face put in the atlas; its pixels there (u0, v0, u1, v1). */
    static int[] place(BufferedImage face, int w, int h) {
        if (packX + w > ATLAS_W) {
            packX = 0;
            packY += rowH;
            rowH = 0;
        }
        if (packY + h > ATLAS_H) {
            throw new IllegalStateException("The atlas is full");
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                atlas.setRGB(packX + x, packY + y, face.getRGB(x, y));
            }
        }
        int[] uv = {packX, packY, packX + w, packY + h};
        packX += w;
        rowH = Math.max(rowH, h);
        return uv;
    }

    /** A box, its faces' pixels in the atlas (front: +z; back: -z; left: -x; right: +x). */
    static void box(int x0, int y0, int z0, int x1, int y1, int z1, int[] front, int[] back, int[] left, int[] right, int[] up, int[] down,
                    String extra) {
        String faces = String.format(Locale.ROOT, "\"south\": %s, \"north\": %s, \"west\": %s, \"east\": %s, \"up\": %s, \"down\": %s",
                uv(front), uv(back), uv(left), uv(right), uv(up), uv(down));
        boxes.add(String.format(Locale.ROOT, "{\"from\": [%d, %d, %d], \"to\": [%d, %d, %d], \"faces\": {%s}%s}",
                x0, y0, z0, x1, y1, z1, faces, extra == null ? "" : ", " + extra));
    }

    static String uv(int[] uv) {
        return "[" + uv[0] + ", " + uv[1] + ", " + uv[2] + ", " + uv[3] + "]";
    }
}
