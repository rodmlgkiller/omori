import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;

/**
 * A BLACK SPACE sequence's ground without the black round what is drawn on it: the black that hangs together from the
 * picture's edges is made see-through (the mod draws nothing there: the sequence's parallax is seen under and round the
 * place, which floats in it). The black inside what is drawn (outlines, a floor's own black) stays.
 * CAT DISSECTION (451), the user's, 2026-12-10: "en la secuencia 6 ademas quita el suelo negro que hay".
 *
 *     java NoBlack.java <omori/src/main/resources/assets/omori> <mapId>...
 */
public class NoBlack {
    public static void main(String[] args) throws Exception {
        for (int k = 1; k < args.length; k++) {
            File file = new File(args[0], "textures/headspace/" + args[k] + ".png");
            BufferedImage in = ImageIO.read(file);
            int w = in.getWidth(), h = in.getHeight(), gone = 0;
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            out.getGraphics().drawImage(in, 0, 0, null);
            boolean[] seen = new boolean[w * h];
            ArrayDeque<Integer> open = new ArrayDeque<>();
            for (int x = 0; x < w; x++) {
                open.add(x);
                open.add((h - 1) * w + x);
            }
            for (int y = 0; y < h; y++) {
                open.add(y * w);
                open.add(y * w + w - 1);
            }
            while (!open.isEmpty()) {
                int p = open.poll();
                if (seen[p]) {
                    continue;
                }
                seen[p] = true;
                int c = out.getRGB(p % w, p / w);
                boolean nothing = (c >>> 24) < 128;
                if (!nothing && (c & 0xFFFFFF) != 0) {
                    continue;
                }
                if (!nothing) {
                    out.setRGB(p % w, p / w, 0);
                    gone++;
                }
                int x = p % w, y = p / w;
                if (x > 0) open.add(p - 1);
                if (x < w - 1) open.add(p + 1);
                if (y > 0) open.add(p - w);
                if (y < h - 1) open.add(p + w);
            }
            ImageIO.write(out, "png", file);
            System.out.println(args[k] + ": " + gone + " black pixels round its drawing made see-through");
        }
    }
}
