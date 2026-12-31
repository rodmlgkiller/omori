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
 * <p>The hall is walked too (the user, 2026-12-31: "una vez terminada la pelea el jugador podra bajar del escenario hacia
 * la zona del publico y caminar hasta el final"): three steps of the stage's own boards down from the middle of its front,
 * the floor between the chairs, their carpet to its far end; the chairs in the way as they are built. Who may go down, and
 * what comes at the far end, is the mod's (stairs/HandStairs).
 *
 * java -cp "cls;gson.jar" Recital (omoriFiles of 381) (omoriFiles of 98) (outDir) [src/main/resources/assets/omori]
 */
public class Recital {

    static final int ID = 381;
    /** OMORI's map, all of it the mod's: the stage, and the hall to its last row of chairs. */
    static final int WIDE = 29, TALL = 80;
    static final double PX = Mesh.PX;
    /**
     * The stage's walked tiles: columns 9..19 (OMORI's collision), rows 1..12: OMORI's own from 9, and as deep again twice
     * over behind them (the user, 2026-12-27: "haz que el escenario se alarge hacia atras considerablemente"). Nothing on it:
     * OMORI's music stand and the light over it taken away (the user's too).
     */
    static final int X0 = 9, X1 = 19, OMORI_Y0 = 9, Y0 = 1, Y1 = 12;
    /** The boards' height over the hall (blocks). */
    static final double STAGE = 2;
    /** Its curtain's plane: the stage's front edge (blocks south). */
    static final double FRONT = 2 * (Y1 + 1);
    /** The hall's walked tiles: from the stage's front to OMORI's last row, a tile past the chairs each side. */
    static final int HALL_X0 = 5, HALL_X1 = 23, HALL_Y0 = Y1 + 1;
    /** The steps down from the stage: as wide as the carpet (columns 13..15), three of half a block, a block deep each. */
    static final int STEPS_X0 = 13, STEPS_X1 = 15, STEPS = 3;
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
        steps();
        curtain();
        carpet();
        chairs();
    }

    /**
     * OMORI's boards (BS_Stage 32), columns 8..20 and rows 9..12, under its dark (GROUND - III); behind them, its first
     * row of them again and again to the back (a tile's three boards: the lines go on unbroken).
     */
    void boards() {
        Img boards = m.layer("GROUND - I", "GROUND - III");
        mesh.floorHere(boards.sub(8 * 32, OMORI_Y0 * 32, 13 * 32, (Y1 - OMORI_Y0 + 1) * 32), STAGE);
        Img row = boards.sub(8 * 32, OMORI_Y0 * 32, 13 * 32, 32).loose();
        for (int y = Y0; y < OMORI_Y0; y++) {
            mesh.floor(row, 16, 2 * y, STAGE);
        }
    }

    /** The stage's front and sides, down to the hall: its boards' edge in the dark. */
    void front() {
        Img face = m.layer("GROUND - I").sub(8 * 32, OMORI_Y0 * 32, 13 * 32, (int) Math.round(STAGE * 16)).loose().dark(0.45F).onto(0);
        mesh.south(face, 16, FRONT, STAGE);
        // (The sides, all the stage's depth: OMORI's edge as far as it goes, then again.)
        for (double z = 2 * Y0; z < FRONT; z += 8) {
            Img side = face.sub(0, 0, (int) Math.round(Math.min(8, FRONT - z) * 16), face.h);
            mesh.west(side, 16, z, STAGE);
            mesh.east(side, 42, z + side.w * PX, STAGE);
        }
    }

    /** The steps down into the hall, before the middle of the stage: of its boards, their fronts and sides its edge's. */
    void steps() {
        Img boards = m.layer("GROUND - I", "GROUND - III"), edge = m.layer("GROUND - I");
        Img tread = boards.sub(STEPS_X0 * 32, Y1 * 32, (STEPS_X1 - STEPS_X0 + 1) * 32, 16).loose();
        double x0 = 2 * STEPS_X0, x1 = 2 * STEPS_X1 + 2;
        for (int i = 0; i < STEPS; i++) {
            double top = STAGE - 0.5 * (i + 1), z = FRONT + i;
            int tall = (int) Math.round(top * 16);
            Img face = edge.sub(STEPS_X0 * 32, OMORI_Y0 * 32, (STEPS_X1 - STEPS_X0 + 1) * 32, tall).loose().dark(0.45F).onto(0);
            mesh.floor(tread, x0, z, top);
            mesh.south(face, x0, z + 1, top);
            Img side = face.sub(0, 0, 16, tall);
            mesh.west(side, x0, z, top);
            mesh.east(side, x1, z + 1, top);
            mesh.solid(x0, 0, z, x1, top, z + 1);
        }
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
     * north to the stage: its back on its south side. In the way as it is built: its seat jumped onto, its back over it.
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
        mesh.wall(x0, 0, z0, x1, seatY, z1);
        mesh.wall(x0, seatY, z1 - post, x1, seatY + 16 * p, z1);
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

    /**
     * The mod's map: the stage walked, its height a tile; the hall before it, on its floor. (The stage's front is not one of
     * the map's shut sides: it is shut or open to each, the mod's own, stairs/HallGateBlock.)
     */
    void data(Path assets) throws IOException {
        Path file = assets.resolve("headspace/" + ID + ".json");
        if (!Files.exists(file)) {
            // (No ways out of it; OMORI's own music here, the drone of xx_ambient_loop.)
            Files.writeString(file, "{\"transfers\":[],\"bgm\":\"xx_ambient_loop\"}\n", StandardCharsets.UTF_8);
        }
        Data d = new Data(ID, WIDE, TALL);
        for (int y = Y0; y <= Y1; y++) {
            for (int x = X0; x <= X1; x++) {
                d.level[x][y] = 1;
                d.cell[x][y] = '.';
            }
        }
        for (int y = HALL_Y0; y < TALL; y++) {
            for (int x = HALL_X0; x <= HALL_X1; x++) {
                d.cell[x][y] = '.';
            }
        }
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
                {"the steps, from the hall", 24.0, 1.62, 34.0, -150.0, 5.0, 70.0},
                {"the steps, from the stage", 29.0, STAGE + 1.62, 23.0, 0.0, 35.0, 70.0},
                {"the hall's far end", 29.0, 1.62, 128.0, 0.0, 5.0, 70.0},
                {"the hall from its far end", 29.0, 1.62, 158.0, 180.0, 0.0, 70.0},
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
            Tops.draw(r.mesh, out.resolve("recital_tops.png"));
        }
    }
}
