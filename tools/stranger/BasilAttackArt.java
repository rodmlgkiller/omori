import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import org.w3c.dom.Node;

/**
 * The GARDEN SHEARS' cut (textures/effect/basil_attack): BASIL's attack in OMORI on consoles (the user, 2026-12-27:
 * "solamentes oscurece este ataque y quitale el color"), from the OMORI wiki's "Attack (Basil).gif" (303x276, 12 frames,
 * the last one empty: the loop's pause, left out). Each frame cropped about its middle to 296x94, grey (its luminance) and
 * darkened, one under the other. The frames' own times (ms) are SlashEffects.BASIL_MS.
 * java tools/stranger/BasilAttackArt.java "Attack (Basil).gif" src/main/resources/assets/omori
 */
public class BasilAttackArt {

    /** What of each frame is kept: its middle (150, 135) in the middle. */
    static final int X = 2, Y = 88, W = 296, H = 94;
    /** As dark as this, of its own grey. */
    static final double DARK = 0.55;

    public static void main(String[] a) throws Exception {
        ImageReader reader = ImageIO.getImageReadersByFormatName("gif").next();
        try (ImageInputStream in = ImageIO.createImageInputStream(new File(a[0]))) {
            reader.setInput(in);
            int count = reader.getNumImages(true) - 1;
            BufferedImage out = new BufferedImage(W, H * count, BufferedImage.TYPE_INT_ARGB);
            BufferedImage canvas = null;
            StringBuilder times = new StringBuilder();
            for (int i = 0; i < count; i++) {
                BufferedImage frame = reader.read(i);
                Node tree = reader.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
                Node at = child(tree, "ImageDescriptor"), control = child(tree, "GraphicControlExtension");
                if (canvas == null) {
                    canvas = new BufferedImage(frame.getWidth(), frame.getHeight(), BufferedImage.TYPE_INT_ARGB);
                }
                Graphics2D g = canvas.createGraphics();
                g.drawImage(frame, number(at, "imageLeftPosition"), number(at, "imageTopPosition"), null);
                g.dispose();
                for (int y = 0; y < H; y++) {
                    for (int x = 0; x < W; x++) {
                        int argb = canvas.getRGB(X + x, Y + y);
                        if ((argb >>> 24) == 0) {
                            continue;
                        }
                        int grey = (int) Math.round((0.299 * (argb >> 16 & 255) + 0.587 * (argb >> 8 & 255) + 0.114 * (argb & 255)) * DARK);
                        out.setRGB(x, i * H + y, 0xFF000000 | grey << 16 | grey << 8 | grey);
                    }
                }
                times.append(i == 0 ? "" : ", ").append(number(control, "delayTime") * 10);
                // (Each frame is taken off before the next: restoreToBackgroundColor.)
                Graphics2D clear = canvas.createGraphics();
                clear.setComposite(AlphaComposite.Clear);
                clear.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
                clear.dispose();
            }
            ImageIO.write(out, "png", new File(a[1], "textures/effect/basil_attack.png"));
            System.out.println(count + " frames, ms {" + times + "}");
        }
    }

    static Node child(Node node, String name) {
        for (Node c = node.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c.getNodeName().equals(name)) {
                return c;
            }
        }
        throw new IllegalStateException("no " + name);
    }

    static int number(Node node, String name) {
        return Integer.parseInt(node.getAttributes().getNamedItem(name).getNodeValue());
    }
}
