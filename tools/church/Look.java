import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The model looked at from chosen places, large: Look <inside|outside|basil|cave|house> <dl> <out.png> <bright> <columns> (x y z yaw pitch fov)...
 * bright: what the picture's colours are multiplied by (to look it over; 1 as it is). The mound and the cave read the
 * mod's own pictures from src/main/resources/assets/omori (run from the repository's root).
 */
public class Look {
    /**
     * The church's inside or SNOWY HILL as its generator builds it. `figures`: with what the mod draws itself standing in
     * it (the pines, those in the pews), to look at; without, the model as the mod gets it.
     */
    static Mesh model(String which, Path dl, boolean figures) throws Exception {
        if (which.equals("inside")) {
            Inside in = new Inside(Tmap.load(dl, "456"));
            in.build(figures);
            return in.mesh;
        }
        Path assets = Path.of("src/main/resources/assets/omori");
        if (which.equals("basil")) {
            // (The mound before the OLD SHOE, map 96: with the ground round it to look at; its trees are the mod's things.)
            BasilMound b = new BasilMound(Tmap.load(dl, "96"), assets);
            b.build(figures);
            if (figures) {
                b.things(assets);
            }
            return b.mesh;
        }
        if (which.equals("house")) {
            // (BASIL's house, the OLD SHOE's inside, map 98: its plants are the mod's things, stood to look at.)
            BasilHouse h = new BasilHouse(Tmap.load(dl, "98"));
            h.build(figures);
            return h.mesh;
        }
        if (which.equals("cave")) {
            // (The OLD SHOE's clearing as a cave, map 97: with its ground and trees to look at.)
            BasilCave c = new BasilCave(Tmap.load(dl, "97"), assets);
            c.build(figures);
            if (figures) {
                c.things(assets);
            }
            return c.mesh;
        }
        Outside o = new Outside(Tmap.load(dl, "455"));
        o.preview = figures;
        o.heights();
        o.terrain();
        o.pines();
        o.baskets();
        o.statues();
        new ChurchOut(o).build();
        return o.mesh;
    }

    public static void main(String[] a) throws Exception {
        Mesh mesh = model(a[0], Path.of(a[1]), true);
        double bright = Double.parseDouble(a[3]);
        int columns = Integer.parseInt(a[4]);
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        for (int k = 5; k + 5 < a.length; k += 6) {
            double[] v = new double[6];
            for (int i = 0; i < 6; i++) {
                v[i] = Double.parseDouble(a[k + i]);
            }
            BufferedImage img = View.look(mesh, new double[]{v[0], v[1], v[2]}, v[3], v[4], v[5], 800, 500);
            if (bright != 1) {
                for (int y = 0; y < img.getHeight(); y++) {
                    for (int x = 0; x < img.getWidth(); x++) {
                        int c = img.getRGB(x, y);
                        int r = (int) Math.min(255, (c >> 16 & 255) * bright), g = (int) Math.min(255, (c >> 8 & 255) * bright), b = (int) Math.min(255, (c & 255) * bright);
                        img.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
                    }
                }
            }
            names.add(String.format("eye %.2f %.2f %.2f yaw %.0f pitch %.0f fov %.0f", v[0], v[1], v[2], v[3], v[4], v[5]));
            shots.add(img);
        }
        View.sheet(Path.of(a[2]), columns, names, shots);
        System.out.println(a[2]);
    }
}
