package com.omori.omoritest;

import com.mojang.logging.LogUtils;
import com.omori.omorimod.headspace.Headspace;
import com.omori.omorimod.headspace.HsMap;
import com.omori.omorimod.headspace.HsWorld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The LOST FOREST walked as its blocks really are (not as its files say): a body of each width let loose from where each
 * way into a map comes out, an eighth of a block a step, stopping at each way out it steps on. So: which ways out it gets
 * to, how wide the narrowest place on the way there is, and what can be reached that OMORI's tiles keep apart.
 */
final class LostForestWalk {

    private static final Logger LOGGER = LogUtils.getLogger();
    /** Widths of body tried (the player's is 0.6, "Mari?"'s about the same). */
    static final double[] WIDTHS = {0.6, 0.8, 1.0, 1.2, 1.4, 1.6, 1.8, 2.0, 2.5, 3.0};
    /** Sub-block units: where blocks' shapes are marked (a block's 16 pixels), and how far a step goes. */
    private static final int SUB = 16, STEP = 2;
    /** One tile's pixels in the pictures written. */
    private static final int TILE_PX = 16;

    private LostForestWalk() {
    }

    /** Where a body can't be, in sixteenths of a block (a summed table: any box looked at at once). */
    private static final class Field {
        final int x0, z0, w, h;
        final int[] sum;
        final boolean[] solid;

        Field(ServerLevel level, int bx0, int bz0, int bx1, int bz1) {
            x0 = bx0;
            z0 = bz0;
            w = (bx1 - bx0) * SUB;
            h = (bz1 - bz0) * SUB;
            solid = new boolean[w * h];
            for (int cx = bx0 >> 4; cx <= bx1 >> 4; cx++) {
                for (int cz = bz0 >> 4; cz <= bz1 >> 4; cz++) {
                    level.getChunk(cx, cz);
                }
            }
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
            for (int x = bx0; x < bx1; x++) {
                for (int z = bz0; z < bz1; z++) {
                    // A body standing on the floor (its top at y 1) is 1.8 high.
                    for (int y = 1; y <= 2; y++) {
                        pos.set(x, y, z);
                        BlockState state = level.getBlockState(pos);
                        if (state.isAir()) continue;
                        VoxelShape shape = state.getCollisionShape(level, pos, CollisionContext.empty());
                        for (AABB box : shape.toAabbs()) {
                            int sx0 = (int) Math.floor(box.minX * SUB), sx1 = (int) Math.ceil(box.maxX * SUB);
                            int sz0 = (int) Math.floor(box.minZ * SUB), sz1 = (int) Math.ceil(box.maxZ * SUB);
                            for (int sx = sx0; sx < sx1; sx++) {
                                for (int sz = sz0; sz < sz1; sz++) {
                                    int ax = (x - bx0) * SUB + sx, az = (z - bz0) * SUB + sz;
                                    if (ax >= 0 && az >= 0 && ax < w && az < h) solid[az * w + ax] = true;
                                }
                            }
                        }
                    }
                }
            }
            sum = new int[(w + 1) * (h + 1)];
            for (int z = 0; z < h; z++) {
                int row = 0;
                for (int x = 0; x < w; x++) {
                    row += solid[z * w + x] ? 1 : 0;
                    sum[(z + 1) * (w + 1) + x + 1] = sum[z * (w + 1) + x + 1] + row;
                }
            }
        }

        /** Whether a body (half in sub-units) centred there (sub-units from the field's corner) touches nothing. */
        boolean free(int cx, int cz, int half) {
            int ax = cx - half, bx = cx + half, az = cz - half, bz = cz + half;
            if (ax < 0 || az < 0 || bx > w || bz > h) return false;
            return sum[bz * (w + 1) + bx] - sum[az * (w + 1) + bx] - sum[bz * (w + 1) + ax] + sum[az * (w + 1) + ax] == 0;
        }
    }

    /** What the maps of a piece are at each tile: for each sub-position, its map and way. */
    private record Piece(List<Integer> maps, int bx0, int bz0, int bx1, int bz1) {
    }

