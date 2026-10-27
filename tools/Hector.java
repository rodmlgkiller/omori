import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * HECTOR, KEL's pet rock: his face as OMORI shows it when he "speaks" (img/faces/MainCharacters_DreamWorld.png, 106 x 106
 * cells 4 a row, face 35: the little rock on black) as a 3-frame strip like "Mari?"'s faces (all three alike: he doesn't
 * glitch), and his item's picture: the rock alone (the black round it see-through, his own black kept), 32 x 32.
 * Usage: Hector &lt;MainCharacters_DreamWorld.png&gt; &lt;omori/src/main/resources/assets/omori&gt;
 */
public class Hector {
    static final int S = 106, FACE = 35, ICON = 32;

    public static void main(String[] args) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(args[0]));
        BufferedImage face = new BufferedImage(S, S, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                int c = sheet.getRGB(FACE % 4 * S + x, FACE / 4 * S + y);
                // (Its last column is see-through on the sheet: black like the rest.)
                face.setRGB(x, y, (c >>> 24) < 128 ? 0xFF000000 : c | 0xFF000000);
            }
        }
        BufferedImage strip = new BufferedImage(S, S * 3, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 3; f++) {
            strip.getGraphics().drawImage(face, 0, f * S, null);
        }
        ImageIO.write(strip, "png", new File(args[1], "textures/headspace/hector_face.png"));
        // The rock: what isn't dark, and the dark it closes in (not reached from the face's edges through dark pixels).
        boolean[] outside = new boolean[S * S];
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        for (int i = 0; i < S; i++) {
            todo.add(new int[]{i, 0});
            todo.add(new int[]{i, S - 1});
            todo.add(new int[]{0, i});
            todo.add(new int[]{S - 1, i});
        }
        while (!todo.isEmpty()) {
            int[] p = todo.poll();
            int x = p[0], y = p[1];
            if (x < 0 || y < 0 || x >= S || y >= S || outside[y * S + x] || bright(face.getRGB(x, y))) continue;
            outside[y * S + x] = true;
            todo.add(new int[]{x + 1, y});
            todo.add(new int[]{x - 1, y});
            todo.add(new int[]{x, y + 1});
            todo.add(new int[]{x, y - 1});
        }
        int x0 = S, y0 = S, x1 = -1, y1 = -1;
        for (int y = 0; y < S; y++) {
            for (int x = 0; x < S; x++) {
                if (!outside[y * S + x]) {
                    x0 = Math.min(x0, x);
                    y0 = Math.min(y0, y);
                    x1 = Math.max(x1, x);
                    y1 = Math.max(y1, y);
                }
            }
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        if (w > ICON || h > ICON) throw new IllegalStateException("the rock is " + w + " x " + h);
        BufferedImage icon = new BufferedImage(ICON, ICON, BufferedImage.TYPE_INT_ARGB);
        // At the icon's middle, a little low (it lies on the ground).
        int ox = (ICON - w) / 2, oy = ICON - h - (ICON - h) / 3;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!outside[(y0 + y) * S + x0 + x]) icon.setRGB(ox + x, oy + y, face.getRGB(x0 + x, y0 + y));
            }
        }
        ImageIO.write(icon, "png", new File(args[1], "textures/item/hector.png"));
        System.out.println("HECTOR's face; his rock " + w + " x " + h + " for his item");
    }

    static boolean bright(int c) {
        return (c >> 16 & 255) + (c >> 8 & 255) + (c & 255) > 3 * 60;
    }
}
