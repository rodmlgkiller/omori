import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.function.Consumer;

/**
 * TV GIRL's house in 3D: OMORI's giant television (tools/tv_house_sprite.png, from OMORI's DW_Otherworld.png, drawn for
 * its 3/4 view) made a television seen from all round, about as big as the RECYCLING MACHINE (1 px = 1/16 block: 4
 * blocks across, 4:3-ish). Its purple casing (the drawing's colours, shaded for 3D: lighter up top, darker round the back,
 * each face outlined as the drawing is); its dark purple frame (the drawing's dark band) standing 2 px out round the
 * screen, its inner edges in shadow, a speaker grille, a light and two knobs under the screen; the screen sunk in it; a
 * CRT's tube bulging out at the back; its antenna on top (the drawing's two rods leaning apart); four feet.
 * <p>
 * The screen's pictures are apart: its colour bars (the drawing's seven colours over its static, as OMORI's GIF of it:
 * the static flickering, a brighter band rolling down, now and then a line torn aside), SCREEN_FRAMES of them in
 * tv_house/screen_bars.png; its static while its picture changes (tv_house/screen_static.png, STATIC_FRAMES: as a channel
 * changing); the glass over each (tv_house/screen_glass.png: scanlines, its rounded corners, a glare). (TV GIRL on it is
 * not written here: her room, tools/TvGirlRoom, and what she does over it, tv_house/tv_girl.json, by hand.)
 * <p>
 * Writes textures/entity/tv_house.png (the casing), textures/entity/tv_house/*.png (the screen's) and tv_house/model.json:
 * its boxes (each face's pixels in the texture; the rods turned about z), its screen (where, and its pictures: frames, ticks
 * each).
 * args: outTexture.png outScreenDir outModel.json
 */
public class TvHouse {

    static final int OUTLINE = 0xFF2A1C4E, CASING = 0xFF822ADC, CASING_DARK = 0xFF6820B8, CASING_LIGHT = 0xFF9A48EE,
            TOP = 0xFF8A63FF, TOP_EDGE = 0xFFA68CFF, BEZEL = 0xFF33235F, BEZEL_LIGHT = 0xFF4E3990, BEZEL_DARK = 0xFF1F1540,
            SHADOW = 0xFF140D26, GRILLE = 0xFF1A1236, LED = 0xFFFF4F6E, LED_LIGHT = 0xFFFFB0C0, KNOB = 0xFF5A4699,
            KNOB_LIGHT = 0xFF8A78D0, FOOT = 0xFF22183F, CABLE = 0xFF231838, CABLE_LIGHT = 0xFF453670, PRONG = 0xFFDCD8F0,
            PRONG_DARK = 0xFF9C96B8;
    /** The drawing's colour bars (left to right) and its static's specks. */
    static final int[] BARS = {0xFFECECEC, 0xFF76E3FF, 0xFF00F5F4, 0xFF00FF2D, 0xFFFF45ED, 0xFFFF4545, 0xFF444AFF};
    static final int[] SPECKS = {0xFFF1FF37, 0xFFAD33CB, 0xFF00FF2D, 0xFFFF45ED, 0xFFECECEC, 0xFF76E3FF};
    static final int STATIC = 0xFF3C3C3C;
    /** The screen (px): its size, its pictures. */
    static final int SCREEN_W = 48, SCREEN_H = 32, SCREEN_FRAMES = 8, SCREEN_TICKS = 3, STATIC_FRAMES = 4;
    static final int ATLAS = 256;

    static BufferedImage atlas;
    static int packX = 0, packY = 0, rowH = 0;
    static final List<String> boxes = new ArrayList<>();

