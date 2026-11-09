import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/**
 * THE ABYSS's figures and creatures, drawn here as pixel art after OMORI's (none of OMORI's own pictures: these are this
 * mod's own drawings of them):
 * <ul>
 * <li>textures/entity/abyss/figures.png (128 x 64): the HITCHHIKER (khaki coat and hat, blond, white-rimmed glasses,
 * thumb up, his case; 2 frames of 32 x 64 at x 0 and 32), AUBREY? (bones lying, a pink bow on the skull: 40 x 20 at 64,
 * 0), bones hanging (28 x 44 at 64, 20), a LITTLE ONE (a black lump, two eyes: 2 frames of 20 x 10 at 104, 0 and 104,
 * 10); outlined in the DEEP WELL's purple as OMORI's NPCs down there are;</li>
 * <li>textures/entity/something/angi.png (4 frames of 128 x 128): ANGI, a scribbled black anglerfish, its mouth of grey
 * teeth, its white eyes, its bulb on a stalk; bobbing, its mouth working, its bulb swaying;</li>
 * <li>textures/abyss/waterfall.png (16 x 64): a waterfall's falling stripes, its purple, see-through between;</li>
 * <li>textures/abyss/white.png: plain white, for shapes coloured by hand (client/AbyssMesh);</li>
 * <li>textures/entity/abyss/picnic_*_dark.png: "Mari?"'s picnic (the mod's own textures) gone dark grey, ABBI'S LAIR's.</li>
 * </ul>
 * java AbyssSprites.java ASSETS_DIR(src/main/resources/assets/omori)
 */
public class AbyssSprites {

    static final int CLEAR = 0, OUTLINE = 0xFF4A2BC8;

    public static void main(String[] a) throws Exception {
        File assets = new File(a[0]);
        File entity = new File(assets, "textures/entity/abyss");
        entity.mkdirs();
        BufferedImage sheet = new BufferedImage(128, 64, BufferedImage.TYPE_INT_ARGB);
        paste(sheet, hitchhiker(false), 0, 0);
        paste(sheet, hitchhiker(true), 32, 0);
        paste(sheet, aubrey(), 64, 0);
        paste(sheet, bones(), 64, 20);
        paste(sheet, littleOne(false), 104, 0);
        paste(sheet, littleOne(true), 104, 10);
        ImageIO.write(sheet, "png", new File(entity, "figures.png"));
        BufferedImage angi = new BufferedImage(512, 128, BufferedImage.TYPE_INT_ARGB);
        for (int f = 0; f < 4; f++) {
            paste(angi, angi(f), f * 128, 0);
        }
        ImageIO.write(angi, "png", new File(assets, "textures/entity/something/angi.png"));
        File abyss = new File(assets, "textures/abyss");
        abyss.mkdirs();
        ImageIO.write(waterfall(), "png", new File(abyss, "waterfall.png"));
        BufferedImage white = new BufferedImage(4, 4, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 4; y++) {
            for (int x = 0; x < 4; x++) {
                white.setRGB(x, y, 0xFFFFFFFF);
            }
        }
        ImageIO.write(white, "png", new File(abyss, "white.png"));
        ImageIO.write(vulnerable(), "png", new File(assets, "textures/mob_effect/vulnerable.png"));
        for (String part : new String[]{"picnic_blanket", "picnic_basket"}) {
            ImageIO.write(dark(ImageIO.read(new File(assets, "textures/entity/" + part + ".png"))), "png", new File(entity, part + "_dark.png"));
        }
        System.out.println("figures, angi, waterfall");
    }

    // ---------------------------------------------------------------- drawing bits

    static void paste(BufferedImage to, BufferedImage from, int x, int y) {
        for (int j = 0; j < from.getHeight(); j++) {
            for (int i = 0; i < from.getWidth(); i++) {
                to.setRGB(x + i, y + j, from.getRGB(i, j));
            }
        }
    }

