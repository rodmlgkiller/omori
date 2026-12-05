import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The model looked at from chosen places, large: Look <inside|outside> <dl> <out.png> <bright> <columns> (x y z yaw pitch fov)...
 * bright: what the picture's colours are multiplied by (to look it over; 1 as it is).
 */
public class Look {
    public static void main(String[] a) throws Exception {
        Mesh mesh;
        if (a[0].equals("inside")) {
            Inside in = new Inside(Tmap.load(Path.of(a[1]), "456"));
            in.build(true);
            mesh = in.mesh;
        } else {
            Outside o = new Outside(Tmap.load(Path.of(a[1]), "455"));
            o.heights();
            o.terrain();
            o.pines();
            o.baskets();
            o.statues();
            new ChurchOut(o).build();
            mesh = o.mesh;
        }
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