    public static void main(String[] a) throws Exception {
        atlas = new BufferedImage(ATLAS, ATLAS, BufferedImage.TYPE_INT_ARGB);
        File screens = new File(a[1]);
        screens.mkdirs();

        // Its feet.
        int[] foot = place(flat(4, 4, FOOT, FOOT), 4, 4), footSide = place(flat(4, 2, FOOT, FOOT), 4, 2);
        for (int x : new int[]{-30, 26}) {
            for (int z : new int[]{-5, 11}) {
                box(x, 0, z, x + 4, 2, z + 4, footSide, footSide, footSide, footSide, foot, foot, null);
            }
        }
        // Its casing: the body (its front the frame's and the screen's), lighter up top, darker round the back.
        int[] side = place(shaded(24, 50, CASING, img -> vents(img, 3, 5, 3)), 24, 50);
        int[] back = place(shaded(64, 50, CASING_DARK, img -> backVents(img)), 64, 50);
        int[] top = place(top(64, 24), 64, 24);
        int[] under = place(flat(64, 24, CASING_DARK, OUTLINE), 64, 24);
        box(-32, 2, -7, 32, 52, 17, null, back, side, side, top, under, null);
        // The tube's bulge at the back, in two steps.
        int[] bulge1Side = place(shaded(6, 38, CASING_DARK, null), 6, 38), bulge1Back = place(shaded(48, 38, CASING_DARK, img -> backVents(img)), 48, 38);
        int[] bulge1Top = place(flat(48, 6, CASING, OUTLINE), 48, 6), bulge1Under = place(flat(48, 6, CASING_DARK, OUTLINE), 48, 6);
        box(-24, 8, -13, 24, 46, -7, null, bulge1Back, bulge1Side, bulge1Side, bulge1Top, bulge1Under, null);
        int[] bulge2Side = place(shaded(6, 26, CASING_DARK, null), 6, 26), bulge2Back = place(shaded(32, 26, CASING_DARK, null), 32, 26);
        int[] bulge2Top = place(flat(32, 6, CASING, OUTLINE), 32, 6), bulge2Under = place(flat(32, 6, CASING_DARK, OUTLINE), 32, 6);
        box(-16, 14, -19, 16, 40, -13, null, bulge2Back, bulge2Side, bulge2Side, bulge2Top, bulge2Under, null);

        // Its frame: the drawing's dark band, 2 px out round the screen (x -24..24, y 14..46), its inner edges in shadow.
        BufferedImage bezel = bezel();
        int[] topFront = place(bezel.getSubimage(0, 0, 64, 6), 64, 6), bottomFront = place(bezel.getSubimage(0, 38, 64, 12), 64, 12);
        int[] leftFront = place(bezel.getSubimage(0, 6, 8, 32), 8, 32), rightFront = place(bezel.getSubimage(56, 6, 8, 32), 8, 32);
        int[] lipH = place(flat(64, 2, TOP, OUTLINE), 64, 2), lipSide = place(flat(2, 50, CASING, OUTLINE), 2, 50);
        int[] innerH = place(flat(48, 2, SHADOW, SHADOW), 48, 2), innerV = place(flat(2, 32, SHADOW, SHADOW), 2, 32);
        int[] lipShort = place(flat(2, 32, CASING, OUTLINE), 2, 32), lipUnder = place(flat(64, 2, CASING_DARK, OUTLINE), 64, 2);
        int[] lipTiny = place(flat(8, 2, BEZEL_DARK, BEZEL_DARK), 8, 2);
        // (Top bar: its underside the screen's top edge's shadow; bottom bar: its top the bottom edge's; the sides' inner faces.)
        box(-32, 46, 17, 32, 52, 19, topFront, null, side(lipSide, 6), side(lipSide, 6), lipH, innerH, null);
        box(-32, 2, 17, 32, 14, 19, bottomFront, null, side(lipSide, 12), side(lipSide, 12), innerH, lipUnder, null);
        box(-32, 14, 17, -24, 46, 19, leftFront, null, lipShort, innerV, lipTiny, lipTiny, null);
        box(24, 14, 17, 32, 46, 19, rightFront, null, innerV, lipShort, lipTiny, lipTiny, null);
        // Its knobs, under the screen on the right.
        int[] knob = place(knobFace(), 4, 4), knobSide = place(flat(4, 1, KNOB, KNOB), 4, 1);
        box(14, 6, 19, 18, 10, 20, knob, null, knobSide, knobSide, knobSide, knobSide, null);
        box(21, 6, 19, 25, 10, 20, knob, null, knobSide, knobSide, knobSide, knobSide, null);

        // Its antenna: the box it stands on (the drawing's: wide, light on top), its two dark rods leaning apart.
        int[] baseSide = place(shaded(14, 4, CASING, null), 14, 4), baseFront = place(shaded(26, 4, CASING, null), 26, 4);
        int[] baseTop = place(top(26, 14), 26, 14);
        box(-13, 52, -5, 13, 56, 9, baseFront, baseFront, baseSide, baseSide, baseTop, baseTop, null);
        int[] rod = place(rod(), 2, 30), rodEnd = place(flat(2, 2, OUTLINE, OUTLINE), 2, 2);
        box(-3, 56, 0, -1, 86, 2, rod, rod, rod, rod, rodEnd, rodEnd, "\"rotate\": {\"angle\": 27, \"origin\": [-2, 56, 1]}");
        box(1, 56, 0, 3, 86, 2, rod, rod, rod, rod, rodEnd, rodEnd, "\"rotate\": {\"angle\": -42, \"origin\": [2, 56, 1]}");

        // Its power cord: out of its back, low, under the tube's bulge; dropping to the ground behind it, winding back, its
        // plug lying loose behind it (towards its left, seen from the front): unplugged.
        float[] plug = cable(CABLE_WAY);

        ImageIO.write(atlas, "png", new File(a[0]));
        ImageIO.write(bars(), "png", new File(screens, "screen_bars.png"));
        ImageIO.write(glass(), "png", new File(screens, "screen_glass.png"));
        ImageIO.write(noise(), "png", new File(screens, "screen_static.png"));
        String json = "{\n  \"texture\": \"omori:textures/entity/tv_house.png\",\n  \"size\": [" + ATLAS + ", " + ATLAS + "],\n"
                + "  \"screen\": {\"from\": [-24, 14, 17], \"to\": [24, 46, 17],\n"
                + "    \"glass\": \"omori:textures/entity/tv_house/screen_glass.png\",\n"
                + "    \"pictures\": {\n"
                + "      \"bars\": {\"texture\": \"omori:textures/entity/tv_house/screen_bars.png\", \"frames\": " + SCREEN_FRAMES + ", \"ticks\": " + SCREEN_TICKS + "},\n"
                + "      \"static\": {\"texture\": \"omori:textures/entity/tv_house/screen_static.png\", \"frames\": " + STATIC_FRAMES + ", \"ticks\": 1}\n"
                + "    }},\n"
                + String.format(Locale.ROOT, "  \"cable\": {\"plug\": [%.2f, %.2f, %.2f]},\n", plug[0], plug[1], plug[2])
                + "  \"boxes\": [\n    " + String.join(",\n    ", boxes) + "\n  ]\n}\n";
        Files.writeString(Path.of(a[2]), json);
        System.out.println("boxes " + boxes.size() + ", atlas used to row " + (packY + rowH));
    }

