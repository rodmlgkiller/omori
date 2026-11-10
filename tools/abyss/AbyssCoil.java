import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * ABBI's TENTACLE as a strip (textures/entity/abyss/tentacle_coil.png), for the one coiled round whoever it holds
 * (client/AbbiTentacleRenderer draws it round a tube): OMORI's own picture of it (textures/entity/abyss/tentacle.png, cut
 * out of its battler by tools/abyss/AbyssOriginals: the first frame of each of its rows: neutral, hurt, defeated, sad,
 * angry, happy), straightened: each line of it across, from its left edge (its suckers) to its right (its back), made
 * STRIP pixels wide; what is see-through in between (the gaps between its suckers) its body's black; a line with nothing
 * of it (over its tip), as the nearest one that has. Its six rows side by side, its tip at the top.
 * java AbyssCoil.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class AbyssCoil {

    static final int CELL_W = 84, CELL_H = 242, ROWS = 6, STRIP = 24, SOLID = 60;

    public static void main(String[] a) throws Exception {
        File dir = new File(a[0], "textures/entity/abyss");
        BufferedImage sheet = ImageIO.read(new File(dir, "tentacle.png"));
        BufferedImage out = new BufferedImage(STRIP * ROWS, CELL_H, BufferedImage.TYPE_INT_ARGB);
        for (int row = 0; row < ROWS; row++) {
            int[][] lines = new int[CELL_H][];
            for (int y = 0; y < CELL_H; y++) {
                int left = -1, right = -1;
                for (int x = 0; x < CELL_W; x++) {
                    if (sheet.getRGB(x, row * CELL_H + y) >>> 24 > SOLID) {
                        left = left < 0 ? x : left;
                        right = x;
                    }
                }
                if (left < 0 || right - left < 1) {
                    continue;
                }
                lines[y] = new int[STRIP];
                for (int u = 0; u < STRIP; u++) {
                    int x = Math.min(right, left + (int) ((u + 0.5) / STRIP * (right - left + 1)));
                    int colour = sheet.getRGB(x, row * CELL_H + y);
                    // (Defeated: its picture is white; the gaps between its suckers, white too.)
                    lines[y][u] = colour >>> 24 > SOLID ? colour | 0xFF000000 : row == 2 ? 0xFFFFFFFF : 0xFF000000;
                }
            }
            for (int y = 0; y < CELL_H; y++) {
                int[] line = lines[y];
                for (int far = 1; line == null && far < CELL_H; far++) {
                    line = y + far < CELL_H && lines[y + far] != null ? lines[y + far] : y - far >= 0 ? lines[y - far] : null;
                }
                for (int u = 0; u < STRIP && line != null; u++) {
                    out.setRGB(row * STRIP + u, y, line[u]);
                }
            }
        }
        ImageIO.write(out, "png", new File(dir, "tentacle_coil.png"));
        System.out.println("tentacle_coil.png: " + out.getWidth() + " x " + out.getHeight());
    }
}