    private static Piece piece(int id) {
        HsWorld.Placement p = HsWorld.placement(id);
        List<Integer> maps = new ArrayList<>();
        int bx0 = Integer.MAX_VALUE, bz0 = Integer.MAX_VALUE, bx1 = Integer.MIN_VALUE, bz1 = Integer.MIN_VALUE;
        for (int other : Headspace.MAPS) {
            HsWorld.Placement o = HsWorld.placement(other);
            if (o == null || o.piece() != p.piece() || o.y() != p.y() || Headspace.levelOf(other) != Headspace.levelOf(id)) continue;
            HsMap map = Headspace.map(other);
            maps.add(other);
            bx0 = Math.min(bx0, o.blockX(0) - 4);
            bz0 = Math.min(bz0, o.blockZ(0) - 4);
            bx1 = Math.max(bx1, o.blockX(map.width) + 4);
            bz1 = Math.max(bz1, o.blockZ(map.height) + 4);
        }
        return new Piece(maps, bx0, bz0, bx1, bz1);
    }

    /** The way out at block (x, z), on the map there; null if none (a way walked across, into a map laid beside it, isn't one). */
    private static HsMap.Transfer wayAt(double x, double z) {
        int id = Headspace.mapAt(x, z);
        if (id < 0) return null;
        HsMap map = Headspace.map(id);
        int tx = Mth.floor(Headspace.tileX(id, x)), ty = Mth.floor(Headspace.tileY(id, z));
        for (HsMap.Transfer t : map.transfers) {
            if (t.contains(tx, ty) && !HsWorld.seam(id, t.map()) && !HsWorld.climbed(id, t.map()) && Headspace.known(t.map())) {
                return t;
            }
        }
        return null;
    }

    /** One walk: for a body of that half width, from there. Bits by position (a step apart); ways stepped on. */
    private static final class Walk {
        final java.util.BitSet seen;
        final Set<String> ways = new TreeSet<>();
        final Set<Long> tiles = new java.util.HashSet<>();

        Walk(Field field, double startX, double startZ, double width) {
            int w = field.w / STEP, h = field.h / STEP;
            seen = new java.util.BitSet(w * h);
            int half = (int) Math.ceil(width * SUB / 2);
            int sx = Math.round((float) ((startX - field.x0) * SUB / STEP)), sz = Math.round((float) ((startZ - field.z0) * SUB / STEP));
            ArrayDeque<Integer> queue = new ArrayDeque<>();
            if (field.free(sx * STEP, sz * STEP, half)) {
                seen.set(sz * w + sx);
                queue.add(sz * w + sx);
            }
            HsMap.Transfer startWay = wayAt(startX, startZ);
            int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!queue.isEmpty()) {
                int i = queue.poll(), x = i % w, z = i / w;
                double bx = field.x0 + (double) (x * STEP) / SUB, bz = field.z0 + (double) (z * STEP) / SUB;
                HsMap.Transfer way = wayAt(bx, bz);
                int id = Headspace.mapAt(bx, bz);
                if (id >= 0) tiles.add(((long) id << 40) | ((long) (Mth.floor(Headspace.tileX(id, bx)) & 0xFFFFF) << 20) | (Mth.floor(Headspace.tileY(id, bz)) & 0xFFFFF));
                // (Stepped on, it takes them; come out on it, not until they have stepped off it.)
                if (way != null && (startWay == null || !way.equals(startWay))) {
                    ways.add(name(id, way));
                    continue;
                }
                for (int[] d : around) {
                    int nx = x + d[0], nz = z + d[1];
                    if (nx < 0 || nz < 0 || nx >= w || nz >= h) continue;
                    int n = nz * w + nx;
                    if (!seen.get(n) && field.free(nx * STEP, nz * STEP, half)) {
                        seen.set(n);
                        queue.add(n);
                    }
                }
            }
        }

