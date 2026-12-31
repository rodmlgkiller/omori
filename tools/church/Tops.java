import java.nio.file.Path;
import java.util.Arrays;

/**
 * The model's floors seen from straight above, 16 px a block (a tile 32 px, as OMORI draws it): each pixel the highest
 * flat face there; dark red where there is none. Tops <inside|outside> <dl> <out.png>
 *
 * The check the coverage cannot make. What OMORI shades on its ground for its own view (the snow's edge where a round
 * cliff's side passes, a foot's see-through corner) is OMORI's picture there, so the coverage counts it right; seen from
 * above, or walked over, it is a dark mark lying on a floor that goes on. Here it shows.
 */
public class Tops {
    public static void main(String[] a) throws Exception {
        draw(Look.model(a[0], Path.of(a[1]), false), Path.of(a[2]));
    }

    static void draw(Mesh mesh, Path file) throws java.io.IOException {
        int w = mesh.tw * 32, h = mesh.th * 32;
        Img out = Img.flat(w, h, 0xFF400000);
        float[] high = new float[w * h];
        Arrays.fill(high, Float.NEGATIVE_INFINITY);
        int floors = 0;
        for (Quad q : mesh.quads) {
            float y = q.v[1];
            if (q.glow || q.v[4] != y || q.v[7] != y || q.v[10] != y) {
                continue;
            }
            // (Its corners: a top left, b bottom left, c bottom right, d top right of its picture. Across: a to d; down: a to b.)
            double ax = q.v[0], az = q.v[2], ux = q.v[9] - ax, uz = q.v[11] - az, vx = q.v[3] - ax, vz = q.v[5] - az;
            double det = ux * vz - uz * vx;
            if (det == 0) {
                continue;
            }
            double x0 = ax, x1 = ax, z0 = az, z1 = az;
            for (int k = 1; k < 4; k++) {
                x0 = Math.min(x0, q.v[k * 3]);
                x1 = Math.max(x1, q.v[k * 3]);
                z0 = Math.min(z0, q.v[k * 3 + 2]);
                z1 = Math.max(z1, q.v[k * 3 + 2]);
            }
            Img img = mesh.atlas.imgs.get(q.tex);
            floors++;
            for (int pz = Math.max(0, (int) Math.floor(z0 * 16)); pz < Math.min(h, (int) Math.ceil(z1 * 16)); pz++) {
                for (int px = Math.max(0, (int) Math.floor(x0 * 16)); px < Math.min(w, (int) Math.ceil(x1 * 16)); px++) {
                    // (Where in the quad the pixel's middle is, 0..1 across and down.)
                    double dx = (px + 0.5) / 16 - ax, dz = (pz + 0.5) / 16 - az;
                    double s = (dx * vz - dz * vx) / det, t = (ux * dz - uz * dx) / det;
                    if (s < 0 || s >= 1 || t < 0 || t >= 1) {
                        continue;
                    }
                    int c = img.get((int) Math.floor(q.st[0] + (q.st[4] - q.st[0]) * s), (int) Math.floor(q.st[1] + (q.st[5] - q.st[1]) * t));
                    if ((c >>> 24) >= 128 && y >= high[pz * w + px]) {
                        high[pz * w + px] = y;
                        out.p[pz * w + px] = c | 0xFF000000;
                    }
                }
            }
        }
        out.write(file);
        System.out.println(floors + " flat faces -> " + file);
    }
}
