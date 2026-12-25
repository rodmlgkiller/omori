import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The black hands of the fear of drowning as seen over the screen (client/GrabView): the mod's own block drawings of
 * them (OMORI's black hand), and behind each a dim glow about it (a picture of its own), or it would not be seen once the
 * water has gone black.
 * The hand reaching (fear_hand_up: GrabView folds its fingers as it shuts) and its cord.
 *
 *   java tools/fear/GrabHands.java src/main/resources/assets/omori/textures
 */
public class GrabHands {
    /** The glow, from against the drawing outwards (ARGB). */
    private static final int[] GLOW = {0xFF7C83AC, 0xD05A628C, 0x90454C74, 0x55363C60, 0x2A2C3150};

    public static void main(String[] args) throws Exception {
        String textures = args[0];
        for (String[] each : new String[][] {{"fear_hand_up", "grab_hand"}, {"fear_cord", "grab_cord"}}) {
            BufferedImage in = ImageIO.read(new File(textures, "block/" + each[0] + ".png"));
            // (The cord goes on over and under itself: its glow only at its sides.)
            boolean ends = !each[0].equals("fear_cord");
            write(wider(in, ends, true), textures, each[1] + "_glow");
            write(wider(in, ends, false), textures, each[1] + "_black");
        }
    }

    private static void write(BufferedImage image, String textures, String name) throws Exception {
        ImageIO.write(image, "png", new File(textures, "effect/" + name + ".png"));
    }

    /** As much wider as the glow on each side (and over and under, {@code ends}): the drawing, or the glow about it. */
    private static BufferedImage wider(BufferedImage in, boolean ends, boolean glow) {
        int w = in.getWidth(), h = in.getHeight(), r = GLOW.length, up = ends ? r : 0;
        BufferedImage out = new BufferedImage(w + 2 * r, h + 2 * up, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < w + 2 * r; x++) {
            for (int y = 0; y < h + 2 * up; y++) {
                int px = x - r, py = y - up;
                if (drawn(in, px, py)) {
                    out.setRGB(x, y, glow ? GLOW[0] : in.getRGB(px, py));
                } else if (glow) {
                    int near = r + 1;
                    for (int dx = -r; dx <= r; dx++) {
                        for (int dy = ends ? -r : 0; dy <= (ends ? r : 0); dy++) {
                            if (drawn(in, px + dx, py + dy)) {
                                near = Math.min(near, Math.max(Math.abs(dx), Math.abs(dy)));
                            }
                        }
                    }
                    if (near <= r) {
                        out.setRGB(x, y, GLOW[near - 1]);
                    }
                }
            }
        }
        return out;
    }

    private static boolean drawn(BufferedImage in, int x, int y) {
        return x >= 0 && y >= 0 && x < in.getWidth() && y < in.getHeight() && in.getRGB(x, y) >>> 24 > 127;
    }
}