        boolean reachedTile(int id, int tx, int ty) {
            return tiles.contains(((long) id << 40) | ((long) (tx & 0xFFFFF) << 20) | (ty & 0xFFFFF));
        }
    }

    static String name(int id, HsMap.Transfer t) {
        return id + " (" + t.x0() + ".." + t.x1() + "," + t.y0() + ".." + t.y1() + ")->" + t.map() + "(" + t.tx() + "," + t.ty() + ")" + (t.name().equals("Correct") ? "!" : "");
    }

    /** Where each way into a map comes out: its tile, and from where. */
    static Map<String, int[]> arrivals(int id) {
        Map<String, int[]> out = new LinkedHashMap<>();
        for (int other : Headspace.MAPS) {
            if (Headspace.levelOf(other) != Headspace.levelOf(id)) continue;
            for (HsMap.Transfer t : Headspace.map(other).transfers) {
                if (t.map() == id && !HsWorld.seam(other, id)) {
                    out.computeIfAbsent(t.tx() + "," + t.ty(), k -> new int[]{t.tx(), t.ty()});
                }
            }
        }
        return out;
    }

    /**
     * What it finds on these maps, in the log; pictures in {@code dir} (the first way in's: green wide, yellow, orange, red
     * the narrowest; black what stops a body; magenta the ways out; blue walkable tiles of OMORI's never reached).
     * Whether every way out of each map was reached from every way into it, with no less than {@code leastWidth}.
     */
    static boolean report(MinecraftServer server, File dir, double leastWidth, int... ids) {
        boolean ok = true;
        ServerLevel level = server.getLevel(Headspace.LEVEL);
        dir.mkdirs();
        for (int id : ids) {
            Headspace.ensure(level, id);
            for (int n : HsWorld.neighbours(id)) Headspace.ensure(level, n);
            Piece piece = piece(id);
            Field field = new Field(level, piece.bx0, piece.bz0, piece.bx1, piece.bz1);
            HsMap map = Headspace.map(id);
            HsWorld.Placement at = HsWorld.placement(id);
            Map<String, int[]> in = arrivals(id);
            if (in.isEmpty()) {
                // (Walked into from a map laid beside it: from anywhere on its ground.)
                in.put("first", firstWalkable(map, id));
            }
            LOGGER.info("[LOSTWALK] ==== map {} piece {} at {},{}; {} way(s) in", id, at.piece(), at.offX(), at.offY(), in.size());
            Walk[] firstWalks = null;
            for (Map.Entry<String, int[]> entry : in.entrySet()) {
                int[] tile = entry.getValue();
                double sx = at.blockX(tile[0]) + 1, sz = at.blockZ(tile[1]) + 1;
                Walk[] walks = new Walk[WIDTHS.length];
                for (int i = 0; i < WIDTHS.length; i++) walks[i] = new Walk(field, sx, sz, WIDTHS[i]);
                if (firstWalks == null) firstWalks = walks;
                // Ways out of this map (and those of maps walked into from it).
                Set<String> all = new TreeSet<>();
                for (int m : piece.maps) {
                    for (HsMap.Transfer t : Headspace.map(m).transfers) {
                        if (!HsWorld.seam(m, t.map()) && !HsWorld.climbed(m, t.map()) && Headspace.known(t.map()) && (m == id || walks[0].ways.contains(name(m, t)))) {
                            all.add(name(m, t));
                        }
                    }
                }
                StringBuilder sb = new StringBuilder();
                boolean startFree = walks[0].seen.cardinality() > 0;
                if (!startFree) {
                    sb.append("  COMES OUT STUCK");
                    ok = false;
                }
                for (String way : all) {
                    double best = 0;
                    for (int i = 0; i < WIDTHS.length; i++) {
                        if (walks[i].ways.contains(way)) best = WIDTHS[i];
                    }
                    sb.append("\n      ").append(way).append(": ").append(best == 0 ? "NOT REACHED" : "width " + best);
                    if (best < leastWidth && !way.contains("(0..0,0..0)")) ok = false;
                }
                // What of OMORI's ground it never got to, and how far into what is forest in OMORI.
                int walkable = 0, missed = 0, forest = 0;
                StringBuilder lost = new StringBuilder();
                for (int ty = 0; ty < map.height; ty++) {
                    for (int tx = 0; tx < map.width; tx++) {
                        if (!HsWorld.owns(id, tx, ty)) continue;
                        char c = map.cell(tx, ty);
                        boolean ground = c == '.' || c == ',';
                        if (ground) {
                            walkable++;
                            if (!walks[0].reachedTile(id, tx, ty)) {
                                missed++;
                                lost.append(' ').append(tx).append(',').append(ty);
                            }
                        } else if (walks[0].reachedTile(id, tx, ty)) {
                            forest++;
                        }
                    }
                }
                LOGGER.info("[LOSTWALK] map {} from ({},{}): {} of OMORI's {} walkable tiles missed; {} of its solid tiles walked on{}{}", id, tile[0], tile[1],
                        missed, walkable, forest, missed > 0 ? " missed:" + lost : "", sb);
            }
            if (firstWalks != null) {
                picture(new File(dir, id + ".png"), field, piece, firstWalks, id);
            }
        }
        return ok;
    }

    /** A place to look from: a tile (fractional) and which way (yaw). */
    record View(int map, float tx, float ty, float yaw, String name) {
    }

    /**
     * Where to look at each way out of a map from: on the walked way from where one comes out, some tiles before it; and
     * where one comes out, looking on.
     */
    static List<View> views(int id) {
        List<View> out = new ArrayList<>();
        HsMap map = Headspace.map(id);
        Map<String, int[]> in = arrivals(id);
        int[] from = in.isEmpty() ? firstWalkable(map, id) : in.values().iterator().next();
        int w = map.width, h = map.height;
        int[] came = new int[w * h];
        java.util.Arrays.fill(came, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        came[from[1] * w + from[0]] = from[1] * w + from[0];
        queue.add(from[1] * w + from[0]);
        int[][] around = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % w, y = i / w;
            for (int[] d : around) {
                int nx = x + d[0], ny = y + d[1];
                if (nx < 0 || ny < 0 || nx >= w || ny >= h || came[ny * w + nx] >= 0) continue;
                char c = map.cell(nx, ny);
                if (c != '.' && c != ',') continue;
                came[ny * w + nx] = i;
                queue.add(ny * w + nx);
            }
        }
        out.add(new View(id, from[0] + 0.5F, from[1] + 0.5F, Headspace.yaw(8), "in"));
        int n = 0;
        for (HsMap.Transfer t : map.transfers) {
            n++;
            int target = -1;
            for (int y = Math.max(0, t.y0()); y <= Math.min(h - 1, t.y1()) && target < 0; y++) {
                for (int x = Math.max(0, t.x0()); x <= Math.min(w - 1, t.x1()) && target < 0; x++) {
                    if (came[y * w + x] >= 0) target = y * w + x;
                }
            }
            if (target < 0) continue;
            int at = target;
            for (int k = 0; k < 6 && came[at] != at; k++) at = came[at];
            float dx = target % w - at % w, dz = target / w - at / w;
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            out.add(new View(id, at % w + 0.5F, at / w + 0.5F, yaw, "way" + n + "_" + t.map()));
        }
        return out;
    }

    /**
     * Where to stand to walk straight into a way (facing it, a tile or two off it on walkable ground in line with one of its
     * walkable tiles): tile x, tile y, yaw.
     */
    static float[] intoWay(int id, HsMap.Transfer t) {
        HsMap map = Headspace.map(id);
        int[][] sides = {{0, 1}, {0, -1}, {1, 0}, {-1, 0}};
        for (int y = Math.max(0, t.y0()); y <= Math.min(map.height - 1, t.y1()); y++) {
            for (int x = Math.max(0, t.x0()); x <= Math.min(map.width - 1, t.x1()); x++) {
                if (map.solid(x, y)) continue;
                for (int[] s : sides) {
                    int ax = x + s[0], ay = y + s[1], bx = x + 2 * s[0], by = y + 2 * s[1];
                    if (map.solid(ax, ay) || map.solid(bx, by) || t.contains(ax, ay) || t.contains(bx, by) || closed(map, x, y, ax, ay) || closed(map, ax, ay, bx, by)) continue;
                    return new float[]{bx + 0.5F, by + 0.5F, (float) Math.toDegrees(Math.atan2(s[0], -s[1]))};
                }
            }
        }
        throw new IllegalStateException("no way into " + name(id, t));
    }

    /** Whether the side between two tiles next to each other can't be crossed (OMORI's). */
    private static boolean closed(HsMap map, int x0, int y0, int x1, int y1) {
        int from = x1 > x0 ? 2 : x1 < x0 ? 8 : y1 > y0 ? 4 : 1, to = x1 > x0 ? 8 : x1 < x0 ? 2 : y1 > y0 ? 1 : 4;
        for (int[] e : map.edges) {
            if (e[0] == x0 && e[1] == y0 && (e[2] & from) != 0 || e[0] == x1 && e[1] == y1 && (e[2] & to) != 0) return true;
        }
        return false;
    }

    private static int[] firstWalkable(HsMap map, int id) {
        for (int ty = 0; ty < map.height; ty++) {
            for (int tx = 0; tx < map.width; tx++) {
                if (map.cell(tx, ty) == '.' && HsWorld.owns(id, tx, ty)) return new int[]{tx, ty};
            }
        }
        return new int[]{0, 0};
    }

    private static final int[] COLORS = {0xFF2020, 0xFF5020, 0xFF8020, 0xFFA020, 0xFFC020, 0xFFE020, 0xE0F020, 0xA0F020, 0x60F040, 0x20F060};

    private static void picture(File file, Field field, Piece piece, Walk[] walks, int id) {
        HsMap map = Headspace.map(id);
        HsWorld.Placement at = HsWorld.placement(id);
        int pxPerBlock = TILE_PX / 2, step = SUB / pxPerBlock;
        int x0 = at.blockX(0), z0 = at.blockZ(0);
        int w = map.width * TILE_PX, h = map.height * TILE_PX;
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try (InputStream ground = LostForestWalk.class.getResourceAsStream("/assets/omori/textures/headspace/" + id + ".png")) {
            if (ground != null) {
                g.drawImage(ImageIO.read(ground), 0, 0, w, h, null);
            }
        } catch (java.io.IOException e) {
            LOGGER.warn("no ground picture", e);
        }
        g.setColor(new Color(0, 0, 0, 120));
        g.fillRect(0, 0, w, h);
        int fw = field.w / STEP;
        for (int py = 0; py < h; py++) {
            for (int px = 0; px < w; px++) {
                int bx = (x0 - field.x0) * SUB + px * step, bz = (z0 - field.z0) * SUB + py * step;
                if (bx < 0 || bz < 0 || bx >= field.w || bz >= field.h) continue;
                if (field.solid[bz * field.w + bx]) {
                    out.setRGB(px, py, 0x000000);
                    continue;
                }
                int color = -1;
                for (int i = WIDTHS.length - 1; i >= 0; i--) {
                    if (walks[i].seen.get((bz / STEP) * fw + bx / STEP)) {
                        color = COLORS[i];
                        break;
                    }
                }
                if (color >= 0) {
                    int was = out.getRGB(px, py);
                    out.setRGB(px, py, mix(was, color));
                }
            }
        }
        // OMORI's walkable tiles never reached.
        for (int ty = 0; ty < map.height; ty++) {
            for (int tx = 0; tx < map.width; tx++) {
                char c = map.cell(tx, ty);
                if ((c == '.' || c == ',') && !walks[0].reachedTile(id, tx, ty)) {
                    g.setColor(new Color(40, 80, 255, 170));
                    g.fillRect(tx * TILE_PX, ty * TILE_PX, TILE_PX, TILE_PX);
                }
            }
        }
        g.setColor(Color.MAGENTA);
        for (HsMap.Transfer t : map.transfers) {
            g.drawRect(t.x0() * TILE_PX, t.y0() * TILE_PX, (t.x1() - t.x0() + 1) * TILE_PX - 1, (t.y1() - t.y0() + 1) * TILE_PX - 1);
            g.drawString(t.map() + (t.name().equals("Correct") ? "!" : ""), t.x0() * TILE_PX + 1, t.y0() * TILE_PX + 12);
        }
        g.setColor(new Color(255, 255, 255, 140));
        for (int tx = 0; tx < map.width; tx += 5) {
            g.drawLine(tx * TILE_PX, 0, tx * TILE_PX, 6);
            g.drawString(Integer.toString(tx), tx * TILE_PX + 1, 16);
        }
        for (int ty = 0; ty < map.height; ty += 5) {
            g.drawLine(0, ty * TILE_PX, 6, ty * TILE_PX);
            g.drawString(Integer.toString(ty), 1, ty * TILE_PX + 12);
        }
        g.dispose();
        try {
            ImageIO.write(out, "png", file);
        } catch (java.io.IOException e) {
            LOGGER.warn("can't write {}", file, e);
        }
    }

    private static int mix(int a, int b) {
        int r = (((a >> 16) & 255) + 2 * ((b >> 16) & 255)) / 3, g = (((a >> 8) & 255) + 2 * ((b >> 8) & 255)) / 3, c = ((a & 255) + 2 * (b & 255)) / 3;
        return r << 16 | g << 8 | c;
    }
}