    static int rgb(int r, int g, int b) {
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    static void rect(BufferedImage img, int x0, int y0, int x1, int y1, int c) {
        for (int y = y0; y <= y1; y++) {
            for (int x = x0; x <= x1; x++) {
                set(img, x, y, c);
            }
        }
    }

    static void ellipse(BufferedImage img, double cx, double cy, double rx, double ry, int c) {
        for (int y = (int) (cy - ry) - 1; y <= cy + ry + 1; y++) {
            for (int x = (int) (cx - rx) - 1; x <= cx + rx + 1; x++) {
                double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry;
                if (dx * dx + dy * dy <= 1) {
                    set(img, x, y, c);
                }
            }
        }
    }

    static void set(BufferedImage img, int x, int y, int c) {
        if (x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight()) {
            img.setRGB(x, y, c);
        }
    }

    static int get(BufferedImage img, int x, int y) {
        return x >= 0 && y >= 0 && x < img.getWidth() && y < img.getHeight() ? img.getRGB(x, y) : 0;
    }

    /** Every clear pixel next to a drawn one (not diagonally): the outline's colour. */
    static void outline(BufferedImage img, int colour) {
        BufferedImage copy = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_ARGB);
        paste(copy, img, 0, 0);
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                if ((copy.getRGB(x, y) >>> 24) != 0) {
                    continue;
                }
                if ((get(copy, x - 1, y) >>> 24) != 0 || (get(copy, x + 1, y) >>> 24) != 0 || (get(copy, x, y - 1) >>> 24) != 0
                        || (get(copy, x, y + 1) >>> 24) != 0) {
                    img.setRGB(x, y, colour);
                }
            }
        }
    }

    // ---------------------------------------------------------------- the HITCHHIKER

    static BufferedImage hitchhiker(boolean thumbUp) {
        BufferedImage img = new BufferedImage(32, 64, BufferedImage.TYPE_INT_ARGB);
        int coat = rgb(207, 201, 166), coatDark = rgb(169, 162, 125), hat = rgb(196, 190, 150), hatDark = rgb(150, 144, 108);
        int hair = rgb(242, 226, 138), skin = rgb(244, 217, 193), glass = rgb(58, 58, 92), white = rgb(255, 255, 255);
        int pants = rgb(124, 106, 226), shoe = rgb(70, 52, 160), belt = rgb(150, 142, 104), button = rgb(120, 112, 84);
        int caseC = rgb(150, 110, 200), caseDark = rgb(110, 76, 160);
        // The hat: its crown, its wide brim.
        ellipse(img, 16, 6.5, 6, 4.5, hat);
        rect(img, 10, 7, 21, 8, hatDark);
        rect(img, 5, 9, 26, 10, hat);
        rect(img, 6, 11, 25, 11, hatDark);
        // Hair down the sides, the face, the glasses.
        rect(img, 8, 12, 23, 19, hair);
        rect(img, 10, 12, 21, 20, skin);
        rect(img, 9, 14, 22, 16, white);
        rect(img, 10, 15, 14, 16, glass);
        rect(img, 17, 15, 21, 16, glass);
        rect(img, 14, 19, 17, 19, rgb(214, 160, 150));
        // The coat: shoulders to its hem, its lapels, buttons, belt.
        rect(img, 8, 21, 23, 50, coat);
        rect(img, 7, 23, 8, 48, coatDark);
        rect(img, 23, 23, 24, 48, coatDark);
        for (int y = 21; y <= 27; y++) {
            set(img, 12 + (y - 21) / 2, y, coatDark);
            set(img, 19 - (y - 21) / 2, y, coatDark);
        }
        rect(img, 15, 22, 16, 50, coatDark);
        rect(img, 8, 32, 23, 33, belt);
        for (int y : new int[]{26, 37, 43}) {
            set(img, 13, y, button);
            set(img, 18, y, button);
        }
        // His legs, socks and shoes.
        rect(img, 10, 51, 14, 58, pants);
        rect(img, 17, 51, 21, 58, pants);
        rect(img, 10, 59, 14, 59, white);
        rect(img, 17, 59, 21, 59, white);
        rect(img, 9, 60, 14, 62, shoe);
        rect(img, 17, 60, 22, 62, shoe);
        // His right arm out (the viewer's left), the hand's thumb up; the left one down, holding his case.
        rect(img, 3, 30, 8, 33, coat);
        rect(img, 1, 29, 4, 33, skin);
        rect(img, 1, thumbUp ? 25 : 26, 2, 29, skin);
        rect(img, 24, 24, 26, 41, coatDark);
        rect(img, 24, 42, 26, 44, skin);
        rect(img, 23, 45, 29, 53, caseC);
        rect(img, 23, 52, 29, 53, caseDark);
        rect(img, 25, 44, 27, 44, caseDark);
        outline(img, OUTLINE);
        return img;
    }

    // ---------------------------------------------------------------- bones

    static final int BONE = rgb(232, 230, 242), BONE_DARK = rgb(176, 172, 196), HOLE = rgb(40, 30, 70);

    /** AUBREY?: bones lying on their side, her pink bow on the skull. */
    static BufferedImage aubrey() {
        BufferedImage img = new BufferedImage(40, 20, BufferedImage.TYPE_INT_ARGB);
        // Skull (left), its jaw, its eye holes.
        ellipse(img, 7, 12, 5, 4.5, BONE);
        rect(img, 4, 15, 9, 17, BONE_DARK);
        rect(img, 5, 11, 6, 12, HOLE);
        rect(img, 9, 11, 10, 12, HOLE);
        // The bow on top of it.
        int pink = rgb(255, 120, 184), pinkDark = rgb(214, 70, 140);
        ellipse(img, 4, 6, 3, 2.2, pink);
        ellipse(img, 10, 6, 3, 2.2, pink);
        rect(img, 6, 5, 8, 7, pinkDark);
        // Spine and ribs, the pelvis, a leg bent, an arm along.
        rect(img, 12, 14, 30, 14, BONE_DARK);
        for (int x = 14; x <= 24; x += 3) {
            rect(img, x, 10, x, 18, BONE);
        }
        ellipse(img, 29, 14, 3, 3, BONE);
        rect(img, 32, 15, 38, 15, BONE);
        rect(img, 33, 12, 38, 12, BONE);
        rect(img, 37, 12, 38, 17, BONE_DARK);
        rect(img, 13, 18, 22, 18, BONE);
        outline(img, OUTLINE);
        return img;
    }

    /** Bones hanging on a wall: arms up over the skull, ribs, legs down. */
    static BufferedImage bones() {
        BufferedImage img = new BufferedImage(28, 44, BufferedImage.TYPE_INT_ARGB);
        ellipse(img, 14, 10, 4.5, 4.5, BONE);
        rect(img, 11, 9, 12, 10, HOLE);
        rect(img, 16, 9, 17, 10, HOLE);
        rect(img, 12, 13, 16, 15, BONE_DARK);
        // Arms raised to where they hang from.
        for (int i = 0; i < 10; i++) {
            set(img, 8 - i / 2, 15 - i, BONE);
            set(img, 9 - i / 2, 15 - i, BONE);
            set(img, 19 + i / 2, 15 - i, BONE);
            set(img, 20 + i / 2, 15 - i, BONE);
        }
        rect(img, 13, 16, 14, 30, BONE_DARK);
        for (int y = 17; y <= 25; y += 2) {
            rect(img, 9, y, 18, y, BONE);
        }
        ellipse(img, 14, 31, 4, 2.5, BONE);
        rect(img, 10, 33, 11, 43, BONE);
        rect(img, 17, 33, 18, 43, BONE);
        outline(img, OUTLINE);
        return img;
    }

    /** A LITTLE ONE: a black lump lying there, two small eyes; the other frame a little flatter (breathing). */
    static BufferedImage littleOne(boolean breathing) {
        BufferedImage img = new BufferedImage(20, 10, BufferedImage.TYPE_INT_ARGB);
        double h = breathing ? 3.6 : 4.4;
        ellipse(img, 10, 9.5, 8.5, h, rgb(14, 12, 20));
        ellipse(img, 9, 9.5 - h * 0.5, 4, 1.2, rgb(42, 38, 58));
        set(img, 7, (int) (9.5 - h * 0.45), rgb(255, 255, 255));
        set(img, 12, (int) (9.5 - h * 0.45), rgb(255, 255, 255));
        return img;
    }

    // ---------------------------------------------------------------- ANGI

    static BufferedImage angi(int frame) {
        BufferedImage img = new BufferedImage(128, 128, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(41 + frame * 7);
        double bob = Math.sin(frame * Math.PI / 2) * 2.5;
        double cx = 60, cy = 74 + bob;
        int black = rgb(10, 10, 12);
        // Its body: a big round head-body tapering to the tail on the right.
        ellipse(img, cx, cy, 42, 36, black);
        for (int i = 0; i < 26; i++) {
            ellipse(img, cx + 40 + i * 1.1, cy + 6 + i * 0.2, Math.max(1, 14 - i * 0.5), Math.max(1, 12 - i * 0.42), black);
        }
        // The tail's fin.
        for (int y = -10; y <= 10; y++) {
            for (int x = 0; x < 10 - Math.abs(y) / 2; x++) {
                set(img, (int) (cx + 66 + x), (int) (cy + 8 + y + (frame % 2 == 0 ? 1 : -1) * x / 4), black);
            }
        }
        // Its scribbles: short grey strokes all over it.
        for (int i = 0; i < 260; i++) {
            double x = cx - 40 + r.nextDouble() * 80, y = cy - 34 + r.nextDouble() * 68;
            double dx = (x - cx) / 42, dy = (y - cy) / 36;
            if (dx * dx + dy * dy > 0.92) {
                continue;
            }
            double angle = r.nextDouble() * Math.PI, len = 3 + r.nextDouble() * 6;
            int shade = 30 + r.nextInt(40);
            for (int t = 0; t < len; t++) {
                set(img, (int) (x + Math.cos(angle) * t), (int) (y + Math.sin(angle) * t), rgb(shade, shade, shade + 6));
            }
        }
        // Its mouth: wide, its jagged grey teeth up and down (opening and closing).
        double open = frame == 1 || frame == 2 ? 9 : 5;
        int mouthX0 = (int) (cx - 34), mouthX1 = (int) (cx + 16), mouthY = (int) (cy + 4);
        rect(img, mouthX0, (int) (mouthY - open), mouthX1, (int) (mouthY + open), rgb(4, 2, 6));
        for (int x = mouthX0; x <= mouthX1; x += 6) {
            int tall = 7 + r.nextInt(6);
            for (int t = 0; t < tall; t++) {
                int w = Math.max(0, 2 - t / 3);
                rect(img, x + 3 - w, (int) (mouthY - open - 3 + t), x + 3 + w, (int) (mouthY - open - 3 + t), t < 3 ? rgb(205, 205, 210) : rgb(150, 150, 158));
                rect(img, x + 1 - w, (int) (mouthY + open + 3 - t), x + 1 + w, (int) (mouthY + open + 3 - t), t < 3 ? rgb(205, 205, 210) : rgb(150, 150, 158));
            }
        }
        // Its eyes over the mouth: white slits.
        rect(img, (int) (cx - 26), (int) (cy - 16), (int) (cx - 20), (int) (cy - 14), rgb(255, 255, 255));
        rect(img, (int) (cx - 6), (int) (cy - 16), (int) (cx), (int) (cy - 14), rgb(255, 255, 255));
        // Its stalk, bent forward, its bulb at the end (swaying).
        double sway = Math.sin(frame * Math.PI / 2 + 1) * 4;
        double bx = cx - 30 + sway, by = cy - 58;
        for (int t = 0; t <= 40; t++) {
            double s = t / 40.0;
            double x = cx - 6 + (bx - (cx - 6)) * s, y = (cy - 34) + (by - (cy - 34)) * s - Math.sin(s * Math.PI) * 10;
            set(img, (int) x, (int) y, black);
            set(img, (int) x + 1, (int) y, black);
        }
        ellipse(img, bx, by, 7, 7, rgb(235, 235, 240));
        ellipse(img, bx, by, 4.5, 4.5, rgb(20, 20, 24));
        ellipse(img, bx - 1, by - 1, 1.5, 1.5, rgb(255, 255, 255));
        return img;
    }

    /** "Mari?"'s picnic made the lair's dark one: its colours gone grey, darkened, a little blue in its shadows. */
    static BufferedImage dark(BufferedImage in) {
        BufferedImage out = new BufferedImage(in.getWidth(), in.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < in.getHeight(); y++) {
            for (int x = 0; x < in.getWidth(); x++) {
                int c = in.getRGB(x, y), a = c >>> 24;
                int l = (int) (((c >> 16 & 255) * 0.3 + (c >> 8 & 255) * 0.59 + (c & 255) * 0.11) * 0.42);
                out.setRGB(x, y, a << 24 | l << 16 | l << 8 | Math.min(255, l + 10));
            }
        }
        return out;
    }

    /** VULNERABLE's icon (18 x 18): a heart cracked down its middle, OMORI's red, purple round it. */
    static BufferedImage vulnerable() {
        BufferedImage img = new BufferedImage(18, 18, BufferedImage.TYPE_INT_ARGB);
        int red = rgb(226, 40, 70), dark = rgb(150, 16, 44), shine = rgb(255, 160, 176);
        ellipse(img, 6, 6.5, 3.8, 3.6, red);
        ellipse(img, 12, 6.5, 3.8, 3.6, red);
        for (int y = 7; y <= 15; y++) {
            int half = (int) Math.round((15 - y) * 0.95);
            rect(img, 9 - half, y, 8 + half, y, red);
        }
        rect(img, 4, 5, 5, 6, shine);
        int x = 9;
        for (int y = 3; y <= 15; y++) {
            x += y % 3 == 0 ? 1 : y % 3 == 1 ? -1 : 0;
            set(img, x, y, CLEAR);
            set(img, x - 1, y, dark);
        }
        outline(img, OUTLINE);
        return img;
    }

    // ---------------------------------------------------------------- waterfall

    static BufferedImage waterfall() {
        BufferedImage img = new BufferedImage(16, 64, BufferedImage.TYPE_INT_ARGB);
        Random r = new Random(5);
        int[] columns = new int[16];
        for (int x = 0; x < 16; x++) {
            columns[x] = r.nextInt(64);
        }
        for (int y = 0; y < 64; y++) {
            for (int x = 0; x < 16; x++) {
                double edge = Math.min(x, 15 - x) / 3.0;
                double stripe = 0.5 + 0.5 * Math.sin((y + columns[x]) * Math.PI * 2 / 64 * 3);
                int alpha = (int) (Math.min(1, edge) * (120 + 100 * stripe));
                int light = (int) (150 + 80 * stripe);
                img.setRGB(x, y, alpha << 24 | (int) (light * 0.72) << 16 | (int) (light * 0.58) << 8 | Math.min(255, light + 20));
            }
        }
        return img;
    }
}
