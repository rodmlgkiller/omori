import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import java.util.ArrayDeque;

/**
 * The two OMORI?s' spawn eggs, shaped as TWOSIDE's mirrors: OMORI's own drawings of one (bs_mirror.png), pixel for pixel in the middle
 * of a 48 px icon: whole, with OMORI in it, the PERFECT one's; cracked, the IMPERFECT one's. (Its shadow on the ground left out: the
 * biggest thing drawn in the cell.)
 * args: bs_mirror.png outTexturesDir outModelsDir
 */
public class MirrorEggs {
    static final int SIZE = 48, W = 45, H = 59;

    public static void main(String[] a) throws Exception {
        BufferedImage sheet = ImageIO.read(new File(a[0]));
        egg(sheet, 135, 236, "perfect_mirror_spawn_egg", a);
        egg(sheet, 450, 236, "imperfect_mirror_spawn_egg", a);
    }

    static void egg(BufferedImage sheet, int u, int v, String id, String[] a) throws Exception {
        int[] of = new int[W * H];
        int best = 0, most = 0, next = 0;
        for (int i = 0; i < W * H; i++) {
            if (of[i] != 0 || clear(sheet, u + i % W, v + i / W)) continue;
            int many = 0, id0 = ++next;
            ArrayDeque<Integer> to = new ArrayDeque<>();
            to.add(i);
            of[i] = id0;
            while (!to.isEmpty()) {
                int at = to.poll(), x = at % W, y = at / W;
                many++;
                for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) {
                    int nx = x + dx, ny = y + dy;
                    if (nx < 0 || ny < 0 || nx >= W || ny >= H || of[ny * W + nx] != 0 || clear(sheet, u + nx, v + ny)) continue;
                    of[ny * W + nx] = id0;
                    to.add(ny * W + nx);
                }
            }
            if (many > most) {
                most = many;
                best = id0;
            }
        }
        int x0 = W, x1 = -1, y0 = H, y1 = -1;
        for (int i = 0; i < W * H; i++) if (of[i] == best) {
            x0 = Math.min(x0, i % W); x1 = Math.max(x1, i % W); y0 = Math.min(y0, i / W); y1 = Math.max(y1, i / W);
        }
        int w = x1 - x0 + 1, h = y1 - y0 + 1;
        if (w > SIZE || h > SIZE) throw new IllegalStateException(id + ": " + w + "x" + h);
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        for (int y = y0; y <= y1; y++) for (int x = x0; x <= x1; x++) if (of[y * W + x] == best) {
            out.setRGB((SIZE - w) / 2 + x - x0, (SIZE - h) / 2 + y - y0, sheet.getRGB(u + x, v + y));
        }
        ImageIO.write(out, "png", Path.of(a[1], id + ".png").toFile());
        Files.writeString(Path.of(a[2], id + ".json"), "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"omori:item/" + id + "\"\n  }\n}\n");
        System.out.println(id + ": " + w + "x" + h);
    }

    static boolean clear(BufferedImage of, int x, int y) {
        return of.getRGB(x, y) >>> 24 < 40;
    }
}
