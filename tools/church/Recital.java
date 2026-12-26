import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * The RECITAL STAGE (OMORI's map 381, where OMORI plays at the end of the game) as a model: its boards a tile (2 blocks)
 * over the hall, its curtain standing at the stage's front edge (OMORI's drawing of it whole, as thick as the mod's
 * standing things), the light coming down in the middle, the music stand under it, the carpet down the hall, and the
 * chairs, one a tile as OMORI's, each of the design of the chair in BASIL's house (the user, 2026-12-27: "las sillas
 * puedes hacerlas con el diseño que ya hiciste en casa de basil haciendolo mas oscuro"), in black and white, in the
 * greys OMORI draws its own chairs here ("las sillas del escenario deben estar en blanco y negro"), darkened as much as
 * OMORI's dark lies over its row.
 *
 * java -cp "cls;gson.jar" Recital (omoriFiles of 381) (omoriFiles of 98) (outDir) [src/main/resources/assets/omori]
 */
public class Recital {

    static final int ID = 381;
    /** OMORI's map is 29 x 80; the mod's holds the stage and the hall's first rows (the rest of the chairs are only drawn). */
    static final int WIDE = 29, TALL = 80, ROWS = 32;
    static final double PX = Mesh.PX;
    /** The stage's walked tiles (OMORI's collision): columns 9..19, rows 9..12; the music stand's, shut. */
    static final int X0 = 9, X1 = 19, Y0 = 9, Y1 = 12, STAND_X = 14, STAND_Y = 10;
    /** The boards' height over the hall (blocks). */
    static final double STAGE = 2;
    /** Its curtain's plane: the stage's front edge (blocks south). */
    static final double FRONT = 2 * (Y1 + 1);
    /** The chair's tile in OMORI's BS_Stage, and how bright OMORI's dark leaves the chairs at the back (of their own drawing). */
    static final int CHAIR = 134;
    static final double BACK_LIT = 0.478;
    /** OMORI's own chairs' greys: from their black line to the light edge of their backs (BS_Stage 134). */
    static final int GREY_LOW = 0x1C, GREY_HIGH = 0x8A;
    /** How much of its greys a chair keeps at the darkest row of OMORI's. */
    static final double CHAIR_DARK = 0.4;

    final Tmap m;
    /** BASIL's house's GROUND - II, where his chair is drawn. */
    final Img basil;
    final Mesh mesh = new Mesh(WIDE, TALL);
    /** All of OMORI's picture of the map (its darkness too). */
    final Img all;
    int chairs;

    Recital(Tmap m, Tmap house) {
        this.m = m;
        basil = house.layer("GROUND - II");
        List<String> layers = new ArrayList<>(m.layers.keySet());
        layers.removeIf(n -> n.startsWith("COLLISION") || n.toLowerCase().contains("region"));
        all = m.layer(layers.toArray(new String[0]));
    }

    void build() {
        boards();
        front();
        curtain();
        light();
        stand(29, 21.5);
        carpet();
        chairs();
    }

    /** OMORI's boards (BS_Stage 32), columns 8..20 and rows 9..12, under its dark (GROUND - III). */
    void boards() {
        Img boards = m.layer("GROUND - I", "GROUND - III");
        mesh.floorHere(boards.sub(8 * 32, Y0 * 32, 13 * 32, (Y1 - Y0 + 1) * 32), STAGE);
    }

    /** The stage's front and sides, down to the hall: its boards' edge in the dark. */
    void front() {
        Img face = m.layer("GROUND - I").sub(8 * 32, Y0 * 32, 13 * 32, (int) Math.round(STAGE * 16)).loose().dark(0.45F).onto(0);
        mesh.south(face, 16, FRONT, STAGE);
        Img side = face.sub(0, 0, (int) Math.round((FRONT - 2 * Y0) * 16), face.h);
        mesh.west(side, 16, 2 * Y0, STAGE);
        mesh.east(side, 42, FRONT, STAGE);
    }

    /** OMORI's curtain (ABOVE ALL - II), whole, standing on the stage's front edge: its drapes down to the boards. */
    void curtain() {
        Img drawn = m.layer("ABOVE ALL - II").sub(8 * 32, 0, 13 * 32, (Y1 + 2) * 32);
        int[] b = drawn.bounds();
        Img curtain = drawn.sub(b[0], b[1], b[2], b[3]).loose();
        mesh.shade = 1;
        mesh.sprite(curtain, 16 + (b[0] + b[2] / 2.0) * PX, STAGE, FRONT, 4 * PX, false);
        System.out.println("curtain " + b[2] + " x " + b[3] + " px");
    }

    /**
     * The light coming down in the middle (GROUND - IV, column 14 rows 5..10): its column, four see-through sides of
     * OMORI's drawing round the tile's middle, and its round end laid on the boards.
     */
    void light() {
        Img beam = m.layer("GROUND - IV").sub(STAND_X * 32, 5 * 32, 32, 6 * 32).loose();
        double x0 = 2 * STAND_X, x1 = x0 + 2, z0 = 2 * STAND_Y + 0.5, z1 = z0 + 2, top = STAGE + beam.h * PX;
        Img side = thin(beam, 0.3F);
        mesh.glow = true;
        mesh.south(side, x0, z1, top);
        mesh.north(side, x1, z0, top);
        mesh.west(side, x0, z0, top);
        mesh.east(side, x1, z1, top);
        mesh.floor(beam.sub(0, beam.h - 32, 32, 32), x0, z0, STAGE + 0.02);
        mesh.glow = false;
    }

    /** A picture with its see-through made more so. */
    static Img thin(Img img, float f) {
        Img o = img.copy();
        for (int k = 0; k < o.p.length; k++) {
            o.p[k] = o.p[k] & 0xFFFFFF | Math.round((o.p[k] >>> 24) * f) << 24;
        }
        return o;
    }

    /**
     * The music stand (GROUND - V's legs, ABOVE ALL - I's desk), its own colours: a cross of feet, a pole, and the desk
     * with OMORI's drawing of it on both faces.
     */
    void stand(double cx, double cz) {
        Img desk = m.layer("ABOVE ALL - I").sub(STAND_X * 32 + 8, STAND_Y * 32 + 18, 16, 14).loose();
        Img legs = m.layer("GROUND - V").sub(STAND_X * 32 + 11, (STAND_Y + 1) * 32, 10, 16).loose();
        int black = 0xFF000000 | BasilHouse.darkest(desk), grey = 0xFF000000 | legs.get(5, 10);
        Img dark = Img.flat(16, 16, black), light = Img.flat(16, 16, grey);
        double p = PX;
        mesh.shade = 1;
        mesh.box(cx - 5 * p, STAGE, cz - p, cx + 5 * p, STAGE + 2 * p, cz + p, light, dark, dark, dark, dark);
        mesh.box(cx - p, STAGE, cz - 5 * p, cx + p, STAGE + 2 * p, cz + 5 * p, light, dark, dark, dark, dark);
        mesh.box(cx - p, STAGE + 2 * p, cz - p, cx + p, STAGE + 16 * p, cz + p, null, light, light, dark, dark);
        mesh.box(cx - 8 * p, STAGE + 16 * p, cz - p, cx + 8 * p, STAGE + 30 * p, cz + p, dark, desk, desk, dark, dark);
        mesh.solid(cx - 0.5, STAGE, cz - 0.5, cx + 0.5, STAGE + 2, cz + 0.5);
    }

    /** The carpet down the hall (columns 13..15 from row 17), as OMORI's picture has it, dark and all. */
    void carpet() {
        mesh.shade = 1;
        mesh.floorHere(all.sub(13 * 32, 17 * 32, 3 * 32, (TALL - 17) * 32), 0.01);
    }

    /** A chair where OMORI draws one, facing the stage, as dark as OMORI leaves it there. */
    void chairs() {
        Img raw = m.layer("GROUND - II");
        for (int ty = 0; ty < TALL; ty++) {
            for (int tx = 0; tx < WIDE; tx++) {
                if (m.local("GROUND - II", tx, ty) != CHAIR) {
                    continue;
                }
                double lit = 0, drawn = 0;
                for (int y = ty * 32; y < ty * 32 + 32; y++) {
                    for (int x = tx * 32; x < tx * 32 + 32; x++) {
                        int c = raw.get(x, y), d = all.get(x, y);
                        if ((c >>> 24) < 128) {
                            continue;
                        }
                        drawn += (c >> 16 & 255) + (c >> 8 & 255) + (c & 255);
                        lit += (d >> 16 & 255) + (d >> 8 & 255) + (d & 255);
                    }
                }
                double seen = drawn == 0 ? 0 : Math.min(1, lit / drawn / BACK_LIT);
                chair(2 * tx + 1, 2 * ty + 1, (float) (CHAIR_DARK + (1 - CHAIR_DARK) * seen));
                chairs++;
            }
        }
        System.out.println(chairs + " chairs");
    }

    /**
     * BASIL's chair's design (BasilHouse.chair: a square seat on four square legs, its back a board along one side, every
     * face the seat's picture rimmed in its dark line), in black and white, as big as the chairs OMORI draws here (15 px
     * wide), facing
     * north to the stage: its back on its south side.
     */
    void chair(double cx, double cz, float shade) {
        Img whole = basil.sub(456, 300, 13, 18);
        Img seat = grey(basil.sub(456, 300, 13, 11), whole), edge = grey(basil.sub(456, 311, 13, 2), whole), leg = grey(basil.sub(456, 313, 4, 5), whole);
        int line = BasilHouse.darkest(grey(whole, whole));
        double p = PX, half = 7.5 * p, seatY = 10 * p, thick = 3 * p, post = 5 * p;
        double x0 = cx - half, x1 = cx + half, z0 = cz - half, z1 = cz + half;
        mesh.shade = shade;
        Img front = Mesh.fit(edge, 15, 3), side = column(edge, 6, 15, 3);
        mesh.box(x0, seatY - thick, z0, x1, seatY, z1, Mesh.fit(seat, 15, 15), front, front, side, side);
        Img legFace = Mesh.fit(leg, 5, 7);
        for (double x : new double[]{x0, x1 - post}) {
            for (double z : new double[]{z0, z1 - post}) {
                mesh.box(x, 0, z, x + post, seatY - thick, z + post, null, legFace, legFace, legFace, legFace);
            }
        }
        Img board = BasilHouse.rim(Mesh.fit(seat, 15, 16), line), rim = BasilHouse.rim(Mesh.fit(seat, 5, 16), line);
        mesh.box(x0, seatY, z1 - post, x1, seatY + 16 * p, z1, BasilHouse.rim(Mesh.fit(seat, 15, 5), line), board, board, rim, rim);
        mesh.shade = 1;
    }

    /** A picture in black and white, its lights stretched from the darkest to the lightest of {@code of} over OMORI's greys. */
    static Img grey(Img img, Img of) {
        int low = 255, high = 0;
        for (int c : of.p) {
            if ((c >>> 24) >= 128) {
                low = Math.min(low, lightness(c));
                high = Math.max(high, lightness(c));
            }
        }
        Img o = img.loose();
        for (int k = 0; k < o.p.length; k++) {
            int v = GREY_LOW + (lightness(o.p[k]) - low) * (GREY_HIGH - GREY_LOW) / Math.max(1, high - low);
            v = Math.max(0, Math.min(255, v));
            o.p[k] = o.p[k] & 0xFF000000 | v << 16 | v << 8 | v;
        }
        return o;
    }

    static int lightness(int c) {
        return (299 * (c >> 16 & 255) + 587 * (c >> 8 & 255) + 114 * (c & 255)) / 1000;
    }

    /** A column of a picture repeated into w x h. */
    static Img column(Img from, int x, int w, int h) {
        return from.sub(x, 0, 1, from.h).loose().tile(w, h);
    }

    // ---------------------------------------------------------------- for the mod

    /** The mod's map: the stage walked (the music stand's tile not), its height a tile; nothing else. */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/" + ID + ".json");
        if (!Files.exists(file)) {
            // (No ways out of it; OMORI's own music here, the drone of xx_ambient_loop.)
            Files.writeString(file, "{\"transfers\":[],\"bgm\":\"xx_ambient_loop\"}\n", StandardCharsets.UTF_8);
        }
        Data d = new Data(ID, WIDE, ROWS);
        for (int y = Y0; y <= Y1; y++) {
            for (int x = X0; x <= X1; x++) {
                d.level[x][y] = 1;
                d.cell[x][y] = x == STAND_X && y == STAND_Y ? 'o' : '.';
            }
        }
        d.sides(m);
        System.out.print(d.grid());
        d.write(assets, 16);
        mesh.write(assets, ID, 2048);
        d.notes.forEach(n -> System.out.println("NOTE " + n));
    }

    // ---------------------------------------------------------------- looking at it

    void views(Path out) throws IOException {
        List<String> names = new ArrayList<>();
        List<BufferedImage> shots = new ArrayList<>();
        // {name, x, y, z, yaw, pitch, fov}
        Object[][] eyes = {
                {"OMORI's spot, at STRANGER's", 23.0, STAGE + 1.62, 23.0, -90.0, 0.0, 70.0},
                {"STRANGER's spot, at OMORI's", 35.0, STAGE + 1.62, 23.0, 90.0, 0.0, 70.0},
                {"from the stage, the hall", 29.0, STAGE + 1.62, 20.0, 0.0, 12.0, 70.0},
                {"from the stage, up", 29.0, STAGE + 1.62, 24.0, -135.0, -30.0, 70.0},
                {"the stage from the carpet", 29.0, 1.62, 50.0, 180.0, -8.0, 70.0},
                {"the stage from far back", 29.0, 6.0, 90.0, 180.0, 0.0, 40.0},
                {"from above, west", 4.0, 30.0, 44.0, -140.0, 40.0, 60.0},
                {"the chairs, close", 20.0, 3.0, 48.0, -35.0, 25.0, 70.0},
        };
        for (Object[] e : eyes) {
            names.add((String) e[0]);
            shots.add(View.look(mesh, new double[]{(double) e[1], (double) e[2], (double) e[3]}, (double) e[4], (double) e[5], (double) e[6], 640, 400));
        }
        View.sheet(out, 2, names, shots);
    }

    public static void main(String[] args) throws IOException {
        Path dl = Path.of(args[0]), house = Path.of(args[1]), out = Path.of(args[2]);
        Recital r = new Recital(Tmap.load(dl, "381"), Tmap.load(house, "98"));
        r.build();
        System.out.println(r.mesh.quads.size() + " quads, " + r.mesh.atlas.imgs.size() + " pictures");
        if (args.length > 3) {
            r.data(Path.of(args[3]));
        } else {
            r.views(out.resolve("recital_views.png"));
        }
    }
}