    /**
     * The power cord's way (px, its middle): out of the back under the bulge, dropping (the first two pieces tipped down),
     * along the ground (the rest turned), its plug after the last.
     */
    static final float[][] CABLE_WAY = {{-20, 5, -7}, {-20, 4, -10}, {-20, 1, -14}, {-19, 1, -21}, {-17, 1, -27}, {-17, 1, -33},
            {-20, 1, -38}, {-26, 1, -41}, {-32, 1, -42}};

    /**
     * A cord through these points: a 2 px thick piece from each to the next (each a box along -z from its start, turned to
     * the next: tipped about x where it drops, turned about y on the ground; a pixel over each end, so its joints close);
     * at its end a sleeve and a plug lying on the ground, two prongs out of it. Returns the plug's middle (px).
     */
    static float[] cable(float[][] way) {
        int[] top = place(flat(2, 2, CABLE_LIGHT, CABLE_LIGHT), 2, 2), side = place(flat(2, 2, CABLE, CABLE), 2, 2);
        int[] under = place(flat(2, 2, SHADOW, SHADOW), 2, 2);
        float yaw = 0;
        for (int i = 0; i + 1 < way.length; i++) {
            float[] a = way[i], b = way[i + 1];
            float dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], length = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            String turn;
            if (dx == 0) {
                turn = rotate("x", (float) Math.toDegrees(Math.atan2(dy, -dz)), a);
            } else if (dy == 0) {
                yaw = (float) Math.toDegrees(Math.atan2(-dx, -dz));
                turn = rotate("y", yaw, a);
            } else {
                throw new IllegalArgumentException("A cord's piece either drops or lies on the ground: " + i);
            }
            boxF(a[0] - 1, a[1] - 1, a[2] - length - 1, a[0] + 1, a[1] + 1, a[2] + 1, side, side, side, side, top, under, turn + part("cable"));
        }
        // Its sleeve and its plug (outlined, lighter on top), turned as its last piece, lying on the ground; its prongs.
        // (Each tagged with its part: the house drawn with its cord elsewhere leaves them out, draws them where it is.)
        float[] end = way[way.length - 1];
        String turn = rotate("y", yaw, end);
        int[] sleeve = place(flat(3, 3, CABLE, CABLE), 3, 3);
        boxF(end[0] - 1.5F, 0, end[2] - 3, end[0] + 1.5F, 3, end[2], sleeve, sleeve, sleeve, sleeve, sleeve, sleeve, turn + part("sleeve"));
        int[] plugTop = place(flat(6, 7, BEZEL_LIGHT, OUTLINE), 6, 7), plugSide = place(flat(7, 4, BEZEL, OUTLINE), 7, 4);
        int[] plugEnd = place(flat(6, 4, BEZEL, OUTLINE), 6, 4), plugUnder = place(flat(6, 7, BEZEL_DARK, OUTLINE), 6, 7);
        boxF(end[0] - 3, 0, end[2] - 10, end[0] + 3, 4, end[2] - 3, plugEnd, plugEnd, plugSide, plugSide, plugTop, plugUnder, turn + part("plug"));
        int[] prong = place(flat(1, 3, PRONG, PRONG), 1, 3), prongEnd = place(flat(1, 1, PRONG_DARK, PRONG_DARK), 1, 1);
        for (float x : new float[]{-2, 1}) {
            boxF(end[0] + x, 1.5F, end[2] - 13, end[0] + x + 1, 2.5F, end[2] - 10, prongEnd, prongEnd, prong, prong, prong, prong, turn + part("prong"));
        }
        // (Its middle: 6.5 px on from the cord's end, along it.)
        double r = Math.toRadians(yaw);
        return new float[]{(float) (end[0] - 6.5 * Math.sin(r)), 2, (float) (end[2] - 6.5 * Math.cos(r))};
    }

    /** A box's part of the cord (cable, sleeve, plug, prong). */
    static String part(String name) {
        return ", \"part\": \"" + name + "\"";
    }

    /** A box's turn about one axis ("x", "y", "z") through a point (px). */
    static String rotate(String axis, float angle, float[] origin) {
        return String.format(Locale.ROOT, "\"rotate\": {\"axis\": \"%s\", \"angle\": %.2f, \"origin\": [%.2f, %.2f, %.2f]}", axis, angle,
                origin[0], origin[1], origin[2]);
    }

    /** A face sideways: its picture's first {@code h} rows (the frame's lips are as tall as their bars). */
    static int[] side(int[] uv, int h) {
        return new int[]{uv[0], uv[1], uv[2], uv[1] + h};
    }

    /** A face of one colour, outlined. */
    static BufferedImage flat(int w, int h, int colour, int outline) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean edge = x == 0 || y == 0 || x == w - 1 || y == h - 1;
                out.setRGB(x, y, edge && w > 2 && h > 2 ? outline : colour);
            }
        }
        return out;
    }

    /** A face lit from above: lighter up top, darker down, outlined; then {@code more} drawn on it. */
    static BufferedImage shaded(int w, int h, int colour, Consumer<BufferedImage> more) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            float light = 1.12F - 0.24F * y / Math.max(1, h - 1);
            for (int x = 0; x < w; x++) {
                boolean edge = x == 0 || y == 0 || x == w - 1 || y == h - 1;
                out.setRGB(x, y, edge ? OUTLINE : times(colour, light));
            }
        }
        // Its top edge catching the light.
        for (int x = 1; x < w - 1 && h > 2; x++) {
            out.setRGB(x, 1, times(CASING_LIGHT, 1));
        }
        if (more != null) {
            more.accept(out);
        }
        return out;
    }

    /** A top as drawn: light purple, its front edge lighter, outlined. */
    static BufferedImage top(int w, int d) {
        BufferedImage out = flat(w, d, TOP, OUTLINE);
        for (int x = 1; x < w - 1; x++) {
            out.setRGB(x, d - 2, TOP_EDGE);
            if (d > 4) {
                out.setRGB(x, d - 3, TOP_EDGE);
            }
        }
        return out;
    }

    /** A side's vents: {@code n} slots near its back, high up. */
    static void vents(BufferedImage img, int n, int from, int every) {
        for (int i = 0; i < n; i++) {
            int x = from + i * every;
            for (int y = 6; y < 18 && x < img.getWidth() - 1; y++) {
                img.setRGB(x, y, GRILLE);
            }
        }
    }

    /** The back's vents: rows of slots. */
    static void backVents(BufferedImage img) {
        int w = img.getWidth(), h = img.getHeight();
        for (int row = 0; row < 3; row++) {
            int y = 6 + row * 4;
            for (int x = w / 4; x < w * 3 / 4; x += 3) {
                if (y < h - 2) {
                    img.setRGB(x, y, GRILLE);
                    img.setRGB(x, y + 1, GRILLE);
                }
            }
        }
    }

    /**
     * The frame's front (64 x 50, its hole the screen: x 8..56, y 6..38): dark purple, outlined, its inner edges bevelled
     * (light under and right of the screen, dark over and left of it); under the screen a speaker grille on the left, a
     * light, the knobs' place.
     */
    static BufferedImage bezel() {
        BufferedImage out = flat(64, 50, BEZEL, OUTLINE);
        for (int x = 7; x < 57; x++) {
            out.setRGB(x, 5, BEZEL_DARK);
            out.setRGB(x, 38, BEZEL_LIGHT);
        }
        for (int y = 5; y < 39; y++) {
            out.setRGB(7, y, BEZEL_DARK);
            out.setRGB(56, y, BEZEL_LIGHT);
        }
        // (Its outer edge's highlight, up top.)
        for (int x = 1; x < 63; x++) {
            out.setRGB(x, 1, BEZEL_LIGHT);
        }
        // The speaker grille: dark lines.
        for (int y = 41; y < 48; y += 2) {
            for (int x = 6; x < 34; x++) {
                out.setRGB(x, y, GRILLE);
            }
        }
        // Its light: red, a little lit.
        out.setRGB(40, 44, LED);
        out.setRGB(41, 44, LED);
        out.setRGB(40, 43, LED_LIGHT);
        return out;
    }

    static BufferedImage knobFace() {
        BufferedImage out = flat(4, 4, KNOB, OUTLINE);
        out.setRGB(1, 1, KNOB_LIGHT);
        out.setRGB(2, 1, KNOB_LIGHT);
        out.setRGB(1, 2, KNOB_LIGHT);
        return out;
    }

    static BufferedImage rod() {
        BufferedImage out = new BufferedImage(2, 30, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 30; y++) {
            out.setRGB(0, y, OUTLINE);
            out.setRGB(1, y, BEZEL_LIGHT);
        }
        return out;
    }

    /**
     * Its colour bars, SCREEN_FRAMES of them one under the other: the drawing's seven bars over a strip of their
     * reverse and its static (the drawing's dark grey, specks of its colours), each frame its static anew, a brighter band
     * rolling down, now and then a line torn aside.
     */
    static BufferedImage bars() {
        BufferedImage out = new BufferedImage(SCREEN_W, SCREEN_H * SCREEN_FRAMES, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(1576);
        int[] widths = {7, 7, 7, 7, 7, 7, 6};
        int[] reverse = {0xFF444AFF, 0xFF141414, 0xFFFF45ED, 0xFF141414, 0xFF00F5F4, 0xFF141414, 0xFFECECEC};
        for (int f = 0; f < SCREEN_FRAMES; f++) {
            int roll = f * SCREEN_H / SCREEN_FRAMES;
            int torn = random.nextInt(3) == 0 ? random.nextInt(SCREEN_H) : -1, tear = 2 + random.nextInt(4);
            for (int y = 0; y < SCREEN_H; y++) {
                for (int x = 0; x < SCREEN_W; x++) {
                    int sx = y == torn || y == torn + 1 ? Math.floorMod(x - tear, SCREEN_W) : x;
                    int c;
                    if (y < 22) {
                        c = BARS[barOf(widths, sx)];
                    } else if (y < 25) {
                        c = reverse[barOf(widths, sx)];
                    } else {
                        c = random.nextInt(5) == 0 ? SPECKS[random.nextInt(SPECKS.length)] : times(STATIC, 0.7F + random.nextFloat() * 0.6F);
                    }
                    // (The rolling band, a little brighter; and the bars' own noise, now and then.)
                    if (Math.floorMod(y - roll, SCREEN_H) < 3) c = times(c, 1.18F);
                    if (y < 22 && random.nextInt(40) == 0) c = times(c, 0.8F);
                    out.setRGB(x, f * SCREEN_H + y, c);
                }
            }
        }
        return out;
    }

    /** Static, STATIC_FRAMES of it one under the other: greys flickering, specks of the bars' colours, bright lines across. */
    static BufferedImage noise() {
        BufferedImage out = new BufferedImage(SCREEN_W, SCREEN_H * STATIC_FRAMES, BufferedImage.TYPE_INT_ARGB);
        Random random = new Random(1577);
        for (int f = 0; f < STATIC_FRAMES; f++) {
            int line = random.nextInt(SCREEN_H);
            for (int y = 0; y < SCREEN_H; y++) {
                float row = 0.75F + random.nextFloat() * 0.5F;
                for (int x = 0; x < SCREEN_W; x++) {
                    int grey = Math.round(Math.min(255, random.nextFloat() * 220 * row));
                    int c = 0xFF000000 | grey << 16 | grey << 8 | grey;
                    if (random.nextInt(14) == 0) c = SPECKS[random.nextInt(SPECKS.length)];
                    if (y == line || y == line + 1) c = times(0xFFECECEC, 0.8F + random.nextFloat() * 0.2F);
                    out.setRGB(x, f * SCREEN_H + y, c);
                }
            }
        }
        return out;
    }

    static int barOf(int[] widths, int x) {
        int at = 0;
        for (int i = 0; i < widths.length; i++) {
            at += widths[i];
            if (x < at) return i;
        }
        return widths.length - 1;
    }

    /** The glass over the screen: scanlines, its corners rounded (dark), its edges a little dark, a glare. */
    static BufferedImage glass() {
        BufferedImage out = new BufferedImage(SCREEN_W, SCREEN_H, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < SCREEN_H; y++) {
            for (int x = 0; x < SCREEN_W; x++) {
                int alpha = y % 2 == 1 ? 40 : 0, colour = 0x000000;
                int edge = Math.min(Math.min(x, SCREEN_W - 1 - x), Math.min(y, SCREEN_H - 1 - y));
                if (edge == 0) alpha = Math.max(alpha, 70);
                int cx = Math.min(x, SCREEN_W - 1 - x), cy = Math.min(y, SCREEN_H - 1 - y);
                if (cx + cy <= 1) alpha = 230;
                else if (cx + cy == 2) alpha = 130;
                // A glare: a soft band across from the top left.
                int d = x + 2 * y;
                if (d > 10 && d < 18 && alpha < 60) {
                    colour = 0xFFFFFF;
                    alpha = 34;
                }
                out.setRGB(x, y, alpha << 24 | colour);
            }
        }
        return out;
    }

    static int times(int argb, float k) {
        int r = Math.min(255, Math.round((argb >> 16 & 255) * k)), g = Math.min(255, Math.round((argb >> 8 & 255) * k)),
                b = Math.min(255, Math.round((argb & 255) * k));
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** A face put in the atlas; its pixels there (u0, v0, u1, v1). */
    static int[] place(BufferedImage face, int w, int h) {
        if (packX + w > ATLAS) {
            packX = 0;
            packY += rowH;
            rowH = 0;
        }
        if (packY + h > ATLAS) {
            throw new IllegalStateException("The atlas is full");
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                atlas.setRGB(packX + x, packY + y, face.getRGB(x, y));
            }
        }
        int[] uv = {packX, packY, packX + w, packY + h};
        packX += w;
        rowH = Math.max(rowH, h);
        return uv;
    }

    /** A box, its faces' pixels in the atlas (front: +z; back: -z; left: -x; right: +x; null: not drawn). */
    static void box(int x0, int y0, int z0, int x1, int y1, int z1, int[] front, int[] back, int[] left, int[] right, int[] up, int[] down,
                    String extra) {
        List<String> faces = new ArrayList<>();
        String[] names = {"south", "north", "west", "east", "up", "down"};
        int[][] all = {front, back, left, right, up, down};
        for (int i = 0; i < 6; i++) {
            if (all[i] != null) faces.add("\"" + names[i] + "\": " + uv(all[i]));
        }
        boxes.add(String.format(Locale.ROOT, "{\"from\": [%d, %d, %d], \"to\": [%d, %d, %d], \"faces\": {%s}%s}",
                x0, y0, z0, x1, y1, z1, String.join(", ", faces), extra == null ? "" : ", " + extra));
    }

    /** A box as {@link #box}, its corners anywhere (not only on whole pixels). */
    static void boxF(float x0, float y0, float z0, float x1, float y1, float z1, int[] front, int[] back, int[] left, int[] right, int[] up,
                     int[] down, String extra) {
        List<String> faces = new ArrayList<>();
        String[] names = {"south", "north", "west", "east", "up", "down"};
        int[][] all = {front, back, left, right, up, down};
        for (int i = 0; i < 6; i++) {
            if (all[i] != null) faces.add("\"" + names[i] + "\": " + uv(all[i]));
        }
        boxes.add(String.format(Locale.ROOT, "{\"from\": [%.2f, %.2f, %.2f], \"to\": [%.2f, %.2f, %.2f], \"faces\": {%s}%s}",
                x0, y0, z0, x1, y1, z1, String.join(", ", faces), extra == null ? "" : ", " + extra));
    }

    static String uv(int[] uv) {
        return "[" + uv[0] + ", " + uv[1] + ", " + uv[2] + ", " + uv[3] + "]";
    }
}
