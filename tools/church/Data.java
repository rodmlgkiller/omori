import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * A map as the mod's tile engine reads it (assets/omori/headspace/&lt;id&gt;.json): where OMORI walks ('.'), what stands
 * in its way ('o') and where there is nothing (' '); each tile's height (tiles of two blocks) and whether it is steps
 * ('r': four half steps going up north, the highest level with the tile's height); the sides nobody crosses; the things
 * the mod draws itself (they turn to whoever looks, or move); the ways to other maps (kept as the mod has them: OMORI's
 * events). The look of the map is not here: it is the built model (Mesh.write).
 */
final class Data {
    final int id, w, h;
    final char[][] cell;
    final int[][] level;
    final char[][] kind;
    /** {x, y, sides}: 1 north, 2 east, 4 south, 8 west. */
    final List<int[]> edges = new ArrayList<>();
    /** {u, v, w, h, left, top, plane z, trunk, style, ms a drawing, then u, v of its other drawings}. */
    final List<int[]> things = new ArrayList<>();
    /** {x, y, sixteenths of a block}: ground built higher than its tile's height (a stoop). */
    final List<int[]> raised = new ArrayList<>();
    /** {x0, y0, x1, y1, z, base}: tiles that are not ground but a wall's face (see the mod's HsMap.onWall), or null. */
    int[] onWall;
    /** {x, y, px east, px down the screen}: where OMORI's own event of that tile draws itself, off its tile. */
    final List<int[]> shifts = new ArrayList<>();
    /** {x, y}: tiles of what OMORI's own events only bring later in its story. */
    final List<int[]> later = new ArrayList<>();
    /** {x, y, blocks}: how tall the doors drawn at a way's first tile are, over what OMORI stands on before them: used that high. */
    final List<int[]> doors = new ArrayList<>();
    /** {x, y}: tiles where a picnic stands that is rested at (used: HEART and JUICE whole again). */
    final List<int[]> rests = new ArrayList<>();
    final Atlas atlas = new Atlas();
    final List<String> notes = new ArrayList<>();

    Data(int id, int w, int h) {
        this.id = id;
        this.w = w;
        this.h = h;
        cell = new char[w][h];
        level = new int[w][h];
        kind = new char[w][h];
        for (int x = 0; x < w; x++) {
            java.util.Arrays.fill(cell[x], ' ');
            java.util.Arrays.fill(kind[x], '.');
        }
    }

    boolean walk(int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && cell[x][y] == '.';
    }

    /** Whether OMORI's own collision lets it leave a tile that way (0 north, 1 east, 2 south, 3 west). */
    static boolean leaves(int coll, int way) {
        // (Tile_Collisions_32x32: 0 shut; 1 up, 2 down, 3 left, 4 right, 5 up left, 6 up right, 7 right down, 8 left down,
        // 9 left up down, 10 left right up, 11 up right down, 12 left right down, 13 up down, 14 left right; none: open.)
        String ways = switch (coll) {
            case 0 -> "";
            case 1 -> "0";
            case 2 -> "2";
            case 3 -> "3";
            case 4 -> "1";
            case 5 -> "03";
            case 6 -> "01";
            case 7 -> "12";
            case 8 -> "32";
            case 9 -> "302";
            case 10 -> "310";
            case 11 -> "012";
            case 12 -> "312";
            case 13 -> "02";
            case 14 -> "31";
            default -> "0123";
        };
        return ways.indexOf((char) ('0' + way)) >= 0;
    }

    /**
     * The sides nobody crosses between two tiles walked on: where the ground is not level across them (a drop, steps
     * from their side; what is higher by two blocks or more is a wall by itself, but a side there harms nothing), and
     * where OMORI's own collision shuts a side between two tiles it walks on.
     */
    void sides(Tmap m) {
        int[][] step = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        int[] bit = {1, 2, 4, 8};
        int[][] mask = new int[w][h];
        int drops = 0, arrows = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (!walk(x, y)) {
                    continue;
                }
                for (int d = 0; d < 4; d++) {
                    int nx = x + step[d][0], ny = y + step[d][1];
                    if (!walk(nx, ny)) {
                        continue;
                    }
                    boolean open;
                    boolean ra = kind[x][y] == 'r', rb = kind[nx][ny] == 'r';
                    if (d == 1 || d == 3) {
                        open = level[x][y] == level[nx][ny] && ra == rb;
                    } else {
                        // (North of the two, south of the two.)
                        int tx = x, ty = d == 0 ? ny : y, sy = d == 0 ? y : ny;
                        boolean rn = kind[tx][ty] == 'r', rs = kind[tx][sy] == 'r';
                        int ln = level[tx][ty], ls = level[tx][sy];
                        open = rs ? (rn ? ln == ls + 1 : ln == ls) : (rn ? ln - 1 == ls : ln == ls);
                    }
                    if (!open) {
                        mask[x][y] |= bit[d];
                        drops++;
                    } else if (m.coll(x, y) != 0 && m.coll(nx, ny) != 0 && !leaves(m.coll(x, y), d)) {
                        mask[x][y] |= bit[d];
                        arrows++;
                    }
                }
            }
        }
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (mask[x][y] != 0) {
                    edges.add(new int[]{x, y, mask[x][y]});
                }
            }
        }
        System.out.println(id + ": " + edges.size() + " tiles with sides shut (" + drops + " sides where the ground is not level, " + arrows + " of OMORI's own)");
    }

    /**
     * What OMORI's own events (data/Map&lt;id&gt;.json) say of how they are drawn, which the mod's own list of them
     * (blackspace/*.json, tools/headspace/Bs.java) does not keep: where, off its tile (a note's
     * {@code <Sprite Offset: x, y>}, {@code <Sprite Offset X: n>}, {@code <Sprite Offset Y: n>}: pixels east and down
     * the screen); and which are not there when OMORI first comes, and are nothing to it then: their first page waits
     * for a variable of the story's and shows no text (the RED HANDS that come to be steps, BASIL inside SOMETHING).
     * What a scene of the first visit itself brings (a self switch) and what is used (the FLOWER CROWN) stay.
     */
    void events(Path omori) throws IOException {
        Path file = omori.resolve("data/Map" + String.format("%03d", id) + ".json");
        JsonObject map = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        java.util.regex.Pattern both = java.util.regex.Pattern.compile("<Sprite Offset:\\s*([+-]?\\d+)\\s*,\\s*([+-]?\\d+)\\s*>");
        java.util.regex.Pattern one = java.util.regex.Pattern.compile("<Sprite Offset ([XY]):\\s*([+-]?\\d+)\\s*>");
        for (JsonElement e : map.getAsJsonArray("events")) {
            if (e.isJsonNull()) {
                continue;
            }
            JsonObject ev = e.getAsJsonObject();
            int x = ev.get("x").getAsInt(), y = ev.get("y").getAsInt(), dx = 0, dy = 0;
            String note = ev.get("note").getAsString();
            java.util.regex.Matcher m = both.matcher(note);
            if (m.find()) {
                dx = Integer.parseInt(m.group(1).replace("+", ""));
                dy = Integer.parseInt(m.group(2).replace("+", ""));
            }
            m = one.matcher(note);
            while (m.find()) {
                int n = Integer.parseInt(m.group(2).replace("+", ""));
                if (m.group(1).equals("X")) {
                    dx = n;
                } else {
                    dy = n;
                }
            }
            JsonObject first = ev.getAsJsonArray("pages").get(0).getAsJsonObject();
            boolean waits = first.getAsJsonObject("conditions").get("variableValid").getAsBoolean(), says = false;
            for (JsonElement c : first.getAsJsonArray("list")) {
                JsonObject cmd = c.getAsJsonObject();
                int code = cmd.get("code").getAsInt();
                says |= code == 101 || code == 356 && cmd.getAsJsonArray("parameters").get(0).getAsString().startsWith("ShowMessage");
            }
            String name = ev.get("name").getAsString();
            if (waits && !says) {
                later.add(new int[]{x, y});
                System.out.println(id + ": \"" + name + "\" at " + x + "," + y + " comes later (not drawn)");
            } else if (dx != 0 || dy != 0) {
                shifts.add(new int[]{x, y, dx, dy});
                System.out.println(id + ": \"" + name + "\" at " + x + "," + y + " drawn " + dx + ", " + dy + " px off its tile");
            }
        }
    }

    /** A thing's picture into the things' atlas: its number there. */
    int picture(Img img) {
        return atlas.add(img);
    }

    /** The map as letters (to read it): '.' walked, 'o' in the way, ' ' nothing; under each its height. */
    String grid() {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            sb.append(String.format("%3d  ", y));
            for (int x = 0; x < w; x++) {
                sb.append(cell[x][y] == ' ' ? ' ' : cell[x][y] == 'o' ? '#' : kind[x][y] == 'r' ? '^' : (char) ('0' + level[x][y]));
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Written over the mod's own file, its ways to other maps and its music kept as they are there (OMORI's events,
     * read by the mod's other tools).
     */
    void write(Path assets, int atlasWide) throws IOException {
        Path file = assets.resolve("headspace/" + id + ".json");
        JsonObject old = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        atlas.pack(atlasWide);
        Img sheet = atlas.imgs.isEmpty() ? new Img(16, 16) : atlas.image();
        sheet.write(assets.resolve("textures/headspace/" + id + "_things.png"));
        StringBuilder sb = new StringBuilder("{\n");
        sb.append("\"id\":").append(id).append(",\"width\":").append(w).append(",\"height\":").append(h);
        sb.append(",\"atlasWidth\":").append(sheet.w).append(",\"atlasHeight\":").append(sheet.h).append(",\n");
        // (Its look is its built model, headspace/<id>_built.bin: tools/church.)
        sb.append("\"built\":true,\n");
        sb.append("\"cells\":[\n").append(rows((x, y) -> cell[x][y])).append("],\n");
        sb.append("\"levels\":[\n").append(rows((x, y) -> (char) ('0' + level[x][y]))).append("],\n");
        sb.append("\"kinds\":[\n").append(rows((x, y) -> kind[x][y])).append("],\n");
        sb.append("\"edges\":").append(lists(edges)).append(",\n");
        if (!raised.isEmpty()) {
            sb.append("\"raised\":").append(lists(raised)).append(",\n");
        }
        if (onWall != null) {
            sb.append("\"onWall\":").append(java.util.Arrays.toString(onWall).replace(" ", "")).append(",\n");
        }
        if (!shifts.isEmpty()) {
            sb.append("\"shifts\":").append(lists(shifts)).append(",\n");
        }
        if (!later.isEmpty()) {
            sb.append("\"later\":").append(lists(later)).append(",\n");
        }
        if (!doors.isEmpty()) {
            sb.append("\"doors\":").append(lists(doors)).append(",\n");
        }
        if (!rests.isEmpty()) {
            sb.append("\"rests\":").append(lists(rests)).append(",\n");
        }
        List<int[]> placed = new ArrayList<>();
        for (int[] t : things) {
            // (Its drawings' numbers in the atlas -> where they are in it.)
            int[] o = new int[10 + (t.length - 10) * 2];
            o[0] = atlas.ax[t[0]];
            o[1] = atlas.ay[t[0]];
            System.arraycopy(t, 2, o, 2, 8);
            for (int k = 10; k < t.length; k++) {
                o[10 + (k - 10) * 2] = atlas.ax[t[k]];
                o[11 + (k - 10) * 2] = atlas.ay[t[k]];
            }
            placed.add(o);
        }
        sb.append("\"things\":").append(lists(placed)).append(",\n");
        sb.append("\"transfers\":").append(old.get("transfers")).append(",\n");
        JsonElement bgm = old.get("bgm");
        sb.append("\"bgm\":").append(bgm == null ? "\"-\"" : bgm.toString()).append("\n}\n");
        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (level[x][y] < 0 || level[x][y] > 40) {
                    notes.add("height " + level[x][y] + " at " + x + "," + y + " cannot be written");
                }
            }
        }
        System.out.println(file + ": " + things.size() + " things, atlas " + sheet.w + " x " + sheet.h);
    }

    interface At {
        char at(int x, int y);
    }

    private String rows(At at) {
        StringBuilder sb = new StringBuilder();
        for (int y = 0; y < h; y++) {
            sb.append('"');
            for (int x = 0; x < w; x++) {
                sb.append(at.at(x, y));
            }
            sb.append(y + 1 < h ? "\",\n" : "\"\n");
        }
        return sb.toString();
    }

    private static String lists(List<int[]> all) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < all.size(); i++) {
            sb.append(i > 0 ? "," : "").append(java.util.Arrays.toString(all.get(i)).replace(" ", ""));
        }
        return sb.append(']').toString();
    }
}
