import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * The faceless ones of MEAT ROOM (BLACK SPACE's eleventh sequence) half out of its holes, their arms on the edge: the user's
 * (2026-12-23) "coger el diseño de kel nadando y quitarle los rasgos faciales". Out of OMORI's own drawings, nothing drawn
 * anew: KEL's and HERO's swimming (dw_kel, dw_hero: their columns 6 to 8), the lines of the water off, their skin the
 * mannequins', and the mannequin's own blank head (bs_mannequins) on them; AUBREY, MARI and BASIL, whom the mod has not
 * swimming, KEL's arms in the colours of what each wears under their own blank heads, their long hair hanging as it does.
 * <p>
 * Out: bs_faceless.png, 32 px cells: three frames each of AUBREY, KEL, HERO, BASIL, MARI across; seen from the front, facing
 * left, right, from behind down.
 * And 509_holes.json: the holes of the room's floor (its picture's see-through tiles), a row of tiles a line, O a hole.
 * <pre>java tools/headspace/FacelessArt.java src/main/resources/assets/omori</pre>
 */
public class FacelessArt {

    static final int F = 32, SKIN = 0xFFECD1FE, SHADE = 0xFFD5BDFB;
    /** Where each one's walking frames are in the mannequins' sheet (cell of its first), whose swimming it has, what it wears. */
    enum Who {
        AUBREY(0, 0, false, 0xFFABE4F3, 0xFFACE5F3, true), KEL(3, 0, false, 0, 0, false), HERO(6, 0, true, 0, 0, false),
        BASIL(9, 0, false, 0xFFDCFF75, 0xFF02C7B4, false), MARI(0, 4, false, 0xFFFFFFFF, 0xFF8C6DFF, true);

        final int column, row, light, other;
        final boolean hero, longHair;

        Who(int column, int row, boolean hero, int light, int other, boolean longHair) {
            this.column = column;
            this.row = row;
            this.hero = hero;
            this.light = light;
            this.other = other;
            this.longHair = longHair;
        }
    }

    public static void main(String[] args) throws Exception {
        File dir = new File(args[0], "textures/blackspace/characters");
        BufferedImage kel = ImageIO.read(new File(dir, "dw_kel.png")), hero = ImageIO.read(new File(dir, "dw_hero.png")),
                blank = ImageIO.read(new File(dir, "bs_mannequins.png"));
        BufferedImage out = new BufferedImage(Who.values().length * 3 * F, 4 * F, BufferedImage.TYPE_INT_ARGB);
        for (Who who : Who.values()) {
            for (int side = 0; side < 4; side++) {
                for (int frame = 0; frame < 3; frame++) {
                    cell(who, side, frame, who.hero ? hero : kel, blank, out);
                }
            }
        }
        ImageIO.write(out, "png", new File(dir, "bs_faceless.png"));
        holes(new File(args[0]));
        System.out.println("bs_faceless.png " + out.getWidth() + " x " + out.getHeight());
    }

    /** The floor's holes: the tiles whose middle is see-through in the map's picture. */
    static void holes(File assets) throws Exception {
        BufferedImage floor = ImageIO.read(new File(assets, "textures/headspace/509.png"));
        StringBuilder rows = new StringBuilder("[\n");
        int count = 0;
        for (int y = 0; y < floor.getHeight() / F; y++) {
            rows.append(y == 0 ? "" : ",\n").append('"');
            for (int x = 0; x < floor.getWidth() / F; x++) {
                boolean hole = floor.getRGB(x * F + F / 2, y * F + F / 2) >>> 24 < 128;
                rows.append(hole ? 'O' : '.');
                count += hole ? 1 : 0;
            }
            rows.append('"');
        }
        java.nio.file.Files.writeString(new File(assets, "headspace/509_holes.json").toPath(), rows.append("\n]\n"));
        System.out.println(count + " holes");
    }

    static void cell(Who who, int side, int frame, BufferedImage swims, BufferedImage blank, BufferedImage out) {
        int sx = (6 + frame) * F, sy = side * F, bx = (who.column + 1) * F, by = (who.row + side) * F, ox = (who.ordinal() * 3 + frame) * F, oy = side * F;
        // How much lower its head is swimming than walking, and the last row of its head there.
        int down = (side == 1 || side == 2 ? 3 : 2) + (frame == 1 ? 1 : 0), neck = 18;
        int bottom = 0;
        for (int y = 0; y < F; y++) {
            for (int x = 0; x < F; x++) {
                if (body(swims.getRGB(sx + x, sy + y))) {
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (who.longHair && side != 3) {
            hair(blank, bx, by, neck, down, bottom, out, ox, oy);
        }
        for (int y = neck - 2 + down; y < F; y++) {
            for (int x = 0; x < F; x++) {
                int c = swims.getRGB(sx + x, sy + y);
                if (body(c)) {
                    out.setRGB(ox + x, oy + y, worn(who, c));
                }
            }
        }
        if (who.longHair && side == 3) {
            hair(blank, bx, by, neck, down, bottom - 1, out, ox, oy);
        }
        for (int y = 0; y <= neck - (side == 1 || side == 2 ? 1 : 0); y++) {
            for (int x = 0; x < F; x++) {
                int c = blank.getRGB(bx + x, by + y);
                if (c >>> 24 == 255) {
                    out.setRGB(ox + x, oy + y + down, c);
                }
            }
        }
    }

    /** Its hair under its head, as it hangs walking (its own colours and outline only), down to where the hole hides it. */
    static void hair(BufferedImage blank, int bx, int by, int neck, int down, int bottom, BufferedImage out, int ox, int oy) {
        for (int y = neck; y + down <= bottom && y < F; y++) {
            for (int x = 0; x < F; x++) {
                int c = blank.getRGB(bx + x, by + y);
                if (c >>> 24 == 255 && (hairy(c) || hairy(at(blank, bx + x - 1, by + y)) || hairy(at(blank, bx + x + 1, by + y))) && !cloth(c)) {
                    out.setRGB(ox + x, oy + y + down, c);
                }
            }
        }
    }

    static int at(BufferedImage image, int x, int y) {
        return x < 0 || x >= image.getWidth() ? 0 : image.getRGB(x, y);
    }

    /** (The water's lines are see-through.) */
    static boolean body(int c) {
        return c >>> 24 == 255;
    }

    static boolean hairy(int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        return c >>> 24 == 255 && r > 80 && r < 100 && g < 6 && b > 175 && b < 190;
    }

    static boolean cloth(int c) {
        return (c >> 8 & 255) > 90 || (c >> 16 & 255) > 200;
    }

    static int worn(Who who, int c) {
        int r = c >> 16 & 255, g = c >> 8 & 255, b = c & 255;
        if (r > 200 && g >= 120 && g < 235 && b < 205 && r > g && g > b) {
            return g > 200 ? SKIN : SHADE;
        }
        if (who.light == 0 || r > 80 && r < 115 && g < 24) {
            return 0xFF000000 | c;
        }
        return r > 240 && g > 240 && b > 240 ? who.light : who.other;
    }
}
